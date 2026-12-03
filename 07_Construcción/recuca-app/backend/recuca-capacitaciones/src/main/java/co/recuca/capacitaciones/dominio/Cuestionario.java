package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cuestionario de una actividad (CU-076, RF-CAP-06) o examen de una
 * inducción (CU-082, DEC-205). Versionado: modificarlo crea una versión
 * nueva y conserva la anterior, de modo que un resultado pasado sigue siendo
 * interpretable contra las preguntas con que se obtuvo (FA-02, INV-CUE-04).
 *
 * <p>Exactamente uno de {@code actividadId} e {@code induccionId}.</p>
 */
public record Cuestionario(Long id, Long actividadId, Long induccionId, int numeroVersion, BigDecimal puntajeMinimo,
                           boolean vigente, Instant creadoEn, List<Pregunta> preguntas) {

    public record Opcion(Long id, String texto, boolean correcta, int orden) {}

    public record Pregunta(Long id, String enunciado, int orden, List<Opcion> opciones) {

        public Pregunta {
            opciones = List.copyOf(opciones);
        }

        public Opcion correcta() {
            return opciones.stream().filter(Opcion::correcta).findFirst().orElseThrow();
        }
    }

    /** Lo que el administrador digita: enunciado, opciones y cuál es la correcta (índice desde 0). */
    public record PreguntaNueva(String enunciado, List<String> opciones, Integer indiceCorrecta) {}

    public record Calificacion(BigDecimal puntaje, Boolean apruebaMinimo) {}

    public Cuestionario {
        if ((actividadId == null) == (induccionId == null)) {
            throw new IllegalArgumentException("El cuestionario pertenece a una actividad o a una inducción, no a ambas");
        }
        preguntas = List.copyOf(preguntas);
    }

    /**
     * CU-076 pasos 2 a 4 · arma una versión nueva y la valida. FE-02: sin
     * preguntas no se guarda. FE-01 y criterio 2: cada pregunta, al menos dos
     * opciones y exactamente una correcta.
     */
    public static Cuestionario nuevaVersion(Long actividadId, Long induccionId, int numeroVersion,
                                            BigDecimal puntajeMinimo, List<PreguntaNueva> preguntas, Instant ahora) {
        if (preguntas == null || preguntas.isEmpty()) {
            throw new ReglaDeNegocioViolada("CUESTIONARIO_SIN_PREGUNTAS",
                    "El cuestionario necesita al menos una pregunta (CU-076 FE-02).");
        }
        if (puntajeMinimo != null
                && (puntajeMinimo.signum() < 0 || puntajeMinimo.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw new ReglaDeNegocioViolada("PUNTAJE_MINIMO_INVALIDO", "El puntaje mínimo va de 0 a 100.");
        }
        List<Pregunta> armadas = new ArrayList<>();
        int orden = 1;
        for (PreguntaNueva p : preguntas) {
            String enunciado = p.enunciado() == null ? "" : p.enunciado().strip();
            if (enunciado.isEmpty() || enunciado.length() > 1000) {
                throw new ReglaDeNegocioViolada("PREGUNTA_INVALIDA",
                        "La pregunta " + orden + " necesita un enunciado de hasta 1000 caracteres.");
            }
            List<String> textos = p.opciones() == null ? List.of()
                    : p.opciones().stream().map(t -> t == null ? "" : t.strip()).filter(t -> !t.isEmpty()).toList();
            if (textos.size() < 2) {
                throw new ReglaDeNegocioViolada("PREGUNTA_INVALIDA",
                        "La pregunta " + orden + " necesita al menos dos opciones de respuesta (CU-076 paso 4).");
            }
            if (textos.size() != p.opciones().size()) {
                throw new ReglaDeNegocioViolada("PREGUNTA_INVALIDA",
                        "La pregunta " + orden + " tiene una opción vacía.");
            }
            if (textos.stream().anyMatch(t -> t.length() > 500)) {
                throw new ReglaDeNegocioViolada("PREGUNTA_INVALIDA",
                        "Una opción de la pregunta " + orden + " pasa de 500 caracteres.");
            }
            if (p.indiceCorrecta() == null || p.indiceCorrecta() < 0 || p.indiceCorrecta() >= textos.size()) {
                throw new ReglaDeNegocioViolada("PREGUNTA_SIN_RESPUESTA_CORRECTA",
                        "La pregunta " + orden + " no tiene señalada la respuesta correcta: sin ella el resultado "
                        + "no puede calificarse (CU-076 FE-01).");
            }
            List<Opcion> opciones = new ArrayList<>();
            for (int i = 0; i < textos.size(); i++) {
                opciones.add(new Opcion(null, textos.get(i), i == p.indiceCorrecta(), i + 1));
            }
            armadas.add(new Pregunta(null, enunciado, orden, opciones));
            orden++;
        }
        return new Cuestionario(null, actividadId, induccionId, numeroVersion, puntajeMinimo, true, ahora, armadas);
    }

    /** CU-077 FE-01 · las preguntas que no tienen una opción válida elegida. */
    public List<Long> preguntasSinResponder(Map<Long, Long> respuestas) {
        List<Long> faltantes = new ArrayList<>();
        for (Pregunta p : preguntas) {
            Long elegida = respuestas.get(p.id());
            if (elegida == null || p.opciones().stream().noneMatch(o -> o.id().equals(elegida))) {
                faltantes.add(p.id());
            }
        }
        return faltantes;
    }

    /**
     * CU-077 paso 4 · puntaje sobre cien, con dos decimales; frente al mínimo
     * solo si hay mínimo (sin meta no hay contra qué comparar).
     */
    public Calificacion calificar(Map<Long, Long> respuestas) {
        List<Long> faltantes = preguntasSinResponder(respuestas);
        if (!faltantes.isEmpty()) {
            throw new PreguntasSinResponder(faltantes);
        }
        Set<Long> preguntasDeEsta = new HashSet<>(preguntas.stream().map(Pregunta::id).toList());
        if (!preguntasDeEsta.containsAll(respuestas.keySet())) {
            throw new ReglaDeNegocioViolada("RESPUESTA_AJENA",
                    "Hay respuestas a preguntas que no son de esta versión del cuestionario.");
        }
        long aciertos = preguntas.stream()
                .filter(p -> p.correcta().id().equals(respuestas.get(p.id()))).count();
        BigDecimal puntaje = BigDecimal.valueOf(aciertos * 100L)
                .divide(BigDecimal.valueOf(preguntas.size()), 2, RoundingMode.HALF_UP);
        Boolean aprueba = puntajeMinimo == null ? null : puntaje.compareTo(puntajeMinimo) >= 0;
        return new Calificacion(puntaje, aprueba);
    }

    /** CU-077 FE-01 · lleva la lista de preguntas para señalarlas en pantalla. */
    public static class PreguntasSinResponder extends ReglaDeNegocioViolada {
        private final List<Long> preguntas;

        public PreguntasSinResponder(List<Long> preguntas) {
            super("PREGUNTAS_SIN_RESPONDER", "Responda todas las preguntas antes de enviar (" + preguntas.size()
                    + " sin responder).");
            this.preguntas = List.copyOf(preguntas);
        }

        public List<Long> preguntas() {
            return preguntas;
        }
    }
}
