# Decisión DEC-161 (23 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-030, cierre completo
de M03 (Gestión documental).

El número (161) se tomó de `Indice_de_Decisiones`, que registraba 160 decisiones.

---

## DEC-161 — CU-030 completo: verificación automática de vencimientos documentales, primer proceso programado del sistema

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-03, RF-NOT-02, RF-NOT-07, RN-04, RN-07, RN-11, RN-13, RN-18, DEC-028
(registro de avisos), DEC-035 (aritmética de hitos), DEC-045 (motor único de
vencimientos), DEC-156 (notificación de solo registro), DEC-160 (precedente
de M03).

**Contexto.** CU-030 cierra M03 del todo: recorre los documentos vigentes con
vencimiento de empleados activos, y para cada uno que alcanzó uno de los tres
hitos de anticipación (un mes, quince días, ocho días) emite una alerta al
administrador. Es, además, el **primer trabajo programado de todo el
sistema** — hasta esta tanda, `@Scheduled` no aparecía en ningún punto del
código.

**Decisión — cuatro piezas de diseño.**

**1. Sin `GestorDeTransacciones`, a propósito.** Todos los demás casos de
uso de M03 que escriben lo reciben; `VerificarVencimientosDocumentales` no.
Cada hito se registra con `RegistroDeAvisosDeVencimiento.intentarEmitir`
—un `INSERT … ON CONFLICT (…) DO NOTHING`, atómico sobre
`uq_aviso_emitido`, que confirma solo— y el asiento de auditoría, con
`Auditor.registrar`, siempre abre su propia transacción por diseño de
`AuditorJdbc`. Envolver el recorrido en una transacción no ganaría nada y
perdería exactamente lo que **FE-02** pide: que una caída a mitad de camino
no pierda el trabajo ya hecho. Con cada aviso confirmándose por su cuenta,
si el proceso se interrumpe, todo lo ya emitido queda firme y la siguiente
ejecución retoma justo donde se quedó — sin necesitar una marca de
«último punto alcanzado» aparte: el propio registro de avisos ya lo es.

**2. `intentarEmitir` resuelve FE-01 sin estado adicional.** Un hito se
considera alcanzado cuando su fecha **ya llegó o ya pasó**
(`hitoFecha ≤ hoy`), no solo cuando coincide exactamente con hoy. Si el
proceso no corrió ayer, la ejecución de hoy evalúa igual los hitos de ayer;
la restricción única de la tabla evita que se dupliquen los que sí llegaron
a emitirse. Verificado con un caso deliberado en la prueba: un documento
cuyos tres hitos ya están en el pasado (porque el vencimiento está a solo
tres días) los emite los tres de una sola vez.

**3. `NotificadorDocumental`, mismo patrón que M01 (DEC-156).** Puerto
declarado por `recuca-documental`, implementado en `recuca-arranque` por un
adaptador de solo registro (`NotificadorDocumentalPorRegistro`) que escribe
en la traza con el prefijo `PENDIENTE M14/…`. El paso de notificar corre
completo aunque M14 no exista.

**4. Un disparador programado hoy, listo para no tener que renombrarse
mañana.** `VerificacionDeVencimientosDocumentalesProgramada`
(`recuca-arranque.tareas`, primer uso de `@Scheduled`/`@EnableScheduling`
del proyecto) llama hoy solo a `VerificarVencimientosDocumentales` porque
es el único módulo con algo que verificar. Arquitectura.md dice que «un
solo motor de vencimientos… sustituye a los procesos programados por
módulo»: ese motor ya es único y compartido —`compartido
.aviso_vencimiento_emitido` y el puerto que lo gobierna, usados por
cualquier contexto que verifique vencimientos—, y lo que falta no es un
segundo motor sino un segundo módulo que verificar (M04, CU-037). Cuando
exista, se añade su llamada al mismo disparador: un solo trabajo
programado, no uno por módulo.

**Además, una escotilla operativa no pedida por ningún criterio de
aceptación:** `POST /api/documental/verificaciones-de-vencimiento`, solo
administrador, ejecuta la misma verificación ahora mismo en vez de esperar
a las 6 a. m. Se añadió por dos razones, no una sola preferencia: primero,
un administrador que acaba de corregir varias fechas en bloque (CU-029)
necesita poder forzar la verificación sin esperar al día siguiente;
segundo, es la única vía por la que esta escritura se puede probar por HTTP
conectada como `recuca_app` (DEC-133) — el disparador programado no tiene
una petición que interceptar. Sin pantalla propia: es infraestructura
operativa, no un caso de uso con interfaz.

**Consecuencia menor sobre M03, corregida de paso.** `AccionAuditableTest`
tenía un comentario que decía que el grupo «Procesos automáticos»
(`VERIFICACION_DE_VENCIMIENTOS_EJECUTADA`, `ALERTA_EMITIDA`,
`PROCESO_PROGRAMADO_FALLIDO`) llegaría con M04/M14. Era correcto cuando se
escribió —solo CU-020/CU-021 existían—, pero CU-030 es él mismo un proceso
automático y es de M03. Se corrigió el comentario al activar los tres
literales.

**Verificado:** 4 pruebas HTTP nuevas conectadas como `recuca_app`
(`VerificacionDeVencimientosComoAplicacionTest`), incluyendo el escenario
de FE-01 (tres hitos atrasados emitidos de una vez), la idempotencia de una
segunda ejecución el mismo día, y la exclusión de un documento de empleado
retirado (FA-02); suite completa de backend en verde (299 pruebas);
frontend `tsc`, `ng build` y `ng test` (133/133) limpios. Se aprovechó
además para cerrar un vacío visual pendiente desde CU-021: ningún lugar del
frontend mostraba un documento como «vencido» (CU-030 paso 5, DEC-031). Se
añadió `estaVencido()` en `nucleo/documental.ts` —se calcula en el cliente
comparando con la fecha de hoy, nunca lo envía el servidor— y una marca
«Vencido» en la tarjeta «Documentos» de la ficha y en «Mis documentos».

**No verificado todavía por Sofía**, igual que el resto de M03: sin
credencial de sesión disponible en esta conversación. El trabajo programado
en sí tampoco se ha visto correr en su ventana real (las 6 a. m.): la
verificación completa pasó por el disparador manual, que ejecuta
exactamente el mismo caso de uso.

**Riesgo asumido.** Ninguno nuevo sobre lo ya aceptado por DEC-156 (sin M14,
nadie recibe el aviso fuera del log del servidor). El único riesgo genuino
de esta tanda es no haber visto el `@Scheduled` disparar solo, en un
entorno real, durante 24 horas — algo que ninguna prueba automatizada de
este ciclo puede cubrir sin un reloj falso a nivel de Spring; se acepta
porque el disparador solo invoca el mismo caso de uso ya probado por HTTP.

**Cierre de M03.** Con CU-030, el módulo de gestión documental completo
(CU-020 a CU-030) queda construido: catálogo de tipos, carga, ciclo de
solicitudes, retiro de vista, corrección de vencimiento, consultas propias
e históricas, y la verificación automática. Seis tandas de trabajo,
siete decisiones (DEC-155 a DEC-161), ninguna con revisión manual de Sofía
todavía.
