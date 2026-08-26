package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.casodeuso.AprovisionarCuentasAdministradoras;
import co.recuca.seguridad.aplicacion.casodeuso.AutenticarCuenta;
import co.recuca.seguridad.aplicacion.casodeuso.CambiarContrasena;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Los seis casos de uso de la ficha por HTTP real —CU-007, CU-008, CU-009,
 * CU-010, CU-016 y CU-018—: quién puede llamarlos y qué devuelven.
 *
 * <p>Lo que aquí se prueba no lo puede probar ninguna prueba que invoque los
 * casos de uso por inyección: {@code @PreAuthorize}, {@code @Valid} y el
 * manejador de errores solo existen en la cadena web. Y el rol importa más aquí
 * que en los catálogos, porque el que se está haciendo cumplir es <b>RN-02</b>:
 * el empleado no edita sus datos por sí mismo, y el criterio de aceptación 4 de
 * CU-008 dice que «no puede llegar a esta funcionalidad por ninguna vía». Si
 * {@code @EnableMethodSecurity} desapareciera, un empleado podría editar su
 * propia ficha —y la de cualquiera— sin que nada fallara.</p>
 */
@DisplayName("M02 · Seguridad y contrato HTTP de la ficha del empleado")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SeguridadWebDeEmpleadosTest extends BaseDeDatosDePruebas {

    @LocalServerPort private int puerto;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final String CEDULA_ADMIN = "7010203040";
    private static final String CORREO_ADMIN = "admin.empleados@recuca.com";
    private static final String CEDULA_EMP = "7040302010";
    private static final String CORREO_EMP = "empleado.empleados@recuca.com";
    private static final String CLAVE = "R3cuca-Fichas-2026*";
    private static final String CEDULA_NUEVA = "7099887766";

    private String tokenAdmin;
    private String tokenEmpleado;
    private long cargoId;
    private long turnoId;

    @BeforeAll
    void prepararCatalogosYSesiones() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Cargo HTTP', 'Pruebas', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno HTTP', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Cargo HTTP'::citext", Long.class);
        turnoId = elementoDe("TURNO");

        insertarEmpleadoDeSoporte(CEDULA_ADMIN, CORREO_ADMIN, "Admin", "Fichas");
        insertarEmpleadoDeSoporte(CEDULA_EMP, CORREO_EMP, "Empleado", "Fichas");

        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                idDe(CEDULA_ADMIN), CORREO_ADMIN, ContrasenaEnClaro.deTextoDelBorde(CEDULA_ADMIN),
                "respaldo.fichas@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-fichas")));
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(idDe(CEDULA_EMP), null));

        tokenAdmin = sesionPlena(CORREO_ADMIN, CEDULA_ADMIN);
        tokenEmpleado = sesionPlena(CORREO_EMP, CEDULA_EMP);
    }

    // ------------------------------------------------------------------
    // Autorización
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("sin token, registrar un empleado responde 401")
    void sinTokenNoSeRegistra() {
        var r = pedir("POST", "/api/empleados", null, cuerpoDeRegistro(CEDULA_NUEVA, "nuevo@recuca.com"));
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(401));
    }

    @Test @Order(2)
    @DisplayName("RN-02 · un EMPLEADO autenticado no puede registrar ni editar fichas (403)")
    void elEmpleadoNoRegistraNiEdita() {
        var registro = pedir("POST", "/api/empleados", tokenEmpleado,
                cuerpoDeRegistro(CEDULA_NUEVA, "nuevo@recuca.com"));
        assertThat(registro.estado()).isEqualTo(HttpStatusCode.valueOf(403));

        // Y tampoco su propia ficha: la vía del empleado es CU-014, condicionada a
        // una solicitud vigente, y todavía no existe.
        var edicion = pedir("PUT", "/api/empleados/" + idDe(CEDULA_EMP).valor(), tokenEmpleado,
                cuerpoDeRegistro(CEDULA_EMP, CORREO_EMP).get("ficha"));
        assertThat(edicion.estado()).isEqualTo(HttpStatusCode.valueOf(403));
    }

    // ------------------------------------------------------------------
    // Contrato
    // ------------------------------------------------------------------

    @Test @Order(3)
    @DisplayName("CU-007 · el administrador registra y recibe 201, la edad calculada y el aviso de CU-003")
    void elAdministradorRegistra() {
        var r = pedir("POST", "/api/empleados", tokenAdmin,
                cuerpoDeRegistro(CEDULA_NUEVA, "nuevo@recuca.com"));

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(201));
        assertThat(r.cuerpo())
                .contains("\"estado\":\"ACTIVO\"")
                .contains("\"numeroVinculo\":1")
                .contains("\"edad\":")
                .contains("cuenta de acceso");   // CU-007 paso 9
    }

    @Test @Order(4)
    @DisplayName("CU-007 FE-01 · la cédula repetida responde 409, no 500")
    void cedulaRepetida() {
        var r = pedir("POST", "/api/empleados", tokenAdmin,
                cuerpoDeRegistro(CEDULA_NUEVA, "otro.correo@recuca.com"));

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(409));
        assertThat(r.cuerpo()).contains("CEDULA_YA_REGISTRADA");
    }

    @Test @Order(5)
    @DisplayName("@Valid · un cuerpo sin los campos obligatorios responde 400")
    void cuerpoInvalido() {
        Map<String, Object> cuerpo = cuerpoDeRegistro(CEDULA_NUEVA, "x@recuca.com");
        @SuppressWarnings("unchecked")
        Map<String, Object> ficha = (Map<String, Object>) cuerpo.get("ficha");
        @SuppressWarnings("unchecked")
        Map<String, Object> identidad = new java.util.HashMap<>(
                (Map<String, Object>) ficha.get("identidad"));
        identidad.put("nombres", "");
        ficha = new java.util.HashMap<>(ficha);
        ficha.put("identidad", identidad);
        cuerpo = new java.util.HashMap<>(cuerpo);
        cuerpo.put("ficha", ficha);

        var r = pedir("POST", "/api/empleados", tokenAdmin, cuerpo);
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(400));
    }

    @Test @Order(6)
    @DisplayName("CU-008 · el administrador edita y la respuesta dice qué campos cambiaron")
    void elAdministradorEdita() {
        long id = idDe(CEDULA_NUEVA).valor();
        Map<String, Object> ficha = new java.util.HashMap<>(fichaBase("nuevo@recuca.com"));
        @SuppressWarnings("unchecked")
        Map<String, Object> identidad = new java.util.HashMap<>(
                (Map<String, Object>) ficha.get("identidad"));
        identidad.put("celular", "3111111111");
        ficha.put("identidad", identidad);

        var r = pedir("PUT", "/api/empleados/" + id, tokenAdmin, ficha);

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo()).contains("\"huboCambios\":true").contains("celular");
    }

    @Test @Order(7)
    @DisplayName("un identificador inexistente responde 404 y no 500")
    void empleadoInexistente() {
        var r = pedir("PUT", "/api/empleados/999999", tokenAdmin, fichaBase("nadie@recuca.com"));
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(404));
    }

    // ------------------------------------------------------------------
    // CU-016, CU-018, CU-009 y CU-010 por HTTP
    // ------------------------------------------------------------------

    @Test @Order(8)
    @DisplayName("RN-04 · el listado del administrador excluye a los retirados por defecto")
    void listadoDelAdministrador() {
        var r = pedir("GET", "/api/empleados", tokenAdmin, null);

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo())
                .contains("\"incluyeRetirados\":false")
                .contains(CEDULA_NUEVA);
    }

    @Test @Order(9)
    @DisplayName("CU-016 FE-01 · sin resultados, la respuesta sugiere activar la consulta histórica")
    void sinResultadosSugiereElHistorico() {
        var r = pedir("GET", "/api/empleados?busqueda=no-existe-nadie", tokenAdmin, null);

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo()).contains("\"total\":0").contains("consulta histórica");
    }

    @Test @Order(10)
    @DisplayName("CU-009 · el administrador abre la ficha completa y ve los derivados y el vínculo")
    void fichaCompletaPorHttp() {
        long id = idDe(CEDULA_NUEVA).valor();

        var r = pedir("GET", "/api/empleados/" + id, tokenAdmin, null);

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo())
                .contains("\"editable\":true")
                .contains("\"derivados\"")
                .contains("\"periodoVigente\"")
                .contains("\"periodosCerrados\":[]")
                .contains("Cargo HTTP");
    }

    @Test @Order(11)
    @DisplayName("RN-02 y CU-010 FE-01 · el empleado no alcanza la ficha de nadie, ni la suya por esa ruta")
    void elEmpleadoNoAlcanzaLaFichaDeOtro() {
        long ajena = idDe(CEDULA_NUEVA).valor();
        long propiaPorLaRutaDeAdministrador = idDe(CEDULA_EMP).valor();

        assertThat(pedir("GET", "/api/empleados", tokenEmpleado, null).estado())
                .isEqualTo(HttpStatusCode.valueOf(403));
        assertThat(pedir("GET", "/api/empleados/" + ajena, tokenEmpleado, null).estado())
                .isEqualTo(HttpStatusCode.valueOf(403));
        // Ni siquiera la suya por la ruta del administrador: el rol es del
        // endpoint, no del dato. Su vía es /mi-ficha.
        assertThat(pedir("GET", "/api/empleados/" + propiaPorLaRutaDeAdministrador,
                tokenEmpleado, null).estado())
                .isEqualTo(HttpStatusCode.valueOf(403));
    }

    @Test @Order(12)
    @DisplayName("CU-010 FE-01 · el intento queda AUDITADO con quién lo hizo (RN-07)")
    void elIntentoQuedaAuditado() {
        Long cuentaDelEmpleado = jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext",
                Long.class, CORREO_EMP);

        Integer asientos = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'ACCESO_NO_AUTORIZADO_RECHAZADO'
                   AND cuenta_acceso_id = ? AND rol_actor = 'EMPLEADO' AND resultado = 'FALLIDO'
                   AND motivo LIKE '%/api/empleados%'
                """, Integer.class, cuentaDelEmpleado);

        // «Rechaza la petición en el servidor y registra el intento» son dos
        // exigencias, no una. Sin el asiento, la bitácora contendría solo lo que
        // sí se permitió, que es la mitad menos interesante.
        assertThat(asientos).isPositive();
    }

    @Test @Order(13)
    @DisplayName("CU-010 · el empleado consulta su propia ficha, sin identificador en la ruta")
    void miFicha() {
        var r = pedir("GET", "/api/empleados/mi-ficha", tokenEmpleado, null);

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo())
                .contains(CEDULA_EMP)
                .contains("Cargo HTTP")
                .contains("\"fechaIngreso\"");
        // RN-09: ni periodos anteriores, ni estado de la cuenta, ni bloques de
        // procesos. No es que vengan nulos: no existen en el tipo.
        assertThat(r.cuerpo())
                .doesNotContain("periodosCerrados")
                .doesNotContain("cuentaDeAcceso")
                .doesNotContain("bloquesPendientes");
    }

    @Test @Order(14)
    @DisplayName("un identificador inexistente en la ficha responde 404 y no 500")
    void fichaInexistente() {
        assertThat(pedir("GET", "/api/empleados/999999", tokenAdmin, null).estado())
                .isEqualTo(HttpStatusCode.valueOf(404));
    }

    @Test @Order(15)
    @DisplayName("añadir GET /{id} no se tragó las rutas de los catálogos")
    void lasRutasDeCatalogosSiguenEnSuControlador() {
        // /api/empleados/cargos encaja tanto con la ruta literal de CargoControlador
        // como con /api/empleados/{id}. Spring resuelve primero los segmentos
        // literales, pero eso hay que comprobarlo: si algún día dejara de ser
        // cierto, la pantalla de cargos empezaría a devolver 400 por un
        // identificador mal formado y el motivo sería muy difícil de ver.
        var cargos = pedir("GET", "/api/empleados/cargos", tokenAdmin, null);
        assertThat(cargos.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(cargos.cuerpo()).contains("Cargo HTTP").contains("empleadosAsignados");

        var catalogos = pedir("GET", "/api/empleados/catalogos", tokenAdmin, null);
        assertThat(catalogos.estado()).isEqualTo(HttpStatusCode.valueOf(200));
    }

    // ------------------------------------------------------------------
    // CU-017 y CU-127 por HTTP
    // ------------------------------------------------------------------

    @Test @Order(16)
    @DisplayName("RN-02 · el empleado no puede retirar ni reingresar a nadie (403)")
    void elEmpleadoNoRetira() {
        long id = idDe(CEDULA_NUEVA).valor();

        assertThat(pedir("POST", "/api/empleados/" + id + "/retiro", tokenEmpleado,
                Map.of("motivo", "RENUNCIA")).estado())
                .isEqualTo(HttpStatusCode.valueOf(403));
        assertThat(pedir("GET", "/api/empleados/" + id + "/retiro/previsualizacion",
                tokenEmpleado, null).estado())
                .isEqualTo(HttpStatusCode.valueOf(403));
    }

    @Test @Order(17)
    @DisplayName("CU-017 paso 4 · la previsualización dice qué se cancelará antes de confirmar")
    void previsualizacionDelRetiro() {
        long id = idDe(CEDULA_NUEVA).valor();

        var r = pedir("GET", "/api/empleados/" + id + "/retiro/previsualizacion", tokenAdmin, null);

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo())
                .contains("\"solicitudesDeActualizacionEnCurso\":0")
                .contains("pendientesDeConstruir");
    }

    @Test @Order(18)
    @DisplayName("CU-017 paso 2 · un motivo fuera de la lista responde 409, no 500")
    void motivoInvalido() {
        long id = idDe(CEDULA_NUEVA).valor();

        var r = pedir("POST", "/api/empleados/" + id + "/retiro", tokenAdmin,
                Map.of("motivo", "PORQUE_SI"));

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(409));
        assertThat(r.cuerpo()).contains("MOTIVO_DE_RETIRO_INVALIDO").contains("FIN_DE_CONTRATO");
    }

    @Test @Order(19)
    @DisplayName("CU-017 · el administrador retira y la respuesta confirma que el acceso quedó cortado")
    void retiroPorHttp() {
        long id = idDe(CEDULA_NUEVA).valor();

        var r = pedir("POST", "/api/empleados/" + id + "/retiro", tokenAdmin,
                Map.of("motivo", "FIN_DE_CONTRATO", "fechaDeRetiro", "2026-06-30"));

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo())
                .contains("\"estado\":\"RETIRADO\"")
                .contains("\"estado\":\"CERRADO\"")
                .contains("deshabilitada");

        // Y sale de los listados activos sin que nadie lo filtre a mano (RN-04).
        assertThat(pedir("GET", "/api/empleados?busqueda=" + CEDULA_NUEVA, tokenAdmin, null)
                .cuerpo()).contains("\"total\":0");
        assertThat(pedir("GET", "/api/empleados?busqueda=" + CEDULA_NUEVA
                + "&incluirRetirados=true", tokenAdmin, null).cuerpo()).contains("\"total\":1");
    }

    @Test @Order(20)
    @DisplayName("CU-127 · el reingreso abre el vínculo n.º 2 sobre el MISMO empleado")
    void reingresoPorHttp() {
        long id = idDe(CEDULA_NUEVA).valor();

        var r = pedir("POST", "/api/empleados/" + id + "/reingreso", tokenAdmin,
                Map.of("fechaDeReingreso", "2026-08-15", "ficha", fichaBase("nuevo@recuca.com")));

        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
        assertThat(r.cuerpo())
                .contains("\"id\":" + id)              // criterio 1: NO es un empleado nuevo
                .contains("\"estado\":\"ACTIVO\"")
                .contains("\"numeroVinculo\":2");

        // Y la ficha vuelve a ser editable, con el vínculo anterior aparte (RN-13).
        var ficha = pedir("GET", "/api/empleados/" + id, tokenAdmin, null);
        assertThat(ficha.cuerpo()).contains("\"editable\":true").contains("\"numeroVinculo\":1");
    }

    // ------------------------------------------------------------------
    // Soporte
    // ------------------------------------------------------------------

    private Map<String, Object> cuerpoDeRegistro(String cedula, String correo) {
        return Map.of(
                "tipoDocumento", "CC",
                "numeroDocumento", cedula,
                "fechaExpedicionDocumento", "2010-05-20",
                "fechaIngreso", "2026-03-01",
                "ficha", fichaBase(correo));
    }

    private Map<String, Object> fichaBase(String correo) {
        return Map.of(
                "identidad", Map.of(
                        "nombres", "Camilo",
                        "apellidos", "Zapata",
                        "fechaNacimiento", "1991-09-15",
                        "correo", correo,
                        "celular", "3007778899"),
                "medica", Map.of(
                        "grupoSanguineo", "O+",
                        "contactoNombre", "Rosa Zapata",
                        "contactoTelefono", "3001112233",
                        "parentesco", "Madre"),
                "laboral", Map.of(
                        "cargoId", cargoId,
                        "turnoElementoId", turnoId,
                        "salarioBase", 1900000,
                        "eps", "Sura", "arl", "Sura",
                        "fondoPension", "Porvenir", "cajaCompensacion", "Comfenalco"),
                "social", Map.of(
                        "generoElementoId", elementoDe("GENERO"),
                        "etniaElementoId", elementoDe("ETNIA"),
                        "discapacidadElementoId", elementoDe("DISCAPACIDAD"),
                        "estadoCivilElementoId", elementoDe("ESTADO_CIVIL"),
                        "tipoViviendaElementoId", elementoDe("TIPO_VIVIENDA"),
                        "medioTransporteElementoId", elementoDe("MEDIO_TRANSPORTE"),
                        "nivelEscolaridadElementoId", elementoDe("NIVEL_ESCOLARIDAD"),
                        "ciudadResidencia", "Medellín",
                        "personasACargo", 0,
                        "esCabezaDeFamilia", false));
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }

    private EmpleadoId idDe(String cedula) {
        return EmpleadoId.de(jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Long.class, cedula));
    }

    /**
     * Las dos fichas de soporte se insertan con SQL y no con CU-007, a propósito.
     *
     * <p>Son el andamio —el administrador que ejecuta las pruebas y el empleado
     * cuyo rol se comprueba—, no el objeto de la prueba. Crearlas con el caso de
     * uso haría que un fallo en CU-007 rompiera también las pruebas de
     * autorización, y el informe señalaría siete fallos donde hay uno.</p>
     */
    private void insertarEmpleadoDeSoporte(String cedula, String correo, String nombres, String apellidos) {
        jdbc.update("""
                INSERT INTO empleados.empleado (
                  identidad_tipo, identidad_numero, identidad_fecha_expedicion, nombres, apellidos,
                  fecha_nacimiento, correo, celular, cargo_id, turno_elemento_id, salario_base,
                  eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
                  contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
                  genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id, estado_civil_elemento_id,
                  tipo_vivienda_elemento_id, medio_transporte_elemento_id, nivel_escolaridad_elemento_id,
                  ciudad_residencia, personas_a_cargo, es_cabeza_de_familia)
                VALUES ('CC', ?, DATE '2010-03-10', ?, ?, DATE '1992-05-01', ?, '3000000000',
                        ?, ?, 1500000, 'Sura','Sura','Porvenir','Comfenalco','O+',
                        'Contacto','3001112233','Padre', ?, ?, ?, ?, ?, ?, ?, 'Medellín', 0, false)
                """, cedula, nombres, apellidos, correo, cargoId, turnoId,
                elementoDe("GENERO"), elementoDe("ETNIA"), elementoDe("DISCAPACIDAD"),
                elementoDe("ESTADO_CIVIL"), elementoDe("TIPO_VIVIENDA"),
                elementoDe("MEDIO_TRANSPORTE"), elementoDe("NIVEL_ESCOLARIDAD"));
        // El vínculo laboral que DEC-076 exige a todo empleado activo. Insertarlo
        // aquí no es adorno: sin él, la auditoría de CU-008 sobre estas fichas no
        // tendría periodo que referenciar y la prueba comprobaría menos de lo que
        // parece.
        jdbc.update("""
                INSERT INTO empleados.periodo_laboral (empleado_id, numero_vinculo, fecha_inicio, estado)
                SELECT id, 1, DATE '2026-01-02', 'VIGENTE' FROM empleados.empleado
                 WHERE identidad_numero = ?::citext
                """, cedula);
    }

    /** Autentica con la credencial inicial y cambia la contraseña, para salir de RN-20. */
    private String sesionPlena(String correo, String credencialInicial) {
        autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(credencialInicial), "127.0.0.1"));
        Long id = jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext",
                Long.class, correo);
        cambiar.ejecutar(new CambiarContrasena.Peticion(CuentaAccesoId.de(id),
                ContrasenaEnClaro.deTextoDelBorde(credencialInicial),
                ContrasenaEnClaro.deTextoDelBorde(CLAVE), null));
        return autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(CLAVE), "127.0.0.1")).token().valor();
    }

    private record Respuesta(HttpStatusCode estado, String cuerpo) {}

    /**
     * Petición HTTP real contra el puerto donde arrancó la aplicación.
     *
     * <p>{@code RestClient} y no {@code MockMvc}: lo que se prueba es la cadena de
     * filtros de seguridad y el manejador de errores, y con MockMvc habría que
     * montarlos a mano, es decir, probar el montaje de la prueba.</p>
     */
    private Respuesta pedir(String metodo, String ruta, String token, Object cuerpo) {
        RestClient cliente = RestClient.builder().baseUrl("http://localhost:" + puerto).build();
        RestClient.RequestBodySpec spec = cliente
                .method(org.springframework.http.HttpMethod.valueOf(metodo)).uri(ruta);
        if (token != null) {
            spec = spec.header("Authorization", "Bearer " + token);
        }
        if (cuerpo != null) {
            spec = spec.contentType(MediaType.APPLICATION_JSON);
            spec.body(cuerpo);
        }
        return spec.exchange((peticion, respuesta) -> new Respuesta(
                respuesta.getStatusCode(),
                new String(respuesta.getBody().readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8)), false);
    }
}
