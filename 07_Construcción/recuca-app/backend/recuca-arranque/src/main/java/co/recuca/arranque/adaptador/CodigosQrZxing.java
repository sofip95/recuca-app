package co.recuca.arranque.adaptador;

import co.recuca.capacitaciones.aplicacion.puerto.CodigosQr;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

/**
 * CU-073 · código, enlace e imagen del QR de cada sesión (DEC-205).
 *
 * <p>El código son 32 bytes de {@link SecureRandom} en base64url: 43
 * caracteres, imposibles de adivinar e irrepetibles en la práctica (la base
 * lo garantiza además con {@code uq_sesion_codigo_qr}). El enlace apunta a la
 * pantalla de confirmación del frontend, en la URL pública que configura
 * {@code RECUCA_URL_PUBLICA_WEB}: en local, {@code http://localhost:4200}; para
 * probar con un teléfono en la misma red, la IP del equipo.</p>
 */
@Component
public class CodigosQrZxing implements CodigosQr {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int LADO = 320;

    private final String urlPublica;

    public CodigosQrZxing(@Value("${recuca.web.url-publica:http://localhost:4200}") String urlPublica) {
        String base = urlPublica == null || urlPublica.isBlank() ? "http://localhost:4200" : urlPublica.strip();
        this.urlPublica = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    @Override
    public String nuevoCodigo() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    public String enlaceDeConfirmacion(String codigo) {
        return urlPublica + "/capacitaciones/asistencia/" + codigo;
    }

    @Override
    public byte[] imagenPng(String contenido) {
        try {
            BitMatrix matriz = new QRCodeWriter().encode(contenido, BarcodeFormat.QR_CODE, LADO, LADO,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 2));
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return salida.toByteArray();
        } catch (WriterException e) {
            throw new IllegalStateException("No se pudo generar el QR (CU-073 FE-01)", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** La URL pública del frontend, para los enlaces que salen por correo (CU-128). */
    public String urlPublica() {
        return urlPublica;
    }
}
