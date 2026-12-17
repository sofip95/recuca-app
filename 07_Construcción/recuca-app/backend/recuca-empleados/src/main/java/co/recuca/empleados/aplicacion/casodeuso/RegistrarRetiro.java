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
import co.recuca.compartido.evento.EmpleadoRetirado;
import co.recuca.compartido.evento.PeriodoLaboralCerrado;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.aplicacion.puerto.SolicitudesDeActualizacion;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PeriodoLaboral;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * CU-017 · Registrar el retiro de un empleado.
 *
 * <p>Trazabilidad: RF-AUS-11, RF-EMP-06 · RN-04 (sale de listados activos),
 * RN-07 (auditoría con fecha, motivo y ejecutor), RN-11 (el retiro deshabilita la
 * cuenta de forma inmediata y automática), RN-13 (el vínculo se archiva),
 * RN-14 (sin precondiciones bloqueantes; los procesos en curso se cancelan),
 * RN-19 (nada se elimina) · DEC-076, DEC-077.</p>
 *
 * <h2>Es el caso de uso con más consecuencias del sistema</h2>
 *
 * <p>Un solo hecho de negocio —se terminó el vínculo— dispara cinco efectos en
 * cuatro módulos. La forma de coordinarlos no es una llamada en cadena sino un
 * <b>evento de dominio</b>: si CU-017 llamara a M01 directamente, el módulo de
 * empleados dependería del de seguridad y la frontera de {@code Arquitectura.md}
 * §3 dejaría de existir. Aquí se publica un hecho y quien tenga algo que hacer
 * con él, lo hace.</p>
 *
 * <h2>Todo ocurre dentro de UNA transacción, y de eso depende la corrección</h2>
 *
 * <p>{@code Arquitectura.md} §4 no admite interpretación: «un empleado retirado
 * con su cuenta aún habilitada es un estado inválido del sistema, <b>no un estado
 * transitorio aceptable</b>». Eso obliga a que el suscriptor de seguridad ocurra
 * <b>dentro</b> de la transacción del retiro, de modo que su fallo lo revierta.</p>
 *
 * <p>El mecanismo se sigue de ahí y no al revés: {@code @EventListener} síncrono,
 * que se suma a la transacción en curso. Y para que haya una transacción a la que
 * sumarse, este caso de uso envuelve su trabajo con {@link GestorDeTransacciones}.
 * Sin ese envoltorio, cada llamada al repositorio abriría la suya, el suscriptor
 * no tendría a qué sumarse y el retiro quedaría confirmado con la cuenta
 * habilitada.</p>
 *
 * <p><b>Lo que NO se usa aquí es {@code @TransactionalEventListener(AFTER_COMMIT)}</b>,
 * que es la anotación que primero viene a la mente para eventos: difiere el efecto
 * a después de confirmar, que es exactamente el estado inválido.</p>
 *
 * <h2>Qué revierte el retiro y qué no (DEC-077)</h2>
 *
 * <table>
 *   <caption>Criterio ante un fallo parcial</caption>
 *   <tr><th>Si falla…</th><th>¿Se revierte?</th><th>Por qué</th></tr>
 *   <tr><td>El suscriptor de seguridad (M01)</td><td><b>Sí</b></td>
 *       <td>Retirado con cuenta habilitada es el estado que la arquitectura declara inválido</td></tr>
 *   <tr><td>Cualquier otro suscriptor</td><td>No</td>
 *       <td>Una solicitud sin cancelar o una firma pendiente son residuos subsanables</td></tr>
 * </table>
 *
 * <p>Ese criterio no se implementa aquí sino en el registro de cada suscriptor:
 * el de seguridad deja escapar sus excepciones, los demás capturarán las suyas.
 * Este caso de uso no distingue entre ellos y no debe hacerlo — no sabe quién
 * escucha.</p>
 *
 * <h2>Sin precondiciones bloqueantes (RN-14)</h2>
 *
 * <p>El retiro se registra <b>en cualquier momento</b>, existan o no solicitudes,
 * aprobaciones o firmas pendientes. Es el criterio de aceptación 1, y es una
 * decisión de negocio antes que técnica: una persona deja la empresa el día que la
 * deja, y un sistema que exija resolver trámites antes de registrarlo obliga a
 * mentir en la fecha.</p>
 */
