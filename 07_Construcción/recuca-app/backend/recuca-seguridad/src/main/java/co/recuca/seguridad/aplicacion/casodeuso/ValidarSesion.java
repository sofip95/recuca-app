package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.*;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.aplicacion.puerto.GeneradorDeTokens;
import co.recuca.seguridad.aplicacion.puerto.SesionRepositorio;
import co.recuca.seguridad.dominio.*;
import co.recuca.seguridad.dominio.error.CuentaDeshabilitada;
import co.recuca.seguridad.dominio.error.SesionInvalida;

import java.time.Instant;

/**
 * Resuelve un token en la cuenta que lo posee, y refresca la ventana de
 * inactividad. Lo invoca el filtro de autenticación en cada petición.
 *
 * <p>Vuelve a comprobar el estado de la cuenta en cada petición, no solo al
 * iniciar sesión. Sin eso, un empleado retirado a las 10:05 seguiría operando
 * con la sesión que abrió a las 9:50 hasta que expirara, y RF-USR-11 exige que
 * el cierre sea inmediato.</p>
 */
public class ValidarSesion {

    private final SesionRepositorio sesiones;
    private final CuentaAccesoRepositorio cuentas;
    private final GeneradorDeTokens tokens;
    private final Auditor auditor;
    private final Reloj reloj;

    public ValidarSesion(SesionRepositorio sesiones, CuentaAccesoRepositorio cuentas,
                         GeneradorDeTokens tokens, Auditor auditor, Reloj reloj) {
        this.sesiones = sesiones;
        this.cuentas = cuentas;
        this.tokens = tokens;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    public record SesionValidada(CuentaAcceso cuenta, Sesion sesion) {
        public boolean restringida() {
            return sesion.esRestringida();
        }
    }

    public SesionValidada ejecutar(TokenDeSesion token) {
        Instant ahora = reloj.ahora();
        String huella = tokens.huella(token);

        Sesion sesion = sesiones.porHuellaDeToken(huella).orElseThrow(SesionInvalida::new);

        if (sesion.expiradaA(ahora)) {
            // Se retira en el acto: mantenerla haría que la tabla creciera con
            // sesiones muertas y que cada validación tuviera que descartarlas.
            sesiones.eliminarPorHuellaDeToken(huella);

            // CU-002 FA-01 pide registrar el cierre DIFERENCIÁNDOLO como
            // expiración. Sin el motivo, la bitácora mostraría una sesión que
            // se cierra sin que nadie la cerrara, y no habría forma de saber si
            // fue inactividad o un cierre que el usuario no recuerda.
            auditor.registrar(asiento(sesion, "Cierre automático por inactividad (RF-USR-10)"));
            throw new SesionInvalida();
        }

        CuentaAcceso cuenta = cuentas.porId(sesion.cuentaAccesoId()).orElseThrow(SesionInvalida::new);
        if (cuenta.estado() != EstadoCuenta.HABILITADA) {
            sesiones.eliminarTodasDeLaCuenta(sesion.cuentaAccesoId());
            auditor.registrar(asiento(sesion, "Sesión cerrada: la cuenta dejó de estar habilitada"));
            throw new CuentaDeshabilitada();
        }

        sesion.refrescar(ahora);
        sesiones.guardar(sesion);

        return new SesionValidada(cuenta, sesion);
    }

    private AsientoAuditoria asiento(Sesion sesion, String motivo) {
        return new AsientoAuditoria(
                AccionAuditable.SESION_CERRADA, ResultadoDeLaAccion.EXITOSO,
                "sesion", sesion.id().map(id -> id.valor()).orElse(null),
                sesion.cuentaAccesoId(), null, false, null,
                null, null, motivo, OrigenDelCambio.SISTEMA, sesion.direccionOrigen());
    }
}
