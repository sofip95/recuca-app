package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.CorreccionDeCorreoDeAcceso;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.dominio.CuentaAcceso;
import org.springframework.stereotype.Component;

/**
 * Resuelve el puerto {@link CorreccionDeCorreoDeAcceso} delegando en CU-003 FA-01.
 *
 * <p>Es el simétrico de {@code AccesoDelEmpleadoJdbc}: aquel <b>lee</b> de M01
 * para que M02 decida si el correo es editable; este <b>escribe</b> en M01 cuando
 * M02 ya decidió que lo era. Los dos contextos siguen sin conocerse —este módulo
 * es el único que ve a ambos— y aquí no se reimplementa nada:
 * {@link CrearCuentaDeEmpleado#corregirCorreo} ya hace la comprobación de
 * unicidad del correo (FE-01 de CU-003), el cambio de identificador, la reemisión
 * de la credencial inicial con fecha nueva y el reenvío del aviso.</p>
 *
 * <p>Si el empleado no tiene cuenta, no hay identidad de acceso que corregir y se
 * sale en silencio: es lo que CU-008 FA-01 describe —«si existe cuenta
 * creada…»— y el estado sin cuenta es válido (DEC-017).</p>
 *
 * <p>No lleva {@code @Transactional} propio: se invoca desde dentro de la
 * transacción de {@code EditarEmpleado} y debe participar en ella, para que un
 * {@code CORREO_YA_ASOCIADO} revierta también la edición de la ficha.</p>
 */
@Component
public class CorreccionDeCorreoDeAccesoConM01 implements CorreccionDeCorreoDeAcceso {

    private final CuentaAccesoRepositorio cuentas;
    private final CrearCuentaDeEmpleado crearCuenta;

    public CorreccionDeCorreoDeAccesoConM01(CuentaAccesoRepositorio cuentas,
                                            CrearCuentaDeEmpleado crearCuenta) {
        this.cuentas = cuentas;
        this.crearCuenta = crearCuenta;
    }

    @Override
    public void corregirCorreoAntesDelPrimerIngreso(EmpleadoId empleadoId, String correoNuevo,
                                                    ActorDeLaOperacion actor) {
        cuentas.porEmpleado(empleadoId)
                .flatMap(CuentaAcceso::id)
                .ifPresent(cuentaId -> crearCuenta.corregirCorreo(
                        cuentaId, correoNuevo, actor == null ? null : actor.cuentaId()));
    }
}
