package co.recuca.asistencia.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * CU-057 · escritura de {@code asistencia.marcacion} de origen DISPOSITIVO.
 * Distinto de {@code RegistroDeMarcacionManual} (M05): ese solo toca
 * {@code MANUAL} (INV-MAR-02), este solo toca {@code DISPOSITIVO}.
 */
public interface MarcacionDeDispositivoRepositorio {

    /** CU-057 criterio 6 · idempotencia por {@code id_evento_externo} (INV-MAR-04). */
    boolean existeEvento(String idEventoExterno);

    /**
     * El tipo de la última marcación de origen DISPOSITIVO de ese empleado
     * en ese día local, si tiene alguna. Es la base de la alternancia
     * cronológica cuando el evento no trae {@code direction} (DEC-174,
     * DEC-177): sin este dato, la primera marcación del día siguiente a
     * reiniciar el proceso volvería a contarse como si fuera la primera de
     * la vida del empleado.
     */
    Optional<String> ultimoTipoDelDia(EmpleadoId empleadoId, LocalDate fechaLocal);

    /** Incorpora la marcación y devuelve su id. */
    long incorporar(EmpleadoId empleadoId, Instant ocurridaEn, LocalDate fechaLocal, String tipo,
                    String identificadorDispositivo, String idEventoExterno, boolean inconsistente,
                    long sincronizacionId);
}
