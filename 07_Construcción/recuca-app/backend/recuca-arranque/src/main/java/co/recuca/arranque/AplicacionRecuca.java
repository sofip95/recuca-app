package co.recuca.arranque;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada. El monolito modular arranca como una sola aplicación; la
 * modularidad es de código, no de despliegue (Arquitectura.md §2, DEC-041).
 *
 * <p>{@code @EnableScheduling} habilita el primer trabajo programado del
 * sistema (CU-030, {@code arranque.tareas
 * .VerificacionDeVencimientosDocumentalesProgramada}).</p>
 */
@SpringBootApplication
@EnableScheduling
public class AplicacionRecuca {
    public static void main(String[] args) {
        SpringApplication.run(AplicacionRecuca.class, args);
    }
}
