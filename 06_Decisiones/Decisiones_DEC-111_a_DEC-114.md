# Decisiones DEC-111 a DEC-114 (14 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular de CU-017
(registrar retiro) y CU-127 (registrar reingreso)

El número de partida (111) se tomó de `Indice_de_Decisiones`,
no de ningún extracto anterior, conforme a la regla operativa que esa misma
tanda dejó escrita.

---

### DEC-111 — La plantilla garantiza el tipo de un control; el ayudante de mapeo es defensa en profundidad, no el contrato principal

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-007 (incidente del 14 sep 2026), `frontend/LEEME.md`
§«Pregunta abierta», `Indice_de_Decisiones`
§«Decisiones pendientes de tomar» ·
**Afecta a:** `ficha-compartida/ficha-form.ts`, `ficha-compartida/campos-de-ficha.html`
y todo formulario nuevo que construya sobre `construirGrupoDeFicha`.

**Contexto.** El 14 de septiembre, CU-007 falló con `TypeError: s.trim is not a
function` al registrar un empleado con «Ingresos adicionales» diligenciado. La
causa: `campos-de-ficha.html` usaba `<input type="number" formControlName="...">`
para `salarioBase`, `personasACargo` e `ingresosAdicionales`. Angular asigna a
ese selector su `NumberValueAccessor` propio, que en cuanto el usuario escribe
algo convierte el valor del control a `number` (o a `null`), **aunque
`construirGrupoDeFicha` lo haya sembrado como `string` y el tipo `ValorGrupoFicha`
declare `string`**. El helper `numOpc` de `ficha-form.ts` llamaba `.trim()`
directo sobre ese valor, y `.trim` no existe en `number`. La excepción ocurría
antes de la petición HTTP, así que la pantalla quedaba muda: sin error, sin
confirmación, sin red.

Ese mismo día se aplicó un parche (`String(s ?? '').trim()` en los tres
helpers de mapeo) que hace desaparecer el síntoma, pero el registro de
decisiones dejó explícitamente sin resolver el criterio de fondo: ¿deben los
ayudantes de mapeo tolerar cualquier tipo de entrada, o debe la plantilla
garantizar que el tipo declarado sea real? La pregunta importa porque quedan
formularios de un solo campo (retiro) y de la ficha completa (reingreso, que
reutiliza literalmente `campos-de-ficha.html`) por construir, y un criterio no
decidido se vuelve a decidir mal, campo por campo, cada vez.

**Decisión.** La garantía de tipo vive en la plantilla, no en el mapeo:

1. **Ningún control que alimente `ValorGrupoFicha` usa `type="number"`.**
   `salarioBase`, `personasACargo` e `ingresosAdicionales` pasan a
   `type="text" inputmode="numeric"` — el mismo patrón que ya usaba
   `numeroDocumento` en `crear-empleado.html` (texto + `Validators.pattern`, sin
   accesor especial). Con `type="text"`, Angular asigna el `DefaultValueAccessor`,
   que siempre deja el control como `string`: el tipo que `FormBuilder` declara
   vuelve a ser cierto en tiempo de ejecución, no solo en el compilador.
2. **Los helpers `t`/`opc`/`numOpc` de `ficha-form.ts` conservan la
   normalización `String(s ?? '')`.** No por ser la garantía principal, sino
   como segunda línea de defensa barata, para el día en que un control futuro
   se salga del patrón sin que nadie lo note de inmediato.
3. **`guardar()`/`confirmar()` de toda pantalla que construya la petición a
   partir del formulario envuelve esa construcción en `try/catch`.** Si algo
   lanza antes de la llamada HTTP —el propio mapeo, o cualquier otra cosa—, la
   pantalla no debe quedar muda: se registra el error en consola para
   diagnóstico y se muestra un mensaje en la interfaz con el mismo mecanismo
   (`errorEnvio` + `scrollTo`) que ya usan los errores del servidor, sin
   inventar un patrón nuevo. Aplicado en `crear-empleado.ts` (el 14 de
   septiembre, junto con el parche) y en `retirar-empleado.ts` y
   `reingresar-empleado.ts` (esta tanda).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Dejar el criterio en «helpers tolerantes al tipo» únicamente, sin tocar la plantilla | Esconde el síntoma sin cerrar la causa: un `numOpc` tolerante convertiría silenciosamente un valor inesperado (p. ej. `"[object Object]"` de un `[ngValue]` mal puesto) en lugar de fallar de forma audible. El tipo `string` seguiría siendo mentira en tiempo de ejecución. |
