# Decisiones DEC-122 a DEC-126 (16 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular —
construcción de CU-011, CU-012 y CU-013 (solicitudes de actualización, RN-02).
CU-014 queda sin construir en esta tanda (ver «Lo que no se construyó»).

El número de partida (122) se tomó de `Indice_de_Decisiones`, que registraba 121
decisiones al empezar esta tanda.

**Relación con DEC-116 a DEC-121.** Esta tanda **construyó** el criterio que
aquellas dejaron acordado; no lo re-decidió. DEC-119 (selector compartido) y
DEC-120 (acción de CU-011 en la ficha) quedan construidas tal como se
escribieron. DEC-117 (las solicitudes como lista) queda construida también en la
bandeja de CU-013; le falta CU-014. DEC-121 se cumplió en su propio término:
«Solicitar actualización» se añadió a «Mis solicitudes» ahora que CU-012 existe,
y la acción de CU-014 sigue sin pintarse. Las decisiones de abajo son solo lo
que la construcción obligó a decidir y que DEC-116 a DEC-121 no cubrían.

---

### DEC-122 — El selector de campos vive en `compartido/`, y un grupo desconocido no se descarta

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** DEC-119 («vive presumiblemente en
`ficha-compartida/` o en `compartido/`, a decidir»), DEC-116 · **Afecta a:**
`compartido/selector-de-campos/`

**Contexto.** DEC-119 dejó abierta la ubicación del componente según si
terminaba dependiendo de algo de la ficha. Al construirlo, no depende: solo usa
`CampoHabilitable` de `nucleo/solicitudes.ts`. Además apareció una pregunta que
DEC-119 no respondía: qué hacer si el servidor envía un `grupo` que no es una de
las seis categorías conocidas.

**Decisión.**

1. `compartido/selector-de-campos/`, junto a `armazon/` y
   `dialogo-confirmacion/`. La lógica (agrupar, marcar/desmarcar) está en
   funciones puras en `agrupacion.ts`, probadas en `agrupacion.spec.ts`
   (10 pruebas, Vitest puro, sin TestBed); el componente es presentacional y
   expone la selección como `model`.
2. Un grupo que no está en `ORDEN_DE_GRUPOS` **se muestra al final con su código
   crudo como título**, en vez de descartarse.
3. La selección se ordena siempre por el orden del catálogo, no por el de los
   clics, para que la petición y el resumen coincidan con la pantalla.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| `ficha-compartida/` | Esa carpeta es del formulario de la ficha (crear, editar, reingresar). El selector no toca nada de él; ubicarlo ahí sugeriría un acoplamiento que no existe |
| Descartar los grupos desconocidos | Dejaría inseleccionables, en silencio, campos que el servidor sí declara habilitables — el mismo tipo de fallo que DEC-116 cierra para `RUTA_DE_CAMPO` |

**Riesgo asumido.** Un grupo nuevo se vería con un título técnico
(`NUEVO_GRUPO`) hasta que se añada a `ETIQUETAS_GRUPO_CAMPO`. Es visible, no
silencioso, y es un cambio de una línea.

---

### DEC-123 — CU-011 comprueba sus precondiciones también en su propia pantalla, y su FE-01 enlaza a la pantalla de CU-013

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** DEC-120, CU-011 FE-01 («informa y ofrece consultarla en lugar
de duplicarla»), DEC-098, `SolicitudControlador.consultar` (solo administrador) ·
**Afecta a:** `paginas/empleados/solicitar-actualizacion/`

**Contexto.** DEC-120 condiciona la acción en la ficha a
`f.editable && f.cuentaDeAcceso !== null`. Pero la ruta
(`/empleados/:id/solicitud-de-actualizacion`) se puede escribir a mano, y el
estado puede cambiar entre abrir la ficha y confirmar (otra sesión retira al
empleado).

**Decisión.**

1. La pantalla evalúa **la misma expresión** de DEC-120 al cargar, y si no se
   cumple muestra un panel que dice cuál de las dos falla (retirado, o sin
   cuenta con remisión a CU-003), sin formulario.
