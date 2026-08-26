package co.recuca.empleados.dominio;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;


/**
 * Código estable de un catálogo paramétrico (RF-EMP-13, RF-EMP-15, DEC-027).
 *
 * <p>Es un objeto de valor y no un enumerado, y la diferencia importa: el
 * administrador no puede crear catálogos —CU-132 administra sus <b>valores</b>,
 * no la lista de catálogos—, pero los módulos siguientes sí añadirán catálogos
 * nuevos por migración, como hizo M10 con {@code ESTADO_CAMBIO_SGSST}. Un
 * enumerado obligaría a recompilar para eso.</p>
 */
public record CodigoDeCatalogo(String valor) {

    /**
     * El único catálogo con literales de auditoría propios en el Anexo H.
     *
     * <p>De ahí sale DEC-075: CU-132 emite {@code TURNO_*} cuando administra este
     * catálogo y {@code ELEMENTO_CATALOGO_*} para los demás. Quien audite «qué se
     * tocó de los turnos» filtra por acción; si todo se registrara con el literal
     * genérico tendría que leer asiento por asiento para saber a qué catálogo se
     * refiere, que es justo lo que el filtro de CU-005 existe para evitar.</p>
     */
    public static final CodigoDeCatalogo TURNO = new CodigoDeCatalogo("TURNO");

    public CodigoDeCatalogo {
        String limpio = valor == null ? "" : valor.strip().toUpperCase();
        if (limpio.isEmpty()) {
            throw new ReglaDeNegocioViolada("CATALOGO_SIN_CODIGO",
                    "Hay que indicar el catálogo.");
        }
        if (!limpio.matches("^[A-Z][A-Z0-9_]*$")) {
            throw new ReglaDeNegocioViolada("CODIGO_DE_CATALOGO_INVALIDO",
                    "El código del catálogo solo admite mayúsculas, dígitos y guion bajo.");
        }
        valor = limpio;
    }

    public static CodigoDeCatalogo de(String valor) {
        return new CodigoDeCatalogo(valor);
    }

    public boolean esDeTurnos() {
        return TURNO.valor.equals(valor);
    }

    /** DEC-075 · el literal específico manda cuando existe. */
    public AccionAuditable accionAlCrear() {
        return esDeTurnos() ? AccionAuditable.TURNO_CREADO
                            : AccionAuditable.ELEMENTO_CATALOGO_CREADO;
    }

    public AccionAuditable accionAlModificar() {
        return esDeTurnos() ? AccionAuditable.TURNO_MODIFICADO
                            : AccionAuditable.ELEMENTO_CATALOGO_MODIFICADO;
    }

    public AccionAuditable accionAlDesactivar() {
        return esDeTurnos() ? AccionAuditable.TURNO_DESACTIVADO
                            : AccionAuditable.ELEMENTO_CATALOGO_DESACTIVADO;
    }

    @Override
    public String toString() {
        return valor;
    }
}
