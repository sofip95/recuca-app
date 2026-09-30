package co.recuca.asistencia.aplicacion.puerto;

import java.time.Instant;
import java.util.List;

/**
 * CU-057 paso 2 · consulta paginada de eventos de acceso contra la
 * plataforma que administra el dispositivo (Hik-Connect for Teams / DEC-175,
 * DEC-176, DEC-177), no contra el terminal directo.
 */
public interface EventosDeAccesoHikvision {

    /**
     * Página de eventos ocurridos en {@code [desde, hasta]}, de más antiguo a
     * más reciente. {@code pagina} arranca en 1.
     *
     * @throws FalloDeAutenticacion CU-057 FE-02 · el AppKey/AppSecret no son
     *         válidos, o la sesión no puede renovarse.
     * @throws ApiNoDisponible CU-057 FE-01 · fallo de red o del servicio.
     */
    Pagina buscar(Instant desde, Instant hasta, int pagina, int tamanoPagina);

    /** {@code direccion}: {@code null} o {@code 0} sin dato, {@code 1} entrada, {@code 2} salida (DEC-177). */
    record EventoBruto(String idEventoExterno, String identificadorDispositivo, Instant ocurridoEn,
                       Integer direccion, String cargaOriginalJson) {}

    record Pagina(List<EventoBruto> eventos, int totalRegistros) {}

    class FalloDeAutenticacion extends RuntimeException {
        public FalloDeAutenticacion(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }

    class ApiNoDisponible extends RuntimeException {
        public ApiNoDisponible(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }
}
