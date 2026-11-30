package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.AvisosDeCapacitacion;
import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.EmpleadoActivoConPeriodo;
import co.recuca.capacitaciones.aplicacion.puerto.InduccionRepositorio;
import co.recuca.capacitaciones.dominio.Cuestionario;
import co.recuca.capacitaciones.dominio.Cuestionario.Calificacion;
import co.recuca.capacitaciones.dominio.EstadoDeInduccion;
import co.recuca.capacitaciones.dominio.Induccion;
import co.recuca.capacitaciones.dominio.OrigenDeResultadoDeInduccion;
import co.recuca.capacitaciones.dominio.ResultadoDeInduccion;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CU-082 · Realizar inducción y registrar resultado (RF-CAP-09, RF-SST-21).
 *
 * <p>Trazabilidad: RN-07, RN-11, RN-13, RN-19.</p>
 *
 * <h2>Alcance de la vinculación (DEC-205)</h2>
 *
 * <p>El video se elabora fuera y aquí solo se enlaza. El examen es nativo:
 * reutiliza el cuestionario versionado de CU-076, de modo que el resultado
 * queda asociado al empleado sin transcribir nada (criterio 1).</p>
 *
 * <h2>A quién aplica</h2>
 *
 * <p>Toda inducción activa aplica a todo empleado activo que no la tenga
 * presentada en su periodo laboral vigente. El resultado es único por
 * periodo, no por empleado: quien reingresa la presenta de nuevo (FA-01,
 * criterio 3). La tarea diaria avisa a quien la tiene pendiente, una vez por
 * periodo.</p>
 */
public class GestionarInducciones {

    private final InduccionRepositorio inducciones;
    private final CuestionarioRepositorio cuestionarios;
    private final EmpleadosParaCapacitaciones empleados;
    private final AvisosDeCapacitacion avisos;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;

    public GestionarInducciones(InduccionRepositorio inducciones, CuestionarioRepositorio cuestionarios,
                                EmpleadosParaCapacitaciones empleados, AvisosDeCapacitacion avisos, Auditor auditor,
                                GestorDeTransacciones transacciones, Reloj reloj) {
        this.inducciones = inducciones;
        this.cuestionarios = cuestionarios;
        this.empleados = empleados;
        this.avisos = avisos;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
    }

    public record ResultadoConEmpleado(ResultadoDeInduccion resultado, Empleado empleado) {}

    public record DetalleDeInduccion(Induccion induccion, Optional<Cuestionario> examen,
                                     List<ResultadoConEmpleado> resultados, List<Empleado> pendientes) {}

    public record ResumenDeInduccion(Induccion induccion, boolean tieneExamen, int presentadas, int pendientes) {}

    /** Lo que ve el empleado de una inducción, en su periodo vigente. */
    public record MiInduccion(Induccion induccion, Optional<Cuestionario> examen,
                              Optional<ResultadoDeInduccion> resultado, Map<Long, Long> respuestas) {}

    // ------------------------------------------------------------------
    // Administrador
    // ------------------------------------------------------------------

    public List<ResumenDeInduccion> listar() {
        List<EmpleadoActivoConPeriodo> activos = empleados.activosConPeriodo();
        List<ResumenDeInduccion> r = new ArrayList<>();
        for (Induccion i : inducciones.listar()) {
            Set<PeriodoLaboralId> presentadas = inducciones.resultados(i.id()).stream()
                    .map(ResultadoDeInduccion::periodoLaboralId).collect(Collectors.toSet());
            int pendientes = (int) activos.stream().filter(a -> !presentadas.contains(a.periodo())).count();
            r.add(new ResumenDeInduccion(i, cuestionarios.vigenteDeInduccion(i.id()).isPresent(),
                    presentadas.size(), i.estado() == EstadoDeInduccion.ACTIVO ? pendientes : 0));
        }
        return r;
    }

    public DetalleDeInduccion detalle(long induccionId) {
        Induccion i = induccion(induccionId);
        List<ResultadoDeInduccion> resultados = inducciones.resultados(induccionId);
        Map<EmpleadoId, Empleado> nombres = empleados.porIds(
                resultados.stream().map(ResultadoDeInduccion::empleadoId).toList());
        Set<PeriodoLaboralId> presentadas = resultados.stream().map(ResultadoDeInduccion::periodoLaboralId)
                .collect(Collectors.toSet());
        List<Empleado> pendientes = i.estado() != EstadoDeInduccion.ACTIVO ? List.of()
                : empleados.activosConPeriodo().stream().filter(a -> !presentadas.contains(a.periodo()))
                .map(EmpleadoActivoConPeriodo::empleado)
                .sorted(Comparator.comparing(Empleado::nombreCompleto, String.CASE_INSENSITIVE_ORDER)).toList();
        return new DetalleDeInduccion(i, cuestionarios.vigenteDeInduccion(induccionId),
                resultados.stream().map(r -> new ResultadoConEmpleado(r, nombres.get(r.empleadoId()))).toList(),
                pendientes);
    }

