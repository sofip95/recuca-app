package co.recuca.empleados.dominio;

/**
 * Estado de un periodo laboral (RN-13).
 *
 * <p>Un periodo cerrado <b>no se reabre en ninguna circunstancia</b>: el
 * reingreso abre uno nuevo, no revive el anterior. Por eso {@link PeriodoLaboral}
 * no tiene ningún método que devuelva a VIGENTE.</p>
 */
public enum EstadoDelPeriodo {
    VIGENTE,
    CERRADO;

    public boolean estaVigente() {
        return this == VIGENTE;
    }
}
