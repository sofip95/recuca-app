# Decisiones DEC-151 a DEC-153 (22 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de CU-131 (cargos) y
CU-132 (catálogos paramétricos) — la última pieza que faltaba para cerrar M01 y
M02 de punta a punta en el frontend.

Los números (151 a 153) se tomaron de `Indice_de_Decisiones`, que registraba 150
decisiones. Antes de escribir código se leyeron la especificación de M02, los
cuatro controladores y casos de uso del backend (`CargoControlador`,
`AdministrarCargos`, `CatalogoControlador`, `AdministrarCatalogosParametricos`) y
la captura 17 de diseño; se reportaron cuatro ambigüedades y Sofía las decidió el
22 de septiembre, las cuatro como se recomendó — una de las cuatro recomendaciones
resultó estar mal fundada y se corrigió sola, por una prueba automática: ver
DEC-152.

---

## DEC-151 — Cargos y catálogos: dos entradas de menú, diálogo propio para crear y editar, sin ampliar el contrato del backend

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Construida;
comprobada por HTTP como `recuca_app` y en pantalla con API simulada, a 1366 y
390 px — ver «Qué se comprobó y qué no».** · **Trazabilidad:** CU-131, CU-132
(pasos 2 a 10, FA-01, FA-02, FE-01, FE-02), RN-19, DEC-079, DEC-114 ·
**Afecta a:** `nucleo/catalogos-admin.ts` (nuevo),
`paginas/seguridad/cargos/*` (nuevo), `paginas/seguridad/catalogos/*` (nuevo),
`app.routes.ts`, `armazon.ts`. **No cambia el backend.**

**Decisiones de fondo (las cuatro que Sofía tomó).**

1. **Menú.** Dos entradas nuevas, «Cargos» y «Catálogos», junto a las que ya
   existen (Inicio, Empleados, Solicitudes, Roles, Bitácora) — consistente con
   que cada caso de uso de administración tiene su propia entrada, en vez del
   botón escondido que muestra la captura 17.
2. **Los diez catálogos, no nueve.** Ver DEC-152: esto era una recomendación mal
   fundada que la prueba automática corrigió antes de que llegara a construirse
   mal.
3. **Columna «Última modificación».** Se omite: ni `FilaDeCargo` ni `FilaDeValor`
   traen esa fecha, y no se amplía el contrato del backend en esta pieza (mismo
   criterio que DEC-146).
4. **Verificación de las escrituras.** Contra una base desechable de
   Testcontainers (`CargosYCatalogosComoAplicacionTest`), no contra la base local
   de Sofía: un cargo o un valor de catálogo de prueba, a diferencia de un
   empleado ficticio, quedaría para siempre en los desplegables que ve cualquiera
   que registre un empleado (RN-19, no se elimina).

**Lo construido.** Dos pantallas con el mismo patrón: tabla (`.tabla` de
`_base.scss`, como el listado de empleados) y el diálogo de confirmación propio
(DEC-114) con un formulario de dos campos para crear y editar. «Desactivar» y
«Reactivar» son botones de la fila, sin diálogo de confirmación adicional —a
diferencia de CU-017, no son irreversibles: DEC-079 ya permite reactivar—.
Ninguna de las dos pantallas usa `type="number"` en sus campos (DEC-111): el de
orden es `type="text" inputmode="numeric"`, con el mismo patrón que ya usa
`personasACargo` en la ficha del empleado.

**Qué se comprobó y qué no (22 sep).**

| Comprobación | Resultado |
|---|---|
| `ng build` y `ng test` | Sin errores; un aviso de presupuesto de estilos en `armazon.scss` (4,02 kB, tope de aviso 4 kB, tope de error 8 kB) — ver DEC-153. **133 pruebas** (129 previas + 4 nuevas: la función pura que agrupa los catálogos por módulo) |
| **`CargosYCatalogosComoAplicacionTest`, por HTTP como `recuca_app`, 21 pruebas** | Crear, listar (con `empleadosAsignados`), duplicado (409 con la restricción traducida), renombrar, desactivar, reactivar, 403 para un empleado, 405 en `DELETE` — los dos casos de uso, cargo y valor de catálogo. FE-04 (advertencia sin bloquear) comprobado creando y desactivando un valor de ETNIA de verdad. DEC-075 comprobado leyendo el literal exacto que quedó en la bitácora (`TURNO_DESACTIVADO`, no el genérico) |
| **Pantalla en Edge, a 1366 y 390 px, con la API simulada** | Crear, duplicado (mensaje del servidor dentro del diálogo), desactivar, reactivar; los chips agrupados por módulo; la advertencia de FE-04 visible tras desactivar un valor oficial; la nota de «otro módulo» visible al elegir el catálogo de SG-SST |

