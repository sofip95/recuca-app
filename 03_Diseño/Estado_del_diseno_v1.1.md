# Estado del diseño — v1.1

**Proyecto:** SG de SST y RRHH – Recuca
**Fecha:** 3 de septiembre de 2026 · **Elaborado por:** Sofia Perez Vanegas
**Sustituye a:** la sección 7 de *Sistema de diseño de Recuca — fundaciones v1.0*,
que daba por pendientes los componentes y las pantallas patrón.

---

## 1 · Qué hay construido

El archivo de Figma «Recuca — Sistema de RRHH y SST» tiene sus tres páginas
ocupadas. El plan Starter topa en tres; el plan educativo, ya aplicado, levanta
ese tope, pero por ahora la organización en tres páginas basta.

### Fundaciones — cerradas

75 variables en cinco colecciones, nueve estilos de texto en Open Sans, tres
sombras verdes y la página documentada con los ratios de contraste medidos.
Sin novedad respecto de la v1.0.

### Componentes — 12, cerrados

| Componente | Variantes |
|---|---|
| Logo / Recuca | — |
| Etiqueta de estado | Éxito · Advertencia · Error · Información · Neutro |
| Botón | 4 tipos × 2 estados |
| Campo de texto | Normal · Foco · Error · Deshabilitado · Solo lectura |
| Selector | Normal · Foco · Deshabilitado |
| Pestaña | Activa · Inactiva |
| Tabla / Encabezado | — |
| Tabla / Fila | Blanco · Alterna |
| Navegación / Ítem | Activo · Inactivo |
| Navegación / Barra lateral | — |
| Encabezado de página | — |
| Diálogo | — |

### Pantallas — 6 de 41

| # | Pantalla | Casos de uso | Estado |
|---|---|---|---|
| 01 | Listado de empleados | CU-016, CU-018 | Terminada |
| 02 | Ficha del empleado · datos personales | CU-009, CU-015 | Terminada |
| 03 | Formulario de la ficha | CU-007, CU-008, CU-014 | Terminada |
| 04 | Bandeja de solicitudes | CU-011, CU-012, CU-013 | Terminada |
| 06 | Documentos del empleado | CU-021, CU-026, CU-028, CU-029 | Terminada |
| 07 | Contratos del empleado | CU-031, CU-032, CU-033, CU-038 | Terminada |

La 05 —el diálogo de descarga del perfil sociodemográfico, CU-019— queda
pendiente en Figma; existe en el prototipo HTML. Se conserva su número para que
los dos artefactos sigan hablando el mismo idioma.

---

## 2 · Decisiones tomadas en esta tanda

### DIS-01 · Los datos de ejemplo son los mismos en todos los artefactos

El listado tenía ocho filas repetidas de una tal «Restrepo Gómez, Laura», y la
ficha mostraba a esa persona; el prototipo HTML, en cambio, usa a Hilda Mora
Restrepo. Dos artefactos del mismo proyecto contando personas distintas es un
problema en una sustentación, no un detalle cosmético: obliga a explicar cuál
de los dos es el bueno.

Se unificó sobre el juego de seis empleados del prototipo HTML, más dos
añadidos para llenar la página. El listado se ordena por apellido, que es como
lo ordena el caso de uso, y eso se nota: las ocho filas están alfabetizadas.

**Formato del nombre.** En el listado, «Apellidos, Nombres», porque es una tabla
ordenada por apellido. En la ficha, «Hilda Mora Restrepo», porque es un título y
se lee en orden natural. La diferencia es deliberada.

### DIS-02 · El dato se ajusta al ancho de la tabla, no al revés

`Tabla / Fila` tiene anchos fijos: 140, 280, 220, 180 y 140 px. La celda de
estado admite unos 13 caracteres: `DOCUMENTO VENCIDO` mide 152 px y se sale;
`DOC. VENCIDO` mide 102 y entra.

La consecuencia se ve en la bandeja de solicitudes. El prototipo HTML mostraba
siete columnas, incluida «Motivo», que no cabe en 180 px sin truncarse. La
pantalla muestra Fecha · Empleado · Campos habilitados · Origen · Estado, y el
motivo se lee en el detalle de cada solicitud. Abrir una variante de tabla nueva
por una columna habría costado más de mantener que lo que aporta.

### DIS-03 · Los avisos de estado usan relleno, nunca texto de color

La regla de las fundaciones se aplicó tal cual. El aviso de prórroga automática
de la pantalla 07 lleva fondo `color/fondo/estado-advertencia` y texto
`color/texto/principal` encima —13.25:1—, no un texto amarillo sobre blanco,
que daría 1.44:1 y sería ilegible.

### DIS-04 · El formulario se representa a alto completo

Las tres secciones de la ficha suman 1 339 px con el encabezado. En vez de
recortarlas a 1 024, el frame crece: una pantalla con desplazamiento se diseña
entera y luego se decide dónde cae el corte. Es la única de las seis que no mide
1 440 × 1 024.

### DIS-05 · Ningún nodo nuevo lleva un color escrito a mano

Todo lo construido en esta tanda —tarjetas, separadores, avisos, indicadores—
tiene sus rellenos, bordes, textos, espaciados y radios vinculados a variables.
Si un valor no está en las fundaciones, la pregunta correcta sigue siendo qué
token falta.

---

## 3 · Lo que estas seis pantallas dejan resuelto

No son seis pantallas sueltas: son los cuatro patrones de los que salen las 35
restantes.

| Patrón | Dónde se resolvió | Cuántas pantallas reutiliza |
|---|---|---|
| Listado con filtros, tabla y paginación | 01, 04, 06 | ~18 |
| Ficha con pestañas y tarjetas de datos | 02, 06, 07 | ~6 |
| Formulario por secciones, con validación | 03 | ~9 |
| Bandeja de aprobación | 04 | ~4 |

Por eso la estimación del inventario separaba «pantallas complejas» de
«pantallas estándar»: el costo de las estándar es bajo **una vez fijado el
patrón**, y el patrón ya está fijado.

---

## 4 · Qué sigue

En orden de utilidad, no de numeración:

1. **Inicio de sesión (M01).** Es la única pantalla del sistema sin barra
   lateral: nada de lo construido sirve para ella y hace falta un patrón nuevo.
   Además es la primera que ve cualquiera en una demostración.
2. **Diálogo de descarga del perfil (05, CU-019).** El componente `Diálogo`
   existe pero no se ha usado nunca; conviene estrenarlo antes de que aparezcan
   los diez diálogos de confirmación que el sistema va a necesitar.
3. **Retiro y reingreso (CU-017, CU-127).** El retiro tiene previsualización de
   lo que se cancela en cascada; es la pantalla con más lógica de M02.
4. **Mi ficha y Mis solicitudes (CU-010, CU-012).** Son la vista del empleado, y
   validan que la barra lateral funcione con un menú recortado por rol.
5. **Bandeja de notificaciones (M14).** Barata y desbloquea el resto.

---

## 5 · Nota sobre la integración con Figma

El plan educativo quedó aplicado el 3 de septiembre. Antes, la cuenta figuraba
como Starter con asiento *View*, que permite **20 llamadas al mes** a la
integración; el plan educativo da **200 al día, 10 por minuto**. Con el tope
anterior, cada pantalla costaba más llamadas de las que había disponibles en un
mes entero.

Conviene saberlo para planificar: construir una pantalla desde cero cuesta entre
una y cuatro llamadas si sale bien a la primera, y verificarla con una captura
cuesta una más. Las seis pantallas de esta tanda consumieron unas 25.
