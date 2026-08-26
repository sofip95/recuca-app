package co.recuca.arranque.web;

import co.recuca.empleados.aplicacion.casodeuso.AdministrarCatalogosParametricos;
import co.recuca.empleados.dominio.ElementoDeCatalogo;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CU-132 · catálogos paramétricos.
 *
 * <p>Una sola ruta para los nueve catálogos, parametrizada por código, que es la
 * traducción literal de «nueve catálogos, un solo caso de uso» (DEC-020,
 * DEC-024). Nueve rutas paralelas habrían sido nueve veces el mismo código.</p>
 */
@RestController
@RequestMapping("/api/empleados/catalogos")
public class CatalogoControlador {

    private final AdministrarCatalogosParametricos catalogos;

    public CatalogoControlador(AdministrarCatalogosParametricos catalogos) {
        this.catalogos = catalogos;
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

    /**
     * {@code orden} es {@code Integer} y no {@code int} a propósito: con el
     * primitivo, un JSON que omitiera el campo produciría silenciosamente un 0 en
     * vez de un rechazo, y el valor acabaría el primero de su lista sin que nadie
     * lo pidiera.
     */
    public record PeticionValor(@NotBlank String nombre,
                                @NotNull @PositiveOrZero Integer orden) {}

    public record RespuestaValor(long id, String catalogo, String nombre, int orden,
                                 boolean esValorOficial, String estado) {
        static RespuestaValor de(ElementoDeCatalogo e) {
            return new RespuestaValor(e.id().orElseThrow().valor(), e.catalogo().valor(),
                    e.nombre(), e.orden(), e.esValorOficial(), e.estado().name());
        }
    }

    public record FilaDeCatalogo(String codigo, String nombre, boolean esClasificacionOficial,
                                 String fuenteOficial, long valoresActivos) {}

    public record FilaDeValor(long id, String nombre, int orden, boolean esValorOficial,
                              String estado, long empleadosAsignados) {}

    /**
     * Resultado de desactivar. {@code advertencia} llega con texto solo en el caso
     * de CU-132 FE-04 —un valor de clasificación oficial—, y la operación ya se
     * realizó: FE-04 advierte, no bloquea.
     */
    public record RespuestaDesactivacion(RespuestaValor valor, String advertencia) {}

    /** CU-132 paso 2 · los catálogos con su número de valores activos. */
    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<FilaDeCatalogo> listarCatalogos() {
        return catalogos.listarCatalogos().stream()
                .map(c -> new FilaDeCatalogo(c.codigo(), c.nombre(), c.esClasificacionOficial(),
                        c.fuenteOficial(), c.valoresActivos()))
                .toList();
    }

    /** CU-132 paso 4 · los valores de un catálogo, con su uso. */
    @GetMapping("/{codigo}/valores")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<FilaDeValor> listarValores(@PathVariable String codigo) {
        return catalogos.listarValores(codigo).stream()
                .map(e -> new FilaDeValor(e.id().valor(), e.nombre(), e.orden(),
                        e.esValorOficial(), e.estado(), e.empleadosAsignados()))
                .toList();
    }

    /** Los seleccionables de un catálogo, para el formulario de CU-007. Sin restricción de rol. */
    @GetMapping("/{codigo}/seleccionables")
    public List<RespuestaValor> seleccionables(@PathVariable String codigo) {
        return catalogos.seleccionablesDe(codigo).stream().map(RespuestaValor::de).toList();
    }

    /** CU-132 pasos 5 a 10 · crear un valor. Duplicado dentro del catálogo: FE-01, lo rechaza la base. */
    @PostMapping("/{codigo}/valores")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaValor crear(@PathVariable String codigo, @Valid @RequestBody PeticionValor cuerpo,
                                HttpServletRequest http) {
        return RespuestaValor.de(
                catalogos.crearValor(codigo, cuerpo.nombre(), cuerpo.orden(), actor(http)));
    }

    /** CU-132 FA-02 · renombrar o reordenar. */
    @PutMapping("/valores/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaValor modificar(@PathVariable long id, @Valid @RequestBody PeticionValor cuerpo,
                                    HttpServletRequest http) {
        return RespuestaValor.de(
                catalogos.modificarValor(ElementoId.de(id), cuerpo.nombre(), cuerpo.orden(), actor(http)));
    }

    /** CU-132 FA-01 · desactivar. Puede traer la advertencia de FE-04, que no bloquea. */
    @PostMapping("/valores/{id}/desactivacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDesactivacion desactivar(@PathVariable long id, HttpServletRequest http) {
        var r = catalogos.desactivarValor(ElementoId.de(id), actor(http));
        return new RespuestaDesactivacion(RespuestaValor.de(r.elemento()), r.advertencia());
    }

    @PostMapping("/valores/{id}/reactivacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaValor reactivar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaValor.de(catalogos.reactivarValor(ElementoId.de(id), actor(http)));
    }
}
