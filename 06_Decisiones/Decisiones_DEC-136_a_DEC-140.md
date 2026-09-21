# Decisiones DEC-136 a DEC-140 (21 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de CU-015
(historial de auditoría de un empleado), con un ajuste del backend y su primera
prueba HTTP conectada como `recuca_app`.

El número de partida (136) se tomó de `Indice_de_Decisiones`, que registraba 135
decisiones al empezar esta tanda.

**Cómo se tomaron.** Antes de escribir la pantalla se leyó el endpoint en el
backend (lección de DEC-065) y se reportaron ocho ambigüedades. Sofía decidió
explícitamente el 21 de septiembre: catálogos con su nombre actual (1.b), actor
por rol y origen (2.a), autorización para verificar los datos reales (3),
corregir el backend en el rango de fechas (4.b), filtro por tipo de cambio y
marca de vínculo tal como se propusieron (5 y 6), el tamaño de página a criterio
del equipo (7) y una prueba HTTP como `recuca_app` (8). Estas cinco decisiones
registran esas respuestas y lo que se hizo con ellas.

**Dónde se verificó, dicho con precisión.** La sesión de trabajo corrió en un
entorno aislado, no en el equipo de Sofía. Todo lo que sigue se ejecutó ahí,
**contra PostgreSQL 18 real** (contenedor), con los roles `recuca_migracion` y
`recuca_app` creados como en `GUIA_DESDE_CERO.md §B.1`, la semilla de
administrador **en su versión de plantilla del repositorio** (sin datos
personales) y un empleado de prueba creado por la API. **No se ejecutó contra la
base de datos local de Sofía** ni contra el empleado de prueba id 3 de esa base.

**Actualización del 21 de septiembre (sesión en el equipo de Sofía).** Se
reejecutaron las suites sobre `5991ad6` más estos cambios: **backend 293/293**
(4 · 26 · 67 · 196), **frontend 67/67** y `ng build` sin errores. Se reinició el
backend local con `arrancar_backend.ps1` —el que corría se había iniciado antes
de los cambios de DEC-136— y se comprobó que arranca contra la base local con
Flyway sin errores y que el endpoint exige autenticación (401 sin token).
Después **Sofía revisó la pantalla a mano en su navegador contra su base local,
como administrador**, y la dio por buena: escritorio y 390 px, el rango de
fechas y el aviso de rango invertido (la fecha inicial debe ir antes que la
final).

**Comprobación por API contra la base local (21 sep, más tarde).** Con la
cuenta de respaldo (administrador, sesión plena) que Sofía autorizó usar,
Claude ejecutó peticiones autenticadas a `GET /api/empleados/3/historial` sobre
el backend local, con el empleado de prueba id 3 y nada más. Resultado: 200 con
`total` 44 y las 16 claves de asiento que declara `nucleo/historial.ts`;
`valorAnterior`/`valorNuevo` llegan como texto; **solo «desde» 200, solo
«hasta» 200, de 2020 a 2030 (más de un año) 200**; rango invertido **409
`RANGO_DE_FECHAS_INVALIDO`**; id inexistente **404** («El empleado no
existe»); paginación con `tamanoPagina=1` devuelve filas distintas en las
páginas 0 y 1; filtro por `accion` (`SESION_INICIADA`) 200 con 13 filas. Las 15
acciones que aparecieron están todas en `GRUPOS_DE_ACCIONES`, y las 29 claves
de los valores tienen etiqueta (las 10 de la ficha, verificadas con una
búsqueda textual en `ETIQUETAS_CAMPO_EMPLEADO`, que es aproximada).

**Lo que sigue sin comprobar:** la paginación de **más de 100** filas (el
empleado 3 tiene 44; solo se comprobó que la paginación funciona con páginas de
1), y el **mensaje que muestra la pantalla** ante un id inexistente (por API se
vio el 404, no el texto de la interfaz). Cada consulta dejó un asiento
`BITACORA_CONSULTADA`, como está previsto (DEC-068).

