package co.recuca.arranque.adaptador;

import co.recuca.firma.aplicacion.puerto.ProveedorDeFirmaDigital;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador de {@link ProveedorDeFirmaDigital} contra la API Parse REST de
 * una instancia autoalojada de OpenSign™ (opensignlabs.com, AGPL-3,
 * autoalojado — no la nube de OpenSign).
 *
 * <h2>Por qué una cuenta de servicio y no la Master Key sola</h2>
 *
 * <p>Las funciones de nube que este adaptador necesita invocar
 * ({@code savecontact}, {@code createdocumentfromapp}) leen {@code
 * request.user} y rechazan la llamada si no hay un token de sesión válido
 * (verificado leyendo el código fuente del contenedor de prueba,
 * {@code /usr/src/app/cloud/parsefunction/savecontact.js} y {@code
 * createDocumentFromApp.js}): la Master Key por sí sola no basta. El
 * adaptador inicia sesión con una cuenta de servicio configurada
 * ({@code RECUCA_OPENSIGN_CORREO}/{@code RECUCA_OPENSIGN_CLAVE}) y cachea el
 * token de sesión, renovándolo si una llamada lo reporta inválido. Esto
 * también evita la Master Key como credencial por defecto: la cuenta de
 * servicio solo puede tocar lo que su propio ACL permite, igual que
 * cualquier otro remitente real de la aplicación.</p>
 *
 * <h2>Lo que queda por confirmar con una prueba en vivo (ver plan, sección J)</h2>
 *
 * <p>El payload exacto de {@code createdocumentfromapp} —en particular la
 * posición de los campos de firma en {@code Placeholders[].placeHolder}— se
 * reconstruyó a partir de un documento ya firmado, inspeccionado por la API
 * tras una firma real hecha desde la interfaz de OpenSign, no desde una
 * llamada de prueba a este mismo método. La primera vez que este adaptador
 * llame a {@code createdocumentfromapp} en serio hay que confirmar que
 * acepta el payload tal cual.</p>
 */
@Component
public class ProveedorDeFirmaDigitalOpenSign implements ProveedorDeFirmaDigital {

    private static final Logger log = LoggerFactory.getLogger(ProveedorDeFirmaDigitalOpenSign.class);

    /** DEC-209 · cómo firmar, en la invitación: ya no hay recuadro fijo. */
    static final String COMO_FIRMAR = "Cómo firmar: en el documento, arrastre el campo «Firma» desde el panel de "
            + "campos hasta el lugar donde quiere firmar, ponga su firma y finalice. Si finaliza sin poner la "
            + "firma, el documento no queda firmado y habrá que enviárselo de nuevo.";

    /** DEC-209 · motivo con que queda «rechazada» la firma de quien terminó sin ponerla. */
    static final String TERMINO_SIN_FIRMAR =
            "Finalizó en OpenSign sin poner su firma en el documento. Hay que enviárselo de nuevo.";

    private final RestClient rest;
    private final String appId;
    private final String correo;
    private final String clave;
    /** Base de la API, para las peticiones que no pueden pasar por {@code ejecutar} (ver {@link #buscarContactoPorCorreo}). */
    private final String apiUrl;
    /** URL pública del cliente web de OpenSign (sin el sufijo {@code /api/app}), para armar el enlace de firma. */
    private final String publicUrl;
    private final ObjectMapper mapper = new ObjectMapper();

    private volatile String sesionToken;
    private volatile String extUserId;
    private volatile String userId;
    private volatile String nombreRemitente;
    private volatile String organizacionRemitente;

    /** DEC-205 · el SMTP de Recuca; si está configurado, la invitación a firmar sale por él. */
    private final ServidorDeCorreo servidorDeCorreo;
    /** DEC-209 · la dirección de Recuca, para enlazar «Mis firmas» desde la invitación. */
    private final String urlPublicaWeb;

