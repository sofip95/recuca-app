# Estado del diseño — v1.6

**Proyecto:** SG de SST y RRHH – Recuca
**Fecha:** 3 de septiembre de 2026 · **Elaborado por:** Sofia Perez Vanegas
**Sustituye a:** Estado del diseño v1.5, del mismo día

---

## 1 · El alcance de la Opción A queda diseñado

El inventario de pantallas de agosto propuso tres opciones y recomendó la
**Opción A**: entregar M01, M02, M03, M04 simplificado y M14 completos, de punta
a punta, dejando fuera M05, M07 y M11.

**Ese alcance está diseñado.** 24 marcos, 21 pantallas.

| Módulo | Pantallas | Estado |
|---|---|---|
| M01 · Seguridad y usuarios | 08, 09, 14 (con sus tres versiones móviles) | Completo |
| M02 · Gestión de empleados | 01, 02, 03, 04, 05, 10, 11, 12, 16, 17 | Completo |
| M03 · Gestión documental | 06, 15, 18, 19 | Completo |
| M04 · Contratos simplificado | 07, 20 | Completo |
| M14 · Notificaciones | 13, 21 | Completo |

Queda fuera lo que la Opción A dejó fuera: M05, M07 y M11.

Los marcos están ordenados por número de izquierda a derecha en la página
*Pantallas*, con las versiones móviles justo después de su equivalente de
escritorio. Capturas en `Capturas/`.

---

## 2 · Las cuatro nuevas

### 18 · Catálogo de tipos de documento (CU-020)

El catálogo es el mecanismo de extensibilidad de DEC-020: incorporar un
documento exigible nuevo no debe requerir desarrollo. La tabla muestra las tres
obligatoriedades del modelo —obligatorio, opcional y **condicionado al cargo**—
y cuántos cargos exigen cada tipo condicionado.

El aviso de arriba corrige la lectura más probable de la columna «Vigencia»: es
**orientativa**, viene del Anexo B y sirve de guía. La fecha de vencimiento real
la digita el administrador al cargar cada documento; no se calcula sola
(RF-DOC-03, DEC-013). Sin ese aviso, la columna parece configuración y no lo es.

El pie recoge lo que hace el desactivar: retira el tipo de las cargas nuevas sin
ocultar los documentos ya cargados con él, y conserva la exigencia para los
empleados que aún tengan un cargo desactivado.

### 19 · Versiones de un documento (CU-028)

Diálogo sobre la pantalla de documentos. Tres versiones del certificado de EPS,
con quién cargó cada una y cuándo. La nota dice lo único que hay que entender:
**cargar una versión nueva no borra la anterior** (RF-DOC-06, RN-19).

Cuarto uso de la ranura del componente `Dialogo`.

### 20 · Registrar o renovar contrato (CU-031, CU-032)

El aviso de arriba es la regla que más rechazos va a producir: **dos contratos
del mismo empleado no pueden traslaparse**, y un contrato vencido sigue
bloqueando el registro de otro hasta que se renueve o se termine expresamente
(DEC-031, CU-037 paso 5).

La ayuda del campo «Fecha de terminación» recoge FA-01 de CU-031: un contrato a
término indefinido no la lleva. Y la sección de renovación distingue lo que el
historial distingue: renovar enlaza con el contrato anterior; registrar uno
nuevo tras una terminación, no.

El pie separa dos cosas que se confunden: el contrato se guarda **sin firmar**.
Enviarlo a firma es un paso aparte (CU-035).

### 21 · Configuración de avisos (CU-121)

Los tres hitos de RF-NOT-07 —un mes, quince días y ocho días— con lo que el
modelo de datos ya distingue y la pantalla tenía que explicar: **«un mes» y
«treinta días» no son la misma aritmética**. El hito en meses se calcula sobre el
mismo día del mes anterior; el de días resta días de calendario (DEC-035).

La segunda sección no es configurable a propósito: enumera qué avisa y qué no
—los indefinidos y los documentos sin fecha no vencen, los retirados no avisan,
una ejecución perdida se recupera en la siguiente—. Está ahí porque es la
pregunta que sigue siempre a «¿por qué no me avisó?».

---

## 3 · Verificación

Auditoría sobre los **24 marcos**:

| Comprobación | Resultado |
|---|---|
| Colores y bordes sin token | **0** |
| Tipografías fuera de Open Sans | **0** |
| Instancias o textos colapsados | **0** |
| Textos desbordados | **0** |
| Textos vacíos | **0** |
| Contraste WCAG AA | **0 fallos sobre 1 159 textos** |

**El peor contraste de texto normal en todo el archivo es 4.52:1**, con el
mínimo en 4.5. Ese margen tan justo es la consecuencia de haber recalculado los
colores contra el fondo más oscuro: no sobra, pero no falta en ninguna pantalla.

### Un fallo que reapareció

La auditoría encontró **otra nota escrita en `color/texto/tenue`**, esta vez en
el pie del formulario de contrato: 3.19:1. Es la tercera vez que ese token se
usa para un texto que hay que leer.

El patrón ya está claro y conviene decirlo: `texto/tenue` está documentado como
«decorativo, nunca para leer», pero su nombre no lo dice y su aspecto es
exactamente el de una nota al pie. **La recomendación para las fundaciones es
renombrarlo** —`texto/decorativo`, por ejemplo— o eliminarlo, porque un token
que hay que recordar no usar es un token mal puesto. Queda anotado, no aplicado:
renombrar afecta al documento de fundaciones y merece hacerse aparte.

---

## 4 · Qué sigue

Con la Opción A cerrada, lo que queda no es diseño de pantallas sino decisión de
alcance. Las tres posibilidades, en orden de utilidad:

1. **Llevar el punto de control de octubre con esto en la mano.** El inventario
   proponía decidir sobre M05 cuando el ritmo real fuera un dato. Ahora hay 21
   pantallas diseñadas y verificadas: es un dato mejor que una estimación.
2. **Prototipar el flujo en Figma** —enlazar las pantallas con transiciones—
   para que la sustentación se recorra en vez de contarse. Cuesta poco sobre lo
   ya construido.
3. **Empezar M05 si entra en el alcance**, por CU-039 (radicar ausentismo) en
   móvil: es el caso de uso donde el celular más se justifica, porque el empleado
   radica desde donde esté.
