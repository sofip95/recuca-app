# Decisiones DEC-190 a DEC-196 (19 oct a 9 nov 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de M11, segunda
revisión de M15/M07/M04 y las ampliaciones que Sofía pidió en noviembre
después de usar el sistema con datos reales.

Los números (190 a 196) se tomaron de `Indice_de_Decisiones`, que registraba
189 decisiones.

> **Por qué este documento se escribió después (12 nov 2026).** Las seis
> tandas de código que aquí se registran (commits `9cc2b2b`, `824da9c`,
> `a966453`, `a118d00`, `79bb8a4` y `ec9b0d2`) se comitearon con un mensaje
> detallado, pero **sin decisión en `06_Decisiones` ni fila en el índice**. Es
> la misma clase de deuda que DEC-185 ya había tenido que pagar. Se
> reconstruyeron leyendo los mensajes de commit, las migraciones V19 a V25 y
> el javadoc de cada caso de uso; nada de lo que sigue se dedujo sin esa
> fuente. Sofía confirmó el 12 nov que revisó a mano, en el navegador y contra
> su backend real, todo lo construido hasta esa fecha (M03, M04, M05, M07,
> M11, M14 y M15 de punta a punta).

---

## DEC-190 — M11 completo, y segunda revisión de M15, M07 y M04 (19 oct)

**Contexto.** M11 (Biblioteca documental genérica) era el último de los ocho
módulos comprometidos en DEC-097 sin construir. Al mismo tiempo, M15, M07 y
M04 llevaban semanas de trabajo sin comitear (DEC-185 a DEC-189), y antes de
comitearlo se hizo una revisión completa con pruebas en vivo.

**Decisión — M11.**

- Módulo nuevo `recuca-biblioteca` (dominio + aplicación) y su adaptador de
  persistencia en `recuca-arranque`, sobre las tablas que el esquema ya tenía
  desde V7 (`biblioteca.*`).
- **CU-107** (`AdministrarBibliotecas`): crear una biblioteca crea también su
  carpeta raíz, en la misma transacción. Renombrar, desactivar y reactivar.
- **CU-108** (`GestionarCarpetas`): subcarpetas, renombrar, mover (con la
  comprobación de ciclos en la aplicación, porque `ck_carpeta_autoref` solo
  impide ser padre de sí misma), retirar de la vista y **restaurar** una
  carpeta retirada (FA-03, añadido en la revisión del 19 oct; antes solo se
  podía restaurar una versión de archivo).
- **CU-109** (`GestionarArchivos`): subir y descargar, versionando en lugar
  de sobrescribir (FA-01). El formato se valida por contenido, como en M03.
  **FA-03 (exportar una carpeta completa) y FA-04 (importar una estructura
  comprimida) no se construyeron**: son la vía de migración desde Google
  Drive, no el uso diario, y hacerlas atómicas es un caso de uso en sí mismo.
- **CU-110** (`ConsultarVersionesDeArchivo`): historial de versiones;
  restaurar inserta una versión nueva que apunta al mismo archivo almacenado,
  nunca revierte (INV-VAR-02).
- Todo `/api/biblioteca/**` es solo administrador (DEC-039).
- Frontend: `/biblioteca` (listado) y `/biblioteca/carpetas/:id` (explorar,
  subir, descargar, versiones, retirar y restaurar).

**Decisión — revisión de M15.** Envío con **orden secuencial** opcional de
firmantes (`SendinOrder` + `SendInOrderStrict` de OpenSign: nadie puede
finalizar su firma antes que el anterior; *corregido el 12 nov tras la prueba
en vivo, DEC-199: todos reciben la invitación de Recuca al enviar, y OpenSign
reenvía la del siguiente cuando firma el anterior*); **cancelación real** de las solicitudes pendientes cuando
se retira un firmante (`CancelarSolicitudesDeFirmaPorRetiro`, RN-14, sin
bloquear el retiro); corrección de un bucle que marcaba como rechazados a
todos los firmantes cuando uno rechazaba.

**Decisión — revisión de M07.** La primera sincronización sin marca previa
responde 409 con código en vez de 500; se distingue un fallo real de «API no
disponible»; la tarea programada **notifica** (no solo registra en la traza)
cuando no puede correr; un registro malformado de Hik-Connect se descarta sin
tumbar la página; la petición de mapeo se valida (antes, 500 con `empleadoId`
faltante).

**Decisión — revisión de M04.** Si el registro del contrato fallaba después
de guardar el archivo, el archivo quedaba huérfano en el almacén: ahora se
guarda solo después de que pasan las validaciones de dominio, justo antes del
INSERT, lo que reduce esa ventana a un rechazo de `ex_contrato_sin_traslape`
(no la elimina: no hay borrado compensatorio del archivo). Se corrigió el mapeo JPA de `archivo_hash` (`char(64)` en la base,
`varchar` en Hibernate), que impedía arrancar el backend.

**Otros.** `01_semilla_administrador.sql` deja de llevar los datos reales del
administrador semilla: quedan valores de ejemplo que se editan antes de
ejecutarlo. La fórmula de duración de `ausentismo.ts` tenía un desfase de una
hora.

