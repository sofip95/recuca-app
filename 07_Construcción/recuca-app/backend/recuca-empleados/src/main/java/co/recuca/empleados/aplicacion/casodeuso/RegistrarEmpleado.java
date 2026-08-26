package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.EstadoDelEmpleado;
import co.recuca.empleados.dominio.PeriodoLaboral;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/**
 * CU-007 · Registrar nuevo empleado.
 *
 * <p>Trazabilidad: RF-EMP-01, RF-EMP-02, RF-EMP-06, RF-EMP-07, RF-EMP-08 ·
 * RN-01 (cédula única, homónimos admitidos), RN-07 (auditoría), RN-10 (el cargo
 * determina qué documentos serán exigibles), RN-11 (el empleado nace activo),
 * RN-21 (nada derivado se almacena) · DEC-074, DEC-076.</p>
 *
 * <h2>Qué crea este caso de uso, y qué no</h2>
 *
 * <p>Crea <b>dos</b> cosas en la misma transacción: la ficha y su <b>primer
 * periodo laboral</b>. Lo segundo es DEC-076 y es lo que cierra el agujero más
 * peligroso de M02: {@code uq_periodo_uno_vigente} garantiza <i>a lo sumo</i> un
 * periodo vigente por empleado, no <i>al menos</i> uno, de modo que la base
 * habría aceptado un empleado activo sin vínculo. El síntoma no habría aparecido
 * aquí sino en M03 o M04, cuando un documento o un contrato no supiera a qué
 * periodo pertenece.</p>
 *
 * <p><b>No crea la cuenta de acceso.</b> CU-007 no incluye a CU-003 (RF-USR-01):
 * un empleado sin cuenta es un estado válido y frecuente, y es lo que dice el
 * criterio de aceptación 4.</p>
 *
 * <h2>La fecha de ingreso, y una tensión de la especificación que conviene leer</h2>
 *
 * <p>El criterio de aceptación 7 de CU-007 dice que la fecha de ingreso «no
 * aparece como campo digitable en el formulario», y <b>DEC-076</b> dice que
 * CU-007 abre el periodo número 1 «con la fecha de ingreso, que sí se captura».
 * No es una contradicción real: lo que RN-21 prohíbe es <b>duplicarla en la
 * ficha</b>, y no está duplicada —vive en {@code periodo_laboral.fecha_inicio} y
 * la ficha la muestra derivada—. Aquí se resuelve aceptándola como dato
 * <b>opcional</b>: si la petición no la trae, el vínculo empieza hoy, que es el
 * caso corriente de un alta el mismo día. Un formulario que siga el criterio 7 al
 * pie de la letra sigue funcionando, y una vinculación con fecha distinta —una
 * antigüedad que se está regularizando— puede registrarse sin inventar datos.</p>
 *
 * <h2>La única consulta previa a una inserción de todo M02</h2>
 *
 * <p>La regla general del proyecto es dejar que la restricción de la base
 * rechace y traducir su nombre (DEC-050); consultar antes añade una condición de
 * carrera y no mejora nada. Aquí se consulta porque FE-01 y FA-02 tienen
 * <b>desenlaces distintos para el mismo error de la base</b>: cédula de un
 * activo se rechaza, cédula de un retirado ofrece el reingreso, y
 * {@code uq_empleado_identidad} no sabe distinguirlas. La restricción sigue
 * siendo la última palabra si dos registros llegan a la vez.</p>
 */
