package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.dominio.ErrorDeDominio;
import co.recuca.empleados.dominio.EstadoDeSolicitud;
import co.recuca.empleados.dominio.SolicitudId;

import java.util.List;

/**
 * CU-011 FE-01 y CU-012 FE-01 · ya hay una solicitud en curso sobre esos campos.
 *
 * <p><b>No es un rechazo sino un desvío</b>, igual que {@link
 * EmpleadoEnElHistorico}: los dos flujos de excepción dicen lo mismo —«el sistema
 * informa y ofrece consultarla en lugar de duplicarla»— y para poder ofrecerla
 * hay que decir cuál es. Sin el identificador, la interfaz sabría que existe una
 * solicitud y no tendría a dónde llevar a quien la busca.</p>
 *
 * <p>Lleva además los campos que se solapan. La lista importa cuando la petición
 * pedía varios: si de cinco campos solo uno choca, el usuario necesita saber cuál
 * para volver a intentarlo con los otros cuatro, y un mensaje que dijera
 * únicamente «ya existe una solicitud» lo dejaría adivinando.</p>
 *
 * <h2>Por qué el solapamiento y no la igualdad exacta</h2>
 *
 * <p>La especificación dice «sobre los mismos campos». Se interpreta como
 * solapamiento —comparten al menos uno— y no como conjuntos idénticos, porque dos
 * solicitudes vigentes que compartan un campo dejan sin respuesta la pregunta que
 * CU-014 tiene que contestar al guardar: <b>cuál de las dos se consume</b>.
 * Atender una dejaría la otra habilitando un campo que ya se editó, que es
 * exactamente el permiso abierto que el criterio de aceptación 4 de CU-014
 * prohíbe.</p>
 */
public class SolicitudEnCurso extends ErrorDeDominio {

    private final transient SolicitudId solicitudId;
    private final transient EstadoDeSolicitud estado;
    private final transient List<String> camposEnConflicto;

    public SolicitudEnCurso(SolicitudId solicitudId,
                            EstadoDeSolicitud estado,
                            List<String> camposEnConflicto) {
        super("SOLICITUD_EN_CURSO",
                "Ya existe una solicitud " + textoDe(estado) + " sobre "
                + (camposEnConflicto.size() == 1 ? "el campo " : "los campos ")
                + String.join(", ", camposEnConflicto)
                + ". Corresponde consultarla, no duplicarla (CU-011 FE-01, CU-012 FE-01).");
        this.solicitudId = solicitudId;
        this.estado = estado;
        this.camposEnConflicto = List.copyOf(camposEnConflicto);
    }

    private static String textoDe(EstadoDeSolicitud estado) {
        return estado == EstadoDeSolicitud.VIGENTE ? "vigente" : "pendiente de aprobación";
    }

    /** A cuál lleva la interfaz para consultarla. */
    public SolicitudId solicitudId() {
        return solicitudId;
    }

    public EstadoDeSolicitud estado() {
        return estado;
    }

    /** Los campos que impiden crear la nueva, para que el usuario pueda reintentar sin ellos. */
    public List<String> camposEnConflicto() {
        return camposEnConflicto;
    }
}
