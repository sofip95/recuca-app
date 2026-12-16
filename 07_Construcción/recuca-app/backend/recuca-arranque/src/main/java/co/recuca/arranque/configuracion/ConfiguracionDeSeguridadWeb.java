package co.recuca.arranque.configuracion;

import co.recuca.arranque.web.FiltroDeSesion;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
@EnableWebSecurity
// Habilita @PreAuthorize en los controladores. Sin esta anotación, las
// anotaciones de los controladores se ignoran EN SILENCIO y todo endpoint queda
// accesible para cualquier sesión autenticada: es un fallo abierto que no
// produce ningún error visible.
//
// Por eso lo verifica SeguridadWebDeM02Test.elEmpleadoNoAdministra, que pide por
// HTTP real un endpoint de administrador con un token de empleado y exige un 403.
// Si esta anotación desapareciera, esa prueba recibiría un 200. Es la única forma
// de detectarlo: ninguna prueba que invoque los casos de uso por inyección pasa
// por la cadena de seguridad.
@EnableMethodSecurity
public class ConfiguracionDeSeguridadWeb {

    /**
     * Codificador con delegación por prefijo: el hash guarda escrito qué
     * algoritmo lo generó, de modo que cambiar de bcrypt a Argon2id no invalida
     * lo ya almacenado. El predeterminado de Spring Security es bcrypt, que es
     * lo que RF-USR-08 admite.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain cadena(HttpSecurity http, FiltroDeSesion filtroDeSesion) throws Exception {
        return http
                // Sin estado en el servidor de aplicaciones: la sesión vive en la
                // tabla seguridad.sesion, no en la HttpSession. Es lo que permite
                // que RF-USR-11 cierre sesiones de inmediato y lo que hace que
                // varias instancias puedan atender al mismo usuario.
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // CSRF deshabilitado porque la autenticación va por cabecera
                // Authorization y no por cookie: sin cookie de sesión no hay
                // envío automático desde otro origen, que es el vector que CSRF
                // protege. Si algún día el token pasa a una cookie, esto debe
                // volver a activarse.
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(reglas -> reglas
                        // Los tres endpoints que NO pueden exigir sesión, por definición:
                        // iniciar sesión, recuperar la contraseña olvidada (CU-128) y
                        // aprovisionar la primera cuenta del sistema (CU-133).
                        .requestMatchers("/api/seguridad/sesiones").permitAll()
                        .requestMatchers("/api/seguridad/recuperacion", "/api/seguridad/recuperacion/**").permitAll()
                        .requestMatchers("/api/seguridad/aprovisionamiento").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/**", "/actuator/**", "/error").authenticated()
                        // Todo lo demás es el Angular compilado (DEC-210): HTML, JS y CSS
                        // públicos, como en cualquier sitio. Los datos siguen detrás de
                        // /api/**, que exige sesión.
                        .anyRequest().permitAll())

                // HSTS: el navegador recuerda durante un año que este dominio solo
                // se sirve por HTTPS, y a partir de la primera visita ni siquiera
                // intenta el http:// —ni aunque el usuario lo teclee o siga un
                // enlace antiguo—. Cierra la ventana del primer salto, que es
                // donde un atacante en la red podría interceptar la credencial
                // antes de que la redirección a https ocurra (OWASP A02).
                //
                // Solo tiene efecto si la petición llega como https, y llega
                // porque forward-headers-strategy hace que Spring lea el
                // X-Forwarded-Proto que pone el proxy (DEC-081).
                .headers(h -> h
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31_536_000))
                        // El sistema es una API JSON: nada que deba mostrarse
                        // dentro de un marco de otro sitio.
                        .frameOptions(f -> f.deny()))

                .exceptionHandling(e -> e.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

                .addFilterBefore(filtroDeSesion, UsernamePasswordAuthenticationFilter.class)

                // HTTP Basic y el formulario de acceso quedan DESACTIVADOS. Con
                // httpBasic activo y sin ningún UserDetailsService declarado,
                // Spring Boot crea por su cuenta un usuario en memoria con
                // contraseña aleatoria y lo imprime en el arranque: una segunda
                // vía de autenticación que ningún requisito pide y que nadie
                // vigila. La única entrada es el token de sesión de RF-USR-10.
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .build();
    }
}