| Añadir comprobaciones de tipo en cada `guardar()` antes de mapear | Duplica en cada pantalla una comprobación que la plantilla puede volver innecesaria de raíz; con nueve formularios por construir, es la clase de duplicación que ya causó el incidente. |
| Usar `type="number"` y castear explícitamente con `Number()`/`String()` en cada punto de uso | Sigue permitiendo que el control real sea `number \| null` en tiempo de ejecución mientras el tipo declarado diga `string`: el agujero de tipos persiste, solo se tapa en más sitios. |

**Consecuencias.**

- `campos-de-ficha.html` cambia (`salarioBase`, `personasACargo`,
  `ingresosAdicionales`), y con ella todas las pantallas que la usan: crear,
  editar y, desde esta tanda, reingresar. Los validadores (`importeNoNegativo`,
  `enteroNoNegativo`) no cambian: ya normalizaban con `String(control.value ?? '')`.
- El comentario de `construirGrupoDeFicha` que decía «todos los controles son
  cadenas» —falso desde que existió el primer `type="number"`— vuelve a ser
  cierto, y lo dice explícitamente.
- Las nueve pantallas de formulario que faltan (solicitudes de actualización,
  cargos, catálogos, cuentas de acceso…) siguen el mismo criterio: si un campo
  necesita teclado numérico en móvil, es `type="text" inputmode="numeric"`, no
  `type="number"`.

**Riesgo asumido.** `type="text" inputmode="numeric"` no impide pegar texto no
numérico ni ofrece las flechas de incremento nativas de `type="number"`; la
validación de forma sigue dependiendo por completo de `importeNoNegativo` /
`enteroNoNegativo`. Es el mismo riesgo que `numeroDocumento` ya asumía desde
CU-007, ahora aplicado de forma consistente.

---

### DEC-112 — El retiro no ofrece carga de documentos: es un aviso de módulo pendiente, no un cargador de archivos

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-017 paso 2, CU-017 FA-01, `PeticionDeRetiro`
(`EmpleadoControlador.java`), CU-021 (M03, sin construir) ·
**Afecta a:** `paginas/empleados/retirar-empleado/`

**Contexto.** CU-017 paso 2 dice que el sistema «solicita fecha de retiro,
motivo […] y los documentos asociados», y el paso 3, que el administrador
«diligencia y adjunta lo que corresponda (carta, liquidación y demás)». M03
(gestión documental) no está construido, y se comprobó contra el código —no se
asumió— que `PeticionDeRetiro` (`EmpleadoControlador.java:667`) es
`(motivo, fechaDeRetiro, observaciones)`: no acepta ningún archivo. El propio
javadoc del endpoint lo declara a propósito: los documentos del paso 2 «son de
M03, y FA-01 permite expresamente registrar el retiro sin ellos […]. Cuando M03
exista se cargarán con CU-021 contra el vínculo ya cerrado».

No hay elección de diseño posible entre alternativas de cargador: no existe
ningún endpoint al que enviar un archivo. La única decisión real es cómo
declarar esa ausencia sin mentir sobre lo que el sistema hace.

**Decisión.** La pantalla de retiro:

1. Pide fecha, motivo y **observaciones** de texto libre — el único de los tres
   campos del paso 2 que `PeticionDeRetiro` persiste realmente, y que no
   pretende ser una carga de documentos.
2. Muestra una sección fija «Documentos del retiro», con el mismo tratamiento
   visual `tarjeta--pendiente` que ya usa `ficha-empleado` para M03/M04/M05/M09,
   explicando que la carta y la liquidación se cargan después con CU-021
   (pendiente de M03) y que no bloquean el retiro (FA-01).
3. En la confirmación (paso 9), muestra `cancelacionesPendientesDeConstruir`
   —que el backend ya devuelve (M03, M05, M14, M15)— con el mismo lenguaje: se
   nombran, no se omiten ni se dan por hechas.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Construir un cargador de archivos igualmente, guardándolos aparte hasta que M03 exista | No hay dónde guardarlos con las garantías del sistema (cifrado, auditoría, asociación al vínculo laboral correcto): sería inventar la mitad de M03 dentro de M02, con el riesgo de que esos archivos queden huérfanos cuando M03 llegue con su propio modelo. |
