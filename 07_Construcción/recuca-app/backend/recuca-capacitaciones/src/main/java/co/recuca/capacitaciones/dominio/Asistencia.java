package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Asistencia de un empleado a una sesión, con el resultado del quiz embebido
 * (CU-075, CU-077, CU-079). Las columnas del resultado son nulas mientras el
 * quiz no se responda: abandonar el quiz no borra la asistencia (INV-ASI-A-06).
 *
 * <p>Pertenece al periodo laboral vigente del empleado (RN-13, criterio C7).</p>
 */
public record Asistencia(Long id, long sesionId, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                         Instant registradaEn, OrigenDeAsistencia origen, boolean adicionalAlPublico,
                         CuentaAccesoId registradaPor, String motivoRegistroManual, Long cuestionarioId,
                         BigDecimal puntaje, Boolean apruebaMinimo, Instant respondidoEn) {

    /** CU-075 paso 6 · a nombre del usuario autenticado, sin datos digitados. */
    public static Asistencia porQr(long sesionId, EmpleadoId empleado, PeriodoLaboralId periodo, Instant ahora,
                                   boolean adicional) {
        return new Asistencia(null, sesionId, empleado, periodo, ahora, OrigenDeAsistencia.CONFIRMADO_POR_QR,
                adicional, null, null, null, null, null, null);
    }

    /** CU-079 paso 5 · de origen manual, con el administrador que la registró (RF-CAP-11). */
    public static Asistencia manual(long sesionId, EmpleadoId empleado, PeriodoLaboralId periodo, Instant ahora,
                                    boolean adicional, CuentaAccesoId administrador, String motivo) {
        String m = motivo == null || motivo.isBlank() ? null : motivo.strip();
        if (m != null && m.length() > 500) {
            throw new ReglaDeNegocioViolada("MOTIVO_DEMASIADO_LARGO", "El motivo no puede pasar de 500 caracteres.");
        }
        return new Asistencia(null, sesionId, empleado, periodo, ahora, OrigenDeAsistencia.REGISTRADO_MANUALMENTE,
                adicional, administrador, m, null, null, null, null);
    }

    public boolean quizRespondido() {
        return respondidoEn != null;
    }
}
