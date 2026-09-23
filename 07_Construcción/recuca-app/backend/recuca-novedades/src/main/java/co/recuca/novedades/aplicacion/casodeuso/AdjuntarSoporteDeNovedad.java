package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.aplicacion.puerto.SoporteDeNovedadRepositorio;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.SoporteDeNovedad;
import co.recuca.novedades.dominio.SoporteDeNovedadId;

import java.util.Set;

/**
 * CU-043 · Adjuntar soporte documental de la novedad (subproceso «include»,
 * RF-AUS-04). Invocado desde CU-040 y CU-044.
 *
 * <p>Trazabilidad: RN-07, RN-19 (los soportes reemplazados se conservan,
 * FA-02: nunca sobrescribe, siempre versiona).</p>
 *
 * <p>El formato admitido es PDF o imagen (JPG, PNG) — la intersección entre
 * «PDF o imagen» de RF-AUS-04 y la lista cerrada del sistema (DEC-030),
 * mismo criterio que {@code soporte_novedad.archivo_formato}.</p>
 */
public class AdjuntarSoporteDeNovedad {

    private static final Set<String> FORMATOS_ADMITIDOS = Set.of("PDF", "JPG", "PNG");

    private final NovedadRepositorio novedades;
    private final SoporteDeNovedadRepositorio soportes;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public AdjuntarSoporteDeNovedad(NovedadRepositorio novedades, SoporteDeNovedadRepositorio soportes,
                                    AlmacenDeArchivos almacen, Auditor auditor, GestorDeTransacciones transacciones,
                                    Reloj reloj) {
        this.novedades = novedades;
        this.soportes = soportes;
        this.almacen = almacen;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public SoporteDeNovedad ejecutar(NovedadId novedadId, String formato, String nombreArchivoOriginal,
                                     byte[] contenido, ActorDeLaOperacion actor) {
        String formatoNormalizado = formato == null ? null : formato.toUpperCase();
        if (!FORMATOS_ADMITIDOS.contains(formatoNormalizado)) {
            // FE-01, paso 3: se comprueba antes de tocar el almacenamiento.
            throw new ReglaDeNegocioViolada("FORMATO_NO_ADMITIDO",
                    "El soporte admite PDF o imagen (JPG, PNG); recibido: " + formato + " (CU-043 FE-01).");
        }

        return transacciones.enTransaccion(() -> {
            NovedadDeAusentismo novedad = novedades.porId(novedadId).orElseThrow(
                    () -> new RecursoNoEncontrado("La novedad no existe."));

            ArchivoAlmacenado archivo = almacen.guardar("novedades", nombreArchivoOriginal, formatoNormalizado,
                    contenido);

            SoporteDeNovedad nuevo = soportes.vigenteDe(novedadId)
                    .map(anterior -> SoporteDeNovedad.siguiente(novedadId, anterior.numero(), archivo, reloj.ahora(),
                            actor.cuentaId()))
                    .orElseGet(() -> SoporteDeNovedad.primero(novedadId, archivo, reloj.ahora(), actor.cuentaId()));

            SoporteDeNovedad guardado = soportes.guardar(nuevo);
            auditar(novedad, guardado, actor);
            return guardado;
        });
    }

    private void auditar(NovedadDeAusentismo novedad, SoporteDeNovedad soporte, ActorDeLaOperacion actor) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.SOPORTE_DE_NOVEDAD_CARGADO,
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
                        .con("nombreArchivo", soporte.archivo().nombreOriginal())
                        .json(),
                "Carga del soporte documental de una novedad (CU-043)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                novedad.periodoLaboralId()));
    }
}
