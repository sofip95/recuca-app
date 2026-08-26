package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

/**
 * Clasificación ABO/Rh (Anexo D, grupo MEDICA_EMERGENCIA).
 *
 * <p>El literal que viaja y que la base almacena es {@code "O+"}, no
 * {@code "O_POSITIVO"}: lo impone {@code ck_empleado_grupo_sanguineo}. Como un
 * identificador Java no admite {@code +} ni {@code -}, cada constante lleva su
 * literal, y {@link #literal()} es el único punto por el que ese texto sale hacia
 * la base. Derivarlo del nombre con reemplazos de texto habría funcionado hasta
 * el día en que alguien añadiera una constante que no siguiera la convención.</p>
 */
public enum GrupoSanguineo {

    O_POSITIVO("O+"),
    O_NEGATIVO("O-"),
    A_POSITIVO("A+"),
    A_NEGATIVO("A-"),
    B_POSITIVO("B+"),
    B_NEGATIVO("B-"),
    AB_POSITIVO("AB+"),
    AB_NEGATIVO("AB-");

    private final String literal;

    GrupoSanguineo(String literal) {
        this.literal = literal;
    }

    /** El texto que almacena {@code empleado.grupo_sanguineo}. */
    public String literal() {
        return literal;
    }

    /** Acepta tanto el literal clínico ({@code "O+"}) como el nombre de la constante. */
    public static GrupoSanguineo de(String valor) {
        String limpio = valor == null ? "" : valor.strip().toUpperCase();
        for (GrupoSanguineo g : values()) {
            if (g.literal.equals(limpio) || g.name().equals(limpio)) {
                return g;
            }
        }
        throw new ReglaDeNegocioViolada("GRUPO_SANGUINEO_INVALIDO",
                "El grupo sanguíneo debe ser uno de O+, O-, A+, A-, B+, B-, AB+ o AB-.");
    }
}
