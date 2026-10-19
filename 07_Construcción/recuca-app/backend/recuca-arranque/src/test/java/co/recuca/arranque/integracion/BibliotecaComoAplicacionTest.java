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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * M11 (CU-107 a CU-110) por HTTP y conectados como {@code recuca_app}
 * (DEC-133).
 *
 * <p>Cubre el ciclo completo de una biblioteca: crear con su carpeta raíz,
 * subcarpetas, subir un archivo, versionarlo (FA-01), descargar una versión
 * puntual, restaurar una antigua (FA-02, sin revertir el historial), mover
 * una carpeta con el rechazo de movimientos cíclicos (FE-02), retirar de la
 * vista y desactivar la biblioteca completa. No cubre FA-03/FA-04 de CU-109
 * (exportar/importar comprimido): no están construidos en esta tanda.</p>
 */
@DisplayName("M11 · biblioteca documental por HTTP conectado como recuca_app")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BibliotecaComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CLAVE = "R3cuca-Biblioteca-2026*";

    private String tokenAdmin;
    private long cargoIdParaLaFicha;
    private long turnoIdParaLaFicha;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de biblioteca', 'Administración', 'ACTIVO')");
        cargoIdParaLaFicha = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de biblioteca'::citext", Long.class);

        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de biblioteca', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoIdParaLaFicha = elementoDe("TURNO");

        EmpleadoId admin = alta("8844660001", "admin.biblioteca@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                admin, "admin.biblioteca@recuca.com", ContrasenaEnClaro.deTextoDelBorde("8844660001"),
                "respaldo.biblioteca@recuca.com", ContrasenaEnClaro.deTextoDelBorde("clave-sellada-biblioteca")));
        tokenAdmin = sesionPlena("admin.biblioteca@recuca.com", "8844660001");
    }

    private long bibliotecaId;
    private long carpetaRaizId;
    private long subcarpetaId;
    private long otraCarpetaId;
    private long archivoId;

    @Test @Order(1)
    @DisplayName("CU-107 paso 7 · crear una biblioteca crea también su carpeta raíz")
    void crearBiblioteca() throws Exception {
        Respuesta r = postJson("/api/biblioteca/bibliotecas",
                """
                {"nombre": "Plan de saneamiento", "descripcion": "Documentos del plan"}
                """, tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("nombre").asString()).isEqualTo("Plan de saneamiento");
        assertThat(n.get("estado").asString()).isEqualTo("ACTIVO");
        assertThat(n.get("carpetaRaizId").asLong()).as("la carpeta raíz nace con la biblioteca").isGreaterThan(0);
        bibliotecaId = n.get("id").asLong();
        carpetaRaizId = n.get("carpetaRaizId").asLong();
    }

    @Test @Order(2)
    @DisplayName("CU-107 FE-01 · nombre duplicado: 409")
    void nombreDuplicado() throws Exception {
        Respuesta r = postJson("/api/biblioteca/bibliotecas",
                """
                {"nombre": "Plan de saneamiento", "descripcion": "Otra"}
                """, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(3)
    @DisplayName("CU-108 pasos 3 a 6 · crear una subcarpeta dentro de la raíz")
    void crearSubcarpeta() throws Exception {
        Respuesta r = postJson("/api/biblioteca/carpetas/" + carpetaRaizId + "/subcarpetas?bibliotecaId=" + bibliotecaId,
                """
                {"nombre": "2026"}
                """, tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("nombre").asString()).isEqualTo("2026");
        assertThat(n.get("carpetaPadreId").asLong()).isEqualTo(carpetaRaizId);
        subcarpetaId = n.get("id").asLong();
    }

    @Test @Order(4)
    @DisplayName("CU-108 FE-01 · nombre duplicado en el mismo padre: 409")
    void nombreDeCarpetaDuplicadoEnElMismoPadre() throws Exception {
        Respuesta r = postJson("/api/biblioteca/carpetas/" + carpetaRaizId + "/subcarpetas?bibliotecaId=" + bibliotecaId,
                """
                {"nombre": "2026"}
                """, tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
    }

    @Test @Order(5)
    @DisplayName("CU-108 paso 2 · el contenido de la raíz lista la subcarpeta")
    void contenidoDeLaRaiz() throws Exception {
        Respuesta r = getJson("/api/biblioteca/carpetas/" + carpetaRaizId, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("subcarpetas")).hasSize(1);
        assertThat(n.get("subcarpetas").get(0).get("nombre").asString()).isEqualTo("2026");
        assertThat(n.get("archivos")).isEmpty();
    }

    @Test @Order(6)
    @DisplayName("CU-109 paso 5 · subir un PDF nuevo a la subcarpeta: versión 1")
    void subirPrimerArchivo() throws Exception {
        Respuesta r = subir(subcarpetaId, "protocolo.pdf", pdf("v1"), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("nombre").asString()).isEqualTo("protocolo.pdf");
        JsonNode version = n.get("version");
        assertThat(version.get("numero").asInt()).isEqualTo(1);
        assertThat(version.get("formato").asString()).isEqualTo("PDF");
        assertThat(version.get("vigente").asBoolean()).isTrue();
        archivoId = n.get("archivoId").asLong();
    }

    @Test @Order(7)
    @DisplayName("CU-109 FA-01 · subir el mismo nombre de nuevo: versión 2, la 1 se conserva")
    void subirNuevaVersion() throws Exception {
        Respuesta r = subir(subcarpetaId, "protocolo.pdf", pdf("v2"), tokenAdmin);
        assertThat(r.estado).isEqualTo(201);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("archivoId").asLong()).as("es el MISMO archivo lógico, no uno nuevo").isEqualTo(archivoId);
        assertThat(n.get("version").get("numero").asInt()).isEqualTo(2);

        Integer vigentes = jdbc.queryForObject(
                "SELECT count(*) FROM biblioteca.version_archivo WHERE archivo_biblioteca_id = ? AND vigente",
                Integer.class, archivoId);
        assertThat(vigentes).isEqualTo(1);
        Integer totales = jdbc.queryForObject(
                "SELECT count(*) FROM biblioteca.version_archivo WHERE archivo_biblioteca_id = ?",
                Integer.class, archivoId);
        assertThat(totales).as("la versión 1 se conserva, no se borra (RN-19)").isEqualTo(2);
    }

    @Test @Order(8)
    @DisplayName("CU-109 FA-02 · descargar la versión vigente: contenido de la v2")
    void descargarVigente() throws Exception {
        byte[] contenido = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri("/api/biblioteca/archivos/{id}/descargar", archivoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .exchange((pet, res) -> res.getBody().readAllBytes());
        assertThat(new String(contenido, StandardCharsets.UTF_8)).contains("v2");
    }

    @Test @Order(9)
    @DisplayName("CU-110 paso 2 · el historial lista las dos versiones, de la más reciente a la más antigua")
    void historialDeVersiones() throws Exception {
        Respuesta r = getJson("/api/biblioteca/archivos/" + archivoId + "/versiones", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n).hasSize(2);
        assertThat(n.get(0).get("numero").asInt()).isEqualTo(2);
        assertThat(n.get(1).get("numero").asInt()).isEqualTo(1);
    }

    @Test @Order(10)
    @DisplayName("CU-110 paso 3 · descargar la versión 1 puntual: contenido de la v1, no el vigente")
    void descargarVersionAntigua() throws Exception {
        byte[] contenido = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri("/api/biblioteca/archivos/{id}/versiones/1/descargar", archivoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .exchange((pet, res) -> res.getBody().readAllBytes());
        assertThat(new String(contenido, StandardCharsets.UTF_8)).contains("v1");
    }

    @Test @Order(11)
    @DisplayName("CU-110 FA-02 · restaurar la versión 1: crea la versión 3, no revierte el historial")
    void restaurarVersionAntigua() throws Exception {
        Respuesta r = post("/api/biblioteca/archivos/" + archivoId + "/versiones/1/restauracion", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        JsonNode n = JSON.readTree(r.cuerpo);
        assertThat(n.get("numero").asInt()).as("INV-VAR-02: inserta, no reactiva la 1").isEqualTo(3);

        Integer totales = jdbc.queryForObject(
                "SELECT count(*) FROM biblioteca.version_archivo WHERE archivo_biblioteca_id = ?",
                Integer.class, archivoId);
        assertThat(totales).isEqualTo(3);

        byte[] contenido = RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri("/api/biblioteca/archivos/{id}/descargar", archivoId)
                .header("Authorization", "Bearer " + tokenAdmin)
                .exchange((pet, res) -> res.getBody().readAllBytes());
        assertThat(new String(contenido, StandardCharsets.UTF_8)).as("la vigente ahora repite el contenido de la v1")
                .contains("v1");
    }

    @Test @Order(12)
    @DisplayName("CU-108 FA-01 · crear una segunda carpeta y mover la subcarpeta dentro de ella, con su archivo")
    void moverCarpetaConContenido() throws Exception {
        Respuesta creada = postJson("/api/biblioteca/carpetas/" + carpetaRaizId + "/subcarpetas?bibliotecaId=" + bibliotecaId,
                """
                {"nombre": "Archivo histórico"}
                """, tokenAdmin);
        otraCarpetaId = JSON.readTree(creada.cuerpo).get("id").asLong();

        Respuesta r = postJson("/api/biblioteca/carpetas/" + subcarpetaId + "/movimiento",
                "{\"carpetaPadreId\": " + otraCarpetaId + "}", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("carpetaPadreId").asLong()).isEqualTo(otraCarpetaId);

        // El archivo sigue siendo consultable: moverla no tocó su contenido.
        Respuesta contenido = getJson("/api/biblioteca/carpetas/" + subcarpetaId, tokenAdmin);
        assertThat(JSON.readTree(contenido.cuerpo).get("archivos")).hasSize(1);
    }

    @Test @Order(13)
    @DisplayName("CU-108 FE-02 · mover una carpeta dentro de sí misma: 409, movimiento cíclico")
    void movimientoCiclicoDentroDeSiMisma() throws Exception {
        Respuesta r = postJson("/api/biblioteca/carpetas/" + subcarpetaId + "/movimiento",
                "{\"carpetaPadreId\": " + subcarpetaId + "}", tokenAdmin);
        assertThat(r.estado).isEqualTo(409);
        assertThat(JSON.readTree(r.cuerpo).get("codigo").asString()).isEqualTo("MOVIMIENTO_CICLICO");
    }

    @Test @Order(14)
    @DisplayName("CU-108 FA-02 · retirar de la vista: el conteo previo coincide y el contenido se conserva")
    void retirarCarpetaDeLaVista() throws Exception {
        Respuesta conteo = getJson("/api/biblioteca/carpetas/" + subcarpetaId + "/conteo-de-archivos", tokenAdmin);
        assertThat(conteo.cuerpo.trim()).isEqualTo("1");

        Respuesta r = post("/api/biblioteca/carpetas/" + subcarpetaId + "/retiro", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("RETIRADO_DE_VISTA");

        // Ya no aparece entre las hijas visibles de "Archivo histórico" (paso normal)...
        Respuesta sinRetiradas = getJson("/api/biblioteca/carpetas/" + otraCarpetaId, tokenAdmin);
        assertThat(JSON.readTree(sinRetiradas.cuerpo).get("subcarpetas")).isEmpty();

        // ...pero CU-110 FA-01 la sigue viendo con incluirRetiradas=true, y su archivo intacto.
        Respuesta conRetiradas = getJson("/api/biblioteca/carpetas/" + otraCarpetaId + "?incluirRetiradas=true", tokenAdmin);
        assertThat(JSON.readTree(conRetiradas.cuerpo).get("subcarpetas")).hasSize(1);
    }

    @Test @Order(15)
    @DisplayName("CU-107 FA-01 · renombrar la biblioteca")
    void renombrarBiblioteca() throws Exception {
        Respuesta r = postJson("/api/biblioteca/bibliotecas/" + bibliotecaId + "/renombrar",
                """
                {"nombre": "Plan de saneamiento 2026"}
                """, tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("nombre").asString()).isEqualTo("Plan de saneamiento 2026");
    }

    @Test @Order(16)
    @DisplayName("CU-107 FA-02 · desactivar: sale del estado ACTIVO, su contenido sigue intacto")
    void desactivarBiblioteca() throws Exception {
        Respuesta r = post("/api/biblioteca/bibliotecas/" + bibliotecaId + "/desactivacion", tokenAdmin);
        assertThat(r.estado).isEqualTo(200);
        assertThat(JSON.readTree(r.cuerpo).get("estado").asString()).isEqualTo("DESACTIVADO");

        Integer archivosIntactos = jdbc.queryForObject(
                "SELECT count(*) FROM biblioteca.archivo_biblioteca WHERE carpeta_biblioteca_id = ?",
                Integer.class, subcarpetaId);
        assertThat(archivosIntactos).as("RN-19: desactivar la biblioteca no toca su contenido").isEqualTo(1);
    }

    @Test @Order(17)
    @DisplayName("La carga del primer archivo quedó auditada con ARCHIVO_CARGADO")
    void laCargaQuedoAuditada() {
        var fila = jdbc.queryForMap("""
                SELECT accion, entidad_tipo FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'archivo_biblioteca' AND entidad_id = ?
                 ORDER BY ocurrido_en LIMIT 1
                """, archivoId);
        assertThat(fila.get("accion")).isEqualTo("ARCHIVO_CARGADO");
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    private static byte[] pdf(String marca) {
        return ("%PDF-1.4\n%%contenido de prueba " + marca + ", solo necesita la firma de cabecera%%EOF")
                .getBytes(StandardCharsets.UTF_8);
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

    private Respuesta getJson(String uri, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .get().uri(uri)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta post(String uri, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri(uri)
                .header("Authorization", "Bearer " + token)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta postJson(String uri, String json, String token) {
        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri(uri)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .exchange((pet, res) -> cuerpo(res));
    }

    private Respuesta subir(long carpetaId, String nombreArchivo, byte[] contenido, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        HttpHeaders cabecerasArchivo = new HttpHeaders();
        cabecerasArchivo.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        ByteArrayResource recurso = new ByteArrayResource(contenido) {
            @Override
            public String getFilename() { return nombreArchivo; }
        };
        partes.add("archivo", new HttpEntity<>(recurso, cabecerasArchivo));

        return RestClient.builder().baseUrl("http://localhost:" + puerto).build()
                .post().uri("/api/biblioteca/carpetas/{carpetaId}/archivos", carpetaId)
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
