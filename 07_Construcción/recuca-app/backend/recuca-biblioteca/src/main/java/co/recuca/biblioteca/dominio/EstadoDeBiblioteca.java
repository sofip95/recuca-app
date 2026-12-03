package co.recuca.biblioteca.dominio;

/**
 * Estado de una biblioteca documental (CU-107 FA-02).
 *
 * <p>RN-19: el sistema no elimina físicamente nada. Desactivar saca la
 * biblioteca del menú activo, pero su contenido se conserva y sigue accesible
 * por consulta histórica — no existe «eliminar» porque el rol de la
 * aplicación no tiene privilegio de {@code DELETE} sobre
 * {@code biblioteca.biblioteca_documental}.</p>
 *
 * <p>Duplicado a propósito del {@code EstadoDeCatalogo} de otros módulos
 * (mismo concepto, dos contextos que no se conocen entre sí, Arquitectura.md
 * §3): compartirlo obligaría a este módulo a depender de otro por un
 * enumerado de dos valores.</p>
 */
public enum EstadoDeBiblioteca {
    ACTIVO,
    DESACTIVADO;

    public boolean esSeleccionable() {
        return this == ACTIVO;
    }
}
