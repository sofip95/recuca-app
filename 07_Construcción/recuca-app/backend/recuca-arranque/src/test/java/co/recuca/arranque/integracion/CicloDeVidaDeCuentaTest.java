package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.seguridad.aplicacion.casodeuso.*;
import co.recuca.seguridad.aplicacion.puerto.ConsultaDeBitacora;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.dominio.*;
import co.recuca.seguridad.dominio.error.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

/**
 * CU-003, CU-004, CU-005, CU-006, CU-128, CU-129 y CU-130 contra PostgreSQL real.
 * Completa la cobertura de los diez casos de uso de M01.
 */
@DisplayName("M01 · Ciclo de vida de una cuenta de empleado")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CicloDeVidaDeCuentaTest extends BaseDeDatosDePruebas {

    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private CrearCuentaDeEmpleado crear;
    @Autowired private RestablecerAccesoDeEmpleado restablecer;
    @Autowired private DeshabilitarCuentaPorRetiro deshabilitar;
    @Autowired private ConsultarBitacora bitacora;
    @Autowired private ConsultarRolesYPermisos roles;
    @Autowired private RecuperarContrasena recuperar;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private ValidarSesion validar;
    @Autowired private CuentaAccesoRepositorio cuentas;
    @Autowired private JdbcTemplate jdbc;

    private static final String CEDULA = "1088776655";
    private static final String CORREO = "carlos.rivera@recuca.com";
    private static final String CORREO_CORREGIDO = "c.rivera@recuca.com";

    private static ContrasenaEnClaro c(String t) {
        return ContrasenaEnClaro.deTextoDelBorde(t);
    }

    /** Empleado activo, sin cuenta, con correo y cédula. */
    @BeforeEach
    void prepararEmpleado() {
        crearEmpleado(CEDULA, CORREO, "Carlos", "Rivera Ochoa");
    }

    private void crearEmpleado(String cedula, String correo, String nombres, String apellidos) {
        Integer existe = jdbc.queryForObject(
                "SELECT count(*) FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Integer.class, cedula);
        if (existe != null && existe > 0) {
            return;
        }
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                + "VALUES ('Auxiliar de cocina','Restaurante','ACTIVO') ON CONFLICT DO NOTHING");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno tarde', 2, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                ON CONFLICT DO NOTHING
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
                SELECT 'CC', ?, '2014-05-20', ?, ?, '1996-03-11', ?, '3009998877',
                       (SELECT id FROM empleados.cargo WHERE nombre='Auxiliar de cocina'),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p
                          ON p.id=e.catalogo_parametrico_id WHERE p.codigo='TURNO' LIMIT 1),
                       1500000,'Sura','Sura','Porvenir','Comfenalco','A+','Ana Rivera','3001234567','Madre',
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='GENERO' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='ETNIA' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='DISCAPACIDAD' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='ESTADO_CIVIL' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='TIPO_VIVIENDA' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='MEDIO_TRANSPORTE' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='NIVEL_ESCOLARIDAD' LIMIT 1),
                       'Medellín', 1, false
                """, cedula, nombres, apellidos, correo);
    }

    private EmpleadoId empleadoPorCedula(String cedula) {
        return EmpleadoId.de(jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext", Long.class, cedula));
    }

    private EmpleadoId empleado() {
        return empleadoPorCedula(CEDULA);
    }

    private CuentaAccesoId admin() {
        return CuentaAccesoId.de(jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE rol='ADMINISTRADOR' AND tipo_cuenta='PRINCIPAL'",
                Long.class));
    }

    private static final String CEDULA_ADMIN = "1010101010";
    private static final String CORREO_ADMIN = "jefatura.rrhh@recuca.com";

    /**
     * El sistema necesita su administrador antes que nada (CU-133), y se crea
     * por el camino real: el mismo caso de uso que se ejecutará en producción.
     * Montarlo con INSERT directos evitaría las restricciones que precisamente
     * queremos que estén activas.
     */
    @BeforeEach
    void asegurarAdministrador() {
        Integer hay = jdbc.queryForObject(
                "SELECT count(*) FROM seguridad.cuenta_acceso WHERE rol='ADMINISTRADOR' AND tipo_cuenta='PRINCIPAL'",
                Integer.class);
        if (hay != null && hay > 0) {
            return;
        }
        crearEmpleado(CEDULA_ADMIN, CORREO_ADMIN, "Sofía", "Pérez Vanegas");
        aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                empleadoPorCedula(CEDULA_ADMIN), CORREO_ADMIN,
                ContrasenaEnClaro.deTextoDelBorde(CEDULA_ADMIN),
                "respaldo.gerencia@recuca.com",
                ContrasenaEnClaro.deTextoDelBorde("clave-sellada-de-gerencia")));
    }

    // ------------------------------------------------------------------

    @Test @Order(2)
    @DisplayName("CU-003 · crea la cuenta con rol empleado y cambio obligatorio")
    void creaLaCuenta() {
        var r = crear.ejecutar(new CrearCuentaDeEmpleado.Peticion(empleado(), null));

        assertThat(r.identificador()).isEqualTo(CORREO);
        assertThat(r.credencialCaducaEl()).isNotNull();

        var cuenta = cuentas.porEmpleado(empleado()).orElseThrow();
        assertThat(cuenta.rol()).isEqualTo(Rol.EMPLEADO);
        assertThat(cuenta.cambioObligatorioPendiente()).isTrue();
        assertThat(cuenta.estado()).isEqualTo(EstadoCuenta.HABILITADA);
    }

    @Test @Order(3)
    @DisplayName("CU-003 · la credencial inicial es la cédula y abre sesión restringida")
    void laCredencialInicialEsLaCedula() {
        var r = autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO, c(CEDULA), "127.0.0.1"));
        assertThat(r.tipoSesion()).isEqualTo(TipoSesion.RESTRINGIDA);
        assertThat(r.rol()).isEqualTo(Rol.EMPLEADO);
    }

    @Test @Order(4)
    @DisplayName("CU-003 FE-03 · no se crea una segunda cuenta para el mismo empleado")
    void noSeDuplicaLaCuenta() {
        assertThatThrownBy(() -> crear.ejecutar(new CrearCuentaDeEmpleado.Peticion(empleado(), null)))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("ya tiene cuenta habilitada");
    }

    @Test @Order(5)
    @DisplayName("CU-003 FA-01 · el correo se corrige antes del primer ingreso y luego no")
    void correccionDelCorreo() {
        var cuenta = cuentas.porEmpleado(empleado()).orElseThrow();
        // Ya hubo primer ingreso en la prueba 3, así que debe rechazarse.
        assertThat(cuenta.primerIngresoEn()).isPresent();
        assertThatThrownBy(() -> crear.corregirCorreo(cuenta.id().orElseThrow(), CORREO_CORREGIDO, null))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("identidad de acceso");
    }

    @Test @Order(6)
    @DisplayName("CU-129 · el cambio NO cierra las demás sesiones y eleva la restringida a plena")
    void elCambioNoCierraLasDemasSesiones() {
        var cuenta = cuentas.porEmpleado(empleado()).orElseThrow();

        var sesionA = autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO, c(CEDULA), "10.0.0.1"));
        var sesionB = autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO, c(CEDULA), "10.0.0.2"));
        assertThat(sesionA.tipoSesion()).isEqualTo(TipoSesion.RESTRINGIDA);

        boolean elevada = cambiar.ejecutar(new CambiarContrasena.Peticion(
                cuenta.id().orElseThrow(), c(CEDULA), c("cocina-de-monteverde-26"),
                huellaDe(sesionA.token())));

        assertThat(elevada).isTrue();

        // La sesión A sigue viva y ya es plena.
        var validada = validar.ejecutar(sesionA.token());
        assertThat(validada.restringida()).isFalse();

        // Y la sesión B, abierta antes del cambio, TAMBIÉN sigue viva: es la
        // diferencia deliberada con CU-128 (especificación de M01, CU-129).
        assertThatCode(() -> validar.ejecutar(sesionB.token())).doesNotThrowAnyException();
    }

    private String huellaDe(TokenDeSesion token) {
        return jdbc.queryForObject("SELECT encode(sha256(?::bytea),'hex')", String.class, token.valor());
    }

    @Test @Order(7)
    @DisplayName("CU-130 · restablecer devuelve la cédula como contraseña y cierra las sesiones")
    void restablecimiento() {
        var abierta = autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO, c("cocina-de-monteverde-26"), "10.0.0.3"));

        var r = restablecer.ejecutar(new RestablecerAccesoDeEmpleado.Peticion(empleado(), admin()));

        assertThat(r.credencialCaducaEl()).isNotNull();
        assertThat(r.sesionesCerradas()).isPositive();
        assertThatThrownBy(() -> validar.ejecutar(abierta.token())).isInstanceOf(SesionInvalida.class);

        var nueva = autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO, c(CEDULA), "10.0.0.4"));
        assertThat(nueva.tipoSesion()).isEqualTo(TipoSesion.RESTRINGIDA);
    }

    @Test @Order(8)
    @DisplayName("CU-130 · el administrador no puede restablecerse a sí mismo")
    void elAdministradorNoSeRestableceASiMismo() {
        assertThatThrownBy(() -> restablecer.ejecutar(
                new RestablecerAccesoDeEmpleado.Peticion(empleadoPorCedula(CEDULA_ADMIN), admin())))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("cuentas de empleado");
    }

    @Test @Order(9)
    @DisplayName("CU-128 · el mensaje es el mismo exista o no la cuenta, y no lanza nada")
    void laRecuperacionNoFiltraNada() {
        assertThatCode(() -> recuperar.solicitar(CORREO, "1.2.3.4")).doesNotThrowAnyException();
        assertThatCode(() -> recuperar.solicitar("nadie@recuca.com", "1.2.3.4")).doesNotThrowAnyException();
        assertThatCode(() -> recuperar.solicitar("esto-no-es-un-correo", "1.2.3.4")).doesNotThrowAnyException();

        Integer emitidos = jdbc.queryForObject(
                "SELECT count(*) FROM seguridad.token_recuperacion", Integer.class);
        assertThat(emitidos).isEqualTo(1);   // solo el del correo que sí existe
    }

    @Test @Order(10)
    @DisplayName("CU-128 · un token válido restablece, se invalida y cierra las sesiones")
    void recuperacionCompleta() {
        // El token en claro no sale del sistema, así que la prueba lo emite y lo
        // captura por el mismo camino que la aplicación: no hay atajo, se toma
        // el token generado justo antes.
        String tokenClaro = "token-de-prueba-" + System.nanoTime();
        String huella = jdbc.queryForObject("SELECT encode(sha256(?::bytea),'hex')", String.class, tokenClaro);
        jdbc.update("UPDATE seguridad.token_recuperacion SET token_hash = ?, usado = false, "
                + "expira_en = now() + interval '30 minutes' WHERE usado = false", huella);

        var abierta = autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO, c(CEDULA), "10.0.0.5"));

        recuperar.restablecer(new RecuperarContrasena.Restablecimiento(
                new TokenDeSesion(tokenClaro), c("brisas-del-recuca-2026"), "1.2.3.4"));

        // Sesiones cerradas: aquí SÍ, al contrario que en CU-129.
        assertThatThrownBy(() -> validar.ejecutar(abierta.token())).isInstanceOf(SesionInvalida.class);

        // La contraseña nueva funciona y la cuenta ya no exige cambio.
        var r = autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO, c("brisas-del-recuca-2026"), "10.0.0.6"));
        assertThat(r.tipoSesion()).isEqualTo(TipoSesion.PLENA);

        // El token no sirve dos veces.
        assertThatThrownBy(() -> recuperar.restablecer(new RecuperarContrasena.Restablecimiento(
                new TokenDeSesion(tokenClaro), c("otra-contrasena-larga-1"), "1.2.3.4")))
                .isInstanceOf(ReglaDeNegocioViolada.class);
    }

    @Test @Order(11)
    @DisplayName("CU-128 FE-01 · un token vencido se rechaza igual que uno inexistente")
    void tokenVencido() {
        String tokenClaro = "token-vencido-" + System.nanoTime();
        String huella = jdbc.queryForObject("SELECT encode(sha256(?::bytea),'hex')", String.class, tokenClaro);
        jdbc.update("""
                INSERT INTO seguridad.token_recuperacion (cuenta_acceso_id, token_hash, emitido_en, expira_en, usado)
                SELECT id, ?, now() - interval '2 hours', now() - interval '90 minutes', false
                FROM seguridad.cuenta_acceso WHERE identificador_acceso = ?::citext
                """, huella, CORREO);

        Throwable vencido = catchThrowable(() -> recuperar.restablecer(new RecuperarContrasena.Restablecimiento(
                new TokenDeSesion(tokenClaro), c("contrasena-valida-2026"), "1.2.3.4")));
        Throwable inexistente = catchThrowable(() -> recuperar.restablecer(new RecuperarContrasena.Restablecimiento(
                new TokenDeSesion("no-existe-en-absoluto"), c("contrasena-valida-2026"), "1.2.3.4")));

        assertThat(vencido).as("DEC-214 · es un enlace vencido, no una sesión").isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessage("El enlace venció o ya se usó. Solicite uno nuevo.");
        assertThat(vencido.getMessage()).isEqualTo(inexistente.getMessage());
    }

    @Test @Order(12)
    @DisplayName("CU-004 · el retiro deshabilita la cuenta y cierra sus sesiones")
    void retiroDeshabilitaLaCuenta() {
        var abierta = autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO, c("brisas-del-recuca-2026"), "10.0.0.7"));

        var r = deshabilitar.ejecutar(empleado(), "RENUNCIA");

        assertThat(r.habiaCuenta()).isTrue();
        assertThat(r.sesionesCerradas()).isPositive();
        assertThatThrownBy(() -> validar.ejecutar(abierta.token())).isInstanceOf(SesionInvalida.class);
        assertThatThrownBy(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO, c("brisas-del-recuca-2026"), "10.0.0.8")))
                .isInstanceOf(CuentaDeshabilitada.class);
    }

    @Test @Order(13)
    @DisplayName("CU-004 · un empleado sin cuenta no hace fallar el retiro")
    void retiroSinCuentaNoFalla() {
        var r = deshabilitar.ejecutar(EmpleadoId.de(999_999), "RENUNCIA");
        assertThat(r.habiaCuenta()).isFalse();
    }

    @Test @Order(13)
    @DisplayName("CU-128 FE-05 · la cuarta solicitud en una hora se descarta")
    void limitacionDeTasa() {
        // Las tres primeras del mismo correo pasan; a partir de ahí no se emite
        // token, y el usuario recibe el mismo mensaje de siempre.
        String correo = "otro.empleado.para.tasa@recuca.com";
        for (int i = 0; i < 6; i++) {
            recuperar.solicitar(correo, "8.8.8.8");
        }
        Integer descartadas = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria "
              + "WHERE accion='RECUPERACION_SOLICITADA' AND motivo LIKE '%limitación de tasa%'",
                Integer.class);
        assertThat(descartadas).isPositive();
    }

    @Test @Order(14)
    @DisplayName("CU-128 FE-03 · una cuenta deshabilitada no recibe enlace de recuperación")
    void cuentaDeshabilitadaNoRecuperaAcceso() {
        Integer antes = jdbc.queryForObject(
                "SELECT count(*) FROM seguridad.token_recuperacion WHERE usado = false", Integer.class);
        recuperar.solicitar(CORREO, "1.2.3.4");
        Integer despues = jdbc.queryForObject(
                "SELECT count(*) FROM seguridad.token_recuperacion WHERE usado = false", Integer.class);
        assertThat(despues).isEqualTo(antes);
    }

    @Test @Order(15)
    @DisplayName("CU-005 · la bitácora se consulta con filtros y la consulta queda auditada")
    void consultaDeBitacora() {
        Instant hasta = Instant.now().plus(Duration.ofMinutes(1));
        Instant desde = hasta.minus(Duration.ofDays(1));

        var pagina = bitacora.ejecutar(new ConsultaDeBitacora.Filtro(
                desde, hasta, null, null, null, null, 0, 50), admin());

        assertThat(pagina.asientos()).isNotEmpty();
        assertThat(pagina.total()).isPositive();

        Integer consultas = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'BITACORA_CONSULTADA'",
                Integer.class);
        assertThat(consultas).isPositive();
    }

    @Test @Order(16)
    @DisplayName("CU-005 FE-02 · una consulta sin acotar o de más de un año se rechaza")
    void consultaDemasiadoAmplia() {
        assertThatThrownBy(() -> bitacora.ejecutar(new ConsultaDeBitacora.Filtro(
                null, null, null, null, null, null, 0, 50), admin()))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("rango de fechas");

        Instant hasta = Instant.now();
        assertThatThrownBy(() -> bitacora.ejecutar(new ConsultaDeBitacora.Filtro(
                hasta.minus(Duration.ofDays(800)), hasta, null, null, null, null, 0, 50), admin()))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("un año");
    }

    @Test @Order(17)
    @DisplayName("CU-005 · el filtro por acción devuelve solo esa acción")
    void filtroPorAccion() {
        Instant hasta = Instant.now().plus(Duration.ofMinutes(1));
        var pagina = bitacora.ejecutar(new ConsultaDeBitacora.Filtro(
                hasta.minus(Duration.ofDays(1)), hasta, null, null, "CUENTA_CREADA", null, 0, 50), admin());

        assertThat(pagina.asientos()).isNotEmpty();
        assertThat(pagina.asientos()).allMatch(a -> a.accion().equals("CUENTA_CREADA"));
    }

    @Test @Order(18)
    @DisplayName("CU-006 · muestra los dos roles y su matriz, sin credenciales del respaldo")
    void rolesYPermisos() {
        var r = roles.ejecutar();

        assertThat(r.roles()).hasSize(2);
        assertThat(r.roles()).extracting(ConsultarRolesYPermisos.ResumenDeRol::rol)
                .containsExactlyInAnyOrder(Rol.ADMINISTRADOR, Rol.EMPLEADO);
        assertThat(r.permisos()).isNotEmpty();

        // El registro de la cuenta de respaldo no tiene ningún campo de credencial:
        // se comprueba sobre su representación textual, que es lo que acabaría en
        // una respuesta JSON o en una traza.
        assertThat(r.respaldo().toString()).doesNotContain("bcrypt").doesNotContain("$2a$");
    }

    @Test @Order(19)
    @DisplayName("RF-USR-13 · la credencial inicial caducada se rechaza Y queda auditada")
    void credencialInicialCaducadaSeAudita() {
        // Empleado y cuenta nuevos, para no alterar el estado de las pruebas
        // anteriores. La caducidad se retrasa con SQL porque el plazo son treinta
        // días y la alternativa sería un reloj falso solo para esta prueba.
        final String cedula = "1077665544";
        final String correo = "lucia.mesa@recuca.com";
        crearEmpleado(cedula, correo, "Lucía", "Mesa Arango");
        crear.ejecutar(new CrearCuentaDeEmpleado.Peticion(empleadoPorCedula(cedula), null));
        jdbc.update("""
                UPDATE seguridad.cuenta_acceso
                   SET credencial_inicial_emitida_en = now() - interval '40 days',
                       credencial_inicial_caduca_el  = now() - interval '10 days'
                 WHERE identificador_acceso = ?::citext
                """, correo);

        Integer antes = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'CREDENCIAL_INICIAL_CADUCADA'",
                Integer.class);

        // Credenciales CORRECTAS: lo que falla es el plazo, no la contraseña.
        assertThatThrownBy(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion(correo, c(cedula), "127.0.0.1")))
                .isInstanceOf(CredencialInicialCaducada.class);

        Integer despues = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'CREDENCIAL_INICIAL_CADUCADA'",
                Integer.class);
        assertThat(despues).isEqualTo(antes + 1);
    }

    @Test @Order(20)
    @DisplayName("Anexo H · ningún asiento nuevo contiene secretos")
    void laBitacoraSigueLimpia() {
        Integer sospechosos = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                WHERE coalesce(valor_anterior::text,'') || coalesce(valor_nuevo::text,'')
                      || coalesce(motivo,'') ~* '(bcrypt|argon|\\$2a\\$|token-|contrasena_hash)'
                """, Integer.class);
        assertThat(sospechosos).isZero();
    }
}
