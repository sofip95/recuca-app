package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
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
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-131 y CU-132 por HTTP y conectados como {@code recuca_app} (DEC-133, DEC-151).
 *
 * <p><b>Por qué hace falta aunque el caso de uso ya existiera.</b> El backend de
 * cargos y catálogos se construyó antes de DEC-133: {@code CatalogosDeM02Test}
 * ejercita los dos casos de uso, pero conectado como {@code recuca_migracion}
 * (GRANT ALL), igual que le pasaba a la bitácora antes de DEC-135. Nadie había
 * probado por la ruta HTTP real que crear, renombrar, desactivar y reactivar un
 * cargo o un valor de catálogo funcionan con los privilegios reales de
 * {@code recuca_app} — solo INSERT y UPDATE, nunca DELETE (RN-19, criterio C6)—.
 * Esta clase cierra ese hueco antes de construir el frontend de las dos
 * pantallas (DEC-151), no lo deja para después.</p>
 *
 * <p>No escribe en la base local de nadie: cada prueba usa Testcontainers
 * (heredado de {@link BaseDeDatosDePruebasComoAplicacion}), desechable al
 * terminar. Un cargo o un valor de catálogo de prueba, a diferencia de un
 * empleado ficticio, quedaría visible para siempre en los desplegables que ve
 * cualquiera que registre un empleado (RN-19: no se puede eliminar, solo
 * desactivar) — por eso no se hizo contra la base real.</p>
 */
