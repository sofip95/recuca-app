package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.documental.aplicacion.casodeuso.CargarDocumentoSolicitado;
import co.recuca.documental.aplicacion.casodeuso.GenerarSolicitudDeCargaDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.IniciarSolicitudDeCargaDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.ResolverSolicitudDeCarga;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.SolicitudDeCargaId;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.Rol;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;

/**
 * CU-022 a CU-025 · el ciclo de vida de las solicitudes de carga de
 * documento. Mismo patrón que {@code SolicitudControlador} de M02: dos rutas
 * de creación (administrador / propia) en vez de una con un indicador,
 * aprobar/rechazar como {@code POST} sobre un subrecurso, sin {@code DELETE}
 * (RN-19).
 *
 * <p>Añade una ruta que M02 no tiene: {@code POST /{id}/carga} (CU-023), la
 * única multipart del grupo, porque atender la solicitud es subir el
 * archivo. Vive aquí y no en {@code DocumentoEmpleadoControlador} porque la
 * jerarquía REST de «qué le pasa a esta solicitud» pesa más que la
 * coincidencia técnica de que las dos rutas son multipart.</p>
 */
@RestController
@RequestMapping("/api/documental/solicitudes-de-carga")
public class SolicitudDeCargaControlador {

    private final GenerarSolicitudDeCargaDeDocumento generar;
    private final IniciarSolicitudDeCargaDeDocumento iniciar;
    private final ResolverSolicitudDeCarga resolver;
    private final CargarDocumentoSolicitado cargar;

    public SolicitudDeCargaControlador(GenerarSolicitudDeCargaDeDocumento generar,
                                       IniciarSolicitudDeCargaDeDocumento iniciar,
                                       ResolverSolicitudDeCarga resolver,
                                       CargarDocumentoSolicitado cargar) {
        this.generar = generar;
        this.iniciar = iniciar;
        this.resolver = resolver;
        this.cargar = cargar;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = cuentaDe(http);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    private static CuentaAcceso cuentaDe(HttpServletRequest http) {
        return (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
    }

    /** El empleado sale de la sesión, no del cuerpo (DEC-089). */
    private static EmpleadoId empleadoDeLaSesion(HttpServletRequest http) {
        CuentaAcceso cuenta = cuentaDe(http);
        return cuenta.empleadoId().orElseThrow(() -> new ReglaDeNegocioViolada(
                "CUENTA_SIN_EMPLEADO",
                "La cuenta administradora de respaldo no está asociada a ningún empleado y no "
                + "tiene ficha propia sobre la que solicitar la carga de un documento (RF-USR-16, DEC-025)."));
    }

    public record SolicitudDto(long id, long empleadoId, Long tipoDocumentoId, String nombreDocumento, String origen,
                               String estado, String observacion, String motivoEmpleado, String motivoResolucion,
                               Instant creadaEn, Instant resueltaEn, Instant atendidaEn) {
        static SolicitudDto de(SolicitudDeCargaDeDocumento s) {
            return new SolicitudDto(
                    s.id().orElseThrow().valor(), s.empleadoId().valor(),
                    s.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null), s.nombreDocumento().orElse(null),
                    s.origen().name(), s.estado().name(), s.observacion().orElse(null),
                    s.motivoEmpleado().orElse(null), s.motivoResolucion().orElse(null),
                    s.creadaEn(), s.resueltaEn().orElse(null), s.atendidaEn().orElse(null));
        }
    }

    /** {@code tipoDocumentoId} nulo pide «Otro»: entonces {@code nombreDocumento} es obligatorio (CU-022 FA-04, V23). */
    public record PeticionDelAdministrador(@NotNull Long empleadoId, Long tipoDocumentoId, String nombreDocumento,
                                           String observacion) {}

    /** {@code tipoDocumentoId} nulo pide «Otro»: entonces {@code nombreDocumento} es obligatorio (CU-024 FA-04, V23). */
    public record PeticionDelEmpleado(Long tipoDocumentoId, String nombreDocumento, @NotBlank String motivo) {}

    public record PeticionDeRechazo(@NotBlank String motivo) {}

    // ==================================================================
    // CU-022 · el administrador habilita
    // ==================================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitudDto generarParaEmpleado(@Valid @RequestBody PeticionDelAdministrador cuerpo,
                                            HttpServletRequest http) {
        TipoDocumentoId tipoDocumentoId = cuerpo.tipoDocumentoId() == null ? null
                : TipoDocumentoId.de(cuerpo.tipoDocumentoId());
        return SolicitudDto.de(generar.ejecutar(EmpleadoId.de(cuerpo.empleadoId()), tipoDocumentoId,
                cuerpo.nombreDocumento(), cuerpo.observacion(), actor(http)));
    }

    // ==================================================================
    // CU-024 · el empleado pide
    // ==================================================================

