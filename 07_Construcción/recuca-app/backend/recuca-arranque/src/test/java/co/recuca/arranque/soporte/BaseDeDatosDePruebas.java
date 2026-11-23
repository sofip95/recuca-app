package co.recuca.arranque.soporte;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base de las pruebas de integración: una PostgreSQL real con TODAS las
 * migraciones aplicadas.
 *
 * <p>No se usa H2 ni ninguna base en memoria. El esquema de Recuca depende de
 * cosas que solo PostgreSQL tiene —{@code citext}, {@code EXCLUDE USING gist},
 * índices únicos parciales, particionado por rango, {@code daterange}— y una
 * prueba contra H2 pasaría en verde sin haber ejercitado ninguna de las
 * restricciones que sostienen las reglas de negocio. Sería peor que no probar:
 * daría confianza sin fundamento.</p>
 *
 * <h2>Dos modos de ejecución</h2>
 * <ul>
 *   <li><b>Con Docker</b> (lo normal): Testcontainers levanta un contenedor
 *       PostgreSQL 18 y lo destruye al terminar.</li>
 *   <li><b>Con una base ya existente</b>: si está definida la variable de entorno
 *       {@code RECUCA_TEST_JDBC_URL}, se usa esa. Sirve para entornos de
 *       integración continua sin Docker disponible.</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("prueba")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseDeDatosDePruebas {

    private static final String URL_EXTERNA = System.getenv("RECUCA_TEST_JDBC_URL");

    private static PostgreSQLContainer<?> contenedor;

    @DynamicPropertySource
    static void configurar(DynamicPropertyRegistry registro) {
        if (URL_EXTERNA != null && !URL_EXTERNA.isBlank()) {
            registro.add("spring.datasource.url", () -> URL_EXTERNA);
            registro.add("spring.datasource.username", () -> System.getenv("RECUCA_TEST_BD_USUARIO"));
            registro.add("spring.datasource.password", () -> System.getenv("RECUCA_TEST_BD_CLAVE"));
            return;
        }
        if (contenedor == null) {
            contenedor = new PostgreSQLContainer<>("postgres:18-alpine")
                    .withDatabaseName("recuca_prueba")
                    .withUsername("recuca_migracion")
                    .withPassword("prueba");
            contenedor.start();   // sin stop(): el hilo de cierre de Ryuk lo retira
        }
        registro.add("spring.datasource.url", contenedor::getJdbcUrl);
        registro.add("spring.datasource.username", contenedor::getUsername);
        registro.add("spring.datasource.password", contenedor::getPassword);
    }

    @Autowired
    private JdbcTemplate jdbcDeLimpieza;

    /**
     * Deja la base en el mismo estado para toda clase de prueba.
     *
     * <p>El contexto de Spring se comparte entre clases —es lo que hace que la
     * suite no tarde minutos— y con él se comparte la base. Sin esta limpieza,
     * una clase que aprovisiona las cuentas administradoras hace fallar a otra
     * que espera aprovisionarlas ella, y el resultado depende del orden en que
     * JUnit decida ejecutarlas: pruebas que pasan o fallan según el día.</p>
     *
     * <p>Se borra en orden inverso al de las dependencias, y la bitácora primero,
     * porque referencia cuentas y empleados. Es el único lugar del proyecto donde
     * se borra de la bitácora, y solo ocurre en el perfil de prueba: en producción
     * el rol de aplicación no tiene ese permiso.</p>
     */
    @BeforeAll
    void limpiarDatosDePruebasAnteriores() {
        jdbcDeLimpieza.execute("DELETE FROM compartido.registro_auditoria");
        jdbcDeLimpieza.execute("DELETE FROM firma.firmante");
        jdbcDeLimpieza.execute("DELETE FROM firma.solicitud_firma");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.respuesta_quiz");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.respuesta_induccion");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.asistencia_actividad");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.resultado_induccion");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.aviso_induccion");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.opcion_pregunta");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.pregunta_quiz");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.cuestionario");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.induccion");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.evidencia_sesion");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.convocatoria_sesion");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.codigo_qr_anterior");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.sesion_actividad");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.destinatario_actividad");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.actividad_cargo");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.actividad_area");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.actividad");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.participante_capacitacion_externa");
        jdbcDeLimpieza.execute("DELETE FROM capacitaciones.capacitacion_externa");
        jdbcDeLimpieza.execute("DELETE FROM seguridad.sesion");
        jdbcDeLimpieza.execute("DELETE FROM seguridad.token_recuperacion");
        jdbcDeLimpieza.execute("DELETE FROM seguridad.contrasena_anterior");
        // M03 (DEC-157): version_documento referencia cuenta_acceso y
        // documento_empleado; documento_empleado referencia empleado,
        // periodo_laboral y tipo_documento. Mismo motivo que la nota de abajo
        // sobre periodo_laboral: hay que limpiarlas antes de lo que referencian.
        jdbcDeLimpieza.execute("DELETE FROM documental.version_documento");
        jdbcDeLimpieza.execute("DELETE FROM documental.documento_empleado");
        // M14: notificaciones.notificacion referencia cuenta_acceso; se limpia
        // antes, mismo motivo que version_documento arriba.
        jdbcDeLimpieza.execute("DELETE FROM notificaciones.notificacion");
        // M05: mismo motivo, ver BaseDeDatosDePruebasComoAplicacion.
        jdbcDeLimpieza.execute("DELETE FROM novedades.soporte_novedad");
        jdbcDeLimpieza.execute("DELETE FROM novedades.novedad_ausentismo");
        jdbcDeLimpieza.execute("DELETE FROM novedades.saldo_vacaciones");
        jdbcDeLimpieza.execute("DELETE FROM asistencia.marcacion");
        jdbcDeLimpieza.execute("DELETE FROM seguridad.cuenta_acceso");
        // Antes que el empleado: la clave foránea es ON DELETE RESTRICT, de modo
        // que en cuanto CU-007 abra periodos laborales, borrar el empleado sin
        // borrar antes su periodo haría fallar la limpieza de toda la suite.
        jdbcDeLimpieza.execute("DELETE FROM empleados.periodo_laboral");
        jdbcDeLimpieza.execute("DELETE FROM empleados.empleado");
        // tipo_documento_cargo referencia empleados.cargo: antes de borrarlo.
        // Solo los tipos que crean las pruebas (terminan en «HTTP»); los del
        // catálogo inicial (V11) se conservan (DEC-157).
        jdbcDeLimpieza.execute(
                "DELETE FROM documental.tipo_documento_formato WHERE tipo_documento_id IN "
              + "(SELECT id FROM documental.tipo_documento WHERE nombre LIKE '%HTTP'::citext)");
        jdbcDeLimpieza.execute(
                "DELETE FROM documental.tipo_documento_cargo WHERE tipo_documento_id IN "
              + "(SELECT id FROM documental.tipo_documento WHERE nombre LIKE '%HTTP'::citext)");
        jdbcDeLimpieza.execute("DELETE FROM documental.tipo_documento WHERE nombre LIKE '%HTTP'::citext");
        jdbcDeLimpieza.execute("DELETE FROM empleados.cargo");
        jdbcDeLimpieza.execute(
                "DELETE FROM empleados.elemento_catalogo e USING empleados.catalogo_parametrico p "
              + "WHERE p.id = e.catalogo_parametrico_id AND p.codigo = 'TURNO'");
    }
}
