package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CuentaAccesoJpa extends JpaRepository<CuentaAccesoEntidad, Long> {

    // La columna es citext, así que la comparación ya es insensible a mayúsculas
    // en la base. El dominio además normaliza a minúsculas al construir el
    // IdentificadorAcceso, de modo que las dos capas coinciden.
    Optional<CuentaAccesoEntidad> findByIdentificadorAcceso(String identificadorAcceso);

    Optional<CuentaAccesoEntidad> findByEmpleadoId(Long empleadoId);

    @Query("select count(c) > 0 from CuentaAccesoEntidad c where c.rol = 'ADMINISTRADOR' and c.tipoCuenta = 'PRINCIPAL'")
    boolean existeAdministradorPrincipal();

    @Query("select count(c) > 0 from CuentaAccesoEntidad c where c.tipoCuenta = 'RESPALDO'")
    boolean existeCuentaDeRespaldo();

    @Query("select count(c) from CuentaAccesoEntidad c where c.rol = :rol")
    long contarPorRol(@org.springframework.data.repository.query.Param("rol") String rol);

    Optional<CuentaAccesoEntidad> findByTipoCuenta(String tipoCuenta);

    Optional<CuentaAccesoEntidad> findByRolAndTipoCuenta(String rol, String tipoCuenta);
}
