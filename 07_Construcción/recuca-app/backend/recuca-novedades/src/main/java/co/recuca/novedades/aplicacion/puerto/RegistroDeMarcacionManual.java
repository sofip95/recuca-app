package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * CU-054 · escritura de {@code asistencia.marcacion} de origen manual
 * (puerto diminuto, DEC-066, mismo criterio que {@link MarcacionesDelEmpleado}).
 *
 * <p><b>Nunca toca una marcación de origen {@code DISPOSITIVO}</b> (RN-18):
 * ni {@link #existeMarcacionDeDispositivo} ni {@link #reemplazarManualesDelDia}
 * leen o escriben esas filas — la primera solo pregunta si existen, para que
 * CU-054 FE-01 pueda advertir; la segunda solo borra e inserta las que ya
 * eran de origen {@code MANUAL}.</p>
 */
public interface RegistroDeMarcacionManual {

    /** CU-054 FE-01 · si ya existe una marcación sincronizada de Hikvision ese día. */
    boolean existeMarcacionDeDispositivo(EmpleadoId empleadoId, LocalDate fecha);

    /**
     * CU-054 pasos 3 a 5, FA-01 · sustituye las marcaciones manuales de ese
     * día por las horas indicadas (entrada y salida). Es también el
     * mecanismo de corrección de FA-01: escribir de nuevo reemplaza lo que
     * el propio administrador había registrado antes, no crea un duplicado.
     */
    void reemplazarManualesDelDia(EmpleadoId empleadoId, LocalDate fecha, LocalTime horaEntrada,
                                  LocalTime horaSalida, CuentaAccesoId registradaPor);
}
