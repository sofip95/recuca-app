package co.recuca.arranque.web;

import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.capacitaciones.dominio.Cuestionario;
import co.recuca.capacitaciones.dominio.EstadoDeVentana;
import co.recuca.capacitaciones.dominio.Evidencia;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.compartido.dominio.EmpleadoId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Las respuestas JSON de M09, compartidas por los controladores del
 * administrador y del empleado. La respuesta correcta de un cuestionario solo
 * viaja en las del administrador ({@link CuestionarioDto#de(Cuestionario, boolean)}).
 */
final class CapacitacionesDto {

    private CapacitacionesDto() {}

    record EmpleadoDto(long id, String nombre, String identificacion, String cargo, String area, boolean activo) {
        static EmpleadoDto de(Empleado e) {
            if (e == null) return null;
            return new EmpleadoDto(e.id().valor(), e.nombreCompleto(), e.identificacion(), e.cargo(), e.area(),
                    e.activo());
        }
    }

    record PublicoDto(String tipo, List<Long> cargoIds, List<String> areas, List<Long> empleadoIds) {}

    record ActividadDto(long id, String nombre, String descripcion, String plan, int anio, PublicoDto publico,
                        LocalTime horaInicio, LocalTime horaFin, String estado, Instant creadaEn) {
        static ActividadDto de(Actividad a) {
            return new ActividadDto(a.id(), a.nombre(), a.descripcion(), a.plan().name(), a.anio(),
                    new PublicoDto(a.publico().tipo().name(), a.publico().cargoIds().stream().sorted().toList(),
                            a.publico().areas().stream().sorted().toList(),
                            a.publico().empleados().stream().map(EmpleadoId::valor).sorted().toList()),
                    a.ventana().inicio(), a.ventana().fin(), a.estado().name(), a.creadaEn());
        }
    }

    /**
     * Una sesión. {@code enlace} solo cuando tiene QR vigente y lo pide el
     * administrador (el empleado recibe su enlace por otra vía).
     */
    record SesionDto(long id, long actividadId, int anio, int mes, LocalDate fecha, Instant ventanaInicio,
                     Instant ventanaFin, String estadoVentana, boolean tieneQr, String estado, String observaciones,
                     String enlace) {
        static SesionDto de(SesionDeActividad s, Instant ahora, Function<String, String> enlace) {
            EstadoDeVentana v = s.ventana() == null ? null : s.ventana().estadoEn(ahora);
            return new SesionDto(s.id(), s.actividadId(), s.anio(), s.mes(), s.fecha(),
                    s.ventana() == null ? null : s.ventana().inicio(), s.ventana() == null ? null : s.ventana().fin(),
                    v == null ? null : v.name(), s.tieneQrVigente(), s.estado().name(), s.observaciones(),
                    s.tieneQrVigente() && enlace != null ? enlace.apply(s.codigoQr()) : null);
        }
    }

    record OpcionDto(long id, String texto, Boolean correcta) {}

    record PreguntaDto(long id, String enunciado, List<OpcionDto> opciones) {}

    record CuestionarioDto(long id, int version, BigDecimal puntajeMinimo, Instant creadoEn,
                           List<PreguntaDto> preguntas) {
        /** {@code conRespuestaCorrecta} solo para el administrador. */
        static CuestionarioDto de(Cuestionario c, boolean conRespuestaCorrecta) {
            if (c == null) return null;
            return new CuestionarioDto(c.id(), c.numeroVersion(), c.puntajeMinimo(), c.creadoEn(),
                    c.preguntas().stream().map(p -> new PreguntaDto(p.id(), p.enunciado(), p.opciones().stream()
                            .map(o -> new OpcionDto(o.id(), o.texto(), conRespuestaCorrecta ? o.correcta() : null))
                            .toList())).toList());
        }
    }

    record AsistenciaDto(long id, long sesionId, long empleadoId, Instant registradaEn, String origen,
                         boolean adicionalAlPublico, Long registradaPor, String motivoRegistroManual,
                         Long cuestionarioId, BigDecimal puntaje, Boolean apruebaMinimo, Instant respondidoEn) {
        static AsistenciaDto de(Asistencia a) {
            if (a == null) return null;
            return new AsistenciaDto(a.id(), a.sesionId(), a.empleadoId().valor(), a.registradaEn(), a.origen().name(),
                    a.adicionalAlPublico(), a.registradaPor() == null ? null : a.registradaPor().valor(),
                    a.motivoRegistroManual(), a.cuestionarioId(), a.puntaje(), a.apruebaMinimo(), a.respondidoEn());
        }
    }

    record EvidenciaDto(long id, long sesionId, String nombre, String formato, long tamanoBytes, String descripcion,
                        String estado, Instant cargadaEn) {
        static EvidenciaDto de(Evidencia e) {
            return new EvidenciaDto(e.id(), e.sesionId(), e.archivo().nombreOriginal(), e.archivo().formato(),
                    e.archivo().tamanoBytes(), e.descripcion(), e.estado().name(), e.cargadaEn());
        }
    }

    /** Cuerpo de las respuestas de un quiz o examen: pregunta → opción. Las claves llegan como texto en JSON. */
    record PeticionRespuestas(Map<String, Long> respuestas) {
        Map<Long, Long> comoMapa() {
            if (respuestas == null) return Map.of();
            java.util.Map<Long, Long> r = new java.util.LinkedHashMap<>();
            respuestas.forEach((k, v) -> {
                try {
                    if (v != null) r.put(Long.parseLong(k), v);
                } catch (NumberFormatException ignorada) {
                    // Una clave que no es número no corresponde a ninguna pregunta: cuenta como sin responder.
                }
            });
            return r;
        }
    }
}
