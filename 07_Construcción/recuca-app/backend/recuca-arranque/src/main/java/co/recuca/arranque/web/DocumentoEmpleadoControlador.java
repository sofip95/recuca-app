package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.documental.aplicacion.casodeuso.CargarDocumentoDeEmpleado;
import co.recuca.documental.aplicacion.casodeuso.ConsultarDocumentosDelEmpleado;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

/**
 * CU-021 · cargar un documento a la ficha del empleado.
 *
 * <p>Multipart, no JSON con el archivo en base64: un PDF o una imagen en
 * base64 pesa un tercio más y obliga a decodificar en memoria antes de
 * poder validar nada. {@code MultipartFile} es lo que Spring ya sabe
 * recibir sin ese paso de más.</p>
 */
@RestController
@RequestMapping("/api/documental/empleados")
public class DocumentoEmpleadoControlador {

    private final CargarDocumentoDeEmpleado cargarDocumento;
    private final ConsultarDocumentosDelEmpleado consultarDocumentos;

    public DocumentoEmpleadoControlador(CargarDocumentoDeEmpleado cargarDocumento,
                                        ConsultarDocumentosDelEmpleado consultarDocumentos) {
        this.cargarDocumento = cargarDocumento;
        this.consultarDocumentos = consultarDocumentos;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    public record RespuestaVersion(int numero, String nombreOriginal, String formato, long tamanoBytes,
                                   String origen) {
        static RespuestaVersion de(VersionDocumento v) {
            return new RespuestaVersion(v.numero(), v.archivo().nombreOriginal(), v.archivo().formato(),
                    v.archivo().tamanoBytes(), v.origen().name());
        }
    }

    /**
     * {@code tipoDocumentoId} nulo es CU-021 FA-04: el documento es «Otro», sin tipo del catálogo.
     * {@code estadoFirma} nulo: nunca se envió a firma (DEC-200).
     */
    public record RespuestaDocumento(long id, Long tipoDocumentoId, String nombre, boolean tieneVencimiento,
                                     LocalDate fechaVencimiento, String estado, RespuestaVersion versionActual,
                                     EstadoDeFirma estadoFirma, String motivoRechazoFirma) {
        static RespuestaDocumento de(DocumentoEmpleado d, VersionDocumento v) {
            return new RespuestaDocumento(d.id().orElseThrow().valor(),
                    d.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null), d.nombre(),
                    d.tieneVencimiento(), d.fechaVencimiento().orElse(null), d.estado().name(),
                    RespuestaVersion.de(v), d.estadoFirma().orElse(null), d.motivoRechazoFirma().orElse(null));
        }
    }

    /**
     * CU-021 pasos 2 a 9. Formato validado por contenido, no por el nombre del
     * archivo ni por ningún campo que el formulario declare (Arquitectura.md
     * §6, DEC-030): por eso esta petición no lleva un campo «formato».
     *
     * <p>CU-021 FA-04 · {@code tipoDocumentoId} es opcional: sin él, el
     * documento se carga como «Otro» (solo {@code nombre}, sin tipo del
     * catálogo).</p>
     */
    @PostMapping(value = "/{empleadoId}/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDocumento cargar(@PathVariable long empleadoId,
                                     @RequestParam(required = false) Long tipoDocumentoId,
                                     @RequestParam String nombre,
                                     @RequestParam boolean tieneVencimiento,
                                     @RequestParam(required = false) LocalDate fechaVencimiento,
                                     @RequestParam MultipartFile archivo,
                                     @RequestParam(required = false) Long periodoLaboralId,
                                     HttpServletRequest http) {
        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", e);
        }

        // DEC-207 · con periodoLaboralId, CU-017 FA-01: la carga va al vínculo
        // que cerró el retiro de un empleado retirado.
        TipoDocumentoId tipo = tipoDocumentoId == null ? null : TipoDocumentoId.de(tipoDocumentoId);
        CargarDocumentoDeEmpleado.Resultado resultado = periodoLaboralId == null
                ? cargarDocumento.ejecutar(EmpleadoId.de(empleadoId), tipo, nombre, tieneVencimiento,
                        fechaVencimiento, archivo.getOriginalFilename(), contenido, actor(http))
                : cargarDocumento.ejecutarEnVinculoCerrado(EmpleadoId.de(empleadoId),
                        PeriodoLaboralId.de(periodoLaboralId), tipo, nombre, tieneVencimiento,
                        fechaVencimiento, archivo.getOriginalFilename(), contenido, actor(http));

        return RespuestaDocumento.de(resultado.documento(), resultado.version());
    }

    /**
     * Soporte de la ficha del administrador: los documentos del periodo
     * vigente del empleado, vigentes y retirados de la vista (CU-026, CU-028
     * FA-01, CU-029). Sin CU numerado propio, mismo criterio que
     * {@code GET .../solicitudes-de-carga/propias} (DEC-159).
     */
    @GetMapping("/{empleadoId}/documentos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaDocumento> documentos(@PathVariable long empleadoId,
                                               @RequestParam(required = false) Long periodoLaboralId) {
        // DEC-207 · con periodoLaboralId, los de ese vínculo (CU-018); sin él, los del vigente.
        EmpleadoId empleado = EmpleadoId.de(empleadoId);
        return (periodoLaboralId == null ? consultarDocumentos.documentosDe(empleado)
                : consultarDocumentos.documentosDelPeriodo(empleado, PeriodoLaboralId.de(periodoLaboralId))).stream()
                .map(c -> RespuestaDocumento.de(c.documento(), c.versionVigente()))
                .toList();
    }
}
