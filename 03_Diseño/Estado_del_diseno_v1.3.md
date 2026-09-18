# Estado del diseño — v1.3

**Proyecto:** SG de SST y RRHH – Recuca
**Fecha:** 3 de septiembre de 2026 · **Elaborado por:** Sofia Perez Vanegas
**Sustituye a:** Estado del diseño v1.2, del mismo día

---

## 1 · Qué hay construido

### Componentes — 14

A los doce anteriores se suman tres nuevos y uno queda marcado como obsoleto:

| Componente | Qué es |
|---|---|
| `Dialogo` | **Rehecho.** Marco modal de 440 px con el cuerpo como ranura intercambiable |
| `Dialogo / Cuerpo · descarga de perfil` | Cuerpo para el diálogo de CU-019 |
| `Dialogo / Cuerpo · retiro` | Cuerpo para el diálogo de CU-017, con el bloque de cascada |
| `Dialogo — obsoleto` | El anterior, con el cuerpo fijo. Se puede borrar |

### Pantallas — 14 de 41

| # | Pantalla | Casos de uso | Rol |
|---|---|---|---|
| 01 | Listado de empleados | CU-016, CU-018 | Administrador |
| 02 | Ficha del empleado | CU-009, CU-015 | Administrador |
| 03 | Formulario de la ficha | CU-007, CU-008, CU-014 | Administrador |
| 04 | Bandeja de solicitudes | CU-011, CU-012, CU-013 | Administrador |
| 05 | Diálogo · descarga del perfil | CU-019 | Administrador |
| 06 | Documentos del empleado | CU-021, CU-026, CU-028, CU-029 | Administrador |
| 07 | Contratos del empleado | CU-031 a CU-033, CU-038 | Administrador |
| 08 | Inicio de sesión | CU-001 | Sin sesión |
| 09 | Cambio obligatorio de contraseña | CU-129, RN-20 | Sesión restringida |
| 10 | Diálogo · registrar retiro | CU-017 | Administrador |
| 11 | Mi ficha | CU-010 | **Empleado** |
| 12 | Mis solicitudes | CU-012, CU-014 | **Empleado** |
| 13 | Bandeja de notificaciones | CU-120, CU-121 | Administrador |
| 14 | Recuperar contraseña | CU-128 | Sin sesión |

Capturas en `03_Diseño/Capturas/`.

---

## 2 · La decisión sobre el componente Diálogo

La v1.2 dejó anotada la deuda D-01: el componente traía el cuerpo fijo —un
selector y un campo de texto pensados para el retiro—, y como **Figma no permite
añadir ni mover nodos dentro de una instancia**, cualquier diálogo con otro
contenido obligaba a desprenderla. Los dos diálogos estaban desprendidos.

### Qué se evaluó

**Opción A · Un componente por tipo de diálogo.** Simple, sin propiedades raras.
Pero el marco —relleno, radio, sombra, márgenes, pie— quedaría duplicado en cada
uno, y un cambio de estilo habría que repetirlo tantas veces como diálogos tenga
el sistema. Con diez diálogos previstos, eso es una fuente de divergencia.

**Opción B · Ranura intercambiable (`INSTANCE_SWAP`).** El marco vive una sola
vez; cada cuerpo es su propio componente y se elige desde el panel de la
instancia, como se elige una variante. Es el patrón estándar de Figma para este
caso.

### Qué se hizo, y por qué

**Opción B.** El argumento decisivo no es la elegancia: es que el marco del
diálogo es justo lo que se va a querer cambiar una vez —el ancho, la sombra, la
alineación del pie— y lo que no se puede permitir que quede distinto entre
pantallas. El cuerpo, en cambio, es distinto por definición en cada diálogo.
Separar lo que se repite de lo que cambia es exactamente lo que un componente
debe hacer.

El componente nuevo tiene tres propiedades: `Titulo`, `Descripcion` y `Cuerpo`.
Las dos primeras son texto; la tercera es la ranura. Los botones del pie son
instancias anidadas, así que su rótulo y su tipo se ajustan en cada uso sin
necesidad de exponer propiedades —el diálogo de retiro usa el botón de peligro,
el de descarga usa el primario—.

