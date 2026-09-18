# Decisiones DEC-115 a DEC-121 (16 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular — armazón
de navegación por rol y CU-010 (mi ficha real). Cierre a mitad de camino del
bloque de solicitudes de actualización (CU-011 a CU-014, que quedan para la
siguiente tanda).

El número de partida (115) se tomó de `Indice_de_Decisiones`, que registraba 114
decisiones al empezar esta tanda.

**Por qué DEC-116 a DEC-121 documentan trabajo que en su mayoría no está
construido todavía.** Son el resultado del PASO 2c de esta tanda: un análisis de
diseño hecho por completo antes de escribir CU-011 a CU-014, que quedaron sin
construir porque la sesión se cerró primero (ver `Estado_M02_...` §7). Sin
registrarlas aquí, ese análisis solo viviría en una conversación y la siguiente
sesión tendría que re-derivarlo —o, peor, decidir distinto sin saber que ya
había una decisión tomada—. Cada una dice explícitamente si está construida o
si es el criterio acordado para construir a continuación.

---

### DEC-115 — El armazón de navegación se construye incremental, por las rutas que existen

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.**
**Trazabilidad:** DEC-103, DEC-104 · **Afecta a:** `compartido/armazon/`,
`app.routes.ts`, `paginas/inicio/inicio.ts`

**Contexto.** Hasta esta tanda, `App` era un `<router-outlet>` suelto: sin barra
lateral, sin encabezado, sin botón de cerrar sesión fuera de `/inicio`. DEC-104
describe una barra lateral de nueve entradas y una barra inferior de cinco, pero
esa navegación **nunca se construyó** — es diseño de Figma, no código. Construir
el armazón para el rol empleado (CU-010) exigía por tanto construir la primera
navegación real de toda la aplicación, no solo la mitad que faltaba.

**Decisión.** Un componente `Armazon` (`compartido/armazon/`) envuelve las rutas
autenticadas como padre en `app.routes.ts`. Las entradas de navegación son un
arreglo `{etiqueta, ruta}` que **hoy solo contiene las rutas que existen**: dos
para el administrador (Inicio, Empleados), una para el empleado (Mi ficha).
Ninguna entrada apunta a una pantalla que todavía no está construida, ni
deshabilitada ni marcada «próximamente». Añadir una entrada cuando exista la
pantalla siguiente es una línea en ese arreglo, no un rediseño.

Por debajo de 768 px, barra inferior con encabezado oscuro (DEC-104); por
encima, barra lateral (mismos tokens `--fondo-lateral`, `--ancho-lateral`,
`--alto-encabezado-movil`, `--alto-barra-inferior` que DEC-107 ya había
generado sin que nada los usara). La entrada activa se distingue por tres
señales a la vez —indicador de borde, color de fondo o de texto, y peso—, no
solo por color, tal como exige DEC-104.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Construir las catorce entradas completas de DEC-104 ahora | La mayoría (cargos, catálogos, bitácora, cuentas…) no tiene pantalla todavía; sería navegación hacia rutas inexistentes — el rediseño prematuro que esta tanda debía evitar |
| No construir armazón; cada pantalla sigue con su propio enlace de vuelta | El rol empleado quedaría sin ninguna forma de llegar a `/mi-ficha` tras iniciar sesión, y «cerrar sesión» seguiría existiendo solo en `/inicio` |

**Consecuencias.** `paginas/inicio/inicio.ts` perdió su botón local de cerrar
sesión: lo ofrece el armazón en toda pantalla autenticada, y mantener los dos
habría sido la misma acción con dos disparadores que sincronizar.

**Riesgo asumido.** La barra del administrador, con dos entradas, no se parece
todavía al diseño final de nueve. Es deliberado: se previene aquí para que
dentro de dos meses nadie la lea como un incumplimiento de DEC-104 en vez de
una etapa de ella.

---

### DEC-116 — RUTA_DE_CAMPO: el puente entre el código de metadatos (snake_case) y el control del formulario (camelCase), con guardia de exhaustividad

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** DEC-029, DEC-111, CU-014 paso 2 y FE-02 ·
**Afecta a:** `ficha-compartida/ficha-form.ts`, `ficha-form.spec.ts`

