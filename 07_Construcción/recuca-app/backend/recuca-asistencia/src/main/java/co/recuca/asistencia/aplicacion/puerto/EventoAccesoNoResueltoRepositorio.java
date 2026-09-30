package co.recuca.asistencia.aplicacion.puerto;

import java.time.Instant;
import java.util.List;

/**
 * CU-057 FA-03 · eventos cuyo identificador no resuelve ningún empleado
 * (paso 4). Se conservan en lugar de descartarse, en su propia tabla y no
 * como una marcación con empleado nulo (comentario de {@code
 * asistencia.evento_acceso_no_resuelto}).
 */
public interface EventoAccesoNoResueltoRepositorio {

    /** Idempotencia, igual que {@link MarcacionDeDispositivoRepositorio#existeEvento}. */
    boolean existeEvento(String idEventoExterno);

    void conservar(String identificadorDispositivo, Instant ocurridoEn, String idEventoExterno, String cargaOriginalJson);

    /** CU-058 paso 3 · identificadores con eventos pendientes, para el panel de configuración del mapeo. */
    List<ResumenIdentificador> listarIdentificadoresPendientes();

    /** CU-058 paso 7 · los eventos de ese identificador, en orden cronológico, para reprocesarlos. */
    List<EventoPendiente> listarPorIdentificador(String identificadorDispositivo);

    /** CU-058 paso 7 · deja el evento como incorporado, ligado a la marcación que se creó a partir de él. */
    void marcarIncorporado(long eventoId, long marcacionId);

    record ResumenIdentificador(String identificadorDispositivo, long cantidad, Instant masReciente) {}

    /** {@code direccion}: la del evento original, extraída de {@code carga_original} (ver DEC-177). */
    record EventoPendiente(long id, Instant ocurridoEn, String idEventoExterno, Integer direccion) {}
}
