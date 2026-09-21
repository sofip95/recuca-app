package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.*;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.seguridad.aplicacion.puerto.ConsultaDeBitacora;
import co.recuca.seguridad.dominio.Rol;

import java.time.Duration;
import java.time.Instant;

/**
 * CU-005 · Consultar la bitácora de auditoría.
 *
 * <p>Trazabilidad: RF-USR-04, RF-EMP-05, RN-07, RN-19.</p>
 *
 * <p><b>La consulta misma se audita.</b> Puede parecer recursivo, pero la
 * bitácora contiene el rastro de la actividad de todo el personal, incluidos
 * datos que revelan comportamiento; saber quién la ha consultado forma parte de
 * lo que RN-07 llama «acciones críticas».</p>
 */
public class ConsultarBitacora {

    /**
     * Ventana máxima consultable de una vez (FE-02).
     *
     * <p>La bitácora se conserva de forma indefinida (DEC-014) y es la tabla que
     * más crece. Sin este tope, una consulta sin filtros recorrería años de
     * registros y degradaría el servicio para todos los demás. Un año es
     * suficiente para cualquier revisión ordinaria y para una inspección; lo que
     * exceda de ahí se pide por tramos.</p>
     */
    public static final Duration VENTANA_MAXIMA = Duration.ofDays(366);

    private final ConsultaDeBitacora consulta;
    private final Auditor auditor;

    public ConsultarBitacora(ConsultaDeBitacora consulta, Auditor auditor) {
        this.consulta = consulta;
        this.auditor = auditor;
    }

    public ConsultaDeBitacora.Pagina ejecutar(ConsultaDeBitacora.Filtro filtro, CuentaAccesoId consultadaPor) {
        exigirVentanaAcotada(filtro);

        ConsultaDeBitacora.Pagina pagina = consulta.buscar(filtro);

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.BITACORA_CONSULTADA, ResultadoDeLaAccion.EXITOSO,
                "registro_auditoria", null, consultadaPor, Rol.ADMINISTRADOR.name(), false, null,
                null, null,
                "Consulta de %d registros de %d".formatted(pagina.asientos().size(), pagina.total()),
                OrigenDelCambio.ADMINISTRADOR, null));

        return pagina;
    }

    /**
     * FE-02 · Consulta demasiado amplia. Se rechaza ANTES de ejecutarla, no
     * después: comprobar el volumen consultando primero ya habría hecho el daño
     * que esta comprobación pretende evitar.
     *
     * <p><b>Con el filtro por empleado, el rango deja de ser obligatorio</b>
     * (DEC-100). El tope existe porque una consulta sin filtros recorrería años de
     * registros; cuando la consulta nombra a una persona, el volumen lo acota ella
     * —y lo resuelve el índice {@code ix_auditoria_empleado}—. Exigirlo igual
     * haría que CU-015 FA-01, «el historial cubre todos los periodos», se pidiera
     * por tramos de un año, que es justo lo que ese flujo alternativo evita al
     * hablar de un empleado que reingresó años después.</p>
     *
     * <p><b>Y con el filtro por empleado, el rango puede ir incompleto o superar
     * el año</b> (DEC-136). DEC-100 solo cubría el caso «sin ninguna fecha»: con
     * una sola fecha la consulta caía en {@code RANGO_DE_FECHAS_OBLIGATORIO}, y
     * con las dos separadas más de un año, en {@code RANGO_DE_FECHAS_DEMASIADO_AMPLIO}.
     * Las dos cosas contradecían el propio argumento de DEC-100 —el volumen lo
     * acota la persona, no el rango—: pedir «desde el reingreso» o «los dos
     * últimos años» de alguien es un subconjunto del historial completo, que ya
     * se permitía. Lo único que se sigue validando es el orden de las fechas,
     * porque un rango invertido no es un recorte sino un error de quien consulta.</p>
     */
    private void exigirVentanaAcotada(ConsultaDeBitacora.Filtro filtro) {
        Instant desde = filtro.desde();
        Instant hasta = filtro.hasta();
        if (filtro.empleadoId() != null) {
            // CU-015 · el historial de una persona: completo, desde, hasta o un
            // tramo de cualquier longitud (DEC-100, DEC-136).
            exigirOrden(desde, hasta);
            return;
        }
        if (desde == null || hasta == null) {
            throw new ReglaDeNegocioViolada("RANGO_DE_FECHAS_OBLIGATORIO",
                    "Indique el rango de fechas de la consulta. La bitácora conserva registros "
                            + "de forma indefinida y una consulta sin acotar no es viable.");
        }
        exigirOrden(desde, hasta);
        if (Duration.between(desde, hasta).compareTo(VENTANA_MAXIMA) > 0) {
            throw new ReglaDeNegocioViolada("RANGO_DE_FECHAS_DEMASIADO_AMPLIO",
                    "El rango no puede superar un año. Consulte por tramos.");
        }
    }

    private static void exigirOrden(Instant desde, Instant hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new ReglaDeNegocioViolada("RANGO_DE_FECHAS_INVALIDO",
                    "La fecha final no puede ser anterior a la inicial.");
        }
    }
}