**Contexto.** CU-014 tiene que mostrar editables solo los campos que una
solicitud vigente habilita (paso 2) y el resto en modo consulta. El catálogo de
metadatos (DEC-029) identifica cada campo con un código plano en snake_case
(`estado_civil_elemento_id`), igual que `Empleado.comoCampos()` y
`ETIQUETAS_CAMPO_EMPLEADO`. `CamposDeLaFicha` y `construirGrupoDeFicha` usan en
cambio rutas anidadas en camelCase (`social.estadoCivilElementoId`). Algo tenía
que traducir entre los dos.

**Decisión.** Una tabla `RUTA_DE_CAMPO: Record<string, string>`, exportada desde
`ficha-form.ts`, con las 35 claves de `ETIQUETAS_CAMPO_EMPLEADO` — no solo las 23
habilitables por solicitud — para que una sola tabla sirva tanto a esta pregunta
como a la que ya resolvía `ETIQUETAS_CAMPO_EMPLEADO` en CU-008/CU-014 («qué
cambió»), sin mantener dos mapas que puedan divergir.

Se mantiene a mano, no se deriva. `ficha-form.spec.ts` la protege con dos
pruebas: que cubra cada clave de `ETIQUETAS_CAMPO_EMPLEADO` (nada queda fuera en
silencio) y que cada ruta exista de verdad en un `GrupoFicha` construido de
verdad (una ruta mal escrita falla aunque la clave esté presente).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Derivar la ruta del código por convención (quitar guiones bajos, capitalizar) | **Se comprobó que no es mecánico.** `contacto_emergencia_nombre` y `contacto_emergencia_telefono` se acortan a `contactoNombre`/`contactoTelefono` (sin «emergencia», porque ya están dentro de `medica`); `talla_superior`, `talla_inferior`, `talla_calzado` pierden el prefijo `talla_` (ya están dentro de `tallas`). Un algoritmo que asumiera una transformación regular habría fallado en estos cinco, en silencio, exactamente el tipo de fallo que este proyecto lleva evitando desde CU-007 |
| Guardar la ruta como un campo más del catálogo de metadatos del backend | Movería una decisión de la plantilla Angular al esquema de base de datos por una tabla que solo el frontend necesita; el backend no tiene por qué saber cómo Angular anida sus `FormGroup` |

**Consecuencias.** Un campo nuevo en el Anexo D que se declare habilitable y no
se añada a `RUTA_DE_CAMPO` hace fallar la prueba de exhaustividad de inmediato,
en vez de que CU-014 lo deje sin habilitar en silencio.

**Riesgo asumido.** Ninguno nuevo: es exactamente el riesgo que la guardia
existe para cerrar.

---

### DEC-117 — Un empleado puede tener varias solicitudes vigentes a la vez; el cliente las trata como lista, nunca como un caso único

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Parcialmente
construida** (la lista de solo lectura de `mi-ficha` ya la trata así; la
bandeja de CU-013 y la edición de CU-014 quedan para la siguiente tanda con este
mismo criterio) · **Trazabilidad:** DEC-098 · **Afecta a:** `paginas/mi-ficha/`,
y las pantallas de CU-013/CU-014 por construir

**Contexto.** DEC-098 rechaza una solicitud nueva solo si **comparte** algún
campo con otra vigente o pendiente del mismo empleado — no exige que los
conjuntos de campos sean idénticos. Un empleado con una solicitud vigente sobre
`celular` y otra sobre `eps, arl` es un estado válido del sistema: las dos se
crearon sin solaparse. Diseñar la interfaz para «la solicitud vigente» en
singular habría sido una suposición cómoda y equivocada.

**Decisión.** Toda pantalla que muestre solicitudes del empleado —«Mis
solicitudes» en `mi-ficha` (CU-010, ya construida) y, cuando se construyan, la
bandeja de CU-013 y la selección de CU-014 paso 1— las trata como una lista sin
límite de elementos vigentes o pendientes simultáneos, nunca como un valor
único.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Asumir una sola solicitud vigente por empleado y simplificar la interfaz | Es fácil de asumir por error —«una solicitud, un campo»— y DEC-098 explícitamente lo permite; construir sobre esa suposición habría exigido rehacer las cuatro pantallas cuando apareciera el primer caso real |

**Consecuencias.** CU-014 (cuando se construya) necesita dejar elegir, si hay más
de una solicitud vigente, cuál se va a atender — no puede asumir que solo existe
una.

**Riesgo asumido.** Ninguno: es la lectura correcta de una regla ya vigente en
el backend, no una ampliación de alcance.

