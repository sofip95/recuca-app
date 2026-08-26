package co.recuca.empleados.aplicacion.puerto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Los datos que CU-019 exporta: el perfil sociodemográfico y la información de
 * vida del Anexo D (RF-EMP-09).
 *
 * <h2>Por qué no reutiliza {@code FilaDeEmpleado} de CU-016</h2>
 *
 * <p>Porque son dos cosas distintas con dos riesgos distintos. La fila de CU-016
 * es lo que se pinta en un listado y por eso lleva lo mínimo para identificar y
 * ubicar a la persona. Esta lleva **etnia, discapacidad y hábitos de vida y
 * salud**, que son categorías especiales del artículo 5 de la Ley 1581. Si fueran
 * el mismo tipo, ampliar el listado sería añadir un campo y ese campo viajaría
 * también aquí, o al revés; con dos tipos, quien toca uno ve exactamente a qué
 * pantalla afecta.</p>
 *
 * <h2>Los valores llegan resueltos, no como identificadores</h2>
 *
 * <p>Género, etnia, discapacidad y los demás son referencias a
 * {@code elemento_catalogo}. El archivo lo abre una persona en Excel, de modo que
 * una columna con el número 47 no sirve para nada. La resolución la hace la
 * consulta, en el mismo viaje, y no un segundo recorrido por cada fila.</p>
 */
public interface PerfilSociodemografico {

    /**
     * Una fila del archivo.
     *
     * @param habitosVidaSalud dato de <b>salud</b>. Viaja descifrado porque el
     *        archivo existe para el Programa de Vigilancia Laboral, que es su
     *        finalidad declarada; en la ficha se guarda cifrado y en la bitácora
     *        se enmascara (DEC-085, DEC-087)
     * @param edad derivada de la fecha de nacimiento, no almacenada (RN-21, C11)
     * @param estado ACTIVO o RETIRADO, para que un informe con el histórico
     *        (FA-01) pueda separar a quienes ya no están vinculados
     */
    record Fila(String tipoDocumento,
                String numeroDocumento,
                String nombres,
                String apellidos,
                Integer edad,
                String genero,
                String etnia,
                String discapacidad,
                String estadoCivil,
                String ciudadResidencia,
                String tipoVivienda,
                String medioTransporte,
                String nivelEscolaridad,
                String nivelSisben,
                Integer personasACargo,
                Boolean esCabezaDeFamilia,
                String profesion,
                BigDecimal ingresosAdicionales,
                String habitosVidaSalud,
                String desplazamientoCasaTrabajo,
                String hobby,
                String cargo,
                String area,
                String estado) {}

    /**
     * Las filas del alcance pedido, ordenadas por apellidos y nombres.
     *
     * <p><b>Sin paginar, y esa es la diferencia con CU-016.</b> El tope de cien
     * filas por página de la búsqueda existe para que un listado no pueda
     * convertirse en una exportación de datos sensibles sin dejar rastro. Aquí la
     * exportación <b>es</b> el caso de uso, está declarada y se audita: los
     * criterios se usan para acotar el alcance, y su paginación se ignora a
     * propósito.</p>
     */
    List<Fila> exportar(ConsultaDeEmpleados.Criterios criterios);
}
