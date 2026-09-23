# Decisión DEC-165 (23 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** RN-14 en M03 — cancelación por retiro de solicitudes de carga de documento.

El número (165) se tomó de `Indice_de_Decisiones`, que registraba 164 decisiones.

---

## DEC-165 — Conecta `EmpleadoRetirado` a las solicitudes de carga de documento de M03, un hueco de RN-14 que llevaba abierto desde que M03 existe

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RN-14, RF-DOC-04, DEC-094 (la cancelación en cascada por retiro se reparte
entre M02 y M03), DEC-077 (solo el fallo del suscriptor de seguridad revierte
el retiro).

**Contexto.** Al preparar la reacción equivalente de M05 a `EmpleadoRetirado`
(DEC-166), se releyó el evento y sus javadoc para replicar el patrón
correctamente. `EmpleadoRetirado.java` documenta cinco suscriptores previstos
—M01 (hecho), M03, M05, M14 y M15— y el propio `SolicitudesDeActualizacion.java`
de M02 dice, en su comentario, que M03 «se suscribirá cuando exista». M03
existe desde una tanda anterior (CU-020 a CU-030, DEC-157 a DEC-161) y nadie
había cerrado esa conexión: RN-14 dice que retirar a un empleado cancela sus
solicitudes vigentes o pendientes, y `SolicitudDeCargaDeDocumento` (M03) es
exactamente ese tipo de agregado, con el mismo estado `PENDIENTE_DE_APROBACION`
o `VIGENTE` que M02 ya cancela. No lo señaló Sofía: se encontró leyendo el
código antes de construir el equivalente de M05, y se decidió corregirlo en la
misma tanda en vez de abrir una tanda aparte solo para esto.

**Decisión — mismo patrón que M02 y M05, sin piezas nuevas.**

**1. Repositorio: un método de cancelación en lote, con la lista de resultado
para auditar cada fila.** `SolicitudDeCargaRepositorio.cancelarPorRetiro(EmpleadoId)`
devuelve `List<SolicitudDeCargaDeDocumento>` (no un `int`): cada solicitud
cancelada se audita por separado, con su propio `id` y `periodoLaboralId`, así
que hace falta el agregado completo, no solo un conteo. `SolicitudDeCargaAdaptador`
lo implementa con `UPDATE ... RETURNING id` seguido de `porId()` por cada fila,
mismo patrón de "lote resuelto por lecturas puntuales" que ya usaban las
consultas existentes del adaptador.

**2. Caso de uso nuevo, `CancelarSolicitudesDeCargaPorRetiro`,** que llama al
repositorio y audita cada cancelación con `AccionAuditable.SOLICITUD_CANCELADA_POR_RETIRO`
—un literal que **ya estaba en el catálogo transcrito del Anexo H desde antes**,
pero que ningún código había emitido todavía (se usa por primera vez aquí).
Usa `auditor.registrarConLaOperacion`, no `auditor.registrar`: la cancelación
ocurre dentro de la misma transacción de `RegistrarRetiro`, así que es un
"hecho consumado dentro de una transacción", la misma regla que ya distinguen
`Auditor`'s dos métodos (DEC-084).

**3. `ReaccionesDocumentales`, un `@EventListener` nuevo en `recuca-arranque`
que atrapa y registra su propia excepción, sin relanzarla.** Mismo criterio
que `ReaccionesDeSeguridad`/`ReaccionesDeSolicitudes` (M02) ya documentan en
su javadoc: **solo** el suscriptor de seguridad (M01) puede revertir el
retiro completo (DEC-077); todos los demás —M02 antes, M03 ahora, M05 en
DEC-166— dejan una solicitud sin cancelar como residuo "subsanable", no como
estado inválido del sistema.

**Por qué no antes.** No es una omisión de diseño: DEC-094 repartió la
cascada entre M02 y M03 cuando **solo M02 existía como código**, y el
comentario en `SolicitudesDeActualizacion.java` quedó como recordatorio
explícito para cuando M03 se construyera. Entre CU-020 (M03 arranca,
DEC-157) y esta tanda pasaron cinco decisiones más de M03 (DEC-158 a
DEC-161) sin que ninguna tocara RN-14 porque ninguna tenía motivo para leer
`EmpleadoRetirado.java` de nuevo — se encontró al releerlo con otro
propósito, que es exactamente el tipo de hueco que una lectura completa
antes de construir (PASO 0) está pensada para atrapar, y que atrapó esta vez
un módulo después de lo esperado.

**Verificado:** 1 prueba HTTP nueva sobre la suite existente de M03
(`SolicitudesDeCargaComoAplicacionTest`, `@Order(18)`: nuevo empleado C,
radica una solicitud de carga, se retira, se comprueba `CANCELADA_POR_RETIRO`
más el asiento de auditoría correspondiente). Suite completa de backend en
verde junto con el resto de esta tanda (ver DEC-166, verificación conjunta:
378 pruebas).

**No verificado todavía:** ni por Sofía en su navegador, ni por Claude en un
navegador real contra el backend — no hay pantalla nueva que abrir, es una
reacción de dominio sin superficie de interfaz propia.

**Riesgo asumido.** Ninguno nuevo: mismo mecanismo ya probado en M02 desde
DEC-094, aplicado ahora a un segundo agregado con la misma forma de estado.
