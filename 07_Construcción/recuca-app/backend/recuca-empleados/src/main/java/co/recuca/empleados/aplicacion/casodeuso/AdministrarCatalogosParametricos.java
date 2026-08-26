package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.dominio.CodigoDeCatalogo;
import co.recuca.empleados.dominio.ElementoDeCatalogo;
import co.recuca.empleados.dominio.ElementoId;

import java.util.List;

/**
 * CU-132 · Administrar los catálogos paramétricos.
 *
 * <p>Trazabilidad: RF-EMP-13 (turnos), RF-EMP-15 (los ocho del perfil
 * sociodemográfico), RF-EMP-06, RN-07 (auditoría), RN-19 (los valores se
 * desactivan, nunca se eliminan).</p>
 *
 * <h2>Nueve catálogos, un solo caso de uso</h2>
 *
 * <p>Turnos y los ocho del perfil sociodemográfico —género, etnia, discapacidad,
 * estado civil, tipo de vivienda, medio de transporte, nivel Sisbén y nivel de
 * escolaridad— tienen el mismo ciclo de vida, las mismas validaciones y las
 * mismas reglas de desactivación. Especificarlos por separado habría producido
 * nueve casos de uso idénticos salvo en el rótulo (DEC-020, DEC-024). El cargo se
 * queda fuera porque almacena además el área o dependencia: es CU-131.</p>
 *
 * <h2>Qué se precarga y qué no (DEC-074)</h2>
 *
 * <p>Se entregan precargados <b>ocho</b> catálogos, no nueve: los del perfil
 * sociodemográfico, con los dominios que el Anexo D fija. El de <b>turnos se
 * entrega vacío a propósito</b>: el Anexo D no le fija dominio —remite a este
 * catálogo administrable— y los turnos son propios de Recuca. Precargarlos con
 * valores plausibles metería en fichas reales datos que nadie validó, y el
 * administrador que los viera ya cargados no tendría motivo para revisarlos.</p>
 *
 * <h2>Qué literal de auditoría se emite (DEC-075)</h2>
 *
 * <p>El Anexo H ofrece dos familias aplicables a este caso de uso, y el
 * específico manda cuando existe: {@code TURNO_*} para el catálogo TURNO,
 * {@code ELEMENTO_CATALOGO_*} para los otros ocho. La decisión vive en
 * {@link CodigoDeCatalogo} y no en condiciones repartidas por aquí.</p>
 */
public class AdministrarCatalogosParametricos {

