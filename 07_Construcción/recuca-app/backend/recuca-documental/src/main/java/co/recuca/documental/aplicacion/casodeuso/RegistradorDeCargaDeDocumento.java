package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.OrigenDeLaVersion;
import co.recuca.documental.dominio.TipoDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Lo que CU-021 (carga libre del administrador) y CU-023 (carga del empleado
 * bajo solicitud) tienen en común: validar el formato por contenido, guardar
 * el archivo y crear o reemplazar la versión vigente del documento.
 *
 * <p>Es un colaborador y no un caso de uso, por el mismo motivo que {@code
 * CamposHabilitables} en M02: los dos casos de uso lo reciben ya construido en
 * vez de repetir esta lógica cada uno con los mismos tres puertos. <b>No abre
 * transacción ni audita</b> — eso es asunto de quien llama, porque el motivo,
 * el actor y el origen de la auditoría difieren entre los dos (RN-05: CU-021
 * lo hace como administrador; CU-023, como empleado bajo una solicitud
 * concreta).</p>
 *
 * <h2>El orden de las operaciones no es incidental</h2>
 *
 * <p>El formato se valida antes de tocar el almacenamiento (FE-01 de ambos
 * casos de uso), y el almacenamiento se escribe antes de insertar cualquier
 * fila (FE-04): si {@link AlmacenDeArchivos#guardar} lanza, nada de lo que
 * sigue se ejecuta, así que «no puede quedar una referencia sin archivo» se
 * cumple por construcción.</p>
 */
class RegistradorDeCargaDeDocumento {

    private final DocumentoEmpleadoRepositorio documentos;
    private final TipoDocumentoRepositorio tipos;
    private final AlmacenDeArchivos almacen;
    private final Reloj reloj;

    RegistradorDeCargaDeDocumento(DocumentoEmpleadoRepositorio documentos, TipoDocumentoRepositorio tipos,
                                  AlmacenDeArchivos almacen, Reloj reloj) {
        this.documentos = documentos;
        this.tipos = tipos;
        this.almacen = almacen;
        this.reloj = reloj;
    }

    record Resultado(DocumentoEmpleado documento, VersionDocumento version) {}

    /** El tipo de documento y el formato detectado, una vez comprobado que el tipo lo admite (FE-01). */
    record ValidacionDeFormato(TipoDocumento tipo, FormatoDeArchivo formato) {}

    /**
     * Nombre y vencimiento con los que nace o se reclasifica el documento.
     * Quien la diligencia es siempre el administrador (RF-DOC-03): CU-021 la
     * trae del formulario; CU-023 no tiene de dónde tomarla —el empleado no
     * diligencia clasificación (paso 3)— y usa {@link #porDefecto} solo para
     * el caso en que el documento se crea por primera vez.
     */
    record Clasificacion(String nombre, boolean tieneVencimiento, LocalDate fechaVencimiento) {
        static Clasificacion porDefecto(TipoDocumento tipo) {
            return new Clasificacion(tipo.nombre(), false, null);
        }
    }

    /**
     * Comprueba el tipo y el formato sin tocar el almacenamiento, para que
     * quien llama pueda rechazar la carga (FE-01) antes de escribir nada.
     *
     * <p>{@code tipoDocumentoId} nulo es CU-021 FA-04 («Otro»): sin tipo del
     * catálogo no hay admisión de formato que comprobar más allá del dominio
     * cerrado que {@link co.recuca.compartido.dominio.FormatoDeArchivo} ya
     * exige a cualquier carga.</p>
     */
    ValidacionDeFormato validar(TipoDocumentoId tipoDocumentoId, byte[] contenido) {
        TipoDocumento tipo = tipoDocumentoId == null ? null
                : tipos.porId(tipoDocumentoId).orElseThrow(
                        () -> new RecursoNoEncontrado("El tipo de documento no existe."));

        // Arquitectura.md §6, DEC-030: el formato se determina por el contenido
        // real, nunca por el nombre ni por una declaración del cliente.
        FormatoDeArchivo formato = FormatoDeArchivo.detectar(contenido).orElseThrow(
                () -> new ReglaDeNegocioViolada("FORMATO_NO_RECONOCIDO",
                        "El archivo no corresponde a ninguno de los formatos admitidos por el sistema: PDF, "
                        + "JPG, PNG, DOCX o XLSX (RF-DOC-05)."));

        if (tipo != null && !tipo.admite(formato)) {
            throw new ReglaDeNegocioViolada("FORMATO_NO_ADMITIDO",
                    "El formato " + formato + " no está admitido para «" + tipo.nombre()
                    + "»; admite: " + tipo.formatosAdmitidos() + " (RF-DOC-05).");
        }
        return new ValidacionDeFormato(tipo, formato);
    }

    /**
     * Guarda el archivo y crea o reemplaza la versión vigente. Debe llamarse
     * dentro de una transacción ya abierta por quien invoca, con el resultado
     * de {@link #validar}.
     *
     * @param clasificacion         nombre y vencimiento del documento.
     * @param reclasificarSiExiste  si ya hay un documento vigente de ese tipo,
     *                              si debe reescribirse con {@code
     *                              clasificacion} (CU-021 FA-01: sí, el
     *                              administrador acaba de diligenciarla de
     *                              nuevo) o conservar la que tenía (CU-023: el
     *                              empleado no diligencia clasificación, y
     *                              sobrescribirla borraría un vencimiento que
     *                              el administrador ya había puesto,
     *                              RF-DOC-03). {@code clasificacion} solo se
     *                              usa para el documento si se crea por
     *                              primera vez.
     */
    Resultado registrar(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId, TipoDocumentoId tipoDocumentoId,
                        Clasificacion clasificacion, boolean reclasificarSiExiste,
                        String nombreArchivoOriginal, FormatoDeArchivo formato, byte[] contenido,
                        CuentaAccesoId cargadoPor, OrigenDeLaVersion origenVersion, Long solicitudHabilitacionId) {
        // «Otro» (tipoDocumentoId nulo, CU-021 FA-04) no tiene con qué buscar
        // un vigente del mismo tipo: cada carga nace como documento nuevo, no
        // como una versión de uno existente.
        Optional<DocumentoEmpleado> existente = tipoDocumentoId == null ? Optional.empty()
                : documentos.vigenteDe(periodoLaboralId, tipoDocumentoId);

        // FE-04: si el almacenamiento falla, la excepción sale de aquí y nada
        // de lo que sigue en esta transacción llega a ejecutarse.
        ArchivoAlmacenado archivo = almacen.guardar("documental", nombreArchivoOriginal, formato.name(), contenido);

        DocumentoEmpleado documento;
        VersionDocumento version;

        if (existente.isPresent()) {
            documento = existente.get();
            if (reclasificarSiExiste) {
                documento.actualizarClasificacion(clasificacion.nombre(), clasificacion.tieneVencimiento(),
                        clasificacion.fechaVencimiento());
                documento = documentos.guardar(documento);
            }

            int numeroAnterior = documentos.versionVigenteDe(documento.id().orElseThrow())
                    .map(VersionDocumento::numero).orElse(0);
            version = VersionDocumento.siguiente(documento.id().orElseThrow(), numeroAnterior, archivo,
                    reloj.ahora(), cargadoPor, origenVersion, solicitudHabilitacionId);
        } else {
            documento = DocumentoEmpleado.nuevo(empleadoId, periodoLaboralId, tipoDocumentoId, clasificacion.nombre(),
                    clasificacion.tieneVencimiento(), clasificacion.fechaVencimiento());
            documento = documentos.guardar(documento);
            version = VersionDocumento.primera(documento.id().orElseThrow(), archivo, reloj.ahora(),
                    cargadoPor, origenVersion, solicitudHabilitacionId);
        }
        VersionDocumento versionGuardada = documentos.agregarVersion(version);
        return new Resultado(documento, versionGuardada);
    }
}
