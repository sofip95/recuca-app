package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import co.recuca.seguridad.aplicacion.casodeuso.AprovisionarCuentasAdministradoras;
import co.recuca.seguridad.aplicacion.casodeuso.AutenticarCuenta;
import co.recuca.seguridad.aplicacion.casodeuso.CambiarContrasena;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterAll;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * M09 (CU-071 a CU-083) por HTTP y conectados como {@code recuca_app} (DEC-133,
 * DEC-205), con un servidor SMTP en memoria (GreenMail) en lugar de MailHog:
 * el correo sale de verdad por SMTP y aquí se lee lo que llegó.
 *
 * <p>El reloj es el real: las sesiones se fechan hoy (ventana de todo el día),
 * mañana (la convocatoria del día anterior) o en el mes anterior (histórico,
 * FE-03), calculados al correr.</p>
 */
@DisplayName("M09 · capacitaciones por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CapacitacionesComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    private static final GreenMail CORREO = new GreenMail(ServerSetupTest.SMTP.dynamicPort());

    static {
        CORREO.start();
    }

    @DynamicPropertySource
    static void correo(DynamicPropertyRegistry registro) {
        registro.add("recuca.correo.smtp-host", () -> "127.0.0.1");
        registro.add("recuca.correo.smtp-puerto", () -> String.valueOf(CORREO.getSmtp().getPort()));
        registro.add("recuca.web.url-publica", () -> "http://recuca.prueba:4200");
    }

    @AfterAll
    static void detenerCorreo() {
        CORREO.stop();
    }

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro registrarRetiro;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Capacitaciones-2026*";
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");

    private final LocalDate hoy = LocalDate.now(BOGOTA);
    private final YearMonth mesActual = YearMonth.from(hoy);

    private String tokenAdmin;
    private String tokenB;
    private long cargoOperario;
    private long turnoId;
    private long adminId, empleadoAId, empleadoBId, empleadoCId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) VALUES ('Operario M09', 'Planta', 'ACTIVO')");
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) VALUES ('Jefe M09', 'Gerencia', 'ACTIVO')");
        cargoOperario = jdbc.queryForObject("SELECT id FROM empleados.cargo WHERE nombre = 'Operario M09'::citext", Long.class);
        long cargoJefe = jdbc.queryForObject("SELECT id FROM empleados.cargo WHERE nombre = 'Jefe M09'::citext", Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno M09', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoId = elementoDe("TURNO");

        EmpleadoId admin = alta("8877660001", "admin.m09@recuca.com", "Admin", cargoJefe);
        adminId = admin.valor();
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.m09@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8877660001"),
                "respaldo.m09@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-m09")));
        tokenAdmin = sesionPlena("admin.m09@recuca.com", "8877660001");

        empleadoAId = alta("8877660002", "a.m09@recuca.com", "Ana", cargoOperario).valor();   // sin cuenta
        EmpleadoId b = alta("8877660003", "b.m09@recuca.com", "Beto", cargoOperario);
        empleadoBId = b.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(b, null));
        tokenB = sesionPlena("b.m09@recuca.com", "8877660003");
        empleadoCId = alta("8877660004", "c.m09@recuca.com", "Ciro", cargoOperario).valor();
        registrarRetiro.ejecutar(EmpleadoId.de(empleadoCId), hoy, MotivoDeRetiro.RENUNCIA, null,
                ActorDeLaOperacion.SISTEMA);
    }

    private long actividadId;
    private long sesionHoyId;
    private long sesionHistoricaId = -1;
    private String codigoQr;
    private String codigoAnterior;
    private long asistenciaB;
    private long cuestionarioV1;

    // ==================================================================
    // CU-071
    // ==================================================================

    @Test @Order(1)
    @DisplayName("CU-071 paso 6 · la vista previa resuelve solo empleados activos del cargo (RN-11)")
    void vistaPrevia() throws Exception {
        Respuesta r = postJson("/api/capacitaciones/actividades/vista-previa-destinatarios",
                "{\"tipo\":\"POR_CARGO\",\"cargoIds\":[" + cargoOperario + "]}", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        List<Long> ids = new ArrayList<>();
        JSON.readTree(r.cuerpo).forEach(n -> ids.add(n.get("id").asLong()));
        assertThat(ids).containsExactlyInAnyOrder(empleadoAId, empleadoBId).doesNotContain(empleadoCId);

        Respuesta porArea = postJson("/api/capacitaciones/actividades/vista-previa-destinatarios",
                "{\"tipo\":\"POR_AREA\",\"areas\":[\"Gerencia\"]}", tokenAdmin);
        assertThat(JSON.readTree(porArea.cuerpo).get(0).get("id").asLong()).isEqualTo(adminId);
    }

    @Test @Order(2)
    @DisplayName("CU-071 FE-01 y FE-02 · sin destinatarios activos, o con la ventana al revés, no se crea")
    void excepcionesAlProgramar() throws Exception {
        Respuesta soloRetirado = postJson("/api/capacitaciones/actividades", actividad("Solo retirado",
                "{\"tipo\":\"EMPLEADOS_ESPECIFICOS\",\"empleadoIds\":[" + empleadoCId + "]}", mesActual.getYear(),
                List.of(mesActual.getMonthValue()), "08:00", "10:00"), tokenAdmin);
        assertThat(soloRetirado.estado).isEqualTo(409);
        assertThat(codigo(soloRetirado)).isEqualTo("SIN_DESTINATARIOS");

        Respuesta alReves = postJson("/api/capacitaciones/actividades", actividad("Al revés",
                "{\"tipo\":\"TODOS\"}", mesActual.getYear(), List.of(mesActual.getMonthValue()), "10:00", "08:00"),
                tokenAdmin);
        assertThat(alReves.estado).isEqualTo(409);
        assertThat(codigo(alReves)).isEqualTo("VENTANA_INCOHERENTE");
    }

    @Test @Order(3)
    @DisplayName("CU-071 FA-01 · una sesión por mes; FE-03 · el mes anterior queda como histórico")
    void programar() throws Exception {
        List<Integer> meses = new ArrayList<>(List.of(mesActual.getMonthValue()));
        if (mesActual.getMonthValue() > 1) meses.add(mesActual.getMonthValue() - 1);
        Respuesta r = postJson("/api/capacitaciones/actividades", actividad("Manejo de químicos",
                "{\"tipo\":\"POR_CARGO\",\"cargoIds\":[" + cargoOperario + "]}", mesActual.getYear(), meses,
                "00:00", "23:59"), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        actividadId = n.get("actividad").get("id").asLong();
        assertThat(n.get("destinatarios").asInt()).isEqualTo(2);
        assertThat(n.get("sesiones")).hasSize(meses.size());
        for (JsonNode s : n.get("sesiones")) {
            assertThat(s.get("tieneQr").asBoolean()).as("el QR nace al fijar la fecha").isFalse();
            if (s.get("mes").asInt() == mesActual.getMonthValue()) sesionHoyId = s.get("id").asLong();
            else sesionHistoricaId = s.get("id").asLong();
        }
        assertThat(n.get("mesesHistoricos")).hasSize(meses.size() - 1);
        assertThat(auditado("ACTIVIDAD_PROGRAMADA")).isTrue();
    }

    @Test @Order(4)
    @DisplayName("CU-072 · el calendario de cada plan es independiente")
    void calendario() throws Exception {
        JsonNode sst = JSON.readTree(getJson("/api/capacitaciones/actividades?plan=SST&anio=" + mesActual.getYear(),
                tokenAdmin).cuerpo);
        assertThat(sst).hasSize(1);
        JsonNode th = JSON.readTree(getJson("/api/capacitaciones/actividades?plan=TALENTO_HUMANO&anio="
                + mesActual.getYear(), tokenAdmin).cuerpo);
        assertThat(th).isEmpty();
        JsonNode detalle = JSON.readTree(getJson("/api/capacitaciones/actividades/" + actividadId, tokenAdmin).cuerpo);
        assertThat(detalle.get("destinatarios")).hasSize(2);
    }

    // ==================================================================
    // CU-073 · el QR
    // ==================================================================

    @Test @Order(5)
    @DisplayName("CU-073 · fijar la fecha genera el QR, y la imagen codifica el enlace de confirmación")
    void qrDeLaSesion() throws Exception {
        Respuesta r = putJson("/api/capacitaciones/sesiones/" + sesionHoyId + "/fecha",
                "{\"fecha\":\"" + hoy + "\"}", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode s = JSON.readTree(r.cuerpo);
        assertThat(s.get("tieneQr").asBoolean()).isTrue();
        assertThat(s.get("estadoVentana").asString()).isEqualTo("VIGENTE");
        String enlace = s.get("enlace").asString();
        assertThat(enlace).startsWith("http://recuca.prueba:4200/capacitaciones/asistencia/");
        codigoQr = enlace.substring(enlace.lastIndexOf('/') + 1);
        assertThat(codigoQr).hasSize(43);

        byte[] png = getBytes("/api/capacitaciones/sesiones/" + sesionHoyId + "/qr", tokenAdmin);
        var imagen = ImageIO.read(new ByteArrayInputStream(png));
        String leido = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(
                new BufferedImageLuminanceSource(imagen)))).getText();
        assertThat(leido).as("lo que lee la cámara es el enlace de esta sesión").isEqualTo(enlace);
        assertThat(auditado("QR_GENERADO")).isTrue();
    }

    @Test @Order(6)
    @DisplayName("CU-071 FE-03 · una sesión ya realizada no tiene QR ni se convoca")
    void sesionHistorica() throws Exception {
        if (sesionHistoricaId < 0) return;   // enero: no hay mes anterior en el mismo año
        Respuesta r = putJson("/api/capacitaciones/sesiones/" + sesionHistoricaId + "/fecha",
                "{\"fecha\":\"" + mesActual.minusMonths(1).atDay(10) + "\"}", tokenAdmin);
        assertThat(JSON.readTree(r.cuerpo).get("tieneQr").asBoolean()).isFalse();
        Respuesta convocar = post("/api/capacitaciones/sesiones/" + sesionHistoricaId + "/convocatoria", tokenAdmin);
        assertThat(convocar.estado).isEqualTo(409);
        assertThat(codigo(convocar)).isEqualTo("SESION_NO_CONVOCABLE");
    }

    // ==================================================================
    // CU-074 · convocar
    // ==================================================================

    @Test @Order(7)
    @DisplayName("CU-074 · cada convocado recibe el correo con el QR; quien no tiene cuenta, sin notificación interna")
    void convocar() throws Exception {
        int antes = CORREO.getReceivedMessages().length;
        Respuesta r = post("/api/capacitaciones/sesiones/" + sesionHoyId + "/convocatoria", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("convocadosEnTotal").asInt()).isEqualTo(2);
        for (JsonNode e : n.get("enviosDeEstaVez")) {
            assertThat(e.get("correo").asString()).isEqualTo("ENVIADO");
            long id = e.get("empleado").get("id").asLong();
            assertThat(e.get("notificacion").asString()).isEqualTo(id == empleadoBId ? "GENERADA" : "SIN_CUENTA");
        }

        MimeMessage[] recibidos = CORREO.getReceivedMessages();
        assertThat(recibidos.length - antes).isEqualTo(2);
        MimeMessage paraB = null;
        for (MimeMessage m : recibidos) {   // GreenMail no garantiza el orden
            if (m.getAllRecipients()[0].toString().equals("b.m09@recuca.com")
                    && m.getSubject().contains("Manejo de químicos")) paraB = m;
        }
        assertThat(paraB).isNotNull();
        assertThat(paraB.getSubject()).contains("Manejo de químicos");
        assertThat(textoPlano(paraB)).contains("http://recuca.prueba:4200/capacitaciones/asistencia/" + codigoQr);
        assertThat(tieneImagenIncrustada(paraB)).as("el QR viaja incrustado en el correo").isTrue();

        Integer notificaciones = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion WHERE tipo = 'ACTIVIDAD_PROGRAMADA'
                   AND origen_entidad_id = ?""", Integer.class, sesionHoyId);
        assertThat(notificaciones).isEqualTo(1);

        Respuesta otraVez = post("/api/capacitaciones/sesiones/" + sesionHoyId + "/convocatoria", tokenAdmin);
        assertThat(JSON.readTree(otraVez.cuerpo).get("enviosDeEstaVez")).as("convocar dos veces no repite").isEmpty();
    }

    @Test @Order(8)
    @DisplayName("CU-074 FA-01 · el reenvío no genera QR nuevo; a un no convocado no se reenvía")
    void reenvio() throws Exception {
        Respuesta r = post("/api/capacitaciones/sesiones/" + sesionHoyId + "/convocatoria/" + empleadoAId + "/reenvio",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("tipo").asString()).isEqualTo("REENVIO");
        JsonNode s = JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesionHoyId, tokenAdmin).cuerpo);
        assertThat(s.get("enlace").asString()).endsWith(codigoQr);

        Respuesta aRetirado = post("/api/capacitaciones/sesiones/" + sesionHoyId + "/convocatoria/" + empleadoCId
                + "/reenvio", tokenAdmin);
        assertThat(aRetirado.estado).isEqualTo(409);
        JsonNode envios = JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesionHoyId + "/convocatorias",
                tokenAdmin).cuerpo);
        assertThat(envios).hasSize(3);
    }

    // ==================================================================
    // CU-075 · confirmar con el QR
    // ==================================================================

    @Test @Order(9)
    @DisplayName("CU-075 · la asistencia queda a nombre del autenticado; escanear dos veces no duplica")
    void confirmarPorQr() throws Exception {
        JsonNode consulta = JSON.readTree(getJson("/api/capacitaciones/asistencia/" + codigoQr, tokenB).cuerpo);
        assertThat(consulta.get("estadoVentana").asString()).isEqualTo("VIGENTE");
        assertThat(consulta.get("asistencia").isNull()).isTrue();

        Respuesta r = post("/api/capacitaciones/asistencia/" + codigoQr + "/confirmacion", tokenB);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("yaRegistrada").asBoolean()).isFalse();
        assertThat(n.get("asistencia").get("empleadoId").asLong()).isEqualTo(empleadoBId);
        assertThat(n.get("asistencia").get("origen").asString()).isEqualTo("CONFIRMADO_POR_QR");
        assertThat(n.get("asistencia").get("adicionalAlPublico").asBoolean()).isFalse();
        asistenciaB = n.get("asistencia").get("id").asLong();

        JsonNode otraVez = JSON.readTree(post("/api/capacitaciones/asistencia/" + codigoQr + "/confirmacion",
                tokenB).cuerpo);
        assertThat(otraVez.get("yaRegistrada").asBoolean()).isTrue();
        assertThat(otraVez.get("asistencia").get("id").asLong()).isEqualTo(asistenciaB);

        JsonNode sesion = JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesionHoyId, tokenAdmin).cuerpo);
        assertThat(sesion.get("estado").asString()).as("la primera confirmación por QR la ejecuta (DEC-205)")
                .isEqualTo("EJECUTADA");
    }

    @Test @Order(10)
    @DisplayName("CU-075 FA-01 · quien no estaba convocado queda como asistente adicional")
    void asistenteAdicional() throws Exception {
        JsonNode n = JSON.readTree(post("/api/capacitaciones/asistencia/" + codigoQr + "/confirmacion",
                tokenAdmin).cuerpo);
        assertThat(n.get("asistencia").get("empleadoId").asLong()).isEqualTo(adminId);
        assertThat(n.get("asistencia").get("adicionalAlPublico").asBoolean()).isTrue();
    }

    @Test @Order(11)
    @DisplayName("CU-073 FA-01 y CU-075 FE-02 · regenerar invalida el código anterior y conserva las asistencias")
    void regenerar() throws Exception {
        codigoAnterior = codigoQr;
        JsonNode s = JSON.readTree(post("/api/capacitaciones/sesiones/" + sesionHoyId + "/qr/regeneracion",
                tokenAdmin).cuerpo);
        codigoQr = s.get("enlace").asString().substring(s.get("enlace").asString().lastIndexOf('/') + 1);
        assertThat(codigoQr).isNotEqualTo(codigoAnterior);

        Respuesta viejo = getJson("/api/capacitaciones/asistencia/" + codigoAnterior, tokenB);
        assertThat(viejo.estado).isEqualTo(409);
        assertThat(codigo(viejo)).isEqualTo("QR_INVALIDADO");
        assertThat(getJson("/api/capacitaciones/asistencia/noexiste", tokenB).estado).isEqualTo(404);

        JsonNode resultados = JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesionHoyId + "/asistencias",
                tokenAdmin).cuerpo);
        assertThat(resultados.get("asistentes")).hasSize(2);
        assertThat(auditado("QR_REGENERADO")).isTrue();
    }

    // ==================================================================
    // CU-076, CU-077 · cuestionario y quiz
    // ==================================================================

    private static final String CUESTIONARIO = """
            {"puntajeMinimo": 60, "preguntas": [
              {"enunciado": "¿Qué se usa para manipular ácidos?", "opciones": ["Guantes de nitrilo", "Nada"], "indiceCorrecta": 0},
              {"enunciado": "¿Dónde se guarda la hoja de seguridad?", "opciones": ["En el almacén", "Junto al producto", "No se guarda"], "indiceCorrecta": 1}
            ]}""";

    @Test @Order(12)
    @DisplayName("CU-076 · cada pregunta exige dos opciones y una correcta; guardar crea la versión 1")
    void configurarCuestionario() throws Exception {
        Respuesta mala = putJson("/api/capacitaciones/actividades/" + actividadId + "/cuestionario", """
                {"preguntas": [{"enunciado": "¿Sola?", "opciones": ["Una"], "indiceCorrecta": 0}]}""", tokenAdmin);
        assertThat(mala.estado).isEqualTo(409);
        Respuesta sinCorrecta = putJson("/api/capacitaciones/actividades/" + actividadId + "/cuestionario", """
                {"preguntas": [{"enunciado": "¿Cuál?", "opciones": ["A", "B"]}]}""", tokenAdmin);
        assertThat(codigo(sinCorrecta)).isEqualTo("PREGUNTA_SIN_RESPUESTA_CORRECTA");

        JsonNode c = JSON.readTree(putJson("/api/capacitaciones/actividades/" + actividadId + "/cuestionario",
                CUESTIONARIO, tokenAdmin).cuerpo);
        assertThat(c.get("version").asInt()).isEqualTo(1);
        cuestionarioV1 = c.get("id").asLong();
    }

    @Test @Order(13)
    @DisplayName("CU-077 · el empleado no ve la respuesta correcta; FE-01 señala las faltantes; FE-02 no repite")
    void responderQuiz() throws Exception {
        JsonNode quiz = JSON.readTree(getJson("/api/capacitaciones/mis-asistencias/" + asistenciaB + "/quiz",
                tokenB).cuerpo);
        JsonNode preguntas = quiz.get("cuestionario").get("preguntas");
        assertThat(preguntas.get(0).get("opciones").get(0).get("correcta").isNull()).isTrue();
        long p1 = preguntas.get(0).get("id").asLong();
        long p1correcta = preguntas.get(0).get("opciones").get(0).get("id").asLong();
        long p2 = preguntas.get(1).get("id").asLong();
        long p2incorrecta = preguntas.get(1).get("opciones").get(0).get("id").asLong();

        Respuesta incompleto = postJson("/api/capacitaciones/mis-asistencias/" + asistenciaB + "/quiz",
                "{\"respuestas\":{\"" + p1 + "\":" + p1correcta + "}}", tokenB);
        assertThat(incompleto.estado).isEqualTo(409);
        assertThat(JSON.readTree(incompleto.cuerpo).get("preguntas").get(0).asLong()).isEqualTo(p2);

        JsonNode r = JSON.readTree(postJson("/api/capacitaciones/mis-asistencias/" + asistenciaB + "/quiz",
                "{\"respuestas\":{\"" + p1 + "\":" + p1correcta + ",\"" + p2 + "\":" + p2incorrecta + "}}",
                tokenB).cuerpo);
        assertThat(r.get("puntaje").decimalValue()).isEqualByComparingTo("50");
        assertThat(r.get("apruebaMinimo").asBoolean()).as("FA-02 · se registra tal cual").isFalse();

        Respuesta repetido = postJson("/api/capacitaciones/mis-asistencias/" + asistenciaB + "/quiz",
                "{\"respuestas\":{\"" + p1 + "\":" + p1correcta + ",\"" + p2 + "\":" + p2incorrecta + "}}", tokenB);
        assertThat(codigo(repetido)).isEqualTo("QUIZ_YA_RESPONDIDO");

        Respuesta ajena = getJson("/api/capacitaciones/mis-asistencias/" + asistenciaB + "/quiz", tokenAdmin);
        assertThat(ajena.estado).as("la asistencia de otro no existe para mí").isEqualTo(404);
    }

    @Test @Order(14)
    @DisplayName("CU-076 FA-02 · modificar crea la versión 2 y el resultado conserva la versión respondida")
    void versionar() throws Exception {
        JsonNode v2 = JSON.readTree(putJson("/api/capacitaciones/actividades/" + actividadId + "/cuestionario",
                CUESTIONARIO.replace("\"puntajeMinimo\": 60", "\"puntajeMinimo\": 80"), tokenAdmin).cuerpo);
        assertThat(v2.get("version").asInt()).isEqualTo(2);
        JsonNode detalle = JSON.readTree(getJson("/api/capacitaciones/asistencias/" + asistenciaB + "/respuestas",
                tokenAdmin).cuerpo);
        assertThat(detalle.get("cuestionario").get("id").asLong()).isEqualTo(cuestionarioV1);
        assertThat(detalle.get("cuestionario").get("puntajeMinimo").decimalValue()).isEqualByComparingTo("60");
        assertThat(detalle.get("respuestas")).hasSize(2);
    }

    // ==================================================================
    // CU-078, CU-079 · resultados y registro manual
    // ==================================================================

    @Test @Order(15)
    @DisplayName("CU-079 · manual con su responsable, sin duplicar, y nunca sobre un retirado")
    void registroManual() throws Exception {
        JsonNode r = JSON.readTree(postJson("/api/capacitaciones/sesiones/" + sesionHoyId + "/asistencias-manuales",
                "{\"empleadoIds\":[" + empleadoAId + "," + empleadoBId + "," + empleadoCId + "],"
                + "\"motivo\":\"Planilla de firmas\"}", tokenAdmin).cuerpo);
        assertThat(r.get(0).get("desenlace").asString()).isEqualTo("REGISTRADA");
        assertThat(r.get(0).get("asistencia").get("origen").asString()).isEqualTo("REGISTRADO_MANUALMENTE");
        assertThat(r.get(0).get("asistencia").get("registradaPor").isNull()).isFalse();
        assertThat(r.get(1).get("desenlace").asString()).isEqualTo("YA_REGISTRADA");
        assertThat(r.get(2).get("desenlace").asString()).isEqualTo("EMPLEADO_RETIRADO");
    }

    @Test @Order(16)
    @DisplayName("CU-078 · cada asistente con su origen y su resultado")
    void resultados() throws Exception {
        JsonNode r = JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesionHoyId + "/asistencias",
                tokenAdmin).cuerpo);
        assertThat(r.get("asistentes")).hasSize(3);
        assertThat(r.get("convocadosSinAsistencia")).isEmpty();
        boolean hayQr = false, hayManual = false;
        for (JsonNode a : r.get("asistentes")) {
            String origen = a.get("asistencia").get("origen").asString();
            hayQr |= origen.equals("CONFIRMADO_POR_QR");
            hayManual |= origen.equals("REGISTRADO_MANUALMENTE");
            if (a.get("empleado").get("id").asLong() == empleadoBId) {
                assertThat(a.get("asistencia").get("puntaje").decimalValue()).isEqualByComparingTo("50");
            }
        }
        assertThat(hayQr && hayManual).isTrue();
    }

    // ==================================================================
    // CU-080 · evidencias
    // ==================================================================

    @Test @Order(17)
    @DisplayName("CU-080 · formato por contenido; retirar de la vista conserva la evidencia")
    void evidencias() throws Exception {
        Respuesta texto = subir("/api/capacitaciones/sesiones/" + sesionHoyId + "/evidencias", "nota.png",
                "no soy una imagen".getBytes(StandardCharsets.UTF_8), tokenAdmin);
        assertThat(texto.estado).isEqualTo(409);
        assertThat(codigo(texto)).isEqualTo("FORMATO_NO_ADMITIDO");

        Respuesta foto = subir("/api/capacitaciones/sesiones/" + sesionHoyId + "/evidencias", "foto.png", png(),
                tokenAdmin);
        assertThat(foto.estado).isEqualTo(201);
        long evidencia = JSON.readTree(foto.cuerpo).get("id").asLong();
        assertThat(post("/api/capacitaciones/evidencias/" + evidencia + "/retiro", tokenAdmin).estado).isEqualTo(204);
        assertThat(JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesionHoyId + "/evidencias",
                tokenAdmin).cuerpo)).isEmpty();
        assertThat(JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesionHoyId
                + "/evidencias?incluirRetiradas=true", tokenAdmin).cuerpo)).hasSize(1);
    }

    @Test @Order(18)
    @DisplayName("CU-071 FA-02 · no se quita un mes con registros; sí se agrega uno nuevo")
    void reprogramar() throws Exception {
        Respuesta quitar = postJson("/api/capacitaciones/actividades/" + actividadId + "/reprogramacion",
                "{\"meses\":[12]}", tokenAdmin);
        if (mesActual.getMonthValue() != 12) {
            assertThat(quitar.estado).isEqualTo(409);
            assertThat(codigo(quitar)).isEqualTo("SESION_CON_REGISTROS");
        }
        List<Integer> meses = new ArrayList<>(List.of(mesActual.getMonthValue()));
        if (sesionHistoricaId > 0) meses.add(mesActual.getMonthValue() - 1);
        if (mesActual.getMonthValue() < 12) meses.add(12);
        Respuesta agregar = postJson("/api/capacitaciones/actividades/" + actividadId + "/reprogramacion",
                "{\"meses\":" + meses + "}", tokenAdmin);
        assertThat(agregar.estado).isEqualTo(200);
        assertThat(JSON.readTree(agregar.cuerpo).get("sesiones")).hasSize(meses.size());
    }

    // ==================================================================
    // CU-083 y la tarea diaria
    // ==================================================================

    @Test @Order(19)
    @DisplayName("CU-083 · porcentaje por plan; un plan sin actividades no muestra porcentaje (FE-01)")
    void ejecucion() throws Exception {
        JsonNode sst = JSON.readTree(getJson("/api/capacitaciones/ejecucion?plan=SST&anio=" + mesActual.getYear()
                + "&mes=" + mesActual.getMonthValue(), tokenAdmin).cuerpo);
        assertThat(sst.get("programadas").asInt()).isEqualTo(1);
        assertThat(sst.get("ejecutadas").asInt()).isEqualTo(1);
        assertThat(sst.get("porcentaje").decimalValue()).isEqualByComparingTo("100");
        JsonNode th = JSON.readTree(getJson("/api/capacitaciones/ejecucion?plan=TALENTO_HUMANO&anio="
                + mesActual.getYear(), tokenAdmin).cuerpo);
        assertThat(th.get("programadas").asInt()).isZero();
        assertThat(th.get("porcentaje").isNull()).isTrue();
    }

    @Test @Order(20)
    @DisplayName("Tarea diaria (DEC-205) · convoca la sesión de mañana que nadie convocó")
    void convocatoriaDelDiaAnterior() throws Exception {
        LocalDate manana = hoy.plusDays(1);
        Respuesta creada = postJson("/api/capacitaciones/actividades", actividad("Pausas activas",
                "{\"tipo\":\"POR_CARGO\",\"cargoIds\":[" + cargoOperario + "]}", manana.getYear(),
                List.of(manana.getMonthValue()), "07:00", "09:00").replace("\"SST\"", "\"TALENTO_HUMANO\""), tokenAdmin);
        long sesion = JSON.readTree(creada.cuerpo).get("sesiones").get(0).get("id").asLong();
        putJson("/api/capacitaciones/sesiones/" + sesion + "/fecha", "{\"fecha\":\"" + manana + "\"}", tokenAdmin);

        JsonNode resumen = JSON.readTree(post("/api/capacitaciones/verificaciones", tokenAdmin).cuerpo);
        assertThat(resumen.get("sesionesConvocadas").asInt()).isGreaterThanOrEqualTo(1);
        JsonNode envios = JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesion + "/convocatorias",
                tokenAdmin).cuerpo);
        assertThat(envios).hasSize(2);
        assertThat(envios.get(0).get("porLaTareaProgramada").asBoolean()).isTrue();

        JsonNode otra = JSON.readTree(post("/api/capacitaciones/verificaciones", tokenAdmin).cuerpo);
        assertThat(JSON.readTree(getJson("/api/capacitaciones/sesiones/" + sesion + "/convocatorias",
                tokenAdmin).cuerpo)).as("la segunda pasada no vuelve a convocar").hasSize(2);
        assertThat(otra.get("sesionesConError").asInt()).isZero();
    }

    // ==================================================================
    // CU-081 · capacitación externa
    // ==================================================================

    @Test @Order(21)
    @DisplayName("CU-081 · participantes activos, certificado general e individual; FE-01 sin participantes")
    void capacitacionExterna() throws Exception {
        Respuesta sinNadie = externa(List.of(), true, false);
        assertThat(codigo(sinNadie)).isEqualTo("SIN_PARTICIPANTES");
        Respuesta conRetirado = externa(List.of(empleadoBId, empleadoCId), true, false);
        assertThat(codigo(conRetirado)).isEqualTo("PARTICIPANTE_RETIRADO");

        Respuesta r = externa(List.of(empleadoAId, empleadoBId), true, true);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        long id = n.get("id").asLong();
        for (JsonNode p : n.get("detalle")) {
            assertThat(p.get("certificadoPropio").asBoolean()).isEqualTo(p.get("empleadoId").asLong() == empleadoAId);
        }
        byte[] deB = getBytes("/api/capacitaciones/externas/" + id + "/certificado?empleadoId=" + empleadoBId,
                tokenAdmin);
        assertThat(new String(deB, 0, 5, StandardCharsets.US_ASCII)).as("B usa el certificado general").isEqualTo("%PDF-");
    }

    // ==================================================================
    // CU-082 · inducción
    // ==================================================================

    private long induccionId;

    @Test @Order(22)
    @DisplayName("CU-082 · el empleado presenta el examen nativo; FE-02 no se presenta dos veces; el admin se entera")
    void induccion() throws Exception {
        induccionId = JSON.readTree(postJson("/api/capacitaciones/inducciones",
                "{\"nombre\":\"Inducción SST\",\"urlContenido\":\"https://videos.ejemplo/induccion\"}",
                tokenAdmin).cuerpo).get("id").asLong();
        Respuesta sinExamen = postJson("/api/capacitaciones/mis-inducciones/" + induccionId + "/examen",
                "{\"respuestas\":{}}", tokenB);
        assertThat(codigo(sinExamen)).isEqualTo("SIN_EXAMEN");
        putJson("/api/capacitaciones/inducciones/" + induccionId + "/examen", CUESTIONARIO, tokenAdmin);

        JsonNode mia = JSON.readTree(getJson("/api/capacitaciones/mis-inducciones/" + induccionId, tokenB).cuerpo);
        JsonNode preguntas = mia.get("examen").get("preguntas");
        String respuestas = "{\"respuestas\":{\"" + preguntas.get(0).get("id").asLong() + "\":"
                + preguntas.get(0).get("opciones").get(0).get("id").asLong() + ",\""
                + preguntas.get(1).get("id").asLong() + "\":" + preguntas.get(1).get("opciones").get(1).get("id").asLong()
                + "}}";
        JsonNode r = JSON.readTree(postJson("/api/capacitaciones/mis-inducciones/" + induccionId + "/examen",
                respuestas, tokenB).cuerpo);
        assertThat(r.get("puntaje").decimalValue()).isEqualByComparingTo("100");
        assertThat(r.get("origen").asString()).isEqualTo("EMPLEADO");
        assertThat(codigo(postJson("/api/capacitaciones/mis-inducciones/" + induccionId + "/examen", respuestas,
                tokenB))).isEqualTo("INDUCCION_YA_PRESENTADA");

        Integer avisoAlAdmin = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion WHERE tipo = 'RESULTADO_DE_INDUCCION'""", Integer.class);
        assertThat(avisoAlAdmin).isEqualTo(1);

        Respuesta manual = postJson("/api/capacitaciones/inducciones/" + induccionId + "/resultados-manuales",
                "{\"empleadoId\":" + empleadoAId + ",\"puntaje\":90,\"motivo\":\"Presencial\"}", tokenAdmin);
        assertThat(JSON.readTree(manual.cuerpo).get("origen").asString()).isEqualTo("REGISTRO_MANUAL");
        JsonNode detalle = JSON.readTree(getJson("/api/capacitaciones/inducciones/" + induccionId, tokenAdmin).cuerpo);
        assertThat(detalle.get("resultados")).hasSize(2);
        assertThat(detalle.get("pendientes")).as("solo el admin, que es empleado activo, la tiene pendiente").hasSize(1);
    }

    // ==================================================================
    // CU-078 FA-01, «Mis capacitaciones», seguridad, CU-128 por correo
    // ==================================================================

    @Test @Order(23)
    @DisplayName("CU-078 FA-01 · el histórico del empleado reúne asistencias, externas e inducciones")
    void historial() throws Exception {
        JsonNode h = JSON.readTree(getJson("/api/capacitaciones/empleados/" + empleadoBId + "/historial",
                tokenAdmin).cuerpo);
        assertThat(h.get("asistencias")).hasSize(1);
        assertThat(h.get("externas")).hasSize(1);
        assertThat(h.get("inducciones")).hasSize(1);

        JsonNode mias = JSON.readTree(getJson("/api/capacitaciones/mis-capacitaciones", tokenB).cuerpo);
        assertThat(mias.get("sesiones").size()).isGreaterThanOrEqualTo(2);
        assertThat(mias.get("inducciones").get(0).get("resultado").isNull()).isFalse();
    }

    @Test @Order(24)
    @DisplayName("Las pantallas del administrador están cerradas al empleado")
    void seguridad() {
        assertThat(getJson("/api/capacitaciones/actividades?plan=SST&anio=2026", tokenB).estado).isEqualTo(403);
        assertThat(post("/api/capacitaciones/sesiones/" + sesionHoyId + "/qr/regeneracion", tokenB).estado)
                .isEqualTo(403);
        assertThat(getJson("/api/capacitaciones/mis-capacitaciones", "token-falso").estado).isEqualTo(401);
    }

    @Test @Order(25)
    @DisplayName("CU-128 · el enlace de recuperación llega por correo real al titular (DEC-205)")
    void recuperacionPorCorreo() throws Exception {
        int antes = CORREO.getReceivedMessages().length;
        Respuesta r = RestClient.builder().baseUrl("http://localhost:" + puerto).build().post()
                .uri("/api/seguridad/recuperacion").contentType(MediaType.APPLICATION_JSON)
                .body("{\"correo\":\"b.m09@recuca.com\"}").exchange((pet, res) -> cuerpo(res));
        assertThat(r.estado).isEqualTo(200);
        MimeMessage[] recibidos = CORREO.getReceivedMessages();
        assertThat(recibidos.length).isEqualTo(antes + 1);
        MimeMessage recuperacion = null;
        for (MimeMessage m : recibidos) {
            if (m.getSubject().startsWith("Recuperación de contraseña")) recuperacion = m;
        }
        assertThat(recuperacion).as("GreenMail no garantiza el orden: se busca por asunto").isNotNull();
        assertThat(recuperacion.getAllRecipients()[0].toString()).isEqualTo("b.m09@recuca.com");
        assertThat(textoPlano(recuperacion)).contains("http://recuca.prueba:4200/acceso/restablecer?token=");
    }

    @Test @Order(26)
    @DisplayName("RN-07 · quedan auditadas las acciones de M09")
    void auditoria() {
        for (String accion : List.of("ACTIVIDAD_PROGRAMADA", "ACTIVIDAD_REPROGRAMADA", "SESION_FECHA_DEFINIDA",
                "QR_GENERADO", "QR_REGENERADO", "CONVOCATORIA_ENVIADA", "CONVOCATORIA_REENVIADA",
                "ASISTENCIA_CONFIRMADA_POR_QR", "ASISTENCIA_REGISTRADA_MANUALMENTE", "CUESTIONARIO_CONFIGURADO",
                "QUIZ_RESPONDIDO", "EVIDENCIA_CARGADA", "EVIDENCIA_RETIRADA_DE_VISTA",
                "CAPACITACION_EXTERNA_REGISTRADA", "CERTIFICADO_DESCARGADO", "INDUCCION_CREADA",
                "INDUCCION_PRESENTADA", "INDUCCION_REGISTRADA_MANUALMENTE", "VERIFICACION_DE_EJECUCION_EJECUTADA")) {
            assertThat(auditado(accion)).as(accion).isTrue();
        }
    }

    // ==================================================================
    // Apoyo
    // ==================================================================

    private static String actividad(String nombre, String publico, int anio, List<Integer> meses, String desde,
                                    String hasta) {
        return """
                {"nombre":"%s","descripcion":"Prueba M09","plan":"SST","anio":%d,"publico":%s,"meses":%s,
                 "horaInicio":"%s","horaFin":"%s"}""".formatted(nombre, anio, publico, meses, desde, hasta);
    }

    private Respuesta externa(List<Long> participantes, boolean general, boolean individualDeA) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("nombre", "Trabajo en alturas");
        partes.add("entidad", "ARL Sura");
        partes.add("fecha", hoy.toString());
        participantes.forEach(p -> partes.add("participantes", String.valueOf(p)));
        if (general) partes.add("certificado", archivo("general.pdf", pdf()));
        if (individualDeA) partes.add("certificado_" + empleadoAId, archivo("ana.png", png()));
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build().post()
                .uri("/api/capacitaciones/externas").header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(partes).exchange((pet, res) -> cuerpo(res));
    }

    private boolean auditado(String accion) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria WHERE accion = ?",
                Integer.class, accion);
        return n != null && n > 0;
    }

    private static String codigo(Respuesta r) throws Exception {
        return JSON.readTree(r.cuerpo).get("codigo").asString();
    }

    private static String textoPlano(Part parte) throws Exception {
        if (parte.isMimeType("text/plain")) return (String) parte.getContent();
        if (parte.getContent() instanceof Multipart m) {
            for (int i = 0; i < m.getCount(); i++) {
                String t = textoPlano(m.getBodyPart(i));
                if (t != null) return t;
            }
        }
        return null;
    }

    private static boolean tieneImagenIncrustada(Part parte) throws Exception {
        if (parte.isMimeType("image/png") && parte instanceof BodyPart b
                && b.getHeader("Content-ID") != null) return true;
        if (parte.getContent() instanceof Multipart m) {
            for (int i = 0; i < m.getCount(); i++) {
                if (tieneImagenIncrustada(m.getBodyPart(i))) return true;
            }
        }
        return false;
    }

    private static byte[] pdf() {
        return "%PDF-1.4\n% certificado de prueba\n".getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] png() {
        try {
            var imagen = new java.awt.image.BufferedImage(4, 4, java.awt.image.BufferedImage.TYPE_INT_RGB);
            var salida = new java.io.ByteArrayOutputStream();
            ImageIO.write(imagen, "png", salida);
            return salida.toByteArray();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static HttpEntity<ByteArrayResource> archivo(String nombre, byte[] contenido) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        return new HttpEntity<>(new ByteArrayResource(contenido) {
            @Override
            public String getFilename() { return nombre; }
        }, cabeceras);
    }

    private EmpleadoId alta(String cedula, String correo, String nombres, long cargo) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, cargo), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
                .empleado().id().orElseThrow();
    }

    private CuentaAccesoId cuentaDe(String correo) {
        return CuentaAccesoId.de(jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext", Long.class, correo));
    }

    private String sesionPlena(String correo, String credencialInicial) {
        autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(credencialInicial), "127.0.0.1"));
        cambiar.ejecutar(new CambiarContrasena.Peticion(cuentaDe(correo),
                ContrasenaEnClaro.deTextoDelBorde(credencialInicial), ContrasenaEnClaro.deTextoDelBorde(CLAVE), null));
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

    private DatosDeLaFicha ficha(String correo, String nombres, long cargo) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Prueba", LocalDate.of(1991, 3, 20), correo, "3005550000"),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Contacto Prueba", "3004449999", "Madre"),
                new DatosLaborales(CargoId.de(cargo), ElementoId.de(turnoId),
                        new BigDecimal("2100000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")), ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")), ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")), ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")), null, "Envigado", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private record Respuesta(int estado, String cuerpo) {}

    private RestClient cliente() {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build();
    }

    private Respuesta getJson(String uri, String token) {
        return cliente().get().uri(uri).header("Authorization", "Bearer " + token).exchange((pet, res) -> cuerpo(res));
    }

    private byte[] getBytes(String uri, String token) {
        return cliente().get().uri(uri).header("Authorization", "Bearer " + token).retrieve().body(byte[].class);
    }

    private Respuesta post(String uri, String token) {
        return cliente().post().uri(uri).header("Authorization", "Bearer " + token).exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta postJson(String uri, String json, String token) {
        return cliente().post().uri(uri).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).body(json).exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta putJson(String uri, String json, String token) {
        return cliente().put().uri(uri).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).body(json).exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta subir(String uri, String nombre, byte[] contenido, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", archivo(nombre, contenido));
        return cliente().post().uri(uri).header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(partes).exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
