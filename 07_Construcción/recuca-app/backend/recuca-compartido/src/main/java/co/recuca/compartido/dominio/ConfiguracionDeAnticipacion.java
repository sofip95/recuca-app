package co.recuca.compartido.dominio;

import java.util.List;

/**
 * Los hitos de anticipación VIGENTES en este momento (CU-121, RF-NOT-07),
 * los que {@code VerificarVencimientosDocumentales} (M03) y
 * {@code VerificarVencimientosDeContratos} (M04) deben aplicar en su
 * siguiente ejecución.
 *
 * <p>Vive en {@code recuca-compartido}, igual que {@link
 * RegistroDeAvisosDeVencimiento}: sirve a los mismos contextos que verifican
 * vencimientos, por la misma razón (un solo motor, parametrizado). El dueño
 * de la ESCRITURA de esta configuración es M14 (CU-121); este puerto es
 * exclusivamente de LECTURA, porque documentos y contratos solo consumen el
 * valor vigente — no lo administran.</p>
 *
 * <p>La anticipación es un único parámetro para todo el sistema (CU-121,
 * «Alcance de la configuración»): no hay una lista distinta por tipo de
 * objeto.</p>
 */
public interface ConfiguracionDeAnticipacion {

    /**
     * Los hitos vigentes ahora mismo, en el orden en que se guardaron. Nunca
     * vacío (INV-CFG-01: CU-121 rechaza dejar la configuración sin ningún
     * hito); si el adaptador no encuentra ninguno persistido —solo puede
     * pasar antes de que exista la fila sembrada por la migración— devuelve
     * {@link HitosDeAnticipacion#ESTANDAR} como último recurso, nunca una
     * lista vacía.
     */
    List<HitosDeAnticipacion.Hito> vigentes();
}
