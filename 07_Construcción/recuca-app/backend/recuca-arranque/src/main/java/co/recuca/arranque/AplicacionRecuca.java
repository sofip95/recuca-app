package co.recuca.arranque;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada. El monolito modular arranca como una sola aplicación; la
 * modularidad es de código, no de despliegue (Arquitectura.md §2, DEC-041).
 */
@SpringBootApplication
public class AplicacionRecuca {
    public static void main(String[] args) {
        SpringApplication.run(AplicacionRecuca.class, args);
    }
}
