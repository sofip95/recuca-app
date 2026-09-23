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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * M14 por HTTP y conectado como {@code recuca_app} (DEC-133).
 *
 * <p>CU-119 no tiene endpoint propio (es un subproceso «include»): se
 * verifica indirectamente disparando el mismo proceso que {@code
 * VerificacionDeVencimientosComoAplicacionTest} usa para CU-030 y
 * comprobando que la bandeja del administrador recibe la notificación
 * (NotificadorDocumentalPorNotificaciones). CU-120 y CU-121 sí tienen
 * endpoint propio y se prueban directamente.</p>
 */
@DisplayName("M14 · bandeja y configuración de anticipación por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class NotificacionesComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Notificaciones-2026*";

    private String tokenAdmin;
    private String tokenTitular;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;
    private long notificacionId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de notificaciones', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de notificaciones'::citext", Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de notificaciones', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8833580001", "admin.notificaciones@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.notificaciones@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8833580001"),
                "respaldo.notificaciones@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-notif")));
        tokenAdmin = sesionPlena("admin.notificaciones@recuca.com", "8833580001");

        EmpleadoId titular = alta("8833580002", "titular.notificaciones@recuca.com", "Titular");
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(titular, null));
        tokenTitular = sesionPlena("titular.notificaciones@recuca.com", "8833580002");

        long tipoDocumentoId = tipoDocumento("Certificado prueba notificaciones HTTP");
        long documentoId = cargarConTipo(titular.valor(), tipoDocumentoId, LocalDate.now().plusDays(8), "notif.pdf");
        // Mismo recurso que VerificacionDeVencimientosComoAplicacionTest: sin
        // esto, un documento que vence en 8 días también tiene sus hitos de 15
        // días y de 1 mes en el pasado, y los tres se emitirían de una vez
        // (FE-01). Se pre-registran los dos anteriores para que la verificación
        // de esta prueba aporte una sola notificación nueva, la de 8 días.
        jdbc.update("INSERT INTO compartido.aviso_vencimiento_emitido (entidad_tipo, entidad_id, hito_cantidad, hito_unidad) "
                  + "VALUES ('DOCUMENTO', ?, 1, 'MESES'), ('DOCUMENTO', ?, 15, 'DIAS_CALENDARIO')",
                documentoId, documentoId);
    }

    // ------------------------------------------------------------------
    // CU-119 (indirecto) y CU-120
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("Antes de verificar vencimientos, la bandeja del administrador solo tiene los avisos de "
               + "seguridad de las dos cuentas creadas en el escenario (CU-003/CU-130, RF-USR-15)")
    void bandejaAlInicioSoloTraeSeguridad() throws Exception {
        Respuesta r = get("/api/notificaciones", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n).hasSize(2);
        assertThat(n).allSatisfy(a -> assertThat(a.get("tipo").asString()).isEqualTo("SEGURIDAD_DE_CUENTA"));
        assertThat(contarNoLeidas(tokenAdmin)).isEqualTo(2);

        Respuesta soloDocumentos = get("/api/notificaciones?tipo=DOCUMENTO_PROXIMO_A_VENCER", tokenAdmin);
        assertThat(JSON.readTree(soloDocumentos.cuerpo)).isEmpty();
    }

    @Test @Order(2)
    @DisplayName("CU-030 dispara CU-119: el administrador recibe la notificación del documento próximo a vencer")
    void verificarVencimientosGeneraLaNotificacion() throws Exception {
        Respuesta verificacion = post("/api/documental/verificaciones-de-vencimiento", tokenAdmin);
        assertThat(verificacion.estado).isEqualTo(200);

        Respuesta bandeja = get("/api/notificaciones?tipo=DOCUMENTO_PROXIMO_A_VENCER", tokenAdmin);
        JsonNode n = JSON.readTree(bandeja.cuerpo);
        assertThat(n).hasSize(1);
        assertThat(n.get(0).get("tipo").asString()).isEqualTo("DOCUMENTO_PROXIMO_A_VENCER");
        assertThat(n.get(0).get("estado").asString()).isEqualTo("NO_LEIDA");
        assertThat(n.get(0).get("canal").asString()).isEqualTo("INTERNO");
        notificacionId = n.get(0).get("id").asLong();

        // 2 de seguridad (ya en la bandeja) + 1 del documento = 3.
        assertThat(contarNoLeidas(tokenAdmin)).isEqualTo(3);

        Integer generadas = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'NOTIFICACION_GENERADA'",
                Integer.class);
        assertThat(generadas).isEqualTo(3);
    }

    @Test @Order(3)
    @DisplayName("RN-09 · el titular no ve ninguna notificación dirigida al administrador")
    void rn09LaBandejaEsPropia() throws Exception {
        Respuesta bandejaTitular = get("/api/notificaciones", tokenTitular);
        assertThat(JSON.readTree(bandejaTitular.cuerpo)).isEmpty();
        assertThat(contarNoLeidas(tokenTitular)).isZero();
    }

    @Test @Order(4)
    @DisplayName("RN-09 · abrir por id la notificación de otro responde 404, no 403")
    void rn09AbrirLaDeOtroResponde404() {
        Respuesta r = post("/api/notificaciones/" + notificacionId + "/leida", tokenTitular);
        assertThat(r.estado).isEqualTo(404);
    }

    @Test @Order(5)
    @DisplayName("CU-120 · abrir la notificación la marca como leída")
    void abrirMarcaComoLeida() throws Exception {
        Respuesta r = post("/api/notificaciones/" + notificacionId + "/leida", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("LEIDA");
        assertThat(n.get("leidaEn").isNull()).isFalse();

        // Quedan las 2 de seguridad, todavía sin leer.
        assertThat(contarNoLeidas(tokenAdmin)).isEqualTo(2);
    }

    @Test @Order(6)
    @DisplayName("CU-120 FA-01 · filtrar la bandeja por estado")
    void filtrarPorEstado() throws Exception {
        Respuesta noLeidas = get("/api/notificaciones?estado=NO_LEIDA", tokenAdmin);
        assertThat(JSON.readTree(noLeidas.cuerpo)).hasSize(2);

        Respuesta leidas = get("/api/notificaciones?estado=LEIDA", tokenAdmin);
        assertThat(JSON.readTree(leidas.cuerpo)).hasSize(1);
    }

    // ------------------------------------------------------------------
    // CU-121
    // ------------------------------------------------------------------

    @Test @Order(7)
    @DisplayName("CU-121 · los hitos por defecto son un mes, quince y ocho días")
    void hitosPorDefecto() throws Exception {
        Respuesta r = get("/api/notificaciones/configuracion-de-anticipacion", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n).hasSize(3);
    }

    @Test @Order(8)
    @DisplayName("Un empleado no administra la configuración: 403")
    void empleadoNoConfiguraLaAnticipacion() {
        assertThat(get("/api/notificaciones/configuracion-de-anticipacion", tokenTitular).estado).isEqualTo(403);
        assertThat(put("""
                {"hitos":[{"cantidad":1,"unidad":"MESES"}]}""", tokenTitular).estado).isEqualTo(403);
    }

    @Test @Order(9)
    @DisplayName("CU-121 FE-01 · una configuración vacía se rechaza (409)")
    void sinHitosSeRechaza() {
        Respuesta r = put("""
                {"hitos":[]}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(10)
    @DisplayName("CU-121 FE-02 · un hito duplicado se rechaza (409)")
    void hitoDuplicadoSeRechaza() {
        Respuesta r = put("""
                {"hitos":[{"cantidad":10,"unidad":"DIAS_CALENDARIO"},{"cantidad":10,"unidad":"DIAS_CALENDARIO"}]}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(11)
    @DisplayName("CU-121 FE-02 · un hito no positivo se rechaza (409)")
    void hitoNoPositivoSeRechaza() {
        Respuesta r = put("""
                {"hitos":[{"cantidad":0,"unidad":"DIAS_CALENDARIO"}]}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(12)
    @DisplayName("CU-121 pasos 3 a 6 · sustituir la configuración y auditar con los valores anteriores")
    void actualizarLaConfiguracion() throws Exception {
        Respuesta r = put("""
                {"hitos":[{"cantidad":20,"unidad":"DIAS_CALENDARIO"},{"cantidad":2,"unidad":"MESES"}]}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n).hasSize(2);

        var auditado = jdbc.queryForMap("""
                SELECT valor_anterior, valor_nuevo, origen_cambio FROM compartido.registro_auditoria
                 WHERE accion = 'ANTICIPACION_CONFIGURADA' ORDER BY ocurrido_en DESC LIMIT 1
                """);
        assertThat(auditado.get("valor_anterior").toString()).contains("15 DIAS_CALENDARIO");
        assertThat(auditado.get("valor_nuevo").toString()).contains("20 DIAS_CALENDARIO");
        assertThat(auditado.get("origen_cambio")).isEqualTo("ADMINISTRADOR");
    }

    @Test @Order(13)
    @DisplayName("CU-121 FA-01 · restablecer vuelve a un mes, quince y ocho días")
    void restablecerPorDefecto() throws Exception {
        Respuesta r = post("/api/notificaciones/configuracion-de-anticipacion/restablecer", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo)).hasSize(3);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private static byte[] pdf() {
        return ("%PDF-1.4\n%%contenido de prueba, no es un PDF válido de verdad, "
                + "solo necesita la firma de cabecera%%EOF").getBytes(StandardCharsets.UTF_8);
    }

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

    private long tipoDocumento(String nombre) {
        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) VALUES (?, 'OPCIONAL')", nombre);
        long id = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = ?::citext", Long.class, nombre);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')", id);
        return id;
    }

    private long cargarConTipo(long empleadoId, long tipoDocumentoId, LocalDate fechaVencimiento, String nombreArchivo) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("tipoDocumentoId", String.valueOf(tipoDocumentoId));
        partes.add("nombre", nombreArchivo);
        partes.add("tieneVencimiento", "true");
        partes.add("fechaVencimiento", fechaVencimiento.toString());
        HttpHeaders cabecerasArchivo = new HttpHeaders();
        cabecerasArchivo.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(pdf()) {
            @Override
            public String getFilename() { return nombreArchivo; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabecerasArchivo));

        Respuesta r = cliente().post().uri("/api/documental/empleados/{empleadoId}/documentos", empleadoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
        try {
            return JSON.readTree(r.cuerpo).get("id").asLong();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo preparar el documento de prueba: " + r.cuerpo, e);
        }
    }

    private long contarNoLeidas(String token) throws Exception {
        return Long.parseLong(get("/api/notificaciones/no-leidas/contador", token).cuerpo);
    }

    private record Respuesta(int estado, String cuerpo) {}

    private RestClient cliente() {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build();
    }

    private Respuesta get(String ruta, String token) {
        return cliente().get().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta post(String ruta, String token) {
        return cliente().post().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta put(String json, String token) {
        return cliente().put().uri("/api/notificaciones/configuracion-de-anticipacion")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