**Un hallazgo de esa revisión, ya resuelto (ver DEC-141).** Sofía probó un
rango de más de un año y el servidor respondió `409` «El rango no puede superar
un año». El código de DEC-136 no lo produce con filtro por empleado
(`ConsultarBitacora.exigirVentanaAcotada`), y la prueba HTTP lo confirmaba en
verde: el backend en marcha cargaba `recuca-seguridad` desde un jar del 10 de
septiembre, anterior a DEC-136. Se instalaron los módulos, se reinició el
backend y Sofía repitió la prueba: **más de un año cargó sin error**.

---

## DEC-136 — Con el filtro por empleado, el rango de fechas puede ir incompleto o superar el año

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y
verificada por HTTP contra PostgreSQL real, conectada como `recuca_app`.** ·
**Trazabilidad:** CU-015 paso 4 y FA-01, CU-005 FE-02, DEC-100 ·
**Afecta a:** `recuca-seguridad/…/casodeuso/ConsultarBitacora.java`,
`EmpleadoControlador.historial` (solo Javadoc)

**Contexto.** DEC-100 dispuso que, cuando la consulta de la bitácora nombra a un
empleado, el rango deja de ser obligatorio: el volumen lo acota la persona
—índice `ix_auditoria_empleado`—, no el rango. Pero `exigirVentanaAcotada()` solo
liberaba el caso «ninguna de las dos fechas». Al leer el endpoint para CU-015 se
vio que:

- con **una sola** fecha, la consulta respondía 409 `RANGO_DE_FECHAS_OBLIGATORIO`;
- con las dos separadas **más de un año**, 409 `RANGO_DE_FECHAS_DEMASIADO_AMPLIO`.

Las dos respuestas contradicen el argumento de DEC-100: pedir «desde el
reingreso» o «los dos últimos años» de una persona es un **subconjunto** del
historial completo, que ya se permitía. Y el paso 4 de CU-015 («filtra por rango
de fechas») no exige ninguna de las dos restricciones.

**Decisión.** En `ConsultarBitacora`, si el filtro trae `empleadoId`, se acepta
cualquier combinación de `desde` y `hasta` —ninguna, una o las dos, de cualquier
longitud—. **Solo se sigue validando el orden**: un `hasta` anterior a `desde`
responde 409 `RANGO_DE_FECHAS_INVALIDO`, porque un rango invertido no es un
recorte sino un error de quien consulta. Sin filtro por empleado (CU-005
general) **nada cambia**: el rango sigue siendo obligatorio y con tope de un año.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Que la interfaz exija las dos fechas o ninguna (opción 4.a) | Dejaba en el backend una regla que contradice a DEC-100, y trasladaba al cliente la obligación de no pedir algo razonable. Descartada por decisión de Sofía (4.b) |
| Que la interfaz rellene la fecha que falta (p. ej. `hasta` = hoy) | Oculta la regla en vez de corregirla, y sigue chocando con el tope de un año |
| Quitar también el tope de un año a CU-005 general | Fuera de alcance, y ahí el tope sí protege: una consulta sin persona recorre toda la tabla |

**Consecuencias.** El historial de una persona se puede recortar libremente. La
validación de orden, que antes solo existía en la rama general, ahora es un
método único (`exigirOrden`) que usan las dos ramas.

**Verificación.** `HistorialComoAplicacionTest` (DEC-140): solo `desde` → 200;
solo `hasta` → 200; tramo 2020–2030 → 200; rango invertido → 409
`RANGO_DE_FECHAS_INVALIDO`. Las pruebas previas de CU-005 general
(`CicloDeVidaDeCuentaTest`, `HistorialYPerfilDeM02Test`) siguen en verde.

**Riesgo asumido.** Un tramo muy largo de una persona con muchísimos asientos
(p. ej. miles de inicios de sesión) devuelve muchas páginas. Lo acota la
paginación (tope de 200 por página en `Filtro`), no el rango.

---

## DEC-137 — En el historial, los id de cargo y de catálogo se muestran con su nombre actual, y así se advierte

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
verificada visualmente en el entorno de la sesión.** · **Trazabilidad:** CU-015
paso 3, RN-19, DEC-085 · **Afecta a:** `nucleo/historial.ts` (`valorLegible`,
`CATALOGO_DE_CLAVE`), `paginas/empleados/historial-empleado/`

