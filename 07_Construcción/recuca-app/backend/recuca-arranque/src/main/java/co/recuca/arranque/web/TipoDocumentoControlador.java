package co.recuca.arranque.web;

import co.recuca.documental.aplicacion.casodeuso.AdministrarTiposDeDocumento;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.documental.dominio.ObligatoriedadDeDocumento;
import co.recuca.documental.dominio.TipoDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

/**
 * CU-020 · catálogo de tipos de documento.
 *
 * <p>Mismo patrón que {@code CargoControlador}: administrar exige rol
 * administrador; los seleccionables (para CU-021) no llevan restricción de rol
 * propia porque quien llega ya tiene sesión válida. No hay {@code DELETE}: RN-19.</p>
 */
@RestController
@RequestMapping("/api/documental/tipos-documento")
public class TipoDocumentoControlador {

    private final AdministrarTiposDeDocumento tipos;

    public TipoDocumentoControlador(AdministrarTiposDeDocumento tipos) {
        this.tipos = tipos;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(),
                cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    /**
     * {@code formatosAdmitidos} no lleva {@code @NotEmpty}: vacío es una
     * petición bien formada que el dominio rechaza con
     * {@code TIPO_DOCUMENTO_SIN_FORMATOS} (409, CU-020 paso 7), no un 400 de
     * validación genérico. Solo {@code null} —el campo ausente— es un error de
     * forma.
     */
    public record PeticionTipoDocumento(
            @NotBlank String nombre,
            @NotNull ObligatoriedadDeDocumento obligatoriedad,
            @NotNull Set<FormatoDeArchivo> formatosAdmitidos,
            Set<Long> cargosQueExigen) {

        Set<Long> cargosONinguno() {
            return cargosQueExigen == null ? Set.of() : cargosQueExigen;
        }
    }

    public record RespuestaTipoDocumento(long id, String nombre, String obligatoriedad,
                                         Set<FormatoDeArchivo> formatosAdmitidos,
                                         Set<Long> cargosQueExigen, String estado) {
        static RespuestaTipoDocumento de(TipoDocumento t) {
            return new RespuestaTipoDocumento(t.id().orElseThrow().valor(), t.nombre(),
                    t.obligatoriedad().name(), t.formatosAdmitidos(), t.cargosQueExigen(),
                    t.estado().name());
        }
    }

    /** CU-020 paso 2 · el catálogo completo. */
    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaTipoDocumento> listar() {
        return tipos.listar().stream().map(RespuestaTipoDocumento::de).toList();
    }

    /** Los seleccionables para cargar un documento (CU-021 paso 2). Sin restricción de rol propia. */
    @GetMapping("/seleccionables")
    public List<RespuestaTipoDocumento> seleccionables() {
        return tipos.seleccionables().stream().map(RespuestaTipoDocumento::de).toList();
    }

    /** CU-020 pasos 4 a 9 · crear. Un nombre duplicado lo rechaza la base (FE-01). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaTipoDocumento crear(@Valid @RequestBody PeticionTipoDocumento cuerpo, HttpServletRequest http) {
        return RespuestaTipoDocumento.de(tipos.crear(cuerpo.nombre(), cuerpo.obligatoriedad(),
                cuerpo.formatosAdmitidos(), cuerpo.cargosONinguno(), actor(http)));
    }

    /** CU-020 FA-02 · editar. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaTipoDocumento editar(@PathVariable long id, @Valid @RequestBody PeticionTipoDocumento cuerpo,
                                         HttpServletRequest http) {
        return RespuestaTipoDocumento.de(tipos.editar(TipoDocumentoId.de(id), cuerpo.nombre(),
                cuerpo.obligatoriedad(), cuerpo.formatosAdmitidos(), cuerpo.cargosONinguno(), actor(http)));
    }

    /**
     * CU-020 FA-01 · desactivar. {@code POST /{id}/desactivacion}, no
     * {@code DELETE}: RN-19 no admite eliminación (CU-020 FE-02).
     */
    @PostMapping("/{id}/desactivacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaTipoDocumento desactivar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaTipoDocumento.de(tipos.desactivar(TipoDocumentoId.de(id), actor(http)));
    }

    @PostMapping("/{id}/reactivacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaTipoDocumento reactivar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaTipoDocumento.de(tipos.reactivar(TipoDocumentoId.de(id), actor(http)));
    }
}