| No mencionar los documentos en absoluto | Es la lectura que DEC-017 ya rechazó en un caso análogo (la ausencia de cuenta): omitir un bloque se lee como «no aplica», no como «pendiente». La ficha del empleado ya evita ese error con sus secciones `tarjeta--pendiente`; el retiro sigue el mismo criterio. |

**Consecuencias.**

- Un administrador que retira a alguien sabe, en la misma pantalla, que la
  carta y la liquidación no se cargaron y por qué, sin que el sistema dé a
  entender que sí lo hizo.
- Cuando M03 exista, CU-021 se construye contra el vínculo ya cerrado
  (`periodoCerrado.id`, que `RespuestaDeRetiro.vinculoCerrado.id` ya expone):
  no hace falta ningún cambio en `PeticionDeRetiro` ni en esta pantalla para
  que la carga posterior funcione.

**Riesgo asumido.** Ninguno nuevo: es la misma limitación que CU-017 FA-01 ya
acepta por escrito («la documentación pendiente no bloquea el retiro»). Lo que
esta decisión fija es cómo se comunica en la interfaz, no una limitación
adicional.

---

### DEC-113 — El reingreso tiene dos puntos de entrada y una sola pantalla

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-127 pasos 1-2, CU-007 FA-02, `EMPLEADO_EN_EL_HISTORICO`
(`EmpleadoControlador.registrar`) ·
**Afecta a:** `paginas/empleados/ficha-empleado/`,
`paginas/empleados/crear-empleado/`, `paginas/empleados/reingresar-empleado/`,
`app.routes.ts`

**Contexto.** CU-127 paso 1 describe el reingreso empezando por una búsqueda de
cédula: «el administrador busca la cédula y el sistema detecta que corresponde
a un empleado retirado». En el frontend, esa búsqueda ya existía —parcialmente
resuelta— en `crear-empleado.ts`: el alta (CU-007) captura la cédula y, si el
backend responde 409 `EMPLEADO_EN_EL_HISTORICO` (FA-02 de CU-007), la pantalla
ya mostraba un panel `enElHistorico`, pero solo con un enlace de solo lectura a
la ficha del retirado, sin ofrecer el reingreso en sí.

Construir el reingreso solo ahí cubre el paso 1-2 de CU-127 al pie de la letra,
pero deja sin salida a un administrador que llega a un empleado retirado por
otra vía —la ficha (CU-009) que ya tenía abierta, o el listado con «Incluir
retirados» (CU-018)— y que tendría que volver a `/empleados/nuevo` y volver a
teclear la cédula para poder reingresarlo. Construirlo solo en la ficha, en
cambio, es más simple pero no corresponde al flujo que la especificación
describe en su paso 1.

**Decisión.** Una sola pantalla (`/empleados/:id/reingreso`,
`ReingresarEmpleado`), con dos puntos de entrada:

1. **Acción «Registrar reingreso» en la ficha del empleado** (CU-009), visible
   cuando `estado === 'RETIRADO'` — simétrica a «Registrar retiro», visible
   cuando `estado === 'ACTIVO'`.
2. **El panel `enElHistorico` de `crear-empleado.ts`** (CU-007 FA-02), que
   ahora ofrece «Registrar reingreso» como acción primaria hacia la misma ruta,
   y mantiene «Ver la ficha del retirado» como acción secundaria.

Ninguna lógica de negocio se duplica: las dos rutas de entrada son enlaces al
mismo componente, que resuelve todo contra `GET /api/empleados/{id}` y
`POST /api/empleados/{id}/reingreso`.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Solo desde la ficha del retirado | No cubre el flujo literal de CU-127 paso 1 (buscar la cédula en el alta); un administrador que solo conoce la cédula, sin haber abierto antes la ficha, no tendría por dónde entrar. |
| Solo desde CU-007 FA-02 | Dejaría sin salida a quien llega al retirado por CU-009 o CU-018 sin pasar por el alta — el caso, nada raro, de revisar la ficha histórica de alguien y decidir ahí mismo reingresarlo. |

**Consecuencias.**

- `app.routes.ts` gana `empleados/:id/reingreso`, después de
  `empleados/:id/editar` y antes de la ruta comodín.
- `crear-empleado.html` cambia el texto y el orden de los botones del panel
  `enElHistorico`: «Registrar reingreso» pasa a ser la acción primaria.
