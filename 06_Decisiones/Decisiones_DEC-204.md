# Decisión DEC-204 (17 nov 2026)

M13 queda cerrado: se construyen los reportes de asistencia y de ausentismos, y
la exportación no se construye. Lo pidió Sofía el 17 de noviembre, después de
cerrar M08 y M10 con la biblioteca (DEC-203).

---

## DEC-204 — Se construyen CU-116 y CU-117; CU-118-A no se construye (17 nov)

**Contexto.** DEC-097 dejó aplazado el resto de M13: el reporte de asistencia y
novedades (CU-116), el de ausentismos por periodo (CU-117) y la exportación a
Excel o PDF que los dos invocaban (CU-118-A). DEC-203 lo confirmó como lo
último que faltaba de M13, junto con M09.

Antes de construir se revisó qué existía, para no duplicarlo:

- El **consolidado general de CU-053** ya contaba, por empleado activo y por
  mes, los días con marcación y los días cubiertos por novedades. CU-116 es ese
  mismo consolidado llevado a un rango cualquiera, con la cédula, el desglose
  por tipo y los totales por cargo. El consolidado sigue en el panel general
  tal como estaba.
- El **calendario general de DEC-167** (`NovedadRepositorio.enElMes`) solo
  sirve para dibujar un mes y no trae cédula, cargo ni días. No se reutilizó.
- El **panel de indicadores de CU-047** ya sumaba días por tipo contando solo
  las novedades aprobadas. CU-117 aplica el mismo criterio.
- Las **vistas del esquema `reportes` (V10)**: `v_calendario_empleado` ya
  resolvía un día por marcación o por novedad aprobada, y CU-116 la lee
  directamente. No hizo falta ninguna migración.
- El **soporte de una novedad (CU-043)** se podía subir pero no descargar, y
  CU-117 paso 5 pide abrir el detalle «con su soporte documental». Era lo
  único que faltaba en M05.

**Decisión.**

1. **CU-116 y CU-117 se construyen en un módulo Maven nuevo,
   `recuca-reportes` (M13).** El módulo solo tiene `dominio` (el rango del
   reporte y los literales de tipo y estado) y `aplicacion` (tres casos de uso
   y dos puertos de lectura). No tiene entidades ni escribe nada. Se eligió un
   módulo propio por tres razones: DEC-057 pide un módulo por contexto; la nota
   de arquitectura de M13 dice que los reportes leen de los demás módulos y no
   escriben en ninguno; y CU-116 cruza M05 con M07. Los adaptadores JDBC viven
   en `recuca-arranque`. ArchUnit aísla el módulo en las dos direcciones: no
   depende de ningún otro contexto, y ningún módulo de negocio depende de él.
   Como el módulo repite los literales de tipo de novedad, una prueba de
   `recuca-arranque` comprueba que coincidan con los de M05.

2. **CU-117 · qué estados entran y cuáles suman.** La tabla muestra novedades
   en cualquier estado, con un filtro por estado, porque el caso de uso pide la
   columna «estado». Los totales y la distribución por causa (FA-02) suman solo
   las aprobadas, como en CU-047: las pendientes todavía no tienen días, y las
   rechazadas o canceladas no ocurrieron.

3. **CU-117 · una novedad que cruza el borde del periodo aporta sus días
   digitados completos.** Entran las novedades cuyo periodo toca el rango, y
   sus días no se recortan. Así lo exige el criterio 2 («los días totales
   coinciden exactamente con la suma de los días digitados») y RN-12, que
   prohíbe recalcular los días.

4. **CU-117 · periodos laborales (RN-13).** Por defecto solo entran las
   novedades del periodo laboral vigente de cada empleado, así que los
   retirados quedan fuera. Con «incluir periodos laborales anteriores» entran
   todos los periodos, y las filas de un periodo cerrado se marcan como tales
   (criterio 4).

5. **CU-116 · días calendario distintos dentro del rango.** Un día con varias
   marcaciones cuenta una vez, y un día cubierto por dos novedades aprobadas
   que se traslapan también, con el mismo criterio de CU-053. El desglose por
   tipo cuenta los días de cada tipo por separado. Solo entran los empleados
   activos (RN-11). FE-01: un periodo sin información devuelve igual una fila
   por empleado, con sus valores en cero. No hay columna de tardanza, días
   requeridos, cumplimiento, meta ni saldo (RN-17, RN-18, criterio 2).

6. **Un reporte abarca como máximo 366 días.** Es una cota para que un año mal
   tecleado no recorra toda la historia. El reporte anual del SG-SST
   (Resolución 0312 de 2019, artículo 30) cabe entero. Un rango invertido
   responde 409 `RANGO_INCOHERENTE`, y uno más largo, 409
   `RANGO_DEMASIADO_AMPLIO`.

7. **El soporte de una novedad se puede descargar, y la descarga se audita.**
   `GET /api/ausentismo/empleados/novedades/{id}/soporte/descargar` entrega el
   soporte vigente, o una versión anterior con `?numero=`. El soporte suele ser
   una incapacidad médica, que es dato de salud (artículo 5 de la Ley 1581), y
   el archivo sale del sistema; por eso se crea la acción
   `SOPORTE_DE_NOVEDAD_DESCARGADO`, con el mismo mecanismo de DEC-166. El
   código de enfermedad viaja descifrado solo en el detalle de la novedad,
   nunca en la tabla del reporte. Consultar el reporte o el detalle no se
   audita: es una consulta en pantalla, como el historial de CU-049.

