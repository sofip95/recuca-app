package co.recuca.reportes.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.List;
import java.util.Set;

/**
 * Los tipos de novedad tal como los ve un reporte: literales de {@code
 * ck_novedad_tipo}, no el enumerado de M05.
 *
 * <p>Este módulo no depende de {@code recuca-novedades} (DEC-066, DEC-204),
 * así que repite la lista. Que no se desincronice lo vigila una prueba de
 * {@code recuca-arranque} que sí ve los dos módulos
 * ({@code TiposDeNovedadDelReporteTest}).</p>
 */
public final class TiposDeNovedad {

    /** Los doce tipos, en el orden del Anexo E más SANCION_DISCIPLINARIA (V19). */
    public static final List<String> TODOS = List.of(
            "VACACIONES",
            "PERMISO",
            "LICENCIA_DE_MATERNIDAD",
            "LICENCIA_DE_PATERNIDAD",
            "LICENCIA_DE_LUTO",
            "LICENCIA_DE_CALAMIDAD_DOMESTICA",
            "INCAPACIDAD_DE_ORIGEN_COMUN",
            "AUSENCIA_INJUSTIFICADA",
            "EVENTO_CAPACITACION",
            "ACCIDENTE_DE_TRABAJO",
            "ENFERMEDAD_LABORAL",
            "SANCION_DISCIPLINARIA");

    /**
     * CU-117 FA-01 · las novedades de origen médico que el artículo 30 de la
     * Resolución 0312 de 2019 pide aislar para el indicador de ausentismo por
     * causa médica. Las mismas tres que {@code TipoDeNovedad.CAUSA_MEDICA}.
     */
    public static final Set<String> CAUSA_MEDICA =
            Set.of("INCAPACIDAD_DE_ORIGEN_COMUN", "ACCIDENTE_DE_TRABAJO", "ENFERMEDAD_LABORAL");

    /** Los cuatro estados de {@code ck_novedad_estado}. */
    public static final List<String> ESTADOS = List.of("PENDIENTE", "APROBADA", "RECHAZADA", "CANCELADA_POR_RETIRO");

    private TiposDeNovedad() {
    }

    /** Un filtro con un tipo que no existe es un error del cliente, no un reporte vacío. */
    public static String exigirTipo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return null;
        }
        if (!TODOS.contains(tipo)) {
            throw new ReglaDeNegocioViolada("TIPO_DE_NOVEDAD_DESCONOCIDO", "No existe el tipo de novedad " + tipo + ".");
        }
        return tipo;
    }

    /** Mismo criterio que {@link #exigirTipo} para el estado. */
    public static String exigirEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return null;
        }
        if (!ESTADOS.contains(estado)) {
            throw new ReglaDeNegocioViolada("ESTADO_DE_NOVEDAD_DESCONOCIDO",
                    "No existe el estado de novedad " + estado + ".");
        }
        return estado;
    }
}