    private final CatalogoParametricoRepositorio catalogos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public AdministrarCatalogosParametricos(CatalogoParametricoRepositorio catalogos,
                                            Auditor auditor, GestorDeTransacciones transacciones) {
        this.catalogos = catalogos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** CU-132 paso 2. */
    public List<CatalogoParametricoRepositorio.ResumenDeCatalogo> listarCatalogos() {
        return catalogos.listarCatalogos();
    }

    /** CU-132 paso 4. */
    public List<CatalogoParametricoRepositorio.ResumenDeElemento> listarValores(String codigo) {
        exigirQueElCatalogoExista(codigo);
        return catalogos.listarElementos(CodigoDeCatalogo.de(codigo));
    }

    /** Los seleccionables, para el formulario de CU-007. */
    public List<ElementoDeCatalogo> seleccionablesDe(String codigo) {
        exigirQueElCatalogoExista(codigo);
        return catalogos.activosDe(CodigoDeCatalogo.de(codigo));
    }

    /**
     * CU-132 pasos 5 a 10 · crear un valor.
     *
     * <p>El nombre duplicado dentro del catálogo lo rechaza {@code
     * uq_elemento_nombre} sobre una columna {@code citext}, de modo que «Afro» y
     * «afro» chocan (CU-132 FE-01). No se consulta antes: sería una respuesta más
     * bonita a cambio de una condición de carrera.</p>
     */
    public ElementoDeCatalogo crearValor(String codigo, String nombre, int orden,
                                        ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            var resumen = exigirQueElCatalogoExista(codigo);
            CodigoDeCatalogo catalogo = CodigoDeCatalogo.de(resumen.codigo());

            // El valor hereda de su catálogo la condición de oficial: lo que FE-04
            // protege es la comparabilidad de la CLASIFICACIÓN, no la procedencia
            // de cada valor suelto. Y el dato viene de la base, no de una lista
            // escrita en Java.
            ElementoDeCatalogo guardado = catalogos.guardar(ElementoDeCatalogo.nuevo(
                    catalogo, nombre, orden, resumen.esClasificacionOficial()));

            auditar(catalogo.accionAlCrear(), guardado, actor, null, instantanea(guardado),
                    "Alta de valor en el catálogo " + catalogo + " (CU-132)");
            return guardado;
        });
    }

    /** CU-132 FA-02 · renombrar o reordenar. La auditoría conserva el nombre anterior. */
    public ElementoDeCatalogo modificarValor(ElementoId id, String nombreNuevo, int ordenNuevo,
                                             ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            ElementoDeCatalogo elemento = exigirQueExista(id);
            String antes = instantanea(elemento);

            elemento.renombrar(nombreNuevo);
            elemento.reordenar(ordenNuevo);
            ElementoDeCatalogo guardado = catalogos.guardar(elemento);

            auditar(elemento.catalogo().accionAlModificar(), guardado, actor,
                    antes, instantanea(guardado),
                    "Modificación de nombre u orden (CU-132 FA-02)");
            return guardado;
        });
    }

    /**
     * CU-132 FA-01 · desactivar un valor.
     *
     * <p>Devuelve una advertencia cuando el valor pertenece a una clasificación
     * oficial colombiana (CU-132 FE-04). <b>No bloquea</b>: FE-04 dice
     * expresamente que la operación se realiza. Lanzar aquí una excepción sería
     * más «seguro» y desobedecería la especificación, que es el error que DEC-065
     * y la tercera revisión de la sustentación documentan.</p>
     */
    public ResultadoDeDesactivacion desactivarValor(ElementoId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            ElementoDeCatalogo elemento = exigirQueExista(id);
            String antes = instantanea(elemento);
            boolean oficial = elemento.desactivarloDegradaUnaClasificacionOficial();

            elemento.desactivar();
            ElementoDeCatalogo guardado = catalogos.guardar(elemento);

            auditar(elemento.catalogo().accionAlDesactivar(), guardado, actor,
                    antes, instantanea(guardado),
                    oficial ? "Desactivación de un valor de clasificación oficial (CU-132 FE-04)"
                            : "Desactivación de valor (CU-132 FA-01)");

            return new ResultadoDeDesactivacion(guardado,
                    oficial ? advertenciaOficial(elemento) : null);
        });
    }

    /** Reactivar un valor desactivado (DEC-079). El motivo del asiento lo distingue de un renombrado. */
    public ElementoDeCatalogo reactivarValor(ElementoId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            ElementoDeCatalogo elemento = exigirQueExista(id);
            String antes = instantanea(elemento);

            elemento.reactivar();
            ElementoDeCatalogo guardado = catalogos.guardar(elemento);

            auditar(elemento.catalogo().accionAlModificar(), guardado, actor,
                    antes, instantanea(guardado),
                    "Reactivación de un valor desactivado (DEC-079)");
            return guardado;
        });
    }

    /** El valor quedó desactivado; {@code advertencia} es nula salvo en el caso de FE-04. */
    public record ResultadoDeDesactivacion(ElementoDeCatalogo elemento, String advertencia) {}

    private static String advertenciaOficial(ElementoDeCatalogo elemento) {
        return "«" + elemento.nombre() + "» pertenece a una clasificación oficial colombiana ("
                + elemento.catalogo() + "). Retirarlo degrada la comparabilidad del perfil "
                + "sociodemográfico ante una inspección. El valor quedó desactivado.";
    }

    /**
     * El administrador no crea catálogos: CU-132 administra sus <b>valores</b>. Un
     * código desconocido es un error de quien llama, no una invitación a crear el
     * catálogo sobre la marcha.
     */
    private CatalogoParametricoRepositorio.ResumenDeCatalogo exigirQueElCatalogoExista(String codigo) {
        CodigoDeCatalogo catalogo = CodigoDeCatalogo.de(codigo);
        return catalogos.porCodigo(catalogo).orElseThrow(
                () -> new RecursoNoEncontrado("No existe el catálogo " + catalogo + "."));
    }

    private ElementoDeCatalogo exigirQueExista(ElementoId id) {
        return catalogos.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("El valor de catálogo no existe."));
    }

    private static String instantanea(ElementoDeCatalogo e) {
        return Instantanea.de()
                .con("catalogo", e.catalogo().valor())
                .con("nombre", e.nombre())
                .con("orden", e.orden())
                .con("estado", e.estado().name())
                .json();
    }

    private void auditar(AccionAuditable accion, ElementoDeCatalogo elemento,
                         ActorDeLaOperacion actor, String antes, String despues, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "elemento_catalogo",
                elemento.id().map(ElementoId::valor).orElse(null),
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
