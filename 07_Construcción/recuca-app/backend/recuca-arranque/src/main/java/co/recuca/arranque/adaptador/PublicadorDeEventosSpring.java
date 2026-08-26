package co.recuca.arranque.adaptador;

import co.recuca.compartido.evento.EventoDeDominio;
import co.recuca.compartido.evento.PublicadorDeEventos;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Publica los eventos de dominio con el mecanismo de Spring.
 *
 * <h2>Por qué esto y no una cola de mensajes</h2>
 *
 * <p>Recuca es un <b>monolito modular</b> (DEC-041): todos los módulos viven en el
 * mismo proceso y comparten la misma base de datos. Una cola —RabbitMQ, Kafka—
 * añadiría una pieza de infraestructura que instalar, vigilar y respaldar para
 * comunicar dos clases que están a un salto de método de distancia, y sobre todo
 * <b>rompería lo único que aquí importa</b>: que el efecto ocurra dentro de la
 * misma transacción que el hecho.</p>
 *
 * <h2>Síncrono, y de eso depende la corrección</h2>
 *
 * <p>{@code ApplicationEventPublisher} entrega el evento a los
 * {@code @EventListener} <b>en el mismo hilo y sin volver hasta que terminan</b>.
 * Eso tiene tres consecuencias que son exactamente las que
 * {@code Arquitectura.md} §4 pide:</p>
 *
 * <ol>
 *   <li>Los suscriptores participan en la transacción en curso. Si uno falla y
 *       deja escapar la excepción, todo se revierte.</li>
 *   <li>Los suscriptores <b>ven</b> lo que la transacción acaba de escribir y
 *       todavía no ha confirmado. Sin eso, el suscriptor de M01 comprobaría el
 *       estado del empleado y lo vería como estaba antes.</li>
 *   <li>El caso de uso no continúa hasta que todos terminaron, de modo que puede
 *       auditar el resultado real.</li>
 * </ol>
 *
 * <p><b>Lo que NO se usa es {@code @TransactionalEventListener(AFTER_COMMIT)}</b>,
 * que es la anotación que primero viene a la mente para eventos: difiere el efecto
 * a después de confirmar, y con ella el retiro quedaría hecho con la cuenta aún
 * habilitada —el estado que la arquitectura declara inválido—. Si algún día
 * hicieran falta efectos diferidos, la vía es el patrón <i>outbox</i> que la
 * propia nota de consistencia contempla, no el listener posterior al commit.</p>
 *
 * <p><b>Este adaptador no captura nada</b>, y es deliberado: quién debe tragarse
 * su propia excepción es decisión de cada suscriptor, no del publicador. Un
 * {@code try/catch} aquí las tragaría todas y haría imposible que el fallo del
 * suscriptor de seguridad reviertiera el retiro (DEC-077).</p>
 */
@Component
public class PublicadorDeEventosSpring implements PublicadorDeEventos {

    private final ApplicationEventPublisher publicador;

    public PublicadorDeEventosSpring(ApplicationEventPublisher publicador) {
        this.publicador = publicador;
    }

    @Override
    public void publicar(EventoDeDominio evento) {
        publicador.publishEvent(evento);
    }
}
