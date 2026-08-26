package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Reglas del cargo, sin base de datos ni Spring.
 *
 * <p><b>Lo que este archivo NO prueba:</b> que no se admitan dos cargos con el
 * mismo nombre. Esa regla la hace cumplir {@code uq_cargo_nombre} sobre una
 * columna {@code citext}, y probarla aquí exigiría reimplementarla en Java, que
 * es exactamente lo que DEC-050 prohíbe. Se prueba donde vive, en la batería de
 * invariantes del esquema y en la prueba de integración.</p>
 */
@DisplayName("RF-EMP-11 · Catálogo de cargos")
class CargoTest {

    @Nested
    @DisplayName("Datos obligatorios")
    class Obligatorios {

        @Test
        @DisplayName("un cargo sin nombre se rechaza")
        void sinNombre() {
            assertThatThrownBy(() -> Cargo.nuevo("   ", "Producción"))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("nombre");
        }

        @Test
        @DisplayName("un cargo sin área o dependencia se rechaza (RN-21)")
        void sinArea() {
            // RN-21: el área es atributo del cargo y la ficha del empleado la
            // deriva de aquí. Sin área, ese campo derivado quedaría sin resolver
            // en todos los empleados del cargo.
            assertThatThrownBy(() -> Cargo.nuevo("Operario", ""))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("área");
        }

        @Test
        @DisplayName("los espacios sobrantes se recortan, no se guardan")
        void seRecorta() {
            Cargo cargo = Cargo.nuevo("  Operario de producción  ", "  Producción  ");
            assertThat(cargo.nombre()).isEqualTo("Operario de producción");
            assertThat(cargo.areaDependencia()).isEqualTo("Producción");
        }

        @Test
        @DisplayName("un nombre más largo que la columna se rechaza aquí y no en la base")
        void nombreDemasiadoLargo() {
            String largo = "x".repeat(121);
            assertThatThrownBy(() -> Cargo.nuevo(largo, "Producción"))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }
    }

    @Nested
    @DisplayName("Ciclo de vida (RN-19)")
    class CicloDeVida {

        @Test
        @DisplayName("un cargo nace activo y seleccionable")
        void naceActivo() {
            Cargo cargo = Cargo.nuevo("Mesero", "Servicio");
            assertThat(cargo.estado()).isEqualTo(EstadoDeCatalogo.ACTIVO);
            assertThat(cargo.esSeleccionable()).isTrue();
        }

        @Test
        @DisplayName("desactivar lo retira de la selección")
        void desactivar() {
            Cargo cargo = Cargo.nuevo("Mesero", "Servicio");
            cargo.desactivar();
            assertThat(cargo.estado()).isEqualTo(EstadoDeCatalogo.DESACTIVADO);
            assertThat(cargo.esSeleccionable()).isFalse();
        }

        @Test
        @DisplayName("desactivar dos veces no es un error")
        void desactivarEsIdempotente() {
            // Rechazarlo obligaría a la interfaz a consultar el estado antes de
            // ofrecer el botón, y el resultado sería idéntico de todos modos.
            Cargo cargo = Cargo.nuevo("Mesero", "Servicio");
            cargo.desactivar();
            cargo.desactivar();
            assertThat(cargo.estado()).isEqualTo(EstadoDeCatalogo.DESACTIVADO);
        }

        @Test
        @DisplayName("no existe forma de eliminar un cargo")
        void noHayEliminacion() {
            // RN-19 no es una convención de nombres: la clase no expone la
            // operación, y el rol de la aplicación tampoco tiene el privilegio.
            assertThat(Cargo.class.getMethods())
                    .extracting(java.lang.reflect.Method::getName)
                    .doesNotContain("eliminar", "borrar", "delete");
        }
    }

    @Nested
    @DisplayName("CU-131 FA-02 · renombrar")
    class Renombrar {

        @Test
        @DisplayName("renombrar cambia el nombre y conserva la identidad")
        void renombra() {
            Cargo cargo = Cargo.rehidratar(CargoId.de(7), "Mesero", "Servicio",
                    EstadoDeCatalogo.ACTIVO);
            cargo.renombrar("Auxiliar de servicio");

            assertThat(cargo.nombre()).isEqualTo("Auxiliar de servicio");
            // Es el MISMO cargo: los empleados guardan el identificador, no el
            // nombre, y por eso el cambio se propaga solo.
            assertThat(cargo.id()).contains(CargoId.de(7));
        }

        @Test
        @DisplayName("renombrar a vacío se rechaza")
        void renombrarAVacio() {
            Cargo cargo = Cargo.nuevo("Mesero", "Servicio");
            assertThatThrownBy(() -> cargo.renombrar(null))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
            assertThat(cargo.nombre()).isEqualTo("Mesero");   // no quedó a medias
        }
    }

    @Test
    @DisplayName("toString no expone nada que no esté ya en la pantalla")
    void toStringLimpio() {
        Cargo cargo = Cargo.rehidratar(CargoId.de(1), "Mesero", "Servicio",
                EstadoDeCatalogo.ACTIVO);
        assertThat(cargo.toString()).contains("Mesero", "Servicio");
    }
}
