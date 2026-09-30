package co.recuca.asistencia.aplicacion.puerto;

import java.time.Instant;
import java.util.Optional;

/** CU-057 paso 7/8 · bitácora operativa de {@code asistencia.sincronizacion_hikvision}. */
public interface SincronizacionRepositorio {

    /** La marca de agua de la última ejecución EXITOSA, si hubo alguna (CU-057 paso 2). */
    Optional<Instant> marcaUltimaExitosa();

    /** Abre la ejecución y devuelve su id. */
    long iniciar(boolean disparoManual);

    /**
     * Cierra la ejecución con su resultado. {@code nuevaMarca} nulo deja la
     * marca sin avanzar (FE-01: «NO avanzarla ante un fallo es lo que
     * garantiza que no se pierdan eventos del periodo fallido»).
     */
    void finalizar(long id, String resultado, int eventosRecibidos, int incorporados, int descartados,
                   int noResueltos, String detalleFallo, Instant nuevaMarca);
}
