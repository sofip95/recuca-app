package co.recuca.compartido.dominio;

import java.util.function.Supplier;

/**
 * Puerto de demarcación transaccional.
 *
 * <h2>Por qué existe este puerto en vez de una anotación</h2>
 *
 * <p>Lo natural sería poner {@code @Transactional} en el caso de uso. No se puede:
 * la regla de arquitectura «la capa de aplicación no conoce Spring» se comprueba
 * sola en cada compilación, y esa anotación la rompería justo en las clases que
 * gobiernan las reglas de negocio.</p>
 *
 * <p>Sin demarcación, cada llamada a un repositorio abre su propia transacción, y
 * eso tiene dos consecuencias que no son teóricas:</p>
 *
 * <ol>
 *   <li><b>Lectura-modificación-escritura deja de ser atómica.</b> Si dos
 *       administradores tocan el mismo cargo a la vez, el segundo en guardar
 *       reescribe todas las columnas con lo que leyó antes y deshace en silencio
 *       el cambio del primero, con las dos operaciones registradas como exitosas
 *       en la bitácora.</li>
 *   <li><b>La auditoría se desacopla del cambio.</b> {@link
 *       co.recuca.compartido.auditoria.Auditor} declara que «RN-07 no admite “se
 *       auditó salvo cuando falló”», y con transacciones independientes el cambio
 *       puede quedar confirmado y el asiento no.</li>
 * </ol>
 *
 * <p>Y hay un tercer motivo, el que decide el diseño de M02: DEC-077 exige que un
 * fallo del suscriptor de seguridad <b>revierta</b> el retiro de un empleado. Un
 * {@code @EventListener} síncrono solo puede revertirlo si hay una transacción en
 * curso a la que sumarse. Sin este puerto, CU-017 emitiría su evento fuera de
 * transacción y el estado que {@code Arquitectura.md} §4 declara inválido —un
 * empleado retirado con la cuenta todavía habilitada— sería alcanzable.</p>
 */
public interface GestorDeTransacciones {

    /** Ejecuta el bloque dentro de una única transacción y devuelve su resultado. */
    <T> T enTransaccion(Supplier<T> bloque);

    /** Variante para bloques que no devuelven nada. */
    default void enTransaccion(Runnable bloque) {
        enTransaccion(() -> {
            bloque.run();
            return null;
        });
    }
}
