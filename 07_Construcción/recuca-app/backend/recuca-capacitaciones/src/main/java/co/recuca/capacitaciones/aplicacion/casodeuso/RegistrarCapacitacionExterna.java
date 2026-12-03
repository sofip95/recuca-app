package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.CapacitacionExternaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.dominio.CapacitacionExterna;
import co.recuca.capacitaciones.dominio.CapacitacionExterna.Participante;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CU-081 · Registrar capacitación certificada por tercero (RF-CAP-08).
 *
 * <p>Trazabilidad: RN-07, RN-11, RN-19.</p>
 *
 * <h2>El certificado</h2>
 *
 * <p>Uno general para todos, uno por participante (FA-01), o ambos: cada
 * participante queda asociado a su certificado individual si lo tiene, y al
 * general si no (paso 6, criterio 2). Sin ninguno de los dos, un participante
 * quedaría sin soporte, y no se admite. Formatos PDF, JPG o PNG (FE-02).</p>
 *
 * <h2>FA-02 · certificado con vencimiento</h2>
 *
 * <p>No se acopla a M03: la pantalla ofrece, tras registrar, cargarlo además
 * como documento del empleado con la pantalla ya existente de CU-021, que es
 * la que lo pone bajo el control de vencimientos (CU-030).</p>
 */
public class RegistrarCapacitacionExterna {

    private static final Set<FormatoDeArchivo> ADMITIDOS = Set.of(FormatoDeArchivo.PDF, FormatoDeArchivo.JPG,
            FormatoDeArchivo.PNG);

    private final CapacitacionExternaRepositorio externas;
    private final EmpleadosParaCapacitaciones empleados;
    private final AlmacenDeArchivos almacen;
    private final GestorDeTransacciones transacciones;
    private final Bitacora bitacora;

    public RegistrarCapacitacionExterna(CapacitacionExternaRepositorio externas, EmpleadosParaCapacitaciones empleados,
                                        AlmacenDeArchivos almacen, Auditor auditor,
                                        GestorDeTransacciones transacciones) {
        this.externas = externas;
        this.empleados = empleados;
        this.almacen = almacen;
        this.transacciones = transacciones;
        this.bitacora = new Bitacora(auditor);
    }

    public record ArchivoRecibido(String nombre, byte[] contenido) {}

    public record ParticipanteConNombre(Participante participante, Empleado empleado) {}

    public record Detalle(CapacitacionExterna capacitacion, List<ParticipanteConNombre> participantes) {}

    public record Certificado(ArchivoAlmacenado archivo, byte[] contenido) {}

    public List<CapacitacionExterna> listar() {
        return externas.listar();
    }

    public Detalle detalle(long id) {
        CapacitacionExterna c = externas.porId(id)
                .orElseThrow(() -> new RecursoNoEncontrado("La capacitación externa no existe."));
        Map<EmpleadoId, Empleado> nombres = empleados.porIds(
                c.participantes().stream().map(Participante::empleadoId).toList());
        return new Detalle(c, c.participantes().stream()
                .map(p -> new ParticipanteConNombre(p, nombres.get(p.empleadoId()))).toList());
    }

    /** Pasos 2 a 7. */
    public CapacitacionExterna registrar(String nombre, String entidad, LocalDate fecha, List<EmpleadoId> participantes,
                                         ArchivoRecibido general, Map<EmpleadoId, ArchivoRecibido> individuales,
                                         ActorDeLaOperacion actor) {
        Set<EmpleadoId> ids = participantes == null ? Set.of() : new LinkedHashSet<>(participantes);
        if (ids.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_PARTICIPANTES",
                    "Seleccione al menos un empleado participante (CU-081 FE-01).");
        }
        Map<EmpleadoId, ArchivoRecibido> propios = individuales == null ? Map.of() : individuales;
        if (!ids.containsAll(propios.keySet())) {
            throw new ReglaDeNegocioViolada("CERTIFICADO_SIN_PARTICIPANTE",
                    "Hay un certificado individual de un empleado que no figura como participante.");
        }
        if (general == null && !propios.keySet().containsAll(ids)) {
            throw new ReglaDeNegocioViolada("SIN_CERTIFICADO",
                    "Adjunte el certificado general, o uno por cada participante (CU-081 paso 3, FA-01).");
        }
        // FE-02 · todo formato se valida antes de guardar nada.
        String formatoGeneral = general == null ? null : formato(general);
        for (ArchivoRecibido a : propios.values()) formato(a);

