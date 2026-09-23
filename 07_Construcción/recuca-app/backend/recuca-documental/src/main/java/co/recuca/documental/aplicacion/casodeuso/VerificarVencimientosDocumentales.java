package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.NotificadorDocumental;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;

import java.time.LocalDate;
import java.util.List;

/**
 * CU-030 · Verificar automáticamente vencimientos documentales.
 *
 * <p>Trazabilidad: RF-DOC-03, RF-NOT-02, RF-NOT-07, RN-04 y RN-11 (solo
 * empleados activos), RN-07, RN-13 (el periodo vigente, no los archivados),
 * RN-18 (esta alerta no se suprime junto con las de asistencia).</p>
 *
 * <h2>Sin {@code GestorDeTransacciones}, a propósito</h2>
 *
 * <p>Es el único caso de uso de M03 que escribe y no lo recibe. Cada hito de
 * cada documento se registra con {@link RegistroDeAvisosDeVencimiento
 * #intentarEmitir}, que hace su propio {@code INSERT} y confirma solo; el
 * asiento de auditoría, con {@link Auditor#registrar}, siempre abre su propia
 * transacción (independiente de cualquier otra, por diseño de {@code
 * AuditorJdbc}). Envolver el recorrido en una transacción no ganaría nada —no
 * hay una segunda escritura con la que deba ser atómica una emisión— y
 * perdería exactamente lo que FE-02 pide: si el proceso se cae a mitad de
 * camino, cada aviso ya emitido queda confirmado en la base, y la siguiente
 * ejecución no lo repite ni pierde los que faltan (idempotencia de {@code
 * intentarEmitir} sobre {@code uq_aviso_emitido}).</p>
 *
 * <h2>FE-01, la ventana perdida, resuelta sin estado aparte</h2>
 *
 * <p>Un hito se considera alcanzado cuando su fecha ya llegó o ya pasó
 * ({@code hitoFecha <= hoy}), no solo cuando coincide exactamente con hoy.
 * Si el proceso no corrió ayer, hoy evalúa igual los hitos de ayer y los de
 * hoy; {@code intentarEmitir} evita duplicar los que sí se alcanzaron a
 * emitir la vez anterior. No hace falta una marca de «última ejecución»: el
 * propio registro de avisos emitidos ya es la marca.</p>
 */
public class VerificarVencimientosDocumentales {

    private static final String ENTIDAD_TIPO_AVISO = "DOCUMENTO";

    /** RF-NOT-07: un mes, quince días y ocho días antes (DEC-035, las dos aritméticas de hito). */
    private static final List<Hito> HITOS = List.of(
            new Hito((short) 1, "MESES"),
            new Hito((short) 15, "DIAS_CALENDARIO"),
            new Hito((short) 8, "DIAS_CALENDARIO"));

    private record Hito(short cantidad, String unidad) {
        LocalDate fecha(LocalDate vencimiento) {
            return switch (unidad) {
                case "MESES" -> vencimiento.minusMonths(cantidad);
                case "DIAS_CALENDARIO" -> vencimiento.minusDays(cantidad);
                default -> throw new IllegalStateException("Unidad de hito desconocida: " + unidad);
            };
        }
    }

