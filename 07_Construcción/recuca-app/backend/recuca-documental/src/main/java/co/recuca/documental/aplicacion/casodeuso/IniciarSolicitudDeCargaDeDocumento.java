package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.NotificadorDeSolicitudesDeCarga;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;

/**
 * CU-024 · Iniciar solicitud de carga de documento propio.
 *
 * <p>Trazabilidad: RF-DOC-04 · RN-05, RN-07.</p>
 *
 * <h2>Crear la solicitud no habilita nada</h2>
 *
 * <p>Criterio de aceptación 1: nace {@link
 * co.recuca.documental.dominio.EstadoDeSolicitud#PENDIENTE_DE_APROBACION} y no
 * habilita ninguna carga hasta que el administrador la apruebe en CU-025. La
 * base lo respalda: {@code ck_solicitud_origen_estado} solo admite ese estado
 * cuando el origen es el empleado.</p>
 *
 * <p>El empleado sale de la sesión, no del cuerpo de la petición (mismo
 * principio que CU-012 de M02, DEC-089): no hay parámetro que manipular para
 * pedir una solicitud a nombre de otra persona.</p>
 */
public class IniciarSolicitudDeCargaDeDocumento {

    private final SolicitudDeCargaRepositorio solicitudes;
    private final TipoDocumentoRepositorio tipos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final SolicitudesDeCargaEnCurso enCurso;
    private final NotificadorDeSolicitudesDeCarga notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public IniciarSolicitudDeCargaDeDocumento(SolicitudDeCargaRepositorio solicitudes, TipoDocumentoRepositorio tipos,
                                              PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                              NotificadorDeSolicitudesDeCarga notificador, Auditor auditor,
                                              GestorDeTransacciones transacciones, Reloj reloj) {
        this.solicitudes = solicitudes;
        this.tipos = tipos;
        this.periodoVigente = periodoVigente;
        this.enCurso = new SolicitudesDeCargaEnCurso(solicitudes);
        this.notificador = notificador;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /**
     * {@code tipoDocumentoId} nulo pide «Otro» (V23): en ese caso
     * {@code nombreDocumento} es obligatorio, y viceversa.
     */
    public SolicitudDeCargaDeDocumento ejecutar(EmpleadoId empleadoDeLaSesion, TipoDocumentoId tipoDocumentoId,
                                                String nombreDocumento, String motivo, ActorDeLaOperacion actor) {
        // Ambos a la vez es tan incoherente como ninguno: ver el mismo
        // razonamiento en GenerarSolicitudDeCargaDeDocumento (CU-022).
        if (tipoDocumentoId != null && nombreDocumento != null && !nombreDocumento.isBlank()) {
            throw new ReglaDeNegocioViolada("TIPO_DE_DOCUMENTO_INCOHERENTE",
                    "La solicitud debe tener exactamente uno: un tipo del catálogo, o un nombre libre de «Otro» "
                    + "(CU-024 FA-04, V23).");
        }
        return transacciones.enTransaccion(() -> {
            // No debería llegar aquí retirado (el retiro cierra la sesión), pero
            // "no debería" no es "no puede": mismo criterio defensivo que
            // IniciarSolicitudDeActualizacion en M02.
            PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoDeLaSesion).orElseThrow(
                    () -> new ReglaDeNegocioViolada("EMPLEADO_RETIRADO",
                            "El vínculo del empleado está terminado y no admite solicitudes (RN-14)."));

            SolicitudDeCargaDeDocumento nueva;
            if (tipoDocumentoId != null) {
                if (tipos.porId(tipoDocumentoId).isEmpty()) {
                    throw new RecursoNoEncontrado("El tipo de documento no existe.");
                }
                enCurso.exigirQueNoHayaOtraEnCurso(empleadoDeLaSesion, tipoDocumentoId);
                nueva = SolicitudDeCargaDeDocumento.iniciadaPorElEmpleado(
                        empleadoDeLaSesion, periodoLaboralId, tipoDocumentoId, motivo, reloj.ahora());
            } else {
                nueva = SolicitudDeCargaDeDocumento.iniciadaPorElEmpleadoOtro(
                        empleadoDeLaSesion, periodoLaboralId, nombreDocumento, motivo, reloj.ahora());
            }

            SolicitudDeCargaDeDocumento creada = solicitudes.guardar(nueva);

            auditar(creada, actor);
            notificador.pendienteDeAprobacion(creada, actor);
            return creada;
        });
    }

    /**
     * Sin {@code origen_cambio}, mismo motivo que {@code
     * IniciarSolicitudDeActualizacion}: el empleado está pidiendo que se le
     * conceda una solicitud, no actuando bajo una ya concedida.
     */
    private void auditar(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor) {
        Instantanea detalle = Instantanea.de()
                .con("tipoDocumentoId", solicitud.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null))
                .con("nombreDocumento", solicitud.nombreDocumento().orElse(null))
                .con("estado", solicitud.estado().name());
        solicitud.motivoEmpleado().ifPresent(m -> detalle.con("motivo_empleado", m));

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.SOLICITUD_CREADA,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_habilitacion",
                solicitud.id().orElseThrow().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                null,
                detalle.json(),
                "El empleado pidió autorización para cargar un documento; queda pendiente de aprobación (CU-024)",
                null,
                null,
                solicitud.periodoLaboralId()));
    }
}
