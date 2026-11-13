package co.recuca.contratos.aplicacion.puerto;

/**
 * Convierte el contrato generado (Word) a PDF, que es lo que firma OpenSign
 * (CU-034, DEC-202). El adaptador usa Gotenberg (LibreOffice en un
 * contenedor), para que el PDF quede igual al Word.
 */
public interface ConversorAPdf {

    /** @throws FalloDeConversion si el servicio no responde o no pudo convertir (CU-034 FE-03). */
    byte[] aPdf(byte[] docx, String nombreArchivo);

    class FalloDeConversion extends RuntimeException {
        public FalloDeConversion(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }
}
