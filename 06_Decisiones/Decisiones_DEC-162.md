# Decisión DEC-162 (23 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M04 simplificado
completo (CU-031, CU-032, CU-033, CU-037, CU-038).

El número (162) se tomó de `Indice_de_Decisiones`, que registraba 161 decisiones.

---

## DEC-162 — M04 simplificado construido de punta a punta: registrar, renovar, historial, terminar y verificar vencimientos de contratos

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-CON-01 a RF-CON-05, RF-NOT-01, RF-NOT-07, RN-03, RN-07, RN-11, RN-13,
RN-14, RN-18, RN-19, DEC-097 (alcance recortado: M04 simplificado, sin
CU-034/035/036), DEC-156 (notificación de solo registro), DEC-161
(precedente de M03/CU-030).

**Contexto.** M04 simplificado es el segundo módulo de este bloque de
trabajo: CU-031 (registrar contrato), CU-032 (renovar), CU-033 (consultar
historial), CU-037 (detectar próximos a vencer, SYS) y CU-038 (registrar
terminación). Quedan fuera CU-034 (generar desde plantilla), CU-035 (enviar
a firma digital) y CU-036 (administrar plantillas): dependen del flujo de
firma de M15, y DEC-097 los excluyó explícitamente de este ciclo — «los tres
casos de uso de M04 que generan el contrato desde plantilla dependen del
flujo de firma de M15. Retirarlos no es una elección de tiempo sino la
consecuencia de retirar aquello de lo que cuelgan».

**Decisión — cinco piezas de diseño.**

**1. Nuevo módulo Maven `recuca-contratos`, con sus propios tipos duplicados.**
Mismo patrón que `recuca-documental`: `CargoId`, `ActorDeLaOperacion` y
`PeriodoLaboralVigenteDelEmpleado` se declaran otra vez en
`co.recuca.contratos`, aunque ya existan versiones casi idénticas en M02 y
M03. No es descuido: si M04 importara el `CargoId` de M02, dependería de él
y la frontera entre contextos (Arquitectura.md §3) dejaría de existir. El
puerto `CargoDelCatalogo` (RF-CON-05: el área se deriva del cargo) sigue el
mismo precedente diminuto que DEC-066.

**2. Un solo adaptador implementa dos puertos idénticos a la vez, en
`recuca-arranque`.** `PeriodoLaboralVigenteDelEmpleadoAdaptador` ya
resolvía el puerto de M03 con una consulta SQL directa, sin pasar por
`PeriodoLaboralRepositorio` de M02. Como M04 necesita exactamente la misma
consulta, la misma clase implementa ahora las dos interfaces —una por
módulo, por la regla de fronteras— en vez de duplicar el adaptador. Solo
`recuca-arranque` puede depender a la vez de dos contextos, así que es
también el único sitio donde esa economía es legítima.

**3. `HitosDeAnticipacion` se extrajo a `recuca-compartido`.** CU-030 (M03)
ya tenía sus propios tres hitos (un mes, quince días, ocho días) y su
aritmética como una clase privada. Con CU-037 como segundo consumidor real
—no hipotético—, mantenerlos duplicados habría sido exactamente lo que
DEC-045 ya advirtió: «replicarla por contexto duplicaría cuatro veces el
mismo motor de vencimientos». Se movieron a `co.recuca.compartido.dominio
.HitosDeAnticipacion`, y `VerificarVencimientosDocumentales` se actualizó
para usarlos en vez de su copia local.

**4. Un solo disparador programado llama a los dos módulos.**
`VerificacionDeVencimientosDocumentalesProgramada` (CU-030) se renombró a
`VerificacionDeVencimientosProgramada` y ganó una segunda llamada, a
`VerificarVencimientosDeContratos` (CU-037). Arquitectura.md dice que «un
solo motor de vencimientos… sustituye a los procesos programados por
módulo»: con dos módulos que verificar, esta clase es ya ese punto único
—un `@Scheduled`, una llamada por módulo dentro de él—, no dos disparadores
independientes coincidiendo por casualidad en el mismo horario. Cada
llamada atrapa sus propios fallos no controlados para que el fallo de una
verificación no impida que la otra se ejecute.

