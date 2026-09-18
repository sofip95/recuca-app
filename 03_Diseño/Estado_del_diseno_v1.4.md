# Estado del diseño — v1.4

**Proyecto:** SG de SST y RRHH – Recuca
**Fecha:** 3 de septiembre de 2026 · **Elaborado por:** Sofia Perez Vanegas
**Sustituye a:** Estado del diseño v1.3, del mismo día

---

## 1 · Qué cambió

El rol empleado se usa desde el celular. Eso no era un ajuste de tamaño: cambió
la navegación, la disposición de los datos y la arquitectura del frontend. Queda
registrado en **DEC-097, DEC-098 y DEC-099**.

Las dos pantallas de empleado que existían en escritorio —Mi ficha y Mis
solicitudes— **se eliminaron**. Sus capturas quedaron en
`Capturas/_reemplazadas/` por si hace falta compararlas.

---

## 2 · Pantallas — 17 marcos, 14 pantallas

| # | Pantalla | Escritorio | Móvil |
|---|---|---|---|
| 01 | Listado de empleados | 1440 × 1024 | — |
| 02 | Ficha del empleado | 1440 × 1024 | — |
| 03 | Formulario de la ficha | 1440 × 1339 | — |
| 04 | Bandeja de solicitudes | 1440 × 1024 | — |
| 05 | Diálogo · descarga del perfil | 1440 × 1024 | — |
| 06 | Documentos del empleado | 1440 × 1024 | — |
| 07 | Contratos del empleado | 1440 × 1024 | — |
| 08 | Inicio de sesión | 1440 × 1024 | **390 × 844** |
| 09 | Cambio obligatorio de contraseña | 1440 × 1024 | **390 × 936** |
| 10 | Diálogo · registrar retiro | 1440 × 1024 | — |
| 11 | Mi ficha | — | **390 × 1807** |
| 12 | Mis solicitudes | — | **390 × 941** |
| 13 | Bandeja de notificaciones | 1440 × 1024 | — |
| 14 | Recuperar contraseña | 1440 × 1024 | **390 × 844** |

Las tres de acceso tienen las dos versiones porque las usan los dos roles. Las
del empleado existen solo en móvil.

---

## 3 · Componentes nuevos

| Componente | Para qué |
|---|---|
| `Encabezado móvil` | Sustituye al encabezado de página. Fondo oscuro: traslada la presencia de marca que en escritorio da la barra lateral. Propiedades `Titulo` y `Accion` |
| `Navegacion / Item inferior` | Entrada de la barra inferior, con variantes Activo e Inactivo y propiedad `Rotulo` |
| `Navegacion / Barra inferior` | Cinco entradas. Reemplaza a la barra lateral por debajo de 768 px |

Y una colección de variables nueva, **Puntos de corte**: `corte/movil` 390,
`corte/tableta` 768, `corte/escritorio` 1440.

---

## 4 · Cómo se resolvió el punto de corte estrecho

### Las tarjetas son las mismas, no unas nuevas

Las dos tarjetas de datos de la ficha móvil **se clonaron de la versión de
escritorio** y se dejaron reflotar a 358 px. No se rediseñaron. Es la prueba de
que el sistema aguanta los dos anchos, que es justamente lo que DEC-097 afirma.

### Lo que sí cambia: las filas de dato se apilan

A 326 px de ancho útil, «etiqueta a la izquierda, valor a la derecha» parte los
valores por la mitad: *«CC 1 037 645 / 210»*, *«Calle 37 Sur # 41-18, /
Envigado»*. Apiladas —etiqueta encima, valor debajo— se leen de corrido. Es la
regla de DEC-098.

### El nombre de la persona

En escritorio lo daba el encabezado de página. En móvil el encabezado solo dice
«Mi ficha», así que el nombre y la cédula se añadieron junto al avatar. Sin eso,
la pantalla no dice de quién es la ficha.

### La tabla desaparece

En «Mis solicitudes» la tabla de cinco columnas no cabe en 390 px por más que se
estreche. Cada solicitud pasa a ser una **tarjeta**: fecha y estado arriba,
campos solicitados como título, motivo debajo y una línea de situación. La misma
información, otra forma.

---

## 5 · Verificación

### A 360 px, no solo a 390

Las pantallas se diseñaron a 390 px y se **probaron a 360**, que es el ancho de
partida de buena parte de los Android. La prueba encontró un defecto que a 390
no se veía: los tres indicadores de la ficha —antigüedad, documentos,
vacaciones— se pegaban unos con otros, porque estaban repartidos con
`space-between` y a 360 no sobraba espacio que repartir. Se cambiaron por tres
columnas de ancho igual con separación fija. A 360 miden 95 px cada una.

### Auditoría completa

| Comprobación | Resultado |
|---|---|
| Colores y bordes sin token | **0** |
| Tipografías fuera de Open Sans | **0** |
| Instancias o textos colapsados | **0** |
| Textos desbordados | **0** |
| Textos vacíos | **0** |
| Contraste WCAG AA (227 textos) | **0 fallos** |

La auditoría encontró y se corrigieron tres defectos durante el trabajo:

1. **El bloque de identidad heredó «rellenar altura»** del punto de corte de
   escritorio, donde el eje principal era el otro. Resultado: 1 076 px de alto
   para dos líneas de texto.
2. **Los valores de una línea desaparecieron** al apilar las filas: un texto en
   «rellenar ancho» sin `textAutoResize = 'HEIGHT'` colapsa a altura cero, y la
   fila mantenía su altura fija de 20 px, así que el valor caía fuera.
3. **Los enlaces daban 4.32:1** sobre el fondo de la aplicación. Ver DEC-099: los
   textos de color se calcularon contra blanco y no tienen margen para un fondo
   más oscuro. Los formularios de acceso móviles se apoyan ahora sobre superficie
   blanca.

---

## 6 · Qué sigue

1. **Mis documentos (CU-023, CU-027)**, en móvil: completa la vista del empleado
   y estrena la lista de documentos en tarjetas.
2. **Reingreso (CU-127)** y **catálogos (CU-131, CU-132)**, en escritorio:
   cierran M02.
3. **Radicar solicitud de ausentismo (CU-039)**, en móvil, si M05 entra en el
   alcance: es el caso de uso donde el celular más se justifica —el empleado
   radica desde donde esté—.
4. Recalcular las cuatro variantes «-texto» contra el fondo más oscuro sobre el
   que puedan aparecer, y actualizar la tabla de contrastes de las fundaciones
   (pendiente abierto de DEC-099).
