package co.recuca.firma.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de {@link SolicitudDeFirma} (CU-122/123/124).
 *
 * <p>Deliberadamente sin {@code eliminar} ni un método que reescriba la
 * evidencia ya guardada: RN-19/INV-FIR-11 no son solo una regla que nadie
 * invoque, es que la operación no existe en este puerto.</p>
 */
public interface SolicitudDeFirmaRepositorio {

    SolicitudDeFirma guardar(SolicitudDeFirma solicitud);

    Optional<SolicitudDeFirma> porId(SolicitudDeFirmaId id);

    /** Para que el sondeo (CU-123) reconecte el estado externo con el agregado correcto. */
    Optional<SolicitudDeFirma> porReferenciaProveedor(String referenciaProveedor);

    /** CU-122 FE-04 · si ya hay una solicitud {@code PENDIENTE_DE_FIRMA} sobre este documento (INV-FIR-01). */
    boolean existeVigenteSobre(String documentoTipo, long documentoId);

    /** Todas las {@code PENDIENTE_DE_FIRMA}, para el barrido del sondeo programado. */
    List<SolicitudDeFirma> pendientesDeActualizacion();

    /**
     * DEC-206 · las {@code FIRMADO} que todavía no tienen la copia propia del PDF
     * firmado: el sondeo las completa (y así recupera las firmadas antes de DEC-206).
     */
    List<SolicitudDeFirma> firmadasSinCopiaFirmada();

    /** CU-124 FA-03 · lo que una cuenta firmó o debe firmar. */
    List<SolicitudDeFirma> porFirmante(CuentaAccesoId cuentaId);

    /** Trazabilidad completa del administrador: todas, sin importar el estado. */
    List<SolicitudDeFirma> todas();

    /** RN-14 · cancela toda solicitud pendiente donde el empleado retirado sea firmante. Devuelve las canceladas. */
    List<SolicitudDeFirma> cancelarPendientesPorRetiro(EmpleadoId empleadoId);
}
