package co.recuca.seguridad.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.seguridad.dominio.error.CredencialInicialCaducada;
import co.recuca.seguridad.dominio.error.CuentaBloqueada;
import co.recuca.seguridad.dominio.error.CuentaDeshabilitada;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Agregado CuentaAcceso")
class CuentaAccesoTest {

    private static final Instant T0 = Instant.parse("2026-08-20T14:00:00Z");
    private static final EmpleadoId EMPLEADO = EmpleadoId.de(1);

    private CuentaAcceso cuentaDeEmpleado() {
        return CuentaAcceso.nueva(EMPLEADO, IdentificadorAcceso.de("ana@recuca.com"),
                new ContrasenaHash("{bcrypt}$2a$10$x"), Rol.EMPLEADO, TipoCuenta.PRINCIPAL, T0);
    }

    @Nested
    @DisplayName("RF-USR-16 · Forma de la cuenta de respaldo")
    class Respaldo {

        @Test
        @DisplayName("la cuenta de respaldo se aprovisiona sin empleado")
        void respaldoSinEmpleado() {
            assertThatCode(() -> CuentaAcceso.nueva(null, IdentificadorAcceso.de("respaldo@recuca.com"),
                    new ContrasenaHash("h"), Rol.ADMINISTRADOR, TipoCuenta.RESPALDO, T0))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("una cuenta de respaldo CON empleado es inválida")
        void respaldoConEmpleadoEsInvalido() {
            assertThatThrownBy(() -> CuentaAcceso.nueva(EMPLEADO, IdentificadorAcceso.de("r@recuca.com"),
                    new ContrasenaHash("h"), Rol.ADMINISTRADOR, TipoCuenta.RESPALDO, T0))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("sin empleado asociado");
        }

        @Test
        @DisplayName("una cuenta principal SIN empleado es inválida")
        void principalSinEmpleadoEsInvalido() {
            assertThatThrownBy(() -> CuentaAcceso.nueva(null, IdentificadorAcceso.de("x@recuca.com"),
                    new ContrasenaHash("h"), Rol.EMPLEADO, TipoCuenta.PRINCIPAL, T0))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }

        @Test
        @DisplayName("la cuenta de respaldo debe tener rol administrador")
        void respaldoExigeRolAdministrador() {
            assertThatThrownBy(() -> CuentaAcceso.nueva(null, IdentificadorAcceso.de("r@recuca.com"),
                    new ContrasenaHash("h"), Rol.EMPLEADO, TipoCuenta.RESPALDO, T0))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("acceso administrativo");
        }
    }

    @Nested
    @DisplayName("RF-USR-09 · Bloqueo por intentos fallidos")
    class Bloqueos {

        @Test
        @DisplayName("cuatro fallos no bloquean; el quinto sí")
        void bloqueaAlQuintoIntento() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            for (int i = 0; i < 4; i++) {
                cuenta.registrarIntentoFallido(T0);
            }
            assertThatCode(() -> cuenta.exigirQuePuedeAbrirSesion(T0)).doesNotThrowAnyException();

            cuenta.registrarIntentoFallido(T0);
            assertThatThrownBy(() -> cuenta.exigirQuePuedeAbrirSesion(T0))
                    .isInstanceOf(CuentaBloqueada.class);
        }

        @Test
        @DisplayName("el bloqueo se levanta solo a los quince minutos")
        void elBloqueoExpira() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            for (int i = 0; i < 5; i++) {
                cuenta.registrarIntentoFallido(T0);
            }
            assertThatThrownBy(() -> cuenta.exigirQuePuedeAbrirSesion(T0.plus(Duration.ofMinutes(14))))
                    .isInstanceOf(CuentaBloqueada.class);
            assertThatCode(() -> cuenta.exigirQuePuedeAbrirSesion(T0.plus(Duration.ofMinutes(15))))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("una autenticación exitosa reinicia el contador")
        void exitoReiniciaElContador() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.registrarIntentoFallido(T0);
            cuenta.registrarIntentoFallido(T0);
            cuenta.registrarAutenticacionExitosa(T0);
            assertThat(cuenta.bloqueo().intentosFallidos()).isZero();
        }

        @Test
        @DisplayName("un bloqueo activo no se prolonga con cada intento nuevo")
        void elBloqueoNoSeProlonga() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            for (int i = 0; i < 5; i++) {
                cuenta.registrarIntentoFallido(T0);
            }
            Instant finDelBloqueo = cuenta.bloqueo().bloqueadaHasta();

            // Diez intentos más durante el bloqueo no lo alargan ni un segundo.
            for (int i = 0; i < 10; i++) {
                cuenta.registrarIntentoFallido(T0.plus(Duration.ofMinutes(1)));
            }
            assertThat(cuenta.bloqueo().bloqueadaHasta()).isEqualTo(finDelBloqueo);