**Contexto.** La bitácora guarda los campos de catálogo como su **identificador**:
una edición de cargo y turno queda como `{"cargo_id": "2", "turno_elemento_id": "55"}`.
Mostrarlos crudos («Cargo: 2 → 1») cumple la letra del paso 3 pero no sirve para
responder «quién cambió qué». La confirmación de CU-008 ya los muestra crudos;
es un precedente, no una decisión.

**Decisión.** Se traducen con los catálogos **tal como están hoy**
(`GET /cargos` y `GET /catalogos/{codigo}/valores`, los dos con activos e
inactivos, cacheados por sesión en `Empleados`). Solo se piden los catálogos que
los asientos en pantalla referencian. Mientras cargan se muestra «…»; un id que
ya no existe se muestra `#id`. Cuando la página contiene algún valor traducido,
una nota al pie advierte que es el **nombre actual** y que el registro guarda el
identificador, que no cambia.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Mostrar el id crudo (1.a) | Ilegible para quien audita |
| Guardar el nombre en el asiento al escribirlo (1.c) | Cambia la escritura de la auditoría en varios casos de uso y **no arregla los asientos ya existentes**; queda como mejora posible si algún día un renombre de catálogo resulta ser un caso real |

**Consecuencias.** Si un cargo o un valor de catálogo se renombra, el historial
muestra el nombre nuevo también para los cambios anteriores al renombre. La nota
al pie lo dice. El asiento de la modificación del catálogo (`CARGO_MODIFICADO`,
`TURNO_MODIFICADO`…) conserva el nombre anterior, pero no aparece en el
historial del empleado porque no lleva `empleado_id`.

**Riesgo asumido.** El descrito: un nombre actual puede no ser el de entonces.
Aceptado por Sofía con la advertencia visible.

---

## DEC-138 — «Usuario que ejecutó» se muestra por rol, cuenta de respaldo y origen del cambio, sin nombre

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida, con
pruebas unitarias sobre asientos reales.** · **Trazabilidad:** CU-015 paso 3,
RN-06, CU-014 criterio 3 · **Afecta a:** `nucleo/historial.ts` (`actorDe`)

**Contexto.** Cada asiento trae `cuentaAccesoId`, `rolActor`,
`conCuentaRespaldo` y `origenCambio`, **pero no el nombre** de quien actuó. No
existe en el frontend ninguna consulta de cuentas por id (CU-003/CU-130 no
tienen pantalla).

**Decisión.** La etiqueta se deriva de esos cuatro datos:

| Datos del asiento | Se muestra |
|---|---|
| `conCuentaRespaldo = true` | Administrador (cuenta de respaldo) |
| rol `ADMINISTRADOR`, origen `SISTEMA` | Sistema, por una acción del administrador |
| rol `ADMINISTRADOR` | Administrador |
| rol `EMPLEADO`, origen `EMPLEADO_BAJO_SOLICITUD` | El empleado, bajo solicitud |
| rol `EMPLEADO` | El empleado |
| sin rol | Sistema |

Por RN-06 hay un administrador, una cuenta de respaldo y una cuenta por
empleado, así que en el historial de una persona la etiqueta identifica a quién
actuó sin ambigüedad.

**Hallazgo que motivó la segunda fila.** Con datos reales se vio que el retiro
escribe `CUENTA_DESHABILITADA` con rol `ADMINISTRADOR`, origen `SISTEMA` y
`cuentaAccesoId` nulo: es la cascada automática de CU-004, no un acto manual.
Llamarlo «Administrador» a secas le atribuiría algo que no hizo a mano.

**Alternativa descartada.** Añadir el nombre de la cuenta en el backend (2.b):
cambia la consulta compartida con CU-005 y su contrato, para un dato que RN-06
ya vuelve innecesario. Descartada por decisión de Sofía.

**Riesgo asumido.** Si RN-06 cambiara algún día (varios administradores), esta
etiqueta dejaría de identificar a la persona. Entonces sí haría falta el nombre,
y habría que revisar esta decisión.

---

## DEC-139 — Presentación del historial: una lista por asiento, filtros al pulsar «Aplicar» y páginas de 100

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
verificada visualmente a 1366 px y a 390 px en el entorno aislado, y
revisada a mano por Sofía en su navegador contra su base local el 21 de
septiembre (escritorio y 390 px, sin defectos; ver el detalle de lo que sí y
lo que no cubrió en la actualización del contexto común).** ·
**Trazabilidad:** CU-015 pasos 3 y 4, FA-01, DEC-068, DEC-104, DEC-131 ·
**Afecta a:** `paginas/empleados/historial-empleado/`, `app.routes.ts`,
`ficha-empleado.html`

