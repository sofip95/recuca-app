package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.*;

import java.time.Instant;

/**
 * CU-133 · Aprovisionar las cuentas administradoras.
 *
 * <p><b>Este caso de uso se ejecuta antes que cualquier otro del sistema</b>
 * (Catálogo de Casos de Uso §7): sin él no existe la primera cuenta desde la
 * cual operar. Después queda inaccesible, y lo que lo cierra no es una bandera
 * en la configuración —que alguien puede volver a poner— sino el propio estado
 * de la base: el índice único parcial {@code uq_cuenta_admin_principal} hace que
 * un segundo aprovisionamiento no pueda completarse aunque se invoque.</p>
 *
 * <p>Trazabilidad: RF-USR-02, RF-USR-14, RF-USR-16, RN-06, DEC-025.</p>
 *
 * <h2>Sobre las credenciales</h2>
 * <p>RF-USR-16 es explícito: ninguna de las dos credenciales se incorpora al
 * código fuente, a los archivos de configuración ni a los repositorios. Por eso
 * este caso de uso <b>recibe</b> las credenciales en la petición en lugar de
 * leerlas de ninguna parte, y quien lo invoca debe obtenerlas de un gestor de
 * secretos o de una entrada manual en la puesta en marcha. La credencial de la
 * cuenta principal es la cédula del empleado de RRHH (RF-USR-13); la de respaldo
 * la custodia la gerencia fuera del sistema (RF-USR-14).</p>
 */
public class AprovisionarCuentasAdministradoras {

    private final CuentaAccesoRepositorio cuentas;
    private final CifradorDeContrasenas cifrador;
    private final NotificadorDeSeguridad notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public AprovisionarCuentasAdministradoras(CuentaAccesoRepositorio cuentas,
                                              CifradorDeContrasenas cifrador,
                                              NotificadorDeSeguridad notificador,
                                              Auditor auditor, Reloj reloj) {
        this.cuentas = cuentas;
        this.cifrador = cifrador;
        this.notificador = notificador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    /**
     * @param empleadoIdAdministrador empleado que ejerce las funciones de RRHH y SST
     * @param correoAdministrador     correo del administrador principal, tomado de su ficha
     * @param credencialInicialAdmin  su número de cédula (RF-USR-13)
     * @param correoRespaldo          correo institucional propio, distinto del de cualquier empleado
     * @param credencialRespaldo      credencial custodiada por la gerencia
     */
    public record Peticion(EmpleadoId empleadoIdAdministrador,
                           String correoAdministrador,
                           ContrasenaEnClaro credencialInicialAdmin,
                           String correoRespaldo,
                           ContrasenaEnClaro credencialRespaldo) {}

    public record Respuesta(CuentaAcceso administradorPrincipal, CuentaAcceso respaldo) {}

    public Respuesta ejecutar(Peticion peticion) {
        if (cuentas.existeAdministradorPrincipal() || cuentas.existeCuentaDeRespaldo()) {
            auditor.registrar(asiento(ResultadoDeLaAccion.FALLIDO,
                    "El sistema ya fue aprovisionado; CU-133 no vuelve a ejecutarse."));
            throw new ReglaDeNegocioViolada("SISTEMA_YA_APROVISIONADO",
                    "Las cuentas administradoras ya existen. CU-133 se ejecuta una sola vez (RN-06).");
        }

        IdentificadorAcceso correoAdmin = IdentificadorAcceso.de(peticion.correoAdministrador());
        IdentificadorAcceso correoResp = IdentificadorAcceso.de(peticion.correoRespaldo());

        // RF-USR-16: el correo de la cuenta de respaldo debe ser distinto del de
        // cualquier empleado. La unicidad global la garantiza el índice único;
        // esta comprobación adelanta el caso concreto que el requisito nombra,
        // para que el mensaje diga qué pasó en vez de «violación de restricción».
        if (correoAdmin.equals(correoResp)) {
            throw new ReglaDeNegocioViolada("CORREO_RESPALDO_DUPLICADO",
                    "La cuenta de respaldo necesita un correo institucional propio, "
                            + "distinto del de cualquier empleado (RF-USR-16).");
        }

        Instant ahora = reloj.ahora();

        CuentaAcceso principal = cuentas.guardar(CuentaAcceso.nueva(
                peticion.empleadoIdAdministrador(), correoAdmin,
                cifrador.cifrar(peticion.credencialInicialAdmin()),
                Rol.ADMINISTRADOR, TipoCuenta.PRINCIPAL, ahora));

        CuentaAcceso respaldo = cuentas.guardar(CuentaAcceso.nueva(
                null, correoResp,
                cifrador.cifrar(peticion.credencialRespaldo()),
                Rol.ADMINISTRADOR, TipoCuenta.RESPALDO, ahora));

        auditor.registrar(asiento(ResultadoDeLaAccion.EXITOSO,
                "Aprovisionamiento inicial del sistema (CU-133)."));
        notificador.credencialInicialEmitida(principal);

        return new Respuesta(principal, respaldo);
    }

    private AsientoAuditoria asiento(ResultadoDeLaAccion resultado, String motivo) {
        return new AsientoAuditoria(
                AccionAuditable.CUENTAS_ADMINISTRADORAS_APROVISIONADAS, resultado,
                "cuenta_acceso", null, null, Rol.ADMINISTRADOR.name(), false, null,
                null, null, motivo, OrigenDelCambio.SISTEMA, null);
    }
}