**Estado.** Aceptada · construida, probada en vivo y comiteada el 19 oct
(`9cc2b2b`) · revisada a mano por Sofía (confirmado el 12 nov).

---

## DEC-191 — `SANCION_DISCIPLINARIA` y documento «Otro» en CU-021 (5 nov)

**Contexto.** Dos huecos que Sofía encontró usando el sistema con su propio
trabajo: una suspensión disciplinaria no tenía dónde registrarse sin
forzarla como `PERMISO` o `AUSENCIA_INJUSTIFICADA`, y un documento suelto que
no vale la pena meter al catálogo de tipos no se podía cargar.

**Decisión.**

1. **V19** añade el tipo de novedad `SANCION_DISCIPLINARIA` (M05), con su
   código de reporte de tres dígitos por tipo. Aditiva: solo amplía el CHECK.
2. **V20** permite cargar un documento de empleado **«Otro»** (CU-021): sin
   tipo del catálogo administrable, solo con un nombre libre.
   `tipo_documento_id` pasa a admitir nulo. Cada carga «Otro» nace como
   documento nuevo, nunca como versión de otro, porque no hay tipo con el
   cual encontrar «el vigente de ese tipo».
3. De paso: un `EstadoDeCarga` compartido en el frontend corrige, en un solo
   sitio, el defecto de DEC-131 (una respuesta vieja aplicada tras navegar)
   que antes se repetía pantalla por pantalla; y varios huecos de revisión en
   `SolicitudDeFirmaAdaptador` y `CargarDocumentoDeEmpleado`.

**Estado.** Aceptada · decisión de Sofía · comiteada el 5 nov (`824da9c`).

---

## DEC-192 — CU-058 vuelve a un solo dispositivo activo por empleado (5 nov)

**Contexto.** DEC-184 había dejado escrito que «el dominio permite» que un
empleado tenga más de un mapeo `ACTIVO` a la vez, y la revisión de DEC-190
hizo que la pantalla de CU-058 los mostrara todos. Sofía lo revirtió: en
Recuca, un empleado tiene un solo dispositivo.

**Decisión.** `asignar()` retira también el mapeo anterior **del empleado**
(antes solo el del identificador). **V22** añade `uq_mapeo_empleado_activo`
(INV-MAP-02), espejo exacto de `uq_mapeo_identificador_activo`, para que lo
impida la base y no solo la aplicación. La configuración vuelve a un
`identificadorDispositivo` singular.

**Sustituye parcialmente a DEC-184** en ese único punto: lo demás de DEC-184
(pantalla, pruebas, limpieza entre pruebas) sigue vigente.

**Hallazgo de la misma tanda (`a966453`).** `MapeoDeIdentidadComoAplicacionTest`
nunca había corrido sus 14 pruebas de verdad: la limpieza compartida entre
pruebas no conocía el esquema `biblioteca` y una fila colgada tumbaba en
`@BeforeAll` a las 12 clases que corrían después. Corregido, y con él
aparecieron el desacople de este punto y cuatro columnas de V17 sin
`COMMENT ON COLUMN` (V21, encontradas por `MigracionesTest.todoEstaDocumentado()`).

**Estado.** Aceptada · decisión de Sofía · comiteada el 5 nov (`a966453`, `a118d00`).

---

## DEC-193 — «Otro» también al solicitar un documento, CU-022 y CU-024 (9 nov)

**Contexto.** DEC-191 permitió **cargar** un documento «Otro», pero no
**pedirlo**: toda solicitud de carga exigía un tipo del catálogo.

**Decisión.** **V23**: en `empleados.solicitud_habilitacion`,
`tipo_documento_id` admite nulo y se añade `nombre_documento`. Un CHECK nuevo
exige **exactamente uno** de los dos. El nombre lo fija quien pide, porque
quien carga (CU-023) no diligencia nombre ni vencimiento (RF-DOC-03). Enviar
los dos a la vez se rechaza con 409 en vez de descartar uno en silencio
(hallazgo de revisión). Vale para el administrador (CU-022) y para el
empleado que pide su propio documento (CU-024). La búsqueda «¿cómo se llama
este tipo, o es Otro?», repetida en cinco pantallas que ya empezaban a
desincronizarse, quedó en una sola función (`nombreDeTipoDeSolicitud`).

**Estado.** Aceptada · decisión de Sofía · comiteada el 9 nov (`79bb8a4`) ·
verificada en vivo contra el backend de Sofía.

---

## DEC-194 — Alerta de solicitud vigente atrasada (9 nov)

**Contexto.** Una solicitud `VIGENTE` (cargar un documento o actualizar un
dato) podía quedarse sin atender indefinidamente sin que nadie se enterara.

