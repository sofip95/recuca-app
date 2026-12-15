package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarReingreso;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-018 paso 5 y FA-01, y CU-017 FA-01 (DEC-207), por HTTP y conectados
 * como {@code recuca_app} (DEC-133).
 *
 * <p>Un mismo empleado recorre la historia completa con los casos de uso
 * reales: vínculo 1 con un documento, un contrato y una novedad; retiro; la
 * carta de renuncia cargada después del retiro; reingreso; otro retiro. En
 * cada paso se comprueba qué ve la consulta de cada vínculo y qué carga se
 * admite.</p>
 */
@DisplayName("CU-018 y CU-017 FA-01 · vínculos cerrados por HTTP conectado como recuca_app (DEC-207)")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PeriodosCerradosComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro retirar;
    @Autowired private RegistrarReingreso reingresar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Periodos-2026*";
    private static final ActorDeLaOperacion ACTOR = ActorDeLaOperacion.SISTEMA;

    private String tokenAdmin;
    private String tokenEmpleado;
    private long cargoId;
    private long turnoId;
    private long tipoId;

    private long empleadoId;
    private long otroEmpleadoId;
    private long vinculo1;
    private long vinculo2;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de periodos', 'Administración', 'ACTIVO')");
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de periodos'::citext", Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de periodos', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoId = elementoDe("TURNO");

        EmpleadoId admin = alta("8844660001", "admin.periodos@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.periodos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8844660001"),
                "respaldo.periodos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-periodos")));
        tokenAdmin = sesionPlena("admin.periodos@recuca.com", "8844660001");

        EmpleadoId otro = alta("8844660002", "otro.periodos@recuca.com", "Otro");
        otroEmpleadoId = otro.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(otro, null));
        tokenEmpleado = sesionPlena("otro.periodos@recuca.com", "8844660002");

        empleadoId = alta("8844660003", "ramiro.periodos@recuca.com", "Ramiro").valor();
        vinculo1 = vinculoVigente(empleadoId);

        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Soporte de periodos prueba HTTP', 'OPCIONAL')");
        tipoId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Soporte de periodos prueba HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')",
                tipoId);
    }

    @Test @Order(1)
    @DisplayName("Vínculo 1 activo: documento, contrato y novedad quedan en el vínculo 1")
    void vinculoUnoConSusDatos() throws Exception {
        assertThat(subir(empleadoId, "Hoja de vida del vínculo 1", null, tokenAdmin).estado).isEqualTo(201);

        MultiValueMap<String, Object> contrato = new LinkedMultiValueMap<>();
        contrato.add("tipo", "TERMINO_INDEFINIDO");
        contrato.add("cargoId", cargoId);
        contrato.add("fechaInicio", "2026-01-15");
        Respuesta c = cliente().post().uri("/api/empleados/{id}/contratos", empleadoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(contrato)
                .exchange((pet, res) -> cuerpo(res));
        assertThat(c.estado).as(c.cuerpo).isEqualTo(201);

        Respuesta n = cliente().post().uri("/api/ausentismo/empleados/{id}/novedades", empleadoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"tipo":"PERMISO","fechaInicio":"2026-02-10","fechaFin":"2026-02-10","diasHabiles":1,
                         "diasTotales":1,"motivo":"Diligencia","remunerada":true,"confirmarTraslape":false}""")
                .exchange((pet, res) -> cuerpo(res));
        assertThat(n.estado).as(n.cuerpo).isEqualTo(201);
    }

    @Test @Order(2)
    @DisplayName("CU-017 FA-01 · retirado: sin vínculo sigue siendo EMPLEADO_NO_ACTIVO; en el vínculo que cerró el retiro, 201")
    void cartaDeRenunciaDespuesDelRetiro() throws Exception {
        retirar.ejecutar(EmpleadoId.de(empleadoId), LocalDate.of(2026, 3, 31), MotivoDeRetiro.RENUNCIA,
                "Carta pendiente", ACTOR);

        Respuesta sinVinculo = subirOtro(empleadoId, "Carta de renuncia", null, tokenAdmin);
        assertThat(sinVinculo.estado).isEqualTo(409);
        assertThat(codigo(sinVinculo)).isEqualTo("EMPLEADO_NO_ACTIVO");

        Respuesta enElVinculo = subirOtro(empleadoId, "Carta de renuncia", vinculo1, tokenAdmin);
        assertThat(enElVinculo.estado).as(enElVinculo.cuerpo).isEqualTo(201);
        long documentoId = JSON.readTree(enElVinculo.cuerpo).get("id").asLong();
        assertThat(jdbc.queryForObject("SELECT periodo_laboral_id FROM documental.documento_empleado WHERE id = ?",
                Long.class, documentoId)).isEqualTo(vinculo1);

        var asiento = jdbc.queryForMap("""
                SELECT accion, periodo_laboral_id, motivo FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'documento_empleado' AND entidad_id = ?
                """, documentoId);
        assertThat(asiento.get("accion")).isEqualTo("DOCUMENTO_CARGADO");
        assertThat(asiento.get("periodo_laboral_id")).isEqualTo(vinculo1);
        assertThat((String) asiento.get("motivo")).contains("vínculo cerrado por el retiro");

        assertThat(nombres(get("/api/documental/empleados/" + empleadoId + "/documentos?periodoLaboralId=" + vinculo1)))
                .containsExactlyInAnyOrder("Hoja de vida del vínculo 1", "Carta de renuncia");
    }

    @Test @Order(3)
    @DisplayName("Reingreso: el vínculo 1 ya no admite cargas y cada consulta separa los dos vínculos (RN-13)")
    void reingresoSeparaLosVinculos() throws Exception {
        reingresar.ejecutar(EmpleadoId.de(empleadoId), ficha("ramiro.periodos@recuca.com", "Ramiro", "3005550000"),
                LocalDate.of(2026, 5, 1), ACTOR);
        vinculo2 = vinculoVigente(empleadoId);
        assertThat(vinculo2).isNotEqualTo(vinculo1);

        Respuesta enElCerrado = subir(empleadoId, "Tarde", vinculo1, tokenAdmin);
        assertThat(enElCerrado.estado).isEqualTo(409);
        assertThat(codigo(enElCerrado)).isEqualTo("VINCULO_NO_ADMITE_CARGA");

        assertThat(subir(empleadoId, "Hoja de vida del vínculo 2", null, tokenAdmin).estado).isEqualTo(201);

        String docs = "/api/documental/empleados/" + empleadoId + "/documentos";
        assertThat(nombres(get(docs))).containsExactly("Hoja de vida del vínculo 2");
        assertThat(nombres(get(docs + "?periodoLaboralId=" + vinculo1)))
                .containsExactlyInAnyOrder("Hoja de vida del vínculo 1", "Carta de renuncia");
        assertThat(nombres(get(docs + "?periodoLaboralId=" + vinculo2))).containsExactly("Hoja de vida del vínculo 2");

        String contratos = "/api/empleados/" + empleadoId + "/contratos";
        assertThat(get(contratos + "?periodoLaboralId=" + vinculo1)).hasSize(1);
        assertThat(get(contratos + "?periodoLaboralId=" + vinculo2)).isEmpty();
        assertThat(get(contratos)).as("sin vínculo, el historial completo de siempre").hasSize(1);

        String novedades = "/api/ausentismo/empleados/" + empleadoId + "/historial";
        assertThat(get(novedades + "?periodoLaboralId=" + vinculo1)).hasSize(1);
        assertThat(get(novedades + "?periodoLaboralId=" + vinculo2)).isEmpty();

        JsonNode capacitaciones = getObjeto("/api/capacitaciones/empleados/" + empleadoId
                + "/historial?periodoLaboralId=" + vinculo1);
        assertThat(capacitaciones.get("asistencias")).isEmpty();
        assertThat(capacitaciones.get("externas")).isEmpty();
        assertThat(capacitaciones.get("inducciones")).isEmpty();
    }

    @Test @Order(4)
    @DisplayName("Un vínculo de otro empleado responde vacío, no los datos de ese otro")
    void vinculoDeOtroEmpleado() throws Exception {
        String docs = "/api/documental/empleados/" + otroEmpleadoId + "/documentos?periodoLaboralId=" + vinculo1;
        assertThat(get(docs)).isEmpty();
        assertThat(get("/api/empleados/" + otroEmpleadoId + "/contratos?periodoLaboralId=" + vinculo1)).isEmpty();
        assertThat(get("/api/ausentismo/empleados/" + otroEmpleadoId + "/historial?periodoLaboralId=" + vinculo1))
                .isEmpty();
    }

    @Test @Order(5)
    @DisplayName("Segundo retiro: solo el vínculo más reciente admite la carga; el vínculo 1 sigue cerrado a cargas")
    void soloElUltimoVinculoAdmiteCargas() throws Exception {
        retirar.ejecutar(EmpleadoId.de(empleadoId), LocalDate.of(2026, 6, 30), MotivoDeRetiro.FIN_DE_CONTRATO,
                null, ACTOR);

        Respuesta viejo = subir(empleadoId, "Liquidación vieja", vinculo1, tokenAdmin);
        assertThat(viejo.estado).isEqualTo(409);
        assertThat(codigo(viejo)).isEqualTo("VINCULO_NO_ADMITE_CARGA");

        assertThat(subir(empleadoId, "Liquidación", vinculo2, tokenAdmin).estado).isEqualTo(201);
    }

    @Test @Order(6)
    @DisplayName("Un empleado no consulta ni carga en vínculos ajenos: 403")
    void empleadoNoTieneAcceso() {
        Respuesta consulta = cliente().get()
                .uri("/api/documental/empleados/{id}/documentos?periodoLaboralId={p}", empleadoId, vinculo1)
                .header("Authorization", "Bearer " + tokenEmpleado).exchange((pet, res) -> cuerpo(res));
        assertThat(consulta.estado).isEqualTo(403);
        assertThat(subir(empleadoId, "x", vinculo2, tokenEmpleado).estado).isEqualTo(403);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private long vinculoVigente(long empleado) {
        return jdbc.queryForObject("SELECT id FROM empleados.periodo_laboral WHERE empleado_id = ? AND estado = 'VIGENTE'",
                Long.class, empleado);
    }

    private List<JsonNode> get(String ruta) throws Exception {
        JsonNode arreglo = getObjeto(ruta);
        assertThat(arreglo.isArray()).as(ruta).isTrue();
        List<JsonNode> lista = new ArrayList<>();
        arreglo.forEach(lista::add);
        return lista;
    }

    private JsonNode getObjeto(String ruta) throws Exception {
        Respuesta r = cliente().get().uri(ruta).header("Authorization", "Bearer " + tokenAdmin)
                .exchange((pet, res) -> cuerpo(res));
        assertThat(r.estado).as(ruta + " → " + r.cuerpo).isEqualTo(200);
        return JSON.readTree(r.cuerpo);
    }

    private static List<String> nombres(List<JsonNode> documentos) {
        return documentos.stream().map(d -> d.get("nombre").asString()).toList();
    }

    private static String codigo(Respuesta r) throws Exception {
        return JSON.readTree(r.cuerpo).get("codigo").asString();
    }

    private RestClient cliente() {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build();
    }

    private Respuesta subir(long empleado, String nombre, Long vinculo, String token) {
        return subir(empleado, tipoId, nombre, vinculo, token);
    }

    /** CU-021 FA-04 · «Otro», sin tipo: no reemplaza al documento vigente del tipo de prueba. */
    private Respuesta subirOtro(long empleado, String nombre, Long vinculo, String token) {
        return subir(empleado, null, nombre, vinculo, token);
    }

    private Respuesta subir(long empleado, Long tipo, String nombre, Long vinculo, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        if (tipo != null) partes.add("tipoDocumentoId", String.valueOf(tipo));
        partes.add("nombre", nombre);
        partes.add("tieneVencimiento", "false");
        if (vinculo != null) partes.add("periodoLaboralId", String.valueOf(vinculo));
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(("%PDF-1.4\n" + nombre + "\n%%EOF")
                .getBytes(StandardCharsets.UTF_8)) {
            @Override
            public String getFilename() { return "soporte.pdf"; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabeceras));
        return cliente().post().uri("/api/documental/empleados/{id}/documentos", empleado)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, "3005550000"), LocalDate.of(2026, 1, 15), ACTOR)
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
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoId),
                        new BigDecimal("2100000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")), ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")), ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")), ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")), null, "Envigado", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private record Respuesta(int estado, String cuerpo) {}

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