**Contexto.** Al leer datos reales (ver DEC-140) aparecieron tres cosas que la
especificación no anticipa: 1) las claves de `valorAnterior`/`valorNuevo`
dependen de la acción, y `jsonb` las **reordena** (por longitud); 2) el historial
de una persona trae también **los asientos de su cuenta y de su acceso** —inicios
de sesión, cambio de contraseña, accesos rechazados—, porque se escriben con su
`empleado_id`; 3) **cada consulta deja un asiento** `BITACORA_CONSULTADA`.

**Decisión.**

1. **Entrada** (paso 1): botón «Historial de cambios» en la ficha, **también en
   la de un retirado** (criterio 2: los cambios de periodos anteriores siguen
   consultables). Ruta `empleados/:id/historial`, solo administrador; lee el
   `:id` con `paramMap` (DEC-131).
2. **Un elemento por asiento**, no una tabla: la acción, la fecha y hora, quién
   (DEC-138), el motivo que escribió el servidor y la lista de cambios con el
   mismo patrón `.cambios` de la confirmación de CU-008. Una tabla ancha con un
   número variable de filas por asiento no cabe a 390 px (DEC-104).
3. **Todas las claves registradas se muestran.** Con etiqueta legible cuando
   existe —la de `ETIQUETAS_CAMPO_EMPLEADO` para los campos de la ficha y una
   tabla propia para las del alta, el retiro, el reingreso y las solicitudes—, y
   con el código tal cual cuando no, para que nada registrado se oculte. Se
   **ordenan para leerlas** (identidad, estado, vínculo, campos del Anexo D en
   su orden, datos de la operación), no en el orden de `jsonb`. Una clave que no
   estaba en el «antes» se muestra sin flecha: «— → 2» sugeriría un valor vacío
   registrado que no existió. El dato de salud enmascarado (DEC-085) se muestra
   como «valor no mostrado (dato de salud)».
4. **Marca de vínculo** (FA-01): «Vínculo n.º N» (y «· vigente» en el actual), a
   partir de `periodoVigente` y `periodosCerrados` de la ficha; «De la persona»
   para los asientos sin `periodoLaboralId`.
5. **Filtros** (paso 4): desde, hasta y tipo de cambio (un literal, agrupado en
   ficha y vínculo, solicitudes, cuenta de acceso y acceso al sistema). **Se
   aplican al pulsar «Aplicar», no al teclear**, a diferencia del listado de
   CU-016: aquí cada consulta queda auditada (DEC-068) y una por pulsación
   llenaría la bitácora de ruido. Las fechas se interpretan en la hora local; el
   `hasta` que se envía es el inicio del día siguiente, porque el backend lo
   trata como exclusivo. Un rango invertido se rechaza en el cliente sin
   gastar una consulta.
6. **Páginas de 100** (decisión 7, delegada al equipo). Mismo motivo que el
   punto 5: con 50, leer un historial largo deja el doble de asientos de
   consulta; 100 elementos se leen sin problema y el backend admite hasta 200.
7. **Sin resultados** (CU-005 FE-01): si hay filtros, se sugiere ampliarlos; si
   no, se dice que la persona no tiene registros.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Ocultar por omisión los asientos de acceso (inicios de sesión) | Sería un filtro inventado que la especificación no pide, y ocultaría parte de la auditoría. El filtro por tipo de cambio ya permite aislarlos o excluirlos de la vista |
| Agrupar los asientos por vínculo | El orden es cronológico descendente y los asientos de la persona (sin vínculo) quedarían fuera de cualquier grupo |
| Filtrar al teclear, como CU-016 | Ruido en la bitácora, ver punto 5 |

**Consecuencias.** En el historial de un administrador —que también es un
empleado con ficha— predominan sus propios inicios de sesión. Es exacto, y el
filtro permite quitarlos de la vista.

**Riesgo asumido.** Una clave nueva que un caso de uso futuro escriba aparecerá
con su código crudo hasta que se le añada etiqueta. Es visible, no silencioso.

---

