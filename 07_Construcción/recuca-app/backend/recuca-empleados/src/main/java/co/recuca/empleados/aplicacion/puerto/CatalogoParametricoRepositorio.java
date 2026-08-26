package co.recuca.empleados.aplicacion.puerto;

import co.recuca.empleados.dominio.CodigoDeCatalogo;
import co.recuca.empleados.dominio.ElementoDeCatalogo;
import co.recuca.empleados.dominio.ElementoId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Puerto de persistencia de los catálogos paramétricos y sus valores (CU-132). */
public interface CatalogoParametricoRepositorio {

    /** CU-132 paso 2 · los catálogos con el número de valores activos de cada uno. */
    List<ResumenDeCatalogo> listarCatalogos();

    /** CU-132 paso 4 · los valores de un catálogo, con cuántos empleados tiene cada uno asignado. */
    List<ResumenDeElemento> listarElementos(CodigoDeCatalogo catalogo);

    /** Los seleccionables de un catálogo, para el formulario de CU-007. */
    List<ElementoDeCatalogo> activosDe(CodigoDeCatalogo catalogo);

    Optional<ElementoDeCatalogo> porId(ElementoId id);

    /**
     * Varios valores de una vez, para validar los nueve campos de selección de la
     * ficha del empleado en una sola consulta (CU-007 paso 4).
     *
     * <p>Existe por una razón concreta y no por afinar el rendimiento: la clave
     * foránea de {@code empleado} apunta a {@code elemento_catalogo} <b>en
     * general</b>, no al catálogo que le corresponde a cada columna. La base
     * aceptaría sin protestar un valor de GENERO puesto en {@code
     * turno_elemento_id}, y la ficha quedaría con un turno llamado «Femenino» sin
     * que ninguna restricción lo impidiera. Comprobarlo es del caso de uso, y
     * hacerlo con nueve consultas sueltas —una por campo— convertiría cada
     * registro de empleado en nueve viajes a la base.</p>
     *
     * <p>Los identificadores que no existan simplemente no aparecen en el
     * resultado; quien llama compara tamaños o busca los que faltan.</p>
     */
    List<ElementoDeCatalogo> porIds(Collection<ElementoId> ids);

    ElementoDeCatalogo guardar(ElementoDeCatalogo elemento);

    /**
     * El catálogo, si existe.
     *
     * <p>Devuelve el resumen y no un booleano porque quien pregunta necesita
     * además saber si es una <b>clasificación oficial</b>: de ahí sale la
     * advertencia de CU-132 FE-04, y ese dato vive en
     * {@code catalogo_parametrico.es_clasificacion_oficial}, no en una lista de
     * códigos escrita en Java.</p>
     */
    Optional<ResumenDeCatalogo> porCodigo(CodigoDeCatalogo catalogo);

    record ResumenDeCatalogo(String codigo, String nombre, boolean esClasificacionOficial,
                             String fuenteOficial, long valoresActivos) {}

    record ResumenDeElemento(ElementoId id, String nombre, int orden, boolean esValorOficial,
                             String estado, long empleadosAsignados) {}
}
