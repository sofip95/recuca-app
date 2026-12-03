# Decisión DEC-157 (22 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-020, arranque de M03
(Gestión documental).

El número (157) se tomó de `Indice_de_Decisiones`, que registraba 156 decisiones.

---

## DEC-157 — CU-020 construido: módulo `recuca-documental`, privilegio DELETE en V13, y un defecto propio atrapado por la prueba antes de mezclar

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