    public ProveedorDeFirmaDigitalOpenSign(@Value("${recuca.opensign.url}") String url,
                                           @Value("${recuca.opensign.app-id}") String appId,
                                           @Value("${recuca.opensign.correo}") String correo,
                                           @Value("${recuca.opensign.clave}") String clave,
                                           ServidorDeCorreo servidorDeCorreo,
                                           @Value("${recuca.web.url-publica:http://localhost:4200}") String urlPublicaWeb) {
        this.servidorDeCorreo = servidorDeCorreo;
        String web = urlPublicaWeb == null || urlPublicaWeb.isBlank() ? "http://localhost:4200" : urlPublicaWeb.strip();
        this.urlPublicaWeb = web.endsWith("/") ? web.substring(0, web.length() - 1) : web;
        this.rest = RestClient.builder().baseUrl(url).build();
        this.appId = appId;
        this.correo = correo;
        this.clave = clave;
        this.apiUrl = url;
        this.publicUrl = url.endsWith("/api/app") ? url.substring(0, url.length() - "/api/app".length()) : url;
    }

    @Override
    public String enviarAFirma(DocumentoAFirmar documento, List<DatosDelFirmante> firmantes,
                               boolean ordenSecuencial) {
        try {
            asegurarSesion();
            String url = subirArchivo(documento);
            List<String> contactIds = new ArrayList<>();
            for (DatosDelFirmante f : firmantes) {
                contactIds.add(contactoDe(f));
            }
            String docId = crearDocumento(documento.nombreParaMostrar(), url, contactIds, ordenSecuencial);
            // createdocumentfromapp SOLO crea el registro (verificado leyendo su
            // código fuente): no envía ningún correo por sí solo, a diferencia
            // del flujo de la interfaz, que arma el aviso y llama aparte a
            // sendmailv3. CU-122 paso 7 exige notificar a cada firmante, así
            // que este adaptador tiene que hacer ese segundo paso también.
            for (int i = 0; i < firmantes.size(); i++) {
                notificarFirmante(docId, documento.nombreParaMostrar(), firmantes.get(i), contactIds.get(i));
            }
            return docId;
        } catch (RuntimeException e) {
            log.error("CU-122 FE-03 · fallo enviando el documento a OpenSign", e);
            throw new FalloDelProveedor("No se pudo enviar el documento al proveedor de firma: "
                    + e.getMessage(), e);
        }
    }

    @Override
    public EstadoExternoDeSolicitud consultarEstado(String referenciaProveedor) {
        asegurarSesion();
        JsonNode doc = llamar("GET", "/classes/contracts_Document/" + referenciaProveedor, null);
        boolean completado = doc.path("IsCompleted").asBoolean(false);
        String signedUrl = doc.path("SignedUrl").isMissingNode() ? null : doc.path("SignedUrl").asText(null);

        List<EvidenciaExterna> evidencias = new ArrayList<>();
        String huella = null;
        boolean huellaCalculada = false;
        for (JsonNode entrada : doc.path("AuditTrail")) {
            String actividad = entrada.path("Activity").asText("");
            String contactId = entrada.path("UserPtr").path("objectId").asText(null);
            if (contactId == null) {
                continue;
            }
            JsonNode contacto = llamar("GET", "/classes/contracts_Contactbook/" + contactId, null);
            String correoFirmante = contacto.path("Email").asText(null);
            String identidad = contacto.path("Name").asText(null);
            if (correoFirmante == null) {
                continue;
            }
            if ("Signed".equalsIgnoreCase(actividad)) {
                Instant firmadoEn = parseInstant(entrada.path("SignedOn").asText(null));
                if (!huellaCalculada) {
                    huella = huellaDelDocumentoFirmado(signedUrl);
                    huellaCalculada = true;
                }
                if (entrada.path("Signature").asText("").isBlank()) {
                    // DEC-209 · con AllowModifications el firmante pone su firma
                    // donde quiere, pero OpenSign le deja terminar sin ponerla y
                    // aun así lo anota como "Signed" (verificado en vivo el 2 dic:
                    // la entrada queda con Signature vacío). Para Recuca eso no es
                    // una firma: se trata como rechazo, y el administrador la
                    // vuelve a enviar.
                    evidencias.add(new EvidenciaExterna(correoFirmante, false, true, firmadoEn, identidad,
                            TERMINO_SIN_FIRMAR, entrada.toString(), huella));
                    continue;
                }
                evidencias.add(new EvidenciaExterna(correoFirmante, true, false, firmadoEn, identidad, null,
                        entrada.toString(), huella));
            } else if ("Declined".equalsIgnoreCase(actividad) || "Rejected".equalsIgnoreCase(actividad)) {
                String motivo = primero(entrada, "DeclineReason", "Reason", "Message");
                Instant cuando = parseInstant(entrada.path("ViewedOn").asText(null));
                evidencias.add(new EvidenciaExterna(correoFirmante, false, true, cuando, identidad,
                        motivo == null ? "Rechazado por el firmante" : motivo, entrada.toString(), null));
            }
        }
        if (doc.path("IsDeclined").asBoolean(false)
                && evidencias.stream().noneMatch(EvidenciaExterna::rechazado)) {
            EvidenciaExterna rechazo = rechazoDelDocumento(doc);
            if (rechazo != null) {
                evidencias.add(rechazo);
            }
        }
        return new EstadoExternoDeSolicitud(completado, signedUrl, evidencias);
    }

