package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebasComoAplicacion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.ActualizarDatosPropios;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.GenerarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.IniciarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.ResolverSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.EstadoDeSolicitud;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * DEC-132, conectada como {@code recuca_app} de verdad —no como
 * {@code recuca_migracion}—, que es lo único capaz de haber atrapado el bug.
 *
 * <p>Las tres vías que antes devolvían 500 —aprobar, rechazar y atender con
 * cambios— pasan todas por {@code SolicitudAdaptador.guardar()} sobre una
 * solicitud YA EXISTENTE. Si el guardado volviera a reasignar
 * {@code camposIds} sin necesidad, Hibernate emitiría un
 * {@code DELETE FROM solicitud_campo}, privilegio que {@code recuca_app} no
 * tiene (RN-19/criterio C6), y la prueba fallaría con el mismo permiso
 * denegado que se vio en vivo el 18 de septiembre.</p>
 *
 * <p>Además de que la operación no lance, se comprueba que las filas de
 * {@code solicitud_campo} conservan su {@code ctid}: la misma verificación
 * de identidad de fila que se hizo a mano contra el backend real, aquí
 * automatizada.</p>
 */
@DisplayName("DEC-132 · guardar() de solicitudes conectado como recuca_app")
class SolicitudesComoAplicacionTest extends BaseDeDatosDePruebasComoAplicacion {

    @Autowired private RegistrarEmpleado registrar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private GenerarSolicitudDeActualizacion generar;
    @Autowired private IniciarSolicitudDeActualizacion iniciar;
    @Autowired private ResolverSolicitudDeActualizacion resolver;
    @Autowired private ActualizarDatosPropios actualizar;
    @Autowired private JdbcTemplate jdbc;

    private static final ActorDeLaOperacion ADMIN =
            ActorDeLaOperacion.de(null, "ADMINISTRADOR", false);
    private static final ActorDeLaOperacion EMPLEADO =
            ActorDeLaOperacion.de(null, "EMPLEADO", false);

    private long cargoId;
    private long turnoId;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Operario recuca_app', 'Producción', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno recuca_app', 1, false
                  FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Operario recuca_app'::citext", Long.class);
        turnoId = elementoDe("TURNO");
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }

    private EmpleadoId empleadoConCuenta(String cedula, String correo, String nombres) {
        EmpleadoId id = registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1)),
                ficha(correo, nombres), LocalDate.of(2026, 3, 1), ADMIN)
                .empleado().id().orElseThrow();
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(id, null));
        return id;
    }

    private DatosDeLaFicha ficha(String correo, String nombres) {
        return ficha(correo, nombres, "3005550000");
    }

    private DatosDeLaFicha ficha(String correo, String nombres, String celular) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Vargas", LocalDate.of(1992, 7, 3), correo, celular),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.O_POSITIVO, "Ana Vargas",
                        "3004441111", "Madre"),
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoId),
                        new BigDecimal("1800000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")),
                        ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")),
                        ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")),
                        ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")),
                        null, "Medellín", null, 1, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private List<String> ctidsDe(long solicitudId) {
        return jdbc.queryForList(
                "SELECT ctid::text FROM empleados.solicitud_campo WHERE solicitud_habilitacion_id = ? ORDER BY ctid",
                String.class, solicitudId);
    }

    @Test
    @DisplayName("Aprobar no reasigna campos: mismas filas, mismo ctid")
    void aprobarConservaLasFilas() {
        EmpleadoId empleado = empleadoConCuenta("9922330011", "aprobar.app@recuca.com", "Aprobar");
        SolicitudDeActualizacion pendiente = iniciar.ejecutar(empleado, List.of("profesion"),
                "Terminé mi tecnología", EMPLEADO);
        List<String> antes = ctidsDe(pendiente.id().orElseThrow().valor());

        SolicitudDeActualizacion aprobada = resolver.aprobar(pendiente.id().orElseThrow(), ADMIN);

        assertThat(aprobada.estado()).isEqualTo(EstadoDeSolicitud.VIGENTE);
        assertThat(ctidsDe(pendiente.id().orElseThrow().valor())).isEqualTo(antes);
    }

    @Test
    @DisplayName("Rechazar no reasigna campos: mismas filas, mismo ctid")
    void rechazarConservaLasFilas() {
        EmpleadoId empleado = empleadoConCuenta("9922330022", "rechazar.app@recuca.com", "Rechazar");
        SolicitudDeActualizacion pendiente = iniciar.ejecutar(empleado, List.of("hobby"),
                "Quiero corregirlo", EMPLEADO);
        List<String> antes = ctidsDe(pendiente.id().orElseThrow().valor());

        SolicitudDeActualizacion rechazada = resolver.rechazar(pendiente.id().orElseThrow(),
                "El dato ya figura correcto", ADMIN);

        assertThat(rechazada.estado()).isEqualTo(EstadoDeSolicitud.RECHAZADA);
        assertThat(ctidsDe(pendiente.id().orElseThrow().valor())).isEqualTo(antes);
    }

    @Test
    @DisplayName("DEC-164 · iniciar notifica al administrador y resolver notifica al empleado")
    void elCicloDeSolicitudesNotifica() {
        EmpleadoId admin = empleadoConCuenta("9922330044", "admin.notifica@recuca.com", "Admin");
        jdbc.update("UPDATE seguridad.cuenta_acceso SET rol = 'ADMINISTRADOR' WHERE empleado_id = ?",
                admin.valor());
        EmpleadoId empleado = empleadoConCuenta("9922330055", "empleado.notifica@recuca.com", "Empleado");

        SolicitudDeActualizacion pendiente = iniciar.ejecutar(empleado, List.of("profesion"),
                "Terminé mi tecnología", EMPLEADO);

        Integer paraElAdmin = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion n
                 JOIN seguridad.cuenta_acceso c ON c.id = n.destinatario_cuenta_id
                 WHERE c.empleado_id = ? AND n.tipo = 'SOLICITUD_HABILITACION'
                """, Integer.class, admin.valor());
        assertThat(paraElAdmin).as("CU-012 notifica al administrador que hay una solicitud pendiente").isEqualTo(1);

        resolver.aprobar(pendiente.id().orElseThrow(), ADMIN);

        Integer paraElEmpleado = jdbc.queryForObject("""
                SELECT count(*) FROM notificaciones.notificacion n
                 JOIN seguridad.cuenta_acceso c ON c.id = n.destinatario_cuenta_id
                 WHERE c.empleado_id = ? AND n.tipo = 'SOLICITUD_HABILITACION'
                """, Integer.class, empleado.valor());
        assertThat(paraElEmpleado).as("CU-013 notifica al empleado el desenlace").isEqualTo(1);
    }

    @Test
    @DisplayName("Atender con cambios no reasigna campos: mismas filas, mismo ctid")
    void atenderConCambiosConservaLasFilas() {
        EmpleadoId empleado = empleadoConCuenta("9922330033", "atender.app@recuca.com", "Atender");
        SolicitudDeActualizacion vigente = generar.ejecutar(empleado, List.of("celular"),
                "Actualice su contacto", ADMIN);
        List<String> antes = ctidsDe(vigente.id().orElseThrow().valor());

        ActualizarDatosPropios.Resultado r = actualizar.ejecutar(empleado, vigente.id().orElseThrow(),
                ficha("atender.app@recuca.com", "Atender", "3111112222"), EMPLEADO);

        assertThat(r.solicitud().estado()).isEqualTo(EstadoDeSolicitud.ATENDIDA);
        assertThat(ctidsDe(vigente.id().orElseThrow().valor())).isEqualTo(antes);
    }
}
