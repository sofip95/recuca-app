package co.recuca.asistencia.aplicacion.casodeuso;

import co.recuca.asistencia.aplicacion.puerto.MarcacionDeDispositivoRepositorio;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.Reloj;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

/**
 * Colaborador compartido entre CU-057 (paso 6) y CU-058 (paso 7, reprocesar
 * eventos no resueltos al establecer el mapeo): las dos vías terminan en la
 * misma pregunta —qué tipo y qué fecha lleva un evento ya resuelto— y no
 * exponerse como bean (no abre transacción ni audita por sí mismo, igual
 * criterio que {@code CargarDocumentoSolicitado} con {@code
 * CargarDocumentoDeEmpleado}, DEC-159).
 */
final class IncorporadorDeEventoComoMarcacion {

    private final MarcacionDeDispositivoRepositorio marcaciones;
    private final Reloj reloj;

    IncorporadorDeEventoComoMarcacion(MarcacionDeDispositivoRepositorio marcaciones, Reloj reloj) {
        this.marcaciones = marcaciones;
        this.reloj = reloj;
    }

    /** Criterio 6 / INV-MAR-04: idempotencia por {@code id_evento_externo}. */
    boolean yaIncorporado(String idEventoExterno) {
        return marcaciones.existeEvento(idEventoExterno);
    }

    /**
     * @param loteEnMemoria el «último tipo del día» ya resuelto en este lote,
     *                      para no ir a la base por cada evento cuando varios
     *                      del mismo empleado y día se procesan seguidos.
     */
    long incorporar(EmpleadoId empleadoId, Instant ocurridoEn, Integer direccion, String identificadorDispositivo,
                    String idEventoExterno, long sincronizacionId, Map<String, String> loteEnMemoria) {
        LocalDate fechaLocal = ocurridoEn.atZone(reloj.zona()).toLocalDate();
        // FE-03 de CU-057: fecha futura respecto al momento de procesar. Se
        // almacena marcada, nunca se descarta (comentario de la columna).
        boolean inconsistente = ocurridoEn.isAfter(reloj.ahora());

        String tipo = determinarTipo(direccion, empleadoId, fechaLocal, loteEnMemoria);

        long id = marcaciones.incorporar(empleadoId, ocurridoEn, fechaLocal, tipo, identificadorDispositivo,
                idEventoExterno, inconsistente, sincronizacionId);
        loteEnMemoria.put(empleadoId.valor() + "|" + fechaLocal, tipo);
        return id;
    }

    /**
     * DEC-174/DEC-177 · prioriza {@code direction} cuando el punto de acceso
     * lo informa; si no ({@code null} o {@code 0}), alterna cronológicamente
     * dentro del día local del empleado, contando solo origen DISPOSITIVO
     * (INV-MAR-02).
     */
    private String determinarTipo(Integer direccion, EmpleadoId empleadoId, LocalDate fechaLocal,
                                  Map<String, String> loteEnMemoria) {
        if (direccion != null) {
            if (direccion == 1) return "ENTRADA";
            if (direccion == 2) return "SALIDA";
        }
        String clave = empleadoId.valor() + "|" + fechaLocal;
        String ultimo = loteEnMemoria.get(clave);
        if (ultimo == null) {
            ultimo = marcaciones.ultimoTipoDelDia(empleadoId, fechaLocal).orElse(null);
        }
        return "ENTRADA".equals(ultimo) ? "SALIDA" : "ENTRADA";
    }
}
