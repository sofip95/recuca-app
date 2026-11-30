package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.InduccionRepositorio;
import co.recuca.capacitaciones.dominio.Cuestionario;
import co.recuca.capacitaciones.dominio.Cuestionario.PreguntaNueva;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * CU-076 · Configurar el cuestionario de una capacitación (RF-CAP-06), y el
 * examen de una inducción (CU-082, DEC-205), que usa el mismo mecanismo.
 *
 * <p>Trazabilidad: RN-07, RN-19.</p>
 *
 * <h2>Cada guardado es una versión nueva</h2>
 *
 * <p>FA-02 exige que modificar un cuestionario ya respondido conserve la
 * versión con que se respondió. El rol de la aplicación no tiene DELETE sobre
 * preguntas ni opciones (RN-19), así que tampoco se editan en el sitio:
 * guardar siempre crea la versión siguiente y desmarca la anterior. Una
 * versión que nadie respondió queda sin uso, y no estorba.</p>
 */
public class ConfigurarCuestionario {

    private final CuestionarioRepositorio cuestionarios;
    private final ActividadRepositorio actividades;
    private final InduccionRepositorio inducciones;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;

    public ConfigurarCuestionario(CuestionarioRepositorio cuestionarios, ActividadRepositorio actividades,
                                  InduccionRepositorio inducciones, Auditor auditor,
                                  GestorDeTransacciones transacciones, Reloj reloj) {
        this.cuestionarios = cuestionarios;
        this.actividades = actividades;
        this.inducciones = inducciones;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
    }

    public Optional<Cuestionario> vigenteDeActividad(long actividadId) {
        exigirActividad(actividadId);
        return cuestionarios.vigenteDeActividad(actividadId);
    }

    public Optional<Cuestionario> vigenteDeInduccion(long induccionId) {
        exigirInduccion(induccionId);
        return cuestionarios.vigenteDeInduccion(induccionId);
    }

    /** Pasos 2 a 6 · guarda una versión nueva (FE-01, FE-02 y criterio 2 los valida el dominio). */
    public Cuestionario guardarDeActividad(long actividadId, BigDecimal puntajeMinimo, List<PreguntaNueva> preguntas,
                                           ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            exigirActividad(actividadId);
            Cuestionario nuevo = Cuestionario.nuevaVersion(actividadId, null,
                    cuestionarios.ultimaVersionDeActividad(actividadId) + 1, puntajeMinimo, preguntas, reloj.ahora());
            Cuestionario guardado = cuestionarios.guardarVersion(nuevo);
            auditar(guardado, "actividad", actividadId, actor, "Cuestionario de la capacitación (CU-076)");
            return guardado;
        });
    }

    public Cuestionario guardarDeInduccion(long induccionId, BigDecimal puntajeMinimo, List<PreguntaNueva> preguntas,
                                           ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            exigirInduccion(induccionId);
            Cuestionario nuevo = Cuestionario.nuevaVersion(null, induccionId,
                    cuestionarios.ultimaVersionDeInduccion(induccionId) + 1, puntajeMinimo, preguntas, reloj.ahora());
            Cuestionario guardado = cuestionarios.guardarVersion(nuevo);
            auditar(guardado, "induccion", induccionId, actor, "Examen de la inducción (CU-082, DEC-205)");
            return guardado;
        });
    }

    /** FA-01 · el quiz es opcional: la actividad puede quedarse sin él. Las respuestas ya dadas se conservan. */
    public void retirarDeActividad(long actividadId, ActorDeLaOperacion actor) {
        transacciones.enTransaccion(() -> {
            exigirActividad(actividadId);
            cuestionarios.retirarVigente(actividadId, null);
            bitacora.registrar(AccionAuditable.CUESTIONARIO_RETIRADO, "actividad", actividadId, actor, null, null,
                    null, "La capacitación queda sin cuestionario (CU-076 FA-01)");
        });
    }

    private void auditar(Cuestionario c, String entidad, long id, ActorDeLaOperacion actor, String motivo) {
        bitacora.registrar(AccionAuditable.CUESTIONARIO_CONFIGURADO, entidad, id, actor, null, null,
                Instantanea.de()
                        .con("cuestionarioId", c.id())
                        .con("version", c.numeroVersion())
                        .con("preguntas", c.preguntas().size())
                        .con("puntajeMinimo", c.puntajeMinimo())
                        .json(), motivo);
    }

    private void exigirActividad(long id) {
        actividades.porId(id).orElseThrow(() -> new RecursoNoEncontrado("La actividad no existe."));
    }

    private void exigirInduccion(long id) {
        inducciones.porId(id).orElseThrow(() -> new RecursoNoEncontrado("La inducción no existe."));
    }
}
