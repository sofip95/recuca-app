package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.contratos.aplicacion.casodeuso.ConsultarHistorialDeContratos;
import co.recuca.contratos.aplicacion.casodeuso.RegistrarContrato;
import co.recuca.contratos.aplicacion.casodeuso.RegistrarTerminacionDeContrato;
import co.recuca.contratos.aplicacion.casodeuso.RenovarContrato;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.dominio.CargoId;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.EstadoDelContrato;
import co.recuca.contratos.dominio.MotivoTerminacion;
import co.recuca.contratos.dominio.TipoContrato;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * CU-031, CU-032, CU-033, CU-038 · gestión de contratos (M04 simplificado,
 * DEC-097). Todas las rutas son de administrador: a diferencia de M03, este
 * ciclo de M04 no tiene ningún actor EMP (RF-CON no le da al empleado
 * ninguna acción propia sobre sus contratos).
 *
 * <p>Dos prefijos, igual que {@code DocumentoEmpleadoControlador}/{@code
 * DocumentoControlador} en M03: lo que cuelga de un empleado
 * (crear, historial) vive bajo {@code /empleados/{id}/contratos}; lo que le
 * pasa a un contrato ya identificado (renovar, terminar) vive bajo
 * {@code /contratos/{id}}. Una sola clase y no dos, porque M04 no tiene la
 * complejidad de M03 (sin multipart, sin actor EMP) que justificó separarlas
 * allí.</p>
 */
@RestController
public class ContratoControlador {

    private final RegistrarContrato casoRegistrar;
    private final RenovarContrato casoRenovar;
    private final ConsultarHistorialDeContratos casoHistorial;
    private final RegistrarTerminacionDeContrato casoTerminar;

    public ContratoControlador(RegistrarContrato casoRegistrar, RenovarContrato casoRenovar,
                               ConsultarHistorialDeContratos casoHistorial, RegistrarTerminacionDeContrato casoTerminar) {
        this.casoRegistrar = casoRegistrar;
        this.casoRenovar = casoRenovar;
        this.casoHistorial = casoHistorial;
        this.casoTerminar = casoTerminar;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    public record RespuestaContrato(long id, long empleadoId, TipoContrato tipo, long cargoId,
                                    String areaDependencia, LocalDate fechaInicio, boolean tieneVencimiento,
                                    LocalDate fechaTerminacion, EstadoDelContrato estado,
                                    MotivoTerminacion motivoTerminacion, LocalDate fechaTerminacionEfectiva,
                                    Long contratoAnteriorId) {
        static RespuestaContrato de(Contrato c) {
            return new RespuestaContrato(
                    c.id().orElseThrow().valor(), c.empleadoId().valor(), c.tipo(), c.cargoId().valor(),
                    c.areaDependencia(), c.fechaInicio(), c.tieneVencimiento(), c.fechaTerminacion().orElse(null),
                    c.estado(), c.motivoTerminacion().orElse(null), c.fechaTerminacionEfectiva().orElse(null),
                    c.contratoAnteriorId().map(ContratoId::valor).orElse(null));
        }
    }

    /**
     * {@code motivoTerminacion}/{@code fechaTerminacionEfectiva} son solo de
     * {@code registrar} (CU-031 FA-02, contrato histórico ya terminado); en
     * {@code renovar} llegan siempre nulos y el caso de uso no los toca —
     * mismo registro para las dos peticiones que ya compartían el resto de
     * los campos.
     */
    public record PeticionDeContrato(@NotNull TipoContrato tipo, @NotNull Long cargoId,
                                     @NotNull LocalDate fechaInicio, LocalDate fechaTerminacion,
                                     MotivoTerminacion motivoTerminacion, LocalDate fechaTerminacionEfectiva) {}

    public record PeticionDeTerminacion(@NotNull LocalDate fechaEfectiva, @NotNull MotivoTerminacion motivo) {}

    // ==================================================================
    // CU-031 · registrar
    // ==================================================================

    /**
     * Sin campo «tieneVencimiento»: lo determina el servidor a partir de si
     * llegó {@code fechaTerminacion} (FA-01: nula en los indefinidos), igual
     * que CU-021 no acepta un campo «formato» que el servidor ya puede
     * derivar por su cuenta.
     */
    @PostMapping("/api/empleados/{empleadoId}/contratos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaContrato registrar(@PathVariable long empleadoId, @Valid @RequestBody PeticionDeContrato cuerpo,
                                       HttpServletRequest http) {
        Contrato contrato = casoRegistrar.ejecutar(EmpleadoId.de(empleadoId), cuerpo.tipo(),
                CargoId.de(cuerpo.cargoId()), cuerpo.fechaInicio(), cuerpo.fechaTerminacion(),
                cuerpo.motivoTerminacion(), cuerpo.fechaTerminacionEfectiva(), actor(http));
        return RespuestaContrato.de(contrato);
    }

    // ==================================================================
    // CU-033 · historial
    // ==================================================================

    @GetMapping("/api/empleados/{empleadoId}/contratos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaContrato> historial(@PathVariable long empleadoId) {
        return casoHistorial.historialDe(EmpleadoId.de(empleadoId)).stream().map(RespuestaContrato::de).toList();
    }

    // ==================================================================
    // CU-032 · renovar
    // ==================================================================

    @PostMapping("/api/contratos/{id}/renovacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaContrato renovar(@PathVariable long id, @Valid @RequestBody PeticionDeContrato cuerpo,
                                     HttpServletRequest http) {
        Contrato nuevo = casoRenovar.ejecutar(ContratoId.de(id), cuerpo.tipo(), CargoId.de(cuerpo.cargoId()),
                cuerpo.fechaInicio(), cuerpo.fechaTerminacion(), actor(http));
        return RespuestaContrato.de(nuevo);
    }

    // ==================================================================
    // CU-038 · terminar
    // ==================================================================

    @PostMapping("/api/contratos/{id}/terminacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaContrato terminar(@PathVariable long id, @Valid @RequestBody PeticionDeTerminacion cuerpo,
                                      HttpServletRequest http) {
        Contrato contrato = casoTerminar.ejecutar(ContratoId.de(id), cuerpo.fechaEfectiva(), cuerpo.motivo(), actor(http));
        return RespuestaContrato.de(contrato);
    }
}
