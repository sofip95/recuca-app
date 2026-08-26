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
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.CampoModificado;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.PeriodoLaboral;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * CU-008 · Editar información de un empleado.
 *
 * <p>Trazabilidad: RF-EMP-04, RF-EMP-05, RF-USR-01 · RN-01 (cédula inmutable),
 * RN-02 (el empleado no edita directamente), RN-07 (auditoría con valor anterior
 * y nuevo), RN-21 (los derivados se corrigen en su origen).</p>
 *
 * <h2>Quién puede llegar aquí</h2>
 *
 * <p>Solo el administrador (criterio de aceptación 4: «el empleado no puede
 * llegar a esta funcionalidad por ninguna vía»). Cuando la modificación la
 * ejecuta el propio empleado sobre sus datos no aplica este caso de uso sino
 * CU-014, condicionado a una solicitud vigente (FA-02, RN-02). Son dos casos de
 * uso y serán dos clases: fusionarlos en una con un indicador convertiría RN-02
 * en un {@code if}, que es exactamente lo que un olvido desactiva.</p>
 *
 * <p>Por eso el asiento sale siempre con origen {@code ADMINISTRADOR}. CU-014
 * emitirá {@code EMPLEADO_MODIFICADO} con origen
 * {@code EMPLEADO_BAJO_SOLICITUD}, y esa diferencia es el criterio de
 * aceptación 3 de CU-014: la auditoría distingue quién hizo el cambio.</p>
 *
 * <h2>Lo que no se puede tocar</h2>
 *
 * <ul>
 *   <li><b>La cédula</b> (FE-02, RN-01): no es que se rechace, es que no hay por
 *       dónde enviarla. {@link DatosDeLaFicha} no la contiene y {@link Empleado}
 *       no tiene operación que la reemplace.</li>
 *   <li><b>El correo, tras el primer inicio de sesión</b> (FE-01, RF-USR-01). Que
 *       el empleado haya entrado alguna vez lo sabe M01; llega por el puerto
 *       {@link AccesoDelEmpleado}, no consultando su tabla (DEC-066).</li>
 *   <li><b>Área, tipo de contrato y fecha de ingreso</b> (paso 2, RN-21): son
 *       derivados y no tienen columna. Se corrigen en su origen —el cargo, el
 *       contrato vigente y el periodo laboral—.</li>
 * </ul>
 *
 * <h2>Una edición que no cambia nada no genera asiento</h2>
 *
 * <p>Abrir una ficha, no tocar nada y pulsar guardar es frecuente. Un asiento por
 * cada una de esas veces llenaría la bitácora de ruido con valor anterior igual
 * al nuevo, y CU-015 —que existe para responder «quién cambió qué»— se volvería
 * ilegible justo cuando más falta hace, que es cuando hay muchos registros.</p>
 */
