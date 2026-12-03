package co.recuca.arranque.adaptador;

import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * CU-057 · cliente de Hik-Connect for Teams / HikCentral Connect (DEC-175,
 * DEC-176, DEC-177). Habla con la plataforma que administra el terminal, no
 * con el dispositivo directo: el terminal no es alcanzable en red desde
 * donde corre el backend.
 *
 * <h2>Sesión con renovación perezosa</h2>
 *
 * <p>El token dura 7 días (guía del desarrollador §3.2); esta clase lo
 * conserva en memoria y solo pide uno nuevo cuando falta, está por vencer o
 * la plataforma lo rechaza con {@code OPEN000005}/{@code OPEN000006}
 * (token vencido o inválido). {@code synchronized} porque el bean es un
 * singleton y dos ejecuciones concurrentes —el trabajo programado y un
 * disparo manual (FA-01) solapados— no deben pedir dos tokens a la vez.</p>
 */
@Component
public class HikConnectClienteAdaptador implements EventosDeAccesoHikvision {

    private static final Logger LOG = LoggerFactory.getLogger(HikConnectClienteAdaptador.class);
    private static final String RUTA_TOKEN = "/api/hccgw/platform/v1/token/get";
    private static final String RUTA_BUSCAR_EVENTOS = "/api/hccgw/acs/v1/event/certificaterecords/search";

    /** Códigos de la guía del desarrollador (Appendix, Status and Error Code) que significan credenciales/token inválidos. */
    private static final Set<String> CODIGOS_DE_AUTENTICACION = Set.of("OPEN000000", "OPEN000001", "OPEN000005", "OPEN000006");

    private final String urlInicial;
    private final String appKey;
    private final String appSecret;

    private Sesion sesion;

    public HikConnectClienteAdaptador(@Value("${recuca.hikconnect.url}") String urlInicial,
                                      @Value("${recuca.hikconnect.app-key}") String appKey,
                                      @Value("${recuca.hikconnect.app-secret}") String appSecret) {
        this.urlInicial = urlInicial;
        this.appKey = appKey;
        this.appSecret = appSecret;
    }

    @Override
    public Pagina buscar(Instant desde, Instant hasta, int pagina, int tamanoPagina) {
        try {
            return buscarConSesion(sesionVigente(false), desde, hasta, pagina, tamanoPagina);
        } catch (TokenRechazado e) {
            // Un solo reintento con sesión forzosamente nueva: cubre el token
            // vencido a mitad de una ejecución larga sin reintentar en bucle.
            try {
                return buscarConSesion(sesionVigente(true), desde, hasta, pagina, tamanoPagina);
            } catch (TokenRechazado otraVez) {
                // El endpoint de búsqueda sigue rechazando el token incluso con
                // una sesión nueva: ya no es un token vencido a mitad de
                // camino, es una credencial/permiso revocado de verdad
                // (CU-057 FE-02). Antes esto escapaba como TokenRechazado —una
                // RuntimeException genérica para quien llama— y
                // notificador.fallaDeAutenticacion() nunca se disparaba
                // (hallazgo de revisión).
                throw new FalloDeAutenticacion(
                        "Hik-Connect sigue rechazando el token tras renovarlo (" + otraVez.getMessage() + ")",
                        otraVez);
            }
        }
    }

    private Pagina buscarConSesion(Sesion s, Instant desde, Instant hasta, int pagina, int tamanoPagina) {
        String cuerpo = """
                {
                  "pageIndex": %d,
                  "pageSize": %d,
                  "searchCriteria": {
                    "beginTime": "%s",
                    "endTime": "%s",
                    "swipeAuthResult": 1
                  }
                }
                """.formatted(pagina, tamanoPagina, formatear(desde), formatear(hasta));

        JsonNode respuesta;
        try {
            respuesta = RestClient.builder().baseUrl(s.areaDomain).build()
                    .post().uri(RUTA_BUSCAR_EVENTOS)
                    .header("Content-Type", "application/json")
                    .header("Token", s.accessToken)
                    .body(cuerpo)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw new ApiNoDisponible("Fallo de red buscando eventos en Hik-Connect: " + e.getMessage(), e);
        }

        String errorCode = textoDe(respuesta, "errorCode");
        if (!"0".equals(errorCode)) {
            if (CODIGOS_DE_AUTENTICACION.contains(errorCode)) {
                throw new TokenRechazado(errorCode);
            }
            throw new ApiNoDisponible("Hik-Connect devolvió " + errorCode + ": " + textoDe(respuesta, "errorMsg"), null);
        }

        JsonNode datos = respuesta.path("data");
        List<EventoBruto> eventos = new ArrayList<>();
        for (JsonNode registro : datos.path("recordList")) {
            try {
                eventos.add(aEventoBruto(registro));
            } catch (RuntimeException e) {
                // Un registro malformado (p. ej. sin occurTime) no debe tumbar
                // la corrida entera: se descarta y queda registrado en el log,
                // en vez de propagar y marcar FALLIDA toda la página —lo que
                // antes repetía el mismo registro indefinidamente en cada
                // corrida siguiente, sin forma de saltarlo (hallazgo de
                // revisión).
                LOG.warn("Registro de Hik-Connect descartado por no poderse interpretar: {}", registro, e);
            }
        }
        // La guía del desarrollador no documenta el orden de recordList, y en la
        // práctica llega descendente (más reciente primero). El caso de uso
        // depende de recibir cada página en orden ascendente —tanto para la
        // alternancia ENTRADA/SALIDA (DEC-174) como para avanzar la marca de
        // sincronización al último evento de la página (FE-04)—, así que se
        // ordena aquí en vez de confiar en lo que la API entregue.
        eventos.sort(java.util.Comparator.comparing(EventoBruto::ocurridoEn));
        return new Pagina(eventos, datos.path("totalNum").asInt(0));
    }

