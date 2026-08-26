package co.recuca.arranque.web;

import co.recuca.seguridad.dominio.error.OperacionNoPermitidaEnSesionRestringida;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Set;

/**
 * RN-20 y CU-001 FA-01: mientras el cambio obligatorio de contraseña esté
 * pendiente, la sesión es restringida y el servidor rechaza toda petición
 * distinta de ese cambio.
 *
 * <p>La lista es de rutas PERMITIDAS, no de rutas prohibidas. Con una lista de
 * prohibidas, cada endpoint nuevo quedaría accesible por omisión y el olvido de
 * añadirlo sería un agujero silencioso; con una lista de permitidas, el olvido
 * produce un rechazo visible, que es el modo correcto de equivocarse.</p>
 */
@Component
public class GuardiaDeSesionRestringida implements HandlerInterceptor, WebMvcConfigurer {

    private static final Set<String> PERMITIDAS_EN_SESION_RESTRINGIDA = Set.of(
            "/api/seguridad/contrasena",
            "/api/seguridad/sesiones/actual",
            "/api/seguridad/yo");

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public boolean preHandle(HttpServletRequest peticion, jakarta.servlet.http.HttpServletResponse respuesta,
                             Object manejador) {
        Object restringida = peticion.getAttribute(FiltroDeSesion.ATRIBUTO_SESION_RESTRINGIDA);
        if (!Boolean.TRUE.equals(restringida)) {
            return true;
        }
        if (PERMITIDAS_EN_SESION_RESTRINGIDA.contains(peticion.getRequestURI())) {
            return true;
        }
        throw new OperacionNoPermitidaEnSesionRestringida();
    }
}
