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
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * CU-122 paso 7 · al enviar a firma, cada firmante recibe en su bandeja el
 * aviso {@code FIRMA_PENDIENTE} (DEC-205). OpenSign va simulado: el correo de
 * invitación lo envía su adaptador y se verificó en vivo.
 */
@DisplayName("M15 · aviso de firma pendiente en la bandeja del firmante (DEC-205)")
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

    private static final String CLAVE = "R3cuca-Firma-Aviso-2026*";
    private long cargoId;
    private long turnoId;
    private String tokenAdmin;
    private long cuentaFirmante;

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
