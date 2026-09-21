# Decisiones DEC-142 a DEC-143 (21 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de CU-019 (descarga
del perfil sociodemográfico en Excel).

El número de partida (142) se tomó de `Indice_de_Decisiones`, que registraba 141
decisiones. Antes de escribir código se leyeron el endpoint, su caso de uso, la
especificación de CU-019, la captura 05 y el prototipo HTML del diseño, y se
reportaron cuatro ambigüedades; Sofía las decidió el 21 de septiembre, las cuatro
como se recomendó.

---

## DEC-142 — El diálogo de descarga propone «solo activos», muestra el conteo de cada alcance y envía los filtros del listado con los nombres que el servidor espera

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
verificada en parte — ver «Qué se comprobó y qué no».** ·
**Trazabilidad:** CU-019 (pasos 2 a 6, FA-01, FE-01), RF-EMP-09, RN-04, RN-07,
Ley 1581 de 2012, DEC-091, DEC-114, captura 05 del diseño ·
**Afecta a:** `listado-empleados/descargar-perfil.*` (nuevo), `listado-empleados.*`,
`nucleo/empleados.ts`, `nucleo/descargas.ts` (nuevo), `dialogo-confirmacion.*`

**Contexto.** El diseño se contradecía: la captura de Figma trae un selector
«Alcance del archivo: Solo empleados activos (248)» y el prototipo HTML, un
interruptor «Incluir también a los empleados retirados». Además el endpoint recibe
los filtros del listado **con otros nombres** (`cargo` y `turno`, no `cargoId` y
`turnoId`) y el token vive solo en memoria (DEC-108), de modo que un enlace directo
al endpoint no llevaría la sesión.

**Decisión.**

1. **Se sigue la captura de Figma**: un selector con dos opciones, cada una con su
   conteo («Solo empleados activos (N)», «Incluir empleados retirados (M)»). El
   conteo cumple el paso 2 de la especificación —el sistema propone y muestra el
   alcance— y son dos búsquedas de una fila (`buscar` con `tamano=1`); el listado no
   se audita (DEC-091), así que no ensucian la bitácora.
2. **El diálogo siempre arranca en «solo activos»**, aunque el listado esté
   mostrando retirados. El criterio de aceptación 3 dice que el alcance por defecto
   los excluye y el archivo lleva datos sensibles (etnia, discapacidad, salud):
   incluir a los retirados es un acto explícito de quien descarga.
3. **Los filtros vigentes del listado (búsqueda, cargo, área, turno, tipo de
   contrato) viajan a la exportación** con los nombres del servidor (`cargo`,
   `turno`). Enviar los del listado no daría error: el servidor los ignora y exporta
   a todos, con un archivo mayor que el que el administrador vio. Una función
   (`parametrosDePerfil`) y sus pruebas fijan los nombres; otra
   (`criteriosDeExportacion`) da al listado y a la exportación la misma limpieza de
   filtros para que no puedan discrepar.
4. **El archivo se pide con `HttpClient`** (que lleva `Authorization`) como `Blob` y
   se entrega al navegador con un enlace temporal; el nombre es el que el servidor
   puso en `Content-Disposition` (fecha y, si aplica, `-con-historico`), y se
   descarta si trae separadores de ruta.
5. **Con alcance vacío, «Descargar» se deshabilita** y el diálogo explica por qué;
   el servidor sigue siendo quien decide (FE-01, 409) y su mensaje se muestra si aun
   así llega.
6. **`DialogoConfirmacion` gana `confirmarDeshabilitado`**: deshabilita solo
   «Confirmar» sin bloquear «Cancelar», que con `deshabilitado` se bloqueaban juntos
   y habrían dejado al usuario sin salida mientras se calcula el alcance. Es aditivo:
   los usos existentes no cambian.

**Qué se comprobó y qué no (21 sep).**

| Comprobación | Resultado |
|---|---|
| `ng build` y `ng test` | Sin errores ni avisos; **92 pruebas** (67 previas + 25 nuevas: nombre del archivo, parámetros de la exportación, limpieza de filtros, lectura de errores binarios, etiquetas de alcance) |
| **API real contra la base local**, con la cuenta de respaldo autorizada por Sofía | 200 con `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`; nombre `perfil-sociodemografico-2026-09-21.xlsx`; es un `.xlsx` válido (zip con `workbook.xml` y dos hojas) con 3 filas de datos = el conteo del listado; con `incluirRetirados=true` el nombre lleva `-con-historico`; alcance vacío → 409 `SIN_EMPLEADOS_EN_EL_ALCANCE` con `application/problem+json`; **el asiento de auditoría existe** (`PERFIL_SOCIODEMOGRAFICO_DESCARGADO`, ADMINISTRADOR con cuenta de respaldo, con el alcance y sin los datos) |
| Nombres de parámetros | El asiento de la petición con `cargo=1` registra `cargo_id: 1`; el de `cargoId=1` **no** registra cargo: el servidor lo ignora, tal como se advertía |
| **Pantalla en Edge, a 1366 y 390 px, con la API simulada** (no datos ni credenciales reales) | El diálogo abre con el foco dentro, propone «solo activos (248)», permite elegir «incluir retirados (279)», descarga y avisa «Se descargó «…-con-historico.xlsx»», muestra el mensaje del servidor ante el 409, deshabilita «Descargar» con alcance vacío, y cierra con «Cancelar» y con Escape; sin errores de consola salvo los 409 provocados |

