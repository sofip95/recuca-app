package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.EvidenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.EstadoDeEvidencia;
import co.recuca.capacitaciones.dominio.EstadoDeSesion;
import co.recuca.capacitaciones.dominio.Evidencia;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.util.List;
import java.util.Set;

/**
 * CU-080 · Cargar evidencias fotográficas y observaciones (RF-CAP-07).
 *
 * <p>Trazabilidad: RN-07, RN-19.</p>
 *
 * <p>Formatos: PDF, JPG y PNG ({@code ck_evidencia_sesion_formato}),
 * reconocidos por el contenido y no por el nombre (Arquitectura.md §6). Cargar
 * una evidencia marca la sesión como ejecutada (paso 5, criterio 2). Se pueden
 * agregar en varios momentos sin reemplazar las anteriores (FA-01), y retirar
 * una de la vista la conserva (FA-02). Las observaciones van aparte
 * ({@link GestionarSesiones#registrarObservaciones}): si falla el archivo, las
 * observaciones no se pierden (FE-02).</p>
 */
public class GestionarEvidencias {

    private static final Set<FormatoDeArchivo> ADMITIDOS = Set.of(FormatoDeArchivo.PDF, FormatoDeArchivo.JPG,
            FormatoDeArchivo.PNG);

    private final EvidenciaRepositorio evidencias;
    private final SesionRepositorio sesiones;
    private final AlmacenDeArchivos almacen;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;
    private final EstadoDeLaActividad estado;

    public GestionarEvidencias(EvidenciaRepositorio evidencias, SesionRepositorio sesiones,
                               ActividadRepositorio actividades, AlmacenDeArchivos almacen, Auditor auditor,
                               GestorDeTransacciones transacciones, Reloj reloj) {
        this.evidencias = evidencias;
        this.sesiones = sesiones;
        this.almacen = almacen;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
        this.estado = new EstadoDeLaActividad(actividades, sesiones, reloj);
    }

    public record Descarga(Evidencia evidencia, byte[] contenido) {}

    public List<Evidencia> deSesion(long sesionId, boolean incluirRetiradas) {
        return evidencias.deSesion(sesionId, incluirRetiradas);
    }

    /** Pasos 2 a 6. */
    public Evidencia cargar(long sesionId, String nombreOriginal, byte[] contenido, String descripcion,
                            ActorDeLaOperacion actor) {
        FormatoDeArchivo formato = FormatoDeArchivo.detectar(contenido).filter(ADMITIDOS::contains)
                .orElseThrow(() -> new ReglaDeNegocioViolada("FORMATO_NO_ADMITIDO",
                        "Formato no admitido. Las evidencias se aceptan en JPG, PNG o PDF (CU-080 FE-01)."));
        String desc = descripcion == null || descripcion.isBlank() ? null : descripcion.strip();
        if (desc != null && desc.length() > 500) {
            throw new ReglaDeNegocioViolada("DESCRIPCION_DEMASIADO_LARGA",
                    "La descripción no puede pasar de 500 caracteres.");
        }
        return transacciones.enTransaccion(() -> {
            SesionDeActividad sesion = sesiones.porId(sesionId)
                    .orElseThrow(() -> new RecursoNoEncontrado("La sesión no existe."));
            if (sesion.estado() == EstadoDeSesion.CANCELADA) {
                throw new ReglaDeNegocioViolada("SESION_CANCELADA", "Esta sesión se quitó del plan.");
            }
            ArchivoAlmacenado guardado = almacen.guardar("capacitaciones", nombreOriginal, formato.name(), contenido);
            Evidencia nueva = evidencias.agregar(new Evidencia(null, sesionId, guardado, desc,
                    EstadoDeEvidencia.VISIBLE, reloj.ahora()));
            if (sesion.estado() == EstadoDeSesion.PROGRAMADA) {
                sesiones.actualizar(sesion.ejecutada());
                estado.recalcular(sesion.actividadId());
            }
            bitacora.registrar(AccionAuditable.EVIDENCIA_CARGADA, "evidencia_sesion", nueva.id(), actor, null, null,
                    Instantanea.de().con("sesionId", sesionId).con("nombre", guardado.nombreOriginal())
                            .con("formato", guardado.formato()).con("tamanoBytes", guardado.tamanoBytes()).json(),
                    "Evidencia de la ejecución (CU-080)");
            return nueva;
        });
    }

    /** FA-02 · sale de la vista y se conserva con su auditoría. */
    public void retirar(long evidenciaId, ActorDeLaOperacion actor) {
        transacciones.enTransaccion(() -> {
            Evidencia e = evidencias.porId(evidenciaId)
                    .orElseThrow(() -> new RecursoNoEncontrado("La evidencia no existe."));
            if (e.estado() == EstadoDeEvidencia.RETIRADO_DE_VISTA) return;
            evidencias.retirarDeLaVista(evidenciaId);
            bitacora.registrar(AccionAuditable.EVIDENCIA_RETIRADA_DE_VISTA, "evidencia_sesion", evidenciaId, actor,
                    null, null, null, "Evidencia retirada de la vista; se conserva (CU-080 FA-02, RN-19)");
        });
    }

    public Descarga descargar(long evidenciaId, ActorDeLaOperacion actor) {
        Evidencia e = evidencias.porId(evidenciaId)
                .orElseThrow(() -> new RecursoNoEncontrado("La evidencia no existe."));
        byte[] contenido = almacen.leer(e.archivo().ruta());
        bitacora.registrar(AccionAuditable.EVIDENCIA_DESCARGADA, "evidencia_sesion", evidenciaId, actor, null, null,
                null, "Descarga de una evidencia de capacitación");
        return new Descarga(e, contenido);
    }
}
