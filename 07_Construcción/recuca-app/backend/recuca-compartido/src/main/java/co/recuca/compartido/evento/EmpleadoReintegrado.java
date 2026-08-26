package co.recuca.compartido.evento;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Una persona previamente retirada volvió a vincularse (CU-127 paso 7, RN-13).
 *
 * <p>Dos suscriptores, según Arquitectura.md §4: seguridad rehabilita la cuenta y
 * reemite la credencial inicial —<b>ese consumidor ya existe</b>, es el FA-02 de
 * {@code CrearCuentaDeEmpleado}, escrito antes que su publicador—; y documental
 * genera desde cero las obligaciones documentales del nuevo vínculo (RF-EMP-10),
 * que llega con M03.</p>
 *
 * <p><b>El reingreso no crea un empleado nuevo.</b> RN-01 y RN-13: se reactiva el
 * registro existente asociado a esa cédula. Por eso el evento lleva el mismo
 * {@code empleadoId} de siempre y un {@code periodoLaboralId} distinto: lo que
 * nace es el vínculo, no la persona.</p>
 */
public record EmpleadoReintegrado(EmpleadoId empleadoId,
                                  PeriodoLaboralId periodoLaboralNuevoId,
                                  int numeroDeVinculo,
                                  LocalDate fechaDeReingreso,
                                  Instant ocurridoEn) implements EventoDeDominio {

    public EmpleadoReintegrado {
        Objects.requireNonNull(empleadoId, "El empleado es obligatorio");
        Objects.requireNonNull(periodoLaboralNuevoId, "El periodo laboral nuevo es obligatorio");
        Objects.requireNonNull(fechaDeReingreso, "La fecha de reingreso es obligatoria");
        Objects.requireNonNull(ocurridoEn, "El instante del hecho es obligatorio");
        if (numeroDeVinculo < 2) {
            // El primero lo abre CU-007 y no produce reingreso: si aquí llega un 1,
            // alguien está emitiendo este evento en el registro inicial (DEC-076).
            throw new IllegalArgumentException(
                    "Un reingreso abre al menos el vínculo número 2; llegó " + numeroDeVinculo);
        }
    }
}
