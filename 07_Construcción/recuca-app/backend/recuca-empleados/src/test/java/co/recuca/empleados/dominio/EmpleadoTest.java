package co.recuca.empleados.dominio;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static co.recuca.empleados.dominio.FichasDePrueba.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CU-007 y CU-008 en el dominio: sin base de datos y sin Spring.
 *
 * <p>Lo que se comprueba aquí es lo que el agregado decide por sí mismo. Lo que
 * decide la base —cédula única, correo único, coherencia entre fechas a nivel de
 * restricción— se comprueba en las pruebas de integración contra PostgreSQL real,
 * porque contra una base en memoria pasaría en verde sin haber ejercitado
 * nada.</p>
 */
@DisplayName("RF-EMP-01 a RF-EMP-08 · Ficha del empleado")
class EmpleadoTest {

    @Nested
    @DisplayName("CU-007 · registrar")
    class Registrar {

        @Test
        @DisplayName("criterio 4 · el empleado nace ACTIVO y sin cuenta de acceso")
        void naceActivo() {
            Empleado e = empleado("1010101010", "Ana", "Gómez", "ana.gomez@recuca.com");

            assertThat(e.estado()).isEqualTo(EstadoDelEmpleado.ACTIVO);
            assertThat(e.estaActivo()).isTrue();
            // Que no tenga cuenta no se comprueba aquí porque no hay nada que
            // comprobar: la cuenta es de M01 y este agregado no la conoce. Esa es
            // exactamente la razón de que CU-007 no incluya a CU-003.
            assertThat(e.id()).isEmpty();
        }

        @Test
        @DisplayName("criterio 2 · dos empleados pueden llamarse igual; lo que no se repite es la cédula")
        void losHomonimosSonValidos() {
            Empleado uno = empleado("1010101010", "Juan", "Pérez", "juan.perez@recuca.com");
            Empleado otro = empleado("2020202020", "Juan", "Pérez", "juan.perez2@recuca.com");

            assertThat(uno.identidad().nombres()).isEqualTo(otro.identidad().nombres());
            assertThat(uno.documento().numero()).isNotEqualTo(otro.documento().numero());
        }

        @Test
        @DisplayName("criterio 3 · la edad se calcula y no se almacena (RF-EMP-08)")
        void laEdadSeCalcula() {
            Empleado e = empleado("1010101010", "Ana", "Gómez", "ana.gomez@recuca.com");

            // Nacida el 1 de mayo de 1992; al 24 de agosto de 2026 tiene 34.
            assertThat(e.edadEn(HOY)).isEqualTo(34);
            // Y el día anterior a su cumpleaños todavía tiene una menos: si la
            // edad estuviera almacenada, este cambio no ocurriría solo.
            assertThat(e.edadEn(LocalDate.of(2026, 4, 30))).isEqualTo(33);
            assertThat(e.comoCampos()).doesNotContainKey("edad");
        }

        @Test
        @DisplayName("FE-03 · rechaza una fecha de nacimiento futura")
        void fechaDeNacimientoFutura() {
            assertThatThrownBy(() -> Empleado.registrar(documento("1010101010"),
                    new Identidad("Ana", "Gómez", HOY.plusDays(1), "ana@recuca.com", "3001234567"),
                    datosMedicos(), datosLaborales(), perfilSocial(),
                    InformacionDeVida.VACIA, Tallas.VACIAS, HOY))
                    .hasMessageContaining("futura");
        }

        @Test
        @DisplayName("FE-03 · rechaza una edad no plausible para un vínculo laboral")
        void edadNoPlausible() {
            // Doce años: por debajo del mínimo legal de 15 (Ley 1098 de 2006 art. 35).
            assertThatThrownBy(() -> Empleado.registrar(documento("1010101010"),
                    new Identidad("Ana", "Gómez", HOY.minusYears(12), "ana@recuca.com", "3001234567"),
                    datosMedicos(), datosLaborales(), perfilSocial(),
                    InformacionDeVida.VACIA, Tallas.VACIAS, HOY))
                    .hasMessageContaining("fuera de la banda");

            // Ciento veinte: no hay edad máxima legal para trabajar, pero una fecha
            // así es un error de digitación en el año, que es lo que FE-03 pide
            // detectar.
            assertThatThrownBy(() -> Empleado.registrar(documento("1010101010"),
                    new Identidad("Ana", "Gómez", HOY.minusYears(120), "ana@recuca.com", "3001234567"),
                    datosMedicos(), datosLaborales(), perfilSocial(),
                    InformacionDeVida.VACIA, Tallas.VACIAS, HOY))
                    .hasMessageContaining("fuera de la banda");
        }

