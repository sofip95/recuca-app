package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.seguridad.aplicacion.puerto.GeneradorDeTokens;
import co.recuca.seguridad.aplicacion.puerto.SesionRepositorio;
import co.recuca.seguridad.dominio.Sesion;
import co.recuca.seguridad.dominio.TokenDeSesion;

import java.util.Optional;

/**
 * CU-002 · Cerrar sesión (RF-USR-10).
 *
 * <p>Es idempotente: cerrar una sesión ya cerrada no es un error. El caso ocurre
 * a diario —dos pestañas abiertas, un reintento de red— y tratarlo como fallo
 * llenaría la bitácora de ruido sin proteger nada.</p>
 */
public class CerrarSesion {

    private final SesionRepositorio sesiones;
    private final GeneradorDeTokens tokens;
    private final Auditor auditor;

    public CerrarSesion(SesionRepositorio sesiones, GeneradorDeTokens tokens, Auditor auditor) {
        this.sesiones = sesiones;
        this.tokens = tokens;
        this.auditor = auditor;
    }

    public void ejecutar(TokenDeSesion token) {
        String huella = tokens.huella(token);
        Optional<Sesion> sesion = sesiones.porHuellaDeToken(huella);
        if (sesion.isEmpty()) {
            return;
        }
        sesiones.eliminarPorHuellaDeToken(huella);
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.SESION_CERRADA, ResultadoDeLaAccion.EXITOSO,
                "sesion", sesion.get().id().map(id -> id.valor()).orElse(null),
                sesion.get().cuentaAccesoId(), null, false, null,
                null, null, "Cierre explícito solicitado por el usuario", OrigenDelCambio.SISTEMA,
                sesion.get().direccionOrigen()));
    }
}
