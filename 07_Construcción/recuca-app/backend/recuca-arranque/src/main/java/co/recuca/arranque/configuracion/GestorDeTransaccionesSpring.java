package co.recuca.arranque.configuracion;

import co.recuca.compartido.dominio.GestorDeTransacciones;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Supplier;

/**
 * Implementación del puerto de transacciones con Spring.
 *
 * <p>Es el único sitio donde {@code @Transactional} envuelve la lógica de un caso
 * de uso, y por eso está aquí y no en la capa de aplicación: así los casos de uso
 * siguen sin conocer Spring y la regla de ArchUnit que lo comprueba sigue siendo
 * verdad.</p>
 *
 * <p>{@code REQUIRED} y no {@code REQUIRES_NEW}: si ya hay una transacción en
 * curso —porque un caso de uso invocó a otro— el bloque se une a ella en lugar de
 * abrir una segunda. Con {@code REQUIRES_NEW}, CU-017 y el suscriptor que
 * deshabilita la cuenta acabarían en transacciones distintas y el fallo de uno no
 * revertiría al otro, que es justo lo que DEC-077 prohíbe.</p>
 */
@Component
public class GestorDeTransaccionesSpring implements GestorDeTransacciones {

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public <T> T enTransaccion(Supplier<T> bloque) {
        return bloque.get();
    }
}
