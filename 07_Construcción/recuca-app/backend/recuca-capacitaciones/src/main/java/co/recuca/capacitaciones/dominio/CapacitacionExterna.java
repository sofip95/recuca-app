package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.util.List;

/**
 * Capacitación dictada y certificada por un tercero, como la ARL (CU-081,
 * RF-CAP-08). El certificado puede ser general (colectivo) o uno por
 * participante (FA-01).
 */
public record CapacitacionExterna(Long id, String nombre, String entidadCertificadora, LocalDate fecha,
                                  ArchivoAlmacenado certificadoGeneral, List<Participante> participantes) {

    public record Participante(Long id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                               ArchivoAlmacenado certificado) {}

    public CapacitacionExterna {
        nombre = exigirTexto(nombre, "El nombre de la capacitación es obligatorio.");
        entidadCertificadora = exigirTexto(entidadCertificadora, "La entidad certificadora es obligatoria.");
        if (fecha == null) {
            throw new ReglaDeNegocioViolada("CAPACITACION_EXTERNA_INCOMPLETA", "La fecha es obligatoria.");
        }
        // FE-01 · sin participantes no se registra.
        if (participantes == null || participantes.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_PARTICIPANTES",
                    "Seleccione al menos un empleado participante (CU-081 FE-01).");
        }
        participantes = List.copyOf(participantes);
        if (participantes.stream().map(Participante::empleadoId).distinct().count() != participantes.size()) {
            throw new ReglaDeNegocioViolada("PARTICIPANTE_REPETIDO", "Un empleado figura dos veces como participante.");
        }
    }

    private static String exigirTexto(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaDeNegocioViolada("CAPACITACION_EXTERNA_INCOMPLETA", mensaje);
        }
        String limpio = valor.strip();
        if (limpio.length() > 200) {
            throw new ReglaDeNegocioViolada("CAPACITACION_EXTERNA_INCOMPLETA", "Un texto pasa de 200 caracteres.");
        }
        return limpio;
    }
}
