package co.recuca.arranque.web;

import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.contratos.aplicacion.casodeuso.ConsultarHistorialDeContratos;
import co.recuca.contratos.aplicacion.casodeuso.CorregirPeriodoDePrueba;
import co.recuca.contratos.aplicacion.casodeuso.GenerarDocumentoDeContrato;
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
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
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
    private final CorregirPeriodoDePrueba casoCorregirPeriodoDePrueba;
    private final GenerarDocumentoDeContrato casoGenerar;
    private final AlmacenDeArchivos almacen;

    public ContratoControlador(RegistrarContrato casoRegistrar, RenovarContrato casoRenovar,
                               ConsultarHistorialDeContratos casoHistorial, RegistrarTerminacionDeContrato casoTerminar,
                               CorregirPeriodoDePrueba casoCorregirPeriodoDePrueba,
                               GenerarDocumentoDeContrato casoGenerar, AlmacenDeArchivos almacen) {
        this.casoRegistrar = casoRegistrar;
        this.casoRenovar = casoRenovar;
        this.casoHistorial = casoHistorial;
        this.casoTerminar = casoTerminar;
        this.casoCorregirPeriodoDePrueba = casoCorregirPeriodoDePrueba;
        this.casoGenerar = casoGenerar;
        this.almacen = almacen;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    private static byte[] contenidoDe(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) return null;
        try {
            return archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", e);
        }
    }

    public record RespuestaContrato(long id, long empleadoId, TipoContrato tipo, long cargoId,
                                    String areaDependencia, LocalDate fechaInicio, boolean tieneVencimiento,
                                    LocalDate fechaTerminacion, boolean tienePeriodoDePrueba,
                                    Integer duracionPeriodoDePrueba, String unidadPeriodoDePrueba,
                                    LocalDate fechaFinPeriodoDePrueba, EstadoDelContrato estado,
                                    MotivoTerminacion motivoTerminacion, LocalDate fechaTerminacionEfectiva,
                                    Long contratoAnteriorId, boolean tieneArchivoPropio,
                                    EstadoDeFirma estadoFirma, String motivoRechazoFirma,
                                    DocumentoGenerado documentoGenerado) {
        static RespuestaContrato de(Contrato c, DocumentoGenerado generado) {
            return new RespuestaContrato(
                    c.id().orElseThrow().valor(), c.empleadoId().valor(), c.tipo(), c.cargoId().valor(),
                    c.areaDependencia(), c.fechaInicio(), c.tieneVencimiento(), c.fechaTerminacion().orElse(null),
                    c.tienePeriodoDePrueba(), c.duracionPeriodoDePrueba().orElse(null),
                    c.unidadPeriodoDePrueba().orElse(null), c.fechaFinPeriodoDePrueba().orElse(null),
                    c.estado(), c.motivoTerminacion().orElse(null), c.fechaTerminacionEfectiva().orElse(null),
                    c.contratoAnteriorId().map(ContratoId::valor).orElse(null),
                    c.archivo().isPresent() || generado != null,
                    c.estadoFirma().orElse(null), c.motivoRechazoFirma().orElse(null), generado);
        }
    }

    /**
     * El documento vigente generado desde plantilla (CU-034, DEC-202). Con él,
     * {@code tieneArchivoPropio} es verdadero y «Descargar documento» y
     * «Enviar a firma» usan este PDF en vez del subido a mano al registrar.
     */
    public record DocumentoGenerado(int numero, String plantilla, Integer versionPlantilla, Instant generadoEn) {}

    private RespuestaContrato respuesta(Contrato c) {
        DocumentoGenerado generado = casoGenerar.vigenteDe(c.id().orElseThrow()).map(d -> {
            var origen = casoGenerar.origenDe(d);
            return new DocumentoGenerado(d.numero(), origen.map(o -> o.plantilla().nombre()).orElse(null),
                    origen.map(o -> o.version().numero()).orElse(null), d.generadoEn());
        }).orElse(null);
        return RespuestaContrato.de(c, generado);
    }

    public record PeticionDeTerminacion(@NotNull LocalDate fechaEfectiva, @NotNull MotivoTerminacion motivo) {}

    /**
     * Ampliación de CU-031/CU-032 · {@code duracionPeriodoDePrueba} nulo
     * retira el periodo de prueba (ambos campos van juntos, o ninguno; el
     * dominio rechaza cualquier otra combinación).
     */
    public record PeticionDeCorreccionDePeriodoDePrueba(Integer duracionPeriodoDePrueba,
                                                         String unidadPeriodoDePrueba) {}

    // ==================================================================
    // CU-031 · registrar
    // ==================================================================

    /**
     * Sin campo «tieneVencimiento»: lo determina el servidor a partir de si
     * llegó {@code fechaTerminacion} (FA-01: nula en los indefinidos), igual
     * que CU-021 no acepta un campo «formato» que el servidor ya puede
     * derivar por su cuenta. {@code archivo} es opcional (V18): el documento
     * real del contrato, si el administrador ya lo tiene a mano.
     */
    @PostMapping(value = "/api/empleados/{empleadoId}/contratos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaContrato registrar(@PathVariable long empleadoId,
                                       @RequestParam TipoContrato tipo,
                                       @RequestParam long cargoId,
                                       @RequestParam LocalDate fechaInicio,
                                       @RequestParam(required = false) LocalDate fechaTerminacion,
                                       @RequestParam(required = false) Integer duracionPeriodoDePrueba,
                                       @RequestParam(required = false) String unidadPeriodoDePrueba,
                                       @RequestParam(required = false) MotivoTerminacion motivoTerminacion,
                                       @RequestParam(required = false) LocalDate fechaTerminacionEfectiva,
                                       @RequestParam(required = false) MultipartFile archivo,
                                       HttpServletRequest http) {
        Contrato contrato = casoRegistrar.ejecutar(EmpleadoId.de(empleadoId), tipo, CargoId.de(cargoId),
                fechaInicio, fechaTerminacion, duracionPeriodoDePrueba, unidadPeriodoDePrueba, motivoTerminacion,
                fechaTerminacionEfectiva, contenidoDe(archivo),
                archivo != null ? archivo.getOriginalFilename() : null, actor(http));
        return respuesta(contrato);
    }

    // ==================================================================
    // CU-033 · historial
    // ==================================================================

    @GetMapping("/api/empleados/{empleadoId}/contratos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaContrato> historial(@PathVariable long empleadoId,
                                             @RequestParam(required = false) Long periodoLaboralId) {
        // DEC-207 · con periodoLaboralId, solo los de ese vínculo (CU-018).
        EmpleadoId empleado = EmpleadoId.de(empleadoId);
        return (periodoLaboralId == null ? casoHistorial.historialDe(empleado)
                : casoHistorial.historialDelPeriodo(empleado, PeriodoLaboralId.de(periodoLaboralId)))
                .stream().map(this::respuesta).toList();
    }

    // ==================================================================
    // CU-032 · renovar
    // ==================================================================

    @PostMapping(value = "/api/contratos/{id}/renovacion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaContrato renovar(@PathVariable long id,
                                     @RequestParam TipoContrato tipo,
                                     @RequestParam long cargoId,
                                     @RequestParam LocalDate fechaInicio,
                                     @RequestParam(required = false) LocalDate fechaTerminacion,
                                     @RequestParam(required = false) Integer duracionPeriodoDePrueba,
                                     @RequestParam(required = false) String unidadPeriodoDePrueba,
                                     @RequestParam(required = false) MultipartFile archivo,
                                     HttpServletRequest http) {
        Contrato nuevo = casoRenovar.ejecutar(ContratoId.de(id), tipo, CargoId.de(cargoId), fechaInicio,
                fechaTerminacion, duracionPeriodoDePrueba, unidadPeriodoDePrueba, contenidoDe(archivo),
                archivo != null ? archivo.getOriginalFilename() : null, actor(http));
        return respuesta(nuevo);
    }

    // ==================================================================
    // CU-038 · terminar
    // ==================================================================

    @PostMapping("/api/contratos/{id}/terminacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaContrato terminar(@PathVariable long id, @Valid @RequestBody PeticionDeTerminacion cuerpo,
                                      HttpServletRequest http) {
        Contrato contrato = casoTerminar.ejecutar(ContratoId.de(id), cuerpo.fechaEfectiva(), cuerpo.motivo(), actor(http));
        return respuesta(contrato);
    }

    // ==================================================================
    // Ampliación de CU-031/CU-032 · corregir el periodo de prueba
    // ==================================================================

    @PostMapping("/api/contratos/{id}/periodo-de-prueba")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaContrato corregirPeriodoDePrueba(@PathVariable long id,
                                                      @RequestBody PeticionDeCorreccionDePeriodoDePrueba cuerpo,
                                                      HttpServletRequest http) {
        Contrato contrato = casoCorregirPeriodoDePrueba.ejecutar(ContratoId.de(id), cuerpo.duracionPeriodoDePrueba(),
                cuerpo.unidadPeriodoDePrueba(), actor(http));
        return respuesta(contrato);
    }

    // ==================================================================
    // V18 · descargar el documento real
    // ==================================================================

    /**
     * El documento real del contrato (V18), si el administrador lo adjuntó al
     * registrar o renovar. 404 si nunca se guardó uno (`tieneArchivoPropio: false`).
     */
    @GetMapping("/api/contratos/{id}/descargar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<byte[]> descargar(@PathVariable long id) {
        Contrato contrato = casoHistorial.porId(ContratoId.de(id));
        // DEC-202: si se generó desde plantilla, ese es el documento actual del
        // contrato (siempre posterior al que se subió al registrarlo).
        var generado = casoGenerar.vigenteDe(contrato.id().orElseThrow());
        if (generado.isPresent()) {
            var d = generado.get();
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(d.archivo().nombreOriginal()).build().toString())
                    .body(casoGenerar.contenidoDe(d));
        }
        var archivo = contrato.archivo().orElseThrow(
                () -> new RecursoNoEncontrado("Este contrato no tiene un documento propio guardado."));
        byte[] contenido = almacen.leer(archivo.ruta());
        return ResponseEntity.ok()
                .contentType(mediaTypeDe(archivo.formato()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(archivo.nombreOriginal()).build().toString())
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
