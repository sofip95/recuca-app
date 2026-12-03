# Decisiones DEC-127 a DEC-131 (18 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular — CU-014
(actualizar los datos propios habilitados por solicitud). **Con esto el ciclo
de solicitudes de actualización, CU-011 a CU-014, queda cerrado en el cliente.**

> **Corrección del 18 de septiembre, segunda tanda.** «Cerrado en el cliente»
> era exacto y a la vez engañoso: era cierto del código Angular y falso del
> sistema completo. `POST /aprobacion`, `POST /rechazo` (CU-013) y
> `PUT /mi-ficha` con cambios reales (CU-014) nunca se habían ejercido contra
> una base con los privilegios que `recuca_app` tiene en producción —esta tanda
> los verificó con `/api/**` interceptado, no con el servidor real—. Al
> ejercerlos de verdad, los tres fallaban con `500 permission denied for table
> solicitud_campo`: un defecto real en `SolicitudAdaptador.guardar()`, no del
> modelo de privilegios. Corregido y verificado en `Decisiones_DEC-132_a_DEC-134`
> (DEC-132). Quien lea «cerrado en el cliente» aquí debe leer también esa nota:
> el sistema completo se cerró el 18 de septiembre, en la tanda siguiente a
> esta, no en esta.

**Nota sobre la numeración y sobre dónde estaba el archivo anterior.** Esta
tanda arranca en 127 porque `Indice_de_Decisiones` registra 126 decisiones.
`Decisiones_DEC-122_a_DEC-126` **no se había perdido: estaba guardado en
`07_Construcción/recuca-app/frontend/recuca-web/Claude outputs/` en vez de en
`06_Decisiones/`**, que es donde el índice lo referencia y donde están sus ocho
hermanos. Se copió a su sitio el 18 de septiembre; la copia de «Claude outputs»
quedó como duplicado y puede borrarse.

De sus tres cuestiones abiertas, **la tercera se cierra hoy en DEC-130** —cómo
fijar la barra inferior a 390 px—. Las otras dos siguen abiertas: si
`campos-habilitables` ofrece el correo a un empleado que ya inició sesión
(CU-011 paso 2) y los valores posibles de `accionSugerida` en el 409
`SOLICITUD_EN_CURSO`.

**Tres de estas cinco decisiones corrigen defectos, no diseñan cosas nuevas.**
Dos de ellos estaban en el código desde antes de esta tanda (DEC-127, DEC-131) y
el tercero lo introdujo esta misma tanda al arreglar otra cosa (DEC-130). Los
tres comparten la forma: **compilaban, no lanzaban ningún error y no hacían lo
que el comentario de al lado decía.** Es la misma familia del incidente de
CU-007 del 14 de septiembre, y los tres se encontraron mirando la pantalla
renderizada, no leyendo el código.

---

### DEC-127 — Las pantallas del rol empleado leen `seleccionables`, nunca `valores`

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida;
corrige un defecto de CU-010 en producción.** · **Trazabilidad:**
`CatalogoControlador.listarValores` / `.seleccionables`,
`CargoControlador.listar` / `.seleccionables`, CU-010, CU-014, RN-09 ·
**Afecta a:** `nucleo/empleados.ts`, `paginas/mi-ficha/`

**Contexto.** Se comprobó contra el código del backend, no se asumió:

| Endpoint | Rol | Incluye desactivados |
|---|---|---|
| `GET /api/empleados/catalogos/{codigo}/valores` | **Solo administrador** | Sí |
| `GET /api/empleados/catalogos/{codigo}/seleccionables` | Cualquier sesión | No |
| `GET /api/empleados/cargos` | **Solo administrador** | Sí |
| `GET /api/empleados/cargos/seleccionables` | Cualquier sesión | No |

Los dos `seleccionables` lo dicen en su propio Javadoc —«Sin restricción de
rol»—, igual que `campos-habilitables`.

**El defecto.** `mi-ficha` (CU-010) llamaba a `valoresDeCatalogo()`, que es la
vía de administrador. A un empleado le responde **403**, el
`error: () => undefined` que protege la resolución de nombres se lo tragaba, y
los nueve campos de catálogo de su propia ficha se le mostraban como `#3` en
lugar de «Soltero». Estuvo así desde que la pantalla se construyó.

*Por qué no lo detectó la verificación contra el backend real del 16 de
septiembre.* Esa verificación cubrió `GET /mi-ficha` y `GET /solicitudes/propias`
—que son los contratos que la pantalla necesitaba— y comprobó que
`GET /api/empleados` respondiera 403 al empleado. No cubrió las peticiones
**secundarias** de la pantalla, precisamente las que están escritas para fallar
en silencio. Un 403 esperado y un 403 inesperado se ven igual cuando el manejador
de error es `undefined`.

