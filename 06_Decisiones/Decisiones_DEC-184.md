# Decisión DEC-184 (30 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M07 — pantalla Angular de
CU-058 (mapeo de identidad) a partir del wireframe de Figma de DEC-181, y su
prueba HTTP (hasta ahora inexistente).

El número (184) se tomó de `Indice_de_Decisiones`, que registraba 183 decisiones.

---

## DEC-184 — CU-058 gana pantalla e historia de prueba: el backend de M07 (sin comitear desde la sesión anterior) tenía cero cobertura HTTP y ningún frontend

**Estado:** Aceptada · **Fecha:** 30 de septiembre de 2026 · **Trazabilidad:**
RF-ASI-03, DEC-171 a DEC-181 (arranque de M07), DEC-172/173 (literal de
auditoría `MAPEO_IDENTIDAD_ASIGNADO`), DEC-181 (wireframe de Figma).

**Contexto.** Sofía pidió cerrar M07 antes de abrir otro módulo. Antes de
construir se levantó el estado real: el backend de CU-058 (`MapearIdentificadorBiometrico`,
su controlador y sus tres adaptadores) ya estaba completo y compilando, pero
sin una sola prueba HTTP — DEC-173/178 solo documentan verificación manual
por API, nunca una suite automatizada — y sin ningún rastro de frontend: ni
ruta, ni servicio, ni pantalla. El wireframe de Figma de DEC-181 tampoco
quedó exportado al repositorio; se recuperó con `get_metadata`/`get_design_context`
contra el archivo real (`fileKey 3f8mZHl4QfI2va7SeJhi6M`, frame `2096:2`,
página Fundaciones), que seguía intacto en Figma.

De paso, corriendo la suite completa de backend para comprobar que nada se
había roto, se encontró que `AccionAuditableTest` (en `recuca-compartido`)
fallaba: su lista transcrita del Anexo H no incluía `MAPEO_IDENTIDAD_ASIGNADO`,
el literal que M07 ya usaba desde DEC-172. Se corrigió en la misma tanda.

**Decisión — tres piezas, todas nuevas.**

**1. Prueba HTTP nueva, `MapeoDeIdentidadComoAplicacionTest`** (14 casos,
conectada como `recuca_app`, DEC-133): listar (paso 2, con y sin
identificador), asignar un identificador nuevo, asignar el mismo dos veces
(no-op, sin auditoría repetida), FE-01 (identificador de otro empleado,
409 `IDENTIFICADOR_YA_ASOCIADO`, el mensaje nombra al otro), FE-02 (empleado
retirado, 409 `EMPLEADO_RETIRADO`), `EMPLEADO_INEXISTENTE`, 403 para un
empleado, auditoría (`MAPEO_IDENTIDAD_ASIGNADO`), pendientes agrupados por
identificador (paso 3), reproceso de eventos no resueltos al asignar (paso
7, sembrados directo en `asistencia.evento_acceso_no_resuelto` con
`carga_original` jsonb), y FA-02 (reasignar sin el bloqueo de FE-01).

**2. `nucleo/asistencia.ts`, servicio nuevo.** Espejo de
`MapeoDeIdentidadControlador`: `ConfiguracionDeMapeo`, `IdentificadorPendiente`,
`ResultadoDeAsignacion`, y los cuatro métodos (`listar`, `pendientes`,
`asignar`, `reasignar`).

**3. Pantalla `MapeoDeIdentidad`, tres paneles sobre el wireframe de
DEC-181** (`paginas/asistencia/mapeo-de-identidad/`): identificadores
pendientes con «Resolver» (precarga el identificador en el formulario de
abajo, no abre una pantalla aparte — son el mismo dato mirado dos veces);
asignar a un empleado, con el conflicto de FE-01 resuelto como una
encrucijada (`conflicto`, no un error de formulario) que ofrece «Reasignar
de todos modos» (FA-02) dentro del mismo aviso; y la tabla completa de
empleados con su identificador o la insignia «Sin asignar»
(`marca marca--neutro`, reutilizada de `tipos-documento`). Construida con
las clases ya existentes de `_base.scss` (`tarjeta`, `tabla`, `campo`,
`boton`, `aviso`, `rejilla`) en vez de las del wireframe: DEC-181 ya advertía
que el wireframe se había construido a mano, sin componentes propios de
botón o tabla en el archivo — la fuente de verdad visual del sistema es la
hoja de estilos del frontend, no la exportación de Figma.

**Ruta nueva** `/asistencia/mapeo-de-identidad` (solo administrador, mismo
guardián que el resto) y entrada de navegación «Mapeo de identidad».

**Verificado, en dos tandas.** Primero sin Docker (11/11 reglas de
arquitectura, frontend `tsc`/`ng build`/`ng test` 133/133) porque la máquina
había quedado con 3.8 GB libres tras el cierre forzado del backend por
presión de memoria. Liberada memoria (Sofía cerró aplicaciones, se
terminaron procesos `java`/`node` huérfanos de la tanda anterior), Docker
seguía arriba y se corrió la suite completa: **`MapeoDeIdentidadComoAplicacionTest`,
14/14**, y la suite entera de `recuca-arranque`, **373/373** (359 previas +
14 nuevas).

Llegar ahí exigió tres correcciones, todas descubiertas por la prueba misma,
no por lectura:
1. **`sesionPlena` del titular** no llamaba a `CrearCuentaDeEmpleado` antes
   de autenticar — copiado de memoria del patrón de `ContratosComoAplicacionTest`
   sin fijarse en que esa clase sí lo hacía. `CredencialesInvalidas` en el
   primer intento.
2. **El campo del mensaje de error es `detail`, no `mensaje`**
   (`ManejadorDeErrores` usa `ProblemDetail` de verdad, con `setDetail`);
   la prueba asumía el nombre por la costumbre de otras pruebas de este
   repo que nunca lo habían verificado literalmente.
3. **Contaminación entre casos de prueba:** reasignar el mismo identificador
   a un empleado que ya tenía OTRO identificador activo (de un caso
   anterior) deja a ese empleado con dos mapeos `ACTIVO` simultáneos —cosa
   que el dominio permite, un empleado puede tener más de un dispositivo—,
   y el `Map` de `listarParaConfiguracion()` se queda con uno arbitrario.
   Se corrigió usando un cuarto empleado limpio para el caso de FA-02, no
   el dominio.
4. **La limpieza compartida entre clases de prueba no conocía las tablas de
   M07** (mismo defecto de clase que DEC-158/163/164, ahora en la tabla
   que faltaba): `asistencia.evento_acceso_no_resuelto` referencia
   `asistencia.marcacion` con `ON DELETE RESTRICT`, y `BaseDeDatosDePruebasComoAplicacion`
   intentaba borrar `marcacion` sin haber borrado antes los eventos
   reprocesados que mi prueba dejaba apuntando a ella. Rompía en cascada
   **seis clases de prueba de otros módulos** que corrían después en el
   mismo contenedor compartido — no solo la mía. Se agregó `DELETE FROM
   asistencia.evento_acceso_no_resuelto` y `asistencia.mapeo_identidad` en
   el orden correcto.

**No verificado todavía:** la pantalla en un navegador real — ni por Sofía
ni contra datos reales, es la construcción de esta misma tanda.

**Riesgo asumido.** Ninguno nuevo: los cuatro defectos eran de la prueba y
de la limpieza compartida, no del código de producción, que quedó sin
tocar.
