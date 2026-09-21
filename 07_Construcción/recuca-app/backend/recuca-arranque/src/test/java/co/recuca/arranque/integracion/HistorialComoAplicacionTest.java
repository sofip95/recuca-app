package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.ActualizarDatosPropios;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.EditarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.GenerarSolicitudDeActualizacion;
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
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-015 por HTTP y conectado como {@code recuca_app} (DEC-133, DEC-140).
 *
 * <p><b>Por qué hace falta aunque el historial sea «de lectura».</b> Cada
 * consulta del historial <i>escribe</i>: deja un asiento
 * {@code BITACORA_CONSULTADA} (DEC-068). Esa inserción corre con los
 * privilegios reales de {@code recuca_app}, y hasta esta clase ninguna prueba
 * la ejercitaba por la ruta HTTP: {@code HistorialYPerfilDeM02Test} invoca el
 * caso de uso directamente y como {@code recuca_migracion}. Tampoco había
 * ninguna prueba del contrato JSON que la pantalla de CU-015 consume —la
 * forma de {@code Pagina} y de cada asiento—, que es justo lo que la lección de
 * DEC-065 obliga a leer antes de escribir la pantalla.</p>
 *
 * <p>El escenario recorre el ciclo que el historial tiene que poder contar:
 * alta, edición del administrador, solicitud del administrador atendida por el
 * empleado (CU-011 → CU-014), retiro y reingreso. Con él se comprueban además
 * las dos reglas nuevas de DEC-136 sobre el rango de fechas.</p>
 */
