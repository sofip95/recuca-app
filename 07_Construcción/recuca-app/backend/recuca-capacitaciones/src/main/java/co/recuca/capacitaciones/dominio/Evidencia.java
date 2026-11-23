package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;

import java.time.Instant;

/** Evidencia fotográfica o documental de una sesión (CU-080, RF-CAP-07). Nunca se elimina (RN-19). */
public record Evidencia(Long id, long sesionId, ArchivoAlmacenado archivo, String descripcion,
                        EstadoDeEvidencia estado, Instant cargadaEn) {}
