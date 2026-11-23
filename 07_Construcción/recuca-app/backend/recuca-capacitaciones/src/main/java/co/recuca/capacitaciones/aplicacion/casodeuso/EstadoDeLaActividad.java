package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.EstadoDeActividad;
import co.recuca.compartido.dominio.Reloj;

import java.time.YearMonth;

/**
 * Recalcula y guarda el estado resumen de una actividad tras cualquier cambio
 * en sus sesiones (CU-072 paso 2). Devuelve si cambió.
 */
final class EstadoDeLaActividad {

    private final ActividadRepositorio actividades;
    private final SesionRepositorio sesiones;
    private final Reloj reloj;

    EstadoDeLaActividad(ActividadRepositorio actividades, SesionRepositorio sesiones, Reloj reloj) {
        this.actividades = actividades;
        this.sesiones = sesiones;
        this.reloj = reloj;
    }

    boolean recalcular(Actividad actividad) {
        EstadoDeActividad nuevo = Actividad.derivarEstado(sesiones.deActividad(actividad.id()),
                YearMonth.from(reloj.hoy()));
        if (nuevo != actividad.estado()) {
            actividades.actualizarEstado(actividad.id(), nuevo);
            return true;
        }
        return false;
    }

    boolean recalcular(long actividadId) {
        return actividades.porId(actividadId).map(this::recalcular).orElse(false);
    }
}
