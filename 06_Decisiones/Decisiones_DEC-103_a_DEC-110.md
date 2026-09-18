# Decisiones DEC-103 a DEC-110 (14 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** saneamiento del registro de
decisiones y alta de las decisiones del frontend Angular

Esta tanda no introduce funcionalidad. Hace tres cosas que el registro
necesitaba:

1. **Resuelve un choque de numeración de cuatro decisiones.** Existían dos series
   paralelas que asignaron los números 097, 098, 099 y 100 de forma independiente.
2. **Renumera la serie de diseño** y reproduce sus decisiones con su número nuevo
   y su texto íntegro.
3. **Da de alta cuatro decisiones que se tomaron y se aplicaron, pero nunca se
   registraron**: una de diseño y tres del frontend Angular.

---

## 1. El choque de numeración: qué pasó y cómo se resuelve

A partir del 24 de agosto el proyecto avanzó en **dos frentes a la vez** —la
construcción del backend de M02 y el diseño del sistema visual en Figma— y cada
uno siguió numerando sus decisiones sin ver las del otro. El resultado son cuatro
números usados dos veces:

| Número | Serie de backend (M02) | Serie de diseño / frontend |
|---|---|---|
| **DEC-097** | Alcance de la práctica recortado a 8 módulos y 67 casos de uso · **26 ago** | El rol empleado se diseña para móvil · **3 sep** |
| **DEC-098** | Dos solicitudes en curso no pueden compartir un campo · **26 ago** | Por debajo de 768 px, barra inferior · **3 sep** |
| **DEC-099** | El asiento de CU-012 se escribe sin origen del cambio · **26 ago** | Los enlaces van sobre superficie blanca · **3 sep** |
| **DEC-100** | La consulta de la bitácora no exige rango si filtra por empleado · **26 ago** | Los tokens del frontend se generan desde Figma · **4 sep** |

**Resolución: la serie de backend conserva los números 097 a 102; la serie de
diseño se renumera a partir de 103.**

El criterio es doble y apunta en la misma dirección:

- **Antigüedad.** La serie de backend ocupó los números primero, el 26 de agosto.
- **Arraigo, que es lo determinante.** Las decisiones de backend están citadas
  desde el **código y las pruebas**, no solo desde documentos: DEC-097 gobierna
  qué módulos se construyen y está citada en el encabezado de
  `recuca-app/LEEME.md`; DEC-098 es la regla de CU-011 FE-01 que el caso de uso
  implementa; DEC-100 y DEC-101 describen el comportamiento probado de CU-015 y
  CU-019. Las de diseño están citadas desde documentos de estado, que se corrigen
  editando texto.

**Tabla de correspondencia. Toda referencia a la serie de diseño debe
actualizarse así:**

| Antes | Ahora | Decisión |
|---|---|---|
| DEC-097 (3 sep) | **DEC-103** | El rol empleado se diseña para móvil |
| DEC-098 (3 sep) | **DEC-104** | Barra inferior por debajo de 768 px |
| DEC-099 (3 sep) | **DEC-105** | Los enlaces van sobre superficie blanca |
| — (nueva) | **DEC-106** | Recálculo de las variantes «-texto» |
| DEC-100 (4 sep) | **DEC-107** | Los tokens se generan desde Figma |

**Documentos que deben corregir sus referencias** (ninguno de ellos afecta al
código):

- `Estado_del_diseno_Figma_v1.1` a `v1.7` — siete documentos
- `Fundaciones_recalculo_textos_de_color`
- `Arranque_del_frontend_Angular` — **ya corregido**
- `frontend/LEEME.md` — **ya corregido**

**Archivos que deben eliminarse por quedar sustituidos por este:**

- `06_Decisiones/Decisiones_DEC-097_a_DEC-099.md` (el `.md` del 3 de septiembre;
  **no** el `.docx` del 26 de agosto, que es la serie válida)
- `06_Decisiones/Decisiones_DEC-100.md`

**Por qué no se resolvió al revés.** Renumerar la serie de backend habría obligado
a tocar el LEEME del backend, los javadoc que citan DEC-098 como origen de la
regla de solicitudes duplicadas y la trazabilidad de DEC-101, que cita DEC-097.
Cambiar números citados desde el código es donde un error pasa inadvertido; es el
mismo criterio de prudencia que DEC-084 y DEC-092 aplicaron a la bitácora.