**Decisión.** `Empleados` expone `seleccionablesDeCatalogo(codigo)` y
`cargosSeleccionables()`, cacheadas por sesión, y **las pantallas del rol
empleado usan esas**. `valoresDeCatalogo()` y `cargosTodos()` se quedan para las
pantallas de administrador, que son las únicas que pueden llamarlas.

**Contrapartida asumida, y es real.** `seleccionables` no trae los valores
desactivados, y desactivar un valor no lo quita a quien lo tiene asignado
(CU-132 FA-01, RN-19). Un empleado cuyo valor ya se retiró del catálogo sigue
viendo `#id` en ese campo concreto. Es el techo de lo que su rol puede leer —no
existe endpoint abierto que incluya los desactivados— y es preferible a que los
nueve se muestren como `#id`. Abrir `/valores` al empleado sería lo contrario de
RN-09: le daría el catálogo completo del sistema para resolver un nombre suyo.

**Consecuencia.** Cualquier pantalla nueva del rol empleado que resuelva un id
de catálogo tiene que usar estos dos métodos. El Javadoc de los cuatro lo dice
en los cuatro sitios, porque el nombre no lo delata.

---

### DEC-128 — CU-014 conserva el valor actual de un `<select>` que `seleccionables` no trae

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** DEC-127, CU-132 FA-01, RN-19, CU-014 FE-02 ·
**Afecta a:** `paginas/mi-ficha/atender-solicitud/`

**Contexto.** Cinco de los 23 campos habilitables por solicitud son `<select>`
de catálogo: estado civil, tipo de vivienda, medio de transporte, nivel Sisbén y
nivel de escolaridad. Y por DEC-127, el empleado solo puede poblarlos con
`seleccionables`, que excluye los desactivados.

**El fallo que esto evita, y que no es hipotético.** Un `<select>` de Angular
cuyo valor no figura entre sus opciones deja el control en `null`. Como el cuerpo
de `PUT /mi-ficha` lleva la **ficha entera** —el servidor calcula el
diferencial—, ese `null` viajaría, el servidor lo leería como un cambio y
respondería `CAMPO_NO_HABILITADO` (FE-02) **sobre un campo que el empleado tiene
en modo consulta y nunca tocó**. El empleado vería su actualización rechazada
por un campo que no puede ni editar, y el intento quedaría auditado como
violación de RN-02.

**Decisión.** `conservandoElValorActual(opciones, actual, crear)` añade el valor
de la ficha a las opciones cuando no está entre ellas. Al final de la lista y sin
reordenar: el orden que trae el catálogo es el suyo (`orden`), y un valor
retirado no pertenece a esa secuencia. El nombre no se puede resolver —haría
falta `/valores`— así que se muestra el identificador; en la pantalla se lee
«#42 (desactivado)».

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Enviar solo los campos habilitados | Es el cuerpo parcial que el backend rechaza por diseño: obligaría al servidor a distinguir «no lo toques» de «déjalo vacío» en cada campo ausente, la ambigüedad de `PATCH` que CU-008 ya descartó |
| Dejar que el servidor rechace y explicarlo | El mensaje hablaría de un campo que el empleado no puede editar. Un error correcto e inservible |
| Añadir una opción vacía al `<select>` | Cambia el valor guardado por «ninguno» en cuanto alguien pulsa guardar. Perder el dato callando es peor que mostrar un `#42` |

**Consecuencia.** El mismo problema existe en potencia en cualquier pantalla del
rol empleado que edite un `<select>` de catálogo. Hoy solo hay una.

---

### DEC-129 — CU-014 presenta la ficha entera; los campos en consulta son controles deshabilitados, no marcado distinto

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** CU-014 paso 2, FE-02, RN-02, DEC-116, DEC-117 ·
**Afecta a:** `ficha-compartida/ficha-form.ts`, `estilos/_base.scss`,
`paginas/mi-ficha/atender-solicitud/`

**Contexto.** CU-014 paso 2 dice «el sistema presenta **solo** los campos
habilitados; el resto permanece en modo consulta». Y el cuerpo del endpoint lleva
la ficha completa.

**Decisión.** La pantalla reutiliza `CamposDeLaFicha` —el mismo Anexo D de CU-007
y CU-008, sin una segunda maquetación que mantener— y
`habilitarSoloLosCampos(grupo, codigos)` (en `ficha-form.ts`, junto a
`RUTA_DE_CAMPO`) **deshabilita todo y luego habilita lo permitido**.

*El orden importa y no es simetría.* Deshabilitar-todo-y-habilitar deja el
conjunto por omisión en «nada editable», que es literalmente RN-02, y un campo
nuevo del Anexo D nace en consulta. El orden inverso daría el mismo resultado hoy
y el contrario el día que `RUTA_DE_CAMPO` se quede corta.

