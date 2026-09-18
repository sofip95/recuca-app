# Estado del diseño — v1.2

**Proyecto:** SG de SST y RRHH – Recuca
**Fecha:** 3 de septiembre de 2026 · **Elaborado por:** Sofia Perez Vanegas
**Sustituye a:** Estado del diseño v1.1, del mismo día

---

## 1 · Qué hay construido

### Fundaciones y componentes

Sin cambios: 75 variables en cinco colecciones, nueve estilos de texto en Open
Sans, tres sombras, y doce componentes con sus variantes.

### Pantallas — 10 de 41

| # | Pantalla | Casos de uso | Tamaño |
|---|---|---|---|
| 01 | Listado de empleados | CU-016, CU-018 | 1440 × 1024 |
| 02 | Ficha del empleado · datos personales | CU-009, CU-015 | 1440 × 1024 |
| 03 | Formulario de la ficha | CU-007, CU-008, CU-014 | 1440 × 1339 |
| 04 | Bandeja de solicitudes | CU-011, CU-012, CU-013 | 1440 × 1024 |
| 05 | Diálogo · descarga del perfil sociodemográfico | CU-019 | 1440 × 1024 |
| 06 | Documentos del empleado | CU-021, CU-026, CU-028, CU-029 | 1440 × 1024 |
| 07 | Contratos del empleado | CU-031, CU-032, CU-033, CU-038 | 1440 × 1024 |
| 08 | Inicio de sesión | CU-001 | 1440 × 1024 |
| 09 | Cambio obligatorio de contraseña | CU-129, RN-20 | 1440 × 1024 |
| 10 | Diálogo · registrar retiro | CU-017 | 1440 × 1024 |

Las diez están en la página *Pantallas*, ordenadas de izquierda a derecha por su
número. Las capturas están en `03_Diseño/Capturas/`.

---

## 2 · Las cuatro pantallas nuevas

### 08 · Inicio de sesión

Es la única del sistema sin barra lateral, así que estrena un patrón: panel de
marca a la izquierda (600 px, fondo `color/fondo/lateral`) y tarjeta de acceso
centrada a la derecha.

**El formulario pide correo electrónico, no cédula.** CU-001 paso 1 lo dice
explícitamente, y tiene razón de ser: RF-USR-06 prohíbe que la pantalla sirva
para averiguar quién trabaja en la empresa, y el correo es el identificador que
el caso de uso maneja en todas sus excepciones.

El pie recoge las dos reglas que el usuario necesita conocer antes de fallar:
bloqueo a los cinco intentos durante 15 minutos (RF-USR-09) y cierre de sesión a
los 30 minutos de inactividad (RF-USR-10).

### 09 · Cambio obligatorio de contraseña

Es a donde lleva FA-01 de CU-001 cuando la contraseña sigue siendo la cédula.
Reutiliza el panel de marca —clonado, no rehecho— para que las dos pantallas de
acceso sean la misma casa.

El aviso amarillo dice por qué se obliga al cambio: *la contraseña actual es un
dato que otras personas conocen*. Un aviso que solo dijera «debe cambiar su
contraseña» dejaría al usuario sin motivo para hacerlo ahora y no luego.

El botón secundario es **Salir sin cambiarla**, no un simple «Cancelar», y el
pie explica la consecuencia exacta: la credencial inicial sigue viva hasta
caducar a los 30 días, y pasado ese plazo solo el administrador restablece el
acceso (FE-05 de CU-001, CU-130).

### 05 · Diálogo · descarga del perfil sociodemográfico

Modal sobre el listado, con velo al 55 % sobre `verde/900`. Declara el alcance
del archivo, y la nota legal advierte que contiene datos protegidos por la Ley
1581 de 2012 y que **la descarga queda registrada en la bitácora a nombre de
quien la hace**. Esa frase no es decoración: es lo que convierte una descarga de
datos sensibles en un acto trazable.

### 10 · Diálogo · registrar retiro

