package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Público objetivo de una actividad (CU-071 paso 4, RF-CAP-01): todos los
 * empleados, un grupo por cargo o por área, o empleados específicos.
 *
 * <p>Solo guarda el criterio. La lista de empleados la resuelve quien conoce
 * a los empleados (M02, por un puerto), siempre entre los activos (RN-11).</p>
 */
public record PublicoObjetivo(TipoDePublico tipo, Set<Long> cargoIds, Set<String> areas, Set<EmpleadoId> empleados) {

    public PublicoObjetivo {
        if (tipo == null) {
            throw new ReglaDeNegocioViolada("PUBLICO_INCOMPLETO", "Indique el público objetivo de la actividad.");
        }
        cargoIds = cargoIds == null ? Set.of() : Set.copyOf(cargoIds);
        areas = areas == null ? Set.of() : normalizar(areas);
        empleados = empleados == null ? Set.of() : Set.copyOf(empleados);

        switch (tipo) {
            case TODOS -> {
                cargoIds = Set.of();
                areas = Set.of();
                empleados = Set.of();
            }
            case POR_CARGO -> {
                exigir(!cargoIds.isEmpty(), "Seleccione al menos un cargo.");
                areas = Set.of();
                empleados = Set.of();
            }
            case POR_AREA -> {
                exigir(!areas.isEmpty(), "Seleccione al menos un área.");
                cargoIds = Set.of();
                empleados = Set.of();
            }
            case EMPLEADOS_ESPECIFICOS -> {
                exigir(!empleados.isEmpty(), "Seleccione al menos un empleado.");
                cargoIds = Set.of();
                areas = Set.of();
            }
        }
    }

    public static PublicoObjetivo todos() {
        return new PublicoObjetivo(TipoDePublico.TODOS, Set.of(), Set.of(), Set.of());
    }

    private static Set<String> normalizar(Set<String> areas) {
        Set<String> limpias = new LinkedHashSet<>();
        for (String a : areas) {
            if (a != null && !a.isBlank()) {
                String recortada = a.strip();
                if (recortada.length() > 120) {
                    throw new ReglaDeNegocioViolada("PUBLICO_INCOMPLETO", "Un área tiene más de 120 caracteres.");
                }
                limpias.add(recortada);
            }
        }
        return Set.copyOf(limpias);
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new ReglaDeNegocioViolada("PUBLICO_INCOMPLETO", mensaje);
        }
    }
}