De paso se corrigió **D-02**: el pie ahora es un auto-layout alineado a la
derecha que ocupa el ancho completo, en vez de una franja de 280 px flotando
dentro del cuerpo. Y el diálogo pasó de 376 a 440 px de ancho, porque a 376 los
títulos de dos líneas eran la norma y no la excepción.

**El componente anterior no se borró.** Quedó renombrado como
`Dialogo — obsoleto (reemplazado el 3 sep 2026)` con la explicación en su
descripción. Borrarlo es decisión de quien lo creó, no de quien lo reemplaza.

---

## 3 · Las cuatro pantallas nuevas

### 11 y 12 · La vista del empleado

Hasta ahora las trece pantallas eran de administrador. Estas dos validan algo
que el diseño afirmaba pero no había demostrado: **que la barra lateral funciona
recortada por rol**.

El empleado ve cinco entradas —Mi ficha, Mis documentos, Mis contratos, Mis
solicitudes, Notificaciones— en vez de nueve, y las cuatro restantes se ocultan
sin dejar hueco. En la ficha desaparecen «Editar ficha» y «Registrar retiro», y
queda una sola acción: **Solicitar cambio de datos**. La pestaña «Historial de
cambios» tampoco está: la auditoría es del administrador.

La nota al pie de *Mi ficha* explica el mecanismo completo de CU-012, que es lo
que un empleado necesita saber al mirar un dato equivocado: los datos los
mantiene RRHH, se solicita la habilitación del campo, el administrador la
aprueba y entonces se puede editar durante el plazo concedido.

### 13 · Bandeja de notificaciones

Seis avisos de cuatro módulos distintos —contratos, documentos, solicitudes y
seguridad—, con el estado *sin leer* y *leída*. El pie recoge la regla de
CU-121: los avisos de vencimiento se generan con 30 días de anticipación, y esa
anticipación es configurable.

### 14 · Recuperar contraseña

Reutiliza el patrón de acceso de la 08 sin tocar una sola medida. La nota al pie
es lo importante: **el mensaje es el mismo exista o no una cuenta con ese
correo**. CU-128 lo justifica sin rodeos —responder «ese correo no está
registrado» convertiría la pantalla en un verificador de quién trabaja en la
empresa, accesible sin autenticación—. El enlace caduca a los 30 minutos y solo
sirve una vez.

---

## 4 · Verificación

Se auditaron las catorce pantallas con un guion que recorre todos los nodos:

| Comprobación | Resultado |
|---|---|
| Colores y bordes sin token | **0** |
| Tipografías fuera de Open Sans | **0** |
| Instancias colapsadas | **0** |
| Textos desbordados de su contenedor | **0** |
| Textos vacíos | **0** |
| Contraste WCAG AA (192 textos medidos) | **0 fallos** |

El contraste se midió con la fórmula de luminancia relativa de la WCAG,
resolviendo cada alias de variable hasta su primitiva y comparando cada texto
contra el primer ancestro con relleno: 4.5:1 para texto normal, 3:1 para texto
grande. Los tres componentes nuevos también quedaron sin un solo color literal.

---

## 5 · Qué sigue

1. **Reingreso (CU-127)** — cierra M02 junto con el retiro ya hecho.
2. **Catálogo de cargos y catálogos paramétricos (CU-131, CU-132)** — la última
   pieza de M02, y estrena un patrón de mantenimiento de catálogos que M03 y M05
   van a reutilizar.
3. **Mis documentos (CU-023, CU-027)** — completa la vista del empleado y cierra
   el frente de M03 en el diseño.
4. **Versiones históricas de un documento (CU-028)** y **catálogo de tipos de
   documento (CU-020)**.
5. **Registrar y renovar contrato (CU-031, CU-032)** — formulario, patrón ya
   resuelto en la 03.

Con eso quedarían diseñados por completo M01, M02, M03, M04 y M14, que es
exactamente el alcance de la Opción A del inventario de pantallas.
