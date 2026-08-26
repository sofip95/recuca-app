package co.recuca.compartido.evento;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Se terminó el vínculo laboral de un empleado (CU-017 paso 7, RN-11, RN-14).
 *
 * <p><b>Es el evento con más consecuencias del sistema.</b> Arquitectura.md §4 le
 * asigna cinco suscriptores: seguridad deshabilita la cuenta y cierra sus
 * sesiones (M01, ya construido); documental cancela las cargas en curso (M03);
 * ausentismos cancela lo pendiente de aprobación (M05); firma cancela las firmas
 * pendientes (M15); y notificaciones informa al administrador (M14).</p>
 *
 * <h2>Qué revierte el retiro y qué no (DEC-077)</h2>
 *
 * <p>Si falla <b>el suscriptor de seguridad</b>, el retiro se revierte: un
 * empleado retirado con la cuenta todavía habilitada es el estado que
 * Arquitectura.md §4 declara inválido, «no un estado transitorio aceptable». Si
 * falla cualquier otro, el retiro se confirma y el fallo se registra y se alerta:
 * una solicitud sin cancelar es un residuo subsanable.</p>
 *
 * <p>De ahí se sigue el mecanismo, y no al revés: los suscriptores se registran
 * con {@code @EventListener} <b>síncrono</b>, que participa en la transacción en
 * curso. <b>No</b> con {@code @TransactionalEventListener(AFTER_COMMIT)}, que
 * confirmaría el retiro antes de deshabilitar la cuenta.</p>
 *
 * <p><b>Y para que haya una transacción en curso a la que sumarse</b>, CU-017
 * tiene que envolver su trabajo con {@code GestorDeTransacciones}, como ya hacen
 * CU-131 y CU-132. Sin ese envoltorio el mecanismo síncrono no basta.</p>
 *
 * <p><b>Estado hoy: cero suscriptores registrados.</b> {@code
 * DeshabilitarCuentaPorRetiro} existe y funciona, pero nada lo conecta a este
 * evento todavía; la conexión se hace al construir CU-017, y el criterio de cierre
 * de M02 exige una prueba que recorra el camino completo.</p>
 */
public record EmpleadoRetirado(EmpleadoId empleadoId,
                               PeriodoLaboralId periodoLaboralId,
                               LocalDate fechaDeRetiro,
                               String motivo,
                               Instant ocurridoEn) implements EventoDeDominio {

    public EmpleadoRetirado {
        Objects.requireNonNull(empleadoId, "El empleado es obligatorio");
        Objects.requireNonNull(periodoLaboralId, "El periodo laboral es obligatorio");
        Objects.requireNonNull(fechaDeRetiro, "La fecha de retiro es obligatoria");
        Objects.requireNonNull(motivo, "CU-017 paso 2 exige el motivo del retiro");
        Objects.requireNonNull(ocurridoEn, "El instante del hecho es obligatorio");
    }
}
