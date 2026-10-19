package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.dominio.EstadoCuenta;

import java.util.Optional;

/**
 * Consulta de apoyo, sin CU propio: dado un empleado, su cuenta de acceso si
 * la tiene. La usa {@code EnvioAFirmaControlador} (M15) para resolver el
 * {@code cuentaAccesoId} de un firmante a partir del empleado que el
 * administrador elige en pantalla — M15 pide firmantes por
 * {@code cuenta_acceso.id}, no por {@code empleado.id}, y hasta ahora ningún
 * punto del frontend exponía esa relación.
 */
public class ConsultarCuentaDeEmpleado {

    private final CuentaAccesoRepositorio cuentas;

    public ConsultarCuentaDeEmpleado(CuentaAccesoRepositorio cuentas) {
        this.cuentas = cuentas;
    }

    public record CuentaDelEmpleado(CuentaAccesoId cuentaId, boolean habilitada) {}

    public Optional<CuentaDelEmpleado> ejecutar(EmpleadoId empleadoId) {
        return cuentas.porEmpleado(empleadoId)
                .map(c -> new CuentaDelEmpleado(c.id().orElseThrow(), c.estado() == EstadoCuenta.HABILITADA));
    }
}
