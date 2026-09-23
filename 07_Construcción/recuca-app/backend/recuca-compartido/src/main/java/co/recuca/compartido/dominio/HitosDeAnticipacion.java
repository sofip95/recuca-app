package co.recuca.compartido.dominio;

import java.time.LocalDate;
import java.util.List;

/**
 * Los tres hitos de anticipación de RF-NOT-07 (un mes, quince días, ocho
 * días antes del vencimiento), y la aritmética de DEC-035 para calcular la
 * fecha de cada uno («el aviso de un mes se calcula sobre el mismo día del
 * mes anterior»).
 *
 * <p>Vive en {@code recuca-compartido}, no en cada módulo que verifica
 * vencimientos. CU-030 (M03, documentos) y CU-037 (M04, contratos) son, en
 * palabras del propio análisis, «el mismo mecanismo aplicado a objetos
 * distintos». Mientras CU-030 era el único consumidor, mantener esta lista
 * aquí habría sido una abstracción compartida sin un segundo caso real que
 * la justificara; con CU-037 construido, el segundo caso ya existe, y
 * duplicar la lista de hitos y su aritmética en dos módulos sería
 * exactamente el riesgo que motivó a diseñar un único
 * {@code compartido.aviso_vencimiento_emitido} en primer lugar (DEC-045).</p>
 */
public final class HitosDeAnticipacion {

    /** Un hito de anticipación: la cantidad y la unidad de {@code ck_aviso_unidad}. */
    public record Hito(short cantidad, String unidad) {

        /** La fecha exacta en la que este hito se alcanza, para un vencimiento dado. */
        public LocalDate fecha(LocalDate vencimiento) {
            return switch (unidad) {
                case "MESES" -> vencimiento.minusMonths(cantidad);
                case "DIAS_CALENDARIO" -> vencimiento.minusDays(cantidad);
                default -> throw new IllegalStateException("Unidad de hito desconocida: " + unidad);
            };
        }
    }

    /** Un mes, quince días y ocho días antes (RF-NOT-07). */
    public static final List<Hito> ESTANDAR = List.of(
            new Hito((short) 1, "MESES"),
            new Hito((short) 15, "DIAS_CALENDARIO"),
            new Hito((short) 8, "DIAS_CALENDARIO"));

    private HitosDeAnticipacion() {}
}
