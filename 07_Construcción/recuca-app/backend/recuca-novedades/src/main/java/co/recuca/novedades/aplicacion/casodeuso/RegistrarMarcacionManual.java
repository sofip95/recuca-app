package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.novedades.aplicacion.puerto.RegistroDeMarcacionManual;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * CU-054 · Registrar manualmente asistencia (rama de marcación; la rama de
 * novedad delega en CU-040/CU-044, que ya la construyen — el paso 4 del
 * flujo principal literalmente dice «el sistema abre CU-040», no es una
 * operación nueva).
 *
 * <p>Trazabilidad: RF-TIE-01, RF-TIE-04 · RN-07, RN-11, RN-17 (el registro
 * manual no implica evaluación de cumplimiento), RN-18 (las marcaciones de
 * Hikvision no se alteran; esta clase nunca las toca, ver {@link
 * RegistroDeMarcacionManual}).</p>
 *
 * <h2>FE-01, advertir sin bloquear — mismo mecanismo que CU-040 FE-03</h2>
 *
 * <p>{@code confirmarSincronizada} es lo que hace real «advierte... y
 * solicita confirmación antes de agregar una marcación manual adicional».
 * </p>
 */
public class RegistrarMarcacionManual {

    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final RegistroDeMarcacionManual registro;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public RegistrarMarcacionManual(PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                    RegistroDeMarcacionManual registro, Auditor auditor,
                                    GestorDeTransacciones transacciones, Reloj reloj) {
        this.periodoVigente = periodoVigente;
        this.registro = registro;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public void ejecutar(EmpleadoId empleadoId, LocalDate fecha, LocalTime horaEntrada, LocalTime horaSalida,
                         boolean confirmarSincronizada, ActorDeLaOperacion actor) {
        if (fecha.isAfter(reloj.hoy())) {
            // FE-02: las novedades sí admiten fecha futura (unas vacaciones se
            // registran con antelación); una marcación, no — describe un hecho
            // que todavía no ocurrió.
            throw new ReglaDeNegocioViolada("FECHA_FUTURA",
                    "No se admiten marcaciones en fechas futuras (CU-054 FE-02).");
        }
        periodoVigente.de(empleadoId).orElseThrow(() -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                "El empleado está retirado; no procede el registro (RN-11, CU-054 FE-03)."));

        if (!confirmarSincronizada && registro.existeMarcacionDeDispositivo(empleadoId, fecha)) {
            throw new ReglaDeNegocioViolada("MARCACION_DE_DISPOSITIVO_EXISTENTE",
                    "Ya existe un registro sincronizado de Hikvision ese día (CU-054 FE-01). "
                    + "Confirme para agregar la marcación manual de todos modos.");
        }

        transacciones.enTransaccion(() -> {
            registro.reemplazarManualesDelDia(empleadoId, fecha, horaEntrada, horaSalida, actor.cuentaId());
            auditar(empleadoId, fecha, horaEntrada, horaSalida, actor);
            return null;
        });
    }

    private void auditar(EmpleadoId empleadoId, LocalDate fecha, LocalTime horaEntrada, LocalTime horaSalida,
                         ActorDeLaOperacion actor) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.MARCACION_MANUAL_REGISTRADA,
                ResultadoDeLaAccion.EXITOSO,
                "marcacion",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                empleadoId,
                null,
                Instantanea.de()
                        .con("fecha", fecha.toString())
                        .con("horaEntrada", horaEntrada.toString())
                        .con("horaSalida", horaSalida.toString())
                        .json(),
                "Registro manual de marcación desde el calendario (CU-054)",
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }
}