*Por qué controles deshabilitados y no solo estilo.* Porque `getRawValue()` sí
incluye los deshabilitados: presentar el resto en consulta y enviarlo intacto son
la misma cosa vista de dos lados. Un campo marcado como «no editable» por CSS
seguiría siendo editable con el teclado, y uno omitido del formulario no viajaría
en el cuerpo. Añadido: un control deshabilitado no entra en la validación, así
que un obligatorio que el empleado no puede tocar no le bloquea el guardado —sin
eso, un dato heredado incompleto lo dejaría sin poder usar su solicitud nunca—.

*Las tres señales del campo habilitado.* Borde de marca, etiqueta en negrita y el
texto «· habilitado», las tres a la vez. Es el criterio que DEC-104 impone al
indicador de navegación activa, aplicado aquí por la misma razón: hay 35 campos
y quien no distinga el verde del gris tiene que poder ver cuál puede tocar. Las
reglas viven en `_base.scss` bajo `.ficha--por-solicitud` y se cuelgan de
`:disabled` / `:enabled`, que es donde el estado ya está: así
`campos-de-ficha.html` no gana 35 enlaces de clase para una sola pantalla, y no
hay un segundo sitio donde la habilitación pueda desincronizarse del formulario,
que es la autoridad. Viven en `_base.scss` y no en el SCSS de la pantalla por la
encapsulación de estilos de Angular: los campos los pinta un componente hijo, y
desde el padre no se alcanzan sin `::ng-deep`, que está en desuso.

**Lo que esto NO es.** No es la garantía de FE-02. El cuerpo puede construirse a
mano y el servidor lo sabe: `ActualizarDatosPropios` calcula el diferencial real,
rechaza la petición entera y audita el intento. Esto es comodidad, igual que
DEC-109 lo es para la sesión restringida.

**Consecuencia.** Un código habilitado que `RUTA_DE_CAMPO` no traduzca **se
nombra en la pantalla**, no se descarta: la guardia de exhaustividad de
DEC-116 existe para que la lista esté siempre vacía, pero si en ejecución no lo
estuviera, el empleado vería un campo habilitado que no puede tocar y nadie
sabría por qué.

---

### DEC-130 — El armazón tiene altura definida y el desplazamiento vive en el contenido; `subirAlPrincipio()` sustituye a `window.scrollTo`

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida;
cierra el defecto abierto el 16 de septiembre.** · **Trazabilidad:** DEC-104,
DEC-115 · **Afecta a:** `compartido/armazon/armazon.scss`,
`compartido/armazon/desplazamiento.ts`, y las siete pantallas con formulario

**El defecto.** A 390 px el encabezado y la barra inferior se iban con el
desplazamiento en vez de quedar fijos, contra DEC-104. Quedó anotado el 16 de
septiembre como cuestión abierta.

**La causa no estaba en la barra.** Estaba en `.armazon { min-height: 100vh }`.
Con `min-height`, un contenido más alto que la ventana **hace crecer al
contenedor**, de modo que `.armazon__contenido` nunca desborda —su
`overflow-y: auto` no tenía nada que recortar— y lo que se desplaza es la página
entera, encabezado y barra incluidos. La barra estaba bien; el contenedor no le
daba ocasión de quedarse quieta.

**Decisión.** `height: 100vh; height: 100dvh; overflow: hidden`. Con altura
definida, el único desplazamiento es el interior del contenido, que es lo que el
diseño describe. `100dvh` después de `100vh` porque en un navegador móvil
`100vh` cuenta el área que ocupa la barra de direcciones y la barra inferior
queda por debajo del borde visible —el mismo síntoma por otra vía—; `100vh`
queda como respaldo. La barra lateral gana `overflow-y: auto` para el día que
tenga las nueve entradas de DEC-104 en lugar de dos.

**El efecto colateral, que es la mitad interesante de esta decisión.** Arreglar
esto **rompió otra cosa en el mismo movimiento**: siete pantallas llamaban a
`window.scrollTo({ top: 0 })` después de guardar, para que el aviso de resultado
o de error quedara a la vista. Con la página ya sin desplazamiento, esas
llamadas **dejaron de hacer nada**. Seguían compilando, no lanzaban ningún
error, y el usuario se quedaba mirando la mitad del formulario sin saber si su
cambio se aplicó o falló. Se vio en la captura de la confirmación de CU-014, no
leyendo el código.

