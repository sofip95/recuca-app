package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.FormatoDeArchivo;
import co.recuca.documental.dominio.OrigenDeLaVersion;
import co.recuca.documental.dominio.TipoDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;

import java.time.LocalDate;
import java.util.Optional;

/**
 * CU-021 · Cargar documento de un empleado.
 *
 * <p>Trazabilidad: RF-DOC-01, RF-DOC-03, RF-DOC-04, RF-DOC-05, RF-DOC-06,
 * RN-05 (solo el administrador carga libremente), RN-07, RN-11 (empleado
 * activo), RN-13 (pertenece al periodo laboral vigente), RN-19.</p>
 *
 * <h2>El orden de las operaciones no es incidental</h2>
 *
 * <p>El formato se valida <b>antes</b> de tocar el almacenamiento (FE-01), y el
 * almacenamiento se escribe <b>antes</b> de insertar cualquier fila (FE-04): si
 * {@link AlmacenDeArchivos#guardar} lanza, la transacción de este caso de uso
 * no ha escrito nada todavía, de modo que «no puede quedar una referencia sin
 * archivo» se cumple por construcción, sin un mecanismo de compensación
 * aparte.</p>
 *
 * <h2>Reemplazo, no duplicado</h2>
 *
 * <p>CU-021 FA-01: si ya existe un documento vigente de ese tipo para el
 * empleado, esta carga no crea un {@link DocumentoEmpleado} nuevo —violaría
 * {@code uq_documento_tipo_vigente}— sino que agrega una
 * {@link VersionDocumento} al mismo documento y actualiza su clasificación
 * (nombre, vencimiento) con lo que se acaba de diligenciar.</p>
 */
public class CargarDocumentoDeEmpleado {

    private final DocumentoEmpleadoRepositorio documentos;
    private final TipoDocumentoRepositorio tipos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public CargarDocumentoDeEmpleado(DocumentoEmpleadoRepositorio documentos, TipoDocumentoRepositorio tipos,
                                     PeriodoLaboralVigenteDelEmpleado periodoVigente, AlmacenDeArchivos almacen,
                                     Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.documentos = documentos;
        this.tipos = tipos;
        this.periodoVigente = periodoVigente;
        this.almacen = almacen;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Documento y la versión recién cargada, para que el llamador no tenga que volver a consultarla. */
    public record Resultado(DocumentoEmpleado documento, VersionDocumento version) {}

    public Resultado ejecutar(EmpleadoId empleadoId, TipoDocumentoId tipoDocumentoId, String nombre,
                                      boolean tieneVencimiento, LocalDate fechaVencimiento,
                                      String nombreArchivoOriginal, byte[] contenido,
                                      ActorDeLaOperacion actor) {
        // CU-021 FE-03: precondición, fuera de la transacción de escritura.
        PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoId).orElseThrow(
                () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                        "No se admiten cargas de documentos para un empleado retirado (CU-021 FE-03, RN-11)."));

        TipoDocumento tipo = tipos.porId(tipoDocumentoId).orElseThrow(
                () -> new RecursoNoEncontrado("El tipo de documento no existe."));

        // Arquitectura.md §6, DEC-030: el formato se determina por el contenido
        // real, nunca por el nombre ni por una declaración del cliente.
        FormatoDeArchivo formato = FormatoDeArchivo.detectar(contenido).orElseThrow(
                () -> new ReglaDeNegocioViolada("FORMATO_NO_RECONOCIDO",
                        "El archivo no corresponde a ninguno de los formatos admitidos por el sistema: PDF, "
                        + "JPG, PNG, DOCX o XLSX (CU-021 FE-01, RF-DOC-05)."));

        // CU-021 paso 4 / FE-01: el formato se comprueba antes de tocar el almacenamiento.
        if (!tipo.admite(formato)) {
            throw new ReglaDeNegocioViolada("FORMATO_NO_ADMITIDO",
                    "El formato " + formato + " no está admitido para «" + tipo.nombre()
                    + "»; admite: " + tipo.formatosAdmitidos() + " (CU-021 FE-01, RF-DOC-05).");
        }

        return transacciones.enTransaccion(() -> {
            Optional<DocumentoEmpleado> existente = documentos.vigenteDe(periodoLaboralId, tipoDocumentoId);

            // FE-04: si el almacenamiento falla, la excepción sale de aquí y nada
            // de lo que sigue en esta transacción llega a ejecutarse.
            ArchivoAlmacenado archivo = almacen.guardar("documental", nombreArchivoOriginal, formato.name(), contenido);

            DocumentoEmpleado documento;
            VersionDocumento version;

            if (existente.isPresent()) {
                documento = existente.get();
                documento.actualizarClasificacion(nombre, tieneVencimiento, fechaVencimiento);
                documento = documentos.guardar(documento);

                int numeroAnterior = documentos.versionVigenteDe(documento.id().orElseThrow())
                        .map(VersionDocumento::numero).orElse(0);
                version = VersionDocumento.siguiente(documento.id().orElseThrow(), numeroAnterior, archivo,
                        reloj.ahora(), actor.cuentaId(), OrigenDeLaVersion.ADMINISTRADOR, null);
            } else {
                documento = DocumentoEmpleado.nuevo(empleadoId, periodoLaboralId, tipoDocumentoId, nombre,
                        tieneVencimiento, fechaVencimiento);
                documento = documentos.guardar(documento);
                version = VersionDocumento.primera(documento.id().orElseThrow(), archivo, reloj.ahora(),
                        actor.cuentaId(), OrigenDeLaVersion.ADMINISTRADOR, null);
            }
            VersionDocumento versionGuardada = documentos.agregarVersion(version);

            auditar(documento, versionGuardada, actor, "Carga de documento por el administrador (CU-021)");
            return new Resultado(documento, versionGuardada);
        });
    }

    private void auditar(DocumentoEmpleado documento, VersionDocumento version, ActorDeLaOperacion actor, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.DOCUMENTO_CARGADO,
                ResultadoDeLaAccion.EXITOSO,
                "documento_empleado",
                documento.id().map(DocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                documento.empleadoId(),
                null,
                Instantanea.de()
                        .con("tipoDocumentoId", documento.tipoDocumentoId().valor())
                        .con("nombre", documento.nombre())
                        .con("version", version.numero())
                        .con("origen", version.origen().name())
                        .json(),
                motivo,
                OrigenDelCambio.ADMINISTRADOR,
                null,
                documento.periodoLaboralId()));
    }
}
