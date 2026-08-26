package co.recuca.arranque.web;

import co.recuca.empleados.aplicacion.casodeuso.AdministrarCargos;
import co.recuca.empleados.dominio.Cargo;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CU-131 · catálogo de cargos.
 *
 * <p>Administrar exige rol administrador. <b>Consultar los seleccionables, no</b>:
 * el formulario de registro de empleado necesita la lista para poblar su
 * desplegable, y quien llega ahí ya tiene sesión válida. Por eso la anotación de
 * rol está en los métodos que escriben y no en la clase.</p>
 *
 * <p><b>No hay DELETE, y no es un olvido.</b> RN-19: los cargos se desactivan.
 * El rol de la aplicación ni siquiera tiene privilegio de {@code DELETE} sobre
 * {@code empleados.cargo}.</p>
 */
@RestController
@RequestMapping("/api/empleados/cargos")
public class CargoControlador {

    private final AdministrarCargos cargos;

    public CargoControlador(AdministrarCargos cargos) {
        this.cargos = cargos;
    }

    /**
     * Quién ejecuta, con los tres datos que el Anexo H pide del actor: cuenta, rol
     * e indicador de cuenta de respaldo. Los tres, no solo el primero: si el
     * administrador opera con la cuenta de respaldo (RF-USR-14), un {@code false}
     * codificado haría que la bitácora afirmara que no lo hizo.
     */
    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(),
                cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    public record PeticionCargo(@NotBlank String nombre, @NotBlank String areaDependencia) {}

    public record RespuestaCargo(long id, String nombre, String areaDependencia, String estado) {
        static RespuestaCargo de(Cargo c) {
            return new RespuestaCargo(c.id().orElseThrow().valor(), c.nombre(),
                    c.areaDependencia(), c.estado().name());
        }
    }

    public record FilaDeCargo(long id, String nombre, String areaDependencia,
                              String estado, long empleadosAsignados) {}

    /** CU-131 paso 2 · el catálogo con el uso de cada cargo. */
    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<FilaDeCargo> listar() {
        return cargos.listar().stream()
                .map(r -> new FilaDeCargo(r.id().valor(), r.nombre(), r.areaDependencia(),
                        r.estado(), r.empleadosAsignados()))
                .toList();
    }

    /** Los seleccionables, para el formulario de CU-007. Sin restricción de rol. */
    @GetMapping("/seleccionables")
    public List<RespuestaCargo> seleccionables() {
        return cargos.seleccionables().stream().map(RespuestaCargo::de).toList();
    }

    /** CU-131 pasos 4 a 8 · crear. Un nombre duplicado lo rechaza la base (FE-01). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaCargo crear(@Valid @RequestBody PeticionCargo cuerpo, HttpServletRequest http) {
        return RespuestaCargo.de(
                cargos.crear(cuerpo.nombre(), cuerpo.areaDependencia(), actor(http)));
    }

    /** CU-131 FA-02 · renombrar o reubicar. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaCargo modificar(@PathVariable long id, @Valid @RequestBody PeticionCargo cuerpo,
                                    HttpServletRequest http) {
        return RespuestaCargo.de(
                cargos.modificar(CargoId.de(id), cuerpo.nombre(), cuerpo.areaDependencia(), actor(http)));
    }

    /**
     * CU-131 FA-01 · desactivar.
     *
     * <p>Es {@code POST /{id}/desactivacion} y no {@code DELETE /{id}} a
     * propósito: el verbo debe decir lo que ocurre. Un {@code DELETE} que en
     * realidad desactiva invita a creer que existe un borrado, que es justo lo
     * que RN-19 prohíbe.</p>
     */
    @PostMapping("/{id}/desactivacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaCargo desactivar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaCargo.de(cargos.desactivar(CargoId.de(id), actor(http)));
    }

    @PostMapping("/{id}/reactivacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaCargo reactivar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaCargo.de(cargos.reactivar(CargoId.de(id), actor(http)));
    }
}
