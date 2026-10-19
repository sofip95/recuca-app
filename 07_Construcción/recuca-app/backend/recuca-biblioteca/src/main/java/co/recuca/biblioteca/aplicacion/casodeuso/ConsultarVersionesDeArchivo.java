package co.recuca.biblioteca.aplicacion.casodeuso;

import co.recuca.biblioteca.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.biblioteca.aplicacion.puerto.ArchivoRepositorio;
import co.recuca.biblioteca.dominio.ArchivoId;
import co.recuca.biblioteca.dominio.VersionArchivo;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;

import java.util.List;

/**
 * CU-110 · Consultar historial de versiones de un archivo.
 *
 * <p>Trazabilidad: RF-BIB-03, RN-07, RN-19.</p>
 *
 * <h2>Restaurar inserta, nunca revierte (FA-02)</h2>
 *
 * <p>Restaurar una versión antigua como vigente agrega una versión nueva que
 * apunta al mismo archivo almacenado que la restaurada —mismo {@code
 * ArchivoAlmacenado}, mismo hash, nada que volver a subir ni a validar—. El
 * consecutivo avanza y el historial completo queda intacto: una fila nueva
 * dice «esto se restauró», en vez de hacer como si la versión intermedia
 * nunca hubiera existido (INV-VAR-02).</p>
 */
public class ConsultarVersionesDeArchivo {

    private final ArchivoRepositorio archivos;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public ConsultarVersionesDeArchivo(ArchivoRepositorio archivos, AlmacenDeArchivos almacen, Auditor auditor,
                                       GestorDeTransacciones transacciones, Reloj reloj) {
        this.archivos = archivos;
        this.almacen = almacen;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public record Descarga(VersionArchivo version, byte[] contenido) {}

    /** CU-110 paso 2 · todas las versiones, de la más reciente a la más antigua. */
    public List<VersionArchivo> versiones(ArchivoId archivoId) {
        archivos.porId(archivoId).orElseThrow(() -> new RecursoNoEncontrado("El archivo no existe."));
        return archivos.versionesDe(archivoId);
    }

    /** CU-110 paso 3, 4 · visualizar o descargar una versión puntual; la consulta queda auditada. */
    public Descarga descargarVersion(ArchivoId archivoId, int numero, ActorDeLaOperacion actor) {
        VersionArchivo version = archivos.versionPorNumero(archivoId, numero)
                .orElseThrow(() -> new RecursoNoEncontrado("Esa versión no existe."));
        byte[] contenido = almacen.leer(version.archivo().ruta());

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.VERSION_DE_ARCHIVO_CONSULTADA,
                ResultadoDeLaAccion.EXITOSO,
                "version_archivo",
                version.id().orElseThrow().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null, null, null,
                "Consulta de una versión histórica de un archivo de biblioteca (CU-110 paso 4)",
                OrigenDelCambio.ADMINISTRADOR,
                null));

        return new Descarga(version, contenido);
    }

    /**
     * CU-110 FA-02 · restaurar una versión antigua como vigente. No revierte
     * el historial: agrega una versión nueva sobre el mismo archivo
     * almacenado de la versión restaurada.
     */
    public VersionArchivo restaurar(ArchivoId archivoId, int numero, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            VersionArchivo antigua = archivos.versionPorNumero(archivoId, numero)
                    .orElseThrow(() -> new RecursoNoEncontrado("Esa versión no existe."));
            int numeroVigente = archivos.versionVigenteDe(archivoId).map(VersionArchivo::numero)
                    .orElseThrow(() -> new RecursoNoEncontrado("El archivo no tiene ninguna versión vigente."));

            VersionArchivo nueva = VersionArchivo.siguiente(archivoId, numeroVigente, antigua.archivo(),
                    reloj.ahora(), actor.cuentaId());
            VersionArchivo guardada = archivos.agregarVersion(nueva);

            auditor.registrar(new AsientoAuditoria(
                    AccionAuditable.VERSION_DE_ARCHIVO_RESTAURADA,
                    ResultadoDeLaAccion.EXITOSO,
                    "version_archivo",
                    guardada.id().orElseThrow().valor(),
                    actor.cuentaId(),
                    actor.rol(),
                    actor.conCuentaDeRespaldo(),
                    null,
                    Instantanea.de().con("numeroRestaurado", numero).json(),
                    Instantanea.de().con("numeroNuevo", guardada.numero()).json(),
                    "Restauración de la versión " + numero + " como vigente; el historial no se revierte, "
                    + "se agrega una versión nueva (CU-110 FA-02, INV-VAR-02)",
                    OrigenDelCambio.ADMINISTRADOR,
                    null));

            return guardada;
        });
    }
}