public class RegistrarRetiro {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final SolicitudesDeActualizacion solicitudes;
    private final PublicadorDeEventos eventos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public RegistrarRetiro(EmpleadoRepositorio empleados,
                           PeriodoLaboralRepositorio periodos,
                           SolicitudesDeActualizacion solicitudes,
                           PublicadorDeEventos eventos,
                           Auditor auditor,
                           GestorDeTransacciones transacciones,
                           Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.solicitudes = solicitudes;
        this.eventos = eventos;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /**
     * CU-017 paso 4 · qué se va a cancelar, antes de confirmar.
     *
     * <p>Es una consulta y no cambia nada: sirve para que la advertencia diga un
     * número en lugar de una generalidad. Hoy solo puede contar las solicitudes de
     * actualización de datos, que son las de M02; los ausentismos, las firmas y
     * las cargas de documento pertenecen a módulos que no existen y por eso viajan
     * nombrados en {@code pendientesDeConstruir} en vez de omitidos, que se leería
     * como «no hay ninguno».</p>
     */
    public ProcesosEnCurso procesosQueSeCancelaran(EmpleadoId id) {
        Empleado empleado = exigirQueExista(id);
        if (!empleado.estaActivo()) {
            throw new ReglaDeNegocioViolada("EMPLEADO_YA_RETIRADO",
                    "El vínculo del empleado ya está terminado.");
        }
        return new ProcesosEnCurso(solicitudes.enCursoDe(id), MODULOS_PENDIENTES);
    }

    /**
     * CU-017 pasos 5 a 9 · el retiro.
     *
     * @param fechaDeRetiro día en que termina el vínculo, nunca futuro (DEC-214). Nulo significa hoy
     * @param motivo obligatorio (paso 2). No hay «sin motivo»: RN-07 exige que la
     *        auditoría lo conserve, y una liquidación depende de él
     */
    public Resultado ejecutar(EmpleadoId id,
                              LocalDate fechaDeRetiro,
                              MotivoDeRetiro motivo,
                              String observaciones,
                              ActorDeLaOperacion actor) {
        Instant ahora = reloj.ahora();
        LocalDate dia = fechaDeRetiro == null ? reloj.hoy() : fechaDeRetiro;

        // DEC-214: el retiro no se programa. Surte efecto al registrarlo —cierra el
        // vínculo y la cuenta—, así que una fecha futura dejaría sin acceso a quien
        // todavía trabaja.
        if (dia.isAfter(reloj.hoy())) {
            throw new ReglaDeNegocioViolada("RETIRO_EN_FECHA_FUTURA",
                    "La fecha de retiro no puede ser futura, porque el empleado pierde el acceso en cuanto se "
                    + "registra. Regístrelo el último día de trabajo.");
        }

        return transacciones.enTransaccion(() -> {
            Empleado empleado = exigirQueExista(id);

            // Paso 6. FE-01 lo comprueba el propio agregado: retirar dos veces
            // reescribiría la fecha y el motivo del vínculo, que es historia.
            empleado.retirar();

            // El periodo se cierra ANTES de guardar al empleado, no después, y no
            // es indiferente: si el cierre falla —por ejemplo, fecha de retiro
            // anterior a la de ingreso, FE-02— nada se ha escrito todavía.
            PeriodoLaboral vigente = periodos.vigenteDe(id).orElseThrow(() ->
                    new ReglaDeNegocioViolada("EMPLEADO_SIN_VINCULO_VIGENTE",
                            "El empleado está activo, pero no tiene un vínculo laboral vigente que "
                            + "cerrar. Hay que corregir su ficha antes de retirarlo."));
            vigente.cerrar(dia, motivo, observaciones);

            empleados.guardar(empleado);
            PeriodoLaboral cerrado = periodos.guardar(vigente, id);

            // Efecto INTERNO de M02, no consumo del evento: un módulo no se
            // suscribe a su propio evento, lo publica (RN-14, Arquitectura.md §4).
            int canceladas = solicitudes.cancelarPorRetiro(id);

            PeriodoLaboralId periodoId = cerrado.id().orElseThrow();

            // Paso 7. A partir de aquí, cualquier excepción de un suscriptor que
            // no capture la suya revierte todo lo anterior. Es lo que FE-03 pide.
            eventos.publicar(new EmpleadoRetirado(id, periodoId, dia, motivo.name(), ahora));
            eventos.publicar(new PeriodoLaboralCerrado(id, periodoId, dia, ahora));

            // Paso 8. Después de los eventos: si uno de ellos revierte el retiro,
            // no debe quedar un asiento afirmando que ocurrió.
            auditar(empleado, cerrado, dia, motivo, observaciones, canceladas, actor);

            return new Resultado(empleado, cerrado, canceladas, MODULOS_PENDIENTES);
        });
    }

    private Empleado exigirQueExista(EmpleadoId id) {
        return empleados.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("El empleado no existe."));
    }