2. Si aun así el servidor responde `EMPLEADO_RETIRADO` o `EMPLEADO_SIN_CUENTA`,
   la pantalla **recarga la ficha** para que el panel refleje el estado real —el
   mismo patrón de CU-017 con `EMPLEADO_YA_RETIRADO`—.
3. FE-01 (`SOLICITUD_EN_CURSO`): se resaltan en el selector los
   `camposEnConflicto` (sin desmarcarlos: decide la persona) y se enlaza a
   `/solicitudes/{solicitudId}`, la pantalla de CU-013, que para una solicitud
   no pendiente se muestra en modo consulta. Esa es la forma concreta de
   «ofrecer consultarla».
4. La lectura del 409 está en una función pura, `conflictoDeSolicitud()`, en
   `nucleo/solicitudes.ts`, compartida con CU-012 y probada en
   `nucleo/solicitudes.spec.ts` (7 pruebas). Un conflicto sin `solicitudId`
   numérico se trata como error genérico: no se ofrece un enlace roto.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Confiar solo en que la ficha oculte la acción | Una dirección escrita a mano llevaría a un formulario que siempre falla — lo que DEC-109 y DEC-120 ya descartaron |
| Una pantalla de consulta aparte para el FE-01 | Duplicaría la de CU-013; la de CU-013 ya distingue pendiente (con acciones) de cualquier otro estado (solo consulta) |

**Riesgo asumido.** `accionSugerida` se conserva pero el cliente no la
interpreta: se desconocen sus valores posibles sin leer el backend (ver
«Preguntas respondidas», al final: el valor es uno solo,
`CONSULTAR_SOLICITUD`).

---

### DEC-124 — En CU-013 aprobar y rechazar pasan las dos por el diálogo propio; el motivo del rechazo se escribe dentro del diálogo; solo una solicitud pendiente muestra acciones

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** DEC-114 (que ya preveía «rechazar una solicitud» como uso del
diálogo), CU-013 pasos 2-4 y FE-01, CU-013 criterio 2 · **Afecta a:**
`paginas/solicitudes/resolver-solicitud/`

**Contexto.** CU-013 no exige una confirmación explícita. Pero aprobar habilita
al empleado sobre sus datos y no se deshace desde la interfaz, y rechazar exige
un motivo que queda conservado y visible al empleado.

**Decisión.**

1. **Las dos** acciones abren `DialogoConfirmacion`: «Aprobar» (variante normal)
   lista los campos que quedarán habilitados; «Rechazar» (variante peligro)
   contiene el campo del motivo, obligatorio y de hasta 500 caracteres
   (`motivo_resolucion varchar(500)`, Diccionario de datos v2.0).
2. Solo una solicitud `PENDIENTE_DE_APROBACION` muestra los botones. Cualquier
   otro estado —vigente desde CU-011, atendida, rechazada, cancelada por
   retiro— se muestra en modo consulta con una nota.
3. FE-01 (`SOLICITUD_NO_PENDIENTE`, incluida la cancelación por retiro mientras
   la pantalla estaba abierta): se muestra el mensaje del servidor y se recarga
   la solicitud, para que su estado real sustituya al que la pantalla creía.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Aprobar con un clic, sin diálogo | Una acción que no se deshace desde la interfaz, sin paso de confirmación, es fácil de disparar por error desde un móvil |
| Motivo del rechazo en la página, fuera del diálogo | Obligaría a mostrar un campo de rechazo en toda solicitud pendiente aunque se vaya a aprobar; dentro del diálogo aparece solo cuando hace falta |

**Riesgo asumido.** El diálogo de aprobación añade un clic a una operación
frecuente. Se acepta por la irreversibilidad desde la interfaz.

---

### DEC-125 — La bandeja de CU-013 resuelve el nombre del empleado con la ficha de cada empleado distinto, como un lujo que puede fallar

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** `Solicitud` / `SolicitudDto` (trae `empleadoId`, no el
nombre), DEC-118 (el backend de M02 está cerrado), el patrón de los nombres de
catálogo en `ficha-empleado` · **Afecta a:**
`paginas/solicitudes/bandeja-solicitudes/`,
`paginas/solicitudes/resolver-solicitud/`