@DisplayName("CU-015 · historial por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HistorialComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private EditarEmpleado editar;
    @Autowired private GenerarSolicitudDeActualizacion generar;
    @Autowired private ActualizarDatosPropios actualizar;
    @Autowired private RegistrarRetiro retirar;
    @Autowired private RegistrarReingreso reingresar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Historial-2026*";

    private long cargoId;
    private long turnoId;
    private String tokenAdmin;
    private String tokenEmpleado;
    private EmpleadoId conHistoria;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de historial', 'Administración', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de historial', 1, false
                  FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de historial'::citext", Long.class);
        turnoId = elementoDe("TURNO");

        // Un administrador con sesión plena, por el camino real (RN-20).
        EmpleadoId admin = alta("8811220001", "admin.historial@recuca.com", "Admin", ActorDeLaOperacion.SISTEMA);
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.historial@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8811220001"),
                "respaldo.historial@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-historial")));
        tokenAdmin = sesionPlena("admin.historial@recuca.com", "8811220001");
        ActorDeLaOperacion comoAdmin = ActorDeLaOperacion.de(cuentaDe("admin.historial@recuca.com"),
                "ADMINISTRADOR", false);

        // Un empleado cualquiera con sesión, solo para comprobar el 403.
        EmpleadoId otro = alta("8811220003", "otro.historial@recuca.com", "Otro", comoAdmin);
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(otro, null));
        tokenEmpleado = sesionPlena("otro.historial@recuca.com", "8811220003");

        // La persona cuya historia se consulta: alta → edición → CU-011/CU-014 →
        // retiro → reingreso. Dos vínculos, dos orígenes de edición.
        conHistoria = alta("8811220002", "hilda.historial@recuca.com", "Hilda", comoAdmin);
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(conHistoria, null));
        ActorDeLaOperacion comoEmpleada = ActorDeLaOperacion.de(
                cuentaDe("hilda.historial@recuca.com"), "EMPLEADO", false);

        editar.ejecutar(conHistoria, ficha("hilda.historial@recuca.com", "Hilda", "3009998888"), comoAdmin);
        SolicitudDeActualizacion vigente = generar.ejecutar(conHistoria, List.of("celular"),
                "Actualice su celular", comoAdmin);
        actualizar.ejecutar(conHistoria, vigente.id().orElseThrow(),
                ficha("hilda.historial@recuca.com", "Hilda", "3117776666"), comoEmpleada);
        retirar.ejecutar(conHistoria, LocalDate.of(2026, 5, 31), MotivoDeRetiro.RENUNCIA,
                "Renuncia voluntaria", comoAdmin);
        reingresar.ejecutar(conHistoria, ficha("hilda.historial@recuca.com", "Hilda", "3117776666"),
                LocalDate.of(2026, 7, 1), comoAdmin);
    }

    // ------------------------------------------------------------------
    // El contrato que consume la pantalla
    // ------------------------------------------------------------------

    @Test
    @DisplayName("200 con la forma de Pagina y de cada asiento, como recuca_app")
    void devuelveLaFormaQueLaPantallaConsume() throws Exception {
        Respuesta r = get("/api/empleados/" + conHistoria.valor() + "/historial?tamanoPagina=100", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);

        JsonNode pagina = JSON.readTree(r.cuerpo);
        // Se imprime a propósito: es la evidencia del contrato real que la
        // pantalla consume, y queda en el informe de la prueba.
        System.out.println("CU-015 · respuesta real de /historial:\n" + pagina.toPrettyString());

        assertThat(fieldNames(pagina)).containsExactlyInAnyOrder("asientos", "total", "pagina", "tamanoPagina");
        assertThat(pagina.get("tamanoPagina").asInt()).isEqualTo(100);
        assertThat(pagina.get("total").asLong()).isEqualTo(pagina.get("asientos").size());

        JsonNode primero = pagina.get("asientos").get(0);
        assertThat(fieldNames(primero)).containsExactlyInAnyOrder(
                "id", "ocurridoEn", "cuentaAccesoId", "rolActor", "conCuentaRespaldo", "accion",
                "entidadTipo", "entidadId", "empleadoId", "resultado", "motivo", "origenCambio",
                "direccionOrigen", "valorAnterior", "valorNuevo", "periodoLaboralId");
        // Instant → texto ISO-8601 (no un número): la pantalla lo pasa a DatePipe.
        assertThat(primero.get("ocurridoEn").isString()).isTrue();

        // valorAnterior / valorNuevo viajan como TEXTO que contiene JSON, no como objeto.
        JsonNode edicion = primeroCon(pagina, "EMPLEADO_MODIFICADO", "ADMINISTRADOR");
        assertThat(edicion.get("valorAnterior").isString()).isTrue();
        assertThat(JSON.readTree(edicion.get("valorAnterior").asString()).get("celular").asString())
                .isEqualTo("3005550000");
        assertThat(JSON.readTree(edicion.get("valorNuevo").asString()).get("celular").asString())
                .isEqualTo("3009998888");
    }

    @Test
    @DisplayName("Orden descendente, dos vínculos y los dos orígenes de edición (FA-01, CU-014 criterio 3)")
    void cuentaLaHistoriaCompleta() throws Exception {
        JsonNode asientos = JSON.readTree(
                get("/api/empleados/" + conHistoria.valor() + "/historial?tamanoPagina=100", tokenAdmin).cuerpo)
                .get("asientos");

        List<String> instantes = new ArrayList<>();
        Set<Long> periodos = new HashSet<>();
        Set<String> origenesDeEdicion = new HashSet<>();
        for (JsonNode a : asientos) {
            instantes.add(a.get("ocurridoEn").asString());
            if (!a.get("periodoLaboralId").isNull()) periodos.add(a.get("periodoLaboralId").asLong());
            if (a.get("accion").asString().equals("EMPLEADO_MODIFICADO")) {
                origenesDeEdicion.add(a.get("origenCambio").asString());
            }
            // Ningún asiento del historial de una persona es de otra.
            assertThat(a.get("empleadoId").asLong()).isEqualTo(conHistoria.valor());
        }
        assertThat(instantes).isSortedAccordingTo((x, y) ->
                java.time.Instant.parse(y).compareTo(java.time.Instant.parse(x)));
        assertThat(periodos).hasSize(2);
        assertThat(origenesDeEdicion).contains("ADMINISTRADOR", "EMPLEADO_BAJO_SOLICITUD");
    }

    @Test
    @DisplayName("DEC-068 · la consulta deja su asiento, insertado como recuca_app")
    void laConsultaSeAuditaComoAplicacion() {
        Integer antes = contarConsultas();
        assertThat(get("/api/empleados/" + conHistoria.valor() + "/historial", tokenAdmin).estado).isEqualTo(200);
        assertThat(contarConsultas()).isEqualTo(antes + 1);
    }

    // ------------------------------------------------------------------
    // DEC-136 · el rango con filtro por empleado
    // ------------------------------------------------------------------

    @Test
    @DisplayName("DEC-136 · con empleado basta una de las dos fechas")
    void unaSolaFechaBasta() {
        assertThat(get(historial("?desde=2026-01-01T05:00:00Z"), tokenAdmin).estado).isEqualTo(200);
        assertThat(get(historial("?hasta=2030-01-01T05:00:00Z"), tokenAdmin).estado).isEqualTo(200);
    }

    @Test
    @DisplayName("DEC-136 · con empleado el tramo puede superar el año")
    void elTramoPuedeSuperarElAno() {
        assertThat(get(historial("?desde=2020-01-01T05:00:00Z&hasta=2030-01-01T05:00:00Z"), tokenAdmin).estado)
                .isEqualTo(200);
    }

    @Test
    @DisplayName("DEC-136 · un rango invertido sigue siendo un error (409 RANGO_DE_FECHAS_INVALIDO)")
    void elRangoInvertidoSigueSiendoError() {
        Respuesta r = get(historial("?desde=2027-01-01T05:00:00Z&hasta=2026-01-01T05:00:00Z"), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(r.cuerpo).contains("RANGO_DE_FECHAS_INVALIDO");
    }

    // ------------------------------------------------------------------
    // Excepciones y autorización
    // ------------------------------------------------------------------

    @Test
    @DisplayName("404 para un empleado inexistente, no un historial vacío")
    void empleadoInexistente() {
        assertThat(get("/api/empleados/999999999/historial", tokenAdmin).estado).isEqualTo(404);
    }

    @Test
    @DisplayName("403 para un empleado: el historial es solo de administrador")
    void soloAdministrador() {
        assertThat(get(historial(""), tokenEmpleado).estado).isEqualTo(403);
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    private String historial(String consulta) {
        return "/api/empleados/" + conHistoria.valor() + "/historial" + consulta;
    }

    private Integer contarConsultas() {
        return jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'BITACORA_CONSULTADA'",
                Integer.class);
    }

    private static JsonNode primeroCon(JsonNode pagina, String accion, String origen) {
        for (JsonNode a : pagina.get("asientos")) {
            if (a.get("accion").asString().equals(accion) && a.get("origenCambio").asString().equals(origen)) {
                return a;
            }
        }
        throw new AssertionError("No hay asiento " + accion + " con origen " + origen);
    }

    private static List<String> fieldNames(JsonNode nodo) {
        return new ArrayList<>(nodo.propertyNames());
    }

    private EmpleadoId alta(String cedula, String correo, String nombres, ActorDeLaOperacion actor) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, "3005550000"), LocalDate.of(2026, 1, 15), actor)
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
                new Identidad(nombres, "Historial", LocalDate.of(1991, 3, 20), correo, celular),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Rosa Historial",
                        "3004449999", "Madre"),
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoId),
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

    /** HTTP real; los 4xx no son fallos aquí sino lo que se comprueba. */
    private Respuesta get(String ruta, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> new Respuesta(res.getStatusCode().value(),
                        new String(res.getBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)));
    }
}
