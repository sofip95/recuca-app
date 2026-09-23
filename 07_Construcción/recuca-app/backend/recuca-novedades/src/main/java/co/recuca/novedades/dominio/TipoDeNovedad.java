package co.recuca.novedades.dominio;

import java.util.Set;

/** Los once tipos del Anexo E (RF-AUS-01), literal a literal de {@code ck_novedad_tipo}. */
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
    ENFERMEDAD_LABORAL;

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
}
