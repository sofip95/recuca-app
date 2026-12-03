package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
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
 * CU-011 · Generar solicitud de actualización de datos.
 *
 * <p>Trazabilidad: RF-EMP-04 · RN-02 (sin solicitud, el empleado no edita nada),
 * RN-07, RN-11 (solo empleados activos).</p>
 *
 * <h2>Qué hace exactamente</h2>
 *
 * <p>Habilita al empleado sobre unos campos concretos, y nada más: no cambia
 * ningún dato de la ficha. La solicitud nace vigente porque quien la crea es
 * quien autoriza, de modo que el empleado puede editar desde el instante
 * siguiente sin que nadie más intervenga (paso 4).</p>
 *
 * <h2>Las dos precondiciones, y por qué se comprueban aquí</h2>
 *
 * <ul>
 *   <li><b>El empleado está activo</b> (RN-11). Un retirado no tiene por qué
 *       poder editar nada: su ficha es de consulta histórica (RN-04), y RN-14
 *       cancela precisamente estas solicitudes al registrar el retiro. Habilitar
 *       a un retirado crearía una solicitud que el propio sistema tendría que
 *       cancelar acto seguido.</li>
 *   <li><b>El empleado tiene cuenta.</b> La solicitud habilita a una persona a
 *       entrar y corregir sus datos; sin cuenta no hay sesión desde la que
 *       hacerlo, y la solicitud quedaría vigente hasta que alguien la cancelara,
 *       sin que nadie pudiera atenderla. Que tenga cuenta o no lo sabe M01, y
 *       llega por el puerto diminuto de DEC-066.</li>
 * </ul>
 *
 * <h2>Paso 5, completo desde DEC-164</h2>
 *
 * <p>«Registra en la auditoría y notifica al empleado». Hasta M14 lo segundo
 * quedaba fuera del sistema —una notificación fingida habría hecho creer al
 * administrador que el empleado ya sabía que podía corregir sus datos—; con
 * M14 construido, {@link NotificadorDeSolicitudes#habilitacionConcedida}
 * encamina el aviso de verdad.</p>
 */
public class GenerarSolicitudDeActualizacion {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final SolicitudRepositorio solicitudes;
    private final AccesoDelEmpleado acceso;
    private final CamposHabilitables campos;
    private final NotificadorDeSolicitudes notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public GenerarSolicitudDeActualizacion(EmpleadoRepositorio empleados,
                                           PeriodoLaboralRepositorio periodos,
                                           SolicitudRepositorio solicitudes,
                                           AccesoDelEmpleado acceso,
                                           CamposHabilitables campos,
                                           NotificadorDeSolicitudes notificador,
                                           Auditor auditor,
                                           GestorDeTransacciones transacciones,
                                           Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.solicitudes = solicitudes;
        this.acceso = acceso;
        this.campos = campos;
        this.notificador = notificador;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Paso 2 · los campos que el catálogo declara habilitables (RF-EMP-14). */
    public List<CampoDelEmpleado> camposHabilitables() {
        return campos.disponibles();
    }

    public SolicitudDeActualizacion ejecutar(EmpleadoId empleadoId,
                                             Collection<String> codigosDeCampo,
                                             String observacion,
                                             ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Empleado empleado = empleados.porId(empleadoId).orElseThrow(
                    () -> new RecursoNoEncontrado("El empleado no existe."));

            if (!empleado.estaActivo()) {
                throw new ReglaDeNegocioViolada("EMPLEADO_RETIRADO",
                        "El empleado está retirado y su ficha es de consulta histórica: no "
                        + "procede habilitarlo para actualizar datos (RN-04, RN-11, RN-14).");
            }
            if (acceso.resumenDe(empleadoId).isEmpty()) {
                throw new ReglaDeNegocioViolada("EMPLEADO_SIN_CUENTA",
                        "El empleado no tiene cuenta de acceso, de modo que no podría entrar a "
                        + "corregir sus datos. Corresponde crearle la cuenta primero (CU-003).");
            }

            Set<String> pedidos = campos.exigirHabilitables(codigosDeCampo);
            campos.exigirQueNoHayaOtraEnCurso(empleadoId, pedidos);

            PeriodoLaboralId periodo = periodos.vigenteDe(empleadoId)
                    .flatMap(PeriodoLaboral::id)
                    .orElseThrow(() -> new ReglaDeNegocioViolada("SIN_VINCULO_VIGENTE",
                            "El empleado está activo pero no tiene vínculo vigente; la solicitud "
                            + "pertenece a un periodo laboral y no puede crearse sin él (criterio C7)."));

            SolicitudDeActualizacion creada = solicitudes.guardar(
                    SolicitudDeActualizacion.generadaPorElAdministrador(
                            empleadoId, periodo, pedidos, observacion, reloj.ahora()));

            auditar(creada, actor);
            notificador.habilitacionConcedida(creada, actor);
            return creada;
        });
    }

    /**
     * Un asiento por solicitud, con los campos habilitados en {@code valor_nuevo}.
     *
     * <p>{@code valor_anterior} va vacío porque no había nada antes: la solicitud
     * se crea, no se modifica. Y va {@code registrarConLaOperacion} porque es un
     * hecho consumado dentro de la transacción: si la inserción se retrocediera,
     * un asiento que afirmara que la solicitud existe sería falso (DEC-084).</p>
     *
     * <p>El origen es {@code ADMINISTRADOR}: lo ejecutó él. La columna existe para
     * distinguir quién cambió la ficha (CU-014 criterio 3), y aquí sirve para lo
     * mismo un paso antes —quién abrió la puerta—.</p>
     */
    private void auditar(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor) {
        Instantanea detalle = Instantanea.de()
                .con("campos", String.join(", ", solicitud.campos()))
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
                "El administrador habilitó al empleado sobre " + solicitud.campos().size()
                        + (solicitud.campos().size() == 1 ? " campo" : " campos") + " (CU-011)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                solicitud.periodoLaboralId()));
    }
}