**Contexto.** Una bandeja que dice «Empleado n.º 3» no sirve para decidir. El
contrato no trae el nombre.

**Decisión.** Para los `empleadoId` distintos de la bandeja se pide
`GET /api/empleados/{id}` (CU-009) una vez por empleado y se muestra
«apellidos, nombres» y el documento. Si una ficha falla, esa fila se muestra
igual con «Empleado n.º {id}». La pantalla de la solicitud hace lo mismo con uno
solo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Añadir el nombre a `SolicitudDto` en el backend | Es la solución correcta a largo plazo, pero toca un backend cerrado y probado desde una tanda de frontend — el mismo argumento de DEC-118 |
| Mostrar solo el id | Inservible para quien decide |

**Riesgo asumido.** N peticiones para N empleados distintos con pendientes. Con
pocas pendientes simultáneas es insignificante; **si la bandeja llegara a
decenas de empleados distintos, la corrección es enriquecer `SolicitudDto` en el
backend**, no optimizar el cliente.

---

### DEC-126 — El FE-01 de CU-012 remite a «Mis solicitudes», no a una solicitud concreta

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** CU-012 FE-01, DEC-118 · **Afecta a:**
`paginas/mi-ficha/solicitar-actualizacion-propia/`

**Contexto.** El 409 `SOLICITUD_EN_CURSO` trae `solicitudId`, pero el empleado
no tiene ninguna pantalla que muestre una solicitud por id: `GET
/solicitudes/{id}` es de administrador, y la de CU-014 (DEC-118) todavía no
existe y además solo aplica a las vigentes.

**Decisión.** Se resaltan los campos en conflicto, se dice el estado de la
solicitud existente y se ofrece «Ver mis solicitudes» (`/mi-ficha`), donde está
en el historial.

**Consecuencia.** Cuando exista CU-014, una solicitud en conflicto **vigente**
podría enlazarse directamente a su pantalla; una **pendiente** seguirá sin
pantalla propia para el empleado.

---

## Lo que se construyó

| Pieza | Dónde | Caso de uso |
|---|---|---|
| Selector de campos + funciones puras + 10 pruebas | `compartido/selector-de-campos/` | CU-011, CU-012 |
| `conflictoDeSolicitud()`, `codigoDeError()` + 7 pruebas | `nucleo/solicitudes.ts`, `nucleo/solicitudes.spec.ts` | CU-011, CU-012 |
| Generar solicitud (`/empleados/:id/solicitud-de-actualizacion`) | `paginas/empleados/solicitar-actualizacion/` | CU-011 |
| Acción «Solicitar actualización de datos» en la ficha | `ficha-empleado.html` | CU-011 (DEC-120) |
| Iniciar solicitud propia (`/mi-ficha/solicitar`) | `paginas/mi-ficha/solicitar-actualizacion-propia/` | CU-012 |
| Botón «Solicitar actualización» en «Mis solicitudes» | `mi-ficha.html`, `mi-ficha.ts`, `mi-ficha.scss` | CU-012 (DEC-121) |
| Bandeja (`/solicitudes`) y entrada «Solicitudes» del armazón | `paginas/solicitudes/bandeja-solicitudes/`, `armazon.ts` | CU-013 (DEC-115) |
| Revisar, aprobar, rechazar (`/solicitudes/:id`) | `paginas/solicitudes/resolver-solicitud/` | CU-013 |

`ng build` sin errores ni avisos; `ng test` **35 pruebas en 3 archivos** (las 18
de `ficha-form.spec.ts` + 17 nuevas).

## Cómo se verificó, y qué NO se verificó

- **Compilación y pruebas:** en un entorno en la nube con Node 24, sobre una
  copia de `recuca-web`, porque el shell del equipo de trabajo no pudo montar la
  carpeta ese día (actualización de Windows del 8 de septiembre). Antes de
  cambiar nada se reprodujo la línea base: build limpio y 18/18.
- **Visual, sí — pero contra un backend simulado.** Chromium sin interfaz, a
  1440 y 390 px, con las respuestas de `/api/**` interceptadas y datos
  ficticios con la forma de los tipos de `nucleo/`. Se recorrieron: la ficha con
  la acción nueva; CU-011 sin campos, con conflicto y con resultado; la bandeja;
  la solicitud; el rechazo sin motivo y con motivo; «Mi ficha»; CU-012 sin
  motivo y con resultado. Sin errores de consola salvo el 409 provocado a
  propósito. El conector de Chrome no se usó.
