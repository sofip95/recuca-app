package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.documental.aplicacion.casodeuso.ConsultarDocumentosPropios;
import co.recuca.documental.aplicacion.casodeuso.ConsultarVersionesDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.CorregirVencimientoDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.RetirarDocumentoDeVista;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static co.recuca.arranque.web.DocumentoEmpleadoControlador.RespuestaDocumento;

/**
 * CU-026 a CU-029 · lo que le pasa a un documento ya cargado: retirarlo de la
 * vista, corregir su vencimiento, y consultar sus versiones o descargarlas.
 *
 * <p>Controlador aparte de {@link DocumentoEmpleadoControlador}, que solo
 * conoce «cargar» y «listar por empleado»: aquí la jerarquía REST gira
 * alrededor del documento mismo, no de a quién pertenece — mismo criterio que
 * separó {@code SolicitudDeCargaControlador} de este.</p>
 */
@RestController
@RequestMapping("/api/documental/documentos")
public class DocumentoControlador {

    private final RetirarDocumentoDeVista casoRetirar;
    private final CorregirVencimientoDeDocumento casoCorregirVencimiento;
    private final ConsultarDocumentosPropios casoPropios;
    private final ConsultarVersionesDeDocumento casoVersiones;

    public DocumentoControlador(RetirarDocumentoDeVista casoRetirar,
                                CorregirVencimientoDeDocumento casoCorregirVencimiento,
                                ConsultarDocumentosPropios casoPropios,
                                ConsultarVersionesDeDocumento casoVersiones) {
        this.casoRetirar = casoRetirar;
        this.casoCorregirVencimiento = casoCorregirVencimiento;
        this.casoPropios = casoPropios;
        this.casoVersiones = casoVersiones;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = cuentaDe(http);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    private static CuentaAcceso cuentaDe(HttpServletRequest http) {
        return (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
    }

    /** El empleado sale de la sesión, no de la ruta (DEC-089). */
    private static EmpleadoId empleadoDeLaSesion(HttpServletRequest http) {
        CuentaAcceso cuenta = cuentaDe(http);
        return cuenta.empleadoId().orElseThrow(() -> new ReglaDeNegocioViolada(
                "CUENTA_SIN_EMPLEADO",
                "La cuenta administradora de respaldo no está asociada a ningún empleado y no "
                + "tiene documentos propios que consultar (RF-USR-16, DEC-025)."));
    }

    /** CU-028 paso 2 · a diferencia de {@code RespuestaVersion}, lleva fecha, autor y origen de solicitud. */
    public record RespuestaVersionDetallada(int numero, String nombreOriginal, String formato, long tamanoBytes,
                                            String origen, Instant fechaCarga, Long cargadoPor,
                                            Long solicitudHabilitacionId) {
        static RespuestaVersionDetallada de(VersionDocumento v) {
            return new RespuestaVersionDetallada(v.numero(), v.archivo().nombreOriginal(), v.archivo().formato(),
                    v.archivo().tamanoBytes(), v.origen().name(), v.fechaCarga(),
                    v.cargadoPor().map(id -> id.valor()).orElse(null),
                    v.solicitudHabilitacionId().orElse(null));
        }
    }

    public record PeticionDeRetiro(@NotBlank String motivo) {}

    public record PeticionDeVencimiento(boolean tieneVencimiento, LocalDate fechaVencimiento) {}

    /**
     * El documento, sin su versión vigente (esta ruta no la necesita): para
     * que las pantallas de CU-028 y CU-029 sepan qué diligenciar sin depender
     * de haber llegado desde el listado de la ficha.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDocumento consultar(@PathVariable long id) {
        return sinVersion(casoVersiones.documentoDe(DocumentoId.de(id)));
    }

    // ==================================================================
    // CU-026 · retirar de la vista activa
    // ==================================================================

    @PostMapping("/{id}/retiro")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDocumento retirarDeVista(@PathVariable long id, @Valid @RequestBody PeticionDeRetiro cuerpo,
                                             HttpServletRequest http) {
        DocumentoEmpleado documento = casoRetirar.ejecutar(DocumentoId.de(id), cuerpo.motivo(), actor(http));
        return sinVersion(documento);
    }

    // ==================================================================
    // CU-029 · corregir el vencimiento
    // ==================================================================

    @PostMapping("/{id}/vencimiento")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDocumento corregirVencimiento(@PathVariable long id, @RequestBody PeticionDeVencimiento cuerpo,
                                                  HttpServletRequest http) {
        DocumentoEmpleado documento = casoCorregirVencimiento.ejecutar(DocumentoId.de(id), cuerpo.tieneVencimiento(),
                cuerpo.fechaVencimiento(), actor(http));
        return sinVersion(documento);
    }

    // ==================================================================
    // CU-028 · versiones históricas (administrador)
    // ==================================================================

    @GetMapping("/{id}/versiones")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaVersionDetallada> versiones(@PathVariable long id) {
        return casoVersiones.versiones(DocumentoId.de(id)).stream().map(RespuestaVersionDetallada::de).toList();
    }

    @GetMapping("/{id}/versiones/{numero}/descargar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<byte[]> descargarVersion(@PathVariable long id, @PathVariable int numero,
                                                    HttpServletRequest http) {
        ConsultarVersionesDeDocumento.Descarga d = casoVersiones.descargarVersion(DocumentoId.de(id), numero, actor(http));
        return archivoDescargable(d.version(), d.contenido());
    }

    // ==================================================================
    // CU-027 · documentos propios (empleado)
    // ==================================================================

    /** CU-027 paso 2 · sin `versionActual`: la lista no la pide, solo tipo, nombre y vencimiento. */
    @GetMapping("/propios")
    public List<RespuestaDocumento> propios(HttpServletRequest http) {
        return casoPropios.misDocumentos(empleadoDeLaSesion(http)).stream().map(DocumentoControlador::sinVersion).toList();
    }

    @GetMapping("/{id}/descargar")
    public ResponseEntity<byte[]> descargarPropio(@PathVariable long id, HttpServletRequest http) {
        ConsultarDocumentosPropios.Descarga d = casoPropios.descargar(empleadoDeLaSesion(http), DocumentoId.de(id),
                actor(http));
        return archivoDescargable(d.version(), d.contenido());
    }

    // ==================================================================
    // Auxiliares
    // ==================================================================

    private static RespuestaDocumento sinVersion(DocumentoEmpleado documento) {
        return new RespuestaDocumento(documento.id().orElseThrow().valor(),
                documento.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null),
                documento.nombre(), documento.tieneVencimiento(), documento.fechaVencimiento().orElse(null),
                documento.estado().name(), null, documento.estadoFirma().orElse(null),
                documento.motivoRechazoFirma().orElse(null));
    }

    private static ResponseEntity<byte[]> archivoDescargable(VersionDocumento version, byte[] contenido) {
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
