package co.recuca.empleados.dominio;

/**
 * Estado de una entrada de catálogo: un cargo (CU-131) o un valor de un catálogo
 * paramétrico (CU-132).
 *
 * <p>Los dos comparten este enumerado porque comparten la regla que lo define:
 * <b>RN-19, el sistema no elimina físicamente nada.</b> No existe «eliminado»
 * como estado, y no es una omisión: el rol de la aplicación no recibe privilegio
 * de {@code DELETE} sobre ninguna de las dos tablas, de modo que la ausencia de
 * ese valor aquí y la ausencia de ese privilegio allá dicen lo mismo.</p>
 *
 * <p>Lo que la interfaz llama «eliminar» es desactivar: la entrada sale de las
 * listas de selección y quienes la tenían asignada la conservan.</p>
 */
public enum EstadoDeCatalogo {
    ACTIVO,
    DESACTIVADO;

    public boolean esSeleccionable() {
        return this == ACTIVO;
    }
}