**Causa raíz, para que no vuelva a pasar.** El número de una decisión se tomaba
del último documento de la propia tanda, no de un registro único. Mientras hubo un
solo frente, funcionó. El índice `Indice_de_Decisiones` existe
para cerrar eso: **el número siguiente se toma de ahí, no del último extracto que
uno tenga abierto.**

---

## 2. Decisiones renumeradas

Las tres siguientes conservan su texto íntegro, su fecha original y su estado. Lo
único que cambia es el número.

### DEC-103 — El rol empleado se diseña para móvil, y el frontend es una sola aplicación responsive

**Estado:** Aceptada · **Fecha original:** 3 de septiembre de 2026 ·
**Renumerada desde DEC-097 el 14 de septiembre de 2026** ·
**Trazabilidad:** CU-010, CU-012, CU-014, CU-023, CU-027, RF-USR-03, DEC-041 ·
**Afecta a:** Inventario de pantallas v1.0, Sistema de diseño v1.0

**Contexto.** El inventario contó 41 pantallas sin distinguir dispositivo, y las
primeras trece se diseñaron a 1440 × 1024 dando por hecho que todo el sistema se
usa en computador. Vale para RRHH, que trabaja frente a un escritorio. No vale
para el empleado: un operario de planta o un auxiliar de bodega no tiene
computador asignado y consulta su ficha desde el celular.

**Decisión.** Las pantallas del rol empleado se diseñan para móvil (390 px de
referencia, verificadas a 360). El sistema es **una sola aplicación Angular
responsive**. Las pantallas de acceso —inicio de sesión, cambio obligatorio y
recuperación— tienen las dos versiones porque las usan los dos roles.

**Alternativa descartada.** Dos frontends separados. Da más libertad pero duplica
código, pruebas y despliegue, y el inventario ya había calculado que el frontend
no cabía en el cronograma con uno solo. El argumento de la libertad es débil: las
pantallas del empleado son las mismas tarjetas del administrador, más estrechas.

**Riesgo asumido.** Obliga a probar cada pantalla en dos anchos. La prueba a 360
px ya encontró un defecto que a 390 no se veía.

### DEC-104 — Por debajo de 768 px la navegación cambia de barra lateral a barra inferior

**Estado:** Aceptada · **Fecha original:** 3 de septiembre de 2026 ·
**Renumerada desde DEC-098 el 14 de septiembre de 2026** ·
**Trazabilidad:** DEC-103, RF-USR-03

Nueva colección de variables **Puntos de corte**: `corte/movil` 390,
`corte/tableta` 768, `corte/escritorio` 1440.

Por debajo de `corte/tableta`: la barra lateral de nueve entradas se sustituye por
una barra inferior de cinco —el máximo legible en 360 px—; aparece un encabezado
móvil de fondo oscuro que traslada la presencia de marca; y **las filas de dato se
apilan**, etiqueta encima y valor debajo, porque a 326 px de ancho útil la
disposición en dos columnas parte los valores por la mitad.

**Sobre los iconos.** La barra inferior lleva solo rótulos de texto. El sistema no
tiene juego de iconos e inventar cinco habría creado una dependencia sin dueño;
cuando exista, se añaden al componente sin tocar las pantallas. La entrada activa
se distingue por indicador, color y peso a la vez, no solo por color.

### DEC-105 — Los enlaces van sobre superficie blanca, no sobre el fondo de la aplicación

**Estado:** **Sustituida parcialmente por DEC-106** el 3 de septiembre de 2026 ·
**Fecha original:** 3 de septiembre de 2026 ·
**Renumerada desde DEC-099 el 14 de septiembre de 2026** ·
**Trazabilidad:** Sistema de diseño v1.0 §2, WCAG 2.1 AA

