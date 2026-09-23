# Decisión DEC-163 (23 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M14 (Notificaciones), completo.

El número (163) se tomó de `Indice_de_Decisiones`, que registraba 162 decisiones.

---

## DEC-163 — M14 completo: CU-119, CU-120 y CU-121, y el cierre de los tres puertos «PENDIENTE M14»

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-NOT-01 a RF-NOT-07, RF-USR-15, RN-07, RN-09, RN-11, RN-18, RN-19, DEC-028
(registro de avisos), DEC-035 (aritmética de hitos), DEC-045 (motor único de
vencimientos), DEC-073 (ampliaciones del Anexo H), DEC-147 (orden del ciclo:
M14 → M05 → M11), DEC-156 (notificadores de solo registro, M01/M03/M04),
DEC-161 y DEC-162 (los dos consumidores del motor de vencimientos).

**Contexto.** M14 es el tercer módulo del Bloque 2 y el último antes de M05.
Tres casos de uso: CU-119 genera la notificación que corresponde a un evento
de otro módulo (subproceso «include», sin pantalla propia); CU-120 es la
bandeja donde el destinatario la consulta; CU-121 permite al administrador
ajustar los hitos de anticipación de las alertas de vencimiento, hasta ahora
codificados en `HitosDeAnticipacion.ESTANDAR`. M01, M03 y M04 ya declaraban un
puerto de notificación implementado por un adaptador de solo registro
—`NotificadorPorRegistro`, `NotificadorDocumentalPorRegistro`,
`NotificadorContractualPorRegistro`— con el comentario explícito «PENDIENTE
M14» (DEC-156). Esta tanda los reemplaza por adaptadores reales.

**Decisión — ocho piezas de diseño.**

**1. Módulo nuevo `recuca-notificaciones`, sin depender de ningún otro
contexto.** Domino (`Notificacion`, `TipoDeNotificacion`, `CanalDeNotificacion`,
`EstadoDeNotificacion`), puertos (`NotificacionRepositorio`,
`EstadoDeCuentaDestinataria`, `CorreoDeNotificacion`,
`ConfiguracionDeAnticipacionRepositorio`, `ActorDeLaOperacion` duplicado) y
tres casos de uso. M14 «no decide qué notificar» (nota transversal de
M14.md): recibe el tipo, los destinatarios ya resueltos y los datos del
evento, y encamina. `ReglasDeArquitecturaTest` se extendió con la frontera
simétrica M14 ↔ M01/M02/M03/M04, mismo mecanismo que las anteriores.

**2. Solo se conectan los tres productores que ya estaban «PENDIENTE M14».**
La tabla de eventos notificables de CU-119 lista siete filas. De ellas, esta
tanda conecta las tres cuyo puerto ya existía esperando exactamente esto:

   - Seguridad de cuenta (M01, RF-USR-15): bloqueo por intentos, uso de la
     cuenta de respaldo, y restablecimiento de credenciales.
   - Documento próximo a vencer (M03, CU-030).
   - Contrato próximo a vencer (M04, CU-037).

   Quedan **sin conectar, a propósito**: el ciclo de solicitudes de datos o
   documentos (M02/M03, tipo `SOLICITUD_HABILITACION`) —construido antes de
   que M14 existiera, sin un puerto «PENDIENTE M14» que lo dejara listo, y
   tocar `RegistrarSolicitud`/`AprobarSolicitud`/`RechazarSolicitud`/
   `AtenderSolicitud` en dos módulos es trabajo propio, no una extensión de
   esta tanda—; y los productores de M05 (`SOLICITUD_AUSENTISMO_*`), M09
   (`ACTIVIDAD_PROGRAMADA`) y M10 (`EXAMEN_MEDICO_PROXIMO`), que sencillamente
   no existen todavía (DEC-147). `TipoDeNotificacion` documenta la lista
   completa y por qué cada tipo no emitido no se emite. Es el mismo patrón que
   CU-030 antes de que CU-037 existiera: el motor está listo para el próximo
   consumidor, no hay que rediseñarlo cuando llegue.

