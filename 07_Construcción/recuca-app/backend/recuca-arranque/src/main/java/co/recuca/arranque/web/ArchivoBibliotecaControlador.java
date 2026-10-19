package co.recuca.arranque.web;

import co.recuca.biblioteca.aplicacion.casodeuso.ConsultarVersionesDeArchivo;
import co.recuca.biblioteca.aplicacion.casodeuso.GestionarArchivos;
import co.recuca.biblioteca.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.biblioteca.dominio.ArchivoBiblioteca;
import co.recuca.biblioteca.dominio.ArchivoId;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.biblioteca.dominio.VersionArchivo;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;

/**
 * CU-109 (subir, descargar) y CU-110 (versiones, restaurar). Solo
 * administrador (DEC-039).
 *
 * <p>FA-03/FA-04 de CU-109 (exportar e importar estructuras comprimidas) no
 * están construidos todavía (ver javadoc de {@link GestionarArchivos}).</p>
 */
@RestController
@RequestMapping("/api/biblioteca")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class ArchivoBibliotecaControlador {

    private final GestionarArchivos gestionar;
    private final ConsultarVersionesDeArchivo versiones;

    public ArchivoBibliotecaControlador(GestionarArchivos gestionar, ConsultarVersionesDeArchivo versiones) {
        this.gestionar = gestionar;
        this.versiones = versiones;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    public record RespuestaVersion(int numero, String nombreOriginal, String formato, long tamanoBytes,
                                   Instant fechaCarga, Long cargadoPor, boolean vigente) {
        static RespuestaVersion de(VersionArchivo v) {
            return new RespuestaVersion(v.numero(), v.archivo().nombreOriginal(), v.archivo().formato(),
                    v.archivo().tamanoBytes(), v.fechaCarga(), v.cargadoPor().map(id -> id.valor()).orElse(null),
                    v.vigente());
        }
    }

    public record RespuestaArchivoCargado(long archivoId, String nombre, RespuestaVersion version) {
        static RespuestaArchivoCargado de(ArchivoBiblioteca a, VersionArchivo v) {
            return new RespuestaArchivoCargado(a.id().orElseThrow().valor(), a.nombre(), RespuestaVersion.de(v));
        }
    }

    /**
     * CU-109 pasos 2 a 6, FA-01 · sube un archivo a la carpeta. El nombre
     * visible es el del archivo recibido; si ya existe uno igual en la misma
     * carpeta, se incorpora como versión nueva en vez de crear uno aparte.
     * Formato validado por contenido, no por el nombre (Arquitectura.md §6).
     */
    @PostMapping(value = "/carpetas/{carpetaId}/archivos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaArchivoCargado subir(@PathVariable long carpetaId, @RequestParam MultipartFile archivo,
                                         HttpServletRequest http) {
        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", e);
        }

        GestionarArchivos.Resultado resultado = gestionar.subir(CarpetaId.de(carpetaId),
                archivo.getOriginalFilename(), contenido, actor(http));
        return RespuestaArchivoCargado.de(resultado.archivo(), resultado.version());
    }

    /** CU-109 FA-02 · descarga de la versión vigente. */
    @GetMapping("/archivos/{id}/descargar")
    public ResponseEntity<byte[]> descargar(@PathVariable long id, HttpServletRequest http) {
        GestionarArchivos.Descarga d = gestionar.descargar(ArchivoId.de(id), actor(http));
        return archivoDescargable(d.version(), d.contenido());
    }

    /** CU-110 paso 2 · historial completo, de la más reciente a la más antigua. */
    @GetMapping("/archivos/{id}/versiones")
    public List<RespuestaVersion> versiones(@PathVariable long id) {
        return versiones.versiones(ArchivoId.de(id)).stream().map(RespuestaVersion::de).toList();
    }

    /** CU-110 pasos 3, 4 · visualizar o descargar una versión puntual; la consulta queda auditada. */
    @GetMapping("/archivos/{id}/versiones/{numero}/descargar")
    public ResponseEntity<byte[]> descargarVersion(@PathVariable long id, @PathVariable int numero,
                                                   HttpServletRequest http) {
        ConsultarVersionesDeArchivo.Descarga d = versiones.descargarVersion(ArchivoId.de(id), numero, actor(http));
        return archivoDescargable(d.version(), d.contenido());
    }

    /** CU-110 FA-02 · restaurar una versión antigua como vigente. No revierte el historial, agrega una versión nueva. */
    @PostMapping("/archivos/{id}/versiones/{numero}/restauracion")
    public RespuestaVersion restaurar(@PathVariable long id, @PathVariable int numero, HttpServletRequest http) {
        return RespuestaVersion.de(versiones.restaurar(ArchivoId.de(id), numero, actor(http)));
    }

    private static ResponseEntity<byte[]> archivoDescargable(VersionArchivo version, byte[] contenido) {
        return ResponseEntity.ok()
                .contentType(mediaTypeDe(version.archivo().formato()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(version.archivo().nombreOriginal()).build().toString())
                .body(contenido);
    }

    private static MediaType mediaTypeDe(String formato) {
        return switch (formato) {
            case "PDF" -> MediaType.APPLICATION_PDF;
            case "JPG" -> MediaType.IMAGE_JPEG;
            case "PNG" -> MediaType.IMAGE_PNG;
            case "DOCX" -> MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            case "XLSX" -> MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }
}
