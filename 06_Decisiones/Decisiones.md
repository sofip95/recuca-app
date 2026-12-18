# Registro de Decisiones — SG de SST y RRHH "Recuca"

**Última actualización:** 17 dic 2026 · **Documento fuente:** Análisis de Requisitos v3.1 · **Total:** 211 decisiones (DEC-001 a DEC-215).

Este archivo registra las decisiones de negocio y de arquitectura tomadas durante el proyecto, con su justificación y sus consecuencias. Cada decisión es inmutable: si se revierte, no se borra — se marca como *Sustituida* y se crea una nueva entrada.

**Formato:** ADR ligero (contexto → decisión → consecuencias).

  -------------------------------------------------------------------------------------
  **Estado**                     **Significado**
  ------------------------------ ------------------------------------------------------
  Aceptada                       Vigente y trazada a un requisito del documento

  Propuesta                      Recomendación técnica aún no aprobada por el cliente

  Sustituida                     Reemplazada por una decisión posterior
  -------------------------------------------------------------------------------------

## Cómo está armado este registro

Hasta el 21 de agosto de 2026 este registro se escribía a mano y llegaba a DEC-081. Desde entonces cada tanda de trabajo escribió su propio extracto (`Decisiones_DEC-NNN_a_DEC-MMM`) y el registro dejó de crecer. El 12 de noviembre de 2026 se completó así:

- **Parte I (DEC-001 a DEC-081):** el texto que este registro ya tenía, sin cambios. Solo se movió al final la sección «Decisiones pendientes de tomar», que se actualizó.
- **Parte II (DEC-082 a DEC-215):** cada extracto **copiado completo y en orden**, sin volver a redactarlo, para no introducir errores de copia. Por eso cada tanda conserva su propio estilo y sus secciones de contexto («Qué se construyó», «Lo que no se verificó»). Cada una dice de qué archivo sale.
- **DEC-174 a DEC-181** nunca tuvieron extracto: su texto completo es la fila del índice, y así se copia.

Los extractos siguen en `06_Decisiones/` y siguen siendo válidos; este registro los reúne. **El número de una decisión nueva se sigue tomando de `Indice_de_Decisiones.md`**, y una decisión nueva entra aquí en el mismo acto en que se escribe su extracto.

**Números asignados dos veces (14 sep 2026).** DEC-097 a DEC-100 se usaron a la vez en el backend de M02 y en el diseño en Figma. Las de M02 conservan su número (Parte II, extractos de agosto); las de Figma se renumeraron a DEC-103, DEC-104, DEC-105 y DEC-107. La explicación completa está en la tanda DEC-103 a DEC-110.

### Origen de cada tanda

| Decisiones | Origen del texto |
|---|---|
| DEC-001 a DEC-081 | Este registro desde el 21 ago 2026 (Parte I) |
| Decisiones de diseño — DEC-082 a DEC-087 | `Extractos_por_tanda/Decisiones_DEC-082_a_DEC-087.docx` |
| Decisiones de diseño — DEC-088 a DEC-091 | `Extractos_por_tanda/Decisiones_DEC-088_a_DEC-091.docx` |
| Decisiones de diseño — DEC-092 a DEC-096 | `Extractos_por_tanda/Decisiones_DEC-092_a_DEC-096.docx` |
| Decisiones de diseño — DEC-097 a DEC-099 | `Extractos_por_tanda/Decisiones_DEC-097_a_DEC-099.docx` |
| Decisiones de diseño — DEC-100 y DEC-101 | `Extractos_por_tanda/Decisiones_DEC-100_a_DEC-101.docx` |
| Decisión DEC-102 | `Extractos_por_tanda/Decisiones_DEC-102.docx` |
| Decisiones DEC-103 a DEC-110 (14 sep 2026) | `Decisiones_DEC-103_a_DEC-110.md` |
| Decisiones DEC-111 a DEC-114 (14 sep 2026) | `Decisiones_DEC-111_a_DEC-114.md` |
| Decisiones DEC-115 a DEC-121 (16 sep 2026) | `Decisiones_DEC-115_a_DEC-121.md` |
| Decisiones DEC-122 a DEC-126 (16 sep 2026) | `Decisiones_DEC-122_a_DEC-126.md` |
| Decisiones DEC-127 a DEC-131 (18 sep 2026) | `Decisiones_DEC-127_a_DEC-131.md` |
| Decisiones DEC-132 a DEC-134 (18 sep 2026, segunda tanda) | `Decisiones_DEC-132_a_DEC-134.md` |
| Decisión DEC-135 (18 sep 2026, tercera tanda) | `Decisiones_DEC-135.md` |
| Decisiones DEC-136 a DEC-140 (21 sep 2026) | `Decisiones_DEC-136_a_DEC-140.md` |
| Decisión DEC-141 (21 sep 2026) | `Decisiones_DEC-141.md` |
| Decisiones DEC-142 a DEC-143 (21 sep 2026) | `Decisiones_DEC-142_a_DEC-143.md` |
| Decisión DEC-144 (21 sep 2026) | `Decisiones_DEC-144.md` |
| Decisiones DEC-145 a DEC-146 (21 sep 2026) | `Decisiones_DEC-145_a_DEC-146.md` |
| Decisión DEC-147 (21 sep 2026) | `Decisiones_DEC-147.md` |
| Decisiones DEC-148 a DEC-150 (21 sep 2026) | `Decisiones_DEC-148_a_DEC-150.md` |
| Decisiones DEC-151 a DEC-153 (22 sep 2026) | `Decisiones_DEC-151_a_DEC-153.md` |
| Decisión DEC-154 (22 sep 2026) | `Decisiones_DEC-154.md` |
| Decisiones DEC-155 y DEC-156 (22 sep 2026) | `Decisiones_DEC-155_a_DEC-156.md` |
| Decisión DEC-157 (22 sep 2026) | `Decisiones_DEC-157.md` |
| Decisión DEC-158 (22 sep 2026) | `Decisiones_DEC-158.md` |
| Decisión DEC-159 (22 sep 2026) | `Decisiones_DEC-159.md` |
| Decisión DEC-160 (22 sep 2026) | `Decisiones_DEC-160.md` |
| Decisión DEC-161 (23 sep 2026) | `Decisiones_DEC-161.md` |
| Decisión DEC-162 (23 sep 2026) | `Decisiones_DEC-162.md` |
| Decisión DEC-163 (23 sep 2026) | `Decisiones_DEC-163.md` |
| Decisión DEC-164 (23 sep 2026) | `Decisiones_DEC-164.md` |
| Decisión DEC-165 (23 sep 2026) | `Decisiones_DEC-165.md` |
| Decisión DEC-166 (23 sep 2026) | `Decisiones_DEC-166.md` |
| Decisión DEC-167 (24 sep 2026) | `Decisiones_DEC-167.md` |
| Decisión DEC-168 (24 sep 2026) | `Decisiones_DEC-168.md` |
| Decisión DEC-169 (24 sep 2026) | `Decisiones_DEC-169.md` |
| Decisión DEC-170 (24 sep 2026) | `Decisiones_DEC-170.md` |
| Decisiones DEC-171 a DEC-173 (24 sep 2026) | `Decisiones_DEC-171_a_DEC-173.md` |
| Decisiones DEC-174 a DEC-181 (24 y 25 sep 2026) | `Indice_de_Decisiones.md, Bloque 35` |
| Decisión DEC-182 (28 sep 2026) | `Decisiones_DEC-182.md` |
| Decisión DEC-183 (30 sep 2026) | `Decisiones_DEC-183.md` |
| Decisión DEC-184 (30 sep 2026) | `Decisiones_DEC-184.md` |
| Decisiones DEC-185 a DEC-187 (13 oct 2026) | `Decisiones_DEC-185_a_DEC-187.md` |
| Decisiones DEC-188 a DEC-189 (14 oct 2026) | `Decisiones_DEC-188_a_DEC-189.md` |
| Decisiones DEC-190 a DEC-196 (19 oct a 9 nov 2026) | `Decisiones_DEC-190_a_DEC-196.md` |
| Decisiones DEC-197 a DEC-198 (12 nov 2026) | `Decisiones_DEC-197_a_DEC-198.md` |
| Decisión DEC-199 (12 nov 2026) | `Decisiones_DEC-199.md` |
| Decisiones DEC-200 a DEC-201 (13 nov 2026) | `Decisiones_DEC-200_a_DEC-201.md` |
| Decisión DEC-202 (13 nov 2026) | `Decisiones_DEC-202.md` |
| Decisión DEC-203 (17 nov 2026) | `Decisiones_DEC-203.md` |
| Decisión DEC-204 (17 nov 2026) | `Decisiones_DEC-204.md` |
| Decisión DEC-205 (23 nov 2026) | `Decisiones_DEC-205.md` |
| Decisión DEC-206 (26 y 27 nov 2026) | `Decisiones_DEC-206.md` |
| Decisión DEC-207 (1 dic 2026) | `Decisiones_DEC-207.md` |
| Decisión DEC-208 (1 dic 2026) | `Decisiones_DEC-208.md` |
| Decisión DEC-209 (2 dic 2026) | `Decisiones_DEC-209.md` |
| Decisión DEC-210 (9 dic 2026) | `Decisiones_DEC-210.md` |
| Decisión DEC-211 (15 dic 2026) | `Decisiones_DEC-211.md` |
| Decisión DEC-212 (17 dic 2026) | `Decisiones_DEC-212.md` |
| Decisión DEC-213 (17 dic 2026) | `Decisiones_DEC-213.md` |
| Decisión DEC-214 (17 dic 2026) | `Decisiones_DEC-214.md` |
| Decisión DEC-215 (18 dic 2026) | `Decisiones_DEC-215.md` |

# Parte I · Análisis, diseño y seguridad (DEC-001 a DEC-081)

## DEC-001 — El identificador único del empleado es la cédula

**Fecha:** 16 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-01, RF-EMP-02

**Contexto.** La empresa maneja empleados con nombres homónimos y necesita un identificador natural estable.

**Decisión.** El número de cédula es la clave de negocio del empleado. Se admiten nombres duplicados; no se admiten cédulas duplicadas.

**Consecuencias.** Habilita la búsqueda por cédula en toda la aplicación (RF-AUS-02). En el modelo de datos se recomienda **no** usar la cédula como clave primaria física, sino como clave única indexada, con un identificador técnico interno como PK: protege frente a correcciones de digitación y evita propagar un dato personal por todas las tablas relacionadas (Ley 1581 de 2012, principio de minimización).

## DEC-002 — Los contratos no se sobrescriben

**Fecha:** 16 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-03, RF-CON-02

**Decisión.** Toda renovación crea un registro nuevo enlazado al anterior mediante autorreferencia.

**Consecuencias.** El historial contractual es reconstruible en cualquier momento. Obliga a que las consultas de "contrato vigente" filtren siempre por estado y fecha, nunca por "el último registro".

## DEC-004 — QR y quiz de capacitaciones nativos, no Google Forms

**Fecha:** 23 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-CAP-04 a RF-CAP-06

**Decisión.** El mecanismo de QR y cuestionario se construye dentro del sistema.

**Justificación.** Google Forms reintroduciría el ciclo manual de exportar respuestas y relacionarlas con cada empleado — exactamente el problema que el proyecto busca eliminar. La generación de códigos QR es funcionalidad sencilla con librerías estándar.

**Consecuencias.** Asistencia y resultados quedan vinculados automáticamente al empleado y a la capacitación.

## DEC-005 — El ciclo de vida de la cuenta de acceso deriva del estado del empleado

**Fecha:** 30 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-11, RN-13, RN-14, RF-USR-11, RF-USR-12

**Contexto.** Debía definirse qué ocurre con la cuenta de acceso al retirar a un empleado y qué ocurre si esa persona reingresa.

**Decisión.**

1.  El registro del retiro **deshabilita de inmediato y automáticamente** la cuenta. Solo los empleados en estado *activo* pueden tener cuenta habilitada.

2.  La deshabilitación **no elimina** la cuenta ni sus registros de auditoría; el histórico se conserva y es consultable por el administrador.

3.  El reingreso **reactiva el registro existente** asociado a la cédula (DEC-001) y rehabilita la cuenta, exigiendo nueva contraseña. No se crea un empleado nuevo.

4.  Los **procesos operativos se reinician**: al deshabilitarse la cuenta se cancelan las solicitudes en curso y se cierran las sesiones activas; el reingreso no arrastra solicitudes, saldos ni obligaciones documentales del periodo anterior. El alcance exacto de ese reinicio se precisa en **DEC-009**.

**Consecuencias arquitectónicas.** El módulo de empleados no debe invocar directamente al módulo de seguridad: eso acoplaría la capa de dominio a un detalle de infraestructura de autenticación y violaría el principio de inversión de dependencias. Se resuelve publicando un **evento de dominio EmpleadoRetirado** (y su simétrico EmpleadoReintegrado), al que se suscriben los manejadores de seguridad, solicitudes y sesiones. Detalle en Arquitectura.md.

**Riesgo residual.** La cancelación automática de solicitudes es irreversible desde la perspectiva del usuario. Se mitiga conservando las solicitudes canceladas con estado explícito (cancelada por retiro) y trazabilidad completa, en lugar de eliminarlas.

## DEC-006 — Registro manual de la duración y el saldo de las novedades de ausentismo

**Fecha:** 30 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-12, RN-16, RN-17, RF-AUS-05, RF-AUS-09, RF-AUS-13

**Contexto.** La versión 2.0 preveía cálculo automático de días de vacaciones y de días totales de cada novedad. El cliente determinó que el administrador digita esa información.

**Decisión.**

1.  El sistema **no calcula** la duración de las novedades: días hábiles y días totales son digitados por el administrador al registrarlas.

2.  El **saldo de vacaciones** existe como dato pero es 100 % manual: el administrador lo registra y lo edita libremente. El sistema no lo causa, no lo prorratea ni lo descuenta automáticamente.

3.  El sistema conserva sus responsabilidades de **almacenar, sincronizar y consolidar** el dato registrado.

**Alternativas descartadas.** Se propuso un modelo de saldo con descuento automático sobre un valor digitado por el administrador; el cliente optó por el control manual completo, priorizando flexibilidad operativa sobre automatización.

**Consecuencias.**

- *Positiva:* elimina del backend todo motor de reglas de causación de vacaciones y el calendario de días hábiles y festivos colombianos. Reduce de forma significativa la complejidad y el alcance de la fase 3.

- *Negativa:* el sistema no puede validar ni advertir sobre duraciones legalmente incorrectas en licencias de duración tasada por ley (maternidad, paternidad, luto). **La responsabilidad del cumplimiento normativo recae en el administrador** (RN-16) y así queda constancia. Registrado como riesgo en §13 del documento de requisitos.

- Se anula el caso de uso CU-046 (*Calcular automáticamente días de vacaciones*).

## DEC-007 — El retiro se bloquea si existen firmas digitales pendientes

**Fecha:** 30 jul 2026 · **Estado:** ~~Sustituida por DEC-009 el 31 jul 2026~~ · **Trazabilidad:** RN-15 *(derogada antes de emitirse)*

**Motivo de la sustitución.** La regla entraba en contradicción con RN-14: si el retiro cancela automáticamente todos los procesos en curso, no tiene sentido que un proceso en curso lo bloquee. El cliente determinó que el retiro debe poder registrarse en cualquier momento. Se conserva esta entrada por trazabilidad; la decisión vigente es DEC-009.

*Contenido original de la decisión sustituida:*

**Contexto.** DEC-005 deshabilita la cuenta en el instante del retiro, pero RF-AUS-11 exige adjuntar carta y liquidación y RF-FIR-01 exige que el empleado firme digitalmente los documentos que lo requieran. Si la cuenta se cierra primero, esos documentos quedan sin poder firmarse.

**Decisión.** Se valida como **precondición del retiro** que no existan documentos del empleado pendientes de firma. El administrador debe resolverlas antes: completarlas o anularlas.

**Alternativas descartadas.**

- *Prescindir de firma digital en los documentos de retiro:* trasladaba el proceso al papel, en contra del objetivo del proyecto.

- *Acceso restringido temporal tras el retiro:* obligaba a mantener una cuenta habilitada para un empleado inactivo, contradiciendo RN-11 y ampliando la superficie de exposición de datos personales.

**Consecuencias.** Requiere un caso de uso nuevo, **CU-125 — Anular solicitud de firma pendiente**, sin el cual la regla puede producir un bloqueo permanente si el empleado se niega a firmar o ya no está disponible. La anulación debe quedar registrada con motivo y responsable.

## DEC-008 — Política de credenciales y sesiones alineada a OWASP

**Fecha:** 30 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-05 a RF-USR-12, RNF Seguridad

**Contexto.** El documento v2.0 no contemplaba recuperación de contraseña, política de complejidad, expiración de sesión ni bloqueo por intentos fallidos. El sistema almacena información de salud, categoría de dato sensible bajo el artículo 5 de la Ley 1581 de 2012.

**Decisión.** Se incorporan al alcance: cambio de contraseña propia, recuperación autogestionada por correo con enlace de un solo uso y vigencia limitada, restablecimiento por el administrador, política de contraseñas con almacenamiento mediante función de derivación de clave con sal, bloqueo temporal por intentos fallidos, y expiración de sesión por inactividad.

**Justificación.** Cubre OWASP Top 10 A07 (*Identification and Authentication Failures*) y A02 (*Cryptographic Failures*), y es condición necesaria —no suficiente— para sostener el deber de seguridad del artículo 4(g) de la Ley 1581 de 2012.

**Consecuencias.** Añade tres casos de uso a M01 (CU-128, CU-129, CU-130). El correo electrónico pasa a ser un canal crítico para la recuperación de acceso, no solo para adjuntos: si un empleado no tiene correo registrado válido, solo podrá recuperar acceso mediante el administrador (RF-USR-07).

## DEC-009 — Retiro sin precondiciones y reingreso con ficha activa desde cero

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Sustituye a:** DEC-007 · **Trazabilidad:** RN-13, RN-14, RF-EMP-10, RF-AUS-11, RF-USR-11

**Contexto.** DEC-007 bloqueaba el retiro mientras existieran firmas pendientes. El cliente identificó que esa restricción contradice RN-14: si el retiro cancela todos los procesos en curso, ninguno de ellos debería impedirlo. Adicionalmente precisó que, al reingresar, el empleado debe aparecer con sus datos de registro únicamente, sin la documentación del vínculo anterior.

**Decisión.**

1.  **El retiro no tiene precondiciones bloqueantes.** Puede registrarse en cualquier momento. Las solicitudes de actualización, cargas de documentos, ausentismos pendientes de aprobación y documentos pendientes de firma se cancelan automáticamente (RN-14).

2.  Se **elimina la regla de bloqueo por firmas pendientes** y se anula el caso de uso CU-125.

3.  **Al reingresar, la ficha activa parte solo con los datos de registro** del Anexo D. Documentos, contratos, novedades, capacitaciones, saldos y solicitudes del periodo anterior **se archivan como periodo laboral cerrado**: dejan de mostrarse en la ficha activa y no se arrastran al nuevo vínculo. El empleado debe cargar de nuevo toda la documentación exigida por su cargo.

**Alternativa evaluada y descartada: eliminación física de la información.** El cliente planteó que los documentos "se eliminan" al retirar al empleado. Se implementó **archivado** en lugar de **borrado físico** porque la eliminación es incompatible con obligaciones legales vigentes:

- El **Decreto 1072 de 2015, artículo 2.2.4.6.13** —de cumplimiento obligatorio para este proyecto— exige conservar determinados registros del SG-SST por un **mínimo de veinte (20) años contados desde el cese de la relación laboral**, entre ellos los conceptos de los exámenes médicos de ingreso, periódicos y de retiro, y los perfiles epidemiológicos de salud. Borrarlos al registrar el retiro sería precisamente el momento en que nace la obligación de conservarlos.

- La **Ley 1581 de 2012** reconoce al titular el derecho de supresión, pero ese derecho **no procede cuando existe un deber legal o contractual de conservación**. La existencia del deber del Decreto 1072 desplaza aquí la supresión.

- El borrado destruiría además la trazabilidad exigida por RN-07 y contradiría RN-03 (los contratos no se eliminan), RF-DOC-06 (versiones históricas), RN-04 (visibilidad histórica de los retirados) y el criterio de aceptación de §16 sobre historial contractual sin pérdida de información.

**Consecuencia práctica.** Desde el uso diario la diferencia es imperceptible: en ambos modelos, el empleado que reingresa aparece con la ficha limpia y debe recargar su documentación. La diferencia está en si la información anterior sigue existiendo en el archivo histórico, al que solo llega el administrador mediante consulta explícita.

**Confirmado por el cliente el 31 jul 2026.** Se adopta el archivado como modelo definitivo. Se refuerza en consecuencia el RNF de Retención documental del documento de requisitos.

## DEC-010 — El sistema registra la asistencia, no evalúa cumplimiento

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-17, RN-18, RF-ASI-01 a RF-ASI-03, RF-TIE-01 a RF-TIE-04

**Contexto.** El cliente confirmó que **ninguno de sus empleados tiene horario, jornada mínima ni días de asistencia establecidos**. La v2.0 asumía lo contrario: detección de tardanzas contra un horario por cargo, detección de ausencias injustificadas por falta de marcación, alertas automáticas, y una "meta de días del mes" contra la cual calcular un saldo.

**Decisión.** El control de asistencia pasa de **motor de cumplimiento** a **bitácora de consulta**.

1.  Se sincronizan y almacenan los registros de acceso de Hikvision, y se muestran por empleado y por mes.

2.  El sistema **no** determina puntualidad, ausencia injustificada, cumplimiento de jornada ni saldo de días: no existe referencia contra la cual compararlos (RN-17).

3.  Los registros de Hikvision **no generan alertas ni novedades automáticas** (RN-18). Toda novedad —vacaciones, incapacidad, licencia, incluso ausencia injustificada— la registra manualmente el administrador, coherente con DEC-006.

4.  Se eliminan del alcance el saldo final de días, la detección de tardanzas, la detección de ausencias injustificadas, las alertas de asistencia y la trazabilidad de días trabajados frente a días requeridos, junto con la regla que la sostenía.

**Consecuencias.**

- *Positiva:* elimina del alcance el motor de reglas de asistencia, el calendario laboral, la configuración de horarios por cargo y el cálculo de saldos. Anula siete casos de uso.

- *Positiva:* reduce sustancialmente el riesgo de la integración Hikvision — ya no hay lógica de negocio que dependa de la fidelidad de las marcaciones, solo almacenamiento.

- *Negativa:* el sistema pierde capacidad de control disciplinario automatizado. Si la empresa formaliza horarios más adelante, esta decisión deberá revisarse.

- **Sin efecto** sobre las alertas de vencimiento de contratos, documentos, exámenes médicos y capacitaciones (RF-NOT-01 a RF-NOT-05), que se mantienen íntegras.

**Precisiones posteriores (31 jul 2026).**

- **Horas trabajadas por día:** se conservan (RF-ASI-02). Calcular la diferencia entre marcaciones no requiere jornada de referencia. Es informativo: no se interpreta como cumplimiento.

- **Ausencia injustificada:** se conserva como tipo del Anexo E, de **registro manual**. Aplica cuando existía un compromiso puntual de asistencia y el empleado no se presentó sin motivo.

- **"Días perdidos"** del panel de indicadores: suma de los días digitados por el administrador en cada novedad. Es el insumo del indicador de **ausentismo por causa médica** que exige el artículo 30 de la Resolución 0312 de 2019.

- **Prioridad de Hikvision:** se mantiene en *Should have*.

## DEC-011 — Unificación en el módulo "Novedades y Tiempos"

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** §6.4 y §6.5 del documento, RN-08, RN-17

**Contexto.** Tras DEC-010, la Consola de Tiempos quedó sin lógica propia: derogados el saldo final y la meta de días, solo le restaban vistas de datos que ya viven en Gestión de Ausentismos y en el registro de Hikvision.

**Decisión.** Se fusionan en un único módulo llamado **Novedades y Tiempos**, con dos vistas: *registro de novedades* (§6.4) y *calendario y consolidado* (§6.5).

**Alternativas evaluadas.**

- *"Control de Tiempos":* descartada. El verbo *controlar* promete exactamente la capacidad eliminada en DEC-010.

- *"Gestión de Ausentismos":* descartada como nombre del módulo por quedarse corta; el módulo también muestra marcaciones y horas diarias.

**Restricción normativa respetada.** El término *ausentismo* se conserva como concepto técnico de la taxonomía (Anexo E), del modelo de datos y del indicador de gestión, porque el artículo 30 de la Resolución 0312 de 2019 exige llevar el indicador de **ausentismo por causa médica**.

**Consecuencias.** Los prefijos **RF-AUS** y **RF-TIE se conservan** por trazabilidad. Los módulos del catálogo pasan de 15 a 14: M06 se absorbe en M05. Los casos de uso CU-051 a CU-054 se reasignan a M05 conservando su identificador.

## DEC-012 — Consolidación del documento en la versión 3.0

**Fecha:** 31 jul 2026 · **Estado:** Aceptada

**Contexto.** Las decisiones DEC-005 a DEC-011 se tomaron en una misma ronda de validación, y el documento de requisitos había ido acumulando requisitos marcados como derogados junto a los vigentes.

**Decisión.** Se consolida todo en una **versión 3.0** limpia:

1.  Los requisitos y reglas sin efecto **se eliminan del cuerpo del documento**, en lugar de quedar marcados como derogados.

2.  Los identificadores se **renumeran de forma contigua**, sin huecos.

3.  Las versiones intermedias 2.1 a 2.4 se **funden en una sola entrada 3.0** del control de versiones.

4.  La historia de los cambios reposa en este registro de decisiones, no en el cuerpo del documento de requisitos. El documento dice qué es el sistema; este archivo dice por qué.

**Correspondencia de identificadores.**

  ------------------------------------------------------------------------------------
  **Antes**                                    **Ahora**
  -------------------------------------------- ---------------------------------------
  RN-06 (días trabajados vs. requeridos)       Eliminada

  RN-07 a RN-19                                RN-06 a RN-18 (desplazamiento de uno)

  RF-TIE-02 (saldo final)                      Eliminado

  RF-TIE-03, RF-TIE-04, RF-TIE-05              RF-TIE-02, RF-TIE-03, RF-TIE-04

  RF-ASI-03 a RF-ASI-06                        Eliminados

  RF-ASI-07 (confirmación técnica de la API)   RF-ASI-03
  ------------------------------------------------------------------------------------

**Consecuencia.** A partir de esta versión, cualquier requisito nuevo pasa por una versión documentada y aprobada antes de implementarse.

## DEC-013 — Vencimientos digitados, alertas uniformes y asistencia por QR autenticada

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-DOC-03, RF-DOC-07, RF-NOT-07, RF-CAP-01, RF-CAP-05, RF-CAP-10, RF-CAP-11

**1. La fecha de vencimiento se digita, no se deriva.** Al cargar un documento, el formulario pide nombre, archivo, una casilla que indica si el documento tiene vencimiento y, si está marcada, la fecha. Se descartó calcular la fecha a partir de una vigencia configurada en el tipo de documento: los certificados externos traen su propia fecha impresa y derivarla obligaría a crear tipos artificiales para cada caso particular.

*Consecuencia:* el Anexo B deja de ser configuración y pasa a ser una **tabla de referencia** que orienta al administrador.

**2. Una sola anticipación para todas las alertas.** Un mes, quince días y ocho días antes del vencimiento, aplicable por igual a documentos, contratos, exámenes médicos y capacitaciones. El aviso de un mes se calcula sobre el mismo día del mes anterior; los otros dos en días calendario.

**3. La asistencia por QR exige sesión iniciada.** El QR llega por correo, abre el sistema y, si no hay sesión, solicita autenticación antes de la pantalla de confirmación. La asistencia se registra a nombre del usuario autenticado.

*Justificación:* sin autenticación bastaría reenviar el correo para que un tercero marcara asistencia por otro, y la evidencia de capacitación perdería valor probatorio ante una auditoría del SG-SST.

*Controles complementarios:* **RF-CAP-10** limita el escaneo a una ventana de validez; **RF-CAP-11** conserva el registro manual por parte del administrador.

## DEC-014 — Conservación indefinida: el sistema no borra nada

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-19, RNF Retención documental, RF-DOC-04, RN-05, RF-SS-04

**Contexto.** Quedaba abierto definir los tiempos de retención por tipo documental. Es una cuestión distinta del vencimiento: un examen ocupacional vencido y de un empleado ya retirado sigue siendo exigible en una inspección durante veinte años.

**Decisión.** El sistema **conserva de forma indefinida** y **no contempla ningún proceso de purga**, automático ni manual. Se cierra el pendiente por vía de supresión: no hay política de retención que definir porque no hay borrado.

**Justificación.** El almacenamiento es barato; destruir por error un registro exigible en una inspección del Ministerio del Trabajo, no. La conservación indefinida cubre con holgura el mínimo de veinte años del artículo 2.2.4.6.13 del Decreto 1072 de 2015 sin obligar a clasificar cada tipo documental por su plazo legal.

**Inconsistencia detectada y resuelta.** RF-DOC-04, RN-05 y RF-SS-04 permitían al administrador *eliminar* documentos y planillas, lo que contradecía la conservación indefinida. Se resuelve definiendo la eliminación como **lógica** (RN-19).

**Consecuencia arquitectónica.** Ninguna operación emite DELETE sobre datos de negocio ni borra archivos del almacenamiento de objetos.

## DEC-015 — Correo como identificador, cédula como credencial inicial y cuenta de respaldo

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-01, RF-USR-02, RF-USR-08, RF-USR-13, RF-USR-14, RF-USR-15, RN-06, RN-20

**Contexto.** Al especificar CU-001 se detectó que ningún requisito definía con qué dato inicia sesión un usuario, y que el administrador único carecía de ruta de recuperación si perdía el acceso.

**Decisión 1 — El identificador de acceso es el correo electrónico.** Ya es obligatorio en el Anexo D, es único por persona y sostiene la recuperación de contraseña (RF-USR-06) y el envío del QR (RF-CAP-05). Se descartó la cédula por ser un dato público que facilitaría la enumeración de cuentas.

**Decisión 2 — La credencial inicial es el número de cédula, con cambio obligatorio.** Elimina la necesidad de generar y comunicar credenciales temporales una por una.

*Riesgo asumido y controles.* La cédula es un dato conocido, de modo que entre la creación de la cuenta y el primer ingreso existe una ventana de suplantación. El riesgo se acota con tres controles:

1.  La sesión abierta con la credencial inicial **solo habilita el cambio de contraseña**.

2.  La credencial inicial **caduca a los treinta días**.

3.  El primer ingreso queda registrado en la auditoría.

**Decisión 3 — Cuenta administradora de respaldo.** Modifica RN-06. Existe únicamente para recuperar el acceso cuando la principal quede inutilizable.

*Precisión sobre el término "quemada".* Se especificó como cuenta **sellada**, no como credenciales incrustadas en el código. Incrustarlas las expondría a cualquiera con acceso al repositorio y constituye una de las debilidades tipificadas en OWASP A07.

**Decisión 4 — Notificaciones de seguridad por correo.** RF-USR-15 establece que los avisos de bloqueo, uso de la cuenta de respaldo y restablecimiento se envían también por correo electrónico. Es la única excepción al canal de RF-NOT-06.

## DEC-016 — Sin cierre remoto de sesiones concurrentes

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-10, RF-USR-11, CU-002

**Contexto.** El sistema admite sesiones simultáneas de una misma cuenta. Se evaluó ofrecer al usuario una opción de "cerrar todas mis sesiones".

**Decisión.** No se incorpora. El cierre manual afecta únicamente a la sesión desde la que se solicita.

**Justificación.** Los tres mecanismos ya especificados cubren los escenarios previstos: cierre manual, expiración por inactividad a los 30 minutos (RF-USR-10) y cierre forzado de todas las sesiones al deshabilitarse la cuenta (RF-USR-11).

**Riesgo residual.** Una sesión olvidada permanece activa hasta 30 minutos después de la última actividad. El recurso disponible es solicitar al administrador el restablecimiento de la cuenta (CU-130), que invalida las sesiones vigentes.

## DEC-017 — Creación de cuenta como paso independiente y correo inmutable

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-01, RF-EMP-04, CU-003, CU-007, CU-008

**Decisión 1 — La cuenta de acceso se crea como paso independiente.** El registro del empleado (CU-007) no genera cuenta; el administrador la crea después, sobre un empleado ya existente.

*Consecuencia:* CU-007 no incluye a CU-003. Un empleado puede existir en el sistema sin cuenta de acceso, situación válida y no excepcional.

**Decisión 2 — El correo electrónico es inmutable a partir del primer inicio de sesión.** Es la identidad de acceso del empleado y el canal de recuperación de contraseña; permitir su cambio posterior abriría un vector de apropiación de cuentas.

*Ventana de corrección.* Mientras la cuenta no haya sido usada por primera vez, el administrador puede corregir el correo. La corrección reemite la credencial inicial y reinicia su caducidad.

## DEC-018 — Catálogo administrable de cargos y corrección de vencimientos

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-EMP-11, RF-EMP-06, RF-DOC-02, RF-DOC-08, RF-CON-05, CU-131, CU-029

**Contexto.** Al especificar M03 se detectó que RF-DOC-02 condiciona la obligatoriedad de tres documentos al cargo del empleado, pero ningún requisito definía de dónde salían los cargos.

**Decisión 1 — Catálogo de cargos administrable (RF-EMP-11, CU-131).** El administrador crea, edita y desactiva cargos desde el módulo de empleados. El cargo se selecciona del catálogo y no se digita como texto libre.

*Justificación.* Con texto libre, "Mesero" y "mesero" serían cargos distintos y la obligatoriedad documental condicionada fallaría de forma silenciosa.

*Consecuencias.* Añade CU-131 a M02. Los cargos se desactivan, nunca se eliminan (RN-19).

**Decisión 2 — CU-029 se redefine como corrección de vencimiento (RF-DOC-08).** Deja de ser "registrar la fecha" —que ya ocurre en CU-021— y pasa a permitir corregir la fecha de vencimiento de un documento ya cargado, sin volver a cargar el archivo.

**Decisión 3 — Sin alertas por documentación faltante.** Se evaluó notificar al administrador cuando un empleado carece de un documento obligatorio. El cliente determinó no incorporarlo.

**Corrección detectada.** RF-CON-05 seguía justificando la asociación contrato–cargo como base de un cálculo eliminado en DEC-010. Se reescribió: el cargo se asocia al contrato para conservar el cargo desempeñado en cada periodo.

## DEC-019 — Sin editor de documentos en línea; exportación única

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-BIB-02, RF-REP-01, CU-118-A

**Contexto.** Se evaluó incorporar un editor de documentos en línea autoalojado —ONLYOFFICE Docs o Collabora Online, integrados por protocolo WOPI—.

**Decisión 1 — No se incorpora el editor en línea.** Las bibliotecas documentales mantienen el modelo de carga y descarga de archivos (RF-BIB-02).

**Justificación.** El editor en línea resuelve la comodidad de edición pero no aporta capacidad analítica: el dato sigue viviendo dentro del archivo. Su costo real no es la licencia sino la infraestructura: exige desplegar y mantener un servidor adicional, carga significativa para un equipo de una sola persona. Además, ONLYOFFICE Docs Community se distribuye bajo AGPL v3, cuyas obligaciones exigirían verificación jurídica previa.

**Decisión 2 — Una sola exportación.** Todo reporte o consulta exportable se exporta por CU-118-A, en lugar de reimplementarse en cada pantalla.

## DEC-020 — Extensibilidad funcional: configurar, no programar

**Fecha:** 31 jul 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-BIB-01, RF-DOC-07, RF-EMP-11

**Contexto.** El principal requisito no funcional exigido al proyecto por sus interesados es la **extensibilidad**: que un cambio normativo o la aparición de un proceso nuevo no obligue a rediseñar el sistema, sino a configurarlo.

**Mecanismos de extensión disponibles en el alcance actual.**

  ---------------------------------------------------------------------------------------------------------------
  **Mecanismo**              **Requisito**        **Qué permite incorporar**
  -------------------------- -------------------- ---------------------------------------------------------------
  Bibliotecas documentales   RF-BIB-01            Un proceso documental completo, con su estructura de carpetas

  Tipos de documento         RF-DOC-07            Un documento exigible nuevo, con su obligatoriedad y formatos

  Catálogo de cargos         RF-EMP-11            Un cargo nuevo y la documentación que le será exigible

  Plantillas de contrato     RF-CON-04            Una modalidad contractual con su documento

  Anticipación de alertas    RF-NOT-07            Un régimen de avisos distinto
  ---------------------------------------------------------------------------------------------------------------

**Decisión.** Un proceso nuevo se incorpora configurando estos mecanismos, no programando.

**Directriz de diseño de cumplimiento obligatorio.** Para que esta decisión no se convierta en un rediseño futuro, cada mecanismo guarda su definición en **metadatos** —carpetas, tipos de documento, cargos, catálogos—, no incrustada en el código, y los componentes que la usan se construyen **genéricos sobre esos metadatos**.

## DEC-021 — Propiedad del dato: el área pertenece al cargo, el tipo de contrato y la fecha de ingreso se derivan

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-21, RF-EMP-06, RF-EMP-07, RF-CON-05, Anexo D

**Contexto.** Al construir el modelo de dominio se detectó que tres datos vivían simultáneamente en dos o tres sitios. El área o dependencia figuraba como atributo del cargo (CU-131), como campo del empleado (Anexo D) y como dato del contrato (RF-CON-05). El tipo de contrato y la fecha de ingreso figuraban a la vez en la ficha del empleado y en las entidades que realmente los poseen.

**Decisión.**

1.  **El área o dependencia es un atributo del cargo.** Deja de registrarse en la ficha del empleado y en el contrato: ambos la muestran derivada del cargo asignado.

2.  **El tipo de contrato y la fecha de ingreso son proyecciones**, no datos propios de la ficha. El primero se lee del contrato vigente; la segunda, del periodo laboral vigente (DEC-023).

3.  Se eleva a regla de negocio el criterio general que sostiene ambas decisiones: **RN-21**.

**Justificación.** Un empleado con cargo "Mesero" y área "Contabilidad" no describe ninguna situación real, pero un modelo con dos copias del área lo permite. La divergencia entre copias no se manifiesta como un error visible: se manifiesta como un reporte por área que no cuadra, meses después. La misma lógica aplica a la fecha de ingreso, que en un reingreso debe cambiar; con dos copias, una de ellas quedaría obsoleta en silencio y RN-13 fallaría sin aviso.

**Alternativa descartada.** Conservar las copias y sincronizarlas al guardar. Exige un mecanismo de sincronización en cada punto de escritura de tres módulos distintos, y basta con que un módulo futuro escriba directamente para que la sincronización se rompa. Cuesta más y protege menos.

**Consecuencias.** Modifica RF-EMP-06, RF-EMP-07, RF-CON-05 y el Anexo D. Los filtros por área de CU-016 y los reportes por área de M13 resuelven contra el cargo. El tipo de contrato mostrado en la ficha puede estar vacío, situación válida: CU-038 FA-02 admite que un empleado permanezca activo sin contrato vigente.

## DEC-022 — El salario base permanece en la ficha del empleado

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-21, RF-EMP-05, RF-EMP-07, Anexo D

**Contexto.** El modelo de dominio señaló una asimetría: RF-CON-05 conserva el cargo desempeñado en cada contrato, pero el salario solo existe en la ficha del empleado, de modo que una renovación con salario distinto sobrescribiría el anterior.

**Decisión.** El salario base **permanece en la ficha del empleado**. No se traslada al contrato.

**Justificación.** Ni RF-CON-01 ni CU-031 incluyen el salario entre los datos del contrato, y el sistema declara expresamente fuera de alcance la nómina y la liquidación (§4.4). Trasladarlo abriría la puerta a que el sistema empiece a comportarse como un módulo de nómina, que es el riesgo de "alcance hormiga" ya identificado en §13.

**Riesgo residual y su mitigación.** El sistema no expone un histórico salarial por contrato. Sin embargo, **el histórico es reconstruible**: RF-EMP-05 y RN-07 exigen que toda modificación de un dato del empleado quede registrada en la auditoría con su valor anterior, su valor nuevo, el usuario y la fecha. Cada cambio de salario deja por tanto un asiento fechado y consultable mediante CU-015.

**Revisión prevista.** Si en el futuro se incorporara al alcance cualquier función de nómina o de certificación laboral con historia salarial, esta decisión debe reevaluarse.

## DEC-023 — El periodo laboral se eleva a concepto del sistema

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-EMP-12, RF-EMP-10, RN-13, RN-21, Arquitectura.md §4

**Contexto.** DEC-009 estableció que el reingreso archiva el periodo laboral anterior en lugar de borrarlo. Arquitectura.md §4 recomendó modelarlo como una entidad y el Glosario.md acuñó el término *periodo laboral cerrado*, pero el documento de requisitos nunca lo incorporó. El modelo de dominio no podía sostener RN-13 sin él.

**Decisión.** El **periodo laboral** pasa a ser un concepto del sistema, recogido en **RF-EMP-12**. Documentos, contratos, novedades, capacitaciones, saldos y solicitudes pertenecen a un periodo laboral. Archivar consiste en cerrar el periodo y filtrar por periodo vigente en las consultas activas.

**Alternativas evaluadas.**

- *Marcar cada registro dependiente como archivado.* Descartada. El reingreso obligaría a recorrer y actualizar todas las tablas dependientes en una sola transacción, y bastaría con que un módulo futuro omitiera la marca para que RN-13 dejara de cumplirse sin que ningún error lo delatara. Tampoco existiría un lugar donde consten las fechas de inicio y fin de cada vínculo.

- *Crear un empleado nuevo en cada reingreso.* Descartada por incompatible con RN-01 y RN-13: produciría dos empleados con la misma cédula.

**Consecuencias.** Añade RF-EMP-12, modifica RF-EMP-10 y precisa RN-13. La fecha de ingreso del Anexo D pasa a derivarse del periodo vigente (DEC-021). Las consultas históricas de CU-018, CU-015 FA-01 y CU-033 FA-01 se resuelven filtrando por periodo, sin lógica adicional.

## DEC-024 — Catálogo administrable de turnos

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Precisada:** 5 ago 2026 · **Trazabilidad:** RF-EMP-13, RF-EMP-06, CU-132

**Contexto.** RF-EMP-06 permite filtrar empleados por turno y el Anexo D lo lista como campo, pero ningún requisito definía de dónde salen los turnos. Es exactamente la situación que DEC-018 corrigió para los cargos.

**Decisión.** Se incorpora un **catálogo de turnos administrable**, con el mismo tratamiento del catálogo de cargos: creación, edición y desactivación sin intervención técnica, selección obligatoria desde el catálogo y prohibición de eliminación.

**Justificación.** Con texto libre, "Mañana" y "mañana" serían turnos distintos y el filtro de CU-016 devolvería resultados incompletos de forma silenciosa.

**Alternativa descartada.** Enumeración fija de turnos en el código. Obligaría a un despliegue cada vez que la empresa reorganice sus turnos, en contra del requisito de extensibilidad de DEC-020.

**Sobre la generalización.** *(Precisado el 5 ago 2026.)* En su redacción original esta decisión descartó construir un mecanismo genérico de catálogos, por considerarlo una abstracción anticipada para un solo caso. **DEC-027 cambió la premisa:** al resolverse los ocho campos sociodemográficos también por catálogo, dejan de ser dos listas y pasan a ser nueve, y el mecanismo genérico deja de ser anticipación para convertirse en la opción de menor costo. El turno se construye por tanto sobre ese mecanismo compartido. **Cargo sí queda fuera** y conserva entidad propia, por almacenar además el área o dependencia (RN-21) y participar en la obligatoriedad documental condicionada (RF-DOC-02), el contrato (RF-CON-05) y el profesiograma.

**Consecuencias.** Añade RF-EMP-13 y CU-132. M02 pasa de 15 a 16 casos de uso. CU-132 cubre el turno y, tras DEC-027, los ocho catálogos sociodemográficos.

## DEC-025 — Aprovisionamiento y recuperación de las cuentas administradoras

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-16, RF-USR-02, RF-USR-14, RN-06, CU-133

**Contexto.** CU-003 crea siempre cuentas de rol *empleado* sobre un administrador ya autenticado. Ningún caso de uso aprovisionaba la cuenta administradora principal ni la de respaldo, de modo que el sistema no tenía forma documentada de llegar a su primer administrador.

**Decisión.**

1.  **CU-133** aprovisiona ambas cuentas en la puesta en marcha, una sola vez, y después queda inaccesible.

2.  La cuenta **principal se asocia a un empleado**, de modo que herede ficha, auditoría y recuperación de contraseña como cualquier otra.

3.  La cuenta de **respaldo se aprovisiona sin empleado asociado** y con un **correo institucional propio** custodiado por la gerencia, distinto del de cualquier empleado.

**Justificación de la tercera decisión.** RF-USR-14 exige que la cuenta de respaldo permita recuperar el acceso cuando la principal quede inutilizable. Si careciera de correo propio, su única vía de rotación sería el restablecimiento por el administrador principal, que es precisamente quien se presume indisponible en ese escenario. Un buzón propio cierra el circuito reutilizando CU-128, sin añadir mecanismos. Que no esté asociada a ningún empleado impide además que el retiro de una persona arrastre consigo la vía de recuperación del sistema.

**Consecuencias.** Añade RF-USR-16 y CU-133. M01 pasa de 9 a 10 casos de uso. El identificador de cuenta deja de implicar necesariamente un empleado.

## DEC-026 — La política de contraseñas prohíbe reutilizar las cinco anteriores

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-08, DEC-008

**Contexto.** RF-USR-08 prohibía reutilizar "las últimas contraseñas" sin cuantificar cuántas, lo que dejaba el requisito no verificable.

**Decisión.** Se conservan las **cinco (5)** contraseñas anteriores y se impide su reutilización. Se explicita además que la contraseña nueva no puede coincidir con el número de documento de identidad de su titular, cerrando el ciclo con RN-20.

**Justificación.** Cinco es el valor que recomienda el estándar OWASP ASVS, ya adoptado como marco de referencia en DEC-008. Un número mayor obliga a conservar más material sensible sin beneficio proporcional; uno menor permite alternar entre dos contraseñas indefinidamente.

## DEC-027 — Catálogos administrables para el perfil sociodemográfico, precargados con las clasificaciones oficiales

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Precisada:** 5 ago 2026 · **Trazabilidad:** RF-EMP-07, RF-EMP-09, RF-EMP-15, Anexo D · **Aplica:** DEC-018, DEC-020

**Contexto.** El Anexo D listaba género, etnia, discapacidad, estado civil, tipo de vivienda, medio de transporte, nivel de escolaridad y nivel Sisbén como campos, sin definir qué valores admiten. Estos campos alimentan el perfil sociodemográfico que exige RF-EMP-09 como insumo del Programa de Vigilancia Laboral y de la matriz de riesgos.

**Decisión.** Los ocho campos se resuelven mediante **catálogos administrables por el administrador** (RF-EMP-15), **precargados** con los dominios de valores del Anexo D. Para los tres que cuentan con una clasificación oficial colombiana, esa carga inicial adopta la clasificación oficial:

- **Etnia:** las seis categorías de autorreconocimiento étnico del DANE.

- **Discapacidad:** las categorías del Registro de Localización y Caracterización de Personas con Discapacidad del Ministerio de Salud.

- **Nivel Sisbén:** los cuatro grupos de la metodología Sisbén IV. Se registra el grupo, no el subgrupo.

**Justificación.** Con texto libre, el archivo que produce CU-019 no es agregable: "Afro", "afrodescendiente" y "Negro" serían tres categorías distintas y ningún gráfico ni indicador podría construirse sobre ellas. Un catálogo cerrado elimina esa clase de error, exactamente igual que DEC-018 lo eliminó para los cargos.

**Por qué catálogo administrable y no enumeración fija.** Se evaluó fijar los ocho dominios como enumeraciones del sistema. Se descartó por dos razones. La primera es que **el principal requisito no funcional exigido al proyecto por sus interesados es la extensibilidad** (DEC-020): con enumeraciones fijas, incorporar una categoría exigiría desarrollo y una versión nueva del documento de requisitos. La segunda es que cinco de los ocho campos —género, estado civil, tipo de vivienda, medio de transporte y nivel de escolaridad— **no tienen clasificación oficial**: su dominio era una propuesta que habría quedado congelada en el código.

**Por qué precargados con las clasificaciones oficiales.** Que el catálogo sea administrable no significa que deba nacer vacío. Adoptar las clasificaciones oficiales como carga inicial hace que la información del sistema sea comparable con las fuentes con las que el SG-SST se contrasta ante una inspección, y evita que la puesta en marcha empiece por una decisión taxonómica que ya está resuelta por el DANE, el Ministerio de Salud y el Sisbén.

**Restricción operativa.** Los tres campos con clasificación oficial conservan sus valores oficiales como base. Ampliarlos es válido; sustituirlos degradaría la comparabilidad del perfil ante una inspección, y así debe advertirlo la interfaz al desactivar uno de ellos.

**Consecuencia de protección de datos.** Etnia y discapacidad son datos sensibles bajo el artículo 5 de la Ley 1581 de 2012. Cerrar su dominio no altera esa condición: siguen exigiendo cifrado en reposo, acceso restringido por rol y registro de cada descarga (CU-019).

**Consecuencias.** Añade **RF-EMP-15**. Amplía el alcance de **CU-132**, que pasa de administrar solo el catálogo de turnos a administrar los nueve catálogos paramétricos del sistema. El catálogo de cargos conserva su caso de uso propio CU-131 por almacenar además el área o dependencia. **No añade casos de uso.**

**Directriz de diseño de cumplimiento obligatorio.** Los catálogos paramétricos se construyen sobre **una sola entidad de catálogo y una sola de elemento**, con la definición en metadatos, no como nueve entidades y nueve pantallas separadas. Sin esta directriz, la decisión multiplica por nueve el costo de construcción y agrava el riesgo de sobrecarga del desarrollador único (§13). Es la misma directriz que DEC-020 impuso para todos los mecanismos de extensión.

## DEC-028 — Catálogo de acciones auditables y persistencia de los hitos de alerta

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-04, RF-EMP-05, RF-NOT-07, CU-005, CU-030, CU-037, Anexo H

**Contexto.** Dos vacíos relacionados. CU-005 permite filtrar la bitácora por tipo de acción, pero ese dominio de valores no existía. Y CU-030 y CU-037 exigen que una interrupción del servicio no provoque avisos duplicados ni omitidos, lo que requiere saber qué avisos ya se emitieron.

**Decisión.**

1.  Se crea el **Anexo H** con el catálogo de acciones auditables, ampliable con los módulos de los bloques siguientes bajo el patrón de nomenclatura OBJETO_VERBO_EN_PARTICIPIO.

2.  Cada elemento sujeto a vencimiento **registra qué avisos de anticipación ya emitió**. Al corregirse la fecha (RF-DOC-08), ese registro se reinicia.

**Justificación de la segunda decisión.** La alternativa era deducir qué avisos ya se emitieron consultando el histórico de notificaciones. Eso obligaría a los módulos documental y de contratos a leer datos del módulo de notificaciones, en contra de la regla de acoplamiento de Arquitectura.md §3, y haría que la corrección de una fecha exigiera borrar notificaciones ya emitidas, en contra de RN-19.

**Consecuencias.** Añade el Anexo H y modifica RF-NOT-07. Habilita un motor de vencimientos único para documentos, contratos, exámenes médicos y capacitaciones, en lugar de un proceso programado por módulo.

## DEC-029 — El catálogo de campos del empleado reside en metadatos

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-EMP-14, RF-EMP-04, DEC-020, CU-011, CU-012, CU-014

**Contexto.** CU-011 presenta al administrador "los campos que pueden habilitarse" para que el empleado los actualice, pero ningún requisito definía de dónde sale esa lista.

**Decisión.** El catálogo de campos de la ficha del empleado —nombre, grupo del Anexo D, tipo de dato, obligatoriedad y si es habilitable por solicitud— reside en **metadatos del sistema**, y el mecanismo de solicitudes opera sobre él.

**Justificación.** Es la aplicación directa de la directriz de cumplimiento obligatorio de DEC-020: la definición reside en metadatos y el mecanismo se construye genérico sobre ellos. Con una lista fija en el código, incorporar un campo nuevo al Anexo D exigiría modificar también el mecanismo de solicitudes en dos módulos.

**Consecuencia.** Añade RF-EMP-14. Es además la pieza que permite verificar en el servidor que una petición no altere un campo no habilitado (CU-014 FE-02), en lugar de confiar en que la interfaz no lo ofrezca.

## DEC-030 — Lista cerrada de formatos de archivo admitidos

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-DOC-05, RF-DOC-07, CU-020, CU-021

**Contexto.** RF-DOC-05 decía "PDF por defecto, y otros formatos (imágenes, Word, Excel) según el tipo de documento configurado", sin cerrar la lista, de modo que la validación de formato de CU-021 no era verificable.

**Decisión.** El sistema admite **PDF, JPG, PNG, DOCX y XLSX**. El administrador selecciona, para cada tipo de documento y de entre esa lista, qué formatos concretos acepta. PDF es el admitido por defecto en todo tipo nuevo.

**Justificación.** Una lista cerrada permite validar el formato en el servidor y acota la superficie de riesgo de la carga de archivos, que es una de las vías habituales de ataque en aplicaciones web. Mantener la selección por tipo de documento en manos del administrador conserva intacta la extensibilidad de RF-DOC-07.

**Consecuencia.** Incorporar un formato nuevo exige una versión nueva del documento de requisitos. Es deliberado: es una decisión de seguridad, no de configuración.

## DEC-031 — La condición de vencido es un indicador derivado, no un estado almacenado

**Fecha:** 4 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-DOC-03, RF-CON-03, CU-030, CU-037, CU-038

**Contexto.** CU-030 y CU-037 decían "marca el documento/contrato como vencido", lo que sugería un estado almacenado. Eso abría una ambigüedad: si un contrato pasa a *vencido*, ¿deja de ser el contrato vigente? ¿Libera la restricción que impide registrar otro contrato traslapado? ¿Y quién lo devuelve a vigente si el administrador corrige la fecha?

**Decisión.** *Vencido* **no es un estado que el sistema registre**: es una condición que se determina en cada consulta comparando la fecha registrada con la fecha actual, y se muestra como indicador.

- Un **documento** vencido sigue siendo el documento vigente de su tipo hasta que se cargue uno nuevo (CU-021 FA-01) o se retire de la vista (CU-026).

- Un **contrato** vencido conserva su estado de vigente hasta que el administrador registre expresamente su terminación (CU-038) o su renovación (CU-032), con fecha y motivo.

**Justificación.** Un dato derivable no debe almacenarse: dos fuentes de verdad para el mismo hecho terminan divergiendo, y aquí divergirían justo después de una corrección de fecha (CU-029) o de una interrupción del proceso programado. Es el mismo criterio ya aplicado a la edad del empleado (RF-EMP-08) y a las horas trabajadas del día (RF-ASI-02). Además, permitir que un contrato se autotermine saltaría el registro de fecha y motivo que CU-038 exige, y dejaría un vínculo contractual cerrado sin causa documentada.

**Consecuencias.** Precisa RF-DOC-03, RF-CON-03, CU-030 paso 5 y CU-037 paso 5. La restricción que impide dos contratos vigentes traslapados sigue operando sobre contratos vencidos no terminados, que es el comportamiento correcto: obliga al administrador a resolverlos explícitamente.

## DEC-032 — La solicitud de ausentismo y la novedad son una sola entidad

**Fecha:** 5 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-AUS-06, RF-AUS-09, CU-039, CU-040, CU-041, §9 del documento de requisitos

**Contexto.** Al construir el modelo de dominio del Bloque 2 se detectó una ambigüedad. CU-041 criterio 1 dice que aprobar una solicitud «conduce al registro de la novedad, **no lo sustituye**», lo que admitía leerse como dos entidades distintas. Pero RF-AUS-09 exige un historial único de ausentismos con los estados *aprobado, rechazado y pendiente*, y la sección 9 del documento de requisitos lista una sola entidad *Ausentismo* con un atributo estado.

**Decisión.** **Una sola entidad** con máquina de estados: PENDIENTE, APROBADA, RECHAZADA y CANCELADA_POR_RETIRO. Los días hábiles y totales son obligatorios únicamente en estado APROBADA.

**Justificación.** Es la única opción que no obliga a modificar ningún documento: coincide con la sección 9, cumple RF-AUS-09 sin unir dos tablas y evita duplicar tipo, fechas y empleado en dos registros. La frase «no lo sustituye» se lee entonces como *aprobar no completa el registro: faltan los días y el soporte*, que es exactamente lo que hace CU-041 paso 4 al invocar CU-040 con los datos precargados.

**Alternativa descartada.** Dos entidades enlazadas 1—0..1. Habría exigido añadir una entidad SolicitudAusentismo a la sección 9, y toda consulta del historial de RF-AUS-09 tendría que unir las dos.

**Consecuencia.** La invariante «los días son obligatorios» queda **condicional al estado**, no absoluta. Es la única invariante del modelo con esa forma, y conviene que la implementación la exprese en el dominio y no como columna no nula en base de datos.

## DEC-033 — El calendario y el consolidado son proyecciones, no entidades

**Fecha:** 5 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-TIE-01 a RF-TIE-04, CU-050, CU-051, CU-053 · **Aplica:** DEC-031

**Contexto.** La sección 9 del documento de requisitos lista RegistroTiempo como entidad, con mes, días con marcación y días cubiertos por novedades. CU-050 FE-01 afirma lo contrario: «el dato registrado es la fuente de verdad y **el reflejo es derivado**, de modo que puede reconstruirse».

**Decisión.** El calendario mensual y el consolidado general son **proyecciones de lectura** sobre las marcaciones y las novedades. No se almacenan.

**Justificación.** Almacenarlos crea dos fuentes de verdad para el mismo hecho, y divergirían precisamente en el escenario que CU-050 FE-01 describe: una novedad cancelada cuya actualización del consolidado falla. Calculándolos, la divergencia es imposible por construcción. Es además el criterio ya aplicado a la edad del empleado (RF-EMP-08), a las horas trabajadas del día (RF-ASI-02) y a la condición de vencido (DEC-031).

**Sobre la sección 9 del documento de requisitos.** No se modifica. Su título es *Modelo de datos **preliminar***, y el §17.5 paso 3 establece que el modelo entidad-relación se diseñará «a partir de la sección 9», no reproduciéndola literalmente. Que un modelo de dominio posterior precise o descarte una entidad preliminar es el curso normal de la fase de diseño.

**Consecuencia.** Si el volumen llegara a comprometer el tiempo de respuesta, se resuelve con una vista materializada. Eso es infraestructura, no dominio: la fuente de verdad seguiría siendo la novedad y la marcación.

## DEC-034 — El administrador selecciona los empleados que cubre cada planilla PILA

**Fecha:** 5 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-SS-01, RF-SS-03, RF-SS-04, CU-066

**Contexto.** CU-066 paso 6 crea el registro «asociando los empleados cubiertos por la planilla», sin precisar de dónde salen esos empleados. Era la única laguna funcional del Bloque 2.

**Decisión.** **Los selecciona el administrador** al cargar la planilla.

**Alternativas descartadas.** Leerlos del archivo exigiría interpretar un formato externo que ningún requisito especifica y que cambia con cada operador de PILA. Asumir que cubre a todos los empleados activos del periodo sería una inferencia del sistema, contra el criterio general del proyecto —registrar, no derivar— y produciría coberturas falsas cada vez que una planilla excluyera a alguien.

**Consecuencia.** La redacción vigente de CU-066 admite esta lectura sin modificarla.

## DEC-035 — Precisiones de cálculo derivadas de requisitos vigentes

**Fecha:** 5 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-NOT-07, RF-AUS-04, RF-DOC-05, CU-057, CU-045, RN-13

Cuatro puntos menores del Bloque 2, resueltos por derivación de requisitos ya vigentes y sin decisión de negocio nueva.

  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  **Punto**                                                                                       **Resolución**                                                                                     **Fundamento**
  ----------------------------------------------------------------------------------------------- -------------------------------------------------------------------------------------------------- -----------------------------------------------------------
  El aviso de «un mes» cuando ese día no existe en el mes anterior —vencimiento el 31 de marzo—   Último día del mes anterior. Avisa antes, nunca después                                            Un aviso tardío incumpliría RF-NOT-07; uno anticipado, no

  Formatos admitidos para el soporte de una novedad                                               PDF, JPG y PNG: la intersección entre «PDF o imagen» de RF-AUS-04 y la lista cerrada del sistema   RF-DOC-05, DEC-030

  Qué es un «evento con fecha inconsistente» (CU-057 FE-03)                                       Fecha futura o anterior a la vinculación del empleado. Se marca y se almacena; nunca se descarta   CU-057 FE-03 ya exige conservarlo

  ¿El saldo de vacaciones pertenece al periodo laboral?                                           Sí. Se archiva con el periodo; el reingreso parte de saldo cero                                    RN-13 enumera los saldos entre lo que se archiva
  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Corrección al modelo de dominio del Bloque 1.** HitoAnticipacion se había modelado como enumeración cerrada de tres valores. Es incorrecto: CU-121 permite al administrador agregar y eliminar hitos, de modo que el dominio es abierto. Pasa a ser un objeto de valor {cantidad, unidad} con UnidadAnticipacion {DIAS_CALENDARIO, MESES}. La unidad es necesaria porque RF-NOT-07 calcula el aviso de un mes sobre el mismo día del mes anterior y los demás en días calendario; sin distinguirlas, «un mes» y «30 días» producirían fechas distintas.

## DEC-037 — El acceso del empleado a una biblioteca se concede por solicitud

**Fecha:** 6 ago 2026 · **Estado:** ~~Sustituida por DEC-039 el 6 ago 2026~~ · **Trazabilidad:** RF-BIB-01, RF-EMP-04, RF-DOC-04, RN-02, RN-05, CU-109

**Contexto.** M11 declara al empleado como actor «solo consulta, cuando se le habilite», pero ningún requisito ni caso de uso describía ese mecanismo de habilitación, y la matriz de permisos de §5.3 no lo contempla.

**Decisión.** El acceso del empleado a una biblioteca se concede mediante el **mismo mecanismo de solicitud** que rige el resto de sus capacidades: por defecto no tiene ninguna, y una solicitud aprobada le habilita únicamente el permiso necesario para la acción indicada. Se incorpora un tercer tipo de solicitud, *acceso a biblioteca*, junto a los de actualización de datos y carga de documento.

**Justificación.** Es el principio que ya rige RN-02 y RN-05: el empleado no edita sus datos ni carga documentos por iniciativa propia, sino a través de una solicitud que le habilita una acción concreta. Aplicar el mismo mecanismo evita introducir un modelo de permisos por biblioteca que ningún requisito respalda y que multiplicaría la superficie del control de acceso.

**Alternativas descartadas.** Marcar la biblioteca como visible para todos los empleados: concede acceso permanente y sin traza, contra el criterio de RN-02 y RN-05. Dejarlo fuera del alcance del MVP: deja a un actor declarado en M11 sin ninguna vía de acceso, que es un vacío y no una decisión.

**Consecuencia sobre el modelo.** El agregado de solicitud pasa de dos a tres tipos. Su ciclo de vida, sus estados y su cancelación por retiro no cambian. Es además la confirmación de que unificar las solicitudes de datos y de documentos en una sola entidad parametrizada era la frontera correcta: un tercer caso encajó sin rediseño.

**Nota documental.** Los casos de uso que crean y resuelven solicitudes son hoy específicos de datos (CU-011 a CU-014) y de documentos (CU-022 a CU-025). Como el mecanismo es idéntico, basta una precisión de alcance en el catálogo cuando se emita una versión 2.2; no se requiere un caso de uso nuevo.

**Motivo de la sustitución.** Esta decisión partía de que el empleado debía tener alguna vía de acceso, por ser actor declarado en M11. El cliente precisó que no la tiene en absoluto: las bibliotecas contienen documentación del SG-SST, no información del empleado. La premisa era falsa y el mecanismo diseñado sobre ella sobra. La decisión vigente es DEC-039.

## DEC-038 — Una precisión del Bloque 3

**Fecha:** 6 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-BIB-02, CU-109

  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  **Punto**                                              **Resolución**                                                                                                      **Fundamento**
  ------------------------------------------------------ ------------------------------------------------------------------------------------------------------------------- --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ¿Cuál es el tamaño máximo de archivo en bibliotecas?   No se cierra: depende del hosting                                                                                   Se absorbe en el pendiente de stack tecnológico (§17.5 paso 2), en lugar de mantenerse como punto abierto propio del diseño
  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

## DEC-039 — Las bibliotecas documentales son exclusivas del administrador

**Fecha:** 6 ago 2026 · **Estado:** Aceptada · **Sustituye a:** DEC-037 · **Trazabilidad:** RF-BIB-01 a RF-BIB-03, §5.3, M11, CU-109

**Contexto.** M11 declara al empleado como actor «solo consulta, cuando se le habilite», y CU-109 lo lista entre sus actores, pero ningún requisito describía ese mecanismo de habilitación.

**Decisión.** **El empleado no accede a ninguna biblioteca documental**, ni por consulta directa ni mediante solicitud. M11 es exclusivo del administrador.

**Justificación.** El contenido de las bibliotecas es documentación del Sistema de Gestión de SST —plan de emergencias, plan de saneamiento, profesiograma, estructura del ciclo PHVA—, no información del empleado. El principio de RN-02 y RN-05 concede al empleado acceso a lo suyo previa solicitud; aquí no hay nada suyo que conceder. Añadir un mecanismo de habilitación sería resolver un problema que no existe y ampliar sin necesidad la superficie del control de acceso.

**Consecuencia sobre el modelo.** El agregado de solicitud vuelve a tener dos tipos: actualización de datos y carga de documento.

**Corrección documental necesaria.** Dos textos del archivo M11 afirman lo contrario y deben precisarse: la línea de actores del módulo, que debe quedar en «ADM Administrador», y la de CU-109, que debe quedar en «Actor: ADM». **No afecta al documento de requisitos**: RF-BIB-01 a RF-BIB-03 no mencionan al empleado y la matriz de permisos de §5.3 tampoco lo contempla. La incoherencia estaba solo en el archivo de casos de uso.

## DEC-040 — Cinco precisiones de ubicación del dato en el Bloque 4

**Fecha:** 6 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-SST-04, RF-SST-11, RF-SST-17, RF-SST-18, RF-CAP-09, Anexos F y G

**Contexto.** El modelo de dominio del Bloque 4 dejó cinco cuestiones sobre dónde vive un dato. Ninguna afecta a lo que el sistema hace; las cinco afectan al modelo entidad-relación, de modo que deben cerrarse antes de derivarlo.

  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  **Cuestión**                                                                                                                                          **Decisión**                                                                            **Justificación**
  ----------------------------------------------------------------------------------------------------------------------------------------------------- --------------------------------------------------------------------------------------- ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ¿El profesiograma es un archivo o una entidad? CU-090 lo describe como contenido por cargo con archivos                                               Entidad propia con archivos versionados                                                 Sus exámenes requeridos son una lista anidada por cargo, con momento y periodicidad

  ¿La matriz de cambios es un formulario?                                                                                                               Entidad propia                                                                          Lleva historial de seguimiento y evidencias adjuntas, que un archivo suelto no permite consultar

  ¿La inducción es una actividad de capacitación o un agregado propio?                                                                                  Agregado propio                                                                         No tiene código QR, ni sesiones mensuales, ni ventana de validez. Modelarla como actividad dejaría en nulo la mitad de sus atributos

  ¿El informe de gestión del riesgo y el diagnóstico anual de condiciones de salud se persisten como entidad?                                           No. Son documentos generados y archivados como archivo de biblioteca en el ciclo PHVA   Coherente con DEC-033 y con el principio de M10 de no construir almacenamiento propio. Lo único no derivable es la descripción cualitativa que el administrador redacta, y vive dentro del documento generado

  ¿Qué estados admite un cambio del SG-SST? El Anexo G exige el campo sin enumerar sus valores                                                          Catálogo paramétrico administrable, reutilizando el mecanismo de DEC-027                Evita fijar en el código una lista que el área de SST puede necesitar ajustar. Los valores iniciales los define SST en la puesta en marcha
  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Consecuencia.** El modelo entidad-relación puede derivarse sin asumir ninguna de estas cinco respuestas. Confirma además el principio de M10: de sus veintidós casos de uso, trece no generan entidad propia por resolverse como biblioteca.

## DEC-041 — Stack tecnológico

**Fecha:** 18 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** §17.5 paso 2, Arquitectura.md §1 y §7, §13 · **Documento:** StackTecnologico_Recuca

**Contexto.** Arquitectura.md §7 declaraba el stack tecnológico como bloqueante del cierre de la Fase 1, y el §17.5 lo situaba como paso 2. Quedaba pendiente desde el inicio del proyecto.

**Decisión.**

  ------------------------------------------------------------------------------------------------------------------------------
  **Capa**                       **Elección**
  ------------------------------ -----------------------------------------------------------------------------------------------
  Lenguaje y plataforma          Java 21 LTS

  Backend                        Spring Boot 4.1

  Frontend                       Angular 22

  Base de datos                  PostgreSQL 18

  Almacenamiento de archivos     Compatible con S3 — MinIO o del proveedor de hosting

  Migraciones de esquema         Flyway

  Pruebas del backend            JUnit 5 con Testcontainers

  Repositorio                    Monorepo con backend y frontend

  Hosting                        **Railway · plan Hobby · región US East (DEC-042)**; tres opciones comparadas en el documento
  ------------------------------------------------------------------------------------------------------------------------------

**Justificación de las elecciones no evidentes.**

*Angular* se elige por la experiencia previa de la desarrolladora. Con un solo desarrollador, el marco que ya conoce ahorra más tiempo que cualquier ventaja técnica marginal de otro. Se evaluó y descartó el renderizado en servidor con Thymeleaf, que habría eliminado la API REST, porque el conocimiento previo de Angular inclina el balance.

*PostgreSQL* se elige porque ofrece cifrado de columna para los datos de salud que exige la Ley 1581, admite los índices parciales que el MER usa en siete restricciones estructurales, y permite particionar la tabla de auditoría, que es la de mayor crecimiento con retención indefinida.

**Consecuencias.**

- **Costo de licencias del stack: cero.** El único gasto recurrente será el hosting y, cuando se cierre, el proveedor de firma digital.

- Se desbloquean el esquema físico, el repositorio y el Sprint 1.

**Punto jurídico abierto que condiciona el hosting.** El sistema almacena datos sensibles de salud. La Ley 1581 de 2012 restringe la transferencia internacional de datos personales a países sin nivel adecuado de protección. Si el hosting queda fuera de Colombia, conviene concepto jurídico previo sobre si el país destino figura entre los reconocidos por la Superintendencia de Industria y Comercio o si se requiere autorización expresa de cada empleado.

## DEC-042 — Hosting

Fecha: 18 ago 2026 · Estado: Aceptada · Trazabilidad: DEC-041, StackTecnologico_Recuca §8, §17.5 paso 2 · Documento: Despliegue_y_Respaldos_Recuca

**Contexto.** DEC-041 cerró el stack tecnológico dejando el hosting como pendiente del cliente, con tres opciones comparadas y una recomendación genérica de plataforma gestionada. Faltaba elegir proveedor, región y plan.

**Decisión.** Railway, plan Hobby, región US East (Virginia).

  ---------------------------------------------------------------------------------------------------------
  Componente                     Configuración
  ------------------------------ --------------------------------------------------------------------------
  Aplicación                     Un solo servicio: Spring Boot sirviendo también el Angular compilado

  Base de datos                  PostgreSQL gestionado, con recuperación a un punto en el tiempo activada

  Archivos                       Bucket de almacenamiento de objetos nativo, compatible con S3

  Costo estimado                 12 a 20 USD al mes
  ---------------------------------------------------------------------------------------------------------

**Motivo.** Dos capacidades concretas que los competidores no igualan al mismo precio. La recuperación a un punto en el tiempo viene incluida sin cargo adicional, mientras que en Render exige el plan Standard a 95 USD mensuales; para un sistema donde una migración mal escrita puede corromper datos de veinte años, poder volver al minuto anterior al error es determinante. Y el almacenamiento de objetos es nativo, lo que evita contratar un cuarto proveedor con su propia factura y su propio juego de credenciales. Frente a un VPS a ocho dólares, la diferencia de precio es menor que el costo real de administrar respaldos, parches y certificados con un solo desarrollador.

**Región.** US East es la más cercana a Colombia entre las disponibles, con unos 60 a 90 milisegundos, y Estados Unidos figura expresamente en la lista de países con nivel adecuado de protección de la Circular Externa 5 de 2017 de la Superintendencia de Industria y Comercio.

**Alternativas descartadas.** Render, por el costo de la recuperación a un punto en el tiempo y por carecer de almacenamiento de objetos. Fly.io, por exigir Docker y administración de redes de contenedores, incompatible con un equipo de una persona. VPS y servidor propio, por trasladar respaldos, parches y disponibilidad a la misma persona que desarrolla.

**Consecuencia.** Railway elimina los datos 60 días después de cancelar el plan. Ese riesgo lo cubre DEC-043 y no otra elección de proveedor: todos tienen una cláusula equivalente.

**Cierre del punto jurídico.** Contratar hosting es una transmisión de datos a un Encargado, no una transferencia internacional entre Responsables. Con contrato de transmisión no requiere autorización de los titulares, según el artículo 2.2.2.25.5.2 del Decreto 1074 de 2015. No se requiere concepto jurídico externo. Queda como tarea firmar y archivar el acuerdo de tratamiento de datos del proveedor.

## DEC-043 — Estrategia de respaldo local

Fecha: 18 ago 2026 · Estado: Aceptada · Trazabilidad: RN-19, DEC-014, DEC-042, RF-USR-14 · Documento: Despliegue_y_Respaldos_Recuca

**Contexto.** El requisito no funcional de copias de seguridad periódicas y automáticas se daba por cubierto con las del proveedor. Al verificar las retenciones reales apareció un hueco que ningún proveedor cierra.

**El hallazgo.** La retención máxima de respaldos de Railway es de tres meses; la de la recuperación a un punto en el tiempo, unas cuatro semanas. El artículo 2.2.4.6.13 del Decreto 1072 de 2015 exige conservar determinados registros del SG-SST por un mínimo de veinte años desde la terminación del vínculo laboral. No es una carencia de Railway: los respaldos de un proveedor sirven para recuperarse de errores, no para archivo legal, y ningún plan de ningún proveedor retiene veinte años.

**Decisión.** Copia local propia en el equipo de desarrollo, con rotación abuelo-padre-hijo.

  ---------------------------------------------------------------------------------------
  Serie           Frecuencia          Se conservan     Cubre
  --------------- ------------------- ---------------- ----------------------------------
  Diaria          Todas las noches    14               Errores recientes

  Mensual         Día 1 de cada mes   24               Dos años

  Anual           1 de enero          **Sin límite**   **Los 20 años del Decreto 1072**
  ---------------------------------------------------------------------------------------

**Alcance.** Volcado diario de PostgreSQL cifrado con AES-256, sincronización semanal de los archivos del bucket, y exportación de las variables de entorno cada vez que cambien. Ensayo de restauración mensual sobre una base local temporal, con comprobación de frescura del dato más reciente.

**Motivo.** La copia local deja de ser una precaución de sentido común y pasa a ser el único componente del diseño que satisface la retención legal. Además cubre el riesgo que ni los respaldos ni la recuperación a un punto en el tiempo alcanzan: la pérdida de la cuenta del proveedor.

**Restricciones que respeta.** Ninguna credencial queda en los scripts: se guardan cifradas con DPAPI, legibles solo por el usuario de Windows que las creó y solo en ese equipo, conforme a RF-USR-14 y OWASP A07. Los archivos se copian con rclone copy y no con sync, porque sync propagaría a la copia local cualquier borrado del bucket, y RN-19 prohíbe que ese borrado ocurra.

**Riesgo asumido y explícito.** Si la contraseña de cifrado solo vive en el equipo que falla, los respaldos son irrecuperables. Debe custodiarse en un gestor de contraseñas, fuera del equipo.

## DEC-045 — Se crea el esquema compartido para lo que no pertenece a ningún módulo

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** ABIERTO-30 del MER, Arquitectura.md §3, RN-07, RF-NOT-07, DEC-028

**Contexto.** ABIERTO-30 preguntaba dónde ubicar dos elementos que sirven a varios contextos sin pertenecer a ninguno: la bitácora de auditoría, que registra acciones de los catorce módulos, y el control de avisos de vencimiento ya emitidos, que cubre documentos, contratos, licencias de conducción y exámenes médicos.

**Decisión.** Se crea el esquema **compartido**, con dos tablas: registro_auditoria y aviso_vencimiento_emitido.

**Alternativas evaluadas.**

- *Dejar la bitácora en seguridad.* Descartada. La auditoría de una capacitación no es un asunto de seguridad de acceso, y ubicarla ahí obliga a que catorce módulos dependan del módulo de seguridad por un motivo que no es la autenticación.

- *Una bitácora por módulo.* Descartada por el criterio C10 del MER: catorce tablas con la misma estructura, catorce consultas que unir para responder «qué pasó con este empleado» y catorce lugares donde una omisión rompe RN-07 en silencio.

- *Replicar el control de avisos en cada contexto.* Descartada: duplicaría cuatro veces el mismo motor de vencimientos, que es exactamente lo que RF-NOT-07 unifica.

**Consecuencias.** ABIERTO-30 queda cerrado. El esquema compartido es, junto con empleados y seguridad, uno de los tres del núcleo compartido que DEC-048 define. aviso_vencimiento_emitido usa una referencia polimórfica (entidad_tipo, entidad_id) sin clave foránea, por apuntar a cuatro tablas de contextos distintos; queda registrado como el único punto del esquema con esa forma y el motivo por el que se admite.

------------------------------------------------------------------------

## DEC-046 — Tipos físicos y longitudes concretas

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** ABIERTO-31 del MER, DEC-001, DEC-014, DEC-041, Ley 1581 de 2012

**Contexto.** ABIERTO-31 dejaba sin fijar los tipos de dato físicos y las longitudes de las columnas, por depender del motor.

**Decisión.**

  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Uso                                   Tipo                                  Motivo
  ------------------------------------- ------------------------------------- ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Clave primaria                        bigint GENERATED ALWAYS AS IDENTITY   IDENTITY es SQL estándar y, a diferencia de serial, no deja secuencia huérfana ni admite insertar el valor a mano. bigint porque una bitácora de retención indefinida (DEC-014) agota integer antes de lo que parece

  Cédula, correo, nombres de catálogo   citext con índice único               Sin insensibilidad a mayúsculas, «Mesero» y «mesero» serían cargos distintos y la obligatoriedad documental condicionada fallaría en silencio

  Instantes                             timestamptz                           Un timestamp sin zona hace ambiguo justo el dato que debe ser inequívoco (RN-07)

  Fechas de calendario                  date                                  Un vencimiento o un retiro no tienen hora

  Importes                              numeric(14,2)                         Nunca coma flotante: el redondeo binario es inaceptable en un salario

  Días de novedad                       numeric(6,1)                          Admite media jornada sin inventar una unidad. El valor lo digita el administrador (RN-12, DEC-006)

  Datos de salud                        bytea cifrado con pgcrypto            Categoría sensible del artículo 5 de la Ley 1581 de 2012

  Vigencias contractuales               daterange generado STORED             Sostiene la restricción de no traslape de DEC-050. No es un dato digitable

  Huella de archivo                     character(64)                         SHA-256 en hexadecimal tiene longitud fija; varchar admitiría una huella truncada
  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Longitudes.** Se fijan por el dato, no por costumbre: 20 para el tipo de documento de identidad, 25 para teléfonos con indicativo internacional, 120 para nombres y apellidos, 160 para razones sociales y nombres de entidad, 255 para nombres de archivo originales, 500 para observaciones y motivos, 512 para rutas de almacenamiento de objetos y 1000 para descripciones extensas. Ninguna columna usa text sin límite.

**Consecuencias.** ABIERTO-31 queda cerrado. La cédula es clave única y **no** clave primaria, conforme a DEC-001: usarla como PK propagaría un dato personal a todas las tablas relacionadas, contra el principio de minimización de la Ley 1581, y haría imposible corregir un error de digitación.

------------------------------------------------------------------------

## DEC-047 — La bitácora de auditoría se particiona por año y es de solo inserción

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-07, RN-19, DEC-014, DEC-028, DEC-045, Decreto 1072 de 2015 art. 2.2.4.6.13

**Contexto.** La bitácora es la tabla de mayor crecimiento del sistema y la única con retención indefinida por decisión (DEC-014) y por norma (veinte años del Decreto 1072). Sin partición, en pocos años cualquier consulta de auditoría recorre toda la historia.

**Decisión.** compartido.registro_auditoria se declara PARTITION BY RANGE (ocurrido_en), con una partición por año natural y una partición DEFAULT de reserva. La clave primaria es compuesta (id, ocurrido_en), porque PostgreSQL exige que toda restricción única de una tabla particionada incluya la clave de partición.

**Solo inserción, y de verdad.** El rol de aplicación recibe SELECT e INSERT, y **no** UPDATE ni DELETE. Revocar únicamente sobre la tabla padre **no basta**: una sentencia dirigida a la partición (UPDATE compartido.registro_auditoria_2026 …) se valida contra el permiso de la partición, no contra el del padre. Por eso la revocación se aplica también a cada partición existente, y la creación de particiones nuevas se hace exclusivamente mediante la función compartido.crear_particion_auditoria(anio), que crea el rango y deja los privilegios correctos **en el mismo acto**.

**Motivo de la función.** ALTER DEFAULT PRIVILEGES concede INSERT y UPDATE al rol de aplicación sobre cualquier tabla nueva del esquema, incluida una partición creada el año que viene. Sin la función, bastaría con que quien opere la base creara la partición con un CREATE TABLE suelto para que el invariante de bitácora inmutable quedara roto sin que ningún error lo delatara.

**Consecuencias.** La partición del año siguiente debe crearse **antes** de que empiece: si la partición DEFAULT ya contiene filas de ese año, PostgreSQL rechaza la creación. Queda como tarea operativa recurrente, en el último trimestre de cada año. La retención legal de veinte años se cubre además con la copia local de DEC-043; la partición resuelve el rendimiento, no el archivo.

------------------------------------------------------------------------

## DEC-048 — El núcleo compartido lo forman empleados, seguridad y compartido

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Arquitectura.md §3, RN-07, DEC-045 · **Modifica:** la regla de acoplamiento de Arquitectura.md §3

**Contexto.** Arquitectura.md §3 admite dependencia hacia empleados por ser el agregado raíz, y no admite dependencia inversa. Al construir el esquema físico aparecieron **diecinueve** claves foráneas desde otros esquemas hacia seguridad.cuenta_acceso: son las columnas que responden «qué cuenta ejecutó esta acción», que RN-07 exige registrar en toda escritura.

**Decisión.** Se declara explícitamente un **núcleo compartido** de tres esquemas —empleados, seguridad y compartido— hacia el cual cualquier módulo puede depender. La regla de acoplamiento de Arquitectura.md §3 se reformula así:

Ningún módulo accede a las tablas de otro. Se admite dependencia hacia los tres esquemas del núcleo compartido —empleados, seguridad y compartido—, y únicamente **de solo lectura**: ningún módulo escribe en las tablas de otro. No se admite dependencia inversa desde el núcleo hacia un módulo, con la excepción registrada en esta misma decisión.

**Alternativa evaluada y descartada.** Guardar el identificador de la cuenta actuante sin clave foránea, como un bigint suelto. Descartada: convierte una garantía del motor en una convención del código. Una auditoría cuyo actor apunta a una cuenta inexistente es una auditoría que no acredita nada, y RN-07 existe precisamente para que acredite. El precio —una dependencia declarada de solo lectura— es mucho menor que el de perder la integridad referencial del actor.

**Excepción registrada: empleados.solicitud_habilitacion → documental.tipo_documento.** Es la única dependencia del núcleo hacia un módulo. Se conserva deliberadamente:

- La solicitud de habilitación es **una sola entidad parametrizada por tipo** (DEC-037): actualización de datos o carga de documento. Cuando es de carga, debe indicar **qué** tipo de documento habilita, y esa relación se garantiza con una restricción bicondicional (tipo = 'CARGA_DE_DOCUMENTO' ⟺ tipo_documento_id IS NOT NULL).

- La alternativa limpia —mover el enlace a una tabla documental.habilitacion_carga— invierte la dependencia y respeta la regla, pero **rompe la restricción bicondicional**: ya no puede expresarse como un CHECK de una sola tabla y tendría que migrar a un disparador o al código de la aplicación.

- Se prefiere conservar una garantía declarativa del motor antes que la pureza del diagrama. La dependencia es de solo lectura hacia un catálogo estable: empleados nunca escribe en documental.

------------------------------------------------------------------------

## DEC-049 — Dependencias reales entre módulos que Arquitectura.md no listaba

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Arquitectura.md §3, RF-SST-11, RF-SST-12, RF-FIR-01, Resolución 0312 de 2019 art. 30

**Contexto.** Al materializar el modelo aparecieron tres desajustes entre las dependencias que Arquitectura.md §3 declara y las que el modelo necesita.

**Decisión.**

1.  **sst depende de novedades, y así se declara.** La investigación de un accidente de trabajo o de una enfermedad laboral se enlaza con la novedad de ausentismo que ese evento produjo —ACCIDENTE_DE_TRABAJO y ENFERMEDAD_LABORAL son tipos de novedad—, y el indicador de ausentismo por causa médica del artículo 30 de la Resolución 0312 se calcula sobre esas novedades. La dirección es la correcta: SST consume el evento de ausentismo; novedades no sabe nada de SST. No hay ciclo. Arquitectura.md §3 se corrige para listar novedades entre las dependencias de sst.

2.  **firma no depende de documental ni de contratos,** contra lo que declaraba §3. El documento a firmar se referencia de forma polimórfica (documento_tipo, documento_id), porque el módulo de firma debe poder firmar cualquier documento del sistema —incluidos los que módulos futuros añadan— sin modificar su esquema cada vez. §3 se corrige.

3.  **sst no depende de biblioteca por clave foránea.** El vínculo se resuelve al revés y sin acoplamiento: la biblioteca marca a qué proceso del SG-SST pertenece cada espacio documental (DEC-053). §3 se corrige.

**Consecuencias.** Arquitectura.md §3 pasa a reflejar el modelo real. Un documento de arquitectura que no coincide con el esquema es peor que no tenerlo: da por garantizadas fronteras que nadie sostiene.

------------------------------------------------------------------------

## DEC-050 — El traslape de contratos vigentes lo impide el motor, no la aplicación

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-03, INV-CON-02, CU-031 paso 5 y FE-01, DEC-041

**Corrección del 20 ago 2026.** La trazabilidad original citaba RN-09, que trata de otra cosa —el empleado no accede a su propio historial de asistencia—. La invariante de no traslape es **INV-CON-02** del MER; no existe ninguna regla de negocio numerada que la enuncie, porque nació como invariante del modelo de dominio y no del catálogo de reglas. El mismo error estaba en el rótulo de la prueba negativa correspondiente y quedó corregido en Esquema\\pruebas\\01_invariantes.sh.

**Contexto.** CU-031 paso 5 exige verificar que el empleado no tenga otro contrato vigente traslapado. Verificarlo con una consulta previa a la inserción **no es suficiente**: dos peticiones simultáneas pueden pasar ambas la comprobación y grabar ambas.

**Decisión.** Se declara EXCLUDE USING gist (periodo_laboral_id WITH =, vigencia WITH &&) WHERE (estado = 'VIGENTE') sobre contratos.contrato, apoyada en una columna vigencia daterange generada STORED y en la extensión btree_gist.

**Por qué ahora y no antes.** El MER no podía declararla porque el motor era una decisión abierta y EXCLUDE no es portable. DEC-041 fijó PostgreSQL 18 y con ello la restricción pasó de ser una recomendación a ser exigible.

**Consecuencias.** La regla se cumple aunque el código de aplicación se equivoque o alguien escriba directamente en la base. Queda verificada con prueba negativa: insertar un contrato vigente traslapado es rechazado por el motor. La restricción es **no portable**: migrar a otro motor obligaría a rediseñar esta garantía, y queda registrado.

------------------------------------------------------------------------

## DEC-051 — Las enumeraciones se aplican con CHECK, no con tipos ENUM ni con tablas de catálogo

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Criterio C7 del MER, DEC-024, DEC-027, Glosario.md

**Contexto.** El modelo distingue dos cosas que se parecen: los **catálogos administrables** —cargos, turnos y los ocho campos sociodemográficos—, que el administrador modifica sin intervención técnica, y las **enumeraciones fijas** —estados, tipos de contrato, tipos de novedad—, que solo cambian si cambia una regla de negocio o una norma.

**Decisión.** Los catálogos administrables son tablas (cargo, catalogo_parametrico, elemento_catalogo). Las enumeraciones fijas se aplican con restricciones CHECK … IN (…) sobre columnas varchar, en las **180** restricciones de verificación del esquema.

**Alternativas evaluadas.**

- *Tipos ENUM nativos de PostgreSQL.* Descartada. Añadir un valor exige ALTER TYPE, que no puede ejecutarse dentro de una transacción con otros cambios en versiones anteriores y complica las migraciones de Flyway; y quitarlo es imposible sin recrear el tipo y todas sus columnas.

- *Una tabla de catálogo por enumeración.* Descartada. Convertiría en administrable algo que **no debe serlo**: los seis tipos de contrato del Anexo A los fija el Código Sustantivo del Trabajo, no el administrador. Una tabla invita a editarlos; un CHECK deja constancia de que cambiarlos es una decisión de negocio que pasa por una migración revisada.

**Consecuencias.** El diccionario de datos publica los valores admitidos de cada columna extrayéndolos de las propias restricciones, de modo que la documentación no puede desviarse de lo que el motor acepta.

------------------------------------------------------------------------

## DEC-052 — El proceso diario de vencimientos registra su ejecución

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-NOT-07, DEC-028, CU-029

**Contexto.** DEC-028 estableció que los hitos de alerta ya emitidos se persisten para no duplicar avisos. Faltaba el otro lado del problema: si el proceso diario no corre —el servidor estuvo caído, el despliegue tardó— nadie se entera, y los avisos de ese día simplemente no existen.

**Decisión.** Se añade notificaciones.ejecucion_vencimientos, que registra cada ejecución del proceso con su fecha, su instante de inicio y fin, su resultado y el número de avisos emitidos.

**Motivo.** Permite responder dos preguntas que hoy no tienen respuesta: «¿corrió ayer?» y «¿por qué no llegó el aviso de este documento?». Sin ella, la ausencia de un aviso es indistinguible de la ausencia de un vencimiento, y esa ambigüedad es inaceptable en un sistema cuyo valor está en avisar a tiempo.

**Consecuencias.** Una tabla más, de crecimiento acotado (una fila diaria). Habilita la reanudación: al iniciar, el proceso puede procesar los días no ejecutados en lugar de saltárselos.

------------------------------------------------------------------------

## DEC-053 — El proceso del SG-SST se marca en la biblioteca, y no al revés

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-BIB-01, RF-SST-19, RF-SST-20, DEC-039, Arquitectura.md §3

**Contexto.** El SG-SST organiza sus documentos controlados por proceso del ciclo PHVA. Esos documentos viven en la biblioteca documental genérica. Enlazarlos exigía que uno de los dos módulos conociera al otro.

**Decisión.** biblioteca.biblioteca_documental lleva una columna proceso_sst que marca a qué proceso del SG-SST corresponde el espacio documental, nula cuando no corresponde a ninguno. sst **no** tiene ninguna clave foránea hacia biblioteca.

**Motivo.** La biblioteca es el mecanismo de escalabilidad documental del sistema (DEC-020): habilita espacios nuevos sin desarrollo. Si sst dependiera de ella, cada espacio nuevo obligaría a tocar el módulo de SST. Con la marca en la biblioteca, crear un espacio de un proceso nuevo es un dato, no un despliegue. La marca es una etiqueta con lista cerrada, no una clave foránea: la biblioteca no depende del esquema de SST, solo conoce el nombre del proceso.

**Consecuencias.** Se retira la dependencia sst → biblioteca que Arquitectura.md §3 declaraba (ver DEC-049). Las bibliotecas siguen siendo exclusivas del administrador conforme a DEC-039.

------------------------------------------------------------------------

## DEC-055 — Tres roles de base de datos y tres excepciones al no borrado

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-19, RN-07, criterio C6 del MER, OWASP A01 y A05, DEC-014

**Contexto.** RN-19 establece que el sistema no elimina físicamente nada. Una regla así no se sostiene en el código: basta un DELETE mal escrito para violarla sin que nadie lo note.

**Decisión.** Tres roles con separación estricta:

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Rol                  Qué puede hacer                                                                                                                          Por qué
  -------------------- ---------------------------------------------------------------------------------------------------------------------------------------- ----------------------------------------------------------------------------------------------------
  recuca_migracion     **Dueño** de todos los objetos; aplica el DDL (Flyway se conecta con él)                                                                 El único que puede alterar la estructura

  recuca_app           SELECT, INSERT, UPDATE acotados. **Ningún DELETE** salvo las tres excepciones. No es dueño de nada y no tiene CREATE en ningún esquema   Aunque la aplicación quedara comprometida, no puede quitarse una restricción ni borrar la bitácora

  recuca_lectura       Solo SELECT                                                                                                                              Reportes y consultas externas
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Las tres excepciones al criterio C6.** El MER registraba dos; son tres, y las tres son estado operativo, no información de negocio:

1.  seguridad.contrasena_anterior — la política conserva las cinco últimas (DEC-026); la sexta se borra porque conservarla no aporta nada y prolonga la exposición de un hash.

2.  compartido.aviso_vencimiento_emitido — corregir una fecha de vencimiento borra los hitos de esa entidad para que los avisos se recalculen (CU-029 paso 6).

3.  seguridad.sesion — **la que faltaba en el MER.** Cerrar sesión o expirarla elimina la fila. Conservar sesiones cerradas indefinidamente sería acumular tokens sin valor probatorio: el hecho auditable —que hubo un inicio de sesión— queda en la bitácora, que sí es indeleble.

**Además, escrituras acotadas por columna.** La evidencia de firma, las mediciones históricas de indicadores y las versiones de documentos, archivos y contratos **no admiten UPDATE** salvo en las columnas nominadas que el flujo requiere (la marca de versión vigente, el estado del firmante).

**Consecuencias.** Verificado con pruebas de privilegio: el rol de aplicación no puede borrar empleados, contratos, documentos ni auditoría, ni crear tablas; sí puede borrar en las tres excepciones. Queda como tarea de despliegue crear los tres roles con contraseña propia gestionada fuera del repositorio (RF-USR-14, OWASP A07).

------------------------------------------------------------------------

## DEC-056 — Correcciones de trazabilidad detectadas al construir el modelo físico

**Fecha:** 19 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Arquitectura.md §6, M02 CU-007, MER Parte 2, RF-USR-16, CU-031, RN-21

**Contexto.** Materializar el esquema obligó a leer cada requisito contra cada tabla. Ese contraste dejó al descubierto seis defectos de documentación y uno de modelado.

**Decisión.** Se aplican las siguientes correcciones.

  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
            \# Documento                                                      Dice                                                                           Debe decir                Motivo
  ------------ -------------------------------------------------------------- ------------------------------------------------------------------------------ ------------------------- ------------------------------------------------------------------------------------------------------------------------------------------
             1 Arquitectura.md §6, viñeta «Validación de archivos cargados»   RF-DOC-09                                                                      RF-DOC-05                 RF-DOC-09 no existe: los requisitos llegan hasta RF-DOC-08. RF-DOC-05 fija la lista cerrada de formatos

             2 M02_Gestion_Empleados.md, CU-007 paso 2                        (RN-21, RF-EMP-16)                                                             (RN-21, RF-EMP-12)        RF-EMP-16 no existe: los requisitos llegan hasta RF-EMP-15. RF-EMP-12 introduce el periodo laboral del que se deriva la fecha de ingreso

             3 Arquitectura.md §3                                             dependencias de sst, firma y biblioteca                                        según DEC-049 y DEC-053   El documento declaraba fronteras que el modelo no sostiene

             4 MER Parte 2, módulo de capacitaciones                          «12 entidades» y lista 14                                                      «14 entidades»            Error de conteo

             5 MER Parte 2, criterio C6                                       «dos excepciones»                                                              «tres excepciones»        Falta seguridad.sesion (DEC-055)

             6 Registro de Decisiones                                         sección «Decisiones pendientes de tomar» intercalada entre DEC-041 y DEC-042   al final del documento    Una sección de estado en medio de un registro cronológico se lee como si aplicara solo a lo anterior
  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Defecto de modelado corregido: la restricción de la cuenta de respaldo.** Estaba escrita como implicación —«si no es de respaldo, tiene empleado»— y dejaba pasar una cuenta de respaldo **con** empleado asociado, que es justo lo que RF-USR-16 prohíbe. Se corrige a bicondicional: (tipo_cuenta = 'RESPALDO') = (empleado_id IS NULL). Verificado con prueba negativa en ambos sentidos.

**Aclaración, no corrección: CU-031 y RN-21 no se contradicen.** CU-031 paso 2 conserva el área o dependencia **asociada al contrato**, y RN-21 prohíbe duplicarla **en la ficha del empleado**. Son cosas distintas: el contrato guarda una fotografía histórica —«el área que tenía este cargo cuando se firmó»—, mientras la ficha la deriva del cargo actual. Si el contrato no la guardara, una reorganización posterior reescribiría el pasado. Se recomienda añadir esta aclaración a RN-21 para que la lectura conjunta no vuelva a parecer contradictoria.

**Consecuencias.** Ninguna corrección altera el alcance ni añade requisitos. Todas son de trazabilidad, salvo la de la cuenta de respaldo, que corrige una garantía que no se estaba cumpliendo.

------------------------------------------------------------------------

------------------------------------------------------------------------

## DEC-057 — Maven multimódulo, un módulo por contexto delimitado

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Arquitectura.md §2 y §3, DEC-041

**Contexto.** DEC-041 fijó monorepo y monolito modular, pero no cómo se materializa la modularidad. Con un único módulo Maven, «modular» es una intención del autor: nada impide que el controlador llame al repositorio ni que el dominio importe JPA.

**Decisión.** Un módulo Maven por contexto: recuca-compartido (núcleo compartido), recuca-seguridad (M01) y recuca-arranque (adaptadores, migraciones y configuración). Los módulos siguientes se añaden con la misma forma. El padre **no hereda** de spring-boot-starter-parent; importa el BOM de Spring Boot y solo el módulo de arranque declara Spring como dependencia.

**Justificación.** El grafo de dependencias de Maven es lo único que impide físicamente un import indebido. Si recuca-seguridad no tiene Spring en su classpath, escribir \@Service no compila; con un módulo único, compila y nadie se entera hasta que la deuda es cara.

**Alternativa descartada.** Módulo único con paquetes por capa y revisión manual. Cuesta menos hoy y falla exactamente cuando hay prisa, que es cuando importa. Con un solo desarrollador —el riesgo dominante del proyecto, §13— no hay revisor que lo detenga.

**Consecuencia.** Los casos de uso no llevan \@Service y se instancian explícitamente en ConfiguracionDeCasosDeUso. Es más verboso; a cambio, el dominio se prueba sin levantar contexto de Spring: las 26 pruebas de M01 corren en 0,2 segundos.

------------------------------------------------------------------------

## DEC-058 — Las reglas de arquitectura se prueban, no se enuncian

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Arquitectura.md §2

**Contexto.** Arquitectura.md declara reglas —el dominio no depende de la infraestructura, los controladores no tocan la persistencia— que ningún mecanismo verifica.

**Decisión.** Siete reglas se codifican como pruebas ArchUnit en ReglasDeArquitecturaTest: el dominio no conoce Spring ni JPA; la aplicación tampoco conoce la web; ni dominio ni aplicación dependen del módulo de arranque; los controladores no dependen de la persistencia; las entidades JPA no salen de su capa; y nadie llama a Instant.now() fuera de la capa externa.

**Justificación.** Una regla que solo vive en un documento se incumple sin que nadie lo note: basta un import y el compilador calla. Como prueba, ese import rompe la construcción, que es el único momento en que una regla así se respeta.

**Sobre la última regla.** Prohibir Instant.now() en dominio y aplicación es lo que hace comprobables las reglas que dependen del tiempo. La caducidad de la credencial inicial a los treinta días (RF-USR-13) se prueba en milisegundos porque el instante entra como parámetro; con la llamada estática incrustada, probarla exigiría esperar treinta días o reescribir bytecode.

------------------------------------------------------------------------

## DEC-059 — Token de sesión opaco con huella almacenada, no JWT

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-10, RF-USR-11, MER §5.2

**Contexto.** El MER define seguridad.sesion con token_hash char(64), pero ningún documento explicaba por qué no se usa un JWT, que es lo habitual en una API REST con frontend separado.

**Decisión.** Token opaco de 256 bits de entropía, entregado una sola vez al iniciar sesión. En la base se guarda su huella SHA-256 en hexadecimal; el token en claro nunca se persiste.

**Justificación.** RF-USR-10 exige invalidar la sesión **en el servidor** al cerrar sesión, y RF-USR-11 cerrar de inmediato las sesiones activas al registrar un retiro. Un JWT autocontenido sigue siendo válido hasta su expiración, de modo que cumplir ambos requisitos obligaría a mantener una lista de revocados consultada en cada petición: exactamente la tabla de sesiones que el MER ya define, más un token descifrable que no aporta nada.

**Por qué la huella y no el token.** Un volcado de la tabla de sesiones con tokens en claro es suplantación inmediata de todas las sesiones abiertas. Con la huella, ese mismo volcado no sirve para entrar.

**Por qué SHA-256 sin sal, y no bcrypt.** El token ya tiene 256 bits de entropía: no hay diccionario que precomputar, que es de lo que la sal protege. Y la huella debe ser determinista para poder buscarse por índice; con bcrypt habría que recorrer toda la tabla en cada petición.

------------------------------------------------------------------------

## DEC-060 — La bitácora se escribe en transacción propia

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-07, RF-USR-04, Anexo H

**Contexto.** El adaptador de auditoría comparte por defecto la transacción del caso de uso que lo invoca.

**Decisión.** AuditorJdbc.registrar se ejecuta con REQUIRES_NEW.

**Justificación.** RF-USR-04 exige registrar los intentos de autenticación fallidos, y esos casos de uso terminan lanzando una excepción. Con la transacción compartida, la excepción retrocedería también el asiento: el sistema no dejaría rastro justo de los intentos que más interesa vigilar. Un ataque de fuerza bruta sería invisible en la bitácora.

**Consecuencia asumida.** El asiento se conserva aunque la operación de negocio falle después. Es lo correcto para una bitácora —registra intentos, no solo resultados— y coherente con que la tabla tenga columna resultado.

**Riesgo residual.** La escritura de auditoría abre una conexión adicional. Con el tamaño de Recuca no es problema; conviene tenerlo presente si el pool se ajustara a la baja.

------------------------------------------------------------------------

## DEC-061 — Entidades JPA separadas de los agregados de dominio

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Arquitectura.md §2, DEC-057

**Contexto.** Lo más rápido es anotar el agregado con \@Entity y ahorrarse el mapeo.

**Decisión.** Cada agregado tiene una entidad JPA propia en la capa de persistencia, y el adaptador traduce entre ambas.

**Justificación.** JPA exige constructor sin argumentos y escritura de campos por reflexión: precisamente los huecos que el agregado cierra para sostener sus invariantes. CuentaAcceso valida en su constructor que una cuenta de respaldo no tenga empleado; con \@Entity, Hibernate rehidrata saltándose esa validación y el objeto puede existir en un estado que el dominio declara imposible.

**Costo asumido.** Un mapeo explícito por agregado. Es trabajo mecánico, localizado en un solo archivo por contexto, y detectable: si falta un campo, la prueba de integración lo descubre.

------------------------------------------------------------------------

## DEC-062 — Tipo JDBC propio para las columnas citext

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** DEC-015, MER criterio C3

**Contexto.** El correo de acceso es citext para que la unicidad no dependa de mayúsculas. Hibernate no conoce ese tipo: el controlador JDBC lo reporta como Types.OTHER y la validación de esquema rechaza el mapeo a varchar. Declararlo OTHER sin más hace que el valor se envíe como bytea, y la consulta falla con «operator does not exist: citext = bytea», un error que no sugiere en absoluto dónde está la causa.

**Decisión.** Se introduce TipoCitext, que separa las dos preguntas: **cómo se enlaza el valor** —como cadena— y **qué tipo declara ser** —OTHER, que es lo que la base informa—.

**Justificación.** Las dos alternativas eran peores. Renunciar a citext y normalizar en la aplicación deja la unicidad a merced de que ningún camino de escritura olvide normalizar. Desactivar la validación de esquema apaga la única comprobación automática de que el mapeo y la base siguen coincidiendo.

**Nota.** El mismo mecanismo cubre direccion_origen, de tipo inet, con un transformador de escritura que añade la conversión explícita.

------------------------------------------------------------------------

## DEC-063 — ~~El cambio de contraseña cierra todas las sesiones~~

**Fecha:** 20 ago 2026 · **Estado:** ~~Anulada por DEC-065 el 20 ago 2026~~ · **Trazabilidad:** RF-USR-08, RF-USR-10, CU-129

**Motivo de la anulación.** Esta decisión se tomó al construir el caso de uso sin haber leído su especificación, que ya lo había resuelto en sentido contrario y con argumento propio: CU-129 establece expresamente que el cambio de contraseña propio **no** cierra las demás sesiones, porque el usuario acaba de acreditar su identidad con la contraseña actual. La decisión vigente es DEC-065. Se conserva el texto como registro de lo que se decidió y por qué se revocó.

**Contexto.** Ningún requisito dice qué ocurre con las sesiones abiertas cuando el titular cambia su contraseña.

**Decisión.** Se cierran todas, incluida aquella desde la que se ejecuta el cambio.

**Justificación.** El motivo más frecuente para cambiar una contraseña es sospechar que alguien la tiene. Si la sesión del intruso sobrevive al cambio, la operación no sirve para nada: seguirá dentro hasta que expire por inactividad, y cada petición suya renueva esa ventana. El costo para el titular es volver a entrar una vez.

**Consecuencia sobre CU-002.** Tras el cambio, la aplicación debe llevar al usuario a la pantalla de acceso. Conviene reflejarlo en el flujo del caso de uso.

------------------------------------------------------------------------

## DEC-064 — La política de contraseñas no exige mezclar tipos de carácter

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-08

**Contexto.** RF-USR-08 enumera cuatro reglas —longitud mínima de doce, contraste contra listas de filtraciones, no reutilizar las cinco anteriores, no coincidir con el documento— y no menciona reglas de composición. Es habitual añadirlas por costumbre.

**Decisión.** No se añaden. La política implementa exactamente las cuatro reglas del requisito.

**Justificación.** Las guías vigentes —NIST SP 800-63B— desaconsejan las reglas de composición: no aumentan la entropía real y empujan a patrones predecibles del tipo Recuca2026!, que un atacante prueba antes que una cadena aleatoria de la misma longitud. Lo que sí protege es la longitud y el contraste contra contraseñas ya filtradas, que son dos de las cuatro reglas que el requisito efectivamente pide.

**Se deja escrito porque es un cambio silencioso en potencia.** Si en el futuro alguien añade «debe incluir un número y un símbolo» creyendo que refuerza la política, estará contradiciendo esta decisión sin saberlo. Hacerlo exige revisar este registro primero.

**Detalle de implementación.** La política acumula **todos** los incumplimientos y los devuelve juntos, en vez de abortar en el primero. Devolverlos de uno en uno obliga al usuario a descubrir la política por ensayo y error, y el resultado práctico es que elige la contraseña más pobre que el sistema acepte.

------------------------------------------------------------------------

## Defectos corregidos durante la construcción

Materializar el código obligó a ejecutar el esquema contra un motor real y a usarlo desde una aplicación. Ese contraste dejó al descubierto dos defectos que las revisiones sobre documento no habían encontrado.

**1. Hueco de privilegios en las particiones de la bitácora.** El script revocaba UPDATE sobre compartido.registro_auditoria a recuca_app, pero no sobre sus particiones. Una sentencia dirigida a la partición —UPDATE compartido.registro_auditoria_2026 ...— se valida contra el ACL de la partición, no contra el del padre, de modo que la aplicación **podía modificar la bitácora** pese a la revocación. Contradice RN-07 y el invariante INV-AUD-01.

Corregido en dos frentes: se revoca sobre todas las particiones existentes, y se añade la función compartido.crear_particion_auditoria(anio) como único camino admitido para crear particiones nuevas, que crea el rango y aplica los privilegios correctos en el mismo acto. Sin ella, ALTER DEFAULT PRIVILEGES concedería UPDATE sobre cada partición futura y el invariante volvería a romperse en silencio el 1 de enero.

**2. Valores de origen_cambio fuera del dominio permitido.** El primer código de auditoría escribía valores como AUTENTICACION en la columna origen_cambio, que ck_auditoria_origen restringe a ADMINISTRADOR, EMPLEADO_BAJO_SOLICITUD y SISTEMA. La columna responde a «quién originó el cambio», no a «qué operación»: esa la dice accion. Corregido sustituyendo las cadenas sueltas por la enumeración OrigenDelCambio, de modo que un valor inválido deje de compilar en vez de fallar al guardar.

------------------------------------------------------------------------

## DEC-065 — Se anula DEC-063: el cambio de contraseña propio NO cierra las demás sesiones

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Anula:** DEC-063 · **Trazabilidad:** CU-129, CU-128, RF-USR-05, RF-USR-08

**Contexto.** DEC-063 decidió que cambiar la contraseña cerrara todas las sesiones de la cuenta, incluida la que ejecuta el cambio. La decisión se tomó al construir el caso de uso **sin haber leído su especificación**, que ya había resuelto la cuestión en sentido contrario y con argumento propio.

**Qué dice la especificación.** CU-129 lo cierra en su apartado «Decisión de diseño»: el cambio de contraseña propio *no* cierra las demás sesiones, a diferencia de CU-128. El motivo es la diferencia entre lo que cada caso de uso acredita. En CU-128 el usuario solo demostró tener acceso a su buzón, y el motivo típico de llegar a esa pantalla es sospechar que alguien más entró: cerrar las sesiones protege. En CU-129 el usuario acaba de acreditar su identidad tecleando su contraseña actual, de modo que cerrarle sus otras sesiones es una molestia sin beneficio de seguridad.

**Decisión.** Se anula DEC-063. El comportamiento vigente es el de la especificación:

  ---------------------------------------------------------------------------------------------------------
  Caso de uso                                      ¿Cierra las demás sesiones?   Qué acreditó el usuario
  ------------------------------------------------ ----------------------------- --------------------------
  CU-129 · cambiar la contraseña propia            **No**                        Su contraseña actual

  CU-128 · recuperar contraseña olvidada           **Sí**                        Acceso a su buzón

  CU-130 · restablecimiento por el administrador   **Sí**                        Nada; lo hace un tercero
  ---------------------------------------------------------------------------------------------------------

**Consecuencia añadida.** Al no cerrar la sesión en curso, hubo que implementar lo que CU-129 paso 9 pide y DEC-063 hacía innecesario: **elevar la sesión restringida a plena**. El usuario que entra con su credencial inicial cambia la contraseña y continúa trabajando sin volver a autenticarse.

**Lección, que es la parte que vale la pena conservar.** El error no fue elegir mal entre dos opciones razonables: fue decidir sobre algo que ya estaba decidido. La especificación de un caso de uso se lee **antes** de implementarlo, no después de que las pruebas pasen en verde. Unas pruebas verdes solo demuestran que el código hace lo que el programador creyó; no que sea lo acordado.

------------------------------------------------------------------------

## DEC-066 — El puerto hacia empleados devuelve tres campos, no la ficha

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Arquitectura.md §3, RN-11, RF-USR-01, CU-003, CU-130

**Contexto.** CU-003 y CU-130 necesitan saber si un empleado está activo (RN-11) y cuál es su correo (RF-USR-01). Ese dato pertenece al contexto de empleados.

**Decisión.** Un puerto EstadoDelEmpleado con exactamente tres campos — identificador, si está activo y el correo—, declarado por M01 e implementado por un adaptador de la capa externa.

**Justificación.** Un puerto que devolviera el empleado completo acoplaría el contexto de seguridad a cada cambio del Anexo D, que tiene cuarenta y dos campos y va a seguir moviéndose. Con tres campos, M01 solo se entera de lo que necesita para aplicar **sus propias** reglas. La dependencia queda invertida y la flecha entre contextos conserva la dirección que declara Arquitectura.md §3.

**Alternativa descartada.** Que M01 llame al módulo de empleados. Hoy no existe ninguna regla de negocio que aplicar sobre esos tres campos, de modo que la llamada solo añadiría acoplamiento. **Queda escrita la condición de revisión:** si algún día hiciera falta lógica del contexto de empleados, este adaptador debe pasar a llamar a M02 en vez de consultar su tabla.

------------------------------------------------------------------------

## DEC-067 — Toda consulta de la bitácora exige rango de fechas, con tope de un año

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-005 FE-02, DEC-014, RN-19

**Contexto.** CU-005 FE-02 dice que si el volumen compromete el tiempo de respuesta, el sistema debe solicitar acotar el rango antes de ejecutar. No fija el límite.

**Decisión.** El rango de fechas es **obligatorio** y no puede superar **un año**. Ambas condiciones se comprueban antes de tocar la base.

**Justificación.** La bitácora se conserva de forma indefinida (DEC-014) y es la tabla que más crece: una consulta sin filtros recorrería años de registros y degradaría el servicio para todos los demás usuarios. Un año cubre cualquier revisión ordinaria y cualquier inspección; lo que exceda se pide por tramos.

**Detalle que importa.** La comprobación va **antes** de ejecutar la consulta, no después de medir su tamaño. Comprobar el volumen consultando primero ya habría hecho el daño que la comprobación pretende evitar.

**Consecuencia.** La interfaz debe presentar el rango de fechas como campo obligatorio, con un valor por defecto razonable —el último mes— para que el caso normal no exija pensarlo.

------------------------------------------------------------------------

## DEC-068 — Consultar la bitácora es en sí mismo un hecho auditable

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RN-07, CU-005, Ley 1581 de 2012

**Contexto.** RN-07 obliga a auditar «todo cambio, aprobación, carga o eliminación relevante». Una consulta no es ninguna de esas cosas.

**Decisión.** La consulta de la bitácora se registra en la propia bitácora, con el número de registros devueltos.

**Justificación.** Puede parecer recursivo, y lo es, pero la bitácora contiene el rastro de la actividad de todo el personal: quién entró, cuándo, desde dónde y qué hizo. Es información que revela comportamiento, y saber quién la ha consultado forma parte de lo que RN-07 llama acciones críticas. Es además coherente con CU-019, que audita la descarga del perfil sociodemográfico por el mismo motivo.

**Alternativa descartada.** No auditar las consultas, por volumen. El volumen no es un problema real: consultar la bitácora es una acción del administrador, no un proceso automático, y ocurre unas pocas veces al mes.

------------------------------------------------------------------------

## DEC-069 — La matriz de permisos vive en el código, no en una tabla

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-006, RF-USR-02, RF-USR-03, §5.3

**Contexto.** CU-006 se llama «Administrar roles y permisos», lo que sugiere una pantalla de configuración con permisos editables.

**Decisión.** La matriz de permisos es una constante del código y CU-006 es **de consulta**. No existe ningún camino para crear roles, eliminarlos ni redefinir sus permisos, ni en la interfaz ni en la API.

**Justificación.** Es el alcance que fija la propia especificación del caso de uso. El sistema tiene dos roles definidos en RF-USR-02 y RF-USR-03; ningún requisito contempla más. Modelarlo como administración editable introduciría un mecanismo de permisos dinámicos que ningún requisito respalda y que multiplicaría la superficie de riesgo del control de acceso: una tabla de permisos editable es, por definición, una tabla donde un error de operación abre puertas.

**Dicho de otro modo:** si algún día hace falta un tercer rol, que exija cambiar el código y pasar por una decisión documentada es una garantía, no un inconveniente.

------------------------------------------------------------------------

## DEC-070 — Las clases de prueba de integración limpian la base al empezar

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-133, RN-06

**Contexto.** Las pruebas de integración comparten el contexto de Spring —es lo que hace que la suite tarde segundos y no minutos— y con él comparten la base de datos. Al añadir la segunda clase de pruebas apareció el síntoma: una clase que aprovisiona las cuentas administradoras hace fallar a otra que espera aprovisionarlas ella, porque RN-06 admite una sola cuenta administradora principal en todo el sistema.

**Decisión.** Cada clase de prueba de integración limpia las tablas de seguridad, la bitácora y los datos de empleado antes de ejecutar su primera prueba.

**Justificación.** Sin esto, el resultado de la suite depende del orden en que JUnit decida ejecutar las clases: pruebas que pasan o fallan según el día. Una suite así deja de ser una red de seguridad y se convierte en ruido que la gente aprende a ignorar.

**Nota sobre el borrado de la bitácora.** Es el único lugar del proyecto donde se borra de registro_auditoria, y ocurre exclusivamente en el perfil de prueba. En producción el rol de aplicación no tiene ese permiso, de modo que este código no podría ejecutarse aunque alguien lo invocara por error.

**Alternativa descartada.** Una base de datos por clase de prueba. Es más aislada y cuesta varios segundos de arranque por clase; con el tamaño actual de la suite, la limpieza explícita da el mismo aislamiento a un coste mucho menor.

------------------------------------------------------------------------

## DEC-071 — CU-133 recibe la credencial de respaldo en lugar de generarla y enviarla

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-133 pasos 6 y 7 y FE-03, RF-USR-14, RF-USR-16

**Contexto.** CU-133 pide que el sistema **genere** una credencial aleatoria para la cuenta de respaldo y la **envíe** al buzón institucional, sin mostrarla en pantalla, y que FE-03 revierta la creación si el envío falla. La implementación hace otra cosa: **recibe** la credencial en la petición.

**Por qué se apartó de la especificación.** El envío de correo es M14, que va en el bloque 2 del orden de desarrollo y todavía no existe. Generar una credencial aleatoria hoy, sin poder enviarla, produciría una cuenta de respaldo cuya contraseña **no conoce nadie**: exactamente lo contrario de una vía de recuperación. El caso de uso da por supuesto un canal de correo que en este momento del proyecto no está construido.

**Decisión.** La credencial de respaldo llega en la petición de aprovisionamiento y quien lo ejecute debe obtenerla de un gestor de secretos o de una entrada manual durante la puesta en marcha. No se almacena en claro en ningún punto ni aparece en la respuesta.

**Condición de revisión, que es la parte que no debe perderse.** Cuando M14 esté construido, este caso de uso debe volver al comportamiento de la especificación: generar la credencial, enviarla al buzón institucional y revertir si el envío falla. Queda anotado en el LEEME del backend junto a las demás carencias.

**Riesgo asumido mientras tanto.** La credencial viaja en el cuerpo de una petición HTTP. Con TLS no va en claro por la red, pero puede quedar en registros de servidores intermedios si alguno registra cuerpos de petición. **Es una razón más para que este endpoint quede fuera de la red pública durante la puesta en marcha**, como ya advierte su documentación.

------------------------------------------------------------------------

## DEC-072 — Dos precisiones sobre el ensayo de credenciales

**Fecha:** 20 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-USR-09, CU-128 FE-05, CU-001

**Contexto.** RF-USR-09 fija cinco intentos y quince minutos de bloqueo, pero no dice qué ocurre con los intentos que llegan **durante** el bloqueo. Y CU-128 FE-05 exige limitación de tasa «por correo y por dirección de origen» sin fijar cifras.

**Decisión 1 · Un bloqueo activo no se prolonga.** Los intentos fallidos que llegan mientras la cuenta está bloqueada se rechazan pero **no extienden** el bloqueo.

*Justificación.* Si se prolongara, bastaría con teclear contraseñas erróneas cada pocos minutos para dejar a alguien fuera de su cuenta de forma indefinida: el mecanismo que protege del ensayo de contraseñas se convertiría en una herramienta para negarle el servicio a su titular. Quince minutos por tanda es suficiente para que el ensayo sistemático deje de ser viable.

**Decisión 2 · Tres solicitudes de recuperación por hora y por correo; quince por hora y por origen.** El cupo por origen es más holgado porque varias personas de la misma oficina comparten dirección pública.

*Justificación de los números.* Tres es más de lo que necesita quien de verdad olvidó su contraseña —el primer enlace le sirve— y poco para quien intenta inundar un buzón ajeno o agotar la cuota del proveedor de correo. Son valores de partida, ajustables sin cambiar el diseño.

*Detalle que importa.* Al superarse el cupo, la solicitud se descarta **en silencio** y el usuario recibe el mismo mensaje de siempre. Contestar «demasiadas solicitudes» solo para los correos registrados volvería a delatar cuáles lo están, que es justo lo que el paso 3 de CU-128 evita.

**Nota sobre la implementación.** El limitador cuenta en memoria, lo que basta con una sola instancia (DEC-041, DEC-042). Con dos instancias detrás de un balanceador, cada una contaría por su lado y el cupo real se duplicaría; ese es el momento de sustituir el adaptador por uno respaldado por Redis o por la propia base. Al estar detrás de un puerto, el cambio afecta a una clase y a nada más.

------------------------------------------------------------------------

## DEC-073 — El Anexo H es la fuente autorizada de los literales de auditoría, y se amplía por decisión, no por conveniencia

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Anexo H, RF-USR-04, RF-EMP-05, CU-005

**Contexto.** Al terminar M01 se comparó el enumerado AccionAuditable con el Anexo H del Análisis de Requisitos y **siete de sus literales no coincidían**. No eran errores de dedo: eran nombres escritos «como sonaban» al implementar cada caso de uso, sin volver al anexo. Entre ellos, CUENTA_BLOQUEADA_POR_INTENTOS por CUENTA_BLOQUEADA, CONTRASENA_CAMBIADA por CONTRASENA_MODIFICADA y ACCESO_RESTABLECIDO por CONTRASENA_RESTABLECIDA. Además, el enumerado declaraba dos literales que ningún caso de uso emitía (CUENTA_HABILITADA, CUENTA_DESBLOQUEADA) y le faltaban cuatro hechos que M01 sí produce y que el anexo no había previsto.

**Decisión 1 · El Anexo H manda.** El enumerado AccionAuditable copia el Anexo H **literalmente**, y ese enumerado es el único catálogo cerrado que existe: no hay tabla de acciones auditables ni clave foránea, por la razón que se explica en las consecuencias. Los siete literales divergentes se renombraron en todo el código y los dos huérfanos —CUENTA_HABILITADA y CUENTA_DESBLOQUEADA, que ningún caso de uso emitía— se eliminaron.

**Decisión 2 · El anexo se amplía cuando aparece un hecho auditable nuevo, y se amplía el anexo, no el código.** Se incorporaron al Anexo H cinco literales que la implementación de M01 hizo evidentes: ACCESO_CON_CUENTA_DE_RESPALDO (que estaba en el enumerado con otro nombre), CREDENCIAL_INICIAL_CADUCADA, RECUPERACION_SOLICITADA, RECUPERACION_COMPLETADA y BITACORA_CONSULTADA. Todos respetan el patrón OBJETO_VERBO_EN_PARTICIPIO que el propio anexo declara.

*Por qué BITACORA_CONSULTADA.* Consultar la bitácora es en sí un acto que debe quedar en la bitácora: es el registro que permite saber quién estuvo mirando los movimientos de los demás. Sin él, el único acceso no auditado del sistema sería precisamente el acceso a la auditoría.

**Consecuencias.** Nada impide mecánicamente repetir el error. registro_auditoria.accion es un varchar(60) cuya única restricción, ck_auditoria_accion, comprueba la **forma** del literal (\^\[A-Z\]\[A-Z0-9\_\]\*\$) y no su pertenencia al catálogo; no existe tabla de acciones auditables ni clave foránea, porque el catálogo cerrado vive en el enumerado AccionAuditable y una acción que ningún caso de uso emite no aporta nada por estar en una tabla. Un literal inventado se insertaría sin protestar y el filtro por tipo de acción de CU-005 simplemente no lo encontraría cuando el auditor lo buscara con el nombre del documento. Por eso cada módulo nuevo debe copiar sus literales del anexo antes de escribir el primer caso de uso, y no al revés, y por eso el criterio de cierre de cada módulo incluye una comparación explícita del enumerado contra el Anexo H. Se mantiene la restricción del anexo: **ningún asiento contiene contraseñas, credenciales ni tokens, en ningún formato, ni siquiera cifrados.**

------------------------------------------------------------------------

## DEC-074 — Ocho de los nueve catálogos paramétricos se entregan precargados; el de turnos, deliberadamente vacío

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-EMP-13, RF-EMP-15, RF-EMP-11, CU-132 FA-03, CU-007 FE-04, Anexo D

**Contexto.** CU-132 FA-03 y su criterio de aceptación 7 afirmaban que «en la puesta en marcha los **nueve** catálogos se entregan precargados con los valores del Anexo D». Es incumplible tal como está escrito: el Anexo D no fija dominio de valores para el turno —su celda de dominio remite al *catálogo administrable de turnos (RF-EMP-13)*— y RF-EMP-15, que sí ordena precargar, enumera **ocho** catálogos, no nueve. La carga inicial del esquema ya deja TURNO vacío y lo justifica en un comentario.

**Decisión.** Se precargan los **ocho** catálogos del perfil sociodemográfico con los dominios del Anexo D. El catálogo TURNO se crea vacío, igual que el de cargos (RF-EMP-11). Se corrigen en consecuencia CU-132 FA-03 y su criterio 7.

*Justificación.* Los turnos y los cargos son propios de Recuca: no los define ninguna clasificación externa ni ningún anexo. Precargarlos con valores plausibles —«Mañana», «Tarde», «Noche»— metería en la ficha de empleados reales datos que nadie validó, y el administrador que los viera ya cargados no tendría motivo para revisarlos. Es preferible una pantalla vacía que obliga a decidir. Etnia, discapacidad y nivel Sisbén están en el caso contrario: sus valores **sí** son oficiales (DANE, Ministerio de Salud, Sisbén IV) y dejarlos a la digitación libre degradaría la comparabilidad del perfil sociodemográfico ante una inspección.

**Consecuencias.** Antes de registrar al primer empleado, el administrador debe crear al menos un cargo (CU-131) y al menos un turno (CU-132), porque ambos campos son obligatorios en la ficha y en el esquema. CU-007 FE-04 se amplía para cubrir los dos casos —antes solo nombraba el catálogo de cargos— y la puesta en marcha deja de ser «instalar y registrar»: tiene un paso previo de configuración que hay que documentar en el manual de despliegue.

------------------------------------------------------------------------

## DEC-075 — Cuando el Anexo H ofrece un literal específico y uno genérico, manda el específico

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** Anexo H, CU-131, CU-132, DEC-073

**Contexto.** CU-132 administra los nueve catálogos paramétricos sobre un único mecanismo genérico (DEC-020, DEC-024). El Anexo H, en cambio, ofrece para ese mismo caso de uso **dos familias de literales**: TURNO_CREADO / TURNO_MODIFICADO / TURNO_DESACTIVADO y ELEMENTO_CATALOGO_CREADO / ELEMENTO_CATALOGO_MODIFICADO / ELEMENTO_CATALOGO_DESACTIVADO. Emitir siempre los genéricos dejaría muertos los tres literales de turno; emitir siempre los de turno mentiría en los otros ocho catálogos.

**Decisión.** El literal específico manda cuando existe. CU-132 emite TURNO\_\* cuando el catálogo administrado es TURNO y ELEMENTO_CATALOGO\_\* para los ocho del perfil sociodemográfico. CU-131, que tiene caso de uso propio, emite CARGO\_\*.

*Justificación.* La bitácora se lee filtrando por tipo de acción (CU-005). Quien audite «qué se tocó de los turnos» busca TURNO\_\*; si esas operaciones se hubieran registrado como ELEMENTO_CATALOGO_MODIFICADO, tendría que leer cada asiento para saber a qué catálogo se refiere, que es exactamente lo que el filtro existe para evitar. La regla, además, resuelve el caso general: cada vez que el anexo ofrezca un literal específico, hay una razón de lectura detrás.

**Consecuencias.** El adaptador de auditoría de CU-132 recibe el código del catálogo y escoge el literal; es una correspondencia de tres entradas, no una condición dispersa por el caso de uso. Si en el futuro otro catálogo recibe literales propios en el Anexo H, se añade a esa correspondencia y nada más cambia.

------------------------------------------------------------------------

## DEC-076 — El periodo laboral lo abre CU-007, lo cierra CU-017 y lo sucede CU-127

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RF-EMP-12, RF-EMP-10, RN-13, RN-21, CU-007, CU-017, CU-127, DEC-023

**Contexto.** DEC-023 introdujo periodo_laboral como la entidad que sostiene el archivado del vínculo, y RN-21 estableció que la fecha de ingreso **no se almacena en la ficha** del empleado: se deriva del periodo laboral vigente. Al preparar M02 se encontró que **ningún caso de uso abría el primer periodo**. CU-007 terminaba en «el sistema crea el registro en estado activo»; CU-127 sí abría uno nuevo, pero sin decir con qué fecha; y CU-017 cambiaba el estado del empleado sin cerrar el vínculo.

**Decisión 1 · CU-007 abre el periodo número 1** con estado *vigente* y la fecha de ingreso capturada en el formulario. **La fecha de ingreso sí se captura.** Lo que RN-21 prohíbe es duplicarla como columna de empleado, no preguntarla: es un atributo del vínculo y se guarda en periodo_laboral.fecha_inicio.

*Por qué no basta con estampar la fecha del día.* Al poner el sistema en marcha hay que registrar a los empleados que **ya estaban vinculados**. Si CU-007 estampara la fecha de digitación, toda la plantilla existente aparecería ingresando el mismo día, y la antigüedad —insumo de liquidaciones, de vacaciones y de los reportes de M13— quedaría falseada desde el primer registro. CU-007 admite por eso fechas de ingreso pasadas y rechaza solo las futuras y las anteriores a la fecha de nacimiento.

**Decisión 2 · CU-017 cierra el periodo vigente** en el mismo paso en que retira al empleado, con la fecha y el motivo del retiro, y emite PeriodoLaboralCerrado junto con EmpleadoRetirado. El estado del empleado y el de su vínculo no pueden divergir.

**Decisión 3 · CU-127 abre el periodo siguiente** con numero_vinculo igual al del periodo cerrado más uno y fecha_inicio igual a la fecha del reingreso, que rechaza si es anterior a la fecha de retiro del periodo que acaba de archivar.

**Consecuencias.** uq_periodo_uno_vigente garantiza *a lo sumo* un periodo vigente por empleado; **no garantiza que haya al menos uno**. La base de datos aceptaría sin protestar un empleado activo sin periodo laboral, y el síntoma no aparecería en M02 sino en M03 o M04, cuando un documento o un contrato no supiera a qué vínculo pertenece. La invariante queda por tanto a cargo del caso de uso, y el criterio de cierre de M02 exige una prueba que recorra el ciclo completo: CU-007 abre el 1, CU-017 lo cierra, CU-127 abre el 2 y el 1 permanece cerrado para siempre (RN-13).

------------------------------------------------------------------------

## DEC-077 — Solo el fallo del suscriptor de seguridad revierte el retiro

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-017 FE-03, Arquitectura.md §4, RN-11, RN-14, CU-004

**Contexto.** Arquitectura.md §4 dice que «los efectos de EmpleadoRetirado deben ocurrir dentro de la misma transacción que el retiro», en plural y sin distinguir; y CU-017 FE-03 dice que si falla **la emisión** del evento el retiro se revierte. Ninguno de los dos responde a la pregunta que se plantea al escribir el código: ¿qué pasa si el evento se emite bien pero **un suscriptor** falla? Con cinco suscriptores previstos —seguridad, documental, ausentismos, firma y notificaciones—, tratarlos a todos igual lleva a uno de dos extremos indeseables: o un fallo del servicio de notificaciones impide registrar un retiro, o un empleado queda retirado con la cuenta abierta.

**Decisión.** Se distingue por suscriptor:

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Si falla…                                 ¿Se revierte el retiro?   Por qué
  ----------------------------------------- ------------------------- ----------------------------------------------------------------------------------------------------------------------------------------------
  El suscriptor de **seguridad** (CU-004)   **Sí**                    Es literalmente el estado que Arquitectura.md §4 declara inválido: retirado con cuenta habilitada

  Cualquier otro suscriptor                 **No**                    Una solicitud sin cancelar o una firma pendiente son residuos subsanables. Se registra el fallo y se alerta al administrador (CU-017 paso 9)
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Consecuencia técnica.** El mecanismo de publicación queda determinado por esta decisión y no al revés: ApplicationEventPublisher con \@EventListener **síncrono**, que participa en la transacción en curso, de modo que una excepción del suscriptor de seguridad revierte el retiro sin necesidad de compensaciones. Los demás suscriptores capturan sus propias excepciones y no las dejan escapar. **Queda descartado \@TransactionalEventListener(AFTER_COMMIT)**, que es la anotación que primero viene a la mente: difiere el efecto a después del *commit* y con ella el retiro quedaría confirmado con la cuenta todavía habilitada.

**Nota sobre lo que se corrigió al tomarla.** El javadoc de DeshabilitarCuentaPorRetiro afirmaba que «el criterio es explícito en el caso de uso». No lo era: CU-017 FE-03 habla del fallo de la emisión, no del fallo de un suscriptor. El javadoc se corrigió para atribuir el criterio a esta decisión, que es su origen real.

------------------------------------------------------------------------

## DEC-078 — La puesta en marcha tiene un paso previo por fuera de la aplicación

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-133, CU-007, CU-131, CU-132, RF-USR-14, DEC-074, OWASP A01

**Contexto.** Al documentar la consecuencia operativa de DEC-074 apareció un ciclo que ninguna especificación resolvía. CU-133 aprovisiona la primera cuenta administradora y necesita el **empleado** que ejercerá esas funciones. Crear ese empleado es CU-007, cuya precondición es «el administrador tiene sesión activa y rol autorizado». Y antes de CU-007 hacen falta un cargo (CU-131) y un turno (CU-132), con la misma precondición. **Los cuatro casos de uso se necesitan mutuamente y ninguno puede ser el primero.**

**Alternativas consideradas.**

  ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Opción                                                                                                                                  Ventaja                                                                                                       Por qué se descarta
  --------------------------------------------------------------------------------------------------------------------------------------- ------------------------------------------------------------------------------------------------------------- ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  **A.** Que CU-133 cree también el cargo, el turno y el empleado                                                                         Todo por el camino real, un solo paso                                                                         Acopla M01 al agregado de M02 y rompe la frontera entre contextos que sostiene toda la arquitectura (Arquitectura.md §3). Un caso de uso de seguridad no puede escribir en empleados

  **B.** Un «modo de puesta en marcha»: mientras no exista cuenta administradora, CU-131, CU-132 y CU-007 aceptan peticiones sin sesión   Todo por el camino real, con auditoría                                                                        Deja una superficie **sin autenticar** que crea empleados. La ventana se cierra sola al aprovisionar, pero durante ella cualquiera que alcance el servidor puede fabricarse un empleado y aprovisionarse como administrador. Es un fallo de control de acceso (OWASP A01) creado a propósito

  **C.** Un guion de arranque ejecutado por el rol de migración                                                                           Ninguna superficie sin autenticar; el rol que lo ejecuta ya tiene esos privilegios y el de la aplicación no   Los tres registros no pasan por las validaciones de sus casos de uso
  ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión: opción C.** La puesta en marcha incluye un paso previo, puesta_en_marcha/01_semilla_administrador.sql, ejecutado **una sola vez** con el rol recuca_migracion —el mismo que aplica las migraciones—, que inserta exactamente un cargo, un turno y un empleado: los del responsable de RRHH y SST. Inmediatamente después se invoca CU-133 y, a partir de ahí, **todo** ocurre por los casos de uso.

*Por qué el inconveniente de C es menor de lo que parece.* Las validaciones que esos tres registros se saltan son las de formato y las de flujo; **las reglas de negocio no se saltan**, porque viven en la base: uq_empleado_identidad, ck_empleado_correo_formato, ck_empleado_expedicion, las claves foráneas al cargo y al turno y el resto de las restricciones se aplican igual a quien inserte, sea la aplicación o el DBA. Es precisamente el diseño que DEC-050 estableció: las invariantes las hace cumplir el motor, no el código, y por eso un camino alterno de una sola fila no las pone en riesgo.

**Consecuencias.** El guion es parte de la entrega y del manual de despliegue, no un apaño no documentado. No se ejecuta jamás en un sistema ya en marcha: al segundo intento, uq_empleado_identidad lo rechaza. El aprovisionamiento (CU-133) sigue debiendo hacerse con el servicio fuera de la red pública, como ya exigía el LEEME. Y el primer acto real del administrador debería ser revisar por CU-008 y CU-131 los tres registros que el guion creó, para que no queden con los valores de arranque.

------------------------------------------------------------------------

## DEC-079 — Los catálogos admiten reactivar, y se audita como una modificación

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-131 FA-01, CU-132 FA-01, RN-19, Anexo H, DEC-073

**Contexto.** CU-131 y CU-132 especifican desactivar un cargo o un valor de catálogo (FA-01 en ambos), pero **ninguno especifica deshacerlo**. Al implementarlos apareció la pregunta: si el administrador desactiva «Mesero» por error, o si un cargo suprimido vuelve a existir, ¿tiene que crear uno nuevo?

**Decisión.** Los dos casos de uso admiten **reactivar** una entrada desactivada.

*Justificación.* Crear una entrada nueva sería peor por dos motivos. El primero es que uq_cargo_nombre y uq_elemento_nombre son índices únicos sobre columnas citext: el nombre original sigue ocupado por la entrada desactivada, de modo que el administrador tendría que inventar una variante —«Mesero 2», «Mesero (nuevo)»— y el catálogo acabaría con los duplicados escritos de forma distinta que CU-131 FE-01 existe para evitar. El segundo es que los empleados que tenían la entrada anterior seguirían apuntando a ella: quedarían dos cargos donde el negocio ve uno, y la obligatoriedad documental condicionada al cargo (RN-10) se resolvería distinto para unos y otros.

**Decisión sobre la auditoría.** Reactivar se registra como CARGO_MODIFICADO o ELEMENTO_CATALOGO_MODIFICADO / TURNO_MODIFICADO, según DEC-075, **con el motivo del asiento indicando que fue una reactivación**. No se inventa un literal CARGO_REACTIVADO: el Anexo H no lo tiene, y escribir literales que el anexo no contiene es exactamente el error que DEC-073 documenta. Si con el uso resulta que la reactivación merece filtro propio en CU-005, se añade primero al anexo y después al código, en ese orden.

**Consecuencias.** La interfaz muestra las entradas desactivadas —ya lo hacía, porque CU-131 paso 2 y CU-132 paso 4 listan todas con su estado— y ofrece reactivar sobre ellas. No hay ningún camino nuevo hacia la base: es el mismo UPDATE de estado que la desactivación, en sentido contrario, y el rol de la aplicación sigue sin privilegio de DELETE.

------------------------------------------------------------------------

## DEC-080 — CU-132 administra los diez catálogos de la tabla, no nueve

**Fecha:** 21 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** CU-132 paso 2 y criterio 6, RF-EMP-13, RF-EMP-15, DEC-027, DEC-040

**Contexto.** CU-132 se especificó sobre **nueve** catálogos: turnos y los ocho del perfil sociodemográfico. Después, DEC-040 añadió ESTADO_CAMBIO_SGSST —los estados del flujo de gestión del cambio del SG-SST (M10)— sobre el mismo mecanismo genérico, sin volver sobre CU-132. La tabla catalogo_parametrico tiene por tanto **diez** filas y la especificación sigue diciendo nueve.

**Alternativas.**

  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Opción                                          Consecuencia
  ----------------------------------------------- -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  **A.** CU-132 filtra y muestra solo sus nueve   ESTADO_CAMBIO_SGSST queda administrable por diseño y **sin ninguna pantalla que lo administre**. Añadir un estado exigiría una migración, que es justo lo que DEC-027 quería evitar

  **B.** CU-132 muestra los diez                  Un administrador puede desactivar «Cerrado» desde la pantalla de empleados y romper un flujo de M10, que M02 no gobierna
  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión: opción B, con una condición.** CU-132 lista y administra los diez, y su paso 2 y su criterio 6 se corrigen para decir «los catálogos paramétricos del sistema» en lugar de «los nueve». La condición es que **la pantalla los agrupe y señale a qué módulo pertenece cada uno**, de modo que quien administre los del perfil sociodemográfico vea que ESTADO_CAMBIO_SGSST es de otro sitio antes de tocarlo.

*Por qué B y no A.* El argumento de DEC-027 al crear el mecanismo genérico fue que catálogos separados multiplicarían el mismo código de administración. Esconder un catálogo administrable de la única pantalla que administra catálogos reproduce el problema en otra forma: M10 acabaría necesitando su propia pantalla idéntica. Y el riesgo de B es real pero acotado —desactivar un estado no borra nada (RN-19) y se deshace por DEC-079—, mientras que el de A es estructural.

**Consecuencia pendiente.** Cuando se construya M10 habrá que decidir si los estados del SG-SST necesitan una regla de negocio que impida desactivar el último activo de un flujo. Hoy no la necesita nadie: es la misma carencia que afecta a los nueve catálogos de M02 —desactivar el último valor activo de un catálogo obligatorio deja CU-007 sin poder completarse (FE-03) y la base no lo impide— y se resolverá para todos a la vez.

------------------------------------------------------------------------

## DEC-081 — La aplicación habla HTTP detrás del proxy, y por eso tiene que leer las cabeceras reenviadas

**Fecha:** 24 ago 2026 · **Estado:** Aceptada · **Trazabilidad:** RNF de Seguridad (cifrado en tránsito), Anexo H, CU-128 FE-05, DEC-072, DEC-042, OWASP A02 y A07

**Contexto.** El requisito no funcional de seguridad exige «cifrado de los datos sensibles en tránsito (TLS)», y el diagrama de Despliegue_y_Respaldos §3 lo dibuja así: Usuario --HTTPS--\> Aplicación. Eso **no significa que la aplicación Java sirva TLS**. En Railway (DEC-042), como en cualquier plataforma equivalente, el certificado lo termina el proxy de entrada —que además lo renueva solo— y la petición viaja en claro por la red interna del proveedor hasta el contenedor. Es el reparto normal y es el correcto: gestionar certificados dentro de la aplicación sería trabajo recurrente para una sola persona, que es justo lo que el criterio de capacidad del proyecto evita.

**El problema que eso crea.** Desde dentro de la aplicación, **todas las peticiones parecen venir del proxy**: getRemoteAddr() devuelve su dirección y getScheme() devuelve http. Dos cosas dependen de eso y las dos se rompían en silencio:

1.  **registro_auditoria.direccion_origen.** El Anexo H la exige en cada asiento. Sin corregirlo, **toda la bitácora diría que todo se hizo desde la misma dirección**, la del balanceador. El campo seguiría lleno y sería inservible, que es peor que estar vacío.

2.  **La limitación de tasa de CU-128 FE-05** (DEC-072), que cuenta «quince solicitudes de recuperación por hora **y por origen**». Con un solo origen aparente, esas quince pasarían a ser quince **para toda la empresa**: el primer empleado que agotara el cupo dejaría a los demás sin poder recuperar su contraseña, y el mecanismo puesto para protegerlos se convertiría en el que les niega el servicio. Un fallo que no se manifiesta hasta que alguien lo necesita de verdad.

**Decisión 1 · server.forward-headers-strategy: framework.** Spring interpone ForwardedHeaderFilter, que lee las cabeceras X-Forwarded-\* que pone el proxy: getRemoteAddr() pasa a devolver la dirección real del cliente y getScheme() a devolver https. No hace falta tocar ningún caso de uso: los cuatro sitios que registran la dirección de origen la reciben ya corregida.

**Decisión 2 · HSTS con un año y subdominios incluidos.** La cabecera Strict-Transport-Security hace que el navegador recuerde que este dominio solo se sirve por HTTPS y, a partir de la primera visita, ni siquiera intente el http:// —ni aunque el usuario lo teclee o siga un enlace antiguo—. Cierra la ventana del primer salto, que es donde alguien en la misma red podría interceptar una credencial antes de que la redirección ocurra (OWASP A02). Solo se emite si Spring ve la petición como https, de modo que depende de la decisión anterior.

**Advertencia que va con la decisión.** Confiar en X-Forwarded-\* **solo es seguro mientras el único camino hacia la aplicación pase por el proxy**. Si algún día se expusiera el puerto de la aplicación directamente, cualquiera podría poner la cabecera que quisiera, falsificar su dirección de origen y evadir la limitación de tasa. Queda escrito en application.yml, junto a la propiedad, y no solo aquí.

**Lo que NO cambia.** El sistema no usa cookies de sesión —el token viaja en la cabecera Authorization—, de modo que no hay ningún indicador Secure ni SameSite que ajustar. Y la protección CSRF sigue justificadamente desactivada por la misma razón: sin cookie no hay envío automático desde otro origen.

**Comprobación.** SeguridadWebDeM02Test verifica las dos decisiones por HTTP real: una prueba manda X-Forwarded-For y comprueba que el asiento de auditoría guarda **esa** dirección y no la de localhost; otra manda X-Forwarded-Proto: https y comprueba que la respuesta trae la cabecera HSTS. Sin ellas, las dos propiedades podrían desaparecer del archivo de configuración sin que nada fallara.

## Estado de los puntos abiertos del MER (21 ago 2026)

  ----------------------------------------------------------------------------------------------------------
  Punto                                                            Estado               Cerrado por
  ---------------------------------------------------------------- -------------------- --------------------

  ABIERTO-30 — ubicación de la auditoría y del control de avisos   **Cerrado**          DEC-045

  ABIERTO-31 — tipos de dato físicos y longitudes                  **Cerrado**          DEC-046
  ----------------------------------------------------------------------------------------------------------

**No queda ningún punto de diseño abierto en el modelo de datos.** Las dos entradas que permanecen en «Decisiones pendientes de tomar» —proveedor de firma digital y modelo de API de Hikvision— son dependencias externas, no decisiones de diseño, y ninguna bloquea el Sprint 1: ambas están aisladas tras un puerto (Arquitectura.md §3).

*Nota del 12 nov 2026: las dependencias externas que este párrafo da por pendientes quedaron resueltas (DEC-175 a DEC-178 para Hikvision, DEC-185 para la firma digital). El estado actual está en «Decisiones pendientes de tomar», al final de este registro.*

# Parte II · Construcción (DEC-082 a DEC-215)

## Decisiones de diseño — DEC-082 a DEC-087

*Texto copiado de `Extractos_por_tanda/Decisiones_DEC-082_a_DEC-087.docx`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Módulo:** M02 · Gestión de empleados **Tanda:** CU-007 (registrar nuevo empleado) y CU-008 (editar información de un empleado) **Fecha:** 24 de agosto de 2026

Seis decisiones. Ninguna se tomó por comodidad de implementación: cinco resuelven un punto que la especificación dejaba abierto o que la base de datos no cubre, y la sexta corrige un error de diseño que solo se hizo visible al construir CU-007.

------------------------------------------------------------------------

### DEC-082 · Banda de edad admisible al registrar un empleado

**Contexto.** CU-007 FE-03 exige rechazar fechas de nacimiento «futuras o que impliquen una edad no plausible para un vínculo laboral». La restricción `ck_empleado_nacimiento` cubre la primera mitad —`fecha_nacimiento < CURRENT_DATE`— y nada cubre la segunda: ninguna norma, ningún anexo y ningún requisito fijan qué edad es plausible.

**Alternativas consideradas.**

  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                  Ventaja                                            Desventaja
  ---------------------------- -------------------------------------------------- -------------------------------------------------------------------------------------------------------------------------------------------------------------------
  No validar la edad           No inventa nada                                    Deja FE-03 sin implementar. Un error de digitación en el año —«1092» por «1992»— entraría sin protesta y saldría a la luz en el perfil sociodemográfico de CU-019

  Mínimo de 18 años            Es la edad laboral general en Colombia             Impediría registrar a un aprendiz de 16 o 17 años autorizado por el inspector de trabajo. El sistema estaría decidiendo por la ley

  **Banda de 15 a 100 años**   Cubre FE-03 sin cerrar ninguna vinculación legal   Los 100 no responden a ninguna norma; son un límite de plausibilidad
  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión.** Banda de **15 a 100 años**, con las dos cifras justificadas por separado y escritas como constantes en `Identidad`:

- **15** es el mínimo con el que la ley colombiana admite un vínculo laboral, y solo con autorización del inspector de trabajo (Ley 1098 de 2006, artículo 35). No es el mínimo habitual de Recuca sino el mínimo legal.
- **100** no responde a ninguna norma —no existe edad máxima para trabajar— sino a que una fecha de nacimiento que implique más de un siglo es, en la práctica, un error de digitación en el año.

**Pendiente.** Confirmar con Recuca si vincula o prevé vincular menores de edad. Si no lo hace, el mínimo debe subir a 18 y quedar registrado como decisión, no heredado como constante. Queda en `PreguntasPendientes`.

------------------------------------------------------------------------

### DEC-083 · La fecha de ingreso se captura, y es opcional

**Contexto.** Hay una tensión aparente entre dos textos que ya están escritos:

- El **criterio de aceptación 7 de CU-007** dice que el área o dependencia, el tipo de contrato y la fecha de ingreso «no aparecen como campos digitables en el formulario».
- **DEC-076** dice que CU-007 abre el periodo laboral número 1 «con la fecha de ingreso, que **sí se captura** —lo que RN-21 prohíbe es duplicarla en la ficha, no capturarla—».

**Análisis.** No es una contradicción real. RN-21 prohíbe que un dato que pertenece a otra entidad se duplique en la ficha del empleado, y la fecha de ingreso no está duplicada: vive en `periodo_laboral.fecha_inicio` y la ficha la muestra derivada desde `reportes.v_ficha_empleado`. El criterio 7 habla del **formulario de la ficha**; la fecha de ingreso es del **vínculo**.

**Decisión.** La fecha de ingreso es un dato **opcional** de la petición de CU-007. Si no llega, el vínculo empieza hoy.

**Por qué opcional y no obligatoria.** Las dos lecturas quedan satisfechas: un formulario que siga el criterio 7 al pie de la letra —sin campo de fecha de ingreso— sigue funcionando, porque el alta el mismo día es el caso corriente; y una vinculación con fecha distinta —una antigüedad que se está regularizando, un alta que se registra con retraso— puede capturarse sin inventar un dato. Hacerla obligatoria habría roto el criterio 7; omitirla del todo habría obligado a corregir la fecha después, por una vía que ningún caso de uso define.

------------------------------------------------------------------------

### DEC-084 · Dos modos de auditoría: en transacción propia y con la operación

**Contexto.** `AuditorJdbc.registrar` escribe cada asiento con `REQUIRES_NEW`, en su propia transacción. La razón está documentada y es buena: RF-USR-04 exige registrar los intentos de autenticación fallidos, y esos casos de uso terminan lanzando una excepción; con la transacción compartida, el retroceso se llevaría por delante justo los asientos que más interesa conservar.

**El problema, que apareció al construir CU-007.** `registro_auditoria.empleado_id` y `registro_auditoria.periodo_laboral_id` son claves foráneas. Una transacción nueva **no ve** las filas que la transacción en curso todavía no ha confirmado, de modo que auditar el alta de un empleado con `REQUIRES_NEW` falla contra `registro_auditoria_empleado_id_fkey`. No es un detalle de configuración: un asiento sobre algo que aún no existe no puede escribirse antes de que exista.

No apareció en M01 porque M01 nunca creaba un empleado; auditaba cuentas sobre empleados que ya existían.

**Alternativas consideradas.**

  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                                           Desventaja que la descarta
  ----------------------------------------------------- -----------------------------------------------------------------------------------------------------------------------------
  Poner todo en `REQUIRED`                              Se pierde el rastro de los intentos fallidos, que es lo que RF-USR-04 exige

  Auditar el alta después de confirmar la transacción   Un fallo entre el commit y el asiento deja un empleado creado sin auditar, y RN-07 no admite «se auditó salvo cuando falló»

  Quitar las claves foráneas de la bitácora             Se pierde la garantía de que un asiento apunta a algo que existe, para resolver un problema de propagación
  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión.** El puerto `Auditor` ofrece **dos operaciones**, y la elección la hace quien audita según qué debe pasar si su operación falla:

  ----------------------------------------------------------------------------------------------------------------------------
  Operación                   Propagación          Para qué
  --------------------------- -------------------- ---------------------------------------------------------------------------
  `registrar`                 `REQUIRES_NEW`       Intentos y fallos: el asiento debe sobrevivir al retroceso

  `registrarConLaOperacion`   `REQUIRED`           Hechos consumados: el asiento se confirma o se retrocede con la operación
  ----------------------------------------------------------------------------------------------------------------------------

**Y la segunda es además la más correcta para un éxito.** Un asiento que dijera «empleado registrado» sobre una inserción que se retrocedió sería una afirmación falsa en una bitácora que es inalterable y de retención indefinida.

**Deuda conocida de M01.** Los asientos de éxito de M01 —cuenta creada, contraseña modificada, credencial reemitida— siguen usando `registrar`, de modo que sobrevivirían al retroceso de su propio caso de uso y afirmarían un hecho que no ocurrió. **No se cambian en esta tanda**: son más de treinta llamadas ya probadas, y un cambio mecánico sobre una bitácora es donde un error pasa inadvertido. Queda como revisión pendiente, con la regla ya escrita en el javadoc del puerto para que quien la haga sepa cuál es el criterio.

------------------------------------------------------------------------

### DEC-085 · Los hábitos de vida y salud no se vuelcan en la bitácora

**Contexto.** CU-008 paso 6 y RF-EMP-05 exigen registrar «cada campo modificado, con su valor anterior, el nuevo, el usuario y la fecha». Uno de esos campos es `habitos_vida_salud`, que es **dato de salud** —categoría sensible del artículo 5 de la Ley 1581 de 2012— y cuya columna es `bytea` precisamente porque va cifrada (criterio C10 del modelo de datos).

**El conflicto.** Cumplir RF-EMP-05 al pie de la letra significaría escribir ese texto, en claro, en `valor_anterior` y `valor_nuevo`, que son `jsonb`, en una tabla de **solo inserción y retención indefinida** (DEC-014). El dato quedaría expuesto para siempre, sin borrado posible, y el cifrado de la ficha quedaría anulado: bastaría leer la bitácora.

**Decisión.** La bitácora registra **que** el campo cambió, quién y cuándo, con el valor sustituido por una máscara explícita: `«dato sensible: no se registra en la bitácora»`. El valor real vive en su columna cifrada, que es donde debe estar.

**Por qué esto sí cumple RF-EMP-05.** Lo que el requisito persigue es trazabilidad: poder responder quién tocó qué y cuándo. Eso queda íntegro. Lo que no queda es la reconstrucción del texto anterior, y para ese campo concreto no hay ningún caso de uso que la pida: CU-019 exporta el valor vigente, no su historia.

**Alcance.** Hoy afecta a un solo campo. La constante y el mecanismo quedan escritos en `Empleado` para que el siguiente dato sensible que aparezca —M10 tendrá varios— use la misma salida y no se resuelva otra vez desde cero.

**Contraste, para que la decisión no se extienda de más.** Etnia y discapacidad también son datos sensibles del artículo 5 y **sí** se auditan con su valor. La diferencia es que son identificadores de catálogo y no van cifrados en la ficha: auditarlos no añade ninguna exposición que la propia tabla no tuviera ya.

------------------------------------------------------------------------

### DEC-086 · La pertenencia de un valor a su catálogo se comprueba en la aplicación

**Contexto.** La ficha tiene nueve campos de selección —turno y los ocho del perfil sociodemográfico— y los nueve referencian `empleados.elemento_catalogo(id)`. La clave foránea dice que el valor existe; **no dice de qué catálogo es**, y no puede decirlo: una clave foránea no se condiciona a una columna de la tabla referida.

**Qué pasa si no se comprueba.** PostgreSQL aceptaría un valor del catálogo ETNIA en la columna `turno_elemento_id`. La ficha quedaría con un turno llamado «Afrodescendiente», el filtro por turno de CU-016 devolvería resultados absurdos y el perfil sociodemográfico de CU-019 contaría mal. **Nada fallaría**: solo saldrían números equivocados, que es la peor forma de fallar en un sistema del que dependen informes ante una inspección.

**Alternativas consideradas.**

  ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                                                     Desventaja que la descarta
  --------------------------------------------------------------- ------------------------------------------------------------------------------------------------------------
  Una tabla por catálogo, con nueve claves foráneas específicas   Deshace DEC-027 y multiplica por nueve el código de administración de CU-132

  Un `CHECK` con función que consulte el catálogo                 PostgreSQL no garantiza los `CHECK` que consultan otras tablas: no se reevalúan si la fila referida cambia

  **Comprobarlo en el caso de uso**                               Es código que hay que mantener, y una regla que la base no respalda
  ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión.** Se comprueba en la capa de aplicación, en `SeleccionesDeLaFicha`, con **una sola consulta** para los nueve valores (`= ANY(?)` sobre un arreglo, no nueve consultas sueltas).

**Se comprueba además que el valor esté activo, y solo cuando la edición lo cambia.** RN-19 conserva el valor en las fichas que ya lo tenían y lo retira de las opciones de selección; admitir un valor desactivado en un registro nuevo revertiría la desactivación de hecho. Pero exigirlo en toda edición impediría corregir el teléfono de un empleado cuyo cargo se desactivó después, que es lo contrario de lo que RN-19 dice.

**Esta es la segunda regla de M02 que la base no cubre.** La primera está en el documento de arranque §3.2-bis: CU-011 FE-01, solicitudes duplicadas sobre los mismos campos. Ambas quedan escritas para que nadie dé por hecho que el motor las sostiene.

------------------------------------------------------------------------

### DEC-087 · La ficha se persiste con JDBC, y la clave de cifrado no tiene valor por omisión

**Contexto.** Cargos y catálogos usan entidades JPA separadas de sus agregados (DEC-061). La ficha del empleado no puede: `habitos_vida_salud` se cifra y descifra con `pgp_sym_encrypt` y `pgp_sym_decrypt`, que son funciones del motor y solo pueden invocarse dentro de la sentencia.

**Decisión 1 —** `EmpleadoAdaptador` **usa** `JdbcTemplate`**.** Con JPA harían falta dos sentencias por escritura y dos por lectura —la de la entidad y la de la columna cifrada—, mantenidas coherentes a mano. Con JDBC son una y una, con el cifrado escrito donde se ve. El espíritu de DEC-061 se conserva: el mapeo es explícito y el agregado sigue sin conocer la persistencia.

**Precio que se paga, y cómo se cubre.** `ddl-auto: validate` no cubre esta tabla porque no hay entidad que validar. Lo cubren `MigracionesTest`, que comprueba el esquema real, y el hecho de que cada columna aparezca escrita en las sentencias: un cambio de esquema que no se refleje rompe la prueba de integración en el acto.

**Decisión 2 — la clave llega por** `RECUCA_CLAVE_DATOS_SENSIBLES`**, sin valor por omisión.** La aplicación **no arranca sin ella**. Un valor de reserva convertiría el cifrado en decorativo el día que alguien desplegara sin configurarla, y nadie lo notaría, porque todo seguiría funcionando: los datos quedarían cifrados con una clave que está en el repositorio, que es lo mismo que no cifrarlos. Así el fallo se ve en el primer segundo.

**Advertencia operativa.** Cambiar la clave deja **ilegibles** los valores ya guardados; pgcrypto no recifra solo. Una rotación exige una migración que descifre con la anterior y recifre con la nueva.

**Riesgo residual, registrado a propósito.** Con pgcrypto la clave viaja al servidor de base de datos en cada sentencia que toca esa columna. Va como parámetro enlazado y no concatenada en el texto, de modo que no aparece en el registro de sentencias en operación normal; sí podría aparecer si alguien activara `log_statement = 'all'` junto con el registro de parámetros. La alternativa —cifrar en la aplicación con AES-GCM, sin que la clave salga del proceso— es más fuerte frente a un servidor de base de datos comprometido, y **no se adoptó** porque el criterio C10 del modelo de datos nombra pgcrypto de forma explícita y esa decisión no se cambia desde el código. Queda como punto a revisar con el equipo.

------------------------------------------------------------------------

### Qué se construyó en esta tanda

  -----------------------------------------------------------------------------------------------------------------------------------------
  Pieza                                                                                     Dónde
  ----------------------------------------------------------------------------------------- -----------------------------------------------
  Agregado `Empleado` con los 38 campos almacenados del Anexo D, en seis objetos de valor   `recuca-empleados/dominio`

  Agregado `PeriodoLaboral` con su ciclo completo: abrir, cerrar, abrir el siguiente        `recuca-empleados/dominio`

  CU-007 `RegistrarEmpleado` y CU-008 `EditarEmpleado`                                      `recuca-empleados/aplicacion/casodeuso`

  Puertos `EmpleadoRepositorio`, `PeriodoLaboralRepositorio` y `AccesoDelEmpleado`          `recuca-empleados/aplicacion/puerto`

  Adaptadores de persistencia y el puerto de acceso hacia M01                               `recuca-arranque/persistencia` y `/adaptador`

  `POST /api/empleados` y `PUT /api/empleados/{id}`                                         `recuca-arranque/web`

  22 pruebas de dominio, 13 de integración y 7 por HTTP real                                `src/test` de los dos módulos
  -----------------------------------------------------------------------------------------------------------------------------------------

**La suite pasa de 138 a 180 pruebas en verde**, y se ejecutó dos veces seguidas contra la misma base para comprobar que no depende del orden ni deja estado detrás.

**Estado de M02: 4 de 16 casos de uso.** CU-131, CU-132, CU-007 y CU-008.

------------------------------------------------------------------------

## Decisiones de diseño — DEC-088 a DEC-091

*Texto copiado de `Extractos_por_tanda/Decisiones_DEC-088_a_DEC-091.docx`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Módulo:** M02 · Gestión de empleados **Tanda:** CU-009, CU-010, CU-016 y CU-018 — las cuatro consultas de la ficha **Fecha:** 24 de agosto de 2026

Cuatro decisiones, más la confirmación de una anterior. Todas nacen de la misma pregunta: **quién puede ver qué**. Una consulta parece inofensiva al lado de una escritura, y no lo es: la ficha del empleado contiene datos sensibles del artículo 5 de la Ley 1581 y un listado mal acotado los reparte más rápido que cualquier edición.

------------------------------------------------------------------------

### DEC-082 · Confirmada: la edad mínima se queda en 15 años

**Estado: cerrada.** El 24 de agosto de 2026 Recuca confirmó que 15 años es la edad mínima correcta para registrar un empleado.

**Qué cambia.** Nada en el código; todo en el significado. Los 15 dejan de ser el mínimo legal heredado por falta de respuesta —Ley 1098 de 2006, artículo 35, que admite el vínculo desde esa edad con autorización del inspector de trabajo— y pasan a ser **la banda que la empresa acepta**. La constante `EDAD_MINIMA` de `Identidad` ya no debe cambiarse sin una decisión nueva.

**Por qué importa la diferencia.** Una constante heredada la cambia cualquiera que crea saber más; una constante decidida obliga a preguntar primero. La pregunta correspondiente sale de `PreguntasPendientes` y pasa a la lista de cerradas.

------------------------------------------------------------------------

### DEC-088 · CU-016 y CU-018 son el mismo mecanismo

**Contexto.** CU-016 busca y filtra empleados mostrando por defecto solo los activos (RN-04). CU-018 consulta el histórico de retirados. Parecen dos funcionalidades.

**Análisis: son la misma, leída dos veces.** CU-018 paso 1 dice «el administrador activa la consulta histórica **desde el listado de empleados**» y su paso 3, «busca o filtra por **los mismos criterios de CU-016**». Lo que CU-016 llama FA-01, CU-018 lo llama flujo principal.

**Alternativas consideradas.**

  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                                                     Desventaja que la descarta
  --------------------------------------------------------------- ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Dos clases y dos endpoints                                      Dos consultas casi iguales que se separan en el primer filtro nuevo: alguien añade el filtro por turno al listado activo y lo olvida en el histórico. El síntoma sería que el mismo criterio da resultados distintos según la casilla

  Un endpoint que devuelva **solo** retirados en modo histórico   CU-018 FA-01 pide acceso a los periodos cerrados de empleados **hoy activos** que reingresaron (RN-13). Ese listado los dejaría fuera, y son justo los casos que se buscan

  **Un mecanismo, con la consulta histórica como bandera**        Hay que ser explícito en que la bandera nunca se activa sola
  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión.** Una clase, `BuscarEmpleados`, y un endpoint, `GET /api/empleados`, con `incluirRetirados` en falso por omisión. La consulta histórica **añade** los retirados a los activos, no los aísla.

**Y la bandera nunca se activa sola.** `Criterios.porOmision()` la deja en falso, y ese es el estado en que se abre el listado. RN-04 y el criterio de aceptación 1 de CU-016 no admiten que un retirado aparezca por descuido; el descuido tendría que ser escribir `incluirRetirados=true`.

**Es la misma directriz de DEC-020** que hizo que CU-132 resolviera nueve catálogos con un solo mecanismo en lugar de nueve casos de uso idénticos salvo en el rótulo.

------------------------------------------------------------------------

### DEC-089 · La ficha propia es un tipo distinto, y el empleado sale de la sesión

**Contexto.** CU-010 permite al empleado ver su información. RN-09 acota qué ve: sus datos de registro y sus documentos, **no** su historial de asistencia, su saldo de vacaciones, sus evaluaciones médicas ni nada de otros empleados. Y su criterio de aceptación 3 es tajante: «una petición manipulada que apunte a otro empleado es **rechazada en el servidor**, no solo ocultada en la interfaz».

#### Decisión 1 — no hay identificador en la ruta

`GET /api/empleados/mi-ficha`, sin parámetro. El empleado sale de la sesión.

  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                                                                      Comentario
  -------------------------------------------------------------------------------- -----------------------------------------------------------------------------------------------------------------------------------------------
  `GET /api/empleados/{id}/propia` comprobando que `{id}` coincida con la sesión   Correcto y **frágil**: la comprobación hay que acordarse de escribirla en cada endpoint nuevo, y el día que se olvide no fallará nada visible

  **Sin identificador**                                                            El criterio 3 se cumple porque **la petición que habría que rechazar no existe**
  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Un empleado que pruebe la ruta del administrador recibe 403 y el intento queda auditado como `ACCESO_NO_AUTORIZADO_RECHAZADO` con su cuenta y su rol, que es la otra mitad de CU-010 FE-01: «rechaza la petición y **registra el intento**».

#### Decisión 2 — `FichaPropia` no es `Ficha` con campos ocultos

Son dos registros distintos. `FichaPropia` **no tiene** dónde poner los periodos cerrados, el estado de la cuenta ni los bloques de procesos.

**Por qué no un solo tipo con un indicador.** Porque RN-09 sería entonces un `if` en el mapeo, y el día que alguien añadiera un campo al registro común lo añadiría también, sin darse cuenta, a lo que el empleado ve. Con dos tipos, ese campo hay que escribirlo dos veces: la segunda es una decisión visible en una revisión, no un descuido.

La prueba que lo sostiene no comprueba que un campo venga nulo —un nulo se rellena sin querer— sino que **el tipo no tiene ese componente**.

#### Decisión 3 — el empleado sí ve su cargo, su área y su fecha de ingreso

RN-09 excluye procesos, no la propia vinculación. Son datos de su registro y de su vínculo, no información de terceros.

**Y sí ve sus hábitos de vida y salud**, descifrados. El cifrado de columna (DEC-087) protege el dato **en reposo** —frente a un volcado de la base—, no frente a su propio titular ni frente al administrador de RRHH, que son exactamente quienes lo registraron.

------------------------------------------------------------------------

### DEC-090 · Un puerto de lectura separado del repositorio

**Contexto.** CU-016 devuelve un listado paginado con el nombre del cargo, el del turno y el tipo del contrato vigente. CU-009 necesita además los cuatro datos derivados de RN-21, que resuelve `reportes.v_ficha_empleado`.

**Decisión.** Un puerto propio, `ConsultaDeEmpleados`, separado de `EmpleadoRepositorio`.

**Por qué no métodos del repositorio.** Porque no devuelve agregados. Un listado que cruza cuatro tablas **no es una colección de fichas**: devolver agregados obligaría a cargar los treinta y ocho campos de cada empleado —incluida la columna cifrada, que habría que descifrar fila por fila— para pintar una tabla de ocho columnas. Y hay una razón de diseño además de una de rendimiento: un repositorio entrega objetos con invariantes que defender; estos registros no tienen ninguno, y mezclarlos invita a que alguien mute una fila del listado creyendo que edita al empleado.

**No se llama** `...Repositorio`**, y no es cosmética:** la regla de ArchUnit que impide a los controladores saltarse el caso de uso selecciona por ese sufijo. Un nombre que mintiera sobre lo que la clase es acabaría relajando la regla.

#### Tres detalles de la consulta que son decisiones, no implementación

**Una sola sentencia con condiciones neutralizables.** Los cuatro filtros de RF-EMP-06 son combinables (criterio 4), lo que da dieciséis combinaciones. Concatenar el `WHERE` según cuáles vengan produciría dieciséis sentencias distintas —PostgreSQL no reutilizaría el plan— y, sobre todo, abriría la puerta a construirlo por concatenación de texto, que es como se escribe una inyección SQL sin querer. Aquí la sentencia es siempre la misma y cada filtro se neutraliza con `(:parametro IS NULL OR columna = :parametro)`.

**Los comodines que escriba el usuario se escapan.** Sin esto, buscar `%` devolvería la nómina entera. Quien teclea un porcentaje está buscando un porcentaje.

**El tamaño de página tiene tope: 100.** No es una precaución genérica. Sin él, `tamano=100000` descargaría la nómina completa en una petición, y la ficha contiene datos del artículo 5 de la Ley 1581. **Un listado no debe poder convertirse en una exportación**; para eso está CU-019, que se audita.

------------------------------------------------------------------------

### DEC-091 · Las consultas de M02 no se auditan

**Contexto.** RN-07 exige auditar las acciones críticas. Cuatro casos de uso de esta tanda son consultas. ¿Se auditan?

**Decisión.** No. Ni CU-009, ni CU-010, ni CU-016, ni CU-018.

**Primer motivo: el Anexo H no tiene literal para ellas.** Y DEC-073 es explícita sobre lo que pasa cuando alguien inventa uno: en M01 hubo que renombrar siete literales escritos «como sonaban». La base no atrapa ese error —`ck_auditoria_accion` solo valida la **forma** del literal— y el fallo aparece cuando un auditor filtra por el nombre que dice el documento y no obtiene nada. Un silencio, que es la peor manera de fallar en una bitácora.

**Segundo motivo, más de fondo: auditar todo es no auditar nada.** Un listado se consulta decenas de veces al día. Registrarlo llenaría la tabla particionada de ruido justo donde CU-005 tiene que ser legible, y enterraría los asientos que sí importan.

**La lectura que sí se audita es CU-019**, con el literal `PERFIL_SOCIODEMOGRAFICO_DESCARGADO`. La diferencia no es arbitraria: ahí la información **sale del sistema** en un archivo y deja de estar bajo sus controles, que es exactamente lo que la advertencia de protección de datos de CU-019 describe. Y se audita también el intento rechazado —`ACCESO_NO_AUTORIZADO_RECHAZADO`, CU-010 FE-01—, porque un acceso denegado es un hecho por sí mismo.

**Consecuencia que conviene tener presente:** el sistema no puede responder «quién consultó la ficha de esta persona». Si esa pregunta llega a hacer falta —una inspección, una queja de un empleado—, la respuesta es añadir el literal al Anexo H primero y emitirlo después, en ese orden, no al revés.

------------------------------------------------------------------------

### Qué se construyó en esta tanda

  ----------------------------------------------------------------------------------------------------------------------
  Pieza                                                                        Dónde
  ---------------------------------------------------------------------------- -----------------------------------------
  `ConsultaDeEmpleados`, puerto de lectura con criterios, página y derivados   `recuca-empleados/aplicacion/puerto`

  CU-016 y CU-018 · `BuscarEmpleados`                                          `recuca-empleados/aplicacion/casodeuso`

  CU-009 y CU-010 · `ConsultarFichaDeEmpleado`                                 `recuca-empleados/aplicacion/casodeuso`

  `ConsultaDeEmpleadosJdbc`, una sentencia con condiciones neutralizables      `recuca-arranque/persistencia`

  `GET /api/empleados`, `/areas`, `/mi-ficha` y `/{id}`                        `recuca-arranque/web`

  7 pruebas de aplicación, 17 de integración y 8 más por HTTP real             `src/test` de los dos módulos
  ----------------------------------------------------------------------------------------------------------------------

**La suite pasa de 180 a 212 pruebas en verde**, ejecutada dos veces seguidas contra la misma base.

**Estado de M02: 8 de 16 casos de uso.** CU-131, CU-132, CU-007, CU-008, CU-009, CU-010, CU-016 y CU-018.

------------------------------------------------------------------------

## Decisiones de diseño — DEC-092 a DEC-096

*Texto copiado de `Extractos_por_tanda/Decisiones_DEC-092_a_DEC-096.docx`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Módulo:** M02 · Gestión de empleados **Tanda:** CU-017 (registrar retiro) y CU-127 (registrar reingreso) **Fecha:** 25 de agosto de 2026

Cinco decisiones. Todas nacen del mismo hecho: esta es la primera vez que un módulo dispara efectos en otro. Hasta ahora cada caso de uso empezaba y terminaba dentro de su contexto; el retiro no.

------------------------------------------------------------------------

### DEC-092 · El asiento de CU-004 pasa a escribirse dentro de la transacción del retiro

**Contexto.** DEC-084 dejó dos formas de auditar: `registrar`, en transacción propia, para intentos y fallos que deben sobrevivir a un retroceso; y `registrarConLaOperacion`, dentro de la transacción en curso, para hechos consumados. Y dejó registrada una deuda: los asientos de éxito de M01 seguían usando el primero.

**Qué cambia esa deuda de categoría al construir CU-017.** Mientras los casos de uso de M01 se ejecutaban solos, la deuda era teórica: para que el asiento mintiera tenía que fallar el propio caso de uso después de auditar. Con CU-017, `DeshabilitarCuentaPorRetiro` **se ejecuta dentro de la transacción de otro módulo**, y esa transacción se revierte cada vez que algo posterior falla. La mentira deja de ser una posibilidad remota y se convierte en el comportamiento normal ante cualquier error.

**Decisión.** Ese asiento —y **solo** ese— pasa a `registrarConLaOperacion`.

**Por qué solo ese.** Es el único asiento de M01 que se ejecuta dentro de la transacción de otro módulo. Los demás siguen como estaban, con la revisión pendiente que DEC-084 registró. Cambiar los treinta y tantos restantes es un cambio mecánico sobre una bitácora, que es donde un error pasa inadvertido; hacerlo en la misma tanda que el retiro habría mezclado un cambio arriesgado con uno necesario.

**Cómo se comprueba.** `ReversionDelRetiroTest` provoca el fallo del suscriptor y verifica que la bitácora **no** contiene el asiento de retiro. Sin este cambio, esa prueba fallaría.

------------------------------------------------------------------------

### DEC-093 · El fallo del suscriptor de seguridad revierte también el reingreso

**Contexto.** DEC-077 fijó que, en el retiro, el fallo del suscriptor de seguridad revierte y el de cualquier otro no. El reingreso no estaba cubierto.

**El razonamiento no se puede copiar.** En el retiro, la gravedad es evidente: un retirado con la cuenta habilitada es una persona que ya no trabaja en Recuca y sigue pudiendo entrar. En el reingreso, lo contrario —un reingresado con la cuenta deshabilitada— no expone nada; es una molestia.

**Lo que sí lo iguala en gravedad es otra cosa: no hay forma de terminar la operación después.** CU-127 FE-01 rechaza reingresar a quien ya está activo, de modo que un reingreso a medias deja al administrador sin la vía que estaba usando. Tendría que resolverlo por CU-003 o CU-130, que son otros flujos, sabiendo que hay que hacerlo. Revertir le devuelve una situación que puede volver a intentar.

**Alternativas consideradas.**

  ---------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                                  Desventaja que la descarta
  -------------------------------------------- ------------------------------------------------------------------------------------------------------------
  Capturar la excepción y registrar el fallo   Deja un reingresado sin acceso y sin ninguna señal en la pantalla de quien lo registró

  Reintentar el suscriptor                     Añade complejidad para un fallo que casi siempre será de la base, y en ese caso el reintento también falla

  **Dejar escapar la excepción**               El administrador ve el error de inmediato y repite la operación
  ---------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión.** Los dos suscriptores de seguridad dejan escapar sus excepciones. Y queda escrito, en el javadoc de `ReaccionesDeSeguridad`, que **los suscriptores que vengan hacen lo contrario**: M03, M05, M14 y M15 deben capturar las suyas, registrarlas y no dejarlas escapar.

------------------------------------------------------------------------

### DEC-094 · La cancelación por retiro se reparte entre M02 y M03, sobre la misma tabla

**Contexto.** RN-14: el retiro cancela los procesos en curso. `empleados.solicitud_habilitacion` guarda dos cosas distintas en la misma tabla: la columna `tipo` distingue `ACTUALIZACION_DE_DATOS`, que es de M02 (CU-011 a CU-014), de `CARGA_DE_DOCUMENTO`, que es de M03 (CU-022 a CU-025).

**El problema.** Hoy M03 no existe. Cancelar las dos desde CU-017 funcionaría, y sería lo cómodo. Y el día que M03 registre su suscriptor habría **dos módulos escribiendo sobre la misma fila** por el mismo hecho, sin que nadie recordara por qué.

**Decisión.** CU-017 cancela **solo** las de actualización de datos. Las de carga de documento las cancelará el suscriptor de M03 cuando exista.

**Y hay una razón de fondo, no solo de coordinación.** Cancelar las propias es un efecto **interno** de CU-017; cancelar las de otro contexto es consumo del evento. Un módulo no se suscribe a su propio evento: lo publica. Ese reparto es el de `Arquitectura.md` §4 y el del §5.1 del documento de arranque, y quedaría roto si M02 hiciera el trabajo de M03 «mientras tanto».

**Dos detalles que no son obvios y quedan escritos:**

- **Se cancelan los dos estados «en curso»**, no uno: `VIGENTE` —ya aprobada— y `PENDIENTE_DE_APROBACION` —el empleado la pidió y espera—. CU-013 FE-01 exige las dos: una solicitud pendiente cuyo titular fue retirado «ya figura como cancelada por retiro y no admite resolución».
- **Lo ya resuelto no se toca.** Cancelar una solicitud atendida reescribiría historia, y RN-19 conserva el desenlace de cada una.

------------------------------------------------------------------------

### DEC-095 · El reingreso no puede ser anterior al retiro anterior

**Contexto.** `ck_periodo_fechas` comprueba que, **dentro de una fila**, la fecha de retiro no preceda a la de ingreso. Nada impide que el vínculo n.º 2 empiece antes de que terminara el n.º 1: son dos filas distintas y ninguna restricción las relaciona.

**Qué pasaría sin la comprobación.** Dos periodos solapados. Y a partir de ahí, ningún documento, contrato, novedad ni capacitación sabría a cuál de los dos pertenece —que es la **única** razón por la que el periodo laboral existe como entidad (DEC-023, criterio C7)—. El síntoma no aparecería aquí sino mucho después, en M03 o M04, y sería indistinguible de un error de esos módulos.

**Alternativas consideradas.**

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                                                                        Comentario
  ---------------------------------------------------------------------------------- -------------------------------------------------------------------------------------------------------------------------------------------------------
  Una restricción de exclusión (`EXCLUDE USING gist`) sobre los rangos de vigencia   Es lo correcto a largo plazo y exige una columna `daterange` generada que el MER no tiene. Sería una migración nueva sobre una tabla ya en producción

  No comprobarlo                                                                     Deja el agujero abierto justo donde más caro sale

  **Comprobarlo en el caso de uso**                                                  Es código que mantener, pero cierra el agujero hoy y no impide adoptar la restricción más adelante
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Decisión.** Se comprueba en CU-127, y queda escrito en el javadoc **que la base no lo cubre**, para que nadie lo dé por hecho.

**Es la tercera regla de M02 en esa situación.** Las otras dos: CU-011 FE-01 —solicitudes duplicadas sobre los mismos campos, documento de arranque §3.2-bis— y DEC-086 —que cada valor de selección pertenezca a su catálogo—. Las tres están señaladas en el código con el mismo tono, porque el error que producen es el mismo: la base acepta sin protestar y el síntoma aparece en otro sitio.

------------------------------------------------------------------------

### DEC-096 · El reingreso rehabilita el acceso que había; no lo concede

**Contexto.** CU-127 paso 7 emite `EmpleadoReintegrado`, «que rehabilita la cuenta de acceso y reemite la credencial inicial (CU-003, FA-02)». ¿Y si la persona nunca tuvo cuenta?

**Decisión.** No se le crea ninguna. El evento rehabilita lo que había; si no había nada, no hace nada.

**Por qué.** DEC-017: un empleado puede existir sin cuenta, y es un estado válido y frecuente. CU-003 es un paso **deliberado** del administrador (RF-USR-01), y CU-007 lo dice en su propia confirmación: «el empleado quedó registrado sin cuenta de acceso». Alguien que estuvo vinculado sin cuenta y vuelve no debería recibir una de golpe, con su credencial inicial enviada a un correo que nadie pidió activar y una ventana de caducidad corriendo sin que él lo sepa.

**Dónde vive la decisión, y por qué ahí.** En `CrearCuentaDeEmpleado.rehabilitarPorReingreso`, dentro de M01. Podría haberse resuelto en el suscriptor —consultando antes si hay cuenta— y habría funcionado igual; pero la regla «un empleado puede existir sin cuenta» es de seguridad, no de la fontanería que conecta los eventos. Puesta en el suscriptor, el día que alguien invocara ese caso de uso por otra vía la regla no estaría.

------------------------------------------------------------------------

### Qué se construyó en esta tanda

  -----------------------------------------------------------------------------------------------------------------------------
  Pieza                                                                               Dónde
  ----------------------------------------------------------------------------------- -----------------------------------------
  CU-017 · `RegistrarRetiro`, con los dos eventos en una transacción                  `recuca-empleados/aplicacion/casodeuso`

  CU-127 · `RegistrarReingreso`                                                       `recuca-empleados/aplicacion/casodeuso`

  `SolicitudesDeActualizacion`, el puerto de la cancelación en cascada                `recuca-empleados/aplicacion/puerto`

  `PublicadorDeEventosSpring` · la primera implementación del puerto de eventos       `recuca-arranque/adaptador`

  `ReaccionesDeSeguridad` · los dos `@EventListener` que conectan M02 con M01         `recuca-arranque/adaptador`

  `CrearCuentaDeEmpleado.rehabilitarPorReingreso`                                     `recuca-seguridad`

  `POST /{id}/retiro`, `GET /{id}/retiro/previsualizacion` y `POST /{id}/reingreso`   `recuca-arranque/web`

  17 pruebas de integración, de las cuales 2 sobre la reversión, y 5 por HTTP real    `src/test`
  -----------------------------------------------------------------------------------------------------------------------------

**La suite pasa de 212 a 234 pruebas en verde**, ejecutada dos veces seguidas contra la misma base.

**Estado de M02: 10 de 16 casos de uso.** Y M01 deja de tener código escrito y nunca ejecutado.

------------------------------------------------------------------------

## Decisiones de diseño — DEC-097 a DEC-099

*Texto copiado de `Extractos_por_tanda/Decisiones_DEC-097_a_DEC-099.docx`.*

Proyecto: SG de SST y RRHH – Recuca · Módulo: M02 · Gestión de empleados\
Tanda: recorte de alcance de la práctica y CU-011 a CU-014 (ciclo de solicitudes de actualización de datos)\
Fecha: 26 ago 2026 · Estado de las tres: Aceptada

Tres decisiones de naturalezas distintas. La primera es de alcance y afecta al proyecto entero: fija qué se construye en lo que queda de la práctica y qué no. Las otras dos son de diseño y salen de construir el ciclo de solicitudes, que es el mecanismo que hace cumplir RN-02.

### DEC-097 · El alcance de la práctica se recorta a ocho módulos y 67 casos de uso

**Trazabilidad:** documento *Recuca — Alcance real de la práctica* (25 ago 2026), catálogo de 120 casos de uso, prioridad MoSCoW del Análisis de Requisitos v3.1.

**Contexto.** El análisis cerró con 120 casos de uso en catorce módulos, todos especificados con flujos, reglas y criterios de aceptación. El proyecto lo desarrolla una sola persona y quedan entre 19 y 20 semanas hasta el cierre de la práctica, el 10 de enero de 2027. Al ritmo demostrado —unos 3 casos de uso por semana, medido sobre lo ya construido y no proyectado— no caben los 120.

**Decisión.** Se compromete un núcleo de ocho módulos y 67 casos de uso: M01 (completo), M02, M03, M04 simplificado, M05, M07, M11 y M14. Quedan fuera de este ciclo M08, M09, M10, M15, la parte de M04 que depende de la firma digital y el resto de M13. Se mantiene como extensión no comprometida CU-115, el reporte consolidado de vencimientos, que se evalúa en el último punto de control.

**Por qué esos y no otros.** El orden lo fija la prioridad MoSCoW ya establecida en el análisis, no una preferencia nueva. A eso se añade un criterio técnico que decide por sí solo un caso: los tres casos de uso de M04 que generan el contrato desde plantilla dependen del flujo de firma de M15. Retirarlos no es una elección de tiempo sino la consecuencia de retirar aquello de lo que cuelgan.

**La reducción de SST se comunica como lo que es.** El diseño original de M10 incluía matrices completas —peligros, EPP, cumplimiento legal, cambios del SG-SST— porque ese es el nivel de detalle que suele exigir la normatividad colombiana de Seguridad y Salud en el Trabajo para efectos de auditoría. En este ciclo, SST se cubre con acceso documental básico reutilizando la biblioteca genérica de M11. **No es un equivalente funcional del sistema de gestión de SST completo**, y no debe presentarse como tal: es una decisión de alcance motivada por el tiempo disponible y por ser una sola desarrolladora, y corresponde a la empresa evaluar si ese nivel de cobertura le basta para su cumplimiento.

**Lo que NO se toca: el esquema de base de datos.** Las doce migraciones siguen creando las 83 tablas de los quince esquemas, incluidas las 21 de SST y las 14 de capacitaciones, que este ciclo no va a poblar. Recortarlas se consideró y se descartó por tres razones. La primera es que están aplicadas y Flyway guarda la suma de verificación de cada archivo: editarlas obliga a recrear toda base existente. La segunda es que V10, V11 y V12 —vistas, carga inicial y privilegios— las referencian, de modo que el recorte no sería quitar dos archivos sino rehacer tres más y el diccionario de datos que se genera de ellos. La tercera es que no cuestan nada: una tabla vacía no ocupa espacio ni ralentiza consulta alguna. Lo que sí se hace es dejarlo dicho, aquí y en el LEEME, para que nadie confunda «la tabla existe» con «el módulo está construido».

**Consecuencias.** El README y el LEEME del código dejan de enumerar M03 a M15 como pendientes indistintos y pasan a distinguir los ocho comprometidos de los siete aplazados. El trabajo de análisis de lo aplazado no se pierde ni se retira de los documentos: queda especificado y listo para retomarse cuando el proyecto tenga más tiempo o más gente. Cualquier solicitud nueva de la empresa se revisa en el punto de control más cercano antes de comprometerla, no sobre la marcha.

### DEC-098 · Dos solicitudes en curso no pueden compartir un campo

**Trazabilidad:** CU-011 FE-01, CU-012 FE-01, CU-014 criterio de aceptación 4, RN-02, DEC-037.

**Contexto.** Los dos flujos de excepción dicen lo mismo: «ya existe una solicitud vigente sobre los mismos campos; el sistema informa y ofrece consultarla en lugar de duplicarla». «Los mismos campos» admite dos lecturas: conjuntos idénticos, o conjuntos que se cruzan en al menos uno.

**Decisión.** Se rechaza la solicitud nueva cuando comparte **al menos un campo** con alguna del empleado que esté vigente o pendiente de aprobación.

**Por qué el solapamiento y no la igualdad.** Con la lectura estricta, un empleado podría tener a la vez una solicitud sobre `celular, eps` y otra sobre `eps, arl`. Cuando ese empleado guarda un cambio de `eps`, CU-014 tiene que decidir cuál de las dos consume, y no hay respuesta correcta: atender una deja a la otra habilitando un campo que ya se editó, que es exactamente el permiso abierto que el criterio de aceptación 4 prohíbe al decir que una solicitud atendida «deja de habilitar nuevas ediciones». La ambigüedad no se resuelve en el momento de guardar; se evita no permitiendo que ocurra.

**Lo que el rechazo devuelve.** El identificador de la solicitud que estorba, su estado y la lista de campos que chocan. Los tres hacen falta: el identificador porque «ofrece consultarla» exige poder llevar allí a quien la pide, y los campos porque si de cinco solo choca uno, quien la pidió necesita saber cuál para reintentar con los otros cuatro. Es el mismo patrón de CU-007 FA-02, que devuelve el identificador del empleado del histórico para poder ofrecer el reingreso.

**Dónde vive la regla.** Entera en el código, y conviene saberlo: el índice parcial `ix_solicitud_en_curso` acelera la consulta pero no es único, y no podría serlo, porque los campos viven en otra tabla y una restricción de unicidad no puede mirar allí. Es la segunda de las dos reglas de M02 que la base no hace cumplir —la primera es la pertenencia de cada valor de selección a su catálogo, DEC-086—, y por eso está escrita una sola vez, en `CamposHabilitables`, y la comparten las dos vías.

### DEC-099 · El asiento de CU-012 se escribe sin origen del cambio

**Trazabilidad:** CU-012 paso 5, CU-014 criterio de aceptación 3, RN-07, Anexo H, `ck_auditoria_origen`.

**Contexto.** `registro_auditoria.origen_cambio` admite tres valores: `ADMINISTRADOR`, `EMPLEADO_BAJO_SOLICITUD` y `SISTEMA`. La columna existe, según su propio comentario en la base, para «distinguir los cambios del empleado bajo solicitud de los del administrador», que es el criterio de aceptación 3 de CU-014.

**El problema.** CU-012 lo ejecuta el empleado, pero **no bajo una solicitud**: está pidiendo que se le conceda una. Ninguno de los tres valores lo describe.

**Decisión.** El asiento de CU-012 se escribe con `origen_cambio` nulo, que es justo lo que su restricción permite (`origen_cambio IS NULL OR …`). Quién ejecutó la acción consta igualmente: `rol_actor` vale `EMPLEADO`, y `ck_auditoria_rol` lo admite.

**Por qué no se escoge uno de los tres.** Escribir `EMPLEADO_BAJO_SOLICITUD` haría que la bitácora afirmara que el empleado ya estaba habilitado en el momento de pedirlo, que es lo contrario de lo ocurrido. Es el mismo error que el proyecto ya evitó al no dejar por omisión el indicador de cuenta de respaldo en falso: un valor por defecto en una bitácora no dice «no se sabe», dice «no ocurrió», y una afirmación falsa en un registro de retención indefinida no tiene arreglo posterior.

**Lo que queda abierto.** Añadir un cuarto valor `EMPLEADO` a la restricción es una migración de una línea y probablemente lo correcto el día que existan más acciones del empleado sobre sus propios datos —M03 le dará una: la carga de documento por solicitud, CU-022 a CU-025—. No se hace ahora porque una migración de esquema no se cuela en una tanda de casos de uso: se decide, se registra y se aplica cuando haya al menos dos casos que la justifiquen. Queda anotado como cuestión abierta en el LEEME del código.

------------------------------------------------------------------------

## Decisiones de diseño — DEC-100 y DEC-101

*Texto copiado de `Extractos_por_tanda/Decisiones_DEC-100_a_DEC-101.docx`.*

Proyecto: SG de SST y RRHH – Recuca · Módulo: M02 · Gestión de empleados\
Tanda: CU-015 (historial de auditoría de un empleado) y CU-019 (perfil sociodemográfico en Excel) — cierre de M02\
Fecha: 26 ago 2026 · Estado de las dos: Aceptada

Dos decisiones, las dos sobre lecturas. Ninguno de estos dos casos de uso escribe nada, y sin embargo los dos tocan lo más delicado del sistema: uno lee el rastro completo de una persona y el otro saca datos sensibles fuera del sistema. Lo que se decide en ambos casos es dónde ponen el límite.

### DEC-100 · Con filtro por empleado, la consulta de la bitácora no exige rango de fechas

**Trazabilidad:** CU-015 paso 2 y FA-01, CU-005 FE-02, RN-13, RN-19, DEC-014, índice `ix_auditoria_empleado`.

**Contexto.** CU-005 exige acotar toda consulta de la bitácora a un año como máximo (FE-02). La razón está escrita en el propio caso de uso: la bitácora se conserva de forma indefinida (DEC-014), es la tabla que más crece, y una consulta sin filtros recorrería años de registros degradando el servicio para todos.

**El choque.** CU-015 «include» CU-005 con el filtro por empleado ya aplicado, y su FA-01 dice que el historial «cubre todos los periodos» de un empleado que reingresó. Un reingreso puede ocurrir años después del retiro. Con el tope aplicado sin matices, ver el historial completo de esa persona exige pedirlo por tramos de un año y pegar los resultados a mano, que es exactamente lo que FA-01 describe como una sola vista.

**Decisión.** El rango de fechas deja de ser obligatorio **cuando la consulta filtra por un empleado concreto**. Sin ese filtro, la regla de CU-005 sigue intacta: rango obligatorio y máximo un año.

**Por qué es seguro.** El argumento del tope es el volumen, y el volumen lo acota la propia consulta: los asientos de una persona son decenas o cientos, no millones, y los resuelve `ix_auditoria_empleado (empleado_id, ocurrido_en DESC)`, que existe desde el MER. La tabla está particionada por rango sobre `ocurrido_en`, de modo que una consulta sin fechas recorre las particiones existentes —hoy tres—, cada una por su índice. No es una consulta abierta: es una consulta acotada por otra dimensión.

**Alternativas descartadas.**

  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Alternativa                                       Por qué no
  ------------------------------------------------- ---------------------------------------------------------------------------------------------------------------------------------------------------------
  Dejar el tope y que la interfaz pida por tramos   Convierte una consulta en cinco y obliga a la pantalla a saber unir resultados de auditoría, que es la lógica que menos conviene duplicar en el cliente

  Un tope mayor solo para CU-015, de diez años      Un número arbitrario que igual se queda corto, y que hay que justificar sin ningún criterio detrás

  Un caso de uso propio para el historial           Duplicaría la única lectura de la bitácora que existe, con el riesgo de que una de las dos copias se quedara sin filtro o sin auditar la consulta
  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

**Lo que no cambia.** Consultar el historial **sigue auditándose** como `BITACORA_CONSULTADA` (DEC-068): saber quién ha leído el rastro de cambios de un empleado forma parte de lo que RN-07 vigila, y no depende de cómo se acote la consulta.

**Consecuencia sobre la proyección.** Los asientos pasan a incluir tres columnas que la consulta antes no devolvía: `valor_anterior`, `valor_nuevo` y `periodo_laboral_id`. Las dos primeras son lo que el paso 3 de CU-015 exige mostrar —«campo modificado, valor anterior y valor nuevo»— y, de paso, lo que el paso 6 de CU-005 llama «la información completa del evento»: hasta ahora el detalle de un registro devolvía exactamente lo mismo que el listado. La tercera es lo que hace posible FA-01, porque la fecha no basta para separar dos vínculos —un asiento del día del reingreso puede pertenecer a cualquiera de los dos—. No hay riesgo nuevo de exposición: los valores se enmascaran en la escritura donde corresponde (DEC-085) y las contraseñas nunca entran a la bitácora.

### DEC-101 · La exportación de CU-019 no pagina, y el aviso legal viaja dentro del archivo

**Trazabilidad:** RF-EMP-09, CU-019 pasos 2 a 6 y FE-01, RN-04, RN-07, Ley 1581 de 2012 artículo 5, DEC-087, DEC-091, DEC-097.

**Contexto.** CU-016 limita el listado a cien filas por página, y su comentario dice por qué: «un listado no debe poder convertirse en una exportación de datos sensibles sin auditar; para eso está CU-019, que se audita». Ahora que CU-019 existe, hay que decidir si hereda ese tope.

**Decisión 1 · La exportación devuelve el alcance completo, sin paginar.** Los criterios de CU-016 se usan para acotar *qué* empleados entran —y por eso se reutilizan literalmente el mismo origen y las mismas condiciones—, pero su paginación se ignora. Una exportación paginada obliga a pegar trozos a mano y produce archivos distintos según cuándo se pidió cada página.

**Por qué eso no reabre lo que CU-016 cierra.** El tope de CU-016 no protege contra el volumen sino contra una exportación *silenciosa*. Aquí no hay silencio: la operación está declarada, restringida al administrador y **auditada** con el literal `PERFIL_SOCIODEMOGRAFICO_DESCARGADO` del Anexo H. Es la única lectura de M02 que deja asiento, y esa asimetría con DEC-091 —las cuatro consultas que no auditan— es deliberada: aquí la información sale del sistema.

**Decisión 2 · En el asiento va el alcance, nunca los datos.** Se registran cuántos empleados se exportaron, si se incluyó a los retirados y qué filtros se aplicaron. Volcar las filas exportadas duplicaría, en una tabla de retención indefinida, exactamente los datos sensibles que el caso de uso advierte que hay que limitar.

**Decisión 3 · Un alcance vacío no genera archivo ni asiento** (FE-01). Un libro con solo encabezados se lee como «Recuca no tiene empleados con ese perfil», que es una afirmación sobre la empresa en lugar de una sobre el filtro. Y no se audita, porque no hubo descarga: auditar un intento sin resultado llenaría la bitácora de ruido sin registrar ninguna salida de información.

**Decisión 4 · La advertencia de protección de datos va en una segunda hoja del propio archivo**, junto con la fecha de generación y el alcance. La primera hoja queda limpia —encabezado, filtros y datos—, porque quien la recibe la va a tabular para el Programa de Vigilancia Laboral y una fila de título rompe los filtros de Excel.

**Por qué dentro del archivo y no solo en la pantalla.** El archivo se va del sistema. Una advertencia que aparezca únicamente en la pantalla de descarga se queda en esa pantalla, mientras el archivo circula por correo durante meses sin decir qué contiene, de cuándo es ni con qué alcance se generó. Recuca no puede saber quién lo abre, ni retirarlo, ni borrarlo; lo único que puede hacer es que el archivo se explique solo.

**El dato de salud viaja descifrado, y es una decisión.** `habitos_vida_salud` se guarda cifrado con pgcrypto (DEC-087) y se enmascara en la bitácora (DEC-085), pero en este archivo va en claro: es dato de salud y es precisamente el insumo del Programa de Vigilancia Laboral, que es la finalidad declarada de RF-EMP-09. Cifrarlo aquí haría el archivo inservible para su única razón de ser. Lo que compensa esa apertura es todo lo demás: rol de administrador, alcance acotado, descarga auditada y el aviso dentro del archivo.

**Una nota que el recorte de alcance vuelve importante.** DEC-097 dejó las matrices de SST fuera de este ciclo. La justificación de RF-EMP-09 menciona «la matriz de riesgos SST» como destino de este archivo; esa matriz ya no vivirá en el sistema, de modo que RRHH tendrá que construirla por fuera. Eso no deja este caso de uso sin sentido: lo convierte en el **único puente** entre los datos del sistema y el trabajo de SST que se hará aparte. Más necesario, y por lo mismo más delicado.

------------------------------------------------------------------------

## Decisión DEC-102

*Texto copiado de `Extractos_por_tanda/Decisiones_DEC-102.docx`.*

Proyecto: SG de SST y RRHH – Recuca · Módulo: M02 · Gestión de empleados\
Fecha: 1 de septiembre de 2026 · Estado: Aceptada

### DEC-102 · El sistema admite adolescentes de 15 a 17 años sin exigir la autorización del inspector de trabajo

**Trazabilidad:** DEC-082, CU-007 FE-03, `Identidad.EDAD_MINIMA`, RF-DOC-02, RN-10, Ley 1098 de 2006 artículo 35.

**Contexto.** DEC-082 fijó la edad mínima en 15 años y dejó escrito, citando la Ley 1098 de 2006, que a esa edad el vínculo laboral procede «con autorización del inspector de trabajo». Esa segunda mitad de la frase quedó documentada pero nunca se convirtió en requisito: hoy CU-007 acepta una fecha de nacimiento que implique 15, 16 o 17 años sin pedir ningún documento adicional ni advertir nada.

Al detectarse el vacío se preguntó a Recuca si el sistema debía exigir esa autorización.

**Respuesta de Recuca (1 de septiembre de 2026).** Sí se vinculan menores de edad, y **la carga de los permisos correspondientes es responsabilidad del administrador de RRHH**, no del sistema.

**Decisión.** No se añade validación por edad ni documento obligatorio condicionado a la minoría de edad. `EDAD_MINIMA` se queda en 15 y CU-007 no cambia.

**Por qué se acepta.** La responsabilidad legal de conseguir y conservar la autorización es de la empresa, y Recuca la asume de forma explícita. Un sistema que la exigiera como bloqueo no la haría más real: solo movería el punto donde el administrador improvisa —cargando un archivo cualquiera para poder continuar—, que es peor que no pedirla, porque produce un registro falso con apariencia de cumplimiento.

**Lo que no hay que confundir.** Esta decisión dice que el sistema no lo *exige*; no dice que no pueda *guardarlo*. El mecanismo ya existe y no cuesta código:

  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  Pieza que ya existe                                                                                                     Cómo sirve aquí
  ----------------------------------------------------------------------------------------------------------------------- ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  `documental.tipo_documento` con `obligatoriedad` en OBLIGATORIO / OPCIONAL / CONDICIONADO_AL_CARGO (RF-DOC-02, RN-10)   Basta parametrizar un tipo **«Autorización del inspector de trabajo»** como OPCIONAL para que el administrador pueda cargarlo y quede versionado y auditado como cualquier otro

  La edad, que se calcula y nunca se almacena (RN-21, C11)                                                                La ficha ya muestra la edad, de modo que quien registra a un adolescente lo ve en pantalla
  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Se recomienda crear ese tipo documental cuando se construya M03. Es parametrización, no desarrollo, y deja el archivo donde una inspección lo buscaría.

**Riesgo aceptado y quién lo asume.** Si llega una inspección del Ministerio de Trabajo y la autorización no está cargada, el sistema no podrá demostrar que existió. Recuca acepta ese riesgo de forma consciente. Queda escrito aquí para que la decisión sea rastreable y no parezca un olvido de análisis.

**Lo que sigue fuera de alcance.** La jornada reducida y la prohibición de trabajo nocturno para adolescentes tocan M05 y M07, y el veto de trabajos peligrosos es materia de SST, que DEC-097 dejó fuera de este ciclo. Ninguno de los tres se aborda aquí.

------------------------------------------------------------------------

## Decisiones DEC-103 a DEC-110 (14 sep 2026)

*Texto copiado de `Decisiones_DEC-103_a_DEC-110.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** saneamiento del registro de
decisiones y alta de las decisiones del frontend Angular

Esta tanda no introduce funcionalidad. Hace tres cosas que el registro
necesitaba:

1. **Resuelve un choque de numeración de cuatro decisiones.** Existían dos series
   paralelas que asignaron los números 097, 098, 099 y 100 de forma independiente.
2. **Renumera la serie de diseño** y reproduce sus decisiones con su número nuevo
   y su texto íntegro.
3. **Da de alta cuatro decisiones que se tomaron y se aplicaron, pero nunca se
   registraron**: una de diseño y tres del frontend Angular.

---

### 1. El choque de numeración: qué pasó y cómo se resuelve

A partir del 24 de agosto el proyecto avanzó en **dos frentes a la vez** —la
construcción del backend de M02 y el diseño del sistema visual en Figma— y cada
uno siguió numerando sus decisiones sin ver las del otro. El resultado son cuatro
números usados dos veces:

| Número | Serie de backend (M02) | Serie de diseño / frontend |
|---|---|---|
| **DEC-097** | Alcance de la práctica recortado a 8 módulos y 67 casos de uso · **26 ago** | El rol empleado se diseña para móvil · **3 sep** |
| **DEC-098** | Dos solicitudes en curso no pueden compartir un campo · **26 ago** | Por debajo de 768 px, barra inferior · **3 sep** |
| **DEC-099** | El asiento de CU-012 se escribe sin origen del cambio · **26 ago** | Los enlaces van sobre superficie blanca · **3 sep** |
| **DEC-100** | La consulta de la bitácora no exige rango si filtra por empleado · **26 ago** | Los tokens del frontend se generan desde Figma · **4 sep** |

**Resolución: la serie de backend conserva los números 097 a 102; la serie de
diseño se renumera a partir de 103.**

El criterio es doble y apunta en la misma dirección:

- **Antigüedad.** La serie de backend ocupó los números primero, el 26 de agosto.
- **Arraigo, que es lo determinante.** Las decisiones de backend están citadas
  desde el **código y las pruebas**, no solo desde documentos: DEC-097 gobierna
  qué módulos se construyen y está citada en el encabezado de
  `recuca-app/LEEME.md`; DEC-098 es la regla de CU-011 FE-01 que el caso de uso
  implementa; DEC-100 y DEC-101 describen el comportamiento probado de CU-015 y
  CU-019. Las de diseño están citadas desde documentos de estado, que se corrigen
  editando texto.

**Tabla de correspondencia. Toda referencia a la serie de diseño debe
actualizarse así:**

| Antes | Ahora | Decisión |
|---|---|---|
| DEC-097 (3 sep) | **DEC-103** | El rol empleado se diseña para móvil |
| DEC-098 (3 sep) | **DEC-104** | Barra inferior por debajo de 768 px |
| DEC-099 (3 sep) | **DEC-105** | Los enlaces van sobre superficie blanca |
| — (nueva) | **DEC-106** | Recálculo de las variantes «-texto» |
| DEC-100 (4 sep) | **DEC-107** | Los tokens se generan desde Figma |

**Documentos que deben corregir sus referencias** (ninguno de ellos afecta al
código):

- `Estado_del_diseno_Figma_v1.1` a `v1.7` — siete documentos
- `Fundaciones_recalculo_textos_de_color`
- `Arranque_del_frontend_Angular` — **ya corregido**
- `frontend/LEEME.md` — **ya corregido**

**Archivos que deben eliminarse por quedar sustituidos por este:**

- `06_Decisiones/Decisiones_DEC-097_a_DEC-099.md` (el `.md` del 3 de septiembre;
  **no** el `.docx` del 26 de agosto, que es la serie válida)
- `06_Decisiones/Decisiones_DEC-100.md`

**Por qué no se resolvió al revés.** Renumerar la serie de backend habría obligado
a tocar el LEEME del backend, los javadoc que citan DEC-098 como origen de la
regla de solicitudes duplicadas y la trazabilidad de DEC-101, que cita DEC-097.
Cambiar números citados desde el código es donde un error pasa inadvertido; es el
mismo criterio de prudencia que DEC-084 y DEC-092 aplicaron a la bitácora.

**Causa raíz, para que no vuelva a pasar.** El número de una decisión se tomaba
del último documento de la propia tanda, no de un registro único. Mientras hubo un
solo frente, funcionó. El índice `Indice_de_Decisiones` existe
para cerrar eso: **el número siguiente se toma de ahí, no del último extracto que
uno tenga abierto.**

---

### 2. Decisiones renumeradas

Las tres siguientes conservan su texto íntegro, su fecha original y su estado. Lo
único que cambia es el número.

#### DEC-103 — El rol empleado se diseña para móvil, y el frontend es una sola aplicación responsive

**Estado:** Aceptada · **Fecha original:** 3 de septiembre de 2026 ·
**Renumerada desde DEC-097 el 14 de septiembre de 2026** ·
**Trazabilidad:** CU-010, CU-012, CU-014, CU-023, CU-027, RF-USR-03, DEC-041 ·
**Afecta a:** Inventario de pantallas v1.0, Sistema de diseño v1.0

**Contexto.** El inventario contó 41 pantallas sin distinguir dispositivo, y las
primeras trece se diseñaron a 1440 × 1024 dando por hecho que todo el sistema se
usa en computador. Vale para RRHH, que trabaja frente a un escritorio. No vale
para el empleado: un operario de planta o un auxiliar de bodega no tiene
computador asignado y consulta su ficha desde el celular.

**Decisión.** Las pantallas del rol empleado se diseñan para móvil (390 px de
referencia, verificadas a 360). El sistema es **una sola aplicación Angular
responsive**. Las pantallas de acceso —inicio de sesión, cambio obligatorio y
recuperación— tienen las dos versiones porque las usan los dos roles.

**Alternativa descartada.** Dos frontends separados. Da más libertad pero duplica
código, pruebas y despliegue, y el inventario ya había calculado que el frontend
no cabía en el cronograma con uno solo. El argumento de la libertad es débil: las
pantallas del empleado son las mismas tarjetas del administrador, más estrechas.

**Riesgo asumido.** Obliga a probar cada pantalla en dos anchos. La prueba a 360
px ya encontró un defecto que a 390 no se veía.

#### DEC-104 — Por debajo de 768 px la navegación cambia de barra lateral a barra inferior

**Estado:** Aceptada · **Fecha original:** 3 de septiembre de 2026 ·
**Renumerada desde DEC-098 el 14 de septiembre de 2026** ·
**Trazabilidad:** DEC-103, RF-USR-03

Nueva colección de variables **Puntos de corte**: `corte/movil` 390,
`corte/tableta` 768, `corte/escritorio` 1440.

Por debajo de `corte/tableta`: la barra lateral de nueve entradas se sustituye por
una barra inferior de cinco —el máximo legible en 360 px—; aparece un encabezado
móvil de fondo oscuro que traslada la presencia de marca; y **las filas de dato se
apilan**, etiqueta encima y valor debajo, porque a 326 px de ancho útil la
disposición en dos columnas parte los valores por la mitad.

**Sobre los iconos.** La barra inferior lleva solo rótulos de texto. El sistema no
tiene juego de iconos e inventar cinco habría creado una dependencia sin dueño;
cuando exista, se añaden al componente sin tocar las pantallas. La entrada activa
se distingue por indicador, color y peso a la vez, no solo por color.

#### DEC-105 — Los enlaces van sobre superficie blanca, no sobre el fondo de la aplicación

**Estado:** **Sustituida parcialmente por DEC-106** el 3 de septiembre de 2026 ·
**Fecha original:** 3 de septiembre de 2026 ·
**Renumerada desde DEC-099 el 14 de septiembre de 2026** ·
**Trazabilidad:** Sistema de diseño v1.0 §2, WCAG 2.1 AA

**Contexto.** Las cuatro variantes «-texto» se calcularon bajando la luminosidad
hasta **exactamente** 4.5:1 sobre blanco: el mínimo justo, sin margen. Sobre
`color/fondo/app` (#F6FAF9) caen a rojo 4.34, verde 4.36, azul 4.32 y amarillo
4.28. Ninguno llega. Lo detectó la auditoría de las pantallas móviles, donde el
enlace «¿Olvidó su contraseña?» quedaba sobre el fondo de la app.

**Decisión.** Los textos de color se usan solo sobre `color/fondo/superficie`. Los
formularios de acceso móviles se apoyan ahora sobre superficie blanca, que además
es la disposición habitual en móvil.

**Pendiente abierto en su momento.** Recalcular las cuatro variantes contra el
fondo más oscuro sobre el que puedan aparecer y actualizar la tabla de contrastes
de las fundaciones. **Ese pendiente se cerró el mismo día: ver DEC-106, que retira
la restricción impuesta aquí.**

---

### 3. Decisión de diseño que faltaba registrar

#### DEC-106 — Las variantes «-texto» se recalculan contra el fondo más oscuro, y se retira la restricción de DEC-105

**Estado:** Aceptada · **Fecha de aplicación:** 3 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 · **Sustituye parcialmente a:** DEC-105 ·
**Trazabilidad:** Sistema de diseño v1.0 §2, WCAG 2.1 AA ·
**Documento fuente:** `Fundaciones_recalculo_textos_de_color`

**Contexto.** DEC-105 resolvió el problema de contraste **restringiendo dónde
pueden usarse** los textos de color. Esa restricción hay que recordarla en cada
pantalla, y ya se había incumplido una vez sin que nadie lo notara. El sistema
tiene además un tercer fondo claro que DEC-105 no había considerado:
`fondo/sutil` (#EDF3F1), el de las filas alternas, sobre el que los cuatro colores
caían a 4.28–4.07.

**Decisión.** Se rebaja cada color hasta 4.5:1 **sobre `fondo/sutil`**, el más
oscuro de los tres fondos claros, escalando los canales en espacio lineal, que
conserva el tono exacto.

| Token | Antes | Después | Blanco | fondo/app | fondo/sutil |
|---|---|---|---|---|---|
| `estado/rojo-texto` | #ED0000 | **#E00000** | 4.56 → 5.06 | 4.34 → 4.81 | 4.06 → 4.50 |
| `estado/verde-texto` | #13882D | **#11802A** | 4.58 → 5.07 | 4.35 → 4.82 | 4.07 → 4.51 |
| `estado/azul-texto` | #176EF8 | **#1567E9** | 4.54 → 5.06 | 4.32 → 4.81 | 4.04 → 4.51 |
| `estado/amarillo-texto` | #9D6E00 | **#936600** | 4.50 → 5.07 | 4.28 → 4.82 | 4.01 → 4.51 |

Los contrastes se verificaron **después** del redondeo a enteros de 8 bits, no
antes.

**Por qué corregir el color y no la regla.** Una restricción de uso depende de que
alguien la recuerde en cada pantalla nueva; un color que cumple en cualquier fondo
del sistema no depende de nadie. Es el mismo criterio que DEC-050 aplicó al
traslape de contratos: cuando la garantía puede estar en el artefacto en vez de en
la disciplina, se pone en el artefacto.

**Consecuencias.**

- Desaparece la regla «textos de color solo sobre superficie blanca» de DEC-105.
- `color/fondo/peligro` apunta a `estado/rojo-texto`, así que el botón destructivo
  pasa de #ED0000 a #E00000: el blanco encima sube de 4.56 a 5.06.
- La tabla del §2 del **Sistema de diseño v1.0** queda desactualizada en esos
  cuatro valores. El resto del documento sigue vigente.

#### DEC-107 — Los tokens del frontend se generan desde Figma, no se escriben a mano

**Estado:** Aceptada · **Fecha original:** 4 de septiembre de 2026 ·
**Renumerada desde DEC-100 el 14 de septiembre de 2026** ·
**Trazabilidad:** Sistema de diseño v1.0 §6, DEC-103, DEC-041 ·
**Afecta a:** `frontend/recuca-web/src/estilos/_tokens.scss`

**Contexto.** El documento de fundaciones prometía que «cada variable de Figma
lleva ya su nombre CSS asociado» y que al construir el frontend «estas fundaciones
se traducen a un único archivo de custom properties». Al llegar el momento había
dos formas de cumplirlo: copiar los valores a mano una vez, o generarlos.

Copiar a mano parece más barato y lo es exactamente una vez. A partir de la
segunda, cada cambio de color obliga a acordarse de tocar dos sitios, y el día que
alguien no se acuerde el diseño y el código dejan de decir lo mismo sin que nadie
lo note. Ya ocurrió algo parecido dentro del propio Figma: tres notas escritas con
un token decorativo que nadie recordaba que no debía usarse.

**Decisión.** `_tokens.scss` se **genera leyendo las variables del archivo de
Figma**, resolviendo los alias hasta su primitiva. La cabecera del archivo lo
declara y prohíbe editarlo a mano.

Se generan las 78 variables de las seis colecciones: color, espaciado, radios,
tipografía y puntos de corte. Los puntos de corte salen además como variables de
Sass, porque una media query no puede leer `var()` — es una limitación de CSS, no
una decisión.

**Consecuencias.**

- Un cambio de color se hace en Figma y se vuelve a exportar. El código no es una
  copia que se desincroniza: es una salida.
- La regla «ningún componente declara un color literal» pasa a ser comprobable:
  basta buscar `#` en los `.scss` de componentes.
- Los nombres CSS coinciden con los del prototipo HTML de agosto (`--fondo-app`,
  `--texto-principal`, …), así que el prototipo y la aplicación hablan el mismo
  idioma.

**Riesgo asumido.** La exportación es hoy manual: alguien tiene que pedirla. No hay
nada que avise de que Figma cambió y el CSS no. Con un archivo de diseño estable y
una sola persona tocándolo, el riesgo es bajo; si el equipo crece, conviene
automatizarlo.

---

### 4. Decisiones del frontend que faltaba registrar

Las tres se tomaron y se aplicaron el 4 de septiembre al construir el núcleo de la
aplicación Angular. Estaban descritas en prosa dentro de
`Arranque_del_frontend_Angular`, sin número y sin trazabilidad, de modo que no
aparecían en ninguna búsqueda del registro.

#### DEC-108 — El token de sesión vive solo en memoria, nunca en almacenamiento del navegador

**Estado:** Aceptada · **Fecha de aplicación:** 4 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-001, CU-002, DEC-059, DEC-085, Ley 1581 de 2012 ·
**Afecta a:** `frontend/recuca-web/src/app/nucleo/sesion.ts`, `autenticacion.ts`,
`interceptores.ts`

**Contexto.** Terminada la autenticación había que decidir dónde guarda el cliente
el token que acompaña a cada petición. La opción habitual —`localStorage`—
sobrevive a la recarga de la página y es la que casi cualquier tutorial propone.

El problema es que `localStorage` es legible por cualquier script que se ejecute en
el origen de la aplicación. Un solo XSS, o una dependencia comprometida, basta para
extraer el token y actuar como la persona que inició sesión. Y lo que hay al otro
lado de ese token no es un carrito de compras: la ficha del empleado contiene
hábitos de vida y salud, que DEC-085 ya trató como dato sensible al decidir que ni
siquiera se vuelcan en la bitácora, y que la Ley 1581 de 2012 clasifica como dato
sensible con deber reforzado de custodia.

**Decisión.** El token se guarda **únicamente en una variable del servicio de
sesión**, en memoria del proceso de la página. No se escribe en `localStorage`, ni
en `sessionStorage`, ni en cookie accesible por script.

**Consecuencias.**

- **Recargar la página cierra la sesión.** Es el precio, y es visible para el
  usuario.
- Un XSS sigue siendo grave —puede actuar dentro de la pestaña abierta— pero ya no
  permite **llevarse** la credencial para usarla después y desde otro sitio.
- Es coherente con DEC-059, que ya había decidido que el token fuera opaco y que su
  huella, no el token, viviera en la base: en los dos extremos, el token en claro
  existe en el menor número de sitios posible.
- El interceptor de token es el único punto que lee la variable, de modo que
  cambiar esta decisión más adelante toca un archivo, no toda la aplicación.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| `localStorage` | Legible por cualquier script inyectado. Es exactamente el riesgo que se quiere evitar |
| `sessionStorage` | Mismo problema de lectura por script; solo acorta la ventana de exposición |
| Cookie `HttpOnly` con refresco | Es la opción correcta a futuro y **no se descarta para producción**, pero exige trabajo en el backend (emisión, renovación, CSRF) que no estaba hecho y que no es del frontend decidir por su cuenta. Obligaría además a revisar DEC-081, que hoy justifica tener CSRF desactivado precisamente porque no hay cookie |

**Riesgo asumido.** La reautenticación tras cada recarga es fricción real para RRHH,
que trabaja sesiones largas. Si esa fricción resulta inaceptable en uso real, la
salida **no** es mover el token a `localStorage`, sino abordar la cookie `HttpOnly`
con refresco del cuadro anterior. Queda escrito aquí para que quien lo retome no
tome el atajo.

#### DEC-109 — La sesión restringida se corta también en el cliente, no solo en el servidor

**Estado:** Aceptada · **Fecha de aplicación:** 4 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 ·
**Trazabilidad:** RN-20, CU-129, DEC-065 ·
**Afecta a:** `frontend/recuca-web/src/app/nucleo/guardas.ts`

**Contexto.** RN-20 obliga a que una sesión abierta con contraseña inicial o
restablecida solo pueda hacer una cosa: cambiar la contraseña. El backend ya lo hace
cumplir —el único endpoint que admite sesión restringida es
`POST /api/seguridad/contrasena`, y el resto responde con error—. La pregunta era si
el cliente debía duplicar esa comprobación o confiar en el servidor.

Duplicar una regla de negocio en el cliente suele ser mala idea: crea dos verdades
que se desincronizan. Pero aquí no se está duplicando la **autoridad**, sino
evitando un estado de interfaz roto. Una aplicación que pinta un menú de nueve
entradas y devuelve un error en las ocho que no son la contraseña no está siendo
segura: está siendo confusa.

**Decisión.** Se añade la guarda `exigeSesionPlena`, que corta la navegación a
cualquier ruta distinta del cambio de contraseña mientras la sesión esté
restringida.

**La guarda no es el control de seguridad.** El control sigue estando en el
servidor. La guarda es presentación: impide mostrar caminos que no llevan a ninguna
parte.

**Consecuencias.**

- Quien entra con contraseña inicial ve una sola pantalla, que es lo que CU-129
  describe.
- Al elevarse la sesión a plena tras el cambio (DEC-065), la guarda deja de cortar
  sin necesidad de volver a autenticarse.
- Existen tres guardas con responsabilidades separadas: sesión, sesión plena (esta)
  y rol. Ninguna sustituye a la autorización del backend.

**Riesgo asumido.** Si RN-20 cambiara, hay dos sitios que actualizar. Se acepta
porque el coste de olvidar el del cliente es cosmético —se ve un menú de más—, no
una brecha.

#### DEC-110 — Los mensajes de error los redacta el servidor; el cliente no inventa uno más específico

**Estado:** Aceptada · **Fecha de aplicación:** 4 de septiembre de 2026 ·
**Registrada:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-001 FE-01, CU-128 paso 3, DEC-072, RFC 9457, OWASP A07 ·
**Afecta a:** `frontend/recuca-web/src/app/nucleo/interceptores.ts`

**Contexto.** El backend devuelve sus errores como `ProblemDetail` (RFC 9457) y, en
el frente de autenticación, los devuelve **deliberadamente genéricos**: no distingue
«el correo no existe» de «la contraseña no coincide», porque esa distinción le
regala a quien tantea el sistema la mitad del trabajo —le confirma qué correos están
registrados—. Es la misma razón por la que DEC-072 descarta la solicitud de
recuperación en silencio en lugar de responder «demasiadas solicitudes».

La tentación del cliente es mejorar la experiencia adivinando: interpretar un 401 y
escribir «usuario o contraseña incorrectos», o peor, deducir cuál de los dos falló
por el contexto del formulario.

**Decisión.** El cliente **muestra el mensaje que llega en el `ProblemDetail`** y no
compone uno propio más específico. Solo cuando no hay respuesta del servidor —red
caída, backend apagado— el cliente pone un texto propio, porque ahí no hay ningún
mensaje que mostrar.

**Consecuencias.**

- La decisión de cuánto detalle revelar se toma en un sitio, el servidor, que es
  donde está el criterio de seguridad.
- Cambiar la redacción de un error no obliga a desplegar el frontend.
- Los mensajes son consistentes entre pantallas sin que nadie los sincronice.

**Riesgo asumido.** Un mensaje del servidor mal redactado llega intacto al usuario.
Es un riesgo de redacción, no de arquitectura, y se corrige donde nace.

---

### 5. Lo que esta tanda deliberadamente no registra

El 14 de septiembre se corrigió un fallo en el formulario de registro de empleado
(CU-007): el mapeo de la ficha asumía que todo campo de formulario llega como texto
y fallaba al recibir un valor numérico, dejando la pantalla muda porque la excepción
ocurría antes de la petición. **No se registra como decisión todavía**, porque una
decisión debe describir el criterio adoptado, y el criterio —dónde vive el contrato
de tipos entre plantilla y mapeo— depende de cómo se resolvió exactamente. Queda
como pregunta abierta.

**Resuelto el mismo 14 de septiembre, en la tanda siguiente: ver DEC-111**
(`Decisiones_DEC-111_a_DEC-114`). El criterio adoptado es que la plantilla
garantiza el tipo (ningún control de la ficha usa `type="number"`); el ayudante
de mapeo queda como segunda línea de defensa, no como la garantía principal.

------------------------------------------------------------------------

## Decisiones DEC-111 a DEC-114 (14 sep 2026)

*Texto copiado de `Decisiones_DEC-111_a_DEC-114.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular de CU-017
(registrar retiro) y CU-127 (registrar reingreso)

El número de partida (111) se tomó de `Indice_de_Decisiones`,
no de ningún extracto anterior, conforme a la regla operativa que esa misma
tanda dejó escrita.

---

#### DEC-111 — La plantilla garantiza el tipo de un control; el ayudante de mapeo es defensa en profundidad, no el contrato principal

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-007 (incidente del 14 sep 2026), `frontend/LEEME.md`
§«Pregunta abierta», `Indice_de_Decisiones`
§«Decisiones pendientes de tomar» ·
**Afecta a:** `ficha-compartida/ficha-form.ts`, `ficha-compartida/campos-de-ficha.html`
y todo formulario nuevo que construya sobre `construirGrupoDeFicha`.

**Contexto.** El 14 de septiembre, CU-007 falló con `TypeError: s.trim is not a
function` al registrar un empleado con «Ingresos adicionales» diligenciado. La
causa: `campos-de-ficha.html` usaba `<input type="number" formControlName="...">`
para `salarioBase`, `personasACargo` e `ingresosAdicionales`. Angular asigna a
ese selector su `NumberValueAccessor` propio, que en cuanto el usuario escribe
algo convierte el valor del control a `number` (o a `null`), **aunque
`construirGrupoDeFicha` lo haya sembrado como `string` y el tipo `ValorGrupoFicha`
declare `string`**. El helper `numOpc` de `ficha-form.ts` llamaba `.trim()`
directo sobre ese valor, y `.trim` no existe en `number`. La excepción ocurría
antes de la petición HTTP, así que la pantalla quedaba muda: sin error, sin
confirmación, sin red.

Ese mismo día se aplicó un parche (`String(s ?? '').trim()` en los tres
helpers de mapeo) que hace desaparecer el síntoma, pero el registro de
decisiones dejó explícitamente sin resolver el criterio de fondo: ¿deben los
ayudantes de mapeo tolerar cualquier tipo de entrada, o debe la plantilla
garantizar que el tipo declarado sea real? La pregunta importa porque quedan
formularios de un solo campo (retiro) y de la ficha completa (reingreso, que
reutiliza literalmente `campos-de-ficha.html`) por construir, y un criterio no
decidido se vuelve a decidir mal, campo por campo, cada vez.

**Decisión.** La garantía de tipo vive en la plantilla, no en el mapeo:

1. **Ningún control que alimente `ValorGrupoFicha` usa `type="number"`.**
   `salarioBase`, `personasACargo` e `ingresosAdicionales` pasan a
   `type="text" inputmode="numeric"` — el mismo patrón que ya usaba
   `numeroDocumento` en `crear-empleado.html` (texto + `Validators.pattern`, sin
   accesor especial). Con `type="text"`, Angular asigna el `DefaultValueAccessor`,
   que siempre deja el control como `string`: el tipo que `FormBuilder` declara
   vuelve a ser cierto en tiempo de ejecución, no solo en el compilador.
2. **Los helpers `t`/`opc`/`numOpc` de `ficha-form.ts` conservan la
   normalización `String(s ?? '')`.** No por ser la garantía principal, sino
   como segunda línea de defensa barata, para el día en que un control futuro
   se salga del patrón sin que nadie lo note de inmediato.
3. **`guardar()`/`confirmar()` de toda pantalla que construya la petición a
   partir del formulario envuelve esa construcción en `try/catch`.** Si algo
   lanza antes de la llamada HTTP —el propio mapeo, o cualquier otra cosa—, la
   pantalla no debe quedar muda: se registra el error en consola para
   diagnóstico y se muestra un mensaje en la interfaz con el mismo mecanismo
   (`errorEnvio` + `scrollTo`) que ya usan los errores del servidor, sin
   inventar un patrón nuevo. Aplicado en `crear-empleado.ts` (el 14 de
   septiembre, junto con el parche) y en `retirar-empleado.ts` y
   `reingresar-empleado.ts` (esta tanda).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Dejar el criterio en «helpers tolerantes al tipo» únicamente, sin tocar la plantilla | Esconde el síntoma sin cerrar la causa: un `numOpc` tolerante convertiría silenciosamente un valor inesperado (p. ej. `"[object Object]"` de un `[ngValue]` mal puesto) en lugar de fallar de forma audible. El tipo `string` seguiría siendo mentira en tiempo de ejecución. |
| Añadir comprobaciones de tipo en cada `guardar()` antes de mapear | Duplica en cada pantalla una comprobación que la plantilla puede volver innecesaria de raíz; con nueve formularios por construir, es la clase de duplicación que ya causó el incidente. |
| Usar `type="number"` y castear explícitamente con `Number()`/`String()` en cada punto de uso | Sigue permitiendo que el control real sea `number \| null` en tiempo de ejecución mientras el tipo declarado diga `string`: el agujero de tipos persiste, solo se tapa en más sitios. |

**Consecuencias.**

- `campos-de-ficha.html` cambia (`salarioBase`, `personasACargo`,
  `ingresosAdicionales`), y con ella todas las pantallas que la usan: crear,
  editar y, desde esta tanda, reingresar. Los validadores (`importeNoNegativo`,
  `enteroNoNegativo`) no cambian: ya normalizaban con `String(control.value ?? '')`.
- El comentario de `construirGrupoDeFicha` que decía «todos los controles son
  cadenas» —falso desde que existió el primer `type="number"`— vuelve a ser
  cierto, y lo dice explícitamente.
- Las nueve pantallas de formulario que faltan (solicitudes de actualización,
  cargos, catálogos, cuentas de acceso…) siguen el mismo criterio: si un campo
  necesita teclado numérico en móvil, es `type="text" inputmode="numeric"`, no
  `type="number"`.

**Riesgo asumido.** `type="text" inputmode="numeric"` no impide pegar texto no
numérico ni ofrece las flechas de incremento nativas de `type="number"`; la
validación de forma sigue dependiendo por completo de `importeNoNegativo` /
`enteroNoNegativo`. Es el mismo riesgo que `numeroDocumento` ya asumía desde
CU-007, ahora aplicado de forma consistente.

---

#### DEC-112 — El retiro no ofrece carga de documentos: es un aviso de módulo pendiente, no un cargador de archivos

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-017 paso 2, CU-017 FA-01, `PeticionDeRetiro`
(`EmpleadoControlador.java`), CU-021 (M03, sin construir) ·
**Afecta a:** `paginas/empleados/retirar-empleado/`

**Contexto.** CU-017 paso 2 dice que el sistema «solicita fecha de retiro,
motivo […] y los documentos asociados», y el paso 3, que el administrador
«diligencia y adjunta lo que corresponda (carta, liquidación y demás)». M03
(gestión documental) no está construido, y se comprobó contra el código —no se
asumió— que `PeticionDeRetiro` (`EmpleadoControlador.java:667`) es
`(motivo, fechaDeRetiro, observaciones)`: no acepta ningún archivo. El propio
javadoc del endpoint lo declara a propósito: los documentos del paso 2 «son de
M03, y FA-01 permite expresamente registrar el retiro sin ellos […]. Cuando M03
exista se cargarán con CU-021 contra el vínculo ya cerrado».

No hay elección de diseño posible entre alternativas de cargador: no existe
ningún endpoint al que enviar un archivo. La única decisión real es cómo
declarar esa ausencia sin mentir sobre lo que el sistema hace.

**Decisión.** La pantalla de retiro:

1. Pide fecha, motivo y **observaciones** de texto libre — el único de los tres
   campos del paso 2 que `PeticionDeRetiro` persiste realmente, y que no
   pretende ser una carga de documentos.
2. Muestra una sección fija «Documentos del retiro», con el mismo tratamiento
   visual `tarjeta--pendiente` que ya usa `ficha-empleado` para M03/M04/M05/M09,
   explicando que la carta y la liquidación se cargan después con CU-021
   (pendiente de M03) y que no bloquean el retiro (FA-01).
3. En la confirmación (paso 9), muestra `cancelacionesPendientesDeConstruir`
   —que el backend ya devuelve (M03, M05, M14, M15)— con el mismo lenguaje: se
   nombran, no se omiten ni se dan por hechas.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Construir un cargador de archivos igualmente, guardándolos aparte hasta que M03 exista | No hay dónde guardarlos con las garantías del sistema (cifrado, auditoría, asociación al vínculo laboral correcto): sería inventar la mitad de M03 dentro de M02, con el riesgo de que esos archivos queden huérfanos cuando M03 llegue con su propio modelo. |
| No mencionar los documentos en absoluto | Es la lectura que DEC-017 ya rechazó en un caso análogo (la ausencia de cuenta): omitir un bloque se lee como «no aplica», no como «pendiente». La ficha del empleado ya evita ese error con sus secciones `tarjeta--pendiente`; el retiro sigue el mismo criterio. |

**Consecuencias.**

- Un administrador que retira a alguien sabe, en la misma pantalla, que la
  carta y la liquidación no se cargaron y por qué, sin que el sistema dé a
  entender que sí lo hizo.
- Cuando M03 exista, CU-021 se construye contra el vínculo ya cerrado
  (`periodoCerrado.id`, que `RespuestaDeRetiro.vinculoCerrado.id` ya expone):
  no hace falta ningún cambio en `PeticionDeRetiro` ni en esta pantalla para
  que la carga posterior funcione.

**Riesgo asumido.** Ninguno nuevo: es la misma limitación que CU-017 FA-01 ya
acepta por escrito («la documentación pendiente no bloquea el retiro»). Lo que
esta decisión fija es cómo se comunica en la interfaz, no una limitación
adicional.

---

#### DEC-113 — El reingreso tiene dos puntos de entrada y una sola pantalla

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-127 pasos 1-2, CU-007 FA-02, `EMPLEADO_EN_EL_HISTORICO`
(`EmpleadoControlador.registrar`) ·
**Afecta a:** `paginas/empleados/ficha-empleado/`,
`paginas/empleados/crear-empleado/`, `paginas/empleados/reingresar-empleado/`,
`app.routes.ts`

**Contexto.** CU-127 paso 1 describe el reingreso empezando por una búsqueda de
cédula: «el administrador busca la cédula y el sistema detecta que corresponde
a un empleado retirado». En el frontend, esa búsqueda ya existía —parcialmente
resuelta— en `crear-empleado.ts`: el alta (CU-007) captura la cédula y, si el
backend responde 409 `EMPLEADO_EN_EL_HISTORICO` (FA-02 de CU-007), la pantalla
ya mostraba un panel `enElHistorico`, pero solo con un enlace de solo lectura a
la ficha del retirado, sin ofrecer el reingreso en sí.

Construir el reingreso solo ahí cubre el paso 1-2 de CU-127 al pie de la letra,
pero deja sin salida a un administrador que llega a un empleado retirado por
otra vía —la ficha (CU-009) que ya tenía abierta, o el listado con «Incluir
retirados» (CU-018)— y que tendría que volver a `/empleados/nuevo` y volver a
teclear la cédula para poder reingresarlo. Construirlo solo en la ficha, en
cambio, es más simple pero no corresponde al flujo que la especificación
describe en su paso 1.

**Decisión.** Una sola pantalla (`/empleados/:id/reingreso`,
`ReingresarEmpleado`), con dos puntos de entrada:

1. **Acción «Registrar reingreso» en la ficha del empleado** (CU-009), visible
   cuando `estado === 'RETIRADO'` — simétrica a «Registrar retiro», visible
   cuando `estado === 'ACTIVO'`.
2. **El panel `enElHistorico` de `crear-empleado.ts`** (CU-007 FA-02), que
   ahora ofrece «Registrar reingreso» como acción primaria hacia la misma ruta,
   y mantiene «Ver la ficha del retirado» como acción secundaria.

Ninguna lógica de negocio se duplica: las dos rutas de entrada son enlaces al
mismo componente, que resuelve todo contra `GET /api/empleados/{id}` y
`POST /api/empleados/{id}/reingreso`.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Solo desde la ficha del retirado | No cubre el flujo literal de CU-127 paso 1 (buscar la cédula en el alta); un administrador que solo conoce la cédula, sin haber abierto antes la ficha, no tendría por dónde entrar. |
| Solo desde CU-007 FA-02 | Dejaría sin salida a quien llega al retirado por CU-009 o CU-018 sin pasar por el alta — el caso, nada raro, de revisar la ficha histórica de alguien y decidir ahí mismo reingresarlo. |

**Consecuencias.**

- `app.routes.ts` gana `empleados/:id/reingreso`, después de
  `empleados/:id/editar` y antes de la ruta comodín.
- `crear-empleado.html` cambia el texto y el orden de los botones del panel
  `enElHistorico`: «Registrar reingreso» pasa a ser la acción primaria.
- Confirmado, de paso: el enumerado `MotivoRetiro` y `ETIQUETAS_MOTIVO_RETIRO`
  que ya existían en `nucleo/empleados.ts` coinciden exactamente con
  `MotivoDeRetiro` del backend (`RENUNCIA, DESPIDO, FIN_DE_CONTRATO,
  MUTUO_ACUERDO, OTRO`); no hizo falta tocarlos.

**Riesgo asumido.** Ninguno de fondo: es una decisión aditiva y reversible
(quitar una de las dos entradas no rompe la otra). El único costo es mantener
dos enlaces a la misma ruta sincronizados si esta cambiara de nombre.

---

#### DEC-114 — El diálogo de confirmación es un componente propio; su superposición deriva de un token existente, no de un color nuevo

**Estado:** Aceptada · **Fecha:** 14 de septiembre de 2026 ·
**Trazabilidad:** CU-017 paso 4, DEC-107 (tokens generados desde Figma),
DEC-106 (`color/fondo/peligro`) ·
**Afecta a:** `compartido/dialogo-confirmacion/`

**Contexto.** CU-017 paso 4 exige una confirmación explícita después de
advertir qué procesos se van a cancelar — no es un simple «¿está seguro?»,
necesita contenido propio (la lista de lo que se cancela). El proyecto no tenía
ningún componente de diálogo hasta ahora, y la instrucción de esta tanda pedía
uno reutilizable, no `confirm()` del navegador, porque hará falta de nuevo
(desactivar un cargo, rechazar una solicitud…).

Al construirlo apareció un hueco real en el sistema de tokens: DEC-107 generó
78 variables de Figma en seis colecciones —color, espaciado, radios,
tipografía y puntos de corte—, y ninguna es un color de superposición
(«scrim») para oscurecer el fondo detrás de un modal. Escribir un hexadecimal
nuevo en el `.scss` del componente violaría la regla que DEC-107 dejó
comprobable: «ningún componente declara un color literal».

**Decisión.**

1. **Componente presentacional** `DialogoConfirmacion`
   (`compartido/dialogo-confirmacion/`), con `<ng-content>` para el cuerpo (así
   sirve tanto para la lista de CU-017 paso 4 como para un mensaje simple
   mañana), variante `normal`/`peligro` para el botón de confirmar
   (`color/fondo/peligro`, DEC-106), foco movido a la caja del diálogo al
   abrirse, y cierre por clic en el fondo o tecla Escape.
2. **La superposición se deriva de un token de color existente con
   transparencia**: `color-mix(in srgb, var(--texto-principal) 45%,
   transparent)`, en vez de un hexadecimal nuevo. Sigue sin declarar un color
   literal — compone uno ya generado por Figma — y queda documentado en el
   propio archivo que es un sustituto mientras no exista un token de
   superposición real.
3. **El `z-index` se fija localmente** (1000, sin token): no es una de las 78
   variables de DEC-107 —es mecánica de apilado, no una decisión de diseño— y
   hoy no hay ningún otro elemento en la aplicación que lo use.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Escribir un hexadecimal con opacidad directamente (`rgba(5, 18, 13, 0.45)`) | Es exactamente el color literal que DEC-107 prohíbe; además duplicaría a mano un valor (`--texto-principal`) que ya existe como token. |
| Esperar a que Figma defina un token de superposición antes de construir el diálogo | Bloquea CU-017 paso 4, que sí es parte del encargo de esta tanda, por un token que nadie ha pedido todavía en el sistema de diseño. |
| Usar `<dialog>` nativo del navegador con su backdrop por defecto | El `::backdrop` de `<dialog>` no es un pseudo-elemento que los tokens de Recuca puedan alcanzar de forma consistente entre navegadores, y su estilo por defecto varía; un `<div>` con superposición propia da control total con los tokens existentes. |

**Consecuencias.**

- Primer componente de la aplicación fuera de `paginas/`: nace
  `src/app/compartido/`, para lo que se reutilice entre pantallas y no
  pertenezca a un caso de uso concreto.
- Queda un pendiente explícito para el sistema de diseño: un token de
  superposición propio, para cuando el archivo de Figma lo defina — momento en
  el que `color-mix(...)` se reemplaza por `var(--fondo-superposicion)` sin
  tocar la lógica del componente.

**Riesgo asumido.** `color-mix()` tiene soporte amplio en navegadores modernos
(Chrome/Edge/Firefox/Safari recientes); no se evaluó compatibilidad con
navegadores antiguos porque el proyecto no ha fijado una matriz de soporte que
los incluya.

------------------------------------------------------------------------

## Decisiones DEC-115 a DEC-121 (16 sep 2026)

*Texto copiado de `Decisiones_DEC-115_a_DEC-121.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular — armazón
de navegación por rol y CU-010 (mi ficha real). Cierre a mitad de camino del
bloque de solicitudes de actualización (CU-011 a CU-014, que quedan para la
siguiente tanda).

El número de partida (115) se tomó de `Indice_de_Decisiones`, que registraba 114
decisiones al empezar esta tanda.

**Por qué DEC-116 a DEC-121 documentan trabajo que en su mayoría no está
construido todavía.** Son el resultado del PASO 2c de esta tanda: un análisis de
diseño hecho por completo antes de escribir CU-011 a CU-014, que quedaron sin
construir porque la sesión se cerró primero (ver `Estado_M02_...` §7). Sin
registrarlas aquí, ese análisis solo viviría en una conversación y la siguiente
sesión tendría que re-derivarlo —o, peor, decidir distinto sin saber que ya
había una decisión tomada—. Cada una dice explícitamente si está construida o
si es el criterio acordado para construir a continuación.

---

#### DEC-115 — El armazón de navegación se construye incremental, por las rutas que existen

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.**
**Trazabilidad:** DEC-103, DEC-104 · **Afecta a:** `compartido/armazon/`,
`app.routes.ts`, `paginas/inicio/inicio.ts`

**Contexto.** Hasta esta tanda, `App` era un `<router-outlet>` suelto: sin barra
lateral, sin encabezado, sin botón de cerrar sesión fuera de `/inicio`. DEC-104
describe una barra lateral de nueve entradas y una barra inferior de cinco, pero
esa navegación **nunca se construyó** — es diseño de Figma, no código. Construir
el armazón para el rol empleado (CU-010) exigía por tanto construir la primera
navegación real de toda la aplicación, no solo la mitad que faltaba.

**Decisión.** Un componente `Armazon` (`compartido/armazon/`) envuelve las rutas
autenticadas como padre en `app.routes.ts`. Las entradas de navegación son un
arreglo `{etiqueta, ruta}` que **hoy solo contiene las rutas que existen**: dos
para el administrador (Inicio, Empleados), una para el empleado (Mi ficha).
Ninguna entrada apunta a una pantalla que todavía no está construida, ni
deshabilitada ni marcada «próximamente». Añadir una entrada cuando exista la
pantalla siguiente es una línea en ese arreglo, no un rediseño.

Por debajo de 768 px, barra inferior con encabezado oscuro (DEC-104); por
encima, barra lateral (mismos tokens `--fondo-lateral`, `--ancho-lateral`,
`--alto-encabezado-movil`, `--alto-barra-inferior` que DEC-107 ya había
generado sin que nada los usara). La entrada activa se distingue por tres
señales a la vez —indicador de borde, color de fondo o de texto, y peso—, no
solo por color, tal como exige DEC-104.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Construir las catorce entradas completas de DEC-104 ahora | La mayoría (cargos, catálogos, bitácora, cuentas…) no tiene pantalla todavía; sería navegación hacia rutas inexistentes — el rediseño prematuro que esta tanda debía evitar |
| No construir armazón; cada pantalla sigue con su propio enlace de vuelta | El rol empleado quedaría sin ninguna forma de llegar a `/mi-ficha` tras iniciar sesión, y «cerrar sesión» seguiría existiendo solo en `/inicio` |

**Consecuencias.** `paginas/inicio/inicio.ts` perdió su botón local de cerrar
sesión: lo ofrece el armazón en toda pantalla autenticada, y mantener los dos
habría sido la misma acción con dos disparadores que sincronizar.

**Riesgo asumido.** La barra del administrador, con dos entradas, no se parece
todavía al diseño final de nueve. Es deliberado: se previene aquí para que
dentro de dos meses nadie la lea como un incumplimiento de DEC-104 en vez de
una etapa de ella.

---

#### DEC-116 — RUTA_DE_CAMPO: el puente entre el código de metadatos (snake_case) y el control del formulario (camelCase), con guardia de exhaustividad

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** DEC-029, DEC-111, CU-014 paso 2 y FE-02 ·
**Afecta a:** `ficha-compartida/ficha-form.ts`, `ficha-form.spec.ts`

**Contexto.** CU-014 tiene que mostrar editables solo los campos que una
solicitud vigente habilita (paso 2) y el resto en modo consulta. El catálogo de
metadatos (DEC-029) identifica cada campo con un código plano en snake_case
(`estado_civil_elemento_id`), igual que `Empleado.comoCampos()` y
`ETIQUETAS_CAMPO_EMPLEADO`. `CamposDeLaFicha` y `construirGrupoDeFicha` usan en
cambio rutas anidadas en camelCase (`social.estadoCivilElementoId`). Algo tenía
que traducir entre los dos.

**Decisión.** Una tabla `RUTA_DE_CAMPO: Record<string, string>`, exportada desde
`ficha-form.ts`, con las 35 claves de `ETIQUETAS_CAMPO_EMPLEADO` — no solo las 23
habilitables por solicitud — para que una sola tabla sirva tanto a esta pregunta
como a la que ya resolvía `ETIQUETAS_CAMPO_EMPLEADO` en CU-008/CU-014 («qué
cambió»), sin mantener dos mapas que puedan divergir.

Se mantiene a mano, no se deriva. `ficha-form.spec.ts` la protege con dos
pruebas: que cubra cada clave de `ETIQUETAS_CAMPO_EMPLEADO` (nada queda fuera en
silencio) y que cada ruta exista de verdad en un `GrupoFicha` construido de
verdad (una ruta mal escrita falla aunque la clave esté presente).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Derivar la ruta del código por convención (quitar guiones bajos, capitalizar) | **Se comprobó que no es mecánico.** `contacto_emergencia_nombre` y `contacto_emergencia_telefono` se acortan a `contactoNombre`/`contactoTelefono` (sin «emergencia», porque ya están dentro de `medica`); `talla_superior`, `talla_inferior`, `talla_calzado` pierden el prefijo `talla_` (ya están dentro de `tallas`). Un algoritmo que asumiera una transformación regular habría fallado en estos cinco, en silencio, exactamente el tipo de fallo que este proyecto lleva evitando desde CU-007 |
| Guardar la ruta como un campo más del catálogo de metadatos del backend | Movería una decisión de la plantilla Angular al esquema de base de datos por una tabla que solo el frontend necesita; el backend no tiene por qué saber cómo Angular anida sus `FormGroup` |

**Consecuencias.** Un campo nuevo en el Anexo D que se declare habilitable y no
se añada a `RUTA_DE_CAMPO` hace fallar la prueba de exhaustividad de inmediato,
en vez de que CU-014 lo deje sin habilitar en silencio.

**Riesgo asumido.** Ninguno nuevo: es exactamente el riesgo que la guardia
existe para cerrar.

---

#### DEC-117 — Un empleado puede tener varias solicitudes vigentes a la vez; el cliente las trata como lista, nunca como un caso único

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Parcialmente
construida** (la lista de solo lectura de `mi-ficha` ya la trata así; la
bandeja de CU-013 y la edición de CU-014 quedan para la siguiente tanda con este
mismo criterio) · **Trazabilidad:** DEC-098 · **Afecta a:** `paginas/mi-ficha/`,
y las pantallas de CU-013/CU-014 por construir

**Contexto.** DEC-098 rechaza una solicitud nueva solo si **comparte** algún
campo con otra vigente o pendiente del mismo empleado — no exige que los
conjuntos de campos sean idénticos. Un empleado con una solicitud vigente sobre
`celular` y otra sobre `eps, arl` es un estado válido del sistema: las dos se
crearon sin solaparse. Diseñar la interfaz para «la solicitud vigente» en
singular habría sido una suposición cómoda y equivocada.

**Decisión.** Toda pantalla que muestre solicitudes del empleado —«Mis
solicitudes» en `mi-ficha` (CU-010, ya construida) y, cuando se construyan, la
bandeja de CU-013 y la selección de CU-014 paso 1— las trata como una lista sin
límite de elementos vigentes o pendientes simultáneos, nunca como un valor
único.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Asumir una sola solicitud vigente por empleado y simplificar la interfaz | Es fácil de asumir por error —«una solicitud, un campo»— y DEC-098 explícitamente lo permite; construir sobre esa suposición habría exigido rehacer las cuatro pantallas cuando apareciera el primer caso real |

**Consecuencias.** CU-014 (cuando se construya) necesita dejar elegir, si hay más
de una solicitud vigente, cuál se va a atender — no puede asumir que solo existe
una.

**Riesgo asumido.** Ninguno: es la lectura correcta de una regla ya vigente en
el backend, no una ampliación de alcance.

---

#### DEC-118 — CU-014 resuelve su solicitud filtrando en el cliente desde `GET /solicitudes/propias`; no existe, ni se crea, una ruta de servidor para que el empleado consulte una solicitud propia por id

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Criterio
acordado; pantalla por construir en la siguiente tanda.** ·
**Trazabilidad:** `SolicitudControlador.consultar` (`GET /api/solicitudes/{id}`,
`@PreAuthorize hasRole('ADMINISTRADOR')`), CU-014 paso 1 ·
**Afecta a:** la pantalla de CU-014 por construir

**Contexto.** Se comprobó contra el código, no se asumió: `GET
/api/solicitudes/{id}` exige rol administrador. No hay ningún endpoint por el
que un empleado consulte una solicitud propia concreta por identificador; lo
único que tiene es `GET /api/solicitudes/propias`, la lista completa de las
suyas.

**Decisión.** La ruta de CU-014 (`/mi-ficha/solicitudes/:id` o equivalente) se
resuelve pidiendo la lista de `propias()` y filtrando por `id` en el cliente,
en vez de sumar un endpoint nuevo al backend.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Añadir `GET /api/solicitudes/propias/{id}` al backend | El backend de M02 está cerrado y probado (282 pruebas); tocarlo desde una tanda de frontend para una comodidad menor no es una decisión de una sola pantalla, y la lista ya es barata de pedir entera |
| Pasar la solicitud completa por estado de navegación de Angular (`router.navigate` con `state`) | Se pierde al refrescar la página o al abrir el enlace directo (por ejemplo, desde una notificación cuando M14 exista); pedirla de nuevo es más robusto que depender de que la navegación anterior sobreviva |

**Consecuencias.** La pantalla de CU-014 depende de `Solicitudes.propias()`
—ya construido y verificado contra el backend real esta misma tanda— y no de un
método nuevo del servicio.

**Riesgo asumido.** Un empleado con muchas solicitudes históricas paga una
lista algo más grande de lo estrictamente necesario para ver una. Es
insignificante frente al costo de un endpoint nuevo por esa comodidad.

---

#### DEC-119 — Un solo componente «elegir campos», compartido por CU-011 y CU-012, agrupado por las seis categorías reales del Anexo D

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Criterio
acordado; componente por construir en la siguiente tanda.** ·
**Trazabilidad:** `GET /api/solicitudes/campos-habilitables` (sin
`@PreAuthorize`), `GenerarSolicitudDeActualizacion.camposHabilitables()`,
`IniciarSolicitudDeActualizacion.camposSolicitables()` (los dos delegan en
`CamposHabilitables.disponibles()`) · **Afecta a:** las pantallas de CU-011 y
CU-012 por construir

**Contexto.** Se comprobó contra el código: los dos casos de uso piden
exactamente el mismo catálogo, por el mismo endpoint, sin distinguir quién
llama. La única diferencia entre CU-011 y CU-012 es quién decide y con qué
estado nace la solicitud (DEC del bloque 4, `SolicitudEnCurso`) — no qué campos
se ofrecen ni cómo se agrupan.

**Decisión.** Un componente presentacional de selección de campos, usado por
las dos pantallas, agrupado por `CampoHabilitable.grupo` — las seis categorías
reales del Anexo D (`IDENTIDAD`, `MEDICA_EMERGENCIA`, `LABORAL`, `SOCIAL`,
`INFORMACION_DE_VIDA`, `TALLAS`) — y no por la reagrupación visual «Seguridad
social» que usan `ficha-empleado` y `campos-de-ficha` por legibilidad
(`frontend/LEEME.md`, sección de trazabilidad). Mezclar los dos criterios de
agrupación en la misma aplicación confundiría cuál es el real.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Un componente por pantalla (CU-011 y CU-012 cada una con su propia lista) | Duplicaría la agrupación y el filtrado por catálogo; el día que cambie un campo habilitable, una de las dos copias podría no actualizarse |
| Agrupar por «Seguridad social» como en `campos-de-ficha`, para que se vea igual que el resto del formulario | Sería inventar una séptima categoría que no existe en el Anexo D ni en el catálogo de metadatos, en la única pantalla donde el código sí trae el grupo real (`CampoDto.grupo`) — la ocasión exacta de usarlo bien |

**Consecuencias.** Cuando se construya, vive presumiblemente en
`ficha-compartida/` o en `compartido/`, a decidir según si termina dependiendo
de algo específico de la ficha o no.

**Riesgo asumido.** Ninguno: es la aplicación directa del dato que el servidor
ya entrega para esto.

---

#### DEC-120 — La acción de CU-011 vive en la ficha del empleado, condicionada a que esté activo y tenga cuenta de acceso

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Criterio
acordado; pantalla por construir en la siguiente tanda.** ·
**Trazabilidad:** CU-011 — «Precondiciones: el administrador tiene sesión
activa; el empleado está activo y tiene cuenta» · DEC-113 (mismo patrón para
retiro y reingreso) · **Afecta a:** `ficha-empleado.html`, la pantalla de
CU-011 por construir

**Contexto.** CU-011 paso 1 dice «el administrador abre la ficha del empleado y
selecciona solicitar actualización de datos» — el mismo patrón de entrada que
ya tienen «Registrar retiro» y «Registrar reingreso» (DEC-113). Sus
precondiciones, citadas arriba tal cual las escribe el caso de uso, son dos:
sesión del administrador (ya la exige la ruta) y que el empleado esté **activo
y tenga cuenta**.

**Decisión.** La acción «Solicitar actualización de datos» aparece en
`ficha-empleado.html` junto a «Editar ficha» y «Registrar retiro», visible solo
cuando `f.editable && f.cuentaDeAcceso !== null`. `f.editable` ya refleja
RN-04 (activo); `f.cuentaDeAcceso !== null` es lo único nuevo que esta acción
necesita comprobar, porque `GenerarSolicitudDeActualizacion` rechaza con
`EMPLEADO_SIN_CUENTA` a quien no la tenga — habilitar a alguien que no puede
entrar a corregir nada no serviría de nada.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Mostrar la acción siempre y dejar que el 409 `EMPLEADO_SIN_CUENTA` del servidor lo explique | El servidor ya lo rechazaría correctamente, pero es la misma lógica que DEC-109 aplica a la sesión restringida: una interfaz que ofrece un camino que siempre falla no es segura, es confusa |

**Consecuencias.** Ninguna comprobación nueva del lado del servidor: la que ya
existe (`EMPLEADO_SIN_CUENTA`) sigue siendo la autoridad; esto es presentación,
igual que DEC-109 lo es para la sesión restringida.

**Riesgo asumido.** Ninguno de fondo: si `GenerarSolicitudDeActualizacion`
cambiara sus precondiciones, hay un sitio que actualizar en el cliente, y el
costo de olvidarlo es cosmético, no una brecha (la autoridad real sigue en el
servidor).

---

#### DEC-121 — «Mis solicitudes» no pinta acciones hacia pantallas que todavía no existen

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** DEC-112 (mismo criterio, aplicado a la carga de documentos
del retiro), DEC-115 (mismo criterio, aplicado a las entradas de navegación) ·
**Afecta a:** `paginas/mi-ficha/mi-ficha.html`

**Contexto.** CU-010 paso 3 dice que el empleado «puede iniciar una solicitud
de actualización (CU-012)», y CU-014 paso 1 dice que «abre la solicitud vigente
desde su perfil». Al construir la sección «Mis solicitudes» de `mi-ficha`
—read-only, con el historial que devuelve `GET /solicitudes/propias`— apareció
la tentación de anticipar esos botones («Solicitar actualización», «Atender»)
aunque CU-012 y CU-014 no tuvieran pantalla todavía.

**Decisión.** La sección muestra el historial completo (estado, campos,
motivo de rechazo si lo hay) sin ningún botón de acción. Se añade «Solicitar
actualización» cuando exista CU-012, y una acción por cada solicitud vigente
cuando exista CU-014 — no antes.

Es el mismo criterio que DEC-112 aplicó a los documentos del retiro (una nota de
lo pendiente, no un cargador que no lleva a ningún sitio) y que DEC-115 aplicó a
las entradas de navegación del armazón (ninguna hacia una ruta que no existe):
la interfaz no promete una acción que todavía no puede cumplir.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Botones deshabilitados con un texto «próximamente» | Es exactamente lo que DEC-115 ya descartó para la navegación, por la misma razón: hace más ruido visual que la ausencia lisa y llana, y envejece mal si «próximamente» dura meses |

**Consecuencias.** Ninguna: es el estado actual, ya construido y compilado.

**Riesgo asumido.** Ninguno.

------------------------------------------------------------------------

## Decisiones DEC-122 a DEC-126 (16 sep 2026)

*Texto copiado de `Decisiones_DEC-122_a_DEC-126.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular —
construcción de CU-011, CU-012 y CU-013 (solicitudes de actualización, RN-02).
CU-014 queda sin construir en esta tanda (ver «Lo que no se construyó»).

El número de partida (122) se tomó de `Indice_de_Decisiones`, que registraba 121
decisiones al empezar esta tanda.

**Relación con DEC-116 a DEC-121.** Esta tanda **construyó** el criterio que
aquellas dejaron acordado; no lo re-decidió. DEC-119 (selector compartido) y
DEC-120 (acción de CU-011 en la ficha) quedan construidas tal como se
escribieron. DEC-117 (las solicitudes como lista) queda construida también en la
bandeja de CU-013; le falta CU-014. DEC-121 se cumplió en su propio término:
«Solicitar actualización» se añadió a «Mis solicitudes» ahora que CU-012 existe,
y la acción de CU-014 sigue sin pintarse. Las decisiones de abajo son solo lo
que la construcción obligó a decidir y que DEC-116 a DEC-121 no cubrían.

---

#### DEC-122 — El selector de campos vive en `compartido/`, y un grupo desconocido no se descarta

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** DEC-119 («vive presumiblemente en
`ficha-compartida/` o en `compartido/`, a decidir»), DEC-116 · **Afecta a:**
`compartido/selector-de-campos/`

**Contexto.** DEC-119 dejó abierta la ubicación del componente según si
terminaba dependiendo de algo de la ficha. Al construirlo, no depende: solo usa
`CampoHabilitable` de `nucleo/solicitudes.ts`. Además apareció una pregunta que
DEC-119 no respondía: qué hacer si el servidor envía un `grupo` que no es una de
las seis categorías conocidas.

**Decisión.**

1. `compartido/selector-de-campos/`, junto a `armazon/` y
   `dialogo-confirmacion/`. La lógica (agrupar, marcar/desmarcar) está en
   funciones puras en `agrupacion.ts`, probadas en `agrupacion.spec.ts`
   (10 pruebas, Vitest puro, sin TestBed); el componente es presentacional y
   expone la selección como `model`.
2. Un grupo que no está en `ORDEN_DE_GRUPOS` **se muestra al final con su código
   crudo como título**, en vez de descartarse.
3. La selección se ordena siempre por el orden del catálogo, no por el de los
   clics, para que la petición y el resumen coincidan con la pantalla.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| `ficha-compartida/` | Esa carpeta es del formulario de la ficha (crear, editar, reingresar). El selector no toca nada de él; ubicarlo ahí sugeriría un acoplamiento que no existe |
| Descartar los grupos desconocidos | Dejaría inseleccionables, en silencio, campos que el servidor sí declara habilitables — el mismo tipo de fallo que DEC-116 cierra para `RUTA_DE_CAMPO` |

**Riesgo asumido.** Un grupo nuevo se vería con un título técnico
(`NUEVO_GRUPO`) hasta que se añada a `ETIQUETAS_GRUPO_CAMPO`. Es visible, no
silencioso, y es un cambio de una línea.

---

#### DEC-123 — CU-011 comprueba sus precondiciones también en su propia pantalla, y su FE-01 enlaza a la pantalla de CU-013

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** DEC-120, CU-011 FE-01 («informa y ofrece consultarla en lugar
de duplicarla»), DEC-098, `SolicitudControlador.consultar` (solo administrador) ·
**Afecta a:** `paginas/empleados/solicitar-actualizacion/`

**Contexto.** DEC-120 condiciona la acción en la ficha a
`f.editable && f.cuentaDeAcceso !== null`. Pero la ruta
(`/empleados/:id/solicitud-de-actualizacion`) se puede escribir a mano, y el
estado puede cambiar entre abrir la ficha y confirmar (otra sesión retira al
empleado).

**Decisión.**

1. La pantalla evalúa **la misma expresión** de DEC-120 al cargar, y si no se
   cumple muestra un panel que dice cuál de las dos falla (retirado, o sin
   cuenta con remisión a CU-003), sin formulario.
2. Si aun así el servidor responde `EMPLEADO_RETIRADO` o `EMPLEADO_SIN_CUENTA`,
   la pantalla **recarga la ficha** para que el panel refleje el estado real —el
   mismo patrón de CU-017 con `EMPLEADO_YA_RETIRADO`—.
3. FE-01 (`SOLICITUD_EN_CURSO`): se resaltan en el selector los
   `camposEnConflicto` (sin desmarcarlos: decide la persona) y se enlaza a
   `/solicitudes/{solicitudId}`, la pantalla de CU-013, que para una solicitud
   no pendiente se muestra en modo consulta. Esa es la forma concreta de
   «ofrecer consultarla».
4. La lectura del 409 está en una función pura, `conflictoDeSolicitud()`, en
   `nucleo/solicitudes.ts`, compartida con CU-012 y probada en
   `nucleo/solicitudes.spec.ts` (7 pruebas). Un conflicto sin `solicitudId`
   numérico se trata como error genérico: no se ofrece un enlace roto.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Confiar solo en que la ficha oculte la acción | Una dirección escrita a mano llevaría a un formulario que siempre falla — lo que DEC-109 y DEC-120 ya descartaron |
| Una pantalla de consulta aparte para el FE-01 | Duplicaría la de CU-013; la de CU-013 ya distingue pendiente (con acciones) de cualquier otro estado (solo consulta) |

**Riesgo asumido.** `accionSugerida` se conserva pero el cliente no la
interpreta: se desconocen sus valores posibles sin leer el backend (ver
«Preguntas respondidas», al final: el valor es uno solo,
`CONSULTAR_SOLICITUD`).

---

#### DEC-124 — En CU-013 aprobar y rechazar pasan las dos por el diálogo propio; el motivo del rechazo se escribe dentro del diálogo; solo una solicitud pendiente muestra acciones

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** DEC-114 (que ya preveía «rechazar una solicitud» como uso del
diálogo), CU-013 pasos 2-4 y FE-01, CU-013 criterio 2 · **Afecta a:**
`paginas/solicitudes/resolver-solicitud/`

**Contexto.** CU-013 no exige una confirmación explícita. Pero aprobar habilita
al empleado sobre sus datos y no se deshace desde la interfaz, y rechazar exige
un motivo que queda conservado y visible al empleado.

**Decisión.**

1. **Las dos** acciones abren `DialogoConfirmacion`: «Aprobar» (variante normal)
   lista los campos que quedarán habilitados; «Rechazar» (variante peligro)
   contiene el campo del motivo, obligatorio y de hasta 500 caracteres
   (`motivo_resolucion varchar(500)`, Diccionario de datos v2.0).
2. Solo una solicitud `PENDIENTE_DE_APROBACION` muestra los botones. Cualquier
   otro estado —vigente desde CU-011, atendida, rechazada, cancelada por
   retiro— se muestra en modo consulta con una nota.
3. FE-01 (`SOLICITUD_NO_PENDIENTE`, incluida la cancelación por retiro mientras
   la pantalla estaba abierta): se muestra el mensaje del servidor y se recarga
   la solicitud, para que su estado real sustituya al que la pantalla creía.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Aprobar con un clic, sin diálogo | Una acción que no se deshace desde la interfaz, sin paso de confirmación, es fácil de disparar por error desde un móvil |
| Motivo del rechazo en la página, fuera del diálogo | Obligaría a mostrar un campo de rechazo en toda solicitud pendiente aunque se vaya a aprobar; dentro del diálogo aparece solo cuando hace falta |

**Riesgo asumido.** El diálogo de aprobación añade un clic a una operación
frecuente. Se acepta por la irreversibilidad desde la interfaz.

---

#### DEC-125 — La bandeja de CU-013 resuelve el nombre del empleado con la ficha de cada empleado distinto, como un lujo que puede fallar

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** `Solicitud` / `SolicitudDto` (trae `empleadoId`, no el
nombre), DEC-118 (el backend de M02 está cerrado), el patrón de los nombres de
catálogo en `ficha-empleado` · **Afecta a:**
`paginas/solicitudes/bandeja-solicitudes/`,
`paginas/solicitudes/resolver-solicitud/`

**Contexto.** Una bandeja que dice «Empleado n.º 3» no sirve para decidir. El
contrato no trae el nombre.

**Decisión.** Para los `empleadoId` distintos de la bandeja se pide
`GET /api/empleados/{id}` (CU-009) una vez por empleado y se muestra
«apellidos, nombres» y el documento. Si una ficha falla, esa fila se muestra
igual con «Empleado n.º {id}». La pantalla de la solicitud hace lo mismo con uno
solo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Añadir el nombre a `SolicitudDto` en el backend | Es la solución correcta a largo plazo, pero toca un backend cerrado y probado desde una tanda de frontend — el mismo argumento de DEC-118 |
| Mostrar solo el id | Inservible para quien decide |

**Riesgo asumido.** N peticiones para N empleados distintos con pendientes. Con
pocas pendientes simultáneas es insignificante; **si la bandeja llegara a
decenas de empleados distintos, la corrección es enriquecer `SolicitudDto` en el
backend**, no optimizar el cliente.

---

#### DEC-126 — El FE-01 de CU-012 remite a «Mis solicitudes», no a una solicitud concreta

**Estado:** Aceptada · **Fecha:** 16 de septiembre de 2026 · **Construida.** ·
**Trazabilidad:** CU-012 FE-01, DEC-118 · **Afecta a:**
`paginas/mi-ficha/solicitar-actualizacion-propia/`

**Contexto.** El 409 `SOLICITUD_EN_CURSO` trae `solicitudId`, pero el empleado
no tiene ninguna pantalla que muestre una solicitud por id: `GET
/solicitudes/{id}` es de administrador, y la de CU-014 (DEC-118) todavía no
existe y además solo aplica a las vigentes.

**Decisión.** Se resaltan los campos en conflicto, se dice el estado de la
solicitud existente y se ofrece «Ver mis solicitudes» (`/mi-ficha`), donde está
en el historial.

**Consecuencia.** Cuando exista CU-014, una solicitud en conflicto **vigente**
podría enlazarse directamente a su pantalla; una **pendiente** seguirá sin
pantalla propia para el empleado.

---

### Lo que se construyó

| Pieza | Dónde | Caso de uso |
|---|---|---|
| Selector de campos + funciones puras + 10 pruebas | `compartido/selector-de-campos/` | CU-011, CU-012 |
| `conflictoDeSolicitud()`, `codigoDeError()` + 7 pruebas | `nucleo/solicitudes.ts`, `nucleo/solicitudes.spec.ts` | CU-011, CU-012 |
| Generar solicitud (`/empleados/:id/solicitud-de-actualizacion`) | `paginas/empleados/solicitar-actualizacion/` | CU-011 |
| Acción «Solicitar actualización de datos» en la ficha | `ficha-empleado.html` | CU-011 (DEC-120) |
| Iniciar solicitud propia (`/mi-ficha/solicitar`) | `paginas/mi-ficha/solicitar-actualizacion-propia/` | CU-012 |
| Botón «Solicitar actualización» en «Mis solicitudes» | `mi-ficha.html`, `mi-ficha.ts`, `mi-ficha.scss` | CU-012 (DEC-121) |
| Bandeja (`/solicitudes`) y entrada «Solicitudes» del armazón | `paginas/solicitudes/bandeja-solicitudes/`, `armazon.ts` | CU-013 (DEC-115) |
| Revisar, aprobar, rechazar (`/solicitudes/:id`) | `paginas/solicitudes/resolver-solicitud/` | CU-013 |

`ng build` sin errores ni avisos; `ng test` **35 pruebas en 3 archivos** (las 18
de `ficha-form.spec.ts` + 17 nuevas).

### Cómo se verificó, y qué NO se verificó

- **Compilación y pruebas:** en un entorno en la nube con Node 24, sobre una
  copia de `recuca-web`, porque el shell del equipo de trabajo no pudo montar la
  carpeta ese día (actualización de Windows del 8 de septiembre). Antes de
  cambiar nada se reprodujo la línea base: build limpio y 18/18.
- **Visual, sí — pero contra un backend simulado.** Chromium sin interfaz, a
  1440 y 390 px, con las respuestas de `/api/**` interceptadas y datos
  ficticios con la forma de los tipos de `nucleo/`. Se recorrieron: la ficha con
  la acción nueva; CU-011 sin campos, con conflicto y con resultado; la bandeja;
  la solicitud; el rechazo sin motivo y con motivo; «Mi ficha»; CU-012 sin
  motivo y con resultado. Sin errores de consola salvo el 409 provocado a
  propósito. El conector de Chrome no se usó.
- **NO se verificó contra el backend real.** Los contratos de
  `nucleo/solicitudes.ts` no se releyeron contra `SolicitudControlador.java` en
  esta tanda: el archivo está demasiado anidado para leerlo desde la carpeta
  conectada. La prueba de extremo a extremo con el empleado ficticio (id 3)
  sigue pendiente.

### Lo que no se construyó

- **CU-014.** Bloqueado por un dato, no por diseño: el contrato de
  `PUT /api/empleados/mi-ficha` (cuerpo, respuesta, códigos 409) no está en
  ningún documento del proyecto ni en el frontend (`Empleados` no tiene el
  método), y no se leyó el backend. No se supuso.

### Defecto detectado, no corregido

- **El armazón no fija la barra inferior ni el encabezado móvil.** A 390 px, en
  «Mi ficha» (4003 px de alto con datos de prueba), al desplazarse la barra
  inferior y el encabezado desaparecen: `.armazon` usa `min-height: 100vh` y el
  documento entero se desplaza, así que la barra queda al final del contenido.
  Se comprobó con captura de la ventana, no solo leyendo el CSS. DEC-104
  describe una barra inferior de navegación, que por su función debe estar
  siempre a mano. No se corrigió aquí porque las pantallas usan
  `window.scrollTo` y fijar el armazón cambia quién se desplaza; merece su
  propia decisión.

### Preguntas que estaban abiertas — respondidas el 21 de septiembre de 2026

Las dos se respondieron leyendo el backend, no suponiendo; la primera además se
comprobó en vivo contra el backend local (cuenta de respaldo; la petición se rechazó y no creó ninguna solicitud).

1. **¿`campos-habilitables` ofrece el correo? No, a nadie, nunca.**
   `CamposHabilitables.disponibles()` devuelve `catalogo.habilitables()`, y ese
   catálogo sale de `empleados.campo_empleado.habilitable_por_solicitud`. La carga
   inicial (`V11`) declara `correo` con `habilitable_por_solicitud = false`, y el
   comentario de la columna en `V2` lo llama «falso de forma permanente» (RF-USR-01).
   En vivo, `GET /api/solicitudes/campos-habilitables` devolvió 24 campos, sin
   `correo` ni `identidad_numero`. Y el servidor **no confía en lo que la
   interfaz ofrece**: `exigirHabilitables` rechaza un `POST /api/solicitudes` que
   pida el correo a mano con **409 `CAMPO_NO_HABILITABLE`** («Estos campos no pueden
   habilitarse por solicitud: correo…»). La pregunta suponía una regla condicionada
   a «haber iniciado sesión»; el código es **más estricto que esa lectura literal
   de CU-011 paso 2**: el correo queda excluido siempre, con o sin primer ingreso.
   No es un hueco: antes del primer ingreso el administrador lo corrige por CU-008
   (FA-01, que propaga el cambio a la cuenta de acceso), y después de él es
   inmutable (DEC-017). Si algún día se quisiera que el empleado pudiera pedir
   corregir su correo antes de entrar, sería un cambio de backend y una decisión
   nueva, no algo que la pantalla pueda resolver.
2. **Valores posibles de `accionSugerida` en el 409 `SOLICITUD_EN_CURSO`: uno solo,
   `CONSULTAR_SOLICITUD`** (`ManejadorDeErrores.solicitudEnCurso`, línea 188). El
   otro 409 con esa propiedad, `EMPLEADO_EN_EL_HISTORICO`, usa
   `REGISTRAR_REINGRESO` (línea 165); es un error distinto y `SOLICITUD_EN_CURSO` no
   lo emite. Esto se leyó del código; **no se provocó el 409 en vivo** porque
   habría dejado una solicitud vigente sobre el empleado de prueba. Con un único
   valor, la decisión de DEC-123 de conservarla sin interpretarla se sostiene: no
   hay nada que interpretar todavía.

------------------------------------------------------------------------

## Decisiones DEC-127 a DEC-131 (18 sep 2026)

*Texto copiado de `Decisiones_DEC-127_a_DEC-131.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend Angular — CU-014
(actualizar los datos propios habilitados por solicitud). **Con esto el ciclo
de solicitudes de actualización, CU-011 a CU-014, queda cerrado en el cliente.**

> **Corrección del 18 de septiembre, segunda tanda.** «Cerrado en el cliente»
> era exacto y a la vez engañoso: era cierto del código Angular y falso del
> sistema completo. `POST /aprobacion`, `POST /rechazo` (CU-013) y
> `PUT /mi-ficha` con cambios reales (CU-014) nunca se habían ejercido contra
> una base con los privilegios que `recuca_app` tiene en producción —esta tanda
> los verificó con `/api/**` interceptado, no con el servidor real—. Al
> ejercerlos de verdad, los tres fallaban con `500 permission denied for table
> solicitud_campo`: un defecto real en `SolicitudAdaptador.guardar()`, no del
> modelo de privilegios. Corregido y verificado en `Decisiones_DEC-132_a_DEC-134`
> (DEC-132). Quien lea «cerrado en el cliente» aquí debe leer también esa nota:
> el sistema completo se cerró el 18 de septiembre, en la tanda siguiente a
> esta, no en esta.

**Nota sobre la numeración y sobre dónde estaba el archivo anterior.** Esta
tanda arranca en 127 porque `Indice_de_Decisiones` registra 126 decisiones.
`Decisiones_DEC-122_a_DEC-126` **no se había perdido: estaba guardado en
`07_Construcción/recuca-app/frontend/recuca-web/Claude outputs/` en vez de en
`06_Decisiones/`**, que es donde el índice lo referencia y donde están sus ocho
hermanos. Se copió a su sitio el 18 de septiembre; la copia de «Claude outputs»
quedó como duplicado y puede borrarse.

De sus tres cuestiones abiertas, **la tercera se cierra hoy en DEC-130** —cómo
fijar la barra inferior a 390 px—. Las otras dos siguen abiertas: si
`campos-habilitables` ofrece el correo a un empleado que ya inició sesión
(CU-011 paso 2) y los valores posibles de `accionSugerida` en el 409
`SOLICITUD_EN_CURSO`.

**Tres de estas cinco decisiones corrigen defectos, no diseñan cosas nuevas.**
Dos de ellos estaban en el código desde antes de esta tanda (DEC-127, DEC-131) y
el tercero lo introdujo esta misma tanda al arreglar otra cosa (DEC-130). Los
tres comparten la forma: **compilaban, no lanzaban ningún error y no hacían lo
que el comentario de al lado decía.** Es la misma familia del incidente de
CU-007 del 14 de septiembre, y los tres se encontraron mirando la pantalla
renderizada, no leyendo el código.

---

#### DEC-127 — Las pantallas del rol empleado leen `seleccionables`, nunca `valores`

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida;
corrige un defecto de CU-010 en producción.** · **Trazabilidad:**
`CatalogoControlador.listarValores` / `.seleccionables`,
`CargoControlador.listar` / `.seleccionables`, CU-010, CU-014, RN-09 ·
**Afecta a:** `nucleo/empleados.ts`, `paginas/mi-ficha/`

**Contexto.** Se comprobó contra el código del backend, no se asumió:

| Endpoint | Rol | Incluye desactivados |
|---|---|---|
| `GET /api/empleados/catalogos/{codigo}/valores` | **Solo administrador** | Sí |
| `GET /api/empleados/catalogos/{codigo}/seleccionables` | Cualquier sesión | No |
| `GET /api/empleados/cargos` | **Solo administrador** | Sí |
| `GET /api/empleados/cargos/seleccionables` | Cualquier sesión | No |

Los dos `seleccionables` lo dicen en su propio Javadoc —«Sin restricción de
rol»—, igual que `campos-habilitables`.

**El defecto.** `mi-ficha` (CU-010) llamaba a `valoresDeCatalogo()`, que es la
vía de administrador. A un empleado le responde **403**, el
`error: () => undefined` que protege la resolución de nombres se lo tragaba, y
los nueve campos de catálogo de su propia ficha se le mostraban como `#3` en
lugar de «Soltero». Estuvo así desde que la pantalla se construyó.

*Por qué no lo detectó la verificación contra el backend real del 16 de
septiembre.* Esa verificación cubrió `GET /mi-ficha` y `GET /solicitudes/propias`
—que son los contratos que la pantalla necesitaba— y comprobó que
`GET /api/empleados` respondiera 403 al empleado. No cubrió las peticiones
**secundarias** de la pantalla, precisamente las que están escritas para fallar
en silencio. Un 403 esperado y un 403 inesperado se ven igual cuando el manejador
de error es `undefined`.

**Decisión.** `Empleados` expone `seleccionablesDeCatalogo(codigo)` y
`cargosSeleccionables()`, cacheadas por sesión, y **las pantallas del rol
empleado usan esas**. `valoresDeCatalogo()` y `cargosTodos()` se quedan para las
pantallas de administrador, que son las únicas que pueden llamarlas.

**Contrapartida asumida, y es real.** `seleccionables` no trae los valores
desactivados, y desactivar un valor no lo quita a quien lo tiene asignado
(CU-132 FA-01, RN-19). Un empleado cuyo valor ya se retiró del catálogo sigue
viendo `#id` en ese campo concreto. Es el techo de lo que su rol puede leer —no
existe endpoint abierto que incluya los desactivados— y es preferible a que los
nueve se muestren como `#id`. Abrir `/valores` al empleado sería lo contrario de
RN-09: le daría el catálogo completo del sistema para resolver un nombre suyo.

**Consecuencia.** Cualquier pantalla nueva del rol empleado que resuelva un id
de catálogo tiene que usar estos dos métodos. El Javadoc de los cuatro lo dice
en los cuatro sitios, porque el nombre no lo delata.

---

#### DEC-128 — CU-014 conserva el valor actual de un `<select>` que `seleccionables` no trae

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** DEC-127, CU-132 FA-01, RN-19, CU-014 FE-02 ·
**Afecta a:** `paginas/mi-ficha/atender-solicitud/`

**Contexto.** Cinco de los 23 campos habilitables por solicitud son `<select>`
de catálogo: estado civil, tipo de vivienda, medio de transporte, nivel Sisbén y
nivel de escolaridad. Y por DEC-127, el empleado solo puede poblarlos con
`seleccionables`, que excluye los desactivados.

**El fallo que esto evita, y que no es hipotético.** Un `<select>` de Angular
cuyo valor no figura entre sus opciones deja el control en `null`. Como el cuerpo
de `PUT /mi-ficha` lleva la **ficha entera** —el servidor calcula el
diferencial—, ese `null` viajaría, el servidor lo leería como un cambio y
respondería `CAMPO_NO_HABILITADO` (FE-02) **sobre un campo que el empleado tiene
en modo consulta y nunca tocó**. El empleado vería su actualización rechazada
por un campo que no puede ni editar, y el intento quedaría auditado como
violación de RN-02.

**Decisión.** `conservandoElValorActual(opciones, actual, crear)` añade el valor
de la ficha a las opciones cuando no está entre ellas. Al final de la lista y sin
reordenar: el orden que trae el catálogo es el suyo (`orden`), y un valor
retirado no pertenece a esa secuencia. El nombre no se puede resolver —haría
falta `/valores`— así que se muestra el identificador; en la pantalla se lee
«#42 (desactivado)».

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Enviar solo los campos habilitados | Es el cuerpo parcial que el backend rechaza por diseño: obligaría al servidor a distinguir «no lo toques» de «déjalo vacío» en cada campo ausente, la ambigüedad de `PATCH` que CU-008 ya descartó |
| Dejar que el servidor rechace y explicarlo | El mensaje hablaría de un campo que el empleado no puede editar. Un error correcto e inservible |
| Añadir una opción vacía al `<select>` | Cambia el valor guardado por «ninguno» en cuanto alguien pulsa guardar. Perder el dato callando es peor que mostrar un `#42` |

**Consecuencia.** El mismo problema existe en potencia en cualquier pantalla del
rol empleado que edite un `<select>` de catálogo. Hoy solo hay una.

---

#### DEC-129 — CU-014 presenta la ficha entera; los campos en consulta son controles deshabilitados, no marcado distinto

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida, con
pruebas.** · **Trazabilidad:** CU-014 paso 2, FE-02, RN-02, DEC-116, DEC-117 ·
**Afecta a:** `ficha-compartida/ficha-form.ts`, `estilos/_base.scss`,
`paginas/mi-ficha/atender-solicitud/`

**Contexto.** CU-014 paso 2 dice «el sistema presenta **solo** los campos
habilitados; el resto permanece en modo consulta». Y el cuerpo del endpoint lleva
la ficha completa.

**Decisión.** La pantalla reutiliza `CamposDeLaFicha` —el mismo Anexo D de CU-007
y CU-008, sin una segunda maquetación que mantener— y
`habilitarSoloLosCampos(grupo, codigos)` (en `ficha-form.ts`, junto a
`RUTA_DE_CAMPO`) **deshabilita todo y luego habilita lo permitido**.

*El orden importa y no es simetría.* Deshabilitar-todo-y-habilitar deja el
conjunto por omisión en «nada editable», que es literalmente RN-02, y un campo
nuevo del Anexo D nace en consulta. El orden inverso daría el mismo resultado hoy
y el contrario el día que `RUTA_DE_CAMPO` se quede corta.

*Por qué controles deshabilitados y no solo estilo.* Porque `getRawValue()` sí
incluye los deshabilitados: presentar el resto en consulta y enviarlo intacto son
la misma cosa vista de dos lados. Un campo marcado como «no editable» por CSS
seguiría siendo editable con el teclado, y uno omitido del formulario no viajaría
en el cuerpo. Añadido: un control deshabilitado no entra en la validación, así
que un obligatorio que el empleado no puede tocar no le bloquea el guardado —sin
eso, un dato heredado incompleto lo dejaría sin poder usar su solicitud nunca—.

*Las tres señales del campo habilitado.* Borde de marca, etiqueta en negrita y el
texto «· habilitado», las tres a la vez. Es el criterio que DEC-104 impone al
indicador de navegación activa, aplicado aquí por la misma razón: hay 35 campos
y quien no distinga el verde del gris tiene que poder ver cuál puede tocar. Las
reglas viven en `_base.scss` bajo `.ficha--por-solicitud` y se cuelgan de
`:disabled` / `:enabled`, que es donde el estado ya está: así
`campos-de-ficha.html` no gana 35 enlaces de clase para una sola pantalla, y no
hay un segundo sitio donde la habilitación pueda desincronizarse del formulario,
que es la autoridad. Viven en `_base.scss` y no en el SCSS de la pantalla por la
encapsulación de estilos de Angular: los campos los pinta un componente hijo, y
desde el padre no se alcanzan sin `::ng-deep`, que está en desuso.

**Lo que esto NO es.** No es la garantía de FE-02. El cuerpo puede construirse a
mano y el servidor lo sabe: `ActualizarDatosPropios` calcula el diferencial real,
rechaza la petición entera y audita el intento. Esto es comodidad, igual que
DEC-109 lo es para la sesión restringida.

**Consecuencia.** Un código habilitado que `RUTA_DE_CAMPO` no traduzca **se
nombra en la pantalla**, no se descarta: la guardia de exhaustividad de
DEC-116 existe para que la lista esté siempre vacía, pero si en ejecución no lo
estuviera, el empleado vería un campo habilitado que no puede tocar y nadie
sabría por qué.

---

#### DEC-130 — El armazón tiene altura definida y el desplazamiento vive en el contenido; `subirAlPrincipio()` sustituye a `window.scrollTo`

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida;
cierra el defecto abierto el 16 de septiembre.** · **Trazabilidad:** DEC-104,
DEC-115 · **Afecta a:** `compartido/armazon/armazon.scss`,
`compartido/armazon/desplazamiento.ts`, y las siete pantallas con formulario

**El defecto.** A 390 px el encabezado y la barra inferior se iban con el
desplazamiento en vez de quedar fijos, contra DEC-104. Quedó anotado el 16 de
septiembre como cuestión abierta.

**La causa no estaba en la barra.** Estaba en `.armazon { min-height: 100vh }`.
Con `min-height`, un contenido más alto que la ventana **hace crecer al
contenedor**, de modo que `.armazon__contenido` nunca desborda —su
`overflow-y: auto` no tenía nada que recortar— y lo que se desplaza es la página
entera, encabezado y barra incluidos. La barra estaba bien; el contenedor no le
daba ocasión de quedarse quieta.

**Decisión.** `height: 100vh; height: 100dvh; overflow: hidden`. Con altura
definida, el único desplazamiento es el interior del contenido, que es lo que el
diseño describe. `100dvh` después de `100vh` porque en un navegador móvil
`100vh` cuenta el área que ocupa la barra de direcciones y la barra inferior
queda por debajo del borde visible —el mismo síntoma por otra vía—; `100vh`
queda como respaldo. La barra lateral gana `overflow-y: auto` para el día que
tenga las nueve entradas de DEC-104 en lugar de dos.

**El efecto colateral, que es la mitad interesante de esta decisión.** Arreglar
esto **rompió otra cosa en el mismo movimiento**: siete pantallas llamaban a
`window.scrollTo({ top: 0 })` después de guardar, para que el aviso de resultado
o de error quedara a la vista. Con la página ya sin desplazamiento, esas
llamadas **dejaron de hacer nada**. Seguían compilando, no lanzaban ningún
error, y el usuario se quedaba mirando la mitad del formulario sin saber si su
cambio se aplicó o falló. Se vio en la captura de la confirmación de CU-014, no
leyendo el código.

Se resuelve con `subirAlPrincipio()` (`compartido/armazon/desplazamiento.ts`),
que desplaza el contenedor real y **cae a `window` como respaldo**: las tres
pantallas de acceso viven fuera del armazón a propósito (DEC-115), así que ahí no
existe `.armazon__contenido` y la página sí se desplaza. Las siete pantallas
—CU-007, CU-008, CU-017, CU-127, CU-011, CU-012, CU-013— más CU-014 la usan.

**Lo que hay que recordar de aquí.** El armazón es el dueño del desplazamiento
desde hoy. Ninguna pantalla hija debe volver a suponer que la ventana se
desplaza; el comentario de `desplazamiento.ts` explica por qué existe, para que
nadie lo «simplifique» de vuelta a `window.scrollTo`.

---

#### DEC-131 — Una pantalla con `:id` lee `paramMap`, no `snapshot`

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida en
CU-014; pendiente de revisar en las demás.** · **Trazabilidad:** DEC-117,
DEC-098 · **Afecta a:** `paginas/mi-ficha/atender-solicitud/`, y por revisar:
`ficha-empleado`, `editar-empleado`, `retirar-empleado`, `reingresar-empleado`,
`solicitar-actualizacion`, `resolver-solicitud`

**Contexto.** El router de Angular **reutiliza el componente** cuando solo cambia
el parámetro de la ruta: `/solicitudes/7` → `/solicitudes/8` no vuelve a
construirlo ni a llamar a `ngOnInit`.

**El defecto.** CU-014 leía el identificador una sola vez, del `snapshot`. Al
pasar de una solicitud a otra la pantalla se quedaba mostrando **la anterior**
—sus campos habilitados y su `solicitudId` en el envío— mientras la barra de
direcciones decía otra. Guardar habría consumido la solicitud equivocada.

Se detectó en el navegador el 18 de septiembre: tres capturas de estados que
debían ser distintos salieron **idénticas byte a byte**, que fue la señal.

*Y no es un caso rebuscado.* DEC-117 dice que un empleado puede tener varias
solicitudes vigentes a la vez mientras no compartan campo (DEC-098 prohíbe el
solapamiento, no la pluralidad). Pasar de una a otra es una transición normal:
hoy por la barra de direcciones, y desde una notificación cuando M14 exista.

**Decisión.** Suscribirse a `route.paramMap` y recargar en cada cambio,
reiniciando además el estado del envío anterior —nada de la solicitud previa
sigue en pantalla—.

**Deuda declarada, no silenciada.** Las otras seis pantallas con `:id` siguen
leyendo el `snapshot`. Hoy se llega a todas desde un listado o una ficha, así que
el componente se destruye entre una y otra y el defecto no se manifiesta. **No
se cambiaron en esta tanda para no ampliar su alcance sin verificarlas**, y
queda escrito aquí: son seis sitios, el cambio es mecánico, y el riesgo crece en
cuanto exista un enlace directo entre dos entidades del mismo tipo —una
notificación de M14, un reporte de M13—.

**Riesgo asumido.** Ninguno nuevo en CU-014. En las otras seis, el que ya
existía, ahora documentado.

**Cierre de la deuda (21 de septiembre de 2026).** Un `grep` mostró que ya solo
quedaba una pantalla con el defecto, `editar-empleado` (las otras cinco leen
`paramMap` desde `cab1de1`). Se corrigió con el mismo patrón que `ficha-empleado`:
se suscribe a `paramMap` y, al cambiar de empleado, reinicia lo que sobrevivía de
la edición anterior (la ficha cargada, los errores del servidor y el «tocado» del
formulario).

*Cómo se comprobó, y hasta dónde.* En Edge, con una **API simulada** y dos
empleados **ficticios** (101 «Alfa» y 102 «Beta», clonados de la forma de la ficha
del empleado de prueba 3), navegando dentro de la SPA de `/empleados/101/editar` a
`/empleados/102/editar` sin recargar. Con el arreglo: el formulario pasa a «Beta» y
«Guardar cambios» envía el `PUT` al 102. **Con el código anterior, la misma prueba
falla de la peor manera posible: la URL dice 102, el formulario sigue mostrando a
«Alfa» y el `PUT` va al 101**, es decir, habría guardado los datos de una persona
sobre otra. Además `/empleados/999/editar` sigue mostrando «no encontrado». Pasan
las 92 pruebas y `ng build` no da errores.

*Lo que no se comprobó.* Contra el backend real (la simulación reemplaza la API);
con un enlace real entre dos ediciones (hoy no existe ninguno: el cambio se provocó
con `history.pushState`); y el comportamiento de las otras cinco pantallas, de las
que solo se comprobó por lectura que se suscriben a `paramMap`. No hay una prueba
automatizada de este componente: el proyecto no usa `TestBed` (Vitest puro), y la
verificación es el guion de navegador descrito arriba, que no está versionado.

------------------------------------------------------------------------

## Decisiones DEC-132 a DEC-134 (18 sep 2026, segunda tanda)

*Texto copiado de `Decisiones_DEC-132_a_DEC-134.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** corrección de un defecto de
persistencia en CU-013/CU-014 hallado al ejercer el backend real, y lo que ese
hallazgo obliga a decidir sobre cómo se prueba el sistema de aquí en adelante.

El número de partida (132) se tomó de `Indice_de_Decisiones`, que registraba 131
decisiones al empezar esta tanda.

**Contexto común a las tres.** La tanda anterior (DEC-127 a DEC-131) cerró CU-011
a CU-014 «en el cliente», y lo dijo así con precisión: nunca se había ejercido
`POST /aprobacion`, `POST /rechazo` ni `PUT /mi-ficha` con cambios reales contra
un Postgres con los privilegios que el rol `recuca_app` tiene en producción. Al
hacerlo en esta tanda, las tres fallaron con `500` y el mismo mensaje:
`permission denied for table solicitud_campo`. Las tres decisiones que siguen
son, en orden, la causa exacta, lo que ese hallazgo revela sobre cómo se prueba
el sistema, y un hallazgo colateral que apareció al intentar reproducir un
tercer código de error.

---

### DEC-132 — `SolicitudAdaptador.guardar()` fija los campos de una solicitud solo al crearla; el privilegio no se toca

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida,
verificada contra Postgres real (no solo leída).** · **Trazabilidad:** RN-19,
criterio C6 (`V12__roles_privilegios_y_propiedad.sql`), DEC-098, CU-013, CU-014 ·
**Afecta a:** `recuca-arranque/persistencia/SolicitudAdaptador.java`

**Contexto.** `SolicitudHabilitacionEntidad.camposIds` es un
`@ElementCollection` sobre `empleados.solicitud_campo`. `SolicitudAdaptador.guardar()`
hacía `e.setCamposIds(identificadoresDe(solicitud.campos()))` **sin condición**,
también sobre una solicitud ya existente cuyo contenido no cambiaba —`aprobar()`,
`rechazar()` y `atender()` modifican estado, motivo y marcas de tiempo, nunca el
alcance—. Hibernate, al recibir un `Set` que reemplaza al que ya tenía cargado,
no puede saber que el contenido es idéntico: para un `@ElementCollection` sin
`@OrderColumn` la única operación que sabe hacer ante un reemplazo es borrar
todas las filas del dueño en la tabla de colección y reinsertar las del `Set`
nuevo, aunque sean las mismas.

**El efecto, verificado, no supuesto.** `recuca_app` no tiene `DELETE` en
`solicitud_campo` —ninguna tabla de registro de negocio lo tiene, es la regla
que el criterio C6 declara en `V12`—, así que ese `DELETE` fallaba con
`permission denied` y la transacción entera revertía. Con `hibernate.SQL` en
`DEBUG` se confirmó la secuencia exacta: `delete from empleados.solicitud_campo
where solicitud_habilitacion_id=?` seguido de los `insert` que nunca llegaban a
ejecutarse. Rompía `aprobar()` y `rechazar()` de CU-013 siempre —no cambian
campos, así que siempre chocaban con la comparación implícita de Hibernate— y
`CU-014` en todo guardado con cambios reales; el guardado **sin** cambios no lo
tocaba porque `ActualizarDatosPropios` retorna antes de llamar a `guardar()`
cuando el diferencial está vacío.

**Decisión.** `guardar()` asigna `camposIds` **solo cuando la solicitud es
nueva** (`solicitud.id()` vacío). Cuando ya existe, se comprueba que los
identificadores calculados coincidan exactamente con los que la entidad ya
tiene cargados —lo que, por diseño, siempre es cierto— y si no coincidieran, se
lanza `IllegalStateException` en vez de asignar la colección en silencio: una
solicitud existente no puede cambiar los campos que habilita (`campos` es
`Set<String> final` sin mutadores en el agregado, y DEC-098 depende de que el
alcance de una solicitud ya creada sea fijo), así que llegar a ese punto sería
un error de programación —alguien reabriendo el alcance de una solicitud— y no
un caso de negocio a tolerar. Es la misma disciplina que DEC-127, DEC-128 y
DEC-130 ya aplicaron esta semana: preferir que algo falle fuerte a que compile,
pase en silencio y no haga lo que el comentario de al lado promete.

**Verificado en producción-como-privilegios, con las tres vías que fallaban:**

| Vía | Antes | Después |
|---|---|---|
| CU-013 `POST /aprobacion` | 500 | 200, `VIGENTE`, `resueltaEn` presente |
| CU-013 `POST /rechazo` | 500 | 200, `RECHAZADA`, motivo conservado |
| CU-014 `PUT /mi-ficha` con cambios | 500 | 200, `ATENDIDA`, los 4 cambios reportados |

Y algo que el mensaje de error no decía y valía la pena comprobar: tras el
guardado con cambios, las filas de `solicitud_campo` de esa solicitud tienen el
**mismo `ctid` y el mismo `xmin`** que antes de guardar — cero escrituras en esa
tabla, no una escritura que ahora sí tiene permiso. La corrección no abre una
puerta nueva; cierra la que no debía estar abierta.

**Alternativas descartadas — las dos que el encargo pidió explícitamente no tomar, con el motivo verificado, no supuesto.**

| Alternativa | Por qué no |
|---|---|
| Conceder `DELETE` en `solicitud_campo` a `recuca_app` | Sería la primera tabla de **registro de negocio** con `DELETE` para el rol de aplicación. Las tres excepciones que `V12` ya concede —`seguridad.contrasena_anterior`, `compartido.aviso_vencimiento_emitido`, `seguridad.sesion`— son tablas operativas (historial de contraseñas, marcas de envío, sesiones), no el registro de una solicitud que RN-19 protege. `solicitud_campo` es exactamente el caso para el que el criterio C6 existe, no una excepción razonable a él: concederlo habría escondido este defecto en vez de revelarlo. |
| Remodelar `campos` como entidad propia con repositorio | El Javadoc de `SolicitudHabilitacionEntidad` ya lo justificó al construir la tabla: `solicitud_campo` es una tabla de colección pura —dos claves foráneas que juntas son la primaria, sin atributo propio, sin vida fuera de su solicitud—; convertirla en entidad exigiría un identificador compuesto y un repositorio para algo que nadie consulta aparte. Esa razón no tiene relación con el defecto encontrado: el defecto estaba en cuándo se asignaba la colección, no en cómo está mapeada. |

**Consecuencia.** Ningún privilegio nuevo, ninguna anotación nueva, ningún
remapeo. Un `if` en un método, y una excepción que antes no existía.

**Riesgo asumido.** Ninguno nuevo. El riesgo que sí queda —que otra parte del
backend tenga el mismo patrón (reasignar una colección `@ElementCollection` en
cada guardado, también cuando no cambia)— se cierra por otra vía: DEC-133.

---

### DEC-133 — Las 282 pruebas de integración conectan como `recuca_migracion`, no como `recuca_app`: el modelo de privilegios nunca se ejerce en la suite

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Criterio
decidido; la prueba que lo cierra queda pendiente de construir** (bloqueada por
el entorno de esta sesión, no por falta de diseño — ver «Lo que impidió
construirla ya» más abajo). · **Trazabilidad:** DEC-070 («las pruebas de
integración limpian la base al empezar»), V12, DEC-132 · **Afecta a:**
`recuca-arranque/soporte/BaseDeDatosDePruebas.java` y a todo módulo de M02 que
escriba, de aquí en adelante

**Contexto, verificado leyendo el código, no asumiendo.**
`BaseDeDatosDePruebas.configurar()` levanta el contenedor de Testcontainers con
`.withUsername("recuca_migracion")` (línea 53), y en el modo sin Docker
—`RECUCA_TEST_JDBC_URL`— `GUIA_DESDE_CERO.md` documenta el mismo rol
(`RECUCA_TEST_BD_USUARIO=recuca_migracion`). `recuca_migracion` tiene
`GRANT ALL` sobre todas las tablas del esquema (`V12`, línea 34). **Las 282
pruebas del backend, en los dos modos de ejecución, corren con un rol al que
`RN-19` y el criterio C6 no le aplican.**

**Por qué esto no es un detalle menor.** DEC-070 decidió que las pruebas de
integración usan PostgreSQL real —no H2— precisamente para ejercer las
restricciones que sostienen las reglas de negocio: `citext`,
`EXCLUDE USING gist`, índices únicos parciales. El modelo de privilegios por
rol es una restricción de la misma familia —la misma sentencia SQL que pasa
como `recuca_migracion` puede fallar como `recuca_app`— y es la única de las
que DEC-070 enumera que la suite **no** ejerce. El defecto de DEC-132 es la
prueba: compiló, pasó sus pruebas unitarias y sus 14 pruebas de integración en
`SolicitudesDeM02Test`, y aun así fallaba al primer intento real contra el rol
de producción. No es un defecto aislado — es una clase de defecto a la que la
suite entera es ciega, y este fue solo el primero en aparecer, por casualidad,
al ejercer el backend real en esta tanda.

**Decisión.** A partir de ahora, **todo módulo que se dé por cerrado en el
backend debe incluir al menos una prueba de integración que se conecte con las
credenciales de `recuca_app`** y ejerza sus caminos de escritura reales —no
solo lectura, que ya funciona igual en ambos roles—. No hace falta migrar las
282 pruebas existentes a `recuca_app`: la mayoría no dependen del rol para lo
que comprueban (una regla de dominio, una restricción de la base), y
duplicarlas todas sería coste sin beneficio proporcional. Lo que hace falta es
que **cada módulo tenga al menos una prueba que sí lo haga**, porque es la
única que puede atrapar esta clase de defecto antes de que la reciba —como
esta vez— quien ejerce el sistema real, no la suite.

**Se comprobó que el defecto de DEC-132 no tiene hermanos hoy**: hay un único
`@ElementCollection` en todo el backend (`SolicitudHabilitacionEntidad.camposIds`),
así que no hace falta un barrido. Lo que la prueba nueva puede encontrar no es
ese patrón repetido, sino otros huecos de `INSERT`/`UPDATE`/`DELETE` en rutas
de escritura que nadie ha ejercido todavía como `recuca_app` — de la misma
familia, de causa distinta.

**Lo que impidió construirla ya, y por qué se deja escrito en vez de forzarla.**
Una prueba así necesita una base de datos aislada y desechable —nunca la de
desarrollo, que tiene datos reales (DEC-anterior: «no toque el id 2»)—. Las dos
vías disponibles fallaron por el entorno de esta sesión, no por diseño:

| Vía | Por qué falló aquí |
|---|---|
| Testcontainers (la normal, la que ya usa `BaseDeDatosDePruebas`) | Docker Desktop no está corriendo en esta máquina («failed to connect to the docker API») |
| Una base `recuca_prueba` local, como documenta `GUIA_DESDE_CERO.md` §B.1 | Crearla exige `CREATE DATABASE`, que solo tiene el superusuario `postgres`; su contraseña no la tenía esta sesión, y `psql -U postgres` sin ella se queda esperando una entrada interactiva que este entorno no puede dar |

Ninguna de las dos es un obstáculo de diseño: con Docker corriendo, o con la
contraseña de `postgres` para crear `recuca_prueba` una vez, la prueba se
escribe con el mismo patrón que `BaseDeDatosDePruebas` ya tiene —un
`@DynamicPropertySource` que apunta el datasource principal a `recuca_app` y
dos, `spring.flyway.user`/`password`, explícitamente a `recuca_migracion`,
igual que ya separa `application.yml` de producción en sus líneas 36-39—.
Queda como la primera tarea de la siguiente sesión con uno de los dos
disponibles.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Migrar las 282 pruebas existentes a `recuca_app` | La mayoría prueban una regla de dominio o una restricción de la base, no un camino de escritura completo; forzarlas todas por el rol habría sido coste sin relación con lo que cada una comprueba |
| No hacer nada, confiar en que la próxima verificación manual lo encuentre | Es exactamente lo que ya pasó dos veces (CU-011 a CU-013 el 16, CU-014 el 18): el defecto vivió invisible hasta que alguien lo ejerció a mano, y a mano no es repetible ni queda en la integración continua |

**Consecuencia.** Este criterio se cita, no se repite, en cada decisión de
cierre de módulo de aquí en adelante: «cerrado, con una prueba como
`recuca_app`» pasa a ser parte de lo que «cerrado» significa para una pieza de
backend que escribe.

**Riesgo asumido.** Hasta que la primera prueba así exista, la clase de defecto
sigue siendo invisible para el resto de M02 y para los módulos que vengan. Es
el mismo riesgo que ya se materializó una vez; queda documentado para que la
siguiente sesión lo cierre con prioridad, no para normalizarlo.

---

### DEC-134 — `EMPLEADO_RETIRADO` en `ActualizarDatosPropios` es inalcanzable por la vía HTTP normal

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Hallazgo
verificado contra el servidor real, no una lectura de código.** ·
**Trazabilidad:** CU-004, RN-11, `ActualizarDatosPropios.ejecutar`,
`IniciarSolicitudDeActualizacion` (comprobación gemela) ·
**Afecta a:** ninguna línea de código — es documentación de un comportamiento
ya correcto, para que nadie lo «pruebe» de nuevo sin salida

**Contexto.** Al intentar ejercer los tres 409 de CU-014 contra el backend
real, `SOLICITUD_NO_VIGENTE` y `CAMPO_NO_HABILITADO` se reprodujeron sin
problema. `EMPLEADO_RETIRADO`, no: se retiró al empleado de prueba y se
reutilizó su token —el mismo que tenía una solicitud vigente delante— y el
servidor respondió **401**, no 409. La comprobación de
`ActualizarDatosPropios` (`if (!empleado.estaActivo()) throw
ReglaDeNegocioViolada("EMPLEADO_RETIRADO", ...)`) nunca se ejecutó.

**Por qué, verificado y no supuesto.** El retiro (CU-017, RN-11) deshabilita la
cuenta y **cierra sus sesiones de inmediato**, dentro de la misma transacción
del retiro (CU-004). El token que el empleado tenía en la mano deja de
corresponder a una sesión válida en cuanto esa transacción confirma —antes de
que la siguiente petición HTTP, la que intentaría `PUT /mi-ficha`, llegue
siquiera al filtro de sesión—. El 401 lo produce la capa de autenticación,
delante del caso de uso; `ActualizarDatosPropios` nunca ve la petición.

**Decisión.** No se cambia nada: es el comportamiento correcto, y ya existe un
precedente idéntico documentado en el propio código. El javadoc de
`IniciarSolicitudDeActualizacion` ya dice, sobre la misma comprobación en CU-012:
*«No debería llegar aquí: al retirar a alguien se deshabilita su cuenta y se
cierran sus sesiones en la misma transacción […]. La comprobación queda porque
'no debería llegar' no es lo mismo que 'no puede llegar', y el coste de
equivocarse es una solicitud sobre un vínculo terminado»*. Esta decisión
extiende esa misma constancia a `ActualizarDatosPropios`: la comprobación es
defensiva a propósito, se queda, y **queda escrito aquí para que nadie vuelva a
gastar tiempo intentando reproducirla por HTTP** creyendo que su ausencia de
cobertura es un hueco de prueba.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Quitar la comprobación, ya que es inalcanzable | El razonamiento de `IniciarSolicitudDeActualizacion` sigue aplicando letra por letra: «no debería llegar» no es «no puede llegar». Un cambio futuro en cómo se cierran las sesiones —o una carrera genuina, un token todavía válido en el instante exacto del retiro— dejaría de estar cubierto |
| Forzar la carrera con una prueba de concurrencia para ejercer la línea | Desproporcionado para una comprobación defensiva de una sola línea; el riesgo que cubre (dato inconsistente si alguna vez es alcanzable) no justifica la complejidad de fabricar la carrera en la suite |

**Consecuencia.** Ninguna en el código. Documental: si alguien lee
`ActualizarDatosPropios` y ve una rama sin cobertura de prueba de integración,
esta decisión es la respuesta a por qué, en vez de un defecto por corregir.

**Riesgo asumido.** Ninguno nuevo.

------------------------------------------------------------------------

## Decisión DEC-135 (18 sep 2026, tercera tanda)

*Texto copiado de `Decisiones_DEC-135.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierra el bloqueo que
DEC-133 dejó pendiente — construir y correr una prueba de integración
conectada como `recuca_app`.

El número de partida (135) se tomó de `Indice_de_Decisiones`, que registraba
134 decisiones al empezar esta tanda.

---

### DEC-135 — Se construyó y corrió la primera prueba de integración conectada como `recuca_app`; cierra el bloqueo de DEC-133

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida,
compilada y corrida contra PostgreSQL real (Docker, no supuesto).** ·
**Trazabilidad:** DEC-132, DEC-133, RN-19/criterio C6, `V12__roles_privilegios_y_propiedad.sql`,
`GUIA_DESDE_CERO.md §B.1` · **Afecta a:** dos archivos nuevos en
`recuca-arranque/src/test/java/co/recuca/arranque/`

**Contexto.** DEC-133 dejó escrito el criterio —todo módulo de escritura
cierra con al menos una prueba conectada como `recuca_app`— pero no pudo
construir la prueba: Docker Desktop no corría en esa sesión. En esta tanda
Docker se arrancó, se verificó con `docker info`, y se construyó la prueba
tal como DEC-133 ya la había diseñado por escrito.

**Decisión — el mecanismo.**

1. **`BaseDeDatosDePruebasComoAplicacion`** (nueva, hermana de
   `BaseDeDatosDePruebas`, con su propio contenedor Testcontainers
   independiente): antes de que Flyway corra, crea el rol `recuca_app` con
   `LOGIN` y contraseña por una conexión JDBC directa al superusuario del
   contenedor — exactamente el paso que `GUIA_DESDE_CERO.md §B.1` documenta
   para producción. Así `V12`, que solo crea el rol si falta, se limita a
   otorgarle privilegios sin tocar la credencial. `spring.flyway.user`/
   `password` quedan explícitamente en el superusuario del contenedor;
   `spring.datasource.username`/`password` —lo que usan JPA, JdbcTemplate e
   Hikari— quedan en `recuca_app`. `@DynamicPropertySource` tiene la mayor
   precedencia de propiedades, así que estas dos claves ganan sobre
   `application-prueba.yml`, que por omisión hace que Flyway use el mismo
   usuario que el datasource.
2. **`SolicitudesComoAplicacionTest`**: repite, bajo `recuca_app` real, las
   tres vías que fallaban en DEC-132 —aprobar, rechazar, atender con
   cambios— y en las tres comprueba, además de que la operación no lance,
   que las filas de `solicitud_campo` conservan su `ctid`: la misma
   verificación de identidad de fila que se hizo a mano el 18 de septiembre
   contra el backend real, aquí automatizada y repetible.

**Un hallazgo al construirla, corregido en el mismo acto.** La primera
versión de `BaseDeDatosDePruebasComoAplicacion` limpiaba entre pruebas con el
`JdbcTemplate` inyectado —el que ya va conectado como `recuca_app`— y falló
de inmediato: `permission denied for table registro_auditoria`. Es RN-19/C6
funcionando correctamente, no un defecto: `recuca_app` no puede borrar la
bitácora, ni siquiera para limpiar entre pruebas. La limpieza se movió a una
conexión JDBC aparte, con el superusuario del contenedor — la misma
distinción de identidades que ya separa Flyway del datasource de la
aplicación, aplicada también a la higiene de la prueba.

**Verificado, no supuesto.**

| Prueba | Resultado |
|---|---|
| `SolicitudesComoAplicacionTest` (3 pruebas: aprobar, rechazar, atender con cambios) | 3/3, sin fallos, conectada como `recuca_app` |
| Suite completa del backend tras el cambio | 213 pruebas, 0 fallos, 0 errores (incluye `ReglasDeArquitecturaTest`, que no reportó ninguna violación con las clases nuevas) |

El número de pruebas de la suite (213) no coincide con el «282» citado en
sesiones anteriores; no se investigó la diferencia porque no es objeto de
esta tanda — puede ser un conteo de otro momento del proyecto o incluir
categorías distintas. Se deja anotado en vez de repetir la cifra antigua sin
haberla verificado aquí.

**Alcance deliberadamente no cubierto.** `BaseDeDatosDePruebasComoAplicacion`
no tiene el escape `RECUCA_TEST_JDBC_URL` que `BaseDeDatosDePruebas` sí
tiene para CI sin Docker: ese camino exigiría una base externa ya
aprovisionada con `recuca_app` con una credencial conocida, y no se verificó.
Se omite en vez de afirmar un soporte no probado.

Esta primera prueba cubre M02 (solicitudes de actualización). El criterio de
DEC-133 —cada módulo de escritura, no solo M02— sigue abierto para los
módulos que se construyan de aquí en adelante; esta decisión cierra el
bloqueo de *cómo* construirla, no la obligación de repetirla en cada módulo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Reutilizar el contenedor estático de `BaseDeDatosDePruebas` (compartir el mismo Postgres, solo cambiando credenciales) | Ese contenedor es un campo estático `private` de la clase hermana, compartido entre TODAS sus subclases en el mismo proceso; acoplar esta prueba a su ciclo de vida haría que el orden en que JUnit decida ejecutar las clases importara, justo el defecto que `BaseDeDatosDePruebas` ya documenta haber resuelto para sí misma. Un contenedor propio cuesta unos segundos más de arranque y evita ese acoplamiento. |
| Limpiar entre pruebas con `recuca_app` en vez de con el superusuario | Es literalmente imposible: `recuca_app` no tiene `DELETE` en la bitácora ni en las tablas de solicitud — es la restricción que la prueba existe para ejercer, no algo que deba rodearse. |

**Consecuencia.** Dos archivos nuevos de prueba; ningún cambio en código de
producción. La próxima vez que un `@ElementCollection` (o cualquier ruta de
escritura nueva) se reasigne sin necesidad, esta prueba —no una verificación
manual— es la que lo atrapa.

**Riesgo asumido.** El criterio de DEC-133 sigue dependiendo de que cada
módulo futuro efectivamente añada su propia prueba `recuca_app`; esta
decisión da el patrón y la prueba de que funciona, no una garantía de que se
repita sin que alguien lo revise en cada cierre de módulo.

------------------------------------------------------------------------

## Decisiones DEC-136 a DEC-140 (21 sep 2026)

*Texto copiado de `Decisiones_DEC-136_a_DEC-140.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de CU-015
(historial de auditoría de un empleado), con un ajuste del backend y su primera
prueba HTTP conectada como `recuca_app`.

El número de partida (136) se tomó de `Indice_de_Decisiones`, que registraba 135
decisiones al empezar esta tanda.

**Cómo se tomaron.** Antes de escribir la pantalla se leyó el endpoint en el
backend (lección de DEC-065) y se reportaron ocho ambigüedades. Sofía decidió
explícitamente el 21 de septiembre: catálogos con su nombre actual (1.b), actor
por rol y origen (2.a), autorización para verificar los datos reales (3),
corregir el backend en el rango de fechas (4.b), filtro por tipo de cambio y
marca de vínculo tal como se propusieron (5 y 6), el tamaño de página a criterio
del equipo (7) y una prueba HTTP como `recuca_app` (8). Estas cinco decisiones
registran esas respuestas y lo que se hizo con ellas.

**Dónde se verificó, dicho con precisión.** La sesión de trabajo corrió en un
entorno aislado, no en el equipo de Sofía. Todo lo que sigue se ejecutó ahí,
**contra PostgreSQL 18 real** (contenedor), con los roles `recuca_migracion` y
`recuca_app` creados como en `GUIA_DESDE_CERO.md §B.1`, la semilla de
administrador **en su versión de plantilla del repositorio** (sin datos
personales) y un empleado de prueba creado por la API. **No se ejecutó contra la
base de datos local de Sofía** ni contra el empleado de prueba id 3 de esa base.

**Actualización del 21 de septiembre (sesión en el equipo de Sofía).** Se
reejecutaron las suites sobre `5991ad6` más estos cambios: **backend 293/293**
(4 · 26 · 67 · 196), **frontend 67/67** y `ng build` sin errores. Se reinició el
backend local con `arrancar_backend.ps1` —el que corría se había iniciado antes
de los cambios de DEC-136— y se comprobó que arranca contra la base local con
Flyway sin errores y que el endpoint exige autenticación (401 sin token).
Después **Sofía revisó la pantalla a mano en su navegador contra su base local,
como administrador**, y la dio por buena: escritorio y 390 px, el rango de
fechas y el aviso de rango invertido (la fecha inicial debe ir antes que la
final).

**Comprobación por API contra la base local (21 sep, más tarde).** Con la
cuenta de respaldo (administrador, sesión plena) que Sofía autorizó usar,
Claude ejecutó peticiones autenticadas a `GET /api/empleados/3/historial` sobre
el backend local, con el empleado de prueba id 3 y nada más. Resultado: 200 con
`total` 44 y las 16 claves de asiento que declara `nucleo/historial.ts`;
`valorAnterior`/`valorNuevo` llegan como texto; **solo «desde» 200, solo
«hasta» 200, de 2020 a 2030 (más de un año) 200**; rango invertido **409
`RANGO_DE_FECHAS_INVALIDO`**; id inexistente **404** («El empleado no
existe»); paginación con `tamanoPagina=1` devuelve filas distintas en las
páginas 0 y 1; filtro por `accion` (`SESION_INICIADA`) 200 con 13 filas. Las 15
acciones que aparecieron están todas en `GRUPOS_DE_ACCIONES`, y las 29 claves
de los valores tienen etiqueta (las 10 de la ficha, verificadas con una
búsqueda textual en `ETIQUETAS_CAMPO_EMPLEADO`, que es aproximada).

**Lo que sigue sin comprobar:** la paginación de **más de 100** filas (el
empleado 3 tiene 44; solo se comprobó que la paginación funciona con páginas de
1), y el **mensaje que muestra la pantalla** ante un id inexistente (por API se
vio el 404, no el texto de la interfaz). Cada consulta dejó un asiento
`BITACORA_CONSULTADA`, como está previsto (DEC-068).

**Un hallazgo de esa revisión, ya resuelto (ver DEC-141).** Sofía probó un
rango de más de un año y el servidor respondió `409` «El rango no puede superar
un año». El código de DEC-136 no lo produce con filtro por empleado
(`ConsultarBitacora.exigirVentanaAcotada`), y la prueba HTTP lo confirmaba en
verde: el backend en marcha cargaba `recuca-seguridad` desde un jar del 10 de
septiembre, anterior a DEC-136. Se instalaron los módulos, se reinició el
backend y Sofía repitió la prueba: **más de un año cargó sin error**.

---

### DEC-136 — Con el filtro por empleado, el rango de fechas puede ir incompleto o superar el año

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y
verificada por HTTP contra PostgreSQL real, conectada como `recuca_app`.** ·
**Trazabilidad:** CU-015 paso 4 y FA-01, CU-005 FE-02, DEC-100 ·
**Afecta a:** `recuca-seguridad/…/casodeuso/ConsultarBitacora.java`,
`EmpleadoControlador.historial` (solo Javadoc)

**Contexto.** DEC-100 dispuso que, cuando la consulta de la bitácora nombra a un
empleado, el rango deja de ser obligatorio: el volumen lo acota la persona
—índice `ix_auditoria_empleado`—, no el rango. Pero `exigirVentanaAcotada()` solo
liberaba el caso «ninguna de las dos fechas». Al leer el endpoint para CU-015 se
vio que:

- con **una sola** fecha, la consulta respondía 409 `RANGO_DE_FECHAS_OBLIGATORIO`;
- con las dos separadas **más de un año**, 409 `RANGO_DE_FECHAS_DEMASIADO_AMPLIO`.

Las dos respuestas contradicen el argumento de DEC-100: pedir «desde el
reingreso» o «los dos últimos años» de una persona es un **subconjunto** del
historial completo, que ya se permitía. Y el paso 4 de CU-015 («filtra por rango
de fechas») no exige ninguna de las dos restricciones.

**Decisión.** En `ConsultarBitacora`, si el filtro trae `empleadoId`, se acepta
cualquier combinación de `desde` y `hasta` —ninguna, una o las dos, de cualquier
longitud—. **Solo se sigue validando el orden**: un `hasta` anterior a `desde`
responde 409 `RANGO_DE_FECHAS_INVALIDO`, porque un rango invertido no es un
recorte sino un error de quien consulta. Sin filtro por empleado (CU-005
general) **nada cambia**: el rango sigue siendo obligatorio y con tope de un año.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Que la interfaz exija las dos fechas o ninguna (opción 4.a) | Dejaba en el backend una regla que contradice a DEC-100, y trasladaba al cliente la obligación de no pedir algo razonable. Descartada por decisión de Sofía (4.b) |
| Que la interfaz rellene la fecha que falta (p. ej. `hasta` = hoy) | Oculta la regla en vez de corregirla, y sigue chocando con el tope de un año |
| Quitar también el tope de un año a CU-005 general | Fuera de alcance, y ahí el tope sí protege: una consulta sin persona recorre toda la tabla |

**Consecuencias.** El historial de una persona se puede recortar libremente. La
validación de orden, que antes solo existía en la rama general, ahora es un
método único (`exigirOrden`) que usan las dos ramas.

**Verificación.** `HistorialComoAplicacionTest` (DEC-140): solo `desde` → 200;
solo `hasta` → 200; tramo 2020–2030 → 200; rango invertido → 409
`RANGO_DE_FECHAS_INVALIDO`. Las pruebas previas de CU-005 general
(`CicloDeVidaDeCuentaTest`, `HistorialYPerfilDeM02Test`) siguen en verde.

**Riesgo asumido.** Un tramo muy largo de una persona con muchísimos asientos
(p. ej. miles de inicios de sesión) devuelve muchas páginas. Lo acota la
paginación (tope de 200 por página en `Filtro`), no el rango.

---

### DEC-137 — En el historial, los id de cargo y de catálogo se muestran con su nombre actual, y así se advierte

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
verificada visualmente en el entorno de la sesión.** · **Trazabilidad:** CU-015
paso 3, RN-19, DEC-085 · **Afecta a:** `nucleo/historial.ts` (`valorLegible`,
`CATALOGO_DE_CLAVE`), `paginas/empleados/historial-empleado/`

**Contexto.** La bitácora guarda los campos de catálogo como su **identificador**:
una edición de cargo y turno queda como `{"cargo_id": "2", "turno_elemento_id": "55"}`.
Mostrarlos crudos («Cargo: 2 → 1») cumple la letra del paso 3 pero no sirve para
responder «quién cambió qué». La confirmación de CU-008 ya los muestra crudos;
es un precedente, no una decisión.

**Decisión.** Se traducen con los catálogos **tal como están hoy**
(`GET /cargos` y `GET /catalogos/{codigo}/valores`, los dos con activos e
inactivos, cacheados por sesión en `Empleados`). Solo se piden los catálogos que
los asientos en pantalla referencian. Mientras cargan se muestra «…»; un id que
ya no existe se muestra `#id`. Cuando la página contiene algún valor traducido,
una nota al pie advierte que es el **nombre actual** y que el registro guarda el
identificador, que no cambia.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Mostrar el id crudo (1.a) | Ilegible para quien audita |
| Guardar el nombre en el asiento al escribirlo (1.c) | Cambia la escritura de la auditoría en varios casos de uso y **no arregla los asientos ya existentes**; queda como mejora posible si algún día un renombre de catálogo resulta ser un caso real |

**Consecuencias.** Si un cargo o un valor de catálogo se renombra, el historial
muestra el nombre nuevo también para los cambios anteriores al renombre. La nota
al pie lo dice. El asiento de la modificación del catálogo (`CARGO_MODIFICADO`,
`TURNO_MODIFICADO`…) conserva el nombre anterior, pero no aparece en el
historial del empleado porque no lleva `empleado_id`.

**Riesgo asumido.** El descrito: un nombre actual puede no ser el de entonces.
Aceptado por Sofía con la advertencia visible.

---

### DEC-138 — «Usuario que ejecutó» se muestra por rol, cuenta de respaldo y origen del cambio, sin nombre

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida, con
pruebas unitarias sobre asientos reales.** · **Trazabilidad:** CU-015 paso 3,
RN-06, CU-014 criterio 3 · **Afecta a:** `nucleo/historial.ts` (`actorDe`)

**Contexto.** Cada asiento trae `cuentaAccesoId`, `rolActor`,
`conCuentaRespaldo` y `origenCambio`, **pero no el nombre** de quien actuó. No
existe en el frontend ninguna consulta de cuentas por id (CU-003/CU-130 no
tienen pantalla).

**Decisión.** La etiqueta se deriva de esos cuatro datos:

| Datos del asiento | Se muestra |
|---|---|
| `conCuentaRespaldo = true` | Administrador (cuenta de respaldo) |
| rol `ADMINISTRADOR`, origen `SISTEMA` | Sistema, por una acción del administrador |
| rol `ADMINISTRADOR` | Administrador |
| rol `EMPLEADO`, origen `EMPLEADO_BAJO_SOLICITUD` | El empleado, bajo solicitud |
| rol `EMPLEADO` | El empleado |
| sin rol | Sistema |

Por RN-06 hay un administrador, una cuenta de respaldo y una cuenta por
empleado, así que en el historial de una persona la etiqueta identifica a quién
actuó sin ambigüedad.

**Hallazgo que motivó la segunda fila.** Con datos reales se vio que el retiro
escribe `CUENTA_DESHABILITADA` con rol `ADMINISTRADOR`, origen `SISTEMA` y
`cuentaAccesoId` nulo: es la cascada automática de CU-004, no un acto manual.
Llamarlo «Administrador» a secas le atribuiría algo que no hizo a mano.

**Alternativa descartada.** Añadir el nombre de la cuenta en el backend (2.b):
cambia la consulta compartida con CU-005 y su contrato, para un dato que RN-06
ya vuelve innecesario. Descartada por decisión de Sofía.

**Riesgo asumido.** Si RN-06 cambiara algún día (varios administradores), esta
etiqueta dejaría de identificar a la persona. Entonces sí haría falta el nombre,
y habría que revisar esta decisión.

---

### DEC-139 — Presentación del historial: una lista por asiento, filtros al pulsar «Aplicar» y páginas de 100

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
verificada visualmente a 1366 px y a 390 px en el entorno aislado, y
revisada a mano por Sofía en su navegador contra su base local el 21 de
septiembre (escritorio y 390 px, sin defectos; ver el detalle de lo que sí y
lo que no cubrió en la actualización del contexto común).** ·
**Trazabilidad:** CU-015 pasos 3 y 4, FA-01, DEC-068, DEC-104, DEC-131 ·
**Afecta a:** `paginas/empleados/historial-empleado/`, `app.routes.ts`,
`ficha-empleado.html`

**Contexto.** Al leer datos reales (ver DEC-140) aparecieron tres cosas que la
especificación no anticipa: 1) las claves de `valorAnterior`/`valorNuevo`
dependen de la acción, y `jsonb` las **reordena** (por longitud); 2) el historial
de una persona trae también **los asientos de su cuenta y de su acceso** —inicios
de sesión, cambio de contraseña, accesos rechazados—, porque se escriben con su
`empleado_id`; 3) **cada consulta deja un asiento** `BITACORA_CONSULTADA`.

**Decisión.**

1. **Entrada** (paso 1): botón «Historial de cambios» en la ficha, **también en
   la de un retirado** (criterio 2: los cambios de periodos anteriores siguen
   consultables). Ruta `empleados/:id/historial`, solo administrador; lee el
   `:id` con `paramMap` (DEC-131).
2. **Un elemento por asiento**, no una tabla: la acción, la fecha y hora, quién
   (DEC-138), el motivo que escribió el servidor y la lista de cambios con el
   mismo patrón `.cambios` de la confirmación de CU-008. Una tabla ancha con un
   número variable de filas por asiento no cabe a 390 px (DEC-104).
3. **Todas las claves registradas se muestran.** Con etiqueta legible cuando
   existe —la de `ETIQUETAS_CAMPO_EMPLEADO` para los campos de la ficha y una
   tabla propia para las del alta, el retiro, el reingreso y las solicitudes—, y
   con el código tal cual cuando no, para que nada registrado se oculte. Se
   **ordenan para leerlas** (identidad, estado, vínculo, campos del Anexo D en
   su orden, datos de la operación), no en el orden de `jsonb`. Una clave que no
   estaba en el «antes» se muestra sin flecha: «— → 2» sugeriría un valor vacío
   registrado que no existió. El dato de salud enmascarado (DEC-085) se muestra
   como «valor no mostrado (dato de salud)».
4. **Marca de vínculo** (FA-01): «Vínculo n.º N» (y «· vigente» en el actual), a
   partir de `periodoVigente` y `periodosCerrados` de la ficha; «De la persona»
   para los asientos sin `periodoLaboralId`.
5. **Filtros** (paso 4): desde, hasta y tipo de cambio (un literal, agrupado en
   ficha y vínculo, solicitudes, cuenta de acceso y acceso al sistema). **Se
   aplican al pulsar «Aplicar», no al teclear**, a diferencia del listado de
   CU-016: aquí cada consulta queda auditada (DEC-068) y una por pulsación
   llenaría la bitácora de ruido. Las fechas se interpretan en la hora local; el
   `hasta` que se envía es el inicio del día siguiente, porque el backend lo
   trata como exclusivo. Un rango invertido se rechaza en el cliente sin
   gastar una consulta.
6. **Páginas de 100** (decisión 7, delegada al equipo). Mismo motivo que el
   punto 5: con 50, leer un historial largo deja el doble de asientos de
   consulta; 100 elementos se leen sin problema y el backend admite hasta 200.
7. **Sin resultados** (CU-005 FE-01): si hay filtros, se sugiere ampliarlos; si
   no, se dice que la persona no tiene registros.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Ocultar por omisión los asientos de acceso (inicios de sesión) | Sería un filtro inventado que la especificación no pide, y ocultaría parte de la auditoría. El filtro por tipo de cambio ya permite aislarlos o excluirlos de la vista |
| Agrupar los asientos por vínculo | El orden es cronológico descendente y los asientos de la persona (sin vínculo) quedarían fuera de cualquier grupo |
| Filtrar al teclear, como CU-016 | Ruido en la bitácora, ver punto 5 |

**Consecuencias.** En el historial de un administrador —que también es un
empleado con ficha— predominan sus propios inicios de sesión. Es exacto, y el
filtro permite quitarlos de la vista.

**Riesgo asumido.** Una clave nueva que un caso de uso futuro escriba aparecerá
con su código crudo hasta que se le añada etiqueta. Es visible, no silencioso.

---

### DEC-140 — CU-015 cierra con una prueba HTTP conectada como `recuca_app`, que además fija el contrato JSON

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y en
verde (8/8).** · **Trazabilidad:** DEC-133, DEC-135, DEC-065, DEC-068 ·
**Afecta a:** `recuca-arranque/src/test/.../integracion/HistorialComoAplicacionTest.java`

**Contexto.** CU-015 es «de lectura», pero **cada consulta escribe**: el asiento
`BITACORA_CONSULTADA`. Esa inserción corre con los privilegios de `recuca_app`.
Hasta ahora `HistorialYPerfilDeM02Test` invocaba el caso de uso directamente y
como `recuca_migracion`; **ninguna prueba pasaba por la ruta HTTP** del historial,
así que tampoco había nada que fijara la forma del JSON que la pantalla consume.

**Decisión.** Una clase nueva que extiende `BaseDeDatosDePruebasComoAplicacion`,
con servidor en puerto aleatorio y peticiones HTTP reales. El escenario recorre
alta, edición del administrador, solicitud del administrador atendida por el
empleado (CU-011 → CU-014), retiro y reingreso. Comprueba:

1. 200 y la forma exacta de `Pagina` (`asientos`, `total`, `pagina`,
   `tamanoPagina`) y de cada asiento (16 propiedades); `ocurridoEn` es texto
   ISO-8601; `valorAnterior`/`valorNuevo` son **texto** con JSON dentro.
2. Orden descendente, dos vínculos distintos (FA-01), los dos orígenes de
   edición (CU-014 criterio 3) y que ningún asiento es de otra persona.
3. La consulta inserta su `BITACORA_CONSULTADA` **como `recuca_app`**.
4. Las cuatro reglas de rango de DEC-136.
5. 404 para un empleado inexistente y 403 para un empleado.

La prueba **imprime la respuesta real** en su informe; de ahí salen, copiados tal
cual, los asientos de `nucleo/historial.spec.ts`.

**Hallazgos de la respuesta real** (que la pantalla ya contempla, DEC-139):

- `jsonb` reordena las claves.
- Aparecen `CUENTA_CREADA`, `CUENTA_DESHABILITADA` y `CUENTA_REHABILITADA`
  (sin valores, sin vínculo). Por lectura del código, también
  `SESION_INICIADA`, `AUTENTICACION_FALLIDA`, `CONTRASENA_MODIFICADA`,
  `RECUPERACION_*`, `CONTRASENA_RESTABLECIDA`, `CREDENCIAL_INICIAL_REEMITIDA` e
  `IDENTIFICADOR_CORREGIDO` llevan el `empleado_id` de la cuenta; y
  `ACCESO_NO_AUTORIZADO_RECHAZADO` lleva el de **quien intentó** el acceso, no el
  del recurso pedido. De estos, `SESION_INICIADA`, `CONTRASENA_MODIFICADA` y
  `ACCESO_NO_AUTORIZADO_RECHAZADO` se vieron también por HTTP en el entorno de
  la sesión, con un empleado de prueba creado por la API; los demás, solo por
  lectura del código.
- `CUENTA_DESHABILITADA` por retiro: rol `ADMINISTRADOR`, origen `SISTEMA`,
  `cuentaAccesoId` nulo (ver DEC-138).

**Alternativa descartada.** Ampliar `HistorialYPerfilDeM02Test`: corre como
`recuca_migracion` y sin HTTP, que son justo las dos cosas que había que cubrir.

**Consecuencias.** El criterio de DEC-133 queda cumplido para la única escritura
que CU-015 hace. La suite del backend pasa de 285 a 293 pruebas.

**Sobre el recuento de pruebas.** DEC-135 anotó «213» y dejó sin investigar la
diferencia con el «282» de sesiones anteriores. Se midió el 21 de septiembre
sobre `5991ad6`, sin cambios: **285** (núcleo compartido 4 · M01 26 · M02 67 ·
arranque 188), es decir, las 282 de antes más las 3 de DEC-135. El «213» no
coincide con ningún módulo ni con ninguna suma de módulos; lo más probable es que
fuera una lectura parcial de la salida de Maven. Se deja corregido aquí, no en
DEC-135, que no se reescribe.

**Riesgo asumido.** Ninguno nuevo.

------------------------------------------------------------------------

## Decisión DEC-141 (21 sep 2026)

*Texto copiado de `Decisiones_DEC-141.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** hallazgo de la revisión manual
de CU-015 contra la base local.

El número (141) se tomó de `Indice_de_Decisiones`, que registraba 140 decisiones.

---

### DEC-141 — El backend arrancado con `spring-boot:run -pl backend/recuca-arranque` carga los módulos hermanos desde `~/.m2`, no desde el código editado; el guion de arranque los instala antes

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y
verificada.** · **Trazabilidad:** DEC-136, DEC-140, `arrancar_backend.ps1`,
`GUIA_DESDE_CERO.md` · **Afecta a:** `puesta_en_marcha/arrancar_backend.ps1`

**Contexto — el hallazgo.** Al revisar CU-015 a mano contra la base local, Sofía
probó un rango de fechas de más de un año en el historial de un empleado y el
servidor respondió `409`: «El rango no puede superar un año. Consulte por
tramos.» DEC-136 había eliminado ese tope para la consulta con filtro por
empleado, y `HistorialComoAplicacionTest.elTramoPuedeSuperarElAno` (2020 a
2030, por HTTP, como `recuca_app`) pasaba en verde en la suite de 293 pruebas.

**Causa, verificada leyendo el classpath del proceso y los jar, no supuesta.**
`arrancar_backend.ps1` ejecutaba `mvnw -pl backend/recuca-arranque
spring-boot:run`, **sin `-am`**. Con `-pl` solo se compila el módulo
`recuca-arranque`; sus dependencias —`recuca-compartido`, `recuca-seguridad`,
`recuca-empleados`— se resuelven desde el repositorio Maven local. El
argfile del proceso en marcha lo mostraba: `recuca-arranque/target/classes`
(fresco) y los tres jar de `~/.m2/repository/co/recuca/...` con fecha del **10
de septiembre**. `ConsultarBitacora` vive en `recuca-seguridad`, así que el
backend corría la versión anterior a DEC-136. La suite no lo veía porque
`mvnw test` compila y prueba en el reactor, con el código actual.

Un reinicio del backend no lo arreglaba —se comprobó: se reinició a las 09:14 y
el jar seguía siendo el viejo—. Lo que lo arregla es instalar los módulos
(`install`) antes de arrancar.

**Alcance del daño, medido y no supuesto.** Se comparó la fecha de cada fuente de
los tres módulos con la de su jar: el único fuente posterior era
`ConsultarBitacora.java` (21 sep, 09:06); los jar de `recuca-empleados` y
`recuca-compartido` eran idénticos al código actual (`cmp` de clases
compiladas). Es decir: **las verificaciones contra el backend real de las
sesiones anteriores no se vieron afectadas**; lo afectado fue solo la regla de
rango del historial de CU-015 en la revisión del 21 de septiembre.

**Decisión.** `arrancar_backend.ps1` ejecuta `mvnw -q -pl backend/recuca-arranque
-am install -DskipTests` antes de `spring-boot:run` y no arranca si eso
falla. Cuesta unos 20 segundos por arranque a cambio de que el backend en marcha
sea siempre el código que hay en el disco.

**Verificado.** Tras `install`, el jar de `recuca-seguridad` en `~/.m2` es
idéntico a `target/classes` (`cmp`); se reinició el backend y Sofía repitió la
prueba con más de un año: **cargó sin error**.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Añadir `-am` a `spring-boot:run` | `spring-boot:run` se ejecutaría también en `compartido`, `seguridad` y `empleados`, que no tienen clase principal y fallarían |
| Avisar en la guía «acuérdese de hacer `install`» | Es exactamente el paso que se olvidó; depender de la memoria de quien arranca es el defecto, no la solución |
| Que la suite arranque el backend real | Desproporcionado: la suite ya prueba el código actual; lo que falló fue el arranque manual, no las pruebas |

**Consecuencia.** Quien arranque el backend con otro comando que no sea el guion
(`mvnw spring-boot:run -pl ...` a mano) vuelve a exponerse a esto. `LEEME.md` y
`GUIA_DESDE_CERO.md` lo advierten.

**Riesgo asumido.** El paso de `install` reescribe los jar de `~/.m2` de la
máquina de desarrollo; es lo esperado en un `SNAPSHOT` local y no toca nada
fuera de él.

**Lo que NO se investigó.** Si la revisión manual del 21 de septiembre vio otras
diferencias entre la pantalla y el backend por el mismo motivo: por lo medido
arriba no hay otro fuente afectado, pero la comprobación fue de fechas y de
contenido de los jar, no una repetición de la revisión completa.

------------------------------------------------------------------------

## Decisiones DEC-142 a DEC-143 (21 sep 2026)

*Texto copiado de `Decisiones_DEC-142_a_DEC-143.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de CU-019 (descarga
del perfil sociodemográfico en Excel).

El número de partida (142) se tomó de `Indice_de_Decisiones`, que registraba 141
decisiones. Antes de escribir código se leyeron el endpoint, su caso de uso, la
especificación de CU-019, la captura 05 y el prototipo HTML del diseño, y se
reportaron cuatro ambigüedades; Sofía las decidió el 21 de septiembre, las cuatro
como se recomendó.

---

### DEC-142 — El diálogo de descarga propone «solo activos», muestra el conteo de cada alcance y envía los filtros del listado con los nombres que el servidor espera

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
verificada en parte — ver «Qué se comprobó y qué no».** ·
**Trazabilidad:** CU-019 (pasos 2 a 6, FA-01, FE-01), RF-EMP-09, RN-04, RN-07,
Ley 1581 de 2012, DEC-091, DEC-114, captura 05 del diseño ·
**Afecta a:** `listado-empleados/descargar-perfil.*` (nuevo), `listado-empleados.*`,
`nucleo/empleados.ts`, `nucleo/descargas.ts` (nuevo), `dialogo-confirmacion.*`

**Contexto.** El diseño se contradecía: la captura de Figma trae un selector
«Alcance del archivo: Solo empleados activos (248)» y el prototipo HTML, un
interruptor «Incluir también a los empleados retirados». Además el endpoint recibe
los filtros del listado **con otros nombres** (`cargo` y `turno`, no `cargoId` y
`turnoId`) y el token vive solo en memoria (DEC-108), de modo que un enlace directo
al endpoint no llevaría la sesión.

**Decisión.**

1. **Se sigue la captura de Figma**: un selector con dos opciones, cada una con su
   conteo («Solo empleados activos (N)», «Incluir empleados retirados (M)»). El
   conteo cumple el paso 2 de la especificación —el sistema propone y muestra el
   alcance— y son dos búsquedas de una fila (`buscar` con `tamano=1`); el listado no
   se audita (DEC-091), así que no ensucian la bitácora.
2. **El diálogo siempre arranca en «solo activos»**, aunque el listado esté
   mostrando retirados. El criterio de aceptación 3 dice que el alcance por defecto
   los excluye y el archivo lleva datos sensibles (etnia, discapacidad, salud):
   incluir a los retirados es un acto explícito de quien descarga.
3. **Los filtros vigentes del listado (búsqueda, cargo, área, turno, tipo de
   contrato) viajan a la exportación** con los nombres del servidor (`cargo`,
   `turno`). Enviar los del listado no daría error: el servidor los ignora y exporta
   a todos, con un archivo mayor que el que el administrador vio. Una función
   (`parametrosDePerfil`) y sus pruebas fijan los nombres; otra
   (`criteriosDeExportacion`) da al listado y a la exportación la misma limpieza de
   filtros para que no puedan discrepar.
4. **El archivo se pide con `HttpClient`** (que lleva `Authorization`) como `Blob` y
   se entrega al navegador con un enlace temporal; el nombre es el que el servidor
   puso en `Content-Disposition` (fecha y, si aplica, `-con-historico`), y se
   descarta si trae separadores de ruta.
5. **Con alcance vacío, «Descargar» se deshabilita** y el diálogo explica por qué;
   el servidor sigue siendo quien decide (FE-01, 409) y su mensaje se muestra si aun
   así llega.
6. **`DialogoConfirmacion` gana `confirmarDeshabilitado`**: deshabilita solo
   «Confirmar» sin bloquear «Cancelar», que con `deshabilitado` se bloqueaban juntos
   y habrían dejado al usuario sin salida mientras se calcula el alcance. Es aditivo:
   los usos existentes no cambian.

**Qué se comprobó y qué no (21 sep).**

| Comprobación | Resultado |
|---|---|
| `ng build` y `ng test` | Sin errores ni avisos; **92 pruebas** (67 previas + 25 nuevas: nombre del archivo, parámetros de la exportación, limpieza de filtros, lectura de errores binarios, etiquetas de alcance) |
| **API real contra la base local**, con la cuenta de respaldo autorizada por Sofía | 200 con `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`; nombre `perfil-sociodemografico-2026-09-21.xlsx`; es un `.xlsx` válido (zip con `workbook.xml` y dos hojas) con 3 filas de datos = el conteo del listado; con `incluirRetirados=true` el nombre lleva `-con-historico`; alcance vacío → 409 `SIN_EMPLEADOS_EN_EL_ALCANCE` con `application/problem+json`; **el asiento de auditoría existe** (`PERFIL_SOCIODEMOGRAFICO_DESCARGADO`, ADMINISTRADOR con cuenta de respaldo, con el alcance y sin los datos) |
| Nombres de parámetros | El asiento de la petición con `cargo=1` registra `cargo_id: 1`; el de `cargoId=1` **no** registra cargo: el servidor lo ignora, tal como se advertía |
| **Pantalla en Edge, a 1366 y 390 px, con la API simulada** (no datos ni credenciales reales) | El diálogo abre con el foco dentro, propone «solo activos (248)», permite elegir «incluir retirados (279)», descarga y avisa «Se descargó «…-con-historico.xlsx»», muestra el mensaje del servidor ante el 409, deshabilita «Descargar» con alcance vacío, y cierra con «Cancelar» y con Escape; sin errores de consola salvo los 409 provocados |

**Lo que NO está comprobado, y conviene saberlo.**

- **Que el archivo se abra bien en Excel y que los campos sean los del Anexo D**:
  nadie lo ha abierto todavía en un Excel. El contenido lo cubre
  `LibroDePerfilSociodemograficoTest` en el backend; aquí solo se comprobó que es un
  `.xlsx` estructuralmente válido con el número de filas esperado.
- **La pantalla contra datos reales en el navegador**: la revisión visual usó la API
  simulada. Sofía verifica la descarga real a mano.
- **Que el filtro por cargo distinga**: la base local tiene 3 empleados, todos del
  mismo cargo y ninguno retirado (`activos = conRetirados = 3`), así que ni el
  filtro por cargo ni la diferencia entre los dos alcances se ejercitaron con datos
  que los distingan. La evidencia de que `cargo` se respeta es el alcance
  registrado en la auditoría, no una diferencia de filas.
- **Un `Content-Disposition` de otro origen**: el frontend lee el nombre del
  archivo de esa cabecera. Hoy la API se sirve desde el mismo origen (`baseApi` vacío
  y el proxy de `ng serve`), donde todas las cabeceras son legibles. Si algún día la
  API vive en otro origen, hará falta `Access-Control-Expose-Headers:
  Content-Disposition`; sin eso el nombre caería al de reserva (`descarga.xlsx`).
- **No se añadió una prueba automatizada por HTTP como `recuca_app`** para este
  endpoint (DEC-133). La comprobación por API de arriba es manual y no repetible.
- **Efecto colateral de la verificación**: cada descarga y consulta hechas para
  comprobar dejaron su asiento en la bitácora de la base local (cuatro
  `PERFIL_SOCIODEMOGRAFICO_DESCARGADO` y las consultas de bitácora), como está
  previsto.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Interruptor «Incluir retirados» del prototipo HTML | No muestra cuántos empleados salen en cada caso; el paso 2 pide que el sistema proponga y muestre el alcance |
| El diálogo hereda «incluir retirados» del listado | Facilita bajar datos sensibles de retirados sin darse cuenta; contradice el espíritu del criterio 3 |
| Un enlace `<a href>` al endpoint | No lleva `Authorization`: el token está solo en memoria (DEC-108) |
| Enviar `cargoId` / `turnoId` como el listado | El servidor los ignora en silencio y exporta a todos |
| Reutilizar `deshabilitado` para «Confirmar» mientras se calcula el alcance | Bloquearía también «Cancelar» y dejaría al usuario sin salida si el conteo falla |

**Consecuencia.** El listado tiene un botón «Descargar perfil» y un aviso al
terminar. El diálogo hace dos consultas de conteo al abrirse. No hay cambios en el
backend.

**Riesgo asumido.** Los dos conteos y la descarga son consultas distintas: entre
abrir el diálogo y confirmar puede cambiar el número de empleados. El servidor
recalcula al descargar, y el asiento de auditoría registra los que realmente se
exportaron.

---

### DEC-143 — `interceptorDeErrores` lee los errores cuyo cuerpo llega como `Blob`

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y
verificada** (prueba unitaria del defecto y del arreglo, y 409 real leído en el
navegador con la API simulada). · **Trazabilidad:** DEC-110 (los mensajes de error
los pone el servidor), CU-019 FE-01 · **Afecta a:** `nucleo/interceptores.ts`,
`nucleo/interceptores.spec.ts` (nuevo)

**Contexto.** Una petición con `responseType: 'blob'` —la descarga de un archivo—
recibe también el cuerpo de un error como `Blob`. `ErrorDeApi` toma el cuerpo por
un `ProblemDetail` si es un objeto, y un `Blob` lo es: no encuentra `detail` ni
`title` y termina en «Ocurrió un error inesperado», con lo que FE-01 de CU-019
(«el sistema informa y no genera archivo») perdería el mensaje del servidor, que
es justo lo que DEC-110 manda mostrar.

**Decisión.** El interceptor lee el `Blob` de un error como texto y, si es JSON, lo
usa como cuerpo del error; si no lo es, o no se puede leer, el cuerpo queda vacío y
se cae al mensaje genérico por estado. Un error cuyo cuerpo no es un `Blob` pasa sin
tocarse, de modo que ninguna otra pantalla cambia de comportamiento. Una prueba
demuestra el defecto (sin el paso, el mensaje se pierde) y otras seis, el
arreglo y sus bordes.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Resolver el 409 solo dentro del servicio de descarga | El interceptor ya convirtió el error antes de que el servicio lo vea, con el mensaje equivocado; habría que evitar el interceptor con un camino aparte que duplica el manejo de errores |
| Pedir el archivo como `arraybuffer` | Es el mismo problema con otra forma: el cuerpo del error seguiría sin ser un objeto legible |

**Consecuencia.** Cualquier descarga futura (CU-020 y siguientes de M03) hereda el
mensaje del servidor.

**Riesgo asumido.** Un error binario que no sea JSON se muestra con el mensaje
genérico: es lo honesto cuando el servidor no dijo nada legible.

------------------------------------------------------------------------

## Decisión DEC-144 (21 sep 2026)

*Texto copiado de `Decisiones_DEC-144.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** flujo de ramas del repositorio.

El número (144) se tomó de `Indice_de_Decisiones`, que registraba 143 decisiones.

---

### DEC-144 — `main` es producción, `develop` es integración, y todo el trabajo entra por ramas

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida** (las
ramas existen y `feature/cu-019` ya siguió el camino); **sin protección de ramas
en GitHub ni integración continua.** · **Trazabilidad:** DEC-141 (arranque del
backend), DEC-133 (pruebas como `recuca_app`) · **Afecta a:** el repositorio y
`FLUJO_DE_RAMAS.md` (nuevo)

**Contexto.** Hasta el 21 de septiembre todo el trabajo se commiteaba en `main` y se
subía directamente. Ese día Sofía pidió cambiar de práctica: el trabajo va «por
ramitas»; cuando está bien, a `develop`; y a `main` solo al sacar a producción.
El motivo es concreto y ya ocurrió: DEC-141 muestra que algo puede pasar todas las
pruebas en la máquina y fallar al ejecutarse de verdad, y `main` no debe recibir
eso.

**Decisión.**

1. **`main`** es lo que está en producción (o lo que lo estará en el próximo
   lanzamiento). Solo recibe merges de `develop` cuando Sofía confirma un
   lanzamiento, con etiqueta anotada. **Todo push a `main` lo confirma Sofía**, cada
   vez.
2. **`develop`** es la integración: recibe ramas de trabajo ya verificadas, siempre
   con `git merge --no-ff` para que cada pieza quede visible en el historial.
3. **Ramas de trabajo** —`feature/cu-NNN-…`, `fix/…`, `docs/…`— salen de `develop`.
   Un defecto urgente en producción sale de `main` y se mezcla también a `develop`.
4. **Nunca commit directo a `main` ni a `develop`; nunca `push --force`** a ninguna
   de las dos.
5. **Un merge a `develop` declara lo verificado y lo no verificado** en su mensaje,
   con la misma honestidad que la documentación de estado.
6. Se mantienen las reglas de siempre: archivos por nombre (nunca `git add -A`), el
   `.sql` de la semilla con datos reales y las carpetas `Claude outputs/` fuera de
   git.

**Punto de partida, dicho como es.** `main` está en `ee66fef` (CU-015), que se subió
directamente **antes** de acordar este flujo. `develop` lleva encima tres cambios
que aún no están en `main`: DEC-141, la constancia de la comprobación de CU-015 y
CU-019. La primera prueba del flujo fue CU-019 (`feature/cu-019` → `develop`).

**Lo que NO está resuelto.**

- **No hay integración continua.** `.github/` no trae flujos de trabajo, así que
  «las suites pasan» significa que se corrieron en la máquina de quien mezcla.
- **No hay protección de ramas en GitHub**: lo que evita un commit directo a `main`
  es la regla escrita aquí, no el repositorio. Activarla es de Sofía (Settings →
  Branches); no se hizo desde la sesión porque cambia una configuración compartida.
- **El despliegue no está atado a `main`** en ningún documento leído
  (`05_Infraestructura/`): el flujo asume que `main` será la rama que se despliegue,
  pero eso se decide al configurar el despliegue, no aquí.
- **El esquema de versiones** de las etiquetas de lanzamiento se decide en el primer
  lanzamiento; el proyecto sigue en `0.1.0-SNAPSHOT`.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Seguir con todo en `main` | Es lo que se quiere dejar: no distingue lo verificado de lo publicado |
| Solo `main` con ramas de trabajo (sin `develop`) | Sofía pidió expresamente una etapa intermedia de integración antes de producción |
| Un flujo con ramas `release/*` | Sobredimensionado para un equipo de una persona sin CI; se puede añadir cuando haya varios lanzamientos en paralelo |
| Proteger las ramas desde la sesión con `gh` | Cambia configuración compartida del repositorio; requiere la decisión y los permisos de Sofía |

**Consecuencia.** Cada pieza de trabajo cuesta una rama y un merge; a cambio,
`develop` siempre dice qué entró y con qué comprobación, y `main` queda libre de
lo que nadie ha visto ejecutarse.

**Riesgo asumido.** Sin protección de ramas ni CI, el flujo depende de que se
cumpla. Un descuido puede volver a poner algo en `main` sin pasar por `develop`; la
protección de ramas lo evitaría y queda como siguiente paso.

------------------------------------------------------------------------

## Decisiones DEC-145 a DEC-146 (21 sep 2026)

*Texto copiado de `Decisiones_DEC-145_a_DEC-146.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de la gestión de cuentas de
acceso (CU-003, CU-130 y CU-006).

El número de partida (145) se tomó de `Indice_de_Decisiones`, que registraba 144
decisiones. Antes de escribir código se leyeron la especificación de M01, los
endpoints y la respuesta real de roles, y se reportaron cuatro ambigüedades; Sofía
las decidió el 21 de septiembre, las cuatro como se recomendó. No existe diseño de
Figma para estas pantallas (las capturas llegan a la 21 y ninguna es de cuentas ni
de roles): se siguieron los patrones ya construidos.

---

### DEC-145 — `avisoEnviado` no es fiable mientras M14 no exista: la pantalla advierte siempre que el empleado no fue avisado

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
comprobada contra el backend real (el defecto) y en pantalla con la API simulada
(la advertencia); revisada a mano por Sofía en el navegador contra el backend real.** · **Trazabilidad:** CU-003 paso 10 y FE-05, CU-130 paso 9 y FE-03,
RF-USR-13, RF-USR-15, `NotificadorPorRegistro` · **Afecta a:**
`nucleo/cuentas.ts` (`AVISO_SIN_CORREO`), `acciones-de-cuenta.*`. **No cambia el
backend.**

**Contexto — el hallazgo, comprobado y no supuesto.** `CrearCuentaDeEmpleado` (y su
gemelo de restablecimiento) devuelven `avisoEnviado = true` **siempre que el
notificador no lance excepción**. El notificador que hoy está conectado,
`NotificadorPorRegistro`, solo escribe una línea `PENDIENTE M14/RF-USR-13 · Aviso no
enviado…` en el log y regresa con normalidad. Por eso el backend responde «aviso
enviado» cuando no se envió nada. Contra el backend local, al crear la cuenta de un
empleado ficticio y al restablecerla, ambas respuestas trajeron
`"avisoEnviado": true`. Una pantalla que leyera ese campo le diría al administrador
que el empleado ya sabe que tiene cuenta, y el empleado no sabe nada: la credencial
inicial no se entrega por ningún otro medio.

**Decisión.** Mientras M14 (correo) no exista, el frontend **no usa `avisoEnviado`**
y, tras crear una cuenta o restablecer una contraseña, muestra siempre una
advertencia: «El sistema todavía no envía correos (M14): el empleado no ha sido
avisado. Comuníquele usted su usuario (su correo), que su contraseña inicial es su
número de documento y que debe cambiarla en el primer ingreso.» El texto dice cuál es
la credencial (el número de documento, que el empleado ya conoce y que el
administrador ve en la ficha) sin escribir su valor, en la misma línea que el diseño
del aviso, que tampoco la transporta (CU-003, nota del paso 10).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Fiarse de `avisoEnviado` | Es falso hoy: es exactamente lo que se comprobó |
| Que el notificador provisional lance excepción para que el campo valga `false` | `AprovisionarCuentasAdministradoras` llama al mismo método **sin** atrapar la excepción, así que rompería la puesta en marcha; y dejaría un asiento de fallo en cada alta y restablecimiento |
| Arreglar el contrato del backend ahora | Es de M14: el campo dejará de mentir cuando exista un canal real. Tocar M01 por un estado transitorio es alcance que nadie pidió |

**Consecuencia.** La advertencia sale incluso el día que M14 exista, hasta que alguien la
retire. Queda anotado: **al construir M14, revisar `avisoEnviado` y `AVISO_SIN_CORREO`
juntos**; esta decisión no debe sobrevivir a M14 sin revisarse.

**Riesgo asumido.** Si M14 se construye y nadie revisa esto, la pantalla seguirá
diciendo que no se avisó cuando sí se avisó: un error en la dirección segura, pero
un error.

---

### DEC-146 — Las acciones de cuenta viven en la tarjeta de la ficha; el correo se corrige por CU-008; «Roles» es una pantalla de consulta; el contrato de la ficha no se amplía

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
comprobada contra el backend real y en pantalla con la API simulada, y revisada a
mano por Sofía en el navegador contra el backend real — ver «Qué se comprobó y qué
no».** · **Trazabilidad:** CU-003 (pasos 4 y 10, FA-01, FE-01 a FE-06),
CU-130, CU-006, RN-06, RN-11, RF-USR-01, RF-USR-14, DEC-017, DEC-114, DEC-115 ·
**Afecta a:** `nucleo/cuentas.ts` (nuevo), `ficha-empleado/acciones-de-cuenta.*`
(nuevos), `ficha-empleado.*`, `paginas/seguridad/roles-y-permisos/*` (nuevos),
`app.routes.ts`, `armazon.ts`. **No cambia el backend.**

**Decisiones de fondo (las cuatro que Sofía tomó).**

1. **Ubicación.** «Crear cuenta de acceso» y «Restablecer contraseña» son acciones de
   la tarjeta «Cuenta de acceso» de la ficha, con el diálogo de confirmación propio
   (DEC-114), que la especificación exige en CU-003 paso 4 y CU-130 paso 2. No hay
   pantalla de listado de cuentas: no existe endpoint que las liste y crearlo era
   cambio de backend sin diseño.
2. **Corregir el correo (CU-003 FA-01).** No hay acción propia: se hace editando la
   ficha (CU-008), que ya lo corrige mientras el empleado no haya entrado y lo propaga a
   la cuenta (`12bb2a8`), y que ya lo bloquea después. La tarjeta muestra un enlace
   «Corregir el correo» solo antes del primer ingreso. El `PATCH /{cuentaId}/correo`
   necesitaba un id de cuenta que la ficha no expone.
3. **CU-006.** Nueva entrada «Roles» en el menú del administrador y pantalla de **solo
   consulta**: los dos roles con su número de cuentas, la matriz de permisos y la
   cuenta de respaldo con su correo y su último uso. Nunca credenciales (criterio 3).
   Sin ninguna acción de edición (criterio 2). La matriz es la de **todo el sistema**,
   incluidas áreas de módulos que aún no existen, y la pantalla lo dice.
4. **Contrato de la ficha.** No se amplía: la tarjeta sigue sin saber si la cuenta está
   bloqueada ni cuándo caduca su credencial, ni su rol. «Restablecer» queda disponible
   para toda cuenta habilitada de un empleado activo.

**Qué acciones se dibujan** lo decide una función pura con pruebas (`accionesDeCuenta`):
retirado → ninguna (RN-11); sin cuenta → crear; habilitada → restablecer, y corregir
el correo solo si no ha iniciado sesión; deshabilitada de un activo → ninguna, porque
se rehabilita al reingresar (CU-127). El servidor vuelve a comprobarlo todo; cuando
responde que la ficha ya no es como se creía (`EMPLEADO_YA_TIENE_CUENTA`,
`EMPLEADO_NO_ACTIVO`, `EMPLEADO_SIN_CUENTA`) la pantalla la vuelve a leer.

**Detalles de comportamiento.**

- Tras crear o restablecer, la ficha se **refresca sin vaciarse** y el resultado —con la
  fecha de caducidad y la advertencia de DEC-145— se conserva y se lleva a la vista. Se
  quitó el `subirAlPrincipio()` que se había puesto al principio: llevaba la página
  arriba y dejaba el resultado fuera de la vista; se comprobó en pantalla.
- El desplazamiento se repite cuando llega la ficha refrescada, porque esa respuesta
  añade contenido sobre el resultado y lo empuja hacia abajo justo después.

**Qué se comprobó y qué no (21 sep).**

| Comprobación | Resultado |
|---|---|
| `ng build` y `ng test` | Sin errores ni avisos; **99 pruebas** (92 previas + 7 nuevas: la regla de acciones y el texto de la advertencia) |
| **Backend real, con un empleado ficticio nuevo (id 4)** | Crear → 201; la ficha pasa de «sin cuenta» a `HABILITADA, yaInicioSesion: false`; crear otra vez → 409 `EMPLEADO_YA_TIENE_CUENTA`; el empleado entra con su correo y su cédula → **sesión `RESTRINGIDA`, `debeCambiarContrasena: true`**, y la ficha pasa a `yaInicioSesion: true`; restablecer → 200 con `sesionesCerradas: 1`; roles: 2 y 2 cuentas; retiro → restablecer a un retirado → 409 `EMPLEADO_NO_ACTIVO`; restablecer al administrador (empleado 1) → 409 `ADMINISTRADOR_NO_SE_RESTABLECE` |
| **Pantalla en Edge a 1366 y 390 px, con la API simulada** (empleados ficticios 201 a 205; la forma de la ficha y los catálogos se leyeron del backend local) | Sin cuenta → solo «Crear cuenta de acceso»; con cuenta sin ingreso → «Restablecer contraseña» y «Corregir el correo»; con cuenta ya usada → solo «Restablecer contraseña»; retirado → ningún botón y el texto de RN-11; el diálogo muestra las advertencias de la especificación; al confirmar, la tarjeta pasa a «Habilitada» y aparece el resultado con la advertencia de M14, **visible sin desplazarse**; el 409 sale con el mensaje del servidor dentro del diálogo; «Roles» aparece en el menú y la pantalla muestra los roles, el respaldo y la matriz |

**Revisión manual de Sofía (21 de septiembre).** Sofía revisó las pantallas en el
navegador contra el backend real y las dio por buenas, «todo súper bien»; no detalló
caso por caso qué probó ni reportó defectos. Esa revisión sustituye a «solo API y
API simulada» para la interfaz, pero no convierte en comprobado lo que sigue.

**Lo que NO está comprobado, y conviene saberlo.**

- **Qué casos concretos recorrió Sofía**: no se detallaron (crear la cuenta, restablecer,
  el retirado, roles); lo que sí está comprobado caso por caso es lo de la tabla de
  arriba, por API y con la API simulada.
- **El botón «Restablecer contraseña» aparece también en la ficha del administrador**
  (empleado 1): la ficha no expone el rol, así que no puede saberlo. El servidor lo
  rechaza con un mensaje claro (`ADMINISTRADOR_NO_SE_RESTABLECE`), pero el botón no
  debería estar. Es la consecuencia directa de no ampliar el contrato (punto 4).
- **`CORREO_YA_ASOCIADO` y `EMPLEADO_SIN_CORREO`** (CU-003 FE-01 y FE-04) no se
  provocaron: el primero no se reprodujo y el segundo no puede darse desde la interfaz
  (el correo es obligatorio en la ficha).
- **No hay prueba automatizada del componente** (el proyecto no usa `TestBed`) ni una
  prueba HTTP como `recuca_app` para estos endpoints (DEC-133); el backend no se tocó.
- **Efecto colateral en la base local**: la verificación por API creó el empleado
  ficticio **id 4** («Cuentas Ficticio Prueba», `cuentas.prueba@example.test`), le
  creó y restableció la cuenta y lo **retiró**; su cuenta queda deshabilitada. Dejó
  además sus asientos de auditoría. No se puede borrar (RN-19), es dato de prueba.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Pantalla aparte «Cuentas» con listado | Exige un endpoint que no existe y un diseño que no existe |
| Acción propia para corregir el correo en la tarjeta | Duplica CU-008 y exige exponer el id de la cuenta en la ficha |
| Ocultar el correo de la cuenta de respaldo | Más restrictivo que la especificación (existencia y último uso) y el administrador ya lo conoce; el correo no es una credencial |
| Ampliar `ResumenDeCuenta` con bloqueo, caducidad y rol | Toca dos módulos y amplía el alcance; se puede hacer después con su propia decisión |

**Consecuencia.** M01 y M02 quedan sin pantalla solo en la bitácora (CU-005) y en los
catálogos de cargos y paramétricos (CU-131 y CU-132).

**Riesgo asumido.** El botón de restablecer visible para el administrador (arriba). Y
que la advertencia de DEC-145 se lea como ruido cuando M14 exista si no se revisa.

------------------------------------------------------------------------

## Decisión DEC-147 (21 sep 2026)

*Texto copiado de `Decisiones_DEC-147.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** alcance del ciclo de práctica.

El número (147) se tomó de `Indice_de_Decisiones`, que registraba 146 decisiones.

---

### DEC-147 — Se mantiene el alcance de DEC-097: ocho módulos y 67 casos de uso

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Documental**, sin
cambio de código · **Trazabilidad:** DEC-097 (recorte del alcance, 26 ago),
`Catalogo_Casos_de_Uso` §7 (orden de construcción) · **Afecta a:** la
planificación del resto del ciclo; no cambia ningún documento de requisitos.

**Contexto.** DEC-097 recortó el ciclo a un núcleo de ocho módulos y 67 casos de
uso —M01, M02, M03, M04 simplificado, M05, M07, M11 y M14— y dejó fuera M08, M09,
M10, M15, la parte de M04 que depende de la firma digital y el resto de M13.
El 21 de septiembre, al dar las instrucciones del siguiente tramo, Sofía habló de
«terminar todo el sistema». Esa frase y DEC-097 no dicen lo mismo, así que antes
de seguir se le preguntó si mantenía el recorte o lo reabría (del todo, en parte
o después del primer lanzamiento).

**Decisión.** Sofía respondió **mantener DEC-097**. El ciclo sigue comprometido
con los ocho módulos y los 67 casos de uso; lo aplazado sigue aplazado. Dentro de
este ciclo, «terminar el sistema» significa terminar esos ocho módulos.

El orden de trabajo no cambia:

1. Cerrar M01 y M02 en el frontend (CU-005 bitácora, CU-131 cargos, CU-132
   catálogos paramétricos) y proponer el primer lanzamiento a `main`.
2. M03 documental y M04 contratos (backend y frontend).
3. M14 → M05 → M11.
4. M07, que depende de la API de Hikvision (pendiente externo).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Reabrir el alcance entero (los catorce módulos) | Sofía eligió mantener el recorte. Los motivos de DEC-097 siguen en pie: una sola desarrolladora y un cierre de práctica fijado para el 10 de enero de 2027 |
| Reabrir en parte (sumar algunos módulos aplazados) | No elegida |
| Mantenerlo solo hasta el primer lanzamiento y revisarlo entonces | No elegida: la decisión se toma firme, no provisional |

**Consecuencias.**

- Siguen vigentes todas las consecuencias de DEC-097: el análisis de lo aplazado
  no se retira de los documentos, las tablas de los módulos aplazados siguen en el
  esquema sin poblar, y cualquier solicitud nueva de la empresa se revisa en el
  punto de control más cercano antes de comprometerla.
- Ninguna rama de este ciclo debe construir casos de uso de M08, M09, M10,
  M15 ni del resto de M13 sin una decisión nueva que reabra el alcance.

**Riesgo asumido.**

- Los mismos de DEC-097: SST se cubre con acceso documental básico (biblioteca
  de M11), que **no equivale** al sistema de gestión de SST completo. Le toca a la
  empresa evaluar si ese nivel le basta para su cumplimiento (DEC-097).
- M07 sigue comprometido aunque depende de un tercero (la API de Hikvision). Si
  ese insumo no llega a tiempo, el núcleo comprometido no se completa entero; eso
  no lo resuelve esta decisión.
- La frase «terminar todo el sistema» puede entenderse fuera del equipo como los
  catorce módulos. Esta decisión deja por escrito que no es así en este ciclo.

------------------------------------------------------------------------

## Decisiones DEC-148 a DEC-150 (21 sep 2026)

*Texto copiado de `Decisiones_DEC-148_a_DEC-150.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de CU-005, la bitácora de auditoría.

Los números (148 a 150) se tomaron de `Indice_de_Decisiones`, que registraba 147
decisiones.

Antes de escribir código se leyeron la especificación de CU-005 (`M01_Seguridad_Usuarios`),
el endpoint (`BitacoraControlador`, `ConsultarBitacora`, `ConsultaDeBitacoraJdbc`), la
pantalla de CU-015, que consume la misma consulta, y `Recuca_Alcance_Practica`. Sofía
decidió el alcance y el filtro de usuario el 21 de septiembre, antes de construir. La
tercera decisión (DEC-150) **no se previó**: salió de la verificación.

**No hay diseño en Figma para la bitácora.** Las capturas 17 y 18 de
`03_Diseño/Capturas` son de catálogos. La pantalla sigue el patrón visual de CU-015
(DEC-136 a DEC-140): la misma lista de asientos, los mismos tipos y la misma barra de
filtros.

---

### DEC-148 — CU-005 es una pantalla de consulta general: últimos siete días al abrir, hasta 366, sin exportar, detalle armado con la fila

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Trazabilidad:** CU-005
(RF-USR-04, RF-EMP-05, RN-07, RN-19), DEC-068, DEC-100, DEC-136, DEC-138, DEC-139,
DEC-147 · **Afecta a:** `frontend/recuca-web/src/app/paginas/seguridad/bitacora/`,
`nucleo/bitacora.ts`, `app.routes.ts` y `armazon.ts` (entrada «Bitácora» del menú del
administrador). El backend no cambia.

**Contexto.** El endpoint `GET /api/seguridad/bitacora` existe y devuelve la misma
`Pagina`/`Asiento` que el historial de CU-015. `desde` y `hasta` son obligatorios, `hasta`
es exclusivo y el tope es de 366 días (409 `RANGO_DE_FECHAS_DEMASIADO_AMPLIO`). Los filtros
por acción, entidad y cuenta son opcionales y combinables. **No hay endpoint de detalle**
(`porId` no está expuesto) ni endpoint que liste cuentas o acciones.

**Decisión.**

1. **Ruta y menú.** `/seguridad/bitacora`, solo administrador con sesión plena, y una
   entrada «Bitácora» en el menú del administrador.
2. **Paso 1.** Al abrir se consultan **los últimos siete días de calendario, hoy incluido**;
   el administrador puede ampliar el rango hasta 366 días. Se comprueba **antes de
   consultar** (FE-02): un rango mayor, invertido o con inicio futuro no se envía, porque
   cada consulta deja un asiento. Si el servidor igualmente responde 409, se muestra su
   mensaje como problema del filtro.
3. **Paso 2.** Cada asiento muestra fecha y hora, usuario, acción, entidad afectada y
   resultado (Exitoso o Fallido, siempre visible). Páginas de **100** por la misma razón que
   en CU-015 (DEC-139): cada petición deja un asiento y con páginas más grandes hay menos.
4. **Paso 3.** Rango, tipo de acción (las 37 de `AccionAuditable`, agrupadas) y entidad
   afectada (las ocho que el backend escribe hoy) se eligen en una barra y **se aplican al
   pulsar «Aplicar»**, no al teclear.
5. **Pasos 5 y 6.** El detalle es un panel que se abre en el propio asiento y se arma **con
   la fila**, que ya trae los valores anterior y nuevo, el motivo, la dirección de origen y
   el vínculo laboral. Los id de cargo y de catálogo se muestran con su nombre actual, con
   el mismo aviso de DEC-137.
6. **FA-01 · Exportar queda fuera de este ciclo.** CU-118-A es de M13 y
   `Recuca_Alcance_Practica` deja fuera «M13 (resto)»: M13 tiene cuatro casos de uso, CU-115
   es la extensión opcional y el resto suma tres (CU-116, CU-117 y CU-118-A).
   La pantalla no tiene botón de exportar. **Sofía lo confirmó el 21 de septiembre.**
7. **FA-02** (auditoría de un empleado) no se construye aquí: ya la cubre CU-015.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Ocultar los asientos `BITACORA_CONSULTADA` de la lista | Son asientos reales que RN-07 y DEC-068 exigen; ocultarlos haría que la bitácora no cuente todo lo que ocurrió |
| Aplicar los filtros al teclear o al elegir | Una consulta por pulsación llenaría la bitácora de ruido (DEC-139) |
| Abrir con todo el rango permitido (366 días) | Trae más de lo que se necesita para «lo más reciente» y carga la tabla que más crece |
| Un endpoint nuevo de detalle | El listado ya trae todo el contenido del evento; el endpoint solo repetiría la fila |
| Construir la exportación (FA-01) | Reabre el alcance de M13 sin una decisión que lo reabra (DEC-147) |

**Consecuencias.**

- La pantalla no tiene ninguna acción de edición ni de borrado, y el servidor solo expone
  `GET`: el criterio de aceptación 2 se cumple en interfaz y en API. Lo comprueba
  `BitacoraComoAplicacionTest` (POST, PUT, PATCH y DELETE devuelven 405 y la tabla no
  cambia).
- Consultar la bitácora también la escribe: cada consulta, y cada cambio de página, deja un
  asiento `BITACORA_CONSULTADA`. La pantalla lo dice en un aviso. Ese asiento aparece en la
  consulta siguiente, no en la que lo genera (ver DEC-150).
- La lista de acciones y de entidades está fijada en el frontend. Si el backend añade una,
  `bitacora.spec.ts` falla y obliga a darle etiqueta.

**Riesgo asumido.**

- **Sin diseño en Figma**: la disposición es la de CU-015. Si Sofía o la empresa quieren un
  diseño propio para la bitácora, hay que dibujarlo aparte.
- El detalle se arma con la fila del listado: si el backend deja de incluir algún campo en el
  listado (por ejemplo, para aligerarlo), el detalle lo perdería sin aviso. `BitacoraComoAplicacionTest`
  fija hoy los dieciséis campos.
- `bitacora.ts` (página) repite la resolución de nombres de cargo y catálogo de
  `historial-empleado.ts`. No se unificaron para no tocar CU-015, que Sofía revisó a mano.

---

### DEC-149 — El filtro «usuario» de CU-005 se aplica desde cada asiento («Ver solo este usuario») y el usuario es el actor: rol y número de cuenta, sin nombre

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Trazabilidad:** CU-005 pasos
2 y 3, criterio 3, DEC-138 (el actor sin nombre), RN-06 (un administrador, una cuenta de
respaldo, una cuenta por empleado) · **Afecta a:** `paginas/seguridad/bitacora/`,
`nucleo/bitacora.ts` (`usuarioDe`).

**Contexto.** El paso 3 pide filtrar por usuario. El backend filtra por `cuentaAccesoId`, pero
no hay endpoint que liste cuentas, y el asiento no trae nombre (DEC-138). Un campo donde
teclear un número de cuenta sería inutilizable: nadie conoce de memoria el número de cuenta
de una persona.

**Decisión.** Sofía decidió que el «usuario» de cada asiento es **el actor**, mostrado con su
rol y su número de cuenta (por ejemplo, «Administrador · cuenta n.º 1»; con la cuenta de
respaldo, «Administrador (cuenta de respaldo) · cuenta n.º 2»). En cada asiento con cuenta,
el botón **«Ver solo este usuario»** aplica `cuentaAccesoId` como filtro; se ve como un chip
encima de la lista y se quita con la «×». Combina con los demás filtros. Sin endpoint nuevo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Un endpoint que liste las cuentas para un selector | Cambia el backend por un dato que, con RN-06, el asiento ya permite identificar |
| Un campo para teclear el número de cuenta | Nadie lo sabe de memoria |
| Mostrar el nombre de la persona | El asiento no lo trae; añadirlo cambia la consulta compartida con CU-015 (DEC-138) |

**Consecuencias.**

- Solo se puede filtrar por una cuenta que aparezca en los asientos ya cargados. Para ver
  la actividad de una persona concreta, la vía es CU-015 desde su ficha.
- Un asiento sin cuenta (un intento de acceso fallido sin sesión, por ejemplo) no ofrece el
  botón y se muestra como «Sistema».
- Con el usuario ya filtrado, el botón no se ofrece en las filas de esa cuenta.

**Riesgo asumido.**

- Con RN-06 el rol y el número de cuenta identifican a la persona sin ambigüedad, pero **el
  administrador debe saber qué número es de quién**: la pantalla no se lo dice. Si esa
  correspondencia deja de ser evidente, habrá que revisar DEC-138.

---

### DEC-150 — La pantalla fija «hasta» con la hora del servidor (cabecera `Date` de `GET /api/seguridad/yo`), para que la propia consulta no desplace las páginas

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Trazabilidad:** DEC-068 (la
consulta se audita), DEC-139 · **Afecta a:** `nucleo/bitacora.ts` (`horaDelServidor`,
`hastaDeLaConsulta`), `paginas/seguridad/bitacora/`. El backend no cambia.

**Contexto.** Cada consulta escribe su propio asiento `BITACORA_CONSULTADA`, **después** de
leer, con el `now()` de PostgreSQL (`AuditorJdbc`). Si `hasta` deja ese asiento dentro del
rango, la consulta siguiente lo incluye y lo pone arriba: al pasar de la página 1 a la 2, la
última fila de la primera reaparece al principio de la segunda y el total crece en uno. Se
vio dos veces, por caminos distintos:

- En la prueba HTTP (`BitacoraComoAplicacionTest`), con `hasta` en el futuro, las páginas se
  solapan.
- En pantalla, la primera versión fijaba `hasta` con el reloj del **navegador**. En una
  corrida, ese reloj iba **4 ms adelantado** respecto al del servidor simulado, el asiento
  cayó dentro del rango y el total pasó de 250 a 251 entre páginas. Con un desfase real
  entre dos máquinas sería lo normal, no una casualidad.

**Decisión.** Al aplicar, actualizar o reintentar, la pantalla lee la hora del servidor de la
cabecera `Date` de `GET /api/seguridad/yo` (que no escribe ningún asiento) y fija
`hasta` en **el menor** entre el fin del día elegido y esa hora. Pasar de página reutiliza el
mismo `hasta`. La cabecera trae segundos enteros y **trunca**: nunca es posterior a la hora
real, que es el lado seguro. Si la cabecera falta o `/yo` falla, se usa el reloj del
navegador y la consulta sigue. La pantalla muestra «consultado a las HH:mm:ss» y un botón
**«Actualizar»**, que repite lo aplicado con una hora nueva y trae lo ocurrido desde entonces.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Fijar `hasta` con el reloj del navegador | Falló en la verificación: con el navegador adelantado, aun por milisegundos, el asiento propio entra en el rango |
| No fijar `hasta` (dejar el fin del día) | Las páginas se solapan; lo demuestra `BitacoraComoAplicacionTest` |
| Excluir `BITACORA_CONSULTADA` de la lista | Oculta asientos reales (ver DEC-148) |
| Tomar la hora de la cabecera de la propia respuesta de la consulta | Llega después de haber elegido `hasta`; serviría solo para las páginas siguientes y no para la primera |
| Un endpoint nuevo que devuelva la hora | Cambia el backend por algo que una cabecera estándar ya da |

**Consecuencias.**

- **Cada consulta va precedida de un `GET /api/seguridad/yo`.** No deja asiento
  (`BitacoraComoAplicacionTest` lo comprueba) y es una petición ligera, pero es una más.
- Lo escrito en el último segundo no aparece hasta pulsar «Actualizar» (la cabecera trunca).
  Pulsar «Actualizar» dentro del mismo segundo de la consulta anterior puede no traer nada
  nuevo.
- El historial de un empleado (CU-015) **no tiene este problema**: el asiento que deja
  cada consulta se escribe sin `empleado_id`, así que el filtro por empleado nunca lo incluye.

**Riesgo asumido.**

- Se da por bueno que el reloj de la aplicación (el de la cabecera) y el de PostgreSQL (el
  que sella `ocurrido_en`) coinciden. En desarrollo y en las pruebas es el mismo equipo. **Si
  en producción la base de datos corre en otra máquina sin sincronizar, el desfase reaparece**
  y hay que sincronizarlas por NTP; esta decisión no lo detecta.
- La corrección se comprobó en pantalla **con la API simulada** (reloj del servidor simulado
  7 s atrasado): la premisa real —que `/yo` trae `Date`, que está por debajo de `now()` de la
  base y a menos de un segundo, y que no audita— la fija `BitacoraComoAplicacionTest` contra
  el servidor real y PostgreSQL. No se ha comprobado con el navegador contra el backend real.

---

### Lo que se verificó y lo que no

| Qué | Con qué | Estado |
|---|---|---|
| El endpoint por HTTP como `recuca_app` (forma, filtros, combinación, tope de 366 días, `hasta` exclusivo, 400 sin rango, 409, 405 en POST/PUT/PATCH/DELETE, 403 y 401, asiento de consulta, `Date` de `/yo`) | `BitacoraComoAplicacionTest`, 20 pruebas, Testcontainers | **Verificado**, 21 sep |
| La lógica de la pantalla (rango, `hasta`, las 37 acciones y las 8 entidades, el usuario, el servicio) | `bitacora.spec.ts`, 30 pruebas (Vitest) | **Verificado**, 21 sep |
| La pantalla: menú, primera consulta, filas, detalle, paginación estable, filtros, chip de usuario, FE-01, FE-02, 409, 500, 390 px | Edge headless con la API **simulada**, 37 comprobaciones, tres corridas | **Verificado en pantalla con API simulada**, 21 sep |
| La pantalla contra el backend real, en el navegador | Revisión a mano de Sofía, 22 sep | **Verificado**: confirmó que un rango de más de un año se rechaza y que los filtros funcionan bien. No detalló el panel de detalle ni el chip «Ver solo este usuario» uno por uno |
| Contra la base local de Sofía, por API (16 comprobaciones: forma de los 16 campos, 400 sin rango, rango invertido y de más de 366 días, filtro por acción, filtro por `cuentaAccesoId` —comprobado que todas las filas devueltas son de esa cuenta—, 405 en POST/PUT/DELETE, la hora del servidor por `GET /yo`) | Con la cuenta de respaldo, 22 sep | **Verificado.** Las 37 acciones y los 8 tipos de entidad del frontend coinciden exactamente con `AccionAuditable` y los literales que escriben los casos de uso (comprobado con `grep` contra el código, no solo leído). Un detalle que confirma DEC-150 en vivo: al fijar `hasta` en el instante de la primera consulta, dos consultas posteriores **no** aumentaron el total de `BITACORA_CONSULTADA` de esa ventana —sus propios asientos, escritos después, cayeron fuera del rango fijo—, que es exactamente el comportamiento que la decisión busca |
| La bitácora en un despliegue con la base en otra máquina | — | **Sin verificar** (ver el riesgo de DEC-150) |

------------------------------------------------------------------------

## Decisiones DEC-151 a DEC-153 (22 sep 2026)

*Texto copiado de `Decisiones_DEC-151_a_DEC-153.md`.*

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

### DEC-151 — Cargos y catálogos: dos entradas de menú, diálogo propio para crear y editar, sin ampliar el contrato del backend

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

### DEC-152 — Corrección: son DIEZ catálogos, no nueve — DEC-080 ya lo había decidido, y una prueba automática lo atrapó antes de construir mal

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

### DEC-153 — La barra de navegación inferior se desplaza, en vez de aplastar el texto, a partir de siete entradas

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

------------------------------------------------------------------------

## Decisión DEC-154 (22 sep 2026)

*Texto copiado de `Decisiones_DEC-154.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de M01/M02, arranque de
M03/M04.

El número (154) se tomó de `Indice_de_Decisiones`, que registraba 153 decisiones.

---

### DEC-154 — `main` no recibe nada hasta que el ciclo completo de DEC-097 esté terminado; no hay lanzamiento por pieza

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
DEC-144 (flujo de ramas), DEC-097/DEC-147 (alcance: 8 módulos, 67 casos de uso) ·
**Afecta a:** el ritmo de lanzamientos; no toca código.

**Contexto.** Al terminar el frontend de M01/M02 —dieciséis de dieciséis casos de
uso, con backend probado y revisión manual de Sofía— se propuso el primer
lanzamiento de `develop` a `main`. Sofía lo rechazó explícitamente: «no, deja en
dev todo, cuando terminemos absolutamente todo el sistema ahí pasamos a main».

**Decisión.** `main` permanece en `ee66fef` (M01/M02 hasta CU-015) hasta que
**los 8 módulos y 67 casos de uso de DEC-097/DEC-147** estén completos —backend y
frontend—, no en cada módulo cerrado. Cada pieza sigue entrando a `develop` por
su propia rama, con `--no-ff`, como manda DEC-144; lo que cambia es que no hay
lanzamientos intermedios a `main` por módulo.

**Alcance de «todo el sistema».** Se interpreta como el alcance ya decidido y
confirmado el mismo día en DEC-147: los 8 módulos de DEC-097 (M01, M02, M03, M04
simplificado, M05, M07, M11, M14). No se reabre aquí si «todo el sistema»
significa los 15 módulos completos del catálogo de casos de uso — DEC-147 ya
resolvió esa pregunta unas horas antes y no hay señal de que Sofía la esté
reabriendo. Si se refería a los 15, lo dirá al llegar al final de estos 8, y esta
decisión se ajusta entonces.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Lanzar M01/M02 a `main` ahora, y el resto después | Es justo lo que Sofía rechazó explícitamente |
| Preguntar de nuevo si «todo el sistema» son 8 o 15 módulos | DEC-147 ya lo resolvió esa misma mañana; volver a preguntarlo sin una señal de que cambió de opinión sería ignorar una decisión reciente |

**Consecuencia.** `develop` va a acumular varios módulos completos antes del
primer lanzamiento. El riesgo de que algo se rompa entre módulos se cubre con las
suites completas (backend y frontend) que se corren antes de cada mezcla a
`develop`, no con lanzamientos frecuentes a `main`.

**Riesgo asumido.** Un lanzamiento grande, al final, es más difícil de acotar si
algo falla que varios pequeños. Es el trueque que Sofía eligió explícitamente.

------------------------------------------------------------------------

## Decisiones DEC-155 y DEC-156 (22 sep 2026)

*Texto copiado de `Decisiones_DEC-155_a_DEC-156.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** arranque de M03 (Gestión
documental) y M04 (Gestión de contratos, simplificado).

Los números (155, 156) se tomaron de `Indice_de_Decisiones`, que registraba 154
decisiones.

---

### DEC-155 — Almacenamiento de archivos en desarrollo: adaptador de filesystem local, no S3 todavía

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
DEC-042 (bucket S3 nativo de Railway en producción), criterio C9 (patrón de
cinco columnas `archivo_*`), DEC-066 (precedente de puerto pequeño), CU-022 a
CU-025, CU-043, CU-034 (fuera de alcance).

**Contexto.** M03 (documentos de empleado) y M04/novedades (soportes de
ausentismo) necesitan guardar archivos desde el primer caso de uso que se
construye (CU-022). El destino de producción es el bucket S3 de Railway
(DEC-042), pero no hay todavía ningún adaptador de almacenamiento en el código:
construirlo requiere elegir contra qué probarlo en desarrollo antes de escribir
la primera línea de dominio.

**Decisión.** Un puerto pequeño (`AlmacenDeArchivos` o equivalente, siguiendo el
precedente de DEC-066) con dos métodos —guardar y leer, sin listar ni borrar,
porque RN-19 nunca borra un archivo, solo dejarlo sin marcar vigente—, implementado
en desarrollo por un adaptador que escribe en una carpeta local del sistema de
archivos y devuelve la misma tupla `archivo_ruta` / `archivo_nombre_original` /
`archivo_formato` / `archivo_tamano_bytes` / `archivo_hash` (SHA-256) que
usaría el adaptador real de S3. El adaptador de Railway queda como trabajo
futuro documentado, no como código a medio escribir.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| MinIO vía Testcontainers | Más fiel a S3, pero añade una dependencia nueva y tiempo de arranque a cada prueba solo para simular un contrato (guardar bytes, devolver ruta+hash) que el puerto ya deja pequeño e intercambiable. Queda anotado como opción si el adaptador de filesystem resulta insuficiente. |
| Bucket real de Railway desde ahora | Mezclaría archivos de prueba con almacenamiento de producción/staging antes de que el resto del sistema esté listo — mismo riesgo que ya evita RN-19 al no permitir borrado físico. |

**Consecuencia.** El puerto se declara desde el dominio de M03/M04; el
adaptador de filesystem vive en la capa externa (`recuca-arranque`), igual que
`NotificadorPorRegistro` (DEC-156). Cambiar a S3 en producción es sustituir el
adaptador, no tocar los casos de uso.

**Riesgo asumido.** El adaptador de filesystem no ejercita las condiciones
reales de un almacenamiento de objetos (latencia de red, consistencia eventual,
permisos del bucket). Se acepta porque el puerto es angosto: el contrato que
prueba el adaptador local es el mismo que tendrá que cumplir el de S3.

---

### DEC-156 — Los trabajos programados de M03/M04 notifican por un adaptador de solo registro hasta que exista M14

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
CU-030 (vencimiento de documentos), CU-037 (vencimiento de contratos), CU-119
(notificaciones), DEC-097/DEC-147 (M14 en el Bloque 2, después de M03/M04),
precedente `NotificadorPorRegistro` / `NotificadorDeSeguridad` (M01).

**Contexto.** CU-030 y CU-037 son trabajos programados que, al detectar un
documento o contrato por vencer, deben notificar al administrador (CU-119). El
mecanismo de notificación es M14, que este mismo ciclo pospuso al Bloque 2
(DEC-097/DEC-147): construir CU-030/CU-037 ahora exige decidir qué hacen con
ese paso mientras M14 no existe.

**Decisión.** Se sigue exactamente el precedente ya construido para M01
(`NotificadorPorRegistro implements NotificadorDeSeguridad`,
`recuca-arranque/.../adaptador/NotificadorPorRegistro.java`): un puerto de
notificación declarado por M03/M04, implementado por un adaptador que escribe
en el log de la aplicación con el prefijo `PENDIENTE M14/...` en vez de dejar
el paso vacío o comentado. El trabajo programado corre completo —detecta,
registra, notifica el evento aunque el canal real no exista— y cuando M14 se
construya, solo se sustituye el adaptador.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Omitir el paso de notificar hasta que M14 exista | Deja CU-030/CU-037 incompletos frente a su propia especificación; un método vacío con un comentario «pendiente» es justo el defecto que el precedente de `NotificadorPorRegistro` ya documentó que quería evitar. |

**Consecuencia.** M03 y M04 quedan funcionalmente completos en este ciclo; solo
el canal de salida (correo/interno) de la notificación se sustituye cuando
llegue M14. El patrón de adaptador «de solo registro» queda usado dos veces en
el proyecto (M01 y ahora M03/M04), lo que lo confirma como el mecanismo estándar
del proyecto para una dependencia declarada pero no construida todavía —no una
solución ad hoc de esta tanda.

**Riesgo asumido.** Mientras M14 no exista, ningún administrador recibe
realmente el aviso de vencimiento fuera de mirar el log del servidor o, cuando
exista, la propia pantalla de vencimientos de M03/M04. Es el mismo trueque que
ya aceptó M01 con `NotificadorPorRegistro`, ahora extendido a dos casos de uso
más.

------------------------------------------------------------------------

## Decisión DEC-157 (22 sep 2026)

*Texto copiado de `Decisiones_DEC-157.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-020, arranque de M03
(Gestión documental).

El número (157) se tomó de `Indice_de_Decisiones`, que registraba 156 decisiones.

---

### DEC-157 — CU-020 construido: módulo `recuca-documental`, privilegio DELETE en V13, y un defecto propio atrapado por la prueba antes de mezclar

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-01, RF-DOC-02, RF-DOC-05, RF-DOC-07, RN-07, RN-10, RN-19, DEC-155,
DEC-156, DEC-066 (precedente de puerto pequeño), DEC-133 (prueba HTTP como
`recuca_app`), DEC-132/DEC-152 (precedente de defecto propio documentado).

**Contexto.** CU-020 (configurar el catálogo de tipos de documento) es el
primer caso de uso de M03 y el que tiene que ir primero: igual que
`empleado.cargo_id` obliga a que CU-131 abra M02 (DEC-074),
`documento_empleado.tipo_documento_id` es `NOT NULL` y sin al menos un tipo no
puede cargarse ningún documento (CU-021).

**Decisión — tres piezas.**

**1. Nuevo módulo Maven `backend/recuca-documental`.** Sigue exactamente el
patrón de `recuca-empleados`: depende solo de `recuca-compartido`, declara su
propio `ActorDeLaOperacion` y `EstadoDeCatalogo` duplicados (no importados de
M02, por la misma razón que documenta el original de M02: importarlos rompería
la frontera entre contextos). `ReglasDeArquitecturaTest` se amplió para
comprobar la frontera nueva —`co.recuca.documental` no depende de
`co.recuca.empleados` ni de `co.recuca.seguridad`, ni al revés— y para exigir
que sus paquetes sean solo `dominio`/`aplicacion`, igual que los otros dos
contextos.

**2. V13 — `GRANT DELETE` sobre `tipo_documento_formato` y `tipo_documento_cargo`.**
Son tablas de colección pura (qué formatos admite un tipo, qué cargos lo
exigen), no registros de negocio que RN-19 proteja: CU-020 FA-02 permite
editarlas, y sin `DELETE` Hibernate no puede sincronizar la colección al
quitar un formato o un cargo —el mismo síntoma que documentó
`SolicitudAdaptador` para `solicitud_campo`, con la diferencia de que esa sí es
un registro histórico inmutable (DEC-098/DEC-132) y esta no lo es. Es la
cuarta excepción nominal al «`recuca_app` no recibe DELETE», junto a
`contrasena_anterior`, `aviso_vencimiento_emitido` y `sesion` (V12).

**3. Los ocho literales de auditoría de M03 (Anexo H) se activan en
`AccionAuditable`.** Ya estaban transcritos en `AccionAuditableTest` —quien
transcribió el anexo se adelantó a M03—, así que no fue necesario inventar
ninguno: `TIPO_DOCUMENTO_CREADO/MODIFICADO/DESACTIVADO` para CU-020,
`DOCUMENTO_CARGADO`, `DOCUMENTO_DESCARGADO`, `DOCUMENTO_RETIRADO_DE_VISTA`,
`VENCIMIENTO_CORREGIDO` y `VERSION_CONSULTADA` para CU-021 a CU-029 (quedan
declarados desde ya; se usarán al construir esos casos de uso). **Un primer
borrador equivocó dos nombres** —`DOCUMENTO_VENCIMIENTO_CORREGIDO` en vez de
`VENCIMIENTO_CORREGIDO`, `VERSION_DOCUMENTO_CONSULTADA` en vez de
`VERSION_CONSULTADA`— por no consultar primero la transcripción existente;
`AccionAuditableTest.nadaSobra()` los habría atrapado en la primera corrida
(están fuera de la lista transcrita del Anexo H), y se corrigieron antes de
que esa prueba llegara a ejecutarse.

**El defecto propio que sí llegó a ejecutarse: `rehidratar()` revalidaba.**
`TipoDocumento.rehidratar()` pasaba por el mismo constructor que `nuevo()`, que
exige que un tipo `CONDICIONADO_AL_CARGO` tenga al menos un cargo asociado.
V11 (carga inicial de catálogos, ya aplicada) trae tres tipos
`CONDICIONADO_AL_CARGO` —«Certificado de trabajo en alturas», «Certificación de
manipulación de alimentos», «Certificación de guía turístico»— **sin ningún
cargo asociado todavía**: es un estado legítimo, a la espera de que el
administrador los configure por CU-020 FA-02. Con la revalidación puesta,
`GET /api/documental/tipos-documento` reventaba con
`TIPO_DOCUMENTO_CONDICIONADO_SIN_CARGOS` en cuanto Hibernate reconstruía
cualquiera de esas tres filas: **el catálogo entero dejaba de cargar por culpa
de datos que la propia base admite sin protestar.** Lo atrapó
`TiposDeDocumentoComoAplicacionTest` en la primera corrida completa (12
pruebas, 3 fallos y 1 error, todos con la misma causa). Es exactamente el
defecto que la documentación de `Cargo.rehidratar()` ya advertía por nombre
—«un agregado no debe poder rechazar lo que su propia tabla admite»— y que no
se aplicó la primera vez que se escribió `TipoDocumento`. Se corrigió
separando la validación (en `nuevo()`/`editar()`) de la reconstrucción (en
`rehidratar()`, que ya no revalida).

**Segundo defecto, más pequeño, mismo origen.** `PeticionTipoDocumento`
llevaba `@NotEmpty` en `formatosAdmitidos`, de modo que enviar una lista vacía
producía un 400 de Bean Validation genérico en vez del 409
`TIPO_DOCUMENTO_SIN_FORMATOS` que el dominio ya sabe emitir con su propio
mensaje (CU-020 paso 7). Se quitó `@NotEmpty`, dejando solo `@NotNull`: el
campo ausente sigue siendo un 400 de forma, una lista vacía es una petición
bien formada que el dominio rechaza con su propio código.

**Consecuencia.** CU-020 queda construido de punta a punta: dominio
(`TipoDocumento`, `ObligatoriedadDeDocumento`, `FormatoDeArchivo`), puerto y
caso de uso (`AdministrarTiposDeDocumento`), persistencia JPA
(`TipoDocumentoEntidad`/`TipoDocumentoJpa`/`TipoDocumentoAdaptador`),
controlador (`TipoDocumentoControlador`,
`/api/documental/tipos-documento`), traducción de la restricción
`uq_tipo_documento_nombre`, y la pantalla Angular (`TiposDeDocumento`, ruta
`/documental/tipos-documento`, entrada de menú «Tipos de documento»).
Verificado: backend completo 346/346 (compartido + empleados + arranque,
incluidas las 12 pruebas HTTP nuevas conectadas como `recuca_app`); frontend
133/133 (`ng test`), `tsc --noEmit` limpio, `ng build` sin errores.

**No verificado todavía por Sofía.** A diferencia de piezas anteriores, esta
tanda no incluye una revisión manual en el navegador contra el backend real:
no hay credencial de sesión disponible en esta conversación para autenticar.
El backend real, sin embargo, sí quedó expuesto indirectamente: los datos
reales de producción/desarrollo (V11, los tres tipos condicionados) son
justamente los que habrían reproducido el defecto de `rehidratar()` si
hubiera llegado sin corregir — la prueba automática cubre ese caso exacto.
Queda pendiente que Sofía confirme la pantalla a mano, como en las tandas
anteriores.

**Riesgo asumido.** Ninguno nuevo de arquitectura: el módulo sigue el patrón ya
probado tres veces (M01, M02, y ahora M03). El riesgo real era el de siempre
—escribir una regla de dominio sin distinguir «crear» de «reconstruir»— y
volvió a aparecer pese a tener el precedente de `Cargo` escrito al lado; se
deja constancia para que la próxima clase de dominio de M03/M04 (documentos,
solicitudes de carga, contratos) revise este punto desde el principio en vez
de repetir el hallazgo.

------------------------------------------------------------------------

## Decisión DEC-158 (22 sep 2026)

*Texto copiado de `Decisiones_DEC-158.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-021, primer archivo
real de M03.

El número (158) se tomó de `Indice_de_Decisiones`, que registraba 157 decisiones.

---

### DEC-158 — CU-021 construido: primer archivo real del sistema, formato validado por contenido (Arquitectura.md §6), dos defectos propios atrapados por la prueba

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-01, RF-DOC-03 a RF-DOC-06, RN-05, RN-07, RN-11, RN-13, RN-19, DEC-042,
DEC-155, DEC-030, Arquitectura.md §6, DEC-157 (precedente de defecto propio
documentado).

**Contexto.** CU-021 es el primer caso de uso del sistema que mueve un
archivo real: hasta ahora todo lo construido eran datos estructurados. Trae
consigo el puerto de almacenamiento (DEC-155) y una exigencia de seguridad que
ningún caso de uso anterior había tenido que resolver: Arquitectura.md §6
exige «validación de archivos cargados contra la lista cerrada de formatos
admitidos, contrastando el contenido real del archivo y no solo su
extensión».

**Decisión — tres piezas.**

**1. `AlmacenDeArchivos` y `ArchivoAlmacenado` viven en `recuca-compartido`.**
No es una abstracción anticipada: el esquema físico ya repite el mismo grupo
de cinco columnas `archivo_*` en cuatro tablas de tres contextos distintos
(`documental.version_documento`, `contratos.version_plantilla`,
`contratos.documento_contrato`, `novedades.soporte_novedad`); nombrar el
objeto de valor aquí evita una quinta copia. El adaptador de desarrollo
(`AlmacenDeArchivosLocal`, DEC-155) guarda en una carpeta local con nombre
aleatorio —nunca el nombre original, que puede tener caracteres que el
sistema de archivos no admite o pisar otra carga— y calcula la huella SHA-256
a partir de los bytes reales.

**2. El formato se determina por el contenido, nunca por el nombre ni por un
campo que declare el cliente.** `FormatoDeArchivo.detectar(byte[])`, en el
dominio de M03, reconoce PDF/PNG/JPG por su firma de cabecera y DOCX/XLSX
—los dos formatos OOXML admitidos— mirando qué carpeta interna del ZIP
contienen (`word/` o `xl/`). Es `java.util.zip` puro, parte del JDK, así que
no rompe «el dominio no conoce la capa externa». La consecuencia visible: la
petición HTTP de CU-021 no lleva ningún campo «formato», y el formulario no
se lo pregunta a la persona que carga el archivo — preguntarlo sería
invitarla a mentir, a propósito o por error, sobre algo que el servidor va a
comprobar de todos modos.

**3. Reemplazo, no duplicado (FA-01).** Si ya existe un documento vigente de
ese tipo dentro del periodo laboral —el alcance exacto de
`uq_documento_tipo_vigente` es `(periodo_laboral_id, tipo_documento_id)`, no
`(empleado_id, tipo_documento_id)`: un reingreso abre un periodo nuevo que no
hereda los documentos del anterior (RN-13)—, la carga agrega una versión al
mismo documento en vez de crear uno nuevo, y actualiza su nombre y
vencimiento con lo recién diligenciado.

**Dos defectos propios, atrapados por `CargarDocumentoDeEmpleadoComoAplicacionTest` antes de mezclar.**

1. **Tipo de columna `char(64)` mapeado como `varchar`.** `archivo_hash` es
   `char(64)` en la base; el primer borrador de `VersionDocumentoEntidad` lo
   anotó con `length = 64` sin más, que Hibernate resuelve como VARCHAR
   independientemente del `columnDefinition` declarado. La aplicación entera
   no arrancaba (`SchemaManagementException: wrong column type`). Corregido
   con `@JdbcTypeCode(SqlTypes.CHAR)`, el mismo tipo de choque que
   `TipoCitext` ya resuelve para `citext`, aquí con el código estándar de
   JDBC en vez de un tipo a medida.
2. **La limpieza compartida entre pruebas no conocía las tablas nuevas.**
   `BaseDeDatosDePruebasComoAplicacion.limpiarDatosDePruebasAnteriores()` —el
   `@BeforeAll` que usan todas las pruebas «como aplicación», sobre un
   contenedor Postgres compartido dentro de la misma ejecución de Maven—
   borraba `seguridad.cuenta_acceso` sin haber borrado antes
   `documental.version_documento`, que la referencia por `cargado_por`
   (`RESTRICT`). En cuanto esta prueba dejó datos, **las siguientes cuatro
   clases de prueba de la suite fallaban en su propio `@BeforeAll`** con un
   error de integridad referencial, no en ningún test suyo. Se corrigió el
   orden de limpieza en las dos bases de prueba compartidas
   (`BaseDeDatosDePruebasComoAplicacion` y `BaseDeDatosDePruebas`), añadiendo
   `version_documento` y `documento_empleado` antes de las tablas que
   referencian, y acotando la limpieza de `tipo_documento` a los nombres que
   terminan en «HTTP» para no tocar el catálogo inicial de V11 (del que
   depende la prueba de CU-020 para reproducir el hallazgo de DEC-157).

**Consecuencia.** CU-021 queda construido de punta a punta: dominio
(`DocumentoEmpleado`, `VersionDocumento`, `FormatoDeArchivo.detectar`),
puertos (`DocumentoEmpleadoRepositorio`, `PeriodoLaboralVigenteDelEmpleado`,
diminuto hacia M02 por el mismo principio de DEC-066), caso de uso
(`CargarDocumentoDeEmpleado`), persistencia JPA, controlador multipart
(`DocumentoEmpleadoControlador`, `POST
/api/documental/empleados/{id}/documentos`), y la pantalla Angular («Cargar
documento», accesible desde la ficha del empleado activo). Verificado:
backend completo 258/258 en `recuca-arranque` (incluidas 9 pruebas HTTP
nuevas conectadas como `recuca_app`, subiendo bytes con firmas reales de PDF,
JPG, PNG y un ZIP `word/` válido —nunca un «formato» declarado—), más 4 en
`recuca-compartido` y las de `recuca-empleados`/`recuca-seguridad` sin
cambios; frontend `tsc`, `ng build` y `ng test` (133/133) limpios.

**No verificado todavía por Sofía**, igual que CU-020: no hay credencial de
sesión disponible en esta conversación para una revisión manual en el
navegador.

**Riesgo asumido.** El adaptador de almacenamiento local no ejercita
condiciones reales de un almacenamiento de objetos (ver DEC-155). El límite
de tamaño de archivo (10 MB) es una elección propia, no una exigida por
ningún requisito: se documenta aquí para que quede a la vista, no enterrada
en `application.yml`.

------------------------------------------------------------------------

## Decisión DEC-159 (22 sep 2026)

*Texto copiado de `Decisiones_DEC-159.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-022 a CU-025, cierre
del ciclo de solicitudes de carga de M03.

El número (159) se tomó de `Indice_de_Decisiones`, que registraba 158 decisiones.

---

### DEC-159 — CU-022 a CU-025 construidos: el ciclo de solicitudes de carga, espejo del de M02, con tres correcciones propias atrapadas antes de mezclar

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-04, RN-02, RN-05, RN-07, RN-11, RN-14, RN-19, DEC-037 (una sola tabla,
dos agregados), DEC-089 (el empleado sale de la sesión), DEC-158 (precedente
de defecto propio en M03).

**Contexto.** CU-022 (el administrador habilita), CU-024 (el empleado pide) y
CU-025 (el administrador resuelve) son, en M03, exactamente lo que CU-011,
CU-012 y CU-013 son en M02: dos entradas —habilitar u pedir— que desembocan en
una tercera, CU-023 (cargar el documento), espejo de CU-014. El propio texto
de M03 lo señala: «conviene que ambos módulos compartan el mismo mecanismo de
solicitud […] en lugar de construir dos flujos paralelos».

**Decisión — tres piezas de diseño, siguiendo el precedente de M02 punto por punto.**

**1. `SolicitudDeCargaDeDocumento` es un agregado propio, no una reutilización
de `SolicitudDeActualizacion`.** Misma tabla (`empleados.solicitud_habilitacion`,
DEC-037), dos entidades JPA que filtran por `tipo`, dos agregados de dominio
que no se conocen entre sí. `EstadoDeSolicitud` y `OrigenDeSolicitud` se
duplican en `co.recuca.documental.dominio`, con el mismo razonamiento que ya
llevó a duplicar `EstadoDeCatalogo` y `ActorDeLaOperacion` en CU-020/CU-021: la
frontera entre contextos (Arquitectura.md §3) importa más que evitar seis
líneas de enumerado repetidas.

**2. CU-023 hace imposible por construcción el intento de FE-03** («cargar un
tipo distinto al solicitado»), en vez de detectarlo. La petición de carga solo
lleva el identificador de la solicitud y el archivo; el tipo de documento lo
toma el servidor de la propia solicitud. No hay ningún campo en el que un
cliente manipulado pudiera escribir un tipo distinto, así que no hace falta un
flujo de excepción que lo compruebe — mismo principio que DEC-089 aplica al
empleado de la sesión.

**3. `GET /solicitudes-de-carga/{id}` admite al administrador o al propio
titular**, a diferencia de `GET /solicitudes/{id}` en M02 (DEC-118, solo
administrador). Sin ese acceso directo, un empleado no tendría cómo ver el
tipo y la observación de su propia solicitud antes de cargar (CU-023 pasos 1 y
2) sin pasar por una vía de administrador. La consecuencia práctica: **CU-023
no necesita el filtrado en el cliente que DEC-118 exigió para CU-014** (buscar
la solicitud dentro de `propias()`); pide la solicitud directamente por id y
el servidor decide si el actor puede verla.

**Además, `GET /solicitudes-de-carga/propias`** (sin CU numerado propio, pero
necesario): CU-023 paso 1 dice «desde su perfil», y sin M14 todavía es la
única vía por la que un empleado descubre que tiene una solicitud pendiente de
atender. Se hospeda en `CargarDocumentoSolicitado.misSolicitudes()`, mismo
lugar que ocupa `ActualizarDatosPropios.misSolicitudes()` en M02: el caso de
uso más cercano a la perspectiva del empleado aloja la lectura.

**Tres defectos propios, atrapados por `SolicitudesDeCargaComoAplicacionTest`
antes de mezclar (mismo espíritu que DEC-152, DEC-157 y DEC-158: documentar el
error, no solo la corrección).**

1. **`POST /{id}/carga` sin `@ResponseStatus(CREATED)`.** El primer borrador
   del controlador olvidó la anotación; la prueba HTTP esperaba 201 y recibía
   200\. Un detalle menor en sí mismo, pero revela por qué probar por HTTP real
   (DEC-133) importa más que probar el caso de uso en aislamiento: un test de
   caso de uso nunca habría visto este código HTTP, porque el caso de uso no
   sabe de códigos HTTP.
2. **Verificación de titularidad ausente en el endpoint de carga.** El primer
   borrador delegaba por completo en el caso de uso, que rechaza con 409
   `SOLICITUD_DE_OTRO_EMPLEADO` (una regla de negocio). Pero «esta solicitud no
   es suya» es un control de acceso, no una regla de negocio, y el criterio ya
   establecido en `consultar()` (403, sin revelar si el identificador existe)
   no se había replicado en `cargarDocumento()`. Se añadió `exigirTitular()`,
   que corre antes de tocar el caso de uso — el 409 del caso de uso queda como
   defensa en profundidad, ya inalcanzable por un cliente legítimo.
3. **El colaborador compartido con CU-021 sobrescribía la clasificación del
   documento al reemplazar, incluso cuando quien cargaba era el empleado.**
   `RegistradorDeCargaDeDocumento` (extraído de CU-021 para compartirse con
   CU-023) llamaba `documento.actualizarClasificacion(...)` sin condición en
   todo reemplazo. Eso es correcto para CU-021 —el administrador acaba de
   diligenciar nombre y vencimiento de nuevo— pero **incorrecto para CU-023**:
   el empleado no diligencia clasificación (paso 3 no la pide), y sobrescribir
   habría borrado un vencimiento que el administrador ya había registrado
   (RF-DOC-03: «el empleado no la registra; quien la establece es el
   administrador»). Se encontró revisando el diseño antes de escribir la
   prueba, no por un test que fallara — el colaborador se corrigió con un
   parámetro `reclasificarSiExiste` explícito (`true` en CU-021, `false` en
   CU-023) antes de que el defecto llegara a ejecutarse.

**Un cuarto hallazgo, de scope y no de código:** dos de las tres pantallas
empleado-facing del frontend (`solicitar-documento-propio`,
`atender-solicitud-de-carga`, y la propia `mi-ficha`) se escribieron primero
llamando a `TiposDeDocumentoAdmin.listar()` —el mismo error que
`MiFicha.resolverCatalogos()` ya documentó y corrigió para los catálogos
paramétricos («`/valores` lleva `@PreAuthorize('ADMINISTRADOR')` y a un
empleado le responde 403»)—. Se añadió `TiposDeDocumentoAdmin.seleccionables()`
(sin restricción de rol, sobre `GET /tipos-documento/seleccionables`, ya
existente en el backend desde CU-021) y se corrigieron las tres llamadas antes
de ejecutar nada en el navegador. El propio comentario de `resolverCatalogos`
avisaba de esta clase exacta de error, y no evitó que volviera a ocurrir en un
módulo distinto: queda anotado para que la próxima pantalla empleado-facing
revise esto desde el principio.

**Consecuencia.** El ciclo de M03 queda construido de punta a punta: dominio
(`SolicitudDeCargaDeDocumento`), puerto (`SolicitudDeCargaRepositorio`), cuatro
casos de uso (`GenerarSolicitudDeCargaDeDocumento`,
`IniciarSolicitudDeCargaDeDocumento`, `ResolverSolicitudDeCarga`,
`CargarDocumentoSolicitado`), persistencia JPA (`SolicitudCargaDocumentoEntidad`,
tabla compartida con M02 filtrada por tipo), controlador
(`SolicitudDeCargaControlador`, `/api/documental/solicitudes-de-carga`), y
cinco pantallas Angular (solicitar para otro, bandeja, resolver, solicitar
propio, atender). Verificado: backend completo en `recuca-arranque` (16
pruebas HTTP nuevas conectadas como `recuca_app`, cubriendo los dos orígenes,
las tres transiciones de estado, el aislamiento entre empleados y la
detección de formato heredada de CU-021/DEC-158); frontend `tsc`, `ng build` y
`ng test` (133/133) limpios.

**No verificado todavía por Sofía**, igual que CU-020 y CU-021: sin credencial
de sesión disponible en esta conversación.

**Riesgo asumido.** Ninguno nuevo: los tres defectos propios se corrigieron
antes de mezclar, no después, y el patrón que los originó —seguir el espejo de
M02 sin releer con cuidado dónde M02 difiere realmente de M03 (titularidad,
clasificación diligenciada)— es el mismo que ya documentó DEC-157 para
`rehidratar()`. Se deja constancia explícita para que quien construya CU-026 a
CU-030 lo tenga presente desde el principio, en vez de volver a descubrirlo.

------------------------------------------------------------------------

## Decisión DEC-160 (22 sep 2026)

*Texto copiado de `Decisiones_DEC-160.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-026 a CU-029, cierre
del ciclo de gestión de documentos de M03.

El número (160) se tomó de `Indice_de_Decisiones`, que registraba 159 decisiones.

---

### DEC-160 — CU-026 a CU-029 construidos: retirar, corregir vencimiento, consultar documentos propios y versiones históricas

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-04, RF-DOC-06, RF-DOC-08, RF-EMP-03, RN-05, RN-07, RN-13, RN-19,
RF-NOT-07, DEC-028 (motor único de vencimientos), DEC-045 (tabla compartida
de avisos), DEC-091 (qué lectura se audita), DEC-159 (precedente de M03).

**Contexto.** Con CU-026 a CU-029 se cierra la parte de M03 que no depende de
un proceso programado: RETIRAR un documento de la vista activa, CORREGIR su
vencimiento sin recargar el archivo, y las dos consultas —el empleado sobre
sus propios documentos vigentes (CU-027), el administrador sobre las
versiones históricas de cualquier documento, incluidos los retirados
(CU-028)—. Queda pendiente solo CU-030 (verificación automática de
vencimientos, el proceso programado), que depende de un mecanismo —«el motor
único de vencimientos»— que este ciclo empieza a construir sin activarlo
todavía.

**El dominio ya estaba listo.** `DocumentoEmpleado.retirarDeVista` y
`corregirVencimiento`, y `EstadoDelDocumento`, se escribieron durante CU-021
previendo este momento (documentado entonces). Esta tanda fue,
predominantemente, construir el puerto, los casos de uso, los controladores y
el frontend alrededor de un dominio que ya sabía hacer lo que se le pedía.

**Decisión — cuatro piezas de diseño.**

**1. `RegistroDeAvisosDeVencimiento`, un puerto nuevo en `recuca-compartido`.**
CU-029 paso 6 exige reiniciar `compartido.aviso_vencimiento_emitido` al
corregir una fecha, para que el proceso programado (CU-030, no construido
todavía) no dé por cubierto un hito calculado sobre un valor que ya no es
cierto. La tabla existe desde M02 (V3), pensada para cuatro contextos
(DEC-045); el puerto vive en `recuca-compartido`, mismo lugar que
`AlmacenDeArchivos`, con un único método (`reiniciarPara`) porque es lo único
que un caso de uso construido hasta ahora necesita — no hay lectura porque
nada la usa todavía. Implementado con JDBC directo
(`RegistroDeAvisosDeVencimientoJdbc`), mismo motivo que `AuditorJdbc`: no hay
entidad que gestionar, solo un `DELETE`.

**2. Dos controladores, no uno.** `DocumentoEmpleadoControlador` (ya existía,
CU-021) se queda con lo que cuelga de un empleado: cargar y listar. Un
controlador nuevo, `DocumentoControlador` sobre `/api/documental/documentos`,
agrupa lo que le pasa a un documento ya identificado por su propio id:
retirar, corregir vencimiento, consultar versiones y descargar — mismo
criterio que separó `SolicitudDeCargaControlador` de
`DocumentoEmpleadoControlador` en DEC-159. Incluye además
`GET /documentos/{id}` (sin CU propio): sin él, las pantallas de CU-028 y
CU-029 no tendrían cómo prefigurar el formulario si se llega a ellas por
URL directa en vez de navegando desde la ficha.

**3. CU-027 resuelve toda su visibilidad dentro del caso de uso, a
diferencia del patrón de titularidad de DEC-159.** `ConsultarDocumentosPropios
.descargar` comprueba junta —documento del empleado, `estaVigente()`, mismo
periodo laboral vigente (RN-13)— y responde 404 sin distinguir el motivo, en
vez de resolver la identidad en el controlador y delegar el resto al caso de
uso. Dos razones, no una preferencia: primero, `recuca-documental` no
depende de Spring en absoluto (ni `recuca-empleados` ni `recuca-seguridad`,
Arquitectura.md §3), así que no hay forma barata de lanzar
`AccessDeniedException` desde el controlador sin cargar el documento primero
— y cargarlo ya cuesta la misma consulta que resolver la visibilidad
completa. Segundo, y a diferencia de CU-023, este endpoint no lo comparten
dos roles con reglas distintas (`consultar()` de solicitudes sí: admin ve
cualquiera, empleado solo la suya); `/documentos/{id}/descargar` solo lo
llama el empleado sobre su propia sesión, así que no hay una bifurcación de
rol que forzara a resolver la identidad en el borde.

**4. `OrigenDelCambio` viaja `null` en la auditoría de CU-027.** El enum solo
tiene tres valores —`ADMINISTRADOR`, `EMPLEADO_BAJO_SOLICITUD`, `SISTEMA`— y
ninguno describe «el empleado consultando lo suyo, sin que medie una
solicitud»: no es un cambio del administrador, no es una escritura que una
solicitud aprobada habilitó (RN-02, que es lo que `EMPLEADO_BAJO_SOLICITUD`
distingue), y no es el sistema. Se deja `null` en vez de forzar uno de los
tres — `rol_actor`, columna separada del mismo asiento, ya deja constancia de
quién fue.

**Consecuencia adicional, fuera del código de M03.** `ConsultarFichaDeEmpleado`
(M02) todavía listaba `"documentos (M03)"` en `BLOQUES_PENDIENTES` —el aviso
de «módulo no construido» que CU-009 paso 3 le muestra al administrador—. Con
CU-021 y CU-026 a CU-029 construidos, dejarlo habría hecho que la ficha
mostrara a la vez la sección real de documentos y un marcador de «pendiente»
que ya no era cierto. Se retiró de la lista. No es un defecto de esta tanda —
nadie escribió mal nada— sino una consecuencia de que M03 avanzó y M02 no se
había enterado; se documenta porque el patrón («¿algún otro módulo sigue
anunciando como pendiente lo que este ciclo acaba de construir?») vale la
pena repetir al cerrar cualquier bloque de casos de uso.

**Verificado:** 21 pruebas HTTP nuevas conectadas como `recuca_app`
(`RetiroConsultaYCorreccionDeDocumentosComoAplicacionTest`), cubriendo las
cuatro rutas de administrador, las dos de empleado, el 404 sin distinguir
motivo de FE-01, y el reinicio real de `aviso_vencimiento_emitido` contra la
base; suite completa de backend en verde (295 pruebas); frontend `tsc`,
`ng build` y `ng test` (133/133) limpios. Frontend: tarjeta «Documentos» en
la ficha del administrador (retirar con motivo, enlaces a corregir
vencimiento y ver versiones), sección «Mis documentos» en `mi-ficha`
(CU-027), dos pantallas nuevas (`corregir-vencimiento-documento`,
`versiones-de-documento`).

**No verificado todavía por Sofía**, igual que el resto de M03: sin
credencial de sesión disponible en esta conversación.

**Riesgo asumido.** Ninguno nuevo. `RegistroDeAvisosDeVencimiento` se
construyó sin que CU-030 exista todavía: la tabla que reinicia está vacía en
la práctica hasta que ese proceso empiece a escribir en ella, así que el
riesgo es nulo hoy y el puerto queda listo para cuando CU-030 se construya.

------------------------------------------------------------------------

## Decisión DEC-161 (23 sep 2026)

*Texto copiado de `Decisiones_DEC-161.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-030, cierre completo
de M03 (Gestión documental).

El número (161) se tomó de `Indice_de_Decisiones`, que registraba 160 decisiones.

---

### DEC-161 — CU-030 completo: verificación automática de vencimientos documentales, primer proceso programado del sistema

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-03, RF-NOT-02, RF-NOT-07, RN-04, RN-07, RN-11, RN-13, RN-18, DEC-028
(registro de avisos), DEC-035 (aritmética de hitos), DEC-045 (motor único de
vencimientos), DEC-156 (notificación de solo registro), DEC-160 (precedente
de M03).

**Contexto.** CU-030 cierra M03 del todo: recorre los documentos vigentes con
vencimiento de empleados activos, y para cada uno que alcanzó uno de los tres
hitos de anticipación (un mes, quince días, ocho días) emite una alerta al
administrador. Es, además, el **primer trabajo programado de todo el
sistema** — hasta esta tanda, `@Scheduled` no aparecía en ningún punto del
código.

**Decisión — cuatro piezas de diseño.**

**1. Sin `GestorDeTransacciones`, a propósito.** Todos los demás casos de
uso de M03 que escriben lo reciben; `VerificarVencimientosDocumentales` no.
Cada hito se registra con `RegistroDeAvisosDeVencimiento.intentarEmitir`
—un `INSERT … ON CONFLICT (…) DO NOTHING`, atómico sobre
`uq_aviso_emitido`, que confirma solo— y el asiento de auditoría, con
`Auditor.registrar`, siempre abre su propia transacción por diseño de
`AuditorJdbc`. Envolver el recorrido en una transacción no ganaría nada y
perdería exactamente lo que **FE-02** pide: que una caída a mitad de camino
no pierda el trabajo ya hecho. Con cada aviso confirmándose por su cuenta,
si el proceso se interrumpe, todo lo ya emitido queda firme y la siguiente
ejecución retoma justo donde se quedó — sin necesitar una marca de
«último punto alcanzado» aparte: el propio registro de avisos ya lo es.

**2. `intentarEmitir` resuelve FE-01 sin estado adicional.** Un hito se
considera alcanzado cuando su fecha **ya llegó o ya pasó**
(`hitoFecha ≤ hoy`), no solo cuando coincide exactamente con hoy. Si el
proceso no corrió ayer, la ejecución de hoy evalúa igual los hitos de ayer;
la restricción única de la tabla evita que se dupliquen los que sí llegaron
a emitirse. Verificado con un caso deliberado en la prueba: un documento
cuyos tres hitos ya están en el pasado (porque el vencimiento está a solo
tres días) los emite los tres de una sola vez.

**3. `NotificadorDocumental`, mismo patrón que M01 (DEC-156).** Puerto
declarado por `recuca-documental`, implementado en `recuca-arranque` por un
adaptador de solo registro (`NotificadorDocumentalPorRegistro`) que escribe
en la traza con el prefijo `PENDIENTE M14/…`. El paso de notificar corre
completo aunque M14 no exista.

**4. Un disparador programado hoy, listo para no tener que renombrarse
mañana.** `VerificacionDeVencimientosDocumentalesProgramada`
(`recuca-arranque.tareas`, primer uso de `@Scheduled`/`@EnableScheduling`
del proyecto) llama hoy solo a `VerificarVencimientosDocumentales` porque
es el único módulo con algo que verificar. Arquitectura.md dice que «un
solo motor de vencimientos… sustituye a los procesos programados por
módulo»: ese motor ya es único y compartido —`compartido
.aviso_vencimiento_emitido` y el puerto que lo gobierna, usados por
cualquier contexto que verifique vencimientos—, y lo que falta no es un
segundo motor sino un segundo módulo que verificar (M04, CU-037). Cuando
exista, se añade su llamada al mismo disparador: un solo trabajo
programado, no uno por módulo.

**Además, una escotilla operativa no pedida por ningún criterio de
aceptación:** `POST /api/documental/verificaciones-de-vencimiento`, solo
administrador, ejecuta la misma verificación ahora mismo en vez de esperar
a las 6 a. m. Se añadió por dos razones, no una sola preferencia: primero,
un administrador que acaba de corregir varias fechas en bloque (CU-029)
necesita poder forzar la verificación sin esperar al día siguiente;
segundo, es la única vía por la que esta escritura se puede probar por HTTP
conectada como `recuca_app` (DEC-133) — el disparador programado no tiene
una petición que interceptar. Sin pantalla propia: es infraestructura
operativa, no un caso de uso con interfaz.

**Consecuencia menor sobre M03, corregida de paso.** `AccionAuditableTest`
tenía un comentario que decía que el grupo «Procesos automáticos»
(`VERIFICACION_DE_VENCIMIENTOS_EJECUTADA`, `ALERTA_EMITIDA`,
`PROCESO_PROGRAMADO_FALLIDO`) llegaría con M04/M14. Era correcto cuando se
escribió —solo CU-020/CU-021 existían—, pero CU-030 es él mismo un proceso
automático y es de M03. Se corrigió el comentario al activar los tres
literales.

**Verificado:** 4 pruebas HTTP nuevas conectadas como `recuca_app`
(`VerificacionDeVencimientosComoAplicacionTest`), incluyendo el escenario
de FE-01 (tres hitos atrasados emitidos de una vez), la idempotencia de una
segunda ejecución el mismo día, y la exclusión de un documento de empleado
retirado (FA-02); suite completa de backend en verde (299 pruebas);
frontend `tsc`, `ng build` y `ng test` (133/133) limpios. Se aprovechó
además para cerrar un vacío visual pendiente desde CU-021: ningún lugar del
frontend mostraba un documento como «vencido» (CU-030 paso 5, DEC-031). Se
añadió `estaVencido()` en `nucleo/documental.ts` —se calcula en el cliente
comparando con la fecha de hoy, nunca lo envía el servidor— y una marca
«Vencido» en la tarjeta «Documentos» de la ficha y en «Mis documentos».

**No verificado todavía por Sofía**, igual que el resto de M03: sin
credencial de sesión disponible en esta conversación. El trabajo programado
en sí tampoco se ha visto correr en su ventana real (las 6 a. m.): la
verificación completa pasó por el disparador manual, que ejecuta
exactamente el mismo caso de uso.

**Riesgo asumido.** Ninguno nuevo sobre lo ya aceptado por DEC-156 (sin M14,
nadie recibe el aviso fuera del log del servidor). El único riesgo genuino
de esta tanda es no haber visto el `@Scheduled` disparar solo, en un
entorno real, durante 24 horas — algo que ninguna prueba automatizada de
este ciclo puede cubrir sin un reloj falso a nivel de Spring; se acepta
porque el disparador solo invoca el mismo caso de uso ya probado por HTTP.

**Cierre de M03.** Con CU-030, el módulo de gestión documental completo
(CU-020 a CU-030) queda construido: catálogo de tipos, carga, ciclo de
solicitudes, retiro de vista, corrección de vencimiento, consultas propias
e históricas, y la verificación automática. Seis tandas de trabajo,
siete decisiones (DEC-155 a DEC-161), ninguna con revisión manual de Sofía
todavía.

------------------------------------------------------------------------

## Decisión DEC-162 (23 sep 2026)

*Texto copiado de `Decisiones_DEC-162.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M04 simplificado
completo (CU-031, CU-032, CU-033, CU-037, CU-038).

El número (162) se tomó de `Indice_de_Decisiones`, que registraba 161 decisiones.

---

### DEC-162 — M04 simplificado construido de punta a punta: registrar, renovar, historial, terminar y verificar vencimientos de contratos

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

------------------------------------------------------------------------

## Decisión DEC-163 (23 sep 2026)

*Texto copiado de `Decisiones_DEC-163.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M14 (Notificaciones), completo.

El número (163) se tomó de `Indice_de_Decisiones`, que registraba 162 decisiones.

---

### DEC-163 — M14 completo: CU-119, CU-120 y CU-121, y el cierre de los tres puertos «PENDIENTE M14»

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-NOT-01 a RF-NOT-07, RF-USR-15, RN-07, RN-09, RN-11, RN-18, RN-19, DEC-028
(registro de avisos), DEC-035 (aritmética de hitos), DEC-045 (motor único de
vencimientos), DEC-073 (ampliaciones del Anexo H), DEC-147 (orden del ciclo:
M14 → M05 → M11), DEC-156 (notificadores de solo registro, M01/M03/M04),
DEC-161 y DEC-162 (los dos consumidores del motor de vencimientos).

**Contexto.** M14 es el tercer módulo del Bloque 2 y el último antes de M05.
Tres casos de uso: CU-119 genera la notificación que corresponde a un evento
de otro módulo (subproceso «include», sin pantalla propia); CU-120 es la
bandeja donde el destinatario la consulta; CU-121 permite al administrador
ajustar los hitos de anticipación de las alertas de vencimiento, hasta ahora
codificados en `HitosDeAnticipacion.ESTANDAR`. M01, M03 y M04 ya declaraban un
puerto de notificación implementado por un adaptador de solo registro
—`NotificadorPorRegistro`, `NotificadorDocumentalPorRegistro`,
`NotificadorContractualPorRegistro`— con el comentario explícito «PENDIENTE
M14» (DEC-156). Esta tanda los reemplaza por adaptadores reales.

**Decisión — ocho piezas de diseño.**

**1. Módulo nuevo `recuca-notificaciones`, sin depender de ningún otro
contexto.** Domino (`Notificacion`, `TipoDeNotificacion`, `CanalDeNotificacion`,
`EstadoDeNotificacion`), puertos (`NotificacionRepositorio`,
`EstadoDeCuentaDestinataria`, `CorreoDeNotificacion`,
`ConfiguracionDeAnticipacionRepositorio`, `ActorDeLaOperacion` duplicado) y
tres casos de uso. M14 «no decide qué notificar» (nota transversal de
M14.md): recibe el tipo, los destinatarios ya resueltos y los datos del
evento, y encamina. `ReglasDeArquitecturaTest` se extendió con la frontera
simétrica M14 ↔ M01/M02/M03/M04, mismo mecanismo que las anteriores.

**2. Solo se conectan los tres productores que ya estaban «PENDIENTE M14».**
La tabla de eventos notificables de CU-119 lista siete filas. De ellas, esta
tanda conecta las tres cuyo puerto ya existía esperando exactamente esto:

   - Seguridad de cuenta (M01, RF-USR-15): bloqueo por intentos, uso de la
     cuenta de respaldo, y restablecimiento de credenciales.
   - Documento próximo a vencer (M03, CU-030).
   - Contrato próximo a vencer (M04, CU-037).

   Quedan **sin conectar, a propósito**: el ciclo de solicitudes de datos o
   documentos (M02/M03, tipo `SOLICITUD_HABILITACION`) —construido antes de
   que M14 existiera, sin un puerto «PENDIENTE M14» que lo dejara listo, y
   tocar `RegistrarSolicitud`/`AprobarSolicitud`/`RechazarSolicitud`/
   `AtenderSolicitud` en dos módulos es trabajo propio, no una extensión de
   esta tanda—; y los productores de M05 (`SOLICITUD_AUSENTISMO_*`), M09
   (`ACTIVIDAD_PROGRAMADA`) y M10 (`EXAMEN_MEDICO_PROXIMO`), que sencillamente
   no existen todavía (DEC-147). `TipoDeNotificacion` documenta la lista
   completa y por qué cada tipo no emitido no se emite. Es el mismo patrón que
   CU-030 antes de que CU-037 existiera: el motor está listo para el próximo
   consumidor, no hay que rediseñarlo cuando llegue.

**3. RF-USR-15, tres eventos, y a cuál de los seis métodos del puerto
corresponde cada uno.** `NotificadorDeSeguridad` tiene seis métodos;
RF-USR-15 solo nombra tres eventos «dirigidos al administrador»: bloqueo de
cuenta, uso de la cuenta de respaldo, y restablecimiento de credenciales. Se
decidió que «restablecimiento de credenciales» corresponde a
`credencialInicialEmitida` (CU-003 paso 10, CU-130 paso 9: el administrador
emite o reemite una credencial), no a `enlaceDeRecuperacion` ni a
`contrasenaModificada` (CU-128/CU-129, autoservicio del propio titular) — el
enlace de recuperación en concreto **no puede** encaminarse al administrador
por diseño: lo necesita el titular para completar su propia recuperación, y
es justamente el dato que no debe pasar por ninguna bandeja ajena. Los otros
tres métodos (`enlaceDeRecuperacion`, `contrasenaModificada`,
`cuentaDeshabilitadaPorRetiro`) siguen sin conectarse: no son ninguno de los
tres eventos de RF-USR-15.

**4. `CorreoDeNotificacionPorRegistro`, de solo registro, y no por la misma
razón que DEC-156.** FA-01 exige que los tres eventos de seguridad salgan
también por correo. El proyecto no tiene infraestructura de correo —sin
`spring-boot-starter-mail`, sin credenciales SMTP, sin proveedor configurado—
y añadirla es una decisión de operación (qué proveedor, qué credenciales,
dónde se custodian) que no le corresponde a esta tanda tomar en silencio. Se
deja un adaptador que escribe en la traza, mismo criterio de visibilidad que
`NotificadorPorRegistro` tenía, pero **la razón cambió**: ya no es que M14 no
exista, es que el canal de correo del sistema entero no existe. FE-02 (un
fallo del correo no debe revertir la notificación interna) se satisface por
diseño: `CorreoDeNotificacion.enviar` nunca lanza, se llama fuera de la
transacción de escritura de la notificación.

**5. `ConfiguracionDeAnticipacion`, un puerto nuevo en `recuca-compartido`,
de solo lectura.** `VerificarVencimientosDocumentales` y
`VerificarVencimientosDeContratos` dejaron de usar
`HitosDeAnticipacion.ESTANDAR` directamente y ahora reciben este puerto, que
lee `notificaciones.hito_anticipacion`. El puerto de escritura
(`ConfiguracionDeAnticipacionRepositorio`, propio de M14) es distinto:
documentos y contratos solo consumen el valor vigente, no lo administran.
Los dos los implementa la misma clase en `recuca-arranque`
(`ConfiguracionDeAnticipacionJdbc`), mismo criterio que
`PeriodoLaboralVigenteDelEmpleadoAdaptador` para M03 y M04. Migración V14:
siembra la fila singleton y los tres hitos por defecto (los mismos que
`ESTANDAR` traía codificados), y concede a `recuca_app` el privilegio DELETE
sobre `hito_anticipacion` — quinta excepción nominal a RN-19/criterio C6,
misma naturaleza que las dos de V13 (`tipo_documento_formato`,
`tipo_documento_cargo`): es una tabla de colección pura, el conjunto vigente
de hitos, sin fila propia que proteger. CU-121 sustituye la configuración
completa (borra e inserta), no actualiza fila por fila.

**6. CU-119 y CU-121 auditan; CU-120 no.** CU-119 paso 6 y CU-121 paso 6 lo
piden explícitamente. CU-120 (leer la bandeja, marcar como leída) no: RN-07
exige auditar acciones críticas, y leer o marcar como leída no lo son, mismo
criterio que `ConsultarFichaDeEmpleado` no audita abrir una ficha (DEC-073,
«no se inventa»).

**7. El Anexo H no tenía grupo para M14: se amplía, mismo mecanismo que
DEC-073.** Tres literales nuevos: `NOTIFICACION_GENERADA` (CU-119 paso 6),
`NOTIFICACION_FALLIDA` (CU-119 FE-01, destinatario sin cuenta habilitada, o
FE-03, fallo al almacenar) y `ANTICIPACION_CONFIGURADA` (CU-121 paso 6). Se
documentan aquí, dentro de la misma decisión que los introduce, en vez de en
una decisión aparte: el volumen de esta tanda ya lo justifica y DEC-073 en su
momento tampoco era una decisión dedicada solo a los literales. `AccionAuditable`
y `AccionAuditableTest` quedaron con el comentario correspondiente.

**8. Sin enlace al elemento de origen desde la bandeja (CU-120 paso 5),
brecha deliberada.** El origen es polimórfico —documento, contrato, cuenta
hoy; más tipos con M05/M09/M10— y cada uno vive en una pantalla propia con su
propia ruta. Construir el mapeo tipo → ruta para los tres casos de hoy sería
trabajo que se rehace en cada módulo nuevo que empiece a notificar. Se deja
para cuando el catálogo de orígenes esté más estable, documentado en el
propio componente `BandejaDeNotificaciones` (mismo criterio que la brecha de
FA-02 documentada en `RegistrarContrato`).

**Frontend.** `nucleo/notificaciones.ts` (tipos, servicio, contador de no
leídas como señal). `paginas/notificaciones/bandeja-de-notificaciones`
(CU-120: filtrar por tipo o por estado, abrir marca como leída, marcar varias
a la vez). `paginas/configuracion/anticipacion-de-alertas` (CU-121: filas
editables en memoria —no `FormArray`, el conjunto es corto—, agregar,
quitar, guardar, restablecer). Armazón: entrada «Notificaciones» para los dos
roles con el indicador de no leídas (CU-120 FA-03, visible en todas las
pantallas), entrada «Anticipación de alertas» solo para el administrador
(DEC-115: se añaden ahora que las pantallas existen).

**Verificado:** 13 pruebas HTTP nuevas conectadas como `recuca_app`
(`NotificacionesComoAplicacionTest`), incluyendo CU-119 disparado
indirectamente por el disparador manual de CU-030 (el documento de prueba
aporta una sola notificación nueva gracias al mismo recurso de pre-registro
de hitos que usa `VerificacionDeVencimientosComoAplicacionTest`), RN-09 (la
bandeja es propia; abrir la de otro responde 404, no 403), CU-120 FA-01
(filtrar por estado) y CU-121 completo (hitos por defecto, FE-01 vacío 409,
FE-02 duplicado y no positivo 409, actualización con auditoría de valores
anteriores, FA-01 restablecer, 403 para un empleado). Un defecto propio
atrapado en el camino: `ConfigurarAnticipacionDeAlertas.auditar` pasaba el
texto plano de los hitos como `valorAnterior`/`valorNuevo`, que la base
inserta con `::jsonb` — `invalid input syntax for type json` en la segunda
prueba de actualización; corregido envolviéndolo en `Instantanea`. Suite
completa de backend en verde (353 pruebas, +13 sobre las 340 previas);
frontend `tsc`, `ng build` y `ng test` (133/133) limpios.

**No verificado todavía.** Ni por Sofía en su navegador, ni por Claude en un
navegador real contra el backend (esta tanda no levantó el entorno completo
—Postgres, backend, `ng serve`—; la verificación se apoyó en las pruebas HTTP
y en `tsc`/`ng build`/`ng test`). El trabajo programado que dispara CU-030 y
CU-037 sigue sin haberse visto correr en su ventana real, mismo riesgo
aceptado que DEC-161.

**Riesgo asumido.** El correo de FA-01 sigue sin salir de verdad —el mismo
riesgo que DEC-156 aceptó, con el motivo actualizado (sin infraestructura de
correo, no por falta de M14). El ciclo de solicitudes de M02/M03 sigue sin
notificar a nadie a través de la bandeja; quien apruebe o resuelva una
solicitud no genera ningún aviso todavía. Ninguno de los dos es una regresión
de esta tanda: son exactamente los mismos huecos que ya existían, ahora con
un nombre más preciso.

**Cierre de la secuencia del Bloque 2.** Con M14, DEC-147 queda completo en
el orden que fijó: M03 → M04 → M14. Sigue M05.

------------------------------------------------------------------------

## Decisión DEC-164 (23 sep 2026)

*Texto copiado de `Decisiones_DEC-164.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre del ciclo de solicitudes de M02 y M03 hacia M14.

El número (164) se tomó de `Indice_de_Decisiones`, que registraba 163 decisiones.

---

### DEC-164 — Conecta el ciclo de solicitudes de M02 y M03 a M14, en vez de dejarlo para cuando se construya M05

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-EMP-04, RF-DOC-04, RF-NOT-03, RN-02, RN-07, RN-09, DEC-163 (M14 completo,
donde este hueco quedó documentado y explícitamente aplazado).

**Contexto.** DEC-163 cerró M14 conectando los tres puertos que ya estaban
«PENDIENTE M14» —M01, M03 CU-030 y M04 CU-037— y dejó fuera, a propósito, el
ciclo de solicitudes de habilitación de M02 (CU-011 a CU-014) y M03 (CU-022 a
CU-025): a diferencia de los otros tres, ese ciclo se construyó antes de que
M14 existiera y no quedó con un puerto a la espera, solo con un comentario en
el javadoc («lo que este caso de uso todavía no hace»). Al preguntársele si
convenía cerrarlo ya o dejarlo para M05, Sofía pidió avanzar con la mejor
opción. Se decidió cerrarlo ahora: la infraestructura pesada (el motor de
notificaciones, la bandeja, la configuración) ya está construida desde
DEC-163, de modo que conectar seis casos de uso existentes es una tanda más
pequeña que abrir un módulo nuevo, y deja M14 genuinamente completo en vez de
completo-con-un-hueco-conocido antes de pasar a M05.

**Decisión — cuatro piezas de diseño.**

**1. Dos puertos nuevos, duplicados por la misma frontera de siempre.**
`NotificadorDeSolicitudes` (M02, `recuca-empleados.aplicacion.puerto`) y
`NotificadorDeSolicitudesDeCarga` (M03, `recuca-documental.aplicacion.puerto`),
con la misma forma: `habilitacionConcedida`, `pendienteDeAprobacion` y
`resuelta`, cada uno recibiendo el agregado de la solicitud y el {@code
ActorDeLaOperacion} propio del módulo. Ninguno importa nada de M14: la regla
de ArchUnit M02/M03 ↔ M14 (DEC-163) sigue intacta porque los puertos solo
declaran tipos de su propio módulo.

**2. Las tres direcciones del evento «solicitud de datos o de documento
generada o resuelta» de la tabla de CU-119.**

   - CU-011 (M02) y CU-022 (M03): el administrador habilita al empleado —la
     solicitud nace vigente—, se notifica al **empleado** (`habilitacionConcedida`).
   - CU-012 (M02) y CU-024 (M03): el empleado pide aprobación —la solicitud
     nace pendiente—, se notifica al **administrador** (`pendienteDeAprobacion`).
   - CU-013 (M02) y CU-025 (M03): se resuelve (aprobada o rechazada), se
     notifica al **empleado** (`resuelta`).

**3. El destinatario se resuelve en el adaptador de `recuca-arranque`, no en
el puerto.** `NotificadorDeSolicitudesPorNotificaciones` y `NotificadorDeSolicitudesDeCargaPorNotificaciones`
llaman a `CuentaAccesoRepositorio.porEmpleado(...)` (para notificar al
empleado) o `.administradorPrincipal()` (para notificar al administrador),
exactamente como los tres adaptadores de DEC-163: M02 y M03 no conocen
`CuentaAccesoId` de un tercero, y `recuca-arranque` sí puede, porque depende
de todo. Sin cuenta (empleado sin cuenta, o sin administrador principal
aprovisionado), el adaptador registra una advertencia y no llama a M14 —mismo
criterio de FE-01 que ya cubre `GenerarNotificacionPorEvento` un nivel más
abajo, aplicado aquí también porque la ausencia de cuenta se detecta antes de
construir el evento—.

**4. Sin literales nuevos del Anexo H.** `NOTIFICACION_GENERADA` y
`NOTIFICACION_FALLIDA` (DEC-163) ya cubren «se generó una notificación» y «no
se pudo»; no hay un paso de auditoría distinto que describir. El actor real
(el administrador o el empleado que disparó el evento) viaja en los campos
de identidad del asiento (`cuenta_acceso_id`, `rol_actor`,
`con_cuenta_respaldo`) aunque `origen_cambio` siga siendo `SISTEMA` —mismo
razonamiento que en DEC-163: la fila de `NOTIFICACION_GENERADA` no es un
cambio de datos que RN-02 tenga que distinguir por origen, es el propio
subproceso de M14 dejando constancia de a quién avisó; a diferencia de los
tres bridges de DEC-163 (donde no había un actor real, solo `SISTEMA`), aquí
sí lo hay, y se conserva en la identidad sin tocar la clasificación.

**Verificado:** 2 pruebas HTTP nuevas sobre las suites existentes —`SolicitudesComoAplicacionTest`
(M02: CU-012 notifica al administrador, CU-013 notifica al empleado) y
`SolicitudesDeCargaComoAplicacionTest` (M03: CU-022 notifica al empleado
habilitado, CU-024 notifica al administrador dos veces, CU-025 notifica al
empleado los dos desenlaces)—, más un defecto de limpieza atrapado y
corregido: `SolicitudesDeM02Test` tenía su propio `DELETE FROM
seguridad.cuenta_acceso` en `@AfterAll`, y con el ciclo notificando ahora
falla contra la misma restricción de clave foránea que DEC-163 ya había
corregido en las dos bases de prueba compartidas; se añadió la limpieza de
`notificaciones.notificacion` antes, en el archivo que quedaba suelto. Suite
completa de backend en verde (355 pruebas, +2 sobre las 353 de DEC-163);
frontend `tsc`, `ng build` y `ng test` (133/133) limpios, con
`SOLICITUD_HABILITACION` incorporado al tipo y a las etiquetas del cliente de
notificaciones.

**No verificado todavía**, mismo alcance que DEC-163: ni por Sofía en su
navegador, ni por Claude en un navegador real contra el backend.

**Riesgo asumido.** Ninguno nuevo. El correo de seguridad sigue sin salir de
verdad (sin infraestructura de correo, DEC-163) y este ciclo no lo usa de
todos modos —RF-NOT-03 no lo pide, solo el canal interno—.

**Con esto, M14 queda completo sin huecos conocidos** entre los módulos ya
construidos. Sigue M05.

------------------------------------------------------------------------

## Decisión DEC-165 (23 sep 2026)

*Texto copiado de `Decisiones_DEC-165.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** RN-14 en M03 — cancelación por retiro de solicitudes de carga de documento.

El número (165) se tomó de `Indice_de_Decisiones`, que registraba 164 decisiones.

---

### DEC-165 — Conecta `EmpleadoRetirado` a las solicitudes de carga de documento de M03, un hueco de RN-14 que llevaba abierto desde que M03 existe

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RN-14, RF-DOC-04, DEC-094 (la cancelación en cascada por retiro se reparte
entre M02 y M03), DEC-077 (solo el fallo del suscriptor de seguridad revierte
el retiro).

**Contexto.** Al preparar la reacción equivalente de M05 a `EmpleadoRetirado`
(DEC-166), se releyó el evento y sus javadoc para replicar el patrón
correctamente. `EmpleadoRetirado.java` documenta cinco suscriptores previstos
—M01 (hecho), M03, M05, M14 y M15— y el propio `SolicitudesDeActualizacion.java`
de M02 dice, en su comentario, que M03 «se suscribirá cuando exista». M03
existe desde una tanda anterior (CU-020 a CU-030, DEC-157 a DEC-161) y nadie
había cerrado esa conexión: RN-14 dice que retirar a un empleado cancela sus
solicitudes vigentes o pendientes, y `SolicitudDeCargaDeDocumento` (M03) es
exactamente ese tipo de agregado, con el mismo estado `PENDIENTE_DE_APROBACION`
o `VIGENTE` que M02 ya cancela. No lo señaló Sofía: se encontró leyendo el
código antes de construir el equivalente de M05, y se decidió corregirlo en la
misma tanda en vez de abrir una tanda aparte solo para esto.

**Decisión — mismo patrón que M02 y M05, sin piezas nuevas.**

**1. Repositorio: un método de cancelación en lote, con la lista de resultado
para auditar cada fila.** `SolicitudDeCargaRepositorio.cancelarPorRetiro(EmpleadoId)`
devuelve `List<SolicitudDeCargaDeDocumento>` (no un `int`): cada solicitud
cancelada se audita por separado, con su propio `id` y `periodoLaboralId`, así
que hace falta el agregado completo, no solo un conteo. `SolicitudDeCargaAdaptador`
lo implementa con `UPDATE ... RETURNING id` seguido de `porId()` por cada fila,
mismo patrón de "lote resuelto por lecturas puntuales" que ya usaban las
consultas existentes del adaptador.

**2. Caso de uso nuevo, `CancelarSolicitudesDeCargaPorRetiro`,** que llama al
repositorio y audita cada cancelación con `AccionAuditable.SOLICITUD_CANCELADA_POR_RETIRO`
—un literal que **ya estaba en el catálogo transcrito del Anexo H desde antes**,
pero que ningún código había emitido todavía (se usa por primera vez aquí).
Usa `auditor.registrarConLaOperacion`, no `auditor.registrar`: la cancelación
ocurre dentro de la misma transacción de `RegistrarRetiro`, así que es un
"hecho consumado dentro de una transacción", la misma regla que ya distinguen
`Auditor`'s dos métodos (DEC-084).

**3. `ReaccionesDocumentales`, un `@EventListener` nuevo en `recuca-arranque`
que atrapa y registra su propia excepción, sin relanzarla.** Mismo criterio
que `ReaccionesDeSeguridad`/`ReaccionesDeSolicitudes` (M02) ya documentan en
su javadoc: **solo** el suscriptor de seguridad (M01) puede revertir el
retiro completo (DEC-077); todos los demás —M02 antes, M03 ahora, M05 en
DEC-166— dejan una solicitud sin cancelar como residuo "subsanable", no como
estado inválido del sistema.

**Por qué no antes.** No es una omisión de diseño: DEC-094 repartió la
cascada entre M02 y M03 cuando **solo M02 existía como código**, y el
comentario en `SolicitudesDeActualizacion.java` quedó como recordatorio
explícito para cuando M03 se construyera. Entre CU-020 (M03 arranca,
DEC-157) y esta tanda pasaron cinco decisiones más de M03 (DEC-158 a
DEC-161) sin que ninguna tocara RN-14 porque ninguna tenía motivo para leer
`EmpleadoRetirado.java` de nuevo — se encontró al releerlo con otro
propósito, que es exactamente el tipo de hueco que una lectura completa
antes de construir (PASO 0) está pensada para atrapar, y que atrapó esta vez
un módulo después de lo esperado.

**Verificado:** 1 prueba HTTP nueva sobre la suite existente de M03
(`SolicitudesDeCargaComoAplicacionTest`, `@Order(18)`: nuevo empleado C,
radica una solicitud de carga, se retira, se comprueba `CANCELADA_POR_RETIRO`
más el asiento de auditoría correspondiente). Suite completa de backend en
verde junto con el resto de esta tanda (ver DEC-166, verificación conjunta:
378 pruebas).

**No verificado todavía:** ni por Sofía en su navegador, ni por Claude en un
navegador real contra el backend — no hay pantalla nueva que abrir, es una
reacción de dominio sin superficie de interfaz propia.

**Riesgo asumido.** Ninguno nuevo: mismo mecanismo ya probado en M02 desde
DEC-094, aplicado ahora a un segundo agregado con la misma forma de estado.

------------------------------------------------------------------------

## Decisión DEC-166 (23 sep 2026)

*Texto copiado de `Decisiones_DEC-166.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M05 completo — Novedades y Tiempos.

El número (166) se tomó de `Indice_de_Decisiones`, que registraba 165 decisiones
(incluida DEC-165, registrada en la misma tanda).

---

### DEC-166 — M05 (Novedades y Tiempos) completo: CU-039 a CU-054, backend y frontend, contra el orden de DEC-147

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-AUS-01 a RF-AUS-10, RN-07, RN-08, RN-11, RN-12, RN-14, RN-15, RN-16,
RN-19, DEC-032 (una sola entidad para solicitud y novedad), DEC-033 (calendario
y consolidado son proyecciones, no entidades), DEC-147 (orden del ciclo: M14 →
M05 → M11 → M07).

**Contexto.** Cuarto módulo del bloque, después de M14 (DEC-163), el cierre
de M02/M03 hacia M14 (DEC-164) y el hueco de RN-14 en M03 (DEC-165, misma
tanda). Sofía pidió continuar con «los módulos correspondientes» y revisar
todo con cuidado; el orden de DEC-147 ponía M05 antes de M11 y M07. Catorce
casos de uso (CU-039 a CU-054, sin CU-046 —no existe en la numeración— y sin
CU-050 —ver pieza 6—), backend y frontend completos en la misma tanda.

**Decisión — nueve piezas de diseño.**

**1. Un solo agregado para radicar, registrar, aprobar, rechazar e incapacitar
— `NovedadDeAusentismo`, mismo criterio que DEC-032.** El empleado radica
(CU-039, nace `PENDIENTE`, origen `SOLICITUD_EMPLEADO`) o el administrador
registra directamente (CU-040/CU-044, nace con el estado que el propio caso
de uso decida, origen `ADMINISTRADOR`); ambos caminos construyen el mismo
agregado, con las mismas invariantes de fecha (`ck_novedad_fechas`) y de días
(`ck_novedad_dias`, `ck_novedad_dias_aprobada`) validadas en el dominio, no
solo en la base. `TipoDeNovedad` declara qué subconjunto es radicable por el
empleado (`RADICABLES_POR_EL_EMPLEADO = {VACACIONES, PERMISO}`, RF-AUS-06) y
cuál es incapacidad (`INCAPACIDADES`, los tres tipos con `entidadExpedidora`
obligatoria, RF-AUS-10) — la regla vive en el enum, no repetida en cada caso
de uso que la necesita.

**2. Orden de validación invertido frente al primer intento: construir el
agregado antes de consultar el traslape, no al revés.** `RegistrarNovedadDeAusentismo`
y `RegistrarIncapacidad` primero llaman a `NovedadDeAusentismo.registrarPorElAdministrador(...)`
(dispara la validación de fechas del dominio, lanza `FECHAS_INCOHERENTES`
limpio si `fechaFin < fechaInicio`) y **después** consultan
`NovedadRepositorio.seSolapaConOtra(...)`, que construye un `daterange` en
SQL. En el orden original, un caso de prueba intencionalmente inválido
(fechas invertidas) llegaba a Postgres antes de que el dominio lo rechazara y
volvía como `PSQLException: range lower bound must be less than or equal to
range upper bound` — un 500 en vez del 409 de dominio que FE-02 espera.
Corregido antes de que la suite se diera por buena; documentado en el
javadoc de ambos casos de uso para que no se repita al escribir el próximo
caso de uso con la misma forma.

**3. `codigoEnfermedad` cifrado con la misma clave que los datos de salud de
M02.** `novedades.novedad_ausentismo.codigoEnfermedad` usa
`pgp_sym_encrypt`/`pgp_sym_decrypt` en SQL crudo, igual que
`empleado.habitos_vida_salud`, y toma la misma
`recuca.cifrado.clave-datos-sensibles` — una sola clave para todo dato de
salud del sistema, no una por módulo, porque no hay ningún requisito que pida
aislarlas y una clave por dato sensible multiplicaría la superficie de
rotación sin beneficio de seguridad adicional.

**4. `asistencia.marcacion` se usa de solo lo mínimo que CU-051/052/054
necesitan, sin construir M07.** M07 (Control de Asistencia biométrico) sigue
bloqueado por una dependencia externa (API de Hikvision, DEC-147). El
esquema `asistencia.marcacion` ya existe desde el modelo físico, vacío, con
un comentario que anticipaba a CU-054 como su primer escritor. Se construyó
únicamente el puerto diminuto de lectura (`MarcacionesDelEmpleado`, DEC-066)
y el de escritura manual (`RegistroDeMarcacionManual`, CU-054), sin ningún
sincronizador ni mapeo de identidad — esa es la parte de M07 que sigue
bloqueada y fuera de esta tanda. `PeriodoLaboralVigenteDelEmpleadoAdaptador`
pasó a implementar un tercer puerto (ya implementaba el de M02 y el de M04)
en vez de duplicar la consulta una tercera vez.

**5. Migración V15, "sexta excepción" a la regla de no-DELETE (RN-19,
criterio C6).** `GRANT DELETE ON asistencia.marcacion TO recuca_app` — CU-054
paso 4 reemplaza las marcaciones manuales de un día si se registran de nuevo
(`reemplazarManualesDelDia`), y ese reemplazo necesita borrar las filas
manuales previas del mismo día antes de insertar las nuevas. Sigue la
numeración de excepciones ya establecida (contrasena_anterior,
aviso_vencimiento_emitido, sesion, tipo_documento_formato,
tipo_documento_cargo, hito_anticipacion — "quinta" en DEC-... del modelo
físico), documentada como la sexta.

**6. CU-050 no tiene código propio, a propósito.** DEC-033 ya estableció que
el calendario y el consolidado son proyecciones, no entidades — CU-050
("calcular y mostrar el calendario") se resuelve enteramente calculando
sobre `novedad_ausentismo` y `asistencia.marcacion` en el momento de la
consulta (`ConsultarCalendarioMensualDelEmpleado`, que ya cubre CU-051/052).
No hay tabla de "calendario" que sincronizar ni caso de uso separado que
escribirla; documentado así en el pom.xml del módulo y en el javadoc de la
consulta, para que no se lea como un olvido.

**7. `esCancelablePorRetiro()` solo cancela `PENDIENTE`, no `APROBADA` — una
lectura de RN-14 distinta de la que ya tiene M02/M03.** M02 y M03 cancelan
tanto `PENDIENTE_DE_APROBACION` como `VIGENTE` al retirar (DEC-094); M05
cancela solo `PENDIENTE`. Razón: una novedad `APROBADA` (unas vacaciones ya
concedidas, una incapacidad ya registrada) es un hecho histórico o futuro ya
decidido, no una habilitación pendiente que el empleado todavía necesite
usar — cancelarla borraría información real sobre lo que ocurrió, mientras
que cancelar una `PENDIENTE` sin decidir es equivalente a lo que M02/M03 ya
hacen con sus solicitudes sin resolver. Reacción implementada en
`CancelarNovedadesPendientesPorRetiro` + `ReaccionesDeNovedades`
(`recuca-arranque`), mismo patrón exception-swallowing que
`ReaccionesDeSolicitudes` (M02) y `ReaccionesDocumentales` (M03, DEC-165):
solo el suscriptor de seguridad revierte el retiro completo (DEC-077).

**8. Siete literales nuevos del Anexo H, ampliación documentada como en
DEC-073/DEC-163: `NOVEDAD_RADICADA`, `NOVEDAD_REGISTRADA`,
`NOVEDAD_RECHAZADA`, `NOVEDAD_CANCELADA_POR_RETIRO`,
`SOPORTE_DE_NOVEDAD_CARGADO`, `SALDO_DE_VACACIONES_AJUSTADO`,
`MARCACION_MANUAL_REGISTRADA`.** El Anexo H transcrito no traía un literal
propio para el ciclo de novedades; se siguió el mismo criterio ya usado en
M02 y M14: un bloque nuevo con comentario que cita el precedente, y la lista
transcrita de `AccionAuditableTest` actualizada en el mismo cambio. Aprobar y
registrar comparten `NOVEDAD_REGISTRADA` (es el mismo hecho — «queda una
novedad con estos días» — sea que lo haga directamente el administrador o
que resuelva una solicitud del empleado).

**9. Frontend: nueve pantallas/componentes, no uno por caso de uso.**
`nucleo/ausentismo.ts` (cliente único, espejo de `nucleo/contratos.ts`), un
componente embebido en la ficha (`ausentismo-del-empleado`, CU-045/CU-049,
con CU-043 —adjuntar soporte— como acción inline por fila, mismo criterio
que `ContratosDelEmpleado`), un formulario combinado para CU-040 y CU-044
(`registrar-novedad`: comparten todos los campos salvo `entidadExpedidora`,
que aparece condicional al tipo elegido — separar los dos casos de uso en
dos pantallas casi idénticas no habría añadido claridad), un calendario con
la marcación manual inline (`calendario-de-empleado`, CU-051/052/054 —una
sola acción puntual de tres campos no justifica pantalla propia, mismo
criterio que `AccionesDeCuenta`, DEC-146), una bandeja que combina CU-041
paso 1 con el buscador de CU-042 (`bandeja-solicitudes-de-ausentismo` — CU-042
no tenía un lugar natural propio en el armazón), la resolución de CU-041
(`resolver-solicitud-de-ausentismo`, con los días hábiles/totales que el
administrador completa al aprobar — RF-AUS-02, a diferencia de
`ResolverSolicitud`/`ResolverSolicitudDeCarga`, que solo aprueban o
rechazan sin capturar nada más), CU-047 y CU-048 combinados
(`panel-de-ausentismo` — ambas son lectura pura sobre un rango de fechas),
CU-053 (`consolidado-general`) y CU-039 (`radicar-ausentismo`, bajo
`mi-ficha/`, sin `empleadoId` en la ruta — DEC-089).

**Un hueco frontend honesto, no llenado con un dato inventado:** `mi-ficha.html`
no lista «mis solicitudes de ausentismo», a diferencia del bloque análogo de
documentos (M03). A diferencia de `GET /solicitudes-de-carga/{id}`, que
DEC-118 hizo accesible también al titular, `GET /api/ausentismo/solicitudes/{id}`
quedó exclusivo del administrador (`SolicitudDeAusentismoControlador`,
`@PreAuthorize("hasRole('ADMINISTRADOR')")`) y no hay un `GET` de «mis
solicitudes de ausentismo» propio. La pantalla ofrece solo el punto de
entrada para radicar (CU-039), con un comentario que documenta por qué no
hay listado, en vez de simular uno con datos que el backend no expone.

**`BLOQUES_PENDIENTES` de M02 corregido:** `ConsultarFichaDeEmpleado` ya no
anuncia «novedades (M05)» como módulo pendiente de construir — mismo
criterio que DEC-160/DEC-162 con documentos y contratos.

**Verificado:** 378 pruebas de backend en verde (`./mvnw clean install`, +23
sobre las 355 previas a esta tanda: 22 de `AusentismoComoAplicacionTest` más
1 de la corrección de RN-14 en M03, DEC-165), incluidas ArchUnit (M05
aislado del resto salvo `recuca-compartido`, séptimo módulo de contexto) y
las dos bases de prueba compartidas con su limpieza de las cuatro tablas
nuevas en orden de FK. Frontend: `tsc --noEmit` limpio y `ng build`
(`--configuration development`) genera los nueve chunks nuevos sin errores
de plantilla ni de tipos.

**No verificado todavía:** `ng test` no se corrió en esta tanda (los
componentes nuevos no tienen specs propios, igual que la mayoría de
pantallas de M02/M03/M04 en tandas previas); ninguna pantalla se abrió en un
navegador real — ni por Sofía, ni por Claude contra un backend real.

**Riesgo asumido.** Las nueve pantallas frontend no tienen prueba automática
ni revisión visual: el riesgo se concentra ahí, no en el backend (378/378 con
HTTP real contra Postgres). El listado de «mis solicitudes de ausentismo» que
falta en `mi-ficha` es una limitación de contrato conocida (ver arriba), no
un olvido — se documenta para decidir en una tanda futura si vale la pena
ampliar `GET /solicitudes/{id}` al titular, como ya se hizo en M03.

**Con esto, M05 queda completo (CU-039 a CU-054).** Sigue M11 (Biblioteca
Documental) según el orden de DEC-147; M07 permanece fuera de alcance por su
dependencia externa.

------------------------------------------------------------------------

## Decisión DEC-167 (24 sep 2026)

*Texto copiado de `Decisiones_DEC-167.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** panel general de ausentismo, primera corrección tras la revisión en navegador de M05.

El número (167) se tomó de `Indice_de_Decisiones`, que registraba 166 decisiones.

---

### DEC-167 — Un solo panel general de ausentismo, con calendario mensual, indicadores, solicitudes pendientes, consolidado y búsqueda de empleado inline, reemplazando tres pantallas separadas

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

------------------------------------------------------------------------

## Decisión DEC-168 (24 sep 2026)

*Texto copiado de `Decisiones_DEC-168.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** defecto real en «Calendario del empleado» — marcación manual cerraba la sesión.

El número (168) se tomó de `Indice_de_Decisiones`, que registraba 167 decisiones.

---

### DEC-168 — `CalendarioDeEmpleado` usaba `(ngSubmit)` sin `FormsModule`/`ReactiveFormsModule`: el botón «Registrar marcación» disparaba además el envío nativo del formulario, recargaba la SPA y perdía la sesión en memoria

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
CU-054, DEC-108 (el token de sesión vive solo en memoria).

**Contexto.** Sofía reportó, con la marcación manual del calendario del
empleado (`/empleados/:id/calendario`), que registrar la devolvía al login
sin guardar nada — «es como si el botón fuera el de cerrar sesión». Dos
hipótesis previas se descartaron con evidencia: no era el servidor de
desarrollo recargando por cambios de archivo (ella reinició todo y persistía)
ni un 401 del backend (se comprobó con Claude en Chrome conectado a su
sesión real: la petición `POST /marcaciones-manuales` respondía **201**,
la fila sí quedaba en `asistencia.marcacion` — es decir, «no se guarda» era
una lectura razonable pero incorrecta de lo que ella veía, porque la
recarga inmediata no dejaba ver la confirmación).

**Causa raíz.** `CalendarioDeEmpleado` (`calendario-de-empleado.ts`) declara
`imports: [RouterLink]` — sin `FormsModule` ni `ReactiveFormsModule` — y su
plantilla envolvía el formulario de marcación manual en
`<form (ngSubmit)="registrarMarcacion()">` con un
`<button type="submit">`. La directiva `NgForm`, que es la que intercepta el
evento `submit` nativo y llama a `preventDefault()` para que Angular pueda
manejarlo con `(ngSubmit)`, solo está disponible cuando el componente
importa `FormsModule` (standalone components no heredan directivas de
ningún módulo que no esté en su propio `imports`, a diferencia de los
módulos clásicos de Angular). Sin `NgForm`, el clic disparaba
`registrarMarcacion()` igualmente —la función sí corría, la petición sí
salía y el backend sí la aceptaba— pero **también** el navegador ejecutaba
el envío nativo del `<form>`, que sin `action` ni `method` declarados
navega por GET a la URL actual: una recarga completa de la SPA. Como el
token de sesión vive **solo en memoria** (DEC-108, nunca en el navegador,
a propósito), esa recarga lo borra sin ningún error visible, y el guardia
de rutas devuelve a `/acceso`.

**Por qué no se vio antes.** Es el único formulario del módulo M05 que usa
señales planas con `(input)` en vez de Angular Reactive Forms
(`formControlName`); todos los demás —`RegistrarNovedad`, `RadicarAusentismo`,
`FichaRapidaDeEmpleado`— importan `ReactiveFormsModule` porque usan
`[formGroup]`, así que `NgForm`/`FormGroupDirective` siempre estuvo
disponible en ellos. Este fue el único con un `<form (ngSubmit)>` «suelto»
sin el módulo de formularios detrás, y el compilador de Angular no lo marcó
como error en este proyecto (no usa `strictTemplates`, así que un enlace de
salida sin directiva que lo reclame no interrumpe el build).

**Corrección.** Se quitó el `<form>` y `(ngSubmit)` por completo:
el contenedor pasó a ser un `<div>` con la misma clase para conservar el
estilo, y el botón cambió a `type="button"` con `(click)="registrarMarcacion()"`
—sin ninguna semántica de formulario nativo que el navegador pueda
interceptar—, mismo patrón que ya usan los diálogos de esta aplicación
(`DialogoConfirmacion` nunca envuelve su contenido en un `<form>`). Se
revisaron los otros 24 archivos del proyecto que usan `(ngSubmit)`: todos
importan `ReactiveFormsModule`, así que el defecto era exclusivo de este
archivo.

**Cómo se diagnosticó.** Con permiso explícito de Sofía, Claude se conectó
a su navegador (Claude en Chrome) e inició sesión él mismo con una cuenta
de prueba —nunca escribió su contraseña, ella inició sesión en la pestaña
que Claude abrió— y reprodujo la acción exacta dos veces: una en el panel
general de ausentismo (`FichaRapidaDeEmpleado`, que sí usa
`ReactiveFormsModule` y **no** falló) y otra en `/empleados/:id/calendario`
(que sí falló, reproduciendo el cierre de sesión al instante). Leer la red
y la consola del propio navegador —no capturas de pantalla sucesivas—
permitió ver que la petición HTTP nunca devolvía 401 y que el patrón
`[vite] connecting… / connected.` en la consola, justo después del clic,
correspondía a una recarga completa de página, no a un error del servidor.

**Verificado:** reproducido el defecto y luego la corrección, ambos en el
navegador real de Sofía contra su backend local: tras el arreglo,
«Marcación manual registrada (CU-054)» aparece en pantalla y la sesión
sigue activa. `tsc --noEmit` y `ng build` limpios. Sin prueba automatizada
nueva: el defecto es puramente de enlace de plantilla (el backend nunca
tuvo nada que ver), y este proyecto no tiene `TestBed` configurado para
pruebas de componentes Angular.

**Riesgo asumido.** Ninguno nuevo. Se documenta como recordatorio para
cualquier formulario futuro basado en señales planas (sin Reactive Forms):
o se importa `FormsModule` para que `(ngSubmit)` funcione de verdad, o se
evita `<form (ngSubmit)>` del todo y se usa `(click)` en un botón
`type="button"`, como quedó aquí.

------------------------------------------------------------------------

## Decisión DEC-169 (24 sep 2026)

*Texto copiado de `Decisiones_DEC-169.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** calendario a color en el calendario propio del empleado.

El número (169) se tomó de `Indice_de_Decisiones`, que registraba 168 decisiones.

---

### DEC-169 — Calendario mensual del propio empleado con color por tipo de novedad y verde para asistencia; el color se repite junto al nombre en los `<select>` de registrar/radicar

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

------------------------------------------------------------------------

## Decisión DEC-170 (24 sep 2026)

*Texto copiado de `Decisiones_DEC-170.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** revisión general de M05 antes de seguir con otro módulo, dos defectos encontrados en vivo.

El número (170) se tomó de `Indice_de_Decisiones`, que registraba 169 decisiones.

---

### DEC-170 — Dos defectos encontrados probando en vivo: el punto de color rompía la búsqueda por teclado del `<select>`, y el historial de novedades mostraba lo más reciente al final

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
CU-040, CU-044, CU-049, DEC-169 (de donde sale el primer defecto).

**Contexto.** Sofía pidió revisar todo lo construido hasta ahora en busca de
fallos antes de seguir con otra cosa. Se hizo una pasada estática (buscando
la misma clase de defecto de DEC-168 y referencias rotas a las rutas
retiradas en DEC-167 — ninguna encontrada) y después una prueba en vivo en
el navegador real de Sofía, con su sesión iniciada por ella, cubriendo
registrar incapacidad, ajustar saldo, adjuntar soporte (subida de archivo
real) y el consolidado general. Dos defectos salieron de esa prueba en
vivo, ninguno de la revisión estática.

**Decisión — dos correcciones.**

**1. El punto de color (●) antepuesto al nombre en los `<select>` de tipo de
novedad (DEC-169) rompía la búsqueda por teclado nativa del navegador.**
Al escribir «Incapacidad» con el `<select>` enfocado, el navegador no
encontraba ninguna opción, porque el texto de cada `<option>` ya no
empezaba por el nombre sino por el carácter «●» — la búsqueda por teclado
de un `<select>` nativo compara desde el primer carácter visible, no
ignora símbolos iniciales. Corrección: se quita el «● » y se deja solo
`[style.color]` tiñendo el texto completo de la opción, sin bullet. El
color sigue apareciendo junto al nombre (es el nombre mismo el que queda
coloreado), pero ya no interfiere con el teclado. Corregido en los tres
`<select>` de DEC-169 (`RegistrarNovedad`, `FichaRapidaDeEmpleado`,
`RadicarAusentismo`).

**2. El historial de novedades mostraba primero lo más antiguo, no lo más
reciente.** `NovedadRepositorio.historialDe()` ya devuelve «de la más
reciente a la más antigua» (su propio javadoc lo dice, CU-049); pero
`AusentismoDelEmpleado` y `FichaRapidaDeEmpleado` aplicaban
`[...h].reverse()` sobre la respuesta, invirtiendo un orden que ya era
correcto. El copiado vino de `ContratosDelEmpleado`, que sí necesita
invertir porque **su** backend (`Contratos.historial()`) devuelve en el
sentido contrario — se copió el patrón sin comprobar que el contrato del
endpoint de origen era distinto. Se descubrió probando en vivo: al
registrar la incapacidad de la pieza 1, quedó al final de la lista en vez
de aparecer arriba. Corrección: se quita `.reverse()` en los dos archivos;
el arreglo de `ContratosDelEmpleado` no se toca, sigue siendo correcto para
su propio endpoint.

**Verificado:** las dos correcciones reproducidas y confirmadas en el
navegador real de Sofía (la búsqueda por teclado encuentra «Incapacidad de
origen común»; la incapacidad recién registrada aparece primero en el
historial). Además, en la misma sesión de pruebas: ajustar saldo (200,
saldo actualizado en pantalla), adjuntar soporte con un archivo real vía
`file_upload` (201, aviso «Soporte adjuntado»), y el consolidado general
(carga y muestra datos reales) — sin defectos nuevos en ninguno de los
tres. `tsc --noEmit` limpio; sin cambios de backend en esta tanda.

**No verificado en esta tanda:** aprobar/rechazar una solicitud pendiente y
radicar como empleado (CU-039) — ninguno de los dos se pudo probar en vivo
porque requieren credenciales de una cuenta de empleado, que Claude no
maneja por regla de seguridad del proyecto. El contrato HTTP de ambos está
cubierto por la suite automatizada (`AusentismoComoAplicacionTest`), y el
mecanismo de diálogo que usa «Aprobar/Rechazar» en el panel general es el
mismo `DialogoConfirmacion` ya confirmado funcionando en «Ajustar saldo»
durante esta misma sesión.

**Riesgo asumido.** Ninguno nuevo.

------------------------------------------------------------------------

## Decisiones DEC-171 a DEC-173 (24 sep 2026)

*Texto copiado de `Decisiones_DEC-171_a_DEC-173.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** arranque de M07 (Control de
asistencia, integración Hikvision), adelantado sobre M11.

Los números (171 a 173) se tomaron de `Indice_de_Decisiones`, que registraba 170
decisiones.

---

### DEC-171 — Se reordena DEC-147: M07 se construye antes que M11

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
DEC-147 (orden del ciclo: M14→M05→M11→M07), RF-ASI-03.

**Contexto.** DEC-147 dejó M07 al final del ciclo precisamente porque
dependía de una confirmación externa que no estaba disponible: el modelo de
API de Hikvision, el método de autenticación y el mapeo de identidad. Sofía
aportó el paquete completo de documentación técnica que el instalador le
entregó (ISAPI, Face Recognition Terminals, Value Series), lo que destraba
esa dependencia antes de lo previsto. M11 (biblioteca documental), en
cambio, no tiene ninguna dependencia externa pendiente y puede esperar sin
ningún costo.

**Decisión.** El orden del ciclo queda M14 → M05 → **M07** → M11.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Mantener el orden de DEC-147 y construir M11 primero | Dejaría sin usar la ventana en la que la dependencia externa de M07 ya está resuelta, y M11 no gana nada por adelantarse: no tiene ningún punto abierto que este momento del proyecto resuelva mejor que otro. |

**Consecuencia.** El total de 8 módulos y 67 casos de uso del ciclo (DEC-097,
confirmado en DEC-147) no cambia; solo el orden de construcción dentro de él.

---

### DEC-172 — RF-ASI-03 parcialmente resuelto a partir de la documentación ISAPI entregada por Sofía

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
RF-ASI-03, CU-057, CU-058, CU-059 (`02_Casos_de_uso/M07_Control_Asistencia.md.docx`),
DEC-052 (precedente de proceso programado que registra su ejecución).

**Contexto.** RF-ASI-03 dejaba tres puntos abiertos, literales en la propia
especificación de M07: el modelo exacto de API (¿OpenAPI de HikCentral, o
ISAPI del dispositivo?), el mecanismo de autenticación, y si el evento trae
la cédula del empleado o solo un identificador interno del dispositivo —
este último decidiendo si CU-058 hace falta o no (su FA-01 ya preveía ambos
casos). Sofía entregó el paquete de documentación oficial del fabricante
para el modelo de terminal instalado (zip `ISAPI_Face Recognition
Terminals_Value Series`, con el manual ISAPI completo, diccionario de
campos, códigos de error y catálogo de tipos de evento). Se leyó el manual
completo (convertido a texto, ~47.000 líneas) buscando específicamente los
tres puntos de RF-ASI-03.

**Decisión — lo que queda resuelto:**

1. **Modelo de API: ISAPI**, no la plataforma OpenAPI de HikCentral. Es
   HTTP+REST; el dispositivo actúa como servidor y el backend de Recuca
   como cliente.
2. **Autenticación: HTTP Digest (RFC 7616)**, con un usuario y contraseña
   propios de cada dispositivo, configurados en el propio terminal — mismo
   patrón de secreto fuera del código que ya exige RF-USR-14 para el resto
   del sistema.
3. **Mecanismo de sincronización: sondeo programado (pull), no notificación
   activa (push).** El manual documenta dos vías — una conexión persistente
   con flujo `multipart` (`POST /ISAPI/Event/notification/subscribeEvent`)
   y un servidor de escucha al que el dispositivo llama
   (`PUT /ISAPI/Event/notification/httpHosts`) — pero también un endpoint
   de búsqueda por rango de fechas y paginación,
   `POST /ISAPI/AccessControl/AcsEvent?format=json`, que admite
   `startTime`/`endTime`, filtro por `employeeNoString` y paginación
   (`searchID`/`searchResultPosition`/`maxResults`/`totalMatches`). Este
   último encaja exactamente con el paso 2 de CU-057 ("consulta los eventos
   posteriores a la última sincronización exitosa") y con el patrón
   `@Scheduled` que ya usan M03 (CU-030), M04 (CU-037) y M05 — sin abrir
   conexiones persistentes por dispositivo ni exponer un puerto de entrada
   nuevo en el backend.
4. **CU-058 (mapeo de identidad) se confirma necesario.** El identificador
   que el dispositivo manda en cada evento (`employeeNo`/`employeeNoString`)
   no lo define Hikvision: lo define quien da de alta a la persona en el
   dispositivo, vía `POST /ISAPI/AccessControl/UserInfo/Record`. Sofía
   confirmó que el terminal ya tiene empleados cargados desde hace tiempo
   por quien lo instaló, con su propio esquema de identificador — no la
   cédula. La simplificación de FA-01 ("si la API entrega directamente la
   cédula, el mapeo es innecesario") no aplica: CU-058 se construye tal
   como lo preveía la especificación original.

**Lo que sigue abierto**, y ya no depende de leer más documentación sino de
información operativa del sitio: cuántos dispositivos hay, su modelo exacto
dentro de la lista de la serie (afecta límites reales de `employeeNo`, que
el manual da como "generalmente" hasta 32 bytes), IP/host de cada uno, y
las credenciales de administrador de cada terminal (destino: `.env`, nunca
el código, RF-USR-14). Se completa antes de las pruebas de integración
reales; no bloquea empezar la construcción del dominio y la aplicación de
M07, que no conocen la red ni el protocolo de transporte.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Notificación activa (push) del dispositivo hacia un puerto de escucha del backend | Exige exponer un puerto de entrada nuevo y mantener el backend alcanzable desde la red del dispositivo en todo momento; el sondeo programado reutiliza exactamente el patrón `@Scheduled` ya probado tres veces en el proyecto, con el mismo resultado funcional para un caso que la propia CU-057 especificó como "cada hora", no en tiempo real. |
| Conexión persistente (`subscribeEvent`) | Mantiene una conexión HTTP abierta por dispositivo indefinidamente; más frágil ante reinicios de red y sin precedente en el resto del proyecto, que no mantiene conexiones salientes de larga duración con ningún otro sistema externo. |

**Consecuencia.** El adaptador de M07 se puede empezar a construir ya:
`recuca-asistencia` (módulo Maven nuevo, dominio y aplicación en Java puro,
sin Spring, siguiendo DEC-057), con un puerto de sincronización que CU-057
consume y un adaptador ISAPI real en `recuca-arranque`. El mapeo de
identidad de CU-058 necesita empleados reales ya registrados en el sistema
(su propia precondición), así que se prueba con datos de prueba hasta que
Sofía tenga empleados reales cargados en M02.

**Riesgo asumido.** El límite real de longitud y caracteres de `employeeNo`
depende del modelo exacto de terminal instalado, que todavía no se
confirmó contra la lista de la Value Series. Se verificará con
`GET /ISAPI/AccessControl/capabilities` contra el dispositivo real antes de
dar por cerrada la integración.

---

### DEC-173 — CU-058 construido (sin el paso 7); CU-057 y CU-059 quedan bloqueados por una pregunta sin responder

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
CU-057, CU-058, CU-059, DEC-172, comentarios de `asistencia.mapeo_identidad`,
`asistencia.marcacion` y `asistencia.evento_acceso_no_resuelto` (V6,
preexistentes desde el esquema físico original).

**Contexto.** Antes de escribir código se confirmó que las tres tablas de
M07 (`asistencia.sincronizacion_hikvision`, `asistencia.mapeo_identidad`,
`asistencia.marcacion`, `asistencia.evento_acceso_no_resuelto`) ya existían
en el esquema físico desde `V6__contextos_asistencia_pila_notificaciones.sql`
—como el resto de las 83 tablas de los módulos aplazados o no construidos
(README, «que una tabla exista no significa que el módulo esté
construido»)—, con columnas y comentarios que ya referencian los pasos
exactos de CU-057/CU-058. No hizo falta ninguna migración nueva.

**Decisión — qué se construyó.** Módulo Maven nuevo `recuca-asistencia`
(dominio y aplicación en Java puro, sin Spring, DEC-057). CU-058 completo en
sus pasos 1, 2, 4, 5, 6 y 8, con dos verbos distintos en vez de uno:
`asignar` (camino normal, rechaza con FE-01 si el identificador ya
pertenece `ACTIVO` a **otro** empleado) y `reasignar` (FA-02, acción
deliberada y distinta que el administrador elige a propósito cuando el
dispositivo reutilizó el identificador). `EmpleadosParaMapeo`, puerto
diminuto hacia M02 (DEC-066), valida FE-02 (empleado retirado) sin que M07
dependa de `recuca-empleados`. Nuevo literal de auditoría
`MAPEO_IDENTIDAD_ASIGNADO` (Anexo H, mismo mecanismo que DEC-073/163/166).
Controlador REST en `/api/asistencia/mapeo-de-identidad`, solo
administrador. Compila limpio y las 11 reglas de Clean Architecture pasan
(`ReglasDeArquitecturaTest`).

**Decisión — qué NO se construyó, y por qué.** El paso 3 de CU-058
(identificadores con eventos no resueltos) y el paso 7 (reprocesarlos al
establecer la correspondencia) quedan sin construir, igual que CU-057
entero y CU-059. Los tres dependen de una pregunta que ni la documentación
ISAPI ni la especificación de M07 responden: **cómo se determina si un
evento del dispositivo es `ENTRADA` o `SALIDA`.** El manual ISAPI describe
un campo opcional `attendanceStatus` (`checkIn`/`checkOut`/`breakOut`/...)
que solo existe si el terminal está configurado en modo de asistencia con
botones en pantalla; sin él, la única fuente posible es que Recuca infiera
el tipo por alternancia dentro del día, que es lo que insinúa el lenguaje
de CU-059 («empareja las marcaciones de entrada con sus salidas
correspondientes») pero que la especificación de CU-057 nunca lo dice
explícitamente. No se adivinó una respuesta: construir el sincronizador
sobre un supuesto no confirmado escribiría marcaciones con el tipo
equivocado de forma silenciosa, exactamente la clase de defecto que
`evento_acceso_no_resuelto` (tabla propia, no marcación con empleado nulo)
ya evita en su propio diseño por el mismo motivo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Suponer alternancia (primera marcación del día = ENTRADA, siguiente = SALIDA) y seguir | Es plausible, pero es una decisión de negocio, no una inferencia técnica: si el terminal si expone `attendanceStatus`, ignorarlo desecharía información real que el propio dispositivo ofrece. Adivinar aquí es más caro de deshacer que preguntar. |
| Construir CU-057 completo dejando `tipo` con un valor por defecto | `asistencia.marcacion.tipo` es `NOT NULL` con `CHECK IN ('ENTRADA','SALIDA')`: un valor por defecto sería un dato inventado, justo lo que CU-059 FE-01/FE-02 prohíben explícitamente para las horas trabajadas. |

**Consecuencia.** CU-058 es utilizable de forma independiente en cuanto
existan empleados reales y un identificador de dispositivo que asignarles,
sin esperar a CU-057. El siguiente paso de M07 es una única pregunta a
Sofía —si el terminal muestra botones de entrada/salida al momento de
marcar, o si reconoce el rostro sin más— antes de escribir el
sincronizador.

**Riesgo asumido.** Ninguno nuevo: no hay código de sincronización escrito
todavía que pueda estar mal.

------------------------------------------------------------------------

## Decisiones DEC-174 a DEC-181 (24 y 25 sep 2026)

*Texto copiado de `Indice_de_Decisiones.md, Bloque 35`.*

Estas ocho decisiones se tomaron durante la construcción de M07 y se registraron directamente como filas del Bloque 35 de `Indice_de_Decisiones.md`, sin extracto propio. **El texto de cada fila es su texto completo**; se copia aquí sin redactarlo de nuevo.

### DEC-174

**Fecha:** 24 sep · **Estado:** Aceptada · decisión de Sofía, registrada · pendiente de construir en CU-057

Se resuelve la pregunta de DEC-173: el terminal solo reconoce el rostro, sin botones de entrada/salida en pantalla (confirmado por Sofía). `ENTRADA`/`SALIDA` se infieren por alternancia cronológica dentro del día local de cada empleado, contando solo marcaciones de origen DISPOSITIVO (MANUAL no se mezcla, INV-MAR-02)

### DEC-175

**Fecha:** 24 sep · **Estado:** Aceptada · decisión de Sofía, registrada · sin código de CU-057 escrito todavía, nada que deshacer

**Corrige parcialmente DEC-172**: el terminal no está en la red donde corre ni correrá el backend, y no hay nadie en el sitio que pueda habilitar acceso directo (VPN, redirección de puertos). CU-057 habla con la plataforma de Hikvision que administra el dispositivo, vía su OpenAPI con AppKey/AppSecret, no ISAPI directo al terminal

### DEC-176

**Fecha:** 24 sep · **Estado:** Aceptada · a partir de la guía del desarrollador del fabricante (búsqueda web, sin el PDF oficial todavía) · pendiente: confirmar con la guía oficial si Sofía la consigue

Precisión de DEC-175: la URL que usa Sofía (`hik-connect.com/.../portal`) identifica el producto como **Hik-Connect for Teams / HikCentral Connect** (servicio en la nube de Hikvision), no HikCentral Professional on-prem. Autenticación de dos pasos documentada: `POST /api/hccgw/platform/v1/token/get` con appKey+secretKey devuelve un `accessToken`, que viaja luego en la cabecera `Token` (no `Bearer`) de cada solicitud

### DEC-177

**Fecha:** 24 sep · **Estado:** Aceptada · a partir de la guía oficial · pendiente de construir, se confirma empíricamente con los primeros eventos reales

Sofía consiguió la guía oficial (`Hik-Connect for Teams OpenAPI Developer Guide_V2.15.500`, TPP) y confirma DEC-176. Endpoint de sincronización: `POST /api/hccgw/acs/v1/event/certificaterecords/search` (rango de fechas, paginación, filtro por `personIds`), `recordGuid` como clave de idempotencia. Matiz que **corrige parcialmente DEC-174**: el evento trae un campo `direction` (0-sin dato, 1-entrada, 2-salida) propio del punto de acceso, no del botón en pantalla que Sofía confirmó que no existe; con un solo dispositivo es incierto si ese punto está configurado con dirección. CU-057 debe preferir `direction` cuando no sea 0, y solo caer en la alternancia cronológica de DEC-174 cuando `direction` no traiga dato

### DEC-178

**Fecha:** 25 sep · **Estado:** Aceptada · construida y verificada con datos reales (67 eventos recibidos, 14 incorporados correctamente, 53 conservados como no resueltos de personas aún no registradas en Recuca) · sin CU-058 pasos 3/7 (reprocesar no resueltos) ni CU-059 todavía

CU-057 construido y probado contra la cuenta real de Hik-Connect y dos empleados reales (Sofía Pérez Vanegas y Mariana Orozco Montilla), con sesión de Sofía vía Claude en Chrome. `direction` llega `0` en el 100% de los eventos reales de esta semana (confirma DEC-177: el terminal no tiene botones en pantalla, tal como Sofía había dicho): la alternancia cronológica de DEC-174 es la que realmente decide `ENTRADA`/`SALIDA`. Defecto propio atrapado antes de dar el caso de uso por bueno: la API entrega `recordList` en orden **descendente** (más reciente primero), no documentado por la guía; sin ordenar antes de procesar, la alternancia y el avance de la marca por bloque (FE-04) quedaban invertidos — corregido ordenando por `ocurridoEn` en el adaptador. Un día con una sola marcación (Sofía, varios días de esta semana) se guarda como `ENTRADA` sin inventar la salida, tal como pide CU-059 FE-01

### DEC-179

**Fecha:** 25 sep · **Estado:** Aceptada · construida y verificada en el navegador real de Sofía contra datos reales (par completo y par con «--») · tsc/ng build limpios

CU-059 (horas trabajadas), su parte visible: `CalendarioDeEmpleado` empareja entrada/salida del día seleccionado y de la lista mensual, mostrando la hora de cada una (zona horaria fija de Colombia, no la del navegador) y la duración cuando el par está completo; un lado sin registrar se muestra «--», nunca inventado (FE-01/FE-02, funciones puras `emparejarMarcacionesDelDia`/`formatearHora`/`formatearDuracion` en `nucleo/ausentismo.ts`). No es CU-059 completo: el cálculo vive en el frontend sobre datos que el backend ya entregaba, sin caso de uso ni prueba propia en `recuca-asistencia` todavía

### DEC-180

**Fecha:** 25 sep · **Estado:** Aceptada · construida y probada con datos reales: `GET /pendientes` devolvió los 13 identificadores reales sin mapear; reprocesamiento probado con el empleado de prueba (id 3) y un identificador de un solo evento, verificado en la base y revertido para no mezclar datos de prueba con reales · 11/11 reglas de arquitectura en verde

CU-058 se completa (pasos 3 y 7): `EventoAccesoNoResueltoRepositorio` gana `listarIdentificadoresPendientes`/`listarPorIdentificador`/`marcarIncorporado`; `IncorporadorDeEventoComoMarcacion`, colaborador nuevo compartido con CU-057, reprocesa los eventos no resueltos al asignar/reasignar. `asignar`/`reasignar` devuelven ahora cuántos eventos se reprocesaron. CU-059 se deja tal como está (DEC-179): construir su versión en el backend se aplaza hasta que un segundo consumidor lo necesite (decisión de Sofía)

### DEC-181

**Fecha:** 25 sep · **Estado:** Aceptada · construida y verificada por captura de pantalla contra el archivo real · pendiente: construir la pantalla Angular a partir de este wireframe

Wireframe de CU-058 en Figma (archivo «Recuca — Sistema de RRHH y SST», página Fundaciones): cuatro secciones — identificadores pendientes con «Resolver» (paso 3), formulario de asignación con el estado de error real de FE-01 y la acción distinta de reasignar (FA-02), y la tabla de empleados con su identificador o insignia «Sin asignar» (paso 2). Construido con las Variables reales del archivo (Color, Espaciado, Radio, Tipografía) y los 9 estilos de texto publicados — nada de color ni tamaño sueltos. Sin componentes de botón/tabla propios en el archivo (solo existían las fundaciones): se construyeron a mano siguiendo las mismas variables, no importados de una librería

------------------------------------------------------------------------

## Decisión DEC-182 (28 sep 2026)

*Texto copiado de `Decisiones_DEC-182.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** FA-02 de CU-031 en M04 —
registrar un contrato histórico, ya terminado, para migración de datos.

El número (182) se tomó de `Indice_de_Decisiones`, que registraba 181 decisiones.

---

### DEC-182 — Se construye FA-02 de CU-031: contrato histórico ya terminado, reutilizando `Contrato.terminar()` sin duplicar reglas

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

------------------------------------------------------------------------

## Decisión DEC-183 (30 sep 2026)

*Texto copiado de `Decisiones_DEC-183.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M10 (SST) — se retira la
dependencia de firma digital (M15/Viafirma) de tres casos de uso; pasan a
apoyarse en la biblioteca genérica (M11).

El número (183) se tomó de `Indice_de_Decisiones`, que registraba 182 decisiones.

---

### DEC-183 — CU-093, CU-101 y CU-105 dejan de depender de CU-122 (M15, firma digital): firma en físico, constancia adjunta como archivo en la biblioteca (M11)

**Estado:** Aceptada · **Fecha:** 30 de septiembre de 2026 · **Trazabilidad:**
RF-SST-14, RF-SST-20, RF-SST-08, RF-BIB-02, DEC-097 (mismo criterio aplicado
antes a M04), DEC-147 (SST se cubre con acceso documental básico de M11, no
con un sistema de gestión de SST completo).

**Contexto.** Sofía recibió la lista de precios 2026 de Viafirma (el
proveedor de firma digital que M15/CU-122 da por sentado) y encontró tres
problemas concretos antes de comprometerse: el modelo de precios exige saber
el volumen mensual de firmas para elegir plan, y ese volumen no se conoce
—la única cifra que circulaba, «25 al mes», se la dijeron de pasada y no
sale de contar nada—; la letra chica de Viafirma cuenta cada envío como
*(documentos × firmantes)* redondeado al múltiplo de 10 más cercano, así que
un solo documento con un firmante ya consume 10 «solicitudes» — el costo
real es entre 5 y 10 veces mayor de lo que la tabla de precios sugiere a
simple vista; y firma digital es un compromiso legal nuevo, no solo una
función más, que ella sola no puede evaluar sin respaldo jurídico.

Revisando qué documentos de SST dependían de esto, aparecieron tres casos de
uso de M10 —ninguno señalado por Sofía, encontrados releyendo la
especificación— que enrutaban su constancia de firma al flujo genérico de
M15 (CU-122) como **flujo alternativo, no obligatorio**: CU-093 (comunicado
de evaluación médica al empleado, FA-02), CU-101 (acta de comité, FA-01) y
CU-105 (sanciones y comunicados de SST, FA-01). Los tres son exactamente
«lo médico y todo eso que se puso para firmar» que motivó la duda original.

**Decisión.** En los tres casos de uso, la firma deja de ser un flujo hacia
M15/Viafirma y pasa a ser: el documento se firma en físico, y el
administrador adjunta el documento firmado (escaneado) como archivo — en la
biblioteca genérica de M11 (CU-109, subir/versionar), el mismo patrón que
M10 ya usa para el plan de saneamiento, el plan de emergencias, el
profesiograma y la estructura documental PHVA (ver M11, «Dependencias hacia
otros módulos»). No es una construcción nueva: es dejar de enrutar hacia un
módulo (M15) que tampoco está construido, hacia otro (M11) que ya estaba
previsto como el mecanismo genérico de almacenamiento de SST.

Cambios concretos en `M10_Sistema_Gestion_SST.md.docx`:
1. CU-093 FA-02 («Entrega con firma») → «Entrega con constancia de recibido»: firma física + archivo adjunto en biblioteca, en vez de flujo hacia CU-122.
2. CU-101 FA-01 («Acta con firma de los participantes») → «Acta con constancia de aprobación en físico», con el mismo cambio.
3. CU-101, criterio de aceptación 3: «admite firma digital de los participantes» → «admite adjuntar la constancia de firma física… como archivo en la biblioteca (M11)».
4. CU-105 FA-01: el cuerpo cambia de «lo envía al flujo de firma digital» a «el empleado lo firma en físico y el administrador adjunta el documento firmado a la biblioteca».
5. CU-105, criterio de aceptación 2: «mediante firma digital» → «firmada en físico, como archivo».
6. La línea de dependencias del módulo pierde «· las firmas usan CU-122 (M15)».

**Lo que no cambia.** M15 (Firma Digital) sigue existiendo como módulo de
diseño para cuando el proyecto decida construirlo — esta decisión no lo
elimina, solo deja de darlo por sentado en estos tres flujos de M10. CU-034
a CU-036 de M04 (contratos) siguen fuera de alcance por DEC-097, sin cambio:
esa es una pieza distinta (el contrato en sí, no un acta o un comunicado) y
no se tocó aquí.

**Consecuencia sobre el estimado de volumen de Viafirma.** Una parte de las
«25 firmas al mes» que se habían mencionado por encima correspondía
probablemente a estos tres flujos de SST — con este cambio, esa parte ya no
necesita Viafirma en absoluto, no solo se aplaza. Reduce el volumen real que
habría que cotizar, aunque el número exacto sigue pendiente de contar (ver
la nota de la reunión con el jefe de Sofía, fuera de este documento).

**Verificado:** los seis cambios se aplicaron directamente sobre el `.docx`
(desempaquetado, editado el XML, re-empaquetado) y se validó que la
estructura del documento no se rompió (872 párrafos antes y después,
`validate.py` en verde) y que el texto quedó legible al reexportar con
`pandoc`. Sin cambio de código: M10, M11 y M15 no están construidos
todavía, así que no hay suite de pruebas que correr.

**No verificado todavía por Sofía:** revisión de la redacción exacta de los
seis cambios en el documento Word.

**Riesgo asumido.** Ninguno nuevo: mismo criterio que DEC-097 (no construir
sobre una dependencia externa sin resolver), aplicado ahora a SST en vez de
a contratos.

------------------------------------------------------------------------

## Decisión DEC-184 (30 sep 2026)

*Texto copiado de `Decisiones_DEC-184.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M07 — pantalla Angular de
CU-058 (mapeo de identidad) a partir del wireframe de Figma de DEC-181, y su
prueba HTTP (hasta ahora inexistente).

El número (184) se tomó de `Indice_de_Decisiones`, que registraba 183 decisiones.

---

### DEC-184 — CU-058 gana pantalla e historia de prueba: el backend de M07 (sin comitear desde la sesión anterior) tenía cero cobertura HTTP y ningún frontend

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

------------------------------------------------------------------------

## Decisiones DEC-185 a DEC-187 (13 oct 2026)

*Texto copiado de `Decisiones_DEC-185_a_DEC-187.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M15 (Firma Digital) completo
— backend con OpenSign autoalojado, las tres pantallas Angular que le faltaban,
y un panel de seguimiento que tampoco existía.

Los números (185 a 187) se tomaron de `Indice_de_Decisiones`, que registraba 184
decisiones.

---

### Contexto común a las tres

M15 no estaba en el recorte de alcance de DEC-097 (ocho módulos, 67 casos de
uso), y la «decisión pendiente de tomar» que este índice registraba desde su
origen —proveedor y costos de firma digital, Viafirma, RF-FIR-03— seguía sin
resolver. Pero dos decisiones posteriores ya habían dejado huecos esperando a
M15: DEC-162 excluyó CU-034/035/036 de M04 («dependen de la firma de M15») y
DEC-183 hizo que los tres flujos de M10 dejaran de enrutar su firma a M15
precisamente porque el modelo de cobro de Viafirma no se podía verificar.

El trabajo llegó en tres tandas separadas, sin que ninguna quedara registrada
aquí hasta ahora:

1. **Backend completo** (sesión previa a esta, sin comitear): módulo
   `recuca-firma`, los tres casos de uso, los adaptadores, la migración V16, y
   una prueba en vivo contra un empleado real. Se decidió usar **OpenSign
   autoalojado** en lugar de contratar Viafirma, lo que resuelve por fin la
   decisión pendiente — pero nadie dejó escrito en su momento el motivo de
   negocio de esa elección (¿costo?, ¿control de los datos?, ¿preferencia por
   software libre?). Se documenta aquí el hecho, no la razón.
2. **Frontend** (sesión siguiente a la del backend): las tres pantallas que el
   backend necesitaba para ser usable sin la consola del navegador, más un
   endpoint de apoyo que resultó faltar.
3. **Revisión y panel de seguimiento** (esta tanda): Sofía pidió revisar todo
   de nuevo y construir el panel de «solicitudes en curso» que la tanda
   anterior había señalado como limitación conocida.

---

### DEC-185 — Backend de M15 completo, con OpenSign autoalojado en vez de Viafirma

**Estado:** Aceptada · **Fecha:** construida en la sesión previa a esta,
registrada el 13 de octubre de 2026 · **Trazabilidad:** RF-FIR-01 a RF-FIR-03,
DEC-162 (M04 espera esta firma), DEC-183 (M10 dejó de esperarla), DEC-097
(AD_HOC compensa la ausencia de CU-034/035/036).

**Decisión.** CU-122 (enviar a firma), CU-123 (actualizar estado) y CU-124
(consultar evidencia) completos, contra **OpenSign autoalojado en Docker**, no
Viafirma. Resuelve la decisión pendiente que este índice registraba desde su
creación.

**Por qué por sondeo y no por webhook.** La instancia autoalojada de OpenSign
no expone webhooks, así que `ActualizarEstadoDeSolicitudesDeFirmaProgramada`
(`@Scheduled`, cada 5 minutos por defecto, configurable) es quien reconcilia el
estado: pregunta por cada solicitud `PENDIENTE_DE_FIRMA`
(`SolicitudDeFirmaRepositorio.pendientesDeActualizacion()`) contra el proveedor
y traduce la respuesta al agregado. Ninguna pantalla tiene ni tendrá una acción
de «marcar como firmado»: la firma ocurre en la página de OpenSign, fuera de
Recuca.

**Piezas nuevas.**
- Módulo Maven `recuca-firma` (dominio + aplicación): `SolicitudDeFirma`
  (agregado), `Firmante`, `EvidenciaDeFirma`, `EstadoDeLaSolicitud` (cinco
  literales: `PENDIENTE_DE_FIRMA`, `FIRMADO`, `RECHAZADO`,
  `CANCELADA_POR_RETIRO`, `FALLIDA`), `EstadoIndividualDeFirma`. Casos de uso:
  `EnviarDocumentoAFirma`, `ActualizarEstadoDeSolicitudesDeFirma`,
  `ConsultarEvidenciaDeTrazabilidadDeUnaFirma`,
  `CancelarSolicitudesDeFirmaPorRetiro` (mismo patrón RN-14 que M03/M05:
  DEC-165/166).
- En `recuca-arranque`: `EnvioAFirmaControlador` (`POST /api/firma/solicitudes`,
  multipart, solo administrador), `EvidenciaDeFirmaControlador`
  (`GET /api/firma/solicitudes/{id}` admin, `GET /api/firma/mis-firmas`
  empleado — mismo patrón de `EmpleadoControlador.miFicha`: sin id en la ruta
  porque sale de la sesión), `SolicitudDeFirmaAdaptador` (JDBC),
  `ProveedorDeFirmaDigitalOpenSign`, `ActualizarEstadoDeSolicitudesDeFirmaProgramada`.
- `V16__firma_indice_y_tipo_ad_hoc.sql`: índice `ix_firmante_cuenta` (CU-124,
  buscar por `cuenta_acceso_id` no tenía soporte) y amplía
  `ck_solicitud_firma_tipo` con el sexto literal `AD_HOC` — el único
  `documento_tipo` sin tabla real detrás, mientras CU-034/035/036 no existan
  (DEC-097). Las tablas `firma.solicitud_firma`/`firma.firmante` ya existían
  desde V7, sin usar hasta ahora.

**Probado en vivo.** Un contrato real enviado al empleado de prueba
(`empleados.empleado` id 3, «Prueba QA Empleado De Prueba», cuenta
`seguridad.cuenta_acceso` id 3, correo `prueba.qa.empleado@example.test`),
correo de invitación a firmar capturado en MailHog.

**Sin confirmar todavía.** Que el sondeo programado detecte correctamente una
firma real hecha de punta a punta orquestada desde Recuca — solo se probó
OpenSign aislado, sin una pantalla que disparara el envío.

**Motivo de negocio no registrado.** Por qué OpenSign autoalojado en vez de
Viafirma no quedó documentado en el momento de decidirse. Si hace falta para
sustentar el proyecto, confirmarlo con Sofía antes de darlo por sabido.

---

### DEC-186 — M15 gana frontend: tres pantallas y un endpoint de apoyo que faltaba

**Estado:** Aceptada · **Fecha:** 13 de octubre de 2026 · **Trazabilidad:**
CU-122, CU-124, CU-124 FA-03, DEC-089 (la ficha propia sale de la sesión),
DEC-108 (token solo en memoria).

**Contexto.** El backend de DEC-185 llevaba cero pantallas: se había probado
llamando a la API a mano desde la consola del navegador. Sofía pidió
construir las tres que le faltaban, con la instrucción explícita de no tocar
la lógica del backend y de preguntar antes de hacerlo si hiciera falta.

**Hueco real encontrado antes de poder construir la primera.**
`EnvioAFirmaControlador` exige los firmantes como `cuentaAccesoId`, pero
ningún endpoint del frontend traducía un empleado a su cuenta: la ficha, el
listado y la bitácora trabajan con `empleado.id`; el `cuentaAccesoId` solo se
ve una vez, al crearla (CU-003), y nunca más. Planteadas tres opciones a
Sofía, eligió agregar un endpoint de solo lectura. Se construyó con el menor
alcance posible: ningún puerto ni adaptador nuevo (`CuentaAccesoRepositorio.porEmpleado`
ya existía), solo un caso de uso nuevo que lo envuelve
(`ConsultarCuentaDeEmpleado`, en `recuca-seguridad`) y un endpoint
(`GET /api/seguridad/cuentas/empleado/{empleadoId}`, 404 si no tiene cuenta,
mismo `@PreAuthorize` de clase que el resto de `CuentaControlador`).

**Las tres pantallas, en `paginas/firma/` y `paginas/mi-ficha/mis-firmas/`.**
- **`EnviarAFirma`** (CU-122, ruta `/firma/nueva`): sube el PDF, busca
  empleados por cédula o nombre (como CU-042) y agrega firmantes resolviendo
  su `cuentaAccesoId` uno por uno; avisa si la cuenta no existe o está
  deshabilitada. Reactive Forms en todo el formulario, incluida la búsqueda —
  se detectó y corrigió en la misma tanda un uso de `ngModel` que no tenía
  precedente en todo el repositorio (`FormsModule`/`ngModelOptions` no
  aparecen en ningún otro archivo), antes de que Sofía lo viera.
- **`EvidenciaDeFirma`** (CU-124, ruta `/firma/solicitudes/:id`): consulta una
  solicitud por id, sin ninguna acción — la firma ocurre en OpenSign.
- **`MisFirmas`** (CU-124 FA-03, ruta `/mi-ficha/mis-firmas`, sin id: DEC-089):
  lo que la cuenta de la sesión debe firmar o ya firmó. El backend no marca
  en la respuesta cuál firmante es «yo»: la sesión (`nucleo/sesion.ts`) no
  expone el `cuentaAccesoId` propio, solo correo, rol, tipo de sesión y
  expiración. En vez de inventar un rodeo, la pantalla lista todos los
  firmantes de cada solicitud sin resaltar ninguna fila como propia.

**Servicio nuevo `nucleo/firma.ts`**, espejo de `EnvioAFirmaControlador` y
`EvidenciaDeFirmaControlador`, y el método nuevo `Cuentas.porEmpleado` en
`nucleo/cuentas.ts`.

**Verificado.** Backend: `mvnw compile` de `recuca-seguridad`/`recuca-arranque`
limpio, 11/11 reglas de arquitectura (`ReglasDeArquitecturaTest`), pruebas
unitarias de `recuca-seguridad` en verde. Frontend: `ng build --configuration
development` limpio, con los tres `chunk` nuevos confirmados por nombre.
**Sin probarse en un navegador real ni revisado a mano por Sofía todavía.**
Las pruebas de integración completas (`*ComoAplicacionTest`) no corrieron en
esta tanda: exigen un `.env` con variables (`RECUCA_HIKCONNECT_URL`,
`RECUCA_OPENSIGN_*`) que no está cargado en este entorno — condición
preexistente, no introducida por este cambio.

**Riesgo asumido.** Ninguno sobre lo ya construido: el endpoint nuevo es
aditivo y de solo lectura, reusa un método de puerto que ya existía, y no
cambia ninguna regla de `recuca-firma`.

---

### DEC-187 — Panel «Solicitudes en curso»: la puerta de entrada que M15 no tenía

**Estado:** Aceptada · **Fecha:** 13 de octubre de 2026 · **Trazabilidad:**
DEC-185, DEC-186.

**Contexto.** Al revisar todo de nuevo, Sofía pidió construir el panel que
DEC-186 había dejado señalado como limitación conocida: hasta entonces, la
única forma de llegar a la evidencia de una solicitud era conocer de antemano
su id (el que `EnviarAFirma` muestra justo al enviarla) — no existía ningún
listado para el administrador.

**Decisión — reusar, no ampliar el puerto.**
`SolicitudDeFirmaRepositorio.pendientesDeActualizacion()` ya existía y ya
hacía exactamente lo que un panel de seguimiento necesita: todas las
solicitudes `PENDIENTE_DE_FIRMA`, que es lo mismo que el sondeo programado de
CU-123 revisa cada 5 minutos. Se expuso con el menor cambio posible: un
método nuevo en el caso de uso que ya existía
(`ConsultarEvidenciaDeTrazabilidadDeUnaFirma.enCurso()`) y un endpoint nuevo
(`GET /api/firma/solicitudes`, solo administrador) en
`EvidenciaDeFirmaControlador` — **sin tocar el puerto, el adaptador JDBC ni
ninguna regla de `recuca-firma`**. De paso, `RespuestaSolicitudDeFirma` ganó
el campo `enviadaEn` (aditivo), para poder ordenar y mostrar fecha de envío
en el panel.

**Pantalla nueva `SolicitudesEnCurso`** (`paginas/firma/solicitudes-en-curso/`,
ruta `/firma/solicitudes`, antes de `/firma/solicitudes/:id` para que la ruta
literal gane a la variable): lista cada solicitud pendiente con su documento,
fecha de envío y cuántos firmantes ya firmaron, con enlace a la evidencia de
cada una y un botón para enviar un documento nuevo. La entrada de navegación
del administrador «Enviar a firma» se reemplazó por «Solicitudes de firma»,
que ahora lleva primero al panel — enviar sigue siendo un botón, no una
entrada de menú aparte.

**Deliberadamente solo «en curso», no «todas».** `EvidenciaDeFirmaControlador`
sigue sin un listado general; lo que un panel de seguimiento necesita es la
cola de lo que falta por resolver, no el historial completo. Si más adelante
hace falta ver solicitudes ya firmadas, rechazadas o fallidas sin conocer su
id, eso es un endpoint nuevo, no una ampliación de este.

**Verificado.** Backend: `mvnw compile` de `recuca-arranque` limpio tras el
cambio del controlador, 11/11 reglas de arquitectura. Frontend: `ng build`
limpio, con el `chunk` `solicitudes-en-curso` confirmado. **Sin probarse en
un navegador real ni revisado a mano por Sofía todavía.**

**Sigue sin confirmarse** (ya señalado en DEC-185 y repetido aquí porque sigue
abierto): que el sondeo programado detecte una firma real hecha de punta a
punta orquestada desde estas pantallas.

**Riesgo asumido.** Ninguno: el cambio en `EvidenciaDeFirmaControlador` es
aditivo (un campo nuevo en la respuesta, un endpoint nuevo), y el método nuevo
del caso de uso delega en una consulta que ya existía y ya se ejercitaba desde
el sondeo programado.

------------------------------------------------------------------------

## Decisiones DEC-188 a DEC-189 (14 oct 2026)

*Texto copiado de `Decisiones_DEC-188_a_DEC-189.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** el documento que se envía a
firma, o que respalda un contrato, queda guardado de verdad en el sistema — no
solo enviado a un tercero (M15) ni solo registrado de nombre (M04).

Los números (188 a 189) se tomaron de `Indice_de_Decisiones`, que registraba 187
decisiones.

---

### Contexto común a las dos

Hasta ahora, M15 enviaba los bytes del documento a OpenSign y no guardaba
ninguna copia propia: si el proveedor se caía o se reinstalaba, el documento
que alguien había firmado no quedaba en ningún lado de Recuca. Y M04
(contratos) solo registraba de qué tipo era un contrato y sus fechas — nunca el
archivo real. Sofía pidió cerrar las dos cosas, en sesiones distintas:

1. **M15** (sesión anterior a esta): que el documento enviado a firma quedara
   guardado, y que antes de enviarlo el sistema preguntara bien de qué tipo es
   (DEC-188).
2. **M04** (esta sesión): que el propio módulo de contratos tuviera dónde subir
   el documento real del contrato, no solo registrar su tipo — con la
   instrucción explícita de no asumir nada y preguntar cualquier duda antes de
   tocar código (DEC-189).

---

### DEC-188 — M15 guarda copia propia del documento y resuelve su tipo por tres vías

**Estado:** Aceptada · **Fecha:** construida en la sesión previa a esta,
registrada el 14 de octubre de 2026 · **Trazabilidad:** RF-FIR-01, RF-CON-04,
DEC-155 (patrón `AlmacenDeArchivos`/`ArchivoAlmacenado`), DEC-185 (backend base
de M15), DEC-097 (CU-034/035/036 siguen fuera de alcance).

**Decisión.** Migración V17 (aditiva, nula en solicitudes anteriores): seis
columnas nuevas en `firma.solicitud_firma` — `nombre_documento` y el quinteto
`archivo_*`. `EnviarDocumentoAFirma` ahora guarda el archivo con
`AlmacenDeArchivos.guardar("firma", …)` **antes** de llamar al proveedor (para
no perderlo si el envío falla, CU-122 FE-03) y lo pasa tanto a la solicitud
`ENVIADA` como a la `FALLIDA`.

`EnvioAFirmaControlador` resuelve `documentoTipo`/`documentoId` por tres vías
mutuamente excluyentes, sin que M15 dependa de `documental` ni de `contratos`
para obtener los bytes (Arquitectura.md §3 — el orquestador es
`recuca-arranque`, el único punto permitido de depender de ambos a la vez):

- **Catálogo** (`tipoDocumentoId` + `empleadoId`): el archivo se guarda primero
  como un documento real del empleado vía `CargarDocumentoDeEmpleado` (CU-021);
  por eso aparece después en «Documentos» de su ficha. `documentoTipo` queda en
  `DOCUMENTO_EMPLEADO`.
- **Contrato** (`documentoTipo=CONTRATO` + `documentoId`): el id debe ser un
  contrato real ya existente del empleado.
- **Otro:** `AD_HOC`, sin tipo de catálogo ni contrato — el punto de entrada
  manual que sostiene DEC-097 mientras CU-034/035/036 no existan.

**Hallazgo colateral, corregido en el mismo acto.** Investigando un 500 real en
vivo (el stack de Docker de OpenSign se había caído, nada que ver con el
código), se encontró que `ProveedorDeFirmaDigital.FalloDelProveedor` no tenía
`@ExceptionHandler` propio: caía en el genérico y devolvía un 500 opaco
("Error interno") en vez de un mensaje útil. Se agregó un manejador dedicado
en `ManejadorDeErrores` → 502, código `PROVEEDOR_DE_FIRMA_NO_DISPONIBLE`, sin
exponer la URL interna del proveedor en el mensaje.

**Verificado.** Compilación completa, ArchUnit, pruebas unitarias de
`recuca-firma`/`recuca-documental`/`recuca-seguridad`, `ng build` del frontend
— todo limpio, en la sesión previa a esta.

**Riesgo asumido.** Sin revisión manual de Sofía en un navegador todavía; no se
ha confirmado en vivo que el sondeo programado detecte una firma real disparada
desde la pantalla de tres modos.

---

### DEC-189 — M04 gana el documento real del contrato

**Estado:** Aceptada · **Fecha:** 14 de octubre de 2026 · **Trazabilidad:**
RF-CON-01, RF-CON-02, RN-03, DEC-155 (mismo patrón de archivo), DEC-162 (M04
simplificado), DEC-097 (CU-034/035/036 siguen fuera de alcance), DEC-188
(mismo patrón aplicado primero en M15).

**Punto de partida.** Sofía pidió: «el documento necesito que quede en el
sistema […] no asumas nada, pregúntame cualquier duda». Antes de tocar código
se resolvieron tres puntos genuinamente ambiguos, con preguntas explícitas:

1. **Periodo laboral.** Su mensaje decía que, al generar un contrato nuevo
   sobre alguien que ya tiene uno, «se abre un nuevo periodo laboral» — pero
   CU-032 (renovar) nunca abre un periodo laboral nuevo, se queda en el mismo
   (el periodo laboral es el vínculo laboral completo del empleado, M02, no
   algo por contrato). **Confirmado:** describía la renovación ya existente,
   sin cambiar el modelo de M02.
2. **Alcance.** **Confirmado:** solo adjuntar el archivo ya redactado, sin
   reabrir CU-034/036 (generación desde plantilla, administrar plantillas).
3. **Vínculo con M15.** La pantalla «Enviar a firma» (modo Contrato) ya existía
   y pedía subir el archivo de nuevo, porque M04 no guardaba ninguno.
   **Confirmado:** cuando el contrato elegido ya tiene archivo propio, se
   pregunta en pantalla si usarlo o subir uno distinto — sin automatizarlo.

**Decisión.** Migración V18 (aditiva, nula en contratos anteriores): el mismo
quinteto `archivo_*` en `contratos.contrato` — **no** en
`contratos.documento_contrato`, que exige `version_plantilla_id NOT NULL` y
sigue atada a la generación desde plantilla (CU-034/036, fuera de alcance);
tocar esa tabla habría significado reabrir parte de esas historias de usuario
sin que Sofía lo pidiera.

`RegistrarContrato` (CU-031) y `RenovarContrato` (CU-032) aceptan ahora un
archivo opcional: si llega, se guarda con `AlmacenDeArchivos` antes de
persistir el contrato, igual que en M15. `Contrato.renovarComoNuevo` solo
asigna el archivo nuevo al contrato renovado — el anterior conserva el suyo
sin cambios. `ContratoControlador.registrar`/`renovar` pasan de JSON
(`@RequestBody`) a multipart (`@RequestParam`, archivo opcional), mismo
patrón que `EnvioAFirmaControlador`. Nuevo endpoint de solo lectura,
`GET /api/contratos/{id}/descargar` (404 si el contrato no tiene archivo
propio), y un método nuevo en el caso de uso de solo lectura ya existente
(`ConsultarHistorialDeContratos.porId`) para que el controlador no dependa
directamente del repositorio.

En el frontend: «Registrar contrato» y «Renovar contrato» ganan un campo de
archivo opcional; la tarjeta «Contratos» de la ficha ofrece «Descargar
documento» cuando aplica; y «Enviar a firma» (modo Contrato), al elegir un
contrato con archivo propio, pregunta explícitamente si usarlo (lo descarga y
lo reenvía como si el administrador lo hubiera subido de nuevo, sin tocar
ningún caso de uso ni puerto de M15) o subir uno distinto.

**Verificado.** Compilación completa (`recuca-compartido`, `recuca-contratos`,
`recuca-arranque`, con pruebas), 11/11 reglas de ArchUnit, `ng build` del
frontend — todo limpio. `ContratosComoAplicacionTest` ganó dos pruebas nuevas
(subir el documento real al registrar y descargarlo; un contrato sin archivo
no se descarga, 404) y las tres existentes que usaban `@RequestBody` se
migraron a multipart.

**Riesgo asumido.** La prueba de integración por HTTP
(`ContratosComoAplicacionTest`, Testcontainers) no se pudo ejecutar en esta
sesión: Docker Desktop no estaba activo en esta máquina, y no se arrancó sin
que Sofía lo pidiera. Tampoco hay revisión manual en navegador todavía. La
migración V18 y todo el código de esta tanda **no están desplegados**: falta
que Sofía reinicie el backend (instrucción vigente desde el incidente de
memoria de una sesión anterior: no reiniciarlo sin que lo pida).

------------------------------------------------------------------------

## Decisiones DEC-190 a DEC-196 (19 oct a 9 nov 2026)

*Texto copiado de `Decisiones_DEC-190_a_DEC-196.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de M11, segunda
revisión de M15/M07/M04 y las ampliaciones que Sofía pidió en noviembre
después de usar el sistema con datos reales.

Los números (190 a 196) se tomaron de `Indice_de_Decisiones`, que registraba
189 decisiones.

> **Por qué este documento se escribió después (12 nov 2026).** Las seis
> tandas de código que aquí se registran (commits `9cc2b2b`, `824da9c`,
> `a966453`, `a118d00`, `79bb8a4` y `ec9b0d2`) se comitearon con un mensaje
> detallado, pero **sin decisión en `06_Decisiones` ni fila en el índice**. Es
> la misma clase de deuda que DEC-185 ya había tenido que pagar. Se
> reconstruyeron leyendo los mensajes de commit, las migraciones V19 a V25 y
> el javadoc de cada caso de uso; nada de lo que sigue se dedujo sin esa
> fuente. Sofía confirmó el 12 nov que revisó a mano, en el navegador y contra
> su backend real, todo lo construido hasta esa fecha (M03, M04, M05, M07,
> M11, M14 y M15 de punta a punta).

---

### DEC-190 — M11 completo, y segunda revisión de M15, M07 y M04 (19 oct)

**Contexto.** M11 (Biblioteca documental genérica) era el último de los ocho
módulos comprometidos en DEC-097 sin construir. Al mismo tiempo, M15, M07 y
M04 llevaban semanas de trabajo sin comitear (DEC-185 a DEC-189), y antes de
comitearlo se hizo una revisión completa con pruebas en vivo.

**Decisión — M11.**

- Módulo nuevo `recuca-biblioteca` (dominio + aplicación) y su adaptador de
  persistencia en `recuca-arranque`, sobre las tablas que el esquema ya tenía
  desde V7 (`biblioteca.*`).
- **CU-107** (`AdministrarBibliotecas`): crear una biblioteca crea también su
  carpeta raíz, en la misma transacción. Renombrar, desactivar y reactivar.
- **CU-108** (`GestionarCarpetas`): subcarpetas, renombrar, mover (con la
  comprobación de ciclos en la aplicación, porque `ck_carpeta_autoref` solo
  impide ser padre de sí misma), retirar de la vista y **restaurar** una
  carpeta retirada (FA-03, añadido en la revisión del 19 oct; antes solo se
  podía restaurar una versión de archivo).
- **CU-109** (`GestionarArchivos`): subir y descargar, versionando en lugar
  de sobrescribir (FA-01). El formato se valida por contenido, como en M03.
  **FA-03 (exportar una carpeta completa) y FA-04 (importar una estructura
  comprimida) no se construyeron**: son la vía de migración desde Google
  Drive, no el uso diario, y hacerlas atómicas es un caso de uso en sí mismo.
- **CU-110** (`ConsultarVersionesDeArchivo`): historial de versiones;
  restaurar inserta una versión nueva que apunta al mismo archivo almacenado,
  nunca revierte (INV-VAR-02).
- Todo `/api/biblioteca/**` es solo administrador (DEC-039).
- Frontend: `/biblioteca` (listado) y `/biblioteca/carpetas/:id` (explorar,
  subir, descargar, versiones, retirar y restaurar).

**Decisión — revisión de M15.** Envío con **orden secuencial** opcional de
firmantes (`SendinOrder` + `SendInOrderStrict` de OpenSign: nadie puede
finalizar su firma antes que el anterior; *corregido el 12 nov tras la prueba
en vivo, DEC-199: todos reciben la invitación de Recuca al enviar, y OpenSign
reenvía la del siguiente cuando firma el anterior*); **cancelación real** de las solicitudes pendientes cuando
se retira un firmante (`CancelarSolicitudesDeFirmaPorRetiro`, RN-14, sin
bloquear el retiro); corrección de un bucle que marcaba como rechazados a
todos los firmantes cuando uno rechazaba.

**Decisión — revisión de M07.** La primera sincronización sin marca previa
responde 409 con código en vez de 500; se distingue un fallo real de «API no
disponible»; la tarea programada **notifica** (no solo registra en la traza)
cuando no puede correr; un registro malformado de Hik-Connect se descarta sin
tumbar la página; la petición de mapeo se valida (antes, 500 con `empleadoId`
faltante).

**Decisión — revisión de M04.** Si el registro del contrato fallaba después
de guardar el archivo, el archivo quedaba huérfano en el almacén: ahora se
guarda solo después de que pasan las validaciones de dominio, justo antes del
INSERT, lo que reduce esa ventana a un rechazo de `ex_contrato_sin_traslape`
(no la elimina: no hay borrado compensatorio del archivo). Se corrigió el mapeo JPA de `archivo_hash` (`char(64)` en la base,
`varchar` en Hibernate), que impedía arrancar el backend.

**Otros.** `01_semilla_administrador.sql` deja de llevar los datos reales del
administrador semilla: quedan valores de ejemplo que se editan antes de
ejecutarlo. La fórmula de duración de `ausentismo.ts` tenía un desfase de una
hora.

**Estado.** Aceptada · construida, probada en vivo y comiteada el 19 oct
(`9cc2b2b`) · revisada a mano por Sofía (confirmado el 12 nov).

---

### DEC-191 — `SANCION_DISCIPLINARIA` y documento «Otro» en CU-021 (5 nov)

**Contexto.** Dos huecos que Sofía encontró usando el sistema con su propio
trabajo: una suspensión disciplinaria no tenía dónde registrarse sin
forzarla como `PERMISO` o `AUSENCIA_INJUSTIFICADA`, y un documento suelto que
no vale la pena meter al catálogo de tipos no se podía cargar.

**Decisión.**

1. **V19** añade el tipo de novedad `SANCION_DISCIPLINARIA` (M05), con su
   código de reporte de tres dígitos por tipo. Aditiva: solo amplía el CHECK.
2. **V20** permite cargar un documento de empleado **«Otro»** (CU-021): sin
   tipo del catálogo administrable, solo con un nombre libre.
   `tipo_documento_id` pasa a admitir nulo. Cada carga «Otro» nace como
   documento nuevo, nunca como versión de otro, porque no hay tipo con el
   cual encontrar «el vigente de ese tipo».
3. De paso: un `EstadoDeCarga` compartido en el frontend corrige, en un solo
   sitio, el defecto de DEC-131 (una respuesta vieja aplicada tras navegar)
   que antes se repetía pantalla por pantalla; y varios huecos de revisión en
   `SolicitudDeFirmaAdaptador` y `CargarDocumentoDeEmpleado`.

**Estado.** Aceptada · decisión de Sofía · comiteada el 5 nov (`824da9c`).

---

### DEC-192 — CU-058 vuelve a un solo dispositivo activo por empleado (5 nov)

**Contexto.** DEC-184 había dejado escrito que «el dominio permite» que un
empleado tenga más de un mapeo `ACTIVO` a la vez, y la revisión de DEC-190
hizo que la pantalla de CU-058 los mostrara todos. Sofía lo revirtió: en
Recuca, un empleado tiene un solo dispositivo.

**Decisión.** `asignar()` retira también el mapeo anterior **del empleado**
(antes solo el del identificador). **V22** añade `uq_mapeo_empleado_activo`
(INV-MAP-02), espejo exacto de `uq_mapeo_identificador_activo`, para que lo
impida la base y no solo la aplicación. La configuración vuelve a un
`identificadorDispositivo` singular.

**Sustituye parcialmente a DEC-184** en ese único punto: lo demás de DEC-184
(pantalla, pruebas, limpieza entre pruebas) sigue vigente.

**Hallazgo de la misma tanda (`a966453`).** `MapeoDeIdentidadComoAplicacionTest`
nunca había corrido sus 14 pruebas de verdad: la limpieza compartida entre
pruebas no conocía el esquema `biblioteca` y una fila colgada tumbaba en
`@BeforeAll` a las 12 clases que corrían después. Corregido, y con él
aparecieron el desacople de este punto y cuatro columnas de V17 sin
`COMMENT ON COLUMN` (V21, encontradas por `MigracionesTest.todoEstaDocumentado()`).

**Estado.** Aceptada · decisión de Sofía · comiteada el 5 nov (`a966453`, `a118d00`).

---

### DEC-193 — «Otro» también al solicitar un documento, CU-022 y CU-024 (9 nov)

**Contexto.** DEC-191 permitió **cargar** un documento «Otro», pero no
**pedirlo**: toda solicitud de carga exigía un tipo del catálogo.

**Decisión.** **V23**: en `empleados.solicitud_habilitacion`,
`tipo_documento_id` admite nulo y se añade `nombre_documento`. Un CHECK nuevo
exige **exactamente uno** de los dos. El nombre lo fija quien pide, porque
quien carga (CU-023) no diligencia nombre ni vencimiento (RF-DOC-03). Enviar
los dos a la vez se rechaza con 409 en vez de descartar uno en silencio
(hallazgo de revisión). Vale para el administrador (CU-022) y para el
empleado que pide su propio documento (CU-024). La búsqueda «¿cómo se llama
este tipo, o es Otro?», repetida en cinco pantallas que ya empezaban a
desincronizarse, quedó en una sola función (`nombreDeTipoDeSolicitud`).

**Estado.** Aceptada · decisión de Sofía · comiteada el 9 nov (`79bb8a4`) ·
verificada en vivo contra el backend de Sofía.

---

### DEC-194 — Alerta de solicitud vigente atrasada (9 nov)

**Contexto.** Una solicitud `VIGENTE` (cargar un documento o actualizar un
dato) podía quedarse sin atender indefinidamente sin que nadie se enterara.

**Decisión.** Si el empleado no atiende una solicitud `VIGENTE` en **8 días
calendario**, se le recuerda. Es una ampliación de CU-013/CU-025 sobre el
motor de avisos de CU-030: **V24** añade `SOLICITUD_HABILITACION` a
`compartido.aviso_vencimiento_emitido`. Dos casos de uso nuevos, uno por
módulo para mantener el aislamiento entre M02 y M03
(`VerificarSolicitudesDeActualizacionAtrasadas`,
`VerificarSolicitudesDeCargaAtrasadas`), enganchados al disparador diario
que ya existía, cada uno con su escotilla operativa para probarlo por HTTP
(`POST /api/solicitudes/verificaciones-de-atraso`,
`POST /api/documental/verificaciones-de-solicitudes-de-carga`). Idempotente.

**Estado.** Aceptada · decisión de Sofía · comiteada el 9 nov (`79bb8a4`).

---

### DEC-195 — Periodo de prueba del contrato, con alertas (9 nov)

**Contexto.** M04 no tenía dónde registrar el periodo de prueba de un
contrato, ni nadie avisaba antes de que se cumpliera.

**Decisión.**

- Al registrar o renovar un contrato (CU-031, CU-032) el administrador puede
  indicar un periodo de prueba **opcional**: duración más unidad (días o
  meses), contado desde la fecha de inicio. Se diligencia una duración, no
  una fecha, porque así se pacta.
- **V25**: columnas nuevas en `contratos.contrato`, con
  `fecha_fin_periodo_de_prueba` **generada por la base** (igual que
  `vigencia`), para que nadie repita la aritmética de meses contra días
  (DEC-035). Un CHECK impide que dure más que el contrato.
- Alertas (ampliación de CU-037) con el mismo motor que los vencimientos: 1
  mes, 15 días y 8 días antes, y una cuarta el día exacto. Literal propio
  `PERIODO_DE_PRUEBA` en `aviso_vencimiento_emitido`, para no chocar con el
  vencimiento del contrato. La «ventana perdida» funciona igual: un contrato
  que ya va por la mitad del periodo alerta de inmediato los hitos ya
  alcanzados.
- Pantalla nueva para corregir la duración o quitar el periodo de prueba
  (`/empleados/:id/contratos/:contratoId/periodo-de-prueba`); al corregir, se
  reinician los avisos ya emitidos.

**Estado.** Aceptada · decisión de Sofía · comiteada el 9 nov (`ec9b0d2`) ·
prueba de integración del escenario exacto que describió Sofía · verificada
por ella en vivo.

---

### DEC-196 — Caracterización de ausentismo, RGH-008 (5 nov)

**Contexto.** Sofía diligenciaba a mano en Excel el formato RGH-008
(caracterización estadística del ausentismo). No tiene caso de uso propio en
el catálogo: es una salida de M05 del mismo tipo que CU-019.

**Decisión.**

- Caso de uso `ExportarCaracterizacionDeAusentismo` (M05): devuelve filas,
  no un archivo (el libro es formato y vive en `recuca-arranque`, como en
  CU-019). Endpoint `GET /api/ausentismo/caracterizacion`, botón en el panel
  general de ausentismo.
- `LibroDeCaracterizacionDeAusentismo` reconstruye el formato original hoja
  por hoja: las mismas 19 hojas, columnas y fórmulas (verificadas una por una
  contra el archivo real abierto en Excel), los catorce gráficos como
  gráficos nativos de `.xlsx` y el bloque de control del documento (código,
  versión, fecha), más dos hojas nuevas que pidió Sofía (catálogo de códigos
  y detalle de todos los tipos de ausentismo).
- **Cambia una cosa por razón técnica:** el original es `.xls` (2003) y POI no
  puede escribir sus gráficos en ese formato; la salida es `.xlsx`.
- **Un hallazgo en el archivo real:** la columna «COSTOS ASEGURADOS A.C. -
  E.G.» eran números pegados como valores, no fórmula. En las filas que
  genera Recuca se usa la fórmula que el propio formato documenta.
- Catálogo CIE-10 (`datos/cie10_codigos_diagnostico.tsv`, más de 12 000
  códigos) incluido como recurso.
- Se audita la descarga (`CARACTERIZACION_DE_AUSENTISMO_DESCARGADA`): el
  archivo lleva código de diagnóstico, dato de salud (Ley 1581, art. 5).

**Estado.** Aceptada · decisión de Sofía · comiteada el 5 nov (`824da9c`).

---

### Anotaciones a decisiones anteriores, hechas el 12 nov

- **DEC-185 · motivo de negocio.** Confirmado por Sofía: se eligió OpenSign
  autoalojado **por el costo de Viafirma**. La lista de precios 2026 exigía un
  volumen mensual mínimo que nadie había verificado, con una regla de
  redondeo que multiplicaba el costo real (el mismo hallazgo que motivó
  DEC-183).
- **DEC-185 a DEC-189 y el resto de construcciones marcadas «sin revisión
  manual de Sofía todavía»:** revisadas por Sofía en el navegador contra su
  backend real, incluido M15 de punta a punta (envío, firma en OpenSign y
  detección por el sondeo). Las filas del índice conservan su texto
  original; esta anotación las actualiza.
- **Aceptación formal del alcance de SST (M10):** firmada. Sofía no recuerda
  la fecha exacta; consta como resuelta antes del 12 nov 2026.

------------------------------------------------------------------------

## Decisiones DEC-197 a DEC-198 (12 nov 2026)

*Texto copiado de `Decisiones_DEC-197_a_DEC-198.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de la revisión
documental del 12 de noviembre.

Los números (197 y 198) se tomaron de `Indice_de_Decisiones`, que registraba
196 decisiones. Las dos salen de preguntas explícitas a Sofía al cerrar la
revisión documental, no de suposiciones.

---

### DEC-197 — Se vuelve a trabajar por ramas; DEC-144 sigue vigente (12 nov)

**Contexto.** DEC-144 fijó el flujo de ramas: `develop` solo recibe merges
`--no-ff` de ramas de trabajo (`feature/…`, `fix/…`, `docs/…`), nunca un
commit directo. Desde el 30 de septiembre esa regla no se cumplió: los once
commits de `develop` entre `750fa9e` y `ec9b0d2` (30 sep a 9 nov) se hicieron
directamente sobre `develop`. La revisión del 12 nov lo encontró y preguntó si
se volvía a la regla o se registraba una que la cambiara.

**Decisión (Sofía).** Se vuelve a trabajar por ramas. **DEC-144 no cambia** y
`FLUJO_DE_RAMAS.md` sigue siendo la versión operativa.

- La primera rama de esta etapa es `docs/actualizacion-12-nov`, con la propia
  revisión documental, mezclada a `develop` con `--no-ff`.
- Los once commits directos **se quedan como están**: reescribir la historia de
  una rama ya publicada (`origin/develop`) costaría más que lo que arregla, y
  DEC-144 prohíbe `push --force` a `develop`. Cada uno está explicado en su
  mensaje y, desde el 12 nov, en DEC-185 a DEC-196.

**Consecuencias.**

- La nota de `FLUJO_DE_RAMAS.md` que dejaba constancia del incumplimiento pasa a
  ser histórica: dice qué pasó y que se cerró con esta decisión.
- Lo que hace cumplir la regla sigue siendo la disciplina, no el repositorio: no
  hay protección de ramas en GitHub. Activarla (Settings → Branches) es de
  Sofía y no se decide aquí.
- Toda rama que cambie comportamiento lleva en el mismo merge su decisión y su
  fila en el índice. Es la lección de DEC-190 a DEC-196, que hubo que
  reconstruir después porque no la llevaron.

---

### DEC-198 — La pila local de OpenSign se versiona en el repositorio (12 nov)

**Contexto.** M15 (DEC-185) habla con OpenSign autoalojado. En desarrollo son
cinco contenedores `opensign-test-*` (mongo, server, client, caddy, mailhog).
El `docker-compose.yml` y el `Caddyfile` con que se crearon en agosto quedaron
en una carpeta temporal, fuera del repositorio, y esa carpeta ya no existe. La
consecuencia era doble: en una máquina nueva no había cómo levantar OpenSign, y
en la máquina original el contenedor `opensign-test-caddy` apuntaba a un
`Caddyfile` borrado. Sofía, preguntada el 12 nov: «súbelo al repo».

**Decisión.** La receta vive en
`07_Construcción/recuca-app/puesta_en_marcha/opensign/`:

| Archivo | Contenido | ¿Se versiona? |
|---|---|---|
| `docker-compose.yml` | Los cinco servicios | Sí |
| `Caddyfile` | `/api/*` al servidor sin el prefijo; el resto al cliente | Sí |
| `.env.ejemplo` | Las cuatro variables secretas, sin valores | Sí |
| `.env` | Los valores reales | **Nunca** |
| `LEEME.md` | Arranque, máquina nueva, qué no sirve para producción | Sí |

**Cómo se reconstruyó.** Desde los contenedores existentes con `docker inspect`
(imágenes, puertos, variables, red, volúmenes) y desde la configuración que
Caddy guarda en su volumen (`/config/caddy/autosave.json`). No se inventó
ningún valor. Las cuatro variables secretas (`MASTER_KEY`, `PASS_PHRASE`,
`PFX_BASE64`, `SMTP_PASS`) pasan a un `.env` local que `.gitignore` ya excluye.
El nombre de proyecto (`opensign-test`) y los de los volúmenes son los
originales, para que en la máquina de Sofía la receta reutilice los datos ya
creados (la cuenta de OpenSign que usa Recuca y los documentos de prueba).

**Comprobación.** La receta se levantó completa con otro nombre de proyecto y un
certificado autofirmado. El proxy respondió `{"status":"ok"}` en
`http://localhost:3011/api/app/health`, y el cliente web y MailHog respondieron
200. Después se desmontó; los contenedores de Sofía no se tocaron.

**Lo que no se comprobó.** No se recrearon los contenedores reales de Sofía con
la receta: recrearlos los cambia, y queda como paso suyo
(`docker compose up -d` en esa carpeta). Por eso tampoco está verificado
contra su base de OpenSign que la cuenta de Recuca siga entrando después de
recrearlos. Debería, porque los volúmenes son los mismos.

**Consecuencias.**

- `recuca-app/LEEME.md` §«M15 · OpenSign local», `GUIA_DESDE_CERO.md` B.4 y
  `Sustentacion_Tecnica_Recuca` §11.4 dejan de decir que falta la receta. El
  arranque pasa de `docker start …` a `docker compose up -d`.
- Sigue siendo solo para desarrollo: las imágenes son `:main` y `:latest` sin
  versión fija, el correo va a MailHog y el certificado es de prueba.
  Producción necesita una instancia propia.

------------------------------------------------------------------------

## Decisión DEC-199 (12 nov 2026)

*Texto copiado de `Decisiones_DEC-199.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** prueba en vivo de M15
(firma digital) con los dos empleados de prueba, pedida por Sofía.

El número se tomó de `Indice_de_Decisiones`, que registraba 198 decisiones.

---

### DEC-199 — CU-123 detecta el rechazo por el documento, no por la auditoría (12 nov)

**Contexto.** Sofía pidió probar en vivo la firma digital con los empleados de
prueba (#3 «Prueba QA Empleado De Prueba» y #47 «prueba contrato»). Se hicieron
dos envíos «Otro» desde la pantalla de Recuca, contra la pila local de
OpenSign, y se firmó o rechazó desde los enlaces que llegaron a MailHog.

| Solicitud | Qué se probó | Resultado |
|---|---|---|
| #12 | Dos firmantes, orden secuencial; la segunda intenta firmar primero | OpenSign lo impide («Strict signing order is enabled»). Después firman en orden; el sondeo marca la solicitud `FIRMADO` en el siguiente ciclo, con hora e identidad de cada firma |
| #13 | Un firmante rechaza con motivo | OpenSign registra el rechazo, pero **Recuca la dejó en `PENDIENTE_DE_FIRMA` indefinidamente** |

**El defecto.** `ProveedorDeFirmaDigitalOpenSign.consultarEstado` buscaba el
rechazo como una entrada `Declined`/`Rejected` en el `AuditTrail` del
documento. El propio código advertía que eso no se había verificado contra un
rechazo real. Un rechazo real no deja esa entrada: el `AuditTrail` solo dice
`Viewed`, y el rechazo queda en el documento con `IsDeclined = true`,
`DeclineReason` (el motivo escrito) y `DeclineBy`, que apunta al `_User` del
firmante y no a su contacto. CU-123 nunca habría detectado un rechazo.

**Decisión.** Si el documento trae `IsDeclined = true` y la auditoría no dio
ningún rechazo, el adaptador busca entre los `Signers` el contacto cuyo
`UserId` es `DeclineBy`. Con su correo arma la evidencia de rechazo (motivo =
`DeclineReason`, fecha = `updatedAt`). El `_User` no se puede leer con la
sesión de Recuca (responde 404), por eso se pasa por los contactos. Si
`DeclineBy` no corresponde a ningún firmante, por ejemplo porque fue Recuca
quien anuló el documento al retirar al empleado (RN-14), no se inventa un
rechazo. La lectura por auditoría se conserva por si otra versión de OpenSign
sí la escribe.

**Corrección de documentación.** DEC-190 decía que en orden secuencial «cada
uno recibe la invitación cuando firma el anterior». La prueba mostró otra
cosa: Recuca envía la invitación a todos al crear la solicitud, OpenSign
reenvía la del siguiente cuando firma el anterior, y lo que garantiza el orden
es `SendInOrderStrict`, que impide finalizar fuera de turno. Se corrigió en
DEC-190, en `Decisiones.md` y en el anexo del caso de uso M15.

**Verificado.**

- La solicitud #12 de punta a punta en vivo.
- El bloqueo de orden.
- La forma real de un rechazo en OpenSign, leída del documento de la #13.
- Que la correspondencia `DeclineBy` → `Signers` → `UserId` → correo da el
  firmante correcto.
- El arreglo compila y pasan ArchUnit y las pruebas de dominio de `recuca-firma`.

**Rechazo verificado en vivo (12 nov, tras reiniciar el backend).** En el
primer ciclo del sondeo con el arreglo, la #13 pasó a `RECHAZADO` con el
motivo escrito en OpenSign. El rechazo guarda el motivo y no una evidencia de
firma, tal como está diseñado (`Firmante.registrarRechazo`).

**Arreglado también el mismo día, a pedido de Sofía.** La prueba dejó ver tres
detalles más, y los tres se corrigieron:

1. **Huella del documento firmado.** `evidencia_huella_documento` quedaba
   siempre vacía: el caso de uso pasaba `null` y el puerto no tenía de dónde
   sacarla. `EvidenciaExterna` gana `huellaDocumento`. Al registrar una firma,
   el adaptador descarga el `SignedUrl` del documento en esa misma vuelta del
   sondeo y guarda su SHA-256. Ese enlace trae un token que OpenSign regenera
   en cada consulta y que vence en minutos; los `SignedUrl` de cada entrada de
   auditoría ya están vencidos (400). Por eso la huella es la del documento
   **tal como el proveedor lo entrega cuando Recuca registra la firma**. Si la
   descarga falla, la firma se registra igual, sin huella. La API de CU-124
   (`huellaDocumento`) y la pantalla de evidencia la muestran (16 caracteres y
   la huella completa al pasar el cursor). La #12 se queda sin huella: la
   evidencia es inmutable (INV-FIR-11).
2. **Búsqueda por nombre completo.** `ConsultaDeEmpleadosJdbc` solo comparaba
   contra «apellidos nombres», así que «prueba contrato» (nombres apellidos) no
   aparecía. Esto afectaba también al listado de empleados (CU-016), que usa la
   misma consulta. Ahora compara en los dos órdenes. Prueba nueva en
   `ConsultasDeM02Test`.
3. **Pantalla de envío.** Con orden secuencial solo nombraba al primer
   firmante. Ahora lista el orden completo y explica cómo funciona de verdad:
   todos reciben la invitación, y nadie puede firmar antes que el anterior.

**Los tres arreglos, verificados en vivo (13 nov, tras reiniciar el backend).**

- La búsqueda «prueba contrato» encuentra al empleado #47, tanto en el listado
  de empleados como al elegir firmantes.
- Con los dos empleados de prueba y orden secuencial, la pantalla de envío
  dice «1. Prueba QA Empleado De Prueba, 2. prueba contrato».
- Se envió la solicitud #15 y firmaron los dos en orden. El sondeo la marcó
  `FIRMADO` y guardó una huella por firmante. La segunda huella coincide con
  la del PDF final que entrega OpenSign. La primera es distinta porque esa
  firma se registró un ciclo antes, cuando el PDF solo tenía la primera firma:
  cada huella es del documento tal como estaba al registrarse esa firma. La
  pantalla de evidencia muestra las dos.

**OpenSign no vuelve solo tras reiniciar Docker.** El primer intento de envío
(#14) falló porque los contenedores `opensign-test-*` estaban detenidos: Docker
se había reiniciado y no tenían política de reinicio (`recuca-postgres` sí la
tiene). Recuca hizo lo previsto: dejó la #14 en `FALLIDA` con la causa y mostró
el aviso de proveedor caído. Se arrancaron los contenedores existentes, sin
tocar datos, y la #15 salió bien. La receta (`puesta_en_marcha/opensign/
docker-compose.yml`) ahora declara `restart: unless-stopped` en los cinco
servicios, y a los contenedores actuales se les aplicó con `docker update`.

**Rechazo de un contrato, verificado en vivo (13 nov).** Los rechazos
anteriores se habían probado con documentos «Otro». La solicitud #16 envió el
contrato #3 del empleado #47 y el firmante lo rechazó en OpenSign con motivo.
En el siguiente ciclo del sondeo la #16 pasó a `RECHAZADO`, y la pantalla de
evidencia muestra «Contrato · documento #3» y el motivo. El contrato no cambió:
sigue `VIGENTE` y `pendiente_de_firma = false`, porque el evento
`SolicitudDeFirmaResuelta` todavía no tiene suscriptor (M04, DEC-097). Como
está diseñado, el rechazo guarda solo el motivo: sin identidad, fecha ni
huella.

**Rechazo de un documento del catálogo, verificado en vivo (13 nov).** La
solicitud #17 envió un documento «Inducción» del empleado #47. Antes de enviar
a firma, Recuca lo guardó en su ficha como documento #4 (CU-021). El firmante lo
rechazó en OpenSign con motivo; en el siguiente ciclo la #17 pasó a
`RECHAZADO`, y la evidencia muestra «Documento de empleado · documento #4» y el
motivo.

**Hallazgo, sin decidir.** El documento #4 sigue `VIGENTE` en la ficha después
del rechazo, igual que el contrato en la #16: nadie escucha
`SolicitudDeFirmaResuelta`. En un contrato no se nota, porque M04 todavía no
muestra estado de firma. En la ficha, en cambio, un documento rechazado aparece
como vigente, sin ninguna marca de que la firma se rechazó. Queda pendiente que
Sofía decida qué hacer.

------------------------------------------------------------------------

## Decisiones DEC-200 a DEC-201 (13 nov 2026)

*Texto copiado de `Decisiones_DEC-200_a_DEC-201.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de M04 después de
la prueba en vivo de M15 (DEC-199), pedido por Sofía.

Los números se tomaron de `Indice_de_Decisiones`, que registraba 199
decisiones.

---

### DEC-200 — El contrato y el documento de la ficha muestran en qué va su firma (13 nov)

**Contexto.** En la prueba en vivo de DEC-199 se rechazaron en OpenSign un
contrato (solicitud #16) y un documento del catálogo (solicitud #17). M15
registró los dos rechazos, pero fuera de M15 no se veía nada:

- el contrato #3 seguía igual, y la columna `contratos.contrato.pendiente_de_firma`,
  prevista desde V5 para esto, nunca había cambiado de `false`;
- el documento #4 seguía `VIGENTE` en la ficha del empleado, sin ninguna
  marca de que su firma se había rechazado.

La causa era la misma en los dos casos: `SolicitudDeFirmaResuelta` se
publicaba desde M15, pero nadie lo escuchaba. Su propio Javadoc lo decía: el
suscriptor dependía de CU-035, aplazado por DEC-097.

Se le propusieron a Sofía tres caminos para el documento rechazado: marcarlo en
la ficha, retirarlo de la vista o dejarlo como estaba. Eligió **marcarlo**, y
además pidió terminar M04 (DEC-201).

**Decisión.**

1. El contrato y el documento de la ficha guardan su propio reflejo de la
   firma: `estado_firma` (`PENDIENTE`, `FIRMADO`, `RECHAZADO` o `CANCELADA`;
   nulo si nunca se envió) y `motivo_rechazo_firma`. Migración V26. En el
   contrato, `pendiente_de_firma` queda atada a `estado_firma = PENDIENTE` por
   un CHECK.
2. No se deriva de `firma.solicitud_firma` en cada consulta, por la misma
   razón que ya daba V5: firma depende de contratos y documental, no al revés
   (Arquitectura.md §3). El vocabulario común es `EstadoDeFirma`, en el núcleo
   compartido.
3. M15 publica un evento nuevo, `SolicitudDeFirmaEnviada`, cuando el proveedor
   recibe el documento; uno que falla (`FALLIDA`) no lo publica.
   `SolicitudDeFirmaResuelta` gana `motivoRechazo`.
4. `ReaccionesAlEstadoDeFirma` (`recuca-arranque`) escucha los dos eventos y,
   según `documentoTipo`, llama a `RegistrarEstadoDeFirmaDelContrato` (M04) o a
   `RegistrarEstadoDeFirmaDelDocumento` (M03). `AD_HOC` se ignora: no tiene
   dónde reflejarse.
5. **Un rechazo no retira nada.** El contrato sigue vigente y el documento
   sigue en la ficha. Los dos quedan marcados con «Firma rechazada» y el
   motivo; reemplazar, retirar o reenviar sigue siendo decisión del
   administrador.
6. Cargar una versión nueva de un documento borra su estado de firma, porque
   se refería al archivo anterior. Renovar un contrato no hereda el estado: el
   contrato nuevo no se ha enviado a firma.
7. La ficha (tarjetas de documentos y de contratos) muestra la marca y, si hubo
   rechazo, el motivo.

**Por qué el suscriptor captura sus fallos.** Corre sincrónico, dentro de la
transacción de M15. Si lanzara una excepción al enviar, se perdería la
solicitud que el proveedor ya recibió. Si lanzara al sondear, el mismo fallo se
repetiría en cada vuelta y la firma no se registraría nunca. Un reflejo
desactualizado se puede corregir; la firma y su evidencia, no. Por eso registra
el fallo en el log y deja seguir a M15.

Hay un límite: capturar la excepción en Java no deshace un error de la base.
Si una sentencia SQL del suscriptor fallara, PostgreSQL abortaría la
transacción entera y M15 tampoco guardaría. El suscriptor está escrito para no
llegar a eso: un documento inexistente se comprueba antes de escribir, sin
error de SQL. Se acepta el mismo riesgo que ya tienen los suscriptores de
`EmpleadoRetirado`.

**Auditoría.** M15 ya audita el envío y el resultado (`SOLICITUD_FIRMA_ENVIADA`,
`_COMPLETADA`, `_RECHAZADA`) con la referencia al documento, así que el reflejo
del resultado no se audita aparte. El envío de un contrato sí deja
`CONTRATO_ENVIADO_A_FIRMA`: es el literal del Anexo H para CU-035 paso 5, y se
activó junto con DEC-202.

**Datos existentes.** V26 rellena el reflejo con la última solicitud no
fallida de cada contrato y documento. Se probó contra la base real dentro de
una transacción que se revirtió. Resultado:

- contrato #3 y documento #4 quedan `RECHAZADO`, con los motivos de las
  pruebas #16 y #17;
- contratos #1 y #2 quedan `PENDIENTE`, porque las solicitudes #1 y #2 (9 oct)
  siguen sin firmar.

**Verificado.** Ocho pruebas nuevas por HTTP, conectadas como `recuca_app`:

- `ContratosComoAplicacionTest`, 24 a 27: el contrato nuevo no tiene estado;
  pendiente con `pendiente_de_firma`; rechazado sigue vigente y conserva el
  motivo; firmado; la renovación no hereda el estado.
- `CargarDocumentoDeEmpleadoComoAplicacionTest`, 10 a 13: pendiente; rechazado
  sigue vigente; una versión nueva borra el estado; firmado; cancelado; un id
  inexistente no rompe la firma.

También pasan la suite completa del backend y el build y las pruebas del
frontend.

**Verificado en vivo (13 nov).** El backend reiniciado aplicó V26 a las
11:56. La ficha de «prueba contrato» (#47) mostró «Firma rechazada» con su
motivo en el contrato #3 y en el documento de Inducción, ambos vigentes. Al
enviar el contrato #3 de nuevo (solicitud #18) pasó a «Firma pendiente» y
perdió el motivo anterior, con su auditoría CONTRATO_ENVIADO_A_FIRMA; al
firmarla Sofía, el sondeo lo dejó FIRMADO. El detalle está en DEC-202, que
usó ese mismo recorrido.

---

### DEC-201 — Se reabre la parte de M04 aplazada: CU-034 y CU-036 (13 nov)

**Contexto.** DEC-097 (26 ago) dejó fuera de este ciclo CU-034 (generar el
contrato desde una plantilla), CU-035 (enviarlo a firma) y CU-036
(administrar las plantillas), porque dependían de la firma digital. DEC-147
(21 sep) mantuvo ese recorte por decisión de Sofía. DEC-189 (oct) confirmó que
adjuntar el archivo del contrato no los reabría.

Desde entonces cambió lo que justificaba el aplazamiento: M15 está construido
(DEC-185) y verificado en vivo (DEC-199). Al preguntar por qué M04 no estaba
terminado, a Sofía se le explicó el recorte y se le ofrecieron tres alcances.
Eligió **«firma y plantillas»**.

**Decisión.**

- **CU-035** queda cubierto: el envío del contrato a firma ya existía en M15
  (modo «Contrato» de CU-122), y DEC-200 añade su reflejo en el contrato.
- **CU-034 y CU-036 se construyen en este ciclo.** Antes de construir, se le
  presenta a Sofía la propuesta de diseño para que la apruebe. Es la parte
  grande: plantillas con campos variables, versiones y generación del
  documento.

**Qué sustituye.** Sustituye parcialmente a DEC-097 y a DEC-147, solo en lo que
toca a CU-034, CU-035 y CU-036 de M04. El resto del recorte sigue igual: M08,
M09, M10 y el resto de M13 siguen aplazados. DEC-147 pedía exactamente
esto, que reabrir algo aplazado necesitara «una decisión nueva». Esta es esa
decisión.

**Riesgo asumido.** Más trabajo antes del cierre de la práctica (10 ene 2027,
DEC-097), con una sola desarrolladora.

------------------------------------------------------------------------

## Decisión DEC-202 (13 nov 2026)

*Texto copiado de `Decisiones_DEC-202.md`.*

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-034 y CU-036 de M04,
reabiertos por DEC-201.

El número se tomó de `Indice_de_Decisiones`, que registraba 201 decisiones.

---

### DEC-202 — Plantillas de contrato en Word, rellenadas en Recuca y convertidas a PDF con Gotenberg (13 nov)

**Contexto.** DEC-201 reabrió CU-034 (generar el contrato desde una plantilla)
y CU-036 (administrar las plantillas). La base ya tenía el modelo desde el
diseño original (V5):

- `plantilla_contrato`: nombre, tipo de contrato y estado;
- `version_plantilla`: el archivo, en PDF o DOCX;
- `campo_variable_plantilla`: los campos que declara cada versión, con origen
  `EMPLEADO` o `CONTRATO`;
- `documento_contrato`: cada documento generado, apuntando a la versión exacta
  que lo produjo.

Faltaba el código. También faltaban dos decisiones de fondo, y se le
preguntaron a Sofía:

| Pregunta | Opciones | Eligió |
|---|---|---|
| Cómo se hace la plantilla | Word con campos `{{campo}}` · editor dentro de Recuca | **Word con campos** |
| Cómo se convierte a PDF (OpenSign firma PDF) | Contenedor Gotenberg (LibreOffice) · librería Java · solo Word y PDF a mano | **Contenedor Gotenberg** |

**Decisión.**

1. **Plantilla = un `.docx` con marcas `{{codigo}}`.** Al subirla, Recuca lee
   todas las marcas (cuerpo, tablas, encabezados y pies) y las compara con el
   catálogo de `CampoDePlantilla`. Si hay una marca desconocida, la plantilla
   se rechaza y el mensaje dice cuál es (CU-036 FE-01). Solo se acepta Word:
   un PDF no se puede rellenar, aunque la columna lo admita desde V5.
2. **Catálogo cerrado de campos.**
   - De la ficha: nombres, apellidos, documento (tipo, número y fecha de
     expedición), fecha de nacimiento, correo, celular, ciudad, profesión,
     salario, EPS, ARL, pensión y caja.
   - Del contrato: tipo, cargo, área, fechas de inicio y terminación, periodo
     de prueba y fecha de generación.
   - Quedan fuera los datos médicos, sociodemográficos y de tallas: un
     contrato no los necesita, y el documento circula fuera del sistema (Ley
     1581, minimización).
   - Los valores salen ya escritos como van en un contrato: «15 de enero de
     2026», «$ 2.100.000», «Cédula de ciudadanía».
3. **Marcas partidas.** Word parte el texto en fragmentos («runs») por motivos
   invisibles para quien escribe, y una marca puede quedar en dos.
   `MotorDePlantillasWord` (Apache POI, que ya estaba en el proyecto para los
   Excel) busca las marcas en el texto unido de cada párrafo y escribe el valor
   en el fragmento donde empieza la marca. Así conserva el formato, por ejemplo
   la negrilla. Tiene una prueba propia con una marca partida a propósito.
4. **Generar (CU-034).** Solo para un contrato vigente y con una plantilla
   activa de su mismo tipo.
   - Si a la ficha o al contrato le falta un dato que la plantilla usa, no se
     genera nada y se dice cuál falta (FE-02). Por ejemplo, la fecha de
     terminación en un contrato indefinido.
   - Si no, se rellena la versión vigente, Gotenberg la convierte a PDF y se
     guarda como documento del contrato.
   - Regenerar crea el documento 2 y deja el 1 como no vigente, todavía
     trazable a su versión (criterio 3, RN-19).
   - Si Gotenberg falla, no se guarda nada y el fallo queda auditado: HTTP 502
     `CONVERSION_A_PDF_NO_DISPONIBLE` (FE-03).
5. **El documento generado es el documento del contrato.** Si existe:
   - «Descargar documento» devuelve ese PDF, no el que se subió a mano al
     registrar (V18), porque el generado siempre es posterior;
   - `tieneArchivoPropio` es verdadero, así que la pantalla «Enviar a firma»
     (modo «Contrato») lo ofrece sin cambios en esa pantalla.

   Eso completa el camino de CU-034 a CU-035, y DEC-200 refleja el resultado
   de la firma en el contrato.
6. **Versiones y desactivación (CU-036 FA-01, FA-02).**
   - Una versión nueva deja la anterior como no vigente, pero conservada.
   - Desactivar saca la plantilla de las opciones de generación; los
     documentos ya hechos no cambian.
   - No hay eliminar (FE-02) ni reactivar: CU-036 no define reactivar, y una
     plantilla corregida es una versión nueva.
7. **Gotenberg** (`gotenberg/gotenberg:8`), receta en
   `puesta_en_marcha/gotenberg/`:
   - corre en el puerto 3012, con `restart: unless-stopped`;
   - no tiene volúmenes ni secretos;
   - Recuca lo encuentra en `RECUCA_GOTENBERG_URL`, que no tiene valor por
     omisión: sin la variable, el backend no arranca, igual que pasa con
     OpenSign;
   - en producción (Railway) es un servicio más, alcanzable solo desde el
     backend.
8. **Auditoría con los literales del Anexo H**, que estaban transcritos desde
   el principio: `PLANTILLA_CREADA`, `PLANTILLA_VERSIONADA`,
   `PLANTILLA_DESACTIVADA`, `DOCUMENTO_CONTRATO_GENERADO` (éxito o fallo) y
   `CONTRATO_ENVIADO_A_FIRMA` (DEC-200).

**Pantallas.**

- *Plantillas de contrato* (menú lateral): lista, alta, versión nueva,
  descargar el Word y desactivar. Incluye la lista de campos disponibles, para
  copiarlos tal cual.
- En la ficha, cada contrato vigente tiene «Generar documento»: se elige la
  plantilla, se genera, y la tarjeta dice desde qué plantilla y versión se
  hizo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Editor de plantillas dentro de Recuca | Sofía eligió Word: es como ya redactan los contratos y admite membretes y tablas sin construir un editor |
| Convertir a PDF con una librería Java | El formato puede variar (fuentes, márgenes, tablas); un contrato legal debe quedar igual al Word |
| Generar solo Word y que el administrador lo pase a PDF | Un paso manual en cada contrato, y el PDF firmado dejaría de ser el que Recuca generó |
| Ofrecer cualquier campo de la ficha | Pondría datos médicos y sociales al alcance de un documento que sale del sistema |

**Verificado.**

- `MotorDePlantillasWordTest` (3 pruebas): marcas partidas, tablas,
  encabezado, formato conservado, archivo ilegible.
- `PlantillasDeContratoComoAplicacionTest` (11 pruebas por HTTP, como
  `recuca_app`, con el conversor sustituido por uno falso):
  - catálogo de campos; alta y campos detectados;
  - FE-01; solo Word y nombre único;
  - plantillas disponibles por tipo; generar, con el Word rellenado revisado
    texto por texto;
  - FE-03 (502, nada guardado, fallo auditado); versión nueva y regenerar;
  - FE-02 (dice qué falta); plantilla de otro tipo; desactivar.
- Suite completa del backend, y build y pruebas del frontend.
- Gotenberg levantado con la receta: convierte un Word de prueba a PDF.

**Verificado en vivo (13 nov, tras reiniciar el backend, que aplicó V26).**
Con el empleado de prueba «prueba contrato» (#47):

1. La ficha mostró las marcas que dejó V26: el contrato #3 y el documento de
   Inducción como «Firma rechazada», con su motivo, y vigentes (DEC-200).
2. Plantilla «Prueba QA indefinido parcial» creada desde un Word con 12 marcas,
   una de ellas (`{{apellidos}}`) partida en dos fragmentos a propósito: las
   detectó todas.
3. «Generar documento» en el contrato #3 produjo `Contrato_3_v1.pdf` con
   Gotenberg. El texto del PDF trae nombre, cédula, cargo, área, fechas en
   letras, salario y periodo de prueba correctos, con tildes.
4. «Enviar a firma» (modo Contrato) ofreció ese PDF; la solicitud #18 guardó
   el mismo hash. La ficha pasó a «Firma pendiente» y el motivo del rechazo
   anterior desapareció.
5. Sofía firmó en OpenSign (invitación en MailHog); el sondeo dejó la
   solicitud #18 FIRMADA y el contrato #3 con estado de firma FIRMADO y
   `pendiente_de_firma` falso.
6. Auditoría: PLANTILLA_CREADA, DOCUMENTO_CONTRATO_GENERADO y
   CONTRATO_ENVIADO_A_FIRMA (origen SISTEMA, solicitud #18).

**Hallazgo y corrección.** En el paso 4, «Usar el archivo guardado» no
aparecía: la lista de contratos de «Enviar a firma» usaba `[value]`, el
control recibía el id como texto y la comparación con el número fallaba. El
defecto venía de DEC-189 (19 oct) y ninguna prueba cubría esa pantalla. Se
cambió a `[ngValue]` y se corrigió el texto que decía que M04 no guarda
archivos; con eso el paso 4 pasó.

**No se vio en pantalla:** la marca «Firmado» en la ficha, porque la sesión
de la pestaña había expirado; el estado se comprobó en la base de datos.

------------------------------------------------------------------------

## Decisión DEC-203 (17 nov 2026)

*Texto copiado de `Decisiones_DEC-203.md`.*

SST y PILA quedan resueltos con la biblioteca documental. Lo pidió Sofía el 17
de noviembre al revisar en qué punto está el proyecto.

---

### DEC-203 — M08 y M10 quedan cubiertos por la biblioteca y no se construyen como módulos (17 nov)

**Contexto.** DEC-097 (26 ago) dejó fuera de este ciclo M08 (Seguridad Social,
PILA) y M10 (Sistema de Gestión de SST), y los dejó aplazados: especificados y
listos para retomarse. En este ciclo, SST se cubrió con acceso documental
básico sobre M11, y DEC-097 advirtió que eso no era un equivalente funcional del
sistema de gestión completo.

El 17 de noviembre Sofía cerró la cuestión. Así es como la empresa va a trabajar,
no una solución provisional:

- la información de SST y la de PILA se organizan como archivos en las carpetas
  de la biblioteca documental, que ya funciona (M11, CU-107 a CU-110);
- las gráficas que SST necesitaba del sistema son el perfil sociodemográfico
  (CU-019) y la caracterización del ausentismo (RGH-008, DEC-196). Las dos
  están construidas.

**Decisión.** M08 y M10 no se construyen como módulos. Su análisis se conserva
tal cual, como referencia de lo que el área de SST gestiona, pero su estado
deja de ser «aplazado» y pasa a ser **«cubierto con la biblioteca, no se
construye»**.

Los casos de uso de M10 sobre las matrices del SG-SST (CU-084 peligros y
riesgos, CU-085 EPP por cargo, CU-086 legal, CU-096 listado maestro del PHVA)
quedan precisados en ese sentido: cada matriz es un archivo versionado en una
carpeta de la biblioteca del SG-SST. Se descarga la versión vigente, se
actualiza fuera del sistema y se sube como versión nueva; la anterior se
conserva (CU-109, CU-110).

**Qué sustituye.** Sustituye parcialmente a DEC-097 y a DEC-147, solo en lo que
toca a M08 y M10. El resto del recorte sigue igual: **M09 (capacitaciones) y el
resto de M13 (reportes de asistencia y de ausentismos, y su exportación) siguen
aplazados**, y CU-115 sigue siendo la extensión opcional.

**Consecuencia sobre el esquema.** Las tablas de `seguridad_social` y `sst`
siguen existiendo y vacías. No se retiran: el análisis de M08 y M10 se
conserva, y retirarlas no aporta nada mientras nadie las use.

**Verificado.** Nada de código: es una decisión de alcance. Se actualizaron el
caso de uso M10 (las cuatro matrices como archivos de biblioteca), el estado
del proyecto en el `README` y en la sustentación, y este índice.

------------------------------------------------------------------------

## Decisión DEC-204 (17 nov 2026)

*Texto copiado de `Decisiones_DEC-204.md`.*

M13 queda cerrado: se construyen los reportes de asistencia y de ausentismos, y
la exportación no se construye. Lo pidió Sofía el 17 de noviembre, después de
cerrar M08 y M10 con la biblioteca (DEC-203).

---

### DEC-204 — Se construyen CU-116 y CU-117; CU-118-A no se construye (17 nov)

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

------------------------------------------------------------------------

## Decisión DEC-205 (23 nov 2026)

*Texto copiado de `Decisiones_DEC-205.md`.*

M09 · Capacitaciones queda construido completo: CU-071 a CU-083, backend y
pantallas. Lo pidió Sofía el 18 de noviembre, con M09 como lo único que faltaba
del sistema (DEC-203, DEC-204). Antes de construir se le presentó el diseño, y
ella tomó las cuatro decisiones de la sección «Lo que decidió Sofía».

---

### DEC-205 — Se construye M09 completo, con correo real y QR nativos (18 a 23 nov)

**Contexto.** DEC-097 aplazó M09 con su análisis intacto. El esquema
`capacitaciones` existía desde V8 con sus 14 tablas vacías. Antes de construir
se revisó qué había, para no duplicarlo:

- **Las 14 tablas de V8 alcanzan para casi todo.** Sus CHECK ya separan la
  asistencia por QR de la manual, marcan al asistente no convocado, guardan la
  versión del cuestionario con cada resultado, exigen una sola opción correcta,
  hacen único el resultado de inducción por periodo laboral (RN-13) y retiran
  evidencias sin borrarlas. `recuca_app` tiene SELECT, INSERT y UPDATE, sin
  DELETE (RN-19).
- **Se reutiliza:** `AlmacenDeArchivos` para evidencias y certificados; la
  notificación interna de M14 (CU-119); la búsqueda de empleados de CU-042 y el
  catálogo de cargos y áreas de M02 para el público objetivo; el patrón de
  versión vigente de M05 y M11 para el cuestionario; el armazón y los estilos
  del frontend.
- **`RangoDelReporte` de M13 no se reutiliza.** El periodo de CU-083 es un mes,
  un trimestre o el año del plan, elegidos en una lista; nunca un rango libre
  que pueda llegar invertido. Moverlo a `recuca-compartido` para esto no
  aportaba nada.
- **El sistema no enviaba ningún correo.** `CorreoDeNotificacionPorRegistro`
  solo escribía en la traza, y CU-074 pide enviar el QR por correo.
- **El inicio de sesión siempre llevaba a `/inicio`.** CU-075 paso 2 exige
  volver a la pantalla del QR después de autenticarse.
- **La recuperación de contraseña (CU-128) no tenía pantalla para usar el
  enlace,** porque el enlace nunca salía del sistema.

#### Lo que decidió Sofía (18 nov)

1. **Correo (CU-074): los dos canales.** Siempre la notificación interna de
   M14, y además un correo real por SMTP con el QR incrustado. CU-128 y los
   avisos de seguridad salen también por ese SMTP.
2. **Verificar el escaneo en local:** las dos vías. Una prueba automática
   decodifica la imagen del QR, y en vivo se abre el mismo enlace en Edge. Se
   puede probar además con un teléfono en la misma red Wi-Fi, con su permiso.
3. **«Ejecución del plan» (CU-083) se cuenta por sesión.** Una sesión está
   ejecutada cuando tiene evidencias cargadas, o al menos una asistencia
   confirmada por QR. Registrar asistencias a mano no basta: el administrador
   tiene que cargar la evidencia.
4. **El examen de la inducción es nativo,** con el mismo cuestionario de
   CU-076. No se transcribe ningún puntaje de una herramienta externa.
5. **Convocatoria automática:** el día anterior a la sesión, y el mismo día un
   recordatorio a quien aún no ha confirmado.

#### La decisión

1. **Módulo Maven nuevo, `recuca-capacitaciones`,** solo con `dominio` y
   `aplicacion`, como los demás (DEC-057). Lo que necesita de empleados (M02),
   cuentas (M01) y notificaciones (M14) llega por puertos pequeños que
   implementa `recuca-arranque` (`EmpleadosParaCapacitaciones`,
   `AvisosDeCapacitacion`, `CodigosQr`). ArchUnit lo aísla en las dos
   direcciones.

2. **V28 complementa el esquema sin editar V8.** Añade:
   - `actividad_area`: el público «por área» no tenía dónde guardar las áreas.
   - Ventana horaria en `actividad`: CU-071 pide la ventana al programar, y
     cada sesión toma la fecha después.
   - `convocatoria_sesion`: cada envío por destinatario, con el resultado de
     cada canal (CU-074 FE-02, FA-01, criterio 3). Es también la lista de
     convocados de la sesión, resuelta al convocar (CU-071 FA-03).
   - `codigo_qr_anterior`: separa un QR regenerado (CU-075 FE-02) de uno que
     nunca existió.
   - Estado `CANCELADA` de sesión, para reprogramar (CU-071 FA-02) sin borrar.
   - El cuestionario puede pertenecer a una inducción, el resultado guarda su
     versión y sus respuestas (`respuesta_induccion`), y `aviso_induccion`
     registra los avisos de inducción pendiente.
   - Dos tipos de notificación: `INDUCCION_PENDIENTE` y
     `RESULTADO_DE_INDUCCION`.

   Las cinco tablas nuevas reciben sus privilegios explícitos, sin DELETE. El
   esquema pasa de 78 a 83 tablas.

3. **Una sesión por mes, y el QR nace al fijar la fecha.** Se programa por mes
   (RF-CAP-01), y la ventana concreta solo existe cuando se conoce la fecha. Al
   fijarla se generan el código (32 bytes aleatorios en base64url) y el enlace
   `<url pública>/capacitaciones/asistencia/<código>`. Si la ventana ya cerró,
   la sesión queda como histórico, sin QR ni convocatoria (CU-071 FE-03).
   Cambiar la fecha conserva el QR; regenerarlo invalida el anterior y conserva
   las asistencias. La imagen PNG la genera ZXing en el backend, y es la misma
   para la pantalla, la impresión y el correo.

4. **Correo real, opcional y nunca simulado.** `ServidorDeCorreo` envía por
   SMTP (`spring-boot-starter-mail`) con las variables opcionales
   `RECUCA_SMTP_*`. Sin `RECUCA_SMTP_HOST`, el backend arranca igual y cada
   envío queda registrado como «sin servidor de correo». En local apunta al
   MailHog de OpenSign (SMTP 1026, buzón en http://localhost:8026). El mismo
   servidor atiende:
   - el enlace de recuperación (CU-128), con su pantalla nueva
     `/acceso/restablecer`;
   - el aviso de contraseña modificada al titular;
   - el aviso de cuenta deshabilitada por retiro al administrador (CU-004
     paso 5);
   - los avisos de seguridad de RF-USR-15, que ya iban por la bandeja y ahora
     también por correo.

   La URL pública de los enlaces es `RECUCA_URL_PUBLICA_WEB`, por omisión
   `http://localhost:4200`. Producción necesita elegir proveedor y
   credenciales SMTP, que queda como decisión de operación pendiente.

5. **La tarea de las 6 a. m.** (`CapacitacionesProgramada`, y la escotilla
   `POST /api/capacitaciones/verificaciones`) hace tres cosas:
   - Convoca las sesiones de mañana que nadie convocó, y también las de hoy si
     el día anterior el backend estaba apagado. Mientras la ventana no haya
     cerrado, nada se pierde.
   - El día de la sesión, envía un recordatorio a los convocados que aún no
     registran asistencia.
   - Recalcula el estado de las actividades (vencida sin ejecutar) y avisa las
     inducciones pendientes, una vez por periodo laboral.

   Ninguna de las tres genera un QR nuevo.

6. **CU-075: la identidad sale de la sesión.** El empleado nunca digita nada.
   Sin sesión, la guarda lleva al inicio de sesión con
   `?volverA=/capacitaciones/asistencia/<código>`, y después del inicio, o del
   cambio obligatorio de contraseña, vuelve ahí. Solo se aceptan rutas internas
   que no sean del acceso. Fuera de la ventana se rechaza. Escanear dos veces
   no duplica. Quien no estaba convocado queda como asistente adicional.

7. **CU-076: guardar crea siempre una versión nueva.** Sin DELETE sobre
   preguntas ni opciones, editar en el sitio no es posible. Una versión que
   nadie respondió queda sin uso y no estorba. El empleado nunca recibe cuál
   opción es la correcta; el administrador sí, al revisar las respuestas.

8. **CU-081 FA-02 no se acopla a M03.** Tras registrar una capacitación
   externa, cada participante tiene «Cargar como documento», que abre la carga
   ya existente de CU-021. Ahí el certificado entra al control de vencimientos.

9. **CU-082: a quién aplica una inducción.** Toda inducción activa aplica a
   todo empleado activo que no la tenga presentada en su periodo laboral
   vigente. Quien reingresa la presenta de nuevo (FA-01) sin necesitar una
   tabla de asignación. Sin enlace al contenido, el examen no se ofrece
   (FE-01).

10. **Las exportaciones de CU-072 FA-02, CU-078 FA-02 y CU-083 FA-02 no se
    construyen:** invocaban CU-118-A, que no se construye (DEC-204).

11. **La ficha del empleado gana la tarjeta «Capacitaciones»** (CU-078 FA-01).
    Ya no anuncia M09 como bloque pendiente: la lista
    `bloquesPendientesDeConstruir` llega vacía.

12. **Anexo H:** se añaden 24 literales de M09 con el mismo mecanismo de
    DEC-166:
    - Actividad y sesión: `ACTIVIDAD_PROGRAMADA`, `ACTIVIDAD_REPROGRAMADA`,
      `SESION_FECHA_DEFINIDA`, `QR_GENERADO`, `QR_REGENERADO`.
    - Convocatoria: `CONVOCATORIA_ENVIADA`, `CONVOCATORIA_REENVIADA`,
      `RECORDATORIO_ENVIADO`.
    - Asistencia y cuestionario: `ASISTENCIA_CONFIRMADA_POR_QR`,
      `ASISTENCIA_REGISTRADA_MANUALMENTE`, `CUESTIONARIO_CONFIGURADO`,
      `CUESTIONARIO_RETIRADO`, `QUIZ_RESPONDIDO`.
    - Evidencias: `EVIDENCIA_CARGADA`, `EVIDENCIA_RETIRADA_DE_VISTA`,
      `EVIDENCIA_DESCARGADA`, `OBSERVACIONES_REGISTRADAS`.
    - Capacitación externa: `CAPACITACION_EXTERNA_REGISTRADA`,
      `CERTIFICADO_DESCARGADO`.
    - Inducción: `INDUCCION_CREADA`, `INDUCCION_MODIFICADA`,
      `INDUCCION_PRESENTADA`, `INDUCCION_REGISTRADA_MANUALMENTE`.
    - Tarea diaria: `VERIFICACION_DE_EJECUCION_EJECUTADA`.

**Endpoints.** El detalle está en `recuca-app/LEEME.md` §«M09». Todos son solo
del administrador, salvo:

- confirmar con el QR: `/api/capacitaciones/asistencia/{codigo}`;
- el quiz: `/mis-asistencias/{id}/quiz`;
- «Mis capacitaciones»: `/mis-capacitaciones`;
- presentar la inducción: `/mis-inducciones/{id}`.

En estas cuatro, el empleado sale de la sesión (DEC-089).

**Pantallas.**

- **Administrador:** entrada «Capacitaciones», después de «Ausentismo», con
  cuatro pestañas: Plan SST, Plan Talento Humano, Externas e Inducciones. Tiene
  además las pantallas de programar, de detalle de la actividad, de la sesión
  (fecha y QR, convocatoria, asistencia, registro manual y evidencias) y de
  detalle de la inducción.
- **Empleado y administrador:** «Mis capacitaciones», la confirmación del QR,
  el quiz y la inducción. El administrador también es empleado y presenta su
  propia inducción.
- **Ficha del empleado:** la tarjeta «Capacitaciones».
- **Acceso:** la pantalla nueva `/acceso/restablecer` para CU-128.

**Qué sustituye.** Sustituye parcialmente a DEC-097 y DEC-147 en lo que toca a
M09: el módulo vuelve a este ciclo y se construye. Con esto no queda ningún
módulo aplazado. CU-115 sigue opcional, y CU-118-A, descartado (DEC-204).

**Verificado.**

- **Backend:**
  - 14 pruebas de dominio del módulo nuevo: ventana, público, QR, histórico,
    regeneración, reprogramación, validación y calificación del cuestionario,
    y porcentaje de ejecución.
  - 26 pruebas HTTP conectadas como `recuca_app` en
    `CapacitacionesComoAplicacionTest`, con un servidor SMTP en memoria
    (GreenMail). Cubren:
    - que la imagen del QR, decodificada con ZXing, es el enlace de la sesión;
    - que el correo llega con el QR incrustado y el enlace;
    - CU-075 completo, con duplicado, asistente adicional, regeneración y
      código inválido;
    - el quiz con faltantes, la repetición y el versionado;
    - el registro manual sobre un retirado;
    - evidencias con formato falso;
    - la reprogramación;
    - el porcentaje, con FE-01;
    - la convocatoria del día anterior por la tarea;
    - las capacitaciones externas;
    - la inducción con aviso al administrador;
    - el histórico;
    - el 403 al empleado;
    - el enlace de CU-128 por correo real;
    - 19 literales de auditoría.
  - Anexo H y ArchUnit ampliados.
  - Suite completa: 605 pruebas, 0 fallos (eran 565).
- **Frontend:** `ng build` sin errores y 146 pruebas (7 nuevas: funciones de
  capacitaciones y la ruta de regreso).

**Verificado en vivo en Edge** con el backend reiniciado con este código, que
aplicó V28 a la base local:

- **23 nov.** Actividad #1 «Prueba M09 · Manejo de extintores», solo para el
  empleado #47:
  - fecha y QR de la sesión de noviembre;
  - convocatoria y recordatorio del día, por bandeja y por correo real;
  - confirmación por QR de un asistente no convocado, con quiz de 100;
  - registro manual del #47.
- **30 nov.** Actividad #2 «Prueba M09 · QR del #47», con una sesión el mismo
  día, de 07:00 a 18:00, y un cuestionario de una pregunta con mínimo de 60.
  - **QR con inicio de sesión.** Sin sesión, el enlace del QR lleva a
    `/acceso?volverA=…`. Al iniciar sesión como el #47 vuelve a «Confirmar
    asistencia», registra la asistencia y pasa al cuestionario: 100 sobre
    100. Reabrir el QR responde «Su asistencia ya consta». La sesión queda
    `Ejecutada`.
  - **Quiz tras registro manual.** Responde la sesión del 23 nov: 50 sobre
    100, «por debajo del mínimo (60)», y la asistencia se conserva.
  - **Registro manual.** Asistencia manual de un no convocado, con motivo.
  - **Evidencias.** Carga, «Retirar de la vista», «Incluir las retiradas» y
    descarga de la retirada. Las observaciones también se guardan.
  - **Capacitación externa.** Certificado general y un participante.
    «Cargar como documento» lleva a la carga normal en la ficha.
  - **Inducción.** Contenido enlazado, con un examen de mínimo 60. Sale
    pendiente para los 46 activos. El #47 la presenta: el examen se
    desbloquea al abrir el contenido y saca 100. El administrador ve el
    resultado y recibe «Inducción presentada». Después se desactivó para que
    la tarea diaria no avise a los demás.
  - **Correo.** La convocatoria del 30 nov falló con
    `MailAuthenticationException`: Gmail había revocado la contraseña de
    aplicación. Sofía puso una nueva en el `.env`. Tras reiniciar, el
    «Reenviar» quedó `Enviado` y le llegó al #47 con el QR. Los intentos
    fallidos quedaron registrados como «Falló», con el botón «Reenviar».

#### Ampliación del 23 de noviembre: el correo real llega también a M01 y M15

Con el SMTP ya configurado (Gmail con contraseña de aplicación), Sofía pidió
que los demás avisos que antes no salían del sistema llegaran de verdad
(commit df0f5ba):

- **CU-003 y CU-130 (M01).** Al crear o restablecer una cuenta, el titular
  recibe un correo con su usuario, la indicación de que la contraseña inicial
  es su número de documento (nunca la contraseña misma) y su vencimiento. El
  puerto `NotificadorDeSeguridad.credencialInicialEmitida` devuelve si el
  correo salió, y la tarjeta de la cuenta en la ficha usa por fin
  `avisoEnviado`.
- **CU-122 paso 7 (M15).** La invitación a firmar sale por el SMTP de Recuca,
  con el enlace de OpenSign. Si no hay SMTP o el envío falla, se usa
  `sendmailv3` de OpenSign, como antes (en local, ese correo solo llega a su
  MailHog). Además, cada firmante recibe `FIRMA_PENDIENTE` en su bandeja
  (`AvisosDeFirmaPorNotificaciones`): ese tipo de aviso existía, pero nadie lo
  emitía.
- **Las pruebas nunca envían correo real.** `application-prueba.yml` deja el
  SMTP vacío, y la suite se corre sin las variables `RECUCA_SMTP_*`. La
  limpieza de pruebas borra también `firma.*`.

**Verificado.** Prueba HTTP nueva del aviso de firma pendiente
(`AvisoDeFirmaPendienteComoAplicacionTest`). Suite completa el 26 nov: 606
pruebas, 0 fallos. Sofía verificó en vivo el correo de convocatoria y el de
credencial. **El 26 nov se verificó en vivo la firma**, con la solicitud #19
(tipo «Otro», solo al empleado #47): la invitación salió por el SMTP de
Recuca, MailHog quedó vacío, el aviso `FIRMA_PENDIENTE` quedó en la bandeja
del #47 y Sofía firmó desde el enlace del correo. El sondeo la pasó a
`FIRMADO`. Esa prueba mostró el defecto que corrige DEC-206.

------------------------------------------------------------------------

## Decisión DEC-206 (26 y 27 nov 2026)

*Texto copiado de `Decisiones_DEC-206.md`.*

M15 · Recuca guarda su propia copia del PDF ya firmado. Hasta ahora solo
existía dentro de OpenSign.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-205.

---

### DEC-206 — Recuca guarda la copia firmada y, si el documento es del catálogo, la deja en la ficha

**Contexto.** En la prueba en vivo del 26 de noviembre (DEC-205, solicitud
#19), Sofía firmó el documento, lo descargó desde la evidencia de la firma y
le llegó **sin firma**. La revisión del código lo explicó:

- DEC-188 (V17) guardó en Recuca la copia de lo que se **envió** a firma. Eso
  es lo que entregaba «Descargar documento».
- El PDF **firmado** vivía solo en el almacenamiento de OpenSign. El sondeo
  (CU-123) lo descargaba un momento para calcular su huella SHA-256
  (DEC-199), la guardaba como evidencia y descartaba el archivo.
- El enlace al firmado que queda en la evidencia trae un token que vence a
  los pocos minutos. Si OpenSign se reinstala o pierde su volumen, el
  documento firmado se pierde.

#### Lo que decidió Sofía (26 nov)

1. **Guardar el firmado.** El sondeo descarga el PDF firmado y lo guarda en
   el almacén de Recuca. «Descargar» entrega el firmado, y el original sigue
   disponible. Las solicitudes ya firmadas se recuperan desde OpenSign.
2. **En la ficha, como versión nueva.** Si el documento firmado es del
   catálogo, la copia firmada queda como versión nueva del documento en la
   ficha del empleado. La original queda en el historial de versiones.

#### La decisión

1. **V29.** `firma.solicitud_firma` gana el quinteto `archivo_firmado_*`
   (ruta, nombre, formato, tamaño y huella), nulo hasta que se guarda. Los
   CHECK exigen las cinco columnas juntas, solo con estado `FIRMADO`, y
   formato `PDF`. `documental.version_documento.origen` acepta el valor nuevo
   `FIRMA_DIGITAL`.
2. **Dominio.** `SolicitudDeFirma.adjuntarCopiaFirmada` solo procede sobre
   una solicitud firmada y una sola vez. El puerto `ProveedorDeFirmaDigital`
   gana `descargarDocumentoFirmado(referencia)`. OpenSign vuelve a pedir el
   documento para obtener un `SignedUrl` vigente, porque el de la consulta de
   estado puede haber vencido.
3. **Sondeo (CU-123).** Después del barrido de pendientes, cada solicitud
   `FIRMADO` sin copia (`firmadasSinCopiaFirmada`) descarga el PDF firmado y
   lo guarda en la carpeta `firma` con el nombre del original más
   `-firmado.pdf`. Es un paso aparte de la transición a firmado: si la
   descarga falla, la firma ya quedó registrada y la copia se reintenta en la
   vuelta siguiente. El registro del sondeo dice cuántas copias guardó y
   cuántas siguen pendientes. El mismo paso recupera las firmadas antes de
   DEC-206.
4. **Evento `CopiaFirmadaGuardada`** (en `recuca-compartido`). Lo escucha
   `ReaccionesAlEstadoDeFirma`. Si el documento es `DOCUMENTO_EMPLEADO`,
   `RegistrarEstadoDeFirmaDelDocumento.alGuardarseCopiaFirmada` agrega la
   versión siguiente:
   - Origen `FIRMA_DIGITAL`, sin `cargadoPor`.
   - **No borra la marca de firmado.** Una carga normal (CU-021 FA-01) sí la
     borra (DEC-200); por eso no pasa por `actualizarClasificacion`.
   - Solo si la versión vigente sigue siendo el archivo que se envió a firma
     (misma huella). Si alguien cargó otro mientras la firma estaba en curso,
     no se apila el firmado encima: queda en la solicitud de firma y se
     registra un aviso en el log. Si la versión vigente ya es la copia, no
     hace nada.
   - Los contratos y los documentos «Otro» no cambian en otro módulo: su
     copia firmada se descarga desde la solicitud de firma.
5. **Descarga.** `GET /api/firma/solicitudes/{id}/descargar` admite
   `?copia=firmada` u `?copia=original`. Sin parámetro, entrega la firmada si
   existe y, si no, la original. La respuesta de la solicitud gana
   `tieneArchivoFirmado`.
6. **Pantallas.**
   - **Evidencia de la firma:** «Descargar firmado» y «Descargar original (sin
     firma)». Mientras la copia no está guardada, la pantalla lo explica.
   - **Versiones del documento en la ficha:** el origen nuevo se muestra como
     «Copia firmada, guardada al completarse la firma digital».

**Qué no cambia.** La huella de la evidencia (DEC-199) se sigue calculando
igual. En una solicitud con varios firmantes, la huella de un firmante
intermedio es la del documento cuando él firmó, y no tiene por qué coincidir
con la copia final. La del último firmante sí coincide.

**Verificado.**

- **Pruebas:**
  - 2 pruebas de dominio nuevas (`SolicitudDeFirmaTest`).
  - 1 prueba HTTP nueva en `AvisoDeFirmaPendienteComoAplicacionTest`, con
    OpenSign simulado. Envía un documento del catálogo, el sondeo detecta la
    firma y se comprueba:
    - la copia guardada y su nombre;
    - `tieneArchivoFirmado`;
    - las tres formas de descargar;
    - la versión 2 `FIRMA_DIGITAL` vigente y la 1 no vigente;
    - que la ficha sigue en `FIRMADO`;
    - que una segunda vuelta del sondeo no repite nada.
  - ArchUnit sin cambios.
  - Suite completa del backend el 27 nov: 609 pruebas, 0 fallos (eran 606).
- **Frontend:** `ng build` sin errores y 146 pruebas.
- **En vivo, 27 nov:** V29 se aplicó a la base local al arrancar el backend.
  En su primera vuelta con OpenSign arriba, el sondeo recuperó las 5
  solicitudes firmadas:
  - #9 y #18 (contratos);
  - #12, #15 y #19 (tipo «Otro»).
  
  En la #19 y la #18, la huella de la copia coincide con la de la evidencia de
  la firma. En la #15 coincide la del último firmante.

- **En vivo en Edge, 27 nov:**
  - **Descarga desde la evidencia (#19).** «Descargar firmado» entrega
    `prueba-m15-correo-firmado.pdf` (44.330 bytes), con la misma huella que la
    evidencia de la firma. «Descargar original (sin firma)» entrega el de 410
    bytes.
  - **Documento del catálogo (#20).** «Acta de dotación», tipo Dotación,
    enviada solo al empleado #47 «prueba contrato» y firmada por Sofía desde
    el correo. En la vuelta de las 9:15 el sondeo la pasó a `FIRMADO` y guardó
    la copia (el log dice «1 copia(s) del PDF firmado guardadas»).
  - **La ficha del #47** muestra la versión 2 vigente, «Copia firmada,
    guardada al completarse la firma digital», sin `cargadoPor`, y la versión
    1 del administrador en el historial. El documento sigue `VIGENTE` y
    `FIRMADO`. La versión 2 se descarga desde la ficha con la misma huella
    que la evidencia de la firma (45.313 bytes).
  - La invitación de la #20 también salió por el SMTP de Recuca: MailHog
    quedó vacío.

------------------------------------------------------------------------

## Decisión DEC-207 (1 dic 2026)

*Texto copiado de `Decisiones_DEC-207.md`.*

M02 y M03 · Se completa CU-018: cada vínculo laboral cerrado se consulta
aparte, con sus contratos, documentos, novedades y capacitaciones. Y la carta y
la liquidación se pueden cargar después del retiro, como pide CU-017 FA-01.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-206.

---

### DEC-207 — Consulta por vínculo cerrado (CU-018) y carga del retiro en el vínculo que el retiro cerró (CU-017 FA-01)

**Contexto.** En la revisión en vivo del 1 de diciembre, la ficha del
empleado #2, que reingresó y tiene dos vínculos cerrados, decía: «la consulta
de los periodos cerrados y sus bloques es CU-018, pendiente de construcción».
El README y la sustentación daban M02 por completo. Lo construido de CU-018
era solo la parte del listado: «Incluir retirados» y la ficha del retirado en
modo consulta. Faltaban el paso 5 («el sistema muestra los periodos
laborales cerrados con sus documentos, contratos, novedades y
capacitaciones») y FA-01 (los periodos cerrados de un empleado activo que
reingresó).

Lo que se veía antes de esta decisión:

- **Documentos.** La tarjeta de la ficha mostraba solo los del vínculo
  vigente. En un retirado, que no tiene vínculo vigente, salía vacía: sus
  documentos existían pero no se podían consultar desde ninguna pantalla.
- **Contratos y novedades.** Las tarjetas muestran el historial completo, de
  todos los vínculos juntos.
- **Capacitaciones.** La tarjeta ya tenía la casilla «Incluir periodos
  laborales anteriores» (DEC-205), que los mezcla todos.

En la misma revisión apareció un segundo hueco. CU-017 FA-01 dice que el
retiro se registra aunque falten documentos, «que pueden cargarse después
(CU-021)». Pero CU-021 FE-03 rechaza toda carga a un empleado retirado
(`EMPLEADO_NO_ACTIVO`). Una vez registrado el retiro, la carta y la
liquidación ya no se podían subir. La pantalla del retiro, además, seguía
diciendo que M03 era un «módulo pendiente de construcción» (texto de DEC-112,
del 14 sep).

#### Lo que decidió Sofía (1 dic)

1. **Construir la consulta de CU-018** en esta misma tanda (opción B de la
   revisión).
2. **Incluir la carga después del retiro**, solo en el vínculo que el retiro
   cerró.

#### La decisión

1. **Una pantalla por vínculo cerrado**, `/empleados/:id/vinculos/:periodoId`,
   en modo consulta: fechas y motivo del retiro, contratos (con descarga),
   documentos (con enlace a sus versiones y la descarga), novedades y
   capacitaciones de ese vínculo, y nada del vigente (RN-13). Se llega desde
   la tarjeta nueva «Vínculos laborales cerrados» de la ficha, que aparece en
   los activos que reingresaron y en los retirados, con el más reciente
   primero. Reemplaza al marcador «pendiente de construcción».
2. **Sin endpoints nuevos.** Las cuatro consultas que ya usaba la ficha
   aceptan un `periodoLaboralId` opcional:
   - `GET /api/documental/empleados/{id}/documentos`
   - `GET /api/empleados/{id}/contratos`
   - `GET /api/ausentismo/empleados/{id}/historial`
   - `GET /api/capacitaciones/empleados/{id}/historial` (ahí manda sobre
     `incluirPeriodosAnteriores`)

   Cada módulo filtra en su propio caso de uso, con el `periodo_laboral_id`
   que sus tablas ya tenían. Sin el parámetro responden lo mismo que antes. Un
   vínculo de otro empleado responde vacío, no los datos de ese otro.
3. **CU-017 FA-01.** `POST /api/documental/empleados/{id}/documentos` acepta
   `periodoLaboralId`. Solo lo admite si el empleado está retirado y el
   vínculo es el que cerró su retiro (el de número más alto). Con un empleado
   activo, o con un vínculo cerrado más antiguo, responde 409
   `VINCULO_NO_ADMITE_CARGA`. Sin el parámetro, FE-03 sigue igual. El puerto
   nuevo `VinculoCerradoDelRetirado` (M03) lo implementa el mismo adaptador
   del vínculo vigente. La carga se audita como cualquier otra
   (`DOCUMENTO_CARGADO`, con el vínculo cerrado y el motivo «CU-017 FA-01»).
   En pantalla: «Cargar documento» en la consulta de ese vínculo, que abre la
   carga normal con `?vinculo=`.
4. **Textos corregidos.** «Mi ficha» del empleado perdió la tarjeta
   «Documentos · Módulo pendiente de construcción · M03», que convivía con «Mis
   documentos». La pantalla del retiro explica dónde se cargan después la
   carta y la liquidación.

#### Lo que no cambia

- Las tarjetas de contratos y novedades de la ficha siguen mostrando todos
  los vínculos juntos, como antes. Ajustarlas al vínculo vigente cambiaría
  pantallas que Sofía ya revisó; queda para cuando ella lo decida.
- Un vínculo cerrado no recibe contratos, novedades ni capacitaciones nuevos.
  Solo documentos, y solo el último de un retirado.
- Las acciones sobre un documento de un vínculo cerrado (corregir el
  vencimiento, retirarlo de la vista) siguen sin ofrecerse desde la consulta.

#### Consecuencias

- **Sustituye parcialmente a CU-021 FE-03** en ese único caso, como lo pide
  el propio CU-017 FA-01. **Complementa a DEC-112:** la pantalla del retiro
  sigue sin cargador propio, pero ya no remite a un módulo pendiente.
- **Pruebas.** `PeriodosCerradosComoAplicacionTest`, 6 pruebas por HTTP como
  `recuca_app`, con un empleado que recorre vínculo 1, retiro, carta después
  del retiro, reingreso y segundo retiro, usando los casos de uso reales.
  Frontend: `ng build` y las 146 pruebas en verde.
- **Sin migración.** El esquema ya tenía todo lo necesario.

#### Verificado en vivo

Verificado en vivo en Edge el 1 de diciembre, con el backend reiniciado con
este código:

- **Empleado #2** (reingresó, dos vínculos cerrados): la tarjeta lista los dos,
  el más reciente primero. El vínculo 1 se abre en modo consulta con fechas,
  motivo y observaciones del retiro; vacío, como confirma la base.
- **Empleado #3** (reingresó, con datos en el vínculo vigente): las tarjetas de
  documentos, contratos y capacitaciones de la ficha siguen como antes, y la
  tarjeta nueva lista su vínculo cerrado.
- **Empleado #48** (de prueba, retirado): la consulta de su vínculo muestra la
  licencia de luto de ese vínculo y el botón «Cargar documento». Se cargó
  «Carta de renuncia (prueba DEC-207)» como «Otro»: quedó en el vínculo 51,
  auditada como `DOCUMENTO_CARGADO` con el motivo «CU-017 FA-01», y la pantalla
  de versiones la muestra con su descarga. El documento queda como dato de
  prueba.
- **Retiro:** la pantalla del #47 muestra el texto nuevo, sin registrar ningún
  retiro.
- **No verificado en vivo:** «Mi ficha» sin la tarjeta vieja (exige entrar como
  empleado) y el rechazo `VINCULO_NO_ADMITE_CARGA`, que cubre la prueba de
  integración.

------------------------------------------------------------------------

## Decisión DEC-208 (1 dic 2026)

*Texto copiado de `Decisiones_DEC-208.md`.*

M02 y M05 · Las tarjetas de contratos y novedades de la ficha muestran solo el
vínculo vigente. Y los días de una novedad tienen que caber en sus fechas.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-207.

---

### DEC-208 — Tarjetas de la ficha solo con el vínculo vigente, y días de la novedad dentro de su rango

**Contexto.** En la revisión en vivo del 1 de diciembre, después de DEC-207,
quedaron tres hallazgos:

1. Las tarjetas «Contratos» y «Novedades y tiempos» de la ficha mostraban el
   historial de todos los vínculos juntos. Documentos y capacitaciones ya
   mostraban solo el vigente.
2. El permiso del #3 del 28 al 30 de septiembre de 2026 tiene 4 días hábiles y
   4 totales en un rango de 3 días calendario. RN-12 guarda los días tal como
   se digitan, sin recalcularlos, y nada impedía que se digitaran más días de
   los que caben en las fechas.
3. En los dos reportes de M13 las casillas («Mostrar también los totales por
   cargo», «Incluir periodos laborales anteriores») salían centradas encima de
   su texto.

**Decisiones de Sofía (1 dic).**

- Las tarjetas de contratos y novedades tienen solo el vínculo vigente.
- Se agrega la validación de los días.
- Se corrige la casilla.
- El orden de las novedades en la ficha se deja como está: por fecha de
  registro, la más reciente primero.

**Decisión.**

1. **Tarjetas de la ficha.** `ContratosDelEmpleado` y `AusentismoDelEmpleado`
   reciben el `periodoLaboralId` del vínculo vigente y lo pasan a las
   consultas que DEC-207 ya admitía, sin endpoints nuevos. En un retirado, que
   no tiene vínculo vigente, las dos tarjetas remiten a «Vínculos laborales
   cerrados», donde cada vínculo tiene su pantalla (CU-018).
2. **Días dentro del rango.** Al registrar una novedad (CU-040, CU-044) o al
   aprobar una solicitud (CU-041), los días totales no pueden superar los días
   calendario entre la fecha de inicio y la de fin, ambas incluidas. Los días
   hábiles no pueden superar los totales. Si no se cumple, la respuesta es
   409 `DIAS_FUERA_DEL_RANGO`, con un mensaje que dice cuántos días caben.
   RN-12 sigue igual: los días no se recalculan, solo se rechaza lo
   imposible. La regla está en `NovedadDeAusentismo` y no se aplica al
   rehidratar: las novedades ya guardadas, como el permiso del #3, se leen tal
   cual.
3. **Casilla.** `.campo--linea` agrega `flex-direction: row`, porque el estilo
   global `.campo` la ponía en columna. El mismo arreglo se aplica a la
   biblioteca, que tenía la misma clase.

**Pruebas.** Una prueba nueva por HTTP en `AusentismoComoAplicacionTest`:
4 días totales en un rango de 3 responde 409, y 3 hábiles con 2 totales,
también.

Suite completa: 616 pruebas, 0 fallos. Frontend: 146.

**Sin migración.**

**Verificado en vivo (Edge, 2 dic).** Un permiso del #3 del 14 al 16 de
diciembre con 4 días totales se rechazó con el mensaje «Los días totales (4)
no pueden superar los 3 días calendario…» y no quedó guardado (siguen 6
novedades). Las casillas de los dos reportes quedan al lado de su texto. Las
tarjetas de la ficha se verificaron el 1 dic con el #3 (vigente) y el #48
(retirado).

------------------------------------------------------------------------

## Decisión DEC-209 (2 dic 2026)

*Texto copiado de `Decisiones_DEC-209.md`.*

M15 · El firmante pone su firma donde quiera, y Recuca rechaza la que termina
sin firma. Los correos del sistema quedan con el texto y el diseño de
producción.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-208.

---

### DEC-209 — Firma ubicada por el firmante, revisión de la firma vacía y correos de producción

**Contexto.** Recuca mandaba a OpenSign un recuadro de firma fijo: página 1,
abajo a la izquierda. El firmante no podía moverlo. Sofía pidió el 2 de
diciembre que el firmante pudiera deslizar el recuadro hasta donde quiere
firmar.

**Lo que se probó en vivo (2 dic, con el #47).**

1. **`AllowModifications` sin recuadro fijo** (solicitud #21). OpenSign muestra
   al firmante un panel de campos para arrastrar la firma a cualquier página.
   Pero deja finalizar sin poner ninguna firma, y aun así anuncia «¡El
   documento ha sido firmado con éxito!».
2. **Recuadro obligatorio ubicado por el administrador al enviar** (solicitud
   #22). Se construyó una vista del PDF en «Enviar a firma» para arrastrar el
   recuadro de cada firmante. OpenSign lo respetó (página 2, en el sitio
   elegido) y no dejó finalizar sin firmar. Pero el firmante sigue sin poder
   moverlo: OpenSign bloquea los campos que asigna el remitente
   (`Placeholder.jsx`, `assignedWidgetId`). Sofía no lo eligió; el borrador
   quedó en un `git stash` («DEC-209 borrador: el admin ubica la firma al
   enviar»).
3. La tercera opción, modificar el código de OpenSign para que el firmante
   mueva su recuadro obligatorio, no se eligió. Exigía una imagen propia de
   OpenSign, mantener el cambio en cada actualización y publicarlo por su
   licencia AGPL.

**Decisión de Sofía (2 dic).** El firmante pone la firma donde quiera, y Recuca
revisa después.

1. **Envío.** El documento va a OpenSign con `AllowModifications: true` y sin
   recuadro fijo. Cada firmante arrastra el campo «Firma» desde el panel a la
   página y el lugar que elija.
2. **Revisión.** Cuando el firmante finaliza sin firmar, la entrada `Signed`
   de su `AuditTrail` queda con `Signature` vacío; cuando firma, trae la imagen
   de la firma (verificado en vivo con las dos). El adaptador de OpenSign
   convierte la entrada vacía en un rechazo, con el motivo «Finalizó en
   OpenSign sin poner su firma en el documento. Hay que enviárselo de nuevo.».
   Así la solicitud queda `RECHAZADO` por el camino que ya existía: no se
   guarda como firmada en la ficha, el administrador recibe el aviso y la puede
   volver a enviar. No hace falta un estado nuevo ni una migración.
3. **Nombre del documento.** El correo y OpenSign muestran el nombre que el
   documento tiene en Recuca, no el del archivo. Antes, dos solicitudes con el
   mismo PDF llegaban con correos idénticos. `DocumentoAFirmar` lleva ahora
   `nombreParaMostrar`.
4. **Correos de producción.** Todos los correos del sistema salen con el mismo
   diseño (`ServidorDeCorreo`): encabezado «Recuca», el contenido y un pie de
   correo automático («Recuca · Recorrido de la Cultura Cafetera. Este es un
   correo automático: por favor no lo responda. Si tiene dudas, comuníquese
   con el área de Talento Humano.»), también en el texto plano. Además:
   - La invitación a firmar ya no dice «Prueba Recuca (RECUCA (prueba)) le
     solicitó…», el nombre de la cuenta de servicio de OpenSign. Dice «Recuca
     le envió el documento «…» para que lo revise y lo firme», explica cómo
     firmar y enlaza «Mis firmas».
   - Acceso, recuperación de contraseña y contraseña cambiada: saludo, botón
     para la acción principal y «avise al área de Talento Humano».
   - Se quitaron los códigos internos (RF-USR-15, CU-004…) de los textos que
     llegan por correo o a la bandeja.

**Pruebas.** `ServidorDeCorreoTest` (3 pruebas: párrafos, encabezado y pie,
botón). La revisión de la firma vacía se verificó en vivo: la solicitud #24
quedó `RECHAZADO` con el motivo, y la #23, firmada con firma escrita en la
página 2, quedó `FIRMADO` con la copia guardada y la imagen de la firma en la
página 2.

**Sin migración.**


------------------------------------------------------------------------

## Decisión DEC-210 (9 dic 2026)

*Texto copiado de `Decisiones_DEC-210.md`.*

Producción en Railway · Imagen de Docker con la API y el Angular en un solo
servicio, archivos en el bucket S3 de Railway y plan Pro.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-209.

---

### DEC-210 — Imagen de producción, bucket S3 y plan Pro de Railway

**Contexto.** DEC-042 eligió Railway (plan Hobby, US East) con un solo
servicio de Spring Boot que sirve también el Angular, PostgreSQL gestionado con
recuperación a un punto en el tiempo y un bucket S3 nativo para los archivos.
Al preparar el despliegue, el 9 de diciembre, faltaban tres cosas:

1. No había `Dockerfile` ni forma de que el backend sirviera el Angular
   compilado.
2. Solo existía el adaptador de almacenamiento local (DEC-155); el de S3
   estaba anotado como trabajo futuro.
3. Las condiciones de Railway cambiaron desde agosto. Según su documentación y
   su soporte, en el plan Hobby un volumen llega como máximo a 5 GB y no tiene
   copias, y las copias programadas y la recuperación a un punto en el tiempo
   de PostgreSQL son solo del plan Pro.

Sofía explicó además que, al terminar sus prácticas, el sistema pasa a la
empresa y nadie lo va a mantener: lo que se despliegue no debe necesitar
cambios con los años.

**Decisiones de Sofía (9 dic).**

- Los archivos van al **bucket** de Railway, no a un volumen. Se le propuso
  primero el volumen, que no exigía código; con el límite de 5 GB, la falta de
  copias en Hobby y los 20 años de conservación de DEC-043, se cambió la
  recomendación.
- La empresa contrata el **plan Pro** (20 USD al mes, con 20 USD de uso
  incluidos; estimado de 20 a 30 USD al mes con Recuca, PostgreSQL, Gotenberg
  y OpenSign). La cuenta es de la empresa, con su correo y su tarjeta, y
  Sofía entra como invitada.
- OpenSign se aloja en el mismo proyecto de Railway (DEC-185 sigue vigente).
- El correo de producción es el que ya está configurado, que es el de la
  empresa.

**Decisión.**

1. **Imagen única** (`recuca-app/Dockerfile`), en tres etapas: `ng build` con
   Node 24, `mvnw package` con Java 21 y una imagen final con solo el JRE, el
   `.jar` y la carpeta `browser` del Angular. Corre con un usuario sin
   privilegios. `.dockerignore` y `.railwayignore` dejan fuera `.env`, datos
   locales, respaldos, `puesta_en_marcha/` y las dependencias instaladas.
2. **El backend sirve el Angular** (`ConfiguracionDeLaAplicacionWeb`) solo si
   existe `RECUCA_WEB_ESTATICOS`, que la imagen fija en `/app/web`. Las rutas
   del Angular devuelven `index.html`; un archivo con extensión que no existe
   da 404; `/api/**` y `/actuator/**` nunca caen en la página. En desarrollo
   no cambia nada: sigue `ng serve`.
3. **Seguridad web.** `/api/**`, `/actuator/**` y `/error` siguen exigiendo
   sesión; el resto (HTML, JS y CSS del Angular) es público, como en cualquier
   sitio. Los datos siguen detrás de la API.
4. **Adaptador S3** (`AlmacenDeArchivosS3`, AWS SDK 2.59.0), elegido con
   `RECUCA_ALMACENAMIENTO_TIPO=s3`, que la imagen trae por omisión. Cumple el
   mismo contrato que el local: la ruta es la carpeta y un UUID, el nombre
   original va aparte, la huella SHA-256 sale de los bytes reales, no hay
   borrar ni listar (RN-19). Variables: `RECUCA_S3_BUCKET`,
   `RECUCA_S3_PUNTO_DE_ACCESO`, `RECUCA_S3_REGION`,
   `RECUCA_S3_CLAVE_DE_ACCESO`, `RECUCA_S3_CLAVE_SECRETA` y
   `RECUCA_S3_ESTILO_DE_RUTA`. Ninguna tiene valor por omisión: si falta una,
   o si el bucket no existe o no se alcanza, el backend no arranca y dice por
   qué. Sin la variable de tipo, en desarrollo y en las pruebas, sigue el
   adaptador local.
5. Esta decisión sustituye parcialmente a **DEC-042** en el plan (Pro en vez
   de Hobby) y completa a **DEC-155** (el adaptador de S3 ya existe).

**Pruebas.** `AlmacenDeArchivosS3Test` (4) contra un servidor S3 real por
HTTP (S3Mock de Adobe en Testcontainers; MinIO retiró sus imágenes públicas):
guardar y leer los mismos bytes con su huella, dos archivos con el mismo
nombre que no se pisan, rutas inválidas o inexistentes rechazadas, y arranque
fallido con el bucket inexistente o sin credenciales.

**Verificado en la imagen**, en local:

- en modo local, `/` y las rutas del Angular devuelven la página, un `.js`
  inexistente da 404 y la API sin sesión da 401;
- en modo S3, con S3Mock, arranca y encuentra el bucket; con un bucket
  inexistente se detiene con «No se pudo alcanzar el bucket «no-existe»».

Esa prueba encontró un defecto que las pruebas unitarias no veían: con dos
constructores, Spring no sabía cuál usar. Se corrigió con `@Autowired`.

**No verificado todavía:** el despliegue en Railway, que espera la cuenta de
la empresa. *Verificado el 15 dic: ver DEC-211.*

**Sin migración.**

------------------------------------------------------------------------

## Decisión DEC-211 (15 dic 2026)

*Texto copiado de `Decisiones_DEC-211.md`.*

Recuca en producción · Despliegue en Railway, datos que pasan desde la base de
desarrollo, gasto sin tope, custodia de la clave y textos sin lenguaje técnico.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-210.

---

### DEC-211 — Despliegue en Railway y datos iniciales de producción

**Contexto.** DEC-210 dejó lista la imagen y el adaptador del bucket. Faltaba lo
que dependía de la empresa:

- La empresa pagó el plan Pro y abrió la cuenta con `recursoshumanos@recuca.com`.
- La empresa preguntó por la factura electrónica. Railway no emite factura DIAN. El
  gasto se soporta con el documento soporte de adquisiciones a no obligados a
  facturar (Resolución DIAN 167 de 2021), que genera el contador de la empresa.

**Decisiones de Sofía (15 dic).**

1. **Producción no arranca vacía.** Se sube una copia de la base de desarrollo, que
   ya tiene los empleados, los cargos y los datos de Hik-Connect reales, sin las
   pruebas. Se borra:
   - Los empleados #3, #4, #47 y #48, que eran de prueba, con todo lo suyo: cuentas,
     contratos, documentos, novedades, solicitudes y marcaciones.
   - Las 22 marcaciones de la huella de Jhon (#7) que quedaron a nombre del #3. Sofía
     eligió borrarlas, no pasárselas a Jhon.
   - Todas las capacitaciones e inducciones.
   - Todas las solicitudes de firma.
   - La plantilla «Prueba QA indefinido parcial».
   - Dos documentos de Juan David (#23).
   - La biblioteca completa.
   - Las notificaciones.
   - De la bitácora, solo los 153 registros ligados a lo de prueba. Los demás quedan
     intactos, porque la bitácora es la traza legal.

   Quedan:
   - 44 empleados;
   - 23 cargos;
   - 31 identificadores de Hik-Connect;
   - 1.641 marcaciones;
   - 792 registros de bitácora;
   - 2 cuentas, las de Mauricio López Castrillón: la principal y la de respaldo.

   No queda ningún archivo, así que no hubo nada que subir al bucket. El script es
   `recuca-app/puesta_en_marcha/02_limpieza_para_produccion.sql`. Corre sobre una
   copia, nunca sobre la base de desarrollo.
2. **La clave de cifrado es la misma de desarrollo.** Seis empleados tienen cifrados
   sus hábitos de vida y salud, y con otra clave no se podrían leer.
   **Mauricio (RRHH) guarda la copia de la empresa.**
3. **Dirección:** la gratuita de Railway, `recuca-production.up.railway.app`.
4. **Gasto:**
   - Alerta por correo a los US$20.
   - **Sin tope duro.** Con un tope, Railway apaga los servicios al alcanzarlo, y la
     empresa prefiere que el sistema nunca se detenga.
   - Para mantener el gasto cerca de los US$20 del plan:
     - límite de memoria de Java;
     - modo reposo para Gotenberg y la página de OpenSign;
     - límite de caché de MongoDB.
   - La estimación inicial, sin ajustes, era de US$25 a 35. La empresa la consideró
     alta.
5. **La cuenta de servicio de OpenSign** se llama «Recuca» y usa
   `recursoshumanos@recuca.com`. Ese nombre es el que ven los empleados en los
   correos de firma, y sus respuestas llegan a ese buzón.
6. **Poca intervención después de la entrega.** Por eso:
   - las versiones de OpenSign y Gotenberg están fijas;
   - las copias son automáticas;
   - el sistema no se apaga por gasto.

**Lo que se montó.** Detalle técnico en `recuca-app/puesta_en_marcha/railway/LEEME.md`.

- **Proyecto `recuca`, todo en US East**, con estos servicios:
  - Recuca;
  - PostgreSQL 18;
  - el bucket `archivos`;
  - Gotenberg;
  - OpenSign, en tres partes (Caddy, servidor y página) más MongoDB.
- **Copias automáticas:**
  - base de Recuca: diarias, semanales y mensuales;
  - OpenSign: diarias y semanales;
  - una copia manual de la carga inicial.
- **Secretos:**
  - las contraseñas de la base, la clave maestra y el certificado de OpenSign se
    generaron al montar todo;
  - los demás secretos salieron del `.env` de desarrollo;
  - todos fueron directo a las variables de Railway, sin mostrarse en pantalla;
  - el acceso público temporal a la base se borró al terminar la carga.

**Verificado en producción el 15 dic:**

- **Arranque:** Recuca arrancó, Flyway validó las 29 migraciones sin aplicar
  ninguna y el bucket respondió.
- **Respuestas públicas:** la API sin sesión da 401, y en las respuestas aparecen
  HSTS, `nosniff` y `X-Frame-Options`.
- **OpenSign:** responde, su correo conectó y la cuenta de servicio inicia sesión.
- **Pantallas,** con la sesión de Sofía y sin crear datos:
  - el listado de 44 empleados;
  - la ficha de Mauricio con sus hábitos de vida descifrados, lo que confirma la
    clave;
  - cargos, mapeo de Hik-Connect, ausentismo, reportes, bitácora y biblioteca vacía.
- **Alerta de seguridad:** el aviso de uso de la cuenta de respaldo llegó a la
  bandeja.

**Correcciones durante el despliegue:**

- **Región:** Railway creó las bases en Ámsterdam. Se movieron a US East antes de
  cargar datos.
- **Chequeo de salud:** `/actuator/health` no existe, porque el proyecto no trae el
  actuator de Spring. El chequeo de Railway usa `/`.
- **Textos:**
  - La limpieza de textos (`fix/textos-sin-codigos`) quitó los códigos internos y
    el lenguaje técnico de lo que ve el usuario.
  - En producción aparecieron dos frases más, en Biblioteca y en Firmas, que también
    se corrigieron.

**No verificado en producción:** generar un contrato en PDF y una firma real. Se
probará con el primer uso real, cuando la empresa cargue su plantilla, porque todo
lo que se crea en producción queda en la bitácora para siempre.

**Consecuencias.**

- Cierra lo que DEC-210 dejó como «no verificado todavía».
- DEC-042 queda así: Railway y US East siguen vigentes; el plan es Pro (DEC-210).

**Sin migración.**

------------------------------------------------------------------------

## Decisión DEC-212 (17 dic 2026)

*Texto copiado de `Decisiones_DEC-212.md`.*

Firma de archivos con tildes en el nombre, pantallas sin códigos internos y
manual de usuario del administrador.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-211.

---

### DEC-212 — Correcciones encontradas al escribir el manual del administrador

**Contexto.** Al recorrer el sistema para escribir el manual aparecieron dos
problemas en producción. Sofía pidió corregirlos y volver a desplegar.

1. **Enviar a firma fallaba si el nombre del PDF tenía tildes, ñ, espacios o
   paréntesis.** OpenSign solo admite nombres simples y rechazaba el archivo. Los
   contratos generados desde una plantilla no fallaban, porque su nombre ya es simple.
2. **Había textos falsos o técnicos a la vista del cliente:**
   - mensajes de módulos «no construidos», que ya no eran ciertos;
   - avisos con «empleado 13», «1 MESES» y fechas `2026-12-31`;
   - códigos como `INCAPACIDAD_DE_ORIGEN_COMUN` en Ausentismo, la bitácora y el
     historial;
   - «Cuenta #3» en la evidencia de firma.

**Decisión.**

1. OpenSign recibe un nombre simplificado (`nombreParaElProveedor`). Recuca conserva
   el original, y el firmante sigue viendo el nombre del documento.
2. Los avisos dicen el nombre de la persona, la fecha como `31/12/2026` y el plazo en
   palabras (`TextosParaAvisos`). La migración **V30** corrige la redacción de los ya
   emitidos. No toca la bitácora, que es inmutable.
3. Todas las acciones (110) y todos los registros de la bitácora tienen nombre
   legible. Una prueba compara la lista con el backend. Un código futuro sin nombre se
   muestra en palabras, no con guiones bajos.
4. La bandeja de notificaciones nombra y filtra los 11 tipos que se emiten. Antes
   faltaban siete y la columna «Tipo» salía vacía.
5. La evidencia de firma muestra el nombre de cada firmante (campo nuevo `nombre` en
   `RespuestaFirmante`).
6. «Anticipación de alertas» mostraba «días» aunque el aviso estuviera guardado en
   meses. El valor guardado era correcto. La lista ya muestra la unidad real.
7. El enlace a Cargos de «Registrar contrato» llevaba a una ruta inexistente.

**Verificación.** Suite del backend y del frontend sin fallos. Envío real a OpenSign
local de «Entrega de dotación año (2).pdf». Recorrido automático de 29 pantallas del
administrador sin códigos a la vista. La V30 se ensayó sobre la base de demostración.

**Manual.** `09_Manuales/Manual_de_usuario_Administrador` (`.docx` y `.pdf`), con
capturas de una base de demostración de empleados ficticios. El manual del empleado
queda pendiente.

**Despliegue.** La exportación debe hacerse como dice
`puesta_en_marcha/railway/LEEME.md` (`git archive HEAD "07_Construcción/recuca-app"`).
Con `git archive HEAD:07_Construcción/recuca-app` no se aplica `.gitattributes`,
`mvnw` sale con finales de línea de Windows y la construcción falla.

------------------------------------------------------------------------

## Decisión DEC-213 (17 dic 2026)

*Texto copiado de `Decisiones_DEC-213.md`.*

Textos que ve el empleado y manual de usuario del empleado.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-212.

---

### DEC-213 — Correcciones encontradas al escribir el manual del empleado

**Contexto.** Al recorrer el sistema con una cuenta de empleado aparecieron cuatro
detalles. Ninguno impedía usarlo. Sofía pidió corregirlos y volver a desplegar.

**Decisión.**

1. La confirmación de «Radicar ausentismo» muestra las fechas como `08/02/2027`, no
   como `2027-02-08`.
2. El correo y el aviso de firma ya no dicen que el documento por firmar está en «Mis
   firmas». Esa pantalla solo muestra el estado; el enlace para firmar llega únicamente
   por correo, y ahora los textos lo dicen así.
3. Si se rechaza una solicitud de ausentismo, el aviso al empleado incluye el motivo.
   Antes solo quedaba en la bitácora y el empleado no tenía dónde leerlo. Al rechazar,
   la pantalla le advierte al administrador que el empleado lo leerá.
4. Cuando no hay tipos de documento en el catálogo, «Solicitar carga de documento»
   indica qué hacer: usar «Otro» y escribir el nombre.

Los avisos ya emitidos conservan su texto. Sin migraciones ni cambios en la API.

**Verificación.** Suite del backend y del frontend sin fallos, con dos comprobaciones
nuevas sobre el texto de los avisos. Recorrido en la base de demostración: rechazo con
motivo, confirmación de vacaciones y envío real a OpenSign local.

**Manuales.** `09_Manuales/Manual_de_usuario_Empleado` (`.docx` y `.pdf`), con
empleados ficticios. Se actualizó una línea del manual del administrador (motivo del
rechazo).

------------------------------------------------------------------------

## Decisión DEC-214 (17 dic 2026)

*Texto copiado de `Decisiones_DEC-214.md`.*

Correcciones de la revisión final.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-213.

---

### DEC-214 — Ocho puntos encontrados al revisar todo el sistema

**Contexto.** Sofía pidió buscar cualquier otro detalle, falla o error. Se revisaron los
permisos de todas las operaciones, las pantallas con los dos roles en computador y
teléfono, los registros de producción y casos de uso poco comunes. No aparecieron fallas
de seguridad ni pérdida de datos, pero sí ocho puntos. Sofía pidió corregirlos todos.

**Decisión.**

1. **Regla de la contraseña.** Las pantallas pedían «mínimo 8 caracteres con mayúscula,
   minúscula y número», pero el sistema exige 12 y no pide combinaciones (RF-USR-08,
   DEC-064). La regla no cambia; se corrigen los textos.
2. **Contraseña actual equivocada.** Al cambiarla, la respuesta era 401 y la pantalla la
   tomaba por una sesión vencida: sacaba a la persona sin explicación, incluso en su
   primer ingreso. Ahora es 409 `CONTRASENA_ACTUAL_INCORRECTA` y el mensaje sale en el
   mismo formulario.
3. **Enlace de recuperación vencido y sesión vencida.** El enlace vencido, usado o
   inexistente responde 409 con «El enlace venció o ya se usó. Solicite uno nuevo». Si
   vence la sesión, el ingreso lo dice.
4. **Volver a donde estaba.** Equivocarse de contraseña al entrar ya no cambia la
   dirección, así que se conserva el regreso a la confirmación del código QR. También se
   vuelve a la misma pantalla después de una sesión vencida.
5. **Archivos grandes.** El navegador revisa el tamaño antes de enviar y lo explica. Se
   admite un archivo de 10 MB exactos y la petición completa puede sumar 30 MB, porque
   las capacitaciones externas llevan varios certificados. Los errores que genera Spring
   ya no llegan en inglés. Las pantallas indican el límite.
6. **Fechas de las ausencias.** Se rechazan los años mal escritos (antes del 2000 o a más
   de dos años) y los rangos de más de 366 días. Se advierte, y se admite al confirmar,
   si hay otra ausencia en esas fechas o si son anteriores al ingreso. Vale para la
   solicitud del empleado y para el registro del administrador. Aprobar sobre otra
   ausencia ya aprobada también pide confirmación.
7. **Retiro.** No admite fecha futura: surte efecto al registrarse y dejaría sin acceso a
   quien todavía trabaja.
8. **Marcaciones que llegan tarde.** Cada sincronización vuelve a mirar los tres días
   anteriores a la última. Un lector sin internet entrega después las marcaciones, con su
   hora real, y antes quedaban fuera. Las ya registradas se descartan por su
   identificador. Si una corrida falla a la mitad, la marca guardada no retrocede.

**Alternativas.** Prohibir las ausencias anteriores al ingreso se descartó: en los datos
reales hay una, y la fecha de ingreso registrada puede no ser exacta. Programar retiros a
futuro se descartó por el alcance: exigiría una tarea que los aplique en su día.

**Consecuencias.** Sin migraciones. En la API cambian los dos códigos de respuesta de los
puntos 2 y 3, y hay un campo opcional, `confirmarTraslape`, al solicitar y al aprobar una
ausencia.

------------------------------------------------------------------------

## Decisión DEC-215 (18 dic 2026)

*Texto copiado de `Decisiones_DEC-215.md`.*

Terminar un contrato sin fecha futura.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-214.

---

### DEC-215 — La terminación de un contrato no admite fecha futura

**Contexto.** Al cerrar DEC-214 quedó un detalle aparte: **Terminar** aceptaba una fecha
futura, pero el contrato quedaba terminado en el momento de registrarlo. Si el
administrador registraba hoy un contrato que vence el 10 de enero, la ficha mostraba a la
persona sin contrato vigente durante esas semanas y se apagaban los avisos de
vencimiento. Sofía preguntó si no era correcto que terminara en su fecha. Ya es así sin
hacer nada: el contrato sigue vigente hasta su fecha y el sistema avisa antes
(CU-037). Sofía pidió aplicar la misma regla que en el retiro.

**Decisión.** La fecha de terminación puede ser hoy o una fecha anterior. Si el contrato
todavía no empieza, el límite es su fecha de inicio, para que se pueda cancelar uno
registrado por error o que la persona no llegó a firmar. Una fecha posterior responde
409 `TERMINACION_EN_FECHA_FUTURA` con la explicación. La pantalla no deja elegir una
fecha posterior y lo indica debajo del campo. El manual del administrador lo explica en
«Acciones sobre un contrato».

**Alternativas.** Programar la terminación para que se aplique sola ese día se descartó:
exige una tarea diaria nueva y no aporta, porque la fecha final ya está en el contrato.

**Consecuencias.** Sin migraciones. El registro de contratos históricos ya terminados
(CU-031 FA-02) no cambia.

------------------------------------------------------------------------

# Estado al 17 de diciembre de 2026

## Decisiones no vigentes, en un solo sitio

| # | Decisión | Qué pasó |
|---|---|---|
| 007 | El retiro se bloquea si hay firmas pendientes | Sustituida por **DEC-009**: contradecía RN-14 |
| 037 | Acceso del empleado a biblioteca por solicitud | Sustituida por **DEC-039**: la premisa era falsa, el empleado no accede |
| 063 | El cambio de contraseña cierra todas las sesiones | Anulada por **DEC-065**: se decidió sobre algo que CU-129 ya había resuelto |
| 105 | Enlaces solo sobre superficie blanca | Sustituida parcialmente por **DEC-106**: se corrigió el color en vez de restringir el uso |
| 184 | Un empleado puede tener más de un mapeo `ACTIVO` | Sustituida parcialmente por **DEC-192**: un solo dispositivo activo por empleado, reforzado en la base (V22); el resto de DEC-184 sigue vigente |
| 097 | El alcance se recorta a ocho módulos y 67 casos de uso | Sustituida parcialmente por **DEC-201** (CU-034, CU-035 y CU-036 de M04 vuelven a este ciclo) por **DEC-203** (M08 y M10 quedan cubiertos por la biblioteca) por **DEC-204** (CU-116 y CU-117 se construyen, CU-118-A se descarta) y por **DEC-205** (M09 se construye completo); el resto del recorte sigue vigente |
| 147 | Se mantiene el alcance de DEC-097 | Sustituida parcialmente por **DEC-201**, **DEC-203**, **DEC-204** y **DEC-205**, en la misma parte que DEC-097 |
| 172 | Sincronización de M07 por ISAPI directo al dispositivo | Sustituida parcialmente por **DEC-175**: el modelo de API (ISAPI), la autenticación por dispositivo y el mapeo de identidad (CU-058 necesario) siguen vigentes; el canal de transporte cambia a HikCentral OpenAPI porque el terminal no es alcanzable en red desde donde corre el backend |
| 042 | Hosting: Railway, plan Hobby, región US East | Sustituida parcialmente por **DEC-210**: el plan pasa a Pro; Railway, la región y el servicio único siguen vigentes; desplegado el 15 dic (DEC-211) |

Ninguna se borra. El registro conserva su texto y el motivo de la sustitución,
conforme a la regla de inmutabilidad declarada en la cabecera de este registro.

## Decisiones pendientes de tomar

**Ninguna, al 17 de diciembre de 2026.** Las tres dependencias externas que
llegó a tener el proyecto quedaron resueltas:

| Tema | Resuelta | Cómo |
|---|---|---|
| Modelo de API de Hikvision, autenticación y mapeo de identidad (M07, RF-ASI-03) | 24–25 sep 2026 | Hik-Connect for Teams OpenAPI, token por AppKey/AppSecret, sondeo programado; CU-058 sí es necesario (DEC-172 a DEC-178) |
| Proveedor y costos de firma digital (M15, RF-FIR-03) | 13 oct 2026 | OpenSign autoalojado en vez de Viafirma (DEC-185). **Motivo, confirmado por Sofía el 12 nov: el costo de Viafirma** (volumen mensual mínimo sin verificar y un redondeo que multiplicaba el costo, DEC-183) |
| Firma formal de aceptación del alcance del módulo SST (M10, PreguntasPendientes §1.2) | Antes del 12 nov 2026 (fecha exacta no registrada) | Firmada, confirmado por Sofía. M10 quedó cubierto por la biblioteca (DEC-203) |
