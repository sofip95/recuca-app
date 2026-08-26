package co.recuca.arranque.adaptador;

import co.recuca.seguridad.aplicacion.puerto.ListaDeContrasenasComprometidas;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import org.springframework.stereotype.Component;

import java.nio.CharBuffer;
import java.util.Locale;
import java.util.Set;

/**
 * Contraste contra una lista local de contraseñas notoriamente débiles.
 *
 * <p>Es el mínimo viable de RF-USR-08, no su cumplimiento pleno. La versión
 * definitiva debe consultar un corpus real de contraseñas filtradas —Have I Been
 * Pwned expone una API de rangos que funciona por k-anonimato: se envían los
 * cinco primeros caracteres del SHA-1 y el servicio devuelve todos los sufijos
 * de ese prefijo, de modo que nunca sale de aquí ni la contraseña ni su hash
 * completo—. Hasta que eso se implemente, esta lista frena lo evidente y deja
 * pasar el resto, y conviene que quede escrito.</p>
 */
@Component
public class ListaDeContrasenasLocal implements ListaDeContrasenasComprometidas {

    private static final Set<String> NOTORIAS = Set.of(
            "contrasena123", "contraseña123", "password1234", "administrador",
            "recuca123456", "qwertyuiop12", "123456789012", "iloveyou1234",
            "adminadmin12", "temporal1234", "bienvenido12", "cambiame1234");

    @Override
    public boolean estaComprometida(ContrasenaEnClaro contrasena) {
        String texto = CharBuffer.wrap(contrasena.caracteres()).toString().toLowerCase(Locale.ROOT);
        return NOTORIAS.contains(texto);
    }
}
