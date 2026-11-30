package co.recuca.compartido.auditoria;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El Anexo H, transcrito, contra el enumerado.
 *
 * <h2>Por qué esta prueba existe y por qué duplica una lista a propósito</h2>
 *
 * <p>{@code registro_auditoria.accion} es un {@code varchar(60)} cuya única
 * restricción, {@code ck_auditoria_accion}, comprueba la <b>forma</b> del literal
 * ({@code ^[A-Z][A-Z0-9_]*$}) y no su pertenencia al catálogo. No hay tabla de
 * acciones auditables ni clave foránea, porque el catálogo cerrado vive en el
 * enumerado y una acción que ningún caso de uso emite no aporta nada por estar en
 * una tabla.</p>
 *
 * <p>La consecuencia es que <b>un literal inventado o mal escrito se inserta sin
 * que nada proteste</b>, y solo se descubre cuando un auditor filtra por el nombre
 * que dice el documento y no obtiene nada: un fallo silencioso, que es la peor
 * manera de fallar en una bitácora. Ya ocurrió una vez, con siete literales, y
 * DEC-073 lo documenta.</p>
 *
 * <p>De ahí que esta lista sea una <b>transcripción literal del Anexo H</b> y no
 * se derive del enumerado. Derivarla convertiría la prueba en una tautología. Su
 * mantenimiento es el precio: cuando el anexo cambie, esta lista cambia con él, y
 * el fallo de esta prueba es precisamente el recordatorio de que hay que
 * mirarlo.</p>
 */
@DisplayName("Anexo H · el catálogo de acciones auditables")
class AccionAuditableTest {

