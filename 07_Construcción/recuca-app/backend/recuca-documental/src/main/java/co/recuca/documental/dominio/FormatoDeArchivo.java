package co.recuca.documental.dominio;

/**
 * Lista cerrada de formatos de archivo que el sistema admite (RF-DOC-05,
 * DEC-030, CU-020 paso 4).
 *
 * <p>Es un dominio de SEGURIDAD, no de configuración (comentario de
 * {@code documental.tipo_documento_formato} en V4): el administrador elige
 * entre estos cinco, sin poder incorporar uno fuera de la lista. El {@code
 * CHECK} de la base hace la misma comprobación; esta enumeración es lo que
 * hace que un valor fuera de la lista no compile en el borde de la aplicación.</p>
 */
public enum FormatoDeArchivo {
    PDF,
    JPG,
    PNG,
    DOCX,
    XLSX
}
