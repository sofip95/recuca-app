package co.recuca.asistencia.aplicacion.casodeuso;

import co.recuca.asistencia.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.asistencia.aplicacion.puerto.EmpleadosParaMapeo;
import co.recuca.asistencia.aplicacion.puerto.EmpleadosParaMapeo.Resumen;
import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio;
import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio.EventoPendiente;
import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio.ResumenIdentificador;
import co.recuca.asistencia.aplicacion.puerto.MapeoDeIdentidadRepositorio;
import co.recuca.asistencia.aplicacion.puerto.MarcacionDeDispositivoRepositorio;
import co.recuca.asistencia.dominio.MapeoDeIdentidad;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * CU-058 · Mapear identificador biométrico con la cédula.
 *
 * <p>Trazabilidad: RF-ASI-03, RN-01, RN-07, RN-11, RN-19 (DEC-172).</p>
 *
 * <h2>Dos verbos para dos flujos distintos</h2>
 *
 * <p>{@link #asignar} es el camino normal (paso 5): rechaza el identificador
 * si ya está {@code ACTIVO} para <b>otro</b> empleado (FE-01), «un
 * identificador compartido asignaría a una persona las marcaciones de otra».
 * {@link #reasignar} es la acción deliberada y distinta de FA-02, para
 * cuando el dispositivo reutilizó el identificador de verdad: el
 * administrador la elige a propósito, no ocurre como efecto secundario de
 * asignar. Las marcaciones ya incorporadas nunca cambian de dueño —ni
 * {@link MapeoDeIdentidadRepositorio#asignar} las toca— porque {@code
 * asistencia.marcacion} no referencia el mapeo, solo conserva el
 * identificador de origen para trazabilidad (RN-01, INV-MAP-01).</p>
 *
 * <h2>El paso 7 comparte lógica con CU-057</h2>
 *
 * <p>Reprocesar un evento no resuelto y sincronizar uno nuevo son la misma
 * pregunta —qué tipo y qué fecha lleva—, resuelta por el mismo colaborador,
 * {@link IncorporadorDeEventoComoMarcacion}, que ninguno de los dos casos de
 * uso expone como bean (no abre transacción ni audita por sí mismo, DEC-159).</p>
 */
public class MapearIdentificadorBiometrico {

    private final MapeoDeIdentidadRepositorio mapeos;
    private final EmpleadosParaMapeo empleados;
    private final EventoAccesoNoResueltoRepositorio noResueltos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final IncorporadorDeEventoComoMarcacion incorporador;

    public MapearIdentificadorBiometrico(MapeoDeIdentidadRepositorio mapeos, EmpleadosParaMapeo empleados,
                                         EventoAccesoNoResueltoRepositorio noResueltos,
                                         MarcacionDeDispositivoRepositorio marcaciones, Auditor auditor,
                                         GestorDeTransacciones transacciones, Reloj reloj) {
        this.mapeos = mapeos;
        this.empleados = empleados;
        this.noResueltos = noResueltos;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.incorporador = new IncorporadorDeEventoComoMarcacion(marcaciones, reloj);
    }

    /**
     * CU-058 paso 2 · empleados con sus identificadores asignados, y los que
     * aún no tienen ninguno ({@code identificadoresDispositivo} vacío).
     *
     * <p>Un empleado puede tener más de un mapeo {@code ACTIVO} a la vez —el
     * dominio lo permite, puede tener más de un dispositivo (DEC-184)—, así
     * que se agrupan todos los suyos en vez de quedarse con uno arbitrario
     * (hallazgo de revisión: un {@code Map} de un solo valor por empleado
     * descartaba en silencio cualquier segundo mapeo).</p>
     */
    public List<Configuracion> listarParaConfiguracion() {
        List<Resumen> activos = empleados.listarActivos();
        Map<Long, List<String>> identificadoresPorEmpleado = new LinkedHashMap<>();
        for (MapeoDeIdentidad mapeo : mapeos.listarActivos()) {
            identificadoresPorEmpleado.computeIfAbsent(mapeo.empleadoId().valor(), k -> new ArrayList<>())
                    .add(mapeo.identificadorDispositivo());
        }
        return activos.stream()
                .map(e -> new Configuracion(e.id(), e.cedula(), e.nombreCompleto(),
                        identificadoresPorEmpleado.getOrDefault(e.id().valor(), List.of())))
                .toList();
    }

    /** CU-058 paso 3 · identificadores con eventos que no corresponden a ningún empleado. */
    public List<ResumenIdentificador> listarIdentificadoresPendientes() {
        return noResueltos.listarIdentificadoresPendientes();
    }

    /**
     * CU-058 pasos 4 a 6 y 8, FE-02 · asigna un identificador nuevo o
     * confirma el que ya tenía ese mismo empleado. Rechaza (FE-01) si el
     * identificador ya pertenece {@code ACTIVO} a otro empleado: para ese
     * caso existe {@link #reasignar}, una acción distinta y deliberada.
     */
    public ResultadoDeAsignacion asignar(String identificadorDispositivo, EmpleadoId empleadoId, ActorDeLaOperacion actor) {
        Resumen empleado = empleadoValidoParaMapeo(empleadoId);
        return transacciones.enTransaccion(() -> {
            Optional<MapeoDeIdentidad> activo = mapeos.buscarActivoPorIdentificador(identificadorDispositivo);
            if (activo.isPresent() && activo.get().empleadoId().valor() != empleadoId.valor()) {
                // FE-01: el sistema indica a qué empleado corresponde.
                Resumen otro = empleados.consultar(activo.get().empleadoId()).orElse(null);
                String deQuien = otro != null ? otro.nombreCompleto() + " (" + otro.cedula() + ")"
                        : "empleado " + activo.get().empleadoId();
                throw new ReglaDeNegocioViolada("IDENTIFICADOR_YA_ASOCIADO",
                        "El identificador '" + identificadorDispositivo + "' ya está asociado a " + deQuien
                        + " (CU-058 FE-01). Use la reasignación si el dispositivo reutilizó el identificador.");
            }
            if (activo.isPresent()) {
                // Mismo empleado: nada que cambiar, ni asiento nuevo que escribir, ni nada que reprocesar.
                return new ResultadoDeAsignacion(activo.get(), 0);
            }
            return guardarYAuditar(identificadorDispositivo, empleadoId, empleado, null, actor);
        });
    }

    /**
     * CU-058 FA-02 · reasignación deliberada: el dispositivo reutilizó el
     * identificador para otra persona. Deja {@code REASIGNADO} el mapeo
     * anterior —de quien fuera— sin tocar sus marcaciones ya incorporadas, y
     * crea el nuevo mapeo {@code ACTIVO}.
     */
    public ResultadoDeAsignacion reasignar(String identificadorDispositivo, EmpleadoId nuevoEmpleadoId, ActorDeLaOperacion actor) {
        Resumen empleado = empleadoValidoParaMapeo(nuevoEmpleadoId);
        return transacciones.enTransaccion(() -> {
            EmpleadoId anterior = mapeos.buscarActivoPorIdentificador(identificadorDispositivo)
                    .map(MapeoDeIdentidad::empleadoId)
                    .orElse(null);
            return guardarYAuditar(identificadorDispositivo, nuevoEmpleadoId, empleado, anterior, actor);
        });
    }

    private Resumen empleadoValidoParaMapeo(EmpleadoId empleadoId) {
        Resumen empleado = empleados.consultar(empleadoId)
                .orElseThrow(() -> new ReglaDeNegocioViolada("EMPLEADO_INEXISTENTE",
                        "No existe el empleado " + empleadoId));
        if (empleado.retirado()) {
            // FE-02: no se admiten identificadores nuevos para un empleado retirado.
            throw new ReglaDeNegocioViolada("EMPLEADO_RETIRADO",
                    "No se puede asignar un identificador a un empleado retirado (CU-058 FE-02): " + empleadoId);
        }
        return empleado;
    }

    private ResultadoDeAsignacion guardarYAuditar(String identificadorDispositivo, EmpleadoId empleadoId,
                                                  Resumen empleado, EmpleadoId empleadoAnterior,
                                                  ActorDeLaOperacion actor) {
        MapeoDeIdentidad nuevo = mapeos.asignar(identificadorDispositivo, empleadoId, reloj.ahora());
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.MAPEO_IDENTIDAD_ASIGNADO,
                ResultadoDeLaAccion.EXITOSO,
                "mapeo_identidad",
                nuevo.id(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                empleadoId,
                empleadoAnterior != null ? Instantanea.de().con("empleadoId", empleadoAnterior.valor()).json() : null,
                Instantanea.de()
                        .con("identificadorDispositivo", identificadorDispositivo)
                        .con("empleadoId", empleadoId.valor())
                        .con("cedula", empleado.cedula())
                        .json(),
                "Correspondencia entre el identificador de dispositivo y el empleado (CU-058 paso 6, RF-ASI-03)",
                OrigenDelCambio.ADMINISTRADOR,
                null));

        int reprocesados = reprocesarNoResueltos(identificadorDispositivo, empleadoId);
        return new ResultadoDeAsignacion(nuevo, reprocesados);
    }

    /**
     * CU-058 paso 7 · «el sistema reprocesa los eventos no resueltos de ese
     * identificador, incorporándolos como marcaciones del empleado». Usa el
     * mismo colaborador que CU-057 para decidir tipo y fecha (DEC-174/177),
     * con su propio lote en memoria: reprocesar no comparte alternancia con
     * una sincronización que corra al mismo tiempo.
     */
    private int reprocesarNoResueltos(String identificadorDispositivo, EmpleadoId empleadoId) {
        List<EventoPendiente> pendientes = noResueltos.listarPorIdentificador(identificadorDispositivo);
        Map<String, String> loteEnMemoria = new HashMap<>();
        for (EventoPendiente evento : pendientes) {
            long marcacionId = incorporador.incorporar(empleadoId, evento.ocurridoEn(), evento.direccion(),
                    identificadorDispositivo, evento.idEventoExterno(), 0, loteEnMemoria);
            noResueltos.marcarIncorporado(evento.id(), marcacionId);
        }
        return pendientes.size();
    }

    /** CU-058 paso 2, una fila del panel de configuración del mapeo. */
    public record Configuracion(EmpleadoId empleadoId, String cedula, String nombreCompleto,
                                List<String> identificadoresDispositivo) {
        public boolean tieneIdentificador() {
            return !identificadoresDispositivo.isEmpty();
        }
    }

    /** {@code eventosReprocesados}: cuántos eventos no resueltos se incorporaron de una vez (paso 7). */
    public record ResultadoDeAsignacion(MapeoDeIdentidad mapeo, int eventosReprocesados) {}
}
