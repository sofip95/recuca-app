package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.Convocatoria;
import co.recuca.capacitaciones.dominio.TipoDeConvocatoria;
import co.recuca.compartido.dominio.EmpleadoId;

import java.util.List;
import java.util.Set;

/** CU-074 · registro de cada envío por destinatario. */
public interface ConvocatoriaRepositorio {

    Convocatoria registrar(Convocatoria nueva);

    /** Todos los envíos de la sesión, del más reciente al más antiguo. */
    List<Convocatoria> deSesion(long sesionId);

    /** Envíos recibidos por un empleado («Mis capacitaciones»). */
    List<Convocatoria> deEmpleado(EmpleadoId empleado);

    /** Los convocados de la sesión: quienes tienen una fila CONVOCATORIA (CU-071 FA-03). */
    Set<EmpleadoId> convocados(long sesionId);

    boolean hayDeTipo(long sesionId, TipoDeConvocatoria tipo);
}
