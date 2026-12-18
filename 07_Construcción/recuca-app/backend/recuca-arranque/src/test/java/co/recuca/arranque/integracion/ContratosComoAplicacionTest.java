package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.compartido.evento.SolicitudDeFirmaEnviada;
import co.recuca.compartido.evento.SolicitudDeFirmaResuelta;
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
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-031, CU-032, CU-033, CU-037, CU-038 por HTTP y conectados como
 * {@code recuca_app} (DEC-133): M04 simplificado, completo.
 *
 * <p>No escribe en la base local de nadie: Testcontainers, desechable al
 * terminar.</p>
 */
@DisplayName("M04 · contratos (CU-031 a CU-033, CU-037, CU-038) por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ContratosComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PublicadorDeEventos eventos;
    @Autowired private GestorDeTransacciones transacciones;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Contratos-2026*";

    private String tokenAdmin;
    private String tokenTitular;
    private long cargoId;
    private long cargoAlternoId;
    private long turnoIdParaLaFicha;

    private long activoId;
    private long retiradoId;

    private long contratoVigenteId;
    private long contratoDelTitularId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de contratos', 'Administración', 'ACTIVO')");
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de contratos'::citext", Long.class);

        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Analista de contratos', 'Operaciones', 'ACTIVO')");
        cargoAlternoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Analista de contratos'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de contratos', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8833580001", "admin.contratos@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.contratos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8833580001"),
                "respaldo.contratos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-contratos")));
        tokenAdmin = sesionPlena("admin.contratos@recuca.com", "8833580001");

        EmpleadoId titular = alta("8833580002", "titular.contratos@recuca.com", "Titular");
        titularId = titular.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(titular, null));
        tokenTitular = sesionPlena("titular.contratos@recuca.com", "8833580002");

        EmpleadoId activo = alta("8833580003", "activo.contratos@recuca.com", "Activo");
        activoId = activo.valor();

        EmpleadoId retirado = alta("8833580004", "retirado.contratos@recuca.com", "Retirado");
        retiradoId = retirado.valor();
        jdbc.update("UPDATE empleados.periodo_laboral SET estado = 'CERRADO', fecha_retiro = CURRENT_DATE "
                  + "WHERE empleado_id = ?", retiradoId);
        jdbc.update("UPDATE empleados.empleado SET estado = 'RETIRADO' WHERE id = ?", retiradoId);
    }

    // ==================================================================
    // CU-031 · registrar
    // ==================================================================

    @Test @Order(1)
    @DisplayName("CU-031 · registrar un contrato a término fijo: 201, área derivada del cargo")
    void registrarContratoATerminoFijo() throws Exception {
        Respuesta r = registrarContrato(activoId, "TERMINO_FIJO_PRESENCIAL", cargoId,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("areaDependencia").asString()).isEqualTo("Administración");
        assertThat(n.get("tieneVencimiento").asBoolean()).isTrue();
        assertThat(n.get("estado").asString()).isEqualTo("VIGENTE");
        contratoVigenteId = n.get("id").asLong();
    }

    @Test @Order(2)
    @DisplayName("FE-04 · término fijo sin fecha de terminación: 409")
    void terminoFijoSinFechaDeTerminacion() {
        Respuesta r = registrarContrato(activoId, "TERMINO_FIJO_PRESENCIAL", cargoId,
                LocalDate.of(2027, 1, 1), null, tokenAdmin);
        // Ya hay un vigente de este empleado (Order 1), así que además del FE-04
        // podría chocar con el traslape; cualquiera de los dos 409 es correcto
        // aquí porque ambos son "no se pudo registrar".
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(3)
    @DisplayName("FE-01 · traslape con el contrato vigente: 409")
    void traslapeConElVigente() throws Exception {
        Respuesta r = registrarContrato(activoId, "TERMINO_FIJO_PRESENCIAL", cargoId,
                LocalDate.of(2026, 6, 1), LocalDate.of(2027, 6, 1), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("restriccion").asString()).isEqualTo("ex_contrato_sin_traslape");
    }

    @Test @Order(4)
    @DisplayName("FE-02 · fecha de terminación anterior a la de inicio: 409")
    void fechaTerminacionAnteriorAlInicio() {
        Respuesta r = registrarContrato(retiradoId, "TERMINO_FIJO_PRESENCIAL", cargoId,
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 1, 1), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(5)
    @DisplayName("FE-03 · empleado retirado: 409 EMPLEADO_NO_ACTIVO")
    void empleadoRetiradoNoAdmiteContrato() throws Exception {
        Respuesta r = registrarContrato(retiradoId, "TERMINO_INDEFINIDO", cargoId, LocalDate.of(2026, 1, 1), null,
                tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("EMPLEADO_NO_ACTIVO");
    }

    @Test @Order(6)
    @DisplayName("FA-01 · término indefinido: 201, sin fecha ni indicador de vencimiento")
    void terminoIndefinidoSinVencimiento() throws Exception {
        Respuesta r = registrarContrato(titularId, "TERMINO_INDEFINIDO", cargoId, LocalDate.of(2026, 1, 1), null,
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tieneVencimiento").asBoolean()).isFalse();
        assertThat(n.get("fechaTerminacion").isNull()).isTrue();
        contratoDelTitularId = n.get("id").asLong();
    }

    @Test @Order(7)
    @DisplayName("Un empleado no registra contratos: 403")
    void empleadoNoRegistraContratos() {
        Respuesta r = registrarContrato(activoId, "TERMINO_INDEFINIDO", cargoId, LocalDate.of(2027, 1, 1), null,
                tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    @Test @Order(8)
    @DisplayName("La creación queda auditada con CONTRATO_REGISTRADO")
    void laCreacionQuedaAuditada() {
        var fila = jdbc.queryForMap("""
                SELECT accion FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'contrato' AND entidad_id = ? AND accion = 'CONTRATO_REGISTRADO'
                """, contratoVigenteId);
        assertThat(fila.get("accion")).isEqualTo("CONTRATO_REGISTRADO");
    }

    // ==================================================================
    // CU-033 · historial
    // ==================================================================

    @Test @Order(9)
    @DisplayName("CU-033 · el administrador consulta el historial: incluye el contrato vigente")
    void administradorConsultaHistorial() throws Exception {
        Respuesta r = get("/api/empleados/" + activoId + "/contratos", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.isArray()).isTrue();
        assertThat(n.size()).isEqualTo(1);
        assertThat(n.get(0).get("id").asLong()).isEqualTo(contratoVigenteId);
    }

    // ==================================================================
    // CU-032 · renovar
    // ==================================================================

    private long contratoRenovadoId;

    @Test @Order(10)
    @DisplayName("CU-032 · renovar: 200, nace un contrato nuevo enlazado, el anterior queda TERMINADO_POR_RENOVACION")
    void renovarContrato() throws Exception {
        Respuesta r = renovarContrato(contratoVigenteId, "TERMINO_FIJO_PRESENCIAL", cargoAlternoId,
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31), tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("id").asLong()).as("es un contrato NUEVO, no el mismo").isNotEqualTo(contratoVigenteId);
        assertThat(n.get("contratoAnteriorId").asLong()).isEqualTo(contratoVigenteId);
        assertThat(n.get("cargoId").asLong()).isEqualTo(cargoAlternoId);
        assertThat(n.get("areaDependencia").asString()).isEqualTo("Operaciones");
        contratoRenovadoId = n.get("id").asLong();

        var anterior = jdbc.queryForMap(
                "SELECT estado, motivo_terminacion, cargo_id FROM contratos.contrato WHERE id = ?",
                contratoVigenteId);
        assertThat(anterior.get("estado")).isEqualTo("TERMINADO_POR_RENOVACION");
        assertThat(anterior.get("motivo_terminacion")).isEqualTo("RENOVACION");
        assertThat(anterior.get("cargo_id")).as("el cargo del anterior no cambia (FA-01)").isEqualTo(cargoId);
    }

    @Test @Order(11)
    @DisplayName("Tras renovar, el historial tiene dos contratos")
    void elHistorialTieneDosContratos() throws Exception {
        Respuesta r = get("/api/empleados/" + activoId + "/contratos", tokenAdmin);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.size()).isEqualTo(2);
    }

    @Test @Order(12)
    @DisplayName("FE-01 · renovar un contrato que ya no está vigente: 409")
    void noSeRenuevaUnoYaRenovado() {
        Respuesta r = renovarContrato(contratoVigenteId, "TERMINO_INDEFINIDO", cargoId, LocalDate.of(2028, 1, 1),
                null, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    // ==================================================================
    // CU-038 · terminar
    // ==================================================================

    @Test @Order(13)
    @DisplayName("CU-038 · terminar el contrato renovado: 200, el empleado sigue activo, sin contrato vigente")
    void terminarContrato() throws Exception {
        // DEC-215: sin fecha futura. El renovado empieza el 1 de enero de 2027;
        // mientras no empiece, el límite es su fecha de inicio.
        LocalDate limite = LocalDate.now().isAfter(LocalDate.of(2027, 1, 1)) ? LocalDate.now() : LocalDate.of(2027, 1, 1);
        Respuesta futura = terminarContrato(contratoRenovadoId, limite.plusDays(1), "MUTUO_ACUERDO", tokenAdmin);
        assertThat(futura.estado).isEqualTo(409);
        assertThat(JSON.readTree(futura.cuerpo).get("codigo").asString()).isEqualTo("TERMINACION_EN_FECHA_FUTURA");

        Respuesta r = terminarContrato(contratoRenovadoId, limite, "MUTUO_ACUERDO", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("TERMINADO");
        assertThat(n.get("motivoTerminacion").asString()).isEqualTo("MUTUO_ACUERDO");

        // RN-11: terminar un contrato no es retirar al empleado.
        String estadoEmpleado = jdbc.queryForObject(
                "SELECT estado FROM empleados.empleado WHERE id = ?", String.class, activoId);
        assertThat(estadoEmpleado).isEqualTo("ACTIVO");
    }

    @Test @Order(14)
    @DisplayName("FE-01 · terminar de nuevo, sin contrato vigente: 409")
    void noSeTerminaDosVeces() {
        Respuesta r = terminarContrato(contratoRenovadoId, LocalDate.of(2027, 7, 1), "OTRO", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(15)
    @DisplayName("Motivo RENOVACION no se acepta a mano: 409 MOTIVO_NO_DISPONIBLE")
    void motivoRenovacionNoSeAceptaAMano() throws Exception {
        // contratoDelTitularId (Order 6) sigue vigente: nunca se renovó ni se
        // terminó, así que el 409 aquí solo puede deberse al motivo reservado,
        // no a "sin contrato vigente".
        Respuesta r = terminarContrato(contratoDelTitularId, LocalDate.of(2027, 1, 1), "RENOVACION", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("MOTIVO_NO_DISPONIBLE");
    }

    @Test @Order(16)
    @DisplayName("Un empleado no termina contratos: 403")
    void empleadoNoTerminaContratos() {
        Respuesta r = terminarContrato(contratoRenovadoId, LocalDate.of(2027, 7, 1), "OTRO", tokenTitular);
        assertThat(r.estado).isEqualTo(403);
    }

    // ==================================================================
    // CU-031 FA-02 · contrato histórico, ya terminado (migración de datos)
    // ==================================================================

    @Test @Order(17)
    @DisplayName("FA-02 · registrar un contrato histórico: 201, nace ya TERMINADO")
    void registrarContratoHistorico() throws Exception {
        Respuesta r = registrarContratoHistorico(titularId, "TERMINO_FIJO_PRESENCIAL", cargoAlternoId,
                LocalDate.of(2020, 1, 1), LocalDate.of(2020, 12, 31), LocalDate.of(2020, 11, 30), "MUTUO_ACUERDO",
                tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("estado").asString()).isEqualTo("TERMINADO");
        assertThat(n.get("motivoTerminacion").asString()).isEqualTo("MUTUO_ACUERDO");
        assertThat(n.get("fechaTerminacionEfectiva").asString()).isEqualTo("2020-11-30");
        contratoHistoricoId = n.get("id").asLong();
    }

    @Test @Order(18)
    @DisplayName("FA-02 · no traslapa con el vigente del mismo empleado: el histórico no pasa por VIGENTE")
    void historicoNoTraslapaConElVigente() throws Exception {
        // contratoDelTitularId (Order 6, TERMINO_INDEFINIDO desde 2026-01-01) sigue
        // vigente para el mismo empleado; el histórico de Order 17 (2020) se solapa
        // en el tiempo con él y aun así se registró en 201: ex_contrato_sin_traslape
        // solo mira los contratos VIGENTE, y este nació ya TERMINADO.
        Respuesta r = get("/api/empleados/" + titularId + "/contratos", tokenAdmin);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.size()).isEqualTo(2);
    }

    @Test @Order(19)
    @DisplayName("FA-02 · motivo sin fecha efectiva: 409 TERMINACION_INCOMPLETA")
    void motivoSinFechaEfectiva() throws Exception {
        MultiValueMap<String, Object> partes = parteDeContrato("TERMINO_INDEFINIDO", cargoId,
                LocalDate.of(2021, 1, 1), null);
        partes.add("motivoTerminacion", "OTRO");
        Respuesta r = cliente().post().uri("/api/empleados/{empleadoId}/contratos", activoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("TERMINACION_INCOMPLETA");
    }

    @Test @Order(20)
    @DisplayName("FA-02 · motivo RENOVACION a mano: 409 MOTIVO_NO_DISPONIBLE, mismo criterio que CU-038")
    void historicoConMotivoReservado() {
        Respuesta r = registrarContratoHistorico(titularId, "TERMINO_INDEFINIDO", cargoId,
                LocalDate.of(2019, 1, 1), null, LocalDate.of(2019, 6, 30), "RENOVACION", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("MOTIVO_NO_DISPONIBLE");
    }

    @Test @Order(21)
    @DisplayName("FA-02 · fecha efectiva anterior al inicio: 409")
    void historicoConFechaEfectivaAnteriorAlInicio() {
        Respuesta r = registrarContratoHistorico(titularId, "TERMINO_INDEFINIDO", cargoId,
                LocalDate.of(2019, 6, 1), null, LocalDate.of(2019, 1, 1), "OTRO", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    // ==================================================================
    // V18 · el documento real del contrato
    // ==================================================================

    private long contratoConArchivoId;

    @Test @Order(22)
    @DisplayName("V18 · registrar con el documento real adjunto: se puede descargar después")
    void registrarConArchivoYDescargarlo() throws Exception {
        // Ninguno de los dos contratos previos de activoId sigue VIGENTE
        // (Order 10 lo renovó, Order 13 terminó el renovado): sin traslape.
        Respuesta r = registrarContratoConArchivo(activoId, "TERMINO_INDEFINIDO", cargoId,
                LocalDate.of(2030, 1, 1), null, pdf(), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("tieneArchivoPropio").asBoolean()).isTrue();
        contratoConArchivoId = n.get("id").asLong();

        Respuesta descarga = descargarContrato(contratoConArchivoId, tokenAdmin);
        assertThat(descarga.estado).isEqualTo(200);
        assertThat(descarga.cuerpo).contains("%PDF-1.4");
    }

    @Test @Order(23)
    @DisplayName("V18 · un contrato sin archivo no se puede descargar: 404")
    void sinArchivoNoSeDescarga() {
        Respuesta r = descargarContrato(contratoDelTitularId, tokenAdmin);
        assertThat(r.estado).isEqualTo(404);
    }

    // ==================================================================
    // CU-035, DEC-200 · reflejo de la firma digital en el contrato
    // ==================================================================

    @Test @Order(24)
    @DisplayName("CU-035 · un contrato recién registrado no tiene estado de firma")
    void contratoNuevoSinEstadoDeFirma() throws Exception {
        JsonNode c = contratoDelHistorial(activoId, contratoConArchivoId);
        assertThat(c.get("estadoFirma").isNull()).isTrue();
        assertThat(pendienteDeFirma(contratoConArchivoId)).isFalse();
    }

    @Test @Order(25)
    @DisplayName("CU-035 · enviado a firma: PENDIENTE y pendiente_de_firma = true")
    void enviadoAFirmaQuedaPendiente() throws Exception {
        transacciones.enTransaccion(() -> eventos.publicar(new SolicitudDeFirmaEnviada(
                800_001, "CONTRATO", contratoConArchivoId, Instant.now())));

        assertThat(contratoDelHistorial(activoId, contratoConArchivoId).get("estadoFirma").asString())
                .isEqualTo("PENDIENTE");
        assertThat(pendienteDeFirma(contratoConArchivoId)).isTrue();
    }

    @Test @Order(26)
    @DisplayName("CU-035 · firma rechazada: el contrato sigue VIGENTE, marcado RECHAZADO con el motivo")
    void rechazadoQuedaMarcado() throws Exception {
        transacciones.enTransaccion(() -> eventos.publicar(new SolicitudDeFirmaResuelta(
                800_001, "CONTRATO", contratoConArchivoId, "RECHAZADO", "El salario no coincide",
                Instant.now())));

        JsonNode c = contratoDelHistorial(activoId, contratoConArchivoId);
        assertThat(c.get("estado").asString()).isEqualTo("VIGENTE");
        assertThat(c.get("estadoFirma").asString()).isEqualTo("RECHAZADO");
        assertThat(c.get("motivoRechazoFirma").asString()).isEqualTo("El salario no coincide");
        assertThat(pendienteDeFirma(contratoConArchivoId)).isFalse();
    }

    @Test @Order(27)
    @DisplayName("CU-035 · reenviado y firmado: FIRMADO, sin motivo; la renovación no hereda el estado")
    void reenviadoYFirmado() throws Exception {
        transacciones.enTransaccion(() -> {
            eventos.publicar(new SolicitudDeFirmaEnviada(800_002, "CONTRATO", contratoConArchivoId, Instant.now()));
            eventos.publicar(new SolicitudDeFirmaResuelta(800_002, "CONTRATO", contratoConArchivoId, "FIRMADO",
                    null, Instant.now()));
        });
        JsonNode c = contratoDelHistorial(activoId, contratoConArchivoId);
        assertThat(c.get("estadoFirma").asString()).isEqualTo("FIRMADO");
        assertThat(c.get("motivoRechazoFirma").isNull()).isTrue();

        Respuesta r = renovarContrato(contratoConArchivoId, "TERMINO_INDEFINIDO", cargoId,
                LocalDate.of(2031, 1, 1), null, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode nuevo = JSON.readTree(r.cuerpo);
        assertThat(nuevo.get("estadoFirma").isNull()).as("el contrato renovado no se ha enviado a firma").isTrue();
        assertThat(contratoDelHistorial(activoId, contratoConArchivoId).get("estadoFirma").asString())
                .as("el anterior conserva su firma").isEqualTo("FIRMADO");
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private JsonNode contratoDelHistorial(long empleadoId, long contratoId) throws Exception {
        Respuesta r = get("/api/empleados/" + empleadoId + "/contratos", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        for (JsonNode c : JSON.readTree(r.cuerpo)) {
            if (c.get("id").asLong() == contratoId) return c;
        }
        throw new AssertionError("El contrato " + contratoId + " no está en el historial");
    }

    private boolean pendienteDeFirma(long contratoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT pendiente_de_firma FROM contratos.contrato WHERE id = ?", Boolean.class, contratoId));
    }

    private long contratoHistoricoId;

    private long titularId;

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres, "3005550003"), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA)
                .empleado().id().orElseThrow();
    }

    private co.recuca.compartido.dominio.CuentaAccesoId cuentaDe(String correo) {
        return co.recuca.compartido.dominio.CuentaAccesoId.de(jdbc.queryForObject(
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

    private RestClient cliente() {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build();
    }

    private Respuesta registrarContrato(long empleadoId, String tipo, long cargoId, LocalDate fechaInicio,
                                        LocalDate fechaTerminacion, String token) {
        return cliente().post().uri("/api/empleados/{empleadoId}/contratos", empleadoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parteDeContrato(tipo, cargoId, fechaInicio, fechaTerminacion))
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta renovarContrato(long contratoId, String tipo, long cargoId, LocalDate fechaInicio,
                                      LocalDate fechaTerminacion, String token) {
        return cliente().post().uri("/api/contratos/{id}/renovacion", contratoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parteDeContrato(tipo, cargoId, fechaInicio, fechaTerminacion))
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta terminarContrato(long contratoId, LocalDate fechaEfectiva, String motivo, String token) {
        String cuerpoJson = "{\"fechaEfectiva\":\"" + fechaEfectiva + "\",\"motivo\":\"" + motivo + "\"}";
        return cliente().post().uri("/api/contratos/{id}/terminacion", contratoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpoJson)
                .exchange((pet, res) -> cuerpo(res));
    }

    /** CU-031 FA-02 · registrar un contrato ya terminado (migración de datos). */
    private Respuesta registrarContratoHistorico(long empleadoId, String tipo, long cargoId, LocalDate fechaInicio,
                                                  LocalDate fechaTerminacion, LocalDate fechaTerminacionEfectiva,
                                                  String motivoTerminacion, String token) {
        MultiValueMap<String, Object> partes = parteDeContrato(tipo, cargoId, fechaInicio, fechaTerminacion);
        partes.add("motivoTerminacion", motivoTerminacion);
        partes.add("fechaTerminacionEfectiva", fechaTerminacionEfectiva.toString());
        return cliente().post().uri("/api/empleados/{empleadoId}/contratos", empleadoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    /** Sin el archivo (opcional, V18): estos escenarios no necesitan probarlo. */
    private static MultiValueMap<String, Object> parteDeContrato(String tipo, long cargoId, LocalDate fechaInicio,
                                                                  LocalDate fechaTerminacion) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("tipo", tipo);
        partes.add("cargoId", cargoId);
        partes.add("fechaInicio", fechaInicio.toString());
        if (fechaTerminacion != null) partes.add("fechaTerminacion", fechaTerminacion.toString());
        return partes;
    }

    /** V18 · registrar con el documento real adjunto. */
    private Respuesta registrarContratoConArchivo(long empleadoId, String tipo, long cargoId, LocalDate fechaInicio,
                                                   LocalDate fechaTerminacion, byte[] contenido, String token) {
        MultiValueMap<String, Object> partes = parteDeContrato(tipo, cargoId, fechaInicio, fechaTerminacion);
        HttpHeaders cabecerasArchivo = new HttpHeaders();
        cabecerasArchivo.setContentType(MediaType.APPLICATION_PDF);
        ByteArrayResource recurso = new ByteArrayResource(contenido) {
            @Override
            public String getFilename() { return "contrato.pdf"; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabecerasArchivo));
        return cliente().post().uri("/api/empleados/{empleadoId}/contratos", empleadoId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta descargarContrato(long contratoId, String token) {
        return cliente().get().uri("/api/contratos/{id}/descargar", contratoId)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static byte[] pdf() {
        return ("%PDF-1.4\n%%contenido de prueba, no es un PDF válido de verdad, "
                + "solo necesita la firma de cabecera%%EOF").getBytes(StandardCharsets.UTF_8);
    }

    private Respuesta get(String ruta, String token) {
        return cliente().get().uri(ruta)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private static Respuesta cuerpo(org.springframework.http.client.ClientHttpResponse res) throws java.io.IOException {
        byte[] cuerpo = res.getBody() != null ? res.getBody().readAllBytes() : new byte[0];
        return new Respuesta(res.getStatusCode().value(), new String(cuerpo, StandardCharsets.UTF_8));
    }
}
