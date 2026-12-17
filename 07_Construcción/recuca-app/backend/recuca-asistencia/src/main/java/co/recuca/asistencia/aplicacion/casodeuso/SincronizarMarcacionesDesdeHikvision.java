package co.recuca.asistencia.aplicacion.casodeuso;

import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision.EventoBruto;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision.Pagina;
import co.recuca.asistencia.aplicacion.puerto.MapeoDeIdentidadRepositorio;
import co.recuca.asistencia.aplicacion.puerto.MarcacionDeDispositivoRepositorio;
import co.recuca.asistencia.aplicacion.puerto.NotificadorDeAsistencia;
import co.recuca.asistencia.aplicacion.puerto.SincronizacionRepositorio;
import co.recuca.asistencia.dominio.MapeoDeIdentidad;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * CU-057 · Sincronizar registros de acceso desde Hikvision.
 *
 * <p>Trazabilidad: RF-ASI-01, RN-07, RN-11, RN-17, RN-18, RN-19 (DEC-175,
 * DEC-176, DEC-177).</p>
 *
 * <h2>Sin {@code GestorDeTransacciones} para todo el proceso, a propósito</h2>
 *
 * <p>Mismo criterio que {@code VerificarVencimientosDocumentales} (CU-030) y
 * {@code VerificarVencimientosDeContratos} (CU-037): cada evento se
 * incorpora en su propia operación. Si la ejecución se interrumpe a mitad de
 * camino (FE-04), lo ya incorporado queda incorporado — no hay nada que
 * revertir ni que reprocesar dos veces, porque {@link
 * MarcacionDeDispositivoRepositorio#existeEvento} hace cada incorporación
 * idempotente (criterio 6).</p>
 *
 * <h2>La marca de sincronización avanza por página, no al final</h2>
 *
 * <p>Es la lectura literal de FE-04: «el sistema procesa por bloques y
 * actualiza la marca de sincronización por bloque completado». Cada página
 * de {@link EventosDeAccesoHikvision#buscar} es un bloque; al completarla,
 * la marca avanza hasta el instante del último evento de esa página. Una
 * interrupción a mitad de la página siguiente no pierde lo ya avanzado.</p>
 *
 * <h2>Lo que este caso de uso todavía NO hace</h2>
 *
 * <p>No pagina explícitamente eventos de más de un día de antigüedad con
 * lógica de reintento distinta a FA-02: {@link #ejecutar} recibe {@code
 * desde} y confía en quien lo llama (el trabajo programado, o CU-057 FA-01
 * con un rango manual) para decidir cuánto recuperar.</p>
 */
public class SincronizarMarcacionesDesdeHikvision {

    private static final int TAMANO_PAGINA = 100;

    /**
     * Cuánto se vuelve a mirar hacia atrás en cada corrida (DEC-214). Un terminal
     * sin internet guarda las marcaciones y las entrega después, con la hora en que
     * ocurrieron: consultar solo desde la última corrida las dejaría fuera para
     * siempre. Tres días cubren un fin de semana. Lo ya incorporado se descarta por
     * {@code id_evento_externo}.
     */
    static final Duration SOLAPE = Duration.ofDays(3);

    private final EventosDeAccesoHikvision eventos;
    private final MapeoDeIdentidadRepositorio mapeos;
    private final EventoAccesoNoResueltoRepositorio noResueltos;
    private final SincronizacionRepositorio sincronizaciones;
    private final NotificadorDeAsistencia notificador;
    private final Reloj reloj;
    private final IncorporadorDeEventoComoMarcacion incorporador;

    public SincronizarMarcacionesDesdeHikvision(EventosDeAccesoHikvision eventos, MapeoDeIdentidadRepositorio mapeos,
                                                MarcacionDeDispositivoRepositorio marcaciones,
                                                EventoAccesoNoResueltoRepositorio noResueltos,
                                                SincronizacionRepositorio sincronizaciones,
                                                NotificadorDeAsistencia notificador, Reloj reloj) {
        this.eventos = eventos;
        this.mapeos = mapeos;
        this.noResueltos = noResueltos;
        this.sincronizaciones = sincronizaciones;
        this.notificador = notificador;
        this.reloj = reloj;
        this.incorporador = new IncorporadorDeEventoComoMarcacion(marcaciones, reloj);
    }

    /**
     * @param desde  inicio del rango. {@code null} usa la marca de la última
     *               ejecución exitosa (paso 2); si tampoco hay marca, se
     *               rechaza (primera sincronización: exige un rango
     *               explícito, para no arrastrar sin querer todo el
     *               histórico del dispositivo, «hace mucho» en uso).
     * @param hasta  fin del rango. {@code null} usa el instante actual.
     * @param disparoManual FA-01.
     */
    public Resultado ejecutar(Instant desde, Instant hasta, boolean disparoManual) {
        // ReglaDeNegocioViolada (409 con código, hallazgo de revisión) en vez de
        // IllegalStateException: esta última no tiene manejador propio en
        // ManejadorDeErrores y caía en el genérico (500 "Error interno"),
        // justo en el primer disparo manual tras una instalación nueva —el
        // único camino documentado para este caso.
        Instant marcaPrevia = desde != null ? null : sincronizaciones.marcaUltimaExitosa()
                .orElseThrow(() -> new ReglaDeNegocioViolada("SIN_SINCRONIZACION_PREVIA",
                        "Primera sincronización: indique 'desde' explícitamente (no hay una sincronización anterior)."));
        Instant inicioRango = desde != null ? desde : marcaPrevia.minus(SOLAPE);
        Instant finRango = hasta != null ? hasta : reloj.ahora();

        long sincronizacionId = sincronizaciones.iniciar(disparoManual);
        Contadores contadores = new Contadores();
        Map<String, String> ultimoTipoDelLote = new HashMap<>();
        Instant marcaAlcanzada = null;

        try {
            int pagina = 1;
            while (true) {
                Pagina p = eventos.buscar(inicioRango, finRango, pagina, TAMANO_PAGINA);
                contadores.recibidos += p.eventos().size();

                Instant ultimaDeLaPagina = procesarPagina(p.eventos(), sincronizacionId, ultimoTipoDelLote, contadores);
                if (ultimaDeLaPagina != null) {
                    // Las primeras páginas pueden ser del solape: la marca nunca retrocede.
                    marcaAlcanzada = marcaPrevia != null && ultimaDeLaPagina.isBefore(marcaPrevia)
                            ? marcaPrevia : ultimaDeLaPagina;
                    sincronizaciones.finalizar(sincronizacionId, "PARCIAL", contadores.recibidos, contadores.incorporados,
                            contadores.descartados, contadores.noResueltos, null, marcaAlcanzada);
                }

                if (p.eventos().isEmpty() || pagina * TAMANO_PAGINA >= p.totalRegistros()) {
                    break;
                }
                pagina++;
            }
            sincronizaciones.finalizar(sincronizacionId, "EXITOSA", contadores.recibidos, contadores.incorporados,
                    contadores.descartados, contadores.noResueltos, null, finRango);
            return new Resultado("EXITOSA", contadores.recibidos, contadores.incorporados, contadores.descartados,
                    contadores.noResueltos, null);
        } catch (EventosDeAccesoHikvision.FalloDeAutenticacion e) {
            // FE-02: no se resuelve solo, se notifica.
            String detalle = "Fallo de autenticación contra Hikvision: " + e.getMessage();
            notificador.fallaDeAutenticacion(detalle);
            sincronizaciones.finalizar(sincronizacionId, "FALLIDA", contadores.recibidos, contadores.incorporados,
                    contadores.descartados, contadores.noResueltos, detalle, marcaAlcanzada);
            return new Resultado("FALLIDA", contadores.recibidos, contadores.incorporados, contadores.descartados,
                    contadores.noResueltos, detalle);
        } catch (EventosDeAccesoHikvision.ApiNoDisponible e) {
            // FE-01: la marca NO avanza más allá de lo ya confirmado por página.
            String detalle = "API no disponible: " + e.getMessage();
            sincronizaciones.finalizar(sincronizacionId, "FALLIDA", contadores.recibidos, contadores.incorporados,
                    contadores.descartados, contadores.noResueltos, detalle, marcaAlcanzada);
            return new Resultado("FALLIDA", contadores.recibidos, contadores.incorporados, contadores.descartados,
                    contadores.noResueltos, detalle);
        } catch (RuntimeException e) {
            // Cualquier otro fallo —uno de verdad en Recuca (una restricción
            // de la base, un nulo inesperado), no del proveedor— se registra
            // como tal: etiquetarlo igual que FE-01 (hallazgo de revisión)
            // mandaba al administrador a revisar la conectividad con
            // Hikvision en vez del defecto real.
            String detalle = "Error inesperado durante la sincronización: " + e.getMessage();
            sincronizaciones.finalizar(sincronizacionId, "FALLIDA", contadores.recibidos, contadores.incorporados,
                    contadores.descartados, contadores.noResueltos, detalle, marcaAlcanzada);
            return new Resultado("FALLIDA", contadores.recibidos, contadores.incorporados, contadores.descartados,
                    contadores.noResueltos, detalle);
        }
    }

    private Instant procesarPagina(java.util.List<EventoBruto> pagina, long sincronizacionId,
                                   Map<String, String> ultimoTipoDelLote, Contadores contadores) {
        Instant ultima = null;
        for (EventoBruto evento : pagina) {
            procesarEvento(evento, sincronizacionId, ultimoTipoDelLote, contadores);
            ultima = evento.ocurridoEn();
        }
        return ultima;
    }

    private void procesarEvento(EventoBruto evento, long sincronizacionId, Map<String, String> ultimoTipoDelLote,
                                Contadores contadores) {
        // Criterio 6 / INV-MAR-04: idempotencia, en ambos destinos posibles.
        if (incorporador.yaIncorporado(evento.idEventoExterno()) || noResueltos.existeEvento(evento.idEventoExterno())) {
            contadores.descartados++;
            return;
        }

        Optional<MapeoDeIdentidad> mapeo = mapeos.buscarActivoPorIdentificador(evento.identificadorDispositivo());
        if (mapeo.isEmpty()) {
            // FA-03: se conserva, no se descarta.
            noResueltos.conservar(evento.identificadorDispositivo(), evento.ocurridoEn(), evento.idEventoExterno(),
                    evento.cargaOriginalJson());
            contadores.noResueltos++;
            return;
        }

        incorporador.incorporar(mapeo.get().empleadoId(), evento.ocurridoEn(), evento.direccion(),
                evento.identificadorDispositivo(), evento.idEventoExterno(), sincronizacionId, ultimoTipoDelLote);
        contadores.incorporados++;
    }

    private static final class Contadores {
        int recibidos;
        int incorporados;
        int descartados;
        int noResueltos;
    }

    public record Resultado(String resultado, int recibidos, int incorporados, int descartados, int noResueltos,
                            String detalleFallo) {}
}