**Contexto.** Las cuatro variantes «-texto» se calcularon bajando la luminosidad
hasta **exactamente** 4.5:1 sobre blanco: el mínimo justo, sin margen. Sobre
`color/fondo/app` (#F6FAF9) caen a rojo 4.34, verde 4.36, azul 4.32 y amarillo
4.28. Ninguno llega. Lo detectó la auditoría de las pantallas móviles, donde el
enlace «¿Olvidó su contraseña?» quedaba sobre el fondo de la app.

**Decisión.** Los textos de color se usan solo sobre `color/fondo/superficie`. Los
formularios de acceso móviles se apoyan ahora sobre superficie blanca, que además
es la disposición habitual en móvil.

**Pendiente abierto en su momento.** Recalcular las cuatro variantes contra el
fondo más oscuro sobre el que puedan aparecer y actualizar la tabla de contrastes
de las fundaciones. **Ese pendiente se cerró el mismo día: ver DEC-106, que retira
la restricción impuesta aquí.**

---

## 3. Decisión de diseño que faltaba registrar

### DEC-106 — Las variantes «-texto» se recalculan contra el fondo más oscuro, y se retira la restricción de DEC-105

**Estado:** Aceptada · **Fecha de aplicación:** 3 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 · **Sustituye parcialmente a:** DEC-105 ·
**Trazabilidad:** Sistema de diseño v1.0 §2, WCAG 2.1 AA ·
**Documento fuente:** `Fundaciones_recalculo_textos_de_color`

**Contexto.** DEC-105 resolvió el problema de contraste **restringiendo dónde
pueden usarse** los textos de color. Esa restricción hay que recordarla en cada
pantalla, y ya se había incumplido una vez sin que nadie lo notara. El sistema
tiene además un tercer fondo claro que DEC-105 no había considerado:
`fondo/sutil` (#EDF3F1), el de las filas alternas, sobre el que los cuatro colores
caían a 4.28–4.07.

**Decisión.** Se rebaja cada color hasta 4.5:1 **sobre `fondo/sutil`**, el más
oscuro de los tres fondos claros, escalando los canales en espacio lineal, que
conserva el tono exacto.

| Token | Antes | Después | Blanco | fondo/app | fondo/sutil |
|---|---|---|---|---|---|
| `estado/rojo-texto` | #ED0000 | **#E00000** | 4.56 → 5.06 | 4.34 → 4.81 | 4.06 → 4.50 |
| `estado/verde-texto` | #13882D | **#11802A** | 4.58 → 5.07 | 4.35 → 4.82 | 4.07 → 4.51 |
| `estado/azul-texto` | #176EF8 | **#1567E9** | 4.54 → 5.06 | 4.32 → 4.81 | 4.04 → 4.51 |
| `estado/amarillo-texto` | #9D6E00 | **#936600** | 4.50 → 5.07 | 4.28 → 4.82 | 4.01 → 4.51 |

Los contrastes se verificaron **después** del redondeo a enteros de 8 bits, no
antes.

**Por qué corregir el color y no la regla.** Una restricción de uso depende de que
alguien la recuerde en cada pantalla nueva; un color que cumple en cualquier fondo
del sistema no depende de nadie. Es el mismo criterio que DEC-050 aplicó al
traslape de contratos: cuando la garantía puede estar en el artefacto en vez de en
la disciplina, se pone en el artefacto.

**Consecuencias.**

- Desaparece la regla «textos de color solo sobre superficie blanca» de DEC-105.
- `color/fondo/peligro` apunta a `estado/rojo-texto`, así que el botón destructivo
  pasa de #ED0000 a #E00000: el blanco encima sube de 4.56 a 5.06.
- La tabla del §2 del **Sistema de diseño v1.0** queda desactualizada en esos
  cuatro valores. El resto del documento sigue vigente.

### DEC-107 — Los tokens del frontend se generan desde Figma, no se escriben a mano

**Estado:** Aceptada · **Fecha original:** 4 de septiembre de 2026 ·
**Renumerada desde DEC-100 el 14 de septiembre de 2026** ·
**Trazabilidad:** Sistema de diseño v1.0 §6, DEC-103, DEC-041 ·
**Afecta a:** `frontend/recuca-web/src/estilos/_tokens.scss`

**Contexto.** El documento de fundaciones prometía que «cada variable de Figma
lleva ya su nombre CSS asociado» y que al construir el frontend «estas fundaciones
se traducen a un único archivo de custom properties». Al llegar el momento había
dos formas de cumplirlo: copiar los valores a mano una vez, o generarlos.

Copiar a mano parece más barato y lo es exactamente una vez. A partir de la
segunda, cada cambio de color obliga a acordarse de tocar dos sitios, y el día que
alguien no se acuerde el diseño y el código dejan de decir lo mismo sin que nadie
lo note. Ya ocurrió algo parecido dentro del propio Figma: tres notas escritas con
un token decorativo que nadie recordaba que no debía usarse.

**Decisión.** `_tokens.scss` se **genera leyendo las variables del archivo de
Figma**, resolviendo los alias hasta su primitiva. La cabecera del archivo lo
declara y prohíbe editarlo a mano.

Se generan las 78 variables de las seis colecciones: color, espaciado, radios,
tipografía y puntos de corte. Los puntos de corte salen además como variables de
Sass, porque una media query no puede leer `var()` — es una limitación de CSS, no
una decisión.

**Consecuencias.**

- Un cambio de color se hace en Figma y se vuelve a exportar. El código no es una
  copia que se desincroniza: es una salida.
- La regla «ningún componente declara un color literal» pasa a ser comprobable:
  basta buscar `#` en los `.scss` de componentes.
- Los nombres CSS coinciden con los del prototipo HTML de agosto (`--fondo-app`,
  `--texto-principal`, …), así que el prototipo y la aplicación hablan el mismo
  idioma.

**Riesgo asumido.** La exportación es hoy manual: alguien tiene que pedirla. No hay
nada que avise de que Figma cambió y el CSS no. Con un archivo de diseño estable y
una sola persona tocándolo, el riesgo es bajo; si el equipo crece, conviene
automatizarlo.

---

## 4. Decisiones del frontend que faltaba registrar

Las tres se tomaron y se aplicaron el 4 de septiembre al construir el núcleo de la
aplicación Angular. Estaban descritas en prosa dentro de
`Arranque_del_frontend_Angular`, sin número y sin trazabilidad, de modo que no
aparecían en ninguna búsqueda del registro.

### DEC-108 — El token de sesión vive solo en memoria, nunca en almacenamiento del navegador

**Estado:** Aceptada · **Fecha de aplicación:** 4 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-001, CU-002, DEC-059, DEC-085, Ley 1581 de 2012 ·
**Afecta a:** `frontend/recuca-web/src/app/nucleo/sesion.ts`, `autenticacion.ts`,
`interceptores.ts`

**Contexto.** Terminada la autenticación había que decidir dónde guarda el cliente
el token que acompaña a cada petición. La opción habitual —`localStorage`—
sobrevive a la recarga de la página y es la que casi cualquier tutorial propone.

El problema es que `localStorage` es legible por cualquier script que se ejecute en
el origen de la aplicación. Un solo XSS, o una dependencia comprometida, basta para
extraer el token y actuar como la persona que inició sesión. Y lo que hay al otro
lado de ese token no es un carrito de compras: la ficha del empleado contiene
hábitos de vida y salud, que DEC-085 ya trató como dato sensible al decidir que ni
siquiera se vuelcan en la bitácora, y que la Ley 1581 de 2012 clasifica como dato
sensible con deber reforzado de custodia.

**Decisión.** El token se guarda **únicamente en una variable del servicio de
sesión**, en memoria del proceso de la página. No se escribe en `localStorage`, ni
en `sessionStorage`, ni en cookie accesible por script.

**Consecuencias.**

- **Recargar la página cierra la sesión.** Es el precio, y es visible para el
  usuario.
- Un XSS sigue siendo grave —puede actuar dentro de la pestaña abierta— pero ya no
  permite **llevarse** la credencial para usarla después y desde otro sitio.
- Es coherente con DEC-059, que ya había decidido que el token fuera opaco y que su
  huella, no el token, viviera en la base: en los dos extremos, el token en claro
  existe en el menor número de sitios posible.
- El interceptor de token es el único punto que lee la variable, de modo que
  cambiar esta decisión más adelante toca un archivo, no toda la aplicación.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| `localStorage` | Legible por cualquier script inyectado. Es exactamente el riesgo que se quiere evitar |
| `sessionStorage` | Mismo problema de lectura por script; solo acorta la ventana de exposición |
| Cookie `HttpOnly` con refresco | Es la opción correcta a futuro y **no se descarta para producción**, pero exige trabajo en el backend (emisión, renovación, CSRF) que no estaba hecho y que no es del frontend decidir por su cuenta. Obligaría además a revisar DEC-081, que hoy justifica tener CSRF desactivado precisamente porque no hay cookie |

**Riesgo asumido.** La reautenticación tras cada recarga es fricción real para RRHH,
que trabaja sesiones largas. Si esa fricción resulta inaceptable en uso real, la
salida **no** es mover el token a `localStorage`, sino abordar la cookie `HttpOnly`
con refresco del cuadro anterior. Queda escrito aquí para que quien lo retome no
tome el atajo.

### DEC-109 — La sesión restringida se corta también en el cliente, no solo en el servidor

**Estado:** Aceptada · **Fecha de aplicación:** 4 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 ·
**Trazabilidad:** RN-20, CU-129, DEC-065 ·
**Afecta a:** `frontend/recuca-web/src/app/nucleo/guardas.ts`

**Contexto.** RN-20 obliga a que una sesión abierta con contraseña inicial o
restablecida solo pueda hacer una cosa: cambiar la contraseña. El backend ya lo hace
cumplir —el único endpoint que admite sesión restringida es
`POST /api/seguridad/contrasena`, y el resto responde con error—. La pregunta era si
el cliente debía duplicar esa comprobación o confiar en el servidor.

Duplicar una regla de negocio en el cliente suele ser mala idea: crea dos verdades
que se desincronizan. Pero aquí no se está duplicando la **autoridad**, sino
evitando un estado de interfaz roto. Una aplicación que pinta un menú de nueve
entradas y devuelve un error en las ocho que no son la contraseña no está siendo
segura: está siendo confusa.

**Decisión.** Se añade la guarda `exigeSesionPlena`, que corta la navegación a
cualquier ruta distinta del cambio de contraseña mientras la sesión esté
restringida.

**La guarda no es el control de seguridad.** El control sigue estando en el
servidor. La guarda es presentación: impide mostrar caminos que no llevan a ninguna
parte.

**Consecuencias.**

- Quien entra con contraseña inicial ve una sola pantalla, que es lo que CU-129
  describe.
- Al elevarse la sesión a plena tras el cambio (DEC-065), la guarda deja de cortar
  sin necesidad de volver a autenticarse.
- Existen tres guardas con responsabilidades separadas: sesión, sesión plena (esta)
  y rol. Ninguna sustituye a la autorización del backend.

**Riesgo asumido.** Si RN-20 cambiara, hay dos sitios que actualizar. Se acepta
porque el coste de olvidar el del cliente es cosmético —se ve un menú de más—, no
una brecha.

### DEC-110 — Los mensajes de error los redacta el servidor; el cliente no inventa uno más específico

**Estado:** Aceptada · **Fecha de aplicación:** 4 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-001 FE-01, CU-128 paso 3, DEC-072, RFC 9457, OWASP A07 ·
**Afecta a:** `frontend/recuca-web/src/app/nucleo/interceptores.ts`

**Contexto.** El backend devuelve sus errores como `ProblemDetail` (RFC 9457) y, en
el frente de autenticación, los devuelve **deliberadamente genéricos**: no distingue
«el correo no existe» de «la contraseña no coincide», porque esa distinción le
regala a quien tantea el sistema la mitad del trabajo —le confirma qué correos están
registrados—. Es la misma razón por la que DEC-072 descarta la solicitud de
recuperación en silencio en lugar de responder «demasiadas solicitudes».

La tentación del cliente es mejorar la experiencia adivinando: interpretar un 401 y
escribir «usuario o contraseña incorrectos», o peor, deducir cuál de los dos falló
por el contexto del formulario.

**Decisión.** El cliente **muestra el mensaje que llega en el `ProblemDetail`** y no
compone uno propio más específico. Solo cuando no hay respuesta del servidor —red
caída, backend apagado— el cliente pone un texto propio, porque ahí no hay ningún
mensaje que mostrar.

**Consecuencias.**

- La decisión de cuánto detalle revelar se toma en un sitio, el servidor, que es
  donde está el criterio de seguridad.
- Cambiar la redacción de un error no obliga a desplegar el frontend.
- Los mensajes son consistentes entre pantallas sin que nadie los sincronice.

**Riesgo asumido.** Un mensaje del servidor mal redactado llega intacto al usuario.
Es un riesgo de redacción, no de arquitectura, y se corrige donde nace.

---

## 5. Lo que esta tanda deliberadamente no registra

El 14 de septiembre se corrigió un fallo en el formulario de registro de empleado
(CU-007): el mapeo de la ficha asumía que todo campo de formulario llega como texto
y fallaba al recibir un valor numérico, dejando la pantalla muda porque la excepción
ocurría antes de la petición. **No se registra como decisión todavía**, porque una
decisión debe describir el criterio adoptado, y el criterio —dónde vive el contrato
de tipos entre plantilla y mapeo— depende de cómo se resolvió exactamente. Queda
como pregunta abierta.

**Resuelto el mismo 14 de septiembre, en la tanda siguiente: ver DEC-111**
(`Decisiones_DEC-111_a_DEC-114`). El criterio adoptado es que la plantilla
garantiza el tipo (ningún control de la ficha usa `type="number"`); el ayudante
de mapeo queda como segunda línea de defensa, no como la garantía principal.