---

### DEC-118 — CU-014 resuelve su solicitud filtrando en el cliente desde `GET /solicitudes/propias`; no existe, ni se crea, una ruta de servidor para que el empleado consulte una solicitud propia por id

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Criterio
acordado; pantalla por construir en la siguiente tanda.** ·
**Trazabilidad:** `SolicitudControlador.consultar` (`GET /api/solicitudes/{id}`,
`@PreAuthorize hasRole('ADMINISTRADOR')`), CU-014 paso 1 ·
**Afecta a:** la pantalla de CU-014 por construir

**Contexto.** Se comprobó contra el código, no se asumió: `GET
/api/solicitudes/{id}` exige rol administrador. No hay ningún endpoint por el
que un empleado consulte una solicitud propia concreta por identificador; lo
único que tiene es `GET /api/solicitudes/propias`, la lista completa de las
suyas.

**Decisión.** La ruta de CU-014 (`/mi-ficha/solicitudes/:id` o equivalente) se
resuelve pidiendo la lista de `propias()` y filtrando por `id` en el cliente,
en vez de sumar un endpoint nuevo al backend.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Añadir `GET /api/solicitudes/propias/{id}` al backend | El backend de M02 está cerrado y probado (282 pruebas); tocarlo desde una tanda de frontend para una comodidad menor no es una decisión de una sola pantalla, y la lista ya es barata de pedir entera |
| Pasar la solicitud completa por estado de navegación de Angular (`router.navigate` con `state`) | Se pierde al refrescar la página o al abrir el enlace directo (por ejemplo, desde una notificación cuando M14 exista); pedirla de nuevo es más robusto que depender de que la navegación anterior sobreviva |

**Consecuencias.** La pantalla de CU-014 depende de `Solicitudes.propias()`
—ya construido y verificado contra el backend real esta misma tanda— y no de un
método nuevo del servicio.

**Riesgo asumido.** Un empleado con muchas solicitudes históricas paga una
lista algo más grande de lo estrictamente necesario para ver una. Es
insignificante frente al costo de un endpoint nuevo por esa comodidad.

---

### DEC-119 — Un solo componente «elegir campos», compartido por CU-011 y CU-012, agrupado por las seis categorías reales del Anexo D

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Criterio
acordado; componente por construir en la siguiente tanda.** ·
**Trazabilidad:** `GET /api/solicitudes/campos-habilitables` (sin
`@PreAuthorize`), `GenerarSolicitudDeActualizacion.camposHabilitables()`,
`IniciarSolicitudDeActualizacion.camposSolicitables()` (los dos delegan en
`CamposHabilitables.disponibles()`) · **Afecta a:** las pantallas de CU-011 y
CU-012 por construir

**Contexto.** Se comprobó contra el código: los dos casos de uso piden
exactamente el mismo catálogo, por el mismo endpoint, sin distinguir quién
llama. La única diferencia entre CU-011 y CU-012 es quién decide y con qué
estado nace la solicitud (DEC del bloque 4, `SolicitudEnCurso`) — no qué campos
se ofrecen ni cómo se agrupan.

**Decisión.** Un componente presentacional de selección de campos, usado por
las dos pantallas, agrupado por `CampoHabilitable.grupo` — las seis categorías
reales del Anexo D (`IDENTIDAD`, `MEDICA_EMERGENCIA`, `LABORAL`, `SOCIAL`,
`INFORMACION_DE_VIDA`, `TALLAS`) — y no por la reagrupación visual «Seguridad
social» que usan `ficha-empleado` y `campos-de-ficha` por legibilidad
(`frontend/LEEME.md`, sección de trazabilidad). Mezclar los dos criterios de
agrupación en la misma aplicación confundiría cuál es el real.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Un componente por pantalla (CU-011 y CU-012 cada una con su propia lista) | Duplicaría la agrupación y el filtrado por catálogo; el día que cambie un campo habilitable, una de las dos copias podría no actualizarse |
| Agrupar por «Seguridad social» como en `campos-de-ficha`, para que se vea igual que el resto del formulario | Sería inventar una séptima categoría que no existe en el Anexo D ni en el catálogo de metadatos, en la única pantalla donde el código sí trae el grupo real (`CampoDto.grupo`) — la ocasión exacta de usarlo bien |

**Consecuencias.** Cuando se construya, vive presumiblemente en
`ficha-compartida/` o en `compartido/`, a decidir según si termina dependiendo
de algo específico de la ficha o no.

