package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.compartido.dominio.CuentaAccesoId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Sesiones mensuales de las actividades, con su QR (CU-071 FA-01, CU-073). */
public interface SesionRepositorio {

    SesionDeActividad crear(SesionDeActividad nueva);

    /** Fecha, ventana, código, vigencia del código, estado y observaciones. */
    void actualizar(SesionDeActividad sesion);

    Optional<SesionDeActividad> porId(long id);

    List<SesionDeActividad> deActividad(long actividadId);

    /** CU-072, CU-083 · todas las sesiones de un plan en un año. */
    List<SesionDeActividad> delPlan(TipoDePlan plan, int anio);

    /** CU-075 · la sesión cuyo código VIGENTE es este. */
    Optional<SesionDeActividad> porCodigoVigente(String codigo);

    /** CU-075 FE-02 · si el código fue de una sesión y se invalidó al regenerar. */
    boolean esCodigoInvalidado(String codigo);

    /** CU-073 FA-01 · conserva el código que se reemplaza. */
    void registrarCodigoInvalidado(String codigo, long sesionId, Instant cuando, CuentaAccesoId quien);

    /** Tarea diaria · sesiones con fecha en el rango, para convocar o recordar (DEC-205). */
    List<SesionDeActividad> conFechaEntre(LocalDate desde, LocalDate hasta);
}
