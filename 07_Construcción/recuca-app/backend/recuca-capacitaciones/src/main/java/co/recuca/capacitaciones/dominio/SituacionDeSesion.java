package co.recuca.capacitaciones.dominio;

/**
 * Cómo cuenta una sesión en el porcentaje de ejecución (CU-083, DEC-205):
 * ejecutada; pendiente, si su mes es el actual o posterior; o vencida sin
 * ejecutar, si su mes ya terminó. Las canceladas no cuentan.
 */
public enum SituacionDeSesion {
    EJECUTADA,
    PENDIENTE,
    VENCIDA_SIN_EJECUTAR,
    CANCELADA
}
