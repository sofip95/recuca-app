package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.casodeuso.ActualizarDatosPropios;
import co.recuca.empleados.aplicacion.casodeuso.GenerarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.IniciarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.ResolverSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.dominio.CampoDelEmpleado;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
import co.recuca.empleados.dominio.SolicitudId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * CU-011 a CU-013 · el ciclo de vida de las solicitudes de actualización de
 * datos. La actualización en sí es CU-014 y vive en {@link EmpleadoControlador},
 * junto a la consulta de la ficha propia.
 *
 * <h2>Dos rutas para crear, no una con un indicador</h2>
 *
 * <p>{@code POST /api/solicitudes} es la del administrador (CU-011) y
 * {@code POST /api/solicitudes/propias} la del empleado (CU-012). Son dos casos
 * de uso con dos actores, dos precondiciones y dos estados iniciales distintos;
 * una sola ruta que mirara el rol de quien llama tendría que decidir en tiempo de
 * ejecución cuál de los dos está ejecutando, y RN-02 pasaría a depender de esa
 * decisión. Separadas, el control de acceso lo hace la anotación.</p>
 *
 * <p><b>Ninguna lleva DELETE</b> (RN-19): una solicitud no se borra, se resuelve
 * o se cancela. El rol de la aplicación tampoco tiene privilegio para borrarla.</p>
 *
 * <h2>Aprobar y rechazar son POST sobre un subrecurso</h2>
 *
 * <p>{@code /aprobacion} y {@code /rechazo}, no un {@code PATCH} con el estado en
 * el cuerpo. Un {@code PATCH {"estado":"ATENDIDA"}} dejaría que el cliente
 * escogiera cualquier transición y el servidor tendría que validarlas todas; con
 * dos rutas, las únicas transiciones que existen son las dos que el caso de uso
 * describe. Es la misma razón por la que el retiro es {@code POST /retiro} y no
 * {@code DELETE}.</p>
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudControlador {

    private final GenerarSolicitudDeActualizacion generar;
    private final IniciarSolicitudDeActualizacion iniciar;
    private final ResolverSolicitudDeActualizacion resolver;
    private final ActualizarDatosPropios actualizar;

    public SolicitudControlador(GenerarSolicitudDeActualizacion generar,
                                IniciarSolicitudDeActualizacion iniciar,
                                ResolverSolicitudDeActualizacion resolver,
                                ActualizarDatosPropios actualizar) {
        this.generar = generar;
        this.iniciar = iniciar;
        this.resolver = resolver;
        this.actualizar = actualizar;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(),
                cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    private static EmpleadoId empleadoDeLaSesion(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return cuenta.empleadoId().orElseThrow(() -> new ReglaDeNegocioViolada(
                "CUENTA_SIN_EMPLEADO",
                "La cuenta administradora de respaldo no está asociada a ningún empleado y no "
                + "tiene ficha propia sobre la que solicitar cambios (RF-USR-16, DEC-025)."));
    }

    // ==================================================================
    // Contratos
    // ==================================================================

    /** Un campo habilitable, tal como lo presenta el paso 2 de CU-011 y de CU-012. */
    public record CampoDto(String codigo, String nombre, String grupo) {

        static CampoDto de(CampoDelEmpleado c) {
            return new CampoDto(c.codigo(), c.nombre(), c.grupoAnexoD());
        }
    }

    public record SolicitudDto(long id,
                               long empleadoId,
                               String origen,
                               String estado,
                               List<String> campos,
                               String observacion,
                               String motivoEmpleado,
                               String motivoResolucion,
                               Instant creadaEn,
                               Instant resueltaEn,
                               Instant atendidaEn,
                               boolean habilitaEdicion) {

        static SolicitudDto de(SolicitudDeActualizacion s) {
            return new SolicitudDto(
                    s.id().orElseThrow().valor(),
                    s.empleadoId().valor(),
                    s.origen().name(),
                    s.estado().name(),
                    List.copyOf(s.campos()),
                    s.observacion().orElse(null),
                    s.motivoEmpleado().orElse(null),
                    s.motivoResolucion().orElse(null),
                    s.creadaEn(),
                    s.resueltaEn().orElse(null),
                    s.atendidaEn().orElse(null),
                    // Derivado y explícito: la interfaz no tiene por qué saberse
                    // qué estados habilitan. Si mañana hubiera un cuarto estado,
                    // la pantalla seguiría acertando sin cambiar.
                    s.estaVigente());
        }
    }

    public record PeticionDelAdministrador(@NotNull Long empleadoId,
                                           @NotEmpty List<String> campos,
                                           String observacion) {}

    public record PeticionDelEmpleado(@NotEmpty List<String> campos,
                                      @NotBlank String motivo) {}

    public record PeticionDeRechazo(@NotBlank String motivo) {}

    // ==================================================================
    // Paso 2 de CU-011 y CU-012 · qué campos pueden habilitarse
    // ==================================================================

    /**
     * No lleva {@code @PreAuthorize}: la necesitan las dos vías, y el catálogo de
     * metadatos no revela ningún dato de ninguna persona —son los rótulos del
     * formulario, que quien tiene sesión ya ve—.
     */
    @GetMapping("/campos-habilitables")
    public List<CampoDto> camposHabilitables() {
        return generar.camposHabilitables().stream().map(CampoDto::de).toList();
    }

    // ==================================================================
    // CU-011 · el administrador habilita
    // ==================================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitudDto generarParaEmpleado(@Valid @RequestBody PeticionDelAdministrador cuerpo,
                                           HttpServletRequest http) {
        return SolicitudDto.de(generar.ejecutar(
                EmpleadoId.de(cuerpo.empleadoId()), cuerpo.campos(), cuerpo.observacion(),
                actor(http)));
    }

    // ==================================================================
    // CU-012 · el empleado pide
    // ==================================================================

    /**
     * El empleado sale de la sesión, no del cuerpo (DEC-089): no hay parámetro que
     * manipular para pedir una solicitud a nombre de otra persona.
     */
    @PostMapping("/propias")
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitudDto iniciarPropia(@Valid @RequestBody PeticionDelEmpleado cuerpo,
                                      HttpServletRequest http) {
        return SolicitudDto.de(iniciar.ejecutar(
                empleadoDeLaSesion(http), cuerpo.campos(), cuerpo.motivo(), actor(http)));
    }

    /** CU-014 paso 1 · lo que el empleado ve en su perfil. */
    @GetMapping("/propias")
    public List<SolicitudDto> propias(HttpServletRequest http) {
        return actualizar.misSolicitudes(empleadoDeLaSesion(http)).stream()
                .map(SolicitudDto::de).toList();
    }

    // ==================================================================
    // CU-013 · el administrador resuelve
    // ==================================================================

    @GetMapping("/pendientes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<SolicitudDto> pendientes() {
        return resolver.pendientes().stream().map(SolicitudDto::de).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitudDto consultar(@PathVariable long id) {
        return SolicitudDto.de(resolver.consultar(SolicitudId.de(id)));
    }

    @PostMapping("/{id}/aprobacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitudDto aprobar(@PathVariable long id, HttpServletRequest http) {
        return SolicitudDto.de(resolver.aprobar(SolicitudId.de(id), actor(http)));
    }

    @PostMapping("/{id}/rechazo")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitudDto rechazar(@PathVariable long id,
                                 @Valid @RequestBody PeticionDeRechazo cuerpo,
                                 HttpServletRequest http) {
        return SolicitudDto.de(resolver.rechazar(SolicitudId.de(id), cuerpo.motivo(), actor(http)));
    }
}
