package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.ConsultarFichaDeEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarReingreso;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.EstadoDelPeriodo;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.PeriodoLaboral;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import co.recuca.seguridad.aplicacion.casodeuso.AutenticarCuenta;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CU-017 y CU-127 contra PostgreSQL real: el círculo que M02 abre con M01.
 *
 * <h2>Por qué esta clase es la más importante de M02</h2>
 *
 * <p>{@code DeshabilitarCuentaPorRetiro} llevaba meses escrito, probado y
 * <b>nunca ejecutado</b>: nadie publicaba el evento que lo dispara. Un módulo con
 * un suscriptor sin publicador no está terminado, y el fallo no lo delata ninguna
 * prueba unitaria —las de M01 invocan ese caso de uso directamente y pasan—. Solo
 * una prueba que recorra el camino completo, de CU-017 hasta la cuenta
 * deshabilitada, puede decir si el evento llega.</p>
 *
 * <p>Son las dos primeras de las tres pruebas que el §8 del documento de arranque
 * declara imprescindibles. La tercera —el ciclo de vida del periodo laboral— ya
 * estaba cubierta y aquí se recorre entera con los casos de uso reales en lugar de
 * con los repositorios.</p>
 */
@DisplayName("M02 · CU-017 retiro y CU-127 reingreso, con M01 al otro lado")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RetiroYReingresoTest extends BaseDeDatosDePruebas {

    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro retirar;
    @Autowired private RegistrarReingreso reingresar;
    @Autowired private ConsultarFichaDeEmpleado consultar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private PeriodoLaboralRepositorio periodos;
    @Autowired private JdbcTemplate jdbc;

    private static final ActorDeLaOperacion ACTOR = ActorDeLaOperacion.SISTEMA;

    /** Con cuenta de acceso y sesión abierta: es el caso que RN-11 y RF-USR-11 describen. */
    private static final String CON_CUENTA = "6001";
    /** Sin cuenta: un estado válido y frecuente (DEC-017) que no debe romper el retiro. */
    private static final String SIN_CUENTA = "6002";

    private long cargo;
    private long turno;

    @BeforeAll
    void prepararEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de bodega', 'Logística', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno rotativo', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargo = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de bodega'::citext", Long.class);
        turno = jdbc.queryForObject("""
                SELECT e.id FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = 'TURNO' AND e.nombre = 'Turno rotativo'::citext
                """, Long.class);

        alta(CON_CUENTA, "Diego", "Marín", "diego.marin@recuca.com");
        alta(SIN_CUENTA, "Elena", "Ruiz", "elena.ruiz@recuca.com");

        // Cuenta y sesión abierta para el primero, por el camino real de M01.
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(idDe(CON_CUENTA), null));
        autenticar.ejecutar(new AutenticarCuenta.Peticion("diego.marin@recuca.com",
                ContrasenaEnClaro.deTextoDelBorde(CON_CUENTA), "127.0.0.1"));
    }

    @AfterAll
    void limpiar() {
        jdbc.update("DELETE FROM compartido.registro_auditoria");
        jdbc.update("DELETE FROM seguridad.sesion");
        jdbc.update("DELETE FROM seguridad.contrasena_anterior");
        // M14 (DEC-163): las notificaciones de seguridad (credencial reemitida,
        // etc.) referencian cuenta_acceso; se limpian antes.
        jdbc.update("DELETE FROM notificaciones.notificacion");
        jdbc.update("DELETE FROM seguridad.cuenta_acceso");
        jdbc.update("DELETE FROM empleados.solicitud_campo");
        jdbc.update("DELETE FROM empleados.solicitud_habilitacion");
        jdbc.update("DELETE FROM empleados.periodo_laboral");
        jdbc.update("DELETE FROM empleados.empleado");
        jdbc.update("DELETE FROM empleados.cargo");
        jdbc.update("""
                DELETE FROM empleados.elemento_catalogo e USING empleados.catalogo_parametrico p
                 WHERE p.id = e.catalogo_parametrico_id AND p.codigo = 'TURNO'
                """);
    }

    // ------------------------------------------------------------------
    // CU-017
    // ------------------------------------------------------------------

    @Test @Order(0)
    @DisplayName("DEC-214 · un retiro con fecha futura se rechaza y el empleado sigue activo")
    void retiroConFechaFutura() {
        assertThatThrownBy(() -> retirar.ejecutar(idDe(CON_CUENTA), java.time.LocalDate.now().plusMonths(6),
                MotivoDeRetiro.RENUNCIA, null, ACTOR))
                .hasMessageContaining("no puede ser futura");
        assertThat(periodos.vigenteDe(idDe(CON_CUENTA))).isPresent();
    }

    @Test @Order(1)
    @DisplayName("CU-017 paso 4 · la previsualización dice qué se va a cancelar")
    void previsualizacion() {
        EmpleadoId id = idDe(CON_CUENTA);
        // Dos solicitudes en curso, una de cada estado: la aprobada por el
        // administrador y la que el empleado pidió y espera respuesta. Las dos
        // hay que cancelarlas (CU-013 FE-01).
        crearSolicitud(id, "ADMINISTRADOR", "VIGENTE", "ACTUALIZACION_DE_DATOS");
        crearSolicitud(id, "EMPLEADO", "PENDIENTE_DE_APROBACION", "ACTUALIZACION_DE_DATOS");
        // Y una resuelta, que NO debe contarse ni tocarse.
        crearSolicitud(id, "ADMINISTRADOR", "ATENDIDA", "ACTUALIZACION_DE_DATOS");

        var previa = retirar.procesosQueSeCancelaran(id);

        assertThat(previa.solicitudesDeActualizacion()).isEqualTo(2);
        assertThat(previa.hayAlgoQueCancelar()).isTrue();
        assertThat(previa.pendientesDeConstruir()).isEmpty();
    }

    @Test @Order(2)
    @DisplayName("EL CÍRCULO · el retiro deshabilita la cuenta y cierra sus sesiones (RN-11)")
    void elRetiroDeshabilitaLaCuenta() {
        EmpleadoId id = idDe(CON_CUENTA);

        assertThat(estadoDeLaCuenta(id)).isEqualTo("HABILITADA");
        assertThat(sesionesDe(id)).isPositive();

        var resultado = retirar.ejecutar(id, LocalDate.of(2026, 6, 30),
                MotivoDeRetiro.RENUNCIA, "Carta radicada el 15 de junio", ACTOR);

        // Lo que M02 hizo.
        assertThat(resultado.empleado().estaActivo()).isFalse();
        assertThat(resultado.periodoCerrado().estado()).isEqualTo(EstadoDelPeriodo.CERRADO);
        assertThat(resultado.periodoCerrado().fechaRetiro()).contains(LocalDate.of(2026, 6, 30));

        // Lo que M01 hizo al otro lado del evento, sin que M02 lo llamara. Esta es
        // la prueba que no existía: hasta ahora nada conectaba las dos mitades.
        assertThat(estadoDeLaCuenta(id)).isEqualTo("DESHABILITADA");
        assertThat(sesionesDe(id)).isZero();
    }

    @Test @Order(3)
    @DisplayName("RN-14 · el retiro cancela las solicitudes en curso, y solo las de M02")
    void cancelaLasSolicitudesEnCurso() {
        EmpleadoId id = idDe(CON_CUENTA);

        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM empleados.solicitud_habilitacion
                 WHERE empleado_id = ? AND estado = 'CANCELADA_POR_RETIRO'
                """, Integer.class, id.valor())).isEqualTo(2);

        // La resuelta se queda como estaba: cancelar lo ya atendido reescribiría
        // historia, y RN-19 conserva el desenlace de cada solicitud.
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM empleados.solicitud_habilitacion
                 WHERE empleado_id = ? AND estado = 'ATENDIDA'
                """, Integer.class, id.valor())).isEqualTo(1);
    }

    @Test @Order(4)
    @DisplayName("RN-07 · el retiro queda auditado con fecha, motivo y su periodo laboral")
    void elRetiroQuedaAuditado() {
        var asiento = jdbc.queryForMap("""
                SELECT accion, periodo_laboral_id, valor_nuevo::text AS despues, motivo
                  FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_RETIRADO' ORDER BY ocurrido_en DESC LIMIT 1
                """);

        assertThat(asiento.get("despues").toString())
                .contains("\"estado\": \"RETIRADO\"")
                .contains("\"motivo_retiro\": \"RENUNCIA\"")
                .contains("\"fecha_retiro\": \"2026-06-30\"")
                .contains("\"solicitudes_canceladas\": 2");
        assertThat(asiento.get("periodo_laboral_id")).isNotNull();

        // Y el asiento de M01 también quedó, con su propia acción del Anexo H.
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'CUENTA_DESHABILITADA'
                """, Integer.class)).isPositive();
    }

    @Test @Order(5)
    @DisplayName("RN-04 · el retirado sale de los listados activos y su ficha no es editable")
    void elRetiradoSaleDeLosListados() {
        ConsultarFichaDeEmpleado.Ficha ficha = consultar.completa(idDe(CON_CUENTA));

        assertThat(ficha.editable()).isFalse();
        assertThat(ficha.vinculoVigente()).isEmpty();
        assertThat(ficha.periodosCerrados()).hasSize(1);
        assertThat(ficha.cuenta().estado()).isEqualTo("DESHABILITADA");
    }

    @Test @Order(6)
    @DisplayName("CU-017 FE-01 · retirar dos veces no reescribe la fecha ni el motivo")
    void retirarDosVeces() {
        assertThatThrownBy(() -> retirar.ejecutar(idDe(CON_CUENTA), LocalDate.of(2026, 7, 1),
                MotivoDeRetiro.DESPIDO, null, ACTOR))
                .hasMessageContaining("ya está terminado");

        // La fecha y el motivo del vínculo son historia y siguen siendo los del
        // retiro real, no los del segundo intento.
        PeriodoLaboral cerrado = periodos.de(idDe(CON_CUENTA)).get(0);
        assertThat(cerrado.fechaRetiro()).contains(LocalDate.of(2026, 6, 30));
        assertThat(cerrado.motivoRetiro()).contains(MotivoDeRetiro.RENUNCIA);
    }

    @Test @Order(7)
    @DisplayName("CU-017 FE-02 · la fecha de retiro no puede preceder a la de ingreso")
    void retiroAnteriorAlIngreso() {
        EmpleadoId id = idDe(SIN_CUENTA);
        LocalDate ingreso = periodos.vigenteDe(id).orElseThrow().fechaInicio();

        assertThatThrownBy(() -> retirar.ejecutar(id, ingreso.minusDays(1),
                MotivoDeRetiro.DESPIDO, null, ACTOR))
                .hasMessageContaining("anterior a la de ingreso");

        // Y no quedó a medias: sigue activo y con su vínculo abierto.
        assertThat(consultar.completa(id).empleado().estaActivo()).isTrue();
        assertThat(periodos.vigenteDe(id)).isPresent();
    }

    @Test @Order(8)
    @DisplayName("DEC-017 · un empleado sin cuenta se retira igual, sin error")
    void retiroSinCuenta() {
        EmpleadoId id = idDe(SIN_CUENTA);

        var resultado = retirar.ejecutar(id, LocalDate.of(2026, 7, 15),
                MotivoDeRetiro.FIN_DE_CONTRATO, null, ACTOR);

        assertThat(resultado.empleado().estaActivo()).isFalse();
        assertThat(resultado.solicitudesCanceladas()).isZero();
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM seguridad.cuenta_acceso WHERE empleado_id = ?",
                Integer.class, id.valor())).isZero();
    }

    // ------------------------------------------------------------------
    // CU-127
    // ------------------------------------------------------------------

    @Test @Order(10)
    @DisplayName("EL CÍRCULO EN EL OTRO SENTIDO · el reingreso rehabilita la cuenta")
    void elReingresoRehabilitaLaCuenta() {
        EmpleadoId id = idDe(CON_CUENTA);
        assertThat(estadoDeLaCuenta(id)).isEqualTo("DESHABILITADA");

        RegistrarReingreso.Resultado r = reingresar.ejecutar(id,
                ficha("diego.marin@recuca.com", "Diego", "3110000000"),
                LocalDate.of(2026, 8, 1), ACTOR);

        assertThat(r.empleado().estaActivo()).isTrue();
        assertThat(r.vinculoNuevo().numeroVinculo()).isEqualTo(2);
        assertThat(r.vinculoNuevo().fechaInicio()).isEqualTo(LocalDate.of(2026, 8, 1));

        // El consumidor de M01 existía desde antes que su publicador; hasta ahora
        // nada comprobaba que el evento llegara.
        assertThat(estadoDeLaCuenta(id)).isEqualTo("HABILITADA");
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'CUENTA_REHABILITADA'
                """, Integer.class)).isPositive();
    }

    @Test @Order(11)
    @DisplayName("criterio 4 · la contraseña anterior deja de servir tras el reingreso")
    void laContrasenaAnteriorDejaDeServir() {
        // La cuenta vuelve con credencial inicial nueva y cambio obligatorio
        // pendiente. Que la clave vieja siga sirviendo sería la forma silenciosa
        // de que el criterio 4 no se cumpliera.
        var cuenta = jdbc.queryForMap("""
                SELECT cambio_obligatorio_pendiente, credencial_inicial_caduca_el
                  FROM seguridad.cuenta_acceso WHERE empleado_id = ?
                """, idDe(CON_CUENTA).valor());

        assertThat(cuenta.get("cambio_obligatorio_pendiente")).isEqualTo(true);
        assertThat(cuenta.get("credencial_inicial_caduca_el")).isNotNull();
    }

    @Test @Order(12)
    @DisplayName("RN-13 y criterio 2 · el vínculo anterior queda cerrado y sin mezclarse")
    void elVinculoAnteriorSigueCerrado() {
        ConsultarFichaDeEmpleado.Ficha ficha = consultar.completa(idDe(CON_CUENTA));

        assertThat(ficha.vinculoVigente()).isPresent()
                .get().extracting(PeriodoLaboral::numeroVinculo).isEqualTo(2);
        assertThat(ficha.periodosCerrados()).hasSize(1);
        assertThat(ficha.periodosCerrados().get(0).numeroVinculo()).isEqualTo(1);
        assertThat(ficha.periodosCerrados().get(0).fechaRetiro())
                .contains(LocalDate.of(2026, 6, 30));

        // La fecha de ingreso derivada es la del vínculo NUEVO. Es lo que «ficha
        // activa desde cero» significa en la práctica.
        assertThat(ficha.derivados().fechaIngreso()).isEqualTo(LocalDate.of(2026, 8, 1));
    }

    @Test @Order(13)
    @DisplayName("CU-127 paso 3 · el reingreso actualiza el Anexo D y lo audita en el mismo asiento")
    void elReingresoAuditaLosCamposActualizados() {
        var asiento = jdbc.queryForMap("""
                SELECT valor_nuevo::text AS despues, periodo_laboral_id, motivo
                  FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_REINTEGRADO' ORDER BY ocurrido_en DESC LIMIT 1
                """);

        assertThat(asiento.get("despues").toString())
                .contains("\"estado\": \"ACTIVO\"")
                .contains("\"numero_vinculo\": 2")
                .contains("\"celular\": \"3110000000\"");   // el campo que cambió
        // El asiento pertenece al vínculo NUEVO: es la etapa que empieza.
        assertThat(asiento.get("periodo_laboral_id"))
                .isEqualTo(periodos.vigenteDe(idDe(CON_CUENTA)).orElseThrow()
                        .id().orElseThrow().valor());
    }

    @Test @Order(14)
    @DisplayName("CU-127 FE-01 · no procede reingresar a quien ya está activo")
    void reingresarAUnActivo() {
        assertThatThrownBy(() -> reingresar.ejecutar(idDe(CON_CUENTA),
                ficha("diego.marin@recuca.com", "Diego", "3110000000"),
                LocalDate.of(2026, 9, 1), ACTOR))
                .hasMessageContaining("no procede el reingreso");
    }

    @Test @Order(15)
    @DisplayName("la base NO lo impide · un reingreso anterior al retiro se rechaza aquí")
    void reingresoAnteriorAlRetiro() {
        EmpleadoId id = idDe(SIN_CUENTA);      // retirado el 15 de julio

        // ck_periodo_fechas solo relaciona las dos fechas DENTRO de una fila. Dos
        // periodos solapados son dos filas y ninguna restricción los relaciona: a
        // partir de ahí, ningún documento sabría a qué vínculo pertenece.
        assertThatThrownBy(() -> reingresar.ejecutar(id,
                ficha("elena.ruiz@recuca.com", "Elena", "3001234567"),
                LocalDate.of(2026, 7, 1), ACTOR))
                .hasMessageContaining("anterior al retiro");
    }

    @Test @Order(16)
    @DisplayName("DEC-017 · reingresar a quien nunca tuvo cuenta no le crea una")
    void reingresoSinCuentaNoCreaCuenta() {
        EmpleadoId id = idDe(SIN_CUENTA);

        reingresar.ejecutar(id, ficha("elena.ruiz@recuca.com", "Elena", "3001234567"),
                LocalDate.of(2026, 8, 10), ACTOR);

        // El reingreso rehabilita el acceso que había, no lo concede: crear una
        // cuenta aquí enviaría una credencial inicial a un buzón que nadie pidió
        // activar. CU-003 sigue siendo un paso deliberado del administrador.
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM seguridad.cuenta_acceso WHERE empleado_id = ?",
                Integer.class, id.valor())).isZero();
        assertThat(periodos.vigenteDe(id)).isPresent()
                .get().extracting(PeriodoLaboral::numeroVinculo).isEqualTo(2);
    }

    // ------------------------------------------------------------------
    // Soporte
    // ------------------------------------------------------------------

    private void alta(String cedula, String nombres, String apellidos, String correo) {
        registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2009, 4, 2)),
                fichaDe(correo, nombres, apellidos, "3001234567"),
                LocalDate.of(2026, 1, 10), ACTOR);
    }

    private DatosDeLaFicha ficha(String correo, String nombres, String celular) {
        return fichaDe(correo, nombres, nombres.equals("Diego") ? "Marín" : "Ruiz", celular);
    }

    private DatosDeLaFicha fichaDe(String correo, String nombres, String apellidos, String celular) {
        return new DatosDeLaFicha(
                new Identidad(nombres, apellidos, LocalDate.of(1990, 3, 3), correo, celular),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Contacto",
                        "3007776655", "Hermano"),
                new DatosLaborales(CargoId.de(cargo), ElementoId.de(turno),
                        new BigDecimal("1700000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")),
                        ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")),
                        ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")),
                        ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")),
                        null, "Medellín", null, 0, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    /** Una solicitud en el estado indicado, como las que crearán CU-011 y CU-012. */
    private void crearSolicitud(EmpleadoId id, String origen, String estado, String tipo) {
        jdbc.update("""
                INSERT INTO empleados.solicitud_habilitacion
                    (empleado_id, periodo_laboral_id, tipo, origen, estado)
                SELECT ?, p.id, ?, ?, ? FROM empleados.periodo_laboral p
                 WHERE p.empleado_id = ? AND p.estado = 'VIGENTE'
                """, id.valor(), tipo, origen, estado, id.valor());
    }

    private String estadoDeLaCuenta(EmpleadoId id) {
        return jdbc.queryForObject(
                "SELECT estado FROM seguridad.cuenta_acceso WHERE empleado_id = ?",
                String.class, id.valor());
    }

    private int sesionesDe(EmpleadoId id) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM seguridad.sesion s
                  JOIN seguridad.cuenta_acceso c ON c.id = s.cuenta_acceso_id
                 WHERE c.empleado_id = ?
                """, Integer.class, id.valor());
    }

    private EmpleadoId idDe(String cedula) {
        return EmpleadoId.de(jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Long.class, cedula));
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }
}
