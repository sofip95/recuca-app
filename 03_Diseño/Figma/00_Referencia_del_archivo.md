# Archivo de Figma — referencia técnica

**Archivo:** «Recuca — Sistema de RRHH y SST (Copy)»
**fileKey:** `3f8mZHl4QfI2va7SeJhi6M`
**URL:** https://www.figma.com/design/3f8mZHl4QfI2va7SeJhi6M/

Este documento existe porque los scripts de construcción necesitan identificadores
exactos y la integración de Figma no los deduce: hay que pasárselos. Si el archivo
se copia o se mueve, el `fileKey` cambia y hay que actualizar esta ficha.

## Páginas

| id | Página | Contenido |
|---|---|---|
| `2:71` | Fundaciones | Cabecera, muestras de color, tipografía, espaciado y radios |
| `2:72` | Componentes | 12 componentes y conjuntos de variantes |
| `0:1` | Pantallas | Pantallas patrón |

El plan Starter tope en 3 páginas por archivo. Las tres están usadas: no cabe una
cuarta hasta que el plan cambie.

## Componentes y sus propiedades

Los nombres de propiedad incluyen su sufijo interno (`#12:5`). No es decorativo:
`setProperties` falla si se omite.

| id | Componente | Propiedades |
|---|---|---|
| `6:2` | Logo / Recuca | — |
| `7:12` | Etiqueta de estado | `Rotulo#7:0` · `Estado` = Exito/Advertencia/Error/Informacion/Neutro |
| `9:18` | Boton | `Rotulo#9:0` · `Tipo` = Primario/Secundario/Sutil/Peligro · `Estado` = Normal/Deshabilitado |
| `10:27` | Campo de texto | `Etiqueta#10:0` · `Valor#10:6` · `MostrarAyuda#10:12` · `Estado` = Normal/Foco/Error/Deshabilitado/SoloLectura |
| `11:17` | Selector | `Etiqueta#11:0` · `Valor#11:4` · `Estado` = Normal/Foco/Deshabilitado |
| `11:26` | Pestana | `Rotulo#11:8` · `Estado` = Activa/Inactiva |
| `12:2` | Tabla / Encabezado | `Celda 1#12:0` … `Celda 5#12:4` |
| `12:24` | Tabla / Fila | `Celda 1#12:5` · `Celda 2#12:8` · `Celda 3#12:11` · `Celda 4#12:14` · `Fondo` = Blanco/Alterna |
| `16:10` | Navegacion / Item | `Estado` = Activo/Inactivo |
| `19:12` | Navegacion / Barra lateral | — |
| `22:91` | Encabezado de pagina | `Titulo#24:0` · `Subtitulo#24:1` |
| `42:80` | Dialogo | — |

### Anchos de columna de la tabla

`Tabla / Fila` y `Tabla / Encabezado` tienen anchos fijos por celda:

| Celda | Ancho | Sirve para |
|---|---|---|
| 1 | 140 px | Cédula, fecha, número corto |
| 2 | 280 px | Nombre de empleado |
| 3 | 220 px | Cargo, lista de campos |
| 4 | 180 px | Área, origen |
| 5 | 140 px | Etiqueta de estado (frame, no texto) |

**Consecuencia práctica:** el rótulo de una etiqueta de estado no debe pasar de
unos 13 caracteres, o se sale de su celda. Medido: `DOCUMENTO VENCIDO` da 152 px y
desborda; `DOC. VENCIDO` da 102 px y entra. Cualquier tabla nueva se diseña
encajando el dato en el ancho que ya existe, no al contrario.

## Identificadores de variables

Bindear siempre por variable. Ningún nodo nuevo lleva un hexadecimal escrito a mano.

### Color (colección `Color`, modo Claro)