## DEC-140 — CU-015 cierra con una prueba HTTP conectada como `recuca_app`, que además fija el contrato JSON

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y en
verde (8/8).** · **Trazabilidad:** DEC-133, DEC-135, DEC-065, DEC-068 ·
**Afecta a:** `recuca-arranque/src/test/.../integracion/HistorialComoAplicacionTest.java`

**Contexto.** CU-015 es «de lectura», pero **cada consulta escribe**: el asiento
`BITACORA_CONSULTADA`. Esa inserción corre con los privilegios de `recuca_app`.
Hasta ahora `HistorialYPerfilDeM02Test` invocaba el caso de uso directamente y
como `recuca_migracion`; **ninguna prueba pasaba por la ruta HTTP** del historial,
así que tampoco había nada que fijara la forma del JSON que la pantalla consume.

**Decisión.** Una clase nueva que extiende `BaseDeDatosDePruebasComoAplicacion`,
con servidor en puerto aleatorio y peticiones HTTP reales. El escenario recorre
alta, edición del administrador, solicitud del administrador atendida por el
empleado (CU-011 → CU-014), retiro y reingreso. Comprueba:

1. 200 y la forma exacta de `Pagina` (`asientos`, `total`, `pagina`,
   `tamanoPagina`) y de cada asiento (16 propiedades); `ocurridoEn` es texto
   ISO-8601; `valorAnterior`/`valorNuevo` son **texto** con JSON dentro.
2. Orden descendente, dos vínculos distintos (FA-01), los dos orígenes de
   edición (CU-014 criterio 3) y que ningún asiento es de otra persona.
3. La consulta inserta su `BITACORA_CONSULTADA` **como `recuca_app`**.
4. Las cuatro reglas de rango de DEC-136.
5. 404 para un empleado inexistente y 403 para un empleado.

La prueba **imprime la respuesta real** en su informe; de ahí salen, copiados tal
cual, los asientos de `nucleo/historial.spec.ts`.

**Hallazgos de la respuesta real** (que la pantalla ya contempla, DEC-139):

- `jsonb` reordena las claves.
- Aparecen `CUENTA_CREADA`, `CUENTA_DESHABILITADA` y `CUENTA_REHABILITADA`
  (sin valores, sin vínculo). Por lectura del código, también
  `SESION_INICIADA`, `AUTENTICACION_FALLIDA`, `CONTRASENA_MODIFICADA`,
  `RECUPERACION_*`, `CONTRASENA_RESTABLECIDA`, `CREDENCIAL_INICIAL_REEMITIDA` e
  `IDENTIFICADOR_CORREGIDO` llevan el `empleado_id` de la cuenta; y
  `ACCESO_NO_AUTORIZADO_RECHAZADO` lleva el de **quien intentó** el acceso, no el
  del recurso pedido. De estos, `SESION_INICIADA`, `CONTRASENA_MODIFICADA` y
  `ACCESO_NO_AUTORIZADO_RECHAZADO` se vieron también por HTTP en el entorno de
  la sesión, con un empleado de prueba creado por la API; los demás, solo por
  lectura del código.
- `CUENTA_DESHABILITADA` por retiro: rol `ADMINISTRADOR`, origen `SISTEMA`,
  `cuentaAccesoId` nulo (ver DEC-138).

**Alternativa descartada.** Ampliar `HistorialYPerfilDeM02Test`: corre como
`recuca_migracion` y sin HTTP, que son justo las dos cosas que había que cubrir.

**Consecuencias.** El criterio de DEC-133 queda cumplido para la única escritura
que CU-015 hace. La suite del backend pasa de 285 a 293 pruebas.

**Sobre el recuento de pruebas.** DEC-135 anotó «213» y dejó sin investigar la
diferencia con el «282» de sesiones anteriores. Se midió el 21 de septiembre
sobre `5991ad6`, sin cambios: **285** (núcleo compartido 4 · M01 26 · M02 67 ·
arranque 188), es decir, las 282 de antes más las 3 de DEC-135. El «213» no
coincide con ningún módulo ni con ninguna suma de módulos; lo más probable es que
fuera una lectura parcial de la salida de Maven. Se deja corregido aquí, no en
DEC-135, que no se reescribe.

**Riesgo asumido.** Ninguno nuevo.
