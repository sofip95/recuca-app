package co.recuca.arranque.soporte;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Como {@link BaseDeDatosDePruebas}, pero la aplicación se conecta como
 * {@code recuca_app} —el rol restringido de RN-19/criterio C6, solo con
 * SELECT, INSERT y UPDATE— y no como {@code recuca_migracion}.
 *
 * <p>Nace de DEC-132/DEC-133: las 282 pruebas que ya existían corren como
 * {@code recuca_migracion}, que tiene GRANT ALL, así que ninguna hubiera
 * atrapado el bug de {@code SolicitudAdaptador.guardar()} —un DELETE que
 * solo falla contra el rol de verdad—. Todo módulo de escritura debe cerrar
 * con al menos una prueba que extienda ESTA base, no {@link BaseDeDatosDePruebas}.
 *
 * <p>Reproduce el arranque documentado en {@code GUIA_DESDE_CERO.md §B.1}: el
 * rol recibe {@code LOGIN} y contraseña ANTES de que Flyway corra, para que
 * la migración V12 —que solo crea el rol si falta— respete la credencial y
 * se limite a otorgar privilegios, exactamente como en producción. Flyway
 * sigue migrando como el superusuario del contenedor (equivalente a
 * {@code recuca_migracion}); solo el datasource de la aplicación —JPA,
 * JdbcTemplate, Hikari— cambia a {@code recuca_app}.
 *
 * <p>Usa un contenedor propio, independiente del de {@link BaseDeDatosDePruebas}:
 * comparten diseño pero no estado, para que el orden en que JUnit elija
 * ejecutar las clases de prueba no importe.</p>
 *
 * <p>A diferencia de la clase hermana, esta NO tiene el escape
 * {@code RECUCA_TEST_JDBC_URL} para CI sin Docker: ese camino exigiría que la
 * base externa ya tuviera aprovisionado {@code recuca_app} con una
 * credencial conocida, y eso no se ha verificado. Se omite en vez de
 * afirmarlo sin haberlo probado.</p>
 */
