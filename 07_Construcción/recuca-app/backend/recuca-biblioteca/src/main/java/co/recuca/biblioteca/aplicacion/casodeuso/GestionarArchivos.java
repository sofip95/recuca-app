package co.recuca.biblioteca.aplicacion.casodeuso;

import co.recuca.biblioteca.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.biblioteca.aplicacion.puerto.ArchivoRepositorio;
import co.recuca.biblioteca.aplicacion.puerto.CarpetaRepositorio;
import co.recuca.biblioteca.dominio.ArchivoBiblioteca;
import co.recuca.biblioteca.dominio.ArchivoId;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.biblioteca.dominio.VersionArchivo;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.util.List;
import java.util.Optional;

/**
 * CU-109 · Subir y descargar archivos de una biblioteca.
 *
 * <p>Trazabilidad: RF-BIB-02, RF-BIB-03, RN-07, RN-19.</p>
 *
 * <h2>Qué parte de CU-109 construye esta tanda</h2>
 *
 * <p>Pasos 1 a 6 y FA-01 (versionar en vez de sobrescribir) y FA-02
 * (descargar). <b>FA-03 (exportar una carpeta completa) y FA-04 (importar una
 * estructura comprimida) quedan sin construir</b>: son la vía de migración
 * desde Google Drive, no el camino de uso diario, y armar o leer un árbol de
 * ZIP completo de forma atómica —«una importación con estructura inválida no
 * deja contenido parcial», FE-02— es un caso de uso en sí mismo, no una
 * variante corta de subir un archivo. Se aplaza a una tanda propia en vez de
 * construirlo a medias.</p>
 *
 * <h2>El formato se valida por contenido, igual que en M03</h2>
 *
 * <p>Arquitectura.md §6, DEC-030: {@link FormatoDeArchivo#detectar} mira los
 * bytes reales, nunca el nombre del archivo ni una declaración del cliente.
 * A diferencia de M03, aquí no hay un {@code TipoDocumento} que restrinja
 * cuáles de los cinco formatos admite cada clasificación: una biblioteca
 * guarda lo que le suban, siempre que esté en la lista cerrada.</p>
 */
public class GestionarArchivos {

    private final ArchivoRepositorio archivos;
    private final CarpetaRepositorio carpetas;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public GestionarArchivos(ArchivoRepositorio archivos, CarpetaRepositorio carpetas, AlmacenDeArchivos almacen,
                             Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.archivos = archivos;
        this.carpetas = carpetas;
        this.almacen = almacen;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public record Resultado(ArchivoBiblioteca archivo, VersionArchivo version) {}

    public record Descarga(VersionArchivo version, byte[] contenido) {}

    /** CU-108/CU-109 paso 2 · archivos de una carpeta, para pintar el nivel actual. */
    public List<ArchivoBiblioteca> archivosDeCarpeta(CarpetaId carpetaId, boolean incluirRetirados) {
        return archivos.archivosDeCarpeta(carpetaId, incluirRetirados);
    }

    /**
     * CU-109 pasos 2 a 6, FA-01 · sube un archivo. Si ya existe uno visible
     * con el mismo nombre en la carpeta, se incorpora como versión nueva en
     * vez de crear un archivo lógico aparte (RF-BIB-03): nunca sobrescribe.
     */
    public Resultado subir(CarpetaId carpetaId, String nombreOriginal, byte[] contenido, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            carpetas.porId(carpetaId).orElseThrow(() -> new RecursoNoEncontrado("La carpeta no existe."));

            FormatoDeArchivo formato = FormatoDeArchivo.detectar(contenido).orElseThrow(
                    () -> new ReglaDeNegocioViolada("FORMATO_NO_RECONOCIDO",
                            "El archivo no corresponde a ninguno de los formatos admitidos por el sistema: PDF, "
                            + "JPG, PNG, DOCX o XLSX."));

            // FE-04: si el almacenamiento falla, la excepción sale de aquí y nada
            // de lo que sigue en esta transacción llega a ejecutarse.
            ArchivoAlmacenado guardado = almacen.guardar("biblioteca", nombreOriginal, formato.name(), contenido);

            Optional<ArchivoBiblioteca> existente = archivos.porNombreEnCarpeta(carpetaId, nombreOriginal);
            ArchivoBiblioteca archivo;
            VersionArchivo version;

            if (existente.isPresent()) {
                archivo = existente.get();
                ArchivoId archivoId = archivo.id().orElseThrow();
                int numeroAnterior = archivos.versionVigenteDe(archivoId).map(VersionArchivo::numero).orElse(0);
                version = VersionArchivo.siguiente(archivoId, numeroAnterior, guardado, reloj.ahora(), actor.cuentaId());
            } else {
                archivo = archivos.crear(ArchivoBiblioteca.nuevo(carpetaId, nombreOriginal));
                version = VersionArchivo.primera(archivo.id().orElseThrow(), guardado, reloj.ahora(), actor.cuentaId());
            }
            VersionArchivo versionGuardada = archivos.agregarVersion(version);

            auditar(AccionAuditable.ARCHIVO_CARGADO, archivo, versionGuardada, actor,
                    existente.isPresent()
                            ? "Nueva versión de un archivo existente (CU-109 FA-01); la anterior se conserva"
                            : "Carga de un archivo nuevo en la biblioteca (CU-109 paso 5)");
            return new Resultado(archivo, versionGuardada);
        });
    }

    /** CU-109 FA-02 · descargar la versión vigente de un archivo. */
    public Descarga descargar(ArchivoId archivoId, ActorDeLaOperacion actor) {
        archivos.porId(archivoId).orElseThrow(() -> new RecursoNoEncontrado("El archivo no existe."));
        VersionArchivo version = archivos.versionVigenteDe(archivoId)
                .orElseThrow(() -> new RecursoNoEncontrado("El archivo no tiene ninguna versión."));
        byte[] contenido = almacen.leer(version.archivo().ruta());

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.ARCHIVO_DESCARGADO,
                ResultadoDeLaAccion.EXITOSO,
                "archivo_biblioteca",
                archivoId.valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null, null, null,
                "Descarga de la versión vigente de un archivo de biblioteca (CU-109 FA-02)",
                OrigenDelCambio.ADMINISTRADOR,
                null));

        return new Descarga(version, contenido);
    }

    private void auditar(AccionAuditable accion, ArchivoBiblioteca archivo, VersionArchivo version,
                         ActorDeLaOperacion actor, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "archivo_biblioteca",
                archivo.id().orElseThrow().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                Instantanea.de()
                        .con("nombre", archivo.nombre())
                        .con("numeroVersion", version.numero())
                        .con("formato", version.archivo().formato())
                        .con("tamanoBytes", version.archivo().tamanoBytes())
                        .json(),
                motivo,
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }
}