**Revisión manual de Sofía (22 de septiembre).** Sofía revisó las dos pantallas
en el navegador contra el backend real y las dio por buenas, «todo bien»; no
detalló qué acciones concretas probó (crear, duplicado, desactivar, reactivar,
los grupos de catálogos). Esa revisión cubre lo que la decisión 4 dejó
deliberadamente sin comprobar por Claude —crear o desactivar contra la base
real, que Claude evitó a propósito para no dejar datos de prueba en los
desplegables (RN-19)—, pero no sustituye el detalle caso por caso de la tabla de
arriba.

**Lo que NO está comprobado, y conviene saberlo.**

- **Qué acciones concretas recorrió Sofía**: no se detallaron. Lo comprobado
  caso por caso, con evidencia, es lo de la tabla de arriba (HTTP como
  `recuca_app` y pantalla con API simulada).
- **Que el cambio se propague a un empleado real** (FA-02: renombrar un cargo se
  refleja en todos los que lo tienen asignado): la prueba automática no llega a
  crear un empleado con el cargo renombrado y comprobar su ficha; se confía en
  que el backend ya lo hace (es el mismo dato, no una copia) y en
  `CatalogosDeM02Test`, que sí lo cubre como `recuca_migracion`.
- **Sin diseño en Figma propio**: la disposición sigue la captura 17 (chips +
  tabla) para catálogos, y un patrón inventado —sin precedente visual— para
  cargos, porque la captura 17 solo le dedica un botón.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Una sola pantalla «Catálogo» con botón a cargos (como la captura 17) | Menos descubrible que una entrada propia; el resto del menú ya no sigue ese patrón (Roles y Bitácora tienen la suya) |
| Diálogo de confirmación aparte para desactivar/reactivar | Es reversible (DEC-079); pedir confirmación para algo que se deshace con un clic más sería fricción sin beneficio, a diferencia del retiro de un empleado (CU-017), que si es costoso de deshacer |
| Verificar las escrituras contra la base local de Sofía | Dejaría cargos y valores de prueba visibles para siempre en los desplegables reales (RN-19) |

**Consecuencia.** M01 y M02 quedan con frontend completo, dieciséis de dieciséis
casos de uso en M02 y los seis de M01 que corresponden a este ciclo. Es el primer
punto natural para un lanzamiento de `develop` a `main` (queda a decisión de
Sofía, no se hace aquí).

**Riesgo asumido.** Ninguno nuevo distinto de los ya conocidos por el patrón
(sin diseño propio, verificación por API y no en pantalla real).

---

## DEC-152 — Corrección: son DIEZ catálogos, no nueve — DEC-080 ya lo había decidido, y una prueba automática lo atrapó antes de construir mal

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Construida y
verificada; corrige una recomendación equivocada de la misma sesión.** ·
**Trazabilidad:** DEC-080 (21 ago 2026), CU-132 paso 2 y criterio 6 ·
**Afecta a:** `nucleo/catalogos-admin.ts`, `paginas/seguridad/catalogos/*`,
`CargosYCatalogosComoAplicacionTest`.

**Contexto — el error, dicho sin suavizarlo.** Al reportar las ambigüedades de
esta tanda, se le presentó a Sofía la pregunta de si la pantalla debía mostrar
los nueve catálogos de `CODIGOS_DE_CATALOGO` (el conjunto que ya usa la ficha del
empleado) o los diez que trae la captura 17, con la **recomendación de los
nueve**, razonando que la captura parecía «de un borrador anterior del modelo de
datos» porque le faltaba «Género» y traía «Uso del tiempo libre» —que
efectivamente no es un catálogo—. Sofía aceptó la recomendación.

Esa recomendación no había leído `06_Decisiones/Decisiones.md`, donde **DEC-080,
del 21 de agosto, ya había resuelto exactamente esta pregunta**: la tabla
`catalogo_parametrico` tiene diez filas desde que DEC-040 añadió
`ESTADO_CAMBIO_SGSST` (los estados del flujo de gestión del cambio de M10) sobre
el mismo mecanismo genérico, y DEC-080 decidió que CU-132 administra los diez,
agrupados, con el módulo de cada uno señalado — la opción B de esa decisión,
elegida explícitamente sobre la opción A («mostrar solo nueve») porque esconder
un catálogo administrable de la única pantalla que administra catálogos
reproduciría el problema que el mecanismo genérico existe para evitar.

**Cómo se atrapó.** La primera versión de `CargosYCatalogosComoAplicacionTest`
afirmaba `assertThat(...).isEqualTo(9)` contra `GET /api/empleados/catalogos` y
`isEqualTo(404)` contra `ESTADO_CAMBIO_SGSST`. Las dos fallaron: el backend
devolvió 10 catálogos y 200, no 404. La prueba automática, no una relectura
manual, fue lo que reveló el error — es exactamente el motivo por el que DEC-133
exige estas pruebas.

