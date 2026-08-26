package co.recuca.arranque.web;

import co.recuca.compartido.dominio.ErrorDeDominio;
import co.recuca.seguridad.aplicacion.casodeuso.ValidarSesion;
import co.recuca.seguridad.dominio.TokenDeSesion;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Resuelve el token de la cabecera {@code Authorization: Bearer ...} en la
 * cuenta que lo posee, y publica su rol en el contexto de seguridad.
 *
 * <p>Marca además la petición como restringida cuando la sesión lo es (RN-20).
 * La comprobación de qué se permite en una sesión restringida NO se hace aquí
 * sino en {@link GuardiaDeSesionRestringida}, para que la lista de operaciones
 * permitidas viva en un solo sitio y no dispersa por el filtro.</p>
 */
@Component
public class FiltroDeSesion extends OncePerRequestFilter {

    public static final String ATRIBUTO_SESION_RESTRINGIDA = "recuca.sesionRestringida";
    public static final String ATRIBUTO_CUENTA = "recuca.cuenta";
    public static final String ATRIBUTO_HUELLA_SESION = "recuca.huellaSesion";

    private static final String PREFIJO = "Bearer ";

    private final ValidarSesion validarSesion;

    public FiltroDeSesion(ValidarSesion validarSesion) {
        this.validarSesion = validarSesion;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta,
                                    FilterChain cadena) throws ServletException, IOException {
        String cabecera = peticion.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith(PREFIJO)) {
            cadena.doFilter(peticion, respuesta);
            return;
        }

        try {
            ValidarSesion.SesionValidada validada =
                    validarSesion.ejecutar(new TokenDeSesion(cabecera.substring(PREFIJO.length())));

            var autenticacion = new UsernamePasswordAuthenticationToken(
                    validada.cuenta().identificador().valor(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + validada.cuenta().rol().name())));
            SecurityContextHolder.getContext().setAuthentication(autenticacion);

            peticion.setAttribute(ATRIBUTO_CUENTA, validada.cuenta());
            peticion.setAttribute(ATRIBUTO_SESION_RESTRINGIDA, validada.restringida());
            // La huella, no el token: quien la reciba aguas abajo no debe poder
            // reconstruir la credencial de sesión.
            peticion.setAttribute(ATRIBUTO_HUELLA_SESION, validada.sesion().tokenHash());

            cadena.doFilter(peticion, respuesta);

        } catch (ErrorDeDominio e) {
            // Token inválido, sesión expirada o cuenta deshabilitada. Se limpia
            // el contexto y se responde 401 sin detalle: precisar cuál de los
            // tres fue le diría a quien prueba tokens si acertó con uno que
            // existió alguna vez.
            SecurityContextHolder.clearContext();
            respuesta.sendError(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }
}