        @Test
        @DisplayName("FE-03 · la expedición del documento no puede preceder al nacimiento")
        void expedicionAnteriorAlNacimiento() {
            assertThatThrownBy(() -> Empleado.registrar(
                    new DocumentoIdentidad(TipoDocumento.CC, "1010101010", LocalDate.of(1990, 1, 1)),
                    identidad("Ana", "Gómez", "ana@recuca.com"),
                    datosMedicos(), datosLaborales(), perfilSocial(),
                    InformacionDeVida.VACIA, Tallas.VACIAS, HOY))
                    .hasMessageContaining("posterior a la de nacimiento");
        }

        @Test
        @DisplayName("FE-02 · los campos obligatorios del Anexo D se exigen")
        void camposObligatorios() {
            assertThatThrownBy(() -> identidad("", "Gómez", "ana@recuca.com"))
                    .hasMessageContaining("nombres");
            assertThatThrownBy(() -> identidad("Ana", "Gómez", "esto-no-es-un-correo"))
                    .hasMessageContaining("formato válido");
            assertThatThrownBy(() -> new DatosLaborales(CargoId.de(1), ElementoId.de(10),
                    new BigDecimal("-1"), "Sura", "Sura", "Porvenir", "Comfenalco"))
                    .hasMessageContaining("no puede ser negativo");
        }

        @Test
        @DisplayName("RN-01 · el número de documento no admite puntos ni espacios")
        void numeroDeDocumentoNormalizado() {
            // Sin esto, «1.020.304» y «1020304» serían dos personas distintas para
            // uq_empleado_identidad, que es justo el duplicado que RN-01 impide.
            assertThatThrownBy(() -> new DocumentoIdentidad(TipoDocumento.CC, "1.020.304",
                    LocalDate.of(2010, 1, 1)))
                    .hasMessageContaining("sin puntos ni espacios");
        }

        @Test
        @DisplayName("FA-01 · se puede registrar con los datos mínimos, sin tallas ni información de vida")
        void datosMinimos() {
            Empleado e = empleado("1010101010", "Ana", "Gómez", "ana.gomez@recuca.com");

            assertThat(e.tallas()).isEqualTo(Tallas.VACIAS);
            assertThat(e.informacionDeVida().habitosVidaSalud()).isNull();
            assertThat(e.perfilSocial().nivelSisben()).isNull();   // el único opcional de los nueve
        }

        @Test
        @DisplayName("RN-21 · la ficha no tiene área, tipo de contrato ni fecha de ingreso")
        void losDerivadosNoTienenSitioEnLaFicha() {
            Empleado e = empleado("1010101010", "Ana", "Gómez", "ana.gomez@recuca.com");

            assertThat(e.comoCampos())
                    .doesNotContainKeys("area_dependencia", "tipo_contrato", "fecha_ingreso", "edad");
        }
    }

    @Nested
    @DisplayName("CU-008 · editar")
    class Editar {

        private Empleado unaFicha() {
            return Empleado.rehidratar(co.recuca.compartido.dominio.EmpleadoId.de(1),
                    documento("1010101010"), identidad("Ana", "Gómez", "ana.gomez@recuca.com"),
                    datosMedicos(), datosLaborales(), perfilSocial(),
                    InformacionDeVida.VACIA, Tallas.VACIAS, EstadoDelEmpleado.ACTIVO);
        }

        @Test
        @DisplayName("criterio 1 · devuelve cada campo modificado con su valor anterior y el nuevo")
        void devuelveElDiferencial() {
            Empleado e = unaFicha();

            List<CampoModificado> cambios = e.editar(
                    new Identidad("Ana María", "Gómez", LocalDate.of(1992, 5, 1),
                            "ana.gomez@recuca.com", "3001234567"),
                    datosMedicos(), datosLaborales(), perfilSocial(),
                    InformacionDeVida.VACIA, Tallas.VACIAS, false, HOY);

            assertThat(cambios).hasSize(1);
            assertThat(cambios.get(0).codigo()).isEqualTo("nombres");
            assertThat(cambios.get(0).valorAnterior()).isEqualTo("Ana");
            assertThat(cambios.get(0).valorNuevo()).isEqualTo("Ana María");
        }

