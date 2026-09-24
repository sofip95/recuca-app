# Decisión DEC-169 (24 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** calendario a color en el calendario propio del empleado.

El número (169) se tomó de `Indice_de_Decisiones`, que registraba 168 decisiones.

---

## DEC-169 — Calendario mensual del propio empleado con color por tipo de novedad y verde para asistencia; el color se repite junto al nombre en los `<select>` de registrar/radicar

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
CU-051, CU-052, CU-054, DEC-166 (M05 completo), DEC-167 (calendario general,
de donde sale el mismo criterio visual).

**Contexto.** Sofía pidió que `CalendarioDeEmpleado` (`/empleados/:id/calendario`,
distinto del calendario general de DEC-167) mostrara también una cuadrícula
de mes como la del panel general, pero por empleado: cada tipo de novedad
con un color distinto, un verde para los días que sí tienen marcación
(«fue»), y ese mismo color junto al nombre del tipo en el `<select>` de
registrar/radicar. Aclaró explícitamente que la parte de ampliar qué puede
radicar el empleado (otro punto que había pedido en el mismo mensaje) queda
fuera: se mantiene la restricción de RF-AUS-06 (solo vacaciones y permiso).

**Decisión — tres piezas.**

**1. Una paleta de once colores, uno por tipo, más un verde reservado para
«asistió».** `COLOR_TIPO_NOVEDAD: Record<TipoDeNovedad, string>` y
`COLOR_ASISTENCIA` nuevos en `nucleo/ausentismo.ts`, para que los use
cualquier pantalla del módulo sin repetir la paleta. El verde
(`#36B37E`) se reserva exclusivamente para «hay marcación ese día» y no se
usa para ningún tipo de novedad, para que no se confundan «vino a trabajar»
con «tiene una novedad de algún tipo que por casualidad quedó verde».

**2. El calendario propio reutiliza el mismo cálculo de cuadrícula que el
general (DEC-167), extraído a funciones compartidas.** `mesActual`,
`diasDelMes` y `primerDiaDeSemana` vivían duplicadas en
`PanelGeneralDeAusentismo`; se movieron a `nucleo/ausentismo.ts` y las usan
los dos calendarios. Por cada día del mes visible: si hay una marcación ese
día, verde; si no, pero hay una novedad (`PENDIENTE` o `APROBADA`, nunca
`RECHAZADA` ni `CANCELADA_POR_RETIRO`) que lo cubre, el color de su tipo,
con un borde punteado si está `PENDIENTE` (para no confundir lo aprobado
con lo que todavía espera decisión); si no hay ninguna de las dos, la celda
queda neutra. Clic en un día muestra el detalle debajo —mismo patrón que el
calendario general—, incluido el caso de un día con marcación Y novedad a
la vez (el color muestra solo uno, verde por prioridad, pero el detalle
dice los dos).

**3. El mismo color junto al nombre del tipo en los tres `<select>` que
listan tipos de novedad** (`RegistrarNovedad`, `FichaRapidaDeEmpleado`,
`RadicarAusentismo`): cada `<option>` lleva `[style.color]` con el color de
su tipo y un punto (`●`) antepuesto al nombre. Es el límite real de lo que
un `<select>` nativo admite —no se puede anidar un `<span>` de color
dentro de una opción—, así que el color tiñe el texto entero de la opción
en vez de ir en un elemento aparte.

**Verificado:** `tsc --noEmit` y `ng build` limpios. Revisado en el
navegador real de Sofía (Claude en Chrome, con su sesión ya iniciada por
ella): el día con marcación se ve en verde, los días con permiso en el
color de «Permiso», la leyenda lista los once tipos con su punto de color,
y el detalle al hacer clic en un día muestra correctamente marcación y
novedad simultáneas. **No se pudo verificar visualmente el color dentro
del `<select>` desplegado**: los navegadores dibujan la lista desplegada de
un `<select>` nativo fuera del árbol de la página, y las herramientas de
automatización no la capturan en una captura de pantalla; el mecanismo es
el mismo enlace `[style.color]` ya confirmado en las celdas del calendario
y la leyenda, así que se da por buena la implementación sin la
confirmación visual directa de ese punto concreto.

**No hecho, a propósito:** la ampliación de qué tipos puede radicar el
empleado —Sofía pidió dejarla fuera de esta tanda, no es un olvido.

**Riesgo asumido.** Ninguno nuevo.
