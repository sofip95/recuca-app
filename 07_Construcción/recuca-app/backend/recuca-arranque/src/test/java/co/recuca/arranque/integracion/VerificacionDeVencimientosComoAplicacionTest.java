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
 * CU-030 por HTTP y conectados como {@code recuca_app} (DEC-133): el
 * disparador manual ({@code POST /verificaciones-de-vencimiento}) ejerce
 * exactamente la misma escritura que el disparador programado de las 6 a. m.
 * — es la única vía por la que esta escritura se puede probar por HTTP, ya
 * que el trabajo programado no tiene una petición que interceptar.
 *
 * <p>Usa fechas relativas a {@code LocalDate.now()} —no un reloj falso— para
 * que los hitos (1 mes, 15 y 8 días) se alcancen exactamente hoy, dentro del
 * mismo escenario que ya prueban el resto de las pruebas HTTP de M03.</p>
 */
@DisplayName("CU-030 · verificación de vencimientos documentales por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class VerificacionDeVencimientosComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Vencimientos-2026*";

    private String tokenAdmin;
    private String tokenTitular;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;
    private long tipoDocumentoId;
    private long tipoDocumentoParaTresHitosId;
    private long tipoDocumentoParaLejanoId;

    private long activoId;
    private long retiradoId;

    private long docHito8DiasId;
    private long docTresHitosALaVezId;
    private long docLejanoId;
    private long docEmpleadoRetiradoId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de vencimientos', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de vencimientos'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de vencimientos', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8833570001", "admin.vencimientos@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.vencimientos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8833570001"),
                "respaldo.vencimientos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-venc")));
        tokenAdmin = sesionPlena("admin.vencimientos@recuca.com", "8833570001");

        EmpleadoId titular = alta("8833570002", "titular.vencimientos@recuca.com", "Titular");
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(titular, null));
        tokenTitular = sesionPlena("titular.vencimientos@recuca.com", "8833570002");

        EmpleadoId activo = alta("8833570003", "activo.vencimientos@recuca.com", "Activo");
        activoId = activo.valor();

        EmpleadoId retirado = alta("8833570004", "retirado.vencimientos@recuca.com", "Retirado");
        retiradoId = retirado.valor();
        jdbc.update("UPDATE empleados.periodo_laboral SET estado = 'CERRADO', fecha_retiro = CURRENT_DATE "
                  + "WHERE empleado_id = ?", retiradoId);
        jdbc.update("UPDATE empleados.empleado SET estado = 'RETIRADO' WHERE id = ?", retiradoId);

        tipoDocumentoId = tipoDocumento("Certificado prueba vencimientos HTTP");
        tipoDocumentoParaTresHitosId = tipoDocumento("Certificado prueba tres hitos HTTP");
        tipoDocumentoParaLejanoId = tipoDocumento("Certificado prueba lejano HTTP");

        // Cuatro documentos, cuatro escenarios distintos. Vencimientos
        // relativos a hoy para que los hitos caigan exactamente donde cada
        // prueba los necesita. Tres tipos de documento distintos para el
        // mismo empleado activo —el mismo tipo dos veces sería un reemplazo
        // (CU-021 FA-01), no un segundo documento independiente.
        docHito8DiasId = cargarConTipo(activoId, tipoDocumentoId, LocalDate.now().plusDays(8), "hito8.pdf");
        // Simula que los hitos de 1 mes y 15 días de ESTE documento ya se
        // emitieron en una ejecución anterior (real, un día distinto): la
        // única alerta nueva que debe generar esta ejecución es la de 8 días.
        // Sin este pre-registro, un documento que vence en 8 días también
        // tiene sus hitos de 15 días y de 1 mes en el pasado —la aritmética
        // es correcta— y los tres se emitirían de una vez (FE-01), que es el
        // escenario que ya cubre docTresHitosALaVez por separado.
        jdbc.update("INSERT INTO compartido.aviso_vencimiento_emitido (entidad_tipo, entidad_id, hito_cantidad, hito_unidad) "
                  + "VALUES ('DOCUMENTO', ?, 1, 'MESES'), ('DOCUMENTO', ?, 15, 'DIAS_CALENDARIO')",
                docHito8DiasId, docHito8DiasId);

        docTresHitosALaVezId = cargarConTipo(activoId, tipoDocumentoParaTresHitosId,
                LocalDate.now().plusDays(3), "tresHitos.pdf");
        docLejanoId = cargarConTipo(activoId, tipoDocumentoParaLejanoId, LocalDate.now().plusMonths(6), "lejano.pdf");
        docEmpleadoRetiradoId = cargarParaRetirado();
    }

    private long tipoDocumento(String nombre) {
        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) VALUES (?, 'OPCIONAL')", nombre);
        long id = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = ?::citext", Long.class, nombre);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')", id);
        return id;
    }

    @Test @Order(1)
    @DisplayName("Un empleado no dispara la verificación: 403")
    void empleadoNoDisparaLaVerificacion() {
        Respuesta r = post(tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    @Test @Order(2)
    @DisplayName("CU-030 · primera ejecución: emite las alertas de los hitos ya alcanzados y las audita")
    void primeraEjecucion() throws Exception {
        Respuesta r = post(tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);

        // docHito8Dias aporta 1 alerta NUEVA (el hito de 8 días; los otros
        // dos ya estaban pre-registrados). docTresHitosALaVez aporta 3 (los
        // tres hitos ya quedaron atrás, FE-01: se cubren todos en la misma
        // ejecución). docLejano y docEmpleadoRetirado no aportan ninguna.
        assertThat(n.get("alertasEmitidas").asInt()).isEqualTo(4);
        assertThat(n.get("documentosConError").asInt()).isEqualTo(0);
        // Evaluados: los tres del empleado activo, NO el del retirado (FA-02,
        // excluido antes de contar como evaluado).
        assertThat(n.get("documentosEvaluados").asInt()).isEqualTo(3);

        Integer avisosDelHito8 = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.aviso_vencimiento_emitido
                 WHERE entidad_tipo = 'DOCUMENTO' AND entidad_id = ? AND hito_cantidad = 8 AND hito_unidad = 'DIAS_CALENDARIO'
                """, Integer.class, docHito8DiasId);
        assertThat(avisosDelHito8).isEqualTo(1);

        Integer avisosDeLosTresHitos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'DOCUMENTO' AND entidad_id = ?",
                Integer.class, docTresHitosALaVezId);
        assertThat(avisosDeLosTresHitos).isEqualTo(3);

        Integer avisosDelLejano = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'DOCUMENTO' AND entidad_id = ?",
                Integer.class, docLejanoId);
        assertThat(avisosDelLejano).isEqualTo(0);

        Integer alertasAuditadas = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'ALERTA_EMITIDA'", Integer.class);
        assertThat(alertasAuditadas).isEqualTo(4);

        var ejecucion = jdbc.queryForMap("""
                SELECT valor_nuevo FROM compartido.registro_auditoria
                 WHERE accion = 'VERIFICACION_DE_VENCIMIENTOS_EJECUTADA' ORDER BY ocurrido_en DESC LIMIT 1
                """);
        assertThat(ejecucion.get("valor_nuevo").toString()).contains("\"alertasEmitidas\": 4");
    }

    @Test @Order(3)
    @DisplayName("Segunda ejecución, mismo día: idempotente, cero alertas nuevas")
    void segundaEjecucionEsIdempotente() throws Exception {
        Respuesta r = post(tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("alertasEmitidas").asInt()).isEqualTo(0);
        assertThat(n.get("documentosEvaluados").asInt()).isEqualTo(3);

        Integer avisosTotales = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'DOCUMENTO'",
                Integer.class);
        // 2 pre-registrados + 1 (hito 8 días) + 3 (los tres hitos de tresHitos) = 6.
        assertThat(avisosTotales).as("ningún aviso se duplicó").isEqualTo(6);
    }

    @Test @Order(4)
    @DisplayName("FA-02 · el documento de un empleado retirado nunca se evaluó ni generó aviso")
    void documentoDeEmpleadoRetiradoExcluido() {
        Integer avisos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'DOCUMENTO' AND entidad_id = ?",
                Integer.class, docEmpleadoRetiradoId);
        assertThat(avisos).isEqualTo(0);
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
                ficha(correo, nombres, "3005550002"), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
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

    private RestClient cliente() {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build();
    }

    private long cargarParaRetirado() {
        // El empleado se retira DESPUÉS de cargar el documento, no antes:
        // CU-021 FE-03 no admitiría la carga sobre un empleado ya retirado.
        jdbc.update("UPDATE empleados.periodo_laboral SET estado = 'VIGENTE', fecha_retiro = NULL "
                  + "WHERE empleado_id = ?", retiradoId);
        jdbc.update("UPDATE empleados.empleado SET estado = 'ACTIVO' WHERE id = ?", retiradoId);
        long id = cargarConTipo(retiradoId, tipoDocumentoId, LocalDate.now().plusDays(8), "retirado.pdf");
        jdbc.update("UPDATE empleados.periodo_laboral SET estado = 'CERRADO', fecha_retiro = CURRENT_DATE "
                  + "WHERE empleado_id = ?", retiradoId);
        jdbc.update("UPDATE empleados.empleado SET estado = 'RETIRADO' WHERE id = ?", retiradoId);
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

    private Respuesta post(String token) {
        return cliente().post().uri("/api/documental/verificaciones-de-vencimiento")
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
