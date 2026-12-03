package co.recuca.biblioteca.aplicacion.puerto;

import co.recuca.biblioteca.dominio.ArchivoBiblioteca;
import co.recuca.biblioteca.dominio.ArchivoId;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.biblioteca.dominio.VersionArchivo;

import java.util.List;
import java.util.Optional;

/** CU-109, CU-110 · persistencia de los archivos de biblioteca y sus versiones. */
public interface ArchivoRepositorio {

    /**
     * CU-109 paso 3 · si ya existe un archivo visible con ese nombre en la
     * carpeta, para decidir entre crear uno nuevo o versionar el existente
     * (FA-01). La unicidad real la exige {@code uq_archivo_biblioteca_nombre};
     * esta consulta solo decide el camino, no reemplaza esa restricción.
     */
    Optional<ArchivoBiblioteca> porNombreEnCarpeta(CarpetaId carpetaId, String nombre);

    ArchivoBiblioteca crear(ArchivoBiblioteca nuevo);

    Optional<ArchivoBiblioteca> porId(ArchivoId id);

    /** CU-108 paso 2 · archivos de una carpeta. {@code incluirRetirados} para CU-110 FA-01. */
    List<ArchivoBiblioteca> archivosDeCarpeta(CarpetaId carpetaId, boolean incluirRetirados);

    /**
     * CU-109 paso 4, FA-01, CU-110 FA-02 · agrega una versión y marca la
     * anterior como no vigente ANTES de insertar la nueva, para que nunca
     * coexistan dos vigentes a la vez (mismo invariante que
     * {@code VersionDocumento.agregarVersion} en M03).
     */
    VersionArchivo agregarVersion(VersionArchivo version);

    Optional<VersionArchivo> versionVigenteDe(ArchivoId archivoId);

    /** CU-110 paso 2 · todas las versiones, de la más reciente a la más antigua. */
    List<VersionArchivo> versionesDe(ArchivoId archivoId);

    Optional<VersionArchivo> versionPorNumero(ArchivoId archivoId, int numero);
}
