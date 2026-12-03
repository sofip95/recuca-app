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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-005 por HTTP y conectado como {@code recuca_app}.
 *
 * <p><b>Por qué existe.</b> Hasta esta clase ninguna prueba llamaba a
 * {@code GET /api/seguridad/bitacora}: {@code CicloDeVidaDeCuentaTest} invoca el caso
 * de uso directamente y como {@code recuca_migracion}, y {@code HistorialComoAplicacionTest}
 * prueba la otra ruta de la misma consulta ({@code /api/empleados/{id}/historial}).
 * Quedaban sin ejercitar por HTTP el enlace de los parámetros de la ruta —los
 * instantes ISO, los cuatro filtros, el tope de página— y, sobre todo, lo que la
 * pantalla de CU-005 consume. Como cada consulta <i>escribe</i> un asiento
 * {@code BITACORA_CONSULTADA} (DEC-068), esa inserción corre aquí con los
 * privilegios reales de {@code recuca_app} (DEC-133).</p>
 */
@DisplayName("CU-005 · bitácora por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BitacoraComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Bitacora-2026*";

    private long cargoId;
    private long turnoId;
    private String tokenAdmin;
    private String tokenEmpleado;
    private long cuentaAdmin;
    private long cuentaEmpleado;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de bitácora', 'Administración', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de bitácora', 1, false
                  FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de bitácora'::citext", Long.class);
        turnoId = elementoDe("TURNO");

        EmpleadoId admin = alta("8822330001", "admin.bitacora@recuca.com", "Admin", ActorDeLaOperacion.SISTEMA);
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.bitacora@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8822330001"),
                "respaldo.bitacora@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-bitacora")));
        tokenAdmin = sesionPlena("admin.bitacora@recuca.com", "8822330001");
        cuentaAdmin = cuentaDe("admin.bitacora@recuca.com").valor();
        ActorDeLaOperacion comoAdmin = ActorDeLaOperacion.de(cuentaDe("admin.bitacora@recuca.com"),
                "ADMINISTRADOR", false);

        EmpleadoId otro = alta("8822330002", "otro.bitacora@recuca.com", "Otro", comoAdmin);
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(otro, null));
        tokenEmpleado = sesionPlena("otro.bitacora@recuca.com", "8822330002");
        cuentaEmpleado = cuentaDe("otro.bitacora@recuca.com").valor();
    }

    // ------------------------------------------------------------------
    // El contrato que consume la pantalla
    // ------------------------------------------------------------------

    @Test
    @DisplayName("200 con la forma de Pagina y de cada asiento, como recuca_app")
    void devuelveLaFormaQueLaPantallaConsume() throws Exception {
        Respuesta r = get(consulta("&tamanoPagina=100"), tokenAdmin);
        assertThat(r.estado).isEqualTo(200);

        JsonNode pagina = JSON.readTree(r.cuerpo);
        System.out.println("CU-005 · respuesta real de /bitacora (primeros asientos):\n"
                + pagina.get("asientos").get(0).toPrettyString());

        assertThat(fieldNames(pagina)).containsExactlyInAnyOrder("asientos", "total", "pagina", "tamanoPagina");
        assertThat(pagina.get("tamanoPagina").asInt()).isEqualTo(100);
        assertThat(pagina.get("pagina").asInt()).isZero();
        assertThat(pagina.get("total").asLong()).isGreaterThanOrEqualTo(pagina.get("asientos").size());

        assertThat(fieldNames(pagina.get("asientos").get(0))).containsExactlyInAnyOrder(
                "id", "ocurridoEn", "cuentaAccesoId", "rolActor", "conCuentaRespaldo", "accion",
                "entidadTipo", "entidadId", "empleadoId", "resultado", "motivo", "origenCambio",
                "direccionOrigen", "valorAnterior", "valorNuevo", "periodoLaboralId");
        assertThat(pagina.get("asientos").get(0).get("ocurridoEn").isString()).isTrue();
    }

    @Test
    @DisplayName("Orden descendente por fecha")
    void ordenDescendente() throws Exception {
        List<String> instantes = new ArrayList<>();
        for (JsonNode a : asientos(get(consulta("&tamanoPagina=200"), tokenAdmin))) {
            instantes.add(a.get("ocurridoEn").asString());
        }
        assertThat(instantes).hasSizeGreaterThan(3);
        assertThat(instantes).isSortedAccordingTo((x, y) -> Instant.parse(y).compareTo(Instant.parse(x)));
    }

    @Test
    @DisplayName("El tamaño de página se acota: 0 o más de 200 vuelven a 50")
    void tamanoDePaginaAcotado() throws Exception {
        assertThat(JSON.readTree(get(consulta("&tamanoPagina=500"), tokenAdmin).cuerpo)
                .get("tamanoPagina").asInt()).isEqualTo(50);
        assertThat(JSON.readTree(get(consulta("&tamanoPagina=200"), tokenAdmin).cuerpo)
                .get("tamanoPagina").asInt()).isEqualTo(200);
    }

    @Test
    @DisplayName("Paginación con «hasta» fijo en el instante de consultar: las páginas no se solapan")
    void paginacionConHastaFijo() throws Exception {
        // La propia consulta escribe un asiento BITACORA_CONSULTADA (DEC-068), pero
        // ocurre DESPUÉS de este instante, así que queda fuera del rango: la lista es
        // una fotografía estable mientras se pasa de página.
        Instant hasta = Instant.now();
        String base = "/api/seguridad/bitacora?desde=" + hasta.minusSeconds(3600) + "&hasta=" + hasta;
        JsonNode p0 = JSON.readTree(get(base + "&tamanoPagina=2&pagina=0", tokenAdmin).cuerpo);
        JsonNode p1 = JSON.readTree(get(base + "&tamanoPagina=2&pagina=1", tokenAdmin).cuerpo);
        assertThat(p0.get("asientos")).hasSize(2);
        assertThat(p1.get("pagina").asInt()).isEqualTo(1);
        assertThat(p1.get("total").asLong()).isEqualTo(p0.get("total").asLong());
        List<Long> ids0 = ids(p0.get("asientos"));
        for (long id : ids(p1.get("asientos"))) assertThat(ids0).doesNotContain(id);
    }

    @Test
    @DisplayName("Con «hasta» en el futuro, la propia consulta desplaza las páginas (por eso la pantalla fija «hasta»)")
    void paginacionConHastaFuturoSeDesplaza() throws Exception {
        JsonNode p0 = JSON.readTree(get(consulta("&tamanoPagina=2&pagina=0"), tokenAdmin).cuerpo);
        JsonNode p1 = JSON.readTree(get(consulta("&tamanoPagina=2&pagina=1"), tokenAdmin).cuerpo);
        // El asiento que la primera consulta escribió entró arriba y empujó uno hacia abajo.
        assertThat(p1.get("total").asLong()).isGreaterThan(p0.get("total").asLong());
        assertThat(ids(p0.get("asientos"))).containsAnyElementsOf(ids(p1.get("asientos")));
    }

    // ------------------------------------------------------------------
    // Filtros (paso 3): opcionales y combinables (criterio 3)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Filtro por acción: solo esa acción")
    void filtroPorAccion() throws Exception {
        JsonNode lista = asientos(get(consulta("&accion=SESION_INICIADA&tamanoPagina=200"), tokenAdmin));
        assertThat(lista).isNotEmpty();
        for (JsonNode a : lista) assertThat(a.get("accion").asString()).isEqualTo("SESION_INICIADA");
    }

    @Test
    @DisplayName("Filtro por entidad afectada: solo esa entidad")
    void filtroPorEntidad() throws Exception {
        JsonNode lista = asientos(get(consulta("&entidadTipo=empleado&tamanoPagina=200"), tokenAdmin));
        assertThat(lista).isNotEmpty();
        for (JsonNode a : lista) assertThat(a.get("entidadTipo").asString()).isEqualTo("empleado");
    }

    @Test
    @DisplayName("Filtro por usuario (cuentaAccesoId): solo lo que hizo esa cuenta")
    void filtroPorUsuario() throws Exception {
        JsonNode lista = asientos(get(consulta("&cuentaAccesoId=" + cuentaEmpleado + "&tamanoPagina=200"), tokenAdmin));
        assertThat(lista).isNotEmpty();
        for (JsonNode a : lista) assertThat(a.get("cuentaAccesoId").asLong()).isEqualTo(cuentaEmpleado);
    }

    @Test
    @DisplayName("Los filtros se combinan (Y), no se excluyen entre sí")
    void filtrosCombinados() throws Exception {
        JsonNode soloCuenta = asientos(get(consulta("&cuentaAccesoId=" + cuentaAdmin + "&tamanoPagina=200"), tokenAdmin));
        // SESION_INICIADA se escribe sobre la entidad «cuenta_acceso», no sobre «sesion»
        // (AutenticarCuenta): el filtro por entidad es por la entidad afectada, no por el nombre de la acción.
        JsonNode combinado = asientos(get(consulta(
                "&cuentaAccesoId=" + cuentaAdmin + "&accion=SESION_INICIADA&entidadTipo=cuenta_acceso&tamanoPagina=200"),
                tokenAdmin));
        assertThat(combinado).isNotEmpty();
        assertThat(combinado.size()).isLessThan(soloCuenta.size());
        for (JsonNode a : combinado) {
            assertThat(a.get("cuentaAccesoId").asLong()).isEqualTo(cuentaAdmin);
            assertThat(a.get("accion").asString()).isEqualTo("SESION_INICIADA");
            assertThat(a.get("entidadTipo").asString()).isEqualTo("cuenta_acceso");
        }
        assertThat(asientos(get(consulta(
                "&cuentaAccesoId=" + cuentaAdmin + "&accion=SESION_INICIADA&entidadTipo=sesion"), tokenAdmin)))
                .isEmpty();
    }

    @Test
    @DisplayName("Una combinación sin coincidencias devuelve una página vacía, no un error (FE-01)")
    void sinResultados() throws Exception {
        JsonNode pagina = JSON.readTree(get(consulta("&accion=CARGO_DESACTIVADO"), tokenAdmin).cuerpo);
        assertThat(pagina.get("asientos")).isEmpty();
        assertThat(pagina.get("total").asLong()).isZero();
    }

    @Test
    @DisplayName("Las entidades que aparecen son de las ocho que la pantalla sabe nombrar")
    void entidadesConocidas() throws Exception {
        List<String> conocidas = List.of("cuenta_acceso", "empleado", "sesion", "solicitud_habilitacion",
                "cargo", "elemento_catalogo", "registro_auditoria", "peticion_http", "notificacion");
        for (JsonNode a : asientos(get(consulta("&tamanoPagina=200"), tokenAdmin))) {
            if (!a.get("entidadTipo").isNull()) {
                assertThat(conocidas).contains(a.get("entidadTipo").asString());
            }
        }
    }

    // ------------------------------------------------------------------
    // El rango (FE-02): hasta exclusivo, tope de 366 días, obligatorio
    // ------------------------------------------------------------------

    @Test
    @DisplayName("«hasta» es exclusivo y «desde» inclusivo")
    void hastaExclusivo() throws Exception {
        JsonNode masReciente = asientos(get(consulta("&tamanoPagina=1"), tokenAdmin)).get(0);
        String t = masReciente.get("ocurridoEn").asString();
        long id = masReciente.get("id").asLong();
        Instant instante = Instant.parse(t);

        String conDesde = "/api/seguridad/bitacora?desde=" + t + "&hasta=" + instante.plusSeconds(3600)
                + "&tamanoPagina=200";
        String conHasta = "/api/seguridad/bitacora?desde=" + instante.minusSeconds(3600) + "&hasta=" + t
                + "&tamanoPagina=200";
        assertThat(ids(asientos(get(conDesde, tokenAdmin)))).contains(id);
        assertThat(ids(asientos(get(conHasta, tokenAdmin)))).doesNotContain(id);
    }

    @Test
    @DisplayName("Sin desde o sin hasta: 400, el parámetro es obligatorio en la ruta")
    void elRangoEsObligatorio() {
        Respuesta sinHasta = get("/api/seguridad/bitacora?desde=2026-01-01T05:00:00Z", tokenAdmin);
        Respuesta sinDesde = get("/api/seguridad/bitacora?hasta=2026-01-01T05:00:00Z", tokenAdmin);
        Respuesta sinNada = get("/api/seguridad/bitacora", tokenAdmin);
        System.out.println("CU-005 · sin hasta → " + sinHasta.estado + " " + sinHasta.cuerpo);
        System.out.println("CU-005 · sin desde → " + sinDesde.estado + " " + sinDesde.cuerpo);
        System.out.println("CU-005 · sin nada → " + sinNada.estado + " " + sinNada.cuerpo);
        assertThat(sinHasta.estado).isEqualTo(400);
        assertThat(sinDesde.estado).isEqualTo(400);
        assertThat(sinNada.estado).isEqualTo(400);
    }

    @Test
    @DisplayName("Exactamente 366 días se admite; un segundo más es 409 RANGO_DE_FECHAS_DEMASIADO_AMPLIO")
    void topeDeUnAno() {
        Instant desde = Instant.parse("2025-01-01T05:00:00Z");
        assertThat(get(rango(desde, desde.plus(Duration.ofDays(366))), tokenAdmin).estado).isEqualTo(200);

        Respuesta r = get(rango(desde, desde.plus(Duration.ofDays(366)).plusSeconds(1)), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(r.cuerpo).contains("RANGO_DE_FECHAS_DEMASIADO_AMPLIO");
    }

    @Test
    @DisplayName("Un rango invertido es 409 RANGO_DE_FECHAS_INVALIDO")
    void rangoInvertido() {
        Respuesta r = get(rango(Instant.parse("2027-01-01T05:00:00Z"), Instant.parse("2026-01-01T05:00:00Z")),
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(r.cuerpo).contains("RANGO_DE_FECHAS_INVALIDO");
    }

    // ------------------------------------------------------------------
    // Auditar la consulta (DEC-068) y no poder alterar la bitácora (criterio 2)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("DEC-068 · cada consulta deja un asiento BITACORA_CONSULTADA sobre registro_auditoria")
    void laConsultaSeAudita() {
        Integer antes = contarConsultas();
        assertThat(get(consulta(""), tokenAdmin).estado).isEqualTo(200);
        assertThat(contarConsultas()).isEqualTo(antes + 1);
        assertThat(jdbc.queryForObject("""
                SELECT entidad_tipo FROM compartido.registro_auditoria
                 WHERE accion = 'BITACORA_CONSULTADA' ORDER BY id DESC LIMIT 1
                """, String.class)).isEqualTo("registro_auditoria");
    }

    @Test
    @DisplayName("Una consulta rechazada por el rango no deja asiento: no se ejecutó")
    void laConsultaRechazadaNoSeAudita() {
        Integer antes = contarConsultas();
        assertThat(get(rango(Instant.parse("2027-01-01T05:00:00Z"), Instant.parse("2026-01-01T05:00:00Z")),
                tokenAdmin).estado).isEqualTo(409);
        assertThat(contarConsultas()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Criterio 2 · POST, PUT, PATCH y DELETE no existen: ninguno responde 2xx ni cambia la tabla")
    void noSePuedeAlterarPorApi() {
        Integer antes = jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria", Integer.class);
        for (HttpMethod metodo : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE)) {
            Respuesta r = enviar(metodo, "/api/seguridad/bitacora", tokenAdmin);
            System.out.println("CU-005 · " + metodo + " /bitacora → " + r.estado);
            assertThat(r.estado).as(metodo.name()).isBetween(400, 499);
            Respuesta porId = enviar(metodo, "/api/seguridad/bitacora/1", tokenAdmin);
            assertThat(porId.estado).as(metodo + " /bitacora/1").isBetween(400, 499);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria", Integer.class))
                .isEqualTo(antes);
    }

    @Test
    @DisplayName("La pantalla fija «hasta» con la hora del servidor: /yo trae Date, cerca de now() de la base, y no deja asiento")
    void elServidorInformaSuHora() {
        Integer asientosAntes = jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria", Integer.class);
        Instant baseAntes = jdbc.queryForObject("SELECT now()", java.sql.Timestamp.class).toInstant();

        String cabecera = cabecera("/api/seguridad/yo", "Date", tokenAdmin);

        Instant baseDespues = jdbc.queryForObject("SELECT now()", java.sql.Timestamp.class).toInstant();
        System.out.println("CU-005 · Date de /yo = " + cabecera + " · now() de la base entre " + baseAntes + " y " + baseDespues);
        assertThat(cabecera).isNotNull();
        Instant delServidor = java.time.ZonedDateTime
                .parse(cabecera, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
        // La cabecera trunca a segundos: nunca es posterior a la hora real, y está a menos de
        // un segundo (más la latencia) por detrás. Es el lado seguro para fijar «hasta».
        assertThat(delServidor).isBeforeOrEqualTo(baseDespues);
        assertThat(delServidor).isAfter(baseAntes.minusSeconds(2));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM compartido.registro_auditoria", Integer.class))
                .as("/yo no audita").isEqualTo(asientosAntes);
    }

    // ------------------------------------------------------------------
    // Autorización
    // ------------------------------------------------------------------

    @Test
    @DisplayName("403 para un empleado y 401 sin sesión: la bitácora es solo del administrador")
    void soloAdministrador() {
        assertThat(get(consulta(""), tokenEmpleado).estado).isEqualTo(403);
        assertThat(get(consulta(""), null).estado).isEqualTo(401);
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    /** Un rango que abarca toda la prueba: desde hace una hora hasta dentro de una. */
    private static String consulta(String resto) {
        Instant ahora = Instant.now();
        return "/api/seguridad/bitacora?desde=" + ahora.minusSeconds(3600)
                + "&hasta=" + ahora.plusSeconds(3600) + resto;
    }

    private static String rango(Instant desde, Instant hasta) {
        return "/api/seguridad/bitacora?desde=" + desde + "&hasta=" + hasta;
    }

    private Integer contarConsultas() {
        return jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'BITACORA_CONSULTADA'",
                Integer.class);
    }

    private static JsonNode asientos(Respuesta r) {
        assertThat(r.estado).as(r.cuerpo).isEqualTo(200);
        return JSON.readTree(r.cuerpo).get("asientos");
    }

    private static List<Long> ids(JsonNode asientos) {
        List<Long> ids = new ArrayList<>();
        for (JsonNode a : asientos) ids.add(a.get("id").asLong());
        return ids;
    }

    private static List<String> fieldNames(JsonNode nodo) {
        return new ArrayList<>(nodo.propertyNames());
    }

    private EmpleadoId alta(String cedula, String correo, String nombres, ActorDeLaOperacion actor) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres), LocalDate.of(2026, 1, 15), actor)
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
                new Identidad(nombres, "Bitácora", LocalDate.of(1991, 3, 20), correo, "3005550000"),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Rosa Bitácora",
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

    private String cabecera(String ruta, String nombre, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> res.getHeaders().getFirst(nombre));
    }

    private Respuesta get(String ruta, String token) {
        return enviar(HttpMethod.GET, ruta, token);
    }

    /** HTTP real; los 4xx no son fallos aquí sino lo que se comprueba. */
    private Respuesta enviar(HttpMethod metodo, String ruta, String token) {
        RestClient.RequestBodySpec peticion = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .method(metodo).uri(ruta);
        if (token != null) peticion.header("Authorization", "Bearer " + token);
        return peticion.exchange((pet, res) -> new Respuesta(res.getStatusCode().value(),
                new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8)));
    }
}
