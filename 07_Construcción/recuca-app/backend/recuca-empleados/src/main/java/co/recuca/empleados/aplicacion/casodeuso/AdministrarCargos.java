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
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.dominio.Cargo;
import co.recuca.empleados.dominio.CargoId;

import java.util.List;

/**
 * CU-131 · Administrar el catálogo de cargos.
 *
 * <p>Trazabilidad: RF-EMP-11, RF-EMP-06, RN-07 (auditoría), RN-10 (la
 * obligatoriedad documental condicionada se resuelve contra este catálogo),
 * RN-19 (los cargos se desactivan, nunca se eliminan).</p>
 *
 * <h2>Por qué este caso de uso va primero en todo M02</h2>
 *
 * <p>{@code empleado.cargo_id} es {@code NOT NULL}, y el catálogo se entrega
 * <b>vacío</b> a propósito (DEC-074): ningún anexo define los cargos de Recuca.
 * Sin al menos un cargo no puede registrarse ningún empleado, que es lo que
 * CU-007 FE-04 describe.</p>
 *
 * <h2>No hay operación de eliminar, y no es un olvido</h2>
 *
 * <p>RN-19: el sistema no elimina físicamente nada. El rol de la aplicación ni
 * siquiera tiene privilegio de {@code DELETE} sobre {@code empleados.cargo}, de
 * modo que un método {@code eliminar} aquí fallaría en la base aunque alguien lo
 * escribiera.</p>
 *
 * <h2>Por qué cada operación de escritura va envuelta en una transacción</h2>
 *
 * <p>Leer el cargo, mutarlo, guardarlo y auditarlo son cuatro pasos. Sin envolver,
 * cada uno abriría su propia transacción y aparecerían dos problemas reales: dos
 * administradores que toquen el mismo cargo a la vez producirían una actualización
 * perdida —el segundo reescribe todas las columnas con lo que leyó antes—, y un
 * fallo al escribir el asiento dejaría el cambio confirmado sin auditar, que es lo
 * que {@link Auditor} declara inadmisible.</p>
 */
public class AdministrarCargos {

    private final CargoRepositorio cargos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public AdministrarCargos(CargoRepositorio cargos, Auditor auditor,
                             GestorDeTransacciones transacciones) {
        this.cargos = cargos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** CU-131 paso 2 · el catálogo con el uso de cada cargo. */
    public List<CargoRepositorio.ResumenDeCargo> listar() {
        return cargos.listarConUso();
    }

    /** Los seleccionables, para el formulario de CU-007. */
    public List<Cargo> seleccionables() {
        return cargos.activos();
    }

    /**
     * CU-131 pasos 4 a 8 · crear.
     *
     * <p>Si el nombre ya existe, quien lo rechaza es {@code uq_cargo_nombre} sobre
     * una columna {@code citext}, y la respuesta HTTP la construye {@code
     * TraduccionDeRestricciones} con el mensaje de FE-01. Aquí no se consulta
     * antes de insertar: daría una respuesta más bonita y una condición de
     * carrera.</p>
     */
    public Cargo crear(String nombre, String areaDependencia, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Cargo guardado = cargos.guardar(Cargo.nuevo(nombre, areaDependencia));
            auditar(AccionAuditable.CARGO_CREADO, guardado, actor, null, instantanea(guardado),
                    "Alta de cargo (CU-131)");
            return guardado;
        });
    }

    /**
     * CU-131 FA-02 · renombrar o reubicar.
     *
     * <p>La auditoría conserva el nombre anterior, que es lo que exige el criterio
     * de aceptación 4: sin él no habría forma de leer un asiento antiguo que
     * mencione un cargo ya renombrado.</p>
     */
    public Cargo modificar(CargoId id, String nombreNuevo, String areaNueva, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Cargo cargo = exigirQueExista(id);
            String antes = instantanea(cargo);

            cargo.renombrar(nombreNuevo);
            cargo.reubicar(areaNueva);
            Cargo guardado = cargos.guardar(cargo);

            auditar(AccionAuditable.CARGO_MODIFICADO, guardado, actor, antes, instantanea(guardado),
                    "Modificación de nombre o área (CU-131 FA-02)");
            return guardado;
        });
    }

    /** CU-131 FA-01 · desactivar. Los empleados que lo tienen asignado lo conservan (RN-19). */
    public Cargo desactivar(CargoId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Cargo cargo = exigirQueExista(id);
            String antes = instantanea(cargo);

            cargo.desactivar();
            Cargo guardado = cargos.guardar(cargo);

            auditar(AccionAuditable.CARGO_DESACTIVADO, guardado, actor, antes, instantanea(guardado),
                    "Desactivación de cargo (CU-131 FA-01)");
            return guardado;
        });
    }

    /**
     * Reactivar un cargo desactivado (DEC-079).
     *
     * <p>El Anexo H no tiene literal propio para esto, así que se audita como
     * {@code CARGO_MODIFICADO} y <b>el motivo del asiento lo distingue</b> de un
     * renombrado. Inventar {@code CARGO_REACTIVADO} sin añadirlo antes al anexo es
     * exactamente el error que DEC-073 documenta.</p>
     */
    public Cargo reactivar(CargoId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Cargo cargo = exigirQueExista(id);
            String antes = instantanea(cargo);

            cargo.reactivar();
            Cargo guardado = cargos.guardar(cargo);

            auditar(AccionAuditable.CARGO_MODIFICADO, guardado, actor, antes, instantanea(guardado),
                    "Reactivación de un cargo desactivado (DEC-079)");
            return guardado;
        });
    }

    private Cargo exigirQueExista(CargoId id) {
        return cargos.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("El cargo no existe."));
    }

    /** Representación del cargo para la auditoría. Ningún dato sensible: nombre, área y estado. */
    private static String instantanea(Cargo cargo) {
        return Instantanea.de()
                .con("nombre", cargo.nombre())
                .con("area", cargo.areaDependencia())
                .con("estado", cargo.estado().name())
                .json();
    }

    private void auditar(AccionAuditable accion, Cargo cargo, ActorDeLaOperacion actor,
                         String antes, String despues, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "cargo",
                cargo.id().map(CargoId::valor).orElse(null),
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
