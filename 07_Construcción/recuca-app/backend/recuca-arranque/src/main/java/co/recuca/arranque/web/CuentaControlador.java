package co.recuca.arranque.web;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.seguridad.aplicacion.casodeuso.*;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * Cuentas de acceso: CU-003, CU-006 y CU-130.
 *
 * <p>Todo el controlador exige rol administrador. La comprobación va con
 * {@code @PreAuthorize} en el servidor y no solo ocultando opciones en la
 * interfaz: RN-02 y la matriz de §5.3 se aplican donde no se pueden esquivar.</p>
 */
@RestController
@RequestMapping("/api/seguridad/cuentas")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CuentaControlador {

    private final CrearCuentaDeEmpleado crear;
    private final RestablecerAccesoDeEmpleado restablecer;
    private final ConsultarRolesYPermisos roles;
    private final ConsultarCuentaDeEmpleado cuentaDeEmpleado;

    public CuentaControlador(CrearCuentaDeEmpleado crear, RestablecerAccesoDeEmpleado restablecer,
                             ConsultarRolesYPermisos roles, ConsultarCuentaDeEmpleado cuentaDeEmpleado) {
        this.crear = crear;
        this.restablecer = restablecer;
        this.roles = roles;
        this.cuentaDeEmpleado = cuentaDeEmpleado;
    }

    private static CuentaAccesoId actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return cuenta.id().orElseThrow();
    }

    public record PeticionCrear(long empleadoId) {}

    public record RespuestaCuenta(long cuentaId, String identificador,
                                  Instant credencialCaducaEl, boolean avisoEnviado) {}

    /** CU-003 · Crear cuenta de acceso individual. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaCuenta crear(@RequestBody PeticionCrear cuerpo, HttpServletRequest http) {
        var r = crear.ejecutar(new CrearCuentaDeEmpleado.Peticion(
                EmpleadoId.de(cuerpo.empleadoId()), actor(http)));
        return new RespuestaCuenta(r.cuentaId().valor(), r.identificador(),
                r.credencialCaducaEl(), r.avisoEnviado());
    }

    public record PeticionCorregirCorreo(@NotBlank String correoNuevo) {}

    /** CU-003 FA-01 · Corregir el correo antes del primer ingreso. */
    @PatchMapping("/{cuentaId}/correo")
    public RespuestaCuenta corregirCorreo(@PathVariable long cuentaId,
                                          @RequestBody PeticionCorregirCorreo cuerpo,
                                          HttpServletRequest http) {
        var r = crear.corregirCorreo(CuentaAccesoId.de(cuentaId), cuerpo.correoNuevo(), actor(http));
        return new RespuestaCuenta(r.cuentaId().valor(), r.identificador(),
                r.credencialCaducaEl(), r.avisoEnviado());
    }

    public record RespuestaRestablecimiento(Instant credencialCaducaEl, int sesionesCerradas,
                                            boolean avisoEnviado) {}

    /** CU-130 · Restablecer la contraseña de un empleado. */
    @PostMapping("/empleado/{empleadoId}/restablecimiento")
    public RespuestaRestablecimiento restablecer(@PathVariable long empleadoId, HttpServletRequest http) {
        var r = restablecer.ejecutar(new RestablecerAccesoDeEmpleado.Peticion(
                EmpleadoId.de(empleadoId), actor(http)));
        return new RespuestaRestablecimiento(r.credencialCaducaEl(), r.sesionesCerradas(), r.avisoEnviado());
    }

    /** CU-006 · Consultar roles y su matriz de permisos. */
    @GetMapping("/roles")
    public ConsultarRolesYPermisos.Respuesta roles() {
        return roles.ejecutar();
    }

    public record RespuestaCuentaDelEmpleado(long cuentaId, boolean habilitada) {}

    /**
     * Resuelve el {@code cuentaAccesoId} de un empleado. Sin CU propio: lo usa
     * la pantalla de envío a firma (M15) para traducir el empleado que el
     * administrador busca y elige a lo que {@code EnvioAFirmaControlador} pide
     * como firmante. 404 si el empleado no tiene cuenta de acceso.
     */
    @GetMapping("/empleado/{empleadoId}")
    public RespuestaCuentaDelEmpleado porEmpleado(@PathVariable long empleadoId) {
        return cuentaDeEmpleado.ejecutar(EmpleadoId.de(empleadoId))
                .map(c -> new RespuestaCuentaDelEmpleado(c.cuentaId().valor(), c.habilitada()))
                .orElseThrow(() -> new RecursoNoEncontrado("Ese empleado no tiene cuenta de acceso."));
    }
}