| Token | id |
|---|---|
| color/fondo/app | `VariableID:2:3` |
| color/fondo/superficie | `VariableID:2:4` |
| color/fondo/sutil | `VariableID:2:5` |
| color/fondo/lateral | `VariableID:2:6` |
| color/fondo/lateral-activo | `VariableID:2:7` |
| color/fondo/primario | `VariableID:2:8` |
| color/fondo/primario-activo | `VariableID:2:9` |
| color/fondo/marca-sutil | `VariableID:2:10` |
| color/fondo/peligro | `VariableID:2:11` |
| color/fondo/estado-exito | `VariableID:2:12` |
| color/fondo/estado-advertencia | `VariableID:2:13` |
| color/fondo/estado-error | `VariableID:2:14` |
| color/fondo/estado-info | `VariableID:2:15` |
| color/fondo/estado-neutro | `VariableID:2:16` |
| color/texto/principal | `VariableID:2:17` |
| color/texto/secundario | `VariableID:2:18` |
| color/texto/tenue | `VariableID:2:19` |
| color/texto/sobre-oscuro | `VariableID:2:20` |
| color/texto/sobre-estado | `VariableID:2:21` |
| color/texto/marca | `VariableID:2:22` |
| color/texto/error | `VariableID:2:23` |
| color/texto/exito | `VariableID:2:24` |
| color/texto/advertencia | `VariableID:2:25` |
| color/texto/enlace | `VariableID:2:26` |
| color/borde/sutil | `VariableID:2:27` |
| color/borde/fuerte | `VariableID:2:28` |
| color/borde/foco | `VariableID:2:29` |
| color/borde/error | `VariableID:2:30` |

### Espaciado y radio

| Token | Valor | id |
|---|---|---|
| espaciado/2xs | 4 | `VariableID:2:32` |
| espaciado/xs | 8 | `VariableID:2:33` |
| espaciado/sm | 12 | `VariableID:2:34` |
| espaciado/md | 16 | `VariableID:2:35` |
| espaciado/lg | 24 | `VariableID:2:36` |
| espaciado/xl | 32 | `VariableID:2:37` |
| espaciado/2xl | 48 | `VariableID:2:38` |
| radio/ninguno | 0 | `VariableID:2:40` |
| radio/sm | 4 | `VariableID:2:41` |
| radio/md | 8 | `VariableID:2:42` |
| radio/lg | 12 | `VariableID:2:43` |
| radio/completo | 999 | `VariableID:2:44` |

## Estilos

| Estilo de texto | id |
|---|---|
| Título/1 | `S:3d3cdf54ff6aa47ee378d976d0788a96a7b3ceac,` |
| Título/2 | `S:1b09ae7449dfeb272cc3c0cd44e29c77c6e9d814,` |
| Título/3 | `S:d403dcce2ecf4b87ad9e1cae9b3cf42218dfebe6,` |
| Cuerpo/Normal | `S:ec809fa34359006daa940497025c5d40abfb5d50,` |
| Cuerpo/Fuerte | `S:d32fb556925e87c3b577242ac687183a3a2565d5,` |
| Pequeño/Normal | `S:da6db2b427ea46201cebb856208697b86779e467,` |
| Pequeño/Fuerte | `S:0df2a91d8eefbb7c526c35d0464528c88e148ce5,` |
| Etiqueta | `S:559d350396225f3c38c3dec10fa37af4dd20c147,` |
| Micro | `S:ef690d442e3695146a485866edbc7a5392594d5b,` |

| Estilo de efecto | id |
|---|---|
| Sombra/sm | `S:0d3c5daf3215e50d47b2f0c0f678b9005c9a2fa4,` |
| Sombra/md | `S:613f8582a4293f8889a883ab7e7034091b6ab073,` |
| Sombra/lg | `S:a1c8e581692f0182f3882fe0b965624d52b7542b,` |

## Nombre de estilo de fuente

Open Sans en este archivo usa `SemiBold`, sin espacio. `Semi Bold` (con espacio,
como en Inter) lanza «Cannot write to node with unloaded font». Estilos
disponibles verificados: Light, Regular, SemiBold, Bold, ExtraBold, y sus
cursivas y condensadas.

## Trampa encontrada el 3 de septiembre

El subtítulo del `Encabezado de pagina` de la pantalla 01 no cambiaba con
`setProperties`. Motivo: ese nodo de texto tenía una **sobrescritura directa** de
caracteres hecha en una sesión anterior, y una sobrescritura directa gana sobre el
valor de la propiedad del componente. Se resolvió escribiendo el nodo de texto:

```js
const sub = hdr.findOne(n => n.type === 'TEXT' && n.name === 'Subtitulo');
for (const s of sub.getStyledTextSegments(['fontName'])) await figma.loadFontAsync(s.fontName);
sub.characters = '248 activos · 31 en el histórico';
```

Regla que queda: si `setProperties` no surte efecto, el nodo está sobrescrito;
hay que escribirlo directo, cargando antes sus fuentes actuales.

---

# Seis trampas de la API, encontradas construyendo las pantallas

Todas se descubrieron el 3 de septiembre de 2026 escribiendo las pantallas 02 a
07. Están aquí porque cada una costó una llamada fallida y un rato de diagnóstico,
y ninguna es evidente leyendo la documentación de Figma.

## 1 · `setProperties` no gana contra una sobrescritura directa de texto

