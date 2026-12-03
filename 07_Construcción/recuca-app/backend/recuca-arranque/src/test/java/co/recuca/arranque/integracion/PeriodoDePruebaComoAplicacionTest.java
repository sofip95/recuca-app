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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ampliación de CU-031/CU-032/CU-037 por HTTP y conectados como
 * {@code recuca_app} (DEC-133): el periodo de prueba del contrato, a pedido
 * directo de Sofía.
 *
 * <p>El escenario central (orden 2) es literalmente el que ella describió:
 * un contrato que empezó hace 1 mes con un periodo de prueba de 2 meses debe
 * alertar de inmediato que queda 1 mes — «ventana perdida», mismo criterio
 * que ya cubre {@code VerificacionDeVencimientosComoAplicacionTest} para
 * documentos. {@code fecha_inicio} se fuerza por SQL directo (el endpoint de
 * registro no la acepta en el pasado como parámetro de negocio, pero nada lo
 * impide: es solo una fecha) para no depender de un reloj falso en este
 * escenario.</p>
 */
@DisplayName("Ampliación CU-031/CU-032/CU-037 · periodo de prueba por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PeriodoDePruebaComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-PeriodoPrueba-2026*";

    private String tokenAdmin;
    private String tokenTitular;
    private long cargoId;
    private long turnoIdParaLaFicha;
    private long empleadoAId;
    private long empleadoBId;

    private long contratoAId;
    private long contratoBId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de periodo de prueba', 'Administración', 'ACTIVO')");
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de periodo de prueba'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de periodo de prueba', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8811330001", "admin.periodoprueba@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.periodoprueba@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8811330001"),
                "respaldo.periodoprueba@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-pp")));
        tokenAdmin = sesionPlena("admin.periodoprueba@recuca.com", "8811330001");

        EmpleadoId a = alta("8811330002", "a.periodoprueba@recuca.com", "EmpleadoA");
        empleadoAId = a.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(a, null));
        tokenTitular = sesionPlena("a.periodoprueba@recuca.com", "8811330002");

        EmpleadoId b = alta("8811330003", "b.periodoprueba@recuca.com", "EmpleadoB");
        empleadoBId = b.valor();
    }

    @Test @Order(1)
    @DisplayName("CU-031 · registrar con periodo de prueba de 2 meses: 201, fecha de fin derivada")
    void registrarConPeriodoDePrueba() throws Exception {
        Respuesta r = registrarContrato(empleadoAId, "TERMINO_INDEFINIDO", LocalDate.now(), 2, "MESES");
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tienePeriodoDePrueba").asBoolean()).isTrue();
        assertThat(n.get("duracionPeriodoDePrueba").asInt()).isEqualTo(2);
        assertThat(n.get("unidadPeriodoDePrueba").asString()).isEqualTo("MESES");
        assertThat(n.get("fechaFinPeriodoDePrueba").asString()).isEqualTo(LocalDate.now().plusMonths(2).toString());
        contratoAId = n.get("id").asLong();
    }

    @Test @Order(2)
    @DisplayName("Escenario de Sofía: contrato de hace 1 mes con periodo de 2 meses alerta de inmediato que queda 1 mes")
    void ventanaPerdidaDelHitoDeUnMes() throws Exception {
        // «el contrato va desde hace 1 mes»: se fuerza por SQL, el endpoint
        // de registro no deja elegir una fecha de inicio pasada como regla de
        // negocio, pero el escenario necesita que ya haya transcurrido.
        jdbc.update("UPDATE contratos.contrato SET fecha_inicio = ? WHERE id = ?",
                LocalDate.now().minusMonths(1), contratoAId);

        Respuesta r = post("/api/contratos/verificaciones-de-periodo-de-prueba", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        // Un solo hito alcanzado: el de 1 mes. Los de 15 días, 8 días y el del
        // día exacto todavía no llegan (falta justo 1 mes para el fin).
        assertThat(n.get("alertasEmitidas").asInt()).isEqualTo(1);
        assertThat(n.get("contratosEvaluados").asInt()).isEqualTo(1);

        Integer avisos = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.aviso_vencimiento_emitido
                 WHERE entidad_tipo = 'PERIODO_DE_PRUEBA' AND entidad_id = ?
                """, Integer.class, contratoAId);
        assertThat(avisos).isEqualTo(1);

        Integer avisoDeUnMes = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.aviso_vencimiento_emitido
                 WHERE entidad_tipo = 'PERIODO_DE_PRUEBA' AND entidad_id = ?
                   AND hito_cantidad = 1 AND hito_unidad = 'MESES'
                """, Integer.class, contratoAId);
        assertThat(avisoDeUnMes).isEqualTo(1);

        Integer notificaciones = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion
                 WHERE tipo = 'PERIODO_DE_PRUEBA_POR_VENCER'
                """, Integer.class);
        assertThat(notificaciones).isEqualTo(1);
    }

    @Test @Order(3)
    @DisplayName("Segunda ejecución, mismo día: idempotente, cero alertas nuevas")
    void segundaEjecucionEsIdempotente() throws Exception {
        Respuesta r = post("/api/contratos/verificaciones-de-periodo-de-prueba", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("alertasEmitidas").asInt()).isEqualTo(0);

        Integer avisos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'PERIODO_DE_PRUEBA'",
                Integer.class);
        assertThat(avisos).as("ningún aviso se duplicó").isEqualTo(1);
    }

    @Test @Order(4)
    @DisplayName("Un empleado no dispara la verificación: 403")
    void empleadoNoDispara() {
        assertThat(post("/api/contratos/verificaciones-de-periodo-de-prueba", tokenTitular).estado)
                .isEqualTo(403);
    }

    @Test @Order(5)
    @DisplayName("Ampliación de CU-031/CU-032 · corregir la duración reinicia los avisos")
    void corregirPeriodoDePruebaReiniciaAvisos() throws Exception {
        Respuesta r = post("/api/contratos/" + contratoAId + "/periodo-de-prueba",
                "{\"duracionPeriodoDePrueba\":3,\"unidadPeriodoDePrueba\":\"MESES\"}", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("duracionPeriodoDePrueba").asInt()).isEqualTo(3);

        Integer avisos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo = 'PERIODO_DE_PRUEBA'",
                Integer.class);
        assertThat(avisos).as("la corrección reinició los avisos ya emitidos").isEqualTo(0);

        Integer auditado = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'PERIODO_DE_PRUEBA_CORREGIDO'",
                Integer.class);
        assertThat(auditado).isEqualTo(1);
    }

    @Test @Order(6)
    @DisplayName("Corregir retirando el periodo de prueba: queda sin uno")
    void retirarPeriodoDePrueba() throws Exception {
        Respuesta r = post("/api/contratos/" + contratoAId + "/periodo-de-prueba",
                "{\"duracionPeriodoDePrueba\":null,\"unidadPeriodoDePrueba\":null}", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tienePeriodoDePrueba").asBoolean()).isFalse();
        assertThat(n.get("duracionPeriodoDePrueba").isNull()).isTrue();
    }

    @Test @Order(7)
    @DisplayName("El periodo de prueba no puede durar más que el contrato mismo: 409")
    void periodoDePruebaMasLargoQueElContrato() throws Exception {
        Respuesta r = registrarContrato(empleadoBId, "TERMINO_FIJO_PRESENCIAL", LocalDate.now(), 6, "MESES",
                LocalDate.now().plusMonths(3));
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("PERIODO_DE_PRUEBA_MAS_LARGO_QUE_EL_CONTRATO");
    }

    @Test @Order(8)
    @DisplayName("Duración incoherente (cero): 409")
    void duracionCero() throws Exception {
        Respuesta r = registrarContrato(empleadoBId, "TERMINO_INDEFINIDO", LocalDate.now(), 0, "MESES");
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("PERIODO_DE_PRUEBA_INCOHERENTE");
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private Respuesta registrarContrato(long empleadoId, String tipo, LocalDate fechaInicio,
                                        int duracionPeriodoDePrueba, String unidadPeriodoDePrueba) {
        return registrarContrato(empleadoId, tipo, fechaInicio, duracionPeriodoDePrueba, unidadPeriodoDePrueba, null);
    }

    private Respuesta registrarContrato(long empleadoId, String tipo, LocalDate fechaInicio,
                                        int duracionPeriodoDePrueba, String unidadPeriodoDePrueba,
                                        LocalDate fechaTerminacion) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("tipo", tipo);
        partes.add("cargoId", cargoId);
        partes.add("fechaInicio", fechaInicio.toString());
        if (fechaTerminacion != null) partes.add("fechaTerminacion", fechaTerminacion.toString());
        partes.add("duracionPeriodoDePrueba", duracionPeriodoDePrueba);
        partes.add("unidadPeriodoDePrueba", unidadPeriodoDePrueba);
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri("/api/empleados/{empleadoId}/contratos", empleadoId)
                .header("Authorization", "Bearer " + tokenAdmin)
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

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, "3005550004"), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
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
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoIdParaLaFicha),
                        new BigDecimal("2100000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")), ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")), ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")), ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")), null, "Envigado", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private record Respuesta(int estado, String cuerpo) {}

    private Respuesta post(String ruta, String token) {
        return post(ruta, null, token);
    }

    private Respuesta post(String ruta, String cuerpoJson, String token) {
        var peticion = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri(ruta)
                .header("Authorization", "Bearer " + token);
        if (cuerpoJson != null) peticion = peticion.contentType(MediaType.APPLICATION_JSON).body(cuerpoJson);
        return peticion.exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