Se resuelve con `subirAlPrincipio()` (`compartido/armazon/desplazamiento.ts`),
que desplaza el contenedor real y **cae a `window` como respaldo**: las tres
pantallas de acceso viven fuera del armazón a propósito (DEC-115), así que ahí no
existe `.armazon__contenido` y la página sí se desplaza. Las siete pantallas
—CU-007, CU-008, CU-017, CU-127, CU-011, CU-012, CU-013— más CU-014 la usan.

**Lo que hay que recordar de aquí.** El armazón es el dueño del desplazamiento
desde hoy. Ninguna pantalla hija debe volver a suponer que la ventana se
desplaza; el comentario de `desplazamiento.ts` explica por qué existe, para que
nadie lo «simplifique» de vuelta a `window.scrollTo`.

---

### DEC-131 — Una pantalla con `:id` lee `paramMap`, no `snapshot`

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida en
CU-014; pendiente de revisar en las demás.** · **Trazabilidad:** DEC-117,
DEC-098 · **Afecta a:** `paginas/mi-ficha/atender-solicitud/`, y por revisar:
`ficha-empleado`, `editar-empleado`, `retirar-empleado`, `reingresar-empleado`,
`solicitar-actualizacion`, `resolver-solicitud`

**Contexto.** El router de Angular **reutiliza el componente** cuando solo cambia
el parámetro de la ruta: `/solicitudes/7` → `/solicitudes/8` no vuelve a
construirlo ni a llamar a `ngOnInit`.

**El defecto.** CU-014 leía el identificador una sola vez, del `snapshot`. Al
pasar de una solicitud a otra la pantalla se quedaba mostrando **la anterior**
—sus campos habilitados y su `solicitudId` en el envío— mientras la barra de
direcciones decía otra. Guardar habría consumido la solicitud equivocada.

Se detectó en el navegador el 18 de septiembre: tres capturas de estados que
debían ser distintos salieron **idénticas byte a byte**, que fue la señal.

*Y no es un caso rebuscado.* DEC-117 dice que un empleado puede tener varias
solicitudes vigentes a la vez mientras no compartan campo (DEC-098 prohíbe el
solapamiento, no la pluralidad). Pasar de una a otra es una transición normal:
hoy por la barra de direcciones, y desde una notificación cuando M14 exista.

**Decisión.** Suscribirse a `route.paramMap` y recargar en cada cambio,
reiniciando además el estado del envío anterior —nada de la solicitud previa
sigue en pantalla—.

**Deuda declarada, no silenciada.** Las otras seis pantallas con `:id` siguen
leyendo el `snapshot`. Hoy se llega a todas desde un listado o una ficha, así que
el componente se destruye entre una y otra y el defecto no se manifiesta. **No
se cambiaron en esta tanda para no ampliar su alcance sin verificarlas**, y
queda escrito aquí: son seis sitios, el cambio es mecánico, y el riesgo crece en
cuanto exista un enlace directo entre dos entidades del mismo tipo —una
notificación de M14, un reporte de M13—.

**Riesgo asumido.** Ninguno nuevo en CU-014. En las otras seis, el que ya
existía, ahora documentado.

**Cierre de la deuda (21 de septiembre de 2026).** Un `grep` mostró que ya solo
quedaba una pantalla con el defecto, `editar-empleado` (las otras cinco leen
`paramMap` desde `cab1de1`). Se corrigió con el mismo patrón que `ficha-empleado`:
se suscribe a `paramMap` y, al cambiar de empleado, reinicia lo que sobrevivía de
la edición anterior (la ficha cargada, los errores del servidor y el «tocado» del
formulario).

*Cómo se comprobó, y hasta dónde.* En Edge, con una **API simulada** y dos
empleados **ficticios** (101 «Alfa» y 102 «Beta», clonados de la forma de la ficha
del empleado de prueba 3), navegando dentro de la SPA de `/empleados/101/editar` a
`/empleados/102/editar` sin recargar. Con el arreglo: el formulario pasa a «Beta» y
«Guardar cambios» envía el `PUT` al 102. **Con el código anterior, la misma prueba
falla de la peor manera posible: la URL dice 102, el formulario sigue mostrando a
«Alfa» y el `PUT` va al 101**, es decir, habría guardado los datos de una persona
sobre otra. Además `/empleados/999/editar` sigue mostrando «no encontrado». Pasan
las 92 pruebas y `ng build` no da errores.

*Lo que no se comprobó.* Contra el backend real (la simulación reemplaza la API);
con un enlace real entre dos ediciones (hoy no existe ninguno: el cambio se provocó
con `history.pushState`); y el comportamiento de las otras cinco pantallas, de las
que solo se comprobó por lectura que se suscriben a `paramMap`. No hay una prueba
automatizada de este componente: el proyecto no usa `TestBed` (Vitest puro), y la
verificación es el guion de navegador descrito arriba, que no está versionado.