**3. RF-USR-15, tres eventos, y a cuál de los seis métodos del puerto
corresponde cada uno.** `NotificadorDeSeguridad` tiene seis métodos;
RF-USR-15 solo nombra tres eventos «dirigidos al administrador»: bloqueo de
cuenta, uso de la cuenta de respaldo, y restablecimiento de credenciales. Se
decidió que «restablecimiento de credenciales» corresponde a
`credencialInicialEmitida` (CU-003 paso 10, CU-130 paso 9: el administrador
emite o reemite una credencial), no a `enlaceDeRecuperacion` ni a
`contrasenaModificada` (CU-128/CU-129, autoservicio del propio titular) — el
enlace de recuperación en concreto **no puede** encaminarse al administrador
por diseño: lo necesita el titular para completar su propia recuperación, y
es justamente el dato que no debe pasar por ninguna bandeja ajena. Los otros
tres métodos (`enlaceDeRecuperacion`, `contrasenaModificada`,
`cuentaDeshabilitadaPorRetiro`) siguen sin conectarse: no son ninguno de los
tres eventos de RF-USR-15.

**4. `CorreoDeNotificacionPorRegistro`, de solo registro, y no por la misma
razón que DEC-156.** FA-01 exige que los tres eventos de seguridad salgan
también por correo. El proyecto no tiene infraestructura de correo —sin
`spring-boot-starter-mail`, sin credenciales SMTP, sin proveedor configurado—
y añadirla es una decisión de operación (qué proveedor, qué credenciales,
dónde se custodian) que no le corresponde a esta tanda tomar en silencio. Se
deja un adaptador que escribe en la traza, mismo criterio de visibilidad que
`NotificadorPorRegistro` tenía, pero **la razón cambió**: ya no es que M14 no
exista, es que el canal de correo del sistema entero no existe. FE-02 (un
fallo del correo no debe revertir la notificación interna) se satisface por
diseño: `CorreoDeNotificacion.enviar` nunca lanza, se llama fuera de la
transacción de escritura de la notificación.

**5. `ConfiguracionDeAnticipacion`, un puerto nuevo en `recuca-compartido`,
de solo lectura.** `VerificarVencimientosDocumentales` y
`VerificarVencimientosDeContratos` dejaron de usar
`HitosDeAnticipacion.ESTANDAR` directamente y ahora reciben este puerto, que
lee `notificaciones.hito_anticipacion`. El puerto de escritura
(`ConfiguracionDeAnticipacionRepositorio`, propio de M14) es distinto:
documentos y contratos solo consumen el valor vigente, no lo administran.
Los dos los implementa la misma clase en `recuca-arranque`
(`ConfiguracionDeAnticipacionJdbc`), mismo criterio que
`PeriodoLaboralVigenteDelEmpleadoAdaptador` para M03 y M04. Migración V14:
siembra la fila singleton y los tres hitos por defecto (los mismos que
`ESTANDAR` traía codificados), y concede a `recuca_app` el privilegio DELETE
sobre `hito_anticipacion` — quinta excepción nominal a RN-19/criterio C6,
misma naturaleza que las dos de V13 (`tipo_documento_formato`,
`tipo_documento_cargo`): es una tabla de colección pura, el conjunto vigente
de hitos, sin fila propia que proteger. CU-121 sustituye la configuración
completa (borra e inserta), no actualiza fila por fila.

**6. CU-119 y CU-121 auditan; CU-120 no.** CU-119 paso 6 y CU-121 paso 6 lo
piden explícitamente. CU-120 (leer la bandeja, marcar como leída) no: RN-07
exige auditar acciones críticas, y leer o marcar como leída no lo son, mismo
criterio que `ConsultarFichaDeEmpleado` no audita abrir una ficha (DEC-073,
«no se inventa»).

