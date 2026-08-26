package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.evento.EmpleadoReintegrado;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.CampoModificado;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.PeriodoLaboral;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * CU-127 · Registrar el reingreso de un empleado.
 *
 * <p>Trazabilidad: RF-EMP-10, RF-USR-12 · RN-01 (la cédula es única: no se crea
 * un registro nuevo, se reactiva el existente), RN-07, RN-11, RN-13 (ficha activa
 * desde cero; el periodo anterior se archiva, no se arrastra), RN-19 (el periodo
 * archivado se conserva indefinidamente) · DEC-076.</p>
 *
 * <h2>El reingreso no crea un empleado nuevo</h2>
 *
 * <p>Es el criterio de aceptación 1 y se sigue de RN-01: la cédula es única, de
 * modo que una segunda ficha para la misma persona sería imposible además de
 * indeseable. Lo que nace es el <b>vínculo</b>, no la persona. De ahí que el
 * evento lleve el mismo {@code empleadoId} de siempre y un
 * {@code periodoLaboralId} distinto.</p>
 *
 * <h2>Qué significa «ficha activa desde cero» (RN-13)</h2>
 *
 * <p>No que se borre nada —RN-19 lo prohíbe— sino que lo que colgaba del vínculo
 * anterior deja de mostrarse en la ficha activa y pasa a la consulta histórica
 * (CU-018). Eso ya funciona: {@code CU-009} separa el periodo vigente de los
 * cerrados, y todo lo que M03, M04, M05 y M09 construyan colgará de un
 * {@code periodo_laboral_id} concreto. <b>El archivado no exige mover ni copiar
 * nada</b>: es la consecuencia de que el periodo anterior esté cerrado. Es lo que
 * el criterio C7 del modelo de datos llama «hacer barato el archivado».</p>
 *
 * <h2>Una regla que la base NO hace cumplir</h2>
 *
 * <p>{@code ck_periodo_fechas} comprueba que dentro de <b>una</b> fila la fecha de
 * retiro no preceda a la de ingreso. Nada impide que el vínculo n.º 2 empiece
 * <b>antes</b> de que terminara el n.º 1: son dos filas distintas y ninguna
 * restricción las relaciona. Un reingreso fechado hacia atrás produciría dos
 * periodos solapados, y a partir de ahí ningún documento ni contrato sabría a
 * cuál pertenece. Se comprueba aquí, y queda escrito para que nadie dé por hecho
 * que el motor lo cubre.</p>
 *
 * <h2>Lo que el reingreso NO devuelve</h2>
 *
 * <p>El paso 6 —«genera desde cero las obligaciones documentales que exige el
 * cargo»— es de M03 y llegará por el evento. Y el correo <b>no</b> es editable si
 * la persona ya había iniciado sesión: es la identidad de acceso de la cuenta que
 * este mismo caso de uso está a punto de rehabilitar, y cambiarlo la dejaría
 * apuntando a un identificador que ya no existe (RF-USR-01, DEC-017).</p>
 */
