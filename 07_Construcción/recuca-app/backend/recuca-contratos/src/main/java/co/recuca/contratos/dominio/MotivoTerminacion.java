package co.recuca.contratos.dominio;

/** Motivo de terminación (CU-038 paso 2). Coincide con {@code ck_contrato_motivo}. */
public enum MotivoTerminacion {
    VENCIMIENTO_DEL_PLAZO,
    MUTUO_ACUERDO,
    CAMBIO_DE_MODALIDAD,

    /** Solo la usa {@link co.recuca.contratos.aplicacion.casodeuso.RenovarContrato} sobre el contrato anterior. */
    RENOVACION,

    /** Reservado para la cascada de retiro (CU-017, M02); este ciclo no lo emite. */
    RETIRO_DEL_EMPLEADO,

    OTRO
}
