package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.seguridad.dominio.TokenDeSesion;

public interface GeneradorDeTokens {

    /** Token de sesión con entropía criptográfica. Nunca derivado de datos de la cuenta. */
    TokenDeSesion generar();

    /** Huella SHA-256 en hexadecimal de 64 caracteres, tal como la espera la columna. */
    String huella(TokenDeSesion token);
}
