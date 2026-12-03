package co.recuca.reportes.aplicacion.casodeuso;

import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos;

/**
 * CU-117 paso 5 · abrir el detalle de una novedad del reporte, con su
 * soporte documental (DEC-204).
 *
 * <p>El detalle trae el código de enfermedad, que es dato de salud (artículo
 * 5 de la Ley 1581). Es una consulta del administrador dentro del sistema,
 * igual que el historial de CU-049, y por eso no se audita; lo que se audita
 * es descargar el archivo del soporte, que sí sale del sistema
 * ({@code SOPORTE_DE_NOVEDAD_DESCARGADO}, en M05).</p>
 */
public class ConsultarDetalleDeNovedadDelReporte {

    private final LecturaDeAusentismos lectura;

    public ConsultarDetalleDeNovedadDelReporte(LecturaDeAusentismos lectura) {
        this.lectura = lectura;
    }

    public LecturaDeAusentismos.DetalleDeNovedad ejecutar(long novedadId) {
        return lectura.detalle(novedadId).orElseThrow(
                () -> new RecursoNoEncontrado("No existe la novedad n.º " + novedadId + "."));
    }
}
