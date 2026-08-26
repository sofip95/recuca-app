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
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.dominio.CampoModificado;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
import co.recuca.empleados.dominio.SolicitudId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * CU-014 · Actualizar datos propios habilitados por solicitud.
 *
 * <p>Trazabilidad: RF-EMP-04, RF-EMP-05 · RN-02, RN-07.</p>
 *
 * <h2>Es la única vía por la que el empleado modifica su ficha</h2>
 *
 * <p>Y por eso es una clase aparte de CU-008 y no una bandera dentro de ella. El
 * criterio de aceptación 4 de CU-008 dice que el empleado «no puede llegar a esa
 * funcionalidad por ninguna vía»; con un {@code if} compartido, esa imposibilidad
 * dependería de que nadie invirtiera la condición por error. Aquí depende de que
 * no exista la ruta.</p>
 *
 * <h2>Qué se comprueba en el servidor, y por qué ahí</h2>
 *
 * <p>La pantalla presenta solo los campos habilitados y el resto en modo consulta
 * (paso 2). Eso es comodidad, no seguridad: el cuerpo de la petición lleva la
 * ficha entera y puede construirse a mano. Lo que hace cumplir RN-02 es el paso
 * de más abajo: <b>se calcula qué cambió de verdad</b> comparando la ficha
 * guardada con la recibida, y si algún campo modificado queda fuera de la
 * solicitud, la petición se rechaza entera (FE-02, criterio de aceptación 2).</p>
 *
 * <p><b>El intento queda registrado aunque la operación se retroceda.</b> Se
 * audita con {@code registrar} —transacción propia (DEC-084)— justo porque la
 * transacción del caso de uso va a deshacerse: un intento de modificar un campo
 * no habilitado es exactamente lo que RN-07 llama acción crítica, y con la
 * transacción compartida no dejaría rastro.</p>
 *
 * <h2>La solicitud se consume</h2>
 *
 * <p>Al guardar, la solicitud pasa a {@code ATENDIDA} (paso 5) y deja de habilitar
 * (criterio de aceptación 4). Habilita <b>una</b> actualización, no un permiso
 * abierto sobre esos campos: si el empleado necesita corregir otra vez, hace
 * falta otra solicitud, y esa segunda vuelta a pedir permiso es justo lo que
 * RN-02 persigue.</p>
 *
 * <h2>Una excepción deliberada: guardar sin cambios no consume la solicitud</h2>
 *
 * <p>Si la ficha recibida es idéntica a la guardada no hay nada que auditar —la
 * misma regla de CU-008— y la solicitud <b>sigue vigente</b>. Consumirla ahí
 * dejaría al empleado sin su autorización por haber abierto el formulario y
 * pulsado guardar, que es un accidente frecuente y no una actualización.</p>
 */
public class ActualizarDatosPropios {

