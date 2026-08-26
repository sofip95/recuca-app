package co.recuca.compartido.dominio;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Puerto de tiempo.
 *
 * <p>El dominio nunca llama a {@code Instant.now()}. Toda regla que dependa de
 * la fecha —caducidad de la credencial inicial, fin del bloqueo, vencimiento de
 * un documento— es exactamente la que hay que poder probar en el pasado y en el
 * futuro sin esperar. Con la llamada estática incrustada, esas pruebas solo se
 * pueden escribir con trucos de reescritura de bytecode.</p>
 */
public interface Reloj {

    Instant ahora();

    /** Zona horaria del negocio: Colombia no tiene horario de verano (UTC-5 todo el año). */
    ZoneId zona();

    default LocalDate hoy() {
        return ahora().atZone(zona()).toLocalDate();
    }
}
