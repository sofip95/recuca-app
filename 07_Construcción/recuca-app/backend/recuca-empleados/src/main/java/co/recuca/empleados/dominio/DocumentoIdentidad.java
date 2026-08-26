package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;

/**
 * Documento de identidad del empleado: tipo, número y fecha de expedición
 * (Anexo D, criterio C2 del modelo de datos, que lo embebe con prefijo
 * {@code identidad_*}).
 *
 * <h2>Por qué es un objeto de valor inmutable</h2>
 *
 * <p>RN-01 declara la cédula identificador único e <b>inmutable</b>, y CU-008
 * FE-02 lo remacha: «un error en la cédula obliga a revisar el registro con el
 * administrador y no se corrige mediante edición ordinaria». Modelarlo como un
 * objeto de valor sin mutadores convierte esa regla en algo que el compilador
 * hace cumplir: {@link Empleado} no expone ninguna operación que lo reemplace, de
 * modo que ninguna futura pantalla de edición podrá cambiarlo por descuido.</p>
 *
 * <p>La unicidad, en cambio, NO se comprueba aquí: la hace cumplir
 * {@code uq_empleado_identidad} sobre una columna {@code citext}, y el mensaje de
 * CU-007 FE-01 lo construye {@code TraduccionDeRestricciones}.</p>
 */
public record DocumentoIdentidad(TipoDocumento tipo, String numero, LocalDate fechaExpedicion) {

    public DocumentoIdentidad {
        if (tipo == null) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "El tipo de documento es obligatorio (CU-007 FE-02).");
        }
        numero = Textos.obligatorio(numero, "número de documento", 40);
        if (!numero.matches("^[A-Za-z0-9-]+$")) {
            // Sin esto, un número pegado con espacios o puntos —«1.020.304»—
            // entraría como un valor distinto de «1020304» y uq_empleado_identidad
            // no lo detectaría: la misma persona quedaría registrada dos veces sin
            // que ninguna restricción protestara. Es el fallo que RN-01 existe
            // para impedir.
            throw new ReglaDeNegocioViolada("NUMERO_DE_DOCUMENTO_INVALIDO",
                    "El número de documento solo admite letras, dígitos y guiones, "
                    + "sin puntos ni espacios (RN-01).");
        }
        if (fechaExpedicion == null) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "La fecha de expedición del documento es obligatoria (CU-007 FE-02).");
        }
    }

    public static DocumentoIdentidad de(String tipo, String numero, LocalDate fechaExpedicion) {
        return new DocumentoIdentidad(TipoDocumento.de(tipo), numero, fechaExpedicion);
    }
}
