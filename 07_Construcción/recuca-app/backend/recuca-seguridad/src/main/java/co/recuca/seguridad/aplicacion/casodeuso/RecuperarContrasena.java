package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.*;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * CU-128 · Recuperar contraseña olvidada.
 *
 * <p>Trazabilidad: RF-USR-06, RF-USR-08, RN-07, RN-11, RN-20.</p>
 *
 * <p><b>La regla que gobierna este caso de uso es que no debe filtrar nada.</b>
 * El paso 3 obliga a responder siempre lo mismo, exista o no la cuenta: sin eso,
 * una pantalla accesible sin autenticación se convierte en un verificador de qué
 * personas trabajan en la empresa. Por eso {@link #solicitar} no devuelve nada y
 * no lanza ninguna excepción de negocio: no hay forma de que quien la invoca
 * distinga los casos, ni siquiera por descuido.</p>
 */
public class RecuperarContrasena {

    private final CuentaAccesoRepositorio cuentas;
    private final TokenRecuperacionRepositorio tokens;
    private final SesionRepositorio sesiones;
    private final ContrasenaAnteriorRepositorio historial;
    private final GeneradorDeTokens generador;
    private final CifradorDeContrasenas cifrador;
    private final ListaDeContrasenasComprometidas listaNegra;
    private final ProveedorDeCredencialesIniciales credenciales;
    private final PoliticaContrasena politica;
    private final NotificadorDeSeguridad notificador;
    private final LimitadorDeTasa limitador;
    private final Auditor auditor;
    private final Reloj reloj;

    /** CU-128 FE-05: tres solicitudes por hora, por correo y por origen. */
    public static final int SOLICITUDES_POR_VENTANA = 3;
    public static final java.time.Duration VENTANA_DE_TASA = java.time.Duration.ofHours(1);

    public RecuperarContrasena(CuentaAccesoRepositorio cuentas, TokenRecuperacionRepositorio tokens,
                               SesionRepositorio sesiones, ContrasenaAnteriorRepositorio historial,
                               GeneradorDeTokens generador, CifradorDeContrasenas cifrador,
                               ListaDeContrasenasComprometidas listaNegra,
                               ProveedorDeCredencialesIniciales credenciales,
                               PoliticaContrasena politica, NotificadorDeSeguridad notificador,
                               LimitadorDeTasa limitador, Auditor auditor, Reloj reloj) {
        this.cuentas = cuentas;
        this.tokens = tokens;
        this.sesiones = sesiones;
        this.historial = historial;
        this.generador = generador;
        this.cifrador = cifrador;
        this.listaNegra = listaNegra;
        this.credenciales = credenciales;
        this.politica = politica;
        this.notificador = notificador;
        this.limitador = limitador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    // ------------------------------------------------------------------
    // Pasos 1 a 4 · solicitar el enlace
    // ------------------------------------------------------------------

    /**
     * Emite el enlace si procede. <b>No devuelve nada y no lanza nada</b>: quien
     * la llama responde siempre el mismo mensaje del paso 3.
     */
    public void solicitar(String correo, String direccionOrigen) {
        Instant ahora = reloj.ahora();

        // FE-05 · limitación de tasa. Se comprueba ANTES de mirar si la cuenta
        // existe, y se sale en silencio: contestar «demasiadas solicitudes» solo
        // para los correos registrados volvería a delatar cuáles lo están.
        boolean dentroDeCupo =
                limitador.permitir("recuperacion:correo:" + correo.toLowerCase(),
                        SOLICITUDES_POR_VENTANA, VENTANA_DE_TASA)
                & limitador.permitir("recuperacion:origen:" + direccionOrigen,
                        SOLICITUDES_POR_VENTANA * 5, VENTANA_DE_TASA);
        if (!dentroDeCupo) {
            auditor.registrar(asiento(AccionAuditable.RECUPERACION_SOLICITADA, ResultadoDeLaAccion.FALLIDO,
                    null, direccionOrigen, "Solicitud descartada por limitación de tasa"));
            return;
        }

        Optional<CuentaAcceso> encontrada;
        try {
            encontrada = cuentas.porIdentificador(IdentificadorAcceso.de(correo));
        } catch (RuntimeException correoMalFormado) {
            // Un correo con formato inválido tampoco puede distinguirse de uno
            // que simplemente no existe.
            encontrada = Optional.empty();
        }

        if (encontrada.isEmpty()) {
            auditor.registrar(asiento(AccionAuditable.RECUPERACION_SOLICITADA, ResultadoDeLaAccion.FALLIDO,
                    null, direccionOrigen, "Solicitud para un identificador no registrado"));
            return;
        }

        CuentaAcceso cuenta = encontrada.get();

        // FE-03: una cuenta deshabilitada no recupera acceso (RN-11). No se
        // envía enlace, pero el mensaje al usuario es idéntico.
        if (cuenta.estado() != EstadoCuenta.HABILITADA) {
            auditor.registrar(asiento(AccionAuditable.RECUPERACION_SOLICITADA, ResultadoDeLaAccion.FALLIDO,
                    cuenta, direccionOrigen, "Solicitud sobre una cuenta deshabilitada"));
            return;
        }

        // FE-05: emitir uno nuevo invalida el anterior (INV-TOK-02).
        tokens.invalidarLosDeLaCuenta(cuenta.id().orElseThrow());

        TokenDeSesion enClaro = generador.generar();
        tokens.guardar(TokenRecuperacion.emitir(cuenta.id().orElseThrow(),
                generador.huella(enClaro), ahora));

        auditor.registrar(asiento(AccionAuditable.RECUPERACION_SOLICITADA, ResultadoDeLaAccion.EXITOSO,
                cuenta, direccionOrigen, null));

        try {
            notificador.enlaceDeRecuperacion(cuenta, enClaro);
        } catch (RuntimeException e) {
            // FE-04: se registra el fallo; el mensaje al usuario no cambia y el
            // token caducará solo.
            auditor.registrar(asiento(AccionAuditable.RECUPERACION_SOLICITADA, ResultadoDeLaAccion.FALLIDO,
                    cuenta, direccionOrigen, "No se pudo enviar el enlace de recuperación"));
        }
    }

    // ------------------------------------------------------------------
    // Pasos 5 a 10 · usar el enlace
    // ------------------------------------------------------------------

    public record Restablecimiento(TokenDeSesion token, ContrasenaEnClaro contrasenaNueva, String direccionOrigen) {}

    public void restablecer(Restablecimiento peticion) {
        Instant ahora = reloj.ahora();

        // FE-01: inexistente, usado o vencido producen el MISMO error. Quien
        // prueba enlaces no debe poder saber cuál de los tres acertó.
        TokenRecuperacion token = tokens.porHuella(generador.huella(peticion.token()))
                .filter(t -> t.utilizableA(ahora))
                .orElseThrow(RecuperarContrasena::enlaceInvalido);

        CuentaAcceso cuenta = cuentas.porId(token.cuentaAccesoId())
                .orElseThrow(RecuperarContrasena::enlaceInvalido);

        List<ContrasenaHash> anteriores = historial.ultimasDeLaCuenta(
                token.cuentaAccesoId(), PoliticaContrasena.CONTRASENAS_ANTERIORES_VETADAS);
        boolean repite = cifrador.coincide(peticion.contrasenaNueva(), cuenta.contrasenaHash())
                || anteriores.stream().anyMatch(h -> cifrador.coincide(peticion.contrasenaNueva(), h));

        String documento = cuenta.empleadoId()
                .flatMap(credenciales::documentoDelTitular)
                .orElse(null);

        // FE-02: si la contraseña no cumple, el token NO se invalida y el
        // usuario reintenta. Invalidarlo obligaría a pedir otro enlace por cada
        // intento fallido, y el efecto práctico sería que la gente elija la
        // primera contraseña que el sistema acepte.
        politica.exigirCumplimiento(peticion.contrasenaNueva(),
                listaNegra.estaComprometida(peticion.contrasenaNueva()), repite, documento);

        ContrasenaHash anterior = cuenta.contrasenaHash();
        cuenta.cambiarContrasena(cifrador.cifrar(peticion.contrasenaNueva()));
        cuenta.desbloquear();                       // paso 8: reinicia el contador de fallos
        CuentaAcceso persistida = cuentas.guardar(cuenta);

        historial.registrar(token.cuentaAccesoId(), anterior,
                PoliticaContrasena.CONTRASENAS_ANTERIORES_VETADAS);

        token.marcarUsado();
        tokens.guardar(token);

        // Paso 8: aquí SÍ se cierran todas las sesiones, al contrario que en
        // CU-129. La diferencia es quién acreditó qué: en CU-129 el usuario
        // demostró conocer su contraseña actual; aquí solo demostró tener acceso
        // al buzón, y el motivo típico de llegar a esta pantalla es sospechar
        // que alguien más entró.
        sesiones.eliminarTodasDeLaCuenta(token.cuentaAccesoId());

        auditor.registrar(asiento(AccionAuditable.RECUPERACION_COMPLETADA, ResultadoDeLaAccion.EXITOSO,
                persistida, peticion.direccionOrigen(), null));
        notificador.contrasenaModificada(persistida);
    }

    /** No es un 401: aquí no hay sesión que haya vencido, sino un enlace (DEC-214). */
    private static ReglaDeNegocioViolada enlaceInvalido() {
        return new ReglaDeNegocioViolada("ENLACE_DE_RECUPERACION_INVALIDO",
                "El enlace venció o ya se usó. Solicite uno nuevo.");
    }

    private AsientoAuditoria asiento(AccionAuditable accion, ResultadoDeLaAccion resultado,
                                     CuentaAcceso cuenta, String origen, String motivo) {
        return new AsientoAuditoria(accion, resultado, "cuenta_acceso",
                cuenta == null ? null : cuenta.id().map(CuentaAccesoId::valor).orElse(null),
                cuenta == null ? null : cuenta.id().orElse(null),
                cuenta == null ? null : cuenta.rol().name(),
                cuenta != null && cuenta.esDeRespaldo(),
                cuenta == null ? null : cuenta.empleadoId().orElse(null),
                null, null, motivo, OrigenDelCambio.SISTEMA, origen);
    }
}
