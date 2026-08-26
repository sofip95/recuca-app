package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.AdministrarCargos;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.seguridad.aplicacion.casodeuso.AprovisionarCuentasAdministradoras;
import co.recuca.seguridad.aplicacion.casodeuso.AutenticarCuenta;
import co.recuca.seguridad.aplicacion.casodeuso.CambiarContrasena;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La capa web de M02, por HTTP de verdad.
 *
 * <h2>Por qué esta clase tenía que existir</h2>
 *
 * <p>Hasta ahora <b>ninguna prueba del proyecto pasaba por HTTP</b>: todas
 * invocaban los casos de uso por inyección directa. Eso dejaba sin ejercitar
 * cuatro cosas que solo existen en la capa web, y las cuatro fallan en silencio:</p>
 *
 * <ol>
 *   <li><b>{@code @PreAuthorize}.</b> Sin {@code @EnableMethodSecurity} las
 *       anotaciones se ignoran sin error alguno y todo endpoint queda accesible a
 *       cualquier sesión autenticada. El comentario de
 *       {@code ConfiguracionDeSeguridadWeb} afirmaba que había una prueba que lo
 *       verificaba; no la había, y una afirmación así apaga la sospecha justo
 *       donde hacía falta.</li>
 *   <li><b>{@code TraduccionDeRestricciones}.</b> Su mecanismo central es
 *       reflexión sobre {@code getServerErrorMessage()}, que al fallar devuelve
 *       vacío <b>sin ruido</b>: si el controlador JDBC cambiara, los veintidós
 *       mensajes de flujo de excepción se perderían de golpe y nada avisaría.</li>
 *   <li><b>{@code @Valid}.</b> Sin él las anotaciones de validación no se ejecutan
 *       nunca, y las peticiones inválidas caerían donde no deben.</li>
 *   <li><b>Los códigos HTTP.</b> Que un identificador mal formado devuelva 400 y
 *       no 500 depende de que el manejador general no se coma las excepciones de
 *       Spring MVC.</li>
 * </ol>
 */
