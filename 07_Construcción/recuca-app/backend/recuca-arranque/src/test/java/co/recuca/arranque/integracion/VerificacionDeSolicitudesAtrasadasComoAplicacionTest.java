package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import co.recuca.seguridad.aplicacion.casodeuso.AprovisionarCuentasAdministradoras;
import co.recuca.seguridad.aplicacion.casodeuso.AutenticarCuenta;
import co.recuca.seguridad.aplicacion.casodeuso.CambiarContrasena;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ampliación de CU-013/CU-025/CU-030 por HTTP y conectados como
 * {@code recuca_app} (DEC-133): la alerta de solicitud vigente atrasada, a
 * pedido directo de Sofía.
 *
 * <p>Mismo criterio que {@code VerificacionDeVencimientosComoAplicacionTest}:
 * el disparador manual ejerce la misma escritura que el programado, y es la
 * única vía por la que esta escritura se puede probar por HTTP. {@code
 * creada_en}/{@code resuelta_en} se retroceden por SQL directo —no hay reloj
 * falso en este escenario— para que el umbral de 8 días quede alcanzado o no,
 * según la prueba.</p>
 */
@DisplayName("Ampliación CU-013/CU-025/CU-030 · alerta de solicitud atrasada por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class VerificacionDeSolicitudesAtrasadasComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Atrasadas-2026*";

    private String tokenAdmin;
    private String tokenTitular;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;
    private long activoId;
    private long tipoDocumentoId;
    private long tipoDocumentoRecienteId;

    private long solicitudCargaAtrasadaId;
    private long solicitudCargaRecienteId;
    private long solicitudActualizacionAtrasadaId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de atrasadas', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de atrasadas'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de atrasadas', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8822440001", "admin.atrasadas@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.atrasadas@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8822440001"),
                "respaldo.atrasadas@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-atrasadas")));
        tokenAdmin = sesionPlena("admin.atrasadas@recuca.com", "8822440001");

        EmpleadoId activo = alta("8822440002", "activo.atrasadas@recuca.com", "Activo");
        activoId = activo.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(activo, null));
        tokenTitular = sesionPlena("activo.atrasadas@recuca.com", "8822440002");

        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Certificado prueba atrasadas HTTP', 'OPCIONAL')");
        tipoDocumentoId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Certificado prueba atrasadas HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Certificado prueba atrasadas reciente HTTP', 'OPCIONAL')");
        tipoDocumentoRecienteId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Certificado prueba atrasadas reciente HTTP'"
              + "::citext", Long.class);

        // Solicitud de carga VIGENTE hace 10 días: cruza el umbral de 8.
        solicitudCargaAtrasadaId = crearSolicitudDeCarga(tipoDocumentoId);
        jdbc.update("UPDATE empleados.solicitud_habilitacion SET creada_en = now() - interval '10 days' WHERE id = ?",
                solicitudCargaAtrasadaId);

        // Otra VIGENTE hace 3 días (otro tipo, para no chocar con CU-022 FE-01): todavía no cruza el umbral.
        solicitudCargaRecienteId = crearSolicitudDeCarga(tipoDocumentoRecienteId);
        jdbc.update("UPDATE empleados.solicitud_habilitacion SET creada_en = now() - interval '3 days' WHERE id = ?",
                solicitudCargaRecienteId);

        // Solicitud de actualización VIGENTE hace 9 días: cruza el umbral.
        solicitudActualizacionAtrasadaId = crearSolicitudDeActualizacion();
        jdbc.update("UPDATE empleados.solicitud_habilitacion SET creada_en = now() - interval '9 days' WHERE id = ?",
                solicitudActualizacionAtrasadaId);
    }

    private long crearSolicitudDeCarga(long tipoDocumentoId) {
        Respuesta r = post("/api/documental/solicitudes-de-carga",
                """
                {"empleadoId":%d,"tipoDocumentoId":%d}""".formatted(activoId, tipoDocumentoId), tokenAdmin);
        JsonNode n = JSON.readTree(r.cuerpo);
        if (n.get("id") == null) {
            throw new IllegalStateException("No se pudo crear la solicitud de prueba: " + r.estado + " " + r.cuerpo);
        }
        return n.get("id").asLong();
    }

    private long crearSolicitudDeActualizacion() {
        Respuesta r = post("/api/solicitudes",
                """
                {"empleadoId":%d,"campos":["celular"]}""".formatted(activoId), tokenAdmin);
        return JSON.readTree(r.cuerpo).get("id").asLong();
    }

    @Test @Order(1)
    @DisplayName("Un empleado no dispara ninguna de las dos verificaciones: 403")
    void empleadoNoDispara() {
        assertThat(post("/api/documental/verificaciones-de-solicitudes-de-carga", null, tokenTitular).estado)
                .isEqualTo(403);
        assertThat(post("/api/solicitudes/verificaciones-de-atraso", null, tokenTitular).estado)
                .isEqualTo(403);
    }

    @Test @Order(2)
    @DisplayName("CU-025/CU-030 ampliado · primera ejecución: alerta solo la solicitud de carga de hace 10 días")
    void primeraEjecucionDeCarga() throws Exception {
        Respuesta r = post("/api/documental/verificaciones-de-solicitudes-de-carga", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("alertasEmitidas").asInt()).isEqualTo(1);
        assertThat(n.get("solicitudesConError").asInt()).isEqualTo(0);
        // Evaluadas: las dos VIGENTE de carga (la atrasada y la reciente).
        assertThat(n.get("solicitudesEvaluadas").asInt()).isEqualTo(2);

        Integer avisoDeLaAtrasada = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.aviso_vencimiento_emitido
                 WHERE entidad_tipo = 'SOLICITUD_HABILITACION' AND entidad_id = ?
                   AND hito_cantidad = 8 AND hito_unidad = 'DIAS_CALENDARIO'
                """, Integer.class, solicitudCargaAtrasadaId);
        assertThat(avisoDeLaAtrasada).isEqualTo(1);

        Integer avisoDeLaReciente = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.aviso_vencimiento_emitido
                 WHERE entidad_tipo = 'SOLICITUD_HABILITACION' AND entidad_id = ?
                """, Integer.class, solicitudCargaRecienteId);
        assertThat(avisoDeLaReciente).isEqualTo(0);
    }

    @Test @Order(3)
    @DisplayName("Segunda ejecución, mismo día: idempotente, cero alertas nuevas de carga")
    void segundaEjecucionDeCargaEsIdempotente() throws Exception {
        Respuesta r = post("/api/documental/verificaciones-de-solicitudes-de-carga", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("alertasEmitidas").asInt()).isEqualTo(0);

        Integer avisosTotales = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'SOLICITUD_HABILITACION'",
                Integer.class);
        assertThat(avisosTotales).as("ningún aviso de carga se duplicó").isEqualTo(1);
    }

    @Test @Order(4)
    @DisplayName("CU-013/CU-030 ampliado · la solicitud de actualización de hace 9 días también se alerta")
    void primeraEjecucionDeActualizacion() throws Exception {
        Respuesta r = post("/api/solicitudes/verificaciones-de-atraso", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("alertasEmitidas").asInt()).isEqualTo(1);
        assertThat(n.get("solicitudesEvaluadas").asInt()).isEqualTo(1);

        Integer avisoTotal = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.aviso_vencimiento_emitido
                 WHERE entidad_tipo = 'SOLICITUD_HABILITACION' AND entidad_id = ?
                """, Integer.class, solicitudActualizacionAtrasadaId);
        assertThat(avisoTotal).isEqualTo(1);
    }

    @Test @Order(5)
    @DisplayName("Las dos alertas quedan auditadas y notificadas al empleado")
    void quedaAuditadoYNotificado() {
        Integer alertasAuditadas = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria "
              + "WHERE accion = 'ALERTA_EMITIDA' AND entidad_tipo = 'solicitud_habilitacion'", Integer.class);
        assertThat(alertasAuditadas).isEqualTo(2);

        Integer notificaciones = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion n
                 JOIN seguridad.cuenta_acceso c ON c.id = n.destinatario_cuenta_id
                 WHERE c.empleado_id = ? AND n.tipo = 'SOLICITUD_HABILITACION'
                """, Integer.class, activoId);
        // Al menos las dos del recordatorio (puede haber más, de la creación de las solicitudes).
        assertThat(notificaciones).isGreaterThanOrEqualTo(2);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, "3005550003"), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
                .empleado().id().orElseThrow();
    }

    private CuentaAccesoId cuentaDe(String correo) {
        return CuentaAccesoId.de(jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext",
                Long.class, correo));
    }

    private String sesionPlena(String correo, String credencialInicial) {
        autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(credencialInicial), "127.0.0.1"));
        cambiar.ejecutar(new CambiarContrasena.Peticion(cuentaDe(correo),
                ContrasenaEnClaro.deTextoDelBorde(credencialInicial),
                ContrasenaEnClaro.deTextoDelBorde(CLAVE), null));
        return autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(CLAVE), "127.0.0.1")).token().valor();
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }

    private DatosDeLaFicha ficha(String correo, String nombres, String celular) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Prueba", LocalDate.of(1991, 3, 20), correo, celular),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Contacto Prueba", "3004449999", "Madre"),
                new DatosLaborales(CargoId.de(cargoIdParaLaFicha), ElementoId.de(turnoIdParaLaFicha),
                        new BigDecimal("2100000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")), ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")), ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")), ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")), null, "Envigado", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private record Respuesta(int estado, String cuerpo) {}

    private Respuesta post(String ruta, String cuerpoJson, String token) {
        var peticion = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri(ruta)
                .header("Authorization", "Bearer " + token);
        if (cuerpoJson != null) peticion = peticion.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(cuerpoJson);
        return peticion.exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
