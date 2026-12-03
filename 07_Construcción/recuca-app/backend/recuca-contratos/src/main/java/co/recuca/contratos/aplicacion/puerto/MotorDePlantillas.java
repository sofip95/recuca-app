package co.recuca.contratos.aplicacion.puerto;

import java.util.Map;
import java.util.Set;

/**
 * Lee y rellena una plantilla de Word con marcas {@code {{codigo}}} (CU-034,
 * CU-036, DEC-202). La aplicación no sabe nada del formato DOCX: eso vive en
 * el adaptador.
 */
public interface MotorDePlantillas {

    /**
     * Las marcas {@code {{codigo}}} que contiene el documento, en cuerpo,
     * tablas, encabezados y pies de página.
     *
     * @throws co.recuca.compartido.dominio.ReglaDeNegocioViolada si el archivo
     *         no se puede leer como un documento de Word.
     */
    Set<String> marcasDe(byte[] docx);

    /** El mismo documento con cada marca sustituida por su valor, conservando el formato del texto. */
    byte[] rellenar(byte[] docx, Map<String, String> valores);
}
