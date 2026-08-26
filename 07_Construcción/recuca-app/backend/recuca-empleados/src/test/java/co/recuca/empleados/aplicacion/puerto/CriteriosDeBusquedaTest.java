package co.recuca.empleados.aplicacion.puerto;

import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados.Criterios;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados.FilaDeEmpleado;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados.Pagina;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Los criterios de CU-016, sin base de datos.
 *
 * <p>Parecen validaciones triviales y no lo son: aquí vive RN-04 —la consulta
 * histórica es una decisión explícita— y el tope de página, que es lo que impide
 * que un listado se convierta en una exportación de datos sensibles sin
 * auditar.</p>
 */
@DisplayName("RF-EMP-06 · Criterios de búsqueda de empleados")
class CriteriosDeBusquedaTest {

    @Test
    @DisplayName("RN-04 · por omisión, la consulta histórica está desactivada")
    void porOmisionNoIncluyeRetirados() {
        Criterios c = Criterios.porOmision();

        assertThat(c.incluirRetirados()).isFalse();
        assertThat(c.tamano()).isEqualTo(Criterios.TAMANO_POR_OMISION);
        assertThat(c.pagina()).isZero();
    }

    @Test
    @DisplayName("el tamaño de página tiene tope, para que un listado no sea una exportación")
    void elTamanoTieneTope() {
        // Sin esto, tamano=100000 descargaría la nómina entera en una petición, y
        // la ficha contiene datos del artículo 5 de la Ley 1581. La exportación
        // legítima es CU-019, que SÍ se audita.
        Criterios c = new Criterios(null, null, null, null, null, false, 0, 100_000);
        assertThat(c.tamano()).isEqualTo(Criterios.TAMANO_MAXIMO);
    }

    @Test
    @DisplayName("un tamaño cero o negativo cae al valor por omisión, no a cero resultados")
    void tamanoInvalido() {
        // Un tamaño 0 aplicado tal cual devolvería siempre una página vacía, y el
        // administrador leería «sin resultados» de una búsqueda que sí los tiene:
        // un fallo que se interpreta como dato.
        assertThat(new Criterios(null, null, null, null, null, false, 0, 0).tamano())
                .isEqualTo(Criterios.TAMANO_POR_OMISION);
        assertThat(new Criterios(null, null, null, null, null, false, 0, -5).tamano())
                .isEqualTo(Criterios.TAMANO_POR_OMISION);
    }

    @Test
    @DisplayName("una página negativa se corrige a la primera")
    void paginaNegativa() {
        // Un desplazamiento negativo es un error de SQL, no una página anterior.
        assertThat(new Criterios(null, null, null, null, null, false, -3, 20).pagina()).isZero();
    }

    @Test
    @DisplayName("un criterio en blanco no filtra: es lo mismo que no enviarlo")
    void elTextoEnBlancoNoFiltra() {
        // Un formulario web envía cadena vacía donde el usuario no escribió nada.
        // Sin esto, abrir la pantalla y no teclear buscaría el nombre «» y no
        // devolvería a nadie.
        Criterios c = new Criterios("   ", null, "  ", null, "", false, 0, 20);

        assertThat(c.busqueda()).isNull();
        assertThat(c.area()).isNull();
        assertThat(c.tipoDeContrato()).isNull();
    }

    @Test
    @DisplayName("el texto se recorta: un espacio pegado al pegar la cédula no debe fallar la búsqueda")
    void elTextoSeRecorta() {
        assertThat(new Criterios(" 1020304050 ", null, null, null, null, false, 0, 20).busqueda())
                .isEqualTo("1020304050");
    }

    @Test
    @DisplayName("la página sabe cuántas hay y si está vacía (CU-016 FE-01)")
    void cuentaDePaginas() {
        Pagina<FilaDeEmpleado> p = new Pagina<>(List.of(), 0, 0, 20);
        assertThat(p.vacia()).isTrue();
        assertThat(p.paginas()).isZero();

        Pagina<FilaDeEmpleado> otra = new Pagina<>(List.of(), 41, 0, 20);
        assertThat(otra.paginas()).isEqualTo(3);   // 41 elementos de 20 en 20
    }
}