    private final DocumentoEmpleadoRepositorio documentos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final RegistroDeAvisosDeVencimiento avisos;
    private final NotificadorDocumental notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public VerificarVencimientosDocumentales(DocumentoEmpleadoRepositorio documentos,
                                             PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                             RegistroDeAvisosDeVencimiento avisos,
                                             NotificadorDocumental notificador, Auditor auditor, Reloj reloj) {
        this.documentos = documentos;
        this.periodoVigente = periodoVigente;
        this.avisos = avisos;
        this.notificador = notificador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    public record Resultado(int documentosEvaluados, int alertasEmitidas, int documentosConError) {}

    public Resultado ejecutar(ActorDeLaOperacion actor) {
        LocalDate hoy = reloj.hoy();
        List<DocumentoEmpleado> candidatos = documentos.vigentesConVencimiento();

        int evaluados = 0;
        int alertas = 0;
        int errores = 0;

        for (DocumentoEmpleado documento : candidatos) {
            // FA-02, RN-11, RN-13: excluye empleados retirados y documentos de
            // un periodo laboral que ya no es el vigente (tras un reingreso).
            if (!perteneceAUnEmpleadoActivo(documento)) {
                continue;
            }
            evaluados++;
            try {
                alertas += procesarDocumento(documento, hoy, actor);
            } catch (RuntimeException e) {
                errores++;
                registrarFallo(documento, actor, e);
            }
        }

        auditarEjecucion(actor, evaluados, alertas, errores);
        return new Resultado(evaluados, alertas, errores);
    }

    private boolean perteneceAUnEmpleadoActivo(DocumentoEmpleado documento) {
        return periodoVigente.de(documento.empleadoId())
                .map(vigente -> vigente.equals(documento.periodoLaboralId()))
                .orElse(false);
    }

    /** @return cuántas alertas nuevas se emitieron para este documento (0, 1, 2 o 3). */
    private int procesarDocumento(DocumentoEmpleado documento, LocalDate hoy, ActorDeLaOperacion actor) {
        // FA-01: sin fecha de vencimiento no llega aquí —vigentesConVencimiento
        // ya filtra por tieneVencimiento—, pero la fecha puede ser null si el
        // dato es incoherente; se trata como «nada que evaluar», nunca como error.
        LocalDate vencimiento = documento.fechaVencimiento().orElse(null);
        if (vencimiento == null) {
            return 0;
        }

        long documentoId = documento.id().orElseThrow().valor();
        int emitidas = 0;
        for (Hito hito : HITOS) {
            LocalDate fechaHito = hito.fecha(vencimiento);
            // FE-01: no exige que coincida exactamente con hoy, solo que ya se
            // haya alcanzado; intentarEmitir es quien evita repetir un aviso.
            if (fechaHito.isAfter(hoy)) {
                continue;
            }
            boolean esNuevo = avisos.intentarEmitir(ENTIDAD_TIPO_AVISO, documentoId, hito.cantidad(), hito.unidad());
            if (esNuevo) {
                notificador.vencimientoProximo(documento, hito.cantidad(), hito.unidad());
                auditarAlerta(documento, hito, actor);
                emitidas++;
            }
        }
        return emitidas;
    }

    private void auditarAlerta(DocumentoEmpleado documento, Hito hito, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.ALERTA_EMITIDA,
                ResultadoDeLaAccion.EXITOSO,
                "documento_empleado",
                documento.id().map(DocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                documento.empleadoId(),
                null,
                Instantanea.de()
                        .con("tipoDocumentoId", documento.tipoDocumentoId().valor())
                        .con("hitoCantidad", (int) hito.cantidad())
                        .con("hitoUnidad", hito.unidad())
                        .con("fechaVencimiento", documento.fechaVencimiento().map(LocalDate::toString).orElse(null))
                        .json(),
                "Alerta de vencimiento próximo (CU-030, RF-NOT-07)",
                OrigenDelCambio.SISTEMA,
                null,
                documento.periodoLaboralId()));
    }

    private void registrarFallo(DocumentoEmpleado documento, ActorDeLaOperacion actor, RuntimeException e) {
        String detalle = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        notificador.fallaEnLaVerificacion(documento, detalle);
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.PROCESO_PROGRAMADO_FALLIDO,
                ResultadoDeLaAccion.FALLIDO,
                "documento_empleado",
                documento.id().map(DocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                documento.empleadoId(),
                null,
                null,
                "Fallo al verificar el vencimiento (CU-030 FE-02): " + detalle,
                OrigenDelCambio.SISTEMA,
                null,
                documento.periodoLaboralId()));
    }

    private void auditarEjecucion(ActorDeLaOperacion actor, int evaluados, int alertas, int errores) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.VERIFICACION_DE_VENCIMIENTOS_EJECUTADA,
                errores == 0 ? ResultadoDeLaAccion.EXITOSO : ResultadoDeLaAccion.FALLIDO,
                "documento_empleado",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                Instantanea.de()
                        .con("documentosEvaluados", evaluados)
                        .con("alertasEmitidas", alertas)
                        .con("documentosConError", errores)
                        .json(),
                "Ejecución del proceso de verificación de vencimientos documentales (CU-030 paso 6)",
                OrigenDelCambio.SISTEMA,
                null));
    }
}