        // RN-11 · solo empleados activos, con su periodo vigente (criterio C7).
        List<PeriodoLaboralId> periodos = new ArrayList<>();
        for (EmpleadoId id : ids) {
            Empleado e = empleados.porId(id).orElseThrow(() -> new RecursoNoEncontrado("Un participante no existe."));
            periodos.add(empleados.periodoVigente(id).filter(p -> e.activo()).orElseThrow(() ->
                    new ReglaDeNegocioViolada("PARTICIPANTE_RETIRADO",
                            e.nombreCompleto() + " está retirado: solo se registran empleados activos (RN-11).")));
        }

        return transacciones.enTransaccion(() -> {
            ArchivoAlmacenado certGeneral = general == null ? null
                    : almacen.guardar("capacitaciones", general.nombre(), formatoGeneral, general.contenido());
            List<Participante> lista = new ArrayList<>();
            int i = 0;
            for (EmpleadoId id : ids) {
                ArchivoRecibido propio = propios.get(id);
                ArchivoAlmacenado cert = propio == null ? null
                        : almacen.guardar("capacitaciones", propio.nombre(), formato(propio), propio.contenido());
                lista.add(new Participante(null, id, periodos.get(i++), cert));
            }
            CapacitacionExterna guardada = externas.registrar(
                    new CapacitacionExterna(null, nombre, entidad, fecha, certGeneral, lista));
            bitacora.registrar(AccionAuditable.CAPACITACION_EXTERNA_REGISTRADA, "capacitacion_externa",
                    guardada.id(), actor, null, null,
                    Instantanea.de().con("nombre", guardada.nombre())
                            .con("entidad", guardada.entidadCertificadora())
                            .con("fecha", guardada.fecha().toString())
                            .con("participantes", lista.size())
                            .con("certificadosIndividuales", propios.size()).json(),
                    "Capacitación certificada por tercero (CU-081)");
            return guardada;
        });
    }

    /** El certificado de un participante: el individual si lo tiene, si no el general. */
    public Certificado certificado(long capacitacionId, EmpleadoId empleado, ActorDeLaOperacion actor) {
        CapacitacionExterna c = externas.porId(capacitacionId)
                .orElseThrow(() -> new RecursoNoEncontrado("La capacitación externa no existe."));
        ArchivoAlmacenado archivo;
        if (empleado == null) {
            archivo = c.certificadoGeneral();
        } else {
            Participante p = c.participantes().stream().filter(x -> x.empleadoId().equals(empleado)).findFirst()
                    .orElseThrow(() -> new RecursoNoEncontrado("Ese empleado no participó."));
            archivo = p.certificado() != null ? p.certificado() : c.certificadoGeneral();
        }
        if (archivo == null) throw new RecursoNoEncontrado("No hay certificado.");
        byte[] contenido = almacen.leer(archivo.ruta());
        bitacora.registrar(AccionAuditable.CERTIFICADO_DESCARGADO, "capacitacion_externa", capacitacionId, actor,
                empleado, null, null, "Descarga del certificado de una capacitación externa");
        return new Certificado(archivo, contenido);
    }

    private static String formato(ArchivoRecibido a) {
        return FormatoDeArchivo.detectar(a.contenido()).filter(ADMITIDOS::contains)
                .orElseThrow(() -> new ReglaDeNegocioViolada("FORMATO_NO_ADMITIDO",
                        "Formato de certificado no admitido (" + a.nombre() + "). Se aceptan PDF, JPG o PNG "
                        + "(CU-081 FE-02).")).name();
    }
}
