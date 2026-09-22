package co.recuca.documental.dominio;

/**
 * Estado de una entrada del catálogo de tipos de documento (CU-020).
 *
 * <p>RN-19: el sistema no elimina físicamente nada. No existe «eliminado» como
 * estado — el rol de la aplicación no tiene privilegio de {@code DELETE} sobre
 * {@code documental.tipo_documento} — y lo que la interfaz llama «eliminar» es
 * desactivar: el tipo sale de las opciones de carga nueva y los documentos ya
 * cargados bajo él permanecen (CU-020 FA-01, FE-02).</p>
 *
 * <p>Duplicado a propósito del {@code EstadoDeCatalogo} de {@code
 * co.recuca.empleados.dominio}: son el mismo concepto en dos contextos que no
 * se conocen entre sí (Arquitectura.md §3). Compartirlo obligaría a este módulo
 * a depender de M02 para un enumerado de dos valores.</p>
 */
public enum EstadoDeCatalogo {
    ACTIVO,
    DESACTIVADO;

    public boolean esSeleccionable() {
        return this == ACTIVO;
    }
}
