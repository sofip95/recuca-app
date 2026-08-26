package co.recuca.empleados.aplicacion.puerto;

import co.recuca.empleados.dominio.CampoDelEmpleado;

import java.util.List;

/**
 * El catálogo de metadatos de los campos de la ficha (RF-EMP-14, DEC-029).
 *
 * <p>Lo consultan CU-011 paso 2 y CU-012 paso 2, que presentan «los campos que
 * pueden habilitarse». <b>Esa lista no puede vivir en el código</b>: si lo
 * hiciera, cambiar qué campo es corregible por el empleado sería una compilación
 * y un despliegue, y el catálogo dejaría de ser el que la base declara. Peor
 * aún, la comprobación del servidor en CU-014 FE-02 se haría contra una lista y
 * la pantalla contra otra, y las dos podrían discrepar sin que nada fallara.</p>
 *
 * <p>Solo expone los habilitables porque es lo único que los casos de uso de las
 * solicitudes necesitan. Los cuarenta y dos campos completos los usan CU-007 y
 * CU-008, que no pasan por aquí: los conocen por el tipo {@code DatosDeLaFicha},
 * que es estático a propósito.</p>
 */
public interface CamposDelEmpleado {

    /**
     * Los campos que el catálogo declara habilitables por solicitud, en su orden
     * de presentación.
     *
     * <p>Quedan fuera por definición el número de documento (RN-01), el correo
     * (RF-USR-01) y los cuatro derivados (RN-21); la base lo garantiza con
     * {@code ck_campo_derivado} y con la carga inicial de V11.</p>
     */
    List<CampoDelEmpleado> habilitables();
}