- Confirmado, de paso: el enumerado `MotivoRetiro` y `ETIQUETAS_MOTIVO_RETIRO`
  que ya existían en `nucleo/empleados.ts` coinciden exactamente con
  `MotivoDeRetiro` del backend (`RENUNCIA, DESPIDO, FIN_DE_CONTRATO,
  MUTUO_ACUERDO, OTRO`); no hizo falta tocarlos.

**Riesgo asumido.** Ninguno de fondo: es una decisión aditiva y reversible
(quitar una de las dos entradas no rompe la otra). El único costo es mantener
dos enlaces a la misma ruta sincronizados si esta cambiara de nombre.

---

### DEC-114 — El diálogo de confirmación es un componente propio; su superposición deriva de un token existente, no de un color nuevo

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-017 paso 4, DEC-107 (tokens generados desde Figma),
DEC-106 (`color/fondo/peligro`) ·
**Afecta a:** `compartido/dialogo-confirmacion/`

**Contexto.** CU-017 paso 4 exige una confirmación explícita después de
advertir qué procesos se van a cancelar — no es un simple «¿está seguro?»,
necesita contenido propio (la lista de lo que se cancela). El proyecto no tenía
ningún componente de diálogo hasta ahora, y la instrucción de esta tanda pedía
uno reutilizable, no `confirm()` del navegador, porque hará falta de nuevo
(desactivar un cargo, rechazar una solicitud…).

Al construirlo apareció un hueco real en el sistema de tokens: DEC-107 generó
78 variables de Figma en seis colecciones —color, espaciado, radios,
tipografía y puntos de corte—, y ninguna es un color de superposición
(«scrim») para oscurecer el fondo detrás de un modal. Escribir un hexadecimal
nuevo en el `.scss` del componente violaría la regla que DEC-107 dejó
comprobable: «ningún componente declara un color literal».

**Decisión.**

1. **Componente presentacional** `DialogoConfirmacion`
   (`compartido/dialogo-confirmacion/`), con `<ng-content>` para el cuerpo (así
   sirve tanto para la lista de CU-017 paso 4 como para un mensaje simple
   mañana), variante `normal`/`peligro` para el botón de confirmar
   (`color/fondo/peligro`, DEC-106), foco movido a la caja del diálogo al
   abrirse, y cierre por clic en el fondo o tecla Escape.
2. **La superposición se deriva de un token de color existente con
   transparencia**: `color-mix(in srgb, var(--texto-principal) 45%,
   transparent)`, en vez de un hexadecimal nuevo. Sigue sin declarar un color
   literal — compone uno ya generado por Figma — y queda documentado en el
   propio archivo que es un sustituto mientras no exista un token de
   superposición real.
3. **El `z-index` se fija localmente** (1000, sin token): no es una de las 78
   variables de DEC-107 —es mecánica de apilado, no una decisión de diseño— y
   hoy no hay ningún otro elemento en la aplicación que lo use.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Escribir un hexadecimal con opacidad directamente (`rgba(5, 18, 13, 0.45)`) | Es exactamente el color literal que DEC-107 prohíbe; además duplicaría a mano un valor (`--texto-principal`) que ya existe como token. |
| Esperar a que Figma defina un token de superposición antes de construir el diálogo | Bloquea CU-017 paso 4, que sí es parte del encargo de esta tanda, por un token que nadie ha pedido todavía en el sistema de diseño. |
| Usar `<dialog>` nativo del navegador con su backdrop por defecto | El `::backdrop` de `<dialog>` no es un pseudo-elemento que los tokens de Recuca puedan alcanzar de forma consistente entre navegadores, y su estilo por defecto varía; un `<div>` con superposición propia da control total con los tokens existentes. |

**Consecuencias.**

- Primer componente de la aplicación fuera de `paginas/`: nace
  `src/app/compartido/`, para lo que se reutilice entre pantallas y no
  pertenezca a un caso de uso concreto.
- Queda un pendiente explícito para el sistema de diseño: un token de
  superposición propio, para cuando el archivo de Figma lo defina — momento en
  el que `color-mix(...)` se reemplaza por `var(--fondo-superposicion)` sin
  tocar la lógica del componente.

**Riesgo asumido.** `color-mix()` tiene soporte amplio en navegadores modernos
(Chrome/Edge/Firefox/Safari recientes); no se evaluó compatibilidad con
navegadores antiguos porque el proyecto no ha fijado una matriz de soporte que
los incluya.
