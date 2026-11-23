package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.PeriodoLaboral;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * CU-009 · Consultar la ficha completa de un empleado, y <b>CU-010</b> ·
 * Consultar la información propia.
 *
 * <p>Trazabilidad: RF-EMP-03, RF-EMP-06, RF-EMP-08 · RN-04 (los retirados solo
 * por consulta histórica), RN-09 (alcance de lo que el empleado ve de sí mismo),
 * RN-13 (los periodos anteriores no se mezclan con el vigente), RN-21 (los cuatro
 * derivados se muestran y no se almacenan).</p>
 *
 * <h2>Dos operaciones, y la diferencia no es cosmética</h2>
 *
 * <p>{@link #completa} la ejecuta el administrador sobre <b>un empleado</b>;
 * {@link #propia} la ejecuta el empleado sobre <b>sí mismo</b>. La segunda no
 * recibe un identificador cualquiera sino el de la sesión de quien pregunta, y esa
 * es la implementación entera de CU-010 FE-01: no hay ningún parámetro que
 * manipular para apuntar a otra persona, de modo que el criterio de aceptación 3
 * —«una petición manipulada que apunte a otro empleado es rechazada en el
 * servidor, no solo ocultada en la interfaz»— se cumple porque no existe la
 * petición que habría que rechazar.</p>
 *
 * <p>Un empleado que pruebe la ruta de administrador recibe un 403 y el intento
 * queda auditado como {@code ACCESO_NO_AUTORIZADO_RECHAZADO}, que es lo que
 * RN-07 pide de FE-01.</p>
 *
 * <h2>Qué NO devuelve la ficha propia (RN-09)</h2>
 *
 * <p>Ni historial de asistencia, ni saldo de días de vacaciones, ni evaluaciones
 * médicas, ni dato alguno de otros empleados. Tampoco los periodos laborales
 * anteriores ni el estado de su cuenta: CU-010 paso 2 dice «únicamente los datos
 * con los que fue registrado y sus propios documentos». Ninguno de esos bloques
 * existe todavía —son M05, M07, M09 y M03—, pero la restricción se escribe ahora
 * y no cuando existan: una omisión que hoy es casual y mañana intencional es una
 * que alguien acabará rellenando sin leer RN-09.</p>
 *
 * <h2>Sin auditoría, igual que la búsqueda</h2>
 *
 * <p>El Anexo H no tiene literal para «ficha consultada» y no se inventa
 * (DEC-073). La lectura que sí se audita es CU-019, donde la información sale del
 * sistema en un archivo.</p>
 */
public class ConsultarFichaDeEmpleado {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final ConsultaDeEmpleados consultas;
    private final AccesoDelEmpleado acceso;
    private final Reloj reloj;

    public ConsultarFichaDeEmpleado(EmpleadoRepositorio empleados,
                                    PeriodoLaboralRepositorio periodos,
                                    ConsultaDeEmpleados consultas,
                                    AccesoDelEmpleado acceso,
                                    Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.consultas = consultas;
        this.acceso = acceso;
        this.reloj = reloj;
    }

    /** CU-009 · la ficha completa, para el administrador. */
    public Ficha completa(EmpleadoId id) {
        Empleado empleado = exigirQueExista(id);
        List<PeriodoLaboral> todos = periodos.de(id);

        return new Ficha(
                empleado,
                empleado.edadEn(reloj.hoy()),
                consultas.derivadosDe(id).orElse(null),
                todos.stream().filter(PeriodoLaboral::estaVigente).findFirst().orElse(null),
                // RN-13 y criterio de aceptación 3: los cerrados van en su propia
                // lista, no mezclados con el vigente. Si vinieran en una sola,
                // cualquier pantalla que iterase mostraría el documento de un
                // vínculo terminado como si fuera del actual.
                todos.stream().filter(p -> !p.estaVigente()).toList(),
                acceso.resumenDe(id).orElse(null),
                BLOQUES_PENDIENTES);
    }

    /** CU-010 · lo que el empleado ve de sí mismo, y nada más (RN-09). */
    public FichaPropia propia(EmpleadoId elDeLaSesion) {
        Empleado empleado = exigirQueExista(elDeLaSesion);
        ConsultaDeEmpleados.Derivados derivados = consultas.derivadosDe(elDeLaSesion).orElse(null);

        return new FichaPropia(
                empleado,
                empleado.edadEn(reloj.hoy()),
                derivados == null ? null : derivados.cargo(),
                derivados == null ? null : derivados.areaDependencia(),
                derivados == null ? null : derivados.fechaIngreso());
    }

    private Empleado exigirQueExista(EmpleadoId id) {
        // CU-009 FE-01. Un 404 y no una ficha vacía: distinguir «no existe» de «no
        // tiene datos» es lo que evita que la interfaz muestre una ficha en blanco
        // como si fuera una persona real.
        return empleados.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("El empleado no existe."));
    }

    /**
     * Los bloques que CU-009 paso 3 enumera y que todavía no existen.
     *
     * <p>Viajan en la respuesta en lugar de omitirse en silencio. La diferencia
     * importa: una ficha que no menciona los contratos se lee como «este empleado
     * no tiene contratos», que es una afirmación falsa. Esta lista dice lo que es
     * cierto —que el módulo no está construido— y cada entrada desaparecerá cuando
     * el suyo lo esté.</p>
     *
     * <p><b>La última dice además que no llegará en este ciclo</b> (DEC-097). Los
     * dos primeros módulos están comprometidos y aparecerán; M09 quedó aplazado, y
     * un «pendiente» sin más haría esperar indefinidamente un bloque que nadie va a
     * construir ahora. La interfaz puede usar esa distinción para no anunciar una
     * pestaña que no va a existir.</p>
     *
     * <p><b>«documentos (M03)», «contratos (M04)» y «novedades (M05)» ya no
     * están aquí.</b> CU-021 y CU-026 a CU-029 construyeron el bloque de
     * documentos; CU-031, CU-032, CU-033 y CU-038 construyeron el de
     * contratos (M04 simplificado, DEC-097 — generar el documento desde
     * plantilla y enviarlo a firma, CU-034 a CU-036, siguen fuera de
     * alcance, pero eso no es un bloque que la ficha anuncie: es una acción
     * que sencillamente no existe todavía dentro del bloque de contratos ya
     * construido); CU-039 a CU-054 construyeron el de novedades y tiempos
     * (DEC-166). Dejarlos en esta lista habría hecho que la ficha mostrara a
     * la vez la sección real y un marcador de «pendiente de construir» que
     * ya no es cierto.</p>
     *
     * <p><b>Desde DEC-205 la lista está vacía:</b> «capacitaciones (M09)»
     * salió al construirse el módulo; la ficha muestra ahora su tarjeta real
     * con el histórico de capacitaciones del empleado (CU-078 FA-01). El campo
     * se conserva en la respuesta por si otro bloque vuelve a quedar
     * pendiente.</p>
     */
    private static final List<String> BLOQUES_PENDIENTES = List.of();

    /**
     * CU-009 · la ficha del administrador.
     *
     * @param periodoVigente nulo solo en un empleado retirado: CU-007 abre el
     *        vínculo n.º 1 con la ficha (DEC-076) y CU-017 lo cierra al retirar
     * @param cuenta nula si el empleado no tiene cuenta de acceso, que es un
     *        estado válido y frecuente (DEC-017)
     */
    public record Ficha(Empleado empleado,
                        int edad,
                        ConsultaDeEmpleados.Derivados derivados,
                        PeriodoLaboral periodoVigente,
                        List<PeriodoLaboral> periodosCerrados,
                        AccesoDelEmpleado.ResumenDeCuenta cuenta,
                        List<String> bloquesPendientesDeConstruir) {

        /**
         * CU-009 FA-01 y criterio de aceptación 2: la ficha de un retirado se
         * muestra en modo consulta histórica, <b>sin acciones de edición</b>.
         *
         * <p>Viaja en la respuesta para que la interfaz no tenga que deducirlo del
         * estado. Que no sea la única barrera lo garantiza CU-008, que rechaza en
         * el servidor la edición de un retirado: esto solo evita ofrecer un botón
         * que iba a fallar.</p>
         */
        public boolean editable() {
            return empleado.estaActivo();
        }

        public Optional<PeriodoLaboral> vinculoVigente() {
            return Optional.ofNullable(periodoVigente);
        }
    }

    /**
     * CU-010 · lo que el empleado ve de sí mismo.
     *
     * <p>Es un registro <b>distinto</b> de {@link Ficha} y no una vista recortada
     * de ella. Con un solo registro y un indicador, RN-09 sería un {@code if} en
     * el mapeo, y el día que alguien añadiera un campo al registro común lo
     * añadiría también, sin darse cuenta, a lo que el empleado ve.</p>
     *
     * <p>Lleva cargo, área y fecha de ingreso porque son datos de su propio
     * registro, no información de otros ni de procesos: RN-09 excluye asistencia,
     * saldo de vacaciones y evaluaciones médicas, no su propia vinculación.</p>
     */
    public record FichaPropia(Empleado empleado,
                              int edad,
                              String cargo,
                              String areaDependencia,
                              LocalDate fechaIngreso) {}
}
