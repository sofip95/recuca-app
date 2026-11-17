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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * M13 · CU-116 y CU-117 por HTTP, conectado como {@code recuca_app} (DEC-133,
 * DEC-204), más la descarga del soporte de una novedad que CU-117 paso 5
 * necesitaba.
 *
 * <p>Todo el escenario cuelga de un cargo propio y todas las consultas filtran
 * por él: la base de pruebas es compartida con las demás clases, y sin ese
 * filtro las cifras dependerían del orden en que JUnit las ejecute.</p>
 *
 * <p>Marzo de 2026, empleado A: vacaciones del 2 al 6 (5 hábiles, 5 totales),
 * incapacidad común del 5 al 10 (4 y 6, con soporte y código de enfermedad),
 * permiso del 31 de marzo al 2 de abril (3 y 3) y una marcación manual el 16.
 * Empleado B: un permiso radicado el 20, pendiente. Empleado C: licencia de
 * luto el 12 y 13, y después se retira.</p>
 */
@DisplayName("M13 · reportes de asistencia y ausentismos por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ReportesComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro registrarRetiro;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Reportes-2026*";
    private static final String MARZO = "desde=2026-03-01&hasta=2026-03-31";
    private static final byte[] SOPORTE = "%PDF-1.4\n%%soporte de incapacidad%%EOF".getBytes(StandardCharsets.UTF_8);

    private String tokenAdmin;
    private String tokenB;
    private long cargoId;
    private long turnoId;
    private long empleadoAId;
    private long empleadoBId;
    private long empleadoCId;
    private long incapacidadId;
    private long vacacionesId;

    @BeforeAll
    void prepararElEscenario() throws Exception {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de reportes', 'Reportes', 'ACTIVO')");
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de reportes'::citext", Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de reportes', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoId = elementoDe("TURNO");

        EmpleadoId admin = alta("8866770001", "admin.reportes@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.reportes@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8866770001"),
                "respaldo.reportes@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-reportes")));
        tokenAdmin = sesionPlena("admin.reportes@recuca.com", "8866770001");
        // El administrador también es empleado activo del cargo: CU-116 lo
        // cuenta como una fila más, sin marcaciones ni novedades.

        empleadoAId = alta("8866770002", "a.reportes@recuca.com", "Ana").valor();
        EmpleadoId b = alta("8866770003", "b.reportes@recuca.com", "Beto");
        empleadoBId = b.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(b, null));
        tokenB = sesionPlena("b.reportes@recuca.com", "8866770003");
        empleadoCId = alta("8866770004", "c.reportes@recuca.com", "Ciro").valor();

        vacacionesId = idDe(post("/api/ausentismo/empleados/" + empleadoAId + "/novedades", """
                {"tipo":"VACACIONES","fechaInicio":"2026-03-02","fechaFin":"2026-03-06","diasHabiles":5,
                 "diasTotales":5,"remunerada":true,"confirmarTraslape":true}""", tokenAdmin));
        incapacidadId = idDe(post("/api/ausentismo/empleados/" + empleadoAId + "/incapacidades", """
                {"tipo":"INCAPACIDAD_DE_ORIGEN_COMUN","fechaInicio":"2026-03-05","fechaFin":"2026-03-10",
                 "entidadExpedidora":"EPS Sura","diasHabiles":4,"diasTotales":6,"codigoEnfermedad":"J06.9",
                 "remunerada":true,"confirmarTraslape":true}""", tokenAdmin));
        idDe(post("/api/ausentismo/empleados/" + empleadoAId + "/novedades", """
                {"tipo":"PERMISO","fechaInicio":"2026-03-31","fechaFin":"2026-04-02","diasHabiles":3,
                 "diasTotales":3,"remunerada":true,"confirmarTraslape":true}""", tokenAdmin));
        assertThat(subirSoporte(incapacidadId).estado).isEqualTo(201);
        assertThat(post("/api/ausentismo/empleados/" + empleadoAId + "/marcaciones-manuales", """
                {"fecha":"2026-03-16","horaEntrada":"08:00:00","horaSalida":"17:00:00",
                 "confirmarSincronizada":false}""", tokenAdmin).estado).isEqualTo(201);

        idDe(post("/api/ausentismo/mi-ausentismo/solicitudes", """
                {"tipo":"PERMISO","fechaInicio":"2026-03-20","fechaFin":"2026-03-20","motivo":"Trámite"}""",
                tokenB));

        idDe(post("/api/ausentismo/empleados/" + empleadoCId + "/novedades", """
                {"tipo":"LICENCIA_DE_LUTO","fechaInicio":"2026-03-12","fechaFin":"2026-03-13","diasHabiles":2,
                 "diasTotales":2,"remunerada":true,"confirmarTraslape":true}""", tokenAdmin));
        registrarRetiro.ejecutar(EmpleadoId.de(empleadoCId), LocalDate.now(), MotivoDeRetiro.RENUNCIA, null,
                ActorDeLaOperacion.SISTEMA);
    }

    // ------------------------------------------------------------------
    // CU-117
    // ------------------------------------------------------------------

    @Test
    @DisplayName("CU-117 · el periodo vigente: las 4 novedades de A y B, totales solo de las aprobadas")
    void reporteDeAusentismos() throws Exception {
        JsonNode r = getJson("/api/reportes/ausentismos?" + MARZO + "&cargoId=" + cargoId);

        assertThat(r.get("sinNovedades").asBoolean()).isFalse();
        List<String> tipos = new ArrayList<>();
        for (JsonNode f : r.get("filas")) tipos.add(f.get("tipo").asString());
        assertThat(tipos).containsExactly("VACACIONES", "INCAPACIDAD_DE_ORIGEN_COMUN", "PERMISO", "PERMISO");

        JsonNode incapacidad = r.get("filas").get(1);
        assertThat(incapacidad.get("cedula").asString()).isEqualTo("8866770002");
        assertThat(incapacidad.get("cargo").asString()).isEqualTo("Auxiliar de reportes");
        assertThat(incapacidad.get("tieneSoporte").asBoolean()).isTrue();
        assertThat(incapacidad.has("codigoEnfermedad")).as("el dato de salud no viaja en la tabla").isFalse();

        // Criterio 2 y RN-12: la suma exacta de lo digitado, sin recortar el
        // permiso que se sale del mes. La pendiente de B no suma.
        JsonNode totales = r.get("totales");
        assertThat(totales.get("novedades").asLong()).isEqualTo(4);
        assertThat(totales.get("aprobadas").asLong()).isEqualTo(3);
        assertThat(totales.get("diasTotales").decimalValue()).isEqualByComparingTo("14");
        assertThat(totales.get("diasHabiles").decimalValue()).isEqualByComparingTo("12");

        // FA-02 · de más a menos días.
        assertThat(r.get("totalesPorTipo").get(0).get("tipo").asString()).isEqualTo("INCAPACIDAD_DE_ORIGEN_COMUN");
        assertThat(r.get("totalesPorTipo").get(0).get("causaMedica").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("CU-117 criterio 4 · con periodos anteriores entra la licencia del retirado, marcada")
    void incluyePeriodosAnteriores() throws Exception {
        JsonNode r = getJson("/api/reportes/ausentismos?" + MARZO + "&cargoId=" + cargoId
                + "&incluirPeriodosAnteriores=true");
        assertThat(r.get("filas")).hasSize(5);
        boolean hallada = false;
        for (JsonNode f : r.get("filas")) {
            if (f.get("empleadoId").asLong() == empleadoCId) {
                hallada = true;
                assertThat(f.get("delPeriodoVigente").asBoolean()).isFalse();
            }
        }
        assertThat(hallada).isTrue();
    }

    @Test
    @DisplayName("CU-117 FA-01 y filtros · causa médica, estado, tipo y empleado")
    void filtros() throws Exception {
        JsonNode medica = getJson("/api/reportes/ausentismos?" + MARZO + "&cargoId=" + cargoId + "&causaMedica=true");
        assertThat(medica.get("filas")).hasSize(1);
        assertThat(medica.get("filas").get(0).get("novedadId").asLong()).isEqualTo(incapacidadId);

        JsonNode pendientes = getJson("/api/reportes/ausentismos?" + MARZO + "&cargoId=" + cargoId
                + "&estado=PENDIENTE");
        assertThat(pendientes.get("filas")).hasSize(1);
        assertThat(pendientes.get("filas").get(0).get("empleadoId").asLong()).isEqualTo(empleadoBId);
        assertThat(pendientes.get("totales").get("aprobadas").asLong()).isZero();

        JsonNode vacaciones = getJson("/api/reportes/ausentismos?" + MARZO + "&cargoId=" + cargoId
                + "&tipo=VACACIONES");
        assertThat(vacaciones.get("filas")).hasSize(1);

        JsonNode deB = getJson("/api/reportes/ausentismos?" + MARZO + "&empleadoId=" + empleadoBId);
        assertThat(deB.get("filas")).hasSize(1);

        JsonNode porArea = getJson("/api/reportes/ausentismos?" + MARZO + "&area=Reportes");
        assertThat(porArea.get("filas")).hasSize(4);
    }

    @Test
    @DisplayName("CU-117 FE-01 · un periodo sin novedades se marca como tal")
    void periodoSinNovedades() throws Exception {
        JsonNode r = getJson("/api/reportes/ausentismos?desde=2025-01-01&hasta=2025-01-31&cargoId=" + cargoId);
        assertThat(r.get("sinNovedades").asBoolean()).isTrue();
        assertThat(r.get("filas")).isEmpty();
    }

    @Test
    @DisplayName("CU-117 · rango invertido, demasiado amplio o tipo inexistente: 409")
    void rangosYFiltrosInvalidos() {
        assertThat(codigo(get("/api/reportes/ausentismos?desde=2026-03-31&hasta=2026-03-01", tokenAdmin)))
                .isEqualTo("RANGO_INCOHERENTE");
        assertThat(codigo(get("/api/reportes/ausentismos?desde=2025-01-01&hasta=2026-03-01", tokenAdmin)))
                .isEqualTo("RANGO_DEMASIADO_AMPLIO");
        assertThat(codigo(get("/api/reportes/ausentismos?" + MARZO + "&tipo=VACACIONE", tokenAdmin)))
                .isEqualTo("TIPO_DE_NOVEDAD_DESCONOCIDO");
        assertThat(codigo(get("/api/reportes/asistencia?desde=2026-03-31&hasta=2026-03-01", tokenAdmin)))
                .isEqualTo("RANGO_INCOHERENTE");
    }

    @Test
    @DisplayName("CU-117 paso 5 · el detalle trae el código de enfermedad descifrado y la versión del soporte")
    void detalleConSoporte() throws Exception {
        JsonNode d = getJson("/api/reportes/ausentismos/" + incapacidadId);
        assertThat(d.get("codigoEnfermedad").asString()).isEqualTo("J06.9");
        assertThat(d.get("entidadExpedidora").asString()).isEqualTo("EPS Sura");
        assertThat(d.get("soportes")).hasSize(1);
        assertThat(d.get("soportes").get(0).get("vigente").asBoolean()).isTrue();

        assertThat(get("/api/reportes/ausentismos/999999", tokenAdmin).estado).isEqualTo(404);
    }

    @Test
    @DisplayName("Soporte · se descarga tal cual y queda auditado; sin soporte, 404")
    void descargarSoporte() {
        Respuesta r = get("/api/ausentismo/empleados/novedades/" + incapacidadId + "/soporte/descargar", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(r.cuerpo.getBytes(StandardCharsets.UTF_8)).isEqualTo(SOPORTE);

        Integer auditado = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'SOPORTE_DE_NOVEDAD_DESCARGADO' AND entidad_id = ?
                """, Integer.class, incapacidadId);
        assertThat(auditado).isEqualTo(1);

        assertThat(get("/api/ausentismo/empleados/novedades/" + vacacionesId + "/soporte/descargar", tokenAdmin)
                .estado).isEqualTo(404);
        assertThat(get("/api/ausentismo/empleados/novedades/" + incapacidadId + "/soporte/descargar?numero=2",
                tokenAdmin).estado).isEqualTo(404);
    }

    // ------------------------------------------------------------------
    // CU-116
    // ------------------------------------------------------------------

    @Test
    @DisplayName("CU-116 · días distintos con marcación y cubiertos, con el desglose por tipo")
    void reporteDeAsistencia() throws Exception {
        JsonNode r = getJson("/api/reportes/asistencia?" + MARZO + "&cargoId=" + cargoId);

        JsonNode a = filaDe(r, empleadoAId);
        assertThat(a.get("cedula").asString()).isEqualTo("8866770002");
        assertThat(a.get("diasConMarcacion").asLong()).isEqualTo(1);
        // Del 2 al 10 son 9 días aunque vacaciones e incapacidad se traslapen
        // el 5 y el 6; más el 31 del permiso que sigue en abril.
        assertThat(a.get("diasCubiertosPorNovedades").asLong()).isEqualTo(10);
        assertThat(a.get("diasPorTipo").get("VACACIONES").asLong()).isEqualTo(5);
        assertThat(a.get("diasPorTipo").get("INCAPACIDAD_DE_ORIGEN_COMUN").asLong()).isEqualTo(6);
        assertThat(a.get("diasPorTipo").get("PERMISO").asLong()).isEqualTo(1);

        // La solicitud pendiente de B no cubre ningún día.
        JsonNode b = filaDe(r, empleadoBId);
        assertThat(b.get("diasCubiertosPorNovedades").asLong()).isZero();
        assertThat(b.get("diasPorTipo").isEmpty()).isTrue();

        // RN-11 · el retirado no aparece.
        for (JsonNode f : r.get("filas")) {
            assertThat(f.get("empleadoId").asLong()).isNotEqualTo(empleadoCId);
        }

        // Criterio 2 · ninguna columna de tardanza, cumplimiento, meta o saldo.
        List<String> columnas = new ArrayList<>();
        for (var propiedad : a.properties()) columnas.add(propiedad.getKey());
        assertThat(columnas).containsExactlyInAnyOrder("empleadoId", "nombreCompleto", "cedula", "cargoId", "cargo",
                "area", "diasConMarcacion", "diasCubiertosPorNovedades", "diasPorTipo");

        // FA-01 · totales por cargo: el administrador, A y B.
        JsonNode cargo = r.get("totalesPorCargo").get(0);
        assertThat(r.get("totalesPorCargo")).hasSize(1);
        assertThat(cargo.get("empleados").asLong()).isEqualTo(3);
        assertThat(cargo.get("diasCubiertosPorNovedades").asLong()).isEqualTo(10);
        assertThat(cargo.get("diasConMarcacion").asLong()).isEqualTo(1);
    }

    @Test
    @DisplayName("CU-116 FE-01 · periodo sin información: las mismas filas, en cero")
    void asistenciaSinInformacion() throws Exception {
        JsonNode r = getJson("/api/reportes/asistencia?desde=2025-01-01&hasta=2025-01-31&cargoId=" + cargoId);
        assertThat(r.get("filas")).hasSize(3);
        for (JsonNode f : r.get("filas")) {
            assertThat(f.get("diasConMarcacion").asLong()).isZero();
            assertThat(f.get("diasCubiertosPorNovedades").asLong()).isZero();
        }
    }

    @Test
    @DisplayName("RN-09 · el empleado no accede a ningún reporte ni al soporte: 403")
    void elEmpleadoNoAccede() {
        assertThat(get("/api/reportes/asistencia?" + MARZO, tokenB).estado).isEqualTo(403);
        assertThat(get("/api/reportes/ausentismos?" + MARZO, tokenB).estado).isEqualTo(403);
        assertThat(get("/api/reportes/ausentismos/" + incapacidadId, tokenB).estado).isEqualTo(403);
        assertThat(get("/api/ausentismo/empleados/novedades/" + incapacidadId + "/soporte/descargar", tokenB).estado)
                .isEqualTo(403);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private static JsonNode filaDe(JsonNode reporte, long empleadoId) {
        for (JsonNode f : reporte.get("filas")) {
            if (f.get("empleadoId").asLong() == empleadoId) return f;
        }
        throw new AssertionError("El empleado " + empleadoId + " no está en el reporte");
    }

    private JsonNode getJson(String ruta) throws Exception {
        Respuesta r = get(ruta, tokenAdmin);
        assertThat(r.estado).as(r.cuerpo).isEqualTo(200);
        return JSON.readTree(r.cuerpo);
    }

    private static long idDe(Respuesta r) throws Exception {
        assertThat(r.estado).as(r.cuerpo).isEqualTo(201);
        return JSON.readTree(r.cuerpo).get("id").asLong();
    }

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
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

    private DatosDeLaFicha ficha(String correo, String nombres) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Reportes", LocalDate.of(1990, 5, 10), correo, "3005550005"),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.O_POSITIVO, "Contacto Prueba", "3004449999", "Madre"),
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

    private Respuesta get(String ruta, String token) {
        return cliente().get().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta post(String ruta, String cuerpoJson, String token) {
        return cliente().post().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpoJson)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta subirSoporte(long novedadId) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("formato", "PDF");
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(SOPORTE) {
            @Override
            public String getFilename() { return "incapacidad.pdf"; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabeceras));
        return cliente().post().uri("/api/ausentismo/empleados/novedades/{id}/soporte", novedadId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static String codigo(Respuesta r) {
        try {
            return JSON.readTree(r.cuerpo).get("codigo").asString();
        } catch (Exception e) {
            throw new RuntimeException(r.estado + " " + r.cuerpo, e);
        }
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
