package co.recuca.notificaciones.aplicacion.puerto;

import co.recuca.compartido.dominio.HitosDeAnticipacion.Hito;

import java.util.List;

/**
 * Puerto de escritura de la configuración de anticipación de CU-121
 * ({@code notificaciones.hito_anticipacion}). La lectura que consume
 * documentos (M03) y contratos (M04) va por {@code
 * co.recuca.compartido.dominio.ConfiguracionDeAnticipacion}, que es de solo
 * lectura; este puerto, propio de M14, es el único que escribe.
 */
public interface ConfiguracionDeAnticipacionRepositorio {

    /** Los hitos vigentes, en el orden en que se guardaron. */
    List<Hito> leer();

    /**
     * Sustituye la configuración completa (CU-121 paso 5). No añade ni
     * quita hitos uno a uno: la fila representa el conjunto vigente
     * completo, y la operación es atómica desde el punto de vista del
     * llamador (dentro de la transacción del caso de uso).
     */
    void guardar(List<Hito> hitos);
}
