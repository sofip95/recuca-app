package co.recuca.arranque.adaptador;

import co.recuca.contratos.aplicacion.puerto.ConversorAPdf;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

/**
 * Adaptador de {@link ConversorAPdf} contra Gotenberg (DEC-202): un
 * contenedor con LibreOffice que expone {@code POST /forms/libreoffice/convert}.
 * Se eligió para que el PDF que se firma quede igual al Word de la plantilla
 * (membrete, tablas, fuentes), en vez de una conversión en Java que aproxima
 * el formato.
 *
 * <p>La receta local está en {@code puesta_en_marcha/gotenberg/}. Sin valor
 * por omisión para la URL, mismo criterio que OpenSign: un despliegue sin
 * configurar falla al arrancar.</p>
 */
@Component
public class ConversorAPdfGotenberg implements ConversorAPdf {

    private static final MediaType DOCX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final RestClient rest;

    public ConversorAPdfGotenberg(@Value("${recuca.gotenberg.url}") String url) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(5));
        fabrica.setReadTimeout(Duration.ofSeconds(60));
        this.rest = RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    @Override
    public byte[] aPdf(byte[] docx, String nombreArchivo) {
        ByteArrayResource archivo = new ByteArrayResource(docx) {
            @Override
            public String getFilename() {
                return nombreArchivo.endsWith(".docx") ? nombreArchivo : nombreArchivo + ".docx";
            }
        };
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(DOCX);
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("files", new HttpEntity<>(archivo, cabeceras));
        try {
            byte[] pdf = rest.post().uri("/forms/libreoffice/convert")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(partes)
                    .retrieve()
                    .body(byte[].class);
            if (pdf == null || pdf.length == 0) {
                throw new FalloDeConversion("El servicio de conversión respondió sin contenido.", null);
            }
            return pdf;
        } catch (RestClientException e) {
            throw new FalloDeConversion("No se pudo convertir el contrato a PDF; el servicio de conversión no "
                    + "respondió o devolvió un error. Intente de nuevo en unos minutos.", e);
        }
    }
}
