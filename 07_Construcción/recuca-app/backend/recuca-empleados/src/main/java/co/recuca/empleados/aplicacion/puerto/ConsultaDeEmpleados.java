package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.ElementoId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Puerto de <b>lectura</b> de empleados: el listado de CU-016 y los cuatro datos
 * derivados que la ficha de CU-009 muestra sin almacenar.
 *
 * <h2>Por qué es un puerto aparte y no métodos de {@code EmpleadoRepositorio}</h2>
 *
 * <p>Porque no devuelve agregados. Un listado paginado con el nombre del cargo, el
 * del turno y el tipo del contrato vigente <b>no es una colección de fichas</b>:
 * es una proyección que cruza cuatro tablas y que nadie debe poder modificar.
 * Devolver agregados obligaría a cargar los treinta y ocho campos de cada
 * empleado —incluida la columna cifrada, que habría que descifrar fila por fila—
 * para pintar una tabla de ocho columnas.</p>
 *
 * <p>Y hay una razón de diseño además de una de rendimiento: un repositorio
 * entrega objetos con comportamiento y con invariantes que defender. Estos
 * registros no tienen ninguno. Mezclarlos invita a que alguien mute una fila del
 * listado creyendo que edita al empleado.</p>
 *
 * <p>Por eso <b>no se llama {@code ...Repositorio}</b>, y no es cosmética: la
 * regla de ArchUnit que impide a los controladores saltarse el caso de uso
 * selecciona por ese sufijo. Un nombre que mintiera sobre lo que la clase es
 * acabaría relajando la regla.</p>
 */
public interface ConsultaDeEmpleados {

    /** CU-016 · el listado paginado, con los filtros ya aplicados. */
    Pagina<FilaDeEmpleado> buscar(Criterios criterios);

    /**
     * Los cuatro datos derivados de la ficha (RN-21, criterio C11), resueltos por
     * {@code reportes.v_ficha_empleado}.
     *
     * <p>Se leen de la vista y no se calculan aquí a propósito: la vista es el
     * único lugar donde vive esa derivación, de modo que la ficha de CU-009, el
     * listado de CU-016 y cualquier reporte futuro dicen lo mismo. Calcularlos en
     * Java crearía una segunda verdad que empezaría igual y se separaría.</p>
     */
    Optional<Derivados> derivadosDe(EmpleadoId empleadoId);

    /** Las áreas existentes, para poblar el filtro de CU-016. Salen del cargo (RN-21). */
    List<String> areas();

    /**
     * Criterios de CU-016 paso 3.
     *
     * <p>Todos combinables (criterio de aceptación 4). Un criterio nulo o en
     * blanco no filtra.</p>
     */
    record Criterios(String busqueda,
                     CargoId cargo,
                     String area,
                     ElementoId turno,
                     String tipoDeContrato,
                     boolean incluirRetirados,
                     int pagina,
                     int tamano) {

        /** Página por omisión: los activos, de veinte en veinte (RN-04). */
        public static final int TAMANO_POR_OMISION = 20;

        /**
         * Tope de página.
         *
         * <p>No es una precaución genérica: sin él, {@code tamano=100000}
         * descargaría la nómina entera en una petición, y la ficha del empleado
         * contiene datos sensibles del artículo 5 de la Ley 1581. Un listado no
         * debe poder convertirse en una exportación; para eso está CU-019, que
         * <b>se audita</b>.</p>
         */
        public static final int TAMANO_MAXIMO = 100;

        public Criterios {
            busqueda = enBlancoEsNulo(busqueda);
            area = enBlancoEsNulo(area);
            tipoDeContrato = enBlancoEsNulo(tipoDeContrato);
            pagina = Math.max(pagina, 0);
            tamano = tamano <= 0 ? TAMANO_POR_OMISION : Math.min(tamano, TAMANO_MAXIMO);
        }

        /** Lo que CU-016 paso 2 muestra al abrir: solo los activos, paginados. */
        public static Criterios porOmision() {
            return new Criterios(null, null, null, null, null, false, 0, TAMANO_POR_OMISION);
        }

        private static String enBlancoEsNulo(String valor) {
            String limpio = valor == null ? "" : valor.strip();
            return limpio.isEmpty() ? null : limpio;
        }
    }

    /**
     * Una fila del listado.
     *
     * <p><b>No lleva ningún dato sensible</b> —ni etnia, ni discapacidad, ni
     * salario, ni hábitos de salud— y esa ausencia es deliberada: un listado se
     * consulta muchas veces al día y no hay ningún criterio de CU-016 que los
     * necesite. Quien requiera la ficha entera abre CU-009, que es una acción
     * sobre una persona concreta.</p>
     *
     * <p>{@code fechaRetiro} y {@code motivoRetiro} vienen nulos en los activos y
     * diligenciados en los retirados, que es lo que permite «marcarlos de forma
     * diferenciada» en la consulta histórica (CU-016 FA-01, criterio 2).</p>
     */
    record FilaDeEmpleado(long id,
                          String tipoDocumento,
                          String numeroDocumento,
                          String nombres,
                          String apellidos,
                          String cargo,
                          String areaDependencia,
                          String turno,
                          String tipoContratoVigente,
                          String estado,
                          LocalDate fechaIngreso,
                          LocalDate fechaRetiro,
                          String motivoRetiro) {

        public boolean estaRetirado() {
            return "RETIRADO".equals(estado);
        }
    }

    /** Los cuatro derivados de RN-21, más el cargo al que pertenece el área. */
    record Derivados(String cargo,
                     String areaDependencia,
                     Integer edad,
                     LocalDate fechaIngreso,
                     String tipoContratoVigente) {}

    /**
     * Una página de resultados.
     *
     * <p>Lleva el total además del contenido porque CU-016 FE-01 —«sin
     * resultados»— y la paginación de la pantalla necesitan distinguir «no hay
     * ninguno» de «no hay más en esta página».</p>
     */
    record Pagina<T>(List<T> contenido, long total, int pagina, int tamano) {

        public boolean vacia() {
            return contenido.isEmpty();
        }

        public int paginas() {
            return tamano <= 0 ? 0 : (int) Math.ceil((double) total / tamano);
        }
    }
}
