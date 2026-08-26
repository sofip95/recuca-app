package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.puerto.CamposDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.dominio.CampoDelEmpleado;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Las dos comprobaciones que CU-011 y CU-012 hacen igual antes de crear nada.
 *
 * <p>Están juntas porque separarlas sería duplicarlas: los dos casos de uso se
 * diferencian en quién pide y en el estado con el que nace la solicitud, no en
 * qué campos son legítimos ni en cuándo hay una solicitud repetida. Una copia en
 * cada uno divergiría en el primer campo que se declare habilitable, y la
 * divergencia sería silenciosa: la vía del administrador aceptaría lo que la del
 * empleado rechaza.</p>
 */
public class CamposHabilitables {

    private final CamposDelEmpleado catalogo;
    private final SolicitudRepositorio solicitudes;

    public CamposHabilitables(CamposDelEmpleado catalogo, SolicitudRepositorio solicitudes) {
        this.catalogo = catalogo;
        this.solicitudes = solicitudes;
    }

    /** Los campos que pueden habilitarse, para el paso 2 de los dos casos de uso. */
    public List<CampoDelEmpleado> disponibles() {
        return catalogo.habilitables();
    }

    /**
     * Exige que todos los códigos pedidos existan y sean habilitables.
     *
     * <p>Se comprueba <b>en el servidor</b> y no solo al pintar la pantalla: la
     * lista de campos llega en el cuerpo de la petición, de modo que quien la
     * construya a mano podría pedir el número de documento (RN-01) o el correo
     * (RF-USR-01). Que la interfaz no los ofrezca no impide que se pidan.</p>
     *
     * <p>El mensaje distingue el campo que no existe del que existe y no es
     * habilitable, porque son dos errores con arreglos distintos: uno es un
     * código mal escrito y el otro es una regla del sistema.</p>
     */
    public Set<String> exigirHabilitables(Collection<String> codigos) {
        Map<String, CampoDelEmpleado> porCodigo = catalogo.habilitables().stream()
                .collect(Collectors.toMap(CampoDelEmpleado::codigo,
                        Function.identity(), (a, b) -> a, LinkedHashMap::new));

        Set<String> pedidos = new LinkedHashSet<>();
        List<String> rechazados = new ArrayList<>();
        for (String codigo : codigos) {
            String limpio = codigo == null ? "" : codigo.strip();
            if (porCodigo.containsKey(limpio)) {
                pedidos.add(limpio);
            } else {
                rechazados.add(limpio.isEmpty() ? "(vacío)" : limpio);
            }
        }

        if (!rechazados.isEmpty()) {
            throw new ReglaDeNegocioViolada("CAMPO_NO_HABILITABLE",
                    "Estos campos no pueden habilitarse por solicitud: "
                    + String.join(", ", rechazados)
                    + ". El catálogo de campos declara cuáles admiten habilitación (RF-EMP-14); "
                    + "quedan excluidos por definición el número de documento (RN-01), el correo "
                    + "(RF-USR-01) y los cuatro datos derivados (RN-21).");
        }
        if (pedidos.isEmpty()) {
            throw new ReglaDeNegocioViolada("SOLICITUD_SIN_CAMPOS",
                    "Una solicitud de actualización debe habilitar al menos un campo (CU-011 paso 3).");
        }
        return pedidos;
    }

    /**
     * Exige que ninguna solicitud en curso del empleado comparta campo con la que
     * se va a crear (CU-011 FE-01, CU-012 FE-01).
     *
     * <p>Es una de las dos reglas de M02 que la base <b>no</b> hace cumplir. El
     * índice {@code ix_solicitud_en_curso} acelera esta consulta pero no es
     * único, y no podría serlo: los campos viven en otra tabla y una restricción
     * de unicidad no puede mirar allí. La regla es, por tanto, responsabilidad
     * entera de este código, y por eso está escrita una sola vez.</p>
     */
    public void exigirQueNoHayaOtraEnCurso(EmpleadoId empleadoId, Collection<String> campos) {
        for (SolicitudDeActualizacion enCurso : solicitudes.enCursoDe(empleadoId)) {
            if (enCurso.seSolapaCon(campos)) {
                List<String> conflicto = campos.stream()
                        .filter(enCurso.campos()::contains).sorted().toList();
                throw new SolicitudEnCurso(enCurso.id().orElseThrow(), enCurso.estado(), conflicto);
            }
        }
    }
}