Modal sobre la ficha. Lo importante es el bloque de cascada, que enumera lo que
se cancela al confirmar: la cuenta de acceso, dos solicitudes en curso, una
solicitud de firma pendiente y el contrato vigente. CU-017 exige esa
previsualización, y RN-19 exige la última línea: **nada se elimina**, todo queda
registrado y consultable.

---

## 3 · Qué encontró la revisión

Se auditaron las diez pantallas con un guion que recorre todos los nodos. Tres
defectos reales, los tres corregidos.

### R-01 · Una etiqueta de estado reescrita con un párrafo

Al acortar el texto de vinculación de la ficha, `findOne` devolvió el rótulo de
la etiqueta «ACTIVO» —que vive dentro de una instancia anidada— en vez del
párrafo. La etiqueta quedó con un párrafo entero dentro y así viajó a la copia
que sirvió de base para la pantalla 10.

Es el defecto más instructivo de los tres: **no produjo ningún error**. El guion
terminó bien, devolvió el id del nodo modificado y siguió. Solo apareció al
mirar las capturas. La lección quedó escrita en la referencia técnica: para un
hijo directo se filtra `children`, nunca `findOne`.

### R-02 · Noventa y un contenedores con blanco literal

`figma.createAutoLayout()` devuelve el frame con un relleno blanco sin vincular.
Invisible sobre una tarjeta blanca, pero es exactamente lo que DIS-05 prohíbe.
Se limpiaron 91 contenedores y se vincularon a `color/fondo/superficie` las dos
superficies de diálogo. **Hoy no queda un solo color ni borde sin token en las
diez pantallas.**

### R-03 · Dos contrastes por debajo del mínimo

- Las notas de las tarjetas usaban `color/texto/tenue`, que da 3.4:1 y el propio
  sistema de diseño marca como decorativo. Nueve notas —entre ellas la de la Ley
  1581 y la del bloqueo de cuenta— pasaron a `color/texto/secundario`, 5.6:1.
- El avatar de la ficha era verde de marca sobre verde claro: 4.05:1, por debajo
  del 4.5 exigido. Pasó al par ya validado del sistema, fondo primario con texto
  blanco: 4.52:1.

Tras las correcciones se midieron **150 textos** contra el fondo real sobre el
que se apoyan, aplicando el umbral 4.5:1 y el de 3:1 para texto grande.
**Ningún fallo.**

---

## 4 · Deuda del sistema de diseño

### D-01 · El componente Diálogo tiene el cuerpo fijo

`Dialogo` trae dentro un selector y un campo de texto concretos, pensados para
el retiro. Figma no permite mover ni añadir nodos dentro de una instancia, así
que **los dos diálogos construidos están desprendidos** del componente.

Funciona y se ve idéntico, pero se pierde el vínculo: un cambio en el componente
no llegará a ellos. La corrección es rehacerlo dejando solo el marco, el título,
la descripción y el pie, con el cuerpo como ranura. Conviene hacerlo antes de
que aparezcan los demás diálogos de confirmación del sistema, no después.

### D-02 · La franja del pie no llega a los bordes

El pie del diálogo mide 280 px dentro de un cuerpo de 328, así que su fondo
queda flotando en vez de apoyarse en los bordes. Es cosmético; se arregla al
rehacer el componente.

---

## 5 · Qué sigue

1. **Rehacer el componente Diálogo con el cuerpo como ranura** (D-01), y
   revincular las pantallas 05 y 10.
2. **Reingreso (CU-127)** y **Mi ficha (CU-010)**, que cierran M02.
3. **Mis solicitudes (CU-012)**, que valida la barra lateral recortada por rol
   —hasta ahora todas las pantallas son de administrador—.
4. **Bandeja de notificaciones (M14)**, barata y desbloquea los avisos.
5. **Recuperación de contraseña (CU-128)**, que reutiliza el patrón de acceso ya
   montado en 08 y 09.
