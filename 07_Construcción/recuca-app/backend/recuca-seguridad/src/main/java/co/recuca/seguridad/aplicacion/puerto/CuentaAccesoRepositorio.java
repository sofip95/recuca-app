package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.IdentificadorAcceso;
import co.recuca.seguridad.dominio.Rol;

import java.util.Optional;

/** Puerto de persistencia del agregado {@link CuentaAcceso}. */
public interface CuentaAccesoRepositorio {

    Optional<CuentaAcceso> porIdentificador(IdentificadorAcceso identificador);

    Optional<CuentaAcceso> porId(CuentaAccesoId id);

    Optional<CuentaAcceso> porEmpleado(EmpleadoId empleadoId);

    boolean existeAdministradorPrincipal();

    /**
     * La cuenta administradora principal, para encaminar allí los eventos
     * dirigidos a ADM (CU-119 de M14). Nunca la cuenta de respaldo: esa es
     * de emergencia y no recibe notificaciones de rutina (RF-USR-14).
     */
    Optional<CuentaAcceso> administradorPrincipal();

    boolean existeCuentaDeRespaldo();

    /** CU-006 paso 2: número de cuentas por rol. */
    long contarPorRol(Rol rol);

    /**
     * CU-006 FA-01. Devuelve la existencia de la cuenta de respaldo y la fecha de
     * su último uso, y NADA más: no hay campo donde quepan sus credenciales
     * (RF-USR-14, criterio de aceptación 3).
     */
    record ResumenDeRespaldo(String identificador, java.time.Instant ultimoUso) {}

    Optional<ResumenDeRespaldo> resumenDeLaCuentaDeRespaldo();

    /** Devuelve la cuenta con su identificador asignado si era nueva. */
    CuentaAcceso guardar(CuentaAcceso cuenta);
}
