package co.recuca.biblioteca.aplicacion.casodeuso;

import co.recuca.biblioteca.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.biblioteca.aplicacion.puerto.CarpetaRepositorio;
import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaBiblioteca;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.biblioteca.dominio.EstadoDeVisibilidad;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.List;

/**
 * CU-108 · Gestionar carpetas y subcarpetas.
 *
 * <p>Trazabilidad: RF-BIB-02, RN-07, RN-19, INV-CAR-B-01, INV-CAR-B-02.</p>
 *
 * <h2>La ausencia de ciclos no la comprueba la base</h2>
 *
 * <p>{@code ck_carpeta_autoref} solo impide que una carpeta sea su propio
 * padre directo; no impide moverla dentro de una de sus propias
 * descendientes, que es exactamente lo que FE-02 prohíbe. Por eso
 * {@link CarpetaRepositorio#esAncestroOIgual} se consulta aquí antes de
 * mover: es una regla de negocio sobre la cadena completa de ancestros, no
 * una restricción de fila (comentario de {@code carpeta_biblioteca} en V7).</p>
 */
public class GestionarCarpetas {

    private final CarpetaRepositorio carpetas;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public GestionarCarpetas(CarpetaRepositorio carpetas, Auditor auditor, GestorDeTransacciones transacciones) {
        this.carpetas = carpetas;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** CU-108 paso 2 · la raíz de la biblioteca, punto de entrada de la navegación. */
    public CarpetaBiblioteca raizDe(BibliotecaId bibliotecaId) {
        return carpetas.raizDe(bibliotecaId)
                .orElseThrow(() -> new RecursoNoEncontrado("La biblioteca no tiene carpeta raíz."));
    }

    /** CU-108 paso 2 · la carpeta misma, para mostrar dónde está parado el administrador. */
    public CarpetaBiblioteca porId(CarpetaId id) {
        return exigirQueExista(id);
    }

    /** CU-108 paso 2 · subcarpetas directas de un nivel. */
    public List<CarpetaBiblioteca> hijasDe(CarpetaId carpetaId, boolean incluirRetiradas) {
        return carpetas.hijasDe(carpetaId, incluirRetiradas);
    }

    /** CU-108 FA-02, antes de pedir confirmación: cuántos archivos quedarían fuera de la vista. */
    public long contarArchivosVisiblesDebajo(CarpetaId carpetaId) {
        return carpetas.contarArchivosVisiblesDebajo(carpetaId);
    }

    /** CU-108 FA-01 · todas las carpetas visibles de la biblioteca, para elegir un destino al mover. */
    public List<CarpetaBiblioteca> listarVisiblesDe(BibliotecaId bibliotecaId) {
        return carpetas.listarVisiblesDe(bibliotecaId);
    }

    /** CU-108 pasos 3 a 6 · crear una subcarpeta. El nombre duplicado en el mismo padre lo rechaza la base (FE-01). */
    public CarpetaBiblioteca crear(BibliotecaId bibliotecaId, CarpetaId carpetaPadreId, String nombre,
                                   ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            CarpetaBiblioteca guardada = carpetas.crear(
                    CarpetaBiblioteca.nueva(bibliotecaId, carpetaPadreId, nombre));
            auditar(AccionAuditable.CARPETA_CREADA, guardada, actor, null, instantanea(guardada),
                    "Alta de carpeta (CU-108)");
            return guardada;
        });
    }

    /** CU-108 paso 3 · renombrar. */
    public CarpetaBiblioteca renombrar(CarpetaId id, String nombreNuevo, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            CarpetaBiblioteca carpeta = exigirQueExista(id);
            String antes = instantanea(carpeta);

            carpeta.renombrar(nombreNuevo);
            CarpetaBiblioteca guardada = carpetas.guardar(carpeta);

            auditar(AccionAuditable.CARPETA_MODIFICADA, guardada, actor, antes, instantanea(guardada),
                    "Renombrar carpeta (CU-108 paso 3)");
            return guardada;
        });
    }

    /**
     * CU-108 FA-01 · mover, con toda su descendencia, a un nuevo padre.
     * Rechaza (FE-02) si el destino es la propia carpeta o una de sus
     * descendientes.
     */
    public CarpetaBiblioteca mover(CarpetaId id, CarpetaId nuevoPadreId, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            CarpetaBiblioteca carpeta = exigirQueExista(id);
            exigirQueExista(nuevoPadreId);
            if (carpeta.esRaiz()) {
                throw new ReglaDeNegocioViolada("CARPETA_RAIZ_NO_SE_MUEVE",
                        "La carpeta raíz de una biblioteca no tiene padre que mover; es el punto de entrada de "
                        + "la biblioteca completa.");
            }
            String antes = instantanea(carpeta);

            if (carpetas.esAncestroOIgual(id, nuevoPadreId)) {
                throw new ReglaDeNegocioViolada("MOVIMIENTO_CICLICO",
                        "No se puede mover una carpeta dentro de sí misma ni de una de sus descendientes "
                        + "(CU-108 FE-02, INV-CAR-B-02).");
            }

            carpetas.mover(id, nuevoPadreId);
            CarpetaBiblioteca guardada = carpetas.porId(id).orElseThrow();

            auditar(AccionAuditable.CARPETA_MODIFICADA, guardada, actor, antes, instantanea(guardada),
                    "Mover carpeta a otro contenedor, con toda su descendencia (CU-108 FA-01)");
            return guardada;
        });
    }

    /**
     * CU-108 FA-02 · retirar de la vista. La carpeta y su contenido se
     * conservan (RN-19); quien llama ya mostró la advertencia con
     * {@link #contarArchivosVisiblesDebajo} y el administrador confirmó.
     */
    public CarpetaBiblioteca retirarDeVista(CarpetaId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            CarpetaBiblioteca carpeta = exigirQueExista(id);
            if (carpeta.esRaiz()) {
                throw new ReglaDeNegocioViolada("CARPETA_RAIZ_NO_SE_RETIRA",
                        "La carpeta raíz de una biblioteca no se retira de la vista; para eso existe "
                        + "desactivar la biblioteca completa (CU-107 FA-02).");
            }
            String antes = instantanea(carpeta);

            carpeta.retirarDeVista();
            CarpetaBiblioteca guardada = carpetas.guardar(carpeta);

            auditar(AccionAuditable.CARPETA_RETIRADA_DE_VISTA, guardada, actor, antes, instantanea(guardada),
                    "Retiro de carpeta de la vista activa (CU-108 FA-02, RN-19)");
            return guardada;
        });
    }

    /**
     * CU-108 FA-03 · restaurar a la vista una carpeta antes retirada. El
     * contenido nunca se perdió (RN-19); esto solo revierte el estado.
     */
    public CarpetaBiblioteca restaurar(CarpetaId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            CarpetaBiblioteca carpeta = exigirQueExista(id);
            if (carpeta.estado() == EstadoDeVisibilidad.VISIBLE) {
                throw new ReglaDeNegocioViolada("CARPETA_YA_VISIBLE",
                        "La carpeta ya está visible; no hay nada que restaurar.");
            }
            String antes = instantanea(carpeta);

            carpeta.restaurar();
            CarpetaBiblioteca guardada = carpetas.guardar(carpeta);

            auditar(AccionAuditable.CARPETA_RESTAURADA, guardada, actor, antes, instantanea(guardada),
                    "Restauración de carpeta a la vista activa (CU-108 FA-03, RN-19)");
            return guardada;
        });
    }

    private CarpetaBiblioteca exigirQueExista(CarpetaId id) {
        return carpetas.porId(id).orElseThrow(() -> new RecursoNoEncontrado("La carpeta no existe."));
    }

    private static String instantanea(CarpetaBiblioteca carpeta) {
        return Instantanea.de()
                .con("bibliotecaId", carpeta.bibliotecaId().valor())
                .con("carpetaPadreId", carpeta.carpetaPadreId().map(CarpetaId::valor).orElse(null))
                .con("nombre", carpeta.nombre())
                .con("estado", carpeta.estado().name())
                .json();
    }

    private void auditar(AccionAuditable accion, CarpetaBiblioteca carpeta, ActorDeLaOperacion actor, String antes,
                         String despues, String motivo) {
        auditor.registrar(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "carpeta_biblioteca",
                carpeta.id().orElseThrow().valor(),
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
