package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.*;
import co.recuca.seguridad.dominio.error.CredencialInicialCaducada;
import co.recuca.seguridad.dominio.error.CredencialesInvalidas;

import java.time.Instant;
import java.util.Optional;

/**
 * CU-001 · Iniciar sesión.
 *
 * <p>Trazabilidad: RF-USR-01 (el correo es el identificador), RF-USR-09
 * (bloqueo por intentos), RF-USR-10 (sesión con token invalidable en servidor),
 * RF-USR-13 (credencial inicial), RF-USR-14 (aviso de uso de la cuenta de
 * respaldo), RN-07 (auditoría), RN-20 (sesión restringida).</p>
 */
public class AutenticarCuenta {

    private final CuentaAccesoRepositorio cuentas;
    private final SesionRepositorio sesiones;
    private final CifradorDeContrasenas cifrador;
    private final GeneradorDeTokens tokens;
    private final NotificadorDeSeguridad notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public AutenticarCuenta(CuentaAccesoRepositorio cuentas, SesionRepositorio sesiones,
                            CifradorDeContrasenas cifrador, GeneradorDeTokens tokens,
                            NotificadorDeSeguridad notificador, Auditor auditor, Reloj reloj) {
        this.cuentas = cuentas;
        this.sesiones = sesiones;
        this.cifrador = cifrador;
        this.tokens = tokens;
        this.notificador = notificador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    public record Peticion(String correo, ContrasenaEnClaro contrasena, String direccionOrigen) {}

    public record Respuesta(TokenDeSesion token, TipoSesion tipoSesion, Rol rol,
                            boolean debeCambiarContrasena, Instant expiraEn) {}

    public Respuesta ejecutar(Peticion peticion) {
        Instant ahora = reloj.ahora();
        IdentificadorAcceso identificador = IdentificadorAcceso.de(peticion.correo());

        Optional<CuentaAcceso> encontrada = cuentas.porIdentificador(identificador);
        if (encontrada.isEmpty()) {
            // Se audita el intento pero NO se distingue del fallo de contraseña
            // en la respuesta al cliente. Un correo inexistente y una contraseña
            // errónea deben ser indistinguibles desde fuera (OWASP A07).
            auditarFallo(null, peticion.direccionOrigen(), "Identificador no registrado");
            throw new CredencialesInvalidas();
        }

        CuentaAcceso cuenta = encontrada.get();

        // ORDEN DE LOS PASOS 4 A 6 DE CU-001, y es lo contrario de lo que la
        // intuición sugiere: PRIMERO se valida la contraseña y solo DESPUÉS se
        // revela el estado de la cuenta. Comprobar antes el bloqueo ahorraría
        // una verificación de hash, pero a cambio respondería «cuenta bloqueada»
        // a quien teclee cualquier contraseña, confirmando que ese correo existe.
        // Es el vector de enumeración que RF-USR-06 prohíbe, y no caduca a los
        // quince minutos como sí caduca el bloqueo.
        if (!cifrador.coincide(peticion.contrasena(), cuenta.contrasenaHash())) {
            cuenta.registrarIntentoFallido(ahora);
            cuentas.guardar(cuenta);
            auditarFallo(cuenta, peticion.direccionOrigen(), "Contraseña incorrecta");

            if (cuenta.acabaDeQuedarBloqueada(ahora)) {
                auditor.registrar(asiento(AccionAuditable.CUENTA_BLOQUEADA,
                        ResultadoDeLaAccion.EXITOSO, cuenta, peticion.direccionOrigen(),
                        "Umbral de intentos fallidos alcanzado (RF-USR-09)"));
                notificador.cuentaBloqueadaPorIntentos(cuenta);
            }
            throw new CredencialesInvalidas();
        }

        // Contraseña correcta. Ahora sí se puede decir por qué no entra, porque
        // quien llega aquí ya demostró conocer la credencial de esa cuenta.
        // Lanza CuentaBloqueada, CuentaDeshabilitada o CredencialInicialCaducada
        // (CU-001 FE-03, FE-04 y FE-05, todos «con credenciales correctas»).
        try {
            cuenta.exigirQuePuedeAbrirSesion(ahora);
        } catch (CredencialInicialCaducada caducada) {
            // RF-USR-13: la caducidad de la credencial inicial es un hecho auditable
            // por sí mismo (Anexo H, DEC-073). Se distingue de un fallo de
            // autenticación corriente porque las credenciales eran correctas: lo
            // que venció fue el plazo, y a partir de aquí solo el administrador
            // puede devolver el acceso (CU-130).
            auditor.registrar(asiento(AccionAuditable.CREDENCIAL_INICIAL_CADUCADA,
                    ResultadoDeLaAccion.FALLIDO, cuenta, peticion.direccionOrigen(),
                    "Credenciales correctas, pero el plazo de la credencial inicial venció (RF-USR-13)"));
            throw caducada;
        }

        TipoSesion tipo = cuenta.registrarAutenticacionExitosa(ahora);
        CuentaAcceso persistida = cuentas.guardar(cuenta);

        TokenDeSesion token = tokens.generar();
        Sesion sesion = Sesion.abrir(persistida.id().orElseThrow(), tokens.huella(token), tipo,
                ahora, peticion.direccionOrigen());
        Sesion abierta = sesiones.guardar(sesion);

        auditor.registrar(asiento(AccionAuditable.SESION_INICIADA, ResultadoDeLaAccion.EXITOSO,
                persistida, peticion.direccionOrigen(),
                tipo == TipoSesion.RESTRINGIDA ? "Sesión restringida: cambio de contraseña pendiente" : null));

        if (persistida.esDeRespaldo()) {
            // RF-USR-14: el uso de la cuenta de respaldo se notifica de inmediato.
            auditor.registrar(asiento(AccionAuditable.ACCESO_CON_CUENTA_DE_RESPALDO,
                    ResultadoDeLaAccion.EXITOSO, persistida, peticion.direccionOrigen(), null));
            notificador.cuentaDeRespaldoUsada(persistida);
        }

        return new Respuesta(token, tipo, persistida.rol(),
                persistida.cambioObligatorioPendiente(), abierta.expiraEn());
    }

    private void auditarFallo(CuentaAcceso cuenta, String origen, String motivo) {
        auditor.registrar(asiento(AccionAuditable.AUTENTICACION_FALLIDA,
                ResultadoDeLaAccion.FALLIDO, cuenta, origen, motivo));
    }

    private AsientoAuditoria asiento(AccionAuditable accion, ResultadoDeLaAccion resultado,
                                     CuentaAcceso cuenta, String origen, String motivo) {
        return new AsientoAuditoria(
                accion,
                resultado,
                "cuenta_acceso",
                cuenta == null ? null : cuenta.id().map(id -> id.valor()).orElse(null),
                cuenta == null ? null : cuenta.id().orElse(null),
                cuenta == null ? null : cuenta.rol().name(),
                cuenta != null && cuenta.esDeRespaldo(),
                cuenta == null ? null : cuenta.empleadoId().orElse(null),
                null,      // valorAnterior: jamás credenciales
                null,      // valorNuevo:    jamás credenciales
                motivo,
                OrigenDelCambio.SISTEMA,
                origen);
    }
}
