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
import co.recuca.firma.aplicacion.casodeuso.ActualizarEstadoDeSolicitudesDeFirma;
import co.recuca.firma.aplicacion.puerto.ProveedorDeFirmaDigital;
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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * CU-122 paso 7 · al enviar a firma, cada firmante recibe en su bandeja el
 * aviso {@code FIRMA_PENDIENTE} (DEC-205). OpenSign va simulado: el correo de
 * invitación lo envía su adaptador y se verificó en vivo.
 *
 * <p>DEC-206 · al completarse la firma, el sondeo guarda la copia propia del
 * PDF firmado; si el documento es del catálogo, queda además como versión
 * nueva en la ficha, sin perder la marca de firmado.</p>
 */
@DisplayName("M15 · aviso de firma pendiente (DEC-205) y copia del PDF firmado (DEC-206)")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AvisoDeFirmaPendienteComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @LocalServerPort private int puerto;
    @Autowired private RegistrarEmpleado registrar;
    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private ProveedorDeFirmaDigital proveedor;
    @Autowired private ActualizarEstadoDeSolicitudesDeFirma sondeo;

    private static final String CLAVE = "R3cuca-Firma-Aviso-2026*";
    private long cargoId;
    private long turnoId;
    private String tokenAdmin;
    private long cuentaFirmante;
    private long empleadoFirmante;

    @BeforeAll
    void escenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) VALUES ('Firmante M15', 'Planta', 'ACTIVO')");
        cargoId = jdbc.queryForObject("SELECT id FROM empleados.cargo WHERE nombre = 'Firmante M15'::citext", Long.class);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno M15', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        turnoId = elementoDe("TURNO");
        EmpleadoId admin = alta("8899770001", "admin.m15@recuca.com", "Admin");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(admin, "admin.m15@recuca.com",
                ContrasenaEnClaro.deTextoDelBorde("8899770001"), "respaldo.m15@recuca.com",
                ContrasenaEnClaro.deTextoDelBorde("clave-sellada-m15")));
        tokenAdmin = sesionPlena("admin.m15@recuca.com", "8899770001");
        EmpleadoId firmante = alta("8899770002", "firmante.m15@recuca.com", "Fabio");
        empleadoFirmante = firmante.valor();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(firmante, null));
        cuentaFirmante = cuentaDe("firmante.m15@recuca.com").valor();
    }

    @Test
    @DisplayName("enviar a firma deja FIRMA_PENDIENTE en la bandeja de cada firmante")
    void avisoEnLaBandeja() {
        when(proveedor.enviarAFirma(any(), anyList(), anyBoolean())).thenReturn("doc-prueba-1");

        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        HttpHeaders cab = new HttpHeaders();
        cab.setContentType(MediaType.APPLICATION_PDF);
        partes.add("archivo", new HttpEntity<>(new ByteArrayResource("%PDF-1.4\n% aviso\n".getBytes(StandardCharsets.US_ASCII)) {
            @Override
            public String getFilename() { return "acuerdo.pdf"; }
        }, cab));
        partes.add("documentoTipo", "AD_HOC");
        partes.add("nombreDocumento", "Acuerdo de confidencialidad");
        partes.add("firmantes", String.valueOf(cuentaFirmante));
        int estado = RestClient.builder().baseUrl("http://localhost:" + puerto).build().post()
                .uri("/api/firma/solicitudes").header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(partes)
                .exchange((pet, res) -> res.getStatusCode().value());
        assertThat(estado).isEqualTo(201);

        Integer avisos = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion
                 WHERE tipo = 'FIRMA_PENDIENTE' AND destinatario_cuenta_id = ?
                   AND titulo LIKE '%Acuerdo de confidencialidad%'""", Integer.class, cuentaFirmante);
        assertThat(avisos).isEqualTo(1);

        // DEC-213 · «Mis firmas» muestra el estado, no un enlace para firmar.
        assertThat(jdbc.queryForObject("""
                SELECT descripcion FROM notificaciones.notificacion
                 WHERE tipo = 'FIRMA_PENDIENTE' AND destinatario_cuenta_id = ?
                   AND titulo LIKE '%Acuerdo de confidencialidad%'""", String.class, cuentaFirmante))
                .endsWith("En «Mis firmas» puede consultar el estado.");
    }

    @Test
    @DisplayName("al firmarse, Recuca guarda el PDF firmado y lo deja como versión nueva en la ficha")
    void copiaDelDocumentoFirmado() {
        long tipoId = jdbc.queryForObject("""
                INSERT INTO documental.tipo_documento (nombre, obligatoriedad) VALUES ('Acuerdo firmado M15', 'OPCIONAL')
                RETURNING id""", Long.class);
        jdbc.update("INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato) VALUES (?, 'PDF')", tipoId);
        when(proveedor.enviarAFirma(any(), anyList(), anyBoolean())).thenReturn("doc-catalogo-1");
        byte[] original = "%PDF-1.4\n% original sin firma\n".getBytes(StandardCharsets.US_ASCII);
        byte[] firmado = "%PDF-1.4\n% firmado por Fabio\n".getBytes(StandardCharsets.US_ASCII);

        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        HttpHeaders cab = new HttpHeaders();
        cab.setContentType(MediaType.APPLICATION_PDF);
        partes.add("archivo", new HttpEntity<>(new ByteArrayResource(original) {
            @Override
            public String getFilename() { return "acuerdo-catalogo.pdf"; }
        }, cab));
        partes.add("tipoDocumentoId", String.valueOf(tipoId));
        partes.add("empleadoId", String.valueOf(empleadoFirmante));
        partes.add("firmantes", String.valueOf(cuentaFirmante));
        RestClient http = RestClient.builder().baseUrl("http://localhost:" + puerto).build();
        Map<?, ?> enviada = http.post().uri("/api/firma/solicitudes").header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(partes).retrieve().body(Map.class);
        long solicitudId = ((Number) enviada.get("id")).longValue();
        long documentoId = ((Number) enviada.get("documentoId")).longValue();

        when(proveedor.consultarEstado(eq("doc-catalogo-1"))).thenReturn(
                new ProveedorDeFirmaDigital.EstadoExternoDeSolicitud(true, null, List.of(
                        new ProveedorDeFirmaDigital.EvidenciaExterna("firmante.m15@recuca.com", true, false,
                                Instant.parse("2026-11-26T18:42:58Z"), "Fabio Prueba", null, "{}", null))));
        when(proveedor.descargarDocumentoFirmado(eq("doc-catalogo-1"))).thenReturn(Optional.of(firmado));
        sondeo.ejecutar();

        Map<String, Object> fila = jdbc.queryForMap(
                "SELECT estado, archivo_firmado_nombre_original, archivo_firmado_formato FROM firma.solicitud_firma WHERE id = ?",
                solicitudId);
        assertThat(fila.get("estado")).isEqualTo("FIRMADO");
        assertThat(fila.get("archivo_firmado_nombre_original")).isEqualTo("acuerdo-catalogo-firmado.pdf");
        assertThat(fila.get("archivo_firmado_formato")).isEqualTo("PDF");

        Map<?, ?> evidencia = http.get().uri("/api/firma/solicitudes/" + solicitudId)
                .header("Authorization", "Bearer " + tokenAdmin).retrieve().body(Map.class);
        assertThat(evidencia.get("tieneArchivoFirmado")).isEqualTo(true);
        assertThat(descargar(http, solicitudId, "")).isEqualTo(firmado);
        assertThat(descargar(http, solicitudId, "?copia=firmada")).isEqualTo(firmado);
        assertThat(descargar(http, solicitudId, "?copia=original")).isEqualTo(original);

        List<Map<String, Object>> versiones = jdbc.queryForList(
                "SELECT numero, origen, vigente, archivo_nombre_original FROM documental.version_documento "
                + "WHERE documento_empleado_id = ? ORDER BY numero", documentoId);
        assertThat(versiones).hasSize(2);
        assertThat(versiones.get(1)).containsEntry("origen", "FIRMA_DIGITAL").containsEntry("vigente", true)
                .containsEntry("archivo_nombre_original", "acuerdo-catalogo-firmado.pdf");
        assertThat(versiones.get(0)).containsEntry("vigente", false);
        assertThat(jdbc.queryForObject("SELECT estado_firma FROM documental.documento_empleado WHERE id = ?",
                String.class, documentoId)).isEqualTo("FIRMADO");

        // Una segunda vuelta del sondeo no repite nada.
        sondeo.ejecutar();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM documental.version_documento WHERE documento_empleado_id = ?",
                Integer.class, documentoId)).isEqualTo(2);
    }

    private byte[] descargar(RestClient http, long solicitudId, String consulta) {
        return http.get().uri("/api/firma/solicitudes/" + solicitudId + "/descargar" + consulta)
                .header("Authorization", "Bearer " + tokenAdmin).retrieve().body(byte[].class);
    }

    private EmpleadoId alta(String cedula, String correo, String nombres) {
        return registrar.ejecutar(new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres), LocalDate.of(2026, 1, 15), ActorDeLaOperacion.SISTEMA).empleado().id().orElseThrow();
    }

    private CuentaAccesoId cuentaDe(String correo) {
        return CuentaAccesoId.de(jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext", Long.class, correo));
    }

    private String sesionPlena(String correo, String inicial) {
        autenticar.ejecutar(new AutenticarCuenta.Peticion(correo, ContrasenaEnClaro.deTextoDelBorde(inicial), "127.0.0.1"));
        cambiar.ejecutar(new CambiarContrasena.Peticion(cuentaDe(correo), ContrasenaEnClaro.deTextoDelBorde(inicial),
                ContrasenaEnClaro.deTextoDelBorde(CLAVE), null));
        return autenticar.ejecutar(new AutenticarCuenta.Peticion(correo, ContrasenaEnClaro.deTextoDelBorde(CLAVE),
                "127.0.0.1")).token().valor();
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = ?
                """, Long.class, codigo);
    }

    private DatosDeLaFicha ficha(String correo, String nombres) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Prueba", LocalDate.of(1991, 3, 20), correo, "3005550000"),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Contacto Prueba", "3004449999", "Madre"),
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoId), new BigDecimal("2100000"), "Sura",
                        "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(ElementoId.de(elementoDe("GENERO")), ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")), ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")), ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")), null, "Envigado", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }
}
