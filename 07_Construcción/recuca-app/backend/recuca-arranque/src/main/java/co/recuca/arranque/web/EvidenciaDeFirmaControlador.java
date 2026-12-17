package co.recuca.arranque.web;

import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.firma.aplicacion.casodeuso.ConsultarEvidenciaDeTrazabilidadDeUnaFirma;
import co.recuca.firma.dominio.EvidenciaDeFirma;
import co.recuca.firma.dominio.Firmante;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CU-124 · Consultar evidencia de trazabilidad de una firma.
 *
 * <p>Dos rutas por el mismo motivo que {@code EmpleadoControlador.miFicha}: la
 * de administrador recibe un identificador porque puede consultar cualquier
 * solicitud; la del firmante no lleva ninguno, porque sale de la sesión y no
 * hay parámetro que manipular para apuntar a otra cuenta (CU-124 FA-03).</p>
 */
@RestController
@RequestMapping("/api/firma")
public class EvidenciaDeFirmaControlador {

    private final ConsultarEvidenciaDeTrazabilidadDeUnaFirma consultar;
    private final AlmacenDeArchivos almacen;
    private final JdbcTemplate jdbc;

    public EvidenciaDeFirmaControlador(ConsultarEvidenciaDeTrazabilidadDeUnaFirma consultar,
                                       AlmacenDeArchivos almacen, JdbcTemplate jdbc) {
        this.consultar = consultar;
        this.almacen = almacen;
        this.jdbc = jdbc;
    }

    /**
     * {@code nombre}: nombres y apellidos del titular de la cuenta (DEC-212), para
     * que la evidencia diga quién firma y no «cuenta #3». Nulo en una cuenta sin ficha.
     */
    public record RespuestaFirmante(long cuentaId, String nombre, String estado, String identidad, Instant fechaFirma,
                                    String huellaDocumento, String motivoRechazo) {
        static RespuestaFirmante de(Firmante f, Map<Long, String> nombres) {
            EvidenciaDeFirma e = f.evidencia().orElse(null);
            return new RespuestaFirmante(f.cuentaId().valor(), nombres.get(f.cuentaId().valor()), f.estado().name(),
                    e == null ? null : e.identidad(), e == null ? null : e.fechaHora(),
                    e == null ? null : e.huellaDocumento(),
                    f.motivoRechazo().orElse(null));
        }
    }

    public record RespuestaSolicitudDeFirma(long id, String documentoTipo, long documentoId,
                                            String nombreDocumento, String estado, Instant enviadaEn,
                                            boolean tieneArchivoPropio, boolean tieneArchivoFirmado,
                                            List<RespuestaFirmante> firmantes) {
        static RespuestaSolicitudDeFirma de(SolicitudDeFirma s, Map<Long, String> nombres) {
            return new RespuestaSolicitudDeFirma(
                    s.id().map(SolicitudDeFirmaId::valor).orElseThrow(),
                    s.documentoTipo(), s.documentoId(), s.nombreDocumento().orElse(null), s.estado().name(),
                    s.enviadaEn(), s.archivo().isPresent(), s.archivoFirmado().isPresent(),
                    s.firmantes().stream().map(f -> RespuestaFirmante.de(f, nombres)).toList());
        }
    }

    /** CU-124 flujo principal · el administrador consulta cualquier solicitud. */
    @GetMapping("/solicitudes/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaSolicitudDeFirma porId(@PathVariable long id) {
        return conNombres(List.of(consultar.porId(SolicitudDeFirmaId.de(id)))).getFirst();
    }

