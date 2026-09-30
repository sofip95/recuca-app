# Decisión DEC-183 (30 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M10 (SST) — se retira la
dependencia de firma digital (M15/Viafirma) de tres casos de uso; pasan a
apoyarse en la biblioteca genérica (M11).

El número (183) se tomó de `Indice_de_Decisiones`, que registraba 182 decisiones.

---

## DEC-183 — CU-093, CU-101 y CU-105 dejan de depender de CU-122 (M15, firma digital): firma en físico, constancia adjunta como archivo en la biblioteca (M11)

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
