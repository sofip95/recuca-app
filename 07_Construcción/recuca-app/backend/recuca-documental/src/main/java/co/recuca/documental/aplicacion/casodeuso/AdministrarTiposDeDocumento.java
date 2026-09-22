package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.documental.dominio.FormatoDeArchivo;
import co.recuca.documental.dominio.ObligatoriedadDeDocumento;
import co.recuca.documental.dominio.TipoDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;

import java.util.Collection;
import java.util.List;

/**
 * CU-020 · Configurar catálogo de tipos de documento.
 *
 * <p>Trazabilidad: RF-DOC-01, RF-DOC-02, RF-DOC-05, RF-DOC-07, RN-07
 * (auditoría), RN-10 (obligatoriedad condicionada al cargo), RN-19 (se
 * desactiva, nunca se elimina).</p>
 *
 * <h2>Por qué este caso de uso va primero en todo M03</h2>
 *
 * <p>{@code documento_empleado.tipo_documento_id} es {@code NOT NULL}: sin al
 * menos un tipo no puede cargarse ningún documento (CU-021). Es la misma razón
 * por la que {@code AdministrarCargos} abre M02 (DEC-074).</p>
 *
 * <h2>No hay operación de eliminar</h2>
 *
 * <p>RN-19, CU-020 FE-02: el sistema no ofrece eliminación, solo desactivación.
 * El rol de la aplicación no tiene privilegio de {@code DELETE} sobre {@code
 * documental.tipo_documento}.</p>
 */
public class AdministrarTiposDeDocumento {

    private final TipoDocumentoRepositorio tipos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public AdministrarTiposDeDocumento(TipoDocumentoRepositorio tipos, Auditor auditor,
                                       GestorDeTransacciones transacciones) {
        this.tipos = tipos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** CU-020 paso 2 · el catálogo completo, activos y desactivados. */
    public List<TipoDocumento> listar() {
        return tipos.listar();
    }

    /** Los seleccionables para cargar un documento nuevo (CU-021 paso 2). */
    public List<TipoDocumento> seleccionables() {
        return tipos.activos();
    }

    /**
     * CU-020 pasos 4 a 9 · crear.
     *
     * <p>El nombre duplicado lo rechaza {@code uq_tipo_documento_nombre} sobre
     * una columna {@code citext} (FE-01); aquí no se consulta antes de insertar,
     * por la misma razón que {@code AdministrarCargos.crear}: daría una
     * condición de carrera.</p>
     */
    public TipoDocumento crear(String nombre, ObligatoriedadDeDocumento obligatoriedad,
                               Collection<FormatoDeArchivo> formatos, Collection<Long> cargosQueExigen,
                               ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            TipoDocumento guardado = tipos.guardar(
                    TipoDocumento.nuevo(nombre, obligatoriedad, formatos, cargosQueExigen));
            auditar(AccionAuditable.TIPO_DOCUMENTO_CREADO, guardado, actor, null, instantanea(guardado),
                    "Alta de tipo de documento (CU-020)");
            return guardado;
        });
    }

    /**
     * CU-020 FA-02 · editar nombre, obligatoriedad, formatos y cargos exigidos.
     *
     * <p>El cambio aplica hacia adelante y no invalida los documentos ya
     * cargados bajo el tipo: nada en este método ni en {@code
     * documento_empleado} referencia la obligatoriedad del tipo al momento de
     * la carga.</p>
     */
    public TipoDocumento editar(TipoDocumentoId id, String nombreNuevo, ObligatoriedadDeDocumento obligatoriedadNueva,
                                Collection<FormatoDeArchivo> formatosNuevos, Collection<Long> cargosNuevos,
                                ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            TipoDocumento tipo = exigirQueExista(id);
            String antes = instantanea(tipo);

            tipo.editar(nombreNuevo, obligatoriedadNueva, formatosNuevos, cargosNuevos);
            TipoDocumento guardado = tipos.guardar(tipo);

            auditar(AccionAuditable.TIPO_DOCUMENTO_MODIFICADO, guardado, actor, antes, instantanea(guardado),
                    "Modificación del tipo de documento (CU-020 FA-02)");
            return guardado;
        });
    }

    /** CU-020 FA-01 · desactivar. Los documentos ya cargados bajo el tipo permanecen (RN-19). */
    public TipoDocumento desactivar(TipoDocumentoId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            TipoDocumento tipo = exigirQueExista(id);
            String antes = instantanea(tipo);

            tipo.desactivar();
            TipoDocumento guardado = tipos.guardar(tipo);

            auditar(AccionAuditable.TIPO_DOCUMENTO_DESACTIVADO, guardado, actor, antes, instantanea(guardado),
                    "Desactivación de tipo de documento (CU-020 FA-01)");
            return guardado;
        });
    }

    /**
     * Reactivar un tipo desactivado (DEC-079, mismo criterio que
     * {@code AdministrarCargos.reactivar}: el Anexo H no tiene literal propio,
     * de modo que se audita como {@code TIPO_DOCUMENTO_MODIFICADO} y el motivo
     * del asiento lo distingue de una edición).
     */
    public TipoDocumento reactivar(TipoDocumentoId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            TipoDocumento tipo = exigirQueExista(id);
            String antes = instantanea(tipo);

            tipo.reactivar();
            TipoDocumento guardado = tipos.guardar(tipo);

            auditar(AccionAuditable.TIPO_DOCUMENTO_MODIFICADO, guardado, actor, antes, instantanea(guardado),
                    "Reactivación de un tipo desactivado (DEC-079)");
            return guardado;
        });
    }

    private TipoDocumento exigirQueExista(TipoDocumentoId id) {
        return tipos.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("El tipo de documento no existe."));
    }

    /** Representación del tipo para la auditoría. Ningún dato sensible. */
    private static String instantanea(TipoDocumento tipo) {
        return Instantanea.de()
                .con("nombre", tipo.nombre())
                .con("obligatoriedad", tipo.obligatoriedad().name())
                .con("formatos", tipo.formatosAdmitidos().toString())
                .con("cargos", tipo.cargosQueExigen().toString())
                .con("estado", tipo.estado().name())
                .json();
    }

    private void auditar(AccionAuditable accion, TipoDocumento tipo, ActorDeLaOperacion actor,
                         String antes, String despues, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "tipo_documento",
                tipo.id().map(TipoDocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                antes,
                despues,
                motivo,
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }
}
