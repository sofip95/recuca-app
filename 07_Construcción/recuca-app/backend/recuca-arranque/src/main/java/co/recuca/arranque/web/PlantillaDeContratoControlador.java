package co.recuca.arranque.web;

import co.recuca.contratos.aplicacion.casodeuso.AdministrarPlantillasDeContrato;
import co.recuca.contratos.aplicacion.casodeuso.AdministrarPlantillasDeContrato.PlantillaConVersion;
import co.recuca.contratos.aplicacion.casodeuso.GenerarDocumentoDeContrato;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.dominio.CampoDePlantilla;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.DocumentoDeContrato;
import co.recuca.contratos.dominio.PlantillaContratoId;
import co.recuca.contratos.dominio.PlantillaDeContrato;
import co.recuca.contratos.dominio.TipoContrato;
import co.recuca.contratos.dominio.VersionDePlantilla;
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
import java.util.List;

/**
 * CU-036 (plantillas de contrato) y CU-034 (generar el documento del contrato
 * desde una plantilla), DEC-202. Solo administrador, como el resto de M04.
 */
@RestController
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class PlantillaDeContratoControlador {

    private static final MediaType DOCX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final AdministrarPlantillasDeContrato plantillas;
    private final GenerarDocumentoDeContrato generar;

    public PlantillaDeContratoControlador(AdministrarPlantillasDeContrato plantillas,
                                          GenerarDocumentoDeContrato generar) {
        this.plantillas = plantillas;
        this.generar = generar;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    private static byte[] contenidoDe(MultipartFile archivo) {
        try {
            return archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", e);
        }
    }

    public record RespuestaCampo(String codigo, String origen, String descripcion) {
        static RespuestaCampo de(CampoDePlantilla c) {
            return new RespuestaCampo(c.codigo(), c.origen().name(), c.descripcion());
        }
    }

    public record RespuestaVersion(long id, int numero, String nombreOriginal, Instant creadaEn, boolean vigente,
                                   List<RespuestaCampo> campos) {
        static RespuestaVersion de(VersionDePlantilla v) {
            return new RespuestaVersion(v.id(), v.numero(), v.archivo().nombreOriginal(), v.creadaEn(), v.vigente(),
                    v.campos().stream().map(RespuestaCampo::de).toList());
        }
    }

    public record RespuestaPlantilla(long id, String nombre, TipoContrato tipoContrato, String estado,
                                     RespuestaVersion versionVigente) {
        static RespuestaPlantilla de(PlantillaConVersion p) {
            return new RespuestaPlantilla(p.plantilla().id().orElseThrow().valor(), p.plantilla().nombre(),
                    p.plantilla().tipoAplicable(), p.plantilla().estado().name(), RespuestaVersion.de(p.versionVigente()));
        }
    }

    /** Lo que CU-034 paso 2 ofrece: solo nombre y tipo. */
    public record RespuestaPlantillaDisponible(long id, String nombre, TipoContrato tipoContrato) {
        static RespuestaPlantillaDisponible de(PlantillaDeContrato p) {
            return new RespuestaPlantillaDisponible(p.id().orElseThrow().valor(), p.nombre(), p.tipoAplicable());
        }
    }

    public record RespuestaDocumentoGenerado(int numero, String plantilla, Integer versionPlantilla,
                                             Instant generadoEn, boolean vigente, String nombreArchivo) {}

    public record PeticionDeGeneracion(@NotNull Long plantillaId) {}

    // ==================================================================
    // CU-036 · plantillas
    // ==================================================================

    /** Los campos que una plantilla puede usar, para la ayuda de la pantalla. */
    @GetMapping("/api/contratos/plantillas/campos")
    public List<RespuestaCampo> campos() {
        return CampoDePlantilla.catalogo().stream().map(RespuestaCampo::de).toList();
    }

    @GetMapping("/api/contratos/plantillas")
    public List<RespuestaPlantilla> listar() {
        return plantillas.listar().stream().map(RespuestaPlantilla::de).toList();
    }

    @PostMapping(value = "/api/contratos/plantillas", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaPlantilla crear(@RequestParam String nombre, @RequestParam TipoContrato tipoContrato,
                                    @RequestParam MultipartFile archivo, HttpServletRequest http) {
        return RespuestaPlantilla.de(plantillas.crear(nombre, tipoContrato, contenidoDe(archivo),
                archivo.getOriginalFilename(), actor(http)));
    }

    @PostMapping(value = "/api/contratos/plantillas/{id}/versiones", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaPlantilla nuevaVersion(@PathVariable long id, @RequestParam MultipartFile archivo,
                                           HttpServletRequest http) {
        return RespuestaPlantilla.de(plantillas.nuevaVersion(PlantillaContratoId.de(id), contenidoDe(archivo),
                archivo.getOriginalFilename(), actor(http)));
    }

    @PostMapping("/api/contratos/plantillas/{id}/desactivacion")
    public RespuestaPlantilla desactivar(@PathVariable long id, HttpServletRequest http) {
        return RespuestaPlantilla.de(plantillas.desactivar(PlantillaContratoId.de(id), actor(http)));
    }

    @GetMapping("/api/contratos/plantillas/{id}/versiones")
    public List<RespuestaVersion> versiones(@PathVariable long id) {
        return plantillas.versiones(PlantillaContratoId.de(id)).stream().map(RespuestaVersion::de).toList();
    }

    @GetMapping("/api/contratos/plantillas/versiones/{versionId}/descargar")
    public ResponseEntity<byte[]> descargarVersion(@PathVariable long versionId) {
        VersionDePlantilla v = plantillas.version(versionId);
        return descargable(plantillas.contenidoDe(v), DOCX, v.archivo().nombreOriginal());
    }

    // ==================================================================
    // CU-034 · generar el documento del contrato
    // ==================================================================

    @GetMapping("/api/contratos/{id}/plantillas-disponibles")
    public List<RespuestaPlantillaDisponible> disponibles(@PathVariable long id) {
        return generar.plantillasPara(ContratoId.de(id)).stream().map(RespuestaPlantillaDisponible::de).toList();
    }

    @PostMapping("/api/contratos/{id}/documentos-generados")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaDocumentoGenerado generar(@PathVariable long id, @Valid @RequestBody PeticionDeGeneracion cuerpo,
                                              HttpServletRequest http) {
        DocumentoDeContrato d = generar.ejecutar(ContratoId.de(id), PlantillaContratoId.de(cuerpo.plantillaId()),
                actor(http));
        return respuesta(d);
    }

    @GetMapping("/api/contratos/{id}/documentos-generados")
    public List<RespuestaDocumentoGenerado> documentos(@PathVariable long id) {
        return generar.documentosDe(ContratoId.de(id)).stream().map(this::respuesta).toList();
    }

    RespuestaDocumentoGenerado respuesta(DocumentoDeContrato d) {
        var origen = generar.origenDe(d);
        return new RespuestaDocumentoGenerado(d.numero(),
                origen.map(o -> o.plantilla().nombre()).orElse(null),
                origen.map(o -> o.version().numero()).orElse(null),
                d.generadoEn(), d.vigente(), d.archivo().nombreOriginal());
    }

    static ResponseEntity<byte[]> descargable(byte[] contenido, MediaType tipo, String nombre) {
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre).build().toString())
                .body(contenido);
    }
}
