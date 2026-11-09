package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.OrigenDeLaVersion;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.SolicitudDeCargaId;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;

import java.util.List;

/**
 * CU-023 · Cargar documento solicitado.
 *
 * <p>Trazabilidad: RF-DOC-04, RF-DOC-05, RF-DOC-06 · RN-05, RN-07, RN-19.</p>
 *
 * <h2>El tipo de documento no lo elige el empleado, ni siquiera en la petición</h2>
 *
 * <p>CU-023 FE-03 describe «intento de cargar un tipo distinto al solicitado»
 * como algo que «el servidor rechaza». Esta implementación lo hace imposible
 * por construcción, no comprobándolo: la petición solo lleva el identificador
 * de la solicitud y el archivo; el tipo de documento se toma de {@link
 * SolicitudDeCargaDeDocumento#tipoDocumentoId()}. No hay ningún campo en el
 * que un cliente manipulado pudiera escribir un tipo distinto, así que no hace
 * falta un flujo de excepción que lo detecte. Mismo principio que DEC-089
 * aplica al empleado de la sesión.</p>
 *
 * <h2>FE-01 y el orden de las operaciones</h2>
 *
 * <p>Se comprueba que la solicitud siga vigente <b>antes</b> de tocar el
 * almacenamiento. {@link SolicitudDeCargaDeDocumento#atender} —que cierra la
 * solicitud— se llama al final, dentro de la misma transacción que registra
 * la versión: si el almacenamiento falla (FE-04), la transacción entera se
 * revierte y la solicitud sigue vigente para que el empleado reintente, sin
 * ningún mecanismo de compensación aparte.</p>
 */
public class CargarDocumentoSolicitado {

    private final SolicitudDeCargaRepositorio solicitudes;
    private final RegistradorDeCargaDeDocumento registrador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public CargarDocumentoSolicitado(SolicitudDeCargaRepositorio solicitudes, DocumentoEmpleadoRepositorio documentos,
                                     TipoDocumentoRepositorio tipos, AlmacenDeArchivos almacen, Auditor auditor,
                                     GestorDeTransacciones transacciones, Reloj reloj) {
        this.solicitudes = solicitudes;
        this.registrador = new RegistradorDeCargaDeDocumento(documentos, tipos, almacen, reloj);
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public record Resultado(DocumentoEmpleado documento, VersionDocumento version) {}

    /**
     * Las solicitudes del empleado de la sesión, la más reciente primero —
     * «desde su perfil», como dice CU-023 paso 1—. Sin M14 todavía, es la
     * única vía por la que un empleado descubre que tiene una solicitud
     * pendiente de atender: sin esta consulta, tendría que conocer de
     * antemano el identificador numérico. Mismo lugar que ocupa {@code
     * ActualizarDatosPropios.misSolicitudes()} en M02: el caso de uso más
     * cercano a la perspectiva del empleado hospeda la lectura.
     */
    public List<SolicitudDeCargaDeDocumento> misSolicitudes(EmpleadoId empleadoDeLaSesion) {
        return solicitudes.historialDe(empleadoDeLaSesion);
    }

    public Resultado ejecutar(EmpleadoId empleadoDeLaSesion, SolicitudDeCargaId solicitudId,
                              String nombreArchivoOriginal, byte[] contenido, ActorDeLaOperacion actor) {
        SolicitudDeCargaDeDocumento solicitud = solicitudes.porId(solicitudId).orElseThrow(
                () -> new RecursoNoEncontrado("La solicitud no existe."));

        if (!solicitud.empleadoId().equals(empleadoDeLaSesion)) {
            // No es "la solicitud no existe" (revelaría que el id pertenece a
            // otro empleado) ni "no vigente": es un intento de atender una
            // solicitud ajena, que RN-05 no admite de ningún empleado.
            throw new ReglaDeNegocioViolada("SOLICITUD_DE_OTRO_EMPLEADO",
                    "Esta solicitud no pertenece al empleado de la sesión.");
        }
        // CU-023 FE-01: se comprueba antes de tocar el almacenamiento.
        if (!solicitud.estaVigente()) {
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_VIGENTE",
                    "La solicitud no está vigente: está " + solicitud.estado()
                    + ", y no habilita ninguna carga (CU-023 FE-01, RN-05).");
        }

        TipoDocumentoId tipoDocumentoId = solicitud.tipoDocumentoId().orElse(null);

        // CU-023 paso 4 / FE-02: el formato se comprueba antes de tocar el almacenamiento.
        RegistradorDeCargaDeDocumento.ValidacionDeFormato validacion = registrador.validar(tipoDocumentoId, contenido);

        // «Otro» (V23): sin tipo del catálogo del cual tomar el nombre, se usa
        // el nombre libre que quien creó la solicitud ya fijó — el empleado
        // sigue sin diligenciar clasificación (RF-DOC-03), solo que aquí la
        // trajo la solicitud y no el tipo.
        RegistradorDeCargaDeDocumento.Clasificacion clasificacion = tipoDocumentoId != null
                ? RegistradorDeCargaDeDocumento.Clasificacion.porDefecto(validacion.tipo())
                : new RegistradorDeCargaDeDocumento.Clasificacion(solicitud.nombreDocumento().orElseThrow(),
                        false, null);

        return transacciones.enTransaccion(() -> {
            // reclasificarSiExiste = false: el empleado no diligencia nombre ni
            // vencimiento (RF-DOC-03); si ya había un documento vigente de ese
            // tipo, su clasificación se conserva tal cual estaba.
            RegistradorDeCargaDeDocumento.Resultado r = registrador.registrar(empleadoDeLaSesion,
                    solicitud.periodoLaboralId(), tipoDocumentoId, clasificacion, false,
                    nombreArchivoOriginal, validacion.formato(), contenido, actor.cuentaId(),
                    OrigenDeLaVersion.EMPLEADO_BAJO_SOLICITUD, solicitud.id().orElseThrow().valor());

            solicitud.atender(reloj.ahora());
            solicitudes.guardar(solicitud);

            auditarCarga(r.documento(), r.version(), actor);
            auditarSolicitud(solicitud, actor);
            return new Resultado(r.documento(), r.version());
        });
    }

    private void auditarCarga(DocumentoEmpleado documento, VersionDocumento version, ActorDeLaOperacion actor) {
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
                        .con("tipoDocumentoId", documento.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null))
                        .con("version", version.numero())
                        .con("origen", version.origen().name())
                        .json(),
                "Carga de documento por el empleado bajo solicitud (CU-023)",
                OrigenDelCambio.EMPLEADO_BAJO_SOLICITUD,
                null,
                documento.periodoLaboralId()));
    }

    private void auditarSolicitud(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.SOLICITUD_ATENDIDA,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_habilitacion",
                solicitud.id().orElseThrow().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                null,
                Instantanea.de().con("estado", solicitud.estado().name()).json(),
                "El empleado cargó el documento; la solicitud queda atendida (CU-023)",
                OrigenDelCambio.EMPLEADO_BAJO_SOLICITUD,
                null,
                solicitud.periodoLaboralId()));
    }
}