        @Test
        @DisplayName("una edición que no cambia nada no produce ningún cambio que auditar")
        void ediccionSinCambios() {
            Empleado e = unaFicha();

            List<CampoModificado> cambios = e.editar(
                    identidad("Ana", "Gómez", "ana.gomez@recuca.com"), datosMedicos(),
                    datosLaborales(), perfilSocial(), InformacionDeVida.VACIA, Tallas.VACIAS,
                    false, HOY);

            assertThat(cambios).isEmpty();
        }

        @Test
        @DisplayName("FE-01 · el correo deja de ser editable tras el primer inicio de sesión")
        void correoBloqueadoTrasElPrimerIngreso() {
            Empleado e = unaFicha();

            assertThatThrownBy(() -> e.editar(
                    identidad("Ana", "Gómez", "otro.correo@recuca.com"), datosMedicos(),
                    datosLaborales(), perfilSocial(), InformacionDeVida.VACIA, Tallas.VACIAS,
                    true, HOY))
                    .hasMessageContaining("identidad de acceso");

            // Y la ficha no quedó a medias: el correo sigue siendo el de antes.
            assertThat(e.identidad().correo()).isEqualTo("ana.gomez@recuca.com");
        }

        @Test
        @DisplayName("FA-01 · antes del primer ingreso el correo sí se corrige")
        void correoCorregibleAntesDelPrimerIngreso() {
            Empleado e = unaFicha();

            List<CampoModificado> cambios = e.editar(
                    identidad("Ana", "Gómez", "ana.corregido@recuca.com"), datosMedicos(),
                    datosLaborales(), perfilSocial(), InformacionDeVida.VACIA, Tallas.VACIAS,
                    false, HOY);

            assertThat(cambios).extracting(CampoModificado::codigo).containsExactly("correo");
            assertThat(e.identidad().correo()).isEqualTo("ana.corregido@recuca.com");
        }

        @Test
        @DisplayName("Ley 1581 art. 5 · los hábitos de vida y salud no viajan en claro a la bitácora")
        void losHabitosNoSeVuelcanEnLaBitacora() {
            Empleado e = unaFicha();

            List<CampoModificado> cambios = e.editar(
                    identidad("Ana", "Gómez", "ana.gomez@recuca.com"), datosMedicos(),
                    datosLaborales(), perfilSocial(),
                    new InformacionDeVida("Fuma ocasionalmente", null, null),
                    Tallas.VACIAS, false, HOY);

            CampoModificado habitos = cambios.stream()
                    .filter(c -> c.codigo().equals("habitos_vida_salud")).findFirst().orElseThrow();
            assertThat(habitos.valorNuevo()).isEqualTo(Empleado.VALOR_NO_REGISTRADO);
            assertThat(habitos.valorNuevo()).doesNotContain("Fuma");
            // El valor real sí está en la ficha, que es donde debe estar: cifrado
            // en su columna, no en un asiento de retención indefinida.
            assertThat(e.informacionDeVida().habitosVidaSalud()).isEqualTo("Fuma ocasionalmente");
        }

        @Test
        @DisplayName("FE-02 · la cédula no es editable, y no por validación sino por diseño")
        void laCedulaNoTienePorDondeCambiarse() {
            Empleado e = unaFicha();
            String antes = e.documento().numero();

            e.editar(identidad("Ana María", "Gómez", "ana.gomez@recuca.com"), datosMedicos(),
                    datosLaborales(), perfilSocial(), InformacionDeVida.VACIA, Tallas.VACIAS,
                    false, HOY);

            // No hay ninguna operación que lo reemplace: la prueba de que no se
            // puede cambiar es que este archivo no compilaría si se intentara.
            assertThat(e.documento().numero()).isEqualTo(antes);
            assertThat(e.comoCampos()).doesNotContainKeys("identidad_numero", "identidad_tipo");
        }
    }
}