    @PostMapping("/propias")
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitudDto iniciarPropia(@Valid @RequestBody PeticionDelEmpleado cuerpo, HttpServletRequest http) {
        TipoDocumentoId tipoDocumentoId = cuerpo.tipoDocumentoId() == null ? null
                : TipoDocumentoId.de(cuerpo.tipoDocumentoId());
        return SolicitudDto.de(iniciar.ejecutar(empleadoDeLaSesion(http), tipoDocumentoId,
                cuerpo.nombreDocumento(), cuerpo.motivo(), actor(http)));
    }

    /**
     * CU-023 paso 1 · «desde su perfil»: sin M14 todavía, es la única vía por
     * la que el empleado descubre una solicitud pendiente de atender.
     */
    @GetMapping("/propias")
    public java.util.List<SolicitudDto> propias(HttpServletRequest http) {
        return cargar.misSolicitudes(empleadoDeLaSesion(http)).stream().map(SolicitudDto::de).toList();
    }

    // ==================================================================
    // CU-025 · el administrador resuelve
    // ==================================================================

    @GetMapping("/pendientes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public java.util.List<SolicitudDto> pendientes() {
        return resolver.pendientes().stream().map(SolicitudDto::de).toList();
    }

    /**
     * Sin {@code @PreAuthorize} de clase: la necesitan dos actores distintos.
     * El administrador consulta cualquiera (CU-025 paso 1); el empleado, solo
     * la suya (CU-023 pasos 1 y 2, para ver el tipo y la observación antes de
     * cargar). Ninguno de los dos puede leer la de otro empleado.
     */
    @GetMapping("/{id}")
    public SolicitudDto consultar(@PathVariable long id, HttpServletRequest http) {
        SolicitudDeCargaDeDocumento solicitud = resolver.consultar(SolicitudDeCargaId.de(id));
        exigirAdminOTitular(solicitud, http);
        return SolicitudDto.de(solicitud);
    }

    @PostMapping("/{id}/aprobacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitudDto aprobar(@PathVariable long id, HttpServletRequest http) {
        return SolicitudDto.de(resolver.aprobar(SolicitudDeCargaId.de(id), actor(http)));
    }

    @PostMapping("/{id}/rechazo")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitudDto rechazar(@PathVariable long id, @Valid @RequestBody PeticionDeRechazo cuerpo,
                                 HttpServletRequest http) {
        return SolicitudDto.de(resolver.rechazar(SolicitudDeCargaId.de(id), cuerpo.motivo(), actor(http)));
    }

    // ==================================================================
    // CU-023 · el empleado atiende la solicitud cargando el archivo
    // ==================================================================

    /**
     * Sin campo «tipoDocumentoId» ni «formato»: el tipo lo fija la solicitud
     * (FE-03, ver el razonamiento en {@link CargarDocumentoSolicitado}) y el
     * formato se detecta por el contenido (Arquitectura.md §6).
     */
    @PostMapping(value = "/{id}/carga", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentoEmpleadoControlador.RespuestaDocumento cargarDocumento(@PathVariable long id,
                                                                           @RequestParam MultipartFile archivo,
                                                                           HttpServletRequest http) {
        SolicitudDeCargaId solicitudId = SolicitudDeCargaId.de(id);
        // 403, no el 409 que el caso de uso también comprueba por su cuenta:
        // la pertenencia de la solicitud es un control de acceso, no una
        // regla de negocio, y se resuelve en el borde antes de tocar nada.
        exigirTitular(resolver.consultar(solicitudId), http);

        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", e);
        }
        CargarDocumentoSolicitado.Resultado r = cargar.ejecutar(empleadoDeLaSesion(http),
                solicitudId, archivo.getOriginalFilename(), contenido, actor(http));
        return DocumentoEmpleadoControlador.RespuestaDocumento.de(r.documento(), r.version());
    }

    /**
     * CU-023: solo el titular carga su propio documento, nunca el
     * administrador en su nombre (a diferencia de {@link #consultar}, que sí
     * admite al administrador).
     */
    private static void exigirTitular(SolicitudDeCargaDeDocumento solicitud, HttpServletRequest http) {
        CuentaAcceso cuenta = cuentaDe(http);
        boolean esTitular = cuenta.empleadoId().map(id -> id.equals(solicitud.empleadoId())).orElse(false);
        if (!esTitular) {
            throw new AccessDeniedException("No autorizado para cargar el documento de esta solicitud.");
        }
    }

    /**
     * CU-023 FE-01 y la protección contra leer la solicitud de otro empleado:
     * un 403 sin más detalle, no un 404 —404 revelaría que el identificador
     * pertenece a alguien—, y no distingue "de otro empleado" de "no eres
     * administrador": las dos son la misma respuesta para quien pregunta.
     */
    private static void exigirAdminOTitular(SolicitudDeCargaDeDocumento solicitud, HttpServletRequest http) {
        CuentaAcceso cuenta = cuentaDe(http);
        if (cuenta.rol() == Rol.ADMINISTRADOR) {
            return;
        }
        boolean esTitular = cuenta.empleadoId().map(id -> id.equals(solicitud.empleadoId())).orElse(false);
        if (!esTitular) {
            throw new AccessDeniedException("No autorizado para consultar esta solicitud.");
        }
    }
}
