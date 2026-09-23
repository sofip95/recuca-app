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
 * CU-026 a CU-029 por HTTP y conectados como {@code recuca_app} (DEC-133):
 * retirar de la vista, corregir el vencimiento, consultar documentos propios
 * (empleado) y versiones históricas (administrador).
 *
 * <p>No escribe en la base local de nadie: Testcontainers, desechable al
 * terminar.</p>
 */
@DisplayName("CU-026 a CU-029 · retirar, corregir y consultar documentos por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RetiroConsultaYCorreccionDeDocumentosComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Retiro-2026*";

    private String tokenAdmin;
    private String tokenTitular;
    private String tokenOtroEmpleado;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;

    private long titularId;
    private long tipoDocumentoId;
    private long tipoDocumentoParaCorregirId;

    private long documentoARetirarId;
    private long documentoACorregirId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de retiro de documentos', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de retiro de documentos'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de retiro de documentos', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8833560001", "admin.retirodoc@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.retirodoc@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8833560001"),
                "respaldo.retirodoc@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-retirodoc")));
        tokenAdmin = sesionPlena("admin.retirodoc@recuca.com", "8833560001");

        EmpleadoId titular = alta("8833560002", "titular.retirodoc@recuca.com", "Titular");
        titularId = titular.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(titular, null));
        tokenTitular = sesionPlena("titular.retirodoc@recuca.com", "8833560002");

        EmpleadoId otro = alta("8833560003", "otro.retirodoc@recuca.com", "Otro");
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(otro, null));
        tokenOtroEmpleado = sesionPlena("otro.retirodoc@recuca.com", "8833560003");

        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Certificado prueba retiro HTTP', 'OPCIONAL')");
        tipoDocumentoId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Certificado prueba retiro HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')",
                tipoDocumentoId);

        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Certificado prueba corregir HTTP', 'OPCIONAL')");
        tipoDocumentoParaCorregirId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Certificado prueba corregir HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')",
                tipoDocumentoParaCorregirId);

        // Dos tipos de documento distintos, no el mismo dos veces: cargar el
        // mismo tipo dos veces para el mismo titular sería un reemplazo
        // (CU-021 FA-01), no dos documentos independientes.
        documentoARetirarId = cargar(titularId, tipoDocumentoId, "Documento a retirar", false, null,
                "retirar.pdf", tokenAdmin);
        documentoACorregirId = cargar(titularId, tipoDocumentoParaCorregirId, "Documento a corregir", false, null,
                "corregir.pdf", tokenAdmin);
    }

    // ==================================================================
    // Consultar un documento por id (soporte de CU-028/CU-029)
    // ==================================================================

    @Test @Order(-2)
    @DisplayName("El administrador consulta un documento por id, sin depender del listado de la ficha")
    void administradorConsultaUnDocumentoPorId() throws Exception {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("id").asLong()).isEqualTo(documentoACorregirId);
        assertThat(n.get("estado").asString()).isEqualTo("VIGENTE");
    }

    @Test @Order(-1)
    @DisplayName("Un empleado no consulta documentos por id: 403")
    void empleadoNoConsultaPorId() {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId, tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    // ==================================================================
    // CU-026 · retirar de la vista activa
    // ==================================================================

    @Test @Order(1)
    @DisplayName("CU-026 · retirar con motivo: 200, estado RETIRADO_DE_VISTA, queda auditado")
    void retirarDocumento() throws Exception {
        Respuesta r = retirar(documentoARetirarId, "Documento cargado por error", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("RETIRADO_DE_VISTA");

        var fila = jdbc.queryForMap("""
                SELECT accion, motivo FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'documento_empleado' AND entidad_id = ? AND accion = 'DOCUMENTO_RETIRADO_DE_VISTA'
                """, documentoARetirarId);
        assertThat(fila.get("motivo")).isEqualTo("Documento cargado por error");
    }

    @Test @Order(2)
    @DisplayName("El archivo y la versión se conservan: sigue existiendo en la base tras el retiro (RN-19)")
    void elArchivoSeConserva() {
        Integer versiones = jdbc.queryForObject(
                "SELECT count(*) FROM documental.version_documento WHERE documento_empleado_id = ?",
                Integer.class, documentoARetirarId);
        assertThat(versiones).isEqualTo(1);
    }

    @Test @Order(3)
    @DisplayName("Retirar de nuevo el mismo documento: 409 DOCUMENTO_YA_RETIRADO")
    void noSePuedeRetirarDosVeces() throws Exception {
        Respuesta r = retirar(documentoARetirarId, "Segundo intento", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("DOCUMENTO_YA_RETIRADO");
    }

    @Test @Order(4)
    @DisplayName("Retirar sin motivo: 400 (validación)")
    void motivoObligatorio() {
        Respuesta r = retirar(documentoACorregirId, "", tokenAdmin);
        assertThat(r.estado).isEqualTo(400);
    }

    @Test @Order(5)
    @DisplayName("Un empleado no retira documentos: 403")
    void empleadoNoRetira() {
        Respuesta r = retirar(documentoACorregirId, "Intento no autorizado", tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    // ==================================================================
    // CU-029 · corregir el vencimiento
    // ==================================================================

    @Test @Order(6)
    @DisplayName("CU-029 · corregir el vencimiento: 200, la auditoría conserva el valor anterior y el nuevo")
    void corregirVencimiento() throws Exception {
        LocalDate nueva = LocalDate.now().plusMonths(6);
        Respuesta r = corregir(documentoACorregirId, true, nueva, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tieneVencimiento").asBoolean()).isTrue();
        assertThat(n.get("fechaVencimiento").asString()).isEqualTo(nueva.toString());

        var fila = jdbc.queryForMap("""
                SELECT valor_anterior, valor_nuevo FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'documento_empleado' AND entidad_id = ? AND accion = 'VENCIMIENTO_CORREGIDO'
                """, documentoACorregirId);
        assertThat(fila.get("valor_anterior").toString()).contains("\"tieneVencimiento\": false");
        assertThat(fila.get("valor_nuevo").toString()).contains(nueva.toString());
    }

    @Test @Order(7)
    @DisplayName("Paso 6 · reinicia los avisos de vencimiento ya emitidos sobre este documento")
    void reiniciaLosAvisosYaEmitidos() throws Exception {
        jdbc.update("""
                INSERT INTO compartido.aviso_vencimiento_emitido (entidad_tipo, entidad_id, hito_cantidad, hito_unidad)
                VALUES ('DOCUMENTO', ?, 8, 'DIAS_CALENDARIO')
                """, documentoACorregirId);
        Integer antes = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'DOCUMENTO' AND entidad_id = ?",
                Integer.class, documentoACorregirId);
        assertThat(antes).isEqualTo(1);

        Respuesta r = corregir(documentoACorregirId, true, LocalDate.now().plusMonths(3), tokenAdmin);
        assertThat(r.estado).isEqualTo(200);

        Integer despues = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'DOCUMENTO' AND entidad_id = ?",
                Integer.class, documentoACorregirId);
        assertThat(despues).isEqualTo(0);
    }

    @Test @Order(8)
    @DisplayName("FE-01 · indicador marcado sin fecha: 409 VENCIMIENTO_INCOHERENTE")
    void indicadorSinFecha() throws Exception {
        Respuesta r = corregir(documentoACorregirId, true, null, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("VENCIMIENTO_INCOHERENTE");
    }

    @Test @Order(9)
    @DisplayName("FA-01 · convertir en permanente cancela las alertas: indicador false, sin fecha")
    void convertirEnPermanente() throws Exception {
        Respuesta r = corregir(documentoACorregirId, false, null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tieneVencimiento").asBoolean()).isFalse();
        assertThat(n.get("fechaVencimiento").isNull()).isTrue();
    }

    @Test @Order(10)
    @DisplayName("No se puede corregir el vencimiento de un documento retirado de la vista")
    void noSeCorrigeUnRetirado() throws Exception {
        Respuesta r = corregir(documentoARetirarId, true, LocalDate.now().plusYears(1), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("DOCUMENTO_RETIRADO_DE_VISTA");
    }

    @Test @Order(11)
    @DisplayName("Un empleado no corrige vencimientos: 403")
    void empleadoNoCorrige() {
        Respuesta r = corregir(documentoACorregirId, true, LocalDate.now().plusYears(1), tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    // ==================================================================
    // CU-027 · documentos propios
    // ==================================================================

    @Test @Order(12)
    @DisplayName("CU-027 · el titular ve solo sus documentos vigentes, no el retirado")
    void elTitularVeSusDocumentosVigentes() throws Exception {
        Respuesta r = get("/api/documental/documentos/propios", tokenTitular);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.isArray()).isTrue();
        var ids = new java.util.ArrayList<Long>();
        n.forEach(d -> ids.add(d.get("id").asLong()));
        assertThat(ids).contains(documentoACorregirId).doesNotContain(documentoARetirarId);
    }

    @Test @Order(13)
    @DisplayName("CU-027 · el titular descarga su documento vigente: 200, mismo contenido")
    void elTitularDescargaSuDocumento() {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId + "/descargar", tokenTitular);
        assertThat(r.estado).isEqualTo(200);
        assertThat(r.cuerpo).contains("%PDF-1.4");

        var fila = jdbc.queryForMap("""
                SELECT accion FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'documento_empleado' AND entidad_id = ? AND accion = 'DOCUMENTO_DESCARGADO'
                """, documentoACorregirId);
        assertThat(fila.get("accion")).isEqualTo("DOCUMENTO_DESCARGADO");
    }

    @Test @Order(14)
    @DisplayName("FE-01 · otro empleado no descarga un documento que no es suyo: 404, no se revela que existe")
    void otroEmpleadoNoDescarga() {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId + "/descargar", tokenOtroEmpleado);
        assertThat(r.estado).isEqualTo(404);
    }

    @Test @Order(15)
    @DisplayName("El titular no ve, mediante la descarga propia, un documento retirado de la vista")
    void elTitularNoDescargaUnRetirado() {
        Respuesta r = get("/api/documental/documentos/" + documentoARetirarId + "/descargar", tokenTitular);
        assertThat(r.estado).isEqualTo(404);
    }

    // ==================================================================
    // CU-028 · versiones históricas (administrador)
    // ==================================================================

    @Test @Order(16)
    @DisplayName("CU-028 · el administrador lista las versiones, con fecha, autor y origen")
    void administradorListaVersiones() throws Exception {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId + "/versiones", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.isArray()).isTrue();
        assertThat(n.size()).isEqualTo(1);
        JsonNode version = n.get(0);
        assertThat(version.get("numero").asInt()).isEqualTo(1);
        assertThat(version.get("origen").asString()).isEqualTo("ADMINISTRADOR");
        assertThat(version.get("fechaCarga").isNull()).isFalse();
    }

    @Test @Order(17)
    @DisplayName("CU-028 · el administrador descarga una versión: 200, queda auditado como VERSION_CONSULTADA")
    void administradorDescargaVersion() {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId + "/versiones/1/descargar", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(r.cuerpo).contains("%PDF-1.4");

        var fila = jdbc.queryForMap("""
                SELECT accion FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'version_documento' AND accion = 'VERSION_CONSULTADA'
                 ORDER BY ocurrido_en DESC LIMIT 1
                """);
        assertThat(fila.get("accion")).isEqualTo("VERSION_CONSULTADA");
    }

    @Test @Order(18)
    @DisplayName("Una versión que no existe: 404")
    void versionInexistente() {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId + "/versiones/99/descargar", tokenAdmin);
        assertThat(r.estado).isEqualTo(404);
    }

    @Test @Order(19)
    @DisplayName("Un empleado no consulta versiones: 403")
    void empleadoNoConsultaVersiones() {
        Respuesta r = get("/api/documental/documentos/" + documentoACorregirId + "/versiones", tokenTitular);
        assertThat(r.estado).isEqualTo(403);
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
                ficha(correo, nombres, "3005550001"), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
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

    private long cargar(long empleadoId, long tipoDocumentoId, String nombre, boolean tieneVencimiento,
                        LocalDate fechaVencimiento, String nombreArchivo, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("tipoDocumentoId", String.valueOf(tipoDocumentoId));
        partes.add("nombre", nombre);
        partes.add("tieneVencimiento", String.valueOf(tieneVencimiento));
        if (fechaVencimiento != null) partes.add("fechaVencimiento", fechaVencimiento.toString());
        HttpHeaders cabecerasArchivo = new HttpHeaders();
        cabecerasArchivo.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(pdf()) {
            @Override
            public String getFilename() { return nombreArchivo; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabecerasArchivo));

        Respuesta r = cliente().post().uri("/api/documental/empleados/{empleadoId}/documentos", empleadoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
        try {
            return JSON.readTree(r.cuerpo).get("id").asLong();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo preparar el documento de prueba: " + r.cuerpo, e);
        }
    }

    private Respuesta retirar(long documentoId, String motivo, String token) {
        return cliente().post().uri("/api/documental/documentos/{id}/retiro", documentoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"motivo\":\"" + motivo.replace("\"", "\\\"") + "\"}")
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta corregir(long documentoId, boolean tieneVencimiento, LocalDate fecha, String token) {
        String cuerpoJson = "{\"tieneVencimiento\":" + tieneVencimiento
                + ",\"fechaVencimiento\":" + (fecha == null ? "null" : "\"" + fecha + "\"") + "}";
        return cliente().post().uri("/api/documental/documentos/{id}/vencimiento", documentoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpoJson)
                .exchange((pet, res) -> cuerpo(res));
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
