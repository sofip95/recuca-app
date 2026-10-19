package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * CU-051, CU-052, CU-053 · lectura de {@code asistencia.marcacion}, esquema
 * de M07 (puerto diminuto, DEC-066).
 *
 * <p>M07 (Control de Asistencia) está bloqueado en este ciclo por depender
 * de la API de Hikvision (DEC-147); el esquema físico ya existe (MER §10) y
 * este puerto solo lo LEE. Mientras nadie sincronice, las consultas
 * devuelven listas vacías, que es un estado válido y no una anomalía
 * (CU-051 FE-01): «un mes sin marcaciones ni novedades» es exactamente lo
 * que hay hoy, y seguirá siendo cierto hasta que M07 exista.</p>
 */
public interface MarcacionesDelEmpleado {

    /** CU-051, CU-052 · las marcaciones del mes de un empleado, con sus horas. */
    List<Marcacion> delMes(EmpleadoId empleadoId, YearMonth mes);

    /**
     * CU-053 · cuántos días distintos con al menos una marcación tiene cada
     * empleado activo en el mes (clave: el identificador del empleado).
     */
    Map<Long, Long> diasConMarcacionPorEmpleado(YearMonth mes);

    /** Panel general de ausentismo · todas las marcaciones de ese día, de cualquier empleado. */
    List<MarcacionDelDia> delDia(LocalDate fecha);

    record Marcacion(LocalDate fechaLocal, Instant ocurridaEn, String tipo, String origen) {}

    record MarcacionDelDia(long empleadoId, Instant ocurridaEn, String tipo, String origen) {}
}
