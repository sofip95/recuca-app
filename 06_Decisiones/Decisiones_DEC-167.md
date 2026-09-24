# Decisión DEC-167 (24 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** panel general de ausentismo, primera corrección tras la revisión en navegador de M05.

El número (167) se tomó de `Indice_de_Decisiones`, que registraba 166 decisiones.

---

## DEC-167 — Un solo panel general de ausentismo, con calendario mensual, indicadores, solicitudes pendientes, consolidado y búsqueda de empleado inline, reemplazando tres pantallas separadas

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
RF-AUS-07, CU-042, CU-047, CU-048, CU-053, DEC-166 (M05 completo, de donde
salen las tres pantallas que esta decisión fusiona).

**Contexto.** Primera revisión de M05 en el navegador real de Sofía. Pidió
dos cosas: (1) reportó que registrar una marcación manual la devolvía al
login —investigado, sin encontrar una causa en el código de esa acción; la
hipótesis más probable es la expiración de sesión por 30 minutos de
inactividad (`Sesion.INACTIVIDAD_MAXIMA`) coincidiendo con esa prueba,
pendiente de confirmar si se repite; y (2) pidió una sola pantalla de
administrador con un calendario grande, las métricas de ausentismo ahí
mismo, y un buscador de empleado desde el que ver y registrarle todo sin
cambiar de pantalla. Antes de rehacer nada se preguntó por tres decisiones
de forma (alcance total vs. adicional, resumen vs. nombres en cada celda,
inline vs. enlaces) para no construir la forma equivocada; Sofía confirmó
las tres opciones recomendadas.

**Decisión — cinco piezas de diseño.**

**1. Reemplazo total, no una pantalla más.** Las tres pantallas que existían
—`PanelDeAusentismo` (CU-047/048), `BandejaSolicitudesDeAusentismo`
(CU-041 paso 1 + CU-042) y `ConsolidadoGeneral` (CU-053)— se retiran del
todo (rutas, entradas de menú, componentes) y su contenido se reorganiza en
una sola pantalla, `PanelGeneralDeAusentismo`, en `/ausentismo`. Una sola
entrada de menú («Ausentismo») en vez de tres. `ResolverSolicitudDeAusentismo`
(la pantalla de aprobar/rechazar por id) también se retira: el diálogo de
aprobar/rechazar vive ahora inline en la lista de pendientes del panel,
mismo patrón que ya usaban `ContratosDelEmpleado` o `SolicitudesDeCarga`
para acciones puntuales sobre una fila.

**Lo que NO se retira:** `RegistrarNovedad` (`/empleados/:id/novedades/nueva`)
y `CalendarioDeEmpleado` (`/empleados/:id/calendario`) siguen existiendo,
alcanzables desde la tarjeta «Novedades y tiempos» de la ficha del
empleado. El panel general no sustituye ese camino —la ficha de un
empleado concreto sigue siendo su propio punto de entrada—, lo complementa
con un segundo camino más rápido para el uso diario: buscar y actuar sin
salir del panel.

**2. Un endpoint nuevo para el calendario general, no 30 peticiones por
mes.** `GET /api/ausentismo/calendario-general?mes=` (`ConsultarCalendarioGeneralMensual`,
`NovedadRepositorio.enElMes(YearMonth)`) trae en una sola consulta todas
las novedades **aprobadas** cuyo periodo toca el mes, con el nombre del
empleado ya resuelto en el servidor (une con `EmpleadosActivos`, mismo
patrón que `ConsultarConsolidadoGeneralMensual`). El cliente arma la
cuadrícula del mes y, por cada celda, filtra en memoria qué novedades cubren
ese día — aritmética de fechas sobre una lista que en la práctica nunca es
grande, no vale la pena una consulta por día. Mismo criterio de estado que
`vigentesEnFecha` (CU-048): solo lo `APROBADA`, no lo pendiente de decidir
— el calendario muestra ausencias confirmadas, no solicitudes en trámite.