public class RegistrarEmpleado {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final SeleccionesDeLaFicha selecciones;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public RegistrarEmpleado(EmpleadoRepositorio empleados,
                             PeriodoLaboralRepositorio periodos,
                             CargoRepositorio cargos,
                             CatalogoParametricoRepositorio catalogos,
                             Auditor auditor,
                             GestorDeTransacciones transacciones,
                             Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.selecciones = new SeleccionesDeLaFicha(cargos, catalogos);
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /**
     * @param fechaDeIngreso día en que empieza el vínculo. Nulo significa hoy.
     * @throws EmpleadoEnElHistorico si la cédula es de alguien retirado (FA-02)
     */
    public Resultado ejecutar(DocumentoIdentidad documento,
                              DatosDeLaFicha ficha,
                              LocalDate fechaDeIngreso,
                              ActorDeLaOperacion actor) {
        LocalDate hoy = reloj.hoy();
        LocalDate inicio = fechaDeIngreso == null ? hoy : fechaDeIngreso;

        return transacciones.enTransaccion(() -> {
            exigirQueLaCedulaNoEsteEnUso(documento);
            selecciones.exigirCoherencia(ficha.datosLaborales(), ficha.perfilSocial(), true);

            Empleado guardado = empleados.guardar(Empleado.registrar(
                    documento,
                    ficha.identidad(),
                    ficha.datosMedicos(),
                    ficha.datosLaborales(),
                    ficha.perfilSocial(),
                    ficha.informacionDeVida(),
                    ficha.tallas(),
                    hoy));

            EmpleadoId id = guardado.id().orElseThrow(
                    () -> new IllegalStateException("El repositorio devolvió una ficha sin identificador"));

            // DEC-076: el vínculo número 1, en la MISMA transacción que la ficha.
            // Si se hicieran en dos, un fallo entre medias dejaría un empleado
            // activo sin periodo laboral, que es precisamente lo que la base no
            // puede impedir.
            PeriodoLaboral periodo = periodos.guardar(PeriodoLaboral.primero(id, inicio), id);

            auditar(guardado, periodo, actor, hoy);
            return new Resultado(guardado, periodo, guardado.edadEn(hoy));
        });
    }

    /** CU-007 pasos 5 y su FA-02. */
    private void exigirQueLaCedulaNoEsteEnUso(DocumentoIdentidad documento) {
        Optional<EmpleadoRepositorio.FichaExistente> existente =
                empleados.porNumeroDeDocumento(documento.numero());
        if (existente.isEmpty()) {
            return;
        }
        EmpleadoRepositorio.FichaExistente ficha = existente.get();
        if (ficha.estado() == EstadoDelEmpleado.RETIRADO) {
            throw new EmpleadoEnElHistorico(ficha.id(), ficha.nombreCompleto());   // FA-02
        }
        // FE-01. Se lanza aquí para dar el mensaje de la especificación; si dos
        // peticiones llegan a la vez, uq_empleado_identidad rechaza la segunda y
        // TraduccionDeRestricciones produce el mismo texto.
        throw new co.recuca.compartido.dominio.ReglaDeNegocioViolada("CEDULA_YA_REGISTRADA",
                "Ya existe un empleado activo registrado con ese número de documento "
                + "(CU-007 FE-01, RN-01).");
    }

    /**
     * Asiento de alta.
     *
     * <p>Lleva {@code periodo_laboral_id} porque CU-015 FA-01 exige distinguir a
     * qué vínculo pertenece cada registro cuando el empleado reingresó (RN-13).
     * El alta es justamente el asiento que abre un vínculo.</p>
     *
     * <p>La instantánea NO es la ficha entera: son los campos que identifican al
     * empleado y su situación laboral. Volcar los treinta y ocho campos en el
     * alta duplicaría en la bitácora —en claro, con retención indefinida— datos
     * sensibles del artículo 5 de la Ley 1581 que la ficha ya guarda, algunos de
     * ellos cifrados a propósito. Lo que la auditoría debe poder responder es
     * «quién dio de alta a quién y cuándo», y para eso basta esto; el detalle de
     * cada campo lo aporta CU-008, que audita solo lo que cambia.</p>
     */
    private void auditar(Empleado empleado, PeriodoLaboral periodo,
                         ActorDeLaOperacion actor, LocalDate hoy) {
        Map<String, String> campos = empleado.comoCampos();
        String instantanea = Instantanea.de()
                .con("identidad_tipo", empleado.documento().tipo().name())
                .con("identidad_numero", empleado.documento().numero())
                .con("nombres", campos.get("nombres"))
                .con("apellidos", campos.get("apellidos"))
                .con("estado", empleado.estado().name())
                .con("cargo_id", campos.get("cargo_id"))
                .con("turno_elemento_id", campos.get("turno_elemento_id"))
                .con("salario_base", campos.get("salario_base"))
                .con("numero_vinculo", periodo.numeroVinculo())
                .con("fecha_ingreso", periodo.fechaInicio().toString())
                .con("edad_al_registrar", empleado.edadEn(hoy))
                .json();

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.EMPLEADO_REGISTRADO,
                ResultadoDeLaAccion.EXITOSO,
                "empleado",
                empleado.id().map(EmpleadoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                empleado.id().orElse(null),
                null,                       // alta: no hay estado anterior
                instantanea,
                "Alta de empleado y apertura del vínculo n.º " + periodo.numeroVinculo()
                        + " (CU-007, DEC-076)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                periodo.id().orElse(null)));
    }

    /**
     * Lo que CU-007 devuelve.
     *
     * <p>La edad viaja calculada (RF-EMP-08) para que la confirmación del paso 9
     * no obligue a la interfaz a calcularla por su cuenta, que es como aparecen
     * dos edades distintas para la misma persona.</p>
     */
    public record Resultado(Empleado empleado, PeriodoLaboral periodoLaboral, int edad) {}
}
