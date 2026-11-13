package co.recuca.contratos.aplicacion.puerto;

import co.recuca.contratos.dominio.PlantillaContratoId;
import co.recuca.contratos.dominio.PlantillaDeContrato;
import co.recuca.contratos.dominio.TipoContrato;
import co.recuca.contratos.dominio.VersionDePlantilla;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de las plantillas de contrato y sus versiones (CU-036). Un solo
 * puerto para las tres tablas por el mismo motivo que
 * {@code DocumentoEmpleadoRepositorio}: se escriben siempre juntas.
 *
 * <p><b>No hay borrado</b> (RN-19, CU-036 FE-02).</p>
 */
public interface PlantillaDeContratoRepositorio {

    /** Crea o actualiza la plantilla (nombre, tipo, estado), sin tocar sus versiones. */
    PlantillaDeContrato guardar(PlantillaDeContrato plantilla);

    Optional<PlantillaDeContrato> porId(PlantillaContratoId id);

    boolean existeConNombre(String nombre);

    /** Todas, activas y desactivadas, por nombre. */
    List<PlantillaDeContrato> todas();

    /** CU-034 paso 2 · las activas para ese tipo de contrato, por nombre. */
    List<PlantillaDeContrato> activasPara(TipoContrato tipo);

    /**
     * Inserta la versión con sus campos variables y, si había una vigente,
     * la marca como no vigente en la misma operación: nunca hay dos vigentes
     * ({@code uq_version_plantilla_vigente}).
     */
    VersionDePlantilla agregarVersion(VersionDePlantilla version);

    Optional<VersionDePlantilla> versionVigenteDe(PlantillaContratoId id);

    Optional<VersionDePlantilla> versionPorId(long versionId);

    /** De la más reciente a la más antigua. */
    List<VersionDePlantilla> versionesDe(PlantillaContratoId id);
}
