package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.seguridad.dominio.Sesion;

import java.time.Instant;
import java.util.Optional;

public interface SesionRepositorio {

    Optional<Sesion> porHuellaDeToken(String tokenHash);

    Sesion guardar(Sesion sesion);

    /** Cierre explícito de sesión (RF-USR-10). Elimina la fila; el hecho queda en la bitácora. */
    void eliminarPorHuellaDeToken(String tokenHash);

    /** RF-USR-11: el retiro del empleado cierra de inmediato todas sus sesiones. */
    int eliminarTodasDeLaCuenta(CuentaAccesoId cuentaAccesoId);

    /**
     * Eleva una sesión restringida a plena (CU-129 paso 9), conservando su token.
     *
     * @return true si la sesión existía y quedó elevada
     */
    boolean elevarAPlena(String tokenHash);

    /** Aseo de sesiones caducadas; lo invoca el proceso programado, no una petición del usuario. */
    int eliminarExpiradas(Instant corte);
}