8. **CU-118-A no se construye.** La exportación que la empresa necesita ya la
   da la caracterización de ausentismo RGH-008 (DEC-196): un Excel auditado con
   las novedades aprobadas del año, sus días, causas, diagnósticos e índices.
   Una segunda exportación de los mismos datos no aporta nada. Los dos reportes
   quedan en pantalla, sin botón de exportar, y FA-02 de CU-116 y FA-03 de
   CU-117 no se construyen. Es decisión de Sofía.

9. **CU-115 (reporte de vencimientos) sigue siendo opcional** y no se
   construye.

**Endpoints** (todos solo del administrador; el empleado recibe 403, RN-09):

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/api/reportes/ausentismos?desde&hasta[&tipo][&causaMedica][&estado][&cargoId][&area][&empleadoId][&incluirPeriodosAnteriores]` | CU-117 |
| GET | `/api/reportes/ausentismos/{novedadId}` | CU-117 paso 5 · detalle con código de enfermedad y versiones del soporte |
| GET | `/api/reportes/asistencia?desde&hasta[&cargoId][&area]` | CU-116, con los totales por cargo (FA-01) |
| GET | `/api/ausentismo/empleados/novedades/{novedadId}/soporte/descargar[?numero]` | Descargar el soporte (auditado) |

**Pantallas.** Entrada «Reportes» en el menú del administrador, justo después
de «Ausentismo», con dos pestañas: `/reportes/asistencia` (CU-116) y
`/reportes/ausentismos` (CU-117). Las dos abren con el mes en curso. En CU-116,
cada fila enlaza al calendario del empleado (CU-051), que ahora acepta `?mes=`
para abrir en el mes donde empieza el periodo del reporte.

**Qué sustituye.** Sustituye parcialmente a DEC-097 y a DEC-147 en lo que toca
a M13: CU-116 y CU-117 vuelven a este ciclo y se construyen, y CU-118-A queda
descartado. Con esto lo único aplazado es M09.

**Verificado.** 10 pruebas unitarias del módulo nuevo (rango, totales,
causa médica, FE-01 de los dos reportes, totales por cargo); 10 pruebas HTTP
conectadas como `recuca_app` (`ReportesComoAplicacionTest`: totales exactos con
una novedad que cruza el mes, periodos anteriores con un retirado, cada filtro,
FE-01, rangos inválidos, detalle con el código descifrado, descarga auditada
del soporte, días distintos con novedades traslapadas, ausencia de columnas de
jornada y 403 al empleado); 2 de sincronía de literales con M05; las reglas de
ArchUnit ampliadas. Suite completa del backend: 565 pruebas, 0 fallos (eran
543). Frontend: `ng build` sin errores y 139 pruebas (6 nuevas, de las
funciones del reporte).

**Verificado en vivo el 18 nov**, en Edge, contra el backend real reiniciado
con este código, solo con los empleados de prueba #3 y #47. Cada cifra se
contrastó contra la base:

- **CU-116, todo 2026:** el #3 tiene 15 días con marcación y 31 días cubiertos
  (permiso 7, licencia de paternidad 20, incapacidad común 4); el #47, 3 de
  permiso. Las cifras coinciden con un conteo directo en la base. Noviembre,
  que no tiene datos, da todas las filas en cero y sin columnas de desglose
  (FE-01). Los totales por cargo se muestran. El enlace «Calendario» abre
  `/empleados/3/calendario?mes=2026-01`, en enero.
- **CU-117, todo 2026, cédula del #3:** 4 novedades aprobadas, con 26 días
  hábiles y 32 totales: la suma exacta de lo digitado. La distribución por causa
  da paternidad 62,5 %, permiso 25 % e incapacidad 12,5 % (causa médica).
  «Solo causa médica» deja 1 fila. La cédula del #47 da 1 permiso con 2 días.
  En 2025 aparece el aviso de que no hay novedades (FE-01). Un periodo
  invertido y uno de más de 366 días muestran su error.
- **Detalle con soporte:** muestra la entidad expedidora y la versión vigente
  del soporte. La descarga entrega el PDF real (`soporte-prueba.pdf`), y la
  bitácora registra `SOPORTE_DE_NOVEDAD_DESCARGADO` sobre la novedad 4,
  empleado 3. Hay dos asientos porque el primer intento de capturar el archivo
  desde la consola falló después de que el servidor ya lo había entregado.

**Defecto encontrado en vivo y corregido:** con un periodo inválido, el error
aparecía pero debajo quedaba el reporte anterior, que ya no correspondía a los
filtros. Ahora el reporte se limpia, en las dos pantallas. La corrección pasó
`ng build` y las 139 pruebas, y se volvió a ver en el navegador el mismo 18 nov,
después de que Sofía iniciara sesión de nuevo (`ng serve` había recargado la
página): un periodo invertido en CU-117 y uno de más de 366 días en CU-116
muestran solo el error, sin tablas ni cifras, y al volver a un rango válido el
reporte reaparece.

**Periodos laborales anteriores, verificado en vivo con un empleado de prueba
nuevo** (18 nov, a pedido de Sofía): el #48, «Prueba Retiro Reportes M13»,
cédula 9999999988, se registró por la pantalla de alta. Se le registró una
licencia de luto del 12 al 13 de marzo de 2026 (2 días hábiles y 2 totales) y
se retiró por renuncia, con lo que su vínculo n.º 1 quedó cerrado.

- Antes del retiro, el reporte de marzo la mostraba sin marca.
- Después del retiro, sin la casilla, marzo da el aviso de que no hay novedades
  (RN-13: solo el periodo vigente).
- Con «Incluir periodos laborales anteriores» aparece con la marca «Periodo
  anterior», suma sus 2 días y es el 100 % de la distribución (criterio 4).
- En el reporte de asistencia de marzo el #48 ya no aparece (RN-11), y el #3,
  activo, sí.

El #48 queda en la base como empleado retirado de prueba.
