package co.recuca.arranque.web;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.ErrorDeDominio;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.documental.aplicacion.casodeuso.SolicitudDeCargaEnCurso;
import co.recuca.empleados.aplicacion.casodeuso.EmpleadoEnElHistorico;
import co.recuca.empleados.aplicacion.casodeuso.SolicitudEnCurso;
import co.recuca.firma.aplicacion.puerto.ProveedorDeFirmaDigital;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.error.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;


/**
 * Traduce los errores de dominio a respuestas HTTP, en un solo lugar.
 *
 * <p>Usa {@code ProblemDetail} (RFC 9457) en vez de un formato propio: es lo que
 * Spring genera por defecto para los errores que no se capturan, de modo que
 * toda la API responde igual y el frontend necesita un solo manejador.</p>
 *
 * <p><b>Regla que atraviesa este archivo:</b> el cuerpo de la respuesta contiene
 * lo que el usuario necesita para corregir, y nada más. Los detalles que solo
 * sirven a quien ataca —cuándo termina un bloqueo, si un correo existe— van a la
 * traza del servidor, no al cliente.</p>
 */
@RestControllerAdvice
public class ManejadorDeErrores extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ManejadorDeErrores.class);

    private final Auditor auditor;

    public ManejadorDeErrores(Auditor auditor) {
        this.auditor = auditor;
    }

    /**
     * Acceso denegado por rol o por autorización de método (Anexo H, grupo
     * «Accesos denegados»).
     *
     * <p>Es el único manejador de este archivo que <b>escribe</b> algo: un intento
     * de acceder a lo que no corresponde es un hecho auditable por sí mismo
     * (RN-07), y sin este asiento la bitácora solo contendría lo que sí se
     * permitió, que es la mitad menos interesante.</p>
     *
     * <p>Al cliente se le devuelve 403 sin detalle de qué le faltaba: enumerar los
     * permisos que no se tienen es una forma de describir el mapa del sistema a
     * quien lo está tanteando.</p>
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail accesoDenegado(AccessDeniedException e, HttpServletRequest http) {
        log.warn("Acceso no autorizado rechazado en {}", http.getRequestURI());

        // QUIÉN lo intentó es el sentido entero de auditar un acceso denegado. La
        // ruta llega siempre autenticada, de modo que FiltroDeSesion ya dejó la
        // cuenta en la petición; un asiento que dijera «alguien intentó algo» no
        // serviría para nada, y además permitiría a un empleado inflar la tabla
        // particionada golpeando en bucle un endpoint de administrador sin dejar
        // rastro de su identidad.
        Object atributo = http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        CuentaAcceso cuenta = atributo instanceof CuentaAcceso c ? c : null;

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.ACCESO_NO_AUTORIZADO_RECHAZADO,
                ResultadoDeLaAccion.FALLIDO,
                "peticion_http",
                null,
                cuenta == null ? null : cuenta.id().orElse(null),
                cuenta == null ? null : cuenta.rol().name(),
                cuenta != null && cuenta.esDeRespaldo(),
                cuenta == null ? null : cuenta.empleadoId().orElse(null),
                null, null,          // jamás credenciales, ni siquiera aquí
                "Autorización denegada en " + http.getMethod() + " " + http.getRequestURI(),
                OrigenDelCambio.SISTEMA,
                http.getRemoteAddr()));
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
        p.setTitle(HttpStatus.FORBIDDEN.getReasonPhrase());
        p.setDetail("No tiene autorización para realizar esta operación.");
        p.setProperty("codigo", "ACCESO_NO_AUTORIZADO");
        return p;
    }

    @ExceptionHandler(CredencialesInvalidas.class)
    public ProblemDetail credencialesInvalidas(CredencialesInvalidas e) {
        return detalle(HttpStatus.UNAUTHORIZED, e);
    }

    @ExceptionHandler(CuentaBloqueada.class)
    public ProblemDetail cuentaBloqueada(CuentaBloqueada e) {
        // El instante de desbloqueo se registra pero NO se devuelve.
        log.warn("Cuenta bloqueada hasta {}", e.hasta());
        return detalle(HttpStatus.LOCKED, e);
    }

    @ExceptionHandler(CuentaDeshabilitada.class)
    public ProblemDetail cuentaDeshabilitada(CuentaDeshabilitada e) {
        return detalle(HttpStatus.FORBIDDEN, e);
    }

    @ExceptionHandler(CredencialInicialCaducada.class)
    public ProblemDetail credencialCaducada(CredencialInicialCaducada e) {
        return detalle(HttpStatus.FORBIDDEN, e);
    }

    @ExceptionHandler(SesionInvalida.class)
    public ProblemDetail sesionInvalida(SesionInvalida e) {
        return detalle(HttpStatus.UNAUTHORIZED, e);
    }

    @ExceptionHandler(OperacionNoPermitidaEnSesionRestringida.class)
    public ProblemDetail sesionRestringida(OperacionNoPermitidaEnSesionRestringida e) {
        return detalle(HttpStatus.FORBIDDEN, e);
    }

    @ExceptionHandler(ContrasenaNoCumplePolitica.class)
    public ProblemDetail politica(ContrasenaNoCumplePolitica e) {
        ProblemDetail p = detalle(HttpStatus.UNPROCESSABLE_ENTITY, e);
        // Aquí sí se detalla: son las reglas que el usuario debe cumplir y
        // ocultarlas solo lograría que no pudiera elegir una contraseña válida.
        p.setProperty("incumplimientos", e.incumplimientos());
        return p;
    }

    @ExceptionHandler(RecursoNoEncontrado.class)
    public ProblemDetail noEncontrado(RecursoNoEncontrado e) {
        return detalle(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(ReglaDeNegocioViolada.class)
    public ProblemDetail regla(ReglaDeNegocioViolada e) {
        return detalle(HttpStatus.CONFLICT, e);
    }

    /**
     * CU-077 FE-01 y CU-082 · el quiz o el examen tienen preguntas sin
     * responder: 409 con la lista, para que la pantalla las señale.
     */
    @ExceptionHandler(co.recuca.capacitaciones.dominio.Cuestionario.PreguntasSinResponder.class)
    public ProblemDetail preguntasSinResponder(co.recuca.capacitaciones.dominio.Cuestionario.PreguntasSinResponder e) {
        ProblemDetail p = detalle(HttpStatus.CONFLICT, e);
        p.setProperty("preguntas", e.preguntas());
        return p;
    }

    /**
     * CU-007 FA-02 · la cédula corresponde a alguien que ya estuvo vinculado.
     *
     * <p>Es 409 como cualquier otro conflicto, pero <b>lleva el identificador del
     * empleado</b>, y esa es la diferencia entera: FA-02 no dice «rechaza» sino
     * «ofrece registrar su reingreso». Sin el identificador, la interfaz sabría
     * que la cédula existe y no tendría a dónde llevar al administrador, de modo
     * que el flujo alternativo quedaría escrito en la especificación y no
     * implementado.</p>
     *
     * <p>Es el único sitio de este archivo donde se devuelve un identificador de
     * otra entidad, y se admite porque quien pregunta ya es administrador y acaba
     * de teclear esa misma cédula: no se le revela nada que no tuviera.</p>
     */
    @ExceptionHandler(EmpleadoEnElHistorico.class)
    public ProblemDetail empleadoEnElHistorico(EmpleadoEnElHistorico e) {
        ProblemDetail p = detalle(HttpStatus.CONFLICT, e);
        p.setProperty("empleadoId", e.empleadoId().valor());
        p.setProperty("accionSugerida", "REGISTRAR_REINGRESO");
        return p;
    }

    /**
     * CU-011 FE-01 y CU-012 FE-01 · ya hay una solicitud en curso sobre esos
     * campos.
     *
     * <p>Mismo patrón que el anterior y por la misma razón: los dos flujos de
     * excepción dicen «informa y ofrece consultarla», y ofrecerla exige decir
     * cuál. Van también los campos en conflicto, porque si de cinco solo choca
     * uno, quien lo pidió necesita saber cuál para reintentarlo con los otros
     * cuatro.</p>
     *
     * <p>No se revela nada indebido: quien recibe esto es el administrador que
     * acaba de pedirlo, o el propio empleado sobre solicitudes suyas.</p>
     */
    @ExceptionHandler(SolicitudEnCurso.class)
    public ProblemDetail solicitudEnCurso(SolicitudEnCurso e) {
        ProblemDetail p = detalle(HttpStatus.CONFLICT, e);
        p.setProperty("solicitudId", e.solicitudId().valor());
        p.setProperty("estadoDeLaSolicitud", e.estado().name());
        p.setProperty("camposEnConflicto", e.camposEnConflicto());
        p.setProperty("accionSugerida", "CONSULTAR_SOLICITUD");
        return p;
    }

    /** CU-022 FE-01, CU-024 FE-01 · el equivalente de {@link SolicitudEnCurso} en M03. */
    @ExceptionHandler(SolicitudDeCargaEnCurso.class)
    public ProblemDetail solicitudDeCargaEnCurso(SolicitudDeCargaEnCurso e) {
        ProblemDetail p = detalle(HttpStatus.CONFLICT, e);
        p.setProperty("solicitudId", e.solicitudId().valor());
        p.setProperty("estadoDeLaSolicitud", e.estado().name());
        p.setProperty("tipoDocumentoId", e.tipoDocumentoId().valor());
        p.setProperty("accionSugerida", "CONSULTAR_SOLICITUD");
        return p;
    }

    /**
     * Una restricción de la base rechazó la escritura.
     *
     * <p>No es un error del sistema sino una regla de negocio que se incumplió, y
     * por eso responde 409 y no 500. Las reglas viven en la base (DEC-050), de
     * modo que este manejador es el punto donde vuelven a ser un mensaje para una
     * persona: {@link TraduccionDeRestricciones} convierte el nombre de la
     * restricción en el texto del flujo de excepción que la exige.</p>
     *
     * <p>Cuando la restricción no está en el mapa se responde igualmente 409 con
     * un texto genérico. Devolver 500 sería mentir: la operación se rechazó
     * porque violaba una regla, no porque el sistema fallara. El nombre sí queda
     * en la traza, que es donde sirve para añadirlo al mapa.</p>
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridad(DataIntegrityViolationException e) {
        String restriccion = TraduccionDeRestricciones.nombreDeLaRestriccion(e).orElse(null);
        String mensaje = TraduccionDeRestricciones.mensajePara(restriccion).orElse(null);
        boolean mensajeTraducido = mensaje != null;

        if (mensaje == null) {
            log.warn("Restricción de la base sin traducción: {}", restriccion, e);
            mensaje = "La operación viola una regla de integridad de los datos y no se aplicó.";
        } else {
            // Sin traza completa: es un rechazo esperado, no una anomalía.
            log.info("Rechazo por la restricción {}", restriccion);
        }

        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        p.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        p.setDetail(mensaje);
        p.setProperty("codigo", "REGLA_DE_INTEGRIDAD");
        // El nombre de la restricción viaja SOLO si está traducido, que es cuando
        // sirve para que el frontend señale el campo. En la rama genérica no: ahí
        // sería un identificador interno del esquema —una tabla, una columna, una
        // invariante— entregado a quien está tanteando, y contradiría el
        // «server.error.include-message: never» que existe por esa misma razón.
        if (mensajeTraducido) {
            p.setProperty("restriccion", restriccion);
        }
        return p;
    }

    /**
     * CU-122 FE-03 · el proveedor de firma (OpenSign) no recibió el
     * documento: no se pudo contactar, o respondió con error.
     *
     * <p>No es «Error no controlado»: {@code EnviarDocumentoAFirma} ya
     * previó este caso, persistió una solicitud {@code FALLIDA} con el
     * detalle completo para la bitácora, y relanzó la excepción solo para
     * que la petición HTTP no responda 201 sobre algo que no se envió. Sin
     * este manejador caía en el genérico de abajo, que registra el mismo
     * «Error no controlado» que un fallo real del sistema y le devuelve al
     * administrador un mensaje que no dice nada sobre qué pasó ni qué
     * intentar — contradice la misma regla que motiva el manejador de
     * {@link DataIntegrityViolationException} dos métodos más abajo.</p>
     *
     * <p>502, no 500: Recuca actuó correctamente; quien falló fue el
     * servicio del que depende. El mensaje de la excepción (que incluye la
     * URL interna del proveedor) se queda en la traza del servidor, nunca en
     * la respuesta — mismo criterio que el resto de este archivo.</p>
     */
    @ExceptionHandler(ProveedorDeFirmaDigital.FalloDelProveedor.class)
    public ProblemDetail proveedorDeFirmaCaido(ProveedorDeFirmaDigital.FalloDelProveedor e) {
        log.warn("El proveedor de firma (OpenSign) no recibió el documento (CU-122 FE-03)", e);
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.BAD_GATEWAY);
        p.setTitle(HttpStatus.BAD_GATEWAY.getReasonPhrase());
        p.setDetail("No se pudo enviar el documento al proveedor de firma. Puede deberse a que el "
                + "servicio está caído o no responde; intente de nuevo en unos minutos. Si persiste, "
                + "comuníquese con el administrador del sistema.");
        p.setProperty("codigo", "PROVEEDOR_DE_FIRMA_NO_DISPONIBLE");
        return p;
    }

    /**
     * CU-034 FE-03 · Gotenberg no convirtió el contrato a PDF (DEC-202). Nada
     * se guardó; se puede reintentar. 502 por lo mismo que el proveedor de
     * firma: el fallo es de un servicio del que dependemos, no del pedido.
     */
    @ExceptionHandler(co.recuca.contratos.aplicacion.puerto.ConversorAPdf.FalloDeConversion.class)
    public ProblemDetail conversorAPdfCaido(co.recuca.contratos.aplicacion.puerto.ConversorAPdf.FalloDeConversion e) {
        log.warn("No se pudo convertir el contrato a PDF (CU-034 FE-03)", e);
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.BAD_GATEWAY);
        p.setTitle(HttpStatus.BAD_GATEWAY.getReasonPhrase());
        p.setDetail("No se pudo convertir el contrato a PDF: el servicio de conversión está caído o no "
                + "responde. No se guardó nada; intente de nuevo en unos minutos.");
        p.setProperty("codigo", "CONVERSION_A_PDF_NO_DISPONIBLE");
        return p;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail inesperado(Exception e) {
        // Se registra completo en el servidor; al cliente solo le llega que algo
        // falló. Un stack trace en la respuesta describe la versión de cada
        // biblioteca y la estructura interna a quien esté buscando por dónde entrar.
        log.error("Error no controlado", e);
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        p.setTitle("Error interno");
        p.setDetail("Ocurrió un error inesperado. Si persiste, comuníquese con el administrador.");
        p.setProperty("codigo", "ERROR_INTERNO");
        return p;
    }

    /**
     * Los errores que genera Spring traen el detalle en inglés, y la pantalla
     * muestra el detalle tal como llega (DEC-214).
     */
    @Override
    protected ResponseEntity<Object> createResponseEntity(Object cuerpo, HttpHeaders cabeceras,
                                                          HttpStatusCode estado, WebRequest peticion) {
        if (cuerpo instanceof ProblemDetail p) {
            p.setDetail(switch (estado.value()) {
                case 404 -> "Lo que busca no existe.";
                case 413 -> "El archivo supera el tamaño máximo permitido, que es de 10 MB.";
                case 415 -> "El formato enviado no está admitido.";
                default -> estado.is4xxClientError()
                        ? "Hay datos incompletos o con un formato no válido. Revíselos e intente de nuevo."
                        : "Ocurrió un error inesperado. Si persiste, comuníquese con el administrador.";
            });
        }
        return super.createResponseEntity(cuerpo, cabeceras, estado, peticion);
    }

    private ProblemDetail detalle(HttpStatus estado, ErrorDeDominio e) {
        ProblemDetail p = ProblemDetail.forStatus(estado);
        p.setTitle(estado.getReasonPhrase());
        p.setDetail(e.getMessage());
        p.setProperty("codigo", e.codigo());
        return p;
    }
}
