# Decisión DEC-182 (28 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** FA-02 de CU-031 en M04 —
registrar un contrato histórico, ya terminado, para migración de datos.

El número (182) se tomó de `Indice_de_Decisiones`, que registraba 181 decisiones.

---

## DEC-182 — Se construye FA-02 de CU-031: contrato histórico ya terminado, reutilizando `Contrato.terminar()` sin duplicar reglas

**Estado:** Aceptada · **Fecha:** 28 de septiembre de 2026 · **Trazabilidad:**
RF-CON-01, RN-03, RN-11, DEC-097 (alcance recortado de M04), DEC-162 (M04
simplificado completo, deja FA-02 como brecha conocida y deliberada).

**Contexto.** Al retomar M04 para revisarlo en el navegador con datos reales,
Sofía pidió primero repasar qué quedaba pendiente del módulo antes de asumir
que solo faltaba la revisión manual. DEC-162 documentó dos huecos: CU-034 a
CU-036 (generar contrato desde plantilla, firma), bloqueados por la
dependencia externa de Viafirma (M15, sin resolver todavía); y FA-02 de
CU-031, que no dependía de nada externo — quedó fuera solo porque ningún
criterio de aceptación lo exigía. Sofía decidió cerrar FA-02 ahora.

**Decisión — una sola pieza de diseño: componer, no duplicar.**

`RegistrarContrato.ejecutar()` gana dos parámetros opcionales,
`motivoTerminacion` y `fechaTerminacionEfectiva`. Cuando llegan los dos,
construye el contrato con `Contrato.nuevo()` (nace VIGENTE, en memoria) y en
el mismo acto lo termina con `Contrato.terminar()` — el mismo método que ya
usa `RegistrarTerminacionDeContrato` (CU-038) — antes de guardarlo. Un solo
INSERT llega a la base, ya con el estado final `TERMINADO`, así que
`ex_contrato_sin_traslape` (que solo excluye por `WHERE estado = 'VIGENTE'`)
nunca ve pasar el contrato por vigente: un histórico puede solaparse en el
tiempo con el contrato vigente real del empleado sin chocar con la
restricción, que es exactamente el caso de uso de una migración de datos.

Consecuencia directa de reutilizar `terminar()` en vez de escribir una regla
nueva: FA-02 hereda sin código adicional las mismas validaciones de CU-038 —
el motivo no puede ser `RENOVACION` ni `RETIRO_DEL_EMPLEADO` (409
`MOTIVO_NO_DISPONIBLE`, los asigna el propio sistema) y la fecha efectiva no
puede ser anterior al inicio (409 `FECHA_ANTERIOR_AL_INICIO`). Lo único
nuevo es la coherencia del par: motivo y fecha llegan juntos o ninguno de
los dos (409 `TERMINACION_INCOMPLETA`), comprobado antes de abrir la
transacción.

Sin literal nuevo del Anexo H: sigue siendo un registro (`CONTRATO_REGISTRADO`),
no una terminación aparte; el asiento de auditoría gana los campos `estado`,
`motivoTerminacion` y `fechaTerminacionEfectiva` en su instantánea, para que
quede trazable que el contrato nació ya cerrado y con qué motivo.

`ContratoControlador.PeticionDeContrato` (el registro HTTP) gana los mismos
dos campos, opcionales; los reutiliza también `renovar`, que los ignora sin
tocarlos — mismo registro compartido que ya tenían las dos peticiones antes
de esta tanda.

**Frontend.** La pantalla «Registrar contrato» (CU-031) gana un interruptor
«Es un contrato histórico, ya terminado»; al marcarlo aparecen los campos de
motivo (mismo catálogo de cuatro valores que CU-038, `MOTIVOS_DE_TERMINACION_SELECCIONABLES`)
y fecha de terminación efectiva. La tarjeta de confirmación muestra el
estado terminado y esos dos datos cuando aplica.

**Verificado:** 5 pruebas HTTP nuevas conectadas como `recuca_app`
(`ContratosComoAplicacionTest`, `@Order(17)` a `@Order(21)`): registro
exitoso con estado `TERMINADO`; que el histórico no traslapa con el contrato
vigente real del mismo empleado (la prueba de la propia restricción de
exclusión); motivo sin fecha efectiva (`TERMINACION_INCOMPLETA`); motivo
`RENOVACION` a mano (`MOTIVO_NO_DISPONIBLE`, mismo criterio que CU-038);
fecha efectiva anterior al inicio. Suite completa de backend en verde: 359
pruebas de `recuca-arranque` (16 anteriores + 5 nuevas de `ContratosComoAplicacionTest`,
más el resto del sistema sin regresión) y 11/11 reglas de arquitectura.
Frontend `tsc`, `ng build` y `ng test` (133/133) limpios.

**Verificado también en el navegador real de Sofía, contra su backend local
con datos reales** (sesión vía Claude en Chrome, con su sesión iniciada por
ella): sobre el empleado de prueba (id 3, con un contrato vigente real
09/09/2026–30/09/2026), se registró un contrato histórico 2020-01-01 a
2020-06-30 con motivo «Mutuo acuerdo» y fecha efectiva 2020-06-15 — quedó
`Terminado` en la tarjeta de contratos de la ficha, sin tocar el vigente. Se
comprobó además el aviso de campos incompletos («Un contrato histórico
necesita el motivo y la fecha de terminación») al marcar el interruptor sin
completar motivo ni fecha.

**Nota al margen, sin relación con esta tanda:** al correr la suite completa
se encontró `AccionAuditableTest` (en `recuca-compartido`) fallando porque su
lista fija de literales esperados no incluye `MAPEO_IDENTIDAD_ASIGNADO`, que
ya existe en el enum `AccionAuditable` por el trabajo de M07 (DEC-173,
todavía sin comitear en el árbol de trabajo al momento de esta tanda). No se
tocó: pertenece al ciclo de M07, no a este, y esa decisión es de Sofía.

**Riesgo asumido.** Ninguno nuevo: mismo mecanismo de dominio que CU-038 ya
tenía probado, compuesto una vez más en vez de reescrito.
