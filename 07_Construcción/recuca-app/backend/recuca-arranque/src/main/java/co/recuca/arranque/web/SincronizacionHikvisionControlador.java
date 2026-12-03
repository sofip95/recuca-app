package co.recuca.arranque.web;

import co.recuca.asistencia.aplicacion.casodeuso.SincronizarMarcacionesDesdeHikvision;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * CU-057 FA-01 · escotilla operativa: disparar la sincronización sin esperar
 * al intervalo programado (mismo criterio que {@code
 * VerificacionDeVencimientosControlador}, CU-030). {@code desde}/{@code
 * hasta} explícitos permiten acotar la primera sincronización —sin ellos,
 * y sin una ejecución exitosa previa, se rechaza (ver la clase del caso de
 * uso): un dispositivo en uso «hace mucho» no debe arrastrar todo su
 * histórico en el primer intento.
 */
@RestController
@RequestMapping("/api/asistencia/sincronizacion")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class SincronizacionHikvisionControlador {

    private final SincronizarMarcacionesDesdeHikvision sincronizar;

    public SincronizacionHikvisionControlador(SincronizarMarcacionesDesdeHikvision sincronizar) {
        this.sincronizar = sincronizar;
    }

    public record RespuestaSincronizacion(String resultado, int recibidos, int incorporados, int descartados,
                                          int noResueltos, String detalleFallo) {
        static RespuestaSincronizacion de(SincronizarMarcacionesDesdeHikvision.Resultado r) {
            return new RespuestaSincronizacion(r.resultado(), r.recibidos(), r.incorporados(), r.descartados(),
                    r.noResueltos(), r.detalleFallo());
        }
    }

    @PostMapping
    public RespuestaSincronizacion ejecutarAhora(@RequestParam(required = false) Instant desde,
                                                 @RequestParam(required = false) Instant hasta) {
        return RespuestaSincronizacion.de(sincronizar.ejecutar(desde, hasta, true));
    }
}
