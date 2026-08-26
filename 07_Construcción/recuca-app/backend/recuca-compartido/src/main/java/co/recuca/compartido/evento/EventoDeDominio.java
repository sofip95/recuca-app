package co.recuca.compartido.evento;

import java.time.Instant;

/**
 * Marca de los hechos de negocio que cruzan la frontera de un contexto.
 *
 * <p>Viven en el núcleo compartido y no en el módulo que los publica, y la razón
 * es la que sostiene toda la separación entre contextos: si {@code
 * EmpleadoRetirado} viviera en {@code recuca-empleados}, el módulo de seguridad
 * tendría que declararlo como dependencia de compilación para poder suscribirse,
 * y la frontera entre M01 y M02 sería una intención del autor en vez de un hecho
 * que ArchUnit puede comprobar (Arquitectura.md §3 y §4).</p>
 *
 * <p><b>Un evento es un hecho consumado, no una orden.</b> Se nombra en pasado y
 * describe lo que ocurrió; quien lo publica no sabe ni le importa quién lo
 * escucha ni qué hará. Por eso ninguno lleva campos pensados para un suscriptor
 * concreto: en cuanto un evento carga un dato «para que documental sepa qué
 * hacer», ha dejado de ser un evento y es una llamada disfrazada.</p>
 */
public interface EventoDeDominio {

    /** Instante en que ocurrió el hecho, no en que se publicó el evento. */
    Instant ocurridoEn();
}