Si el nodo de texto de un componente fue editado a mano en alguna sesión, esa
sobrescritura tiene prioridad sobre el valor de la propiedad. `setProperties`
devuelve el id como si hubiera funcionado y no cambia nada. Ocurre con el título
y el subtítulo de `Encabezado de pagina`.

```js
async function escribir(nodo, texto){
  for (const s of nodo.getStyledTextSegments(['fontName'])) await figma.loadFontAsync(s.fontName);
  nodo.characters = texto;
}
```

## 2 · Las instancias de `Campo de texto` nacen con 10 px de alto

`createInstance()` sobre ese conjunto devuelve un nodo de 10 px. Dentro de un
auto-layout la fila mide 10 px, los campos se pisan y la tarjeta los recorta.
Hay que fijar el alto a mano: **72** normal, **84** con texto de ayuda.

```js
i.layoutSizingVertical = 'FIXED';
i.resize(i.width, conAyuda ? 84 : 72);
```

`Selector` no tiene el problema: sale con sus 72 px.

## 3 · Cambiar de variante deja el alto de la fila obsoleto

Si la instancia ya está dentro de un auto-layout y después se le cambia la
variante, el padre no vuelve a medir. **Fijar las propiedades antes de
`appendChild`** evita el problema.

```js
const f = set.defaultVariant.createInstance();
f.setProperties({...});   // primero
fila.appendChild(f);      // después
f.layoutSizingHorizontal = 'FILL';
```

## 4 · Cambiar de variante borra las sobrescrituras de texto

Al pasar un `Navegacion / Item` de Inactivo a Activo, su rótulo vuelve al del
maestro: la barra lateral acabó con dos «Empleados». Hay que leer el rótulo
antes, o reescribirlo después desde una lista.

## 5 · `counterAxisAlignItems` no acepta `STRETCH`

Solo admite `MIN`, `MAX`, `CENTER`, `BASELINE`. Para que dos tarjetas hermanas
queden a la misma altura, se estira cada hija:

```js
tarjetaA.layoutSizingVertical = 'FILL';
tarjetaB.layoutSizingVertical = 'FILL';
```

## 6 · El título del encabezado hereda el ancho de «Empleados»

El nodo tiene ancho fijo y el frame que lo contiene recorta. «Solicitudes de
actualización» se veía como «Solicitudes d». Se arregla soltando el ancho y
desactivando el recorte de los frames intermedios:

```js
tit.textAutoResize = 'WIDTH_AND_HEIGHT';
let p = tit.parent;
while (p && p !== enc){ if ('clipsContent' in p) p.clipsContent = false; p = p.parent; }
```

## Regla que resume las seis

Un componente responde bien cuando se le fija todo **antes** de meterlo en su
sitio, y cuando después de cada cambio de variante se comprueba que el texto y
el alto siguen siendo los que se pusieron. Los cuatro fallos visuales de esta
tanda fueron variaciones de lo mismo: dar por hecho que Figma vuelve a medir.

---

# Cinco trampas más, de la tanda de diálogos y acceso

Encontradas el 3 de septiembre construyendo las pantallas 05, 08, 09 y 10.

## 7 · Dentro de una instancia no se puede mover ni añadir nada

`nodo.y = 100` sobre un hijo de una instancia lanza
`This property cannot be overridden in an instance: relative-transform`, y
tampoco admite `appendChild`. Se pueden cambiar textos, variantes y visibilidad,
nada más.

**Consecuencia para el sistema de diseño.** El componente `Dialogo` trae el
cuerpo fijo —un selector y un campo de texto—, así que cualquier diálogo con
otro contenido obliga a `detachInstance()`. Los dos diálogos construidos están
desprendidos. Está anotado como deuda: el componente debería exponer el cuerpo
como ranura y dejar solo el marco, el título, la descripción y el pie.

## 8 · Los frames de auto-layout nacen con relleno blanco literal

`figma.createAutoLayout()` devuelve un frame con un blanco **sin vincular**. En
las diez pantallas había 91 contenedores así. No se ven cuando caen sobre una
tarjeta blanca, pero son colores literales y violan la regla del sistema.

```js
const f = figma.createAutoLayout('VERTICAL');
f.fills = [];          // contenedor de disposición: sin relleno
```

## 9 · `setBoundVariableForPaint` descarta la opacidad que le pases

El paint que devuelve trae `opacity: 1` aunque el de entrada llevara otra. Hay
que ponerla después, o usar la opacidad del nodo:

