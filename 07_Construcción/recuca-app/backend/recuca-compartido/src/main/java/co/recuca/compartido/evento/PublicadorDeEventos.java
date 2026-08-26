package co.recuca.compartido.evento;

/**
 * Puerto de publicación de eventos de dominio.
 *
 * <p>Existe para que los casos de uso no conozcan {@code
 * ApplicationEventPublisher} de Spring. La regla de arquitectura «la capa de
 * aplicación no conoce Spring» se comprueba sola en cada compilación, y sin este
 * puerto habría que relajarla justo en el punto donde M02 se comunica con el
 * resto del sistema.</p>
 *
 * <p>No devuelve nada y no informa de fallos, igual que {@link
 * co.recuca.compartido.auditoria.Auditor}: si un suscriptor falla, la excepción
 * sube y la decide quien corresponda (DEC-077). Un booleano de «se publicó bien»
 * invitaría a ignorarlo.</p>
 *
 * <p><b>Que la excepción revierta el cambio depende de que haya una transacción
 * en curso</b>, y eso no ocurre solo: el caso de uso tiene que envolver su trabajo
 * con {@link co.recuca.compartido.dominio.GestorDeTransacciones}. Sin ese envoltorio,
 * cada llamada a un repositorio abre y cierra la suya, el {@code @EventListener}
 * síncrono no tiene a qué sumarse, y el retiro quedaría confirmado con la cuenta
 * todavía habilitada —el estado que {@code Arquitectura.md} §4 declara inválido—.
 * CU-017 es el primer caso de uso donde esto importa de verdad.</p>
 *
 * <p><b>Estado hoy:</b> no hay ninguna implementación de este puerto ni ningún
 * suscriptor registrado. Los tres eventos están declarados porque M02 los
 * publicará, pero {@code EmpleadoRetirado} tiene <b>cero</b> suscriptores hasta
 * que CU-017 exista y se conecte {@code DeshabilitarCuentaPorRetiro}.</p>
 */
public interface PublicadorDeEventos {
    void publicar(EventoDeDominio evento);
}
