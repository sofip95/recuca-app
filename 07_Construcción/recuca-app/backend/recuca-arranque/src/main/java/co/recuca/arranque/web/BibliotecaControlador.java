package co.recuca.arranque.web;

import co.recuca.biblioteca.aplicacion.casodeuso.AdministrarBibliotecas;
import co.recuca.biblioteca.aplicacion.casodeuso.GestionarCarpetas;
import co.recuca.biblioteca.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.biblioteca.dominio.BibliotecaDocumental;
import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaBiblioteca;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CU-107 · Crear un submódulo de tipo biblioteca. Solo administrador (DEC-039). */
@RestController
@RequestMapping("/api/biblioteca/bibliotecas")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class BibliotecaControlador {

    private final AdministrarBibliotecas administrar;
    private final GestionarCarpetas carpetas;

    public BibliotecaControlador(AdministrarBibliotecas administrar, GestionarCarpetas carpetas) {
        this.administrar = administrar;
        this.carpetas = carpetas;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    /** CU-107 paso 2 · incluye el número de archivos visibles, para la lista. */
    public record RespuestaBiblioteca(long id, String nombre, String descripcion, String estado,
                                      Long carpetaRaizId, long cantidadDeArchivos) {
        static RespuestaBiblioteca de(BibliotecaDocumental b, long cantidadDeArchivos) {
            return new RespuestaBiblioteca(b.id().orElseThrow().valor(), b.nombre(), b.descripcion().orElse(null),
                    b.estado().name(), b.carpetaRaizId().map(id -> id.valor()).orElse(null), cantidadDeArchivos);
        }
    }

    public record PeticionDeBiblioteca(@NotBlank String nombre, String descripcion) {}

    public record PeticionDeRenombrar(@NotBlank String nombre) {}

    @GetMapping
    public List<RespuestaBiblioteca> listar() {
        return administrar.listar().stream()
                .map(b -> RespuestaBiblioteca.de(b, b.carpetaRaizId()
                        .map(carpetas::contarArchivosVisiblesDebajo).orElse(0L)))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaBiblioteca crear(@RequestBody PeticionDeBiblioteca cuerpo, HttpServletRequest http) {
        BibliotecaDocumental creada = administrar.crear(cuerpo.nombre(), cuerpo.descripcion(), actor(http));
        return RespuestaBiblioteca.de(creada, 0);
    }

    @PostMapping("/{id}/renombrar")
    public RespuestaBiblioteca renombrar(@PathVariable long id, @RequestBody PeticionDeRenombrar cuerpo,
                                         HttpServletRequest http) {
        BibliotecaDocumental guardada = administrar.renombrar(BibliotecaId.de(id), cuerpo.nombre(), actor(http));
        return RespuestaBiblioteca.de(guardada, guardada.carpetaRaizId()
                .map(carpetas::contarArchivosVisiblesDebajo).orElse(0L));
    }

    @PostMapping("/{id}/desactivacion")
    public RespuestaBiblioteca desactivar(@PathVariable long id, HttpServletRequest http) {
        BibliotecaDocumental guardada = administrar.desactivar(BibliotecaId.de(id), actor(http));
        return RespuestaBiblioteca.de(guardada, 0);
    }

    @PostMapping("/{id}/reactivacion")
    public RespuestaBiblioteca reactivar(@PathVariable long id, HttpServletRequest http) {
        BibliotecaDocumental guardada = administrar.reactivar(BibliotecaId.de(id), actor(http));
        return RespuestaBiblioteca.de(guardada, guardada.carpetaRaizId()
                .map(carpetas::contarArchivosVisiblesDebajo).orElse(0L));
    }

    /** Punto de entrada de la navegación: la carpeta raíz de la biblioteca (CU-108 paso 2). */
    @GetMapping("/{id}/raiz")
    public CarpetaBibliotecaControlador.RespuestaCarpeta raiz(@PathVariable long id) {
        CarpetaBiblioteca raiz = carpetas.raizDe(BibliotecaId.de(id));
        return CarpetaBibliotecaControlador.RespuestaCarpeta.de(raiz);
    }

    /** CU-108 FA-01 · todas las carpetas visibles, para el selector de destino al mover. */
    @GetMapping("/{id}/carpetas")
    public List<CarpetaBibliotecaControlador.RespuestaCarpeta> carpetas(@PathVariable long id) {
        return carpetas.listarVisiblesDe(BibliotecaId.de(id)).stream()
                .map(CarpetaBibliotecaControlador.RespuestaCarpeta::de)
                .toList();
    }
}
