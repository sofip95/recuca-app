package co.recuca.notificaciones.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * RN-11, CU-119 paso 2 y FE-01: si el destinatario de un evento tiene cuenta
 * habilitada. No se emite (ni se guarda) una notificación para una cuenta
 * deshabilitada o inexistente.
 *
 * <p>Puerto diminuto (DEC-066): M14 no depende de recuca-seguridad para
 * conocer una sola cosa —si una cuenta puede recibir avisos—; recuca-arranque
 * lo implementa contra {@code CuentaAccesoRepositorio}.</p>
 */
public interface EstadoDeCuentaDestinataria {

    boolean estaHabilitada(CuentaAccesoId cuentaId);
}