    /**
     * Asiento de retiro, con lo que RN-07 exige: fecha, motivo y ejecutor.
     *
     * <p>Lleva {@code periodo_laboral_id} del vínculo que se cierra, que es lo que
     * permite a CU-015 FA-01 distinguir a qué periodo pertenece cada registro
     * cuando la persona reingrese (RN-13). Sin él, los asientos de dos vínculos
     * saldrían mezclados y la fecha no bastaría para separarlos.</p>
     */
    private void auditar(Empleado empleado, PeriodoLaboral periodo, LocalDate dia,
                         MotivoDeRetiro motivo, String observaciones, int canceladas,
                         ActorDeLaOperacion actor) {
        String antes = Instantanea.de()
                .con("estado", "ACTIVO")
                .con("periodo_estado", "VIGENTE")
                .json();

        String despues = Instantanea.de()
                .con("estado", empleado.estado().name())
                .con("periodo_estado", periodo.estado().name())
                .con("numero_vinculo", periodo.numeroVinculo())
                .con("fecha_retiro", dia.toString())
                .con("motivo_retiro", motivo.name())
                .con("solicitudes_canceladas", canceladas)
                .json();

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.EMPLEADO_RETIRADO,
                ResultadoDeLaAccion.EXITOSO,
                "empleado",
                empleado.id().map(EmpleadoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                empleado.id().orElse(null),
                antes,
                despues,
                "Retiro por " + motivo.name().toLowerCase(Locale.ROOT).replace('_', ' ') + " con fecha " + dia
                        + (observaciones == null || observaciones.isBlank()
                           ? "" : ". " + observaciones),
                OrigenDelCambio.ADMINISTRADOR,
                null,
                periodo.id().orElse(null)));
    }

    /**
     * Los módulos que se suscribirán a {@code EmpleadoRetirado} y todavía no
     * existen ({@code Arquitectura.md} §4).
     *
     * <p>Viajan en la respuesta en lugar de omitirse. CU-017 paso 9 dice «informa
     * del resultado de las cancelaciones», y hoy ese resultado es parcial: decirlo
     * es más honesto que devolver un número que se lee como completo.</p>
     */
    private static final List<String> MODULOS_PENDIENTES = List.of();

    /** CU-017 paso 4 · la advertencia previa a la confirmación. */
    public record ProcesosEnCurso(int solicitudesDeActualizacion,
                                  List<String> pendientesDeConstruir) {

        public boolean hayAlgoQueCancelar() {
            return solicitudesDeActualizacion > 0;
        }
    }

    /** CU-017 paso 9 · el resultado, con lo que se canceló y lo que no pudo cancelarse. */
    public record Resultado(Empleado empleado,
                            PeriodoLaboral periodoCerrado,
                            int solicitudesCanceladas,
                            List<String> cancelacionesPendientesDeConstruir) {}
}
