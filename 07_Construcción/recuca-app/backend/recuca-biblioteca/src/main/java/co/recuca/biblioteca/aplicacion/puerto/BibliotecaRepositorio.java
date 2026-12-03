package co.recuca.biblioteca.aplicacion.puerto;

import co.recuca.biblioteca.dominio.BibliotecaDocumental;
import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaId;

import java.util.List;
import java.util.Optional;

/** CU-107 · persistencia de las bibliotecas documentales. */
public interface BibliotecaRepositorio {

    /** Inserta o actualiza nombre, descripción y estado. No toca la carpeta raíz. */
    BibliotecaDocumental guardar(BibliotecaDocumental biblioteca);

    /**
     * CU-107 paso 7 · fija la carpeta raíz de una biblioteca recién creada.
     * Operación aparte de {@link #guardar} porque la carpeta raíz no existe
     * todavía cuando la biblioteca se inserta (necesita su identificador para
     * nacer): es una secuencia entre dos agregados, no una propiedad que
     * {@code guardar} pueda fijar de una vez.
     */
    void fijarCarpetaRaiz(BibliotecaId id, CarpetaId carpetaRaizId);

    Optional<BibliotecaDocumental> porId(BibliotecaId id);

    /** CU-107 paso 2 · el catálogo completo, activas y desactivadas. */
    List<BibliotecaDocumental> listar();
}
