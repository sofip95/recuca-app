package co.recuca.notificaciones.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * CU-119 FA-01 (RF-USR-15) · el correo adicional para las notificaciones de
 * seguridad dirigidas al administrador. Es la única excepción al canal
 * interno de RF-NOT-06.
 *
 * <p><b>Nunca lanza.</b> FE-02 exige que un fallo de envío no revierta ni
 * interrumpa la notificación interna, que ya quedó guardada: el adaptador
 * captura sus propios errores y los registra por su cuenta (mismo criterio
 * que {@code AuditorJdbc}, que nunca deja que un fallo de auditoría tumbe la
 * operación que audita).</p>
 */
public interface CorreoDeNotificacion {

    void enviar(CuentaAccesoId destinatarioCuentaId, String asunto, String cuerpo);
}
