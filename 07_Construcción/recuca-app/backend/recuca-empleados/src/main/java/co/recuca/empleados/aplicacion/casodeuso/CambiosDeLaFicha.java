package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.empleados.dominio.CampoModificado;
import co.recuca.empleados.dominio.Empleado;

import java.util.List;
import java.util.Objects;

/**
 * Lo que CU-008 y CU-014 tienen que hacer igual al comparar dos versiones de una
 * ficha.
 *
 * <p>Son dos casos de uso distintos —el administrador edita, el empleado corrige
 * lo que una solicitud le habilitó— y deben seguir siéndolo, porque fusionarlos
 * convertiría RN-02 en un {@code if}. Pero el diferencial de la ficha es el
 * mismo, y aquí está una sola vez: dos copias divergirían en el primer campo
 * nuevo del Anexo D, y la divergencia sería silenciosa —una vía auditaría el
 * campo y la otra no—.</p>
 */
final class CambiosDeLaFicha {

    private CambiosDeLaFicha() {}

    /**
     * El cambio de los hábitos de vida y salud, que el diferencial del agregado
     * no puede detectar.
     *
     * <p>{@code Empleado.comoCampos()} enmascara ese campo, de modo que sus dos
     * instantáneas valen {@link Empleado#VALOR_NO_REGISTRADO} tanto si el texto
     * cambió como si no. La comparación real se hace aquí, sobre los valores en
     * claro, y lo que se audita sigue siendo la máscara: la bitácora conserva
     * <b>que</b> el campo cambió —que es lo que RF-EMP-05 persigue— sin escribir
     * en claro, y para siempre, un dato de salud que la ficha guarda cifrado
     * (DEC-085).</p>
     */
    static void anadirCambioDeHabitos(List<CampoModificado> cambios, String antes, String despues) {
        boolean yaEstaba = cambios.stream()
                .anyMatch(c -> c.codigo().equals("habitos_vida_salud"));
        if (yaEstaba || Objects.equals(antes, despues)) {
            return;    // ya lo detectó el diferencial (nulo ↔ con valor), o no cambió
        }
        cambios.add(new CampoModificado("habitos_vida_salud",
                Empleado.VALOR_NO_REGISTRADO, Empleado.VALOR_NO_REGISTRADO));
    }

    /**
     * Si la edición toca el cargo o alguno de los nueve valores de catálogo.
     *
     * <p>Solo entonces se exige que el valor elegido esté activo. Si no, una
     * ficha que tenía asignado un cargo o un turno luego desactivado no podría
     * editarse en ningún otro campo, y RN-19 dice justo lo contrario: quien lo
     * tenía asignado lo conserva.</p>
     */
    static boolean cambioAlgunaSeleccion(Empleado actual, DatosDeLaFicha ficha) {
        return !Objects.equals(actual.datosLaborales().cargo(), ficha.datosLaborales().cargo())
                || !Objects.equals(actual.datosLaborales().turno(), ficha.datosLaborales().turno())
                || !Objects.equals(actual.perfilSocial().genero(), ficha.perfilSocial().genero())
                || !Objects.equals(actual.perfilSocial().etnia(), ficha.perfilSocial().etnia())
                || !Objects.equals(actual.perfilSocial().discapacidad(), ficha.perfilSocial().discapacidad())
                || !Objects.equals(actual.perfilSocial().estadoCivil(), ficha.perfilSocial().estadoCivil())
                || !Objects.equals(actual.perfilSocial().tipoVivienda(), ficha.perfilSocial().tipoVivienda())
                || !Objects.equals(actual.perfilSocial().medioTransporte(), ficha.perfilSocial().medioTransporte())
                || !Objects.equals(actual.perfilSocial().nivelEscolaridad(), ficha.perfilSocial().nivelEscolaridad())
                || !Objects.equals(actual.perfilSocial().nivelSisben(), ficha.perfilSocial().nivelSisben());
    }
}
