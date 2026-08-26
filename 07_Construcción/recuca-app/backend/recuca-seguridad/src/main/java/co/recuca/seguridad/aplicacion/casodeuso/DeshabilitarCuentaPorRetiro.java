package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.*;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.aplicacion.puerto.NotificadorDeSeguridad;
import co.recuca.seguridad.aplicacion.puerto.SesionRepositorio;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.Rol;

import java.util.Optional;

/**
 * CU-004 · Deshabilitar cuenta de acceso.
 *
 * <p>Trazabilidad: RF-USR-04, RF-USR-11, RN-07, RN-11, RN-14, RN-19.</p>
 *
 * <p><b>No lo inicia una persona.</b> Se dispara con el evento de dominio
 * {@code EmpleadoRetirado} que emite CU-017, y esa indirección es deliberada:
 * una llamada directa acoplaría el módulo de empleados al de seguridad, en
 * contra de las fronteras de Arquitectura.md §3.</p>
 *
 * <p><b>Prioridades ante un fallo parcial.</b> Si <i>este</i> suscriptor falla, el
 * retiro <b>se revierte</b>: CU-017 FE-03 y Arquitectura.md §4 coinciden en que un
 * empleado retirado con la cuenta todavía habilitada es un estado inválido del
 * sistema, «no un estado transitorio aceptable». Si falla cualquiera de los otros
 * suscriptores —cancelar solicitudes, ausentismos o firmas—, el sistema lo registra
 * y alerta (CU-017 paso 9) pero <b>no revierte</b>: una solicitud sin cancelar es un
 * residuo subsanable, no un estado inválido.
 *
 * <p><b>Precisión sobre el origen de ese criterio.</b> CU-017 FE-03 está redactado
 * para el fallo <i>de la emisión</i> del evento y no distingue entre suscriptores;
 * la distinción anterior la fija el §5.3 del documento de arranque de M02 y quedó
 * registrada como DEC-077. Antes, este javadoc afirmaba que «el criterio es
 * explícito en el caso de uso», y no lo era.</p>
 *
 * <p><b>Lo que este caso de uso NO hace todavía:</b> cancelar las solicitudes,
 * ausentismos y firmas en curso pertenece a módulos que aún no existen (M03, M05,
 * M15) y avisar al administrador, a M14. M02 <b>no</b> es suscriptor de este evento:
 * es su publicador, y cancelar sus propias solicitudes es un efecto interno de
 * CU-017. Aquí se cubre la parte de seguridad, que es la prioritaria.</p>
 */
public class DeshabilitarCuentaPorRetiro {

    private final CuentaAccesoRepositorio cuentas;
    private final SesionRepositorio sesiones;
    private final NotificadorDeSeguridad notificador;
    private final Auditor auditor;

    public DeshabilitarCuentaPorRetiro(CuentaAccesoRepositorio cuentas, SesionRepositorio sesiones,
                                       NotificadorDeSeguridad notificador, Auditor auditor) {
        this.cuentas = cuentas;
        this.sesiones = sesiones;
        this.notificador = notificador;
        this.auditor = auditor;
    }

    public record Resultado(boolean habiaCuenta, int sesionesCerradas) {}

    public Resultado ejecutar(EmpleadoId empleadoId, String motivoDelRetiro) {
        Optional<CuentaAcceso> encontrada = cuentas.porEmpleado(empleadoId);
        if (encontrada.isEmpty()) {
            // Un empleado sin cuenta es un estado válido y frecuente (DEC-017):
            // no es un error y no debe interrumpir el retiro.
            return new Resultado(false, 0);
        }

        CuentaAcceso cuenta = encontrada.get();
        cuenta.deshabilitar();
        CuentaAcceso persistida = cuentas.guardar(cuenta);

        int cerradas = sesiones.eliminarTodasDeLaCuenta(persistida.id().orElseThrow());

        // registrarConLaOperacion y no registrar (DEC-084, DEC-092). Este caso de
        // uso no se ejecuta solo: lo dispara el evento EmpleadoRetirado DENTRO de
        // la transacción de CU-017, y si esa transacción se revierte, este asiento
        // tiene que revertirse con ella. Con la escritura en transacción propia,
        // un retiro revertido dejaría en la bitácora —que es inalterable y de
        // retención indefinida— la afirmación de que la cuenta se deshabilitó,
        // sobre una cuenta que sigue habilitada.
        //
        // Es el ÚNICO asiento de M01 que se cambia, porque es el único que se
        // ejecuta dentro de la transacción de otro módulo. Los demás siguen como
        // estaban, con la revisión pendiente que DEC-084 dejó registrada.
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.CUENTA_DESHABILITADA, ResultadoDeLaAccion.EXITOSO,
                "cuenta_acceso", persistida.id().map(CuentaAccesoId::valor).orElse(null),
                null, Rol.ADMINISTRADOR.name(), false, empleadoId,
                null, null,
                "Retiro del empleado: " + motivoDelRetiro + ". Sesiones cerradas: " + cerradas,
                OrigenDelCambio.SISTEMA, null));

        notificador.cuentaDeshabilitadaPorRetiro(persistida, cerradas);
        return new Resultado(true, cerradas);
    }
}
