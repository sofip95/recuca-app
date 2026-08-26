package co.recuca.arranque.adaptador;

import co.recuca.seguridad.aplicacion.puerto.GeneradorDeTokens;
import co.recuca.seguridad.dominio.TokenDeSesion;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Component
public class GeneradorDeTokensSeguro implements GeneradorDeTokens {

    /** 256 bits. Con menos, un token se puede adivinar por fuerza bruta a escala. */
    private static final int BYTES_DE_ENTROPIA = 32;

    private final SecureRandom aleatorio = new SecureRandom();
    private final Base64.Encoder codificador = Base64.getUrlEncoder().withoutPadding();

    @Override
    public TokenDeSesion generar() {
        byte[] bytes = new byte[BYTES_DE_ENTROPIA];
        aleatorio.nextBytes(bytes);
        return new TokenDeSesion(codificador.encodeToString(bytes));
    }

    @Override
    public String huella(TokenDeSesion token) {
        try {
            // SHA-256 sin sal a propósito: el token ya tiene 256 bits de
            // entropía, de modo que no hay diccionario que precomputar y la
            // huella debe ser determinista para poder buscarla por índice.
            // Aplicar aquí bcrypt haría inviable la consulta por token.
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] resumen = sha.digest(token.valor().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);   // 64 caracteres, como exige char(64)
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 debería estar disponible en toda JVM", e);
        }
    }
}
