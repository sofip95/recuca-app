package co.recuca.arranque.configuracion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Producción (DEC-042, DEC-210): el mismo servicio de Spring Boot sirve el
 * Angular compilado, así que la web y la API comparten origen y el frontend
 * sigue llamando a {@code /api/...} sin CORS.
 *
 * <p>Solo se activa si {@code RECUCA_WEB_ESTATICOS} apunta a la carpeta
 * {@code browser} del {@code ng build}. En desarrollo la variable no existe y
 * el Angular lo sirve {@code ng serve}, como siempre.</p>
 *
 * <p>Las rutas del Angular (por ejemplo {@code /empleados/47}) no son archivos:
 * si lo pedido no existe en la carpeta, se responde {@code index.html} y el
 * enrutador del navegador decide. Las rutas {@code /api/} y {@code /actuator/}
 * nunca caen aquí: un endpoint inexistente sigue dando su error, no la página.</p>
 */
@Configuration
public class ConfiguracionDeLaAplicacionWeb implements WebMvcConfigurer {

    private final String carpeta;

    public ConfiguracionDeLaAplicacionWeb(@Value("${recuca.web.estaticos:}") String carpeta) {
        this.carpeta = carpeta == null ? "" : carpeta.strip();
    }

    /** La raíz no pasa por el manejador de recursos: se reenvía a la página. */
    @Override
    public void addViewControllers(ViewControllerRegistry registro) {
        if (!carpeta.isEmpty()) registro.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        if (carpeta.isEmpty()) return;
        Path raiz = Path.of(carpeta).toAbsolutePath().normalize();
        if (!Files.isRegularFile(raiz.resolve("index.html"))) {
            throw new IllegalStateException("RECUCA_WEB_ESTATICOS=" + carpeta + " no contiene index.html");
        }
        Resource indice = new FileSystemResource(raiz.resolve("index.html"));
        registro.addResourceHandler("/**")
                .addResourceLocations(raiz.toUri().toString())
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String ruta, Resource ubicacion) throws IOException {
                        if (ruta.startsWith("api/") || ruta.startsWith("actuator/")) return null;
                        Resource pedido = ubicacion.createRelative(ruta);
                        if (pedido.exists() && pedido.isReadable()) return pedido;
                        // Un archivo con extensión que no existe (p. ej. main-XYZ.js de
                        // una versión anterior) da 404; una ruta del Angular, la página.
                        return ruta.substring(ruta.lastIndexOf('/') + 1).contains(".") ? null : indice;
                    }
                });
    }
}
