package co.recuca.empleados.dominio;

/**
 * Estado del vínculo del empleado con la empresa (RN-04, RN-11).
 *
 * <p>Solo dos valores, y no hay un tercero para «reingresado»: quien reingresa
 * vuelve a estar ACTIVO y lo que distingue su situación es tener más de un
 * periodo laboral, no un estado propio (RN-13, DEC-023). Un estado adicional
 * habría obligado a preguntar por él en cada filtro de RN-04.</p>
 */
public enum EstadoDelEmpleado {
    ACTIVO,
    RETIRADO;

    public boolean estaActivo() {
        return this == ACTIVO;
    }
}
