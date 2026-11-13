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
import co.recuca.contratos.aplicacion.puerto.CargoDelCatalogo;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.aplicacion.puerto.ConversorAPdf;
import co.recuca.contratos.aplicacion.puerto.DatosDelEmpleadoParaPlantilla;
import co.recuca.contratos.aplicacion.puerto.DocumentoDeContratoRepositorio;
import co.recuca.contratos.aplicacion.puerto.MotorDePlantillas;
import co.recuca.contratos.aplicacion.puerto.PlantillaDeContratoRepositorio;
import co.recuca.contratos.dominio.CampoDePlantilla;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.DocumentoDeContrato;
import co.recuca.contratos.dominio.PlantillaContratoId;
import co.recuca.contratos.dominio.PlantillaDeContrato;
import co.recuca.contratos.dominio.VersionDePlantilla;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * CU-034 · Generar contrato a partir de plantilla (RF-CON-04, RN-07, RN-19,
 * DEC-202).
 *
 * <p>Rellena la versión vigente de la plantilla con los datos del empleado y
 * del contrato, la convierte a PDF y guarda el resultado como documento del
 * contrato. Regenerar crea un documento nuevo y deja el anterior como no
 * vigente (criterio 3). El PDF es el que se envía a firma (CU-035, modo
 * «Contrato» de M15).</p>
 *
 * <p><b>FE-02 antes que nada.</b> Si a la ficha o al contrato le falta un dato
 * que la plantilla usa, se dice cuál y no se genera nada. Un contrato con un
 * hueco donde iba la cédula es peor que ningún contrato.</p>
 *
 * <p><b>FE-03.</b> Si la conversión a PDF falla, no se guarda nada, se audita
 * el fallo y se informa para reintentar. El contrato no cambia.</p>
 */
public class GenerarDocumentoDeContrato {

    private static final String[] MESES = {"enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
            "agosto", "septiembre", "octubre", "noviembre", "diciembre"};

