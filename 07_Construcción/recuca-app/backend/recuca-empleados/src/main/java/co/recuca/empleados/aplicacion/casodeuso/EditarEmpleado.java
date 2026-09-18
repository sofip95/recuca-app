package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CorreccionDeCorreoDeAcceso;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.CampoModificado;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.PeriodoLaboral;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * CU-008 · Editar información de un empleado.
 *
 * <p>Trazabilidad: RF-EMP-04, RF-EMP-05, RF-USR-01 · RN-01 (cédula inmutable),
 * RN-02 (el empleado no edita directamente), RN-07 (auditoría con valor anterior
 * y nuevo), RN-21 (los derivados se corrigen en su origen).</p>
 *
 * <h2>Quién puede llegar aquí</h2>
 *
 * <p>Solo el administrador (criterio de aceptación 4: «el empleado no puede
 * llegar a esta funcionalidad por ninguna vía»). Cuando la modificación la
 * ejecuta el propio empleado sobre sus datos no aplica este caso de uso sino
 * CU-014, condicionado a una solicitud vigente (FA-02, RN-02). Son dos casos de
 * uso y serán dos clases: fusionarlos en una con un indicador convertiría RN-02
 * en un {@code if}, que es exactamente lo que un olvido desactiva.</p>
 *
 * <p>Por eso el asiento sale siempre con origen {@code ADMINISTRADOR}. CU-014
 * emitirá {@code EMPLEADO_MODIFICADO} con origen
 * {@code EMPLEADO_BAJO_SOLICITUD}, y esa diferencia es el criterio de
 * aceptación 3 de CU-014: la auditoría distingue quién hizo el cambio.</p>
 *
 * <h2>Lo que no se puede tocar</h2>
 *
 * <ul>
 *   <li><b>La cédula</b> (FE-02, RN-01): no es que se rechace, es que no hay por
 *       dónde enviarla. {@link DatosDeLaFicha} no la contiene y {@link Empleado}
 *       no tiene operación que la reemplace.</li>
 *   <li><b>El correo, tras el primer inicio de sesión</b> (FE-01, RF-USR-01). Que
 *       el empleado haya entrado alguna vez lo sabe M01; llega por un puerto
 *       pequeño entre contextos ({@link AccesoDelEmpleado}), no consultando su
 *       tabla. Ese principio de «puerto diminuto» es el que DEC-066 aplica a otro
 *       puerto —{@code EstadoDelEmpleado}, de CU-003 y CU-130—; aquí se sigue por
 *       analogía, no porque DEC-066 lo decida.</li>
 *   <li><b>Área, tipo de contrato y fecha de ingreso</b> (paso 2, RN-21): son
 *       derivados y no tienen columna. Se corrigen en su origen —el cargo, el
 *       contrato vigente y el periodo laboral—.</li>
 * </ul>
 *
 * <h2>Una edición que no cambia nada no genera asiento</h2>
 *
 * <p>Abrir una ficha, no tocar nada y pulsar guardar es frecuente. Un asiento por
 * cada una de esas veces llenaría la bitácora de ruido con valor anterior igual
 * al nuevo, y CU-015 —que existe para responder «quién cambió qué»— se volvería
 * ilegible justo cuando más falta hace, que es cuando hay muchos registros.</p>
 *
 * <h2>FA-01 · corregir el correo antes del primer ingreso</h2>
 *
 * <p>Si el correo cambió y el empleado <b>no</b> ha iniciado sesión —el único
 * caso en que {@link Empleado#editar} lo permite—, y además tiene cuenta creada,
 * el cambio tiene que arrastrar a esa cuenta: el aviso anterior fue a un buzón
 * ajeno. Eso lo hace el mecanismo de CU-003 FA-01 —cambiar el identificador,
 * reemitir la credencial inicial con fecha nueva, reenviar el aviso—, disparado
 * por el puerto {@link CorreccionDeCorreoDeAcceso}; aquí no se reimplementa nada.</p>
 *
 * <p>Va dentro de la misma transacción a propósito: si el correo nuevo ya
 * pertenece a otra cuenta, el rechazo ({@code CORREO_YA_ASOCIADO}) revierte
 * también la edición de la ficha. El correo no puede quedar aplicado aquí y
 * rechazado en la cuenta. El asiento de la corrección se <b>suma</b> al
 * {@code EMPLEADO_MODIFICADO} de esta edición, no lo reemplaza.</p>
 */
public class EditarEmpleado {

    private final EmpleadoRepositorio empleados;
    private final PeriodoLaboralRepositorio periodos;
    private final AccesoDelEmpleado acceso;
    private final CorreccionDeCorreoDeAcceso correccionDeCorreo;
    private final SeleccionesDeLaFicha selecciones;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public EditarEmpleado(EmpleadoRepositorio empleados,
                          PeriodoLaboralRepositorio periodos,
                          AccesoDelEmpleado acceso,
                          CorreccionDeCorreoDeAcceso correccionDeCorreo,
                          CargoRepositorio cargos,
                          CatalogoParametricoRepositorio catalogos,
                          Auditor auditor,
                          GestorDeTransacciones transacciones,
                          Reloj reloj) {
        this.empleados = empleados;
        this.periodos = periodos;
        this.acceso = acceso;
        this.correccionDeCorreo = correccionDeCorreo;
        this.selecciones = new SeleccionesDeLaFicha(cargos, catalogos);
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public Resultado ejecutar(EmpleadoId id, DatosDeLaFicha ficha, ActorDeLaOperacion actor) {
        LocalDate hoy = reloj.hoy();

        return transacciones.enTransaccion(() -> {
            Empleado empleado = empleados.porId(id).orElseThrow(
                    () -> new RecursoNoEncontrado("El empleado no existe."));

            if (!empleado.estaActivo()) {
                // RN-04: la ficha de un retirado se muestra en modo consulta
                // histórica, «sin acciones de edición» (CU-009 FA-01, CU-018
                // criterio 2). Sin esta comprobación, la interfaz sería lo único
                // que lo impide, y una petición construida a mano la evitaría.
                throw new ReglaDeNegocioViolada("EMPLEADO_RETIRADO_NO_EDITABLE",
                        "El empleado está retirado y su ficha es de consulta histórica; "
                        + "para reanudar el vínculo corresponde el reingreso (RN-04, CU-127).");
            }

            selecciones.exigirCoherencia(ficha.datosLaborales(), ficha.perfilSocial(),
                    CambiosDeLaFicha.cambioAlgunaSeleccion(empleado, ficha));

            String habitosAntes = empleado.informacionDeVida().habitosVidaSalud();
            String correoAntes = empleado.identidad().correo();

            List<CampoModificado> cambios = new ArrayList<>(empleado.editar(
                    ficha.identidad(),
                    ficha.datosMedicos(),
                    ficha.datosLaborales(),
                    ficha.perfilSocial(),
                    ficha.informacionDeVida(),
                    ficha.tallas(),
                    acceso.yaInicioSesionAlgunaVez(id),
                    hoy));

            CambiosDeLaFicha.anadirCambioDeHabitos(cambios, habitosAntes,
                    empleado.informacionDeVida().habitosVidaSalud());

            if (cambios.isEmpty()) {
                return new Resultado(empleado, List.of());
            }

            Empleado guardado = empleados.guardar(empleado);
            auditar(guardado, cambios, actor);

            // FA-01 · el correo cambió y —por haber llegado hasta aquí—
            // Empleado.editar lo permitió, es decir el empleado no ha iniciado
            // sesión. Si tiene cuenta, arrastra el cambio (identificador nuevo,
            // credencial reemitida con fecha nueva, aviso reenviado); si no la
            // tiene, el puerto no hace nada. Dentro de esta transacción: un
            // CORREO_YA_ASOCIADO revierte también la edición de la ficha.
            String correoNuevo = guardado.identidad().correo();
            if (!correoAntes.equalsIgnoreCase(correoNuevo)) {
                correccionDeCorreo.corregirCorreoAntesDelPrimerIngreso(id, correoNuevo, actor);
            }

            return new Resultado(guardado, List.copyOf(cambios));
        });
    }

    /**
     * Un asiento por edición, con <b>solo los campos que cambiaron</b> y sus dos
     * valores (RF-EMP-05, criterio de aceptación 1).
     *
     * <p>Un asiento y no uno por campo: {@code registro_auditoria} no tiene
     * columna «campo» —la referencia a lo modificado son {@code valor_anterior} y
     * {@code valor_nuevo}, ambos {@code jsonb}—, de modo que un asiento por campo
     * repetiría diez veces el actor, el instante y el motivo para describir una
     * sola operación, y CU-015 mostraría diez filas donde ocurrió una cosa.</p>
     *
     * <p>Va {@code periodo_laboral_id} del vínculo vigente: CU-015 FA-01 exige
     * distinguir a qué periodo pertenece cada registro cuando el empleado
     * reingresó (RN-13).</p>
     */
    private void auditar(Empleado empleado, List<CampoModificado> cambios, ActorDeLaOperacion actor) {
        Instantanea antes = Instantanea.de();
        Instantanea despues = Instantanea.de();
        for (CampoModificado c : cambios) {
            antes.con(c.codigo(), c.valorAnterior());
            despues.con(c.codigo(), c.valorNuevo());
        }

        EmpleadoId id = empleado.id().orElseThrow();
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.EMPLEADO_MODIFICADO,
                ResultadoDeLaAccion.EXITOSO,
                "empleado",
                id.valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                id,
                antes.json(),
                despues.json(),
                "Edición de ficha por el administrador: " + cambios.size()
                        + (cambios.size() == 1 ? " campo modificado" : " campos modificados")
                        + " (CU-008)",
                // CU-008 es la vía del ADMINISTRADOR. La del empleado es CU-014 y
                // emitirá EMPLEADO_BAJO_SOLICITUD: la distinción es su criterio
                // de aceptación 3.
                OrigenDelCambio.ADMINISTRADOR,
                null,
                periodos.vigenteDe(id).flatMap(PeriodoLaboral::id).orElse(null)));
    }

    /** Lo modificado, para que la confirmación del paso 7 pueda decir qué cambió. */
    public record Resultado(Empleado empleado, List<CampoModificado> cambios) {

        public boolean huboCambios() {
            return !cambios.isEmpty();
        }
    }
}
