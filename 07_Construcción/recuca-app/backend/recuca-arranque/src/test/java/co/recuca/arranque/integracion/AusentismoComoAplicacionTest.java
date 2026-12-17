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
 * M05 (CU-039 a CU-045, CU-047 a CU-049, CU-051, CU-053, CU-054) por HTTP y
 * conectado como {@code recuca_app} (DEC-133).
 *
 * <p>No prueba CU-042 y CU-050 más allá de lo indirecto: el primero es una
 * consulta trivial ya cubierta por {@code PanelDeAusentismoControlador}, el
 * segundo no tiene código propio (ver la clase del módulo).</p>
 */
@DisplayName("M05 · novedades de ausentismo por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AusentismoComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro registrarRetiro;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Ausentismo-2026*";
    private static final ActorDeLaOperacion SISTEMA = ActorDeLaOperacion.SISTEMA;

    private String tokenAdmin;
    private String tokenA;
    private String tokenB;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;

    private long empleadoAId;
    private long empleadoBId;
    private long empleadoRetiradoId;
    private long cuentaAdminId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de ausentismo', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de ausentismo'::citext", Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de ausentismo', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8855770001", "admin.ausentismo@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.ausentismo@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8855770001"),
                "respaldo.ausentismo@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-ausentismo")));
        tokenAdmin = sesionPlena("admin.ausentismo@recuca.com", "8855770001");
        cuentaAdminId = cuentaDe("admin.ausentismo@recuca.com").valor();

        EmpleadoId a = alta("8855770002", "a.ausentismo@recuca.com", "EmpleadoA");
        empleadoAId = a.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(a, null));
        tokenA = sesionPlena("a.ausentismo@recuca.com", "8855770002");

        EmpleadoId b = alta("8855770003", "b.ausentismo@recuca.com", "EmpleadoB");
        empleadoBId = b.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(b, null));
        tokenB = sesionPlena("b.ausentismo@recuca.com", "8855770003");

        EmpleadoId retirado = alta("8855770004", "retirado.ausentismo@recuca.com", "Retirado");
        empleadoRetiradoId = retirado.valor();
        registrarRetiro.ejecutar(retirado, LocalDate.now(), MotivoDeRetiro.RENUNCIA, null, SISTEMA);
    }

    // ------------------------------------------------------------------
    // CU-040 · registrar novedad directamente
    // ------------------------------------------------------------------

    private long novedadAId;

    @Test @Order(1)
    @DisplayName("CU-040 · el administrador registra vacaciones para el empleado A: 201, APROBADA")
    void registrarNovedad() throws Exception {
        Respuesta r = post("/api/ausentismo/empleados/" + empleadoAId + "/novedades", """
                {"tipo":"VACACIONES","fechaInicio":"%s","fechaFin":"%s","diasHabiles":5,"diasTotales":7,
                 "motivo":"Vacaciones anuales","remunerada":true,"confirmarTraslape":false}"""
                .formatted(LocalDate.now().plusDays(10), LocalDate.now().plusDays(16)), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("APROBADA");
        assertThat(n.get("diasHabiles").asDouble()).isEqualTo(5.0);
        novedadAId = n.get("id").asLong();
    }

    @Test @Order(2)
    @DisplayName("CU-040 FE-02 · fechas incoherentes: 409")
    void fechasIncoherentes() {
        Respuesta r = post("/api/ausentismo/empleados/" + empleadoAId + "/novedades", """
                {"tipo":"PERMISO","fechaInicio":"2026-06-10","fechaFin":"2026-06-01","diasHabiles":1,
                 "diasTotales":1,"remunerada":true,"confirmarTraslape":false}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("FECHAS_INCOHERENTES");
    }

    @Test @Order(2)
    @DisplayName("DEC-208 · más días totales que los del rango, o más hábiles que totales: 409")
    void diasFueraDelRango() {
        Respuesta totales = post("/api/ausentismo/empleados/" + empleadoAId + "/novedades", """
                {"tipo":"PERMISO","fechaInicio":"2026-06-01","fechaFin":"2026-06-03","diasHabiles":3,
                 "diasTotales":4,"remunerada":true,"confirmarTraslape":false}""", tokenAdmin);
        assertThat(totales.estado).isEqualTo(409);
        assertThat(codigo(totales)).isEqualTo("DIAS_FUERA_DEL_RANGO");

        Respuesta habiles = post("/api/ausentismo/empleados/" + empleadoAId + "/novedades", """
                {"tipo":"PERMISO","fechaInicio":"2026-06-01","fechaFin":"2026-06-03","diasHabiles":3,
                 "diasTotales":2,"remunerada":true,"confirmarTraslape":false}""", tokenAdmin);
        assertThat(habiles.estado).isEqualTo(409);
        assertThat(codigo(habiles)).isEqualTo("DIAS_FUERA_DEL_RANGO");
    }

    @Test @Order(3)
    @DisplayName("CU-040 FE-04 · empleado retirado: 409")
    void empleadoRetiradoNoAdmiteNovedad() {
        Respuesta r = post("/api/ausentismo/empleados/" + empleadoRetiradoId + "/novedades", """
                {"tipo":"PERMISO","fechaInicio":"2026-06-01","fechaFin":"2026-06-02","diasHabiles":1,
                 "diasTotales":1,"remunerada":true,"confirmarTraslape":false}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("EMPLEADO_NO_ACTIVO");
    }

    @Test @Order(4)
    @DisplayName("CU-040 FE-03 · traslape: advierte (409) sin confirmar, se registra al confirmar")
    void traslapeAdvierteYConfirma() throws Exception {
        String cuerpo = """
                {"tipo":"PERMISO","fechaInicio":"%s","fechaFin":"%s","diasHabiles":1,"diasTotales":1,
                 "remunerada":false,"confirmarTraslape":%s}""";
        LocalDate dentro = LocalDate.now().plusDays(12);

        Respuesta sinConfirmar = post("/api/ausentismo/empleados/" + empleadoAId + "/novedades",
                cuerpo.formatted(dentro, dentro, false), tokenAdmin);
        assertThat(sinConfirmar.estado).isEqualTo(409);
        assertThat(codigo(sinConfirmar)).isEqualTo("NOVEDAD_TRASLAPADA");

        Respuesta confirmando = post("/api/ausentismo/empleados/" + empleadoAId + "/novedades",
                cuerpo.formatted(dentro, dentro, true), tokenAdmin);
        assertThat(confirmando.estado).isEqualTo(201);
    }

    // ------------------------------------------------------------------
    // CU-039, CU-041 · ciclo de solicitud
    // ------------------------------------------------------------------

    private long solicitudBId;

    @Test @Order(5)
    @DisplayName("CU-039 · el empleado B radica un permiso: 201, PENDIENTE, y notifica al administrador")
    void radicarSolicitud() throws Exception {
        Respuesta r = post("/api/ausentismo/mi-ausentismo/solicitudes", """
                {"tipo":"PERMISO","fechaInicio":"%s","fechaFin":"%s","motivo":"Cita médica"}"""
                .formatted(LocalDate.now().plusDays(20), LocalDate.now().plusDays(20)), tokenB);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("PENDIENTE");
        assertThat(n.get("diasHabiles").isNull()).isTrue();
        solicitudBId = n.get("id").asLong();

        Integer paraElAdmin = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion
                 WHERE destinatario_cuenta_id = ? AND tipo = 'SOLICITUD_AUSENTISMO_PENDIENTE'
                """, Integer.class, cuentaAdminId);
        assertThat(paraElAdmin).as("CU-039 notifica al administrador").isEqualTo(1);
    }

    @Test @Order(6)
    @DisplayName("CU-039 · solo vacaciones o permiso: 409 para otros tipos")
    void tipoNoRadicable() {
        Respuesta r = post("/api/ausentismo/mi-ausentismo/solicitudes", """
                {"tipo":"LICENCIA_DE_LUTO","fechaInicio":"2026-07-01","fechaFin":"2026-07-03"}""", tokenB);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("TIPO_NO_RADICABLE");
    }

    @Test @Order(7)
    @DisplayName("CU-041 paso 1 · la bandeja del administrador contiene la del empleado B")
    void bandejaDePendientes() throws Exception {
        JsonNode lista = JSON.readTree(get("/api/ausentismo/solicitudes/pendientes", tokenAdmin).cuerpo);
        boolean presente = false;
        for (JsonNode fila : lista) {
            if (fila.get("id").asLong() == solicitudBId) presente = true;
        }
        assertThat(presente).isTrue();
    }

    @Test @Order(8)
    @DisplayName("CU-041 · el administrador aprueba con días: 200, APROBADA, notifica al empleado")
    void aprobarSolicitud() throws Exception {
        Respuesta r = post("/api/ausentismo/solicitudes/" + solicitudBId + "/aprobacion",
                """
                {"diasHabiles":1,"diasTotales":1}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("APROBADA");
        assertThat(n.get("diasHabiles").asDouble()).isEqualTo(1.0);

        CuentaAccesoId cuentaDeB = cuentaDe("b.ausentismo@recuca.com");
        Integer paraB = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion
                 WHERE destinatario_cuenta_id = ? AND tipo = 'SOLICITUD_AUSENTISMO_RESUELTA'
                """, Integer.class, cuentaDeB.valor());
        assertThat(paraB).as("CU-041 notifica al empleado el desenlace").isEqualTo(1);
    }

    @Test @Order(9)
    @DisplayName("CU-041 FE-02 · resolver una solicitud ya resuelta: 409")
    void noSePuedeResolverDosVeces() {
        Respuesta r = post("/api/ausentismo/solicitudes/" + solicitudBId + "/aprobacion",
                """
                {"diasHabiles":1,"diasTotales":1}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("SOLICITUD_NO_PENDIENTE");
    }

    @Test @Order(9)
    @DisplayName("DEC-214 · pedir o aprobar una ausencia sobre otra advierte, y se admite al confirmar")
    void solicitudRepetida() throws Exception {
        String cuerpo = """
                {"tipo":"PERMISO","fechaInicio":"%1$s","fechaFin":"%1$s","motivo":"Cita médica","confirmarTraslape":%2$s}""";
        LocalDate dia = LocalDate.now().plusDays(20);
        Respuesta repetida = post("/api/ausentismo/mi-ausentismo/solicitudes", cuerpo.formatted(dia, false), tokenB);
        assertThat(repetida.estado).isEqualTo(409);
        assertThat(codigo(repetida)).isEqualTo("NOVEDAD_TRASLAPADA");

        Respuesta confirmada = post("/api/ausentismo/mi-ausentismo/solicitudes", cuerpo.formatted(dia, true), tokenB);
        assertThat(confirmada.estado).isEqualTo(201);
        long id = JSON.readTree(confirmada.cuerpo).get("id").asLong();

        Respuesta aprobar = post("/api/ausentismo/solicitudes/" + id + "/aprobacion", """
                {"diasHabiles":1,"diasTotales":1}""", tokenAdmin);
        assertThat(aprobar.estado).isEqualTo(409);
        assertThat(codigo(aprobar)).isEqualTo("NOVEDAD_TRASLAPADA");
        assertThat(jdbc.queryForObject("SELECT estado FROM novedades.novedad_ausentismo WHERE id = ?",
                String.class, id)).isEqualTo("PENDIENTE");
        assertThat(post("/api/ausentismo/solicitudes/" + id + "/rechazo", """
                {"motivo":"Repetida"}""", tokenAdmin).estado).isEqualTo(200);
    }

    @Test @Order(9)
    @DisplayName("DEC-214 · un año mal escrito o más de un año se rechazan; antes del ingreso, se advierte")
    void fechasImprobables() {
        String cuerpo = """
                {"tipo":"VACACIONES","fechaInicio":"%s","fechaFin":"%s","motivo":"x","confirmarTraslape":%s}""";
        String ruta = "/api/ausentismo/mi-ausentismo/solicitudes";
        assertThat(codigo(post(ruta, cuerpo.formatted("0027-05-01", "0027-05-10", true), tokenB)))
                .isEqualTo("FECHA_IMPROBABLE");
        assertThat(codigo(post(ruta, cuerpo.formatted(LocalDate.now(), LocalDate.now().plusDays(400), true), tokenB)))
                .isEqualTo("RANGO_DEMASIADO_LARGO");
        assertThat(codigo(post(ruta, cuerpo.formatted("2001-05-01", "2001-05-10", false), tokenB)))
                .isEqualTo("NOVEDAD_ANTERIOR_AL_INGRESO");
    }

    private long solicitudParaRechazarId;

    @Test @Order(10)
    @DisplayName("CU-041 · el administrador rechaza, con motivo conservado")
    void rechazarSolicitud() throws Exception {
        Respuesta creada = post("/api/ausentismo/mi-ausentismo/solicitudes", """
                {"tipo":"VACACIONES","fechaInicio":"2026-09-01","fechaFin":"2026-09-05","motivo":"Viaje"}""",
                tokenB);
        solicitudParaRechazarId = JSON.readTree(creada.cuerpo).get("id").asLong();

        Respuesta r = post("/api/ausentismo/solicitudes/" + solicitudParaRechazarId + "/rechazo",
                """
                {"motivo":"No hay cobertura en esas fechas"}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("RECHAZADA");
        assertThat(n.get("motivoResolucion").asString()).isEqualTo("No hay cobertura en esas fechas");

        assertThat(jdbc.queryForObject("""
                SELECT descripcion FROM notificaciones.notificacion
                 WHERE tipo = 'SOLICITUD_AUSENTISMO_RESUELTA' AND origen_entidad_id = ?
                """, String.class, solicitudParaRechazarId))
                .as("DEC-213 · el empleado lee el motivo en el aviso")
                .endsWith("fue rechazada. Motivo: No hay cobertura en esas fechas");
    }

    // ------------------------------------------------------------------
    // CU-042 · buscar por cédula
    // ------------------------------------------------------------------

    @Test @Order(11)
    @DisplayName("CU-042 · activo encontrado, retirado distinguido, inexistente 404")
    void buscarPorCedula() throws Exception {
        Respuesta activo = get("/api/ausentismo/empleados?cedula=8855770002", tokenAdmin);
        assertThat(activo.estado).isEqualTo(200);
        JsonNode nActivo = JSON.readTree(activo.cuerpo);
        assertThat(nActivo.get("retirado").booleanValue()).isFalse();
        assertThat(nActivo.get("nombreCompleto").asString()).contains("EmpleadoA");

        Respuesta retirado = get("/api/ausentismo/empleados?cedula=8855770004", tokenAdmin);
        assertThat(retirado.estado).isEqualTo(200);
        assertThat(JSON.readTree(retirado.cuerpo).get("retirado").booleanValue()).isTrue();

        Respuesta inexistente = get("/api/ausentismo/empleados?cedula=0000000000", tokenAdmin);
        assertThat(inexistente.estado).isEqualTo(404);
    }

    // ------------------------------------------------------------------
    // CU-043 · soporte documental
    // ------------------------------------------------------------------

    @Test @Order(12)
    @DisplayName("CU-043 · adjuntar soporte PDF: 201; formato no admitido: 409")
    void adjuntarSoporte() {
        Respuesta pdf = subirSoporte(novedadAId, "PDF", pdf(), tokenAdmin);
        assertThat(pdf.estado).isEqualTo(201);

        Respuesta invalido = subirSoporte(novedadAId, "DOCX", pdf(), tokenAdmin);
        assertThat(invalido.estado).isEqualTo(409);
        assertThat(codigo(invalido)).isEqualTo("FORMATO_NO_ADMITIDO");
    }

    // ------------------------------------------------------------------
    // CU-044 · incapacidad
    // ------------------------------------------------------------------

    @Test @Order(13)
    @DisplayName("CU-044 · registrar incapacidad: 201; sin entidad expedidora: 409; tipo no incapacidad: 409")
    void registrarIncapacidad() throws Exception {
        Respuesta r = post("/api/ausentismo/empleados/" + empleadoAId + "/incapacidades", """
                {"tipo":"INCAPACIDAD_DE_ORIGEN_COMUN","fechaInicio":"2026-08-01","fechaFin":"2026-08-03",
                 "entidadExpedidora":"EPS Sura","diasHabiles":3,"diasTotales":3,"remunerada":true,
                 "confirmarTraslape":true}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        assertThat(JSON.readTree(r.cuerpo).get("entidadExpedidora").asString()).isEqualTo("EPS Sura");

        Respuesta sinEntidad = post("/api/ausentismo/empleados/" + empleadoAId + "/incapacidades", """
                {"tipo":"INCAPACIDAD_DE_ORIGEN_COMUN","fechaInicio":"2026-08-10","fechaFin":"2026-08-11",
                 "diasHabiles":2,"diasTotales":2,"remunerada":true,"confirmarTraslape":true}""", tokenAdmin);
        assertThat(sinEntidad.estado).isEqualTo(409);
        assertThat(codigo(sinEntidad)).isEqualTo("ENTIDAD_EXPEDIDORA_OBLIGATORIA");

        Respuesta tipoIncorrecto = post("/api/ausentismo/empleados/" + empleadoAId + "/incapacidades", """
                {"tipo":"VACACIONES","fechaInicio":"2026-08-10","fechaFin":"2026-08-11",
                 "entidadExpedidora":"EPS Sura","diasHabiles":2,"diasTotales":2,"remunerada":true,
                 "confirmarTraslape":true}""", tokenAdmin);
        assertThat(tipoIncorrecto.estado).isEqualTo(409);
        assertThat(codigo(tipoIncorrecto)).isEqualTo("TIPO_NO_ES_INCAPACIDAD");
    }

    // ------------------------------------------------------------------
    // CU-045 · saldo de vacaciones
    // ------------------------------------------------------------------

    @Test @Order(14)
    @DisplayName("CU-045 · saldo en cero al inicio, se ajusta, y un valor negativo se rechaza")
    void saldoDeVacaciones() throws Exception {
        Respuesta inicial = get("/api/ausentismo/empleados/" + empleadoAId + "/saldo-vacaciones", tokenAdmin);
        assertThat(inicial.estado).isEqualTo(200);
        assertThat(JSON.readTree(inicial.cuerpo).get("diasDisponibles").asDouble()).isEqualTo(0.0);

        Respuesta ajustado = put("/api/ausentismo/empleados/" + empleadoAId + "/saldo-vacaciones",
                """
                {"diasDisponibles":15,"observacion":"Causación anual"}""", tokenAdmin);
        assertThat(ajustado.estado).isEqualTo(200);
        assertThat(JSON.readTree(ajustado.cuerpo).get("diasDisponibles").asDouble()).isEqualTo(15.0);

        Respuesta negativo = put("/api/ausentismo/empleados/" + empleadoAId + "/saldo-vacaciones",
                """
                {"diasDisponibles":-1}""", tokenAdmin);
        assertThat(negativo.estado).isEqualTo(409);
        assertThat(codigo(negativo)).isEqualTo("SALDO_NEGATIVO");

        var auditado = jdbc.queryForMap("""
                SELECT valor_anterior, valor_nuevo FROM compartido.registro_auditoria
                 WHERE accion = 'SALDO_DE_VACACIONES_AJUSTADO' ORDER BY ocurrido_en DESC LIMIT 1
                """);
        assertThat(auditado.get("valor_anterior").toString()).contains("0");
        assertThat(auditado.get("valor_nuevo").toString()).contains("15");
    }

    @Test @Order(15)
    @DisplayName("RN-09 · el empleado no accede al saldo de vacaciones: 403")
    void empleadoNoAccedeAlSaldo() {
        assertThat(get("/api/ausentismo/empleados/" + empleadoAId + "/saldo-vacaciones", tokenA).estado)
                .isEqualTo(403);
    }

    // ------------------------------------------------------------------
    // CU-047, CU-048, CU-049 · consultas agregadas
    // ------------------------------------------------------------------

    @Test @Order(16)
    @DisplayName("CU-047 · el panel de indicadores refleja los días registrados")
    void panelDeIndicadores() throws Exception {
        Respuesta r = get("/api/ausentismo/panel-de-indicadores?desde=2026-01-01&hasta=2026-12-31", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("diasPerdidos").asDouble()).isGreaterThan(0);
        assertThat(n.get("causas").isArray() && !n.get("causas").isEmpty()).isTrue();
    }

    @Test @Order(17)
    @DisplayName("CU-048 · el empleado A aparece ausente en un día cubierto por su vacación aprobada")
    void ausentesDelDia() throws Exception {
        Respuesta r = get("/api/ausentismo/ausentes-del-dia?fecha=" + LocalDate.now().plusDays(12), tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode lista = JSON.readTree(r.cuerpo);
        boolean presente = false;
        for (JsonNode fila : lista) {
            if (fila.get("empleadoId").asLong() == empleadoAId) presente = true;
        }
        assertThat(presente).isTrue();
    }

    @Test @Order(18)
    @DisplayName("CU-049 · el historial del empleado A incluye todas sus novedades")
    void historialDeAusentismos() throws Exception {
        JsonNode lista = JSON.readTree(get("/api/ausentismo/empleados/" + empleadoAId + "/historial", tokenAdmin)
                .cuerpo);
        assertThat(lista.size()).isGreaterThanOrEqualTo(3); // vacaciones + traslape confirmado + incapacidad
    }

    // ------------------------------------------------------------------
    // CU-051, CU-053, CU-054 · calendario, consolidado y marcación manual
    // ------------------------------------------------------------------

    @Test @Order(19)
    @DisplayName("CU-051 · el calendario del mes de las vacaciones de A las incluye")
    void calendarioMensual() throws Exception {
        String mes = LocalDate.now().plusDays(12).toString().substring(0, 7);
        Respuesta r = get("/api/ausentismo/empleados/" + empleadoAId + "/calendario?mes=" + mes, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("novedades").size()).isGreaterThan(0);
        assertThat(n.get("marcaciones").isArray()).isTrue(); // vacío, M07 no existe todavía
    }

    @Test @Order(20)
    @DisplayName("CU-054 · marcación manual: 201; corrige el día; fecha futura: 409; empleado retirado: 409")
    void marcacionManual() throws Exception {
        LocalDate ayer = LocalDate.now().minusDays(1);
        Respuesta r = post("/api/ausentismo/empleados/" + empleadoBId + "/marcaciones-manuales", """
                {"fecha":"%s","horaEntrada":"08:00:00","horaSalida":"17:00:00","confirmarSincronizada":false}"""
                .formatted(ayer), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);

        // FA-01: corregir, mismo día, nuevas horas — no falla ni duplica.
        Respuesta correccion = post("/api/ausentismo/empleados/" + empleadoBId + "/marcaciones-manuales", """
                {"fecha":"%s","horaEntrada":"08:15:00","horaSalida":"17:30:00","confirmarSincronizada":false}"""
                .formatted(ayer), tokenAdmin);
        assertThat(correccion.estado).isEqualTo(201);

        Integer filas = jdbc.queryForObject(
                "SELECT count(*) FROM asistencia.marcacion WHERE empleado_id = ? AND fecha_local = ?",
                Integer.class, empleadoBId, ayer);
        assertThat(filas).as("la corrección reemplaza, no acumula").isEqualTo(2);

        Respuesta futura = post("/api/ausentismo/empleados/" + empleadoBId + "/marcaciones-manuales", """
                {"fecha":"%s","horaEntrada":"08:00:00","horaSalida":"17:00:00","confirmarSincronizada":false}"""
                .formatted(LocalDate.now().plusDays(1)), tokenAdmin);
        assertThat(futura.estado).isEqualTo(409);
        assertThat(codigo(futura)).isEqualTo("FECHA_FUTURA");

        Respuesta retirado = post("/api/ausentismo/empleados/" + empleadoRetiradoId + "/marcaciones-manuales", """
                {"fecha":"%s","horaEntrada":"08:00:00","horaSalida":"17:00:00","confirmarSincronizada":false}"""
                .formatted(ayer), tokenAdmin);
        assertThat(retirado.estado).isEqualTo(409);
        assertThat(codigo(retirado)).isEqualTo("EMPLEADO_NO_ACTIVO");
    }

    @Test @Order(21)
    @DisplayName("CU-053 · el consolidado general incluye al empleado B con marcación y días cubiertos")
    void consolidadoGeneral() throws Exception {
        String mesDeAyer = LocalDate.now().minusDays(1).toString().substring(0, 7);
        JsonNode lista = JSON.readTree(
                get("/api/ausentismo/consolidado-general?mes=" + mesDeAyer, tokenAdmin).cuerpo);
        boolean presente = false;
        for (JsonNode fila : lista) {
            if (fila.get("empleadoId").asLong() == empleadoBId) {
                presente = true;
                assertThat(fila.get("diasConMarcacion").asLong()).isEqualTo(1);
            }
        }
        assertThat(presente).isTrue();
    }

    // ------------------------------------------------------------------
    // RN-14 · cancelación por retiro
    // ------------------------------------------------------------------

    @Test @Order(22)
    @DisplayName("RN-14 · retirar a un empleado con una solicitud pendiente la cancela (DEC-166)")
    void rn14CancelaPendientesAlRetirar() throws Exception {
        Respuesta creada = post("/api/ausentismo/mi-ausentismo/solicitudes", """
                {"tipo":"PERMISO","fechaInicio":"2026-10-01","fechaFin":"2026-10-01","motivo":"Trámite"}""",
                tokenB);
        long solicitudId = JSON.readTree(creada.cuerpo).get("id").asLong();

        registrarRetiro.ejecutar(EmpleadoId.de(empleadoBId), LocalDate.now(), MotivoDeRetiro.RENUNCIA, null,
                SISTEMA);

        String estado = jdbc.queryForObject(
                "SELECT estado FROM novedades.novedad_ausentismo WHERE id = ?", String.class, solicitudId);
        assertThat(estado).isEqualTo("CANCELADA_POR_RETIRO");

        Integer auditado = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria "
              + "WHERE accion = 'NOVEDAD_CANCELADA_POR_RETIRO' AND entidad_id = ?", Integer.class, solicitudId);
        assertThat(auditado).isEqualTo(1);
    }

    // ------------------------------------------------------------------
    // Calendario general (DEC-167)
    // ------------------------------------------------------------------

    @Test @Order(23)
    @DisplayName("Calendario general (DEC-167) · el mes de las vacaciones de A las incluye, con su nombre")
    void calendarioGeneral() throws Exception {
        String mes = LocalDate.now().plusDays(12).toString().substring(0, 7);
        JsonNode lista = JSON.readTree(get("/api/ausentismo/calendario-general?mes=" + mes, tokenAdmin).cuerpo);
        boolean presente = false;
        for (JsonNode n : lista) {
            if (n.get("empleadoId").asLong() == empleadoAId && n.get("tipo").asText().equals("VACACIONES")) {
                presente = true;
                assertThat(n.get("nombreEmpleado").asText()).isNotBlank();
                assertThat(n.get("estado").asText()).isEqualTo("APROBADA");
            }
        }
        assertThat(presente).isTrue();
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
                ficha(correo, nombres, "3005550004"), LocalDate.of(2026, 1, 15),
                co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion.SISTEMA)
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

    private Respuesta put(String ruta, String cuerpoJson, String token) {
        return cliente().put().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpoJson)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta subirSoporte(long novedadId, String formato, byte[] contenido, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("formato", formato);
        HttpHeaders cabecerasArchivo = new HttpHeaders();
        cabecerasArchivo.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(contenido) {
            @Override
            public String getFilename() { return "soporte.pdf"; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabecerasArchivo));

        return cliente().post().uri("/api/ausentismo/empleados/novedades/{id}/soporte", novedadId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static String codigo(Respuesta r) {
        try {
            return JSON.readTree(r.cuerpo).get("codigo").asString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
