package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.aplicacion.puerto.MotorDePlantillas;
import co.recuca.contratos.aplicacion.puerto.PlantillaDeContratoRepositorio;
import co.recuca.contratos.dominio.CampoDePlantilla;
import co.recuca.contratos.dominio.PlantillaContratoId;
import co.recuca.contratos.dominio.PlantillaDeContrato;
import co.recuca.contratos.dominio.TipoContrato;
import co.recuca.contratos.dominio.VersionDePlantilla;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * CU-036 · Administrar plantillas de contrato (RF-CON-04, DEC-202).
 *
 * <p>La plantilla es un Word ({@code .docx}) con marcas {@code {{codigo}}}
 * donde van los datos. Al subirla, Recuca lee todas las marcas y las compara
 * con {@link CampoDePlantilla#catalogo()}: una marca desconocida rechaza la
 * plantilla antes de guardarla (paso 6, FE-01), porque si no fallaría al
 * generar. Solo se acepta Word: un PDF no se puede rellenar, aunque la
 * columna {@code archivo_formato} lo admita desde el diseño original.</p>
 *
 * <p>No hay eliminación (FE-02, RN-19), solo desactivación (FA-01). Tampoco
 * hay reactivación: CU-036 no la define, y una plantilla corregida es una
 * versión nueva (FA-02).</p>
 */
public class AdministrarPlantillasDeContrato {

    private final PlantillaDeContratoRepositorio plantillas;
    private final MotorDePlantillas motor;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public AdministrarPlantillasDeContrato(PlantillaDeContratoRepositorio plantillas, MotorDePlantillas motor,
                                           AlmacenDeArchivos almacen, Auditor auditor,
                                           GestorDeTransacciones transacciones, Reloj reloj) {
        this.plantillas = plantillas;
        this.motor = motor;
        this.almacen = almacen;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Una plantilla con su versión vigente, para la lista de CU-036 paso 2. */
    public record PlantillaConVersion(PlantillaDeContrato plantilla, VersionDePlantilla versionVigente) {}

    /** CU-036 pasos 2 · todas, activas y desactivadas. */
    public List<PlantillaConVersion> listar() {
        return plantillas.todas().stream()
                .map(p -> new PlantillaConVersion(p,
                        plantillas.versionVigenteDe(p.id().orElseThrow()).orElseThrow()))
                .toList();
    }

    public List<VersionDePlantilla> versiones(PlantillaContratoId id) {
        exigir(id);
        return plantillas.versionesDe(id);
    }

    /** El archivo de una versión, para revisarlo en Word. */
    public VersionDePlantilla version(long versionId) {
        return plantillas.versionPorId(versionId)
                .orElseThrow(() -> new RecursoNoEncontrado("No existe esa versión de plantilla."));
    }

    public byte[] contenidoDe(VersionDePlantilla version) {
        return almacen.leer(version.archivo().ruta());
    }

    /** CU-036 pasos 3 a 8 · plantilla nueva, con su versión 1. */
    public PlantillaConVersion crear(String nombre, TipoContrato tipo, byte[] contenido, String nombreArchivo,
                                     ActorDeLaOperacion actor) {
        PlantillaDeContrato nueva = PlantillaDeContrato.nueva(nombre, tipo);
        if (plantillas.existeConNombre(nueva.nombre())) {
            throw new ReglaDeNegocioViolada("PLANTILLA_DUPLICADA",
                    "Ya existe una plantilla llamada «" + nueva.nombre() + "».");
        }
        List<CampoDePlantilla> campos = validar(contenido);
        return transacciones.enTransaccion(() -> {
            PlantillaDeContrato guardada = plantillas.guardar(nueva);
            VersionDePlantilla version = plantillas.agregarVersion(new VersionDePlantilla(null,
                    guardada.id().orElseThrow(), 1, guardarArchivo(contenido, nombreArchivo), reloj.ahora(),
                    true, campos));
            auditar(AccionAuditable.PLANTILLA_CREADA, guardada, version, actor, "Plantilla de contrato creada (CU-036)");
            return new PlantillaConVersion(guardada, version);
        });
    }

    /** CU-036 FA-02 · versión nueva; la anterior se conserva para los documentos ya generados. */
    public PlantillaConVersion nuevaVersion(PlantillaContratoId id, byte[] contenido, String nombreArchivo,
                                            ActorDeLaOperacion actor) {
        PlantillaDeContrato plantilla = exigir(id);
        if (!plantilla.estaActiva()) {
            throw new ReglaDeNegocioViolada("PLANTILLA_DESACTIVADA",
                    "La plantilla está desactivada; no se le agregan versiones.");
        }
        List<CampoDePlantilla> campos = validar(contenido);
        int siguiente = plantillas.versionVigenteDe(id).map(v -> v.numero() + 1).orElse(1);
        return transacciones.enTransaccion(() -> {
            VersionDePlantilla version = plantillas.agregarVersion(new VersionDePlantilla(null, id, siguiente,
                    guardarArchivo(contenido, nombreArchivo), reloj.ahora(), true, campos));
            auditar(AccionAuditable.PLANTILLA_VERSIONADA, plantilla, version, actor,
                    "Versión nueva de una plantilla de contrato (CU-036 FA-02)");
            return new PlantillaConVersion(plantilla, version);
        });
    }

    /** CU-036 FA-01. */
    public PlantillaConVersion desactivar(PlantillaContratoId id, ActorDeLaOperacion actor) {
        PlantillaDeContrato plantilla = exigir(id);
        plantilla.desactivar();
        return transacciones.enTransaccion(() -> {
            PlantillaDeContrato guardada = plantillas.guardar(plantilla);
            VersionDePlantilla vigente = plantillas.versionVigenteDe(id).orElseThrow();
            auditar(AccionAuditable.PLANTILLA_DESACTIVADA, guardada, vigente, actor,
                    "Plantilla de contrato desactivada (CU-036 FA-01)");
            return new PlantillaConVersion(guardada, vigente);
        });
    }

    /**
     * Paso 6 / FE-01 · el archivo tiene que ser un Word y todas sus marcas
     * tienen que ser campos conocidos.
     */
    private List<CampoDePlantilla> validar(byte[] contenido) {
        Optional<FormatoDeArchivo> formato = FormatoDeArchivo.detectar(contenido);
        if (formato.isEmpty() || formato.get() != FormatoDeArchivo.DOCX) {
            throw new ReglaDeNegocioViolada("PLANTILLA_NO_ES_WORD",
                    "La plantilla debe ser un documento de Word (.docx).");
        }
        Set<String> marcas = motor.marcasDe(contenido);
        Set<String> desconocidas = CampoDePlantilla.desconocidas(marcas);
        if (!desconocidas.isEmpty()) {
            throw new ReglaDeNegocioViolada("CAMPO_VARIABLE_INEXISTENTE",
                    "La plantilla usa campos que no existen: "
                    + String.join(", ", desconocidas.stream().map(m -> "{{" + m + "}}").toList())
                    + ". Revise que estén escritos igual que en la lista de campos disponibles (CU-036 FE-01).");
        }
        return new TreeSet<>(marcas).stream().map(m -> CampoDePlantilla.porCodigo(m).orElseThrow()).toList();
    }

    private ArchivoAlmacenado guardarArchivo(byte[] contenido, String nombreOriginal) {
        return almacen.guardar("contratos/plantillas", nombreOriginal == null ? "plantilla.docx" : nombreOriginal,
                FormatoDeArchivo.DOCX.name(), contenido);
    }

    private PlantillaDeContrato exigir(PlantillaContratoId id) {
        return plantillas.porId(id).orElseThrow(() -> new RecursoNoEncontrado("No existe esa plantilla de contrato."));
    }

    private void auditar(AccionAuditable accion, PlantillaDeContrato plantilla, VersionDePlantilla version,
                         ActorDeLaOperacion actor, String motivo) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "plantilla_contrato",
                plantilla.id().map(PlantillaContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                Instantanea.de()
                        .con("nombre", plantilla.nombre())
                        .con("tipoContrato", plantilla.tipoAplicable().name())
                        .con("estado", plantilla.estado().name())
                        .con("version", version.numero())
                        .con("campos", version.campos().stream().map(CampoDePlantilla::codigo).toList().toString())
                        .json(),
                motivo,
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }
}
