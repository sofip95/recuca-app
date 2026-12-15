package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.casodeuso.*;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.aplicacion.puerto.SesionRepositorio;
import co.recuca.seguridad.dominio.*;
import co.recuca.seguridad.dominio.error.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.*;

/**
 * Recorrido de M01 de punta a punta contra PostgreSQL real: aprovisionamiento,
 * autenticación, sesión restringida, cambio de contraseña y bitácora.
 */
@DisplayName("M01 · Autenticación contra base real")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AutenticacionTest extends BaseDeDatosDePruebas {

    @Autowired private AprovisionarCuentasAdministradoras aprovisionar;
    @Autowired private AutenticarCuenta autenticar;
    @Autowired private CambiarContrasena cambiar;
    @Autowired private CerrarSesion cerrar;
    @Autowired private ValidarSesion validar;
    @Autowired private CuentaAccesoRepositorio cuentas;
    @Autowired private SesionRepositorio sesiones;
    @Autowired private JdbcTemplate jdbc;

    private static final String CORREO_ADMIN = "admin.rrhh@recuca.com";
    private static final String CORREO_RESPALDO = "gerencia.respaldo@recuca.com";
    private static final String CEDULA_ADMIN = "1094512345";
    private static final String CLAVE_RESPALDO = "clave-sellada-de-gerencia";

    private static ContrasenaEnClaro c(String t) {
        return ContrasenaEnClaro.deTextoDelBorde(t);
    }

    /** Crea el empleado del que cuelga la cuenta administradora principal. */
    @BeforeEach
    void prepararEmpleado() {
        Integer existe = jdbc.queryForObject(
                "SELECT count(*) FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Integer.class, CEDULA_ADMIN);
        if (existe != null && existe > 0) {
            return;
        }
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                + "VALUES ('Coordinador de RRHH y SST','Administración','ACTIVO') ON CONFLICT DO NOTHING");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno administrativo', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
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
                SELECT 'CC', ?, '2015-03-10', 'Sofía', 'Pérez Vanegas', '1997-01-05',
                       ?, '3001112233',
                       (SELECT id FROM empleados.cargo LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p
                          ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'TURNO' LIMIT 1),
                       2500000, 'Sura','Sura','Porvenir','Comfenalco','O+',
                       'Contacto','3004445566','Padre',
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='GENERO' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='ETNIA' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='DISCAPACIDAD' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='ESTADO_CIVIL' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='TIPO_VIVIENDA' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='MEDIO_TRANSPORTE' LIMIT 1),
                       (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='NIVEL_ESCOLARIDAD' LIMIT 1),
                       'Medellín', 0, false
                """, CEDULA_ADMIN, CORREO_ADMIN);
    }

    private long empleadoAdmin() {
        return jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Long.class, CEDULA_ADMIN);
    }

    @Test
    @Order(1)
    @DisplayName("CU-133 · aprovisiona las dos cuentas administradoras")
    void aprovisionaLasDosCuentas() {
        var resultado = aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                EmpleadoId.de(empleadoAdmin()), CORREO_ADMIN, c(CEDULA_ADMIN),
                CORREO_RESPALDO, c(CLAVE_RESPALDO)));

        assertThat(resultado.administradorPrincipal().rol()).isEqualTo(Rol.ADMINISTRADOR);
        assertThat(resultado.administradorPrincipal().tipoCuenta()).isEqualTo(TipoCuenta.PRINCIPAL);
        assertThat(resultado.respaldo().empleadoId()).isEmpty();
        assertThat(resultado.respaldo().esDeRespaldo()).isTrue();
    }

    @Test
    @Order(2)
    @DisplayName("CU-133 · un segundo aprovisionamiento se rechaza")
    void noSeAprovisionaDosVeces() {
        assertThatThrownBy(() -> aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                EmpleadoId.de(empleadoAdmin()), "otro@recuca.com", c("12345678901"),
                "otro.respaldo@recuca.com", c("otra-clave-larga"))))
                .hasMessageContaining("Este paso se ejecuta una sola vez");
    }

    @Test
    @Order(3)
    @DisplayName("CU-001 · el primer ingreso abre sesión RESTRINGIDA (RN-20)")
    void primerIngresoEsRestringido() {
        var r = autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO_ADMIN, c(CEDULA_ADMIN), "127.0.0.1"));

        assertThat(r.tipoSesion()).isEqualTo(TipoSesion.RESTRINGIDA);
        assertThat(r.debeCambiarContrasena()).isTrue();
        assertThat(r.token().valor()).isNotBlank();

        // El token en claro NO se guarda: en la tabla está su huella SHA-256.
        Integer conTokenEnClaro = jdbc.queryForObject(
                "SELECT count(*) FROM seguridad.sesion WHERE token_hash = ?", Integer.class, r.token().valor());
        assertThat(conTokenEnClaro).isZero();
    }

    @Test
    @Order(4)
    @DisplayName("CU-001 · el correo distingue mayúsculas de forma indiferente (citext)")
    void elCorreoNoDistingueMayusculas() {
        assertThatCode(() -> autenticar.ejecutar(new AutenticarCuenta.Peticion(
                CORREO_ADMIN.toUpperCase(), c(CEDULA_ADMIN), "127.0.0.1")))
                .doesNotThrowAnyException();
    }

    @Test
    @Order(5)
    @DisplayName("CU-001 · correo inexistente y contraseña errónea dan el MISMO error")
    void noRevelaSiElCorreoExiste() {
        Throwable inexistente = catchThrowable(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion("nadie@recuca.com", c("loquesea1234"), "127.0.0.1")));
        Throwable claveMala = catchThrowable(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO_ADMIN, c("clave-equivocada"), "127.0.0.1")));

        assertThat(inexistente).isInstanceOf(CredencialesInvalidas.class);
        assertThat(claveMala).isInstanceOf(CredencialesInvalidas.class);
        assertThat(inexistente.getMessage()).isEqualTo(claveMala.getMessage());
    }

    @Test
    @Order(6)
    @DisplayName("RF-USR-08 · rechaza una contraseña nueva que incumple la política")
    void rechazaContrasenaDebil() {
        var cuenta = cuentas.porIdentificador(IdentificadorAcceso.de(CORREO_ADMIN)).orElseThrow();
        assertThatThrownBy(() -> cambiar.ejecutar(new CambiarContrasena.Peticion(
                cuenta.id().orElseThrow(), c(CEDULA_ADMIN), c("corta"), null)))
                .isInstanceOf(ContrasenaNoCumplePolitica.class);
    }

    @Test
    @Order(7)
    @DisplayName("RF-USR-08 · rechaza usar el número de documento como contraseña")
    void rechazaLaCedulaComoContrasena() {
        var cuenta = cuentas.porIdentificador(IdentificadorAcceso.de(CORREO_ADMIN)).orElseThrow();

        // La contraseña propuesta es EXACTAMENTE la cédula. No vale proponer la
        // cédula con dos dígitos añadidos: eso ya no es el documento y la
        // política debe aceptarlo, de modo que la prueba pasaría en verde
        // habiendo cambiado la contraseña de verdad y dejando inservibles a las
        // pruebas siguientes. (Es justo el error que tuvo esta prueba antes.)
        assertThatThrownBy(() -> cambiar.ejecutar(new CambiarContrasena.Peticion(
                cuenta.id().orElseThrow(), c(CEDULA_ADMIN), c(CEDULA_ADMIN), null)))
                .isInstanceOf(ContrasenaNoCumplePolitica.class)
                .hasMessageContaining("número de documento");

        // Y la contraseña sigue siendo la anterior: el rechazo no dejó rastro.
        assertThatCode(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO_ADMIN, c(CEDULA_ADMIN), "127.0.0.1")))
                .doesNotThrowAnyException();
    }

    @Test
    @Order(8)
    @DisplayName("CU-129 · el cambio levanta la restricción y CONSERVA las sesiones abiertas")
    void elCambioLevantaLaRestriccion() {
        var cuenta = cuentas.porIdentificador(IdentificadorAcceso.de(CORREO_ADMIN)).orElseThrow();
        var id = cuenta.id().orElseThrow();

        var sesionPrevia = autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO_ADMIN, c(CEDULA_ADMIN), "127.0.0.1"));

        cambiar.ejecutar(new CambiarContrasena.Peticion(
                id, c(CEDULA_ADMIN), c("orquidea-de-monteverde-2026"), null));

        // La sesión anterior SIGUE VALIENDO. Es la decisión expresa de CU-129 y
        // la diferencia deliberada con CU-128: aquí el usuario acreditó su
        // identidad con la contraseña actual, de modo que cerrarle sus otras
        // sesiones sería una molestia sin beneficio de seguridad.
        assertThatCode(() -> validar.ejecutar(sesionPrevia.token())).doesNotThrowAnyException();

        var nueva = autenticar.ejecutar(new AutenticarCuenta.Peticion(
                CORREO_ADMIN, c("orquidea-de-monteverde-2026"), "127.0.0.1"));
        assertThat(nueva.tipoSesion()).isEqualTo(TipoSesion.PLENA);
        assertThat(nueva.debeCambiarContrasena()).isFalse();
    }

    @Test
    @Order(9)
    @DisplayName("RF-USR-08 · no se puede reutilizar la contraseña anterior")
    void noSePuedeReutilizarLaAnterior() {
        var cuenta = cuentas.porIdentificador(IdentificadorAcceso.de(CORREO_ADMIN)).orElseThrow();
        assertThatThrownBy(() -> cambiar.ejecutar(new CambiarContrasena.Peticion(
                cuenta.id().orElseThrow(),
                c("orquidea-de-monteverde-2026"),
                c(CEDULA_ADMIN), null)))
                .isInstanceOf(ContrasenaNoCumplePolitica.class);
    }

    @Test
    @Order(10)
    @DisplayName("RF-USR-09 · cinco fallos bloquean la cuenta")
    void cincoFallosBloquean() {
        for (int i = 0; i < 5; i++) {
            catchThrowable(() -> autenticar.ejecutar(
                    new AutenticarCuenta.Peticion(CORREO_RESPALDO, c("clave-equivocada"), "10.0.0.9")));
        }
        assertThatThrownBy(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO_RESPALDO, c(CLAVE_RESPALDO), "10.0.0.9")))
                .isInstanceOf(CuentaBloqueada.class);

        // Con la contraseña CORRECTA el sistema ya puede decir que está
        // bloqueada: quien llega hasta aquí demostró conocer la credencial.
        var cuenta = cuentas.porIdentificador(IdentificadorAcceso.de(CORREO_RESPALDO)).orElseThrow();
        cuenta.desbloquear();
        cuentas.guardar(cuenta);
    }

    @Test
    @Order(10)
    @DisplayName("CU-001 · una cuenta bloqueada NO se delata ante una contraseña errónea")
    void laCuentaBloqueadaNoSeDelata() {
        for (int i = 0; i < 5; i++) {
            catchThrowable(() -> autenticar.ejecutar(
                    new AutenticarCuenta.Peticion(CORREO_RESPALDO, c("clave-equivocada"), "10.0.0.9")));
        }

        // Con contraseña errónea la respuesta debe ser IDÉNTICA a la de un correo
        // que no existe. Responder «cuenta bloqueada» aquí confirmaría que ese
        // correo está registrado sin conocer ninguna credencial: es el vector de
        // enumeración que CU-001 prohíbe en su nota sobre el orden de los pasos.
        Throwable bloqueadaConClaveMala = catchThrowable(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion(CORREO_RESPALDO, c("otra-clave-mala"), "10.0.0.9")));
        Throwable inexistente = catchThrowable(() -> autenticar.ejecutar(
                new AutenticarCuenta.Peticion("nadie.en.absoluto@recuca.com", c("otra-clave-mala"), "10.0.0.9")));

        assertThat(bloqueadaConClaveMala).isInstanceOf(CredencialesInvalidas.class);
        assertThat(inexistente).isInstanceOf(CredencialesInvalidas.class);
        assertThat(bloqueadaConClaveMala.getMessage()).isEqualTo(inexistente.getMessage());

        var cuenta = cuentas.porIdentificador(IdentificadorAcceso.de(CORREO_RESPALDO)).orElseThrow();
        cuenta.desbloquear();
        cuentas.guardar(cuenta);
    }

    @Test
    @Order(11)
    @DisplayName("RF-USR-10 · cerrar sesión invalida el token en el servidor")
    void cerrarSesionInvalidaElToken() {
        var r = autenticar.ejecutar(new AutenticarCuenta.Peticion(
                CORREO_ADMIN, c("orquidea-de-monteverde-2026"), "127.0.0.1"));
        assertThatCode(() -> validar.ejecutar(r.token())).doesNotThrowAnyException();

        cerrar.ejecutar(r.token());
        assertThatThrownBy(() -> validar.ejecutar(r.token())).isInstanceOf(SesionInvalida.class);

        // Idempotente: cerrar dos veces no es un error.
        assertThatCode(() -> cerrar.ejecutar(r.token())).doesNotThrowAnyException();
    }

    @Test
    @Order(12)
    @DisplayName("RN-07 · la bitácora registra los éxitos y también los fallos")
    void laBitacoraRegistraTodo() {
        Integer exitos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'SESION_INICIADA'",
                Integer.class);
        Integer fallos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'AUTENTICACION_FALLIDA'",
                Integer.class);
        Integer bloqueos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'CUENTA_BLOQUEADA'",
                Integer.class);

        assertThat(exitos).isPositive();
        assertThat(fallos).isPositive();     // RF-USR-04: los fallos también se auditan
        assertThat(bloqueos).isPositive();
    }

    @Test
    @Order(13)
    @DisplayName("Anexo H · ningún asiento contiene contraseñas, hashes ni tokens")
    void laBitacoraNoContieneSecretos() {
        Integer sospechosos = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                WHERE coalesce(valor_anterior::text,'') || coalesce(valor_nuevo::text,'')
                      || coalesce(motivo,'') ~* '(bcrypt|argon|\\$2a\\$|token|contrasena_hash)'
                """, Integer.class);
        assertThat(sospechosos).isZero();
    }

    @Test
    @Order(14)
    @DisplayName("RF-USR-14 · el uso de la cuenta de respaldo queda registrado")
    void elUsoDelRespaldoSeRegistra() {
        autenticar.ejecutar(new AutenticarCuenta.Peticion(CORREO_RESPALDO, c(CLAVE_RESPALDO), "10.0.0.9"));
        Integer usos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'ACCESO_CON_CUENTA_DE_RESPALDO'",
                Integer.class);
        assertThat(usos).isPositive();
    }
}
