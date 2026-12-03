package co.recuca.notificaciones.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.HitosDeAnticipacion;
import co.recuca.compartido.dominio.HitosDeAnticipacion.Hito;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.notificaciones.aplicacion.puerto.ConfiguracionDeAnticipacionRepositorio;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CU-121 · Configurar la anticipación de las alertas.
 *
 * <p>Trazabilidad: RF-NOT-07, RN-07, RN-19.</p>
 *
 * <h2>Un único parámetro para todo el sistema</h2>
 *
 * <p>«Alcance de la configuración» de CU-121: la anticipación aplica por
 * igual a documentos, contratos, exámenes médicos ocupacionales y
 * actividades programadas; no hay una lista por tipo de objeto. Por eso este
 * caso de uso no recibe un tipo de entidad — {@link
 * co.recuca.compartido.dominio.ConfiguracionDeAnticipacion}, el puerto de
 * lectura que consumen documentos (M03) y contratos (M04), tampoco lo pide.
 * </p>
 *
 * <h2>INV-CFG-01 se custodia aquí, no en la base</h2>
 *
 * <p>«Al menos un hito» no es expresable como restricción de tabla (comentario
 * de {@code notificaciones.hito_anticipacion}): dejar la configuración vacía
 * desactivaría en silencio todas las alertas de vencimiento. {@link
 * #actualizar} la rechaza en memoria, antes de tocar la base (FE-01).</p>
 */
public class ConfigurarAnticipacionDeAlertas {

    private final ConfiguracionDeAnticipacionRepositorio configuracion;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public ConfigurarAnticipacionDeAlertas(ConfiguracionDeAnticipacionRepositorio configuracion, Auditor auditor,
                                           GestorDeTransacciones transacciones) {
        this.configuracion = configuracion;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** CU-121 paso 2 · los hitos vigentes. */
    public List<Hito> leer() {
        return configuracion.leer();
    }

    /** CU-121 pasos 3 a 6. */
    public List<Hito> actualizar(List<Hito> nuevos, ActorDeLaOperacion actor) {
        validar(nuevos);
        return transacciones.enTransaccion(() -> {
            List<Hito> anteriores = configuracion.leer();
            configuracion.guardar(nuevos);
            auditar(anteriores, nuevos, actor);
            return nuevos;
        });
    }

    /** CU-121 FA-01 · un mes, quince días y ocho días (RF-NOT-07). */
    public List<Hito> restablecerPorDefecto(ActorDeLaOperacion actor) {
        return actualizar(HitosDeAnticipacion.ESTANDAR, actor);
    }

    private void validar(List<Hito> hitos) {
        if (hitos == null || hitos.isEmpty()) {
            // FE-01: sin ningún hito configurado.
            throw new ReglaDeNegocioViolada("SIN_HITOS",
                    "La configuración no puede quedar sin ningún hito (CU-121 FE-01): "
                    + "desactivaría en silencio todas las alertas de vencimiento.");
        }
        Set<String> vistos = new LinkedHashSet<>();
        for (Hito hito : hitos) {
            if (hito.cantidad() <= 0) {
                // FE-02: hito negativo (o cero, que tampoco tiene sentido como anticipación).
                throw new ReglaDeNegocioViolada("HITO_NO_POSITIVO",
                        "La cantidad del hito debe ser positiva (CU-121 FE-02): " + hito.cantidad());
            }
            if (!hito.unidad().equals("MESES") && !hito.unidad().equals("DIAS_CALENDARIO")) {
                throw new ReglaDeNegocioViolada("UNIDAD_DESCONOCIDA",
                        "La unidad del hito debe ser MESES o DIAS_CALENDARIO: " + hito.unidad());
            }
            String clave = hito.cantidad() + "-" + hito.unidad();
            if (!vistos.add(clave)) {
                // FE-02: hito duplicado.
                throw new ReglaDeNegocioViolada("HITO_DUPLICADO",
                        "El hito " + hito.cantidad() + " " + hito.unidad() + " está repetido (CU-121 FE-02).");
            }
        }
    }

    private void auditar(List<Hito> anteriores, List<Hito> nuevos, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.ANTICIPACION_CONFIGURADA,
                ResultadoDeLaAccion.EXITOSO,
                "configuracion_anticipacion",
                1L,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                Instantanea.de().con("hitos", comoTexto(anteriores)).json(),
                Instantanea.de().con("hitos", comoTexto(nuevos)).json(),
                "Cambio de los hitos de anticipación de las alertas (CU-121 paso 6, RF-NOT-07)",
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }

    private static String comoTexto(List<Hito> hitos) {
        return hitos.stream().map(h -> h.cantidad() + " " + h.unidad()).collect(Collectors.joining(", "));
    }
}
