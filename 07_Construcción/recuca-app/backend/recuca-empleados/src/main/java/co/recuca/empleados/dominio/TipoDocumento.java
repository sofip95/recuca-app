package co.recuca.empleados.dominio;

/**
 * Tipo de documento de identidad (Anexo D, grupo IDENTIDAD).
 *
 * <p>Es un enumerado y no un catálogo administrable, a diferencia del turno o la
 * etnia, y la diferencia no es de comodidad: el dominio de valores lo fija la
 * Registraduría Nacional, no Recuca. Un catálogo administrable invitaría a que
 * alguien añadiera «Cédula» junto a «CC» y la ficha quedaría con dos formas de
 * decir lo mismo. La base lo hace cumplir con {@code ck_empleado_identidad_tipo},
 * que es el criterio C4 del modelo de datos.</p>
 */
public enum TipoDocumento {
    CC,
    CE,
    PASAPORTE,
    PERMISO_ESPECIAL;

    public static TipoDocumento de(String valor) {
        String limpio = valor == null ? "" : valor.strip().toUpperCase();
        for (TipoDocumento t : values()) {
            if (t.name().equals(limpio)) {
                return t;
            }
        }
        throw new co.recuca.compartido.dominio.ReglaDeNegocioViolada(
                "TIPO_DE_DOCUMENTO_INVALIDO",
                "El tipo de documento debe ser CC, CE, PASAPORTE o PERMISO_ESPECIAL.");
    }
}
