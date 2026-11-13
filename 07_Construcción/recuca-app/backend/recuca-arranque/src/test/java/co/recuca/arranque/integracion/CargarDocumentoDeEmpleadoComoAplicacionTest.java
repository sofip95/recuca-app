package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.CuentaAccesoId;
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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-021 por HTTP y conectados como {@code recuca_app} (DEC-133).
 *
 * <p>Cubre en particular dos cosas que solo se ven con los privilegios
 * reales: el {@code UPDATE (vigente)} angosto de V12 sobre {@code
 * version_documento} (FA-01, reemplazo: la versión anterior se marca no
 * vigente sin tocar ninguna otra columna), y la detección de formato por
 * contenido real (Arquitectura.md §6, DEC-030) — esta prueba nunca declara un
 * «formato» en la petición, solo sube bytes con la firma correspondiente.</p>
 *
 * <p>No escribe en la base local de nadie: Testcontainers, desechable al
 * terminar. Los archivos que sube van al filesystem local de la prueba
 * ({@code application-prueba.yml}, carpeta temporal del sistema), no al
 * repositorio ni a la carpeta de desarrollo compartida.</p>
 */
@DisplayName("CU-021 · cargar documento de un empleado por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CargarDocumentoDeEmpleadoComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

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
    private static final String CLAVE = "R3cuca-Documentos-2026*";

    private String tokenAdmin;
    private String tokenEmpleado;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;

    private long empleadoActivoId;
    private long empleadoRetiradoId;

    /** Admite PDF y JPG (no PNG), para probar tanto la carga como el rechazo por tipo. */
    private long tipoPdfJpgId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de documentos', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de documentos'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de documentos', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8833550001", "admin.documentos@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.documentos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8833550001"),
                "respaldo.documentos@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-documentos")));
        tokenAdmin = sesionPlena("admin.documentos@recuca.com", "8833550001");

        EmpleadoId otro = alta("8833550002", "otro.documentos@recuca.com", "Otro");
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(otro, null));
        tokenEmpleado = sesionPlena("otro.documentos@recuca.com", "8833550002");

        EmpleadoId activo = alta("8833550003", "activo.documentos@recuca.com", "Activo");
        empleadoActivoId = activo.valor();

        EmpleadoId retirado = alta("8833550004", "retirado.documentos@recuca.com", "Retirado");
        empleadoRetiradoId = retirado.valor();
        jdbc.update("UPDATE empleados.periodo_laboral SET estado = 'CERRADO', fecha_retiro = CURRENT_DATE "
                  + "WHERE empleado_id = ?", empleadoRetiradoId);
        jdbc.update("UPDATE empleados.empleado SET estado = 'RETIRADO' WHERE id = ?", empleadoRetiradoId);

        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Cédula de ciudadanía prueba HTTP', 'OBLIGATORIO')");
        tipoPdfJpgId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Cédula de ciudadanía prueba HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')",
                tipoPdfJpgId);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'JPG')",
                tipoPdfJpgId);
    }

    private long documentoCreadoId;

    @Test @Order(1)
    @DisplayName("Cargar un PDF (pasos 2 a 9): 201, formato detectado por contenido, versión 1")
    void cargarPrimerDocumento() throws Exception {
        Respuesta r = subir(empleadoActivoId, tipoPdfJpgId, "Cédula escaneada", false, null,
                "cedula.pdf", pdf(), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(fieldNames(n)).containsExactlyInAnyOrder(
                "id", "tipoDocumentoId", "nombre", "tieneVencimiento", "fechaVencimiento", "estado", "versionActual",
                "estadoFirma", "motivoRechazoFirma");
        assertThat(n.get("estadoFirma").isNull()).as("nunca se envió a firma (DEC-200)").isTrue();
        assertThat(n.get("nombre").asString()).isEqualTo("Cédula escaneada");
        assertThat(n.get("estado").asString()).isEqualTo("VIGENTE");
        JsonNode version = n.get("versionActual");
        assertThat(version.get("numero").asInt()).isEqualTo(1);
        assertThat(version.get("formato").asString()).isEqualTo("PDF");
        assertThat(version.get("nombreOriginal").asString()).isEqualTo("cedula.pdf");
        assertThat(version.get("origen").asString()).isEqualTo("ADMINISTRADOR");
        documentoCreadoId = n.get("id").asLong();
    }

    @Test @Order(2)
    @DisplayName("FA-01 · cargar de nuevo el mismo tipo: mismo documento, versión 2, la 1 deja de ser vigente")
    void reemplazarDocumento() throws Exception {
        Respuesta r = subir(empleadoActivoId, tipoPdfJpgId, "Cédula escaneada de nuevo", true,
                LocalDate.now().plusYears(1), "cedula-nueva.jpg", jpg(), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("id").asLong()).as("es el MISMO documento, no uno nuevo").isEqualTo(documentoCreadoId);
        assertThat(n.get("nombre").asString()).isEqualTo("Cédula escaneada de nuevo");
        assertThat(n.get("tieneVencimiento").asBoolean()).isTrue();
        JsonNode version = n.get("versionActual");
        assertThat(version.get("numero").asInt()).isEqualTo(2);
        assertThat(version.get("formato").asString())
                .as("detectado por contenido real: se subió un JPG aunque el nombre diga .jpg, coincide igual")
                .isEqualTo("JPG");

        // Exactamente una versión vigente (INV-DOC-02), comprobado contra la base real.
        Integer vigentes = jdbc.queryForObject(
                "SELECT count(*) FROM documental.version_documento WHERE documento_empleado_id = ? AND vigente",
                Integer.class, documentoCreadoId);
        assertThat(vigentes).isEqualTo(1);
        Integer totales = jdbc.queryForObject(
                "SELECT count(*) FROM documental.version_documento WHERE documento_empleado_id = ?",
                Integer.class, documentoCreadoId);
        assertThat(totales).as("la versión 1 se conserva, no se borra (RN-19)").isEqualTo(2);
    }

    @Test @Order(3)
    @DisplayName("FE-01 · un formato no admitido para el tipo (PNG, el tipo solo admite PDF/JPG): 409, no se guarda nada")
    void formatoNoAdmitidoParaElTipo() throws Exception {
        Respuesta r = subir(empleadoActivoId, tipoPdfJpgId, "Otro documento", false, null,
                "captura.png", png(), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("codigo").asString()).isEqualTo("FORMATO_NO_ADMITIDO");
    }

    @Test @Order(4)
    @DisplayName("Arquitectura.md §6 · contenido que no es ningún formato admitido: 409, aunque el nombre diga .pdf")
    void contenidoNoReconocido() throws Exception {
        Respuesta r = subir(empleadoActivoId, tipoPdfJpgId, "Falso PDF", false, null,
                "disfrazado.pdf", "esto no es un PDF de verdad".getBytes(StandardCharsets.UTF_8), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("FORMATO_NO_RECONOCIDO");
    }

    @Test @Order(5)
    @DisplayName("FE-03 · empleado retirado: 409, no admite cargas")
    void empleadoRetiradoNoAdmiteCargas() throws Exception {
        Respuesta r = subir(empleadoRetiradoId, tipoPdfJpgId, "No debería cargarse", false, null,
                "x.pdf", pdf(), tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("EMPLEADO_NO_ACTIVO");
    }

    @Test @Order(6)
    @DisplayName("Tipo de documento inexistente: 404")
    void tipoDeDocumentoInexistente() throws Exception {
        Respuesta r = subir(empleadoActivoId, 999999L, "x", false, null, "x.pdf", pdf(), tokenAdmin);
        assertThat(r.estado).isEqualTo(404);
    }

    @Test @Order(7)
    @DisplayName("Un empleado no carga documentos de otros: 403")
    void empleadoNoCargaDocumentos() throws Exception {
        Respuesta r = subir(empleadoActivoId, tipoPdfJpgId, "x", false, null, "x.pdf", pdf(), tokenEmpleado);
        assertThat(r.estado).isEqualTo(403);
    }

    @Test @Order(8)
    @DisplayName("Un DOCX real (ZIP con word/) se reconoce como DOCX por contenido, no por extensión")
    void docxSeDetectaPorContenido() throws Exception {
        jdbc.update("INSERT INTO documental.tipo_documento (nombre, obligatoriedad) "
                  + "VALUES ('Carta laboral prueba HTTP', 'OPCIONAL')");
        long tipoDocxId = jdbc.queryForObject(
                "SELECT id FROM documental.tipo_documento WHERE nombre = 'Carta laboral prueba HTTP'::citext",
                Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'DOCX')",
                tipoDocxId);

        Respuesta r = subir(empleadoActivoId, tipoDocxId, "Carta", false, null, "carta.docx", docx(), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        assertThat(JSON.readTree(r.cuerpo).get("versionActual").get("formato").asString()).isEqualTo("DOCX");
    }

    @Test @Order(9)
    @DisplayName("La carga queda auditada con DOCUMENTO_CARGADO, entidad documento_empleado y el periodo laboral")
    void laCargaQuedaAuditada() {
        var fila = jdbc.queryForMap("""
                SELECT accion, entidad_tipo, periodo_laboral_id FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'documento_empleado' AND entidad_id = ?
                 ORDER BY ocurrido_en LIMIT 1
                """, documentoCreadoId);
        assertThat(fila.get("accion")).isEqualTo("DOCUMENTO_CARGADO");
        assertThat(fila.get("periodo_laboral_id")).isNotNull();
    }

    // ==================================================================
    // DEC-200 · reflejo de la firma digital en el documento de la ficha
    // ==================================================================

    @Test @Order(10)
    @DisplayName("DEC-200 · enviado a firma: la ficha lo muestra PENDIENTE")
    void enviadoAFirmaQuedaPendiente() throws Exception {
        transacciones.enTransaccion(() -> eventos.publicar(new SolicitudDeFirmaEnviada(
                900_001, "DOCUMENTO_EMPLEADO", documentoCreadoId, Instant.now())));

        JsonNode doc = documentoDeLaFicha(documentoCreadoId);
        assertThat(doc.get("estadoFirma").asString()).isEqualTo("PENDIENTE");
        assertThat(doc.get("motivoRechazoFirma").isNull()).isTrue();
    }

    @Test @Order(11)
    @DisplayName("DEC-200 · firma rechazada: sigue VIGENTE, marcada RECHAZADO con el motivo")
    void rechazadoQuedaMarcadoYVigente() throws Exception {
        transacciones.enTransaccion(() -> eventos.publicar(new SolicitudDeFirmaResuelta(
                900_001, "DOCUMENTO_EMPLEADO", documentoCreadoId, "RECHAZADO", "No es mi documento",
                Instant.now())));

        JsonNode doc = documentoDeLaFicha(documentoCreadoId);
        assertThat(doc.get("estado").asString()).as("el rechazo no lo retira de la vista").isEqualTo("VIGENTE");
        assertThat(doc.get("estadoFirma").asString()).isEqualTo("RECHAZADO");
        assertThat(doc.get("motivoRechazoFirma").asString()).isEqualTo("No es mi documento");
    }

    @Test @Order(12)
    @DisplayName("DEC-200 · una versión nueva del mismo tipo borra el estado de firma del archivo anterior")
    void versionNuevaBorraElEstadoDeFirma() throws Exception {
        Respuesta r = subir(empleadoActivoId, tipoPdfJpgId, "Cédula corregida", false, null,
                "cedula-3.pdf", pdf(), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("id").asLong()).isEqualTo(documentoCreadoId);
        assertThat(n.get("estadoFirma").isNull()).isTrue();
        assertThat(n.get("motivoRechazoFirma").isNull()).isTrue();
    }

    @Test @Order(13)
    @DisplayName("DEC-200 · firmado y cancelado se reflejan; un documento que no existe no rompe la firma")
    void firmadoCanceladoYDocumentoInexistente() throws Exception {
        transacciones.enTransaccion(() -> {
            eventos.publicar(new SolicitudDeFirmaEnviada(900_002, "DOCUMENTO_EMPLEADO", documentoCreadoId,
                    Instant.now()));
            eventos.publicar(new SolicitudDeFirmaResuelta(900_002, "DOCUMENTO_EMPLEADO", documentoCreadoId,
                    "FIRMADO", null, Instant.now()));
        });
        assertThat(documentoDeLaFicha(documentoCreadoId).get("estadoFirma").asString()).isEqualTo("FIRMADO");

        transacciones.enTransaccion(() -> eventos.publicar(new SolicitudDeFirmaResuelta(
                900_003, "DOCUMENTO_EMPLEADO", documentoCreadoId, "CANCELADA_POR_RETIRO", null, Instant.now())));
        assertThat(documentoDeLaFicha(documentoCreadoId).get("estadoFirma").asString()).isEqualTo("CANCELADA");

        // El suscriptor captura y registra: publicar sobre un id inexistente no lanza.
        transacciones.enTransaccion(() -> eventos.publicar(new SolicitudDeFirmaResuelta(
                900_004, "DOCUMENTO_EMPLEADO", 999_999_999L, "RECHAZADO", "x", Instant.now())));
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private JsonNode documentoDeLaFicha(long documentoId) throws Exception {
        Respuesta r = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri("/api/documental/empleados/{empleadoId}/documentos", empleadoActivoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .exchange((pet, res) -> cuerpo(res));
        assertThat(r.estado).isEqualTo(200);
        for (JsonNode d : JSON.readTree(r.cuerpo)) {
            if (d.get("id").asLong() == documentoId) return d;
        }
        throw new AssertionError("El documento " + documentoId + " no está en la ficha");
    }

    private static byte[] pdf() {
        return ("%PDF-1.4\n%%contenido de prueba, no es un PDF válido de verdad, "
                + "solo necesita la firma de cabecera%%EOF").getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] jpg() {
        byte[] firma = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        byte[] relleno = "contenido de prueba".getBytes(StandardCharsets.UTF_8);
        byte[] todo = new byte[firma.length + relleno.length];
        System.arraycopy(firma, 0, todo, 0, firma.length);
        System.arraycopy(relleno, 0, todo, firma.length, relleno.length);
        return todo;
    }

    private static byte[] png() {
        return new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0};
    }

    /** Un ZIP mínimo con una entrada dentro de {@code word/}, que es lo que distingue un DOCX de un XLSX. */
    private static byte[] docx() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<document/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    private static List<String> fieldNames(JsonNode nodo) {
        return nodo.propertyNames().stream().toList();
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

    private Respuesta subir(long empleadoId, long tipoDocumentoId, String nombre, boolean tieneVencimiento,
                            LocalDate fechaVencimiento, String nombreArchivo, byte[] contenido, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("tipoDocumentoId", String.valueOf(tipoDocumentoId));
        partes.add("nombre", nombre);
        partes.add("tieneVencimiento", String.valueOf(tieneVencimiento));
        if (fechaVencimiento != null) partes.add("fechaVencimiento", fechaVencimiento.toString());
        HttpHeaders cabecerasArchivo = new HttpHeaders();
        cabecerasArchivo.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(contenido) {
            @Override
            public String getFilename() { return nombreArchivo; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabecerasArchivo));

        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri("/api/documental/empleados/{empleadoId}/documentos", empleadoId)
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
