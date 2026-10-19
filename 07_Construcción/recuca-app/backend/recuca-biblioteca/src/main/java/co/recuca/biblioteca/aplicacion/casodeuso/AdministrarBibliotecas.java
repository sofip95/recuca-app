package co.recuca.biblioteca.aplicacion.casodeuso;

import co.recuca.biblioteca.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.biblioteca.aplicacion.puerto.BibliotecaRepositorio;
import co.recuca.biblioteca.aplicacion.puerto.CarpetaRepositorio;
import co.recuca.biblioteca.dominio.BibliotecaDocumental;
import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaBiblioteca;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;

import java.util.List;

/**
 * CU-107 · Crear un submódulo de tipo biblioteca.
 *
 * <p>Trazabilidad: RF-BIB-01, RN-07, RN-19.</p>
 *
 * <h2>Por qué este caso de uso va primero en todo M11</h2>
 *
 * <p>No existe ninguna carpeta ni archivo sin una biblioteca que los
 * contenga, y {@code carpeta_biblioteca.biblioteca_documental_id} es
 * {@code NOT NULL}. Misma razón por la que {@code AdministrarCargos} abre M02
 * (DEC-074) y {@code AdministrarTiposDeDocumento} abre M03.</p>
 *
 * <h2>Crear una biblioteca crea también su carpeta raíz</h2>
 *
 * <p>Paso 7 de CU-107: «el sistema crea la biblioteca con su carpeta raíz
 * vacía». Son dos inserciones encadenadas —la carpeta raíz necesita el
 * identificador de la biblioteca— dentro de la misma transacción, nunca una
 * biblioteca sin carpeta ni una carpeta huérfana.</p>
 */
public class AdministrarBibliotecas {

    private final BibliotecaRepositorio bibliotecas;
    private final CarpetaRepositorio carpetas;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public AdministrarBibliotecas(BibliotecaRepositorio bibliotecas, CarpetaRepositorio carpetas, Auditor auditor,
                                  GestorDeTransacciones transacciones) {
        this.bibliotecas = bibliotecas;
        this.carpetas = carpetas;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** CU-107 paso 2 · las bibliotecas existentes con su nombre (el número de archivos lo resuelve el controlador). */
    public List<BibliotecaDocumental> listar() {
        return bibliotecas.listar();
    }

    /** CU-107 pasos 4 a 8 · crear, con su carpeta raíz. */
    public BibliotecaDocumental crear(String nombre, String descripcion, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            BibliotecaDocumental guardada = bibliotecas.guardar(BibliotecaDocumental.nueva(nombre, descripcion));
            BibliotecaId id = guardada.id().orElseThrow();

            CarpetaBiblioteca raiz = carpetas.crear(CarpetaBiblioteca.raiz(id, guardada.nombre()));
            bibliotecas.fijarCarpetaRaiz(id, raiz.id().orElseThrow());

            // `guardada` es anterior a fijarCarpetaRaiz: releer para que el
            // resultado (y lo que el controlador devuelve) lleve el id real
            // de la carpeta raíz, no el null con el que se construyó.
            BibliotecaDocumental conCarpetaRaiz = bibliotecas.porId(id).orElseThrow();

            auditar(AccionAuditable.BIBLIOTECA_CREADA, id, actor, null, instantanea(conCarpetaRaiz),
                    "Alta de biblioteca documental, con su carpeta raíz (CU-107)");
            return conCarpetaRaiz;
        });
    }

    /** CU-107 FA-01 · renombrar. La estructura y los archivos permanecen intactos. */
    public BibliotecaDocumental renombrar(BibliotecaId id, String nombreNuevo, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            BibliotecaDocumental biblioteca = exigirQueExista(id);
            String antes = instantanea(biblioteca);

            biblioteca.renombrar(nombreNuevo);
            BibliotecaDocumental guardada = bibliotecas.guardar(biblioteca);

            auditar(AccionAuditable.BIBLIOTECA_MODIFICADA, id, actor, antes, instantanea(guardada),
                    "Renombrar biblioteca (CU-107 FA-01); el nombre anterior queda en el asiento");
            return guardada;
        });
    }

    /** CU-107 FA-02 · desactivar. Sale del menú; su contenido sigue accesible por consulta histórica (RN-19). */
    public BibliotecaDocumental desactivar(BibliotecaId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            BibliotecaDocumental biblioteca = exigirQueExista(id);
            String antes = instantanea(biblioteca);

            biblioteca.desactivar();
            BibliotecaDocumental guardada = bibliotecas.guardar(biblioteca);

            auditar(AccionAuditable.BIBLIOTECA_DESACTIVADA, id, actor, antes, instantanea(guardada),
                    "Desactivación de biblioteca (CU-107 FA-02, RN-19: no se ofrece eliminación)");
            return guardada;
        });
    }

    public BibliotecaDocumental reactivar(BibliotecaId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            BibliotecaDocumental biblioteca = exigirQueExista(id);
            String antes = instantanea(biblioteca);

            biblioteca.reactivar();
            BibliotecaDocumental guardada = bibliotecas.guardar(biblioteca);

            auditar(AccionAuditable.BIBLIOTECA_MODIFICADA, id, actor, antes, instantanea(guardada),
                    "Reactivación de una biblioteca desactivada, mismo criterio que DEC-079");
            return guardada;
        });
    }

    private BibliotecaDocumental exigirQueExista(BibliotecaId id) {
        return bibliotecas.porId(id).orElseThrow(() -> new RecursoNoEncontrado("La biblioteca no existe."));
    }

    private static String instantanea(BibliotecaDocumental biblioteca) {
        return Instantanea.de()
                .con("nombre", biblioteca.nombre())
                .con("descripcion", biblioteca.descripcion().orElse(null))
                .con("estado", biblioteca.estado().name())
                .json();
    }

    private void auditar(AccionAuditable accion, BibliotecaId id, ActorDeLaOperacion actor, String antes,
                         String despues, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "biblioteca_documental",
                id.valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                antes,
                despues,
                motivo,
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }
}