    private EventoBruto aEventoBruto(JsonNode registro) {
        String idEvento = textoDe(registro, "recordGuid");
        String identificadorDispositivo = textoDe(registro.path("personInfo"), "id");
        String occurTime = textoDe(registro, "occurTime");
        if (occurTime == null) {
            throw new IllegalStateException("El registro no trae 'occurTime': " + idEvento);
        }
        Instant ocurridoEn = OffsetDateTime.parse(occurTime).toInstant();
        JsonNode direccionNodo = registro.path("direction");
        Integer direccion = direccionNodo.isMissingNode() || direccionNodo.isNull() ? null : direccionNodo.asInt();
        return new EventoBruto(idEvento, identificadorDispositivo, ocurridoEn, direccion, registro.toString());
    }

    private static String textoDe(JsonNode nodo, String campo) {
        JsonNode valor = nodo.path(campo);
        return valor.isMissingNode() || valor.isNull() ? null : valor.asText();
    }

    private static String formatear(Instant instante) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(instante.atOffset(ZoneOffset.UTC));
    }

    private synchronized Sesion sesionVigente(boolean forzarNueva) {
        if (!forzarNueva && sesion != null && sesion.expiraEn.isAfter(Instant.now().plusSeconds(60))) {
            return sesion;
        }
        LOG.info("Solicitando nuevo token a Hik-Connect ({})", urlInicial);
        String cuerpo = """
                {"appKey": "%s", "secretKey": "%s"}
                """.formatted(appKey, appSecret);

        JsonNode respuesta;
        try {
            respuesta = RestClient.builder().baseUrl(urlInicial).build()
                    .post().uri(RUTA_TOKEN)
                    .header("Content-Type", "application/json")
                    .body(cuerpo)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw new ApiNoDisponible("Fallo de red obteniendo el token de Hik-Connect: " + e.getMessage(), e);
        }

        String errorCode = textoDe(respuesta, "errorCode");
        if (!"0".equals(errorCode)) {
            // Misma lista blanca que buscarConSesion (hallazgo de revisión):
            // sin ella, un código transitorio/ajeno a las credenciales (una
            // ventana de mantenimiento, un límite de tasa) se clasificaba
            // igual que un AppKey/AppSecret rechazado, y disparaba una
            // falsa alerta de "revise sus credenciales" para lo que en
            // realidad era una caída pasajera y reintentable.
            if (CODIGOS_DE_AUTENTICACION.contains(errorCode)) {
                throw new FalloDeAutenticacion("Hik-Connect rechazó el AppKey/AppSecret (" + errorCode + "): "
                        + textoDe(respuesta, "errorMsg"), null);
            }
            throw new ApiNoDisponible("Hik-Connect devolvió " + errorCode + " obteniendo el token: "
                    + textoDe(respuesta, "errorMsg"), null);
        }

        JsonNode datos = respuesta.path("data");
        String accessToken = textoDe(datos, "accessToken");
        String areaDomain = textoDe(datos, "areaDomain");
        long expireTime = datos.path("expireTime").asLong(0);
        Instant expiraEn = expireTime > 0 ? Instant.ofEpochSecond(expireTime) : Instant.now().plusSeconds(6 * 24 * 3600);

        sesion = new Sesion(accessToken, areaDomain, expiraEn);
        return sesion;
    }

    private record Sesion(String accessToken, String areaDomain, Instant expiraEn) {}

    /** Interno: distingue «token venció a mitad de una llamada» de un fallo de AK/SK, que no se resuelve reintentando. */
    private static final class TokenRechazado extends RuntimeException {
        TokenRechazado(String codigo) {
            super("Token rechazado por Hik-Connect: " + codigo);
        }
    }
}