**7. El Anexo H no tenía grupo para M14: se amplía, mismo mecanismo que
DEC-073.** Tres literales nuevos: `NOTIFICACION_GENERADA` (CU-119 paso 6),
`NOTIFICACION_FALLIDA` (CU-119 FE-01, destinatario sin cuenta habilitada, o
FE-03, fallo al almacenar) y `ANTICIPACION_CONFIGURADA` (CU-121 paso 6). Se
documentan aquí, dentro de la misma decisión que los introduce, en vez de en
una decisión aparte: el volumen de esta tanda ya lo justifica y DEC-073 en su
momento tampoco era una decisión dedicada solo a los literales. `AccionAuditable`
y `AccionAuditableTest` quedaron con el comentario correspondiente.

**8. Sin enlace al elemento de origen desde la bandeja (CU-120 paso 5),
brecha deliberada.** El origen es polimórfico —documento, contrato, cuenta
hoy; más tipos con M05/M09/M10— y cada uno vive en una pantalla propia con su
propia ruta. Construir el mapeo tipo → ruta para los tres casos de hoy sería
trabajo que se rehace en cada módulo nuevo que empiece a notificar. Se deja
para cuando el catálogo de orígenes esté más estable, documentado en el
propio componente `BandejaDeNotificaciones` (mismo criterio que la brecha de
FA-02 documentada en `RegistrarContrato`).

**Frontend.** `nucleo/notificaciones.ts` (tipos, servicio, contador de no
leídas como señal). `paginas/notificaciones/bandeja-de-notificaciones`
(CU-120: filtrar por tipo o por estado, abrir marca como leída, marcar varias
a la vez). `paginas/configuracion/anticipacion-de-alertas` (CU-121: filas
editables en memoria —no `FormArray`, el conjunto es corto—, agregar,
quitar, guardar, restablecer). Armazón: entrada «Notificaciones» para los dos
roles con el indicador de no leídas (CU-120 FA-03, visible en todas las
pantallas), entrada «Anticipación de alertas» solo para el administrador
(DEC-115: se añaden ahora que las pantallas existen).

**Verificado:** 13 pruebas HTTP nuevas conectadas como `recuca_app`
(`NotificacionesComoAplicacionTest`), incluyendo CU-119 disparado
indirectamente por el disparador manual de CU-030 (el documento de prueba
aporta una sola notificación nueva gracias al mismo recurso de pre-registro
de hitos que usa `VerificacionDeVencimientosComoAplicacionTest`), RN-09 (la
bandeja es propia; abrir la de otro responde 404, no 403), CU-120 FA-01
(filtrar por estado) y CU-121 completo (hitos por defecto, FE-01 vacío 409,
FE-02 duplicado y no positivo 409, actualización con auditoría de valores
anteriores, FA-01 restablecer, 403 para un empleado). Un defecto propio
atrapado en el camino: `ConfigurarAnticipacionDeAlertas.auditar` pasaba el
texto plano de los hitos como `valorAnterior`/`valorNuevo`, que la base
inserta con `::jsonb` — `invalid input syntax for type json` en la segunda
prueba de actualización; corregido envolviéndolo en `Instantanea`. Suite
completa de backend en verde (353 pruebas, +13 sobre las 340 previas);
frontend `tsc`, `ng build` y `ng test` (133/133) limpios.

**No verificado todavía.** Ni por Sofía en su navegador, ni por Claude en un
navegador real contra el backend (esta tanda no levantó el entorno completo
—Postgres, backend, `ng serve`—; la verificación se apoyó en las pruebas HTTP
y en `tsc`/`ng build`/`ng test`). El trabajo programado que dispara CU-030 y
CU-037 sigue sin haberse visto correr en su ventana real, mismo riesgo
aceptado que DEC-161.

**Riesgo asumido.** El correo de FA-01 sigue sin salir de verdad —el mismo
riesgo que DEC-156 aceptó, con el motivo actualizado (sin infraestructura de
correo, no por falta de M14). El ciclo de solicitudes de M02/M03 sigue sin
notificar a nadie a través de la bandeja; quien apruebe o resuelva una
solicitud no genera ningún aviso todavía. Ninguno de los dos es una regresión
de esta tanda: son exactamente los mismos huecos que ya existían, ahora con
un nombre más preciso.

**Cierre de la secuencia del Bloque 2.** Con M14, DEC-147 queda completo en
el orden que fijó: M03 → M04 → M14. Sigue M05.