**5. La fecha efectiva de terminación del contrato anterior, en una
renovación, es la fecha de inicio del contrato nuevo.** `ck_contrato_terminacion`
exige que todo contrato no vigente tenga `fecha_terminacion_efectiva`; CU-032
no especifica qué valor usar para el anterior cuando se renueva. Se decidió
que sea la fecha de inicio del nuevo contrato: es el punto en el que la
continuidad del vínculo pasa de uno a otro, y es el único valor que el paso
4 del caso de uso ya obliga a comparar contra la terminación pactada del
anterior — no exige un campo nuevo que el administrador tuviera que
diligenciar aparte. Documentado explícitamente porque el propio texto de
CU-032 no lo resuelve y una lectura distinta era igual de defendible.

**Un hallazgo de scope, no de código, igual al de DEC-161 y DEC-160:**
`ConsultarFichaDeEmpleado.BLOQUES_PENDIENTES` (M02) todavía listaba
`"contratos (M04)"`. Con el módulo construido, se retiró de la lista —mismo
criterio que ya se aplicó a `"documentos (M03)"` en DEC-161—: dejarlo habría
hecho que la ficha mostrara a la vez la tarjeta real de contratos y un
marcador de «pendiente» que ya no es cierto. CU-034 a CU-036 (generación de
documentos y firma) siguen sin existir, pero eso no es un bloque aparte que
la ficha deba anunciar: es, sencillamente, una acción que todavía no existe
dentro del bloque de contratos ya construido.

**FA-02 de CU-031 (registrar un contrato histórico ya terminado, para
migración de datos) no está construido.** Ningún criterio de aceptación lo
exige, y soportarlo habría obligado a que el formulario de alta también
pidiera motivo y fecha efectiva de terminación — campos que hoy solo tienen
sentido en CU-038. Se deja anotado como brecha conocida y deliberada.

**Consecuencia.** El ciclo de M04 queda construido: dominio (`Contrato`,
con `renovarComoNuevo` y `terminar` como únicas mutaciones posibles), puerto
(`ContratoRepositorio`), cinco casos de uso, persistencia JPA
(`ContratoEntidad` sobre `contratos.contrato`, ya existente desde V5),
controlador (`ContratoControlador`, dos prefijos como en M03), una escotilla
operativa (`POST /api/contratos/verificaciones-de-vencimiento`, mismo
razonamiento que la de M03: forzar la verificación sin esperar a las 6 a. m.,
y la única vía de probar esa escritura por HTTP, DEC-133), y tres pantallas
Angular (registrar, renovar, más la tarjeta «Contratos» de la ficha con
terminar inline). `ex_contrato_sin_traslape`, `ck_contrato_indefinido` y
`ck_contrato_fijo` ya estaban traducidos en `TraduccionDeRestricciones`
desde una tanda anterior, anticipando este módulo.

**Verificado:** 16 pruebas HTTP nuevas conectadas como `recuca_app`
(`ContratosComoAplicacionTest`), cubriendo el registro, el traslape, los
tipos indefinidos, la renovación con cambio de cargo (el anterior conserva
el suyo), la terminación (el empleado sigue activo, sin contrato vigente),
y el rechazo del motivo `RENOVACION` a mano; suite completa de backend en
verde (315 pruebas, incluida la extensión de `ReglasDeArquitecturaTest` a
la frontera de M04); frontend `tsc`, `ng build` y `ng test` (133/133)
limpios.

**No verificado todavía por Sofía**, igual que M03: sin credencial de
sesión disponible en esta conversación. CU-037 (el `@Scheduled` real, en su
ventana de las 6 a. m.) tampoco se ha visto correr solo, por el mismo motivo
que CU-030: se probó completo por el disparador manual, que ejecuta
exactamente el mismo caso de uso.

**Riesgo asumido.** Ninguno nuevo. La decisión de la fecha efectiva de
terminación en una renovación (punto 5) es la única donde el texto de
CU-032 admitía más de una lectura razonable; se documenta explícitamente
para que una revisión futura sepa que fue una elección, no un descuido.