    /**
     * Descarga una copia propia de Recuca, independiente de lo que OpenSign
     * conserve (DEC-188, DEC-206). {@code copia}:
     * <ul>
     *   <li>{@code firmada}: el PDF firmado (V29), si ya se guardó
     *       ({@code tieneArchivoFirmado}).</li>
     *   <li>{@code original}: el documento tal como se envió a firma (V17).</li>
     *   <li>sin parámetro: la firmada si existe; si no, la original.</li>
     * </ul>
     * 404 si la copia pedida no existe.
     */
    @GetMapping("/solicitudes/{id}/descargar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<byte[]> descargar(@PathVariable long id,
                                            @RequestParam(required = false) String copia) {
        SolicitudDeFirma solicitud = consultar.porId(SolicitudDeFirmaId.de(id));
        ArchivoAlmacenado archivo = switch (copia == null ? "" : copia) {
            case "firmada" -> solicitud.archivoFirmado().orElseThrow(() -> new RecursoNoEncontrado(
                    "Esta solicitud todavía no tiene guardada la copia del documento firmado."));
            case "original" -> solicitud.archivo().orElseThrow(() -> new RecursoNoEncontrado(
                    "Esta solicitud no tiene una copia propia del documento enviado."));
            case "" -> solicitud.archivoFirmado().or(solicitud::archivo).orElseThrow(() ->
                    new RecursoNoEncontrado("Esta solicitud no tiene una copia propia del documento guardada."));
            default -> throw new ReglaDeNegocioViolada("COPIA_INVALIDA",
                    "La copia debe ser «firmada» u «original».");
        };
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

    /** Panel del administrador: solicitudes todavía {@code PENDIENTE_DE_FIRMA}. */
    @GetMapping("/solicitudes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaSolicitudDeFirma> enCurso() {
        return conNombres(consultar.enCurso());
    }

    /**
     * Trazabilidad completa del administrador: todas las solicitudes, sin
     * importar el estado. Antes de este endpoint, una solicitud dejaba de
     * verse en cualquier lado en cuanto el sondeo la marcaba {@code FIRMADO}
     * (desaparecía de {@link #enCurso}) y solo quedaba alcanzable
     * conociendo su id de memoria.
     */
    @GetMapping("/solicitudes/todas")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaSolicitudDeFirma> todas() {
        return conNombres(consultar.todas());
    }

    /**
     * Trazabilidad por cuenta, para el administrador: lo que una cuenta
     * cualquiera firmó o debe firmar. Mismo dato que {@link #misFirmas}, pero
     * sin el límite «solo la propia» — a diferencia de esa ruta, esta sí
     * recibe el identificador, porque quien pregunta no es el titular. La usa
     * la ficha del empleado (`FirmasDelEmpleado`), que ya resuelve el
     * {@code cuentaAccesoId} del empleado con {@code Cuentas.porEmpleado}.
     */
    @GetMapping("/solicitudes/firmante/{cuentaId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaSolicitudDeFirma> porFirmante(@PathVariable long cuentaId) {
        return conNombres(consultar.porFirmante(CuentaAccesoId.de(cuentaId)));
    }

    /**
     * CU-124 FA-03 · lo que a la cuenta de la sesión le corresponde firmar o ya
     * firmó. <b>Sin identificador en la ruta</b>, mismo motivo que
     * {@code EmpleadoControlador.miFicha}: no hay petición manipulable que
     * apunte a otra cuenta porque esa petición no existe.
     */
    @GetMapping("/mis-firmas")
    public List<RespuestaSolicitudDeFirma> misFirmas(HttpServletRequest http) {
        return conNombres(consultar.porFirmante(cuentaDeLaSesion(http)));
    }

    private List<RespuestaSolicitudDeFirma> conNombres(List<SolicitudDeFirma> solicitudes) {
        Set<Long> cuentas = solicitudes.stream().flatMap(s -> s.firmantes().stream())
                .map(f -> f.cuentaId().valor()).collect(Collectors.toSet());
        Map<Long, String> nombres = new HashMap<>();
        if (!cuentas.isEmpty()) {
            jdbc.query("SELECT ca.id, e.nombres || ' ' || e.apellidos AS nombre FROM seguridad.cuenta_acceso ca "
                            + "JOIN empleados.empleado e ON e.id = ca.empleado_id WHERE ca.id = ANY (?)",
                    fila -> { nombres.put(fila.getLong("id"), fila.getString("nombre")); },
                    (Object) cuentas.toArray(Long[]::new));
        }
        return solicitudes.stream().map(s -> RespuestaSolicitudDeFirma.de(s, nombres)).toList();
    }

    private static CuentaAccesoId cuentaDeLaSesion(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return cuenta.id().orElseThrow();
    }
}
