package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.contratos.aplicacion.puerto.ConversorAPdf;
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
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CU-036 (plantillas) y CU-034 (generar el documento del contrato) por HTTP,
 * conectados como {@code recuca_app} (DEC-202).
 *
 * <p>El conversor a PDF es falso ({@link MockitoBean}): estas pruebas no
 * dependen de que Gotenberg esté levantado. Lo que sí se prueba de verdad es
 * el Word rellenado que le llega al conversor, abierto con POI.</p>
 */
@DisplayName("M04 · plantillas (CU-036) y documento generado (CU-034) por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PlantillasDeContratoComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private ConversorAPdf conversor;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Plantillas-2026*";
    private static final byte[] PDF_FALSO = "%PDF-1.4\n%%contrato convertido de prueba%%EOF"
            .getBytes(StandardCharsets.UTF_8);

    private String tokenAdmin;
    private long cargoId;
    private long turnoId;
    private long empleadoId;
    private long contratoFijoId;
    private long contratoIndefinidoId;

    private long plantillaFijoId;
    private long plantillaIndefinidoId;

    @BeforeAll
    void prepararElEscenario() throws Exception {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Guía de plantillas', 'Operaciones', 'ACTIVO')");
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Guía de plantillas'::citext", Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de plantillas', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoId = elementoDe("TURNO");

        EmpleadoId admin = alta("8833590001", "admin.plantillas@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.plantillas@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8833590001"),
                "respaldo.plantillas@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-plantillas")));
        tokenAdmin = sesionPlena("admin.plantillas@recuca.com", "8833590001");

        empleadoId = alta("8833590002", "ana.plantillas@recuca.com", "Ana María").valor();
        Respuesta fijo = registrarContrato(empleadoId, "TERMINO_FIJO_PRESENCIAL", LocalDate.of(2026, 2, 1),
                LocalDate.of(2027, 1, 31));
        assertThat(fijo.estado).isEqualTo(201);
        contratoFijoId = JSON.readTree(fijo.cuerpo).get("id").asLong();

        long otro = alta("8833590003", "luis.plantillas@recuca.com", "Luis").valor();
        Respuesta indefinido = registrarContrato(otro, "TERMINO_INDEFINIDO", LocalDate.of(2026, 3, 1), null);
        assertThat(indefinido.estado).isEqualTo(201);
        contratoIndefinidoId = JSON.readTree(indefinido.cuerpo).get("id").asLong();
    }

    // ==================================================================
    // CU-036 · plantillas
    // ==================================================================

    @Test @Order(1)
    @DisplayName("CU-036 · el catálogo de campos ofrece los de la ficha y los del contrato, nada médico")
    void catalogoDeCampos() throws Exception {
        JsonNode campos = JSON.readTree(get("/api/contratos/plantillas/campos").cuerpo);
        List<String> codigos = new ArrayList<>();
        campos.forEach(c -> codigos.add(c.get("codigo").asString()));
        assertThat(codigos).contains("nombres", "identidad_numero", "salario_base", "cargo", "fecha_terminacion");
        assertThat(codigos).doesNotContain("grupo_sanguineo", "habitos_vida_salud", "talla_calzado");
    }

    @Test @Order(2)
    @DisplayName("CU-036 · crear una plantilla de Word: 201, versión 1, campos detectados")
    void crearPlantilla() throws Exception {
        Respuesta r = crearPlantilla("Contrato fijo presencial", "TERMINO_FIJO_PRESENCIAL", word(
                "Entre RECUCA y {{nombres}} {{apellidos}}, {{identidad_tipo}} {{identidad_numero}}, "
                + "cargo {{cargo}}, del {{fecha_inicio}} al {{fecha_terminacion}}, salario {{salario_base}}."));
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("ACTIVO");
        assertThat(n.get("versionVigente").get("numero").asInt()).isEqualTo(1);
        List<String> campos = new ArrayList<>();
        n.get("versionVigente").get("campos").forEach(c -> campos.add(c.get("codigo").asString()));
        assertThat(campos).containsExactlyInAnyOrder("nombres", "apellidos", "identidad_tipo", "identidad_numero",
                "cargo", "fecha_inicio", "fecha_terminacion", "salario_base");
        plantillaFijoId = n.get("id").asLong();

        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos.campo_variable_plantilla c "
                + "JOIN contratos.version_plantilla v ON v.id = c.version_plantilla_id "
                + "WHERE v.plantilla_contrato_id = ?", Integer.class, plantillaFijoId)).isEqualTo(8);
    }

    @Test @Order(3)
    @DisplayName("CU-036 FE-01 · una marca que no es ningún campo: 409, no se guarda")
    void campoInexistente() throws Exception {
        Respuesta r = crearPlantilla("Con error", "TERMINO_FIJO_PRESENCIAL", word("Hola {{nombre}} {{nombres}}"));
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("CAMPO_VARIABLE_INEXISTENTE");
        assertThat(n.get("detail").asString()).contains("{{nombre}}").doesNotContain("{{nombres}}");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos.plantilla_contrato WHERE nombre = 'Con error'",
                Integer.class)).isZero();
    }

    @Test @Order(4)
    @DisplayName("CU-036 · solo Word: un PDF como plantilla se rechaza; un nombre repetido también")
    void soloWordYNombreUnico() throws Exception {
        Respuesta pdf = crearPlantilla("En PDF", "TERMINO_FIJO_PRESENCIAL", PDF_FALSO);
        assertThat(pdf.estado).isEqualTo(409);
        assertThat(JSON.readTree(pdf.cuerpo).get("codigo").asString()).isEqualTo("PLANTILLA_NO_ES_WORD");

        Respuesta repetida = crearPlantilla("Contrato fijo presencial", "TERMINO_FIJO_PRESENCIAL", word("{{nombres}}"));
        assertThat(repetida.estado).isEqualTo(409);
        assertThat(JSON.readTree(repetida.cuerpo).get("codigo").asString()).isEqualTo("PLANTILLA_DUPLICADA");
    }

    // ==================================================================
    // CU-034 · generar
    // ==================================================================

    @Test @Order(10)
    @DisplayName("CU-034 paso 2 · solo se ofrecen las plantillas activas del tipo del contrato")
    void plantillasDisponibles() throws Exception {
        JsonNode fijo = JSON.readTree(get("/api/contratos/" + contratoFijoId + "/plantillas-disponibles").cuerpo);
        assertThat(fijo).hasSize(1);
        assertThat(fijo.get(0).get("id").asLong()).isEqualTo(plantillaFijoId);
        JsonNode indefinido = JSON.readTree(
                get("/api/contratos/" + contratoIndefinidoId + "/plantillas-disponibles").cuerpo);
        assertThat(indefinido).isEmpty();
    }

    @Test @Order(11)
    @DisplayName("CU-034 · generar: 201, el Word que llega al conversor ya trae los datos, el PDF queda guardado")
    void generar() throws Exception {
        reset(conversor);
        when(conversor.aPdf(any(), anyString())).thenReturn(PDF_FALSO);

        Respuesta r = generar(contratoFijoId, plantillaFijoId);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("numero").asInt()).isEqualTo(1);
        assertThat(n.get("plantilla").asString()).isEqualTo("Contrato fijo presencial");
        assertThat(n.get("versionPlantilla").asInt()).isEqualTo(1);

        ArgumentCaptor<byte[]> word = ArgumentCaptor.forClass(byte[].class);
        verify(conversor).aPdf(word.capture(), anyString());
        String texto = textoDe(word.getValue());
        assertThat(texto).contains("Entre RECUCA y Ana María Prueba, Cédula de ciudadanía 8833590002")
                .contains("cargo Guía de plantillas")
                .contains("del 1 de febrero de 2026 al 31 de enero de 2027")
                .contains("salario $ 2.100.000")
                .doesNotContain("{{");

        JsonNode c = contrato(empleadoId, contratoFijoId);
        assertThat(c.get("tieneArchivoPropio").asBoolean()).isTrue();
        assertThat(c.get("documentoGenerado").get("numero").asInt()).isEqualTo(1);

        Respuesta descarga = get("/api/contratos/" + contratoFijoId + "/descargar");
        assertThat(descarga.estado).isEqualTo(200);
        assertThat(descarga.cuerpo).startsWith("%PDF-1.4");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria "
                + "WHERE accion = 'DOCUMENTO_CONTRATO_GENERADO' AND entidad_id = ? AND resultado = 'EXITOSO'",
                Integer.class, contratoFijoId)).isEqualTo(1);
    }

    @Test @Order(12)
    @DisplayName("CU-034 FE-03 · si la conversión falla: 502, no se guarda nada y el fallo queda auditado")
    void conversionFallida() throws Exception {
        reset(conversor);
        when(conversor.aPdf(any(), anyString()))
                .thenThrow(new ConversorAPdf.FalloDeConversion("Gotenberg caído (prueba)", null));

        Respuesta r = generar(contratoFijoId, plantillaFijoId);
        assertThat(r.estado).isEqualTo(502);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("CONVERSION_A_PDF_NO_DISPONIBLE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos.documento_contrato WHERE contrato_id = ?",
                Integer.class, contratoFijoId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria "
                + "WHERE accion = 'DOCUMENTO_CONTRATO_GENERADO' AND entidad_id = ? AND resultado = 'FALLIDO'",
                Integer.class, contratoFijoId)).isEqualTo(1);
    }

    @Test @Order(13)
    @DisplayName("CU-036 FA-02 + CU-034 criterio 3 · versión nueva y regenerar: documento 2 vigente, el 1 se conserva")
    void versionNuevaYRegenerar() throws Exception {
        Respuesta v2 = nuevaVersion(plantillaFijoId, word("Versión 2 para {{nombres}} desde el {{fecha_inicio}}."));
        assertThat(v2.estado).isEqualTo(201);
        assertThat(JSON.readTree(v2.cuerpo).get("versionVigente").get("numero").asInt()).isEqualTo(2);

        reset(conversor);
        when(conversor.aPdf(any(), anyString())).thenReturn(PDF_FALSO);
        Respuesta r = generar(contratoFijoId, plantillaFijoId);
        assertThat(r.estado).isEqualTo(201);
        assertThat(JSON.readTree(r.cuerpo).get("numero").asInt()).isEqualTo(2);
        assertThat(JSON.readTree(r.cuerpo).get("versionPlantilla").asInt()).isEqualTo(2);

        JsonNode docs = JSON.readTree(get("/api/contratos/" + contratoFijoId + "/documentos-generados").cuerpo);
        assertThat(docs).hasSize(2);
        assertThat(docs.get(0).get("numero").asInt()).isEqualTo(2);
        assertThat(docs.get(0).get("vigente").asBoolean()).isTrue();
        assertThat(docs.get(1).get("vigente").asBoolean()).isFalse();
        assertThat(docs.get(1).get("versionPlantilla").asInt()).as("el 1 sigue trazable a la versión 1").isEqualTo(1);
    }

    @Test @Order(14)
    @DisplayName("CU-034 FE-02 · un dato que el contrato no tiene: 409 con el campo, sin llamar al conversor")
    void datosIncompletos() throws Exception {
        Respuesta p = crearPlantilla("Indefinido con terminación", "TERMINO_INDEFINIDO",
                word("{{nombres}} hasta el {{fecha_terminacion}}, profesión {{profesion}}."));
        assertThat(p.estado).isEqualTo(201);
        plantillaIndefinidoId = JSON.readTree(p.cuerpo).get("id").asLong();

        reset(conversor);
        Respuesta r = generar(contratoIndefinidoId, plantillaIndefinidoId);
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("DATOS_INCOMPLETOS_PARA_PLANTILLA");
        assertThat(n.get("detail").asString()).contains("{{fecha_terminacion}}").contains("{{profesion}}")
                .doesNotContain("{{nombres}}");
        verify(conversor, org.mockito.Mockito.never()).aPdf(any(), anyString());
    }

    @Test @Order(15)
    @DisplayName("CU-034 · una plantilla de otro tipo no sirve: 409")
    void plantillaDeOtroTipo() throws Exception {
        Respuesta r = generar(contratoFijoId, plantillaIndefinidoId);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("PLANTILLA_DE_OTRO_TIPO");
    }

    @Test @Order(16)
    @DisplayName("CU-036 FA-01 · desactivar: sale de las disponibles, no genera, y los documentos ya hechos siguen")
    void desactivar() throws Exception {
        Respuesta r = post("/api/contratos/plantillas/" + plantillaFijoId + "/desactivacion");
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("DESACTIVADO");

        assertThat(JSON.readTree(get("/api/contratos/" + contratoFijoId + "/plantillas-disponibles").cuerpo))
                .isEmpty();
        Respuesta g = generar(contratoFijoId, plantillaFijoId);
        assertThat(g.estado).isEqualTo(409);
        assertThat(JSON.readTree(g.cuerpo).get("codigo").asString()).isEqualTo("PLANTILLA_DESACTIVADA");
        assertThat(JSON.readTree(get("/api/contratos/" + contratoFijoId + "/documentos-generados").cuerpo))
                .hasSize(2);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria "
                + "WHERE entidad_tipo = 'plantilla_contrato' AND entidad_id = ? "
                + "AND accion IN ('PLANTILLA_CREADA','PLANTILLA_VERSIONADA','PLANTILLA_DESACTIVADA')",
                Integer.class, plantillaFijoId)).isEqualTo(3);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    /** Un .docx mínimo con un párrafo. */
    private static byte[] word(String texto) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText(texto);
            doc.write(salida);
            return salida.toByteArray();
        }
    }

    private static String textoDe(byte[] docx) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docx))) {
            StringBuilder sb = new StringBuilder();
            doc.getParagraphs().forEach(p -> sb.append(p.getText()).append('\n'));
            return sb.toString();
        }
    }

    private JsonNode contrato(long empleado, long contratoId) throws Exception {
        for (JsonNode c : JSON.readTree(get("/api/empleados/" + empleado + "/contratos").cuerpo)) {
            if (c.get("id").asLong() == contratoId) return c;
        }
        throw new AssertionError("No está el contrato " + contratoId);
    }

    private Respuesta crearPlantilla(String nombre, String tipo, byte[] contenido) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("nombre", nombre);
        partes.add("tipoContrato", tipo);
        partes.add("archivo", archivo(contenido, "plantilla.docx"));
        return cliente().post().uri("/api/contratos/plantillas")
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta nuevaVersion(long plantillaId, byte[] contenido) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", archivo(contenido, "plantilla-v2.docx"));
        return cliente().post().uri("/api/contratos/plantillas/{id}/versiones", plantillaId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta generar(long contratoId, long plantillaId) {
        return cliente().post().uri("/api/contratos/{id}/documentos-generados", contratoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON).body("{\"plantillaId\":" + plantillaId + "}")
                .exchange((pet, res) -> cuerpo(res));
    }

    private static HttpEntity<ByteArrayResource> archivo(byte[] contenido, String nombre) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        return new HttpEntity<>(new ByteArrayResource(contenido) {
            @Override
            public String getFilename() { return nombre; }
        }, cabeceras);
    }

    private Respuesta registrarContrato(long empleado, String tipo, LocalDate inicio, LocalDate fin) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("tipo", tipo);
        partes.add("cargoId", cargoId);
        partes.add("fechaInicio", inicio.toString());
        if (fin != null) partes.add("fechaTerminacion", fin.toString());
        return cliente().post().uri("/api/empleados/{id}/contratos", empleado)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
                .empleado().id().orElseThrow();
    }

    private String sesionPlena(String correo, String credencialInicial) {
        autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(credencialInicial), "127.0.0.1"));
        var cuenta = co.recuca.compartido.dominio.CuentaAccesoId.de(jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext", Long.class, correo));
        cambiar.ejecutar(new CambiarContrasena.Peticion(cuenta, ContrasenaEnClaro.deTextoDelBorde(credencialInicial),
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

    private DatosDeLaFicha ficha(String correo, String nombres) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Prueba", LocalDate.of(1991, 3, 20), correo, "3005550004"),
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

    private RestClient cliente() {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build();
    }

    private Respuesta get(String ruta) {
        return cliente().get().uri(ruta).header("Authorization", "Bearer " + tokenAdmin)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta post(String ruta) {
        return cliente().post().uri(ruta).header("Authorization", "Bearer " + tokenAdmin)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
