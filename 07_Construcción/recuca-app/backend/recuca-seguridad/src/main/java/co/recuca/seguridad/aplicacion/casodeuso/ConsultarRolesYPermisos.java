package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.dominio.MatrizDePermisos;
import co.recuca.seguridad.dominio.Rol;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * CU-006 · Administrar roles y permisos —que es, en realidad, <b>consultarlos</b>.
 *
 * <p>Trazabilidad: RF-USR-02, RF-USR-03, RN-06, RN-07.</p>
 *
 * <p>El nombre del caso de uso dice «administrar», pero su alcance, fijado en la
 * propia especificación, es de consulta: el sistema tiene dos roles fijos y
 * ningún requisito contempla crear otros ni redefinir permisos. Esta clase no
 * expone ningún método de escritura, y esa ausencia es el criterio de aceptación
 * 2 del caso de uso.</p>
 */
public class ConsultarRolesYPermisos {

    private final CuentaAccesoRepositorio cuentas;

    public ConsultarRolesYPermisos(CuentaAccesoRepositorio cuentas) {
        this.cuentas = cuentas;
    }

    public record ResumenDeRol(Rol rol, long cuentas) {}

    /**
     * FA-01 · La cuenta de respaldo se muestra por su existencia y su último uso.
     * <b>Nunca sus credenciales</b> (RF-USR-14): este registro no tiene ningún
     * campo donde pudieran caber.
     */
    public record CuentaDeRespaldo(boolean existe, String identificador, Instant ultimoUso) {}

    public record Respuesta(List<ResumenDeRol> roles,
                            List<MatrizDePermisos.Permiso> permisos,
                            CuentaDeRespaldo respaldo) {}

    public Respuesta ejecutar() {
        List<ResumenDeRol> roles = List.of(
                new ResumenDeRol(Rol.ADMINISTRADOR, cuentas.contarPorRol(Rol.ADMINISTRADOR)),
                new ResumenDeRol(Rol.EMPLEADO, cuentas.contarPorRol(Rol.EMPLEADO)));

        Optional<CuentaAccesoRepositorio.ResumenDeRespaldo> respaldo = cuentas.resumenDeLaCuentaDeRespaldo();

        return new Respuesta(roles, MatrizDePermisos.permisos(),
                respaldo.map(r -> new CuentaDeRespaldo(true, r.identificador(), r.ultimoUso()))
                        .orElse(new CuentaDeRespaldo(false, null, null)));
    }
}