    /** Los 56 literales del Anexo H del Análisis de Requisitos v3.1, uno a uno. */
    private static final List<String> ANEXO_H = List.of(
            // Acceso
            "SESION_INICIADA",
            "SESION_CERRADA",
            "AUTENTICACION_FALLIDA",
            "CUENTA_BLOQUEADA",
            "ACCESO_CON_CUENTA_DE_RESPALDO",
            "BITACORA_CONSULTADA",
            // Cuentas
            "CUENTA_CREADA",
            "CUENTA_DESHABILITADA",
            "CUENTA_REHABILITADA",
            "IDENTIFICADOR_CORREGIDO",
            "CONTRASENA_MODIFICADA",
            "CONTRASENA_RESTABLECIDA",
            "CREDENCIAL_INICIAL_REEMITIDA",
            "CUENTAS_ADMINISTRADORAS_APROVISIONADAS",
            "CREDENCIAL_INICIAL_CADUCADA",
            "RECUPERACION_SOLICITADA",
            "RECUPERACION_COMPLETADA",
            // Empleados
            "EMPLEADO_REGISTRADO",
            "EMPLEADO_MODIFICADO",
            "EMPLEADO_RETIRADO",
            "EMPLEADO_REINTEGRADO",
            "PERFIL_SOCIODEMOGRAFICO_DESCARGADO",
            // Catálogos
            "CARGO_CREADO",
            "CARGO_MODIFICADO",
            "CARGO_DESACTIVADO",
            "TURNO_CREADO",
            "TURNO_MODIFICADO",
            "TURNO_DESACTIVADO",
            "ELEMENTO_CATALOGO_CREADO",
            "ELEMENTO_CATALOGO_MODIFICADO",
            "ELEMENTO_CATALOGO_DESACTIVADO",
            "TIPO_DOCUMENTO_CREADO",
            "TIPO_DOCUMENTO_MODIFICADO",
            "TIPO_DOCUMENTO_DESACTIVADO",
            "PLANTILLA_CREADA",
            "PLANTILLA_VERSIONADA",
            "PLANTILLA_DESACTIVADA",
            // Solicitudes
            "SOLICITUD_CREADA",
            "SOLICITUD_APROBADA",
            "SOLICITUD_RECHAZADA",
            "SOLICITUD_ATENDIDA",
            "SOLICITUD_CANCELADA_POR_RETIRO",
            // Documentos
            "DOCUMENTO_CARGADO",
            "DOCUMENTO_DESCARGADO",
            "DOCUMENTO_RETIRADO_DE_VISTA",
            "VENCIMIENTO_CORREGIDO",
            "VERSION_CONSULTADA",
            // Contratos
            "CONTRATO_REGISTRADO",
            "CONTRATO_RENOVADO",
            "CONTRATO_TERMINADO",
            "DOCUMENTO_CONTRATO_GENERADO",
            "CONTRATO_ENVIADO_A_FIRMA",
            // No es del Anexo H v3.1: se añade a pedido directo de Sofía, el
            // periodo de prueba del contrato (V25).
            "PERIODO_DE_PRUEBA_CORREGIDO",
            // Procesos automáticos
            "VERIFICACION_DE_VENCIMIENTOS_EJECUTADA",
            "ALERTA_EMITIDA",
            "PROCESO_PROGRAMADO_FALLIDO",
            // Accesos denegados
            "ACCESO_NO_AUTORIZADO_RECHAZADO",
            // Notificaciones — M14, incorporados al anexo por DEC-163 (mismo
            // mecanismo que DEC-073 con los tres de «Cuentas»): el Anexo H
            // v3.1 no traía un grupo para M14.
            "NOTIFICACION_GENERADA",
            "NOTIFICACION_FALLIDA",
            "ANTICIPACION_CONFIGURADA",
            // Novedades y tiempos — M05, incorporados por DEC-166, mismo
            // mecanismo. Tampoco existía un grupo para M05.
            "NOVEDAD_RADICADA",
            "NOVEDAD_REGISTRADA",
            "NOVEDAD_RECHAZADA",
            "NOVEDAD_CANCELADA_POR_RETIRO",
            "SOPORTE_DE_NOVEDAD_CARGADO",
            // DEC-204: el soporte se subía pero no se podía descargar; el
            // reporte de ausentismos (CU-117 paso 5) abrió la descarga.
            "SOPORTE_DE_NOVEDAD_DESCARGADO",
            "SALDO_DE_VACACIONES_AJUSTADO",
            "MARCACION_MANUAL_REGISTRADA",
            // No es del Anexo H v3.1: se añade a pedido directo de Sofía,
            // junto con SANCION_DISCIPLINARIA (V19) y la caracterización de
            // ausentismo exportable (RGH-008).
            "CARACTERIZACION_DE_AUSENTISMO_DESCARGADA",
            // Asistencia — M07, incorporado por DEC-172, mismo mecanismo.
            // Tampoco existía un grupo para M07 en el Anexo H v3.1.
            "MAPEO_IDENTIDAD_ASIGNADO",
            // Biblioteca — M11, mismo mecanismo que M05/M07/M14: el Anexo H
            // v3.1 tampoco traía un grupo para M11. FA-03/FA-04 de CU-109
            // (exportar/importar estructuras comprimidas) no se construyeron
            // en esta tanda y no llevan literal todavía.
            "BIBLIOTECA_CREADA",
            "BIBLIOTECA_MODIFICADA",
            "BIBLIOTECA_DESACTIVADA",
            "CARPETA_CREADA",
            "CARPETA_MODIFICADA",
            "CARPETA_RETIRADA_DE_VISTA",
            // No es del Anexo H v3.1: se añade junto con CARPETA_RESTAURADA
            // (CU-108 FA-03), a pedido directo de Sofía, para que retirar una
            // carpeta tenga su contraparte de verdad.
            "CARPETA_RESTAURADA",
            "ARCHIVO_CARGADO",
            "ARCHIVO_DESCARGADO",
            "VERSION_DE_ARCHIVO_CONSULTADA",
            "VERSION_DE_ARCHIVO_RESTAURADA",
            // Firma — M15, incorporado por DEC-185, mismo mecanismo que
            // M05/M07/M11/M14: el Anexo H v3.1 tampoco traía un grupo para
            // M15. CONTRATO_ENVIADO_A_FIRMA y DOCUMENTO_CONTRATO_GENERADO
            // son del grupo «Contratos» (CU-034/035 de M04, activados por
            // DEC-201/DEC-202), no de este módulo.
            "SOLICITUD_FIRMA_ENVIADA",
            "SOLICITUD_FIRMA_ENVIO_FALLIDO",
            "SOLICITUD_FIRMA_COMPLETADA",
            "SOLICITUD_FIRMA_RECHAZADA",
            "SOLICITUD_FIRMA_CANCELADA_POR_RETIRO",
            // Capacitaciones — M09, incorporado por DEC-205, mismo mecanismo:
            // el Anexo H v3.1 tampoco traía un grupo para M09.
            "ACTIVIDAD_PROGRAMADA",
            "ACTIVIDAD_REPROGRAMADA",
            "SESION_FECHA_DEFINIDA",
            "QR_GENERADO",
            "QR_REGENERADO",
            "CONVOCATORIA_ENVIADA",
            "CONVOCATORIA_REENVIADA",
            "RECORDATORIO_ENVIADO",
            "ASISTENCIA_CONFIRMADA_POR_QR",
            "ASISTENCIA_REGISTRADA_MANUALMENTE",
            "CUESTIONARIO_CONFIGURADO",
            "CUESTIONARIO_RETIRADO",
            "QUIZ_RESPONDIDO",
            "EVIDENCIA_CARGADA",
            "EVIDENCIA_RETIRADA_DE_VISTA",
            "EVIDENCIA_DESCARGADA",
            "OBSERVACIONES_REGISTRADAS",
            "CAPACITACION_EXTERNA_REGISTRADA",
            "CERTIFICADO_DESCARGADO",
            "INDUCCION_CREADA",
            "INDUCCION_MODIFICADA",
            "INDUCCION_PRESENTADA",
            "INDUCCION_REGISTRADA_MANUALMENTE",
            "VERIFICACION_DE_EJECUCION_EJECUTADA");

