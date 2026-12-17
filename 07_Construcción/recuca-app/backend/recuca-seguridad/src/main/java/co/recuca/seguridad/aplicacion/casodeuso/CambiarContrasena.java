package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.*;

import java.util.List;

/**
 * CU-129 · Cambiar la contraseña propia.
 *
 * <p>Trazabilidad: RF-USR-08 (política y no reutilización), RF-USR-13 (es la
 * única operación admitida mientras el cambio obligatorio esté pendiente),
 * RN-07, RN-20.</p>
 *
 * <p><b>Este caso de uso NO cierra las demás sesiones del usuario</b>, a
 * diferencia de CU-128. La distinción la fija la especificación y tiene
 * fundamento: en CU-128 el cierre protege frente al acceso no autorizado que
 * motivó la recuperación, mientras que aquí el usuario acaba de acreditar su
 * identidad con la contraseña actual. Cerrarle sus otras sesiones sería una
 * molestia sin beneficio de seguridad.</p>
 *
 * <p>Lo que sí ocurre es lo contrario: si la sesión venía restringida por el
 * cambio obligatorio pendiente (RN-20), completar el cambio la <b>eleva a
 * plena</b> y el usuario continúa sin volver a autenticarse.</p>
 */
public class CambiarContrasena {

    private final CuentaAccesoRepositorio cuentas;
    private final SesionRepositorio sesiones;
    private final ContrasenaAnteriorRepositorio historial;
    private final CifradorDeContrasenas cifrador;
    private final ListaDeContrasenasComprometidas listaNegra;
    private final ProveedorDeCredencialesIniciales credenciales;
    private final PoliticaContrasena politica;
    private final NotificadorDeSeguridad notificador;
    private final Auditor auditor;

    public CambiarContrasena(CuentaAccesoRepositorio cuentas, SesionRepositorio sesiones,
                             ContrasenaAnteriorRepositorio historial, CifradorDeContrasenas cifrador,
                             ListaDeContrasenasComprometidas listaNegra,
                             ProveedorDeCredencialesIniciales credenciales,
                             PoliticaContrasena politica, NotificadorDeSeguridad notificador,
                             Auditor auditor) {
        this.cuentas = cuentas;
        this.sesiones = sesiones;
        this.historial = historial;
        this.cifrador = cifrador;
        this.listaNegra = listaNegra;
        this.credenciales = credenciales;
        this.politica = politica;
        this.notificador = notificador;
        this.auditor = auditor;
    }

    public record Peticion(CuentaAccesoId cuentaId,
                           ContrasenaEnClaro contrasenaActual,
                           ContrasenaEnClaro contrasenaNueva,
                           String huellaDeLaSesionEnCurso) {}

    /**
     * @return true si la sesión en curso pasó de restringida a plena
     */
    public boolean ejecutar(Peticion peticion) {
        CuentaAcceso cuenta = cuentas.porId(peticion.cuentaId())
                .orElseThrow(() -> new RecursoNoEncontrado("La cuenta no existe."));

        // Exigir la contraseña actual impide que una sesión secuestrada cambie
        // la contraseña y expulse al titular.
        if (!cifrador.coincide(peticion.contrasenaActual(), cuenta.contrasenaHash())) {
            auditor.registrar(asiento(AccionAuditable.CONTRASENA_MODIFICADA,
                    ResultadoDeLaAccion.FALLIDO, cuenta, "Contraseña actual incorrecta"));
            // 409 y no 401 (DEC-214): la sesión sigue siendo válida. Con 401 el
            // cliente la daba por vencida y echaba a la persona al ingreso.
            throw new ReglaDeNegocioViolada("CONTRASENA_ACTUAL_INCORRECTA",
                    "La contraseña actual no es correcta.");
        }

        List<ContrasenaHash> anteriores = historial.ultimasDeLaCuenta(
                peticion.cuentaId(), PoliticaContrasena.CONTRASENAS_ANTERIORES_VETADAS);

        boolean repiteAnterior = cifrador.coincide(peticion.contrasenaNueva(), cuenta.contrasenaHash())
                || anteriores.stream().anyMatch(h -> cifrador.coincide(peticion.contrasenaNueva(), h));

        String documento = cuenta.empleadoId()
                .flatMap(credenciales::documentoDelTitular)
                .orElse(null);

        politica.exigirCumplimiento(
                peticion.contrasenaNueva(),
                listaNegra.estaComprometida(peticion.contrasenaNueva()),
                repiteAnterior,
                documento);

        boolean veniaRestringida = cuenta.cambioObligatorioPendiente();

        ContrasenaHash anterior = cuenta.contrasenaHash();
        ContrasenaHash nuevo = cifrador.cifrar(peticion.contrasenaNueva());

        cuenta.cambiarContrasena(nuevo);
        cuentas.guardar(cuenta);

        historial.registrar(peticion.cuentaId(), anterior,
                PoliticaContrasena.CONTRASENAS_ANTERIORES_VETADAS);

        // CU-129 paso 9: la sesión restringida se eleva a plena. Se hace
        // sustituyendo la sesión y no mutándola porque el tipo de sesión es
        // inmutable en el agregado: una sesión que cambia de tipo a mitad de
        // vida sería indistinguible de una que nació plena, y el rastro de que
        // hubo una restricción se perdería.
        boolean elevada = false;
        if (veniaRestringida && peticion.huellaDeLaSesionEnCurso() != null) {
            elevada = sesiones.elevarAPlena(peticion.huellaDeLaSesionEnCurso());
        }

        auditor.registrar(asiento(AccionAuditable.CONTRASENA_MODIFICADA,
                ResultadoDeLaAccion.EXITOSO, cuenta,
                veniaRestringida ? "Cambio obligatorio de la credencial inicial completado" : null));

        // CU-129 paso 8: se notifica al titular. Es lo que le permite detectar
        // que alguien le cambió la contraseña si no fue él.
        notificador.contrasenaModificada(cuenta);

        return elevada;
    }

    private AsientoAuditoria asiento(AccionAuditable accion, ResultadoDeLaAccion resultado,
                                     CuentaAcceso cuenta, String motivo) {
        return new AsientoAuditoria(accion, resultado, "cuenta_acceso",
                cuenta.id().map(CuentaAccesoId::valor).orElse(null),
                cuenta.id().orElse(null),
                cuenta.rol().name(),
                cuenta.esDeRespaldo(),
                cuenta.empleadoId().orElse(null),
                null, null,     // Anexo H: ni el hash anterior ni el nuevo entran en la bitácora
                motivo, OrigenDelCambio.SISTEMA, null);
    }
}
