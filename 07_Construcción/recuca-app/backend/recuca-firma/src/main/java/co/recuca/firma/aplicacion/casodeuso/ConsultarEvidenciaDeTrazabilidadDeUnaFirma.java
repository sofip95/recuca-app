package co.recuca.firma.aplicacion.casodeuso;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;

import java.util.List;

/**
 * CU-124 · Consultar evidencia de trazabilidad de una firma.
 *
 * <p>Trazabilidad: RF-FIR-02, RN-07, RN-19.</p>
 *
 * <p>Puramente de consulta: no existe ninguna operación de modificación sobre
 * las firmas registradas, a propósito (criterio de aceptación 4) — este caso
 * de uso ni siquiera depende de {@link co.recuca.compartido.dominio.GestorDeTransacciones}
 * ni de {@link co.recuca.compartido.auditoria.Auditor}, porque no cambia
 * nada. Si en el futuro se decide auditar la descarga del documento firmado,
 * ese es un caso de uso nuevo, no una ampliación de este.</p>
 */
public class ConsultarEvidenciaDeTrazabilidadDeUnaFirma {

    private final SolicitudDeFirmaRepositorio solicitudes;

    public ConsultarEvidenciaDeTrazabilidadDeUnaFirma(SolicitudDeFirmaRepositorio solicitudes) {
        this.solicitudes = solicitudes;
    }

    /** CU-124 flujo principal · el administrador consulta cualquier solicitud. */
    public SolicitudDeFirma porId(SolicitudDeFirmaId id) {
        return solicitudes.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("La solicitud de firma no existe."));
    }

    /** CU-124 FA-03 · el empleado consulta solo lo que a él le corresponde firmar o ya firmó. */
    public List<SolicitudDeFirma> porFirmante(CuentaAccesoId cuentaId) {
        return solicitudes.porFirmante(cuentaId);
    }

    /**
     * Panel del administrador: las solicitudes todavía en circulación. Reusa
     * {@link co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio#pendientesDeActualizacion()},
     * la misma consulta que ya usaba el sondeo programado (CU-123) — "en
     * curso" es exactamente lo que ese sondeo necesita revisar.
     */
    public List<SolicitudDeFirma> enCurso() {
        return solicitudes.pendientesDeActualizacion();
    }

    /**
     * Trazabilidad completa del administrador: todas las solicitudes, sin
     * importar el estado — a diferencia de {@link #enCurso()}, que deja de
     * mostrar una solicitud en cuanto deja de estar pendiente.
     */
    public List<SolicitudDeFirma> todas() {
        return solicitudes.todas();
    }

    /** CU-124 FA-03, variante acotada: la misma consulta de {@link #porId}, pero exigiendo pertenencia. */
    public SolicitudDeFirma porIdParaFirmante(SolicitudDeFirmaId id, CuentaAccesoId cuentaId) {
        SolicitudDeFirma solicitud = porId(id);
        boolean pertenece = solicitud.firmantes().stream().anyMatch(f -> f.cuentaId().equals(cuentaId));
        if (!pertenece) {
            throw new ReglaDeNegocioViolada("SIN_ACCESO_A_LA_SOLICITUD",
                    "Esta solicitud de firma no corresponde a la cuenta consultante.");
        }
        return solicitud;
    }
}