    /**
     * CU-123 · rechazo. Verificado contra un rechazo real el 12 nov 2026: OpenSign
     * NO deja una entrada "Declined" en el {@code AuditTrail} (solo queda "Viewed").
     * El rechazo vive en el propio documento: {@code IsDeclined = true},
     * {@code DeclineReason} (el motivo escrito por el firmante) y {@code DeclineBy},
     * un puntero al {@code _User} del firmante, no a su contacto. Ese usuario no se
     * puede leer con la sesión de Recuca (404), así que se resuelve recorriendo los
     * contactos de {@code Signers}, cuyo {@code UserId} apunta al mismo usuario.
     *
     * <p>Si {@code DeclineBy} no coincide con ningún firmante (por ejemplo, porque fue
     * Recuca quien anuló el documento en {@link #cancelar}), no se inventa un rechazo.</p>
     */
    /**
     * Huella SHA-256 (RF-FIR-02, {@code evidencia_huella_documento}) del documento
     * firmado. Verificado el 12 nov 2026 contra OpenSign real: el {@code SignedUrl}
     * del documento trae un token que el proveedor regenera en cada consulta y que
     * vence a los pocos minutos, así que se descarga en esta misma vuelta del
     * sondeo; los {@code SignedUrl} de cada entrada del {@code AuditTrail} quedan
     * con el token de cuando se firmó y ya no se pueden descargar (400).
     *
     * <p>Por eso la huella es la del documento <b>tal como el proveedor lo entrega
     * cuando Recuca registra la firma</b>: si un firmante intermedio y el
     * siguiente firman entre dos vueltas del sondeo, ambos quedan con la huella de
     * la versión más reciente. Si la descarga falla, la firma se registra igual sin
     * huella (columna NULL): perder la firma por no poder calcular un dato
     * accesorio sería peor.</p>
     */
    private String huellaDelDocumentoFirmado(String signedUrl) {
        byte[] pdf = descargarPdf(signedUrl, "calcular su huella");
        if (pdf == null) {
            return null;
        }
        try {
            return java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256").digest(pdf));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    /**
     * DEC-206 · el PDF firmado para la copia propia de Recuca. Se pide el documento
     * otra vez en vez de reusar el {@code SignedUrl} de {@link #consultarEstado}:
     * su token vence a los pocos minutos y esta descarga puede ocurrir en una vuelta
     * posterior del sondeo (reintento, o solicitudes firmadas antes de DEC-206).
     */
    @Override
    public Optional<byte[]> descargarDocumentoFirmado(String referenciaProveedor) {
        asegurarSesion();
        JsonNode doc = llamar("GET", "/classes/contracts_Document/" + referenciaProveedor, null);
        if (!doc.path("IsCompleted").asBoolean(false)) {
            return Optional.empty();
        }
        return Optional.ofNullable(descargarPdf(doc.path("SignedUrl").asText(null), "guardar su copia"));
    }

    private byte[] descargarPdf(String signedUrl, String para) {
        if (signedUrl == null || signedUrl.isBlank()) {
            return null;
        }
        try {
            byte[] pdf = RestClient.create().get().uri(java.net.URI.create(signedUrl))
                    .retrieve().body(byte[].class);
            return pdf == null || pdf.length == 0 ? null : pdf;
        } catch (Exception e) {
            log.warn("CU-123 · no se pudo descargar el documento firmado para {}: {}", para, e.getMessage());
            return null;
        }
    }

    private EvidenciaExterna rechazoDelDocumento(JsonNode doc) {
        String usuarioQueRechazo = doc.path("DeclineBy").path("objectId").asText(null);
        if (usuarioQueRechazo == null) {
            return null;
        }
        String motivo = doc.path("DeclineReason").asText(null);
        Instant cuando = parseInstant(doc.path("updatedAt").asText(null));
        for (JsonNode firmante : doc.path("Signers")) {
            String contactId = firmante.path("objectId").asText(null);
            if (contactId == null) {
                continue;
            }
            JsonNode contacto = llamar("GET", "/classes/contracts_Contactbook/" + contactId, null);
            if (!usuarioQueRechazo.equals(contacto.path("UserId").path("objectId").asText(null))) {
                continue;
            }
            String correoFirmante = contacto.path("Email").asText(null);
            if (correoFirmante == null) {
                return null;
            }
            ObjectNode crudo = mapper.createObjectNode()
                    .put("IsDeclined", true)
                    .put("DeclineReason", motivo)
                    .put("DeclineBy", usuarioQueRechazo)
                    .put("updatedAt", doc.path("updatedAt").asText(null));
            return new EvidenciaExterna(correoFirmante, false, true, cuando,
                    contacto.path("Name").asText(null),
                    motivo == null || motivo.isBlank() ? "Rechazado por el firmante" : motivo,
                    crudo.toString(), null);
        }
        return null;
    }

    /**
     * RN-14 · anula el documento en OpenSign cuando el firmante se retira (hallazgo de revisión:
     * antes la cancelación solo ocurría en Recuca, dejando el enlace de firma vivo en el proveedor
     * indefinidamente).
     *
     * <p><b>Campo sin confirmar contra una instancia en vivo.</b> {@code IsDeclined} se
     * reconstruyó por analogía con cómo {@link #consultarEstado} ya interpreta la actividad
     * "Declined"/"Rejected" del {@code AuditTrail}, pero esta sesión no pudo verificarlo contra el
     * contenedor real (Docker no estaba activo) como sí se hizo con {@code createdocumentfromapp}.
     * Antes de depender de esto en producción, confirmar en una prueba real que marcar este campo
     * efectivamente invalida el enlace de firma del documento.</p>
     */
    @Override
    public void cancelar(String referenciaProveedor) {
        asegurarSesion();
        ObjectNode cambios = mapper.createObjectNode().put("IsDeclined", true);
        llamar("PUT", "/classes/contracts_Document/" + referenciaProveedor, cambios);
    }

    private String primero(JsonNode nodo, String... campos) {
        for (String campo : campos) {
            JsonNode v = nodo.path(campo);
            if (!v.isMissingNode() && !v.isNull()) {
                return v.asText();
            }
        }
        return null;
    }

    private Instant parseInstant(String iso) {
        return iso == null ? null : Instant.parse(iso);
    }

    private synchronized void asegurarSesion() {
        if (sesionToken != null) {
            return;
        }
        JsonNode login = llamarSinSesion("POST", "/functions/loginuser",
                mapper.createObjectNode().put("email", correo).put("password", clave));
        sesionToken = login.path("sessionToken").asText(null);
        userId = login.path("objectId").asText(null);
        if (sesionToken == null) {
            throw new FalloDelProveedor("El proveedor de firma no devolvió un token de sesión al iniciar sesión.");
        }
        JsonNode detalles = llamar("POST", "/functions/getUserDetails", mapper.createObjectNode());
        extUserId = detalles.path("objectId").asText(null);
        nombreRemitente = detalles.path("Name").asText("Recuca");
        organizacionRemitente = detalles.path("Company").asText("Recuca");
    }

    /**
     * OpenSign solo admite letras sin tilde, números, punto, guion y guion bajo en
     * el nombre del archivo: «Entrega de dotación (2).pdf» se rechazaba entero
     * (DEC-212). Solo cambia el nombre interno de la copia del proveedor; el firmante
     * ve el nombre del documento y Recuca conserva el nombre original.
     */
    static String nombreParaElProveedor(String nombre) {
        String base = nombre == null ? "" : Normalizer.normalize(nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("(?i)\\.pdf$", "")
                .replaceAll("[^A-Za-z0-9_-]+", "_")
                .replaceAll("^[_-]+|[_-]+$", "");
        if (base.length() > 100) {
            base = base.substring(0, 100);
        }
        return (base.isEmpty() ? "documento" : base) + ".pdf";
    }

    private String subirArchivo(DocumentoAFirmar documento) {
        JsonNode respuesta = rest.post()
                .uri("/files/" + nombreParaElProveedor(documento.nombreArchivo()))
                .header("X-Parse-Application-Id", appId)
                .header("X-Parse-Session-Token", sesionToken)
                .contentType(MediaType.APPLICATION_PDF)
                .body(documento.contenido())
                .retrieve()
                .body(JsonNode.class);
        String url = respuesta.path("url").asText(null);
        if (url == null) {
            throw new FalloDelProveedor("El proveedor de firma no devolvió la URL del archivo subido.");
        }
        return url;
    }

    private String contactoDe(DatosDelFirmante f) {
        ObjectNode cuerpo = mapper.createObjectNode()
                .put("name", f.nombre())
                .put("email", f.correo());
        try {
            JsonNode res = llamar("POST", "/functions/savecontact", cuerpo);
            String id = res.path("objectId").asText(null);
            if (id != null) {
                return id;
            }
        } catch (HttpClientErrorException e) {
            // DUPLICATE_VALUE (código 137): el contacto ya existe de un envío
            // anterior (CU-122 no exige contactos nuevos, solo firmantes).
        }
        JsonNode existentes = buscarContactoPorCorreo(f.correo());
        JsonNode primero = existentes.path("results").get(0);
        if (primero == null) {
            throw new FalloDelProveedor("No se pudo crear ni encontrar el contacto para " + f.correo());
        }
        return primero.path("objectId").asText();
    }

    /**
     * Arma y envía el aviso de firma (CU-122 paso 7), reproduciendo lo que la
     * interfaz de OpenSign hace tras crear el documento: un enlace
     * {@code /login/<base64(docId/correo/contactId)>} y una llamada a
     * {@code sendmailv3}. Verificado contra un envío real: el formato del
     * enlace se confirmó decodificando uno recibido en una prueba manual
     * anterior de esta misma instancia.
     */
    private void notificarFirmante(String docId, String nombreDocumento, DatosDelFirmante firmante,
                                   String contactId) {
        String crudo = docId + "/" + firmante.correo() + "/" + contactId;
        String enlace = publicUrl + "/login/" + Base64.getEncoder().encodeToString(crudo.getBytes(StandardCharsets.UTF_8));

        // DEC-209 · textos de producción: el nombre que el documento tiene en
        // Recuca (no el del archivo, ni el de la cuenta de servicio de OpenSign)
        // y cómo firmar, ya que no hay recuadro fijo.
        String misFirmas = urlPublicaWeb + "/mi-ficha/mis-firmas";
        String asunto = "Documento para firmar: " + nombreDocumento + " · Recuca";
        String presentacion = "Recuca le envió el documento «" + nombreDocumento + "» para que lo revise y lo firme.";
        String pie = "Para firmar, use el enlace de este correo. El estado del documento se consulta en Recuca, en "
                + "«Mis firmas»: " + misFirmas;
        String texto = "Hola.\n\n" + presentacion + "\n\nÁbralo aquí para firmarlo:\n" + enlace
                + "\n\n" + COMO_FIRMAR + "\n\n" + pie;
        String html = ServidorDeCorreo.parrafos("Hola.\n\n" + presentacion)
                + ServidorDeCorreo.boton(enlace, "Abrir y firmar el documento")
                + ServidorDeCorreo.parrafos(COMO_FIRMAR)
                + "<p style=\"margin:0;color:#6b7280;font-size:13px\">Para firmar, use el enlace de este correo. "
                + "El estado del documento se consulta en Recuca, en <a href=\"" + ServidorDeCorreo.html(misFirmas) + "\">«Mis firmas»</a>.</p>";

        // DEC-205 · con SMTP propio, la invitación sale por Recuca y llega de
        // verdad al buzón del firmante (el correo de OpenSign local solo llega a
        // su MailHog). Si no hay SMTP o el envío falla, se usa el de OpenSign.
        if (servidorDeCorreo.configurado()) {
            try {
                servidorDeCorreo.enviar(firmante.correo(), asunto, texto, html, null);
                return;
            } catch (RuntimeException e) {
                log.warn("DEC-205 · la invitación a firmar por el SMTP de Recuca falló para {}; se intenta con "
                        + "OpenSign: {}", firmante.correo(), e.getMessage());
            }
        }

        ObjectNode cuerpo = mapper.createObjectNode()
                .put("from", "Recuca")
                .put("recipient", firmante.correo())
                .put("subject", asunto)
                .put("text", texto)
                .put("html", html);
        try {
            llamar("POST", "/functions/sendmailv3", cuerpo);
        } catch (RuntimeException e) {
            // No se interrumpe el envío por esto: el documento ya quedó
            // creado y pendiente de firma en el proveedor (lo que importa
            // para CU-122); un correo que no salió se puede reenviar
            // (CU-122 FA-03) sin tener que recrear la solicitud.
            log.error("No se pudo enviar el aviso de firma a {} para el documento {}", firmante.correo(), docId, e);
        }
    }

    /**
     * Va por fuera de {@link #ejecutar} y de {@code UriBuilder}: cualquiera de
     * los dos vuelve a interpretar el texto como plantilla de URI, y el JSON
     * del {@code where} trae sus propias llaves ({@code {"Email":...}}), que
     * Spring intenta expandir como variables de plantilla y revienta con
     * {@code IllegalArgumentException: Not enough variable values available}
     * (verificado contra un envío real, dos intentos distintos). Una
     * {@link java.net.URI} ya construida y codificada a mano se usa tal cual,
     * sin que nadie vuelva a tocarla.
     */
    private JsonNode buscarContactoPorCorreo(String correoFirmante) {
        String where = mapper.createObjectNode().put("Email", correoFirmante).toString();
        String query = java.net.URLEncoder.encode(where, StandardCharsets.UTF_8);
        java.net.URI uri = java.net.URI.create(apiUrl + "/classes/contracts_Contactbook?where=" + query);
        JsonNode respuesta = rest.get()
                .uri(uri)
                .header("X-Parse-Application-Id", appId)
                .header("X-Parse-Session-Token", sesionToken)
                .retrieve()
                .body(JsonNode.class);
        return respuesta;
    }

    private String crearDocumento(String nombre, String url, List<String> contactIds, boolean ordenSecuencial) {
        ArrayNode signers = mapper.createArrayNode();
        ArrayNode placeholders = mapper.createArrayNode();
        for (String contactId : contactIds) {
            signers.add(puntero("contracts_Contactbook", contactId));

            // DEC-209 · sin recuadro fijo: cada firmante arrastra su firma desde
            // el panel de campos de OpenSign (AllowModifications) a la página y
            // el lugar que quiera. Un recuadro puesto aquí quedaría bloqueado
            // para él: OpenSign no deja mover los campos que asignó el
            // remitente. Si termina sin firmar, consultarEstado lo convierte en
            // rechazo.
            ObjectNode marcador = mapper.createObjectNode()
                    .put("Id", (int) (Math.random() * 100_000_000))
                    .put("blockColor", "#93a3db")
                    .put("signerObjId", contactId);
            marcador.set("signerPtr", puntero("contracts_Contactbook", contactId));
            marcador.putArray("placeHolder");
            placeholders.add(marcador);
        }

        ArrayNode tiposDeFirma = mapper.createArrayNode();
        for (String tipo : List.of("draw", "typed", "upload", "default")) {
            tiposDeFirma.add(mapper.createObjectNode().put("name", tipo).put("enabled", true));
        }

        ObjectNode doc = mapper.createObjectNode()
                .put("Name", nombre)
                .put("URL", url)
                .put("SentToOthers", true)
                .put("SendinOrder", ordenSecuencial)
                .put("SendInOrderStrict", ordenSecuencial)
                .put("IsEnableOTP", false)
                .put("NotifyOnSignatures", true)
                .put("AllowModifications", true)
                .put("Note", "Firma solicitada desde Recuca");
        doc.set("ExtUserPtr", puntero("contracts_Users", extUserId));
        doc.set("CreatedBy", puntero("_User", userId));
        doc.set("Signers", signers);
        doc.set("Placeholders", placeholders);
        doc.set("SignatureType", tiposDeFirma);

        ObjectNode cuerpo = mapper.createObjectNode();
        cuerpo.set("document", doc);

        JsonNode res = llamar("POST", "/functions/createdocumentfromapp", cuerpo);
        String id = res.path("objectId").asText(null);
        if (id == null) {
            id = res.path("result").path("objectId").asText(null);
        }
        if (id == null) {
            throw new FalloDelProveedor("El proveedor de firma no devolvió el identificador del documento creado.");
        }
        return id;
    }

    private ObjectNode puntero(String clase, String objectId) {
        return mapper.createObjectNode()
                .put("__type", "Pointer")
                .put("className", clase)
                .put("objectId", objectId);
    }

    private JsonNode llamar(String metodo, String ruta, Object cuerpo) {
        try {
            return ejecutar(metodo, ruta, cuerpo, sesionToken);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED || e.getStatusCode() == HttpStatus.FORBIDDEN) {
                // El token de sesión pudo caducar entre una vuelta del sondeo y
                // la siguiente: se reintenta una sola vez con sesión nueva.
                sesionToken = null;
                asegurarSesion();
                return ejecutar(metodo, ruta, cuerpo, sesionToken);
            }
            throw e;
        }
    }

    private JsonNode llamarSinSesion(String metodo, String ruta, Object cuerpo) {
        return ejecutar(metodo, ruta, cuerpo, null);
    }

    private JsonNode ejecutar(String metodo, String ruta, Object cuerpo, String token) {
        RestClient.ResponseSpec respuestaSpec;
        if ("GET".equals(metodo)) {
            RestClient.RequestHeadersSpec<?> peticion = rest.get().uri(ruta)
                    .header("X-Parse-Application-Id", appId)
                    .accept(MediaType.APPLICATION_JSON);
            if (token != null) {
                peticion = peticion.header("X-Parse-Session-Token", token);
            }
            respuestaSpec = peticion.retrieve();
        } else if ("POST".equals(metodo)) {
            RestClient.RequestBodySpec peticion = rest.post().uri(ruta)
                    .header("X-Parse-Application-Id", appId)
                    .contentType(MediaType.APPLICATION_JSON);
            if (token != null) {
                peticion = peticion.header("X-Parse-Session-Token", token);
            }
            respuestaSpec = (cuerpo != null ? peticion.body(cuerpo) : peticion).retrieve();
        } else if ("PUT".equals(metodo)) {
            RestClient.RequestBodySpec peticion = rest.put().uri(ruta)
                    .header("X-Parse-Application-Id", appId)
                    .contentType(MediaType.APPLICATION_JSON);
            if (token != null) {
                peticion = peticion.header("X-Parse-Session-Token", token);
            }
            respuestaSpec = (cuerpo != null ? peticion.body(cuerpo) : peticion).retrieve();
        } else {
            throw new IllegalArgumentException("Método no soportado: " + metodo);
        }
        JsonNode respuesta = respuestaSpec.body(JsonNode.class);
        // Las funciones de nube de Parse envuelven su devolución en {"result": ...}.
        return respuesta != null && respuesta.has("result") ? respuesta.get("result") : respuesta;
    }
}