    private final EmpleadoRepositorio empleados;
    private final SolicitudRepositorio solicitudes;
    private final AccesoDelEmpleado acceso;
    private final SeleccionesDeLaFicha selecciones;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public ActualizarDatosPropios(EmpleadoRepositorio empleados,
                                  SolicitudRepositorio solicitudes,
                                  AccesoDelEmpleado acceso,
                                  CargoRepositorio cargos,
                                  CatalogoParametricoRepositorio catalogos,
                                  Auditor auditor,
                                  GestorDeTransacciones transacciones,
                                  Reloj reloj) {
        this.empleados = empleados;
        this.solicitudes = solicitudes;
        this.acceso = acceso;
        this.selecciones = new SeleccionesDeLaFicha(cargos, catalogos);
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Paso 1 · lo que el empleado ve en su perfil: sus solicitudes, la última primero. */
    public List<SolicitudDeActualizacion> misSolicitudes(EmpleadoId empleadoDeLaSesion) {
        return solicitudes.historialDe(empleadoDeLaSesion);
    }

    public Resultado ejecutar(EmpleadoId empleadoDeLaSesion,
                              SolicitudId solicitudId,
                              DatosDeLaFicha ficha,
                              ActorDeLaOperacion actor) {
        LocalDate hoy = reloj.hoy();

        return transacciones.enTransaccion(() -> {
            SolicitudDeActualizacion solicitud = solicitudes.porId(solicitudId)
                    .filter(s -> s.empleadoId().equals(empleadoDeLaSesion))
                    // No encontrada y ajena responden lo mismo, y es deliberado:
                    // un 403 sobre la solicitud de otra persona confirmaría que
                    // existe. El empleado no tiene por qué poder averiguar qué
                    // solicitudes hay en el sistema probando identificadores.
                    .orElseThrow(() -> new RecursoNoEncontrado("La solicitud no existe."));

            Empleado empleado = empleados.porId(empleadoDeLaSesion).orElseThrow(
                    () -> new RecursoNoEncontrado("El empleado no existe."));

            if (!empleado.estaActivo()) {
                throw new ReglaDeNegocioViolada("EMPLEADO_RETIRADO",
                        "El vínculo del empleado está terminado y su ficha es de consulta "
                        + "histórica (RN-04, RN-14).");
            }
            if (!solicitud.estaVigente()) {
                // FE-01. El agregado también lo impediría al atenderla, pero
                // fallar antes de tocar la ficha evita calcular un diferencial
                // que no se va a usar y da un mensaje que habla de la solicitud,
                // no de la edición.
                throw new ReglaDeNegocioViolada("SOLICITUD_NO_VIGENTE",
                        "La solicitud está " + solicitud.estado() + " y no habilita ninguna "
                        + "edición (CU-014 FE-01, RN-02).");
            }

            selecciones.exigirCoherencia(ficha.datosLaborales(), ficha.perfilSocial(),
                    CambiosDeLaFicha.cambioAlgunaSeleccion(empleado, ficha));

            String habitosAntes = empleado.informacionDeVida().habitosVidaSalud();

            List<CampoModificado> cambios = new ArrayList<>(empleado.editar(
                    ficha.identidad(),
                    ficha.datosMedicos(),
                    ficha.datosLaborales(),
                    ficha.perfilSocial(),
                    ficha.informacionDeVida(),
                    ficha.tallas(),
                    acceso.yaInicioSesionAlgunaVez(empleadoDeLaSesion),
                    hoy));

            CambiosDeLaFicha.anadirCambioDeHabitos(cambios, habitosAntes,
                    empleado.informacionDeVida().habitosVidaSalud());

            List<String> fuera = solicitud.fueraDeAlcance(
                    cambios.stream().map(CampoModificado::codigo).toList());
            if (!fuera.isEmpty()) {
                auditarIntentoRechazado(solicitud, fuera, actor);
                throw new ReglaDeNegocioViolada("CAMPO_NO_HABILITADO",
                        "La solicitud no habilita estos campos: " + String.join(", ", fuera)
                        + ". El empleado solo puede modificar los campos que la solicitud "
                        + "autoriza (CU-014 FE-02, RN-02).");
            }

            if (cambios.isEmpty()) {
                return new Resultado(empleado, List.of(), solicitud);
            }

            Empleado guardado = empleados.guardar(empleado);
            solicitud.atender(reloj.ahora());
            SolicitudDeActualizacion atendida = solicitudes.guardar(solicitud);

            auditarLaEdicion(guardado, cambios, atendida, actor);
            auditarElCierre(atendida, cambios, actor);
            return new Resultado(guardado, List.copyOf(cambios), atendida);
        });
    }

    /**
     * El asiento del cambio, con origen {@code EMPLEADO_BAJO_SOLICITUD}.
     *
     * <p>Es el criterio de aceptación 3 —«la auditoría distingue los cambios
     * hechos por el empleado de los hechos por el administrador»— y se cumple con
     * esta columna, no con el texto del motivo: quien filtre la bitácora por
     * origen tiene que poder separarlos sin leer prosa.</p>
     *
     * <p>La acción es {@code EMPLEADO_MODIFICADO}, la misma de CU-008, y también
     * a propósito: lo que ocurrió es lo mismo —la ficha cambió— y CU-015 debe
     * mostrar las dos ediciones juntas en el historial del empleado. Lo que las
     * distingue es el origen.</p>
     */
    private void auditarLaEdicion(Empleado empleado,
                                  List<CampoModificado> cambios,
                                  SolicitudDeActualizacion solicitud,
                                  ActorDeLaOperacion actor) {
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
                "El empleado actualizó " + cambios.size()
                        + (cambios.size() == 1 ? " campo" : " campos")
                        + " amparado en la solicitud " + solicitud.id().orElseThrow()
                        + " (CU-014)",
                OrigenDelCambio.EMPLEADO_BAJO_SOLICITUD,
                null,
                solicitud.periodoLaboralId()));
    }

    /**
     * El asiento del cierre de la solicitud, separado del anterior.
     *
     * <p>Dos asientos y no uno porque son dos hechos sobre dos entidades
     * distintas —la ficha cambió, la solicitud se consumió— y el Anexo H tiene un
     * literal para cada uno. Fundirlos obligaría a elegir una sola
     * {@code entidad_id}, y la consulta por solicitud de CU-013 o la consulta por
     * empleado de CU-015 perderían uno de los dos hechos.</p>
     */
    private void auditarElCierre(SolicitudDeActualizacion solicitud,
                                 List<CampoModificado> cambios,
                                 ActorDeLaOperacion actor) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.SOLICITUD_ATENDIDA,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_habilitacion",
                solicitud.id().orElseThrow().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                Instantanea.de().con("estado", "VIGENTE").json(),
                Instantanea.de()
                        .con("estado", solicitud.estado().name())
                        .con("campos_modificados", cambios.size())
                        .json(),
                "La solicitud se atendió y deja de habilitar nuevas ediciones (CU-014 paso 5)",
                OrigenDelCambio.EMPLEADO_BAJO_SOLICITUD,
                null,
                solicitud.periodoLaboralId()));
    }

    /**
     * FE-02 · el intento de modificar un campo que la solicitud no habilita.
     *
     * <p>{@code registrar} y no {@code registrarConLaOperacion}: la transacción va
     * a retroceder al lanzar la excepción, y con el asiento dentro se perdería
     * justo el hecho que interesa vigilar. Es la misma razón por la que los
     * intentos fallidos de autenticación se auditan así (RF-USR-04, DEC-084).</p>
     *
     * <p>No se registran los valores que se intentaron poner, solo los códigos de
     * los campos: el intento puede incluir datos sensibles —los hábitos de vida y
     * salud son habilitables— y la bitácora es de retención indefinida.</p>
     */
    private void auditarIntentoRechazado(SolicitudDeActualizacion solicitud,
                                         List<String> camposFueraDeAlcance,
                                         ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.EMPLEADO_MODIFICADO,
                ResultadoDeLaAccion.FALLIDO,
                "empleado",
                solicitud.empleadoId().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                null,
                Instantanea.de()
                        .con("campos_no_habilitados", String.join(", ", camposFueraDeAlcance))
                        .con("solicitud_id", solicitud.id().orElseThrow().valor())
                        .json(),
                "Intento de modificar campos que la solicitud no habilita (CU-014 FE-02, RN-02)",
                OrigenDelCambio.EMPLEADO_BAJO_SOLICITUD,
                null,
                null));
    }

    /** Lo modificado y la solicitud ya consumida, para la confirmación del paso 7. */
    public record Resultado(Empleado empleado,
                            List<CampoModificado> cambios,
                            SolicitudDeActualizacion solicitud) {

        public boolean huboCambios() {
            return !cambios.isEmpty();
        }
    }
}
