package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Resultado de una inducción, único por periodo laboral (INV-IND-02): quien
 * reingresa la presenta de nuevo (CU-082 FA-01).
 */
public record ResultadoDeInduccion(Long id, long induccionId, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                   Instant presentadaEn, BigDecimal puntaje, Boolean apruebaMinimo,
                                   OrigenDeResultadoDeInduccion origen, CuentaAccesoId registradoPor,
                                   Long cuestionarioId, String motivoRegistroManual) {}
