package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;

/**
 * Inducción con contenido en video y examen (CU-082, RF-CAP-09, RF-SST-21).
 * Agregado propio, no actividad (DEC-040): sin QR, sin sesiones mensuales y
 * sin ventana. El video se elabora aparte y aquí solo se enlaza; el examen es
 * nativo y reutiliza el cuestionario de CU-076 (DEC-205).
 *
 * <p>Una inducción activa aplica a todo empleado activo que no la tenga
 * presentada en su periodo laboral vigente: así quien reingresa la realiza de
 * nuevo (FA-01, RN-13) sin una tabla de asignación.</p>
 */
public record Induccion(Long id, String nombre, String urlContenido, EstadoDeInduccion estado, Instant creadaEn) {

    public Induccion {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaDeNegocioViolada("INDUCCION_INCOMPLETA", "El nombre de la inducción es obligatorio.");
        }
        nombre = nombre.strip();
        if (nombre.length() > 200) {
            throw new ReglaDeNegocioViolada("INDUCCION_INCOMPLETA", "El nombre no puede pasar de 200 caracteres.");
        }
        urlContenido = urlContenido == null || urlContenido.isBlank() ? null : urlContenido.strip();
        if (urlContenido != null && (urlContenido.length() > 500
                || !(urlContenido.startsWith("https://") || urlContenido.startsWith("http://")))) {
            throw new ReglaDeNegocioViolada("URL_DE_CONTENIDO_INVALIDA",
                    "El enlace al contenido debe empezar por https:// (o http://) y tener hasta 500 caracteres.");
        }
        if (estado == null) estado = EstadoDeInduccion.ACTIVO;
    }

    /** CU-082 FE-01 · sin contenido no se puede presentar el examen. */
    public boolean contenidoDisponible() {
        return urlContenido != null;
    }
}