**Riesgo asumido.** Ninguno: es la aplicación directa del dato que el servidor
ya entrega para esto.

---

### DEC-120 — La acción de CU-011 vive en la ficha del empleado, condicionada a que esté activo y tenga cuenta de acceso

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Criterio
acordado; pantalla por construir en la siguiente tanda.** ·
**Trazabilidad:** CU-011 — «Precondiciones: el administrador tiene sesión
activa; el empleado está activo y tiene cuenta» · DEC-113 (mismo patrón para
retiro y reingreso) · **Afecta a:** `ficha-empleado.html`, la pantalla de
CU-011 por construir

**Contexto.** CU-011 paso 1 dice «el administrador abre la ficha del empleado y
selecciona solicitar actualización de datos» — el mismo patrón de entrada que
ya tienen «Registrar retiro» y «Registrar reingreso» (DEC-113). Sus
precondiciones, citadas arriba tal cual las escribe el caso de uso, son dos:
sesión del administrador (ya la exige la ruta) y que el empleado esté **activo
y tenga cuenta**.

**Decisión.** La acción «Solicitar actualización de datos» aparece en
`ficha-empleado.html` junto a «Editar ficha» y «Registrar retiro», visible solo
cuando `f.editable && f.cuentaDeAcceso !== null`. `f.editable` ya refleja
RN-04 (activo); `f.cuentaDeAcceso !== null` es lo único nuevo que esta acción
necesita comprobar, porque `GenerarSolicitudDeActualizacion` rechaza con
`EMPLEADO_SIN_CUENTA` a quien no la tenga — habilitar a alguien que no puede
entrar a corregir nada no serviría de nada.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Mostrar la acción siempre y dejar que el 409 `EMPLEADO_SIN_CUENTA` del servidor lo explique | El servidor ya lo rechazaría correctamente, pero es la misma lógica que DEC-109 aplica a la sesión restringida: una interfaz que ofrece un camino que siempre falla no es segura, es confusa |

**Consecuencias.** Ninguna comprobación nueva del lado del servidor: la que ya
existe (`EMPLEADO_SIN_CUENTA`) sigue siendo la autoridad; esto es presentación,
igual que DEC-109 lo es para la sesión restringida.

**Riesgo asumido.** Ninguno de fondo: si `GenerarSolicitudDeActualizacion`
cambiara sus precondiciones, hay un sitio que actualizar en el cliente, y el
costo de olvidarlo es cosmético, no una brecha (la autoridad real sigue en el
servidor).

---

### DEC-121 — «Mis solicitudes» no pinta acciones hacia pantallas que todavía no existen

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** DEC-112 (mismo criterio, aplicado a la carga de documentos
del retiro), DEC-115 (mismo criterio, aplicado a las entradas de navegación) ·
**Afecta a:** `paginas/mi-ficha/mi-ficha.html`

**Contexto.** CU-010 paso 3 dice que el empleado «puede iniciar una solicitud
de actualización (CU-012)», y CU-014 paso 1 dice que «abre la solicitud vigente
desde su perfil». Al construir la sección «Mis solicitudes» de `mi-ficha`
—read-only, con el historial que devuelve `GET /solicitudes/propias`— apareció
la tentación de anticipar esos botones («Solicitar actualización», «Atender»)
aunque CU-012 y CU-014 no tuvieran pantalla todavía.

**Decisión.** La sección muestra el historial completo (estado, campos,
motivo de rechazo si lo hay) sin ningún botón de acción. Se añade «Solicitar
actualización» cuando exista CU-012, y una acción por cada solicitud vigente
cuando exista CU-014 — no antes.

Es el mismo criterio que DEC-112 aplicó a los documentos del retiro (una nota de
lo pendiente, no un cargador que no lleva a ningún sitio) y que DEC-115 aplicó a
las entradas de navegación del armazón (ninguna hacia una ruta que no existe):
la interfaz no promete una acción que todavía no puede cumplir.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Botones deshabilitados con un texto «próximamente» | Es exactamente lo que DEC-115 ya descartó para la navegación, por la misma razón: hace más ruido visual que la ausencia lisa y llana, y envejece mal si «próximamente» dura meses |

**Consecuencias.** Ninguna: es el estado actual, ya construido y compilado.

**Riesgo asumido.** Ninguno.
