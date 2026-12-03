package co.recuca.arranque.web;

import co.recuca.biblioteca.aplicacion.casodeuso.GestionarArchivos;
import co.recuca.biblioteca.aplicacion.casodeuso.GestionarCarpetas;
import co.recuca.biblioteca.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.biblioteca.dominio.ArchivoBiblioteca;
import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaBiblioteca;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CU-108 · Gestionar carpetas y subcarpetas. Solo administrador (DEC-039). */
@RestController
@RequestMapping("/api/biblioteca/carpetas")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CarpetaBibliotecaControlador {

    private final GestionarCarpetas carpetas;
    private final GestionarArchivos archivos;

    public CarpetaBibliotecaControlador(GestionarCarpetas carpetas, GestionarArchivos archivos) {
        this.carpetas = carpetas;
        this.archivos = archivos;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    public record RespuestaCarpeta(long id, long bibliotecaId, Long carpetaPadreId, String nombre, String estado) {
        static RespuestaCarpeta de(CarpetaBiblioteca c) {
            return new RespuestaCarpeta(c.id().orElseThrow().valor(), c.bibliotecaId().valor(),
                    c.carpetaPadreId().map(id -> id.valor()).orElse(null), c.nombre(), c.estado().name());
        }
    }

    public record RespuestaArchivo(long id, String nombre, String estado) {
        static RespuestaArchivo de(ArchivoBiblioteca a) {
            return new RespuestaArchivo(a.id().orElseThrow().valor(), a.nombre(), a.estado().name());
        }
    }

    /** CU-108 paso 2 · la estructura de carpetas y los archivos del nivel actual, de una vez. */
    public record RespuestaContenido(RespuestaCarpeta carpeta, List<RespuestaCarpeta> subcarpetas,
                                     List<RespuestaArchivo> archivos) {}

    public record PeticionDeNombre(@NotBlank String nombre) {}

    public record PeticionDeDestino(@NotNull Long carpetaPadreId) {}

    /** CU-108 paso 2 · contenido del nivel. {@code incluirRetiradas} para CU-110 FA-01. */
    @GetMapping("/{id}")
    public RespuestaContenido contenido(@PathVariable long id,
                                        @RequestParam(defaultValue = "false") boolean incluirRetiradas) {
        CarpetaId carpetaId = CarpetaId.de(id);
        CarpetaBiblioteca actual = carpetas.porId(carpetaId);
        List<CarpetaBiblioteca> hijas = carpetas.hijasDe(carpetaId, incluirRetiradas);
        List<ArchivoBiblioteca> archivosDelNivel = archivos.archivosDeCarpeta(carpetaId, incluirRetiradas);
        return new RespuestaContenido(
                RespuestaCarpeta.de(actual),
                hijas.stream().map(RespuestaCarpeta::de).toList(),
                archivosDelNivel.stream().map(RespuestaArchivo::de).toList());
    }

    /** CU-108 pasos 3 a 6 · crear una subcarpeta. */
    @PostMapping("/{padreId}/subcarpetas")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaCarpeta crear(@PathVariable long padreId, @RequestParam long bibliotecaId,
                                  @RequestBody PeticionDeNombre cuerpo, HttpServletRequest http) {
        CarpetaBiblioteca creada = carpetas.crear(BibliotecaId.de(bibliotecaId), CarpetaId.de(padreId),
                cuerpo.nombre(), actor(http));
        return RespuestaCarpeta.de(creada);
    }

    @PostMapping("/{id}/renombrar")
    public RespuestaCarpeta renombrar(@PathVariable long id, @RequestBody PeticionDeNombre cuerpo,
                                      HttpServletRequest http) {
        return RespuestaCarpeta.de(carpetas.renombrar(CarpetaId.de(id), cuerpo.nombre(), actor(http)));
    }

    /** CU-108 FA-01 · mover, con toda su descendencia. */
    @PostMapping("/{id}/movimiento")
    public RespuestaCarpeta mover(@PathVariable long id, @RequestBody PeticionDeDestino cuerpo,
                                  HttpServletRequest http) {
        return RespuestaCarpeta.de(carpetas.mover(CarpetaId.de(id), CarpetaId.de(cuerpo.carpetaPadreId()), actor(http)));
    }

    /** CU-108 FA-02, antes de pedir confirmación: cuántos archivos quedarían fuera de la vista. */
    @GetMapping("/{id}/conteo-de-archivos")
    public long conteoDeArchivos(@PathVariable long id) {
        return carpetas.contarArchivosVisiblesDebajo(CarpetaId.de(id));
    }

    @PostMapping("/{id}/retiro")
    public RespuestaCarpeta retirar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaCarpeta.de(carpetas.retirarDeVista(CarpetaId.de(id), actor(http)));
    }

    /** CU-108 FA-03 · restaurar a la vista una carpeta antes retirada. */
    @PostMapping("/{id}/restauracion")
    public RespuestaCarpeta restaurar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaCarpeta.de(carpetas.restaurar(CarpetaId.de(id), actor(http)));
    }
}
