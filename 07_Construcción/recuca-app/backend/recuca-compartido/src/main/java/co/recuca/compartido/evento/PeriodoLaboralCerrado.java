package co.recuca.compartido.evento;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Se cerró un vínculo laboral y todo lo que colgaba de él pasa al histórico
 * (RF-EMP-12, RN-13, DEC-023).
 *
 * <p><b>Lo emite CU-017</b>, que es quien cierra el periodo, en el mismo paso en
 * que retira al empleado. No lo emite CU-127: cuando llega un reingreso el
 * periodo anterior ya está cerrado (DEC-076, que corrigió lo que Arquitectura.md
 * §4 decía).</p>
 *
 * <p>Suscriptores: documental, contratos, novedades y capacitaciones. Todos hacen
 * lo mismo —dejar de mostrar en la ficha activa lo que pertenece al periodo
 * cerrado— y ninguno borra nada: el archivado <b>no</b> es borrado. Determinada
 * información del SG-SST tiene un deber legal de conservación de veinte años
 * desde el cese de la relación laboral (Decreto 1072 de 2015,
 * art. 2.2.4.6.13).</p>
 *
 * <p>Un periodo cerrado <b>no se reabre en ninguna circunstancia</b> (RN-13), de
 * modo que no existe ni existirá un evento inverso.</p>
 */
public record PeriodoLaboralCerrado(EmpleadoId empleadoId,
                                    PeriodoLaboralId periodoLaboralId,
                                    LocalDate fechaDeCierre,
                                    Instant ocurridoEn) implements EventoDeDominio {

    public PeriodoLaboralCerrado {
        Objects.requireNonNull(empleadoId, "El empleado es obligatorio");
        Objects.requireNonNull(periodoLaboralId, "El periodo laboral es obligatorio");
        Objects.requireNonNull(fechaDeCierre, "La fecha de cierre es obligatoria");
        Objects.requireNonNull(ocurridoEn, "El instante del hecho es obligatorio");
    }
}