**Decisión.** Se sigue DEC-080 al pie de la letra. `catalogos-admin.ts` acepta
cualquier código de catálogo como `string` (no el tipo cerrado `CodigoCatalogo`
de nueve valores, que habría dejado el décimo sin forma de administrarse), y la
pantalla agrupa los catálogos en «M02 · Gestión de empleados» y «Otros módulos
del sistema» — sin que el backend diga a qué módulo pertenece cada uno, por el
único hecho cierto disponible: si el código está entre los nueve que la ficha ya
usa, o no. Se corrigieron la prueba automática (ahora exige diez, y añade una
prueba explícita de que `ESTADO_CAMBIO_SGSST` es administrable con sus cinco
valores precargados) y la documentación de la pregunta hecha a Sofía.

**Por qué se documenta el error y no solo la corrección.** El protocolo de esta
sesión pide leer antes de recomendar. Aquí se recomendó sin haber revisado el
registro consolidado de decisiones más allá del índice resumen, y la
recomendación llegó a proponerse a Sofía antes de que la prueba la desmintiera.
No causó ningún cambio de código incorrecto —se corrigió antes de construir la
pantalla—, pero es el tipo de fallo que vale más anotar que callar.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Dejarlo en nueve, ya que Sofía había aceptado la recomendación | La aceptación se basó en información incompleta que la sesión misma proporcionó; DEC-080 sigue vigente y no se ha sustituido |
| Pedir el color/etiqueta de módulo al backend | Cambio de backend para un dato que hoy se puede derivar del único hecho ya conocido (los nueve códigos de M02); alcance mayor del que esta pieza pidió |

**Consecuencia.** `CargosYCatalogosComoAplicacionTest` pasa de 20 a 21 pruebas.
Ninguna otra pantalla se ve afectada: `CODIGOS_DE_CATALOGO` sigue siendo el
conjunto correcto para la ficha del empleado, que nunca debió incluir
`ESTADO_CAMBIO_SGSST` (ningún campo de la ficha lo usa).

**Riesgo asumido.** Ninguno nuevo: es la decisión que ya estaba tomada, aplicada
correctamente por primera vez en el frontend.

---

## DEC-153 — La barra de navegación inferior se desplaza, en vez de aplastar el texto, a partir de siete entradas

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Construida y
verificada en pantalla, a 390 px.** · **Trazabilidad:** DEC-104 (nueve entradas
previstas), DEC-115 (el armazón crece de a una línea) · **Afecta a:**
`compartido/armazon/armazon.scss`.

**Contexto.** `.armazon__entrada-inferior` usaba `flex: 1` sin `overflow-x` en su
contenedor: con cinco entradas o menos se repartían el ancho sin problema, pero
al llegar a siete (Cargos y Catálogos, esta tanda) el texto se apretó hasta
solaparse a 390 px — se vio en la revisión visual, no se supuso. El comentario
que ya tenía `.armazon__lateral` («hoy caben dos de sobra, pero DEC-104 describe
nueve: que desborde la barra y no la página») nunca se aplicó a la barra
inferior, que es donde el problema apareció primero por ser la más angosta.

**Decisión.** `.armazon__inferior` gana `overflow-x: auto`; cada
`.armazon__entrada-inferior` pasa de `flex: 1` (se encoge para caber) a
`flex: 1 0 auto` con un ancho mínimo y `white-space: nowrap` (no se encoge por
debajo de su contenido). Con pocas entradas el resultado es idéntico a hoy —se
siguen repartiendo el ancho—; con más de las que caben, la barra se desplaza
horizontalmente en vez de aplastar el texto. Es la misma solución que ya tenía
la barra lateral, aplicada por fin donde DEC-104 ya avisaba que haría falta.

**Verificado.** Captura a 390 px antes (texto solapado, «Empleados» y
«Solicitudes» pegados) y después (separados, con desplazamiento disponible para
llegar a «Bitácora»).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Reducir el tamaño de letra a partir de seis entradas | Sigue sin escalar a las nueve que DEC-104 prevé, y una letra más pequeña en una barra táctil es un problema de accesibilidad nuevo |
| Mover Cargos y Catálogos detrás de un botón «Más» | Cambia la decisión de menú de DEC-151 (dos entradas propias) que Sofía ya tomó esta misma tanda |

**Consecuencia.** `ng build` deja un aviso de presupuesto de estilos en este
archivo (4,02 kB contra un tope de aviso de 4 kB; el de error es 8 kB, lejos). No
se recortó código funcional para bajar de esos 17 bytes.

**Riesgo asumido.** Ninguno nuevo.
