package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio.FilaDeCaracterizacion;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Exportar la caracterización de ausentismo (RGH-008), a pedido directo de
 * Sofía: el mismo análisis estadístico de ausentismo que antes se diligenciaba
 * a mano en Excel, ahora con los datos reales del sistema.
 *
 * <h2>Por qué devuelve filas y no un archivo</h2>
 *
 * <p>Mismo criterio que {@code DescargarPerfilSociodemografico} (CU-019):
 * armar el libro de cálculo es formato, no negocio, y vive en la capa externa
 * (recuca-arranque, que sí puede depender de Apache POI).</p>
 *
 * <h2>Primera entrega: sin las columnas de costo ni los índices legales</h2>
 *
 * <p>El formato original (T.A., I.F., I.S., I.L.I., P.I.G., P.P.G., con sus
 * doce hojas de gráficas) también calcula costos asegurados/asumidos por
 * salario y clasifica el diagnóstico por categoría contra un catálogo CIE de
 * más de doce mil códigos. Ninguna de las dos cosas está en esta primera
 * entrega — quedan para una siguiente, una vez Sofía confirme que esta parte
 * (el detalle de novedades y el conteo por causa médica) está correcta.</p>
 *
 * <h2>Por qué se audita</h2>
 *
 * <p>Igual que CU-019: el archivo sale del sistema y lleva código de
 * diagnóstico, que es dato de salud (artículo 5 de la Ley 1581). Se audita el
 * alcance (año, cuántas filas), no los datos.</p>
 */
public class ExportarCaracterizacionDeAusentismo {

    private final NovedadRepositorio novedades;
    private final Auditor auditor;

    public ExportarCaracterizacionDeAusentismo(NovedadRepositorio novedades, Auditor auditor) {
        this.novedades = novedades;
        this.auditor = auditor;
    }

    public Resultado ejecutar(int anio, ActorDeLaOperacion actor) {
        List<FilaDeCaracterizacion> filas = novedades.caracterizacionDeAusentismo(anio);
        if (filas.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_NOVEDADES_EN_EL_ANIO",
                    "Ninguna novedad aprobada toca el año " + anio + "; no hay caracterización que generar.");
        }
        Map<YearMonth, Long> activosPorMes = novedades.empleadosActivosPorMes(anio);

        auditar(anio, filas.size(), actor);
        return new Resultado(anio, filas, activosPorMes);
    }

    private void auditar(int anio, int filas, ActorDeLaOperacion actor) {
        Instantanea alcance = Instantanea.de()
                .con("anio", anio)
                .con("novedades_exportadas", filas);

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.CARACTERIZACION_DE_AUSENTISMO_DESCARGADA,
                ResultadoDeLaAccion.EXITOSO,
                "novedad_ausentismo",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                alcance.json(),
                "Descarga de la caracterización de ausentismo de " + anio + " (" + filas
                        + " novedades, RGH-008)",
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }

    public record Resultado(int anio, List<FilaDeCaracterizacion> filas, Map<YearMonth, Long> activosPorMes) {}
}
