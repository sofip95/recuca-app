package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-058 · mapeo de identidad biométrica, por HTTP y conectado como
 * {@code recuca_app} (DEC-133).
 *
 * <p>No escribe en la base local de nadie: Testcontainers, desechable al
 * terminar.</p>
 */
@DisplayName("M07 · mapeo de identidad (CU-058) por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MapeoDeIdentidadComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Mapeo-2026*";

    private String tokenAdmin;
    private String tokenTitular;
    private long cargoId;
    private long turnoIdParaLaFicha;

    private long activoId;
    private long otroActivoId;
    private long cuartoActivoId;
    private long retiradoId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de mapeo', 'Administración', 'ACTIVO')");
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de mapeo'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de mapeo', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8844590001", "admin.mapeo@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.mapeo@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8844590001"),
                "respaldo.mapeo@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-mapeo")));
        tokenAdmin = sesionPlena("admin.mapeo@recuca.com", "8844590001");

        EmpleadoId titular = alta("8844590002", "titular.mapeo@recuca.com", "Titular");
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(titular, null));
        tokenTitular = sesionPlena("titular.mapeo@recuca.com", "8844590002");

        EmpleadoId activo = alta("8844590003", "activo.mapeo@recuca.com", "Activo");
        activoId = activo.valor();

        EmpleadoId otroActivo = alta("8844590004", "otro.mapeo@recuca.com", "Otro");
        otroActivoId = otroActivo.valor();

        EmpleadoId cuartoActivo = alta("8844590006", "cuarto.mapeo@recuca.com", "Cuarto");
        cuartoActivoId = cuartoActivo.valor();

        EmpleadoId retirado = alta("8844590005", "retirado.mapeo@recuca.com", "Retirado");
        retiradoId = retirado.valor();
        jdbc.update("UPDATE empleados.periodo_laboral SET estado = 'CERRADO', fecha_retiro = CURRENT_DATE "
                  + "WHERE empleado_id = ?", retiradoId);
        jdbc.update("UPDATE empleados.empleado SET estado = 'RETIRADO' WHERE id = ?", retiradoId);
    }

    // ==================================================================
    // CU-058 paso 2 · listar para configuración
    // ==================================================================

    @Test @Order(1)
    @DisplayName("CU-058 paso 2 · listar: los activos aparecen, sin identificador todavía")
    void listarMuestraActivosSinIdentificador() throws Exception {
        Respuesta r = get("/api/asistencia/mapeo-de-identidad", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.isArray()).isTrue();

        JsonNode fila = filaDe(n, activoId);
        assertThat(fila).isNotNull();
        assertThat(fila.get("identificadorDispositivo").isNull()).isTrue();
    }

    @Test @Order(2)
    @DisplayName("Un empleado no consulta el mapeo: 403")
    void empleadoNoConsultaElMapeo() {
        Respuesta r = get("/api/asistencia/mapeo-de-identidad", tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    // ==================================================================
    // CU-058 pasos 4 a 6 · asignar
    // ==================================================================

    private static final String IDENTIFICADOR_1 = "553010889385597952";

    @Test @Order(3)
    @DisplayName("CU-058 · asignar un identificador nuevo: 200, sin eventos que reprocesar")
    void asignarIdentificadorNuevo() throws Exception {
        Respuesta r = asignar(IDENTIFICADOR_1, activoId, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("empleadoId").asLong()).isEqualTo(activoId);
        assertThat(n.get("identificadorDispositivo").asString()).isEqualTo(IDENTIFICADOR_1);
        assertThat(n.get("eventosReprocesados").asInt()).isZero();
    }

    @Test @Order(4)
    @DisplayName("Tras asignar, el listado muestra el identificador del empleado")
    void elListadoMuestraElIdentificadorAsignado() throws Exception {
        Respuesta r = get("/api/asistencia/mapeo-de-identidad", tokenAdmin);
        JsonNode fila = filaDe(JSON.readTree(r.cuerpo), activoId);
        assertThat(fila.get("identificadorDispositivo").asString()).isEqualTo(IDENTIFICADOR_1);
    }

    @Test @Order(5)
    @DisplayName("Asignar el mismo identificador al mismo empleado: 200, sin cambios ni reproceso")
    void asignarElMismoNoCambiaNada() throws Exception {
        Respuesta r = asignar(IDENTIFICADOR_1, activoId, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("eventosReprocesados").asInt()).isZero();
    }

    @Test @Order(6)
    @DisplayName("FE-01 · el identificador ya pertenece a otro empleado: 409 IDENTIFICADOR_YA_ASOCIADO")
    void identificadorYaAsociadoAOtroEmpleado() throws Exception {
        Respuesta r = asignar(IDENTIFICADOR_1, otroActivoId, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("IDENTIFICADOR_YA_ASOCIADO");
        assertThat(n.get("detail").asString()).contains("Activo Apellido");
    }

    @Test @Order(7)
    @DisplayName("FE-02 · empleado retirado: 409 EMPLEADO_RETIRADO")
    void noSeAsignaAUnRetirado() throws Exception {
        Respuesta r = asignar("553021806622041088", retiradoId, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("EMPLEADO_RETIRADO");
    }

    @Test @Order(8)
    @DisplayName("Empleado inexistente: 409 EMPLEADO_INEXISTENTE")
    void empleadoInexistente() {
        Respuesta r = asignar("999999999999999999", 999999L, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("EMPLEADO_INEXISTENTE");
    }

    @Test @Order(9)
    @DisplayName("Un empleado no asigna identificadores: 403")
    void empleadoNoAsigna() {
        Respuesta r = asignar("999999999999999998", activoId, tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    @Test @Order(10)
    @DisplayName("La asignación queda auditada con MAPEO_IDENTIDAD_ASIGNADO")
    void laAsignacionQuedaAuditada() {
        var fila = jdbc.queryForMap("""
                SELECT accion FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'mapeo_identidad' AND accion = 'MAPEO_IDENTIDAD_ASIGNADO'
                 LIMIT 1
                """);
        assertThat(fila.get("accion")).isEqualTo("MAPEO_IDENTIDAD_ASIGNADO");
    }

    // ==================================================================
    // CU-058 paso 3 y 7 · identificadores pendientes y su reproceso
    // ==================================================================

    private static final String IDENTIFICADOR_PENDIENTE = "602614954088018944";

    @Test @Order(11)
    @DisplayName("CU-058 paso 3 · pendientes: agrupa por identificador, con conteo y más reciente")
    void pendientesAgrupaPorIdentificador() throws Exception {
        Instant hace2h = Instant.now().minus(2, ChronoUnit.HOURS);
        Instant hace5h = Instant.now().minus(5, ChronoUnit.HOURS);
        sembrarEventoNoResuelto(IDENTIFICADOR_PENDIENTE, hace5h, "evt-" + IDENTIFICADOR_PENDIENTE + "-1", 0);
        sembrarEventoNoResuelto(IDENTIFICADOR_PENDIENTE, hace2h, "evt-" + IDENTIFICADOR_PENDIENTE + "-2", 0);

        Respuesta r = get("/api/asistencia/mapeo-de-identidad/pendientes", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        JsonNode fila = null;
        for (JsonNode f : n) {
            if (f.get("identificadorDispositivo").asString().equals(IDENTIFICADOR_PENDIENTE)) fila = f;
        }
        assertThat(fila).as("el identificador sembrado aparece en pendientes").isNotNull();
        assertThat(fila.get("cantidad").asLong()).isEqualTo(2);
    }

    @Test @Order(12)
    @DisplayName("CU-058 paso 7 · asignar reprocesa los eventos no resueltos de ese identificador")
    void asignarReprocesaLosNoResueltos() throws Exception {
        Respuesta r = asignar(IDENTIFICADOR_PENDIENTE, otroActivoId, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("eventosReprocesados").asInt()).isEqualTo(2);

        Long marcaciones = jdbc.queryForObject(
                "SELECT COUNT(*) FROM asistencia.marcacion WHERE empleado_id = ? AND identificador_dispositivo = ?",
                Long.class, otroActivoId, IDENTIFICADOR_PENDIENTE);
        assertThat(marcaciones).isEqualTo(2L);

        Long pendientesRestantes = jdbc.queryForObject("""
                SELECT COUNT(*) FROM asistencia.evento_acceso_no_resuelto
                 WHERE identificador_dispositivo = ? AND estado = 'NO_RESUELTO'
                """, Long.class, IDENTIFICADOR_PENDIENTE);
        assertThat(pendientesRestantes).isZero();
    }

    // ==================================================================
    // CU-058 FA-02 · reasignar
    // ==================================================================

    @Test @Order(13)
    @DisplayName("FA-02 · reasignar: 200 aunque el identificador ya esté activo para otro, sin FE-01")
    void reasignarNoBloqueaPorFE01() throws Exception {
        Respuesta r = reasignar(IDENTIFICADOR_1, cuartoActivoId, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("empleadoId").asLong()).isEqualTo(cuartoActivoId);
        assertThat(n.get("identificadorDispositivo").asString()).isEqualTo(IDENTIFICADOR_1);
    }

    @Test @Order(14)
    @DisplayName("Tras reasignar, el listado ya no muestra ese identificador para el empleado anterior")
    void elAnteriorQuedaSinEseIdentificador() throws Exception {
        Respuesta r = get("/api/asistencia/mapeo-de-identidad", tokenAdmin);
        JsonNode filaAnterior = filaDe(JSON.readTree(r.cuerpo), activoId);
        assertThat(filaAnterior.get("identificadorDispositivo").isNull()).isTrue();

        JsonNode filaNueva = filaDe(JSON.readTree(r.cuerpo), cuartoActivoId);
        assertThat(filaNueva.get("identificadorDispositivo").asString()).isEqualTo(IDENTIFICADOR_1);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, "3005550004"), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
                .empleado().id().orElseThrow();
    }

    private co.recuca.compartido.dominio.CuentaAccesoId cuentaDe(String correo) {
        return co.recuca.compartido.dominio.CuentaAccesoId.de(jdbc.queryForObject(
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
                new Identidad(nombres, "Apellido", LocalDate.of(1991, 3, 20), correo, celular),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Contacto Prueba", "3004449999", "Madre"),
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoIdParaLaFicha),
                        new BigDecimal("2100000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")), ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")), ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")), ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")), null, "Envigado", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private void sembrarEventoNoResuelto(String identificador, Instant ocurridoEn, String idEventoExterno,
                                         int direction) {
        jdbc.update("""
                INSERT INTO asistencia.evento_acceso_no_resuelto
                    (identificador_dispositivo, ocurrido_en, id_evento_externo, carga_original)
                VALUES (?, ?, ?, ?::jsonb)
                """, identificador, java.sql.Timestamp.from(ocurridoEn), idEventoExterno,
                "{\"direction\": " + direction + "}");
    }

    private static JsonNode filaDe(JsonNode lista, long empleadoId) {
        for (JsonNode f : lista) {
            if (f.get("empleadoId").asLong() == empleadoId) return f;
        }
        return null;
    }

    private record Respuesta(int estado, String cuerpo) {}

    private RestClient cliente() {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build();
    }

    private Respuesta asignar(String identificadorDispositivo, long empleadoId, String token) {
        return cliente().post().uri("/api/asistencia/mapeo-de-identidad")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpoDePeticion(identificadorDispositivo, empleadoId))
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta reasignar(String identificadorDispositivo, long empleadoId, String token) {
        return cliente().post().uri("/api/asistencia/mapeo-de-identidad/reasignar")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpoDePeticion(identificadorDispositivo, empleadoId))
                .exchange((pet, res) -> cuerpo(res));
    }

    private static String cuerpoDePeticion(String identificadorDispositivo, long empleadoId) {
        return "{\"identificadorDispositivo\":\"" + identificadorDispositivo + "\",\"empleadoId\":" + empleadoId + "}";
    }

    private Respuesta get(String ruta, String token) {
        return cliente().get().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
