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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-022 a CU-025 por HTTP y conectados como {@code recuca_app} (DEC-133): el
 * ciclo completo de solicitudes de carga de documento.
 *
 * <p>No escribe en la base local de nadie: Testcontainers, desechable al
 * terminar.</p>
 */
@DisplayName("CU-022 a CU-025 · solicitudes de carga por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SolicitudesDeCargaComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro registrarRetiro;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Solicitudes-2026*";

    private String tokenAdmin;
    private String tokenEmpleadoA;
    private String tokenEmpleadoB;
    private long empleadoAId;
    private long empleadoBId;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;
    private long tipoDocumentoId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de solicitudes de carga', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de solicitudes de carga'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de solicitudes de carga', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8844660001", "admin.solicitudes@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.solicitudes@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8844660001"),
                "respaldo.solicitudes@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-solicitudes")));
        tokenAdmin = sesionPlena("admin.solicitudes@recuca.com", "8844660001");

        EmpleadoId a = alta("8844660002", "a.solicitudes@recuca.com", "EmpleadoA");
        empleadoAId = a.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(a, null));
        tokenEmpleadoA = sesionPlena("a.solicitudes@recuca.com", "8844660002");

        EmpleadoId b = alta("8844660003", "b.solicitudes@recuca.com", "EmpleadoB");
        empleadoBId = b.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(b, null));
        tokenEmpleadoB = sesionPlena("b.solicitudes@recuca.com", "8844660003");

        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Certificado de solicitudes HTTP', 'OPCIONAL')");
        tipoDocumentoId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Certificado de solicitudes HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')",
                tipoDocumentoId);
    }

    private long solicitudAId;

    @Test @Order(1)
    @DisplayName("CU-022 · el administrador habilita al empleado A: 201, VIGENTE")
    void generarSolicitud() throws Exception {
        Respuesta r = post("/api/documental/solicitudes-de-carga",
                """
                {"empleadoId":%d,"tipoDocumentoId":%d,"observacion":"Falta el certificado"}"""
                        .formatted(empleadoAId, tipoDocumentoId),
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("VIGENTE");
        assertThat(n.get("origen").asString()).isEqualTo("ADMINISTRADOR");
        assertThat(n.get("empleadoId").asLong()).isEqualTo(empleadoAId);
        solicitudAId = n.get("id").asLong();
    }

    @Test @Order(2)
    @DisplayName("CU-022 FE-01 · ya hay una vigente para ese tipo: 409, ofrece consultarla")
    void solicitudEnCurso() throws Exception {
        Respuesta r = post("/api/documental/solicitudes-de-carga",
                """
                {"empleadoId":%d,"tipoDocumentoId":%d}""".formatted(empleadoAId, tipoDocumentoId),
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("SOLICITUD_DE_CARGA_EN_CURSO");
        assertThat(n.get("solicitudId").asLong()).isEqualTo(solicitudAId);
        assertThat(n.get("accionSugerida").asString()).isEqualTo("CONSULTAR_SOLICITUD");
    }

    @Test @Order(3)
    @DisplayName("El empleado B no puede consultar la solicitud del empleado A: 403")
    void otroEmpleadoNoConsulta() {
        assertThat(get("/api/documental/solicitudes-de-carga/" + solicitudAId, tokenEmpleadoB).estado)
                .isEqualTo(403);
    }

    @Test @Order(4)
    @DisplayName("El empleado A sí consulta la suya (CU-023 pasos 1 y 2): ve el tipo y la observación")
    void elTitularConsultaLaSuya() throws Exception {
        Respuesta r = get("/api/documental/solicitudes-de-carga/" + solicitudAId, tokenEmpleadoA);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tipoDocumentoId").asLong()).isEqualTo(tipoDocumentoId);
        assertThat(n.get("observacion").asString()).isEqualTo("Falta el certificado");
    }

    @Test @Order(5)
    @DisplayName("El empleado B no puede cargar el archivo de la solicitud de A: 403")
    void otroEmpleadoNoCarga() {
        Respuesta r = subirArchivo(solicitudAId, pdf(), tokenEmpleadoB);
        assertThat(r.estado).isEqualTo(403);
    }

    private long documentoDeAId;

    @Test @Order(6)
    @DisplayName("CU-023 · el empleado A carga el documento: 201, la solicitud queda atendida")
    void cargarDocumentoSolicitado() throws Exception {
        Respuesta r = subirArchivo(solicitudAId, pdf(), tokenEmpleadoA);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("versionActual").get("origen").asString()).isEqualTo("EMPLEADO_BAJO_SOLICITUD");
        assertThat(n.get("versionActual").get("formato").asString()).isEqualTo("PDF");
        documentoDeAId = n.get("id").asLong();

        Respuesta solicitudLuego = get("/api/documental/solicitudes-de-carga/" + solicitudAId, tokenEmpleadoA);
        assertThat(JSON.readTree(solicitudLuego.cuerpo).get("estado").asString()).isEqualTo("ATENDIDA");

        Long solicitudGuardadaEnVersion = jdbc.queryForObject("""
                SELECT solicitud_habilitacion_id FROM documental.version_documento
                 WHERE documento_empleado_id = ? AND vigente
                """, Long.class, documentoDeAId);
        assertThat(solicitudGuardadaEnVersion).isEqualTo(solicitudAId);

        // CU-023 paso 1 · "desde su perfil": el empleado A ve su propia solicitud, ya atendida.
        JsonNode propias = JSON.readTree(get("/api/documental/solicitudes-de-carga/propias", tokenEmpleadoA).cuerpo);
        boolean laVeAtendida = false;
        for (JsonNode fila : propias) {
            if (fila.get("id").asLong() == solicitudAId && fila.get("estado").asString().equals("ATENDIDA")) {
                laVeAtendida = true;
            }
        }
        assertThat(laVeAtendida).as("propias() debe incluir la solicitud atendida del empleado A").isTrue();

        // Y el empleado B, que no tiene ninguna todavía, no ve la de A.
        JsonNode propiasDeB = JSON.readTree(get("/api/documental/solicitudes-de-carga/propias", tokenEmpleadoB).cuerpo);
        assertThat(propiasDeB.isArray() ? propiasDeB.size() : -1).isEqualTo(0);
    }

    @Test @Order(7)
    @DisplayName("CU-023 FE-01 · atender una solicitud ya atendida: 409, no vigente")
    void solicitudYaAtendidaNoSeVuelveAAtender() {
        Respuesta r = subirArchivo(solicitudAId, pdf(), tokenEmpleadoA);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("SOLICITUD_NO_VIGENTE");
    }

    private long solicitudBId;

    @Test @Order(8)
    @DisplayName("CU-024 · el empleado B pide autorización para su propio documento: 201, pendiente")
    void iniciarPropia() throws Exception {
        Respuesta r = post("/api/documental/solicitudes-de-carga/propias",
                """
                {"tipoDocumentoId":%d,"motivo":"Tengo el certificado renovado"}""".formatted(tipoDocumentoId),
                tokenEmpleadoB);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("PENDIENTE_DE_APROBACION");
        assertThat(n.get("origen").asString()).isEqualTo("EMPLEADO");
        assertThat(n.get("empleadoId").asLong()).isEqualTo(empleadoBId);
        solicitudBId = n.get("id").asLong();
    }

    @Test @Order(9)
    @DisplayName("CU-024 FE-01 · ya tiene una pendiente sobre el mismo tipo: 409")
    void iniciarPropiaEnCurso() {
        Respuesta r = post("/api/documental/solicitudes-de-carga/propias",
                """
                {"tipoDocumentoId":%d,"motivo":"De nuevo"}""".formatted(tipoDocumentoId),
                tokenEmpleadoB);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("SOLICITUD_DE_CARGA_EN_CURSO");
    }

    @Test @Order(10)
    @DisplayName("Un empleado no ve la bandeja de pendientes ni puede crear en nombre de otro: 403")
    void empleadoNoAdministraSolicitudes() throws Exception {
        assertThat(get("/api/documental/solicitudes-de-carga/pendientes", tokenEmpleadoB).estado).isEqualTo(403);
        assertThat(post("/api/documental/solicitudes-de-carga",
                """
                {"empleadoId":%d,"tipoDocumentoId":%d}""".formatted(empleadoAId, tipoDocumentoId), tokenEmpleadoB)
                .estado).isEqualTo(403);
    }

    @Test @Order(11)
    @DisplayName("CU-025 paso 1 · la bandeja del administrador contiene la del empleado B")
    void bandejaDePendientes() throws Exception {
        JsonNode lista = JSON.readTree(get("/api/documental/solicitudes-de-carga/pendientes", tokenAdmin).cuerpo);
        boolean presente = false;
        for (JsonNode fila : lista) {
            if (fila.get("id").asLong() == solicitudBId) presente = true;
        }
        assertThat(presente).isTrue();
    }

    @Test @Order(12)
    @DisplayName("CU-025 · el administrador aprueba: pasa a vigente y habilita CU-023")
    void aprobar() throws Exception {
        Respuesta r = post("/api/documental/solicitudes-de-carga/" + solicitudBId + "/aprobacion", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("VIGENTE");

        // Y ahora sí puede cargar (CU-023, la vía por CU-024/025).
        Respuesta carga = subirArchivo(solicitudBId, pdf(), tokenEmpleadoB);
        assertThat(carga.estado).isEqualTo(201);
    }

    @Test @Order(13)
    @DisplayName("CU-025 FE-01 · resolver una solicitud que ya no está pendiente: 409")
    void noSePuedeResolverDosVeces() {
        Respuesta r = post("/api/documental/solicitudes-de-carga/" + solicitudBId + "/aprobacion", null, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("SOLICITUD_NO_PENDIENTE");
    }

    private long solicitudParaRechazarId;

    @Test @Order(14)
    @DisplayName("CU-025 · el administrador rechaza, con motivo conservado")
    void rechazar() throws Exception {
        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Otro certificado prueba HTTP', 'OPCIONAL')");
        long otroTipoId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Otro certificado prueba HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')",
                otroTipoId);

        Respuesta creada = post("/api/documental/solicitudes-de-carga/propias",
                """
                {"tipoDocumentoId":%d,"motivo":"Lo tengo"}""".formatted(otroTipoId), tokenEmpleadoB);
        solicitudParaRechazarId = JSON.readTree(creada.cuerpo).get("id").asLong();

        Respuesta r = post("/api/documental/solicitudes-de-carga/" + solicitudParaRechazarId + "/rechazo",
                """
                {"motivo":"El documento no corresponde"}""", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("RECHAZADA");
        assertThat(n.get("motivoResolucion").asString()).isEqualTo("El documento no corresponde");
    }

    @Test @Order(15)
    @DisplayName("No existe DELETE en ninguna ruta del ciclo: 405 (RN-19)")
    void noHayEliminar() {
        assertThat(delete("/api/documental/solicitudes-de-carga/" + solicitudAId, tokenAdmin).estado)
                .isEqualTo(405);
    }

    @Test @Order(16)
    @DisplayName("El ciclo completo queda auditado: creada, atendida, aprobada, rechazada")
    void quedaAuditado() {
        List<String> acciones = jdbc.queryForList("""
                SELECT DISTINCT accion FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'solicitud_habilitacion'
                """, String.class);
        assertThat(acciones).contains("SOLICITUD_CREADA", "SOLICITUD_ATENDIDA", "SOLICITUD_APROBADA", "SOLICITUD_RECHAZADA");

        Map<String, Object> asientoDeCarga = jdbc.queryForMap("""
                SELECT origen_cambio FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'documento_empleado' AND entidad_id = ?
                 ORDER BY ocurrido_en LIMIT 1
                """, documentoDeAId);
        assertThat(asientoDeCarga.get("origen_cambio")).isEqualTo("EMPLEADO_BAJO_SOLICITUD");
    }

    @Test @Order(17)
    @DisplayName("DEC-164 · el ciclo notifica: al empleado habilitado, al administrador pendiente, "
               + "y al empleado el desenlace")
    void elCicloNotifica() {
        // CU-022 (orden 1): el administrador habilitó al empleado A.
        Integer paraA = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion n
                 JOIN seguridad.cuenta_acceso c ON c.id = n.destinatario_cuenta_id
                 WHERE c.empleado_id = ? AND n.tipo = 'SOLICITUD_HABILITACION'
                """, Integer.class, empleadoAId);
        assertThat(paraA).as("CU-022 notifica al empleado habilitado").isEqualTo(1);

        // CU-024 (orden 8 y 14): el empleado B pidió aprobación dos veces.
        Integer paraElAdmin = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion n
                 JOIN seguridad.cuenta_acceso c ON c.id = n.destinatario_cuenta_id
                 WHERE c.identificador_acceso = 'admin.solicitudes@recuca.com'::citext
                   AND n.tipo = 'SOLICITUD_HABILITACION'
                """, Integer.class);
        assertThat(paraElAdmin).as("CU-024 notifica al administrador cada solicitud pendiente").isEqualTo(2);

        // CU-025 (orden 12 aprobar, orden 14 rechazar): dos desenlaces para B.
        Integer paraB = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion n
                 JOIN seguridad.cuenta_acceso c ON c.id = n.destinatario_cuenta_id
                 WHERE c.empleado_id = ? AND n.tipo = 'SOLICITUD_HABILITACION'
                """, Integer.class, empleadoBId);
        assertThat(paraB).as("CU-025 notifica al empleado el desenlace (aprobada y rechazada)").isEqualTo(2);
    }

    @Test @Order(18)
    @DisplayName("DEC-165 · retirar a un empleado con una solicitud de carga en curso la cancela (RN-14)")
    void rn14CancelaSolicitudesDeCargaAlRetirar() throws Exception {
        EmpleadoId c = alta("8844660009", "c.solicitudes@recuca.com", "EmpleadoC");
        crearCuenta.ejecutar(new co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado.Peticion(c, null));
        String tokenC = sesionPlena("c.solicitudes@recuca.com", "8844660009");

        Respuesta creada = post("/api/documental/solicitudes-de-carga/propias",
                """
                {"tipoDocumentoId":%d,"motivo":"Antes de irme"}""".formatted(tipoDocumentoId), tokenC);
        assertThat(creada.estado).isEqualTo(201);
        long solicitudId = JSON.readTree(creada.cuerpo).get("id").asLong();

        registrarRetiro.ejecutar(c, LocalDate.now(), MotivoDeRetiro.RENUNCIA, null, ActorDeLaOperacion.SISTEMA);

        String estado = jdbc.queryForObject(
                "SELECT estado FROM empleados.solicitud_habilitacion WHERE id = ?", String.class, solicitudId);
        assertThat(estado).isEqualTo("CANCELADA_POR_RETIRO");

        Integer auditado = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria "
              + "WHERE accion = 'SOLICITUD_CANCELADA_POR_RETIRO' AND entidad_id = ?", Integer.class, solicitudId);
        assertThat(auditado).isEqualTo(1);
    }

    private long solicitudOtroId;

    @Test @Order(19)
    @DisplayName("CU-022 FA-04 · «Otro»: el administrador pide un documento sin tipo del catálogo, con nombre libre")
    void generarSolicitudOtro() throws Exception {
        Respuesta r = post("/api/documental/solicitudes-de-carga",
                """
                {"empleadoId":%d,"nombreDocumento":"Carta de recomendación HTTP"}""".formatted(empleadoAId),
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("VIGENTE");
        assertThat(n.get("tipoDocumentoId").isNull()).isTrue();
        assertThat(n.get("nombreDocumento").asString()).isEqualTo("Carta de recomendación HTTP");
        solicitudOtroId = n.get("id").asLong();
    }

    @Test @Order(20)
    @DisplayName("CU-023 · «Otro»: el empleado carga el documento, que nace sin tipo y con el nombre de la solicitud")
    void cargarDocumentoSolicitadoOtro() throws Exception {
        Respuesta r = subirArchivo(solicitudOtroId, pdf(), tokenEmpleadoA);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tipoDocumentoId").isNull()).isTrue();
        assertThat(n.get("nombre").asString()).isEqualTo("Carta de recomendación HTTP");

        Respuesta solicitudLuego = get("/api/documental/solicitudes-de-carga/" + solicitudOtroId, tokenEmpleadoA);
        assertThat(JSON.readTree(solicitudLuego.cuerpo).get("estado").asString()).isEqualTo("ATENDIDA");
    }

    @Test @Order(21)
    @DisplayName("CU-022 FA-04 · ni tipo del catálogo ni nombre libre: 409, tipo de documento incoherente")
    void niTipoNiNombreEsRechazado() throws Exception {
        Respuesta r = post("/api/documental/solicitudes-de-carga",
                """
                {"empleadoId":%d}""".formatted(empleadoBId), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("TIPO_DE_DOCUMENTO_INCOHERENTE");
    }

    @Test @Order(22)
    @DisplayName("CU-022 FA-04 · tipo del catálogo Y nombre libre a la vez: 409, no se crea ninguna solicitud")
    void tipoYNombreALaVezEsRechazado() throws Exception {
        Respuesta r = post("/api/documental/solicitudes-de-carga",
                """
                {"empleadoId":%d,"tipoDocumentoId":%d,"nombreDocumento":"Carta especial"}"""
                        .formatted(empleadoBId, tipoDocumentoId), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(codigo(r)).isEqualTo("TIPO_DE_DOCUMENTO_INCOHERENTE");

        // No quedó creada a medias con el tipo del catálogo, descartando en silencio nombreDocumento.
        Integer enCursoDeB = jdbc.queryForObject("""
                SELECT count(*) FROM empleados.solicitud_habilitacion
                 WHERE empleado_id = ? AND tipo_documento_id = ? AND estado = 'VIGENTE'
                """, Integer.class, empleadoBId, tipoDocumentoId);
        assertThat(enCursoDeB).isEqualTo(0);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private static byte[] pdf() {
        return "%PDF-1.4\n%%contenido de prueba%%EOF".getBytes(StandardCharsets.UTF_8);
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

    private Respuesta delete(String ruta, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .delete().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta subirArchivo(long solicitudId, byte[] contenido, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        HttpHeaders cabecerasArchivo = new HttpHeaders();
        cabecerasArchivo.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(contenido) {
            @Override
            public String getFilename() { return "certificado.pdf"; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabecerasArchivo));

        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri("/api/documental/solicitudes-de-carga/{id}/carga", solicitudId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
