package co.recuca.firma.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.evento.CopiaFirmadaGuardada;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.compartido.evento.SolicitudDeFirmaResuelta;
import co.recuca.firma.aplicacion.puerto.EstadoDelFirmante;
import co.recuca.firma.aplicacion.puerto.ProveedorDeFirmaDigital;
import co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio;
import co.recuca.firma.dominio.EstadoDeLaSolicitud;
import co.recuca.firma.dominio.EstadoIndividualDeFirma;
import co.recuca.firma.dominio.EvidenciaDeFirma;
import co.recuca.firma.dominio.Firmante;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * CU-123 · Firmar digitalmente un documento — en la parte que le corresponde
 * a Recuca cuando el proveedor no ofrece aviso (OpenSign autoalojado no
 * expone webhooks, confirmado contra su propio código fuente). El paso 4
 * ("el sistema lo dirige al proveedor") y la acreditación de identidad
 * ocurren enteramente del lado del proveedor; este caso de uso es el paso 5
 * en adelante: "el proveedor devuelve el resultado", sondeado en vez de
 * empujado.
 *
 * <p>Lo dispara {@code ActualizarEstadoDeSolicitudesDeFirmaProgramada} (mismo
 * patrón que {@code SincronizarMarcacionesDesdeHikvision}). Cada solicitud se
 * procesa en su propia transacción: una que falle no debe revertir el resto
 * del barrido.</p>
 *
 * <p><b>Por qué el sondeo no duplica una firma (FE-03).</b> Solo se
 * transicionan los firmantes que siguen {@code PENDIENTE}
 * ({@link Firmante#registrarFirma} ya lo impide de todos modos, INV-FIR-11);
 * un firmante ya resuelto en una vuelta anterior del sondeo simplemente se
 * salta.</p>
 *
 * <p><b>Copia del PDF firmado (DEC-206).</b> Después del barrido de pendientes,
 * cada solicitud {@code FIRMADO} sin copia propia descarga el PDF firmado del
 * proveedor y lo guarda en el almacén de Recuca. Va en un paso aparte, no dentro
 * de la transición a firmado: si la descarga falla, la firma ya quedó registrada
 * y la copia se reintenta en la vuelta siguiente. El mismo paso recupera las
 * solicitudes firmadas antes de DEC-206.</p>
 */
public class ActualizarEstadoDeSolicitudesDeFirma {

    private final SolicitudDeFirmaRepositorio solicitudes;
    private final EstadoDelFirmante estadoDelFirmante;
    private final ProveedorDeFirmaDigital proveedor;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final PublicadorDeEventos eventos;
    private final Reloj reloj;
    private final AlmacenDeArchivos almacen;

    public ActualizarEstadoDeSolicitudesDeFirma(SolicitudDeFirmaRepositorio solicitudes,
                                                EstadoDelFirmante estadoDelFirmante,
                                                ProveedorDeFirmaDigital proveedor, Auditor auditor,
                                                GestorDeTransacciones transacciones, PublicadorDeEventos eventos,
                                                Reloj reloj, AlmacenDeArchivos almacen) {
        this.solicitudes = solicitudes;
        this.estadoDelFirmante = estadoDelFirmante;
        this.proveedor = proveedor;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.eventos = eventos;
        this.reloj = reloj;
        this.almacen = almacen;
    }

    /** {@code copiasGuardadas}/{@code copiasPendientes}: PDF firmados guardados en esta vuelta y los que quedan para la próxima (DEC-206). */
    public record Resultado(int revisadas, int actualizadas, int fallidas, int copiasGuardadas, int copiasPendientes) {}

    public Resultado ejecutar() {
        List<SolicitudDeFirma> pendientes = solicitudes.pendientesDeActualizacion();
        int actualizadas = 0;
        int fallidas = 0;
        for (SolicitudDeFirma solicitud : pendientes) {
            try {
                if (actualizarUna(solicitud)) {
                    actualizadas++;
                }
            } catch (RuntimeException e) {
                // El detalle se pierde a propósito aquí (mismo criterio que
                // SincronizarMarcacionesDesdeHikvision): la capa de aplicación
                // no conoce un logger; quien la invoca —el disparador
                // programado, en infraestructura— es quien registra el fallo.
                fallidas++;
            }
        }
        int copiasGuardadas = 0;
        int copiasPendientes = 0;
        for (SolicitudDeFirma firmada : solicitudes.firmadasSinCopiaFirmada()) {
            try {
                if (guardarCopiaFirmada(firmada)) {
                    copiasGuardadas++;
                } else {
                    copiasPendientes++;
                }
            } catch (RuntimeException e) {
                copiasPendientes++;
            }
        }
        return new Resultado(pendientes.size(), actualizadas, fallidas, copiasGuardadas, copiasPendientes);
    }

    /** DEC-206 · @return si se guardó; {@code false} si el proveedor no la entregó en esta vuelta. */
    private boolean guardarCopiaFirmada(SolicitudDeFirma solicitud) {
        String referencia = solicitud.referenciaProveedor().orElse(null);
        if (referencia == null) {
            return false;
        }
        byte[] pdf = proveedor.descargarDocumentoFirmado(referencia).orElse(null);
        if (pdf == null) {
            return false;
        }
        long id = solicitud.id().map(SolicitudDeFirmaId::valor).orElseThrow();
        ArchivoAlmacenado copia = almacen.guardar("firma", nombreDeLaCopia(solicitud, id), "PDF", pdf);
        solicitud.adjuntarCopiaFirmada(copia);
        transacciones.enTransaccion(() -> {
            solicitudes.guardar(solicitud);
            eventos.publicar(new CopiaFirmadaGuardada(id, solicitud.documentoTipo(), solicitud.documentoId(),
                    solicitud.archivo().map(ArchivoAlmacenado::hash).orElse(null), copia, reloj.ahora()));
            return null;
        });
        return true;
    }

    /** «contrato.pdf» → «contrato-firmado.pdf»; sin copia original, por el número de la solicitud. */
    private static String nombreDeLaCopia(SolicitudDeFirma solicitud, long id) {
        String base = solicitud.archivo().map(ArchivoAlmacenado::nombreOriginal)
                .or(solicitud::nombreDocumento)
                .orElse("solicitud-de-firma-" + id);
        int punto = base.lastIndexOf('.');
        if (punto > 0) {
            base = base.substring(0, punto);
        }
        String nombre = base + "-firmado.pdf";
        return nombre.length() <= 255 ? nombre : nombre.substring(nombre.length() - 255);
    }

    /** @return si hubo algún cambio que persistir. */
    private boolean actualizarUna(SolicitudDeFirma solicitud) {
        String referencia = solicitud.referenciaProveedor().orElseThrow();
        ProveedorDeFirmaDigital.EstadoExternoDeSolicitud estadoExterno = proveedor.consultarEstado(referencia);

        // Lista por correo, no un valor único: dos firmantes de esta misma
        // solicitud pueden compartir correo (p. ej. la misma persona firmando
        // en dos roles), y el proveedor entonces reporta una entrada de
        // auditoría por cada uno. Agrupar en un solo valor descartaba
        // silenciosamente la segunda (hallazgo de revisión); cada entrada se
        // consume (remove) al asignarla, para no repetirla en un firmante
        // distinto.
        Map<String, List<ProveedorDeFirmaDigital.EvidenciaExterna>> porCorreo =
                estadoExterno.evidenciaPorFirmante().stream()
                        .collect(Collectors.groupingBy(ProveedorDeFirmaDigital.EvidenciaExterna::correoFirmante,
                                Collectors.toCollection(ArrayList::new)));

        boolean huboTransicion = false;
        EstadoDeLaSolicitud estadoAntes = solicitud.estado();
        for (Firmante firmante : solicitud.firmantes()) {
            if (firmante.estado() != EstadoIndividualDeFirma.PENDIENTE) {
                continue;
            }
            // Se correlaciona por correo porque es el único dato que Recuca y
            // el proveedor comparten con seguridad (el objectId del proveedor
            // es ajeno al dominio de Recuca). Se resuelve en cada vuelta del
            // sondeo, no se guarda en el agregado: lo relevante es seguir
            // encontrando al firmante aunque su correo haya cambiado desde el
            // envío (CU-122 ya usó el correo vigente al enviar).
            String correo = estadoDelFirmante.de(firmante.cuentaId()).map(EstadoDelFirmante.Ficha::correo)
                    .orElse(null);
            List<ProveedorDeFirmaDigital.EvidenciaExterna> candidatas = correo == null ? null : porCorreo.get(correo);
            if (candidatas == null || candidatas.isEmpty()) {
                continue;
            }
            ProveedorDeFirmaDigital.EvidenciaExterna evidencia = candidatas.remove(0);
            if (evidencia.rechazado()) {
                solicitud.registrarRechazo(firmante.cuentaId(), evidencia.motivoRechazo());
                huboTransicion = true;
                // Un rechazo deja la solicitud entera en RECHAZADO (estado
                // terminal, RN-19): el resto de firmantes PENDIENTE de esta
                // misma vuelta no se procesan, para no dejar a uno marcado
                // FIRMADO sobre una solicitud ya rechazada (hallazgo de revisión).
                break;
            } else if (evidencia.firmado()) {
                firmante.registrarFirma(new EvidenciaDeFirma(evidencia.identidad(), evidencia.fechaHora(),
                        evidencia.datosCrudosJson(), evidencia.huellaDocumento()));
                huboTransicion = true;
            }
        }

        if (!huboTransicion) {
            return false;
        }

        if (solicitud.estado() == EstadoDeLaSolicitud.PENDIENTE_DE_FIRMA
                && solicitud.firmantes().stream().allMatch(Firmante::firmado)) {
            solicitud.marcarComoFirmada();
        }

        transacciones.enTransaccion(() -> {
            SolicitudDeFirma guardada = solicitudes.guardar(solicitud);
            auditar(guardada, estadoAntes);
            return null;
        });
        return true;
    }

    private void auditar(SolicitudDeFirma solicitud, EstadoDeLaSolicitud estadoAntes) {
        AccionAuditable accion = switch (solicitud.estado()) {
            case FIRMADO -> AccionAuditable.SOLICITUD_FIRMA_COMPLETADA;
            case RECHAZADO -> AccionAuditable.SOLICITUD_FIRMA_RECHAZADA;
            default -> null;
        };
        if (accion == null) {
            // Transición solo de un firmante individual, la solicitud sigue
            // PENDIENTE_DE_FIRMA a la espera de los demás: nada que auditar
            // todavía a nivel de solicitud.
            return;
        }
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_firma",
                solicitud.id().map(SolicitudDeFirmaId::valor).orElse(null),
                null, null, false,
                null,
                Instantanea.de().con("estado", estadoAntes.name()).json(),
                Instantanea.de().con("estado", solicitud.estado().name()).json(),
                "Actualización de estado de firma por sondeo programado (CU-123)",
                OrigenDelCambio.SISTEMA,
                null));
        String motivoRechazo = solicitud.firmantes().stream()
                .map(Firmante::motivoRechazo).flatMap(java.util.Optional::stream)
                .findFirst().orElse(null);
        eventos.publicar(new SolicitudDeFirmaResuelta(
                solicitud.id().map(SolicitudDeFirmaId::valor).orElseThrow(),
                solicitud.documentoTipo(), solicitud.documentoId(), solicitud.estado().name(), motivoRechazo,
                reloj.ahora()));
    }
}