    private final ContratoRepositorio contratos;
    private final PlantillaDeContratoRepositorio plantillas;
    private final DocumentoDeContratoRepositorio documentos;
    private final DatosDelEmpleadoParaPlantilla datosDelEmpleado;
    private final CargoDelCatalogo cargos;
    private final MotorDePlantillas motor;
    private final ConversorAPdf conversor;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public GenerarDocumentoDeContrato(ContratoRepositorio contratos, PlantillaDeContratoRepositorio plantillas,
                                      DocumentoDeContratoRepositorio documentos,
                                      DatosDelEmpleadoParaPlantilla datosDelEmpleado, CargoDelCatalogo cargos,
                                      MotorDePlantillas motor, ConversorAPdf conversor, AlmacenDeArchivos almacen,
                                      Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.contratos = contratos;
        this.plantillas = plantillas;
        this.documentos = documentos;
        this.datosDelEmpleado = datosDelEmpleado;
        this.cargos = cargos;
        this.motor = motor;
        this.conversor = conversor;
        this.almacen = almacen;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** CU-034 paso 2 · las plantillas activas para el tipo de este contrato (vacío = FE-01). */
    public List<PlantillaDeContrato> plantillasPara(ContratoId contratoId) {
        return plantillas.activasPara(exigirContrato(contratoId).tipo());
    }

    public Optional<DocumentoDeContrato> vigenteDe(ContratoId contratoId) {
        return documentos.vigenteDe(contratoId);
    }

    public List<DocumentoDeContrato> documentosDe(ContratoId contratoId) {
        exigirContrato(contratoId);
        return documentos.deContrato(contratoId);
    }

    public byte[] contenidoDe(DocumentoDeContrato documento) {
        return almacen.leer(documento.archivo().ruta());
    }

    /** La versión de plantilla que produjo un documento, para mostrar su nombre y número. */
    public Optional<PlantillaYVersion> origenDe(DocumentoDeContrato documento) {
        return plantillas.versionPorId(documento.versionPlantillaId()).flatMap(v ->
                plantillas.porId(v.plantillaId()).map(p -> new PlantillaYVersion(p, v)));
    }

    public record PlantillaYVersion(PlantillaDeContrato plantilla, VersionDePlantilla version) {}

    /** CU-034 pasos 3 a 6. */
    public DocumentoDeContrato ejecutar(ContratoId contratoId, PlantillaContratoId plantillaId,
                                        ActorDeLaOperacion actor) {
        Contrato contrato = exigirContrato(contratoId);
        if (!contrato.estaVigente()) {
            throw new ReglaDeNegocioViolada("CONTRATO_NO_VIGENTE",
                    "Solo se genera el documento de un contrato vigente.");
        }
        PlantillaDeContrato plantilla = plantillas.porId(plantillaId)
                .orElseThrow(() -> new RecursoNoEncontrado("No existe esa plantilla de contrato."));
        plantilla.exigirUsablePara(contrato.tipo());
        VersionDePlantilla version = plantillas.versionVigenteDe(plantillaId).orElseThrow();

        Map<String, String> valores = valoresPara(contrato);
        List<String> faltan = new ArrayList<>();
        for (CampoDePlantilla campo : version.campos()) {
            String v = valores.get(campo.codigo());
            if (v == null || v.isBlank()) faltan.add(campo.descripcion() + " ({{" + campo.codigo() + "}})");
        }
        if (!faltan.isEmpty()) {
            throw new ReglaDeNegocioViolada("DATOS_INCOMPLETOS_PARA_PLANTILLA",
                    "La plantilla usa datos que este contrato o la ficha del empleado no tienen: "
                    + String.join("; ", faltan) + ". Complételos y vuelva a generar (CU-034 FE-02).");
        }

        byte[] docx = motor.rellenar(almacen.leer(version.archivo().ruta()), valores);
        int numero = documentos.deContrato(contratoId).stream().mapToInt(DocumentoDeContrato::numero).max()
                .orElse(0) + 1;
        String nombre = "Contrato_" + contratoId.valor() + "_v" + numero;
        byte[] pdf;
        try {
            pdf = conversor.aPdf(docx, nombre + ".docx");
        } catch (ConversorAPdf.FalloDeConversion e) {
            auditarFallo(contrato, plantilla, version, actor, e.getMessage());
            throw e;
        }
        if (FormatoDeArchivo.detectar(pdf).filter(f -> f == FormatoDeArchivo.PDF).isEmpty()) {
            ConversorAPdf.FalloDeConversion e = new ConversorAPdf.FalloDeConversion(
                    "El servicio de conversión no devolvió un PDF.", null);
            auditarFallo(contrato, plantilla, version, actor, e.getMessage());
            throw e;
        }

        return transacciones.enTransaccion(() -> {
            ArchivoAlmacenado archivo = almacen.guardar("contratos", nombre + ".pdf", FormatoDeArchivo.PDF.name(), pdf);
            DocumentoDeContrato documento = documentos.agregar(new DocumentoDeContrato(null, contratoId, numero,
                    version.id(), archivo, reloj.ahora(), actor.cuentaId(), true));
            auditor.registrarConLaOperacion(asiento(ResultadoDeLaAccion.EXITOSO, contrato, plantilla, version, actor,
                    Instantanea.de().con("documento", numero).con("plantilla", plantilla.nombre())
                            .con("versionPlantilla", version.numero()).con("hash", archivo.hash()).json(),
                    "Documento del contrato generado desde plantilla (CU-034)"));
            return documento;
        });
    }

    /** Todos los valores que el catálogo ofrece, para este contrato. */
    private Map<String, String> valoresPara(Contrato contrato) {
        Map<String, String> v = new HashMap<>(datosDelEmpleado.valoresDe(contrato.empleadoId()));
        v.put("tipo_contrato", etiquetaTipo(contrato));
        cargos.nombreDe(contrato.cargoId()).ifPresent(n -> v.put("cargo", n));
        v.put("area_dependencia", contrato.areaDependencia());
        v.put("fecha_inicio", fechaEnLetras(contrato.fechaInicio()));
        contrato.fechaTerminacion().ifPresent(f -> v.put("fecha_terminacion", fechaEnLetras(f)));
        if (contrato.tienePeriodoDePrueba()) {
            int n = contrato.duracionPeriodoDePrueba().orElseThrow();
            boolean meses = "MESES".equals(contrato.unidadPeriodoDePrueba().orElse(null));
            v.put("periodo_de_prueba", n + (meses ? (n == 1 ? " mes" : " meses") : (n == 1 ? " día" : " días")));
            contrato.fechaFinPeriodoDePrueba().ifPresent(f -> v.put("fecha_fin_periodo_de_prueba", fechaEnLetras(f)));
        }
        v.put("fecha_generacion", fechaEnLetras(reloj.hoy()));
        return v;
    }

    /** «15 de enero de 2026». */
    static String fechaEnLetras(LocalDate f) {
        return f.getDayOfMonth() + " de " + MESES[f.getMonthValue() - 1] + " de " + f.getYear();
    }

    private static String etiquetaTipo(Contrato c) {
        return switch (c.tipo()) {
            case TERMINO_FIJO_TIEMPO_PARCIAL -> "Término fijo, tiempo parcial";
            case TERMINO_FIJO_PRESENCIAL -> "Término fijo, presencial";
            case TERMINO_FIJO_INFERIOR_A_UN_ANO -> "Término fijo inferior a un año";
            case TERMINO_INDEFINIDO_TIEMPO_PARCIAL -> "Término indefinido, tiempo parcial";
            case TERMINO_INDEFINIDO -> "Término indefinido";
            case OCASIONAL_ACCIDENTAL_TRANSITORIO -> "Ocasional, accidental o transitorio";
        };
    }

    private Contrato exigirContrato(ContratoId id) {
        return contratos.porId(id).orElseThrow(() -> new RecursoNoEncontrado("No existe ese contrato."));
    }

    private void auditarFallo(Contrato contrato, PlantillaDeContrato plantilla, VersionDePlantilla version,
                              ActorDeLaOperacion actor, String detalle) {
        // Fuera de toda transacción: el fallo tiene que quedar aunque no se guarde nada más.
        auditor.registrar(asiento(ResultadoDeLaAccion.FALLIDO, contrato, plantilla, version, actor, null,
                "Fallo al generar el documento del contrato (CU-034 FE-03): " + detalle));
    }

    private AsientoAuditoria asiento(ResultadoDeLaAccion resultado, Contrato contrato, PlantillaDeContrato plantilla,
                                     VersionDePlantilla version, ActorDeLaOperacion actor, String valorNuevo,
                                     String motivo) {
        return new AsientoAuditoria(
                AccionAuditable.DOCUMENTO_CONTRATO_GENERADO,
                resultado,
                "contrato",
                contrato.id().map(ContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                contrato.empleadoId(),
                null,
                valorNuevo,
                motivo,
                OrigenDelCambio.ADMINISTRADOR,
                null,
                contrato.periodoLaboralId());
    }
}