public class RegistrarReingreso {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final AccesoDelEmpleado acceso;
    private final SeleccionesDeLaFicha selecciones;
    private final PublicadorDeEventos eventos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public RegistrarReingreso(EmpleadoRepositorio empleados,
                              PeriodoLaboralRepositorio periodos,
                              AccesoDelEmpleado acceso,
                              CargoRepositorio cargos,
                              CatalogoParametricoRepositorio catalogos,
                              PublicadorDeEventos eventos,
                              Auditor auditor,
                              GestorDeTransacciones transacciones,
                              Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.acceso = acceso;
        this.selecciones = new SeleccionesDeLaFicha(cargos, catalogos);
        this.eventos = eventos;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /**
     * CU-127 pasos 3 a 9.
     *
     * @param ficha los datos del Anexo D actualizados (paso 3). Es obligatoria:
     *        una persona que vuelve después de un tiempo casi siempre cambió de
     *        teléfono, de EPS o de cargo, y reingresar con la ficha de hace tres
     *        años produciría un contacto de emergencia que ya no responde
     * @param fechaDeReingreso día en que empieza el vínculo nuevo. Nulo significa hoy
     */
    public Resultado ejecutar(EmpleadoId id,
                              DatosDeLaFicha ficha,
                              LocalDate fechaDeReingreso,
                              ActorDeLaOperacion actor) {
        Instant ahora = reloj.ahora();
        LocalDate hoy = reloj.hoy();
        LocalDate inicio = fechaDeReingreso == null ? hoy : fechaDeReingreso;

        return transacciones.enTransaccion(() -> {
            Empleado empleado = empleados.porId(id).orElseThrow(
                    () -> new RecursoNoEncontrado("El empleado no existe."));

            // Paso 2 y FE-01. Lo comprueba el agregado: reintegrar a alguien que
            // ya está activo abriría un segundo vínculo vigente, que es justo lo
            // que uq_periodo_uno_vigente rechazaría después, con un mensaje mucho
            // peor.
            empleado.reintegrar();

            List<PeriodoLaboral> anteriores = periodos.de(id);
            exigirQueElVinculoNuevoEmpieceDespues(anteriores, inicio);

            selecciones.exigirCoherencia(ficha.datosLaborales(), ficha.perfilSocial(), true);

            // Paso 3. Se reutiliza la edición del agregado en vez de reescribirla:
            // las mismas validaciones y el mismo diferencial que CU-008, de modo
            // que un campo añadido al Anexo D no haya que acordarse de tratarlo
            // aquí también.
            List<CampoModificado> cambios = empleado.editar(
                    ficha.identidad(), ficha.datosMedicos(), ficha.datosLaborales(),
                    ficha.perfilSocial(), ficha.informacionDeVida(), ficha.tallas(),
                    acceso.yaInicioSesionAlgunaVez(id), hoy);

            empleados.guardar(empleado);

            // Paso 5 · el vínculo siguiente, vacío. El anterior YA está cerrado:
            // lo cerró CU-017 al registrar el retiro, y por eso este caso de uso
            // no emite PeriodoLaboralCerrado (DEC-076 corrigió aquí lo que
            // Arquitectura.md §4 atribuía a CU-127).
            int numero = siguienteNumeroDeVinculo(anteriores);
            PeriodoLaboral nuevo = periodos.guardar(PeriodoLaboral.abrir(id, numero, inicio), id);

            // Paso 7. El empleado ya está guardado como ACTIVO, y eso importa: el
            // suscriptor de M01 comprueba el estado antes de rehabilitar la cuenta
            // (RN-11), y lee la misma transacción. Publicar antes de guardar
            // haría que viera al empleado todavía retirado y se negara.
            eventos.publicar(new EmpleadoReintegrado(
                    id, nuevo.id().orElseThrow(), numero, inicio, ahora));

            auditar(empleado, nuevo, inicio, cambios, actor);

            return new Resultado(empleado, nuevo, cambios, OBLIGACIONES_PENDIENTES);
        });
    }

    /**
     * El vínculo nuevo no puede empezar antes de que terminara el anterior.
     *
     * <p>Dos periodos solapados dejarían sin respuesta la pregunta «¿a qué vínculo
     * pertenece este documento?», que es la única razón por la que el periodo
     * laboral existe como entidad.</p>
     */
    private static void exigirQueElVinculoNuevoEmpieceDespues(List<PeriodoLaboral> anteriores,
                                                              LocalDate inicio) {
        anteriores.stream()
                .flatMap(p -> p.fechaRetiro().stream())
                .max(Comparator.naturalOrder())
                .ifPresent(ultimoRetiro -> {
                    if (inicio.isBefore(ultimoRetiro)) {
                        throw new ReglaDeNegocioViolada("REINGRESO_ANTERIOR_AL_RETIRO",
                                "El reingreso no puede ser anterior al retiro del vínculo previo, "
                                + "que terminó el " + ultimoRetiro + " (RN-13).");
                    }
                });
    }

    private static int siguienteNumeroDeVinculo(List<PeriodoLaboral> anteriores) {
        return anteriores.stream()
                .mapToInt(PeriodoLaboral::numeroVinculo)
                .max()
                .orElse(0) + 1;
    }

    /**
     * Asiento de reingreso, con los campos de la ficha que cambiaron.
     *
     * <p><b>Un asiento y no dos.</b> El reingreso actualiza datos, de modo que
     * podría emitir además un {@code EMPLEADO_MODIFICADO}; no lo hace porque
     * fueron una sola operación del administrador y dos asientos con el mismo
     * instante y el mismo actor obligarían a quien lea CU-015 a deducir que
     * describen lo mismo. Los campos modificados viajan dentro de este.</p>
     */
    private void auditar(Empleado empleado, PeriodoLaboral nuevo, LocalDate inicio,
                         List<CampoModificado> cambios, ActorDeLaOperacion actor) {
        Instantanea antes = Instantanea.de().con("estado", "RETIRADO");
        Instantanea despues = Instantanea.de()
                .con("estado", empleado.estado().name())
                .con("numero_vinculo", nuevo.numeroVinculo())
                .con("fecha_reingreso", inicio.toString())
                .con("campos_actualizados", cambios.size());
        for (CampoModificado c : cambios) {
            antes.con(c.codigo(), c.valorAnterior());
            despues.con(c.codigo(), c.valorNuevo());
        }

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.EMPLEADO_REINTEGRADO,
                ResultadoDeLaAccion.EXITOSO,
                "empleado",
                empleado.id().map(EmpleadoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                empleado.id().orElse(null),
                antes.json(),
                despues.json(),
                "Reingreso con apertura del vínculo n.º " + nuevo.numeroVinculo()
                        + " el " + inicio + " (CU-127)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                // El vínculo NUEVO, no el archivado: este asiento pertenece a la
                // etapa que empieza (CU-015 FA-01, RN-13).
                nuevo.id().orElse(null)));
    }

    /** Lo que el paso 6 exige y todavía no existe. */
    private static final List<String> OBLIGACIONES_PENDIENTES = List.of(
            "obligaciones documentales del cargo, desde cero (M03, RF-EMP-10)");

    /** CU-127 paso 9 · qué quedó abierto y qué documentación debe cargarse. */
    public record Resultado(Empleado empleado,
                            PeriodoLaboral vinculoNuevo,
                            List<CampoModificado> camposActualizados,
                            List<String> obligacionesPendientesDeConstruir) {}
}