    @Test
    @DisplayName("ningún literal del enumerado está fuera del Anexo H")
    void nadaSobra() {
        Set<String> enumerado = Arrays.stream(AccionAuditable.values())
                .map(AccionAuditable::literal).collect(Collectors.toSet());

        assertThat(enumerado).as(
                "un literal fuera del anexo se inserta en la bitácora sin error y "
                + "el filtro de CU-005 no lo encontrará nunca con el nombre del documento")
                .isSubsetOf(ANEXO_H);
    }

    @Test
    @DisplayName("están los literales de los módulos construidos: M01, M02, M03, M04 simplificado, M05 y M14")
    void estanLosDeLosModulosConstruidos() {
        Set<String> enumerado = Arrays.stream(AccionAuditable.values())
                .map(AccionAuditable::literal).collect(Collectors.toSet());

        // Grupos Acceso, Cuentas, Accesos denegados (M01) y Empleados,
        // Catálogos-parte-M02 y Solicitudes (M02); Catálogos-parte-M03,
        // Documentos y Procesos automáticos (M03, CU-020 a CU-030: el grupo
        // «Procesos automáticos» no es de M04/M14 como decía un comentario
        // anterior de esta prueba — CU-030 es, él mismo, el primer proceso
        // automático del sistema). Contratos (M04 simplificado, CU-031,
        // CU-032, CU-038) reutiliza el mismo grupo «Procesos automáticos»
        // para CU-037, sin literales propios. Los PLANTILLA_*,
        // DOCUMENTO_CONTRATO_GENERADO y CONTRATO_ENVIADO_A_FIRMA (CU-034 a
        // CU-036) estuvieron fuera por DEC-097 hasta que DEC-201 los reabrió
        // el 13 nov 2026.
        assertThat(enumerado).contains(
                "PLANTILLA_CREADA", "PLANTILLA_VERSIONADA", "PLANTILLA_DESACTIVADA",
                "DOCUMENTO_CONTRATO_GENERADO", "CONTRATO_ENVIADO_A_FIRMA");
        // M09 (DEC-205).
        assertThat(enumerado).contains(
                "ACTIVIDAD_PROGRAMADA",
                "ACTIVIDAD_REPROGRAMADA",
                "SESION_FECHA_DEFINIDA",
                "QR_GENERADO",
                "QR_REGENERADO",
                "CONVOCATORIA_ENVIADA",
                "CONVOCATORIA_REENVIADA",
                "RECORDATORIO_ENVIADO",
                "ASISTENCIA_CONFIRMADA_POR_QR",
                "ASISTENCIA_REGISTRADA_MANUALMENTE",
                "CUESTIONARIO_CONFIGURADO",
                "CUESTIONARIO_RETIRADO",
                "QUIZ_RESPONDIDO",
                "EVIDENCIA_CARGADA",
                "EVIDENCIA_RETIRADA_DE_VISTA",
                "EVIDENCIA_DESCARGADA",
                "OBSERVACIONES_REGISTRADAS",
                "CAPACITACION_EXTERNA_REGISTRADA",
                "CERTIFICADO_DESCARGADO",
                "INDUCCION_CREADA",
                "INDUCCION_MODIFICADA",
                "INDUCCION_PRESENTADA",
                "INDUCCION_REGISTRADA_MANUALMENTE",
                "VERIFICACION_DE_EJECUCION_EJECUTADA");
        assertThat(enumerado).contains(
                "SESION_INICIADA", "CUENTA_BLOQUEADA", "CONTRASENA_MODIFICADA",
                "BITACORA_CONSULTADA", "ACCESO_NO_AUTORIZADO_RECHAZADO",
                "EMPLEADO_REGISTRADO", "PERFIL_SOCIODEMOGRAFICO_DESCARGADO",
                "CARGO_CREADO", "TURNO_CREADO", "ELEMENTO_CATALOGO_CREADO",
                "SOLICITUD_CANCELADA_POR_RETIRO",
                "TIPO_DOCUMENTO_CREADO", "DOCUMENTO_CARGADO", "DOCUMENTO_DESCARGADO",
                "DOCUMENTO_RETIRADO_DE_VISTA", "VENCIMIENTO_CORREGIDO", "VERSION_CONSULTADA",
                "CONTRATO_REGISTRADO", "CONTRATO_RENOVADO", "CONTRATO_TERMINADO",
                "VERIFICACION_DE_VENCIMIENTOS_EJECUTADA", "ALERTA_EMITIDA", "PROCESO_PROGRAMADO_FALLIDO",
                "NOTIFICACION_GENERADA", "NOTIFICACION_FALLIDA", "ANTICIPACION_CONFIGURADA",
                "NOVEDAD_RADICADA", "NOVEDAD_REGISTRADA", "NOVEDAD_RECHAZADA", "NOVEDAD_CANCELADA_POR_RETIRO",
                "SOPORTE_DE_NOVEDAD_CARGADO", "SALDO_DE_VACACIONES_AJUSTADO", "MARCACION_MANUAL_REGISTRADA",
                "SOPORTE_DE_NOVEDAD_DESCARGADO");
    }

