package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.documental.aplicacion.puerto.VinculoCerradoDelRetirado;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.OrigenDeLaVersion;
import co.recuca.documental.dominio.VersionDocumento;

import java.time.LocalDate;

/**
 * CU-021 · Cargar documento de un empleado.
 *
 * <p>Trazabilidad: RF-DOC-01, RF-DOC-03, RF-DOC-04, RF-DOC-05, RF-DOC-06,
 * RN-05 (solo el administrador carga libremente), RN-07, RN-11 (empleado
 * activo), RN-13 (pertenece al periodo laboral vigente), RN-19.</p>
 *
 * <p>La validación de formato, el almacenamiento y la creación o reemplazo de
 * la versión los hace {@link RegistradorDeCargaDeDocumento}, compartido con
 * CU-023. Este caso de uso aporta lo suyo: la precondición de empleado activo
 * (FE-03), la transacción y la auditoría con actor administrador.</p>
 *
 * <h2>Reemplazo, no duplicado</h2>
 *
 * <p>CU-021 FA-01: si ya existe un documento vigente de ese tipo para el
 * empleado, esta carga no crea un {@link DocumentoEmpleado} nuevo —violaría
 * {@code uq_documento_tipo_vigente}— sino que agrega una
 * {@link VersionDocumento} al mismo documento y actualiza su clasificación
 * (nombre, vencimiento) con lo que se acaba de diligenciar.</p>
 *
 * <h2>CU-021 FA-04 · «Otro», sin tipo del catálogo</h2>
 *
 * <p>{@code tipoDocumentoId} nulo carga el documento como «Otro»: solo el
 * nombre que se digitó, sin ningún tipo de {@code documental.tipo_documento}
 * ni las reglas de obligatoriedad o formato por tipo que ese catálogo trae.
 * Siempre nace como documento nuevo (ver {@link
 * RegistradorDeCargaDeDocumento#registrar}).</p>
 *
 * <h2>CU-017 FA-01 · después del retiro (DEC-207)</h2>
 *
 * <p>{@link #ejecutarEnVinculoCerrado} carga en el vínculo que cerró el retiro
 * de un empleado retirado: la carta y la liquidación que FA-01 deja «para cargar
 * después». Es la única excepción a FE-03, y solo para ese vínculo; los cerrados
 * más antiguos no reciben nada (RN-13).</p>
 */
public class CargarDocumentoDeEmpleado {

    private final RegistradorDeCargaDeDocumento registrador;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final VinculoCerradoDelRetirado vinculoDelRetirado;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public CargarDocumentoDeEmpleado(DocumentoEmpleadoRepositorio documentos, TipoDocumentoRepositorio tipos,
                                     PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                     VinculoCerradoDelRetirado vinculoDelRetirado, AlmacenDeArchivos almacen,
                                     Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.registrador = new RegistradorDeCargaDeDocumento(documentos, tipos, almacen, reloj);
        this.periodoVigente = periodoVigente;
        this.vinculoDelRetirado = vinculoDelRetirado;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** Documento y la versión recién cargada, para que el llamador no tenga que volver a consultarla. */
    public record Resultado(DocumentoEmpleado documento, VersionDocumento version) {}

    public Resultado ejecutar(EmpleadoId empleadoId, TipoDocumentoId tipoDocumentoId, String nombre,
                              boolean tieneVencimiento, LocalDate fechaVencimiento,
                              String nombreArchivoOriginal, byte[] contenido, ActorDeLaOperacion actor) {
        // CU-021 FE-03: precondición, fuera de la transacción de escritura.
        PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoId).orElseThrow(
                () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                        "No se admiten cargas de documentos para un empleado retirado (CU-021 FE-03, RN-11)."));

        return cargar(empleadoId, periodoLaboralId, tipoDocumentoId, nombre, tieneVencimiento, fechaVencimiento,
                nombreArchivoOriginal, contenido, actor, "Carga de documento por el administrador (CU-021)");
    }

    /**
     * CU-017 FA-01 · carga en el vínculo cerrado de un empleado retirado
     * (DEC-207). {@code periodoLaboralId} tiene que ser el vínculo que cerró su
     * retiro; con un empleado activo, o con un vínculo cerrado más antiguo,
     * responde {@code VINCULO_NO_ADMITE_CARGA}.
     */
    public Resultado ejecutarEnVinculoCerrado(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                              TipoDocumentoId tipoDocumentoId, String nombre,
                                              boolean tieneVencimiento, LocalDate fechaVencimiento,
                                              String nombreArchivoOriginal, byte[] contenido,
                                              ActorDeLaOperacion actor) {
        boolean admitido = vinculoDelRetirado.vinculoQueCerroElRetiro(empleadoId).map(periodoLaboralId::equals).orElse(false);
        if (!admitido) {
            throw new ReglaDeNegocioViolada("VINCULO_NO_ADMITE_CARGA",
                    "Después del retiro solo se cargan documentos en el vínculo que el retiro cerró "
                            + "(CU-017 FA-01). Un empleado activo los carga en su vínculo vigente.");
        }
        return cargar(empleadoId, periodoLaboralId, tipoDocumentoId, nombre, tieneVencimiento, fechaVencimiento,
                nombreArchivoOriginal, contenido, actor,
                "Carga de documento en el vínculo cerrado por el retiro (CU-017 FA-01)");
    }

    private Resultado cargar(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                             TipoDocumentoId tipoDocumentoId, String nombre,
                             boolean tieneVencimiento, LocalDate fechaVencimiento,
                             String nombreArchivoOriginal, byte[] contenido, ActorDeLaOperacion actor,
                             String motivo) {
        // CU-021 paso 4 / FE-01: se comprueba antes de tocar el almacenamiento.
        RegistradorDeCargaDeDocumento.ValidacionDeFormato validacion = registrador.validar(tipoDocumentoId, contenido);

        return transacciones.enTransaccion(() -> {
            RegistradorDeCargaDeDocumento.Resultado r = registrador.registrar(empleadoId, periodoLaboralId,
                    tipoDocumentoId, new RegistradorDeCargaDeDocumento.Clasificacion(nombre, tieneVencimiento, fechaVencimiento),
                    true, nombreArchivoOriginal, validacion.formato(), contenido, actor.cuentaId(),
                    OrigenDeLaVersion.ADMINISTRADOR, null);

            auditar(r.documento(), r.version(), actor, motivo);
            return new Resultado(r.documento(), r.version());
        });
    }

    private void auditar(DocumentoEmpleado documento, VersionDocumento version, ActorDeLaOperacion actor, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.DOCUMENTO_CARGADO,
                ResultadoDeLaAccion.EXITOSO,
                "documento_empleado",
                documento.id().map(DocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                documento.empleadoId(),
                null,
                Instantanea.de()
                        .con("tipoDocumentoId", documento.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null))
                        .con("nombre", documento.nombre())
                        .con("version", version.numero())
                        .con("origen", version.origen().name())
                        .json(),
                motivo,
                OrigenDelCambio.ADMINISTRADOR,
                null,
                documento.periodoLaboralId()));
    }
}