- **NO se verificó contra el backend real.** Los contratos de
  `nucleo/solicitudes.ts` no se releyeron contra `SolicitudControlador.java` en
  esta tanda: el archivo está demasiado anidado para leerlo desde la carpeta
  conectada. La prueba de extremo a extremo con el empleado ficticio (id 3)
  sigue pendiente.

## Lo que no se construyó

- **CU-014.** Bloqueado por un dato, no por diseño: el contrato de
  `PUT /api/empleados/mi-ficha` (cuerpo, respuesta, códigos 409) no está en
  ningún documento del proyecto ni en el frontend (`Empleados` no tiene el
  método), y no se leyó el backend. No se supuso.

## Defecto detectado, no corregido

- **El armazón no fija la barra inferior ni el encabezado móvil.** A 390 px, en
  «Mi ficha» (4003 px de alto con datos de prueba), al desplazarse la barra
  inferior y el encabezado desaparecen: `.armazon` usa `min-height: 100vh` y el
  documento entero se desplaza, así que la barra queda al final del contenido.
  Se comprobó con captura de la ventana, no solo leyendo el CSS. DEC-104
  describe una barra inferior de navegación, que por su función debe estar
  siempre a mano. No se corrigió aquí porque las pantallas usan
  `window.scrollTo` y fijar el armazón cambia quién se desplaza; merece su
  propia decisión.

## Preguntas que estaban abiertas — respondidas el 21 de septiembre de 2026

Las dos se respondieron leyendo el backend, no suponiendo; la primera además se
comprobó en vivo contra el backend local (cuenta de respaldo; la petición se rechazó y no creó ninguna solicitud).

1. **¿`campos-habilitables` ofrece el correo? No, a nadie, nunca.**
   `CamposHabilitables.disponibles()` devuelve `catalogo.habilitables()`, y ese
   catálogo sale de `empleados.campo_empleado.habilitable_por_solicitud`. La carga
   inicial (`V11`) declara `correo` con `habilitable_por_solicitud = false`, y el
   comentario de la columna en `V2` lo llama «falso de forma permanente» (RF-USR-01).
   En vivo, `GET /api/solicitudes/campos-habilitables` devolvió 24 campos, sin
   `correo` ni `identidad_numero`. Y el servidor **no confía en lo que la
   interfaz ofrece**: `exigirHabilitables` rechaza un `POST /api/solicitudes` que
   pida el correo a mano con **409 `CAMPO_NO_HABILITABLE`** («Estos campos no pueden
   habilitarse por solicitud: correo…»). La pregunta suponía una regla condicionada
   a «haber iniciado sesión»; el código es **más estricto que esa lectura literal
   de CU-011 paso 2**: el correo queda excluido siempre, con o sin primer ingreso.
   No es un hueco: antes del primer ingreso el administrador lo corrige por CU-008
   (FA-01, que propaga el cambio a la cuenta de acceso), y después de él es
   inmutable (DEC-017). Si algún día se quisiera que el empleado pudiera pedir
   corregir su correo antes de entrar, sería un cambio de backend y una decisión
   nueva, no algo que la pantalla pueda resolver.
2. **Valores posibles de `accionSugerida` en el 409 `SOLICITUD_EN_CURSO`: uno solo,
   `CONSULTAR_SOLICITUD`** (`ManejadorDeErrores.solicitudEnCurso`, línea 188). El
   otro 409 con esa propiedad, `EMPLEADO_EN_EL_HISTORICO`, usa
   `REGISTRAR_REINGRESO` (línea 165); es un error distinto y `SOLICITUD_EN_CURSO` no
   lo emite. Esto se leyó del código; **no se provocó el 409 en vivo** porque
   habría dejado una solicitud vigente sobre el empleado de prueba. Con un único
   valor, la decisión de DEC-123 de conservarla sin interpretarla se sostiene: no
   hay nada que interpretar todavía.
