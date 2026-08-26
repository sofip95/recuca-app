package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.time.Period;

/**
 * Grupo IDENTIDAD del Anexo D: quién es la persona y cómo se la contacta.
 *
 * <p>El documento va aparte, en {@link DocumentoIdentidad}, porque es lo único de
 * este grupo que RN-01 declara inmutable. Separarlo hace que {@link Empleado}
 * pueda ofrecer una operación de edición sobre el resto sin ofrecer ninguna sobre
 * él (CU-008 FE-02).</p>
 *
 * <p><b>La edad no está</b>, y no es un olvido: se calcula desde la fecha de
 * nacimiento (RF-EMP-08, criterio C11) y no tiene columna. Almacenarla produciría
 * un dato que envejece mal —correcto el día que se escribe y falso al siguiente
 * cumpleaños— y que además contradiría a su propia fuente.</p>
 */
public record Identidad(String nombres,
                        String apellidos,
                        LocalDate fechaNacimiento,
                        String correo,
                        String celular) {

    /**
     * Banda de edad admisible al registrar (CU-007 FE-03).
     *
     * <p><b>Los 15 años</b> son el mínimo con el que la ley colombiana admite un
     * vínculo laboral, y solo con autorización del inspector de trabajo (Ley 1098
     * de 2006, artículo 35). No es el mínimo habitual de Recuca sino el mínimo
     * legal: poner 18 aquí impediría registrar a un aprendiz autorizado, y el
     * sistema no debe decidir por la ley.</p>
     *
     * <p><b>Los 100 años</b> no responden a ninguna norma —no existe edad máxima
     * para trabajar— sino a que una fecha de nacimiento que implique más de un
     * siglo es, en la práctica, un error de digitación en el año. Es un límite de
     * plausibilidad, que es exactamente lo que FE-03 pide.</p>
     *
     * <p><b>Confirmado con Recuca el 24 de agosto de 2026:</b> el mínimo se queda
     * en 15. Ya no es el mínimo legal heredado por falta de respuesta, sino la
     * banda que la empresa acepta, y por eso esta constante no debe cambiarse sin
     * una decisión nueva (DEC-082).</p>
     */
    public static final int EDAD_MINIMA = 15;
    public static final int EDAD_MAXIMA = 100;

    private static final String PATRON_CORREO = "^[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}$";

    public Identidad {
        nombres = Textos.obligatorio(nombres, "nombres", 120);
        apellidos = Textos.obligatorio(apellidos, "apellidos", 120);
        correo = Textos.obligatorio(correo, "correo electrónico", 254).toLowerCase();
        if (!correo.matches(PATRON_CORREO)) {
            throw new ReglaDeNegocioViolada("CORREO_INVALIDO",
                    "El correo electrónico no tiene un formato válido (CU-007 FE-02).");
        }
        celular = Textos.obligatorio(celular, "celular", 25);
        if (fechaNacimiento == null) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "La fecha de nacimiento es obligatoria (CU-007 FE-02).");
        }
    }

    /**
     * CU-007 FE-03 · coherencia de la fecha de nacimiento contra el día de hoy.
     *
     * <p>Recibe el día como parámetro y no lo consulta: el dominio nunca llama a
     * {@code LocalDate.now()} —lo prohíbe una regla de ArchUnit— porque una regla
     * que dependa de la fecha del sistema no se puede probar.</p>
     */
    void exigirCoherenciaCon(LocalDate hoy) {
        if (!fechaNacimiento.isBefore(hoy)) {
            throw new ReglaDeNegocioViolada("FECHA_DE_NACIMIENTO_FUTURA",
                    "La fecha de nacimiento no puede ser hoy ni una fecha futura (CU-007 FE-03).");
        }
        int edad = edadEn(hoy);
        if (edad < EDAD_MINIMA || edad > EDAD_MAXIMA) {
            throw new ReglaDeNegocioViolada("EDAD_NO_PLAUSIBLE",
                    "La fecha de nacimiento implica una edad de " + edad + " años, fuera de la banda "
                    + "admisible para un vínculo laboral (" + EDAD_MINIMA + " a " + EDAD_MAXIMA
                    + ", CU-007 FE-03).");
        }
    }

    /** RF-EMP-08 · la edad se calcula, nunca se digita ni se almacena. */
    public int edadEn(LocalDate hoy) {
        return Period.between(fechaNacimiento, hoy).getYears();
    }
}