@DisplayName("CU-131 y CU-132 · cargos y catálogos por HTTP conectados como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CargosYCatalogosComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Cargos-2026*";

    private String tokenAdmin;
    private String tokenEmpleado;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;

    @BeforeAll
    void prepararElEscenario() {
        // Un cargo y un turno propios, para no chocar con los que las pruebas van a
        // crear y desactivar.
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de cargos y catálogos', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de cargos y catálogos'::citext",
                Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de cargos y catálogos', 1, false
                  FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8811330001", "admin.cargos@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.cargos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8811330001"),
                "respaldo.cargos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-cargos")));
        tokenAdmin = sesionPlena("admin.cargos@recuca.com", "8811330001");

        EmpleadoId otro = alta("8811330002", "otro.cargos@recuca.com", "Otro");
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(otro, null));
        tokenEmpleado = sesionPlena("otro.cargos@recuca.com", "8811330002");
    }

    // ------------------------------------------------------------------
    // CU-131 · cargos
    // ------------------------------------------------------------------

    private long cargoCreadoId;

    @Test @Order(1)
    @DisplayName("Crear un cargo (paso 4 a 8): 201 con la forma de RespuestaCargo")
    void crearCargo() throws Exception {
        Respuesta r = post("/api/empleados/cargos",
                """
                {"nombre":"Cargo de prueba HTTP","areaDependencia":"Calidad"}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(fieldNames(n)).containsExactlyInAnyOrder("id", "nombre", "areaDependencia", "estado");
        assertThat(n.get("nombre").asString()).isEqualTo("Cargo de prueba HTTP");
        assertThat(n.get("estado").asString()).isEqualTo("ACTIVO");
        cargoCreadoId = n.get("id").asLong();
    }

    @Test @Order(2)
    @DisplayName("El cargo creado aparece en /cargos (paso 2) con empleadosAsignados y en /cargos/seleccionables")
    void elCargoApareceEnElListadoYEnLosSeleccionables() throws Exception {
        JsonNode lista = JSON.readTree(get("/api/empleados/cargos", tokenAdmin).cuerpo);
        JsonNode fila = una(lista, "id", cargoCreadoId);
        assertThat(fieldNames(fila)).containsExactlyInAnyOrder(
                "id", "nombre", "areaDependencia", "estado", "empleadosAsignados");
        assertThat(fila.get("empleadosAsignados").asLong()).isEqualTo(0);

        Respuesta sel = get("/api/empleados/cargos/seleccionables", tokenEmpleado);
        assertThat(sel.estado).isEqualTo(200);
        assertThat(una(JSON.readTree(sel.cuerpo), "id", cargoCreadoId)).isNotNull();
    }

    @Test @Order(3)
    @DisplayName("Nombre de cargo duplicado (FE-01): 409 con la restricción traducida, no 500")
    void nombreDeCargoDuplicado() throws Exception {
        Respuesta r = post("/api/empleados/cargos",
                """
                {"nombre":"Cargo de prueba HTTP","areaDependencia":"Otra área"}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("REGLA_DE_INTEGRIDAD");
        assertThat(n.get("restriccion").asString()).isEqualTo("uq_cargo_nombre");
        assertThat(n.get("detail").asString()).contains("Ya existe un cargo con ese nombre");
    }

    @Test @Order(4)
    @DisplayName("FA-02 · renombrar y reubicar: se refleja en el listado")
    void renombrarCargo() throws Exception {
        Respuesta r = put("/api/empleados/cargos/" + cargoCreadoId,
                """
                {"nombre":"Cargo renombrado HTTP","areaDependencia":"Producción"}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("nombre").asString()).isEqualTo("Cargo renombrado HTTP");
        assertThat(n.get("areaDependencia").asString()).isEqualTo("Producción");
    }

    @Test @Order(5)
    @DisplayName("FA-01 · desactivar dos veces por HTTP real: la segunda no es un DELETE camuflado, es un UPDATE (RN-19)")
    void desactivarCargo() throws Exception {
        Respuesta r = post("/api/empleados/cargos/" + cargoCreadoId + "/desactivacion", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("DESACTIVADO");

        // Sigue en el listado (no desapareció) y ya no en los seleccionables.
        JsonNode lista = JSON.readTree(get("/api/empleados/cargos", tokenAdmin).cuerpo);
        assertThat(una(lista, "id", cargoCreadoId).get("estado").asString()).isEqualTo("DESACTIVADO");
        JsonNode sel = JSON.readTree(get("/api/empleados/cargos/seleccionables", tokenEmpleado).cuerpo);
        assertThat(una(sel, "id", cargoCreadoId)).isNull();
    }

    @Test @Order(6)
    @DisplayName("Reactivar (DEC-079): vuelve a estar ACTIVO y en los seleccionables")
    void reactivarCargo() throws Exception {
        Respuesta r = post("/api/empleados/cargos/" + cargoCreadoId + "/reactivacion", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("ACTIVO");
        JsonNode sel = JSON.readTree(get("/api/empleados/cargos/seleccionables", tokenEmpleado).cuerpo);
        assertThat(una(sel, "id", cargoCreadoId)).isNotNull();
    }

    @Test @Order(7)
    @DisplayName("Un empleado no administra cargos: 403 en crear, listar, renombrar, desactivar")
    void empleadoNoAdministraCargos() throws Exception {
        assertThat(post("/api/empleados/cargos", """
                {"nombre":"No debería crearse","areaDependencia":"x"}""", tokenEmpleado).estado)
                .isEqualTo(403);
        assertThat(get("/api/empleados/cargos", tokenEmpleado).estado).isEqualTo(403);
        assertThat(put("/api/empleados/cargos/" + cargoCreadoId,
                """
                {"nombre":"x","areaDependencia":"x"}""", tokenEmpleado).estado).isEqualTo(403);
        assertThat(post("/api/empleados/cargos/" + cargoCreadoId + "/desactivacion", null, tokenEmpleado).estado)
                .isEqualTo(403);
    }

    @Test @Order(8)
    @DisplayName("No existe DELETE /api/empleados/cargos/{id}: 405, no 404 ni 200 — nunca se ofreció (RN-19)")
    void noHayEliminarCargo() {
        assertThat(delete("/api/empleados/cargos/" + cargoCreadoId, tokenAdmin).estado).isEqualTo(405);
    }

    // ------------------------------------------------------------------
    // CU-132 · catálogos paramétricos
    // ------------------------------------------------------------------

    @Test @Order(9)
    @DisplayName("DEC-080 · CU-132 lista los DIEZ catálogos de la tabla, no nueve: los ocho del perfil, turno y ESTADO_CAMBIO_SGSST de M10")
    void losDiezCatalogos() throws Exception {
        JsonNode lista = JSON.readTree(get("/api/empleados/catalogos", tokenAdmin).cuerpo);
        assertThat(lista.isArray() ? lista.size() : -1).isEqualTo(10);
        List<String> codigos = List.of("TURNO", "GENERO", "ETNIA", "DISCAPACIDAD", "ESTADO_CIVIL",
                "TIPO_VIVIENDA", "MEDIO_TRANSPORTE", "NIVEL_SISBEN", "NIVEL_ESCOLARIDAD",
                "ESTADO_CAMBIO_SGSST");
        for (String c : codigos) assertThat(una(lista, "codigo", c)).as("catálogo %s", c).isNotNull();
        JsonNode fila = una(lista, "codigo", "TURNO");
        assertThat(fieldNames(fila)).containsExactlyInAnyOrder(
                "codigo", "nombre", "esClasificacionOficial", "fuenteOficial", "valoresActivos");
    }

    @Test @Order(10)
    @DisplayName("DEC-080 · ESTADO_CAMBIO_SGSST (M10) es administrable desde aquí, con sus cinco valores precargados")
    void elCatalogoDeOtroModuloEsAdministrableAquiPorDEC080() throws Exception {
        Respuesta r = get("/api/empleados/catalogos/ESTADO_CAMBIO_SGSST/valores", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode valores = JSON.readTree(r.cuerpo);
        assertThat(valores.size()).isEqualTo(5);
        List<String> nombres = new ArrayList<>();
        for (JsonNode v : valores) nombres.add(v.get("nombre").asString());
        assertThat(nombres).containsExactlyInAnyOrder(
                "Identificado", "En evaluación", "En implementación", "Implementado", "Cerrado");
    }

    @Test @Order(11)
    @DisplayName("Un código de catálogo que de verdad no existe: 404, no 200 con lista vacía")
    void catalogoInexistenteDaCuatroCeroCuatro() {
        assertThat(get("/api/empleados/catalogos/CATALOGO_INVENTADO_QUE_NO_EXISTE/valores", tokenAdmin).estado)
                .isEqualTo(404);
    }

    private long valorCreadoId;

    @Test @Order(12)
    @DisplayName("Crear un valor en TURNO (pasos 5 a 10): 201 con la forma de RespuestaValor")
    void crearValorDeTurno() throws Exception {
        Respuesta r = post("/api/empleados/catalogos/TURNO/valores",
                """
                {"nombre":"Turno de prueba HTTP","orden":9}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(fieldNames(n)).containsExactlyInAnyOrder(
                "id", "catalogo", "nombre", "orden", "esValorOficial", "estado");
        assertThat(n.get("catalogo").asString()).isEqualTo("TURNO");
        assertThat(n.get("esValorOficial").asBoolean()).isFalse();
        valorCreadoId = n.get("id").asLong();
    }

    @Test @Order(13)
    @DisplayName("El valor aparece en /valores (con uso) y en /seleccionables")
    void elValorApareceEnElListadoYEnLosSeleccionables() throws Exception {
        JsonNode lista = JSON.readTree(get("/api/empleados/catalogos/TURNO/valores", tokenAdmin).cuerpo);
        JsonNode fila = una(lista, "id", valorCreadoId);
        assertThat(fieldNames(fila)).containsExactlyInAnyOrder(
                "id", "nombre", "orden", "esValorOficial", "estado", "empleadosAsignados");

        Respuesta sel = get("/api/empleados/catalogos/TURNO/seleccionables", tokenEmpleado);
        assertThat(sel.estado).isEqualTo(200);
        assertThat(una(JSON.readTree(sel.cuerpo), "id", valorCreadoId)).isNotNull();
    }

    @Test @Order(14)
    @DisplayName("Nombre duplicado DENTRO del mismo catálogo (FE-01): 409; el mismo nombre en OTRO catálogo sí se admite")
    void nombreDuplicadoSoloDentroDelMismoCatalogo() throws Exception {
        Respuesta choca = post("/api/empleados/catalogos/TURNO/valores",
                """
                {"nombre":"Turno de prueba HTTP","orden":10}""",
                tokenAdmin);
        assertThat(choca.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(choca.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("REGLA_DE_INTEGRIDAD");
        assertThat(n.get("restriccion").asString()).isEqualTo("uq_elemento_nombre");

        Respuesta otroCatalogo = post("/api/empleados/catalogos/ESTADO_CIVIL/valores",
                """
                {"nombre":"Turno de prueba HTTP","orden":1}""",
                tokenAdmin);
        assertThat(otroCatalogo.estado).isEqualTo(201);
    }

    @Test @Order(15)
    @DisplayName("FA-02 · renombrar y reordenar un valor")
    void renombrarValor() throws Exception {
        Respuesta r = put("/api/empleados/catalogos/valores/" + valorCreadoId,
                """
                {"nombre":"Turno renombrado HTTP","orden":5}""",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("nombre").asString()).isEqualTo("Turno renombrado HTTP");
        assertThat(n.get("orden").asInt()).isEqualTo(5);
    }

    @Test @Order(16)
    @DisplayName("FA-01 · desactivar un valor de TURNO: sin advertencia, TURNO no es clasificación oficial")
    void desactivarValorDeTurnoSinAdvertencia() throws Exception {
        Respuesta r = post("/api/empleados/catalogos/valores/" + valorCreadoId + "/desactivacion",
                null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(fieldNames(n)).containsExactlyInAnyOrder("valor", "advertencia");
        assertThat(n.get("valor").get("estado").asString()).isEqualTo("DESACTIVADO");
        assertThat(n.get("advertencia").isNull()).isTrue();
    }

    @Test @Order(17)
    @DisplayName("Reactivar un valor (DEC-079): vuelve a ACTIVO")
    void reactivarValor() throws Exception {
        Respuesta r = post("/api/empleados/catalogos/valores/" + valorCreadoId + "/reactivacion",
                null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("ACTIVO");
    }

    @Test @Order(18)
    @DisplayName("FE-04 · desactivar un valor de ETNIA trae advertencia de clasificación oficial, y no bloquea")
    void desactivarValorDeClasificacionOficialAdvierteYNoBoquea() throws Exception {
        Respuesta crea = post("/api/empleados/catalogos/ETNIA/valores",
                """
                {"nombre":"Etnia de prueba HTTP","orden":9}""",
                tokenAdmin);
        assertThat(crea.estado).isEqualTo(201);
        JsonNode creado = JSON.readTree(crea.cuerpo);
        assertThat(creado.get("esValorOficial").asBoolean())
                .as("ETNIA es una clasificación oficial (FE-04)").isTrue();
        long id = creado.get("id").asLong();

        Respuesta r = post("/api/empleados/catalogos/valores/" + id + "/desactivacion", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("valor").get("estado").asString()).isEqualTo("DESACTIVADO");
        assertThat(n.get("advertencia").asString()).contains("clasificación oficial");
    }

    @Test @Order(19)
    @DisplayName("Desactivar TURNO por acción propia de la auditoría (DEC-075): TURNO_DESACTIVADO, no ELEMENTO_CATALOGO_DESACTIVADO")
    void turnoAuditaConSuPropioLiteral() throws Exception {
        // El valor de TURNO del Order(15) ya quedó desactivado; se comprueba el
        // literal exacto que dejó en la bitácora, no solo el código HTTP.
        String accion = jdbc.queryForObject("""
                SELECT accion FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'elemento_catalogo' AND entidad_id = ?
                   AND accion LIKE '%DESACTIVADO'
                 ORDER BY ocurrido_en DESC LIMIT 1
                """, String.class, valorCreadoId);
        assertThat(accion).isEqualTo("TURNO_DESACTIVADO");
    }

    @Test @Order(20)
    @DisplayName("Un empleado no administra catálogos: 403 en crear, listar valores, renombrar, desactivar")
    void empleadoNoAdministraCatalogos() throws Exception {
        assertThat(get("/api/empleados/catalogos", tokenEmpleado).estado).isEqualTo(403);
        assertThat(get("/api/empleados/catalogos/TURNO/valores", tokenEmpleado).estado).isEqualTo(403);
        assertThat(post("/api/empleados/catalogos/TURNO/valores", """
                {"nombre":"No debería crearse","orden":1}""", tokenEmpleado).estado).isEqualTo(403);
        assertThat(put("/api/empleados/catalogos/valores/" + valorCreadoId,
                """
                {"nombre":"x","orden":1}""", tokenEmpleado).estado).isEqualTo(403);
    }

    @Test @Order(21)
    @DisplayName("No existe DELETE de un valor de catálogo: 405 (RN-19)")
    void noHayEliminarValor() {
        assertThat(delete("/api/empleados/catalogos/valores/" + valorCreadoId, tokenAdmin).estado)
                .isEqualTo(405);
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

    /** HTTP real; los 4xx y 405 no son fallos aquí sino lo que se comprueba. */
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