**Decisión.** Si el empleado no atiende una solicitud `VIGENTE` en **8 días
calendario**, se le recuerda. Es una ampliación de CU-013/CU-025 sobre el
motor de avisos de CU-030: **V24** añade `SOLICITUD_HABILITACION` a
`compartido.aviso_vencimiento_emitido`. Dos casos de uso nuevos, uno por
módulo para mantener el aislamiento entre M02 y M03
(`VerificarSolicitudesDeActualizacionAtrasadas`,
`VerificarSolicitudesDeCargaAtrasadas`), enganchados al disparador diario
que ya existía, cada uno con su escotilla operativa para probarlo por HTTP
(`POST /api/solicitudes/verificaciones-de-atraso`,
`POST /api/documental/verificaciones-de-solicitudes-de-carga`). Idempotente.

**Estado.** Aceptada · decisión de Sofía · comiteada el 9 nov (`79bb8a4`).

---

## DEC-195 — Periodo de prueba del contrato, con alertas (9 nov)

**Contexto.** M04 no tenía dónde registrar el periodo de prueba de un
contrato, ni nadie avisaba antes de que se cumpliera.

**Decisión.**

- Al registrar o renovar un contrato (CU-031, CU-032) el administrador puede
  indicar un periodo de prueba **opcional**: duración más unidad (días o
  meses), contado desde la fecha de inicio. Se diligencia una duración, no
  una fecha, porque así se pacta.
- **V25**: columnas nuevas en `contratos.contrato`, con
  `fecha_fin_periodo_de_prueba` **generada por la base** (igual que
  `vigencia`), para que nadie repita la aritmética de meses contra días
  (DEC-035). Un CHECK impide que dure más que el contrato.
- Alertas (ampliación de CU-037) con el mismo motor que los vencimientos: 1
  mes, 15 días y 8 días antes, y una cuarta el día exacto. Literal propio
  `PERIODO_DE_PRUEBA` en `aviso_vencimiento_emitido`, para no chocar con el
  vencimiento del contrato. La «ventana perdida» funciona igual: un contrato
  que ya va por la mitad del periodo alerta de inmediato los hitos ya
  alcanzados.
- Pantalla nueva para corregir la duración o quitar el periodo de prueba
  (`/empleados/:id/contratos/:contratoId/periodo-de-prueba`); al corregir, se
  reinician los avisos ya emitidos.

**Estado.** Aceptada · decisión de Sofía · comiteada el 9 nov (`ec9b0d2`) ·
prueba de integración del escenario exacto que describió Sofía · verificada
por ella en vivo.

---

## DEC-196 — Caracterización de ausentismo, RGH-008 (5 nov)

**Contexto.** Sofía diligenciaba a mano en Excel el formato RGH-008
(caracterización estadística del ausentismo). No tiene caso de uso propio en
el catálogo: es una salida de M05 del mismo tipo que CU-019.

**Decisión.**

- Caso de uso `ExportarCaracterizacionDeAusentismo` (M05): devuelve filas,
  no un archivo (el libro es formato y vive en `recuca-arranque`, como en
  CU-019). Endpoint `GET /api/ausentismo/caracterizacion`, botón en el panel
  general de ausentismo.
- `LibroDeCaracterizacionDeAusentismo` reconstruye el formato original hoja
  por hoja: las mismas 19 hojas, columnas y fórmulas (verificadas una por una
  contra el archivo real abierto en Excel), los catorce gráficos como
  gráficos nativos de `.xlsx` y el bloque de control del documento (código,
  versión, fecha), más dos hojas nuevas que pidió Sofía (catálogo de códigos
  y detalle de todos los tipos de ausentismo).
- **Cambia una cosa por razón técnica:** el original es `.xls` (2003) y POI no
  puede escribir sus gráficos en ese formato; la salida es `.xlsx`.
- **Un hallazgo en el archivo real:** la columna «COSTOS ASEGURADOS A.C. -
  E.G.» eran números pegados como valores, no fórmula. En las filas que
  genera Recuca se usa la fórmula que el propio formato documenta.
- Catálogo CIE-10 (`datos/cie10_codigos_diagnostico.tsv`, más de 12 000
  códigos) incluido como recurso.
- Se audita la descarga (`CARACTERIZACION_DE_AUSENTISMO_DESCARGADA`): el
  archivo lleva código de diagnóstico, dato de salud (Ley 1581, art. 5).

**Estado.** Aceptada · decisión de Sofía · comiteada el 5 nov (`824da9c`).

---

## Anotaciones a decisiones anteriores, hechas el 12 nov

- **DEC-185 · motivo de negocio.** Confirmado por Sofía: se eligió OpenSign
  autoalojado **por el costo de Viafirma**. La lista de precios 2026 exigía un
  volumen mensual mínimo que nadie había verificado, con una regla de
  redondeo que multiplicaba el costo real (el mismo hallazgo que motivó
  DEC-183).
- **DEC-185 a DEC-189 y el resto de construcciones marcadas «sin revisión
  manual de Sofía todavía»:** revisadas por Sofía en el navegador contra su
  backend real, incluido M15 de punta a punta (envío, firma en OpenSign y
  detección por el sondeo). Las filas del índice conservan su texto
  original; esta anotación las actualiza.
- **Aceptación formal del alcance de SST (M10):** firmada. Sofía no recuerda
  la fecha exacta; consta como resuelta antes del 12 nov 2026.