@SpringBootTest
@ActiveProfiles("prueba")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseDeDatosDePruebasComoAplicacion {

    private static final String CLAVE_APP = "prueba_recuca_app";

    private static PostgreSQLContainer<?> contenedor;

    @DynamicPropertySource
    static void configurar(DynamicPropertyRegistry registro) {
        if (contenedor == null) {
            contenedor = new PostgreSQLContainer<>("postgres:18-alpine")
                    .withDatabaseName("recuca_prueba_app")
                    .withUsername("recuca_migracion")
                    .withPassword("prueba");
            contenedor.start();   // sin stop(): el hilo de cierre de Ryuk lo retira

            // El contenedor es nuevo: recuca_app todavía no existe. Se crea aquí,
            // con LOGIN y contraseña, ANTES de que Flyway corra V12 —igual que en
            // producción (GUIA_DESDE_CERO.md §B.1)—. Así V12 encuentra el rol ya
            // creado y su IF NOT EXISTS se limita a otorgarle privilegios, sin
            // tocar la credencial.
            try (Connection comoSuperusuario = contenedor.createConnection("");
                 Statement sentencia = comoSuperusuario.createStatement()) {
                sentencia.execute("CREATE ROLE recuca_app LOGIN PASSWORD '" + CLAVE_APP + "'");
            } catch (SQLException ex) {
                throw new IllegalStateException(
                        "No se pudo preparar el rol recuca_app en el contenedor de pruebas", ex);
            }
        }

        // @DynamicPropertySource tiene la mayor precedencia: estas dos claves
        // ganan sobre application-prueba.yml, que por omisión hace que Flyway use
        // el mismo usuario que el datasource de la aplicación.
        registro.add("spring.flyway.user", contenedor::getUsername);
        registro.add("spring.flyway.password", contenedor::getPassword);
        registro.add("spring.datasource.url", contenedor::getJdbcUrl);
        registro.add("spring.datasource.username", () -> "recuca_app");
        registro.add("spring.datasource.password", () -> CLAVE_APP);
    }

    /**
     * A propósito NO usa el {@code JdbcTemplate} inyectado: ese va conectado
     * como {@code recuca_app}, que por RN-19/criterio C6 no tiene DELETE en
     * ninguna de estas tablas —ni siquiera para limpiar entre clases de
     * prueba—. La limpieza corre con el superusuario del contenedor, igual
     * que en {@link BaseDeDatosDePruebas}, pero por una conexión JDBC aparte
     * en vez del datasource de Spring, que aquí está deliberadamente acotado.
     */
    @BeforeAll
    void limpiarDatosDePruebasAnteriores() throws SQLException {
        try (Connection comoSuperusuario = contenedor.createConnection("");
             Statement sentencia = comoSuperusuario.createStatement()) {
            sentencia.execute("DELETE FROM compartido.registro_auditoria");
            sentencia.execute("DELETE FROM firma.firmante");
            sentencia.execute("DELETE FROM firma.solicitud_firma");
            sentencia.execute("DELETE FROM capacitaciones.respuesta_quiz");
            sentencia.execute("DELETE FROM capacitaciones.respuesta_induccion");
            sentencia.execute("DELETE FROM capacitaciones.asistencia_actividad");
            sentencia.execute("DELETE FROM capacitaciones.resultado_induccion");
            sentencia.execute("DELETE FROM capacitaciones.aviso_induccion");
            sentencia.execute("DELETE FROM capacitaciones.opcion_pregunta");
            sentencia.execute("DELETE FROM capacitaciones.pregunta_quiz");
            sentencia.execute("DELETE FROM capacitaciones.cuestionario");
            sentencia.execute("DELETE FROM capacitaciones.induccion");
            sentencia.execute("DELETE FROM capacitaciones.evidencia_sesion");
            sentencia.execute("DELETE FROM capacitaciones.convocatoria_sesion");
            sentencia.execute("DELETE FROM capacitaciones.codigo_qr_anterior");
            sentencia.execute("DELETE FROM capacitaciones.sesion_actividad");
            sentencia.execute("DELETE FROM capacitaciones.destinatario_actividad");
            sentencia.execute("DELETE FROM capacitaciones.actividad_cargo");
            sentencia.execute("DELETE FROM capacitaciones.actividad_area");
            sentencia.execute("DELETE FROM capacitaciones.actividad");
            sentencia.execute("DELETE FROM capacitaciones.participante_capacitacion_externa");
            sentencia.execute("DELETE FROM capacitaciones.capacitacion_externa");
            // CU-030/CU-037: sin FK (referencia polimórfica, DEC-045), se limpia sola.
            sentencia.execute("DELETE FROM compartido.aviso_vencimiento_emitido");
            // M04: contratos.contrato referencia empleado, periodo_laboral y
            // cargo; se limpia antes de esas tres tablas, mismo motivo que
            // documento_empleado (DEC-157). Antes, lo que cuelga del contrato y
            // de las plantillas (CU-034/036, DEC-202), todo ON DELETE RESTRICT.
            sentencia.execute("DELETE FROM contratos.documento_contrato");
            sentencia.execute("DELETE FROM contratos.campo_variable_plantilla");
            sentencia.execute("DELETE FROM contratos.version_plantilla");
            sentencia.execute("DELETE FROM contratos.plantilla_contrato");
            sentencia.execute("DELETE FROM contratos.contrato");
            sentencia.execute("DELETE FROM seguridad.sesion");
            sentencia.execute("DELETE FROM seguridad.token_recuperacion");
            sentencia.execute("DELETE FROM seguridad.contrasena_anterior");
            // M03 (DEC-157): version_documento referencia cuenta_acceso
            // (cargado_por) y documento_empleado; documento_empleado referencia
            // empleado, periodo_laboral y tipo_documento. Las dos se limpian
            // antes de esas cuatro tablas, o el DELETE correspondiente falla
            // con la misma clase de fallo que ya cubre esta limpieza en general.
            sentencia.execute("DELETE FROM documental.version_documento");
            sentencia.execute("DELETE FROM documental.documento_empleado");
            // M14: notificaciones.notificacion referencia cuenta_acceso; se
            // limpia antes, mismo motivo que version_documento arriba.
            sentencia.execute("DELETE FROM notificaciones.notificacion");
            // M05: soporte_novedad referencia novedad_ausentismo; novedad_ausentismo
            // y saldo_vacaciones referencian empleado y periodo_laboral; asistencia.marcacion
            // referencia empleado y cuenta_acceso (registrada_por). Las cuatro se
            // limpian antes de esas tablas.
            sentencia.execute("DELETE FROM novedades.soporte_novedad");
            sentencia.execute("DELETE FROM novedades.novedad_ausentismo");
            sentencia.execute("DELETE FROM novedades.saldo_vacaciones");
            // M07 (CU-058): evento_acceso_no_resuelto.marcacion_id referencia
            // asistencia.marcacion ON DELETE RESTRICT (un evento reprocesado
            // queda ligado a la marcación que creó); se limpia antes, mismo
            // motivo que version_documento/documento_empleado arriba.
            // mapeo_identidad referencia empleado, se limpia antes de esa tabla.
            sentencia.execute("DELETE FROM asistencia.evento_acceso_no_resuelto");
            sentencia.execute("DELETE FROM asistencia.mapeo_identidad");
            sentencia.execute("DELETE FROM asistencia.marcacion");
            // M11: version_archivo.cargado_por referencia cuenta_acceso; se limpia
            // antes, mismo motivo que version_documento arriba. carpeta_biblioteca es
            // jerárquica y autorreferenciada (carpeta_padre_id, RESTRICT) y además
            // forma un ciclo con biblioteca_documental.carpeta_raiz_id (también
            // RESTRICT): un solo DELETE sin orden puede intentar borrar un padre antes
            // que su hijo dentro del mismo statement y fallar, así que primero se
            // rompe el ciclo con la raíz y luego se borra por niveles, de hoja hacia
            // la raíz, hasta que no quede ninguna.
            sentencia.execute("DELETE FROM biblioteca.version_archivo");
            sentencia.execute("DELETE FROM biblioteca.archivo_biblioteca");
            sentencia.execute("UPDATE biblioteca.biblioteca_documental SET carpeta_raiz_id = NULL");
            int carpetasBorradas;
            do {
                carpetasBorradas = sentencia.executeUpdate(
                        "DELETE FROM biblioteca.carpeta_biblioteca c WHERE NOT EXISTS "
                      + "(SELECT 1 FROM biblioteca.carpeta_biblioteca h WHERE h.carpeta_padre_id = c.id)");
            } while (carpetasBorradas > 0);
            sentencia.execute("DELETE FROM biblioteca.biblioteca_documental");
            sentencia.execute("DELETE FROM seguridad.cuenta_acceso");
            // CU-121 puede dejar la configuración de anticipación en cualquier
            // estado; se restablece a los tres hitos por defecto (RF-NOT-07)
            // para que los demás módulos (CU-030, CU-037) sigan encontrando la
            // configuración con la que fueron escritos.
            sentencia.execute("DELETE FROM notificaciones.hito_anticipacion");
            sentencia.execute("INSERT INTO notificaciones.hito_anticipacion (configuracion_id, cantidad, unidad) "
                  + "VALUES (1, 1, 'MESES'), (1, 15, 'DIAS_CALENDARIO'), (1, 8, 'DIAS_CALENDARIO')");
            sentencia.execute("DELETE FROM empleados.solicitud_campo");
            sentencia.execute("DELETE FROM empleados.solicitud_habilitacion");
            sentencia.execute("DELETE FROM empleados.periodo_laboral");
            sentencia.execute("DELETE FROM empleados.empleado");
            // tipo_documento_cargo referencia empleados.cargo: se limpia antes,
            // no después, de "DELETE FROM empleados.cargo". Solo los tipos que
            // crean las pruebas HTTP (todos terminan en «HTTP»): los catorce
            // del catálogo inicial (V11) se conservan, porque
            // TiposDeDocumentoComoAplicacionTest depende de que sigan ahí para
            // reproducir el defecto que corrigió DEC-157 (los tres
            // CONDICIONADO_AL_CARGO sin cargos de la carga inicial).
            sentencia.execute(
                    "DELETE FROM documental.tipo_documento_formato WHERE tipo_documento_id IN "
                  + "(SELECT id FROM documental.tipo_documento WHERE nombre LIKE '%HTTP'::citext)");
            sentencia.execute(
                    "DELETE FROM documental.tipo_documento_cargo WHERE tipo_documento_id IN "
                  + "(SELECT id FROM documental.tipo_documento WHERE nombre LIKE '%HTTP'::citext)");
            sentencia.execute("DELETE FROM documental.tipo_documento WHERE nombre LIKE '%HTTP'::citext");
            sentencia.execute("DELETE FROM empleados.cargo");
            sentencia.execute(
                    "DELETE FROM empleados.elemento_catalogo e USING empleados.catalogo_parametrico p "
                  + "WHERE p.id = e.catalogo_parametrico_id AND p.codigo = 'TURNO'");
        }
    }
}