```js
velo.fills = [figma.variables.setBoundVariableForPaint({type:'SOLID', color:{r:0,g:0,b:0}}, 'color', v)];
velo.opacity = 0.55;
```

## 10 · Las pantallas son auto-layout horizontal: un velo hay que sacarlo del flujo

Los marcos de pantalla tienen la barra lateral y el área de trabajo en un
auto-layout horizontal. Un rectángulo añadido se coloca **al lado**, no encima.

```js
velo.layoutPositioning = 'ABSOLUTE';
```

## 11 · `findOne` entra en las instancias anidadas

`medio.findOne(n => n.type === 'TEXT')` devolvió el rótulo de la etiqueta de
estado que había dentro de una instancia hija, no el párrafo que se buscaba. El
resultado fue una etiqueta «ACTIVO» reescrita con un párrafo entero, y no se
notó hasta la revisión visual.

```js
// para un hijo directo, filtrar children — no findOne
const parrafo = medio.children.filter(c => c.type === 'TEXT')[0];
```

Es la trampa más peligrosa de las once porque **no falla**: escribe en el sitio
equivocado y sigue.

---

# El componente Dialogo, versión 2

Reemplaza al anterior desde el 3 de septiembre de 2026. El viejo quedó como
`Dialogo — obsoleto (reemplazado el 3 sep 2026)`; se puede borrar.

| Componente | id | Propiedades |
|---|---|---|
| `Dialogo` | `2052:50` | `Titulo#2052:0` · `Descripcion#2052:1` · `Cuerpo#2052:2` (INSTANCE_SWAP) |
| `Dialogo / Cuerpo · descarga de perfil` | `2050:38` | — |
| `Dialogo / Cuerpo · retiro` | `2050:45` | — |

Marco de 440 px, relleno `color/fondo/superficie`, radio `radio/lg`, sombra
`Sombra/lg`, márgenes `espaciado/lg`, separación `espaciado/md`. El pie es un
auto-layout al ancho completo alineado a la derecha, con dos botones anidados
cuyo rótulo y tipo se ajustan en cada instancia sin exponer propiedades.

## Cómo se usa

```js
const dlg = comp.createInstance();
marco.appendChild(dlg);
dlg.layoutPositioning = 'ABSOLUTE';          // las pantallas son auto-layout
dlg.setProperties({
  'Titulo#2052:0': 'Registrar el retiro',
  'Descripcion#2052:1': 'Hilda Mora Restrepo · CC 1 037 645 210',
  'Cuerpo#2052:2': '2050:45'                  // id del cuerpo, no su key
});
const bs = dlg.findAll(n => n.type === 'INSTANCE' && n.name === 'Boton').sort((a,b) => a.x - b.x);
bs[1].setProperties({ 'Tipo': 'Peligro', 'Rotulo#9:0': 'Registrar retiro' });
```

## 12 · `INSTANCE_SWAP` quiere el id del componente local, no su `key`

`addComponentProperty('Cuerpo','INSTANCE_SWAP', componente.key)` falla con
`Property value is incompatible with component property type`. Con
`componente.id` funciona. La documentación de Figma habla de la clave porque
supone componentes publicados en una biblioteca; para componentes locales de un
archivo sin publicar, el id es lo que acepta.

## 13 · `resize()` borra el modo de dimensionado

`primaryAxisSizingMode = 'AUTO'` seguido de `resize(ancho, alto)` deja el frame
en `FIXED`: los dos cuerpos nacieron con 10 px de alto. Hay que volver a poner
`AUTO` **después** del último `resize`.

## 14 · Ocultar un hijo de una instancia invalida su id

Tras `items[i].visible = false`, volver a leer ese nodo lanza
`The node with id "…" does not exist`. Figma rehace los nodos de sobrescritura.
Lo que se necesite del nodo hay que leerlo o contarlo **dentro del mismo bucle**,
antes de tocar la visibilidad.

---

# Componentes del punto de corte móvil

| Componente | id | Propiedades |
|---|---|---|
| `Encabezado móvil` | `2058:83` | `Titulo#2058:3` · `Accion#2058:4` |
| `Navegacion / Item inferior` | `2058:64` | `Rotulo#2058:0` · `Estado` = Activo/Inactivo |
| `Navegacion / Barra inferior` | `2058:65` | — (cinco instancias anidadas) |

Colección de variables **Puntos de corte**: `corte/movil` 390 · `corte/tableta`
768 · `corte/escritorio` 1440.

Marcos móviles: 390 px de ancho, encabezado de 56, barra inferior de 65.