**Lo que NO está comprobado, y conviene saberlo.**

- **Que el archivo se abra bien en Excel y que los campos sean los del Anexo D**:
  nadie lo ha abierto todavía en un Excel. El contenido lo cubre
  `LibroDePerfilSociodemograficoTest` en el backend; aquí solo se comprobó que es un
  `.xlsx` estructuralmente válido con el número de filas esperado.
- **La pantalla contra datos reales en el navegador**: la revisión visual usó la API
  simulada. Sofía verifica la descarga real a mano.
- **Que el filtro por cargo distinga**: la base local tiene 3 empleados, todos del
  mismo cargo y ninguno retirado (`activos = conRetirados = 3`), así que ni el
  filtro por cargo ni la diferencia entre los dos alcances se ejercitaron con datos
  que los distingan. La evidencia de que `cargo` se respeta es el alcance
  registrado en la auditoría, no una diferencia de filas.
- **Un `Content-Disposition` de otro origen**: el frontend lee el nombre del
  archivo de esa cabecera. Hoy la API se sirve desde el mismo origen (`baseApi` vacío
  y el proxy de `ng serve`), donde todas las cabeceras son legibles. Si algún día la
  API vive en otro origen, hará falta `Access-Control-Expose-Headers:
  Content-Disposition`; sin eso el nombre caería al de reserva (`descarga.xlsx`).
- **No se añadió una prueba automatizada por HTTP como `recuca_app`** para este
  endpoint (DEC-133). La comprobación por API de arriba es manual y no repetible.
- **Efecto colateral de la verificación**: cada descarga y consulta hechas para
  comprobar dejaron su asiento en la bitácora de la base local (cuatro
  `PERFIL_SOCIODEMOGRAFICO_DESCARGADO` y las consultas de bitácora), como está
  previsto.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Interruptor «Incluir retirados» del prototipo HTML | No muestra cuántos empleados salen en cada caso; el paso 2 pide que el sistema proponga y muestre el alcance |
| El diálogo hereda «incluir retirados» del listado | Facilita bajar datos sensibles de retirados sin darse cuenta; contradice el espíritu del criterio 3 |
| Un enlace `<a href>` al endpoint | No lleva `Authorization`: el token está solo en memoria (DEC-108) |
| Enviar `cargoId` / `turnoId` como el listado | El servidor los ignora en silencio y exporta a todos |
| Reutilizar `deshabilitado` para «Confirmar» mientras se calcula el alcance | Bloquearía también «Cancelar» y dejaría al usuario sin salida si el conteo falla |

**Consecuencia.** El listado tiene un botón «Descargar perfil» y un aviso al
terminar. El diálogo hace dos consultas de conteo al abrirse. No hay cambios en el
backend.

**Riesgo asumido.** Los dos conteos y la descarga son consultas distintas: entre
abrir el diálogo y confirmar puede cambiar el número de empleados. El servidor
recalcula al descargar, y el asiento de auditoría registra los que realmente se
exportaron.

---

## DEC-143 — `interceptorDeErrores` lee los errores cuyo cuerpo llega como `Blob`

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y
verificada** (prueba unitaria del defecto y del arreglo, y 409 real leído en el
navegador con la API simulada). · **Trazabilidad:** DEC-110 (los mensajes de error
los pone el servidor), CU-019 FE-01 · **Afecta a:** `nucleo/interceptores.ts`,
`nucleo/interceptores.spec.ts` (nuevo)

**Contexto.** Una petición con `responseType: 'blob'` —la descarga de un archivo—
recibe también el cuerpo de un error como `Blob`. `ErrorDeApi` toma el cuerpo por
un `ProblemDetail` si es un objeto, y un `Blob` lo es: no encuentra `detail` ni
`title` y termina en «Ocurrió un error inesperado», con lo que FE-01 de CU-019
(«el sistema informa y no genera archivo») perdería el mensaje del servidor, que
es justo lo que DEC-110 manda mostrar.

**Decisión.** El interceptor lee el `Blob` de un error como texto y, si es JSON, lo
usa como cuerpo del error; si no lo es, o no se puede leer, el cuerpo queda vacío y
se cae al mensaje genérico por estado. Un error cuyo cuerpo no es un `Blob` pasa sin
tocarse, de modo que ninguna otra pantalla cambia de comportamiento. Una prueba
demuestra el defecto (sin el paso, el mensaje se pierde) y otras seis, el
arreglo y sus bordes.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Resolver el 409 solo dentro del servicio de descarga | El interceptor ya convirtió el error antes de que el servicio lo vea, con el mensaje equivocado; habría que evitar el interceptor con un camino aparte que duplica el manejo de errores |
| Pedir el archivo como `arraybuffer` | Es el mismo problema con otra forma: el cuerpo del error seguiría sin ser un objeto legible |

**Consecuencia.** Cualquier descarga futura (CU-020 y siguientes de M03) hereda el
mensaje del servidor.

**Riesgo asumido.** Un error binario que no sea JSON se muestra con el mensaje
genérico: es lo honesto cuando el servidor no dijo nada legible.
