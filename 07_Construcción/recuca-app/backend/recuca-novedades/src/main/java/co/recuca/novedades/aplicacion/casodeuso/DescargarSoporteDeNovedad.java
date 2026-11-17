package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.aplicacion.puerto.SoporteDeNovedadRepositorio;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.SoporteDeNovedad;
import co.recuca.novedades.dominio.SoporteDeNovedadId;

/**
 * Descargar el soporte documental de una novedad (CU-043 visto desde el otro
 * lado, DEC-204). Hasta el reporte de ausentismos (CU-117 paso 5: «abre el
 * detalle de una novedad con su soporte documental») el soporte se podía
 * subir pero no había ninguna vía para volver a verlo.
 *
 * <p>Sin {@code numero}, el soporte vigente; con él, esa versión (los
 * reemplazados se conservan, RN-19).</p>
 *
 * <h2>Por qué se audita</h2>
 *
 * <p>Un soporte suele ser una incapacidad médica: dato de salud (artículo 5 de
 * la Ley 1581). El archivo sale del sistema al descargarse, mismo criterio que
 * la caracterización RGH-008 y el perfil sociodemográfico.</p>
 */
public class DescargarSoporteDeNovedad {

    private final NovedadRepositorio novedades;
    private final SoporteDeNovedadRepositorio soportes;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;

    public DescargarSoporteDeNovedad(NovedadRepositorio novedades, SoporteDeNovedadRepositorio soportes,
                                     AlmacenDeArchivos almacen, Auditor auditor) {
        this.novedades = novedades;
        this.soportes = soportes;
        this.almacen = almacen;
        this.auditor = auditor;
    }

    public record Descarga(SoporteDeNovedad soporte, byte[] contenido) {}

    public Descarga ejecutar(NovedadId novedadId, Integer numero, ActorDeLaOperacion actor) {
        NovedadDeAusentismo novedad = novedades.porId(novedadId).orElseThrow(
                () -> new RecursoNoEncontrado("La novedad no existe."));

        SoporteDeNovedad soporte = (numero == null
                ? soportes.vigenteDe(novedadId)
                : soportes.historialDe(novedadId).stream().filter(s -> s.numero() == numero).findFirst())
                .orElseThrow(() -> new RecursoNoEncontrado(numero == null
                        ? "Esta novedad no tiene soporte documental."
                        : "Esta novedad no tiene la versión " + numero + " del soporte."));

        byte[] contenido = almacen.leer(soporte.archivo().ruta());
        auditar(novedad, soporte, actor);
        return new Descarga(soporte, contenido);
    }

    private void auditar(NovedadDeAusentismo novedad, SoporteDeNovedad soporte, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.SOPORTE_DE_NOVEDAD_DESCARGADO,
                ResultadoDeLaAccion.EXITOSO,
                "novedad_ausentismo",
                novedad.id().map(NovedadId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                novedad.empleadoId(),
                null,
                Instantanea.de()
                        .con("soporteId", soporte.id().map(SoporteDeNovedadId::valor).orElse(null))
                        .con("version", soporte.numero())
                        .json(),
                "Descarga del soporte documental de una novedad (DEC-204)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                novedad.periodoLaboralId()));
    }
}
