package co.recuca.firma.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.compartido.evento.SolicitudDeFirmaEnviada;
import co.recuca.firma.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.firma.aplicacion.puerto.EstadoDelFirmante;
import co.recuca.firma.aplicacion.puerto.ProveedorDeFirmaDigital;
import co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio;
import co.recuca.firma.dominio.Firmante;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * CU-122 · Enviar documento o contrato al flujo de firma.
 *
 * <p>Trazabilidad: RF-FIR-01, RF-CON-04, RN-07, RN-11, INV-FIR-01, INV-FIR-06.</p>
 *
 * <p>El documento se referencia de forma polimórfica ({@code documentoTipo} +
 * {@code documentoId}): quien invoca este caso de uso ya tiene los bytes —
 * generados por su propio módulo— y los pasa directamente; M15 no depende de
 * {@code documental} ni de {@code contratos} para obtenerlos
 * (Arquitectura.md §3).</p>
 *
 * <p><b>El proveedor se llama antes de persistir nada (FE-03).</b> Un
 * documento marcado como en circulación cuando el proveedor nunca lo recibió
 * dejaría al administrador esperando una firma que nadie va a solicitar. Si
 * el proveedor falla, se persiste de todos modos una solicitud {@code
 * FALLIDA} —no "ninguna fila"—, porque el {@code detalle_fallo} tiene que
 * poder consultarse, y esa fila queda fuera de {@code
 * uq_solicitud_firma_vigente} (INV-FIR-01) así que un reintento no choca con
 * ella.</p>
 */
public class EnviarDocumentoAFirma {

    private final SolicitudDeFirmaRepositorio solicitudes;
    private final EstadoDelFirmante estadoDelFirmante;
    private final ProveedorDeFirmaDigital proveedor;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final PublicadorDeEventos eventos;
    private final Reloj reloj;

    public EnviarDocumentoAFirma(SolicitudDeFirmaRepositorio solicitudes, EstadoDelFirmante estadoDelFirmante,
                                ProveedorDeFirmaDigital proveedor, AlmacenDeArchivos almacen, Auditor auditor,
                                GestorDeTransacciones transacciones, PublicadorDeEventos eventos, Reloj reloj) {
        this.solicitudes = solicitudes;
        this.estadoDelFirmante = estadoDelFirmante;
        this.proveedor = proveedor;
        this.almacen = almacen;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.eventos = eventos;
        this.reloj = reloj;
    }

    /** @param nombreDocumento etiqueta legible para pantalla; puede ser {@code null}. */
    public record Peticion(String documentoTipo, long documentoId, byte[] contenido, String nombreArchivo,
                           String nombreDocumento, List<CuentaAccesoId> firmantes, boolean ordenSecuencial) {}

