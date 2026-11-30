package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.ResultadoDeCorreo;
import co.recuca.capacitaciones.dominio.ResultadoDeNotificacion;
import co.recuca.capacitaciones.dominio.TipoDeConvocatoria;
import co.recuca.compartido.dominio.EmpleadoId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Los avisos de M09: la convocatoria con el QR (CU-074, RF-CAP-05,
 * RF-NOT-05), la inducción pendiente y el resultado de la inducción al
 * administrador (CU-082 paso 6).
 *
 * <p>La implementación usa la bandeja interna de M14 (CU-119) y el correo
 * SMTP (DEC-205). <b>Nunca lanza</b>: devuelve el resultado de cada canal
 * para que el envío a los demás destinatarios no se interrumpa (CU-074
 * FE-02).</p>
 */
public interface AvisosDeCapacitacion {

    record DatosDeConvocatoria(TipoDeConvocatoria tipo, long sesionId, String actividad, LocalDate fecha,
                               Instant ventanaInicio, Instant ventanaFin, String enlace, byte[] qrPng,
                               ActorDeLaOperacion actor) {}

    record ResultadoDeEnvio(ResultadoDeNotificacion notificacion, ResultadoDeCorreo correo, String detalle) {}

    ResultadoDeEnvio convocar(EmpleadosParaCapacitaciones.Empleado destinatario, DatosDeConvocatoria datos);

    void induccionPendiente(EmpleadoId empleado, long induccionId, String nombreInduccion, ActorDeLaOperacion actor);

    void resultadoDeInduccion(long resultadoId, String empleado, String induccion, BigDecimal puntaje,
                              Boolean apruebaMinimo, ActorDeLaOperacion actor);
}