            // Si se prolongara, bastaría con teclear contraseñas erróneas cada
            // pocos minutos para dejar a alguien fuera de su cuenta para siempre.
            assertThatCode(() -> cuenta.exigirQuePuedeAbrirSesion(T0.plus(Duration.ofMinutes(15))))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("RF-USR-13 · Credencial inicial")
    class Credencial {

        @Test
        @DisplayName("la cuenta nueva abre sesión RESTRINGIDA")
        void cuentaNuevaAbreSesionRestringida() {
            assertThat(cuentaDeEmpleado().registrarAutenticacionExitosa(T0))
                    .isEqualTo(TipoSesion.RESTRINGIDA);
        }

        @Test
        @DisplayName("tras cambiar la contraseña la sesión pasa a PLENA")
        void trasElCambioLaSesionEsPlena() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.cambiarContrasena(new ContrasenaHash("{bcrypt}$2a$10$y"));
            assertThat(cuenta.registrarAutenticacionExitosa(T0)).isEqualTo(TipoSesion.PLENA);
            assertThat(cuenta.credencialInicial()).isEmpty();
        }

        @Test
        @DisplayName("a los treinta días la credencial inicial caduca")
        void caducaALosTreintaDias() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            assertThatCode(() -> cuenta.exigirQuePuedeAbrirSesion(T0.plus(Duration.ofDays(29))))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> cuenta.exigirQuePuedeAbrirSesion(T0.plus(Duration.ofDays(30))))
                    .isInstanceOf(CredencialInicialCaducada.class);
        }

        @Test
        @DisplayName("quien ya cambió la contraseña no se ve afectado por esa caducidad")
        void trasElCambioNoCaduca() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.cambiarContrasena(new ContrasenaHash("{bcrypt}$2a$10$y"));
            assertThatCode(() -> cuenta.exigirQuePuedeAbrirSesion(T0.plus(Duration.ofDays(400))))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("la reemisión reinicia la ventana y vuelve a exigir el cambio")
        void reemisionReiniciaLaVentana() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.cambiarContrasena(new ContrasenaHash("{bcrypt}$2a$10$y"));
            Instant despues = T0.plus(Duration.ofDays(100));
            cuenta.reemitirCredencialInicial(new ContrasenaHash("{bcrypt}$2a$10$z"), despues);

            assertThat(cuenta.cambioObligatorioPendiente()).isTrue();
            assertThat(cuenta.credencialInicial()).isPresent();
            assertThatCode(() -> cuenta.exigirQuePuedeAbrirSesion(despues.plus(Duration.ofDays(29))))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("RF-USR-01 · Inmutabilidad del correo")
    class Correo {

        @Test
        @DisplayName("se puede corregir antes del primer ingreso")
        void corregibleAntesDelPrimerIngreso() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.corregirIdentificador(IdentificadorAcceso.de("ana.gomez@recuca.com"));
            assertThat(cuenta.identificador().valor()).isEqualTo("ana.gomez@recuca.com");
        }

        @Test
        @DisplayName("deja de ser corregible tras el primer ingreso")
        void inmutableTrasElPrimerIngreso() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.registrarAutenticacionExitosa(T0);
            assertThatThrownBy(() -> cuenta.corregirIdentificador(IdentificadorAcceso.de("otra@recuca.com")))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("identidad de acceso");
        }

        @Test
        @DisplayName("el segundo ingreso no reescribe la marca del primero")
        void elPrimerIngresoSeFijaUnaSolaVez() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.registrarAutenticacionExitosa(T0);
            cuenta.registrarAutenticacionExitosa(T0.plus(Duration.ofDays(5)));
            assertThat(cuenta.primerIngresoEn()).contains(T0);
        }
    }

    @Nested
    @DisplayName("RN-11 · Estado de la cuenta")
    class Estado {

        @Test
        @DisplayName("una cuenta deshabilitada no puede autenticarse")
        void deshabilitadaNoAutentica() {
            CuentaAcceso cuenta = cuentaDeEmpleado();
            cuenta.deshabilitar();
            assertThatThrownBy(() -> cuenta.exigirQuePuedeAbrirSesion(T0))
                    .isInstanceOf(CuentaDeshabilitada.class);
        }
    }

    @Test
    @DisplayName("toString no expone el hash ni la credencial")
    void toStringNoFiltraSecretos() {
        CuentaAcceso cuenta = CuentaAcceso.rehidratar(CuentaAccesoId.de(1), EMPLEADO,
                IdentificadorAcceso.de("ana@recuca.com"),
                new ContrasenaHash("{bcrypt}$2a$10$SECRETO_QUE_NO_DEBE_APARECER"),
                Rol.EMPLEADO, TipoCuenta.PRINCIPAL, EstadoCuenta.HABILITADA,
                false, null, Bloqueo.LIMPIO, T0);

        assertThat(cuenta.toString()).doesNotContain("SECRETO_QUE_NO_DEBE_APARECER");
        assertThat(cuenta.contrasenaHash().toString()).doesNotContain("SECRETO_QUE_NO_DEBE_APARECER");
    }
}
