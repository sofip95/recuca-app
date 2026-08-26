package co.recuca.compartido.dominio;

/**
 * Identificador tipado. Un {@code long} desnudo permite pasar el id de un
 * empleado donde se espera el de una cuenta y compila sin protestar; este
 * envoltorio convierte ese error en un fallo de compilación.
 */
public record CuentaAccesoId(long valor) {

    public CuentaAccesoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador debe ser positivo, y llegó " + valor);
        }
    }

    public static CuentaAccesoId de(long valor) {
        return new CuentaAccesoId(valor);
    }

    @Override
    public String toString() {
        return String.valueOf(valor);
    }
}