    public Induccion crear(String nombre, String urlContenido, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Induccion nueva = inducciones.crear(new Induccion(null, nombre, urlContenido, EstadoDeInduccion.ACTIVO,
                    reloj.ahora()));
            bitacora.registrar(AccionAuditable.INDUCCION_CREADA, "induccion", nueva.id(), actor, null, null,
                    Instantanea.de().con("nombre", nueva.nombre()).con("urlContenido", nueva.urlContenido()).json(),
                    "Inducción creada (CU-082)");
            return nueva;
        });
    }

    /** Cambiar el nombre, el enlace o el estado. Desactivar no borra resultados. */
    public Induccion modificar(long induccionId, String nombre, String urlContenido, EstadoDeInduccion estado,
                               ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Induccion actual = induccion(induccionId);
            Induccion nueva = new Induccion(induccionId, nombre, urlContenido,
                    estado == null ? actual.estado() : estado, actual.creadaEn());
            inducciones.actualizar(nueva);
            bitacora.registrar(AccionAuditable.INDUCCION_MODIFICADA, "induccion", induccionId, actor, null, null,
                    Instantanea.de().con("nombre", nueva.nombre()).con("urlContenido", nueva.urlContenido())
                            .con("estado", nueva.estado().name()).json(),
                    "Inducción modificada (CU-082)");
            return nueva;
        });
    }

    /** FA-02 · resultado de una inducción presencial, identificado como manual. */
    public ResultadoDeInduccion registrarManual(long induccionId, EmpleadoId empleadoId, BigDecimal puntaje,
                                                String motivo, ActorDeLaOperacion actor) {
        if (puntaje != null && (puntaje.signum() < 0 || puntaje.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw new ReglaDeNegocioViolada("PUNTAJE_INVALIDO", "El puntaje va de 0 a 100.");
        }
        String m = motivo == null || motivo.isBlank() ? null : motivo.strip();
        if (m != null && m.length() > 500) {
            throw new ReglaDeNegocioViolada("MOTIVO_DEMASIADO_LARGO", "El motivo no puede pasar de 500 caracteres.");
        }
        return transacciones.enTransaccion(() -> {
            Induccion i = induccion(induccionId);
            PeriodoLaboralId periodo = periodoVigente(empleadoId);
            exigirNoPresentada(i, periodo);
            Boolean aprueba = cuestionarios.vigenteDeInduccion(induccionId)
                    .map(Cuestionario::puntajeMinimo)
                    .filter(min -> puntaje != null)
                    .map(min -> puntaje.compareTo(min) >= 0).orElse(null);
            ResultadoDeInduccion r = inducciones.registrarResultado(new ResultadoDeInduccion(null, induccionId,
                    empleadoId, periodo, reloj.ahora(), puntaje, aprueba, OrigenDeResultadoDeInduccion.REGISTRO_MANUAL,
                    actor.cuentaId(), null, m), Map.of());
            bitacora.registrar(AccionAuditable.INDUCCION_REGISTRADA_MANUALMENTE, "resultado_induccion", r.id(), actor,
                    empleadoId, periodo, Instantanea.de().con("induccionId", induccionId).con("puntaje", puntaje)
                            .json(),
                    "Resultado de inducción presencial registrado por el administrador (CU-082 FA-02)");
            return r;
        });
    }

    // ------------------------------------------------------------------
    // Empleado
    // ------------------------------------------------------------------

    /** Las inducciones activas y las que ya presentó, en su periodo vigente. */
    public List<MiInduccion> misInducciones(EmpleadoId empleadoId) {
        Optional<PeriodoLaboralId> periodo = empleados.periodoVigente(empleadoId);
        if (periodo.isEmpty()) return List.of();
        List<MiInduccion> r = new ArrayList<>();
        for (Induccion i : inducciones.listar()) {
            Optional<ResultadoDeInduccion> resultado = inducciones.resultadoEnPeriodo(i.id(), periodo.get());
            if (i.estado() != EstadoDeInduccion.ACTIVO && resultado.isEmpty()) continue;
            r.add(new MiInduccion(i, Optional.empty(), resultado, Map.of()));
        }
        return r;
    }

    /**
     * Pasos 1 a 3 · la inducción con su contenido y su examen. Si ya la
     * presentó, su resultado (FE-02) contra la versión que respondió.
     */
    public MiInduccion paraPresentar(long induccionId, EmpleadoId empleadoId) {
        Induccion i = induccion(induccionId);
        PeriodoLaboralId periodo = periodoVigente(empleadoId);
        Optional<ResultadoDeInduccion> previo = inducciones.resultadoEnPeriodo(induccionId, periodo);
        if (previo.isPresent()) {
            Optional<Cuestionario> respondido = Optional.ofNullable(previo.get().cuestionarioId())
                    .flatMap(cuestionarios::porId);
            return new MiInduccion(i, respondido, previo, inducciones.respuestasDe(previo.get().id()));
        }
        if (i.estado() != EstadoDeInduccion.ACTIVO) throw new RecursoNoEncontrado("La inducción no existe.");
        // FE-01 · sin contenido no se ofrece el examen (criterio 2).
        Optional<Cuestionario> examen = i.contenidoDisponible() ? cuestionarios.vigenteDeInduccion(induccionId)
                : Optional.empty();
        return new MiInduccion(i, examen, Optional.empty(), Map.of());
    }

    /** Pasos 4 a 7. */
    public ResultadoDeInduccion presentar(long induccionId, EmpleadoId empleadoId, Map<Long, Long> respuestas,
                                          ActorDeLaOperacion actor) {
        ResultadoDeInduccion r = transacciones.enTransaccion(() -> {
            Induccion i = induccion(induccionId);
            if (i.estado() != EstadoDeInduccion.ACTIVO) throw new RecursoNoEncontrado("La inducción no existe.");
            if (!i.contenidoDisponible()) {
                throw new ReglaDeNegocioViolada("CONTENIDO_NO_DISPONIBLE",
                        "El contenido de la inducción no está disponible: no se puede presentar el examen sin haberlo "
                        + "consultado (CU-082 FE-01).");
            }
            PeriodoLaboralId periodo = periodoVigente(empleadoId);
            exigirNoPresentada(i, periodo);
            Cuestionario examen = cuestionarios.vigenteDeInduccion(induccionId).orElseThrow(() ->
                    new ReglaDeNegocioViolada("SIN_EXAMEN", "La inducción todavía no tiene examen configurado."));
            Map<Long, Long> elegidas = respuestas == null ? Map.of() : respuestas;
            Calificacion c = examen.calificar(elegidas);
            ResultadoDeInduccion guardado = inducciones.registrarResultado(new ResultadoDeInduccion(null, induccionId,
                    empleadoId, periodo, reloj.ahora(), c.puntaje(), c.apruebaMinimo(),
                    OrigenDeResultadoDeInduccion.EMPLEADO, null, examen.id(), null), elegidas);
            bitacora.registrar(AccionAuditable.INDUCCION_PRESENTADA, "resultado_induccion", guardado.id(), actor,
                    empleadoId, periodo,
                    Instantanea.de().con("induccionId", induccionId).con("version", examen.numeroVersion())
                            .con("puntaje", c.puntaje()).con("apruebaMinimo", c.apruebaMinimo()).json(),
                    "Examen de inducción presentado (CU-082)");
            return guardado;
        });
        // Paso 6 · fuera de la transacción: el aviso no deshace el resultado.
        String nombre = empleados.porId(empleadoId).map(Empleado::nombreCompleto).orElse("Un empleado");
        avisos.resultadoDeInduccion(r.id(), nombre, induccion(induccionId).nombre(), r.puntaje(), r.apruebaMinimo(),
                actor);
        return r;
    }

    // ------------------------------------------------------------------
    // Tarea diaria
    // ------------------------------------------------------------------

    /** Avisa a cada empleado activo que tenga pendiente una inducción activa, una vez por periodo. Devuelve cuántos. */
    public int avisarPendientes() {
        int avisados = 0;
        List<EmpleadoActivoConPeriodo> activos = empleados.activosConPeriodo();
        for (Induccion i : inducciones.listar()) {
            if (i.estado() != EstadoDeInduccion.ACTIVO) continue;
            for (EmpleadoActivoConPeriodo a : activos) {
                if (inducciones.fueAvisado(i.id(), a.periodo())
                        || inducciones.resultadoEnPeriodo(i.id(), a.periodo()).isPresent()) continue;
                avisos.induccionPendiente(a.empleado().id(), i.id(), i.nombre(), ActorDeLaOperacion.SISTEMA);
                inducciones.registrarAviso(i.id(), a.periodo(), reloj.ahora());
                avisados++;
            }
        }
        return avisados;
    }

    private Induccion induccion(long id) {
        return inducciones.porId(id).orElseThrow(() -> new RecursoNoEncontrado("La inducción no existe."));
    }

    private PeriodoLaboralId periodoVigente(EmpleadoId empleado) {
        return empleados.periodoVigente(empleado).orElseThrow(() ->
                new ReglaDeNegocioViolada("EMPLEADO_RETIRADO", "La inducción se registra solo a empleados activos (RN-11)."));
    }

    /** FE-02 · ya presentada en este periodo. */
    private void exigirNoPresentada(Induccion i, PeriodoLaboralId periodo) {
        inducciones.resultadoEnPeriodo(i.id(), periodo).ifPresent(r -> {
            throw new ReglaDeNegocioViolada("INDUCCION_YA_PRESENTADA",
                    "La inducción «" + i.nombre() + "» ya está presentada en el periodo laboral vigente"
                    + (r.puntaje() == null ? "." : ", con " + r.puntaje() + " puntos."));
        });
    }
}
