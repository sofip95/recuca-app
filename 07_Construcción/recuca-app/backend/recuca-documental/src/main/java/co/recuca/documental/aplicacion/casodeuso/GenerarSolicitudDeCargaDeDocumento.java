package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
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
 * CU-022 · Solicitar actualización (carga) de un documento.
 *
 * <p>Trazabilidad: RF-DOC-04 · RN-05 (sin solicitud el empleado no carga
 * nada), RN-07, RN-11.</p>
 *
 * <p>Habilita al empleado sobre un único tipo de documento, y nada más: no
 * carga ningún archivo. La solicitud nace vigente porque quien la crea es
 * quien autoriza (paso 4).</p>
 *
 * <p>La notificación al empleado (RF-NOT-02) la encamina {@link
 * NotificadorDeSolicitudesDeCarga#habilitacionConcedida} desde M14 (DEC-164),
 * mismo criterio que {@code GenerarSolicitudDeActualizacion} en M02.</p>
 */
public class GenerarSolicitudDeCargaDeDocumento {

    private final SolicitudDeCargaRepositorio solicitudes;
    private final TipoDocumentoRepositorio tipos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final SolicitudesDeCargaEnCurso enCurso;
    private final NotificadorDeSolicitudesDeCarga notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public GenerarSolicitudDeCargaDeDocumento(SolicitudDeCargaRepositorio solicitudes, TipoDocumentoRepositorio tipos,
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
     * {@code nombreDocumento} es obligatorio, y viceversa — exactamente uno
     * de los dos, lo exige también el dominio (ver {@code
     * SolicitudDeCargaDeDocumento}).
     */
    public SolicitudDeCargaDeDocumento ejecutar(EmpleadoId empleadoId, TipoDocumentoId tipoDocumentoId,
                                                String nombreDocumento, String observacion,
                                                ActorDeLaOperacion actor) {
        // Ambos a la vez es tan incoherente como ninguno: no basta con que el
        // dominio lo rechace cuando faltan los dos, porque esta rama nunca
        // llega a construirlo con ambos —tomaría el camino del catálogo y
        // descartaría nombreDocumento en silencio (hallazgo de revisión).
        if (tipoDocumentoId != null && nombreDocumento != null && !nombreDocumento.isBlank()) {
            throw new ReglaDeNegocioViolada("TIPO_DE_DOCUMENTO_INCOHERENTE",
                    "La solicitud debe tener exactamente uno: un tipo del catálogo, o un nombre libre de «Otro» "
                    + "(CU-022 FA-04, V23).");
        }
        return transacciones.enTransaccion(() -> {
            PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoId).orElseThrow(
                    () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                            "El empleado está retirado; no procede habilitarlo para cargar documentos (RN-11)."));

            SolicitudDeCargaDeDocumento nueva;
            if (tipoDocumentoId != null) {
                if (tipos.porId(tipoDocumentoId).isEmpty()) {
                    throw new RecursoNoEncontrado("El tipo de documento no existe.");
                }
                enCurso.exigirQueNoHayaOtraEnCurso(empleadoId, tipoDocumentoId);
                nueva = SolicitudDeCargaDeDocumento.generadaPorElAdministrador(
                        empleadoId, periodoLaboralId, tipoDocumentoId, observacion, reloj.ahora());
            } else {
                nueva = SolicitudDeCargaDeDocumento.generadaPorElAdministradorOtro(
                        empleadoId, periodoLaboralId, nombreDocumento, observacion, reloj.ahora());
            }

            SolicitudDeCargaDeDocumento creada = solicitudes.guardar(nueva);

            auditar(creada, actor);
            notificador.habilitacionConcedida(creada, actor);
            return creada;
        });
    }

    private void auditar(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor) {
        Instantanea detalle = Instantanea.de()
                .con("tipoDocumentoId", solicitud.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null))
                .con("nombreDocumento", solicitud.nombreDocumento().orElse(null))
                .con("estado", solicitud.estado().name());
        solicitud.observacion().ifPresent(o -> detalle.con("observacion", o));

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
                "El administrador habilitó al empleado a cargar un documento (CU-022)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                solicitud.periodoLaboralId()));
    }
}
