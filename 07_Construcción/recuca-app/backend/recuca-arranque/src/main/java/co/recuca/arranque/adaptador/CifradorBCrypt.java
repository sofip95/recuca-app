package co.recuca.arranque.adaptador;

import co.recuca.seguridad.aplicacion.puerto.CifradorDeContrasenas;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import co.recuca.seguridad.dominio.ContrasenaHash;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.CharBuffer;

/**
 * Adaptador de {@link CifradorDeContrasenas} sobre el {@code PasswordEncoder} de
 * Spring Security, configurado con delegación por prefijo: el hash almacenado
 * lleva escrito qué algoritmo lo produjo ({@code {bcrypt}$2a$...}), de modo que
 * migrar a Argon2id no invalida los hashes existentes ni obliga a que todo el
 * mundo cambie su contraseña.
 */
@Component
public class CifradorBCrypt implements CifradorDeContrasenas {

    private final PasswordEncoder codificador;

    public CifradorBCrypt(PasswordEncoder codificador) {
        this.codificador = codificador;
    }

    @Override
    public ContrasenaHash cifrar(ContrasenaEnClaro contrasena) {
        return new ContrasenaHash(codificador.encode(CharBuffer.wrap(contrasena.caracteres())));
    }

    @Override
    public boolean coincide(ContrasenaEnClaro contrasena, ContrasenaHash hash) {
        // matches() de BCrypt compara en tiempo constante; no se sustituye por equals().
        return codificador.matches(CharBuffer.wrap(contrasena.caracteres()), hash.valor());
    }
}
