package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.casodeuso.ActualizarDatosPropios;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.GenerarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.IniciarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.ResolverSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.SolicitudEnCurso;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.EstadoDeSolicitud;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CU-011 a CU-014 contra PostgreSQL real.
 *
 * <p>Lo que se prueba aquí y no en el dominio es lo que solo existe cuando hay
 * base de datos delante:</p>
 *
 * <ol>
 *   <li><b>Que RN-02 se hace cumplir en el servidor</b>, no en la pantalla: una
 *       actualización que toca un campo no habilitado se rechaza aunque la
 *       petición llegue completa, y el intento queda auditado <b>aunque la
 *       transacción se retroceda</b>.</li>
 *   <li><b>Que la solicitud se guarda con sus campos</b> en
 *       {@code solicitud_campo}, traducidos de código a identificador y de vuelta.</li>
 *   <li><b>Que la auditoría distingue el origen</b> (CU-014 criterio 3):
 *       {@code EMPLEADO_BAJO_SOLICITUD} contra el {@code ADMINISTRADOR} de
 *       CU-008.</li>
 *   <li><b>Que el retiro cancela lo que está en curso</b> (RN-14) y que una
 *       cancelada ya no se resuelve (CU-013 FE-01).</li>
 * </ol>
 */
@DisplayName("M02 · CU-011 a CU-014 · solicitudes de actualización de datos")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SolicitudesDeM02Test extends BaseDeDatosDePruebas {

    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro retirar;
    @Autowired private CrearCuentaDeEmpleado crearCuenta;
    @Autowired private GenerarSolicitudDeActualizacion generar;
    @Autowired private IniciarSolicitudDeActualizacion iniciar;
    @Autowired private ResolverSolicitudDeActualizacion resolver;
    @Autowired private ActualizarDatosPropios actualizar;
    @Autowired private SolicitudRepositorio solicitudes;
    @Autowired private JdbcTemplate jdbc;

    private static final ActorDeLaOperacion ADMIN =
            ActorDeLaOperacion.de(null, "ADMINISTRADOR", false);
    private static final ActorDeLaOperacion EMPLEADO =
            ActorDeLaOperacion.de(null, "EMPLEADO", false);

    private long cargoId;
    private long turnoId;
    private EmpleadoId conCuenta;
    private EmpleadoId sinCuenta;
    private EmpleadoId paraRetirar;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Operario de solicitudes', 'Producción', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de solicitudes', 1, false
                  FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Operario de solicitudes'::citext", Long.class);
        turnoId = elementoDe("TURNO");

        conCuenta = registrar.ejecutar(documento("9911220033"),
                ficha("sol.gutierrez@recuca.com", "Sol"), LocalDate.of(2026, 3, 1), ADMIN)
                .empleado().id().orElseThrow();
        sinCuenta = registrar.ejecutar(documento("9911220044"),
                ficha("nube.perez@recuca.com", "Nube"), LocalDate.of(2026, 3, 1), ADMIN)
                .empleado().id().orElseThrow();
        paraRetirar = registrar.ejecutar(documento("9911220055"),
                ficha("mar.rios@recuca.com", "Mar"), LocalDate.of(2026, 3, 1), ADMIN)
                .empleado().id().orElseThrow();

        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(conCuenta, null));
        crearCuenta.ejecutar(new CrearCuentaDeEmpleado.Peticion(paraRetirar, null));
    }

    @AfterAll
    void limpiar() {
        jdbc.update("DELETE FROM compartido.registro_auditoria");
        jdbc.update("DELETE FROM empleados.solicitud_campo");
        jdbc.update("DELETE FROM empleados.solicitud_habilitacion");
        jdbc.update("DELETE FROM seguridad.sesion");
        jdbc.update("DELETE FROM seguridad.contrasena_anterior");
        // M14 (DEC-164): el ciclo de solicitudes ahora notifica, y la
        // notificación referencia cuenta_acceso; se limpia antes.
        jdbc.update("DELETE FROM notificaciones.notificacion");
        jdbc.update("DELETE FROM seguridad.cuenta_acceso");
        jdbc.update("DELETE FROM empleados.periodo_laboral");
        jdbc.update("DELETE FROM empleados.empleado");
        jdbc.update("DELETE FROM empleados.cargo");
        jdbc.update("""
                DELETE FROM empleados.elemento_catalogo e USING empleados.catalogo_parametrico p
                 WHERE p.id = e.catalogo_parametrico_id AND p.codigo = 'TURNO'
                """);
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }

    private DocumentoIdentidad documento(String cedula) {
        return new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1));
    }

    private DatosDeLaFicha ficha(String correo, String nombres) {
        return ficha(correo, nombres, "3005550000", "Sura");
    }

    private DatosDeLaFicha ficha(String correo, String nombres, String celular, String eps) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Vargas", LocalDate.of(1992, 7, 3), correo, celular),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.O_POSITIVO, "Ana Vargas",
                        "3004441111", "Madre"),
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoId),
                        new BigDecimal("1800000"), eps, "Sura", "Porvenir", "Comfenalco"),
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

    // ------------------------------------------------------------------
    // CU-011
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("CU-011 · la solicitud nace vigente, con sus campos en solicitud_campo")
    void generarGuardaLaSolicitudConSusCampos() {
        SolicitudDeActualizacion s = generar.ejecutar(conCuenta, List.of("celular", "eps"),
                "Actualice su contacto", ADMIN);

        assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.VIGENTE);
        assertThat(s.campos()).containsExactlyInAnyOrder("celular", "eps");

        // La traducción de código a identificador ocurre en el adaptador; esto
        // comprueba que las dos filas llegaron a la tabla de colección.
        Integer filas = jdbc.queryForObject(
                "SELECT count(*) FROM empleados.solicitud_campo WHERE solicitud_habilitacion_id = ?",
                Integer.class, s.id().orElseThrow().valor());
        assertThat(filas).isEqualTo(2);

        // Y que el tipo quedó fijado: la tabla la comparte M03 (DEC-037).
        String tipo = jdbc.queryForObject(
                "SELECT tipo FROM empleados.solicitud_habilitacion WHERE id = ?",
                String.class, s.id().orElseThrow().valor());
        assertThat(tipo).isEqualTo("ACTUALIZACION_DE_DATOS");
    }

    @Test @Order(2)
    @DisplayName("RN-07 · queda auditada con SOLICITUD_CREADA y su periodo laboral")
    void laSolicitudQuedaAuditada() {
        Map<String, Object> asiento = jdbc.queryForMap("""
                SELECT accion, origen_cambio, periodo_laboral_id, valor_nuevo::text AS valor_nuevo
                  FROM compartido.registro_auditoria
                 WHERE entidad_tipo = 'solicitud_habilitacion' AND accion = 'SOLICITUD_CREADA'
                 ORDER BY ocurrido_en DESC LIMIT 1
                """);
        assertThat(asiento.get("origen_cambio")).isEqualTo("ADMINISTRADOR");
        // CU-015 FA-01 necesita esta columna para separar los periodos.
        assertThat(asiento.get("periodo_laboral_id")).isNotNull();
        assertThat(asiento.get("valor_nuevo").toString()).contains("celular");
    }

    @Test @Order(3)
    @DisplayName("CU-011 FE-01 · otra solicitud sobre un campo ya en curso se desvía a la existente")
    void noSePuedeDuplicarSobreElMismoCampo() {
        assertThatThrownBy(() -> generar.ejecutar(conCuenta, List.of("eps", "arl"), null, ADMIN))
                .isInstanceOf(SolicitudEnCurso.class)
                .satisfies(e -> {
                    SolicitudEnCurso s = (SolicitudEnCurso) e;
                    // Lleva a dónde ir, que es lo que «ofrece consultarla» exige.
                    assertThat(s.solicitudId()).isNotNull();
                    // Y dice cuál choca, para poder reintentar solo con «arl».
                    assertThat(s.camposEnConflicto()).containsExactly("eps");
                });
    }

    @Test @Order(4)
    @DisplayName("RN-01, RF-USR-01 y RN-21 · el documento, el correo y los derivados no son habilitables")
    void loQueNuncaSeHabilita() {
        // Se pide sobre el empleado CON cuenta: la precondición de la cuenta se
        // comprueba antes que los campos, de modo que con el otro el mensaje que
        // saldría sería el de la cuenta y esta prueba no probaría nada.
        for (String campo : List.of("identidad_numero", "correo", "area_dependencia", "edad")) {
            assertThatThrownBy(() -> generar.ejecutar(conCuenta, List.of(campo), null, ADMIN))
                    .as("campo %s", campo)
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("no pueden habilitarse");
        }
    }

    @Test @Order(5)
    @DisplayName("Sin cuenta de acceso no hay a quién habilitar")
    void sinCuentaNoSeHabilita() {
        assertThatThrownBy(() -> generar.ejecutar(sinCuenta, List.of("celular"), null, ADMIN))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("no tiene cuenta de acceso");
    }

    // ------------------------------------------------------------------
    // CU-012 y CU-013
    // ------------------------------------------------------------------

    @Test @Order(6)
    @DisplayName("CU-012 criterio 1 · la del empleado nace pendiente y no habilita")
    void laDelEmpleadoNacePendiente() {
        SolicitudDeActualizacion s = iniciar.ejecutar(conCuenta, List.of("profesion"),
                "Terminé mi tecnología", EMPLEADO);

        assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.PENDIENTE_DE_APROBACION);
        assertThat(s.estaVigente()).isFalse();

        String origen = jdbc.queryForObject(
                "SELECT origen FROM empleados.solicitud_habilitacion WHERE id = ?",
                String.class, s.id().orElseThrow().valor());
        assertThat(origen).isEqualTo("EMPLEADO");
    }

    @Test @Order(7)
    @DisplayName("CU-013 · aprobada, pasa a vigente y aparece con el resto del historial")
    void aprobarLaHaceVigente() {
        SolicitudDeActualizacion pendiente = resolver.pendientes().stream()
                .filter(s -> s.empleadoId().equals(conCuenta)).findFirst().orElseThrow();

        SolicitudDeActualizacion aprobada = resolver.aprobar(pendiente.id().orElseThrow(), ADMIN);

        assertThat(aprobada.estado()).isEqualTo(EstadoDeSolicitud.VIGENTE);
        assertThat(aprobada.resueltaEn()).isPresent();
        assertThat(solicitudes.historialDe(conCuenta)).hasSize(2);
    }

    @Test @Order(8)
    @DisplayName("CU-013 criterios 2 y 3 · el rechazo conserva su motivo y la fila no se borra")
    void elRechazoSeConserva() {
        SolicitudDeActualizacion pedida = iniciar.ejecutar(paraRetirar, List.of("hobby"),
                "Quiero corregirlo", EMPLEADO);

        SolicitudDeActualizacion rechazada = resolver.rechazar(pedida.id().orElseThrow(),
                "El dato ya figura correcto", ADMIN);

        assertThat(rechazada.estado()).isEqualTo(EstadoDeSolicitud.RECHAZADA);
        assertThat(rechazada.motivoResolucion()).contains("El dato ya figura correcto");

        Integer sigue = jdbc.queryForObject(
                "SELECT count(*) FROM empleados.solicitud_habilitacion WHERE id = ?",
                Integer.class, rechazada.id().orElseThrow().valor());
        assertThat(sigue).isEqualTo(1);
    }

    // ------------------------------------------------------------------
    // CU-014
    // ------------------------------------------------------------------

    @Test @Order(9)
    @DisplayName("CU-014 FE-02 · un campo fuera del alcance se rechaza y el intento queda auditado")
    void elCampoNoHabilitadoSeRechazaYSeRegistra() {
        SolicitudDeActualizacion vigente = solicitudes.enCursoDe(conCuenta).stream()
                .filter(s -> s.campos().contains("celular")).findFirst().orElseThrow();

        // La solicitud habilita celular y eps; la petición cambia además el salario.
        DatosDeLaFicha intruso = new DatosDeLaFicha(
                new Identidad("Sol", "Vargas", LocalDate.of(1992, 7, 3),
                        "sol.gutierrez@recuca.com", "3009998877"),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.O_POSITIVO, "Ana Vargas",
                        "3004441111", "Madre"),
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoId),
                        new BigDecimal("9000000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                ficha("sol.gutierrez@recuca.com", "Sol").perfilSocial(),
                InformacionDeVida.VACIA, Tallas.VACIAS);

        assertThatThrownBy(() -> actualizar.ejecutar(conCuenta, vigente.id().orElseThrow(),
                intruso, EMPLEADO))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("salario_base");

        // El asiento del intento sobrevive al retroceso de la transacción: se
        // escribió con registrar(), no con registrarConLaOperacion() (DEC-084).
        Integer intentos = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_MODIFICADO' AND resultado = 'FALLIDO'
                """, Integer.class);
        assertThat(intentos).isEqualTo(1);

        // Y nada se guardó: el salario sigue como estaba.
        BigDecimal salario = jdbc.queryForObject(
                "SELECT salario_base FROM empleados.empleado WHERE id = ?",
                BigDecimal.class, conCuenta.valor());
        assertThat(salario).isEqualByComparingTo("1800000");
    }

    @Test @Order(10)
    @DisplayName("CU-014 · el campo habilitado se guarda, con origen EMPLEADO_BAJO_SOLICITUD")
    void elCampoHabilitadoSeGuardaYSeDistingueEnLaAuditoria() {
        SolicitudDeActualizacion vigente = solicitudes.enCursoDe(conCuenta).stream()
                .filter(s -> s.campos().contains("celular")).findFirst().orElseThrow();

        ActualizarDatosPropios.Resultado r = actualizar.ejecutar(conCuenta,
                vigente.id().orElseThrow(),
                ficha("sol.gutierrez@recuca.com", "Sol", "3111112222", "Sura"),
                EMPLEADO);

        assertThat(r.huboCambios()).isTrue();
        assertThat(r.cambios()).extracting("codigo").containsExactly("celular");
        assertThat(r.solicitud().estado()).isEqualTo(EstadoDeSolicitud.ATENDIDA);

        String celular = jdbc.queryForObject(
                "SELECT celular FROM empleados.empleado WHERE id = ?", String.class, conCuenta.valor());
        assertThat(celular).isEqualTo("3111112222");

        // El criterio de aceptación 3, que es el que separa esta vía de CU-008.
        String origen = jdbc.queryForObject("""
                SELECT origen_cambio FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_MODIFICADO' AND resultado = 'EXITOSO'
                 ORDER BY ocurrido_en DESC LIMIT 1
                """, String.class);
        assertThat(origen).isEqualTo("EMPLEADO_BAJO_SOLICITUD");

        // Dos hechos, dos asientos: la ficha cambió y la solicitud se consumió.
        Integer cierre = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'SOLICITUD_ATENDIDA'",
                Integer.class);
        assertThat(cierre).isEqualTo(1);
    }

    @Test @Order(11)
    @DisplayName("CU-014 criterio 4 y FE-01 · atendida, deja de habilitar")
    void laSolicitudAtendidaYaNoHabilita() {
        SolicitudDeActualizacion atendida = solicitudes.historialDe(conCuenta).stream()
                .filter(s -> s.estado() == EstadoDeSolicitud.ATENDIDA).findFirst().orElseThrow();

        assertThatThrownBy(() -> actualizar.ejecutar(conCuenta, atendida.id().orElseThrow(),
                ficha("sol.gutierrez@recuca.com", "Sol", "3222223333", "Sura"), EMPLEADO))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("ATENDIDA");
    }

    @Test @Order(12)
    @DisplayName("Una solicitud ajena responde «no existe», no «no es suya»")
    void laSolicitudAjenaNoSeRevela() {
        SolicitudDeActualizacion ajena = solicitudes.historialDe(conCuenta).get(0);

        assertThatThrownBy(() -> actualizar.ejecutar(paraRetirar, ajena.id().orElseThrow(),
                ficha("mar.rios@recuca.com", "Mar"), EMPLEADO))
                .isInstanceOf(co.recuca.compartido.dominio.RecursoNoEncontrado.class);
    }

    // ------------------------------------------------------------------
    // RN-14 · el retiro cancela lo que está en curso
    // ------------------------------------------------------------------

    @Test @Order(13)
    @DisplayName("RN-14 y CU-013 FE-01 · el retiro cancela, y lo cancelado ya no se resuelve")
    void elRetiroCancelaLasSolicitudesEnCurso() {
        SolicitudDeActualizacion enCurso = generar.ejecutar(paraRetirar,
                List.of("ciudad_residencia"), "Confirme su residencia", ADMIN);

        retirar.ejecutar(paraRetirar, LocalDate.of(2026, 8, 20), MotivoDeRetiro.RENUNCIA,
                "Renuncia voluntaria", ADMIN);

        SolicitudDeActualizacion despues = solicitudes.porId(enCurso.id().orElseThrow()).orElseThrow();
        assertThat(despues.estado()).isEqualTo(EstadoDeSolicitud.CANCELADA_POR_RETIRO);
        // RN-19: cancelada no es borrada.
        assertThat(despues.campos()).containsExactly("ciudad_residencia");

        assertThatThrownBy(() -> resolver.aprobar(enCurso.id().orElseThrow(), ADMIN))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("CANCELADA_POR_RETIRO");
    }

    @Test @Order(14)
    @DisplayName("RN-11 · a un retirado no se le habilita nada nuevo")
    void alRetiradoNoSeLeHabilita() {
        assertThatThrownBy(() -> generar.ejecutar(paraRetirar, List.of("celular"), null, ADMIN))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("retirado");
    }
}