**3. Celda con resumen, no con nombres.** Cada día de la cuadrícula muestra
un número (cuántas novedades lo cubren); al hacer clic se expande el
detalle con los nombres debajo del calendario. Con nombres directamente en
cada celda, un mes con varias ausencias el mismo día habría vuelto la
cuadrícula ilegible; el resumen mantiene el calendario compacto y el detalle
aparece bajo demanda.

**4. Todo inline en `FichaRapidaDeEmpleado`, un componente hijo reutilizable
dentro del panel.** Busca por cédula (CU-042) y, sin navegar, muestra el
historial (CU-049), el saldo de vacaciones con su ajuste (CU-045), un
formulario compacto de registrar novedad/incapacidad (CU-040/044, mismo
mecanismo de advertir-sin-bloquear por traslape que la pantalla dedicada) y
uno de marcación manual (CU-054, mismo mecanismo de advertir-sin-bloquear
por marcación de dispositivo existente). Reescribe en línea la misma lógica
que `RegistrarNovedad`/`CalendarioDeEmpleado` ya tienen como pantallas
propias, en vez de extraerla a un servicio compartido: los formularios
inline son deliberadamente más compactos (sin el encabezado con avatar, sin
tarjeta de confirmación aparte) porque el contexto ya es «ya sé quién es,
solo quiero registrar algo rápido», distinto del contexto de la pantalla
dedicada.

**5. El indicador y el consolidado quedan atados al mismo mes visible del
calendario, no a un rango independiente.** `panelDeIndicadores(desde, hasta)`
se llama con el primer y el último día del mes que el calendario muestra;
navegar de mes en el calendario recarga también los indicadores. El
consolidado general del mismo mes queda como sección colapsable al final
del panel (oculta por omisión: es la tabla más pesada de las cinco
secciones y no todos los días hace falta abrirla).

**Sobre el cierre de sesión reportado.** Se revisó `MarcacionManualControlador`,
`RegistrarMarcacionManual` y `RegistroDeMarcacionManualAdaptador` completos:
el único `DELETE` de esa ruta está correctamente limitado a
`asistencia.marcacion` de ese empleado y esa fecha (`origen = 'MANUAL'`), no
hay nada en el camino que pueda invalidar una sesión. `FiltroDeSesion` solo
responde 401 —el único código que el cliente traduce en cierre de sesión,
`interceptorDeErrores`— cuando `ValidarSesion` encuentra el token expirado,
inexistente o la cuenta deshabilitada; ninguna de las tres depende de qué
endpoint se llame. Queda como hipótesis sin confirmar hasta que se repita
con el detalle del código de estado real.

**Verificado:** compilación limpia de backend y frontend
(`mvn compile`/`ng build`) tras cada pieza; 1 prueba HTTP nueva
(`calendarioGeneral`, sobre `AusentismoComoAplicacionTest`) que confirma
que el mes de las vacaciones aprobadas del empleado A aparece con su
nombre y estado `APROBADA`. Suite completa de backend pendiente de
confirmar en verde tras esta tanda (ver commit).

**No verificado todavía:** ni por Sofía en su navegador —esta es
precisamente la corrección de lo que sí revisó—, ni `ng test`, ni el
tamaño de la cuadrícula del calendario en 390 px con muchos días con
ausentes (el CSS usa `grid-template-columns: repeat(7, ...)` con
`aspect-ratio: 1`, sin comprobar visualmente si el número queda legible en
una celda tan pequeña en móvil).

**Riesgo asumido.** El panel general no repagina ni limita el número de
novedades que trae por mes: para un mes con muchísimas novedades aprobadas
(volumen que hoy no existe en el sistema) la respuesta y el cálculo en
memoria del cliente crecerían sin límite — aceptable para el volumen actual
del proyecto, documentado por si el consolidado o el calendario general
necesitan paginar en el futuro.
