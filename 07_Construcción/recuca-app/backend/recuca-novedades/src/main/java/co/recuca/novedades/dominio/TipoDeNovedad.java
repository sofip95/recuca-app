package co.recuca.novedades.dominio;

import java.util.Map;
import java.util.Set;

/**
 * Los doce tipos del Anexo E (RF-AUS-01), literal a literal de {@code
 * ck_novedad_tipo}. {@code SANCION_DISCIPLINARIA} no estaba en el Anexo E
 * original; se añadió a pedido directo de Sofía (V19) para registrar una
 * suspensión disciplinaria como lo que es, en vez de forzarla dentro de
 * {@code PERMISO} o {@code AUSENCIA_INJUSTIFICADA}.
 */
public enum TipoDeNovedad {
    VACACIONES,
    PERMISO,
    LICENCIA_DE_MATERNIDAD,
    LICENCIA_DE_PATERNIDAD,
    LICENCIA_DE_LUTO,
    LICENCIA_DE_CALAMIDAD_DOMESTICA,
    INCAPACIDAD_DE_ORIGEN_COMUN,
    AUSENCIA_INJUSTIFICADA,
    EVENTO_CAPACITACION,
    ACCIDENTE_DE_TRABAJO,
    ENFERMEDAD_LABORAL,
    SANCION_DISCIPLINARIA;

    /** CU-039 paso 2 · lo único que el empleado puede radicar (RF-AUS-06). */
    public static final Set<TipoDeNovedad> RADICABLES_POR_EL_EMPLEADO = Set.of(VACACIONES, PERMISO);

    /** CU-044 paso 2 · los tres tipos de incapacidad del Anexo E. */
    public static final Set<TipoDeNovedad> INCAPACIDADES =
            Set.of(INCAPACIDAD_DE_ORIGEN_COMUN, ACCIDENTE_DE_TRABAJO, ENFERMEDAD_LABORAL);

    /**
     * CU-047, artículo 30 de la Resolución 0312 de 2019 · las causas médicas
     * deben ser identificables por separado del resto del ausentismo.
     */
    public static final Set<TipoDeNovedad> CAUSA_MEDICA = INCAPACIDADES;

    /**
     * Código de tres dígitos para la caracterización de ausentismo (RGH-008),
     * a pedido directo de Sofía: no existía antes del catálogo del Anexo E.
     * El orden es el mismo del enumerado, de 001 a 012, sin relación con
     * {@link #ordinal()} directamente expuesta para que un reordenamiento
     * futuro del enumerado no cambie un código ya comunicado a la ARL.
     */
    private static final Map<TipoDeNovedad, String> CODIGOS = Map.ofEntries(
            Map.entry(VACACIONES, "001"),
            Map.entry(PERMISO, "002"),
            Map.entry(LICENCIA_DE_MATERNIDAD, "003"),
            Map.entry(LICENCIA_DE_PATERNIDAD, "004"),
            Map.entry(LICENCIA_DE_LUTO, "005"),
            Map.entry(LICENCIA_DE_CALAMIDAD_DOMESTICA, "006"),
            Map.entry(INCAPACIDAD_DE_ORIGEN_COMUN, "007"),
            Map.entry(AUSENCIA_INJUSTIFICADA, "008"),
            Map.entry(EVENTO_CAPACITACION, "009"),
            Map.entry(ACCIDENTE_DE_TRABAJO, "010"),
            Map.entry(ENFERMEDAD_LABORAL, "011"),
            Map.entry(SANCION_DISCIPLINARIA, "012"));

    public String codigo() {
        return CODIGOS.get(this);
    }
}
