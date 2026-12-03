package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.*;
import co.recuca.compartido.dominio.*;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.*;

import java.time.Instant;

/**
 * CU-130 · Restablecer la contraseña de un empleado.
 *
 * <p>Trazabilidad: RF-USR-07, RF-USR-13, RN-07, RN-11, RN-19, RN-20.</p>
 *
 * <p>Devuelve el acceso a quien perdió su contraseña, quedó bloqueado o dejó
 * caducar su credencial inicial. La contraseña vuelve a ser la cédula, con
 * caducidad de treinta días y cambio obligatorio.</p>
 *
 * <p><b>El administrador no puede restablecerse a sí mismo.</b> Lo fija la nota
 * final del caso de uso, y el motivo es que sería una puerta trasera: una sesión
 * administrativa secuestrada podría fijar la contraseña de la cuenta
 * administradora a un valor conocido —la cédula— y conservar el acceso después
 * de que al titular le cierren la sesión. Si el administrador pierde su acceso,
 * la vía es la recuperación por correo (CU-128) o la cuenta de respaldo.</p>
 */
public class RestablecerAccesoDeEmpleado {

    private final CuentaAccesoRepositorio cuentas;
    private final SesionRepositorio sesiones;
    private final CifradorDeContrasenas cifrador;
    private final ProveedorDeCredencialesIniciales credenciales;
    private final EstadoDelEmpleado estadoDelEmpleado;
    private final NotificadorDeSeguridad notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public RestablecerAccesoDeEmpleado(CuentaAccesoRepositorio cuentas, SesionRepositorio sesiones,
                                       CifradorDeContrasenas cifrador,
                                       ProveedorDeCredencialesIniciales credenciales,
                                       EstadoDelEmpleado estadoDelEmpleado,
                                       NotificadorDeSeguridad notificador, Auditor auditor, Reloj reloj) {
        this.cuentas = cuentas;
        this.sesiones = sesiones;
        this.cifrador = cifrador;
        this.credenciales = credenciales;
        this.estadoDelEmpleado = estadoDelEmpleado;
        this.notificador = notificador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    public record Peticion(EmpleadoId empleadoId, CuentaAccesoId ejecutadaPor) {}

    public record Respuesta(Instant credencialCaducaEl, int sesionesCerradas, boolean avisoEnviado) {}

    public Respuesta ejecutar(Peticion peticion) {
        Instant ahora = reloj.ahora();

        // FE-02: solo los empleados activos tienen cuenta habilitada (RN-11).
        EstadoDelEmpleado.Ficha ficha = estadoDelEmpleado.de(peticion.empleadoId())
                .orElseThrow(() -> new RecursoNoEncontrado("El empleado no existe."));
        if (!ficha.activo()) {
            throw new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                    "Solo los empleados activos pueden tener cuenta habilitada (RN-11).");
        }

        // FE-01: sin cuenta no hay nada que restablecer.
        CuentaAcceso cuenta = cuentas.porEmpleado(peticion.empleadoId())
                .orElseThrow(() -> new ReglaDeNegocioViolada("EMPLEADO_SIN_CUENTA",
                        "El empleado no tiene cuenta que restablecer. Créela primero (CU-003)."));

        if (cuenta.rol() == Rol.ADMINISTRADOR) {
            throw new ReglaDeNegocioViolada("ADMINISTRADOR_NO_SE_RESTABLECE",
                    "Este caso de uso opera sobre cuentas de empleado. Si el administrador perdió "
                            + "el acceso, la vía es la recuperación por correo o la cuenta de respaldo.");
        }

        // Pasos 4 a 6: reemitir la credencial, marcar el cambio obligatorio y
        // levantar el bloqueo. Van juntos dentro del agregado por el mismo motivo
        // que en CU-003: no puede existir un instante con la credencial nueva y
        // sin la marca de cambio obligatorio.
        try (ContrasenaEnClaro credencial = credenciales.credencialInicialDe(peticion.empleadoId())) {
            cuenta.reemitirCredencialInicial(cifrador.cifrar(credencial), ahora);
        }
        CuentaAcceso persistida = cuentas.guardar(cuenta);

        // Paso 7: aquí sí se cierran todas las sesiones. Si el motivo del
        // restablecimiento fue un acceso indebido, dejar viva una sesión abierta
        // lo dejaría todo igual.
        int cerradas = sesiones.eliminarTodasDeLaCuenta(persistida.id().orElseThrow());

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.CONTRASENA_RESTABLECIDA, ResultadoDeLaAccion.EXITOSO,
                "cuenta_acceso", persistida.id().map(CuentaAccesoId::valor).orElse(null),
                peticion.ejecutadaPor(), Rol.ADMINISTRADOR.name(), false,
                peticion.empleadoId(), null, null,
                "Restablecimiento por el administrador. Sesiones cerradas: " + cerradas,
                OrigenDelCambio.ADMINISTRADOR, null));

        // FE-03: el restablecimiento se mantiene aunque el aviso no llegue.
        boolean avisoEnviado;
        try {
            // DEC-205 · verdadero solo si el correo le llegó al titular.
            avisoEnviado = notificador.credencialInicialEmitida(persistida);
        } catch (RuntimeException e) {
            avisoEnviado = false;
            auditor.registrar(new AsientoAuditoria(
                    AccionAuditable.CREDENCIAL_INICIAL_REEMITIDA, ResultadoDeLaAccion.FALLIDO,
                    "cuenta_acceso", persistida.id().map(CuentaAccesoId::valor).orElse(null),
                    peticion.ejecutadaPor(), Rol.ADMINISTRADOR.name(), false,
                    peticion.empleadoId(), null, null,
                    "No se pudo enviar el aviso; el restablecimiento quedó aplicado",
                    OrigenDelCambio.ADMINISTRADOR, null));
        }

        return new Respuesta(persistida.credencialInicial().map(CredencialInicial::caducaEl).orElse(null),
                cerradas, avisoEnviado);
    }
}