    public SolicitudDeFirma ejecutar(Peticion peticion, ActorDeLaOperacion actor) {
        // FE-01/FE-02: precondición, fuera de la transacción de escritura.
        List<EstadoDelFirmante.Ficha> fichas = new ArrayList<>();
        for (CuentaAccesoId cuentaId : peticion.firmantes()) {
            EstadoDelFirmante.Ficha ficha = estadoDelFirmante.de(cuentaId).orElseThrow(
                    () -> new ReglaDeNegocioViolada("FIRMANTE_SIN_CUENTA",
                            "El firmante " + cuentaId + " no existe (CU-122 FE-01)."));
            if (!ficha.activo()) {
                throw new ReglaDeNegocioViolada("FIRMANTE_NO_ACTIVO",
                        "El firmante " + cuentaId + " no tiene cuenta activa; un empleado retirado no puede "
                        + "ser firmante (RN-11, CU-122 FE-02).");
            }
            if (ficha.correo() == null || ficha.correo().isBlank()) {
                throw new ReglaDeNegocioViolada("FIRMANTE_SIN_CORREO",
                        "El firmante " + cuentaId + " no tiene correo registrado (CU-122 FE-01).");
            }
            fichas.add(ficha);
        }

        // FE-04: ya existe una solicitud vigente sobre el mismo documento.
        if (solicitudes.existeVigenteSobre(peticion.documentoTipo(), peticion.documentoId())) {
            throw new ReglaDeNegocioViolada("SOLICITUD_YA_VIGENTE",
                    "Ya existe una solicitud de firma vigente sobre este documento (CU-122 FE-04).");
        }

        // Antes de llamar al proveedor ni de guardar nada: mismo criterio de
        // Arquitectura.md §6 que CU-021 (contenido real, no nombre ni extensión).
        FormatoDeArchivo formato = FormatoDeArchivo.detectar(peticion.contenido()).orElseThrow(
                () -> new ReglaDeNegocioViolada("FORMATO_NO_RECONOCIDO",
                        "El archivo no coincide con ningún formato admitido por el sistema."));

        // Copia propia de Recuca (independiente de lo que OpenSign conserve):
        // se guarda ANTES de llamar al proveedor para que exista incluso si
        // el envío falla (CU-122 FE-03) — es, de hecho, la situación donde
        // más importa no perder el archivo.
        ArchivoAlmacenado archivo = almacen.guardar("firma", peticion.nombreArchivo(), formato.name(),
                peticion.contenido());

        Instant ahora = reloj.ahora();
        List<ProveedorDeFirmaDigital.DatosDelFirmante> datosProveedor = fichas.stream()
                .map(f -> new ProveedorDeFirmaDigital.DatosDelFirmante(f.correo(), f.correo()))
                .toList();

        String referenciaProveedor;
        try {
            referenciaProveedor = proveedor.enviarAFirma(
                    new ProveedorDeFirmaDigital.DocumentoAFirmar(peticion.contenido(), peticion.nombreArchivo(),
                            peticion.nombreDocumento()),
                    datosProveedor, peticion.ordenSecuencial());
        } catch (ProveedorDeFirmaDigital.FalloDelProveedor e) {
            SolicitudDeFirma fallida = SolicitudDeFirma.fallida(peticion.documentoTipo(), peticion.documentoId(),
                    peticion.ordenSecuencial(), firmantesIniciales(peticion, ahora), ahora, actor.cuentaId(),
                    e.getMessage(), peticion.nombreDocumento(), archivo);
            fallida = solicitudes.guardar(fallida);
            auditarEnvio(fallida, actor, ResultadoDeLaAccion.FALLIDO);
            throw e;
        }

        return transacciones.enTransaccion(() -> {
            SolicitudDeFirma solicitud = SolicitudDeFirma.enviada(peticion.documentoTipo(), peticion.documentoId(),
                    peticion.ordenSecuencial(), firmantesIniciales(peticion, ahora), ahora, actor.cuentaId(),
                    referenciaProveedor, peticion.nombreDocumento(), archivo);
            solicitud = solicitudes.guardar(solicitud);
            auditarEnvio(solicitud, actor, ResultadoDeLaAccion.EXITOSO);
            // DEC-200: el módulo dueño del documento marca su firma como
            // pendiente, en esta misma transacción.
            eventos.publicar(new SolicitudDeFirmaEnviada(solicitud.id().map(SolicitudDeFirmaId::valor).orElseThrow(),
                    solicitud.documentoTipo(), solicitud.documentoId(), ahora));
            return solicitud;
        });
    }

    private List<Firmante> firmantesIniciales(Peticion peticion, Instant ahora) {
        List<Firmante> firmantes = new ArrayList<>();
        int orden = 1;
        for (CuentaAccesoId cuentaId : peticion.firmantes()) {
            firmantes.add(Firmante.nuevo(cuentaId, orden++, ahora));
        }
        return firmantes;
    }

    private void auditarEnvio(SolicitudDeFirma solicitud, ActorDeLaOperacion actor, ResultadoDeLaAccion resultado) {
        AccionAuditable accion = resultado == ResultadoDeLaAccion.EXITOSO
                ? AccionAuditable.SOLICITUD_FIRMA_ENVIADA
                : AccionAuditable.SOLICITUD_FIRMA_ENVIO_FALLIDO;
        AsientoAuditoria asiento = new AsientoAuditoria(
                accion,
                resultado,
                "solicitud_firma",
                solicitud.id().map(SolicitudDeFirmaId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                Instantanea.de()
                        .con("documentoTipo", solicitud.documentoTipo())
                        .con("documentoId", solicitud.documentoId())
                        .con("nombreDocumento", solicitud.nombreDocumento().orElse(null))
                        .con("estado", solicitud.estado().name())
                        .con("firmantes", solicitud.firmantes().size())
                        .json(),
                resultado == ResultadoDeLaAccion.EXITOSO
                        ? "Envío a firma (CU-122)"
                        : "Fallo de comunicación con el proveedor de firma (CU-122 FE-03): "
                                + solicitud.detalleFallo().orElse(""),
                OrigenDelCambio.ADMINISTRADOR,
                null);
        if (resultado == ResultadoDeLaAccion.EXITOSO) {
            auditor.registrarConLaOperacion(asiento);
        } else {
            auditor.registrar(asiento);
        }
    }
}
