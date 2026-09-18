# Estado del diseño — v1.5

**Proyecto:** SG de SST y RRHH – Recuca
**Fecha:** 3 de septiembre de 2026 · **Elaborado por:** Sofia Perez Vanegas
**Sustituye a:** Estado del diseño v1.4, del mismo día

---

## 1 · Pantallas — 20 marcos, 17 pantallas

| # | Pantalla | Casos de uso | Punto de corte |
|---|---|---|---|
| 01 | Listado de empleados | CU-016, CU-018 | Escritorio |
| 02 | Ficha del empleado | CU-009, CU-015 | Escritorio |
| 03 | Formulario de la ficha | CU-007, CU-008, CU-014 | Escritorio |
| 04 | Bandeja de solicitudes | CU-011 a CU-013 | Escritorio |
| 05 | Diálogo · descarga del perfil | CU-019 | Escritorio |
| 06 | Documentos del empleado | CU-021, CU-026, CU-028, CU-029 | Escritorio |
| 07 | Contratos del empleado | CU-031 a CU-033, CU-038 | Escritorio |
| 08 | Inicio de sesión | CU-001 | Los dos |
| 09 | Cambio obligatorio de contraseña | CU-129, RN-20 | Los dos |
| 10 | Diálogo · registrar retiro | CU-017 | Escritorio |
| 11 | Mi ficha | CU-010 | Móvil |
| 12 | Mis solicitudes | CU-012, CU-014 | Móvil |
| 13 | Bandeja de notificaciones | CU-120, CU-121 | Escritorio |
| 14 | Recuperar contraseña | CU-128 | Los dos |
| **15** | **Mis documentos** | **CU-023, CU-027** | **Móvil** |
| **16** | **Diálogo · registrar reingreso** | **CU-127** | **Escritorio** |
| **17** | **Catálogos paramétricos** | **CU-131, CU-132** | **Escritorio** |

---

## 2 · Las tres nuevas

### 15 · Mis documentos (móvil)

Completa la vista del empleado. Lo primero que se ve no es la lista: es la
**solicitud vigente**, porque es lo único que le habilita a cargar algo. RN-05 es
tajante —sin solicitud vigente el empleado no carga nada— y la pantalla lo dice
en vez de dejar que lo descubra fallando.

La tarjeta de la solicitud trae lo que CU-023 paso 2 exige mostrar: el tipo
pedido, la observación del administrador y los formatos admitidos. Y añade lo
que evita una pregunta previsible: **la fecha de vencimiento la registra
Recursos Humanos, no el empleado** (RF-DOC-03).

Debajo, el botón de solicitar carga (CU-024) y los cuatro documentos propios con
su estado.

### 16 · Diálogo · registrar reingreso (CU-127)

Es el espejo del retiro, y va sobre el listado porque ahí es donde el flujo
empieza: el administrador busca la cédula y el sistema detecta que corresponde a
alguien retirado. El filtro de la pantalla muestra la búsqueda por cédula y el
estado en «Todos», porque con el filtro por defecto —solo activos— el retirado no
aparecería.

El bloque de archivado es lo que hace útil el diálogo. RN-13 exige que la ficha
activa parta de cero, y eso significa que confirmar archiva doce documentos, dos
contratos y ocho novedades. El administrador tiene que verlo antes, no después.
La última línea cierra el temor razonable: **lo archivado se conserva y sigue
consultable** (CU-018, RN-19).

Es el tercer uso de la ranura del componente `Dialogo`. La decisión de rehacerlo
con cuerpo intercambiable ya se pagó sola.

### 17 · Catálogos paramétricos (CU-131, CU-132)

DEC-080 no solo dice que la pantalla administra diez catálogos y no nueve:
impone una condición —**que los agrupe y señale a qué módulo pertenece cada
uno**—, para que quien administra los del perfil sociodemográfico vea que
`ESTADO_CAMBIO_SGSST` es de otro sitio antes de tocarlo. La pantalla lo resuelve
con dos grupos rotulados y un aviso explícito bajo el segundo.

El pie recoge DEC-079 y RN-19: «Sin estudios» está desactivado, no se ofrece al
registrar, los empleados que lo tuvieran lo conservan, y se puede reactivar.

**Un ajuste de disposición que conviene saber.** El primer intento puso los diez
catálogos en un panel lateral de 320 px y la tabla al lado. No cabía: las
columnas de `Tabla / Fila` suman 960 px y el panel derecho quedaba en 752. Se
apiló: selector arriba a ancho completo, tabla debajo. Es la misma restricción
de DIS-02 —el dato se ajusta al ancho que la tabla ya tiene— aplicada al layout.

---

## 3 · Fundaciones: se cerró el pendiente de DEC-099

Ver `Fundaciones_recalculo_textos_de_color.md`. Las cuatro variantes «-texto» se
recalcularon contra `fondo/sutil`, el fondo claro más oscuro del sistema.

Y la auditoría posterior encontró **un quinto color con el mismo problema**: el
verde de marca usado como texto. `color/texto/marca` apuntaba a `verde/600`
(#3B836B), que da 4.52 sobre blanco pero **4.30 sobre el fondo de la aplicación**
—y ahí es donde vive el rótulo de la pestaña activa, en cinco pantallas—.

La corrección **no fue oscurecer el verde de marca**. Ese verde es también el
relleno del botón principal y del anillo de foco, donde cumple de sobra con
blanco encima. Se creó una primitiva aparte:

| Uso | Token | Valor |
|---|---|---|
| Rellenos: botón principal, anillo de foco | `verde/600` | #3B836B (sin cambio) |
| **Texto sobre fondos claros** | **`verde/700-texto`** | **#377B64** |

`color/texto/marca` apunta ahora a la segunda. Separar el color de relleno del
color de texto es la respuesta correcta cuando el mismo tono tiene que cumplir
dos requisitos distintos: 3:1 como relleno con texto encima, 4.5:1 como texto.

---

## 4 · Verificación

Auditoría sobre los **20 marcos**:

| Comprobación | Resultado |
|---|---|
| Colores y bordes sin token | **0** |
| Tipografías fuera de Open Sans | **0** |
| Instancias o textos colapsados | **0** |
| Textos desbordados | **0** |
| Textos vacíos | **0** |
| Contraste WCAG AA | **0 fallos sobre 925 textos** |

Esta vez se midieron **todos** los textos, también los que viven dentro de los
componentes: 925 frente a los 227 de la ronda anterior, que solo cubría lo
construido fuera de instancias. Ampliar el alcance de la auditoría es lo que
destapó el problema del verde de marca.

**Una excepción declarada.** El botón «Anterior» deshabilitado de la paginación
da 2.99:1. No es un fallo: la WCAG 2.1 excluye expresamente los componentes de
interfaz inactivos del requisito de contraste. El guion de auditoría lo detecta
y lo clasifica aparte en vez de silenciarlo.

---

## 5 · Qué sigue

Con estas tres, **M02 queda diseñado por completo** salvo el catálogo de cargos
(CU-131), que reutiliza la pantalla 17 con otro catálogo y no necesita marco
propio.

1. **Versiones históricas de un documento (CU-028)** y **catálogo de tipos de
   documento (CU-020)**: cierran M03 en escritorio.
2. **Registrar y renovar contrato (CU-031, CU-032)**: formulario, patrón ya
   resuelto en la 03. Cierra M04.
3. **Configurar la anticipación de avisos (CU-121)**: cierra M14.
4. Con eso quedarían diseñados M01, M02, M03, M04 y M14 al completo: el alcance
   de la Opción A del inventario de pantallas.
