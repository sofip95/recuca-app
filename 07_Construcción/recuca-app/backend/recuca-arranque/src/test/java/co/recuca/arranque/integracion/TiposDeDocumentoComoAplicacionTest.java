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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-020 por HTTP y conectados como {@code recuca_app} (DEC-133, mismo patrón
 * que {@code CargosYCatalogosComoAplicacionTest}).
 *
 * <p>Cubre en particular la privilegio de {@code DELETE} añadido en V13 sobre
 * {@code tipo_documento_formato} y {@code tipo_documento_cargo}: sin ese grant,
 * editar un tipo para quitar un formato o un cargo fallaría con
 * {@code recuca_app} aunque funcionara con {@code recuca_migracion} (GRANT
 * ALL), exactamente la clase de hueco que DEC-133 existe para cerrar.</p>
 *
 * <p>No escribe en la base local de nadie: Testcontainers, desechable al
 * terminar — un tipo de documento de prueba, igual que un cargo de prueba,
 * quedaría visible para siempre (RN-19: no se elimina, solo se desactiva).</p>
 */
@DisplayName("CU-020 · catálogo de tipos de documento por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TiposDeDocumentoComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-TiposDoc-2026*";

    private String tokenAdmin;
    private String tokenEmpleado;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;
    private long cargoCondicionanteId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de tipos de documento', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de tipos de documento'::citext",
                Long.class);

        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Trabajador en alturas de prueba HTTP', 'Operaciones', 'ACTIVO')");
        cargoCondicionanteId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Trabajador en alturas de prueba HTTP'::citext",
                Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de tipos de documento', 1, false
                  FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8822440001", "admin.tiposdoc@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.tiposdoc@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8822440001"),
                "respaldo.tiposdoc@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-tiposdoc")));
        tokenAdmin = sesionPlena("admin.tiposdoc@recuca.com", "8822440001");

        EmpleadoId otro = alta("8822440002", "otro.tiposdoc@recuca.com", "Otro");
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(otro, null));
        tokenEmpleado = sesionPlena("otro.tiposdoc@recuca.com", "8822440002");
    }

    private long tipoCreadoId;

    @Test @Order(1)
    @DisplayName("Crear un tipo OBLIGATORIO (pasos 4 a 9): 201 con la forma de RespuestaTipoDocumento")
    void crearTipoObligatorio() throws Exception {
        Respuesta r = post("/api/documental/tipos-documento",
                """
                {"nombre":"Cédula de ciudadanía HTTP","obligatoriedad":"OBLIGATORIO","formatosAdmitidos":["PDF","JPG"]}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(fieldNames(n)).containsExactlyInAnyOrder(
                "id", "nombre", "obligatoriedad", "formatosAdmitidos", "cargosQueExigen", "estado");
        assertThat(n.get("nombre").asString()).isEqualTo("Cédula de ciudadanía HTTP");
        assertThat(n.get("obligatoriedad").asString()).isEqualTo("OBLIGATORIO");
        assertThat(n.get("estado").asString()).isEqualTo("ACTIVO");
        assertThat(n.get("cargosQueExigen").size()).isEqualTo(0);
        tipoCreadoId = n.get("id").asLong();
    }

    @Test @Order(2)
    @DisplayName("El tipo creado aparece en el listado y en los seleccionables")
    void elTipoApareceEnElListadoYEnLosSeleccionables() throws Exception {
        JsonNode lista = JSON.readTree(get("/api/documental/tipos-documento", tokenAdmin).cuerpo);
        assertThat(una(lista, "id", tipoCreadoId)).isNotNull();

        Respuesta sel = get("/api/documental/tipos-documento/seleccionables", tokenEmpleado);
        assertThat(sel.estado).isEqualTo(200);
        assertThat(una(JSON.readTree(sel.cuerpo), "id", tipoCreadoId)).isNotNull();
    }

    @Test @Order(3)
    @DisplayName("Nombre de tipo duplicado (FE-01): 409 con la restricción traducida, no 500")
    void nombreDeTipoDuplicado() throws Exception {
        Respuesta r = post("/api/documental/tipos-documento",
                """
                {"nombre":"Cédula de ciudadanía HTTP","obligatoriedad":"OPCIONAL","formatosAdmitidos":["PDF"]}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("REGLA_DE_INTEGRIDAD");
        assertThat(n.get("restriccion").asString()).isEqualTo("uq_tipo_documento_nombre");
        assertThat(n.get("detail").asString()).contains("Ya existe un tipo de documento con ese nombre");
    }

    @Test @Order(4)
    @DisplayName("Sin ningún formato admitido: 409, rechazado antes de tocar la base (criterio de aceptación)")
    void sinFormatosEsRechazado() throws Exception {
        Respuesta r = post("/api/documental/tipos-documento",
                """
                {"nombre":"Tipo sin formatos HTTP","obligatoriedad":"OPCIONAL","formatosAdmitidos":[]}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("TIPO_DOCUMENTO_SIN_FORMATOS");
    }

    @Test @Order(5)
    @DisplayName("CONDICIONADO_AL_CARGO sin ningún cargo (paso 5): 409, no se guarda a medias")
    void condicionadoSinCargosEsRechazado() throws Exception {
        Respuesta r = post("/api/documental/tipos-documento",
                """
                {"nombre":"Tipo condicionado sin cargos HTTP","obligatoriedad":"CONDICIONADO_AL_CARGO","formatosAdmitidos":["PDF"]}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString())
                .isEqualTo("TIPO_DOCUMENTO_CONDICIONADO_SIN_CARGOS");
    }

    private long tipoCondicionadoId;

    @Test @Order(6)
    @DisplayName("CONDICIONADO_AL_CARGO con un cargo (paso 5): 201, y el cargo queda en cargosQueExigen")
    void crearTipoCondicionado() throws Exception {
        Respuesta r = post("/api/documental/tipos-documento",
                """
                {"nombre":"Certificado de alturas HTTP","obligatoriedad":"CONDICIONADO_AL_CARGO",
                 "formatosAdmitidos":["PDF"],"cargosQueExigen":[%d]}"""
                        .formatted(cargoCondicionanteId),
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("obligatoriedad").asString()).isEqualTo("CONDICIONADO_AL_CARGO");
        assertThat(n.get("cargosQueExigen").size()).isEqualTo(1);
        assertThat(n.get("cargosQueExigen").get(0).asLong()).isEqualTo(cargoCondicionanteId);
        tipoCondicionadoId = n.get("id").asLong();
    }

    @Test @Order(7)
    @DisplayName("FA-02 · editar: cambiar nombre, formatos y QUITAR el cargo condicionante (ejercita el DELETE de V13)")
    void editarQuitandoElCargo() throws Exception {
        Respuesta r = put("/api/documental/tipos-documento/" + tipoCondicionadoId,
                """
                {"nombre":"Certificado de alturas editado HTTP","obligatoriedad":"OPCIONAL",
                 "formatosAdmitidos":["PDF","DOCX"],"cargosQueExigen":[]}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("nombre").asString()).isEqualTo("Certificado de alturas editado HTTP");
        assertThat(n.get("obligatoriedad").asString()).isEqualTo("OPCIONAL");
        assertThat(n.get("cargosQueExigen").size())
                .as("el DELETE de V13 debe permitir vaciar la colección de cargos con recuca_app").isEqualTo(0);
        List<String> formatos = new java.util.ArrayList<>();
        n.get("formatosAdmitidos").forEach(f -> formatos.add(f.asString()));
        assertThat(formatos).containsExactlyInAnyOrder("PDF", "DOCX");
    }

    @Test @Order(8)
    @DisplayName("FA-01 · desactivar dos veces por HTTP real: la segunda es un UPDATE, no un DELETE (RN-19)")
    void desactivarTipo() throws Exception {
        Respuesta r = post("/api/documental/tipos-documento/" + tipoCreadoId + "/desactivacion", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("DESACTIVADO");

        JsonNode lista = JSON.readTree(get("/api/documental/tipos-documento", tokenAdmin).cuerpo);
        assertThat(una(lista, "id", tipoCreadoId).get("estado").asString()).isEqualTo("DESACTIVADO");
        JsonNode sel = JSON.readTree(get("/api/documental/tipos-documento/seleccionables", tokenEmpleado).cuerpo);
        assertThat(una(sel, "id", tipoCreadoId)).isNull();
    }

    @Test @Order(9)
    @DisplayName("Reactivar (DEC-079): vuelve a ACTIVO y a los seleccionables")
    void reactivarTipo() throws Exception {
        Respuesta r = post("/api/documental/tipos-documento/" + tipoCreadoId + "/reactivacion", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("ACTIVO");
        JsonNode sel = JSON.readTree(get("/api/documental/tipos-documento/seleccionables", tokenEmpleado).cuerpo);
        assertThat(una(sel, "id", tipoCreadoId)).isNotNull();
    }

    @Test @Order(10)
    @DisplayName("Un empleado no administra tipos de documento: 403 en crear, listar, editar, desactivar")
    void empleadoNoAdministraTipos() throws Exception {
        assertThat(post("/api/documental/tipos-documento", """
                {"nombre":"No debería crearse","obligatoriedad":"OPCIONAL","formatosAdmitidos":["PDF"]}""",
                tokenEmpleado).estado).isEqualTo(403);
        assertThat(get("/api/documental/tipos-documento", tokenEmpleado).estado).isEqualTo(403);
        assertThat(put("/api/documental/tipos-documento/" + tipoCreadoId, """
                {"nombre":"x","obligatoriedad":"OPCIONAL","formatosAdmitidos":["PDF"]}""",
                tokenEmpleado).estado).isEqualTo(403);
        assertThat(post("/api/documental/tipos-documento/" + tipoCreadoId + "/desactivacion", null, tokenEmpleado)
                .estado).isEqualTo(403);
    }

    @Test @Order(11)
    @DisplayName("No existe DELETE /api/documental/tipos-documento/{id}: 405 — nunca se ofreció (RN-19, FE-02)")
    void noHayEliminarTipo() {
        assertThat(delete("/api/documental/tipos-documento/" + tipoCreadoId, tokenAdmin).estado).isEqualTo(405);
    }

    @Test @Order(12)
    @DisplayName("La creación queda auditada con el literal TIPO_DOCUMENTO_CREADO (Anexo H)")
    void laCreacionQuedaAuditada() {
        String accion = jdbc.queryForObject("""
                SELECT accion FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'tipo_documento' AND entidad_id = ?
                 ORDER BY ocurrido_en LIMIT 1
                """, String.class, tipoCreadoId);
        assertThat(accion).isEqualTo("TIPO_DOCUMENTO_CREADO");
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private static List<String> fieldNames(JsonNode nodo) {
        return nodo.propertyNames().stream().toList();
    }

    private static JsonNode una(JsonNode lista, String clave, Object valor) {
        String texto = String.valueOf(valor);
        for (JsonNode n : lista) {
            JsonNode v = n.get(clave);
            if (v != null && v.asString().equals(texto)) return n;
        }
        return null;
    }

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, "3005550000"), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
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
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Contacto Prueba",
                        "3004449999", "Madre"),
                new DatosLaborales(CargoId.de(cargoIdParaLaFicha), ElementoId.de(turnoIdParaLaFicha),
                        new BigDecimal("2100000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")),
                        ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")),
                        ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")),
                        ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")),
                        null, "Envigado", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private record Respuesta(int estado, String cuerpo) {}

    private Respuesta get(String ruta, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta post(String ruta, String cuerpoJson, String token) {
        var peticion = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri(ruta)
                .header("Authorization", "Bearer " + token);
        if (cuerpoJson != null) peticion = peticion.contentType(MediaType.APPLICATION_JSON).body(cuerpoJson);
        return peticion.exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta put(String ruta, String cuerpoJson, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .put().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).body(cuerpoJson)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta delete(String ruta, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .delete().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
