package co.recuca.arranque.web;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.documental.aplicacion.casodeuso.CargarDocumentoDeEmpleado;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.firma.aplicacion.casodeuso.EnviarDocumentoAFirma;
import co.recuca.firma.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * CU-122 · solo administrador. Punto de entrada genérico/manual de este
 * incremento: CU-034/035/036 (M04, el flujo real de contratos) no existen en
 * código todavía (DEC-097), así que esta es, por ahora, la única vía para
 * ejercitar el envío a firma — el administrador sube el documento y elige los
 * firmantes a mano, en vez de que lo dispare automáticamente otro módulo.
 */
@RestController
@RequestMapping("/api/firma")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class EnvioAFirmaControlador {

    private final EnviarDocumentoAFirma enviar;
    private final CargarDocumentoDeEmpleado cargarDocumento;

    public EnvioAFirmaControlador(EnviarDocumentoAFirma enviar, CargarDocumentoDeEmpleado cargarDocumento) {
        this.enviar = enviar;
        this.cargarDocumento = cargarDocumento;
    }

    public record RespuestaSolicitudDeFirma(long id, String documentoTipo, long documentoId,
                                            String nombreDocumento, String estado, List<Long> firmantes) {
        static RespuestaSolicitudDeFirma de(SolicitudDeFirma s) {
            return new RespuestaSolicitudDeFirma(
                    s.id().map(SolicitudDeFirmaId::valor).orElseThrow(),
                    s.documentoTipo(), s.documentoId(), s.nombreDocumento().orElse(null), s.estado().name(),
                    s.firmantes().stream().map(f -> f.cuentaId().valor()).toList());
        }
    }

    /**
     * Tres formas de referenciar el documento, resueltas aquí porque orquestan
     * más de un módulo (`recuca-arranque` es el único punto permitido de
     * depender de `recuca-firma` y `recuca-documental` a la vez,
     * Arquitectura.md §3):
     *
     * <ul>
     *   <li><b>{@code tipoDocumentoId}</b> (cualquier tipo del catálogo de M03,
     *       con {@code empleadoId}): el archivo se guarda primero como un
     *       documento real del empleado (CU-021, mismo mecanismo de «Cargar
     *       documento» — por eso aparece después en su ficha) y
     *       {@code documentoTipo} queda en {@code DOCUMENTO_EMPLEADO}.</li>
     *   <li><b>{@code documentoTipo=CONTRATO}</b>: {@code documentoId} debe ser
     *       el identificador de un contrato real del empleado (elegido en
     *       pantalla); no se guarda archivo aparte en M03 — M04 no tiene dónde.</li>
     *   <li><b>Ninguno de los anteriores</b>: {@code AD_HOC}, el punto de
     *       entrada manual mientras CU-034/035/036 no existan (DEC-097); sin
     *       tipo de catálogo que referenciar.</li>
     * </ul>
     *
     * <p>En los tres casos, el archivo queda guardado como copia propia de
     * Recuca dentro de la propia solicitud de firma (V17) — eso no depende de
     * cuál de las tres rutas se tome.</p>
     */
    @PostMapping(value = "/solicitudes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaSolicitudDeFirma enviar(@RequestParam MultipartFile archivo,
                                            @RequestParam(defaultValue = "AD_HOC") String documentoTipo,
                                            @RequestParam(required = false) Long documentoId,
                                            @RequestParam(required = false) Long tipoDocumentoId,
                                            @RequestParam(required = false) Long empleadoId,
                                            @RequestParam(required = false) String nombreDocumento,
                                            @RequestParam List<Long> firmantes,
                                            @RequestParam(defaultValue = "false") boolean ordenSecuencial,
                                            HttpServletRequest http) {
        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", e);
        }

        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        ActorDeLaOperacion actor = ActorDeLaOperacion.de(
                cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());

        String tipoResuelto;
        long documentoIdResuelto;
        if (tipoDocumentoId != null) {
            if (empleadoId == null) {
                throw new ReglaDeNegocioViolada("EMPLEADO_REQUERIDO",
                        "Indique de qué empleado es este documento, para guardarlo en su ficha.");
            }
            co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion actorDocumental =
                    co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion.de(
                            cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
            String nombreParaElCatalogo = nombreDocumento != null && !nombreDocumento.isBlank()
                    ? nombreDocumento : archivo.getOriginalFilename();
            CargarDocumentoDeEmpleado.Resultado r = cargarDocumento.ejecutar(
                    EmpleadoId.de(empleadoId), TipoDocumentoId.de(tipoDocumentoId), nombreParaElCatalogo,
                    false, null, archivo.getOriginalFilename(), contenido, actorDocumental);
            tipoResuelto = "DOCUMENTO_EMPLEADO";
            documentoIdResuelto = r.documento().id().orElseThrow().valor();
        } else if ("CONTRATO".equals(documentoTipo)) {
            if (documentoId == null) {
                throw new ReglaDeNegocioViolada("CONTRATO_REQUERIDO",
                        "Seleccione a qué contrato del empleado corresponde este documento.");
            }
            tipoResuelto = "CONTRATO";
            documentoIdResuelto = documentoId;
        } else {
            // AD_HOC no tiene tabla propia que lo respalde (DEC-097:
            // CU-034/035/036 no existen todavía): sin un documentoId real que
            // referenciar, se usa un valor siempre positivo y suficientemente
            // único para un punto de entrada manual/de demostración.
            tipoResuelto = "AD_HOC";
            documentoIdResuelto = documentoId != null ? documentoId : System.currentTimeMillis();
        }

        EnviarDocumentoAFirma.Peticion peticion = new EnviarDocumentoAFirma.Peticion(
                tipoResuelto,
                documentoIdResuelto,
                contenido,
                archivo.getOriginalFilename(),
                nombreDocumento,
                firmantes.stream().map(CuentaAccesoId::de).toList(),
                ordenSecuencial);

        SolicitudDeFirma solicitud = enviar.ejecutar(peticion, actor);
        return RespuestaSolicitudDeFirma.de(solicitud);
    }
}