public class EditarEmpleado {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final AccesoDelEmpleado acceso;
    private final SeleccionesDeLaFicha selecciones;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public EditarEmpleado(EmpleadoRepositorio empleados,
                          PeriodoLaboralRepositorio periodos,
                          AccesoDelEmpleado acceso,
                          CargoRepositorio cargos,
                          CatalogoParametricoRepositorio catalogos,
                          Auditor auditor,
                          GestorDeTransacciones transacciones,
                          Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.acceso = acceso;
        this.selecciones = new SeleccionesDeLaFicha(cargos, catalogos);
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public Resultado ejecutar(EmpleadoId id, DatosDeLaFicha ficha, ActorDeLaOperacion actor) {
        LocalDate hoy = reloj.hoy();

        return transacciones.enTransaccion(() -> {
            Empleado empleado = empleados.porId(id).orElseThrow(
                    () -> new RecursoNoEncontrado("El empleado no existe."));

            if (!empleado.estaActivo()) {
                // RN-04: la ficha de un retirado se muestra en modo consulta
                // histórica, «sin acciones de edición» (CU-009 FA-01, CU-018
                // criterio 2). Sin esta comprobación, la interfaz sería lo único
                // que lo impide, y una petición construida a mano la evitaría.
                throw new ReglaDeNegocioViolada("EMPLEADO_RETIRADO_NO_EDITABLE",
                        "El empleado está retirado y su ficha es de consulta histórica; "
                        + "para reanudar el vínculo corresponde el reingreso (RN-04, CU-127).");
            }

            selecciones.exigirCoherencia(ficha.datosLaborales(), ficha.perfilSocial(),
                    // Solo se exige que el valor esté activo si la edición lo
                    // cambia. Si no, una ficha que tenía asignado un cargo o un
                    // turno luego desactivado no podría editarse en ningún otro
                    // campo, y RN-19 dice justo lo contrario: quien lo tenía
                    // asignado lo conserva.
                    cambioAlgunaSeleccion(empleado, ficha));

            String habitosAntes = empleado.informacionDeVida().habitosVidaSalud();

            List<CampoModificado> cambios = new ArrayList<>(empleado.editar(
                    ficha.identidad(),
                    ficha.datosMedicos(),
                    ficha.datosLaborales(),
                    ficha.perfilSocial(),
                    ficha.informacionDeVida(),
                    ficha.tallas(),
                    acceso.yaInicioSesionAlgunaVez(id),
                    hoy));

            anadirCambioDeHabitos(cambios, habitosAntes,
                    empleado.informacionDeVida().habitosVidaSalud());

            if (cambios.isEmpty()) {
                return new Resultado(empleado, List.of());
            }

            Empleado guardado = empleados.guardar(empleado);
            auditar(guardado, cambios, actor);
            return new Resultado(guardado, List.copyOf(cambios));
        });
    }

    /**
     * El cambio de los hábitos de vida y salud, detectado fuera del diferencial
     * del agregado.
     *
     * <p>{@code Empleado.comoCampos()} enmascara ese campo, de modo que su
     * diferencial no puede distinguir un texto de otro: los dos valen
     * {@link Empleado#VALOR_NO_REGISTRADO}. La comparación real se hace aquí,
     * sobre los valores en claro, y lo que se audita sigue siendo la máscara. Así
     * la bitácora conserva <b>que</b> el campo cambió —que es lo que RF-EMP-05
     * persigue— sin escribir en claro, y para siempre, un dato de salud que la
     * ficha guarda cifrado.</p>
     */
    private static void anadirCambioDeHabitos(List<CampoModificado> cambios,
                                              String antes, String despues) {
        boolean yaEstaba = cambios.stream()
                .anyMatch(c -> c.codigo().equals("habitos_vida_salud"));
        if (yaEstaba || Objects.equals(antes, despues)) {
            return;    // ya lo detectó el diferencial (nulo ↔ con valor), o no cambió
        }
        cambios.add(new CampoModificado("habitos_vida_salud",
                Empleado.VALOR_NO_REGISTRADO, Empleado.VALOR_NO_REGISTRADO));
    }

    /** Si la edición toca el cargo o alguno de los nueve valores de catálogo. */
    private static boolean cambioAlgunaSeleccion(Empleado actual, DatosDeLaFicha ficha) {
        return !Objects.equals(actual.datosLaborales().cargo(), ficha.datosLaborales().cargo())
                || !Objects.equals(actual.datosLaborales().turno(), ficha.datosLaborales().turno())
                || !Objects.equals(actual.perfilSocial().genero(), ficha.perfilSocial().genero())
                || !Objects.equals(actual.perfilSocial().etnia(), ficha.perfilSocial().etnia())
                || !Objects.equals(actual.perfilSocial().discapacidad(), ficha.perfilSocial().discapacidad())
                || !Objects.equals(actual.perfilSocial().estadoCivil(), ficha.perfilSocial().estadoCivil())
                || !Objects.equals(actual.perfilSocial().tipoVivienda(), ficha.perfilSocial().tipoVivienda())
                || !Objects.equals(actual.perfilSocial().medioTransporte(), ficha.perfilSocial().medioTransporte())
                || !Objects.equals(actual.perfilSocial().nivelEscolaridad(), ficha.perfilSocial().nivelEscolaridad())
                || !Objects.equals(actual.perfilSocial().nivelSisben(), ficha.perfilSocial().nivelSisben());
    }

    /**
     * Un asiento por edición, con <b>solo los campos que cambiaron</b> y sus dos
     * valores (RF-EMP-05, criterio de aceptación 1).
     *
     * <p>Un asiento y no uno por campo: {@code registro_auditoria} no tiene
     * columna «campo» —la referencia a lo modificado son {@code valor_anterior} y
     * {@code valor_nuevo}, ambos {@code jsonb}—, de modo que un asiento por campo
     * repetiría diez veces el actor, el instante y el motivo para describir una
     * sola operación, y CU-015 mostraría diez filas donde ocurrió una cosa.</p>
     *
     * <p>Va {@code periodo_laboral_id} del vínculo vigente: CU-015 FA-01 exige
     * distinguir a qué periodo pertenece cada registro cuando el empleado
     * reingresó (RN-13).</p>
     */
    private void auditar(Empleado empleado, List<CampoModificado> cambios, ActorDeLaOperacion actor) {
        Instantanea antes = Instantanea.de();
        Instantanea despues = Instantanea.de();
        for (CampoModificado c : cambios) {
            antes.con(c.codigo(), c.valorAnterior());
            despues.con(c.codigo(), c.valorNuevo());
        }

        EmpleadoId id = empleado.id().orElseThrow();
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.EMPLEADO_MODIFICADO,
                ResultadoDeLaAccion.EXITOSO,
                "empleado",
                id.valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                id,
                antes.json(),
                despues.json(),
                "Edición de ficha por el administrador: " + cambios.size()
                        + (cambios.size() == 1 ? " campo modificado" : " campos modificados")
                        + " (CU-008)",
                // CU-008 es la vía del ADMINISTRADOR. La del empleado es CU-014 y
                // emitirá EMPLEADO_BAJO_SOLICITUD: la distinción es su criterio
                // de aceptación 3.
                OrigenDelCambio.ADMINISTRADOR,
                null,
                periodos.vigenteDe(id).flatMap(PeriodoLaboral::id).orElse(null)));
    }

    /** Lo modificado, para que la confirmación del paso 7 pueda decir qué cambió. */
    public record Resultado(Empleado empleado, List<CampoModificado> cambios) {

        public boolean huboCambios() {
            return !cambios.isEmpty();
        }
    }
}
