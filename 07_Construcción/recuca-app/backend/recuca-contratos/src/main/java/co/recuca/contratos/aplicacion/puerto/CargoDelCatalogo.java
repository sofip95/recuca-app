package co.recuca.contratos.aplicacion.puerto;

import co.recuca.contratos.dominio.CargoId;

import java.util.Optional;

/**
 * El cargo, visto desde M04: puerto diminuto hacia M02 (DEC-066), como
 * {@link PeriodoLaboralVigenteDelEmpleado}.
 *
 * <p>RF-CON-05: el área o dependencia del contrato no se digita, se deriva
 * del cargo seleccionado. Un solo método porque es todo lo que CU-031 y
 * CU-032 necesitan de M02 — no la ficha completa del cargo, solo el dato que
 * el contrato va a congelar. Vacío significa que el cargo no existe (o está
 * desactivado; CU-131 no impide referenciarlo, solo lo retira de nuevas
 * selecciones — ver el uso en el caso de uso para el criterio exacto).</p>
 */
public interface CargoDelCatalogo {

    Optional<String> areaDependenciaDe(CargoId cargoId);

    /** CU-034 · el nombre del cargo, para el campo {@code {{cargo}}} de la plantilla (DEC-202). */
    Optional<String> nombreDe(CargoId cargoId);
}
