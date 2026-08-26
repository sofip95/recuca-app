package co.recuca.empleados.dominio;

/**
 * Motivo de terminación del vínculo (CU-017 paso 2).
 *
 * <p>Lo consume CU-017, que llega después de esta tanda. Vive aquí desde ahora
 * porque {@link PeriodoLaboral} lo necesita para poder cerrarse, y un agregado
 * que solo se sabe abrir no es un agregado: su ciclo de vida quedaría escrito a
 * medias y la prueba del ciclo completo no podría escribirse.</p>
 */
public enum MotivoDeRetiro {
    RENUNCIA,
    DESPIDO,
    FIN_DE_CONTRATO,
    MUTUO_ACUERDO,
    OTRO
}
