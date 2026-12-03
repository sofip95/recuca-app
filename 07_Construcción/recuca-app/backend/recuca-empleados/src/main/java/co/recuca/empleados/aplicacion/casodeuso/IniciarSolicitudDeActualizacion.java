package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.NotificadorDeSolicitudes;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.dominio.CampoDelEmpleado;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.PeriodoLaboral;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * CU-012 · Iniciar solicitud de actualización de datos propios.
 *
 * <p>Trazabilidad: RF-EMP-04 · RN-02, RN-07.</p>
 *
 * <h2>Crear la solicitud no habilita nada</h2>
 *
 * <p>Es el criterio de aceptación 1, y es la razón de que este caso de uso exista
 * separado de CU-011: la del empleado nace {@code PENDIENTE_DE_APROBACION} y no
 * habilita ninguna edición hasta que el administrador la apruebe en CU-013. Si
 * naciera vigente, RN-02 quedaría anulada por la vía de que cualquiera podría
 * autorizarse a sí mismo, y la regla dice literalmente lo contrario.</p>
 *
 * <p>La base lo respalda: {@code ck_solicitud_origen_estado} solo admite el
 * estado pendiente cuando el origen es el empleado, de modo que ni un error de
 * programación podría crear aquí una solicitud vigente.</p>
 *
 * <h2>El empleado sale de la sesión, no del cuerpo de la petición</h2>
 *
 * <p>Igual que en CU-010: no hay parámetro que manipular para pedir una solicitud
 * a nombre de otra persona, porque el identificador no viaja (DEC-089). La
 * petición que habría que rechazar no existe.</p>
 *
 * <h2>El motivo es obligatorio</h2>
 *
 * <p>Paso 3: «indica los campos, describe el motivo y confirma». No es
 * formalismo: en CU-013 el administrador decide con este texto y la lista de
 * campos delante, y nada más. Una solicitud sin motivo lo obliga a preguntar por
 * fuera del sistema o a aprobar a ciegas.</p>
 */
public class IniciarSolicitudDeActualizacion {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final SolicitudRepositorio solicitudes;
    private final CamposHabilitables campos;
    private final NotificadorDeSolicitudes notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public IniciarSolicitudDeActualizacion(EmpleadoRepositorio empleados,
                                           PeriodoLaboralRepositorio periodos,
                                           SolicitudRepositorio solicitudes,
                                           CamposHabilitables campos,
                                           NotificadorDeSolicitudes notificador,
                                           Auditor auditor,
                                           GestorDeTransacciones transacciones,
                                           Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.solicitudes = solicitudes;
        this.campos = campos;
        this.notificador = notificador;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Paso 2 · los campos sobre los que el empleado puede pedir cambio. */
    public List<CampoDelEmpleado> camposSolicitables() {
        return campos.disponibles();
    }

    public SolicitudDeActualizacion ejecutar(EmpleadoId empleadoDeLaSesion,
                                             Collection<String> codigosDeCampo,
                                             String motivo,
                                             ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Empleado empleado = empleados.porId(empleadoDeLaSesion).orElseThrow(
                    () -> new RecursoNoEncontrado("El empleado no existe."));

            if (!empleado.estaActivo()) {
                // No debería llegar aquí: al retirar a alguien se deshabilita su
                // cuenta y se cierran sus sesiones en la misma transacción
                // (CU-017, CU-004). La comprobación queda porque «no debería
                // llegar» no es lo mismo que «no puede llegar», y el coste de
                // equivocarse es una solicitud sobre un vínculo terminado.
                throw new ReglaDeNegocioViolada("EMPLEADO_RETIRADO",
                        "El vínculo del empleado está terminado y no admite solicitudes (RN-14).");
            }

            Set<String> pedidos = campos.exigirHabilitables(codigosDeCampo);
            campos.exigirQueNoHayaOtraEnCurso(empleadoDeLaSesion, pedidos);

            PeriodoLaboralId periodo = periodos.vigenteDe(empleadoDeLaSesion)
                    .flatMap(PeriodoLaboral::id)
                    .orElseThrow(() -> new ReglaDeNegocioViolada("SIN_VINCULO_VIGENTE",
                            "El empleado está activo pero no tiene vínculo vigente (criterio C7)."));

            SolicitudDeActualizacion creada = solicitudes.guardar(
                    SolicitudDeActualizacion.iniciadaPorElEmpleado(
                            empleadoDeLaSesion, periodo, pedidos, motivo, reloj.ahora()));

            auditar(creada, actor);
            notificador.pendienteDeAprobacion(creada, actor);
            return creada;
        });
    }

    /**
     * El asiento va sin {@code origen_cambio}, y es deliberado.
     *
     * <p>La columna admite {@code ADMINISTRADOR}, {@code EMPLEADO_BAJO_SOLICITUD}
     * y {@code SISTEMA}. Ninguno describe esto: el empleado actúa, pero no bajo
     * una solicitud —está pidiendo que se le conceda una—, y escribir
     * {@code EMPLEADO_BAJO_SOLICITUD} haría que la bitácora afirmara que ya
     * estaba habilitado cuando es justo lo contrario. Quién lo hizo consta de
     * todos modos: {@code rol_actor} vale {@code EMPLEADO}, y
     * {@code ck_auditoria_rol} lo admite.</p>
     *
     * <p>Dejar la columna nula es exactamente lo que su restricción permite
     * ({@code origen_cambio IS NULL OR …}). Añadir un cuarto valor exigiría una
     * migración y una decisión registrada; queda anotado como cuestión abierta en
     * el LEEME del código, no resuelto de paso aquí.</p>
     */
    private void auditar(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor) {
        Instantanea detalle = Instantanea.de()
                .con("campos", String.join(", ", solicitud.campos()))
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
                "El empleado pidió autorización para corregir " + solicitud.campos().size()
                        + (solicitud.campos().size() == 1 ? " campo" : " campos")
                        + "; queda pendiente de aprobación (CU-012)",
                null,
                null,
                solicitud.periodoLaboralId()));
    }
}
