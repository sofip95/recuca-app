package co.recuca.firma.dominio;

import java.time.Instant;
import java.util.Objects;

/**
 * Lo que el proveedor entrega al firmar (RF-FIR-02). Inmutable por
 * construcción: INV-FIR-11 prohíbe que estas columnas se actualicen una vez
 * escritas, y un objeto sin mutadores hace que esa prohibición no dependa
 * solo de que nadie llame al mutador que no existe.
 */
public record EvidenciaDeFirma(String identidad, Instant fechaHora, String datosProveedorJson,
                               String huellaDocumento) {

    public EvidenciaDeFirma {
        identidad = Textos.obligatorio(identidad, "identidad del firmante", 300);
        Objects.requireNonNull(fechaHora, "La fecha y hora de la firma son obligatorias");
    }
}