## 15 · `layoutSizingVertical` heredado al cambiar el eje del auto-layout

Al clonar un bloque de un auto-layout **horizontal** a uno **vertical**, los
hijos conservan su dimensionado vertical. Lo que en horizontal era «estirarse a
la altura del hermano más alto», en vertical pasa a ser «ocupar todo el espacio
disponible», y con el padre en HUG se dispara: un bloque de dos líneas midió
1 076 px.

Al cambiar `layoutMode` hay que revisar el dimensionado de **los dos ejes** en
cada hijo.

## 16 · `layoutSizingHorizontal = 'FILL'` reinicia `textAutoResize` a NONE

Y un texto con `textAutoResize = 'NONE'` cuya caja es más baja que su
interlínea **no se dibuja**. Es la causa de que los valores de una línea
desaparecieran al apilar las filas.

El orden correcto es primero rellenar y después ajustar el alto:

```js
t.layoutSizingHorizontal = 'FILL';
t.textAutoResize = 'HEIGHT';
```

Y la fila que los contiene necesita `layoutSizingVertical = 'HUG'`, o se queda
con su altura anterior y el segundo hijo cae fuera del recorte.

## 17 · `space-between` no reserva separación mínima

Tres columnas repartidas con `primaryAxisAlignItems = 'SPACE_BETWEEN'` se ven
bien mientras sobre espacio. Cuando no sobra —a 360 px— se tocan. Para un
reparto que aguante cualquier ancho: `'MIN'` con `itemSpacing` vinculado a un
token y los hijos en `FILL`.

## Cómo probar un ancho distinto

```js
const prueba = pantalla.clone();
prueba.resize(360, prueba.height);
prueba.children.find(c => c.name === 'Contenido').resize(360, ...);   // el auto-layout no se estrecha solo
// después: buscar textos que se salgan de su padre o que midan menos de 4 px de alto
```

El clon hay que **borrarlo** al terminar: dejarlo en la página lo convierte en
una pantalla más a los ojos de cualquiera que abra el archivo.

---

# Cuerpos de diálogo y colores recalculados

| Componente | id |
|---|---|
| `Dialogo / Cuerpo · descarga de perfil` | `2050:38` |
| `Dialogo / Cuerpo · retiro` | `2050:45` |
| `Dialogo / Cuerpo · reingreso` | `2073:68` |

Se pasan a la ranura con `dlg.setProperties({'Cuerpo#2052:2': '<id>'})`.

## Primitivas de color recalculadas el 3 de septiembre

| Token | Valor | Motivo |
|---|---|---|
| `estado/rojo-texto` | #E00000 | 4.5:1 sobre `fondo/sutil` |
| `estado/verde-texto` | #11802A | idem |
| `estado/azul-texto` | #1567E9 | idem |
| `estado/amarillo-texto` | #936600 | idem |
| `verde/700-texto` (nueva, `VariableID:2071:2`) | #377B64 | Verde de marca **para texto**. `color/texto/marca` apunta aquí |

`verde/600` (#3B836B) **no cambió**: sigue siendo el relleno del botón principal
y del anillo de foco, donde cumple con blanco encima.

## 18 · Auditar solo fuera de las instancias deja la mitad sin mirar

Las primeras auditorías saltaban los nodos dentro de instancias, con el
razonamiento de que los componentes ya estaban validados. Al medirlos —925
textos en vez de 227— apareció el rótulo de la pestaña activa a 4.30:1 en cinco
pantallas.

La regla que queda: para **tokens** (colores literales) tiene sentido excluir las
instancias, porque el componente es quien los define. Para **contraste** no,
porque el contraste depende del fondo sobre el que la instancia acaba colocada,
y eso lo decide la pantalla, no el componente.

## 19 · Los controles deshabilitados no fallan el contraste

La WCAG 2.1 excluye los componentes de interfaz inactivos del requisito. El
guion los detecta subiendo por los ancestros hasta encontrar una instancia con
alguna propiedad cuyo valor contenga «Deshabilitad», y los reporta aparte en vez
de silenciarlos: silenciarlos escondería un fallo real si un día un texto normal
acaba dentro de un contenedor con ese nombre.

## 20 · Una tabla de columnas fijas condiciona el layout de la pantalla

`Tabla / Fila` mide 960 px de columnas. Cualquier disposición que le deje menos
—un panel lateral, dos columnas— la recorta por la derecha sin avisar. Antes de
partir una pantalla en dos paneles hay que restar: 1096 − panel − separación.
Si el resto baja de 1008 px, la tabla no cabe y la pantalla se apila.