    @Test
    @DisplayName("los errores concretos que DEC-073 documenta no han vuelto")
    void losSieteErroresDeDEC073NoHanVuelto() {
        Set<String> enumerado = Arrays.stream(AccionAuditable.values())
                .map(AccionAuditable::literal).collect(Collectors.toSet());

        // Los siete literales que se habían escrito «como sonaban» y hubo que
        // renombrar en todo el código, más el error equivalente de M02.
        assertThat(enumerado).doesNotContain(
                "CUENTA_BLOQUEADA_POR_INTENTOS",
                "CONTRASENA_CAMBIADA",
                "CREDENCIAL_INICIAL_EMITIDA",
                "ACCESO_RESTABLECIDO",
                "CORREO_DE_ACCESO_CORREGIDO",
                "CUENTA_RESPALDO_USADA",
                "CUENTA_REHABILITADA_POR_REINGRESO",
                "EMPLEADO_CREADO");
    }

    @Test
    @DisplayName("todos respetan el patrón OBJETO_VERBO_EN_PARTICIPIO que el anexo declara")
    void todosRespetanElPatron() {
        // Es también la restricción de la base: un literal que no case aquí sería
        // rechazado por ck_auditoria_accion en tiempo de ejecución.
        assertThat(Arrays.stream(AccionAuditable.values()).map(AccionAuditable::literal))
                .allMatch(l -> l.matches("^[A-Z][A-Z0-9_]*$"));
    }
}