@DisplayName("M02 · Seguridad y contrato HTTP de los catálogos")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SeguridadWebDeM02Test extends BaseDeDatosDePruebas {

    @LocalServerPort private int puerto;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private AdministrarCargos cargos;
    @Autowired private JdbcTemplate jdbc;

    private static final String CEDULA_ADMIN = "1020304050";
    private static final String CORREO_ADMIN = "admin.web@recuca.com";
    private static final String CEDULA_EMP = "1050403020";
    private static final String CORREO_EMP = "empleado.web@recuca.com";
    private static final String CLAVE = "R3cuca-Web-2026*";

    private static String tokenAdmin;
    private static String tokenEmpleado;

    /** Un administrador y un empleado con sesión plena, por el camino real. */
    @BeforeAll
    void prepararDosSesiones() {
        crearEmpleado(CEDULA_ADMIN, CORREO_ADMIN, "Admin", "De Prueba");
        crearEmpleado(CEDULA_EMP, CORREO_EMP, "Empleado", "De Prueba");

        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                idDe(CEDULA_ADMIN), CORREO_ADMIN, ContrasenaEnClaro.deTextoDelBorde(CEDULA_ADMIN),
                "respaldo.web@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-web")));
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(idDe(CEDULA_EMP), null));

        tokenAdmin = sesionPlena(CORREO_ADMIN, CEDULA_ADMIN);
        tokenEmpleado = sesionPlena(CORREO_EMP, CEDULA_EMP);
    }

    /**
     * Autentica con la credencial inicial y cambia la contraseña, para salir de la
     * sesión restringida (RN-20). Sin este paso, el guardia de sesión restringida
     * rechazaría todo y las pruebas de rol no probarían el rol sino la restricción.
     */
    private String sesionPlena(String correo, String credencialInicial) {
        autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(credencialInicial), "127.0.0.1"));
        Long id = jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext",
                Long.class, correo);
        cambiar.ejecutar(new CambiarContrasena.Peticion(
                co.recuca.compartido.dominio.CuentaAccesoId.de(id),
                ContrasenaEnClaro.deTextoDelBorde(credencialInicial),
                ContrasenaEnClaro.deTextoDelBorde(CLAVE), null));
        return autenticar.ejecutar(new AutenticarCuenta.Peticion(
                correo, ContrasenaEnClaro.deTextoDelBorde(CLAVE), "127.0.0.1")).token().valor();
    }

    private EmpleadoId idDe(String cedula) {
        return EmpleadoId.de(jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Long.class, cedula));
    }

    private void crearEmpleado(String cedula, String correo, String nombres, String apellidos) {
        jdbc.update("""
                INSERT INTO empleados.cargo (nombre, area_dependencia, estado)
                SELECT 'Cargo de prueba web', 'Pruebas', 'ACTIVO'
                 WHERE NOT EXISTS (SELECT 1 FROM empleados.cargo WHERE nombre = 'Cargo de prueba web'::citext)
                """);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT c.id, 'Turno de prueba web', 1, false FROM empleados.catalogo_parametrico c
                 WHERE c.codigo = 'TURNO'
                   AND NOT EXISTS (SELECT 1 FROM empleados.elemento_catalogo e
                                    WHERE e.catalogo_parametrico_id = c.id
                                      AND e.nombre = 'Turno de prueba web'::citext)
                """);
        jdbc.update("""
                INSERT INTO empleados.empleado (
                  identidad_tipo, identidad_numero, identidad_fecha_expedicion, nombres, apellidos,
                  fecha_nacimiento, correo, celular, cargo_id, turno_elemento_id, salario_base,
                  eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
                  contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
                  genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id, estado_civil_elemento_id,
                  tipo_vivienda_elemento_id, medio_transporte_elemento_id, nivel_escolaridad_elemento_id,
                  ciudad_residencia, personas_a_cargo, es_cabeza_de_familia)
                SELECT 'CC', ?, DATE '2012-03-10', ?, ?, DATE '1992-05-01', ?, '3000000000',
                       (SELECT id FROM empleados.cargo WHERE nombre = 'Cargo de prueba web'::citext),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p
                          ON p.id = e.catalogo_parametrico_id
                         WHERE p.codigo='TURNO' AND e.nombre = 'Turno de prueba web'::citext),
                       1500000, 'Sura','Sura','Porvenir','Comfenalco','O+',
                       'Contacto','3001112233','Padre',
                       cat('GENERO'), cat('ETNIA'), cat('DISCAPACIDAD'), cat('ESTADO_CIVIL'),
                       cat('TIPO_VIVIENDA'), cat('MEDIO_TRANSPORTE'), cat('NIVEL_ESCOLARIDAD'),
                       'Medellín', 0, false
                 WHERE NOT EXISTS (SELECT 1 FROM empleados.empleado WHERE identidad_numero = ?::citext)
                """.replace("cat('GENERO')", sub("GENERO"))
                   .replace("cat('ETNIA')", sub("ETNIA"))
                   .replace("cat('DISCAPACIDAD')", sub("DISCAPACIDAD"))
                   .replace("cat('ESTADO_CIVIL')", sub("ESTADO_CIVIL"))
                   .replace("cat('TIPO_VIVIENDA')", sub("TIPO_VIVIENDA"))
                   .replace("cat('MEDIO_TRANSPORTE')", sub("MEDIO_TRANSPORTE"))
                   .replace("cat('NIVEL_ESCOLARIDAD')", sub("NIVEL_ESCOLARIDAD")),
                cedula, nombres, apellidos, correo, cedula);
    }

    private static String sub(String codigo) {
        return "(SELECT min(e.id) FROM empleados.elemento_catalogo e "
             + "JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id "
             + "WHERE p.codigo = '" + codigo + "')";
    }

    /** Respuesta reducida a lo que estas pruebas comprueban. */
    private record Respuesta(HttpStatusCode estado, String cuerpo,
                             org.springframework.http.HttpHeaders cabeceras) {}

    /**
     * Petición HTTP real contra el puerto donde arrancó la aplicación.
     *
     * <p>{@code RestClient} y no {@code MockMvc}: lo que se está probando es la
     * cadena de filtros de seguridad y el manejador de errores, y con MockMvc
     * habría que montarlos a mano, es decir, probar el montaje de la prueba.</p>
     *
     * <p>{@code onStatus} desactivado: los códigos 4xx no son fallos aquí, son
     * exactamente lo que se comprueba.</p>
     */
    private Respuesta pedir(String metodo, String ruta, String token, Object cuerpo) {
        return pedir(metodo, ruta, token, cuerpo, java.util.Map.of());
    }

    private Respuesta pedir(String metodo, String ruta, String token, Object cuerpo,
                            java.util.Map<String, String> cabeceras) {
        RestClient cliente = RestClient.builder()
                .baseUrl("http://localhost:" + puerto)
                .build();
        RestClient.RequestBodySpec spec = cliente
                .method(org.springframework.http.HttpMethod.valueOf(metodo))
                .uri(ruta);
        if (token != null) {
            spec = spec.header("Authorization", "Bearer " + token);
        }
        for (var e : cabeceras.entrySet()) {
            spec = spec.header(e.getKey(), e.getValue());
        }
        if (cuerpo != null) {
            spec = spec.contentType(MediaType.APPLICATION_JSON);
            spec.body(cuerpo);
        }
        Consumer<Object> nada = x -> {};
        var resultado = spec.exchange((peticion, respuesta) ->
                new Respuesta(respuesta.getStatusCode(),
                        new String(respuesta.getBody().readAllBytes(),
                                java.nio.charset.StandardCharsets.UTF_8),
                        respuesta.getHeaders()), false);
        return resultado;
    }

    // ------------------------------------------------------------------
    // @PreAuthorize
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("sin token, administrar cargos responde 401 y no 200")
    void sinTokenNoSeEntra() {
        var r = pedir("GET", "/api/empleados/cargos", null, null);
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(401));
    }

    @Test @Order(2)
    @DisplayName("RF-USR-03 · un EMPLEADO autenticado NO puede administrar cargos (403)")
    void elEmpleadoNoAdministra() {
        // Esta es la prueba que faltaba: si @EnableMethodSecurity desapareciera,
        // aquí llegaría un 200 y el fallo sería invisible de cualquier otro modo.
        var r = pedir("GET", "/api/empleados/cargos", tokenEmpleado, null);
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(403));
    }

    @Test @Order(3)
    @DisplayName("el acceso denegado queda AUDITADO con quién lo intentó")
    void elAccesoDenegadoSeAudita() {
        Long cuentaDelEmpleado = jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext",
                Long.class, CORREO_EMP);

        Integer asientos = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'ACCESO_NO_AUTORIZADO_RECHAZADO'
                   AND cuenta_acceso_id = ? AND rol_actor = 'EMPLEADO' AND resultado = 'FALLIDO'
                """, Integer.class, cuentaDelEmpleado);

        // El sentido entero de auditar un acceso denegado es saber QUIÉN lo
        // intentó: un asiento que dijera «alguien intentó algo» no sirve de nada.
        assertThat(asientos).isPositive();
    }

    @Test @Order(4)
    @DisplayName("un ADMINISTRADOR sí administra cargos (200)")
    void elAdministradorSiAdministra() {
        var r = pedir("GET", "/api/empleados/cargos", tokenAdmin, null);
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
    }

    @Test @Order(5)
    @DisplayName("los seleccionables SÍ los ve un empleado: los necesita el formulario de CU-007")
    void losSeleccionablesSonParaTodos() {
        var r = pedir("GET", "/api/empleados/cargos/seleccionables", tokenEmpleado, null);
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(200));
    }

    // ------------------------------------------------------------------
    // Contrato HTTP
    // ------------------------------------------------------------------

    @Test @Order(6)
    @DisplayName("CU-131 FE-01 · el nombre duplicado devuelve 409 con el mensaje del caso de uso, no un 500")
    void elDuplicadoDevuelve409ConMensajeUtil() {
        cargos.crear("Cargo repetido web", "Pruebas", ActorDeLaOperacion.SISTEMA);

        var r = pedir("POST", "/api/empleados/cargos", tokenAdmin, Map.of("nombre", "cargo repetido web", "areaDependencia", "Pruebas"));

        // Antes de TraduccionDeRestricciones esto era un 500 «Ocurrió un error
        // inesperado» y el usuario no tenía forma de saber qué había hecho mal.
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(409));
        assertThat(r.cuerpo())
                .contains("Ya existe un cargo con ese nombre")   // el mensaje de CU-131 FE-01
                .contains("uq_cargo_nombre")        // la restricción, para señalar el campo
                .doesNotContain("PSQLException")    // nada de internals al cliente
                .doesNotContain("org.postgresql");
    }

    @Test @Order(7)
    @DisplayName("@Valid · un cargo sin nombre se rechaza con 4xx, no con 500")
    void elCuerpoInvalidoSeRechaza() {
        var r = pedir("POST", "/api/empleados/cargos", tokenAdmin, Map.of("nombre", "  ", "areaDependencia", "Pruebas"));
        assertThat(r.estado().is4xxClientError())
                .as("un campo obligatorio vacío es culpa del cliente, no del servidor")
                .isTrue();
    }

    @Test @Order(8)
    @DisplayName("un identificador mal formado devuelve 400, no 500")
    void identificadorMalFormado() {
        // Depende de que el manejador general no se coma las excepciones de Spring
        // MVC: sin heredar de ResponseEntityExceptionHandler esto era un 500 con
        // traza completa en el log.
        var r = pedir("PUT", "/api/empleados/cargos/abc", tokenAdmin, Map.of("nombre", "X", "areaDependencia", "Y"));
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(400));
    }

    @Test @Order(9)
    @DisplayName("RN-19 · DELETE sobre un cargo devuelve 405, no borra nada")
    void noHayDelete() {
        var r = pedir("DELETE", "/api/empleados/cargos/1", tokenAdmin, null);
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(405));
    }

    @Test @Order(10)
    @DisplayName("un catálogo inexistente devuelve 404 y no filtra nada del esquema")
    void catalogoInexistente() {
        var r = pedir("GET", "/api/empleados/catalogos/INVENTADO/valores", tokenAdmin, null);
        assertThat(r.estado()).isEqualTo(HttpStatusCode.valueOf(404));
        assertThat(r.cuerpo()).doesNotContain("catalogo_parametrico");
    }

    // ------------------------------------------------------------------
    // TLS y proxy inverso (DEC-081)
    // ------------------------------------------------------------------

    @Test @Order(11)
    @DisplayName("DEC-081 · la bitácora guarda la dirección REAL del cliente, no la del proxy")
    void laDireccionDeOrigenEsLaDelCliente() {
        // En producción el TLS lo termina el proxy del proveedor y la aplicación
        // ve siempre la dirección de ese proxy. Sin forward-headers-strategy,
        // TODA la bitácora diría que todo se hizo desde la misma IP —el Anexo H
        // pide la dirección de origen en cada asiento— y, peor, la limitación de
        // tasa por origen de CU-128 FE-05 trataría a toda la empresa como un solo
        // origen: quince solicitudes por hora PARA TODOS.
        String direccionDelCliente = "203.0.113.45";

        pedir("POST", "/api/seguridad/recuperacion", null,
                Map.of("correo", "no.existe.en.absoluto@recuca.com"),
                Map.of("X-Forwarded-For", direccionDelCliente,
                       "X-Forwarded-Proto", "https"));

        Integer conLaDelCliente = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'RECUPERACION_SOLICITADA' AND direccion_origen = ?::inet
                """, Integer.class, direccionDelCliente);

        assertThat(conLaDelCliente)
                .as("si esto es 0, la dirección guardada es la de localhost y en "
                  + "producción sería la del balanceador para todo el mundo")
                .isPositive();
    }

    @Test @Order(12)
    @DisplayName("DEC-081 · la respuesta lleva HSTS cuando la petición llega como https")
    void llevaHsts() {
        // HSTS cierra la ventana del primer salto: a partir de la primera visita
        // el navegador ni intenta el http://. Solo se emite si Spring ve la
        // petición como https, y la ve porque lee X-Forwarded-Proto.
        var r = pedir("GET", "/api/empleados/cargos/seleccionables", tokenEmpleado, null,
                Map.of("X-Forwarded-Proto", "https"));

        assertThat(r.estado().is2xxSuccessful()).isTrue();
        assertThat(r.cabeceras().getFirst("Strict-Transport-Security"))
                .isNotNull()
                .contains("max-age=31536000");
    }
}
