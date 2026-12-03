# Diccionario de Datos — Sistema Integral de Gestión de RRHH y SST «Recuca»

**Versión del diccionario:** 2.0, regenerada el 30 de noviembre de 2026 · **Motor:** PostgreSQL 18 (DEC-041) · **Fecha original:** 19 de agosto de 2026
**Documentos fuente:** MER Recuca v1.0 (Partes 1 y 2) · Análisis de Requisitos v3.1 · Registro de Decisiones DEC-001 a DEC-056 · Arquitectura.md · ReglasNegocio.md · Glosario.md · Catálogo de Casos de Uso
**Elaborado por:** Sofia Perez Vanegas — Ingeniera de Software

| Campo | Detalle |
|---|---|
| Alcance | Los trece módulos del sistema (M06 fue absorbido por M05 en DEC-011) |
| Esquemas | 14 — trece de módulo más `compartido` (DEC-045) |
| Tablas | 83 |
| Columnas | 705, de las cuales 495 obligatorias |
| Restricciones declaradas | 455 — 83 primarias · 136 foráneas · 44 únicas · 191 de verificación · 1 de exclusión (sin contar los 495 `NOT NULL`, que PostgreSQL 18 también registra en `pg_constraint`) |
| Índices | 191 en total; 108 además de los de clave primaria, de los cuales **19 son únicos parciales** que materializan invariantes de negocio |
| Vistas | 5, todas en el esquema `reportes` |
| Funciones | 1 (`compartido.crear_particion_auditoria`) |
| Particiones | 3 sobre `compartido.registro_auditoria` (DEC-047) |
| Extensiones | `citext`, `btree_gist`, `pgcrypto`, `pg_trgm` |
| Estado | **Verificado.** El script DDL adjunto se ejecuta de principio a fin sin errores sobre una instancia real y sus invariantes se probaron con 33 casos, negativos y positivos, todos correctos |

> **Regeneración del 30 de noviembre de 2026.** Se regeneró con los mismos guiones, leyendo el catálogo de la base local con **V1 a V29** aplicadas. Dos migraciones nuevas:
>
> | Migración | Cambio de esquema |
> |---|---|
> | V28 | Complementos de `capacitaciones` para construir M09 (DEC-205): cinco tablas nuevas (`actividad_area`, `convocatoria_sesion`, `codigo_qr_anterior`, `respuesta_induccion`, `aviso_induccion`); la ventana horaria y `creada_en` en `actividad`; `CANCELADA` en `sesion_actividad`; el cuestionario puede pertenecer a una inducción y el resultado guarda su versión; dos tipos de notificación nuevos para la inducción |
> | V29 | `firma.solicitud_firma` gana cinco columnas `archivo_firmado_*`, la copia propia del PDF ya firmado, con sus CHECK; `documental.version_documento.origen` admite `FIRMA_DIGITAL` (DEC-206) |
>
> Las tablas de M09 dejaron de estar vacías: el módulo está construido.

> **Regeneración del 17 de noviembre de 2026.** Desde el 19 de agosto el esquema dejó de crearse con el script DDL de esta carpeta y pasó a crearse con las migraciones Flyway del código (`07_Construcción/recuca-app/backend/recuca-arranque/src/main/resources/db/migration`, **V1 a V27**). Esta versión se generó con los mismos guiones (`Esquema/gen_dicc_v2.py`, `gen_md_v2.py`), pero leyendo el catálogo de una base real con las 27 migraciones aplicadas, no el DDL. Lo que cambió desde la versión de agosto, por migración:
>
> | Migración | Cambio de esquema |
> |---|---|
> | V13–V15 | Privilegios puntuales (`DELETE` en colecciones de tipo de documento, hito de anticipación, marcación manual) y semilla de anticipación |
> | V16 | `firma.solicitud_firma.documento_tipo` admite `AD_HOC`; índice de sondeo (DEC-185) |
> | V17, V21 | `firma.solicitud_firma` gana `nombre_documento` y cinco columnas `archivo_*`: copia propia del documento enviado a firma (DEC-188); V21 completa sus comentarios |
> | V18 | `contratos.contrato` gana cinco columnas `archivo_*`: el documento real del contrato (DEC-189) |
> | V19 | Tipo de novedad `SANCION_DISCIPLINARIA` (DEC-191) |
> | V20 | `documental.documento_empleado` admite «Otro»: nombre libre sin tipo del catálogo (DEC-191) |
> | V22 | `uq_mapeo_empleado_activo`: un solo dispositivo activo por empleado (DEC-192) |
> | V23 | `empleados.solicitud_habilitacion` admite una solicitud de carga «Otro»: `tipo_documento_id` pasa a nulo y se añade `nombre_documento`, con un CHECK que exige exactamente uno de los dos (DEC-193) |
> | V24 | `compartido.aviso_vencimiento_emitido` admite `SOLICITUD_HABILITACION`: aviso de solicitud vigente atrasada (DEC-194) |
> | V25 | `contratos.contrato` gana el periodo de prueba (duración, unidad y `fecha_fin_periodo_de_prueba` generada por la base); `aviso_vencimiento_emitido` admite `PERIODO_DE_PRUEBA` (DEC-195) |
> | V26 | `contratos.contrato` y `documental.documento_empleado` ganan `estado_firma` y `motivo_rechazo_firma`, con un CHECK que exige el motivo solo en un rechazo y ata `pendiente_de_firma` al estado (DEC-200) |
> | V27 | Retira un esquema de cinco tablas que ningún caso de uso usaba y actualiza diecisiete comentarios: tres que lo citaban y catorce que citan secciones del MER |
>
> **El script DDL de `Esquema/` (`recuca_esquema_fisico_v2.sql` y sus nueve partes) quedó congelado en su versión de agosto**: sirve para leer el diseño original, no para crear una base. La base se crea arrancando el backend (Flyway). Las cifras de §3 (33 casos de prueba) se refieren a esa verificación original; las restricciones añadidas después las prueban las pruebas de integración del backend.

> **Qué cambia respecto de la versión 1.0.** La v1.0 se construyó a partir de los documentos del proyecto disponibles en ese momento y quedó desalineada del MER Recuca v1.0 en tres aspectos que no eran cosméticos: nomenclatura en plural frente a singular, un esquema `comun` con metadatos de archivos que el MER resuelve de otro modo, y decisiones DEC-032 a DEC-043 que la v1.0 no había incorporado. **La versión 2.0 sustituye íntegramente a la 1.0**, que debe retirarse para que no queden dos modelos en circulación.

---

## 1. Cómo leer este documento

Este diccionario **no está escrito a mano**. Se genera desde el catálogo del propio motor —`pg_catalog`, con `obj_description` y `col_description`— a partir del script DDL adjunto. La consecuencia práctica importa: **documento y esquema no pueden divergir**. Si mañana una columna cambia en el DDL, cambia aquí; y si una columna existiera sin descripción, este documento la mostraría vacía. Se verificó que **ninguna** de las 706 columnas ni ninguna de las 83 tablas carece de comentario.

### 1.1 Lectura de las tablas de columnas

- **Long./Prec.** — longitud declarada. Para `numeric` se muestra `precisión,escala`.
- **Claves y restricciones** — `PK` clave primaria · `FK→` clave foránea con su destino · `UQ` restricción única · `UQ*` unicidad parcial (índice único con `WHERE`) · `CK` participa en una restricción de verificación · `EX` participa en la restricción de exclusión.
- **Valor por defecto** — `IDENTITY (GENERATED ALWAYS)` indica generación automática no digitable; `GENERADA (STORED)` indica columna calculada por el motor.
- **Referenciada por** — las tablas que apuntan a esta. Es la lectura inversa de las foráneas y sirve para medir el impacto de un cambio antes de hacerlo.
- **Privilegios de `recuca_app`** — lo que el rol de aplicación puede hacer sobre la tabla. La ausencia de `DELETE` no es un olvido: es RN-19 (DEC-055).

---

## 2. Convenciones adoptadas

### 2.1 Nomenclatura

| Elemento | Convención | Ejemplo |
|---|---|---|
| Esquema | Uno por contexto delimitado, en singular | `documental`, `contratos` |
| Tabla | `snake_case` en español, **en singular** | `periodo_laboral` |
| Columna | `snake_case` en español, en singular | `fecha_terminacion` |
| Clave primaria | `id` | `id` |
| Clave foránea | `<entidad_referida>_id` | `periodo_laboral_id` |
| Verificación | `ck_<tabla>_<motivo>` | `ck_contrato_indefinido` |
| Única | `uq_<tabla>_<motivo>` | `uq_periodo_uno_vigente` |
| Exclusión | `ex_<tabla>_<motivo>` | `ex_contrato_sin_traslape` |
| Índice | `ix_<tabla>_<columnas>` | `ix_empleado_cargo` |
| Marca temporal de creación | `creado_en` / `creada_en` según el género de la entidad | `creada_en` |

**El singular es del MER, no una preferencia.** Una tabla representa un tipo de entidad, no una colección: `contrato` es «el contrato», y `contrato.periodo_laboral_id` se lee sin fricción. La v1.0 usaba plural y por eso se rehízo.

**El español se conserva** porque los términos del dominio —periodo laboral, novedad de ausentismo, listado maestro, profesiograma— están fijados en el Glosario y son los que aparecen en la normativa colombiana que el sistema debe acreditar. Traducirlos introduciría una capa de equivalencias entre el requisito y la tabla, que es exactamente la fricción que el Glosario existe para eliminar.

### 2.2 Tipos de dato y su justificación

Los tipos y longitudes los fija **DEC-046**, que cierra ABIERTO-31 del MER. El resumen operativo:

| Uso | Tipo elegido | Por qué |
|---|---|---|
| Clave primaria | `bigint GENERATED ALWAYS AS IDENTITY` | Estándar SQL; no deja secuencia huérfana ni admite insertar el valor a mano. `bigint` porque una bitácora de retención indefinida agota `integer` antes de lo que parece |
| Cédula del empleado | `citext` **único, no clave primaria** | DEC-001: es clave de negocio, no clave física. Como PK propagaría un dato personal a todas las tablas relacionadas —contra el principio de minimización de la Ley 1581 de 2012— y haría imposible corregir un error de digitación |
| Correo y nombres de catálogo | `citext` | Sin insensibilidad a mayúsculas, «Mesero» y «mesero» serían cargos distintos y la obligatoriedad documental condicionada fallaría en silencio |
| Instantes | `timestamptz` | Un `timestamp` sin zona hace ambiguo justo el dato que debe ser inequívoco (RN-07) |
| Fechas de calendario | `date` | Un vencimiento o un retiro no tienen hora |
| Importes | `numeric(14,2)` | Nunca coma flotante: el redondeo binario es inaceptable en un salario |
| Días de novedad | `numeric(6,1)` | Admite media jornada sin inventar una unidad. Lo digita el administrador (RN-12, DEC-006) |
| Datos de salud | `bytea` cifrado con `pgcrypto` | Categoría sensible del artículo 5 de la Ley 1581 de 2012 |
| Estructuras de terceros | `jsonb` | **Solo** donde el esquema lo fija un sistema externo: evidencia del proveedor de firma, carga original de un evento de Hikvision, valores anterior y nuevo de la auditoría. Nunca para datos que Recuca modela |
| Vigencias contractuales | `daterange` generado `STORED` | Sostiene la restricción de exclusión de DEC-050. No es un dato digitable |
| Huella de archivo | `character(64)` | SHA-256 en hexadecimal tiene longitud fija; `varchar` admitiría una huella truncada |

### 2.3 Ocho reglas que el esquema hace cumplir por sí mismo

Un control que solo vive en el código se pierde ante un error de programación, una condición de carrera o un acceso directo a la base. Estas ocho no dependen de la aplicación:

| Regla | Cómo se materializa | Verificada |
|---|---|---|
| **RN-01** — no hay dos empleados con la misma cédula | `citext` con índice único: «1094512345» y su variante con espacios distintos no burlan la unicidad | Sí |
| **RN-04 / RN-13** — un solo vínculo laboral vigente | Índice único parcial `uq_periodo_uno_vigente`. Todo lo dependiente cuelga del periodo, de modo que archivar es filtrar y no recorrer y marcar cada tabla | Sí |
| **RN-03 / RN-09** — no hay dos contratos vigentes traslapados | `EXCLUDE USING gist` (DEC-050). Es la única forma de garantizarlo ante escrituras concurrentes: dos peticiones simultáneas pasarían ambas una comprobación previa | Sí |
| **RN-05** — un documento vencible tiene fecha de vencimiento | Restricción bicondicional `tiene_vencimiento = (fecha_vencimiento IS NOT NULL)` | Sí |
| **RN-07** — la auditoría es inmutable | El rol de aplicación recibe `INSERT` y `SELECT`; no `UPDATE` ni `DELETE`, **ni sobre la tabla padre ni sobre sus particiones** (DEC-047) | Sí |
| **RN-19** — el sistema no elimina físicamente nada | Ninguna tabla tiene estado `ELIMINADO`; se usan estados de retiro lógico. El rol de aplicación no recibe `DELETE` salvo tres excepciones nominadas (DEC-055) | Sí |
| **RN-21** — ningún dato derivable se duplica | El área, el tipo de contrato, la fecha de ingreso, la edad y la condición de vencido **no existen como columnas de la ficha**; se resuelven en `reportes.v_ficha_empleado` y `reportes.v_vencimiento` | Sí |
| **RF-USR-16** — la cuenta de respaldo no tiene empleado | Restricción bicondicional `(tipo_cuenta = 'RESPALDO') = (empleado_id IS NULL)` (DEC-056) | Sí |

### 2.4 Dependencias entre esquemas

La regla, tras DEC-048: **cualquier módulo puede depender de los tres esquemas del núcleo compartido —`empleados`, `seguridad` y `compartido`— y solo de ellos, siempre de solo lectura.** Ningún módulo escribe en tablas de otro.

| Esquema | Depende de | Nota |
|---|---|---|
| `compartido` | `empleados`, `seguridad` | Núcleo |
| `seguridad` | `empleados` | Ciclo deliberado con `empleados`: la cuenta apunta al empleado y el empleado no apunta a la cuenta. Se resuelve en el orden de creación del script |
| `empleados` | `documental` | **Única dependencia inversa**, registrada y justificada en DEC-048 |
| `documental`, `contratos`, `novedades`, `asistencia`, `seguridad_social`, `capacitaciones` | `empleados`, `seguridad` | Solo hacia el núcleo |
| `sst` | `empleados`, `seguridad`, **`novedades`** | La investigación de un evento se enlaza con la novedad que produjo (DEC-049) |
| `biblioteca`, `notificaciones`, `firma` | `seguridad` | `firma` referencia el documento a firmar de forma polimórfica, sin depender de `documental` ni de `contratos` (DEC-049) |
| `reportes` | lectura de los demás | Sin tablas. Si un reporte pudiera escribir, sería una vía paralela de edición sin las validaciones del módulo dueño |

### 2.5 Referencias polimórficas: dónde y por qué

Tres relaciones no tienen clave foránea porque apuntan a más de una tabla. Se listan aquí para que consten como decisión y no como descuido:

| Tabla | Columnas | Por qué |
|---|---|---|
| `compartido.aviso_vencimiento_emitido` | `entidad_tipo`, `entidad_id` | Cubre documentos, contratos, licencias de conducción y exámenes médicos. Replicarla por contexto duplicaría cuatro veces el mismo motor de vencimientos (DEC-045) |
| `compartido.registro_auditoria` | `entidad_tipo`, `entidad_id` | Audita las 83 tablas. Una foránea por tabla auditada es inviable |
| `firma.solicitud_firma` | `documento_tipo`, `documento_id` | Debe poder firmar cualquier documento del sistema, incluidos los que módulos futuros añadan, sin modificar su esquema (DEC-049) |

En los tres casos la integridad la sostiene una restricción de verificación sobre `entidad_tipo` con lista cerrada, más la garantía de RN-19: como nada se borra físicamente, una referencia nunca queda apuntando al vacío.

---

## 3. Verificación realizada

Este diccionario no se entrega solo redactado. El script DDL se ejecutó sobre una instancia real de PostgreSQL y sus invariantes se probaron con **33 casos**, comprobando tanto que el motor **rechaza** lo que las reglas prohíben como que **acepta** lo que permiten —esto último importa igual: una restricción demasiado estricta rompe un flujo válido y no se detecta hasta producción.

| # | Prueba | Regla | Resultado |
|---:|---|---|---|
| 1 | Dos empleados con la misma cédula, distinto uso de mayúsculas | RN-01 | Rechazado por `uq_empleado_identidad` |
| 2 | Segundo periodo laboral vigente del mismo empleado | RN-04, RN-13 | Rechazado por `uq_periodo_uno_vigente` |
| 3 | Segundo periodo **cerrado** más uno vigente | RN-13 | **Aceptado**, como debe ser tras un reingreso |
| 4 | Periodo cerrado sin fecha de retiro | RN-11 | Rechazado por `ck_periodo_cierre` |
| 5 | Contrato vigente traslapado en el mismo periodo | RN-03, CU-031 FE-01 | Rechazado por `ex_contrato_sin_traslape` |
| 6 | Contrato vigente posterior **sin** traslape | RN-03 | **Aceptado** |
| 7 | Contrato a término indefinido con fecha de terminación | RF-CON-01, CU-031 FA-01 | Rechazado por `ck_contrato_indefinido` |
| 8 | Contrato a término fijo sin fecha de terminación | CU-031 FE-04 | Rechazado por `ck_contrato_fijo` |
| 9 | Novedad aprobada sin días calculados | DEC-032, RN-12 | Rechazado por `ck_novedad_dias_aprobada` |
| 10 | Novedad pendiente sin días | DEC-032 | **Aceptado**: los días se calculan al aprobar |
| 11 | Documento marcado como vencible sin fecha | RN-05, CU-029 FE-01 | Rechazado por `ck_documento_vencimiento` |
| 12 | Cuenta de respaldo **con** empleado asociado | RF-USR-16 | Rechazado por `ck_cuenta_respaldo` |
| 13 | Cuenta de respaldo **sin** empleado | RF-USR-16 | **Aceptado** |
| 14 | Cuenta principal sin empleado asociado | RF-USR-16 | Rechazado por `ck_cuenta_respaldo` |
| 15 | Dos cuentas administradoras principales | RF-USR-02, RF-USR-14 | Rechazado por `uq_cuenta_admin_principal` |
| 16 | Dos versiones vigentes de la misma plantilla | RN-15 | Rechazado por `uq_version_plantilla_vigente` |
| 17 | Correo con formato inválido | RF-USR-01 | Rechazado por `ck_empleado_correo_formato` |
| 18 | Cédula expedida antes de la fecha de nacimiento | Coherencia documental | Rechazado por `ck_empleado_expedicion` |
| 19 | Acción de auditoría fuera del catálogo del Anexo H | DEC-028 | Rechazado por `ck_auditoria_accion` |
| 20–25 | El rol de aplicación intenta borrar empleados, contratos, documentos y auditoría; modificar la auditoría; crear tablas | RN-19, RN-07, OWASP A05 | Los seis **denegados** |
| 26–29 | El rol de aplicación borra sesiones, contraseñas anteriores y avisos emitidos; e inserta en la auditoría | DEC-055 | Los cuatro **permitidos**, como debe ser |
| 30–31 | El rol de aplicación modifica o borra **directamente la partición** `registro_auditoria_2026` | RN-07, DEC-047 | Ambos **denegados** |
| 32 | El rol de migración crea la partición del año siguiente por la función | DEC-047 | **Permitido** |
| 33 | El rol de aplicación ejecuta la función de creación de particiones | OWASP A05 | **Denegado** |

**Dos defectos reales aparecieron en esta verificación y quedaron corregidos** (ver DEC-056 y DEC-047):

1. La restricción de la cuenta de respaldo estaba escrita como implicación y admitía una cuenta de respaldo con empleado asociado, justo lo que RF-USR-16 prohíbe.
2. Revocar `UPDATE` sobre la tabla padre de la bitácora **no protegía las particiones**: una sentencia dirigida a `registro_auditoria_2026` se valida contra el permiso de la partición. La bitácora era modificable sin que nada lo delatara.

La carga inicial quedó verificada con 10 catálogos paramétricos y sus valores oficiales del Anexo D, 14 tipos de documento, 3 hitos de anticipación y 42 campos en el catálogo de campos del empleado.

> **Los catálogos de cargos y de turnos se entregan vacíos a propósito.** Ningún anexo los fija: son propios de Recuca y los crea el administrador (RF-EMP-11, RF-EMP-13). Precargarlos con valores inventados sería peor que dejarlos vacíos, porque introduciría datos que nadie validó y que quedarían en la ficha de los empleados. Consecuencia operativa: **antes de crear el primer empleado hay que registrar al menos un cargo y un turno.**


---

## 4. Mapa de esquemas y tablas

Un esquema PostgreSQL por contexto delimitado. La dependencia entre esquemas solo puede ir hacia `empleados` y `compartido`; cualquier otra dirección sería acoplamiento entre módulos y está prohibida por Arquitectura.md §3.

| # | Esquema | Módulo | Tablas | Vistas |
|---:|---|---|---:|---:|
| 1 | `compartido` | Núcleo | 2 | 0 |
| 2 | `seguridad` | M01 | 4 | 0 |
| 3 | `empleados` | M02 | 8 | 0 |
| 4 | `documental` | M03 | 5 | 0 |
| 5 | `contratos` | M04 | 5 | 0 |
| 6 | `novedades` | M05 | 3 | 0 |
| 7 | `asistencia` | M07 | 4 | 0 |
| 8 | `seguridad_social` | M08 | 2 | 0 |
| 9 | `notificaciones` | M14 | 4 | 0 |
| 10 | `biblioteca` | M11 | 4 | 0 |
| 11 | `firma` | M15 | 2 | 0 |
| 12 | `capacitaciones` | M09 | 19 | 0 |
| 13 | `sst` | M10 | 21 | 0 |
| 14 | `reportes` | M13 | 0 | 5 |
| | **Total** | | **83** | **5** |

**Extensiones requeridas**

| Extensión | Versión probada | Para qué se usa |
|---|---|---|
| `btree_gist` | 1.8 | Habilita `EXCLUDE USING gist` combinando igualdad (`periodo_laboral_id`) con solapamiento de rangos (`daterange`); es lo que impide dos contratos vigentes traslapados. |
| `citext` | 1.8 | Comparación insensible a mayúsculas en correos, cédulas y nombres de catálogo, sin duplicar columnas normalizadas. |
| `pg_trgm` | 1.6 | Índice GIN de trigramas para la búsqueda por nombre del empleado sin recorrido completo de la tabla. |
| `pgcrypto` | 1.4 | Cifrado a nivel de columna de los datos de salud (Ley 1581 de 2012, art. 5). |


---

## Núcleo compartido (`compartido`)

Bitácora de auditoría particionada y control de avisos ya emitidos. Es el único esquema, junto con `empleados`, del que cualquier módulo puede depender sin violar la regla de acoplamiento de Arquitectura.md §3. Cierre de ABIERTO-30 (DEC-045).

**Tablas (2):** `aviso_vencimiento_emitido`, `registro_auditoria`


### `compartido.aviso_vencimiento_emitido`

Registro de qué avisos de anticipación ya se emitieron (RF-NOT-07, DEC-028). Impide duplicar avisos y permite recuperar los hitos no procesados tras una interrupción. Corregir una fecha de vencimiento BORRA las filas de esa entidad para que los avisos se recalculen (CU-029 paso 6): es la SEGUNDA excepción al criterio C6, por el mismo motivo que contrasena_anterior — estado operativo, no información de negocio. Reubicada en el esquema compartido al cerrarse ABIERTO-30: sirve a cuatro contextos y no pertenece a ninguno.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `entidad_tipo` | `character varying` | 25 | NOT NULL | `—` | UQ, CK | Tipo del elemento sujeto a vencimiento. Referencia polimórfica sin FK: apunta a cuatro tablas de contextos distintos, y replicarla por contexto duplicaría cuatro veces el mismo motor de vencimientos. |
| 3 | `entidad_id` | `bigint` | — | NOT NULL | `—` | UQ | Identificador del elemento dentro de su tipo. |
| 4 | `hito_cantidad` | `smallint` | — | NOT NULL | `—` | UQ, CK | Cantidad del hito de anticipación cubierto. |
| 5 | `hito_unidad` | `character varying` | 20 | NOT NULL | `—` | UQ, CK | Unidad del hito. MESES y DIAS_CALENDARIO son aritméticas distintas: el aviso de un mes se calcula sobre el mismo día del mes anterior (RF-NOT-07, DEC-035). |
| 6 | `emitido_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de emisión del aviso. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (entidad_tipo, entidad_id, hito_cantidad, hito_unidad)`
- **Privilegios de `recuca_app`:** DELETE, INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `entidad_tipo` | `DOCUMENTO` · `CONTRATO` · `EVALUACION_MEDICA` · `ACTIVIDAD` · `SOLICITUD_HABILITACION` · `PERIODO_DE_PRUEBA` |
| `hito_unidad` | `DIAS_CALENDARIO` · `MESES` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_aviso_cantidad` | `CHECK ((hito_cantidad >= 0))` |
| `ck_aviso_entidad` | `CHECK (((entidad_tipo)::text = ANY ((ARRAY['DOCUMENTO'::character varying, 'CONTRATO'::character varying, 'EVALUACION_MEDICA'::character varying, 'ACTIVIDAD'::character varying, 'SOLICITUD_HABILITACION'::character varying, 'PERIODO_DE_PRUEBA'::character varying])::text[])))` |
| `ck_aviso_unidad` | `CHECK (((hito_unidad)::text = ANY (ARRAY[('DIAS_CALENDARIO'::character varying)::text, ('MESES'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_aviso_emitido` | `compartido.aviso_vencimiento_emitido USING btree (entidad_tipo, entidad_id, hito_cantidad, hito_unidad)` | Sí |


### `compartido.registro_auditoria`

Bitácora inmutable de accesos y acciones críticas (RN-07, RF-USR-04, RF-EMP-05, Anexo H). Tabla de SOLO INSERCIÓN: el rol de aplicación no recibe UPDATE ni DELETE, porque una auditoría alterable no prueba nada (INV-AUD-01, CU-005). Ningún asiento contiene contraseñas, credenciales ni tokens, en ningún formato. PARTICIONADA POR RANGO de fecha desde el diseño, como recomienda el MER §18: es la tabla de mayor crecimiento y con retención indefinida (DEC-014) particionar después, con la tabla llena y sin poder borrar nada, es considerablemente más caro.

> **Tabla particionada.** RANGE (ocurrido_en). Particiones definidas: `registro_auditoria_2026` (FOR VALUES FROM ('2026-01-01 05:00:00+00') TO ('2027-01-01 05:00:00+00')), `registro_auditoria_2027` (FOR VALUES FROM ('2027-01-01 05:00:00+00') TO ('2028-01-01 05:00:00+00')), `registro_auditoria_futuro` (DEFAULT).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Identificador técnico. La clave primaria es compuesta (id, ocurrido_en) porque PostgreSQL exige que toda clave única de una tabla particionada incluya la columna de particionado. No altera el uso: el identificador sigue siendo único por la secuencia IDENTITY. |
| 2 | `ocurrido_en` | `timestamp with time zone` | — | NOT NULL | `now()` | PK | Fecha y hora del hecho auditado. Es además la clave de particionado. |
| 3 | `cuenta_acceso_id` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta que ejecutó la acción. Nula en acciones de procesos programados. |
| 4 | `rol_actor` | `character varying` | 15 | NULL | `—` | CK | Rol vigente en el momento del hecho, conservado porque el rol podría cambiar después (CU-005). |
| 5 | `con_cuenta_respaldo` | `boolean` | — | NOT NULL | `false` | — | Marca diferenciada del acceso con la cuenta administradora de respaldo (RF-USR-14, CU-001 FE-06). |
| 6 | `accion` | `character varying` | 60 | NOT NULL | `—` | CK | Acción del catálogo del Anexo H, bajo el patrón OBJETO_VERBO_EN_PARTICIPIO. Criterio de filtro principal de CU-005. |
| 7 | `entidad_tipo` | `character varying` | 60 | NULL | `—` | — | Tipo de la entidad afectada. Referencia POLIMÓRFICA y por tanto sin clave foránea: una FK obligaría a una tabla de auditoría por tabla auditada, o a decenas de columnas nulas. El precio es que la integridad de esa referencia no la garantiza el motor. |
| 8 | `entidad_id` | `bigint` | — | NULL | `—` | — | Identificador de la entidad afectada dentro de su tipo. |
| 9 | `empleado_id` | `bigint` | — | NULL | `—` | FK→empleados.empleado | Empleado al que se refiere el hecho, para que CU-015 filtre sin recorrer todas las entidades. |
| 10 | `periodo_laboral_id` | `bigint` | — | NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral del hecho, cuando aplica. Permite que CU-015 FA-01 distinga a qué vínculo pertenece cada registro. |
| 11 | `valor_anterior` | `jsonb` | — | NULL | `—` | — | Valor previo de los campos modificados. Es lo que permite reconstruir el histórico salarial (DEC-022) y el de ajustes del saldo de vacaciones (CU-045 paso 2) sin duplicar el dato. |
| 12 | `valor_nuevo` | `jsonb` | — | NULL | `—` | — | Valor resultante de los campos modificados. |
| 13 | `resultado` | `character varying` | 10 | NOT NULL | `—` | CK | Desenlace. Los intentos fallidos se auditan igual que los exitosos (CU-001 FE-01). |
| 14 | `motivo` | `character varying` | 500 | NULL | `—` | — | Obligatorio en retiro de vista y en terminación, por exigencia del caso de uso correspondiente. |
| 15 | `origen_cambio` | `character varying` | 30 | NULL | `—` | CK | Distingue los cambios del empleado bajo solicitud de los del administrador (CU-014 criterio 3). |
| 16 | `direccion_origen` | `inet` | — | NULL | `—` | — | IP desde la que se ejecutó la acción. |

**Claves**

- **Primaria:** `PRIMARY KEY (id, ocurrido_en)`
- **Foráneas:** `cuenta_acceso_id` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `origen_cambio` | `ADMINISTRADOR` · `EMPLEADO_BAJO_SOLICITUD` · `SISTEMA` |
| `resultado` | `EXITOSO` · `FALLIDO` |
| `rol_actor` | `ADMINISTRADOR` · `EMPLEADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_auditoria_accion` | `CHECK (((accion)::text ~ '^[A-Z][A-Z0-9_]*$'::text))` |
| `ck_auditoria_origen` | `CHECK (((origen_cambio IS NULL) OR ((origen_cambio)::text = ANY (ARRAY[('ADMINISTRADOR'::character varying)::text, ('EMPLEADO_BAJO_SOLICITUD'::character varying)::text, ('SISTEMA'::character varying)::text]))))` |
| `ck_auditoria_resultado` | `CHECK (((resultado)::text = ANY (ARRAY[('EXITOSO'::character varying)::text, ('FALLIDO'::character varying)::text])))` |
| `ck_auditoria_rol` | `CHECK (((rol_actor IS NULL) OR ((rol_actor)::text = ANY (ARRAY[('ADMINISTRADOR'::character varying)::text, ('EMPLEADO'::character varying)::text]))))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_auditoria_accion` | `ONLY compartido.registro_auditoria USING btree (accion, ocurrido_en DESC)` | No |
| `ix_auditoria_cuenta` | `ONLY compartido.registro_auditoria USING btree (cuenta_acceso_id, ocurrido_en DESC)` | No |
| `ix_auditoria_empleado` | `ONLY compartido.registro_auditoria USING btree (empleado_id, ocurrido_en DESC)` | No |
| `ix_auditoria_entidad` | `ONLY compartido.registro_auditoria USING btree (entidad_tipo, entidad_id, ocurrido_en DESC)` | No |
| `ix_auditoria_ocurrido` | `ONLY compartido.registro_auditoria USING btree (ocurrido_en DESC)` | No |


### Función `compartido.crear_particion_auditoria(integer)`

Crea la partición anual de la bitácora y aplica en el mismo acto los privilegios de solo inserción (RN-07, INV-AUD-01). Es el único camino admitido para crear particiones: hacerlo con un CREATE TABLE suelto haría que ALTER DEFAULT PRIVILEGES concediera UPDATE a recuca_app sobre la partición nueva y el invariante de bitácora inmutable quedaría roto sin que nadie lo notara.


---

## M01 — Seguridad, usuarios y control de acceso (`seguridad`)

Cuentas de acceso, sesiones, recuperación de contraseña e historial de contraseñas. Requisitos RF-USR-01 a RF-USR-16; reglas RN-06, RN-07, RN-13, RN-14, RN-20.

**Tablas (4):** `contrasena_anterior`, `cuenta_acceso`, `sesion`, `token_recuperacion`


### `seguridad.contrasena_anterior`

Las cinco contraseñas anteriores de cada cuenta (DEC-026, valor del estándar OWASP ASVS). Al añadir la sexta se retira la más antigua: es la PRIMERA excepción al criterio C6 y no contradice RN-19, porque no es información de negocio sino material criptográfico cuya conservación indefinida aumentaría la superficie de exposición sin aportar nada.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `cuenta_acceso_id` | `bigint` | — | NOT NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta a la que perteneció la contraseña. |
| 3 | `contrasena_hash` | `character varying` | 255 | NOT NULL | `—` | — | Hash de la contraseña retirada. Nunca el valor en claro. |
| 4 | `sustituida_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante en que dejó de ser la vigente. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `cuenta_acceso_id` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** DELETE, INSERT, SELECT, UPDATE

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_contrasena_anterior_cuenta` | `seguridad.contrasena_anterior USING btree (cuenta_acceso_id, sustituida_en DESC)` | No |


### `seguridad.cuenta_acceso`

Cuenta de acceso individual (MER §5.1). Entidad distinta del empleado: el empleado es la entidad de negocio, la cuenta es el medio de acceso. Un empleado puede existir sin cuenta (DEC-017) y la de respaldo existe sin empleado (DEC-025).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NULL | `—` | FK→empleados.empleado, UQ, CK | Empleado titular. Nulo SOLO en la cuenta administradora de respaldo, para que el retiro de una persona no arrastre la vía de recuperación del sistema (RF-USR-16, DEC-025). |
| 3 | `identificador_acceso` | `citext` | — | NOT NULL | `—` | UQ | Correo con el que se inicia sesión, único (RF-USR-01, DEC-015). Corregible hasta el primer ingreso; inmutable después (DEC-017, INV-CTA-05). |
| 4 | `contrasena_hash` | `character varying` | 255 | NOT NULL | `—` | — | Función de derivación de clave con sal: Argon2id o bcrypt (RF-USR-08). Nunca en claro ni con hash reversible, incluida la credencial inicial. |
| 5 | `rol` | `character varying` | 15 | NOT NULL | `—` | CK | Rol fijo del sistema (RF-USR-03). Enumeración cerrada: ningún requisito contempla crear roles (CU-006 es de consulta). |
| 6 | `tipo_cuenta` | `character varying` | 10 | NOT NULL | `'PRINCIPAL'::character varying` | CK | PRINCIPAL es la cuenta ordinaria —de empleado o del administrador principal—; RESPALDO es la cuenta sellada de recuperación custodiada por la gerencia (RF-USR-14). El índice único parcial sobre rol ADMINISTRADOR y tipo PRINCIPAL es lo que hace cumplir RN-06. |
| 7 | `estado` | `character varying` | 15 | NOT NULL | `'HABILITADA'::character varying` | CK | Deriva del estado del empleado: solo los activos tienen cuenta habilitada (RN-11). Esa invariante cruza dos tablas y se custodia en el dominio, por el evento EmpleadoRetirado. |
| 8 | `cambio_obligatorio_pendiente` | `boolean` | — | NOT NULL | `true` | — | Mientras está activa, la sesión es restringida y el servidor rechaza toda petición distinta del cambio de contraseña (RN-20, CU-001 FA-01). |
| 9 | `credencial_inicial_emitida_en` | `timestamp with time zone` | — | NULL | `—` | CK | Emisión o reemisión de la credencial inicial. Se reinicia al corregir el correo (CU-003 FA-01) y al restablecer (CU-130). |
| 10 | `credencial_inicial_caduca_el` | `timestamp with time zone` | — | NULL | `—` | CK | Caducidad a los treinta días calendario (RF-USR-13, RN-20). Vencida, solo el administrador restablece el acceso. |
| 11 | `intentos_fallidos` | `smallint` | — | NOT NULL | `0` | CK | Contador de fallos consecutivos, reiniciado en cada autenticación exitosa (RF-USR-09). |
| 12 | `bloqueada_hasta` | `timestamp with time zone` | — | NULL | `—` | — | Fin del bloqueo temporal. Propuesto: quince minutos tras cinco intentos (RF-USR-09). |
| 13 | `primer_ingreso_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante del primer inicio de sesión. Fijado una vez, el correo se vuelve inmutable (INV-CTA-05). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (empleado_id)` · `UNIQUE (identificador_acceso)`
- **Únicas parciales (invariantes):** `uq_cuenta_admin_principal`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT
- **Referenciada por (23):** `asistencia.marcacion`, `biblioteca.version_archivo`, `capacitaciones.asistencia_actividad`, `capacitaciones.codigo_qr_anterior`, `capacitaciones.convocatoria_sesion`, `capacitaciones.resultado_induccion`, `compartido.registro_auditoria`, `compartido.registro_auditoria_2026`, `compartido.registro_auditoria_2027`, `compartido.registro_auditoria_futuro`, `contratos.documento_contrato`, `documental.version_documento`, `firma.firmante`, `firma.solicitud_firma`, `notificaciones.notificacion`, `novedades.soporte_novedad`, `seguridad.contrasena_anterior`, `seguridad.sesion`, `seguridad.token_recuperacion`, `seguridad_social.planilla_pila`, `sst.acta_reunion`, `sst.formato_actividades_sst`, `sst.seguimiento_cambio`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `HABILITADA` · `DESHABILITADA` |
| `rol` | `ADMINISTRADOR` · `EMPLEADO` |
| `tipo_cuenta` | `PRINCIPAL` · `RESPALDO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_cuenta_credencial` | `CHECK (((credencial_inicial_emitida_en IS NULL) = (credencial_inicial_caduca_el IS NULL)))` |
| `ck_cuenta_estado` | `CHECK (((estado)::text = ANY (ARRAY[('HABILITADA'::character varying)::text, ('DESHABILITADA'::character varying)::text])))` |
| `ck_cuenta_intentos` | `CHECK ((intentos_fallidos >= 0))` |
| `ck_cuenta_respaldo` | `CHECK ((((tipo_cuenta)::text = 'RESPALDO'::text) = (empleado_id IS NULL)))` |
| `ck_cuenta_rol` | `CHECK (((rol)::text = ANY (ARRAY[('ADMINISTRADOR'::character varying)::text, ('EMPLEADO'::character varying)::text])))` |
| `ck_cuenta_tipo` | `CHECK (((tipo_cuenta)::text = ANY (ARRAY[('PRINCIPAL'::character varying)::text, ('RESPALDO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_cuenta_estado` | `seguridad.cuenta_acceso USING btree (estado)` | No |
| `uq_cuenta_admin_principal` | `seguridad.cuenta_acceso USING btree ((true)) WHERE (((rol)::text = 'ADMINISTRADOR'::text) AND ((tipo_cuenta)::text = 'PRINCIPAL'::text))` | Sí |
| `uq_cuenta_empleado` | `seguridad.cuenta_acceso USING btree (empleado_id)` | Sí |
| `uq_cuenta_identificador` | `seguridad.cuenta_acceso USING btree (identificador_acceso)` | Sí |


### `seguridad.sesion`

Sesión ACTIVA de una cuenta (MER §5.2). Solo se conservan las no cerradas: al cerrarse, la fila se elimina y el hecho queda como asiento en compartido.registro_auditoria, que ya lo registra por RN-07. Es la TERCERA excepción al criterio C6, junto a contrasena_anterior y aviso_vencimiento_emitido, y por el mismo motivo: material operativo, no información de negocio.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `cuenta_acceso_id` | `bigint` | — | NOT NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta titular de la sesión. |
| 3 | `token_hash` | `character` | 64 | NOT NULL | `—` | UQ | Huella SHA-256 del token. Se almacena la huella y no el token, para que leer la tabla no permita suplantar sesiones (Arquitectura.md §6). |
| 4 | `tipo` | `character varying` | 15 | NOT NULL | `'PLENA'::character varying` | CK | RESTRINGIDA cuando se abrió con credencial inicial o tras restablecimiento: solo habilita el cambio de contraseña, verificado en el servidor (RN-20). |
| 5 | `iniciada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de apertura. |
| 6 | `ultima_actividad_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Última petición atendida, base del cálculo de expiración. |
| 7 | `expira_en` | `timestamp with time zone` | — | NOT NULL | `—` | — | Expiración por inactividad. Propuesto: treinta minutos (RF-USR-10). |
| 8 | `direccion_origen` | `inet` | — | NULL | `—` | — | IP de origen, insumo de la limitación de tasa. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (token_hash)`
- **Foráneas:** `cuenta_acceso_id` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** DELETE, INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `tipo` | `PLENA` · `RESTRINGIDA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_sesion_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('PLENA'::character varying)::text, ('RESTRINGIDA'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_sesion_cuenta` | `seguridad.sesion USING btree (cuenta_acceso_id)` | No |
| `uq_sesion_token` | `seguridad.sesion USING btree (token_hash)` | Sí |


### `seguridad.token_recuperacion`

Enlaces de recuperación de un solo uso y vigencia limitada (RF-USR-06). Al emitirse uno nuevo, el anterior de la misma cuenta se marca usado (INV-TOK-02).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `cuenta_acceso_id` | `bigint` | — | NOT NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta para la que se emitió el enlace. |
| 3 | `token_hash` | `character` | 64 | NOT NULL | `—` | UQ | Huella del token. Nunca en claro (Arquitectura.md §6, CU-128 criterio 6). |
| 4 | `emitido_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de emisión. |
| 5 | `expira_en` | `timestamp with time zone` | — | NOT NULL | `—` | — | Caducidad. Propuesto: treinta minutos. |
| 6 | `usado` | `boolean` | — | NOT NULL | `false` | — | Un token usado no funciona por segunda vez. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (token_hash)`
- **Foráneas:** `cuenta_acceso_id` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_token_recuperacion` | `seguridad.token_recuperacion USING btree (token_hash)` | Sí |


---

## M02 — Gestión de empleados (`empleados`)

Ficha del empleado, periodo laboral, catálogo de cargos, catálogos paramétricos y metadatos de los campos de la ficha. Agregado raíz del sistema. Requisitos RF-EMP-01 a RF-EMP-15; reglas RN-01, RN-04, RN-11, RN-21.

**Tablas (8):** `campo_empleado`, `cargo`, `catalogo_parametrico`, `elemento_catalogo`, `empleado`, `periodo_laboral`, `solicitud_campo`, `solicitud_habilitacion`


### `empleados.campo_empleado`

Metadatos que describen los campos de la ficha (RF-EMP-14, DEC-029). Es una de las tres tablas que no proceden de una entidad de dominio (MER §1.1): existe para que el mecanismo de solicitudes opere sobre metadatos y no sobre una lista codificada.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `codigo` | `character varying` | 60 | NOT NULL | `—` | UQ | Código estable del campo, coincidente con la columna de empleados.empleado cuando el campo se almacena. |
| 3 | `nombre` | `character varying` | 120 | NOT NULL | `—` | — | Rótulo mostrado al usuario. |
| 4 | `grupo_anexo_d` | `character varying` | 30 | NOT NULL | `—` | CK | Grupo del Anexo D que determina la ubicación del campo en el formulario. |
| 5 | `tipo_dato` | `character varying` | 25 | NOT NULL | `—` | CK | Tipo declarado, base de la validación en servidor. Distingue las tres formas de selección: catálogo administrable, cargo (entidad propia) y enumeración fija de dominio externo. |
| 6 | `catalogo_parametrico_id` | `bigint` | — | NULL | `—` | FK→empleados.catalogo_parametrico, CK | Catálogo del que toma valores el campo cuando su tipo es SELECCION_DE_CATALOGO. |
| 7 | `obligatorio` | `boolean` | — | NOT NULL | `false` | — | Si debe estar diligenciado para completar el registro (CU-007 paso 4). |
| 8 | `habilitable_por_solicitud` | `boolean` | — | NOT NULL | `false` | CK | Si puede habilitarse al empleado por solicitud. Falso de forma permanente en identidad_numero (RN-01), correo (RF-USR-01) y los cuatro derivados. |
| 9 | `es_derivado` | `boolean` | — | NOT NULL | `false` | CK | Marca los cuatro campos que la ficha muestra pero no almacena: área, tipo de contrato, fecha de ingreso y edad (RN-21, C11). |
| 10 | `orden` | `smallint` | — | NOT NULL | `0` | — | Orden de presentación dentro de su grupo. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (codigo)`
- **Foráneas:** `catalogo_parametrico_id` → `empleados.catalogo_parametrico` ON DELETE RESTRICT
- **Referenciada por (1):** `empleados.solicitud_campo`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `grupo_anexo_d` | `IDENTIDAD` · `MEDICA_EMERGENCIA` · `LABORAL` · `SOCIAL` · `INFORMACION_DE_VIDA` · `TALLAS` |
| `tipo_dato` | `TEXTO` · `FECHA` · `ENTERO` · `DECIMAL` · `MONEDA` · `BOOLEANO` · `SELECCION_DE_CATALOGO` · `SELECCION_DE_CARGO` · `ENUMERACION_FIJA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_campo_catalogo` | `CHECK ((((tipo_dato)::text <> 'SELECCION_DE_CATALOGO'::text) OR (catalogo_parametrico_id IS NOT NULL)))` |
| `ck_campo_derivado` | `CHECK (((NOT es_derivado) OR (NOT habilitable_por_solicitud)))` |
| `ck_campo_grupo` | `CHECK (((grupo_anexo_d)::text = ANY (ARRAY[('IDENTIDAD'::character varying)::text, ('MEDICA_EMERGENCIA'::character varying)::text, ('LABORAL'::character varying)::text, ('SOCIAL'::character varying)::text, ('INFORMACION_DE_VIDA'::character varying)::text, ('TALLAS'::character varying)::text])))` |
| `ck_campo_tipo` | `CHECK (((tipo_dato)::text = ANY (ARRAY[('TEXTO'::character varying)::text, ('FECHA'::character varying)::text, ('ENTERO'::character varying)::text, ('DECIMAL'::character varying)::text, ('MONEDA'::character varying)::text, ('BOOLEANO'::character varying)::text, ('SELECCION_DE_CATALOGO'::character varying)::text, ('SELECCION_DE_CARGO'::character varying)::text, ('ENUMERACION_FIJA'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_campo_codigo` | `empleados.campo_empleado USING btree (codigo)` | Sí |


### `empleados.cargo`

Catálogo administrable de cargos (RF-EMP-11, CU-131). Conserva entidad propia y no se resuelve por el mecanismo genérico de catálogos paramétricos porque almacena además el área o dependencia (DEC-024).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `citext` | — | NOT NULL | `—` | UQ | Denominación única del cargo. Tipo citext: sin unicidad insensible a mayúsculas, «Mesero» y «mesero» serían cargos distintos y la obligatoriedad documental condicionada fallaría en silencio (CU-131 FE-01, DEC-018). |
| 3 | `area_dependencia` | `character varying` | 120 | NOT NULL | `—` | — | Área o dependencia. Vive aquí y en ningún otro sitio salvo la copia congelada del contrato (DEC-021, RN-21, DEC-033-bis). |
| 4 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | ACTIVO o DESACTIVADO. Los cargos se desactivan, nunca se eliminan (RN-19, C6). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (nombre)`
- **Referenciada por (6):** `capacitaciones.actividad_cargo`, `contratos.contrato`, `documental.tipo_documento_cargo`, `empleados.empleado`, `sst.investigacion_evento`, `sst.profesiograma`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_cargo_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_cargo_estado` | `empleados.cargo USING btree (estado)` | No |
| `uq_cargo_nombre` | `empleados.cargo USING btree (nombre)` | Sí |


### `empleados.catalogo_parametrico`

Los catálogos administrables del sistema (RF-EMP-13, RF-EMP-15, DEC-027). Una sola pareja de tablas para todos ellos, por directriz de cumplimiento obligatorio de DEC-027: catálogos separados habrían multiplicado el mismo código de administración.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `codigo` | `character varying` | 40 | NOT NULL | `—` | UQ | Código estable e inmutable del catálogo. Diez de origen: los nueve del Anexo D más ESTADO_CAMBIO_SGSST (DEC-040). |
| 3 | `nombre` | `character varying` | 120 | NOT NULL | `—` | — | Nombre legible mostrado en la administración de CU-132. |
| 4 | `es_clasificacion_oficial` | `boolean` | — | NOT NULL | `false` | CK | Verdadero en etnia, discapacidad y nivel Sisbén. Sustenta la advertencia de CU-132 FE-04 al desactivar un valor oficial. |
| 5 | `fuente_oficial` | `character varying` | 160 | NULL | `—` | CK | Entidad que fija la clasificación: DANE, RLCPD del Ministerio de Salud, Sisbén metodología IV. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (codigo)`
- **Referenciada por (2):** `empleados.campo_empleado`, `empleados.elemento_catalogo`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_catalogo_fuente` | `CHECK (((NOT es_clasificacion_oficial) OR (fuente_oficial IS NOT NULL)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_catalogo_codigo` | `empleados.catalogo_parametrico USING btree (codigo)` | Sí |


### `empleados.elemento_catalogo`

Valores de cada catálogo paramétrico. Con texto libre, «Afro», «afrodescendiente» y «Negro» serían tres etnias distintas y ningún gráfico del perfil sociodemográfico podría construirse (DEC-027). INV-CAT-01.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `catalogo_parametrico_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.catalogo_parametrico, UQ | Catálogo al que pertenece el valor. |
| 3 | `nombre` | `citext` | — | NOT NULL | `—` | UQ | Denominación del valor, única dentro de su catálogo e insensible a mayúsculas (INV-CAT-01). |
| 4 | `orden` | `smallint` | — | NOT NULL | `0` | CK | Orden de presentación definido por el administrador (CU-132 paso 6). |
| 5 | `es_valor_oficial` | `boolean` | — | NOT NULL | `false` | — | Marca los valores procedentes de una clasificación oficial colombiana. |
| 6 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | Desactivar retira el valor de la selección; los empleados que lo tienen asignado lo conservan (CU-132 FA-01). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (catalogo_parametrico_id, nombre)`
- **Foráneas:** `catalogo_parametrico_id` → `empleados.catalogo_parametrico` ON DELETE RESTRICT
- **Referenciada por (3):** `empleados.empleado`, `sst.cambio_sgsst`, `sst.seguimiento_cambio`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_elemento_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |
| `ck_elemento_orden` | `CHECK ((orden >= 0))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_elemento_catalogo_activo` | `empleados.elemento_catalogo USING btree (catalogo_parametrico_id, orden) WHERE ((estado)::text = 'ACTIVO'::text)` | No |
| `uq_elemento_nombre` | `empleados.elemento_catalogo USING btree (catalogo_parametrico_id, nombre)` | Sí |


### `empleados.empleado`

Ficha del empleado, agregado raíz del sistema (MER §6.1). LO QUE NO ESTÁ, por criterio C11 y RN-21: edad, área o dependencia, tipo de contrato y fecha de ingreso. Los cuatro se derivan y ninguno tiene columna.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica, no la cédula (DEC-001): usarla como PK propagaría un dato personal a todas las tablas relacionadas e impediría corregir un error de digitación (Ley 1581, minimización). |
| 2 | `identidad_tipo` | `character varying` | 20 | NOT NULL | `—` | CK | Objeto de valor DocumentoIdentidad embebido con prefijo (criterio C2). Dominio fijado por la Registraduría, no ampliable: CHECK y no catálogo (C4). |
| 3 | `identidad_numero` | `citext` | — | NOT NULL | `—` | UQ | Número de cédula. Único e inmutable (RN-01, INV-EMP-02). Se admiten homónimos; cédulas duplicadas no. |
| 4 | `identidad_fecha_expedicion` | `date` | — | NOT NULL | `—` | CK | Fecha de expedición del documento (Anexo D). |
| 5 | `nombres` | `character varying` | 120 | NOT NULL | `—` | — | Nombres completos (Anexo D). |
| 6 | `apellidos` | `character varying` | 120 | NOT NULL | `—` | — | Apellidos (Anexo D). |
| 7 | `fecha_nacimiento` | `date` | — | NOT NULL | `—` | CK | No futura (CU-007 FE-03). La edad NO se almacena: se calcula desde aquí (RF-EMP-08, C11). |
| 8 | `correo` | `citext` | — | NOT NULL | `—` | UQ, CK | Correo electrónico, único. Identificador de acceso de la cuenta y canal de recuperación (RF-USR-01). Inmutable tras el primer inicio de sesión (DEC-017, INV-CTA-05). |
| 9 | `celular` | `character varying` | 25 | NOT NULL | `—` | — | Celular de contacto (Anexo D). |
| 10 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | ACTIVO o RETIRADO. Determina la visibilidad en listados (RN-04) y el estado de la cuenta (RN-11). |
| 11 | `cargo_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.cargo | Cargo del catálogo administrable (RF-EMP-11). De él se deriva el área mostrada en la ficha (RN-21). |
| 12 | `turno_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Turno del catálogo paramétrico TURNO (RF-EMP-13). Dato descriptivo: no es jornada ni horario y no contradice RN-17. |
| 13 | `salario_base` | `numeric` | 14,2 | NOT NULL | `—` | CK | Salario base en pesos. Permanece en la ficha y no se traslada al contrato (DEC-022); su histórico se reconstruye desde compartido.registro_auditoria. |
| 14 | `eps` | `character varying` | 120 | NOT NULL | `—` | — | Entidad Promotora de Salud (Anexo D). |
| 15 | `arl` | `character varying` | 120 | NOT NULL | `—` | — | Administradora de Riesgos Laborales (Anexo D). |
| 16 | `fondo_pension` | `character varying` | 120 | NOT NULL | `—` | — | Fondo de pensiones (Anexo D). |
| 17 | `caja_compensacion` | `character varying` | 120 | NOT NULL | `—` | — | Caja de compensación familiar (Anexo D). |
| 18 | `grupo_sanguineo` | `character varying` | 4 | NOT NULL | `—` | CK | Clasificación ABO/Rh. Enumeración fija: el dominio lo determina la medicina, no la empresa (C4). |
| 19 | `contacto_emergencia_nombre` | `character varying` | 160 | NOT NULL | `—` | — | Nombre del contacto de emergencia (Anexo D). |
| 20 | `contacto_emergencia_telefono` | `character varying` | 25 | NOT NULL | `—` | — | Teléfono del contacto de emergencia (Anexo D). |
| 21 | `parentesco` | `character varying` | 60 | NOT NULL | `—` | — | Parentesco del contacto de emergencia (Anexo D). |
| 22 | `genero_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Género, del catálogo GENERO (RF-EMP-15). |
| 23 | `etnia_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Autorreconocimiento étnico, catálogo ETNIA precargado con las seis categorías del DANE. Dato sensible del artículo 5 de la Ley 1581: acceso por rol y descarga auditada (CU-019). |
| 24 | `discapacidad_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Condición de discapacidad, catálogo precargado con el RLCPD. Dato sensible del artículo 5 de la Ley 1581. |
| 25 | `estado_civil_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Estado civil, del catálogo ESTADO_CIVIL. |
| 26 | `tipo_vivienda_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Tipo de vivienda, del catálogo TIPO_VIVIENDA. |
| 27 | `medio_transporte_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Medio de transporte habitual, insumo de la matriz de riesgos. |
| 28 | `nivel_escolaridad_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Nivel de escolaridad, del catálogo NIVEL_ESCOLARIDAD. |
| 29 | `nivel_sisben_elemento_id` | `bigint` | — | NULL | `—` | FK→empleados.elemento_catalogo | Grupo Sisbén IV. Opcional según el Anexo D. Se registra el grupo, no el subgrupo. |
| 30 | `ciudad_residencia` | `character varying` | 120 | NOT NULL | `—` | — | Ciudad de residencia (Anexo D, texto libre). |
| 31 | `profesion` | `character varying` | 160 | NULL | `—` | — | Profesión. Campo opcional (Anexo D). |
| 32 | `personas_a_cargo` | `smallint` | — | NOT NULL | `—` | CK | Número de personas a cargo, no negativo (Anexo D). |
| 33 | `ingresos_adicionales` | `numeric` | 14,2 | NULL | `—` | CK | Ingresos mensuales adicionales en pesos. Opcional (Anexo D). |
| 34 | `es_cabeza_de_familia` | `boolean` | — | NOT NULL | `—` | — | Indicador de cabeza de familia (Anexo D). |
| 35 | `habitos_vida_salud` | `bytea` | — | NULL | `—` | — | Hábitos de vida y salud, insumo del PVL. CIFRADO a nivel de columna con pgcrypto por ser dato de salud, categoría sensible del artículo 5 de la Ley 1581 (criterio C10). De ahí el tipo bytea. |
| 36 | `desplazamiento_casa_trabajo` | `character varying` | 160 | NULL | `—` | — | Promedio de desplazamiento casa-trabajo. Opcional (Anexo D). |
| 37 | `hobby` | `character varying` | 255 | NULL | `—` | — | Uso del tiempo libre. Opcional (Anexo D). |
| 38 | `talla_superior` | `character varying` | 20 | NULL | `—` | — | Talla de camisa o prenda superior, para dotación y EPP. |
| 39 | `talla_inferior` | `character varying` | 20 | NULL | `—` | — | Talla de pantalón o prenda inferior, para dotación y EPP. |
| 40 | `talla_calzado` | `character varying` | 20 | NULL | `—` | — | Talla de calzado, para dotación y EPP. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (correo)` · `UNIQUE (identidad_numero)`
- **Foráneas:** `cargo_id` → `empleados.cargo` ON DELETE RESTRICT · `discapacidad_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `estado_civil_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `etnia_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `genero_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `medio_transporte_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `nivel_escolaridad_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `nivel_sisben_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `tipo_vivienda_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `turno_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT
- **Referenciada por (25):** `asistencia.mapeo_identidad`, `asistencia.marcacion`, `capacitaciones.asistencia_actividad`, `capacitaciones.convocatoria_sesion`, `capacitaciones.destinatario_actividad`, `capacitaciones.participante_capacitacion_externa`, `capacitaciones.resultado_induccion`, `compartido.registro_auditoria`, `compartido.registro_auditoria_2026`, `compartido.registro_auditoria_2027`, `compartido.registro_auditoria_futuro`, `contratos.contrato`, `documental.documento_empleado`, `empleados.periodo_laboral`, `empleados.solicitud_habilitacion`, `novedades.novedad_ausentismo`, `novedades.saldo_vacaciones`, `seguridad.cuenta_acceso`, `seguridad_social.cobertura_planilla`, `sst.comentario_reunion`, `sst.destinatario_sancion`, `sst.evaluacion_medica`, `sst.investigacion_evento`, `sst.participante_reunion`, `sst.registro_salud`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `RETIRADO` |
| `grupo_sanguineo` | `O+` · `O-` · `A+` · `A-` · `B+` · `B-` · `AB+` · `AB-` |
| `identidad_tipo` | `CC` · `CE` · `PASAPORTE` · `PERMISO_ESPECIAL` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_empleado_correo_formato` | `CHECK ((correo ~ '^[^@[:space:]]+@[^@[:space:]]+\.[A-Za-z]{2,}$'::citext))` |
| `ck_empleado_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('RETIRADO'::character varying)::text])))` |
| `ck_empleado_expedicion` | `CHECK ((identidad_fecha_expedicion > fecha_nacimiento))` |
| `ck_empleado_grupo_sanguineo` | `CHECK (((grupo_sanguineo)::text = ANY (ARRAY[('O+'::character varying)::text, ('O-'::character varying)::text, ('A+'::character varying)::text, ('A-'::character varying)::text, ('B+'::character varying)::text, ('B-'::character varying)::text, ('AB+'::character varying)::text, ('AB-'::character varying)::text])))` |
| `ck_empleado_identidad_tipo` | `CHECK (((identidad_tipo)::text = ANY (ARRAY[('CC'::character varying)::text, ('CE'::character varying)::text, ('PASAPORTE'::character varying)::text, ('PERMISO_ESPECIAL'::character varying)::text])))` |
| `ck_empleado_ingresos` | `CHECK (((ingresos_adicionales IS NULL) OR (ingresos_adicionales >= (0)::numeric)))` |
| `ck_empleado_nacimiento` | `CHECK ((fecha_nacimiento < CURRENT_DATE))` |
| `ck_empleado_personas` | `CHECK ((personas_a_cargo >= 0))` |
| `ck_empleado_salario` | `CHECK ((salario_base >= (0)::numeric))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_empleado_cargo` | `empleados.empleado USING btree (cargo_id)` | No |
| `ix_empleado_estado` | `empleados.empleado USING btree (estado)` | No |
| `ix_empleado_nombre` | `empleados.empleado USING gin (((((apellidos)::text \|\| ' '::text) \|\| (nombres)::text)) gin_trgm_ops)` | No |
| `ix_empleado_turno` | `empleados.empleado USING btree (turno_elemento_id)` | No |
| `uq_empleado_correo` | `empleados.empleado USING btree (correo)` | Sí |
| `uq_empleado_identidad` | `empleados.empleado USING btree (identidad_numero)` | Sí |


### `empleados.periodo_laboral`

Vínculo completo de una persona con la empresa (RF-EMP-12, DEC-023). Es la columna que hace barato el archivado: cerrar un periodo es un cambio de estado en una fila, no una transacción sobre diez tablas (criterio C7).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, UQ, UQ* | Empleado titular del vínculo. El reingreso no crea empleado nuevo: reactiva el existente (RN-13). |
| 3 | `numero_vinculo` | `smallint` | — | NOT NULL | `—` | UQ, CK | Consecutivo del vínculo para ese empleado, desde 1. |
| 4 | `fecha_inicio` | `date` | — | NOT NULL | `—` | CK | Fecha de ingreso. Origen del campo derivado «fecha de ingreso» que la ficha muestra sin almacenar (RN-21). |
| 5 | `estado` | `character varying` | 10 | NOT NULL | `'VIGENTE'::character varying` | CK | VIGENTE o CERRADO. Un periodo cerrado no se reabre en ninguna circunstancia (RN-13). |
| 6 | `fecha_retiro` | `date` | — | NULL | `—` | CK | Fecha de terminación del vínculo (RF-AUS-11). INV-PER-05 la liga al estado. |
| 7 | `motivo_retiro` | `character varying` | 20 | NULL | `—` | CK | Motivo del retiro exigido por CU-017 paso 2. |
| 8 | `observaciones_retiro` | `character varying` | 500 | NULL | `—` | — | Detalle libre del retiro. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (empleado_id, numero_vinculo)`
- **Únicas parciales (invariantes):** `uq_periodo_uno_vigente`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT
- **Referenciada por (18):** `capacitaciones.asistencia_actividad`, `capacitaciones.aviso_induccion`, `capacitaciones.participante_capacitacion_externa`, `capacitaciones.resultado_induccion`, `compartido.registro_auditoria`, `compartido.registro_auditoria_2026`, `compartido.registro_auditoria_2027`, `compartido.registro_auditoria_futuro`, `contratos.contrato`, `documental.documento_empleado`, `empleados.solicitud_habilitacion`, `novedades.novedad_ausentismo`, `novedades.saldo_vacaciones`, `seguridad_social.cobertura_planilla`, `sst.destinatario_sancion`, `sst.evaluacion_medica`, `sst.investigacion_evento`, `sst.registro_salud`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `VIGENTE` · `CERRADO` |
| `motivo_retiro` | `RENUNCIA` · `DESPIDO` · `FIN_DE_CONTRATO` · `MUTUO_ACUERDO` · `OTRO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_periodo_cierre` | `CHECK ((((estado)::text = 'CERRADO'::text) = (fecha_retiro IS NOT NULL)))` |
| `ck_periodo_estado` | `CHECK (((estado)::text = ANY (ARRAY[('VIGENTE'::character varying)::text, ('CERRADO'::character varying)::text])))` |
| `ck_periodo_fechas` | `CHECK (((fecha_retiro IS NULL) OR (fecha_retiro >= fecha_inicio)))` |
| `ck_periodo_motivo` | `CHECK (((motivo_retiro IS NULL) OR ((motivo_retiro)::text = ANY (ARRAY[('RENUNCIA'::character varying)::text, ('DESPIDO'::character varying)::text, ('FIN_DE_CONTRATO'::character varying)::text, ('MUTUO_ACUERDO'::character varying)::text, ('OTRO'::character varying)::text]))))` |
| `ck_periodo_numero` | `CHECK ((numero_vinculo >= 1))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_periodo_empleado_estado` | `empleados.periodo_laboral USING btree (empleado_id, estado)` | No |
| `uq_periodo_uno_vigente` | `empleados.periodo_laboral USING btree (empleado_id) WHERE ((estado)::text = 'VIGENTE'::text)` | Sí |
| `uq_periodo_vinculo` | `empleados.periodo_laboral USING btree (empleado_id, numero_vinculo)` | Sí |


### `empleados.solicitud_campo`

Colección: el alcance de una solicitud de actualización de datos. Verificar en el servidor que una petición no altera un campo fuera de esta tabla es lo que hace cumplible INV-SOL-03 (CU-014 FE-02), en lugar de confiar en que la interfaz no lo ofrezca.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `solicitud_habilitacion_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.solicitud_habilitacion, PK | Solicitud que habilita el campo. |
| 2 | `campo_empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.campo_empleado, PK | Campo habilitado, del catálogo de metadatos (RF-EMP-14). |

**Claves**

- **Primaria:** `PRIMARY KEY (solicitud_habilitacion_id, campo_empleado_id)`
- **Foráneas:** `campo_empleado_id` → `empleados.campo_empleado` ON DELETE RESTRICT · `solicitud_habilitacion_id` → `empleados.solicitud_habilitacion` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `empleados.solicitud_habilitacion`

Solicitud que habilita temporalmente al empleado para una acción que por defecto le está vedada (RN-02, RN-05). UNA SOLA entidad parametrizada por tipo, no una por módulo: DEC-037 confirmó que era la frontera correcta al encajar un tercer caso sin rediseño, y DEC-039 la devolvió a dos tipos al retirar el acceso del empleado a las bibliotecas. Ninguna solicitud se elimina, cualquiera sea su desenlace (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado habilitado por la solicitud. |
| 3 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral al que pertenece (criterio C7). |
| 4 | `tipo` | `character varying` | 30 | NOT NULL | `—` | CK | Actualización de datos (CU-011 a CU-014) o carga de documento (CU-022 a CU-025). |
| 5 | `origen` | `character varying` | 15 | NOT NULL | `—` | CK | Si la generó el administrador o la inició el empleado y requiere aprobación. |
| 6 | `estado` | `character varying` | 25 | NOT NULL | `—` | CK | Una solicitud del administrador nace VIGENTE; una del empleado nace PENDIENTE_DE_APROBACION. CANCELADA_POR_RETIRO es terminal y automático (RN-14). |
| 7 | `tipo_documento_id` | `bigint` | — | NULL | `—` | FK→documental.tipo_documento, CK | Único tipo del catálogo que la solicitud habilita, cuando es de carga y no es «Otro». Clave foránea hacia el contexto documental: es la única dependencia inversa del modelo y se admite por ser una referencia de solo lectura a un catálogo. Una petición que cargue otro tipo se rechaza en el servidor (CU-023 FE-03). Nulo cuando nombre_documento no lo es (CU-022/CU-024 «Otro», V23). |
| 8 | `observacion` | `character varying` | 500 | NULL | `—` | — | Observación del administrador dirigida al empleado. |
| 9 | `motivo_empleado` | `character varying` | 500 | NULL | `—` | — | Motivo descrito por el empleado al iniciarla (CU-012, CU-024). |
| 10 | `motivo_resolucion` | `character varying` | 500 | NULL | `—` | — | Motivo del rechazo, conservado y consultable (CU-013 criterio 2). |
| 11 | `creada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de creación. |
| 12 | `resuelta_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante de la aprobación o el rechazo. |
| 13 | `atendida_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante en que el empleado ejecutó la acción y la solicitud se cerró. |
| 14 | `nombre_documento` | `character varying` | 255 | NULL | `—` | CK | Nombre libre del documento «Otro» que la solicitud pide, cuando no tiene tipo del catálogo (CU-022/CU-024 «Otro», V23, mismo criterio que documento_empleado.nombre para la carga directa, V20). Nulo cuando tipo_documento_id no lo es. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT · `tipo_documento_id` → `documental.tipo_documento` ON DELETE RESTRICT
- **Referenciada por (2):** `documental.version_documento`, `empleados.solicitud_campo`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `PENDIENTE_DE_APROBACION` · `VIGENTE` · `ATENDIDA` · `RECHAZADA` · `CANCELADA_POR_RETIRO` |
| `origen` | `ADMINISTRADOR` · `EMPLEADO` |
| `tipo` | `ACTUALIZACION_DE_DATOS` · `CARGA_DE_DOCUMENTO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_solicitud_documento` | `CHECK ((((tipo)::text = 'CARGA_DE_DOCUMENTO'::text) = ((tipo_documento_id IS NOT NULL) OR (nombre_documento IS NOT NULL))))` |
| `ck_solicitud_documento_exclusivo` | `CHECK (((tipo_documento_id IS NULL) OR (nombre_documento IS NULL)))` |
| `ck_solicitud_estado` | `CHECK (((estado)::text = ANY (ARRAY[('PENDIENTE_DE_APROBACION'::character varying)::text, ('VIGENTE'::character varying)::text, ('ATENDIDA'::character varying)::text, ('RECHAZADA'::character varying)::text, ('CANCELADA_POR_RETIRO'::character varying)::text])))` |
| `ck_solicitud_origen` | `CHECK (((origen)::text = ANY (ARRAY[('ADMINISTRADOR'::character varying)::text, ('EMPLEADO'::character varying)::text])))` |
| `ck_solicitud_origen_estado` | `CHECK ((((origen)::text = 'EMPLEADO'::text) OR ((estado)::text <> 'PENDIENTE_DE_APROBACION'::text)))` |
| `ck_solicitud_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('ACTUALIZACION_DE_DATOS'::character varying)::text, ('CARGA_DE_DOCUMENTO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_solicitud_en_curso` | `empleados.solicitud_habilitacion USING btree (empleado_id, tipo) WHERE ((estado)::text = ANY (ARRAY[('VIGENTE'::character varying)::text, ('PENDIENTE_DE_APROBACION'::character varying)::text]))` | No |


---

## M03 — Gestión documental del empleado (`documental`)

Tipos de documento, documentos del empleado, versionado no destructivo y matriz tipo-documento por cargo. Requisitos RF-DOC-01 a RF-DOC-08; reglas RN-05, RN-19.

**Tablas (5):** `documento_empleado`, `tipo_documento`, `tipo_documento_cargo`, `tipo_documento_formato`, `version_documento`


### `documental.documento_empleado`

Documento del empleado, perteneciente a un periodo laboral (RF-DOC-01, criterio C7). SIN estado VENCIDO (DEC-031): esa condición se calcula comparando la fecha de vencimiento con la actual. El archivo no está aquí: cada carga produce una versión (criterio C5).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado titular, desnormalizado desde el periodo para evitar una unión en las consultas de la ficha. |
| 3 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral, UQ* | Periodo laboral al que pertenece. Es lo que permite archivar filtrando en vez de recorrer y marcar (criterio C7, DEC-023). |
| 4 | `tipo_documento_id` | `bigint` | — | NULL | `—` | FK→documental.tipo_documento, UQ* | Tipo del catálogo administrable. Nulo cuando el documento es "Otro": una carga con nombre libre, sin tipo de documental.tipo_documento ni las reglas de obligatoriedad/formato que ese catálogo trae. |
| 5 | `nombre` | `character varying` | 255 | NOT NULL | `—` | — | Nombre digitado por quien carga (RF-DOC-03). |
| 6 | `tiene_vencimiento` | `boolean` | — | NOT NULL | `false` | CK | Indicador marcado por el administrador. Sin la marca el documento es permanente y no genera alertas (RF-DOC-03, CU-021 FA-02). |
| 7 | `fecha_vencimiento` | `date` | — | NULL | `—` | CK | Fecha digitada por el administrador; el sistema no la deriva (DEC-013). Corregible sin recargar el archivo (RF-DOC-08, CU-029). INV-DOC-04 la liga al indicador. |
| 8 | `estado` | `character varying` | 20 | NOT NULL | `'VIGENTE'::character varying` | CK | VIGENTE o RETIRADO_DE_VISTA. Retirar es eliminación lógica: el archivo, sus versiones y su auditoría se conservan (CU-026, RN-19). |
| 9 | `motivo_retiro` | `character varying` | 500 | NULL | `—` | CK | Obligatorio al retirar de la vista, por restricción CHECK (CU-026 paso 3). |
| 10 | `estado_firma` | `character varying` | 20 | NULL | `—` | CK | Reflejo de la firma digital del documento (DEC-200): PENDIENTE, FIRMADO, RECHAZADO o CANCELADA; nulo si nunca se envió a firma. Un rechazo no retira el documento de la vista. Se borra al cargar una versión nueva. |
| 11 | `motivo_rechazo_firma` | `character varying` | 1000 | NULL | `—` | CK | Motivo del rechazo de la firma, copiado de firma.firmante.motivo_rechazo. Solo con estado_firma = RECHAZADO. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas parciales (invariantes):** `uq_documento_tipo_vigente`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT · `tipo_documento_id` → `documental.tipo_documento` ON DELETE RESTRICT
- **Referenciada por (1):** `documental.version_documento`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `VIGENTE` · `RETIRADO_DE_VISTA` |
| `estado_firma` | `PENDIENTE` · `FIRMADO` · `RECHAZADO` · `CANCELADA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_documento_estado` | `CHECK (((estado)::text = ANY (ARRAY[('VIGENTE'::character varying)::text, ('RETIRADO_DE_VISTA'::character varying)::text])))` |
| `ck_documento_estado_firma` | `CHECK (((estado_firma IS NULL) OR ((estado_firma)::text = ANY ((ARRAY['PENDIENTE'::character varying, 'FIRMADO'::character varying, 'RECHAZADO'::character varying, 'CANCELADA'::character varying])::text[]))))` |
| `ck_documento_rechazo_firma` | `CHECK (((NOT ((estado_firma)::text IS DISTINCT FROM 'RECHAZADO'::text)) = (motivo_rechazo_firma IS NOT NULL)))` |
| `ck_documento_retiro` | `CHECK ((((estado)::text <> 'RETIRADO_DE_VISTA'::text) OR (motivo_retiro IS NOT NULL)))` |
| `ck_documento_vencimiento` | `CHECK ((tiene_vencimiento = (fecha_vencimiento IS NOT NULL)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_documento_periodo_tipo` | `documental.documento_empleado USING btree (periodo_laboral_id, tipo_documento_id)` | No |
| `ix_documento_vencimiento` | `documental.documento_empleado USING btree (fecha_vencimiento) WHERE (tiene_vencimiento AND ((estado)::text = 'VIGENTE'::text))` | No |
| `uq_documento_tipo_vigente` | `documental.documento_empleado USING btree (periodo_laboral_id, tipo_documento_id) WHERE ((estado)::text = 'VIGENTE'::text)` | Sí |


### `documental.tipo_documento`

Catálogo administrable de tipos de documento (RF-DOC-07, CU-020). Mecanismo de extensibilidad de DEC-020: incorporar un documento exigible nuevo no requiere desarrollo. Los tipos se desactivan, nunca se eliminan.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `citext` | — | NOT NULL | `—` | UQ | Nombre único e insensible a mayúsculas, para evitar dos categorías equivalentes (CU-020 FE-01). |
| 3 | `obligatoriedad` | `character varying` | 25 | NOT NULL | `—` | CK | Obligatorio, opcional o condicionado al cargo (RF-DOC-02, RN-10). |
| 4 | `vigencia_referencia` | `character varying` | 60 | NULL | `—` | — | Vigencia habitual del Anexo B, orientativa. NO es configuración: la fecha de vencimiento la digita el administrador al cargar (RF-DOC-03, DEC-013). |
| 5 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | Desactivar retira el tipo de las cargas nuevas sin ocultar los documentos existentes (CU-020 FA-01). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (nombre)`
- **Referenciada por (4):** `documental.documento_empleado`, `documental.tipo_documento_cargo`, `documental.tipo_documento_formato`, `empleados.solicitud_habilitacion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |
| `obligatoriedad` | `OBLIGATORIO` · `OPCIONAL` · `CONDICIONADO_AL_CARGO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_tipo_documento_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |
| `ck_tipo_documento_oblig` | `CHECK (((obligatoriedad)::text = ANY (ARRAY[('OBLIGATORIO'::character varying)::text, ('OPCIONAL'::character varying)::text, ('CONDICIONADO_AL_CARGO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_tipo_documento_nombre` | `documental.tipo_documento USING btree (nombre)` | Sí |


### `documental.tipo_documento_cargo`

Asociación N—N: cargos que exigen un tipo condicionado (RN-10, RF-DOC-02, CU-020 paso 5). Conserva la referencia a cargos desactivados, para que los empleados que aún los tengan asignados mantengan su obligatoriedad (INV-CAR-04, CU-020 FA-03).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `tipo_documento_id` | `bigint` | — | NOT NULL | `—` | FK→documental.tipo_documento, PK | Tipo de documento condicionado. |
| 2 | `cargo_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.cargo, PK | Cargo que exige ese documento. |

**Claves**

- **Primaria:** `PRIMARY KEY (tipo_documento_id, cargo_id)`
- **Foráneas:** `cargo_id` → `empleados.cargo` ON DELETE RESTRICT · `tipo_documento_id` → `documental.tipo_documento` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** DELETE, INSERT, SELECT, UPDATE


### `documental.tipo_documento_formato`

Colección: formatos admitidos por cada tipo (RF-DOC-05, DEC-030). El dominio cerrado es una decisión de SEGURIDAD, no de configuración, y el CHECK lo hace incumplible desde la aplicación. PDF es el admitido por defecto en todo tipo nuevo.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `tipo_documento_id` | `bigint` | — | NOT NULL | `—` | FK→documental.tipo_documento, PK | Tipo de documento. |
| 2 | `formato` | `character varying` | 6 | NOT NULL | `—` | PK, CK | Formato de archivo admitido, de la lista cerrada del sistema. |

**Claves**

- **Primaria:** `PRIMARY KEY (tipo_documento_id, formato)`
- **Foráneas:** `tipo_documento_id` → `documental.tipo_documento` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** DELETE, INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `formato` | `PDF` · `JPG` · `PNG` · `DOCX` · `XLSX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_tipo_documento_formato` | `CHECK (((formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text, ('DOCX'::character varying)::text, ('XLSX'::character varying)::text])))` |


### `documental.version_documento`

Versiones históricas de un documento (RF-DOC-06). Reemplazar nunca sobrescribe (CU-028). El objeto de valor ArchivoAlmacenado se embebe como columnas con prefijo archivo_ (criterio C9): el binario vive en el almacenamiento de objetos y eliminar la referencia no lo borra (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `documento_empleado_id` | `bigint` | — | NOT NULL | `—` | FK→documental.documento_empleado, UQ, UQ* | Documento al que pertenece la versión (criterio C5: el hijo referencia a la raíz). |
| 3 | `numero` | `smallint` | — | NOT NULL | `—` | UQ, CK | Consecutivo de la versión dentro del documento, desde 1. |
| 4 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento compatible con S3 (DEC-041, DEC-042). |
| 5 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre con el que se cargó, conservado para la descarga. |
| 6 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | Formato validado contra la lista cerrada inspeccionando el contenido real, no la extensión (Arquitectura.md §6, DEC-030). |
| 7 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | CK | Tamaño en bytes, positivo. |
| 8 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | CK | Huella SHA-256 para verificar integridad. |
| 9 | `fecha_carga` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. Excepción deliberada al criterio C8: CU-028 lo MUESTRA al consultar versiones, de modo que es dato de negocio y no de traza. |
| 10 | `cargado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta que efectuó la carga. Excepción deliberada al criterio C8, por el mismo motivo. |
| 11 | `origen` | `character varying` | 30 | NOT NULL | `—` | CK | Quién cargó la versión: ADMINISTRADOR, EMPLEADO_BAJO_SOLICITUD (CU-023) o FIRMA_DIGITAL (la copia firmada que guarda M15 al completarse la firma, DEC-206; cargado_por nulo). |
| 12 | `solicitud_habilitacion_id` | `bigint` | — | NULL | `—` | FK→empleados.solicitud_habilitacion | Solicitud que habilitó la carga, cuando el origen fue el empleado. |
| 13 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Marca la versión actual (INV-DOC-02). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (documento_empleado_id, numero)`
- **Únicas parciales (invariantes):** `uq_version_documento_vigente`
- **Foráneas:** `solicitud_habilitacion_id` → `empleados.solicitud_habilitacion` ON DELETE RESTRICT · `cargado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `documento_empleado_id` → `documental.documento_empleado` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` · `DOCX` · `XLSX` |
| `origen` | `ADMINISTRADOR` · `EMPLEADO_BAJO_SOLICITUD` · `FIRMA_DIGITAL` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_version_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text, ('DOCX'::character varying)::text, ('XLSX'::character varying)::text])))` |
| `ck_version_hash` | `CHECK ((archivo_hash ~ '^[0-9a-f]{64}$'::text))` |
| `ck_version_numero` | `CHECK ((numero >= 1))` |
| `ck_version_origen` | `CHECK (((origen)::text = ANY ((ARRAY['ADMINISTRADOR'::character varying, 'EMPLEADO_BAJO_SOLICITUD'::character varying, 'FIRMA_DIGITAL'::character varying])::text[])))` |
| `ck_version_tamano` | `CHECK ((archivo_tamano_bytes > 0))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_version_documento` | `documental.version_documento USING btree (documento_empleado_id, numero)` | Sí |
| `uq_version_documento_vigente` | `documental.version_documento USING btree (documento_empleado_id) WHERE vigente` | Sí |


---

## M04 — Gestión de contratos (`contratos`)

Ciclo de vida contractual, plantillas versionadas y documentos generados. Requisitos RF-CON-01 a RF-CON-05; reglas RN-08, RN-09, RN-15.

**Tablas (5):** `campo_variable_plantilla`, `contrato`, `documento_contrato`, `plantilla_contrato`, `version_plantilla`


### `contratos.campo_variable_plantilla`

Colección: campos variables que una versión de plantilla espera. Es lo que permite validar ANTES de guardar que los campos existen, en lugar de aceptar una plantilla que fallaría al generarse (INV-PLA-01, CU-036 FE-01).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `version_plantilla_id` | `bigint` | — | NOT NULL | `—` | FK→contratos.version_plantilla, PK | Versión de plantilla que declara el campo. |
| 2 | `codigo_campo` | `character varying` | 60 | NOT NULL | `—` | PK | Código del campo esperado. Si el origen es EMPLEADO se valida contra empleados.campo_empleado; si es CONTRATO, contra las columnas de contrato. |
| 3 | `origen` | `character varying` | 15 | NOT NULL | `—` | CK | Si el valor proviene de la ficha del empleado o del propio contrato. |

**Claves**

- **Primaria:** `PRIMARY KEY (version_plantilla_id, codigo_campo)`
- **Foráneas:** `version_plantilla_id` → `contratos.version_plantilla` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `origen` | `EMPLEADO` · `CONTRATO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_campo_variable_origen` | `CHECK (((origen)::text = ANY (ARRAY[('EMPLEADO'::character varying)::text, ('CONTRATO'::character varying)::text])))` |


### `contratos.contrato`

Contrato laboral dentro de un periodo laboral. Los contratos nunca se sobrescriben ni se eliminan: renovar crea un registro enlazado al anterior (RN-03, DEC-002). SIN estado VENCIDO (DEC-031): un contrato cuya fecha pasó se muestra como vencido pero conserva su estado vigente hasta que el administrador registre expresamente su terminación o renovación.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK, CK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado titular del contrato. |
| 3 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral, EX | Periodo laboral al que pertenece (criterio C7). |
| 4 | `tipo` | `character varying` | 40 | NOT NULL | `—` | CK | Modalidad del Anexo A. Origen del campo derivado «tipo de contrato» de la ficha (RN-21). |
| 5 | `cargo_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.cargo | Cargo desempeñado bajo este contrato (RF-CON-05). Conservarlo permite que el historial refleje la progresión aunque el cargo del empleado cambie. |
| 6 | `area_dependencia` | `character varying` | 120 | NOT NULL | `—` | — | Área CONGELADA del cargo en el momento de la firma. Es la ÚNICA duplicación deliberada del modelo y RF-CON-05 la exige: reorganizar un cargo no debe reescribir el pasado. No contradice RN-21 porque no es una copia sincronizada sino un valor histórico. |
| 7 | `fecha_inicio` | `date` | — | NOT NULL | `—` | CK | Inicio de la vigencia contractual. |
| 8 | `tiene_vencimiento` | `boolean` | — | NOT NULL | `—` | CK | Indicador de contrato con plazo. Ligado por CHECK al tipo: los indefinidos no lo llevan y los de término fijo sí, porque sin fecha de fin no podrían alertar su vencimiento (CU-031 FE-04). |
| 9 | `fecha_terminacion` | `date` | — | NULL | `—` | CK | Fecha de terminación pactada. Nula y prohibida en los indefinidos. |
| 10 | `estado` | `character varying` | 30 | NOT NULL | `'VIGENTE'::character varying` | CK, EX | VIGENTE, TERMINADO o TERMINADO_POR_RENOVACION. |
| 11 | `motivo_terminacion` | `character varying` | 30 | NULL | `—` | CK | Motivo exigido al registrar la terminación (CU-038 paso 2): sin él, un vínculo contractual quedaría cerrado sin causa documentada. |
| 12 | `fecha_terminacion_efectiva` | `date` | — | NULL | `—` | CK | Fecha real del registro de terminación. |
| 13 | `contrato_anterior_id` | `bigint` | — | NULL | `—` | FK→contratos.contrato, CK | Autorreferencia al contrato renovado (RN-03, DEC-002). Solo en renovaciones de CU-032: una terminación seguida de otro contrato NO se enlaza, porque son dos vínculos distintos (CU-038 FA-01). |
| 14 | `pendiente_de_firma` | `boolean` | — | NOT NULL | `false` | CK | Indicador de documento en circulación (V5). Desde V26 es igual a estado_firma = PENDIENTE (ck_contrato_pendiente_de_firma). Se almacena en lugar de derivarse de firma.solicitud_firma para no invertir la dependencia entre contextos (Arquitectura.md §3). |
| 15 | `vigencia` | `daterange` | — | NULL | `GENERADA (STORED)` | EX | Rango de fechas calculado por la base de datos a partir de fecha_inicio y fecha_terminacion. No es digitable ni una copia: existe solo para sostener la restricción de no traslape. |
| 16 | `archivo_ruta` | `character varying` | 500 | NULL | `—` | — | Referencia de AlmacenDeArchivos (DEC-042, DEC-155): el documento real del contrato, subido a mano por el administrador (CU-031/CU-032). Nulo si todavía no se adjuntó. |
| 17 | `archivo_nombre_original` | `character varying` | 255 | NULL | `—` | — | Nombre original del archivo subido. |
| 18 | `archivo_formato` | `character varying` | 10 | NULL | `—` | — | PDF o DOCX, detectado por contenido (FormatoDeArchivo), no por extensión. |
| 19 | `archivo_tamano_bytes` | `bigint` | — | NULL | `—` | — | Tamaño en bytes. |
| 20 | `archivo_hash` | `character` | 64 | NULL | `—` | — | Huella SHA-256. |
| 21 | `tiene_periodo_de_prueba` | `boolean` | — | NOT NULL | `false` | CK | Si el administrador fijó un periodo de prueba para este contrato. Opcional (ampliación de CU-031/CU-032, V25). |
| 22 | `duracion_periodo_de_prueba` | `integer` | — | NULL | `—` | CK | Cuánto dura, en la unidad de unidad_periodo_de_prueba. Nulo si tiene_periodo_de_prueba es falso. |
| 23 | `unidad_periodo_de_prueba` | `character varying` | 20 | NULL | `—` | CK | DIAS_CALENDARIO o MESES, mismo vocabulario que notificaciones.hito_anticipacion.unidad (DEC-035: un mes no son 30 días). |
| 24 | `fecha_fin_periodo_de_prueba` | `date` | — | NULL | `GENERADA (STORED)` | CK | Derivada: fecha_inicio + duración/unidad. Columna generada, igual que vigencia en esta misma tabla — no se diligencia a mano, el caso de uso corregirla recalcula duración/unidad, nunca esta fecha directamente. |
| 25 | `estado_firma` | `character varying` | 20 | NULL | `—` | CK | Reflejo de la firma digital del contrato (CU-035, DEC-200): PENDIENTE, FIRMADO, RECHAZADO o CANCELADA; nulo si nunca se envió a firma. Lo mantiene ReaccionesAlEstadoDeFirma con los eventos de M15. |
| 26 | `motivo_rechazo_firma` | `character varying` | 1000 | NULL | `—` | CK | Motivo del rechazo de la firma, copiado de firma.firmante.motivo_rechazo. Solo con estado_firma = RECHAZADO. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `cargo_id` → `empleados.cargo` ON DELETE RESTRICT · `contrato_anterior_id` → `contratos.contrato` ON DELETE RESTRICT · `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Referenciada por (2):** `contratos.contrato`, `contratos.documento_contrato`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `VIGENTE` · `TERMINADO` · `TERMINADO_POR_RENOVACION` |
| `estado_firma` | `PENDIENTE` · `FIRMADO` · `RECHAZADO` · `CANCELADA` |
| `motivo_terminacion` | `VENCIMIENTO_DEL_PLAZO` · `MUTUO_ACUERDO` · `CAMBIO_DE_MODALIDAD` · `RENOVACION` · `RETIRO_DEL_EMPLEADO` · `OTRO` |
| `unidad_periodo_de_prueba` | `DIAS_CALENDARIO` · `MESES` |
| `tipo` | `TERMINO_FIJO_TIEMPO_PARCIAL` · `TERMINO_FIJO_PRESENCIAL` · `TERMINO_FIJO_INFERIOR_A_UN_ANO` · `TERMINO_INDEFINIDO_TIEMPO_PARCIAL` · `TERMINO_INDEFINIDO` · `OCASIONAL_ACCIDENTAL_TRANSITORIO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_contrato_autoref` | `CHECK (((contrato_anterior_id IS NULL) OR (contrato_anterior_id <> id)))` |
| `ck_contrato_efectiva` | `CHECK (((fecha_terminacion_efectiva IS NULL) OR (fecha_terminacion_efectiva >= fecha_inicio)))` |
| `ck_contrato_estado` | `CHECK (((estado)::text = ANY (ARRAY[('VIGENTE'::character varying)::text, ('TERMINADO'::character varying)::text, ('TERMINADO_POR_RENOVACION'::character varying)::text])))` |
| `ck_contrato_estado_firma` | `CHECK (((estado_firma IS NULL) OR ((estado_firma)::text = ANY ((ARRAY['PENDIENTE'::character varying, 'FIRMADO'::character varying, 'RECHAZADO'::character varying, 'CANCELADA'::character varying])::text[]))))` |
| `ck_contrato_fechas` | `CHECK (((fecha_terminacion IS NULL) OR (fecha_terminacion >= fecha_inicio)))` |
| `ck_contrato_fijo` | `CHECK ((((tipo)::text <> ALL (ARRAY[('TERMINO_FIJO_TIEMPO_PARCIAL'::character varying)::text, ('TERMINO_FIJO_PRESENCIAL'::character varying)::text, ('TERMINO_FIJO_INFERIOR_A_UN_ANO'::character varying)::text, ('OCASIONAL_ACCIDENTAL_TRANSITORIO'::character varying)::text])) OR tiene_vencimiento))` |
| `ck_contrato_indefinido` | `CHECK ((((tipo)::text <> ALL (ARRAY[('TERMINO_INDEFINIDO'::character varying)::text, ('TERMINO_INDEFINIDO_TIEMPO_PARCIAL'::character varying)::text])) OR (NOT tiene_vencimiento)))` |
| `ck_contrato_motivo` | `CHECK (((motivo_terminacion IS NULL) OR ((motivo_terminacion)::text = ANY (ARRAY[('VENCIMIENTO_DEL_PLAZO'::character varying)::text, ('MUTUO_ACUERDO'::character varying)::text, ('CAMBIO_DE_MODALIDAD'::character varying)::text, ('RENOVACION'::character varying)::text, ('RETIRO_DEL_EMPLEADO'::character varying)::text, ('OTRO'::character varying)::text]))))` |
| `ck_contrato_pendiente_de_firma` | `CHECK ((pendiente_de_firma = (NOT ((estado_firma)::text IS DISTINCT FROM 'PENDIENTE'::text))))` |
| `ck_contrato_periodo_prueba` | `CHECK ((tiene_periodo_de_prueba = ((duracion_periodo_de_prueba IS NOT NULL) AND (unidad_periodo_de_prueba IS NOT NULL))))` |
| `ck_contrato_periodo_prueba_cantidad` | `CHECK (((duracion_periodo_de_prueba IS NULL) OR (duracion_periodo_de_prueba > 0)))` |
| `ck_contrato_periodo_prueba_dentro_del_plazo` | `CHECK (((fecha_fin_periodo_de_prueba IS NULL) OR (fecha_terminacion IS NULL) OR (fecha_fin_periodo_de_prueba <= fecha_terminacion)))` |
| `ck_contrato_periodo_prueba_unidad` | `CHECK (((unidad_periodo_de_prueba IS NULL) OR ((unidad_periodo_de_prueba)::text = ANY ((ARRAY['DIAS_CALENDARIO'::character varying, 'MESES'::character varying])::text[]))))` |
| `ck_contrato_rechazo_firma` | `CHECK (((NOT ((estado_firma)::text IS DISTINCT FROM 'RECHAZADO'::text)) = (motivo_rechazo_firma IS NOT NULL)))` |
| `ck_contrato_terminacion` | `CHECK ((((estado)::text = 'VIGENTE'::text) = ((fecha_terminacion_efectiva IS NULL) AND (motivo_terminacion IS NULL))))` |
| `ck_contrato_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('TERMINO_FIJO_TIEMPO_PARCIAL'::character varying)::text, ('TERMINO_FIJO_PRESENCIAL'::character varying)::text, ('TERMINO_FIJO_INFERIOR_A_UN_ANO'::character varying)::text, ('TERMINO_INDEFINIDO_TIEMPO_PARCIAL'::character varying)::text, ('TERMINO_INDEFINIDO'::character varying)::text, ('OCASIONAL_ACCIDENTAL_TRANSITORIO'::character varying)::text])))` |
| `ck_contrato_vencimiento` | `CHECK ((tiene_vencimiento = (fecha_terminacion IS NOT NULL)))` |
| `ex_contrato_sin_traslape` | `EXCLUDE USING gist (periodo_laboral_id WITH =, vigencia WITH &&) WHERE (((estado)::text = 'VIGENTE'::text))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ex_contrato_sin_traslape` | `contratos.contrato USING gist (periodo_laboral_id, vigencia) WHERE ((estado)::text = 'VIGENTE'::text)` | No |
| `ix_contrato_empleado` | `contratos.contrato USING btree (empleado_id, fecha_inicio DESC)` | No |
| `ix_contrato_periodo_estado` | `contratos.contrato USING btree (periodo_laboral_id, estado)` | No |
| `ix_contrato_periodo_prueba` | `contratos.contrato USING btree (fecha_fin_periodo_de_prueba) WHERE (((estado)::text = 'VIGENTE'::text) AND tiene_periodo_de_prueba)` | No |
| `ix_contrato_vencimiento` | `contratos.contrato USING btree (fecha_terminacion) WHERE (((estado)::text = 'VIGENTE'::text) AND tiene_vencimiento)` | No |


### `contratos.documento_contrato`

Documento del contrato generado a partir de una versión de plantilla (RF-CON-04, CU-034). Regenerarlo produce una versión nueva y conserva la anterior (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `contrato_id` | `bigint` | — | NOT NULL | `—` | FK→contratos.contrato, UQ, UQ* | Contrato al que corresponde. |
| 3 | `numero` | `smallint` | — | NOT NULL | `—` | UQ, CK | Consecutivo de generación para ese contrato. |
| 4 | `version_plantilla_id` | `bigint` | — | NOT NULL | `—` | FK→contratos.version_plantilla | Versión exacta de la plantilla que lo produjo, no solo la plantilla: es lo que lo hace trazable. |
| 5 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 6 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre del archivo generado. |
| 7 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | PDF o DOCX. |
| 8 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | — | Tamaño en bytes. |
| 9 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 10 | `generado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la generación. |
| 11 | `generado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que solicitó la generación. |
| 12 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Marca el documento actual del contrato. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (contrato_id, numero)`
- **Únicas parciales (invariantes):** `uq_documento_contrato_vigente`
- **Foráneas:** `contrato_id` → `contratos.contrato` ON DELETE RESTRICT · `generado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `version_plantilla_id` → `contratos.version_plantilla` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `DOCX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_documento_contrato_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('DOCX'::character varying)::text])))` |
| `ck_documento_contrato_numero` | `CHECK ((numero >= 1))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_documento_contrato` | `contratos.documento_contrato USING btree (contrato_id, numero)` | Sí |
| `uq_documento_contrato_vigente` | `contratos.documento_contrato USING btree (contrato_id) WHERE vigente` | Sí |


### `contratos.plantilla_contrato`

Plantilla con la que se generan los documentos de contrato (RF-CON-04, CU-036). Se desactiva, nunca se elimina (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `character varying` | 160 | NOT NULL | `—` | UQ | Nombre único de la plantilla. |
| 3 | `tipo_contrato_aplicable` | `character varying` | 40 | NOT NULL | `—` | CK | Tipo del Anexo A al que aplica. Determina qué plantillas ofrece CU-034 paso 2. |
| 4 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | Desactivar la retira de la generación sin afectar los documentos ya producidos con ella. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (nombre)`
- **Referenciada por (1):** `contratos.version_plantilla`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |
| `tipo_contrato_aplicable` | `TERMINO_FIJO_TIEMPO_PARCIAL` · `TERMINO_FIJO_PRESENCIAL` · `TERMINO_FIJO_INFERIOR_A_UN_ANO` · `TERMINO_INDEFINIDO_TIEMPO_PARCIAL` · `TERMINO_INDEFINIDO` · `OCASIONAL_ACCIDENTAL_TRANSITORIO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_plantilla_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |
| `ck_plantilla_tipo` | `CHECK (((tipo_contrato_aplicable)::text = ANY (ARRAY[('TERMINO_FIJO_TIEMPO_PARCIAL'::character varying)::text, ('TERMINO_FIJO_PRESENCIAL'::character varying)::text, ('TERMINO_FIJO_INFERIOR_A_UN_ANO'::character varying)::text, ('TERMINO_INDEFINIDO_TIEMPO_PARCIAL'::character varying)::text, ('TERMINO_INDEFINIDO'::character varying)::text, ('OCASIONAL_ACCIDENTAL_TRANSITORIO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_plantilla_nombre` | `contratos.plantilla_contrato USING btree (nombre)` | Sí |


### `contratos.version_plantilla`

Versiones de una plantilla. Conservarlas es lo que hace que un contrato generado en el pasado siga siendo trazable a la plantilla exacta que lo produjo (CU-036 FA-02).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `plantilla_contrato_id` | `bigint` | — | NOT NULL | `—` | FK→contratos.plantilla_contrato, UQ, UQ* | Plantilla a la que pertenece la versión. |
| 3 | `numero` | `smallint` | — | NOT NULL | `—` | UQ, CK | Consecutivo de la versión, desde 1. |
| 4 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 5 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original del archivo de plantilla. |
| 6 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | PDF o DOCX: una plantilla de contrato no admite otros formatos. |
| 7 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | CK | Tamaño en bytes. |
| 8 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 9 | `creada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de creación de la versión. |
| 10 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Versión que se ofrece al generar documentos nuevos. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (plantilla_contrato_id, numero)`
- **Únicas parciales (invariantes):** `uq_version_plantilla_vigente`
- **Foráneas:** `plantilla_contrato_id` → `contratos.plantilla_contrato` ON DELETE RESTRICT
- **Referenciada por (2):** `contratos.campo_variable_plantilla`, `contratos.documento_contrato`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `DOCX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_version_plantilla_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('DOCX'::character varying)::text])))` |
| `ck_version_plantilla_numero` | `CHECK ((numero >= 1))` |
| `ck_version_plantilla_tamano` | `CHECK ((archivo_tamano_bytes > 0))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_version_plantilla` | `contratos.version_plantilla USING btree (plantilla_contrato_id, numero)` | Sí |
| `uq_version_plantilla_vigente` | `contratos.version_plantilla USING btree (plantilla_contrato_id) WHERE vigente` | Sí |


---

## M05 — Novedades, ausentismo y tiempos (`novedades`)

Novedad de ausentismo como entidad única —solicitud y novedad son lo mismo (DEC-032)—, soportes y saldo de vacaciones. Requisitos RF-AUS-01 a RF-AUS-13 y RF-TIE-01 a RF-TIE-04; reglas RN-10, RN-17, RN-18.

**Tablas (3):** `novedad_ausentismo`, `saldo_vacaciones`, `soporte_novedad`


### `novedades.novedad_ausentismo`

Novedad de ausentismo del Anexo E. UNA SOLA ENTIDAD con máquina de estados (DEC-032): la solicitud radicada por el empleado y la novedad registrada por el administrador son la misma fila en distinto estado. Coincide con la §9 del documento de requisitos, cumple RF-AUS-09 sin unir dos tablas y evita duplicar tipo, fechas y empleado en dos registros.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado al que corresponde, confirmado visualmente por nombre antes de guardar (CU-042). |
| 3 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral al que pertenece (criterio C7). |
| 4 | `tipo` | `character varying` | 35 | NOT NULL | `—` | CK | Tipo del Anexo E. AUSENCIA_INJUSTIFICADA es siempre de registro manual: el sistema nunca la infiere de la falta de marcación (RN-18). |
| 5 | `fecha_inicio` | `date` | — | NOT NULL | `—` | CK | Primer día cubierto. |
| 6 | `fecha_fin` | `date` | — | NOT NULL | `—` | CK | Último día cubierto (CU-040 FE-02). |
| 7 | `dias_habiles` | `numeric` | 6,1 | NULL | `—` | CK | DIGITADO por el administrador (RN-12). Nulo mientras la novedad está pendiente: al radicar, el empleado no digita días. Ninguna restricción los relaciona con el rango de fechas, porque RN-12 lo prohíbe expresamente. |
| 8 | `dias_totales` | `numeric` | 6,1 | NULL | `—` | CK | DIGITADO por el administrador. Insumo de los días perdidos y del indicador de ausentismo por causa médica del artículo 30 de la Resolución 0312 de 2019. |
| 9 | `motivo` | `character varying` | 1000 | NULL | `—` | — | Motivo u observaciones (RF-AUS-04). |
| 10 | `remunerada` | `boolean` | — | NOT NULL | `true` | — | Indicador de novedad remunerada (RF-AUS-03). |
| 11 | `codigo_enfermedad` | `bytea` | — | NULL | `—` | — | Código de la enfermedad cuando aplica (RF-AUS-03). CIFRADO a nivel de columna por ser dato de salud (criterio C10). De ahí el tipo bytea. |
| 12 | `entidad_expedidora` | `character varying` | 160 | NULL | `—` | — | Entidad que expide la incapacidad (RF-AUS-10, CU-044 paso 3). |
| 13 | `estado` | `character varying` | 25 | NOT NULL | `'APROBADA'::character varying` | CK | PENDIENTE al radicarla el empleado; APROBADA cuando el administrador la completa; RECHAZADA con motivo; CANCELADA_POR_RETIRO de forma automática (RN-14). |
| 14 | `origen` | `character varying` | 25 | NOT NULL | `'ADMINISTRADOR'::character varying` | CK | Si la registró directamente el administrador o provino de una solicitud del empleado (CU-039, CU-040). |
| 15 | `motivo_resolucion` | `character varying` | 500 | NULL | `—` | — | Motivo del rechazo, conservado y consultable (CU-041 paso 5). |
| 16 | `creada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro o de la radicación. |
| 17 | `periodo` | `daterange` | — | NULL | `GENERADA (STORED)` | — | Rango de fechas calculado por la base de datos. Sostiene el índice GiST que resuelve el listado de ausentes del día (CU-048) y la advertencia de traslape (CU-040 FE-03). No es digitable. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Referenciada por (2):** `novedades.soporte_novedad`, `sst.investigacion_evento`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `PENDIENTE` · `APROBADA` · `RECHAZADA` · `CANCELADA_POR_RETIRO` |
| `origen` | `ADMINISTRADOR` · `SOLICITUD_EMPLEADO` |
| `tipo` | `VACACIONES` · `PERMISO` · `LICENCIA_DE_MATERNIDAD` · `LICENCIA_DE_PATERNIDAD` · `LICENCIA_DE_LUTO` · `LICENCIA_DE_CALAMIDAD_DOMESTICA` · `INCAPACIDAD_DE_ORIGEN_COMUN` · `AUSENCIA_INJUSTIFICADA` · `EVENTO_CAPACITACION` · `ACCIDENTE_DE_TRABAJO` · `ENFERMEDAD_LABORAL` · `SANCION_DISCIPLINARIA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_novedad_dias` | `CHECK ((((dias_habiles IS NULL) OR (dias_habiles > (0)::numeric)) AND ((dias_totales IS NULL) OR (dias_totales > (0)::numeric))))` |
| `ck_novedad_dias_aprobada` | `CHECK ((((estado)::text <> 'APROBADA'::text) OR ((dias_habiles IS NOT NULL) AND (dias_totales IS NOT NULL))))` |
| `ck_novedad_estado` | `CHECK (((estado)::text = ANY (ARRAY[('PENDIENTE'::character varying)::text, ('APROBADA'::character varying)::text, ('RECHAZADA'::character varying)::text, ('CANCELADA_POR_RETIRO'::character varying)::text])))` |
| `ck_novedad_fechas` | `CHECK ((fecha_fin >= fecha_inicio))` |
| `ck_novedad_origen` | `CHECK (((origen)::text = ANY (ARRAY[('ADMINISTRADOR'::character varying)::text, ('SOLICITUD_EMPLEADO'::character varying)::text])))` |
| `ck_novedad_tipo` | `CHECK (((tipo)::text = ANY ((ARRAY['VACACIONES'::character varying, 'PERMISO'::character varying, 'LICENCIA_DE_MATERNIDAD'::character varying, 'LICENCIA_DE_PATERNIDAD'::character varying, 'LICENCIA_DE_LUTO'::character varying, 'LICENCIA_DE_CALAMIDAD_DOMESTICA'::character varying, 'INCAPACIDAD_DE_ORIGEN_COMUN'::character varying, 'AUSENCIA_INJUSTIFICADA'::character varying, 'EVENTO_CAPACITACION'::character varying, 'ACCIDENTE_DE_TRABAJO'::character varying, 'ENFERMEDAD_LABORAL'::character varying, 'SANCION_DISCIPLINARIA'::character varying])::text[])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_novedad_periodo_fechas` | `novedades.novedad_ausentismo USING btree (periodo_laboral_id, fecha_inicio, fecha_fin)` | No |
| `ix_novedad_rango_gist` | `novedades.novedad_ausentismo USING gist (periodo)` | No |
| `ix_novedad_tipo_fecha` | `novedades.novedad_ausentismo USING btree (tipo, fecha_inicio)` | No |


### `novedades.saldo_vacaciones`

Saldo de días de vacaciones, administrado manualmente en su totalidad (RF-AUS-13, RN-15, DEC-006). Tabla de tres columnas útiles y NINGUNA lógica: el sistema no causa, no prorratea y no descuenta. El historial de ajustes NO está aquí: lo conserva compartido.registro_auditoria con valor anterior y nuevo (CU-045 paso 2), porque duplicarlo crearía dos fuentes de verdad. Pertenece al periodo laboral: el reingreso parte de saldo cero (DEC-035, RN-13).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado titular del saldo. |
| 3 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral, UQ | Periodo laboral. Único: un saldo por periodo. |
| 4 | `dias_disponibles` | `numeric` | 6,1 | NOT NULL | `0` | CK | Días digitados por el administrador, no negativos (CU-045 FE-01). No debe interpretarse como una liquidación laboral. |
| 5 | `observacion` | `character varying` | 500 | NULL | `—` | — | Observación del último ajuste (CU-045 paso 3). |
| 6 | `actualizado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del último ajuste. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (periodo_laboral_id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_saldo_no_negativo` | `CHECK ((dias_disponibles >= (0)::numeric))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_saldo_periodo` | `novedades.saldo_vacaciones USING btree (periodo_laboral_id)` | Sí |


### `novedades.soporte_novedad`

Soporte documental de una novedad (RF-AUS-04, CU-043). Opcional al registrar y adjuntable después. Reemplazarlo conserva el anterior como versión (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `novedad_ausentismo_id` | `bigint` | — | NOT NULL | `—` | FK→novedades.novedad_ausentismo, UQ, UQ* | Novedad a la que respalda. |
| 3 | `numero` | `smallint` | — | NOT NULL | `—` | UQ, CK | Consecutivo de la versión del soporte. |
| 4 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 5 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original del soporte. |
| 6 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | PDF, JPG o PNG: la intersección entre «PDF o imagen» de RF-AUS-04 y la lista cerrada del sistema (DEC-035). |
| 7 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | — | Tamaño en bytes. |
| 8 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 9 | `fecha_carga` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. |
| 10 | `cargado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta que cargó el soporte. |
| 11 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Marca el soporte actual. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (novedad_ausentismo_id, numero)`
- **Únicas parciales (invariantes):** `uq_soporte_novedad_vigente`
- **Foráneas:** `cargado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `novedad_ausentismo_id` → `novedades.novedad_ausentismo` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_soporte_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text])))` |
| `ck_soporte_numero` | `CHECK ((numero >= 1))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_soporte_novedad` | `novedades.soporte_novedad USING btree (novedad_ausentismo_id, numero)` | Sí |
| `uq_soporte_novedad_vigente` | `novedades.soporte_novedad USING btree (novedad_ausentismo_id) WHERE vigente` | Sí |


---

## M07 — Control de asistencia (`asistencia`)

Marcaciones importadas de Hikvision, mapeo de identidad, bitácora de sincronización y eventos no resueltos. Bitácora de consulta: no hay motor de reglas (RN-17, RN-18). Requisitos RF-ASI-01 a RF-ASI-03.

**Tablas (4):** `evento_acceso_no_resuelto`, `mapeo_identidad`, `marcacion`, `sincronizacion_hikvision`


### `asistencia.evento_acceso_no_resuelto`

Eventos cuyo identificador no corresponde a ningún empleado. Se conservan en lugar de descartarse: al completarse el mapeo se incorporan sin haberse perdido (CU-057 FA-03, CU-058 paso 7). TABLA PROPIA y no marcación con empleado nulo: bastaría olvidar el filtro por nulo una vez para que un calendario mostrara marcaciones ajenas.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `identificador_dispositivo` | `character varying` | 120 | NOT NULL | `—` | — | Identificador reportado, sin correspondencia conocida. |
| 3 | `ocurrido_en` | `timestamp with time zone` | — | NOT NULL | `—` | — | Instante del evento. |
| 4 | `id_evento_externo` | `character varying` | 160 | NOT NULL | `—` | UQ | Identificador en Hikvision, único para no reprocesarlo. |
| 5 | `recibido_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de recepción en el sistema. |
| 6 | `carga_original` | `jsonb` | — | NULL | `—` | — | Copia íntegra de la respuesta de la API para ese evento, que permite reprocesar sin volver a consultar el sistema externo. |
| 7 | `estado` | `character varying` | 15 | NOT NULL | `'NO_RESUELTO'::character varying` | CK | NO_RESUELTO o INCORPORADO. |
| 8 | `marcacion_id` | `bigint` | — | NULL | `—` | FK→asistencia.marcacion, CK | Marcación creada al resolverlo. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (id_evento_externo)`
- **Foráneas:** `marcacion_id` → `asistencia.marcacion` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `NO_RESUELTO` · `INCORPORADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_evento_estado` | `CHECK (((estado)::text = ANY (ARRAY[('NO_RESUELTO'::character varying)::text, ('INCORPORADO'::character varying)::text])))` |
| `ck_evento_incorporado` | `CHECK ((((estado)::text = 'INCORPORADO'::text) = (marcacion_id IS NOT NULL)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_evento_no_resuelto` | `asistencia.evento_acceso_no_resuelto USING btree (identificador_dispositivo) WHERE ((estado)::text = 'NO_RESUELTO'::text)` | No |
| `uq_evento_no_resuelto` | `asistencia.evento_acceso_no_resuelto USING btree (id_evento_externo)` | Sí |


### `asistencia.mapeo_identidad`

Correspondencia entre el identificador del dispositivo Hikvision y el empleado (RF-ASI-03, CU-058). La cédula sigue siendo el identificador del empleado; el del dispositivo es solo una referencia externa que apunta a ella (RN-01).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `identificador_dispositivo` | `character varying` | 120 | NOT NULL | `—` | UQ* | Identificador biométrico o de tarjeta. El índice único es INV-MAP-01: la restricción que impide atribuir a un empleado las marcaciones de otro (CU-058 FE-01). |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, UQ* | Empleado al que se atribuyen las marcaciones de ese identificador. |
| 4 | `asignado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la asignación. |
| 5 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | REASIGNADO cuando el dispositivo reutilizó el identificador para otra persona. Las marcaciones ya incorporadas conservan el empleado que tenían: reasignar hacia atrás falsearía el histórico (CU-058 FA-02). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas parciales (invariantes):** `uq_mapeo_empleado_activo` · `uq_mapeo_identificador_activo`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `REASIGNADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_mapeo_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('REASIGNADO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_mapeo_empleado` | `asistencia.mapeo_identidad USING btree (empleado_id)` | No |
| `uq_mapeo_empleado_activo` | `asistencia.mapeo_identidad USING btree (empleado_id) WHERE ((estado)::text = 'ACTIVO'::text)` | Sí |
| `uq_mapeo_identificador_activo` | `asistencia.mapeo_identidad USING btree (identificador_dispositivo) WHERE ((estado)::text = 'ACTIVO'::text)` | Sí |


### `asistencia.marcacion`

Evento de entrada o salida. Dato bruto de bitácora: no implica cumplimiento de nada, no se compara contra jornada alguna y no genera alertas ni novedades (RN-17, RN-18). SIN periodo_laboral_id (criterio C7): una marcación es un hecho del dispositivo, no información del vínculo laboral. Las de origen DISPOSITIVO son inmutables (CU-054 FA-01).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado al que se atribuye, resuelto por el mapeo de identidad o por la cédula si la API la entrega. |
| 3 | `ocurrida_en` | `timestamp with time zone` | — | NOT NULL | `—` | — | Instante del evento en zona horaria absoluta. |
| 4 | `fecha_local` | `date` | — | NOT NULL | `—` | — | Fecha calendario en la zona de la empresa. Se almacena porque el calendario y el consolidado agrupan por día local, y derivarla en cada consulta impediría usar el índice. |
| 5 | `tipo` | `character varying` | 10 | NOT NULL | `—` | CK | Entrada o salida. |
| 6 | `origen` | `character varying` | 12 | NOT NULL | `—` | CK | DISPOSITIVO o MANUAL. Una marcación biométrica y una digitada tienen distinto valor probatorio; mezclarlas sin distinción haría que el registro perdiera su condición de evidencia externa (INV-MAR-02). |
| 7 | `identificador_dispositivo` | `character varying` | 120 | NULL | `—` | — | Identificador de origen, conservado para trazabilidad aunque el mapeo cambie. |
| 8 | `id_evento_externo` | `character varying` | 160 | NULL | `—` | CK, UQ* | Identificador del evento en Hikvision. Es LA CLAVE DE LA IDEMPOTENCIA (INV-MAR-04, CU-057 criterio 6). |
| 9 | `inconsistente` | `boolean` | — | NOT NULL | `false` | — | Marca los eventos con fecha futura o anterior a la vinculación del empleado. Se marcan y se almacenan; nunca se descartan (CU-057 FE-03, DEC-035). |
| 10 | `registrada_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso, CK | Cuenta que registró la marcación manual. Excepción deliberada al criterio C8: distingue el valor probatorio (INV-MAR-02). |
| 11 | `sincronizacion_id` | `bigint` | — | NULL | `—` | FK→asistencia.sincronizacion_hikvision | Ejecución que la incorporó. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas parciales (invariantes):** `uq_marcacion_evento_externo`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `registrada_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `sincronizacion_id` → `asistencia.sincronizacion_hikvision` ON DELETE RESTRICT
- **Referenciada por (1):** `asistencia.evento_acceso_no_resuelto`
- **Privilegios de `recuca_app`:** DELETE, INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `origen` | `DISPOSITIVO` · `MANUAL` |
| `tipo` | `ENTRADA` · `SALIDA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_marcacion_evento` | `CHECK ((((origen)::text = 'MANUAL'::text) OR (id_evento_externo IS NOT NULL)))` |
| `ck_marcacion_manual` | `CHECK ((((origen)::text = 'DISPOSITIVO'::text) OR (registrada_por IS NOT NULL)))` |
| `ck_marcacion_origen` | `CHECK (((origen)::text = ANY (ARRAY[('DISPOSITIVO'::character varying)::text, ('MANUAL'::character varying)::text])))` |
| `ck_marcacion_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('ENTRADA'::character varying)::text, ('SALIDA'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_marcacion_empleado_dia` | `asistencia.marcacion USING btree (empleado_id, fecha_local)` | No |
| `ix_marcacion_empleado_fecha` | `asistencia.marcacion USING btree (empleado_id, ocurrida_en)` | No |
| `uq_marcacion_evento_externo` | `asistencia.marcacion USING btree (id_evento_externo) WHERE (id_evento_externo IS NOT NULL)` | Sí |


### `asistencia.sincronizacion_hikvision`

Bitácora de cada ejecución del proceso de sincronización (CU-057 paso 8). Es ESTADO OPERATIVO, no auditoría: la bitácora es de solo inserción y no puede sostener un control de integridad que el proceso lee para operar. Las credenciales de la API NO se almacenan aquí ni en ninguna tabla: se resuelven contra el gestor de secretos (RF-USR-14, Arquitectura.md §6).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `marca_ultima_exitosa` | `timestamp with time zone` | — | NULL | `—` | — | Marca de agua desde la que se solicitaron eventos. NO avanzarla ante un fallo es lo que garantiza que no se pierdan eventos del periodo fallido (CU-057 FE-01). |
| 3 | `iniciada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de inicio de la ejecución. |
| 4 | `finalizada_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante de finalización. |
| 5 | `eventos_recibidos` | `integer` | — | NOT NULL | `0` | CK | Eventos entregados por la API. |
| 6 | `incorporados` | `integer` | — | NOT NULL | `0` | CK | Eventos almacenados como marcaciones nuevas. |
| 7 | `descartados` | `integer` | — | NOT NULL | `0` | CK | Eventos ya incorporados antes. Ejecutar dos veces el proceso no duplica marcaciones (CU-057 criterio 6). |
| 8 | `no_resueltos` | `integer` | — | NOT NULL | `0` | CK | Eventos sin empleado correspondiente, conservados en lugar de descartarse (CU-057 FA-03). |
| 9 | `resultado` | `character varying` | 10 | NULL | `—` | CK | Desenlace de la ejecución. |
| 10 | `detalle_fallo` | `character varying` | 1000 | NULL | `—` | — | Detalle del fallo. Un fallo de autenticación se notifica al administrador porque no se resuelve solo (CU-057 FE-02). |
| 11 | `disparo_manual` | `boolean` | — | NOT NULL | `false` | — | Verdadero cuando el administrador la disparó sin esperar al intervalo (CU-057 FA-01). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (1):** `asistencia.marcacion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `resultado` | `EXITOSA` · `FALLIDA` · `PARCIAL` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_sincronizacion_contadores` | `CHECK (((eventos_recibidos >= 0) AND (incorporados >= 0) AND (descartados >= 0) AND (no_resueltos >= 0)))` |
| `ck_sincronizacion_resultado` | `CHECK (((resultado IS NULL) OR ((resultado)::text = ANY (ARRAY[('EXITOSA'::character varying)::text, ('FALLIDA'::character varying)::text, ('PARCIAL'::character varying)::text]))))` |


---

## M08 — Consola de Seguridad Social — PILA (`seguridad_social`)

Planillas PILA como soporte de pagos ya realizados y su cobertura por empleado. El sistema no liquida aportes. Requisitos RF-SS-01 a RF-SS-05.

**Tablas (2):** `cobertura_planilla`, `planilla_pila`


### `seguridad_social.cobertura_planilla`

Asociación con atributos propios: empleados cubiertos por una planilla. Los SELECCIONA EL ADMINISTRADOR al cargar (DEC-034); leerlos del archivo exigiría interpretar un formato externo que ningún requisito especifica y que cambia con cada operador. Es el único contexto donde los empleados retirados aparecen de forma habitual en las vistas activas, por exigencia de RF-SS-03.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica; la asociación la lleva por tener atributos propios (criterio C3). |
| 2 | `planilla_pila_id` | `bigint` | — | NOT NULL | `—` | FK→seguridad_social.planilla_pila, UQ | Planilla que cubre al empleado. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, UQ | Empleado cubierto. |
| 4 | `periodo_laboral_id` | `bigint` | — | NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral vigente en la fecha de pago. Nulo cuando la planilla es anterior a la migración y no puede atribuirse a un periodo. |
| 5 | `fecha_retiro_empleado` | `date` | — | NULL | `—` | — | Fecha de retiro que la planilla reporta (RF-SS-04). Es un dato de la planilla, no del sistema: puede diferir de la registrada en el periodo laboral, y esa diferencia es en sí misma información útil. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (planilla_pila_id, empleado_id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT · `planilla_pila_id` → `seguridad_social.planilla_pila` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_cobertura_empleado` | `seguridad_social.cobertura_planilla USING btree (empleado_id)` | No |
| `uq_cobertura` | `seguridad_social.cobertura_planilla USING btree (planilla_pila_id, empleado_id)` | Sí |


### `seguridad_social.planilla_pila`

Soporte de pago de seguridad social (RF-SS-01). El módulo NO liquida, no calcula montos ni valida que lo pagado corresponda a lo debido: la liquidación está fuera del alcance (§4.4). SIN restricción de unicidad sobre periodo e identificador: una planilla nueva del mismo periodo NO sustituye a la anterior, porque correcciones y ajustes posteriores son casos reales (INV-PIL-01, CU-066 FA-02).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `periodo_pago_anio` | `smallint` | — | NOT NULL | `—` | CK | Año del periodo de pago. Junto con el mes forma el periodo, descompuesto en dos columnas como en el MER §11.1. |
| 3 | `periodo_pago_mes` | `smallint` | — | NOT NULL | `—` | CK | Mes del periodo de pago, de 1 a 12. |
| 4 | `identificador_planilla` | `character varying` | 60 | NOT NULL | `—` | — | Número asignado por el operador de PILA. |
| 5 | `valor` | `numeric` | 16,2 | NOT NULL | `—` | CK | Valor reportado, no negativo (CU-066 FE-02). Alimenta el total reportado del listado (RF-SS-02). |
| 6 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto de soporte en el almacenamiento (criterio C9). |
| 7 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original del soporte. |
| 8 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | Formato del soporte de pago. |
| 9 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | — | Tamaño en bytes. |
| 10 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 11 | `estado` | `character varying` | 20 | NOT NULL | `'ACTIVA'::character varying` | CK | ACTIVA o RETIRADA_DE_VISTA. Retirar recalcula el total reportado (CU-069 paso 6). |
| 12 | `motivo_retiro` | `character varying` | 500 | NULL | `—` | CK | Obligatorio al retirar: que una planilla desaparezca sin constancia dejaría un vacío imposible de explicar ante una inspección (CU-069). |
| 13 | `cargada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. Excepción deliberada al criterio C8: RF-SS-05 lo exige como funcionalidad, no como traza. |
| 14 | `cargada_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que cargó la planilla (RF-SS-05). Misma excepción a C8. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `cargada_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Referenciada por (1):** `seguridad_social.cobertura_planilla`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVA` · `RETIRADA_DE_VISTA` |
| `archivo_formato` | `PDF` · `JPG` · `PNG` · `XLSX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_planilla_anio` | `CHECK (((periodo_pago_anio >= 2000) AND (periodo_pago_anio <= 2200)))` |
| `ck_planilla_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVA'::character varying)::text, ('RETIRADA_DE_VISTA'::character varying)::text])))` |
| `ck_planilla_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text, ('XLSX'::character varying)::text])))` |
| `ck_planilla_mes` | `CHECK (((periodo_pago_mes >= 1) AND (periodo_pago_mes <= 12)))` |
| `ck_planilla_no_futuro` | `CHECK ((make_date((periodo_pago_anio)::integer, (periodo_pago_mes)::integer, 1) <= CURRENT_DATE))` |
| `ck_planilla_retiro` | `CHECK ((((estado)::text <> 'RETIRADA_DE_VISTA'::text) OR (motivo_retiro IS NOT NULL)))` |
| `ck_planilla_valor` | `CHECK ((valor >= (0)::numeric))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_planilla_identificador` | `seguridad_social.planilla_pila USING btree (identificador_planilla)` | No |
| `ix_planilla_periodo` | `seguridad_social.planilla_pila USING btree (periodo_pago_anio DESC, periodo_pago_mes DESC)` | No |


---

## M14 — Notificaciones (`notificaciones`)

Bandeja interna, configuración de anticipación, hitos y control de ejecución del proceso de vencimientos. Requisitos RF-NOT-01 a RF-NOT-07.

**Tablas (4):** `configuracion_anticipacion`, `ejecucion_vencimientos`, `hito_anticipacion`, `notificacion`


### `notificaciones.configuracion_anticipacion`

Singleton: una sola fila, garantizada por CHECK (id = 1). La anticipación es UN ÚNICO parámetro para todo el sistema y aplica por igual a documentos, contratos, exámenes médicos y capacitaciones; no se configura por tipo de objeto (RF-NOT-07).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `smallint` | — | NOT NULL | `1` | PK, CK | Clave primaria fijada a 1 por restricción CHECK, que es lo que limita la tabla a una fila. |
| 2 | `actualizada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del último cambio. El cambio aplica hacia adelante: un hito que quedó atrás no se emite retroactivamente (CU-121). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (1):** `notificaciones.hito_anticipacion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_configuracion_singleton` | `CHECK ((id = 1))` |


### `notificaciones.ejecucion_vencimientos`

Bitácora del proceso programado de detección de vencimientos. AÑADIDA respecto del MER v1.0 por exigencia de CU-030 FE-02 y CU-037 FE-02, que obligan a «conservar el punto alcanzado para no duplicar ni omitir notificaciones al reintentar». Es el equivalente de asistencia.sincronizacion_hikvision y responde al mismo criterio: es estado operativo que el proceso lee para operar, y la bitácora de auditoría es de solo inserción y no puede sostenerlo.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `entidad_tipo` | `character varying` | 25 | NOT NULL | `—` | CK | Tipo de objeto recorrido en esta ejecución del motor único de vencimientos (DEC-028). |
| 3 | `iniciada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de inicio. |
| 4 | `finalizada_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante de finalización. |
| 5 | `elementos_revisados` | `integer` | — | NOT NULL | `0` | CK | Elementos recorridos en la ejecución. |
| 6 | `avisos_emitidos` | `integer` | — | NOT NULL | `0` | CK | Avisos generados en la ejecución. |
| 7 | `resultado` | `character varying` | 10 | NULL | `—` | CK | Desenlace de la ejecución. |
| 8 | `detalle_fallo` | `character varying` | 1000 | NULL | `—` | — | Detalle del fallo, cuando lo hubo. |
| 9 | `ultimo_id_procesado` | `bigint` | — | NULL | `—` | — | Último identificador procesado, para reanudar sin duplicar ni omitir (CU-030 FE-02). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `entidad_tipo` | `DOCUMENTO` · `CONTRATO` · `EVALUACION_MEDICA` · `ACTIVIDAD` |
| `resultado` | `EXITOSA` · `FALLIDA` · `PARCIAL` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_ejecucion_contadores` | `CHECK (((elementos_revisados >= 0) AND (avisos_emitidos >= 0)))` |
| `ck_ejecucion_entidad` | `CHECK (((entidad_tipo)::text = ANY (ARRAY[('DOCUMENTO'::character varying)::text, ('CONTRATO'::character varying)::text, ('EVALUACION_MEDICA'::character varying)::text, ('ACTIVIDAD'::character varying)::text])))` |
| `ck_ejecucion_resultado` | `CHECK (((resultado IS NULL) OR ((resultado)::text = ANY (ARRAY[('EXITOSA'::character varying)::text, ('FALLIDA'::character varying)::text, ('PARCIAL'::character varying)::text]))))` |


### `notificaciones.hito_anticipacion`

Hitos de anticipación de las alertas (RF-NOT-07, CU-121). Es una TABLA y no una enumeración porque CU-121 permite al administrador agregar y eliminar hitos (corrección registrada en DEC-035). La invariante «al menos un hito» (INV-CFG-01) no es expresable como restricción de tabla y se custodia en el dominio: dejar la configuración vacía desactivaría en silencio todas las alertas de vencimiento.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `configuracion_id` | `smallint` | — | NOT NULL | `1` | FK→notificaciones.configuracion_anticipacion | Configuración a la que pertenece; siempre 1 por ser singleton. |
| 3 | `cantidad` | `smallint` | — | NOT NULL | `—` | UQ, CK | Cantidad de la anticipación, positiva (INV-CFG-02). |
| 4 | `unidad` | `character varying` | 20 | NOT NULL | `—` | UQ, CK | La unidad es necesaria porque el aviso de un mes se calcula sobre el mismo día del mes anterior y los demás en días calendario: sin distinguirlas, «un mes» y «30 días» producirían fechas distintas (RF-NOT-07, DEC-035). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (cantidad, unidad)`
- **Foráneas:** `configuracion_id` → `notificaciones.configuracion_anticipacion` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** DELETE, INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `unidad` | `DIAS_CALENDARIO` · `MESES` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_hito_cantidad` | `CHECK ((cantidad > 0))` |
| `ck_hito_unidad` | `CHECK (((unidad)::text = ANY (ARRAY[('DIAS_CALENDARIO'::character varying)::text, ('MESES'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_hito` | `notificaciones.hito_anticipacion USING btree (cantidad, unidad)` | Sí |


### `notificaciones.notificacion`

Bandeja interna del destinatario (RF-NOT-06, CU-120). Cada usuario ve exclusivamente las suyas, verificado en el servidor (RN-09). NINGÚN tipo proviene del contexto de asistencia: los registros de Hikvision no generan notificaciones (RN-18). Ninguna notificación se elimina (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `destinatario_cuenta_id` | `bigint` | — | NOT NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta destinataria. Un evento con varios destinatarios genera una fila por cada uno, para que cada quien conserve su propio estado de lectura (CU-119 FA-02). |
| 3 | `tipo` | `character varying` | 40 | NOT NULL | `—` | CK | Tipo de evento notificable de la tabla de CU-119. |
| 4 | `titulo` | `character varying` | 200 | NOT NULL | `—` | — | Título de la notificación. |
| 5 | `descripcion` | `character varying` | 1000 | NULL | `—` | — | Descripción. Su contenido no puede exponer información a la que el destinatario no tenga acceso por su rol. |
| 6 | `origen_entidad_tipo` | `character varying` | 60 | NULL | `—` | — | Tipo de la entidad de origen. Referencia polimórfica sin FK: la bandeja apunta a entidades de todos los contextos. |
| 7 | `origen_entidad_id` | `bigint` | — | NULL | `—` | — | Identificador de la entidad de origen. Si ya no está en la vista activa se muestra su estado actual, no un enlace roto (CU-120 FE-02). |
| 8 | `estado` | `character varying` | 10 | NOT NULL | `'NO_LEIDA'::character varying` | CK | NO_LEIDA o LEIDA. |
| 9 | `canal` | `character varying` | 20 | NOT NULL | `'INTERNO'::character varying` | CK | INTERNO_Y_CORREO solo en las notificaciones de seguridad al administrador: es la única excepción al canal de RF-NOT-06, y existe porque un administrador bloqueado no puede leer su bandeja (RF-USR-15). |
| 10 | `emitida_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de emisión. |
| 11 | `leida_en` | `timestamp with time zone` | — | NULL | `—` | CK | Instante de lectura, ligado al estado por CHECK. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `destinatario_cuenta_id` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `canal` | `INTERNO` · `INTERNO_Y_CORREO` |
| `estado` | `NO_LEIDA` · `LEIDA` |
| `tipo` | `CONTRATO_PROXIMO_A_VENCER` · `DOCUMENTO_PROXIMO_A_VENCER` · `SOLICITUD_AUSENTISMO_PENDIENTE` · `SOLICITUD_AUSENTISMO_RESUELTA` · `EXAMEN_MEDICO_PROXIMO` · `ACTIVIDAD_PROGRAMADA` · `SOLICITUD_HABILITACION` · `SEGURIDAD_DE_CUENTA` · `FIRMA_PENDIENTE` · `RETIRO_PROCESADO` · `PERIODO_DE_PRUEBA_POR_VENCER` · `INDUCCION_PENDIENTE` · `RESULTADO_DE_INDUCCION` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_notificacion_canal` | `CHECK (((canal)::text = ANY (ARRAY[('INTERNO'::character varying)::text, ('INTERNO_Y_CORREO'::character varying)::text])))` |
| `ck_notificacion_estado` | `CHECK (((estado)::text = ANY (ARRAY[('NO_LEIDA'::character varying)::text, ('LEIDA'::character varying)::text])))` |
| `ck_notificacion_lectura` | `CHECK ((((estado)::text = 'LEIDA'::text) = (leida_en IS NOT NULL)))` |
| `ck_notificacion_tipo` | `CHECK (((tipo)::text = ANY ((ARRAY['CONTRATO_PROXIMO_A_VENCER'::character varying, 'DOCUMENTO_PROXIMO_A_VENCER'::character varying, 'SOLICITUD_AUSENTISMO_PENDIENTE'::character varying, 'SOLICITUD_AUSENTISMO_RESUELTA'::character varying, 'EXAMEN_MEDICO_PROXIMO'::character varying, 'ACTIVIDAD_PROGRAMADA'::character varying, 'SOLICITUD_HABILITACION'::character varying, 'SEGURIDAD_DE_CUENTA'::character varying, 'FIRMA_PENDIENTE'::character varying, 'RETIRO_PROCESADO'::character varying, 'PERIODO_DE_PRUEBA_POR_VENCER'::character varying, 'INDUCCION_PENDIENTE'::character varying, 'RESULTADO_DE_INDUCCION'::character varying])::text[])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_notificacion_bandeja` | `notificaciones.notificacion USING btree (destinatario_cuenta_id, estado, emitida_en DESC)` | No |


---

## M11 — Biblioteca documental genérica (`biblioteca`)

Bibliotecas, carpetas, archivos y versiones. Mecanismo de escalabilidad documental del sistema. Requisitos RF-BIB-01 a RF-BIB-03; DEC-039.

**Tablas (4):** `archivo_biblioteca`, `biblioteca_documental`, `carpeta_biblioteca`, `version_archivo`


### `biblioteca.archivo_biblioteca`

Archivo lógico dentro de una carpeta. Es el contenedor de versiones: subir un archivo con nombre existente crea una versión nueva, nunca sobrescribe (RF-BIB-03, CU-109 FA-01).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `carpeta_biblioteca_id` | `bigint` | — | NOT NULL | `—` | FK→biblioteca.carpeta_biblioteca, UQ* | Carpeta que lo contiene. |
| 3 | `nombre` | `citext` | — | NOT NULL | `—` | UQ* | Nombre único dentro de su carpeta: es lo que hace que una carga con nombre repetido se interprete como versión y no como archivo nuevo. |
| 4 | `estado` | `character varying` | 20 | NOT NULL | `'VISIBLE'::character varying` | CK | Retirar de la vista conserva el archivo y sus versiones (CU-110 FA-01). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas parciales (invariantes):** `uq_archivo_biblioteca_nombre`
- **Foráneas:** `carpeta_biblioteca_id` → `biblioteca.carpeta_biblioteca` ON DELETE RESTRICT
- **Referenciada por (1):** `biblioteca.version_archivo`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `VISIBLE` · `RETIRADO_DE_VISTA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_archivo_biblioteca_estado` | `CHECK (((estado)::text = ANY (ARRAY[('VISIBLE'::character varying)::text, ('RETIRADO_DE_VISTA'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_archivo_biblioteca_nombre` | `biblioteca.archivo_biblioteca USING btree (carpeta_biblioteca_id, nombre) WHERE ((estado)::text = 'VISIBLE'::text)` | Sí |


### `biblioteca.biblioteca_documental`

Espacio documental genérico de solo almacenamiento (RF-BIB-01, CU-107). Principal mecanismo de escalabilidad: sin él, cada proceso documental nuevo exigiría desarrollo. ACCESO EXCLUSIVO DEL ADMINISTRADOR (DEC-039): no existe tabla de permisos ni columna de visibilidad para empleados, porque el contenido es documentación del SG-SST y no información del empleado.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `citext` | — | NOT NULL | `—` | UQ | Nombre único e insensible a mayúsculas (CU-107 FE-01). |
| 3 | `descripcion` | `character varying` | 500 | NULL | `—` | — | Propósito de la biblioteca. |
| 4 | `proceso_sst` | `character varying` | 40 | NULL | `—` | UQ, CK | Proceso de SST que esta biblioteca instancia, cuando corresponde (RF-SST-03, RF-SST-10, RF-SST-15). Único. Es una columna y no una tabla de correspondencia: resuelve en un solo campo qué biblioteca abre CU-088, CU-089 y CU-095, sin depender del nombre, que es editable. Nulo en las bibliotecas que el administrador crea libremente. |
| 5 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | Desactivar la retira del menú pero conserva su contenido (CU-107 FA-02, RN-19). |
| 6 | `carpeta_raiz_id` | `bigint` | — | NULL | `—` | FK→biblioteca.carpeta_biblioteca | Carpeta raíz de la biblioteca, creada junto con ella. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (nombre)` · `UNIQUE (proceso_sst)`
- **Foráneas:** `carpeta_raiz_id` → `biblioteca.carpeta_biblioteca` ON DELETE RESTRICT
- **Referenciada por (1):** `biblioteca.carpeta_biblioteca`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |
| `proceso_sst` | `PLAN_DE_EMERGENCIAS` · `PLAN_DE_SANEAMIENTO_HOTEL` · `PLAN_DE_SANEAMIENTO_RESTAURANTE` · `PHVA_PLANEAR` · `PHVA_HACER` · `PHVA_VERIFICAR` · `PHVA_ACTUAR` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_biblioteca_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |
| `ck_biblioteca_proceso` | `CHECK (((proceso_sst IS NULL) OR ((proceso_sst)::text = ANY (ARRAY[('PLAN_DE_EMERGENCIAS'::character varying)::text, ('PLAN_DE_SANEAMIENTO_HOTEL'::character varying)::text, ('PLAN_DE_SANEAMIENTO_RESTAURANTE'::character varying)::text, ('PHVA_PLANEAR'::character varying)::text, ('PHVA_HACER'::character varying)::text, ('PHVA_VERIFICAR'::character varying)::text, ('PHVA_ACTUAR'::character varying)::text]))))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_biblioteca_nombre` | `biblioteca.biblioteca_documental USING btree (nombre)` | Sí |
| `uq_biblioteca_proceso` | `biblioteca.biblioteca_documental USING btree (proceso_sst)` | Sí |


### `biblioteca.carpeta_biblioteca`

Estructura jerárquica de carpetas (RF-BIB-02, CU-108). La AUSENCIA DE CICLOS (INV-CAR-B-02) no es expresable como restricción de tabla: se verifica en el servicio de aplicación recorriendo la cadena de ancestros antes de mover, apoyándose en la ruta materializada.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK, CK | Clave primaria técnica. |
| 2 | `biblioteca_documental_id` | `bigint` | — | NOT NULL | `—` | FK→biblioteca.biblioteca_documental | Biblioteca a la que pertenece. |
| 3 | `carpeta_padre_id` | `bigint` | — | NULL | `—` | FK→biblioteca.carpeta_biblioteca, CK | Carpeta contenedora. Nulo en la raíz. |
| 4 | `nombre` | `citext` | — | NOT NULL | `—` | — | Nombre único DENTRO de su contenedora, no en toda la biblioteca (INV-CAR-B-01). |
| 5 | `ruta` | `character varying` | 1000 | NOT NULL | `—` | CK | Ruta materializada de identificadores desde la raíz, con el formato /1/5/9/. Dato derivado que la aplicación mantiene al mover; existe por rendimiento del listado de subárboles y para detectar ciclos sin recursión. |
| 6 | `estado` | `character varying` | 20 | NOT NULL | `'VISIBLE'::character varying` | CK | Retirar de la vista conserva la carpeta y su contenido (CU-108 FA-02, RN-19). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas parciales (invariantes):** `uq_carpeta_nombre_en_padre`
- **Foráneas:** `biblioteca_documental_id` → `biblioteca.biblioteca_documental` ON DELETE RESTRICT · `carpeta_padre_id` → `biblioteca.carpeta_biblioteca` ON DELETE RESTRICT
- **Referenciada por (3):** `biblioteca.archivo_biblioteca`, `biblioteca.biblioteca_documental`, `biblioteca.carpeta_biblioteca`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `VISIBLE` · `RETIRADO_DE_VISTA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_carpeta_autoref` | `CHECK (((carpeta_padre_id IS NULL) OR (carpeta_padre_id <> id)))` |
| `ck_carpeta_estado` | `CHECK (((estado)::text = ANY (ARRAY[('VISIBLE'::character varying)::text, ('RETIRADO_DE_VISTA'::character varying)::text])))` |
| `ck_carpeta_ruta` | `CHECK (((ruta)::text ~~ '/%'::text))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_carpeta_ruta` | `biblioteca.carpeta_biblioteca USING btree (biblioteca_documental_id, ruta varchar_pattern_ops)` | No |
| `uq_carpeta_nombre_en_padre` | `biblioteca.carpeta_biblioteca USING btree (COALESCE(carpeta_padre_id, (0)::bigint), nombre) WHERE ((estado)::text = 'VISIBLE'::text)` | Sí |


### `biblioteca.version_archivo`

Versiones de un archivo de biblioteca (RF-BIB-03, CU-110). RESTAURAR una versión antigua INSERTA UNA FILA NUEVA, no reactiva la anterior (INV-VAR-02): la secuencia de número queda completa y sin saltos, y el historial refleja que hubo una restauración.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `archivo_biblioteca_id` | `bigint` | — | NOT NULL | `—` | FK→biblioteca.archivo_biblioteca, UQ, UQ* | Archivo lógico al que pertenece. |
| 3 | `numero` | `smallint` | — | NOT NULL | `—` | UQ, CK | Consecutivo de la versión, desde 1. |
| 4 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 5 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original del archivo. |
| 6 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | Formato de la lista cerrada del sistema (DEC-030). |
| 7 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | CK | Tamaño en bytes. El límite máximo depende del hosting (DEC-038) y se aplica en la aplicación. |
| 8 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 9 | `fecha_carga` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. Excepción deliberada al criterio C8: CU-110 lo muestra al consultar versiones. |
| 10 | `cargado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta que efectuó la carga. Misma excepción a C8. |
| 11 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Marca la versión actual. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (archivo_biblioteca_id, numero)`
- **Únicas parciales (invariantes):** `uq_version_archivo_vigente`
- **Foráneas:** `archivo_biblioteca_id` → `biblioteca.archivo_biblioteca` ON DELETE RESTRICT · `cargado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` · `DOCX` · `XLSX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_version_archivo_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text, ('DOCX'::character varying)::text, ('XLSX'::character varying)::text])))` |
| `ck_version_archivo_numero` | `CHECK ((numero >= 1))` |
| `ck_version_archivo_tamano` | `CHECK ((archivo_tamano_bytes > 0))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_version_archivo` | `biblioteca.version_archivo USING btree (archivo_biblioteca_id, numero)` | Sí |
| `uq_version_archivo_vigente` | `biblioteca.version_archivo USING btree (archivo_biblioteca_id) WHERE vigente` | Sí |


---

## M15 — Firma digital (`firma`)

Solicitudes de firma, firmantes y evidencia de trazabilidad inmutable. Requisitos RF-FIR-01 a RF-FIR-03.

**Tablas (2):** `firmante`, `solicitud_firma`


### `firma.firmante`

Firmante de una solicitud, con su orden, su estado y su evidencia embebida (RF-FIR-02). LAS COLUMNAS DE EVIDENCIA NO SE ACTUALIZAN JAMÁS (INV-FIR-11): un sistema que permitiera editar la fecha o la identidad de un firmante convertiría todas sus firmas en irrelevantes, incluidas las correctas. El privilegio UPDATE se revoca al rol de aplicación. Un empleado retirado no puede ser firmante (RN-11, CU-122 FE-02).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `solicitud_firma_id` | `bigint` | — | NOT NULL | `—` | FK→firma.solicitud_firma, UQ | Solicitud a la que pertenece. |
| 3 | `cuenta_acceso_id` | `bigint` | — | NOT NULL | `—` | FK→seguridad.cuenta_acceso, UQ | Cuenta que debe firmar. Se referencia la cuenta y no el empleado porque el administrador también firma y su cuenta puede no estar asociada a un empleado. |
| 4 | `orden` | `smallint` | — | NOT NULL | `1` | UQ, CK | Posición en la secuencia, cuando la solicitud exige orden. |
| 5 | `estado` | `character varying` | 15 | NOT NULL | `'PENDIENTE'::character varying` | CK | Un documento con varios firmantes solo queda firmado cuando todos han firmado (CU-123 criterio 4). |
| 6 | `notificado_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante de la notificación. Un reenvío no genera solicitud nueva ni invalida la existente (CU-122 FA-03). |
| 7 | `evidencia_identidad` | `character varying` | 300 | NULL | `—` | — | Identidad acreditada por el proveedor. INMUTABLE. |
| 8 | `evidencia_fecha_hora` | `timestamp with time zone` | — | NULL | `—` | CK | Fecha y hora de la firma reportadas por el proveedor. INMUTABLE. Ligada al estado por CHECK (INV-FTE-01). |
| 9 | `evidencia_datos_proveedor` | `jsonb` | — | NULL | `—` | — | Datos adicionales de trazabilidad en el formato del proveedor. Se conservan en JSONB porque su estructura depende del proveedor, aún sin confirmar (RF-FIR-03). INMUTABLE. |
| 10 | `evidencia_huella_documento` | `character` | 64 | NULL | `—` | — | Huella SHA-256 del documento firmado, que permite verificar que no fue alterado después. INMUTABLE. |
| 11 | `motivo_rechazo` | `character varying` | 1000 | NULL | `—` | CK | Motivo del rechazo, obligatorio por CHECK (INV-FTE-02). El rechazo conserva su motivo y no elimina la solicitud (CU-123 FA-01). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (solicitud_firma_id, cuenta_acceso_id)` · `UNIQUE (solicitud_firma_id, orden)`
- **Foráneas:** `cuenta_acceso_id` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `solicitud_firma_id` → `firma.solicitud_firma` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `PENDIENTE` · `FIRMADO` · `RECHAZADO` · `CANCELADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_firmante_estado` | `CHECK (((estado)::text = ANY (ARRAY[('PENDIENTE'::character varying)::text, ('FIRMADO'::character varying)::text, ('RECHAZADO'::character varying)::text, ('CANCELADO'::character varying)::text])))` |
| `ck_firmante_firmado` | `CHECK ((((estado)::text = 'FIRMADO'::text) = (evidencia_fecha_hora IS NOT NULL)))` |
| `ck_firmante_orden` | `CHECK ((orden >= 1))` |
| `ck_firmante_rechazo` | `CHECK ((((estado)::text = 'RECHAZADO'::text) = (motivo_rechazo IS NOT NULL)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_firmante_cuenta` | `firma.firmante USING btree (cuenta_acceso_id)` | No |
| `uq_firmante_cuenta` | `firma.firmante USING btree (solicitud_firma_id, cuenta_acceso_id)` | Sí |
| `uq_firmante_orden` | `firma.firmante USING btree (solicitud_firma_id, orden)` | Sí |


### `firma.solicitud_firma`

Documento puesto en circulación para su firma (RF-FIR-01, CU-122). El proveedor se integra como adaptador detrás de un puerto: el dominio conoce el concepto de solicitud de firma y de evidencia, no a Viafirma. La referencia al documento es POLIMÓRFICA, como en la auditoría: una FK obligaría a cinco columnas nulas o a cinco tablas de solicitud.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `documento_tipo` | `character varying` | 30 | NOT NULL | `—` | CK, UQ* | Tipo del documento firmable. |
| 3 | `documento_id` | `bigint` | — | NOT NULL | `—` | UQ* | Identificador del documento dentro de su tipo. Sin clave foránea por ser polimórfico. |
| 4 | `estado` | `character varying` | 25 | NOT NULL | `'PENDIENTE_DE_FIRMA'::character varying` | CK | CANCELADA_POR_RETIRO es automático y NO bloquea el retiro: las firmas pendientes se cancelan como cualquier otro proceso en curso (RN-14, DEC-009). |
| 5 | `orden_secuencial` | `boolean` | — | NOT NULL | `false` | — | Si los firmantes deben firmar en secuencia. Cuando es verdadero, cada firmante se habilita solo al firmar el anterior (CU-123 FA-03). |
| 6 | `enviada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del envío al proveedor. |
| 7 | `enviada_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que envió el documento a firma. |
| 8 | `referencia_proveedor` | `character varying` | 200 | NULL | `—` | — | Identificador en el sistema del proveedor. Es lo que permite verificar el estado antes de dar una firma por fallida, y así no solicitar dos veces una ya aplicada (INV-FIR-06, CU-123 FE-03). |
| 9 | `detalle_fallo` | `character varying` | 1000 | NULL | `—` | — | Detalle del fallo de comunicación. Un fallo no deja el documento marcado como pendiente: un documento en circulación que el proveedor nunca recibió dejaría al administrador esperando una firma que nadie va a solicitar (CU-122 FE-03). |
| 10 | `nombre_documento` | `character varying` | 150 | NULL | `—` | — | Etiqueta legible para pantalla (p. ej. "Carta de recomendación"); libre, no referencia ningún catálogo. |
| 11 | `archivo_ruta` | `character varying` | 500 | NULL | `—` | — | Referencia de AlmacenDeArchivos (DEC-042, DEC-155): la copia propia de Recuca del documento enviado a firmar, independiente de lo que OpenSign conserve. |
| 12 | `archivo_nombre_original` | `character varying` | 255 | NULL | `—` | — | Nombre original del archivo enviado a firmar. |
| 13 | `archivo_formato` | `character varying` | 10 | NULL | `—` | — | Formato de la lista cerrada del sistema (DEC-030). |
| 14 | `archivo_tamano_bytes` | `bigint` | — | NULL | `—` | — | Tamaño en bytes. El límite máximo depende del hosting (DEC-038) y se aplica en la aplicación. |
| 15 | `archivo_hash` | `character` | 64 | NULL | `—` | — | Huella SHA-256. |
| 16 | `archivo_firmado_ruta` | `character varying` | 512 | NULL | `—` | CK | Copia propia de Recuca del PDF ya firmado, tal como lo entregó el proveedor (DEC-206). Nula hasta que el sondeo la guarda; solo con estado FIRMADO. |
| 17 | `archivo_firmado_nombre_original` | `character varying` | 255 | NULL | `—` | CK | Nombre con que se descarga la copia firmada: el del original con el sufijo -firmado (DEC-206). |
| 18 | `archivo_firmado_formato` | `character varying` | 6 | NULL | `—` | CK | Siempre PDF: es el formato en que el proveedor entrega el documento firmado (DEC-206). |
| 19 | `archivo_firmado_tamano_bytes` | `bigint` | — | NULL | `—` | CK | Tamaño de la copia firmada, en bytes (DEC-206). |
| 20 | `archivo_firmado_hash` | `character` | 64 | NULL | `—` | CK | SHA-256 de la copia firmada, calculado por Recuca al guardarla (DEC-206). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas parciales (invariantes):** `uq_solicitud_firma_vigente`
- **Foráneas:** `enviada_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Referenciada por (1):** `firma.firmante`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `PENDIENTE_DE_FIRMA` · `FIRMADO` · `RECHAZADO` · `CANCELADA_POR_RETIRO` · `FALLIDA` |
| `documento_tipo` | `CONTRATO` · `DOCUMENTO_EMPLEADO` · `ACTA_REUNION` · `SANCION_COMUNICADO` · `COMUNICADO_MEDICO` · `AD_HOC` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_solicitud_archivo_firmado_completo` | `CHECK ((((archivo_firmado_ruta IS NULL) = (archivo_firmado_nombre_original IS NULL)) AND ((archivo_firmado_ruta IS NULL) = (archivo_firmado_formato IS NULL)) AND ((archivo_firmado_ruta IS NULL) = (archivo_firmado_tamano_bytes IS NULL)) AND ((archivo_firmado_ruta IS NULL) = (archivo_firmado_hash IS NULL))))` |
| `ck_solicitud_archivo_firmado_formato` | `CHECK (((archivo_firmado_formato IS NULL) OR ((archivo_firmado_formato)::text = 'PDF'::text)))` |
| `ck_solicitud_archivo_firmado_hash` | `CHECK (((archivo_firmado_hash IS NULL) OR (archivo_firmado_hash ~ '^[0-9a-f]{64}$'::text)))` |
| `ck_solicitud_archivo_firmado_solo_firmada` | `CHECK (((archivo_firmado_ruta IS NULL) OR ((estado)::text = 'FIRMADO'::text)))` |
| `ck_solicitud_archivo_firmado_tamano` | `CHECK (((archivo_firmado_tamano_bytes IS NULL) OR (archivo_firmado_tamano_bytes > 0)))` |
| `ck_solicitud_firma_estado` | `CHECK (((estado)::text = ANY (ARRAY[('PENDIENTE_DE_FIRMA'::character varying)::text, ('FIRMADO'::character varying)::text, ('RECHAZADO'::character varying)::text, ('CANCELADA_POR_RETIRO'::character varying)::text, ('FALLIDA'::character varying)::text])))` |
| `ck_solicitud_firma_tipo` | `CHECK (((documento_tipo)::text = ANY ((ARRAY['CONTRATO'::character varying, 'DOCUMENTO_EMPLEADO'::character varying, 'ACTA_REUNION'::character varying, 'SANCION_COMUNICADO'::character varying, 'COMUNICADO_MEDICO'::character varying, 'AD_HOC'::character varying])::text[])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_solicitud_firma_vigente` | `firma.solicitud_firma USING btree (documento_tipo, documento_id) WHERE ((estado)::text = 'PENDIENTE_DE_FIRMA'::text)` | Sí |


---

## M09 — Capacitaciones y actividades (`capacitaciones`)

Actividades, sesiones, control de asistencia por QR, cuestionarios, capacitaciones externas e inducción. Requisitos RF-CAP-01 a RF-CAP-11.

**Tablas (19):** `actividad`, `actividad_area`, `actividad_cargo`, `asistencia_actividad`, `aviso_induccion`, `capacitacion_externa`, `codigo_qr_anterior`, `convocatoria_sesion`, `cuestionario`, `destinatario_actividad`, `evidencia_sesion`, `induccion`, `opcion_pregunta`, `participante_capacitacion_externa`, `pregunta_quiz`, `respuesta_induccion`, `respuesta_quiz`, `resultado_induccion`, `sesion_actividad`


### `capacitaciones.actividad`

Actividad o capacitación de un plan anual (RF-CAP-01). Los dos planes comparten toda la funcionalidad y se distinguen por tipo_plan: el Plan de Trabajo Anual del SG-SST no requiere mecanismo propio, es este mismo con tipo SST (RF-SST-02).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `character varying` | 200 | NOT NULL | `—` | — | Nombre de la actividad. |
| 3 | `descripcion` | `character varying` | 1000 | NULL | `—` | — | Tema de la actividad, insumo del cronograma del Formato de Actividades SST (Anexo F). |
| 4 | `tipo_plan` | `character varying` | 20 | NOT NULL | `—` | CK | SST o Talento Humano. Los calendarios y los porcentajes de ejecución son independientes por plan (RF-CAP-02, RF-CAP-03). |
| 5 | `anio` | `smallint` | — | NOT NULL | `—` | CK | Año del plan. |
| 6 | `publico_tipo` | `character varying` | 25 | NOT NULL | `—` | CK | Criterio de resolución de destinatarios. Se resuelve tomando solo empleados activos (RN-11, CU-071 paso 6). POR_AREA se resuelve contra el área del cargo, en coherencia con RN-21. |
| 7 | `estado` | `character varying` | 25 | NOT NULL | `'PROGRAMADA'::character varying` | CK | VENCIDA_SIN_EJECUTAR identifica por separado las actividades que el periodo dejó atrás (CU-083 criterio 4). |
| 8 | `ventana_hora_inicio` | `time without time zone` | — | NULL | `—` | CK | Hora de apertura de la ventana de validez del QR, común a las sesiones (CU-071 paso 3, RF-CAP-10). Al fijar la fecha de una sesión se convierte en sesion_actividad.ventana_inicio. |
| 9 | `ventana_hora_fin` | `time without time zone` | — | NULL | `—` | CK | Hora de cierre de la ventana. CU-071 FE-02: no puede terminar antes de comenzar. |
| 10 | `creada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de programación de la actividad. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (5):** `capacitaciones.actividad_area`, `capacitaciones.actividad_cargo`, `capacitaciones.cuestionario`, `capacitaciones.destinatario_actividad`, `capacitaciones.sesion_actividad`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `PROGRAMADA` · `EJECUTADA` · `VENCIDA_SIN_EJECUTAR` |
| `tipo_plan` | `SST` · `TALENTO_HUMANO` |
| `publico_tipo` | `TODOS` · `POR_CARGO` · `POR_AREA` · `EMPLEADOS_ESPECIFICOS` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_actividad_anio` | `CHECK (((anio >= 2000) AND (anio <= 2200)))` |
| `ck_actividad_estado` | `CHECK (((estado)::text = ANY (ARRAY[('PROGRAMADA'::character varying)::text, ('EJECUTADA'::character varying)::text, ('VENCIDA_SIN_EJECUTAR'::character varying)::text])))` |
| `ck_actividad_plan` | `CHECK (((tipo_plan)::text = ANY (ARRAY[('SST'::character varying)::text, ('TALENTO_HUMANO'::character varying)::text])))` |
| `ck_actividad_publico` | `CHECK (((publico_tipo)::text = ANY (ARRAY[('TODOS'::character varying)::text, ('POR_CARGO'::character varying)::text, ('POR_AREA'::character varying)::text, ('EMPLEADOS_ESPECIFICOS'::character varying)::text])))` |
| `ck_actividad_ventana_horaria` | `CHECK ((((ventana_hora_inicio IS NULL) = (ventana_hora_fin IS NULL)) AND ((ventana_hora_fin IS NULL) OR (ventana_hora_fin > ventana_hora_inicio))))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_actividad_plan_anio` | `capacitaciones.actividad USING btree (tipo_plan, anio)` | No |


### `capacitaciones.actividad_area`

Áreas que definen el público objetivo cuando este es POR_AREA (CU-071 paso 4). El área se compara contra empleados.cargo.area_dependencia del cargo actual del empleado (RN-21).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.actividad, PK | Actividad cuyo público se define. |
| 2 | `area` | `character varying` | 120 | NOT NULL | `—` | PK | Área convocada, tal como figura en el catálogo de cargos. |

**Claves**

- **Primaria:** `PRIMARY KEY (actividad_id, area)`
- **Foráneas:** `actividad_id` → `capacitaciones.actividad` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `capacitaciones.actividad_cargo`

Asociación N—N: cargos que definen el público objetivo cuando este es por cargo (CU-071 FA-03).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.actividad, PK | Actividad cuyo público se define. |
| 2 | `cargo_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.cargo, PK | Cargo convocado. |

**Claves**

- **Primaria:** `PRIMARY KEY (actividad_id, cargo_id)`
- **Foráneas:** `actividad_id` → `capacitaciones.actividad` ON DELETE RESTRICT · `cargo_id` → `empleados.cargo` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `capacitaciones.asistencia_actividad`

Asistencia de un empleado a una sesión, con el resultado del quiz embebido. La identidad la aporta la sesión autenticada, no datos digitados: sin autenticación bastaría reenviar el correo para que un tercero confirmara por otro (RF-CAP-05, DEC-013). Las tres columnas de resultado son NULAS mientras el quiz no se responda: ABANDONAR EL QUIZ NO BORRA LA ASISTENCIA (INV-ASI-A-06).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `sesion_actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.sesion_actividad, UQ | Sesión a la que se asistió. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, UQ | Empleado asistente. |
| 4 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral al que pertenece (criterio C7). |
| 5 | `registrada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Fecha y hora del escaneo o del registro manual. |
| 6 | `origen` | `character varying` | 25 | NOT NULL | `—` | CK | Confirmada por QR o registrada manualmente. Tienen distinto valor probatorio y mostrarlas sin distinción haría imposible sustentar la evidencia ante una auditoría (INV-ASI-A-01, CU-078). |
| 7 | `adicional_al_publico` | `boolean` | — | NOT NULL | `false` | — | Verdadero cuando el asistente no estaba convocado. Se registra en lugar de rechazarse: quien asiste es un asistente (CU-075 FA-01). |
| 8 | `registrada_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso, CK | Cuenta administradora del registro manual. Excepción deliberada al criterio C8. |
| 9 | `motivo_registro_manual` | `character varying` | 500 | NULL | `—` | — | Motivo opcional del registro manual (CU-079 paso 3). |
| 10 | `cuestionario_id` | `bigint` | — | NULL | `—` | FK→capacitaciones.cuestionario | Versión del cuestionario respondida, que hace interpretable el puntaje. |
| 11 | `puntaje` | `numeric` | 5,2 | NULL | `—` | CK | Puntaje obtenido, sobre cien. Nulo mientras el quiz no se responda. |
| 12 | `aprueba_minimo` | `boolean` | — | NULL | `—` | — | Resultado frente al mínimo. Nulo si el cuestionario no define mínimo: sin meta no hay contra qué comparar. |
| 13 | `respondido_en` | `timestamp with time zone` | — | NULL | `—` | CK | Instante en que se completó el cuestionario. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (sesion_actividad_id, empleado_id)`
- **Foráneas:** `cuestionario_id` → `capacitaciones.cuestionario` ON DELETE RESTRICT · `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT · `registrada_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `sesion_actividad_id` → `capacitaciones.sesion_actividad` ON DELETE RESTRICT
- **Referenciada por (1):** `capacitaciones.respuesta_quiz`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `origen` | `CONFIRMADO_POR_QR` · `REGISTRADO_MANUALMENTE` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_asistencia_manual` | `CHECK ((((origen)::text = 'CONFIRMADO_POR_QR'::text) OR (registrada_por IS NOT NULL)))` |
| `ck_asistencia_origen` | `CHECK (((origen)::text = ANY (ARRAY[('CONFIRMADO_POR_QR'::character varying)::text, ('REGISTRADO_MANUALMENTE'::character varying)::text])))` |
| `ck_asistencia_puntaje` | `CHECK (((puntaje IS NULL) OR ((puntaje >= (0)::numeric) AND (puntaje <= (100)::numeric))))` |
| `ck_asistencia_quiz` | `CHECK (((respondido_en IS NULL) = (puntaje IS NULL)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_asistencia_empleado` | `capacitaciones.asistencia_actividad USING btree (empleado_id)` | No |
| `ix_asistencia_sesion` | `capacitaciones.asistencia_actividad USING btree (sesion_actividad_id)` | No |
| `uq_asistencia_sesion_empleado` | `capacitaciones.asistencia_actividad USING btree (sesion_actividad_id, empleado_id)` | Sí |


### `capacitaciones.aviso_induccion`

Qué periodos laborales ya recibieron el aviso de inducción pendiente. Por periodo y no por empleado: quien reingresa recibe el aviso de nuevo (CU-082 FA-01, RN-13).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `induccion_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.induccion, PK | Inducción avisada. |
| 2 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral, PK | Periodo laboral del empleado avisado. |
| 3 | `avisado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del aviso. |

**Claves**

- **Primaria:** `PRIMARY KEY (induccion_id, periodo_laboral_id)`
- **Foráneas:** `induccion_id` → `capacitaciones.induccion` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT


### `capacitaciones.capacitacion_externa`

Capacitación dictada y certificada por un tercero, por ejemplo la ARL (RF-CAP-08). UN CERTIFICADO VENCIBLE PRODUCE ADEMÁS UNA FILA en documental.documento_empleado, para entrar al control de vencimientos (CU-081 FA-02): son dos filas en dos tablas, no una, porque la capacitación es un hecho y el certificado es un documento con vigencia.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `character varying` | 200 | NOT NULL | `—` | — | Nombre de la capacitación externa. |
| 3 | `entidad_certificadora` | `character varying` | 200 | NOT NULL | `—` | — | Entidad que la dictó y certificó. |
| 4 | `fecha` | `date` | — | NOT NULL | `—` | — | Fecha de realización. |
| 5 | `archivo_ruta` | `character varying` | 512 | NULL | `—` | — | Certificado general de la capacitación, cuando es colectivo. Nulo si cada participante tiene el suyo (CU-081 FA-01). |
| 6 | `archivo_nombre_original` | `character varying` | 255 | NULL | `—` | — | Nombre original del certificado general. |
| 7 | `archivo_formato` | `character varying` | 6 | NULL | `—` | CK | Formato del certificado general. |
| 8 | `archivo_tamano_bytes` | `bigint` | — | NULL | `—` | — | Tamaño en bytes del certificado general. |
| 9 | `archivo_hash` | `character` | 64 | NULL | `—` | — | Huella SHA-256 del certificado general. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (1):** `capacitaciones.participante_capacitacion_externa`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_capacitacion_externa_formato` | `CHECK (((archivo_formato IS NULL) OR ((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text]))))` |


### `capacitaciones.codigo_qr_anterior`

Códigos QR que una regeneración invalidó (CU-073 FA-01). Permiten responder «este código ya no es válido, pida el vigente» (CU-075 FE-02) en vez de «no existe». Las asistencias registradas con ellos se conservan.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `codigo` | `character varying` | 64 | NOT NULL | `—` | PK | Código invalidado. |
| 2 | `sesion_actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.sesion_actividad | Sesión a la que pertenecía. |
| 3 | `invalidado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la regeneración. |
| 4 | `invalidado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que regeneró. |

**Claves**

- **Primaria:** `PRIMARY KEY (codigo)`
- **Foráneas:** `invalidado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `sesion_actividad_id` → `capacitaciones.sesion_actividad` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT


### `capacitaciones.convocatoria_sesion`

Cada envío de la convocatoria de una sesión a un empleado (CU-074): la notificación interna (CU-119) y el correo con el QR, cada uno con su resultado. Las filas CONVOCATORIA son la lista de convocados de la sesión, resuelta en el momento de convocar (CU-071 FA-03); REENVIO (FA-01) y RECORDATORIO no generan un QR nuevo.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `sesion_actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.sesion_actividad | Sesión convocada. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado destinatario. |
| 4 | `tipo` | `character varying` | 15 | NOT NULL | `—` | CK | CONVOCATORIA (manual o el día anterior), REENVIO a un destinatario (FA-01) o RECORDATORIO del mismo día a quien no ha confirmado (DEC-205). |
| 5 | `notificacion` | `character varying` | 15 | NOT NULL | `—` | CK | Resultado de la notificación interna: SIN_CUENTA si el empleado no tiene cuenta habilitada. |
| 6 | `correo` | `character varying` | 15 | NOT NULL | `—` | CK | Resultado del correo: NO_CONFIGURADO si el sistema no tiene servidor SMTP (CU-074 FE-02). |
| 7 | `detalle` | `character varying` | 500 | NULL | `—` | — | Motivo del fallo, cuando lo hubo. |
| 8 | `enviada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del envío. |
| 9 | `enviada_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que convocó; nula cuando lo hizo la tarea programada. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `enviada_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `sesion_actividad_id` → `capacitaciones.sesion_actividad` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `correo` | `ENVIADO` · `FALLIDO` · `NO_CONFIGURADO` |
| `notificacion` | `GENERADA` · `SIN_CUENTA` · `FALLIDA` |
| `tipo` | `CONVOCATORIA` · `REENVIO` · `RECORDATORIO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_convocatoria_correo` | `CHECK (((correo)::text = ANY ((ARRAY['ENVIADO'::character varying, 'FALLIDO'::character varying, 'NO_CONFIGURADO'::character varying])::text[])))` |
| `ck_convocatoria_notificacion` | `CHECK (((notificacion)::text = ANY ((ARRAY['GENERADA'::character varying, 'SIN_CUENTA'::character varying, 'FALLIDA'::character varying])::text[])))` |
| `ck_convocatoria_tipo` | `CHECK (((tipo)::text = ANY ((ARRAY['CONVOCATORIA'::character varying, 'REENVIO'::character varying, 'RECORDATORIO'::character varying])::text[])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_convocatoria_empleado` | `capacitaciones.convocatoria_sesion USING btree (empleado_id)` | No |
| `ix_convocatoria_sesion_empleado` | `capacitaciones.convocatoria_sesion USING btree (sesion_actividad_id, empleado_id)` | No |


### `capacitaciones.cuestionario`

Cuestionario opcional de una actividad (RF-CAP-06). numero_version ES LO QUE HACE INTERPRETABLE UN RESULTADO ANTIGUO (INV-CUE-04): sin ella, un puntaje de 7 sobre 10 no diría nada, porque no se sabría sobre qué preguntas se obtuvo.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `actividad_id` | `bigint` | — | NULL | `—` | FK→capacitaciones.actividad, UQ, CK, UQ* | Actividad a la que pertenece; nula si es el examen de una inducción. |
| 3 | `numero_version` | `smallint` | — | NOT NULL | `1` | UQ, CK | Versión del cuestionario. Modificar uno ya respondido crea una versión nueva y conserva la anterior. |
| 4 | `puntaje_minimo` | `numeric` | 5,2 | NULL | `—` | CK | Puntaje mínimo de aprobación, opcional. Un resultado por debajo se registra tal cual y no invalida la asistencia: qué hacer ante él es decisión del administrador, no del sistema (CU-077 FA-02). |
| 5 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Versión que se presenta a quienes aún no han respondido. |
| 6 | `creado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de creación de la versión. |
| 7 | `induccion_id` | `bigint` | — | NULL | `—` | FK→capacitaciones.induccion, UQ, CK, UQ* | Inducción cuyo examen es este cuestionario (CU-082, DEC-205). Exactamente uno de actividad_id e induccion_id. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (actividad_id, numero_version)` · `UNIQUE (induccion_id, numero_version)`
- **Únicas parciales (invariantes):** `uq_cuestionario_vigente` · `uq_cuestionario_vigente_induccion`
- **Foráneas:** `actividad_id` → `capacitaciones.actividad` ON DELETE RESTRICT · `induccion_id` → `capacitaciones.induccion` ON DELETE RESTRICT
- **Referenciada por (3):** `capacitaciones.asistencia_actividad`, `capacitaciones.pregunta_quiz`, `capacitaciones.resultado_induccion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_cuestionario_duenno` | `CHECK (((actividad_id IS NULL) <> (induccion_id IS NULL)))` |
| `ck_cuestionario_numero` | `CHECK ((numero_version >= 1))` |
| `ck_cuestionario_puntaje` | `CHECK (((puntaje_minimo IS NULL) OR ((puntaje_minimo >= (0)::numeric) AND (puntaje_minimo <= (100)::numeric))))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_cuestionario_version` | `capacitaciones.cuestionario USING btree (actividad_id, numero_version)` | Sí |
| `uq_cuestionario_version_induccion` | `capacitaciones.cuestionario USING btree (induccion_id, numero_version)` | Sí |
| `uq_cuestionario_vigente` | `capacitaciones.cuestionario USING btree (actividad_id) WHERE vigente` | Sí |
| `uq_cuestionario_vigente_induccion` | `capacitaciones.cuestionario USING btree (induccion_id) WHERE vigente` | Sí |


### `capacitaciones.destinatario_actividad`

Asociación N—N: destinatarios resueltos al programar la actividad (CU-071 paso 6). Se materializan para que el listado de convocados que no asistieron (CU-078 paso 3) siga siendo correcto aunque el cargo de un empleado cambie después.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.actividad, PK | Actividad a la que se convoca. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, PK | Empleado convocado. |

**Claves**

- **Primaria:** `PRIMARY KEY (actividad_id, empleado_id)`
- **Foráneas:** `actividad_id` → `capacitaciones.actividad` ON DELETE RESTRICT · `empleado_id` → `empleados.empleado` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `capacitaciones.evidencia_sesion`

Evidencias fotográficas de la ejecución (RF-CAP-07). Retirarlas de la vista las conserva (CU-080 FA-02, RN-19). Toda este contexto produce la evidencia que se revisa en una auditoría del SG-SST, y por eso ninguna se elimina.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `sesion_actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.sesion_actividad | Sesión documentada. |
| 3 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 4 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original del archivo. |
| 5 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | Formato de la evidencia. |
| 6 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | — | Tamaño en bytes. |
| 7 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 8 | `descripcion` | `character varying` | 500 | NULL | `—` | — | Descripción de la evidencia. |
| 9 | `estado` | `character varying` | 20 | NOT NULL | `'VISIBLE'::character varying` | CK | Eliminación lógica de la evidencia. |
| 10 | `cargada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `sesion_actividad_id` → `capacitaciones.sesion_actividad` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `VISIBLE` · `RETIRADO_DE_VISTA` |
| `archivo_formato` | `PDF` · `JPG` · `PNG` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_evidencia_sesion_estado` | `CHECK (((estado)::text = ANY (ARRAY[('VISIBLE'::character varying)::text, ('RETIRADO_DE_VISTA'::character varying)::text])))` |
| `ck_evidencia_sesion_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text])))` |


### `capacitaciones.induccion`

Inducción con contenido en video y examen (RF-CAP-09, RF-SST-21). AGREGADO PROPIO y no actividad de capacitación (DEC-040): no tiene código QR, ni sesiones mensuales, ni ventana de validez, y modelarla como actividad dejaría en nulo la mitad de sus atributos. El video y el examen se elaboran en herramientas aparte: el sistema aporta el vínculo y el registro, no la autoría.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `character varying` | 200 | NOT NULL | `—` | — | Nombre de la inducción. |
| 3 | `url_contenido` | `character varying` | 500 | NULL | `—` | — | Enlace al contenido en video y al material asociado, elaborados fuera del sistema. |
| 4 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | Permite retirar una inducción sin borrar los resultados registrados. |
| 5 | `creada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de creación. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (3):** `capacitaciones.aviso_induccion`, `capacitaciones.cuestionario`, `capacitaciones.resultado_induccion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_induccion_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |


### `capacitaciones.opcion_pregunta`

Opciones de respuesta con la marca de cuál es correcta. Sin la respuesta correcta señalada el resultado no puede calificarse (CU-076 FE-01).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `pregunta_quiz_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.pregunta_quiz, UQ, UQ* | Pregunta a la que pertenece. |
| 3 | `texto` | `character varying` | 500 | NOT NULL | `—` | — | Texto de la opción. |
| 4 | `es_correcta` | `boolean` | — | NOT NULL | `false` | — | Verdadero en la única opción correcta de la pregunta. |
| 5 | `orden` | `smallint` | — | NOT NULL | `0` | UQ | Orden de presentación. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (pregunta_quiz_id, orden)`
- **Únicas parciales (invariantes):** `uq_opcion_una_correcta`
- **Foráneas:** `pregunta_quiz_id` → `capacitaciones.pregunta_quiz` ON DELETE RESTRICT
- **Referenciada por (2):** `capacitaciones.respuesta_induccion`, `capacitaciones.respuesta_quiz`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_opcion_orden` | `capacitaciones.opcion_pregunta USING btree (pregunta_quiz_id, orden)` | Sí |
| `uq_opcion_una_correcta` | `capacitaciones.opcion_pregunta USING btree (pregunta_quiz_id) WHERE es_correcta` | Sí |


### `capacitaciones.participante_capacitacion_externa`

Participantes de una capacitación externa, con su certificado individual cuando lo hay (CU-081 FA-01). No se admite registrar una capacitación externa sin al menos un participante (CU-081 FE-01), regla de cardinalidad verificada en el dominio.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `capacitacion_externa_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.capacitacion_externa, UQ | Capacitación externa. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, UQ | Empleado participante. |
| 4 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral al que pertenece (criterio C7). |
| 5 | `archivo_ruta` | `character varying` | 512 | NULL | `—` | — | Certificado individual del participante. |
| 6 | `archivo_nombre_original` | `character varying` | 255 | NULL | `—` | — | Nombre original del certificado individual. |
| 7 | `archivo_formato` | `character varying` | 6 | NULL | `—` | CK | Formato del certificado individual. |
| 8 | `archivo_tamano_bytes` | `bigint` | — | NULL | `—` | — | Tamaño en bytes. |
| 9 | `archivo_hash` | `character` | 64 | NULL | `—` | — | Huella SHA-256. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (capacitacion_externa_id, empleado_id)`
- **Foráneas:** `capacitacion_externa_id` → `capacitaciones.capacitacion_externa` ON DELETE RESTRICT · `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_participante_formato` | `CHECK (((archivo_formato IS NULL) OR ((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text]))))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_participante_externa` | `capacitaciones.participante_capacitacion_externa USING btree (capacitacion_externa_id, empleado_id)` | Sí |


### `capacitaciones.pregunta_quiz`

Preguntas del cuestionario. La cardinalidad mínima de INV-CUE-02 —al menos dos opciones por pregunta— no es expresable como restricción de tabla y se verifica en el dominio; la unicidad de la opción correcta sí lo es.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `cuestionario_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.cuestionario, UQ | Cuestionario al que pertenece. |
| 3 | `enunciado` | `character varying` | 1000 | NOT NULL | `—` | — | Texto de la pregunta. |
| 4 | `orden` | `smallint` | — | NOT NULL | `0` | UQ | Orden de presentación. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (cuestionario_id, orden)`
- **Foráneas:** `cuestionario_id` → `capacitaciones.cuestionario` ON DELETE RESTRICT
- **Referenciada por (3):** `capacitaciones.opcion_pregunta`, `capacitaciones.respuesta_induccion`, `capacitaciones.respuesta_quiz`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_pregunta_orden` | `capacitaciones.pregunta_quiz USING btree (cuestionario_id, orden)` | Sí |


### `capacitaciones.respuesta_induccion`

Respuestas del empleado al examen de inducción. Mismo papel que respuesta_quiz para las actividades.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `resultado_induccion_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.resultado_induccion, PK | Resultado al que pertenece la respuesta. |
| 2 | `pregunta_quiz_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.pregunta_quiz, PK | Pregunta respondida. |
| 3 | `opcion_pregunta_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.opcion_pregunta | Opción seleccionada. |

**Claves**

- **Primaria:** `PRIMARY KEY (resultado_induccion_id, pregunta_quiz_id)`
- **Foráneas:** `opcion_pregunta_id` → `capacitaciones.opcion_pregunta` ON DELETE RESTRICT · `pregunta_quiz_id` → `capacitaciones.pregunta_quiz` ON DELETE RESTRICT · `resultado_induccion_id` → `capacitaciones.resultado_induccion` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT


### `capacitaciones.respuesta_quiz`

Colección: respuestas concretas del empleado, base del detalle que el administrador consulta (CU-078 paso 4).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `asistencia_actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.asistencia_actividad, PK | Asistencia a la que pertenece la respuesta. |
| 2 | `pregunta_quiz_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.pregunta_quiz, PK | Pregunta respondida. |
| 3 | `opcion_pregunta_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.opcion_pregunta | Opción seleccionada. Si fue correcta se deduce de la opción, que es inmutable dentro de su versión de cuestionario. |

**Claves**

- **Primaria:** `PRIMARY KEY (asistencia_actividad_id, pregunta_quiz_id)`
- **Foráneas:** `asistencia_actividad_id` → `capacitaciones.asistencia_actividad` ON DELETE RESTRICT · `opcion_pregunta_id` → `capacitaciones.opcion_pregunta` ON DELETE RESTRICT · `pregunta_quiz_id` → `capacitaciones.pregunta_quiz` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `capacitaciones.resultado_induccion`

Resultado del examen de inducción (CU-082). LA UNICIDAD ES POR PERIODO LABORAL Y NO POR EMPLEADO (INV-IND-02): es lo que hace que un empleado que reingresa realice la inducción de nuevo, porque su resultado anterior pertenece al periodo archivado (RN-13).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `induccion_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.induccion, UQ | Inducción presentada. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado que la presentó. |
| 4 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral, UQ | Periodo laboral al que pertenece el resultado. |
| 5 | `presentada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de presentación del examen. |
| 6 | `puntaje` | `numeric` | 5,2 | NULL | `—` | CK | Puntaje obtenido en el examen de conocimiento. |
| 7 | `origen` | `character varying` | 20 | NOT NULL | `'EMPLEADO'::character varying` | CK | Si lo registró el propio empleado o el administrador tras una inducción presencial (CU-082 FA-02). |
| 8 | `registrado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso, CK | Cuenta administradora en el registro manual. |
| 9 | `cuestionario_id` | `bigint` | — | NULL | `—` | FK→capacitaciones.cuestionario | Versión del examen presentada, que hace interpretable el puntaje. Nula en el registro manual. |
| 10 | `aprueba_minimo` | `boolean` | — | NULL | `—` | — | Resultado frente al mínimo; nulo si el examen no define mínimo. |
| 11 | `motivo_registro_manual` | `character varying` | 500 | NULL | `—` | — | Motivo opcional del registro manual (CU-082 FA-02). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (induccion_id, periodo_laboral_id)`
- **Foráneas:** `cuestionario_id` → `capacitaciones.cuestionario` ON DELETE RESTRICT · `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `induccion_id` → `capacitaciones.induccion` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT · `registrado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Referenciada por (1):** `capacitaciones.respuesta_induccion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `origen` | `EMPLEADO` · `REGISTRO_MANUAL` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_resultado_induccion_manual` | `CHECK ((((origen)::text = 'EMPLEADO'::text) OR (registrado_por IS NOT NULL)))` |
| `ck_resultado_induccion_origen` | `CHECK (((origen)::text = ANY (ARRAY[('EMPLEADO'::character varying)::text, ('REGISTRO_MANUAL'::character varying)::text])))` |
| `ck_resultado_induccion_puntaje` | `CHECK (((puntaje IS NULL) OR ((puntaje >= (0)::numeric) AND (puntaje <= (100)::numeric))))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_resultado_induccion` | `capacitaciones.resultado_induccion USING btree (induccion_id, periodo_laboral_id)` | Sí |


### `capacitaciones.sesion_actividad`

Sesión mensual de una actividad. Una actividad recurrente genera una sesión por mes, cada una con SU PROPIO QR: un único código para todas permitiría confirmar asistencia a la sesión equivocada y haría inservible el registro (CU-073).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `actividad_id` | `bigint` | — | NOT NULL | `—` | FK→capacitaciones.actividad, UQ | Actividad a la que pertenece. |
| 3 | `mes` | `smallint` | — | NOT NULL | `—` | UQ, CK | Mes programado, de 1 a 12 (RF-CAP-01). |
| 4 | `fecha` | `date` | — | NULL | `—` | — | Fecha concreta de la sesión, cuando se conoce. |
| 5 | `ventana_inicio` | `timestamp with time zone` | — | NULL | `—` | CK | Inicio de la ventana de validez del registro por QR (RF-CAP-10). |
| 6 | `ventana_fin` | `timestamp with time zone` | — | NULL | `—` | CK | Fin de la ventana (INV-ACT-04). Fuera de ella la asistencia solo puede registrarla el administrador: la restricción de RF-CAP-10 aplica al empleado, no al administrador (CU-079 FA-02). |
| 7 | `codigo_qr` | `character varying` | 64 | NULL | `—` | UQ | Identificador único e irrepetible del enlace de confirmación. INV-SES-A-01: el QR de una sesión no sirve para otra. |
| 8 | `qr_vigente` | `boolean` | — | NOT NULL | `true` | — | Falso cuando el código fue regenerado por haberse difundido indebidamente; las asistencias ya registradas se conservan (CU-073 FA-01). |
| 9 | `estado` | `character varying` | 15 | NOT NULL | `'PROGRAMADA'::character varying` | CK | PROGRAMADA, EJECUTADA o CANCELADA. Cargar evidencias o la primera confirmación por QR la marcan como ejecutada (CU-080 paso 5, DEC-205). CANCELADA: el mes se quitó al reprogramar (CU-071 FA-02); la fila se conserva (RN-19) y no cuenta en el porcentaje de ejecución. |
| 10 | `observaciones` | `character varying` | 1000 | NULL | `—` | — | Observaciones de la ejecución (RF-CAP-07). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (actividad_id, mes)` · `UNIQUE (codigo_qr)`
- **Foráneas:** `actividad_id` → `capacitaciones.actividad` ON DELETE RESTRICT
- **Referenciada por (4):** `capacitaciones.asistencia_actividad`, `capacitaciones.codigo_qr_anterior`, `capacitaciones.convocatoria_sesion`, `capacitaciones.evidencia_sesion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `PROGRAMADA` · `EJECUTADA` · `CANCELADA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_sesion_estado` | `CHECK (((estado)::text = ANY ((ARRAY['PROGRAMADA'::character varying, 'EJECUTADA'::character varying, 'CANCELADA'::character varying])::text[])))` |
| `ck_sesion_mes` | `CHECK (((mes >= 1) AND (mes <= 12)))` |
| `ck_sesion_ventana` | `CHECK (((ventana_fin IS NULL) OR (ventana_inicio IS NULL) OR (ventana_fin >= ventana_inicio)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_sesion_actividad_mes` | `capacitaciones.sesion_actividad USING btree (actividad_id, mes)` | Sí |
| `uq_sesion_codigo_qr` | `capacitaciones.sesion_actividad USING btree (codigo_qr)` | Sí |


---

## M10 — Sistema de Gestión de SST (`sst`)

Profesiograma, evaluaciones médicas, seguimiento de salud, reuniones, investigación de eventos, indicadores, matriz de cambios y documentos controlados. Requisitos RF-SST-01 a RF-SST-23; Decreto 1072 de 2015 y Resolución 0312 de 2019.

**Tablas (21):** `accion_correctiva`, `acta_reunion`, `archivo_profesiograma`, `cambio_sgsst`, `comentario_reunion`, `destinatario_sancion`, `evaluacion_medica`, `evidencia_cambio`, `evidencia_investigacion`, `examen_requerido`, `formato_actividades_sst`, `indicador_sgsst`, `investigacion_evento`, `medicion_indicador`, `participante_reunion`, `profesiograma`, `registro_salud`, `resultado_examen`, `reunion`, `sancion_comunicado`, `seguimiento_cambio`


### `sst.accion_correctiva`

Acciones correctivas y preventivas derivadas de una investigación, con responsable y fecha, y seguimiento hasta su cierre (CU-104 paso 4 y FA-03).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `investigacion_evento_id` | `bigint` | — | NOT NULL | `—` | FK→sst.investigacion_evento | Investigación que originó la acción. |
| 3 | `tipo` | `character varying` | 12 | NOT NULL | `'CORRECTIVA'::character varying` | CK | Correctiva o preventiva. |
| 4 | `descripcion` | `character varying` | 2000 | NOT NULL | `—` | — | Descripción de la acción comprometida. |
| 5 | `responsable` | `character varying` | 200 | NULL | `—` | — | Responsable de ejecutarla. |
| 6 | `fecha_compromiso` | `date` | — | NULL | `—` | — | Fecha comprometida para su ejecución. |
| 7 | `estado` | `character varying` | 15 | NOT NULL | `'PENDIENTE'::character varying` | CK | Estado de seguimiento hasta el cierre. |
| 8 | `fecha_cierre` | `date` | — | NULL | `—` | CK | Fecha de cierre efectivo, ligada al estado por CHECK. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `investigacion_evento_id` → `sst.investigacion_evento` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `PENDIENTE` · `EN_EJECUCION` · `CERRADA` |
| `tipo` | `CORRECTIVA` · `PREVENTIVA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_accion_cierre` | `CHECK ((((estado)::text = 'CERRADA'::text) = (fecha_cierre IS NOT NULL)))` |
| `ck_accion_estado` | `CHECK (((estado)::text = ANY (ARRAY[('PENDIENTE'::character varying)::text, ('EN_EJECUCION'::character varying)::text, ('CERRADA'::character varying)::text])))` |
| `ck_accion_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('CORRECTIVA'::character varying)::text, ('PREVENTIVA'::character varying)::text])))` |


### `sst.acta_reunion`

Acta redactada por el administrador con los comentarios a la vista (CU-101). EL SISTEMA NO LA REDACTA: un acta generada automáticamente a partir de comentarios sueltos no reflejaría lo acordado y carecería de valor como constancia. Una corrección INSERTA una versión nueva (INV-REU-05).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `reunion_id` | `bigint` | — | NOT NULL | `—` | FK→sst.reunion, UQ, UQ* | Reunión documentada. |
| 3 | `numero_version` | `smallint` | — | NOT NULL | `1` | UQ, CK | Versión del acta; las anteriores se conservan. |
| 4 | `contenido` | `text` | — | NOT NULL | `—` | — | Contenido redactado del acta. |
| 5 | `compromisos` | `text` | — | NULL | `—` | — | Compromisos acordados. |
| 6 | `archivo_ruta` | `character varying` | 512 | NULL | `—` | — | Documento generado, cuando se envía a firma (CU-101 FA-01). |
| 7 | `generada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de generación de esta versión. |
| 8 | `generada_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que la redactó. |
| 9 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Marca la versión actual del acta. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (reunion_id, numero_version)`
- **Únicas parciales (invariantes):** `uq_acta_vigente`
- **Foráneas:** `generada_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT · `reunion_id` → `sst.reunion` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_acta_numero` | `CHECK ((numero_version >= 1))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_acta_version` | `sst.acta_reunion USING btree (reunion_id, numero_version)` | Sí |
| `uq_acta_vigente` | `sst.acta_reunion USING btree (reunion_id) WHERE vigente` | Sí |


### `sst.archivo_profesiograma`

Archivos del profesiograma por cargo, versionados (RF-SST-11).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `profesiograma_id` | `bigint` | — | NOT NULL | `—` | FK→sst.profesiograma, UQ, UQ* | Profesiograma al que pertenece. |
| 3 | `numero` | `smallint` | — | NOT NULL | `—` | UQ, CK | Consecutivo de la versión. |
| 4 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 5 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original del archivo. |
| 6 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | Formato del archivo del profesiograma. |
| 7 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | — | Tamaño en bytes. |
| 8 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 9 | `fecha_carga` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. |
| 10 | `vigente` | `boolean` | — | NOT NULL | `true` | — | Marca la versión actual. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (profesiograma_id, numero)`
- **Únicas parciales (invariantes):** `uq_archivo_profesiograma_vigente`
- **Foráneas:** `profesiograma_id` → `sst.profesiograma` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `DOCX` · `XLSX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_archivo_prof_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('DOCX'::character varying)::text, ('XLSX'::character varying)::text])))` |
| `ck_archivo_prof_numero` | `CHECK ((numero >= 1))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_archivo_profesiograma` | `sst.archivo_profesiograma USING btree (profesiograma_id, numero)` | Sí |
| `uq_archivo_profesiograma_vigente` | `sst.archivo_profesiograma USING btree (profesiograma_id) WHERE vigente` | Sí |


### `sst.cambio_sgsst`

Matriz de cambios del SG-SST con los siete campos del Anexo G (RF-SST-04). ENTIDAD PROPIA (DEC-040): lleva historial de seguimiento y evidencias adjuntas. La gestión del cambio es obligación expresa del Decreto 1072 de 2015.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `descripcion` | `character varying` | 2000 | NOT NULL | `—` | — | Descripción del cambio (Anexo G). |
| 3 | `motivo` | `character varying` | 2000 | NOT NULL | `—` | — | Motivo o justificación (Anexo G). |
| 4 | `fecha` | `date` | — | NOT NULL | `—` | — | Fecha del cambio (Anexo G). |
| 5 | `responsable` | `character varying` | 200 | NOT NULL | `—` | — | Responsable del cambio (Anexo G). |
| 6 | `impacto` | `character varying` | 2000 | NULL | `—` | — | Impacto generado. Un cambio sin impacto valorado se admite pero se señala: no cumple la finalidad de la gestión del cambio (CU-087 FE-01). |
| 7 | `estado_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Estado del cambio, resuelto contra el catálogo paramétrico ESTADO_CAMBIO_SGSST (DEC-040): el Anexo G exige el campo sin enumerar sus valores, y el área de SST los define en la puesta en marcha. |
| 8 | `registrado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `estado_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT
- **Referenciada por (2):** `sst.evidencia_cambio`, `sst.seguimiento_cambio`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `sst.comentario_reunion`

Comentarios de los participantes (RF-SST-20, CU-100). Se conservan tras generarse el acta (INV-REU-02) y no se eliminan (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `reunion_id` | `bigint` | — | NOT NULL | `—` | FK→sst.reunion | Reunión comentada. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Autor del comentario. |
| 4 | `texto` | `character varying` | 4000 | NOT NULL | `—` | — | Texto del comentario. |
| 5 | `registrado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `reunion_id` → `sst.reunion` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `sst.destinatario_sancion`

Destinatarios de la sanción o comunicado. Las sanciones se conservan en el histórico del empleado y no se eliminan (RN-19).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `sancion_comunicado_id` | `bigint` | — | NOT NULL | `—` | FK→sst.sancion_comunicado, UQ | Sanción o comunicado. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, UQ | Empleado destinatario. |
| 4 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral al que pertenece (criterio C7). |
| 5 | `enviado_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante del envío al correo registrado. |
| 6 | `entrega_por_otro_medio` | `boolean` | — | NOT NULL | `false` | — | Verdadero cuando el empleado no tiene correo y debe entregarse por otro medio (CU-105 FE-01). |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (sancion_comunicado_id, empleado_id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT · `sancion_comunicado_id` → `sst.sancion_comunicado` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_destinatario_sancion` | `sst.destinatario_sancion USING btree (sancion_comunicado_id, empleado_id)` | Sí |


### `sst.evaluacion_medica`

Evaluación médica ocupacional (RF-SST-12, CU-091). El sistema REGISTRA el resultado, no lo emite: el concepto de aptitud lo determina el médico ocupacional. El artículo 2.2.4.6.13 del Decreto 1072 de 2015 obliga a conservar su concepto por un mínimo de veinte años desde el cese del vínculo; la conservación indefinida de RN-19 lo cubre con holgura. Se admite la evaluación DE RETIRO sobre un empleado ya retirado (CU-091 FE-02).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado evaluado. |
| 3 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral al que pertenece (criterio C7). |
| 4 | `tipo` | `character varying` | 15 | NOT NULL | `—` | CK | Ingreso, periódica o de retiro. |
| 5 | `fecha` | `date` | — | NOT NULL | `—` | CK | Fecha en que se practicó. |
| 6 | `entidad_practica` | `character varying` | 200 | NOT NULL | `—` | — | Entidad médica que la practicó. |
| 7 | `concepto_aptitud` | `bytea` | — | NOT NULL | `—` | — | Concepto emitido por el médico ocupacional. CIFRADO a nivel de columna (criterio C10, INV-EVM-08). De ahí el tipo bytea. |
| 8 | `con_restricciones` | `boolean` | — | NOT NULL | `false` | — | Indicador no cifrado de que existen restricciones, para poder filtrar sin descifrar. El detalle va cifrado en recomendaciones. |
| 9 | `recomendaciones` | `bytea` | — | NULL | `—` | — | Recomendaciones y restricciones médicas. CIFRADO (criterio C10). Quedan asociadas al empleado para su seguimiento (CU-091 FA-03). |
| 10 | `archivo_ruta` | `character varying` | 512 | NULL | `—` | — | Soporte entregado por la entidad médica (criterio C9). |
| 11 | `archivo_nombre_original` | `character varying` | 255 | NULL | `—` | — | Nombre original del soporte. |
| 12 | `archivo_formato` | `character varying` | 6 | NULL | `—` | CK | Formato del soporte. |
| 13 | `archivo_tamano_bytes` | `bigint` | — | NULL | `—` | — | Tamaño en bytes del soporte. |
| 14 | `archivo_hash` | `character` | 64 | NULL | `—` | — | Huella SHA-256 del soporte. |
| 15 | `proxima_evaluacion_fecha` | `date` | — | NULL | `—` | CK | Fecha calculada según la periodicidad del profesiograma. ALIMENTA compartido.aviso_vencimiento_emitido con entidad_tipo EVALUACION_MEDICA, reutilizando el mismo motor de vencimientos que documentos y contratos (RF-NOT-04, DEC-013). |
| 16 | `excel_ruta` | `character varying` | 512 | NULL | `—` | — | Archivo Excel generado automáticamente (RF-SST-13, CU-092). Producto derivado: un fallo en su generación no pierde la evaluación. |
| 17 | `comunicado_ruta` | `character varying` | 512 | NULL | `—` | — | Documento Word con los resultados, enviado al empleado (RF-SST-14, CU-093). |
| 18 | `comunicado_enviado_en` | `timestamp with time zone` | — | NULL | `—` | — | Instante del envío al correo registrado. Nulo si falló o el empleado no tiene correo; el documento queda registrado igualmente (CU-093 FE-01). |
| 19 | `registrada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro en el sistema. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Referenciada por (1):** `sst.resultado_examen`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` |
| `tipo` | `INGRESO` · `PERIODICA` · `RETIRO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_evaluacion_formato` | `CHECK (((archivo_formato IS NULL) OR ((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text]))))` |
| `ck_evaluacion_proxima` | `CHECK (((proxima_evaluacion_fecha IS NULL) OR (proxima_evaluacion_fecha > fecha)))` |
| `ck_evaluacion_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('INGRESO'::character varying)::text, ('PERIODICA'::character varying)::text, ('RETIRO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_evaluacion_empleado` | `sst.evaluacion_medica USING btree (empleado_id, fecha DESC)` | No |
| `ix_evaluacion_proxima` | `sst.evaluacion_medica USING btree (proxima_evaluacion_fecha) WHERE (proxima_evaluacion_fecha IS NOT NULL)` | No |


### `sst.evidencia_cambio`

Evidencias o documentos adjuntos del cambio, séptimo campo del Anexo G.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `cambio_sgsst_id` | `bigint` | — | NOT NULL | `—` | FK→sst.cambio_sgsst | Cambio documentado. |
| 3 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 4 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original de la evidencia. |
| 5 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | Formato de la evidencia. |
| 6 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | — | Tamaño en bytes. |
| 7 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 8 | `cargada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `cambio_sgsst_id` → `sst.cambio_sgsst` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` · `DOCX` · `XLSX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_evidencia_cambio_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text, ('DOCX'::character varying)::text, ('XLSX'::character varying)::text])))` |


### `sst.evidencia_investigacion`

Evidencias de la investigación: fotografías, declaraciones e informes de la ARL (CU-104 paso 5).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `investigacion_evento_id` | `bigint` | — | NOT NULL | `—` | FK→sst.investigacion_evento | Investigación documentada. |
| 3 | `archivo_ruta` | `character varying` | 512 | NOT NULL | `—` | — | Clave del objeto en el almacenamiento (criterio C9). |
| 4 | `archivo_nombre_original` | `character varying` | 255 | NOT NULL | `—` | — | Nombre original de la evidencia. |
| 5 | `archivo_formato` | `character varying` | 6 | NOT NULL | `—` | CK | Formato de la evidencia. |
| 6 | `archivo_tamano_bytes` | `bigint` | — | NOT NULL | `—` | — | Tamaño en bytes. |
| 7 | `archivo_hash` | `character` | 64 | NOT NULL | `—` | — | Huella SHA-256. |
| 8 | `descripcion` | `character varying` | 500 | NULL | `—` | — | Descripción de la evidencia. |
| 9 | `cargada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de la carga. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `investigacion_evento_id` → `sst.investigacion_evento` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` · `DOCX` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_evidencia_investigacion_formato` | `CHECK (((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text, ('DOCX'::character varying)::text])))` |


### `sst.examen_requerido`

Exámenes que el cargo exige, por momento y periodicidad (CU-090 paso 3). Permite a CU-091 presentar los exámenes correspondientes y calcular la fecha de la siguiente evaluación para el control de alertas (RF-NOT-04).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `profesiograma_id` | `bigint` | — | NOT NULL | `—` | FK→sst.profesiograma, UQ | Profesiograma al que pertenece. |
| 3 | `nombre` | `character varying` | 200 | NOT NULL | `—` | UQ | Nombre del examen exigido. |
| 4 | `momento` | `character varying` | 12 | NOT NULL | `—` | UQ, CK | Ingreso, periódico o retiro. |
| 5 | `periodicidad_meses` | `smallint` | — | NULL | `—` | CK | Obligatoria en los exámenes periódicos por CHECK: sin ella no puede programarse la siguiente evaluación. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (profesiograma_id, nombre, momento)`
- **Foráneas:** `profesiograma_id` → `sst.profesiograma` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `momento` | `INGRESO` · `PERIODICO` · `RETIRO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_examen_momento` | `CHECK (((momento)::text = ANY (ARRAY[('INGRESO'::character varying)::text, ('PERIODICO'::character varying)::text, ('RETIRO'::character varying)::text])))` |
| `ck_examen_periodicidad` | `CHECK (((periodicidad_meses IS NULL) OR (periodicidad_meses > 0)))` |
| `ck_examen_periodico` | `CHECK ((((momento)::text <> 'PERIODICO'::text) OR (periodicidad_meses IS NOT NULL)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_examen_requerido` | `sst.examen_requerido USING btree (profesiograma_id, nombre, momento)` | Sí |


### `sst.formato_actividades_sst`

Documento controlado de Actividades SST con la estructura del Anexo F (RF-SST-23, CU-106). CADA REGENERACIÓN INSERTA UNA FILA con versión incrementada (INV-FMT-03): sobrescribirla convertiría un documento controlado en uno ordinario y anularía el propósito del control documental, cuyo valor reside en poder acreditar cuál estaba vigente en cada momento.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `anio` | `smallint` | — | NOT NULL | `—` | UQ | Año del plan que documenta. |
| 3 | `numero_version` | `smallint` | — | NOT NULL | `1` | UQ, CK | Versión del documento controlado. |
| 4 | `codigo_matriz_documental` | `character varying` | 60 | NOT NULL | `—` | — | Código de la matriz documental del encabezado (Anexo F). |
| 5 | `fecha` | `date` | — | NOT NULL | `—` | — | Fecha del documento (Anexo F, encabezado). |
| 6 | `alcance` | `text` | — | NOT NULL | `—` | — | Alcance declarado del plan. |
| 7 | `objetivo` | `text` | — | NOT NULL | `—` | — | Objetivo del plan. |
| 8 | `meta` | `text` | — | NOT NULL | `—` | — | Meta del plan. |
| 9 | `tipo_indicador` | `character varying` | 12 | NOT NULL | `—` | CK | Tipo de indicador del Anexo F. |
| 10 | `criterio_aceptacion` | `character varying` | 200 | NOT NULL | `—` | — | Criterio de aceptación declarado, por ejemplo AC menor que 90%. |
| 11 | `razon_social` | `character varying` | 200 | NOT NULL | `—` | — | Razón social de la empresa. |
| 12 | `representante_sst` | `character varying` | 200 | NOT NULL | `—` | — | Representante de SST. |
| 13 | `representante_legal` | `character varying` | 200 | NOT NULL | `—` | — | Representante legal. |
| 14 | `cumplimiento_propuesto` | `numeric` | 5,2 | NULL | `—` | CK | Cumplimiento propuesto que figura al pie (Anexo F). |
| 15 | `cumplimiento_real` | `numeric` | 5,2 | NULL | `—` | CK | Cumplimiento real, calculado desde el porcentaje de ejecución del plan (CU-083) sin digitación. |
| 16 | `archivo_ruta` | `character varying` | 512 | NULL | `—` | — | Documento generado (criterio C9). |
| 17 | `generado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante de generación de esta versión. |
| 18 | `generado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que lo generó. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (anio, numero_version)`
- **Foráneas:** `generado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `tipo_indicador` | `EFICIENCIA` · `EFICACIA` · `EFECTIVIDAD` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_formato_cumplimiento` | `CHECK ((((cumplimiento_propuesto IS NULL) OR ((cumplimiento_propuesto >= (0)::numeric) AND (cumplimiento_propuesto <= (100)::numeric))) AND ((cumplimiento_real IS NULL) OR ((cumplimiento_real >= (0)::numeric) AND (cumplimiento_real <= (100)::numeric)))))` |
| `ck_formato_indicador` | `CHECK (((tipo_indicador)::text = ANY (ARRAY[('EFICIENCIA'::character varying)::text, ('EFICACIA'::character varying)::text, ('EFECTIVIDAD'::character varying)::text])))` |
| `ck_formato_numero` | `CHECK ((numero_version >= 1))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_formato_actividades` | `sst.formato_actividades_sst USING btree (anio, numero_version)` | Sí |


### `sst.indicador_sgsst`

Indicadores del SG-SST con su meta y su tipo (RF-SST-06, CU-103). El artículo 30 de la Resolución 0312 de 2019 exige llevar un registro anual de indicadores mínimos, entre ellos el de AUSENTISMO POR CAUSA MÉDICA, que el sistema alimenta directamente desde las novedades registradas.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `nombre` | `character varying` | 200 | NOT NULL | `—` | — | Nombre del indicador. |
| 3 | `tipo` | `character varying` | 12 | NOT NULL | `—` | CK | Eficiencia, eficacia o efectividad (Anexo F). |
| 4 | `meta` | `numeric` | 10,2 | NULL | `—` | — | Meta del indicador. Sin meta el sistema registra la medición pero no muestra cumplimiento: no hay contra qué comparar (CU-103 FE-01). |
| 5 | `formula_descriptiva` | `character varying` | 1000 | NULL | `—` | — | Fórmula en texto, tal como se documenta ante una inspección. |
| 6 | `origen` | `character varying` | 10 | NOT NULL | `'MANUAL'::character varying` | CK | CALCULADO marca los que el sistema alimenta solo: ausentismo por causa médica, porcentaje de ejecución del plan y avance de gestión del riesgo (INV-IND-S-01). |
| 7 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | Permite retirar un indicador sin borrar sus mediciones históricas. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (1):** `sst.medicion_indicador`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |
| `origen` | `CALCULADO` · `MANUAL` |
| `tipo` | `EFICIENCIA` · `EFICACIA` · `EFECTIVIDAD` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_indicador_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |
| `ck_indicador_origen` | `CHECK (((origen)::text = ANY (ARRAY[('CALCULADO'::character varying)::text, ('MANUAL'::character varying)::text])))` |
| `ck_indicador_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('EFICIENCIA'::character varying)::text, ('EFICACIA'::character varying)::text, ('EFECTIVIDAD'::character varying)::text])))` |


### `sst.investigacion_evento`

Investigación de incidentes y accidentes de trabajo (RF-SST-07, CU-104). Se conserva de forma indefinida: la investigación de un accidente es exigible durante veinte años. SE ADMITE INVESTIGAR UN EVENTO DE UN EMPLEADO YA RETIRADO (INV-INV-02): el plazo legal puede extenderse más allá del retiro, y por eso no hay restricción que exija empleado activo. El sistema documenta y conserva; NO reporta a la ARL ni al Ministerio del Trabajo.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `tipo` | `character varying` | 25 | NOT NULL | `—` | CK | Incidente o accidente de trabajo. |
| 3 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado involucrado. |
| 4 | `periodo_laboral_id` | `bigint` | — | NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral durante el que ocurrió el evento. |
| 5 | `cargo_id` | `bigint` | — | NULL | `—` | FK→empleados.cargo | Cargo del empleado en el momento del evento, conservado para que el análisis por cargo siga siendo correcto si cambia después. |
| 6 | `ocurrido_en` | `timestamp with time zone` | — | NOT NULL | `—` | — | Fecha y hora del evento. |
| 7 | `lugar` | `character varying` | 300 | NULL | `—` | — | Lugar donde ocurrió. |
| 8 | `descripcion` | `character varying` | 4000 | NOT NULL | `—` | — | Descripción del evento. |
| 9 | `consecuencias` | `character varying` | 2000 | NULL | `—` | — | Consecuencias para el empleado y para la operación. |
| 10 | `causas_inmediatas` | `character varying` | 4000 | NULL | `—` | — | Causas inmediatas identificadas. |
| 11 | `causas_basicas` | `character varying` | 4000 | NULL | `—` | — | Causas básicas o raíz identificadas. |
| 12 | `conclusiones` | `text` | — | NULL | `—` | — | Conclusiones de la investigación. |
| 13 | `estado` | `character varying` | 20 | NOT NULL | `'EN_ELABORACION'::character varying` | CK | EN_ELABORACION mientras faltan causas o acciones. Una investigación sin causas se admite pero se señala: sin ellas no permite derivar acciones (CU-104 FE-02). |
| 14 | `novedad_ausentismo_id` | `bigint` | — | NULL | `—` | FK→novedades.novedad_ausentismo | NULO Y OPCIONAL A PROPÓSITO (INV-INV-01): la investigación y la novedad son registros independientes y vinculables. Un incidente sin incapacidad no genera novedad, y una investigación puede iniciarse antes de conocerse los días. |
| 15 | `registrada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `cargo_id` → `empleados.cargo` ON DELETE RESTRICT · `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `novedad_ausentismo_id` → `novedades.novedad_ausentismo` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Referenciada por (2):** `sst.accion_correctiva`, `sst.evidencia_investigacion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `EN_ELABORACION` · `COMPLETA` · `CERRADA` |
| `tipo` | `INCIDENTE` · `ACCIDENTE_DE_TRABAJO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_investigacion_estado` | `CHECK (((estado)::text = ANY (ARRAY[('EN_ELABORACION'::character varying)::text, ('COMPLETA'::character varying)::text, ('CERRADA'::character varying)::text])))` |
| `ck_investigacion_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('INCIDENTE'::character varying)::text, ('ACCIDENTE_DE_TRABAJO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_investigacion_fecha` | `sst.investigacion_evento USING btree (ocurrido_en DESC)` | No |


### `sst.medicion_indicador`

Medición periódica de un indicador. LAS MEDICIONES HISTÓRICAS NO SE MODIFICAN NI SE ELIMINAN (INV-IND-S-03): como en el registro de auditoría y en las evidencias de firma, se revocan UPDATE y DELETE al rol de aplicación.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `indicador_sgsst_id` | `bigint` | — | NOT NULL | `—` | FK→sst.indicador_sgsst, UQ | Indicador medido. |
| 3 | `periodo_anio` | `smallint` | — | NOT NULL | `—` | UQ, CK | Año del periodo medido. |
| 4 | `periodo_mes` | `smallint` | — | NOT NULL | `—` | UQ, CK | Mes del periodo medido. |
| 5 | `valor` | `numeric` | 14,4 | NOT NULL | `—` | — | Valor obtenido en el periodo. |
| 6 | `observacion` | `character varying` | 1000 | NULL | `—` | — | Observación cualitativa de la medición. |
| 7 | `registrada_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (indicador_sgsst_id, periodo_anio, periodo_mes)`
- **Foráneas:** `indicador_sgsst_id` → `sst.indicador_sgsst` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_medicion_anio` | `CHECK (((periodo_anio >= 2000) AND (periodo_anio <= 2200)))` |
| `ck_medicion_mes` | `CHECK (((periodo_mes >= 1) AND (periodo_mes <= 12)))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_medicion` | `sst.medicion_indicador USING btree (indicador_sgsst_id, periodo_anio, periodo_mes)` | Sí |


### `sst.participante_reunion`

Asociación N—N. Es lo que hace verificable INV-REU-01: solo los participantes registran comentarios (CU-100 FE-01).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `reunion_id` | `bigint` | — | NOT NULL | `—` | FK→sst.reunion, PK | Reunión. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado, PK | Empleado participante. |

**Claves**

- **Primaria:** `PRIMARY KEY (reunion_id, empleado_id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `reunion_id` → `sst.reunion` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


### `sst.profesiograma`

Profesiograma por cargo (RF-SST-11, CU-090). ENTIDAD PROPIA (DEC-040): sus exámenes requeridos son una lista anidada por cargo, con momento y periodicidad. DESACTIVAR UN CARGO CONSERVA SU PROFESIOGRAMA (INV-PRO-03): los empleados que lo tuvieron conservan la trazabilidad de los exámenes que se les exigieron.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `cargo_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.cargo, UQ | Cargo al que corresponde. Único: un cargo tiene un solo profesiograma. |
| 3 | `peligros_asociados` | `character varying` | 2000 | NULL | `—` | — | Peligros del cargo que sustentan los exámenes definidos, derivados de la matriz de riesgos (CU-090 FA-01). |
| 4 | `aptitudes_exigidas` | `character varying` | 2000 | NULL | `—` | — | Aptitudes y requisitos exigidos por el cargo. |
| 5 | `estado` | `character varying` | 15 | NOT NULL | `'ACTIVO'::character varying` | CK | Permite retirar un profesiograma sin borrarlo. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (cargo_id)`
- **Foráneas:** `cargo_id` → `empleados.cargo` ON DELETE RESTRICT
- **Referenciada por (2):** `sst.archivo_profesiograma`, `sst.examen_requerido`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ACTIVO` · `DESACTIVADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_profesiograma_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ACTIVO'::character varying)::text, ('DESACTIVADO'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_profesiograma_cargo` | `sst.profesiograma USING btree (cargo_id)` | Sí |


### `sst.registro_salud`

Tamizajes, esquema de vacunación e indicadores de salud (RF-SST-22, CU-102). DATOS SENSIBLES DE MÁXIMA PROTECCIÓN (criterio C10, INV-RSA-01): acceso exclusivo del administrador, ningún empleado accede a la información de otro, y TODA consulta queda auditada, incluidas las de solo lectura. El consentimiento del titular debe estar documentado conforme al Decreto 1377 de 2013.

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `empleado_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.empleado | Empleado al que corresponde. |
| 3 | `periodo_laboral_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.periodo_laboral | Periodo laboral al que pertenece (criterio C7). |
| 4 | `tipo` | `character varying` | 20 | NOT NULL | `—` | CK | Tamizaje, dosis de vacunación o indicador de salud. |
| 5 | `fecha` | `date` | — | NOT NULL | `—` | — | Fecha del registro, base del seguimiento de la evolución (CU-102 FA-02). |
| 6 | `descripcion` | `bytea` | — | NOT NULL | `—` | — | Nombre del tamizaje, la vacuna o el indicador. CIFRADO: el solo nombre de un tamizaje puede revelar una condición de salud. |
| 7 | `resultado` | `bytea` | — | NULL | `—` | — | Resultado o valor del indicador. CIFRADO. |
| 8 | `archivo_ruta` | `character varying` | 512 | NULL | `—` | — | Evidencia entregada por la entidad de salud (criterio C9). |
| 9 | `archivo_nombre_original` | `character varying` | 255 | NULL | `—` | — | Nombre original de la evidencia. |
| 10 | `archivo_formato` | `character varying` | 6 | NULL | `—` | CK | Formato de la evidencia. |
| 11 | `archivo_tamano_bytes` | `bigint` | — | NULL | `—` | — | Tamaño en bytes. |
| 12 | `archivo_hash` | `character` | 64 | NULL | `—` | — | Huella SHA-256. |
| 13 | `registrado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro en el sistema. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `empleado_id` → `empleados.empleado` ON DELETE RESTRICT · `periodo_laboral_id` → `empleados.periodo_laboral` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `JPG` · `PNG` |
| `tipo` | `TAMIZAJE` · `VACUNACION` · `INDICADOR_DE_SALUD` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_registro_salud_formato` | `CHECK (((archivo_formato IS NULL) OR ((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('JPG'::character varying)::text, ('PNG'::character varying)::text]))))` |
| `ck_registro_salud_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('TAMIZAJE'::character varying)::text, ('VACUNACION'::character varying)::text, ('INDICADOR_DE_SALUD'::character varying)::text])))` |

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `ix_registro_salud_empleado` | `sst.registro_salud USING btree (empleado_id, tipo, fecha DESC)` | No |


### `sst.resultado_examen`

Resultado de cada examen practicado dentro de una evaluación. Columnas CIFRADAS (criterio C10).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `evaluacion_medica_id` | `bigint` | — | NOT NULL | `—` | FK→sst.evaluacion_medica, UQ | Evaluación a la que pertenece. |
| 3 | `nombre_examen` | `character varying` | 200 | NOT NULL | `—` | UQ | Nombre del examen, correspondiente al profesiograma del cargo. |
| 4 | `resultado` | `bytea` | — | NULL | `—` | — | Resultado del examen. CIFRADO. |
| 5 | `observaciones` | `bytea` | — | NULL | `—` | — | Observación clínica asociada. CIFRADO. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Únicas:** `UNIQUE (evaluacion_medica_id, nombre_examen)`
- **Foráneas:** `evaluacion_medica_id` → `sst.evaluacion_medica` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Índices**

| Índice | Definición | Único |
|---|---|---|
| `uq_resultado_examen` | `sst.resultado_examen USING btree (evaluacion_medica_id, nombre_examen)` | Sí |


### `sst.reunion`

Reunión cuyos comentarios sirven de insumo al acta (RF-SST-20). Generada el acta, deja de admitir comentarios nuevos para que el acta no quede desalineada de sus insumos (CU-100 FA-02).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `fecha` | `date` | — | NOT NULL | `—` | — | Fecha de celebración. |
| 3 | `tema` | `character varying` | 300 | NOT NULL | `—` | — | Tema tratado. |
| 4 | `lugar` | `character varying` | 200 | NULL | `—` | — | Lugar de celebración. |
| 5 | `estado` | `character varying` | 25 | NOT NULL | `'ABIERTA_A_COMENTARIOS'::character varying` | CK | ABIERTA_A_COMENTARIOS hasta que se genera el acta. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (3):** `sst.acta_reunion`, `sst.comentario_reunion`, `sst.participante_reunion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `estado` | `ABIERTA_A_COMENTARIOS` · `CERRADA` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_reunion_estado` | `CHECK (((estado)::text = ANY (ARRAY[('ABIERTA_A_COMENTARIOS'::character varying)::text, ('CERRADA'::character varying)::text])))` |


### `sst.sancion_comunicado`

Sanciones y comunicados internos de SST (RF-SST-08, CU-105). El sistema DOCUMENTA sanciones ya decididas conforme al reglamento interno; no determina su procedencia, no aplica escalas disciplinarias y no sustituye el procedimiento de descargos. Al no existir control de jornada, NINGUNA sanción puede derivarse de los registros de asistencia (RN-17).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `tipo` | `character varying` | 12 | NOT NULL | `—` | CK | Sanción o comunicado. |
| 3 | `asunto` | `character varying` | 300 | NOT NULL | `—` | — | Asunto del documento. |
| 4 | `fecha` | `date` | — | NOT NULL | `—` | — | Fecha del documento. |
| 5 | `motivo` | `character varying` | 1000 | NULL | `—` | — | Motivo de la sanción o del comunicado. |
| 6 | `descripcion` | `text` | — | NULL | `—` | — | Descripción detallada. |
| 7 | `archivo_ruta` | `character varying` | 512 | NULL | `—` | — | Documento asociado, que puede enviarse a firma para dejar constancia de recibido (CU-105 FA-01). |
| 8 | `archivo_nombre_original` | `character varying` | 255 | NULL | `—` | — | Nombre original del documento. |
| 9 | `archivo_formato` | `character varying` | 6 | NULL | `—` | CK | Formato del documento. |
| 10 | `archivo_tamano_bytes` | `bigint` | — | NULL | `—` | — | Tamaño en bytes. |
| 11 | `archivo_hash` | `character` | 64 | NULL | `—` | — | Huella SHA-256. |
| 12 | `registrado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del registro. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Referenciada por (1):** `sst.destinatario_sancion`
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE

**Valores admitidos (enumeraciones aplicadas por CHECK, no por tabla — criterio C7)**

| Columna | Valores |
|---|---|
| `archivo_formato` | `PDF` · `DOCX` |
| `tipo` | `SANCION` · `COMUNICADO` |

**Restricciones de integridad**

| Nombre | Definición |
|---|---|
| `ck_sancion_formato` | `CHECK (((archivo_formato IS NULL) OR ((archivo_formato)::text = ANY (ARRAY[('PDF'::character varying)::text, ('DOCX'::character varying)::text]))))` |
| `ck_sancion_tipo` | `CHECK (((tipo)::text = ANY (ARRAY[('SANCION'::character varying)::text, ('COMUNICADO'::character varying)::text])))` |


### `sst.seguimiento_cambio`

Historial de seguimiento de un cambio conforme avanza su implementación, conservando cada actualización (CU-087 FA-01).

| # | Columna | Tipo PostgreSQL | Long./Prec. | Nulo | Valor por defecto | Claves y restricciones | Descripción y observaciones |
|---:|---|---|---|---|---|---|---|
| 1 | `id` | `bigint` | — | NOT NULL | `IDENTITY (GENERATED ALWAYS)` | PK | Clave primaria técnica. |
| 2 | `cambio_sgsst_id` | `bigint` | — | NOT NULL | `—` | FK→sst.cambio_sgsst | Cambio al que pertenece el seguimiento. |
| 3 | `estado_elemento_id` | `bigint` | — | NOT NULL | `—` | FK→empleados.elemento_catalogo | Estado alcanzado en este seguimiento. |
| 4 | `observacion` | `character varying` | 2000 | NULL | `—` | — | Observación del seguimiento. |
| 5 | `registrado_en` | `timestamp with time zone` | — | NOT NULL | `now()` | — | Instante del seguimiento. |
| 6 | `registrado_por` | `bigint` | — | NULL | `—` | FK→seguridad.cuenta_acceso | Cuenta administradora que lo registró. |

**Claves**

- **Primaria:** `PRIMARY KEY (id)`
- **Foráneas:** `cambio_sgsst_id` → `sst.cambio_sgsst` ON DELETE RESTRICT · `estado_elemento_id` → `empleados.elemento_catalogo` ON DELETE RESTRICT · `registrado_por` → `seguridad.cuenta_acceso` ON DELETE RESTRICT
- **Privilegios de `recuca_app`:** INSERT, SELECT, UPDATE


---

## M13 — Reportes y consultas derivadas (`reportes`)

Vistas de solo lectura. No contienen ninguna tabla: todo lo derivable se calcula, nunca se almacena (criterio C11). Requisitos RF-REP-01 a RF-REP-04.

**Tablas:** ninguna. Este esquema solo contiene vistas.


### Vista `reportes.v_calendario_empleado`

Calendario descriptivo por día (RF-TIE-01, CU-051). PROYECCIÓN, no entidad (DEC-033): almacenarlo crearía dos fuentes de verdad que divergirían al cancelarse una novedad. Es descriptivo: no compara contra ninguna meta ni determina cumplimiento (RN-17).

| # | Columna | Tipo | Descripción |
|---:|---|---|---|
| 1 | `empleado_id` | `bigint` |  |
| 2 | `fecha` | `date` |  |
| 3 | `clase` | `character varying` |  |
| 4 | `detalle` | `character varying` |  |
| 5 | `origen_id` | `bigint` |  |

<details><summary>Definición SQL</summary>

```sql
SELECT n.empleado_id,
    d.d::date AS fecha,
    'NOVEDAD'::character varying(12) AS clase,
    n.tipo::character varying(40) AS detalle,
    n.id AS origen_id
   FROM novedades.novedad_ausentismo n
     CROSS JOIN LATERAL generate_series(n.fecha_inicio::timestamp with time zone, n.fecha_fin::timestamp with time zone, '1 day'::interval) d(d)
  WHERE n.estado::text = 'APROBADA'::text
UNION ALL
 SELECT m.empleado_id,
    m.fecha_local AS fecha,
    'MARCACION'::character varying AS clase,
    m.origen::character varying(40) AS detalle,
    m.id AS origen_id
   FROM asistencia.marcacion m;
```

</details>


### Vista `reportes.v_consolidado_mensual`

Consolidado general con las tres columnas de RF-TIE-03 y ninguna más (CU-053). NO incluye meta del mes ni saldo final: esos conceptos fueron retirados del alcance (RN-17, DEC-010) y una vista no puede almacenarlos por descuido.

| # | Columna | Tipo | Descripción |
|---:|---|---|---|
| 1 | `empleado_id` | `bigint` |  |
| 2 | `mes` | `date` |  |
| 3 | `dias_con_marcacion` | `bigint` |  |
| 4 | `dias_cubiertos_por_novedades` | `bigint` |  |

<details><summary>Definición SQL</summary>

```sql
SELECT e.id AS empleado_id,
    date_trunc('month'::text, c.fecha::timestamp with time zone)::date AS mes,
    count(DISTINCT c.fecha) FILTER (WHERE c.clase::text = 'MARCACION'::text) AS dias_con_marcacion,
    count(DISTINCT c.fecha) FILTER (WHERE c.clase::text = 'NOVEDAD'::text) AS dias_cubiertos_por_novedades
   FROM empleados.empleado e
     LEFT JOIN reportes.v_calendario_empleado c ON c.empleado_id = e.id
  WHERE e.estado::text = 'ACTIVO'::text
  GROUP BY e.id, (date_trunc('month'::text, c.fecha::timestamp with time zone));
```

</details>


### Vista `reportes.v_ficha_empleado`

Los cuatro datos derivados de la ficha resueltos en un solo lugar: área desde el cargo, fecha de ingreso desde el periodo vigente, tipo de contrato desde el contrato vigente y edad desde la fecha de nacimiento (criterio C11, RN-21, RF-EMP-08). Ninguno tiene columna. El tipo de contrato puede venir nulo: un empleado activo puede no tener contrato vigente (CU-038 FA-02).

| # | Columna | Tipo | Descripción |
|---:|---|---|---|
| 1 | `empleado_id` | `bigint` |  |
| 2 | `identidad_numero` | `citext` |  |
| 3 | `nombres` | `character varying` |  |
| 4 | `apellidos` | `character varying` |  |
| 5 | `estado` | `character varying` |  |
| 6 | `cargo_id` | `bigint` |  |
| 7 | `cargo` | `citext` |  |
| 8 | `area_dependencia` | `character varying` |  |
| 9 | `edad` | `smallint` |  |
| 10 | `periodo_laboral_id` | `bigint` |  |
| 11 | `fecha_ingreso` | `date` |  |
| 12 | `tipo_contrato_vigente` | `character varying` |  |

<details><summary>Definición SQL</summary>

```sql
SELECT e.id AS empleado_id,
    e.identidad_numero,
    e.nombres,
    e.apellidos,
    e.estado,
    c.id AS cargo_id,
    c.nombre AS cargo,
    c.area_dependencia,
    date_part('year'::text, age(e.fecha_nacimiento::timestamp with time zone))::smallint AS edad,
    pl.id AS periodo_laboral_id,
    pl.fecha_inicio AS fecha_ingreso,
    ct.tipo AS tipo_contrato_vigente
   FROM empleados.empleado e
     JOIN empleados.cargo c ON c.id = e.cargo_id
     LEFT JOIN empleados.periodo_laboral pl ON pl.empleado_id = e.id AND pl.estado::text = 'VIGENTE'::text
     LEFT JOIN contratos.contrato ct ON ct.periodo_laboral_id = pl.id AND ct.estado::text = 'VIGENTE'::text;
```

</details>


### Vista `reportes.v_horas_trabajadas_dia`

Horas entre marcaciones emparejadas (RF-ASI-02, CU-059). Aritmética sobre el propio registro: no se compara contra jornada alguna ni genera alerta (RN-17, RN-18). Un día con entrada sin salida se señala como incompleto: el sistema NUNCA infiere una marcación faltante, porque suponerla produciría un dato inventado indistinguible de uno real (CU-059 FE-01).

| # | Columna | Tipo | Descripción |
|---:|---|---|---|
| 1 | `empleado_id` | `bigint` |  |
| 2 | `fecha_local` | `date` |  |
| 3 | `horas_trabajadas` | `numeric` |  |
| 4 | `registro_incompleto` | `boolean` |  |

<details><summary>Definición SQL</summary>

```sql
WITH par AS (
         SELECT m.empleado_id,
            m.fecha_local,
            m.ocurrida_en AS entrada,
            m.tipo,
            lead(m.ocurrida_en) OVER (PARTITION BY m.empleado_id, m.fecha_local ORDER BY m.ocurrida_en) AS salida,
            lead(m.tipo) OVER (PARTITION BY m.empleado_id, m.fecha_local ORDER BY m.ocurrida_en) AS tipo_siguiente
           FROM asistencia.marcacion m
        )
 SELECT empleado_id,
    fecha_local,
    sum(EXTRACT(epoch FROM salida - entrada) / 3600.0) FILTER (WHERE tipo::text = 'ENTRADA'::text AND tipo_siguiente::text = 'SALIDA'::text)::numeric(6,2) AS horas_trabajadas,
    bool_or(tipo::text = 'ENTRADA'::text AND (salida IS NULL OR tipo_siguiente::text <> 'SALIDA'::text)) AS registro_incompleto
   FROM par
  GROUP BY empleado_id, fecha_local;
```

</details>


### Vista `reportes.v_vencimiento`

Reporte consolidado de vencimientos (RF-REP-02, CU-115). La condición de vencido se calcula aquí y no se almacena (DEC-031). Solo empleados activos: los vencimientos de un retirado no requieren gestión (RN-04, RN-11).

| # | Columna | Tipo | Descripción |
|---:|---|---|---|
| 1 | `entidad_tipo` | `character varying` |  |
| 2 | `entidad_id` | `bigint` |  |
| 3 | `empleado_id` | `bigint` |  |
| 4 | `descripcion` | `character varying` |  |
| 5 | `fecha_vencimiento` | `date` |  |
| 6 | `dias_restantes` | `integer` |  |
| 7 | `vencido` | `boolean` |  |

<details><summary>Definición SQL</summary>

```sql
SELECT 'DOCUMENTO'::character varying(25) AS entidad_tipo,
    d.id AS entidad_id,
    d.empleado_id,
    d.nombre AS descripcion,
    d.fecha_vencimiento,
    d.fecha_vencimiento - CURRENT_DATE AS dias_restantes,
    d.fecha_vencimiento < CURRENT_DATE AS vencido
   FROM documental.documento_empleado d
     JOIN empleados.empleado e ON e.id = d.empleado_id AND e.estado::text = 'ACTIVO'::text
  WHERE d.tiene_vencimiento AND d.estado::text = 'VIGENTE'::text
UNION ALL
 SELECT 'CONTRATO'::character varying AS entidad_tipo,
    ct.id AS entidad_id,
    ct.empleado_id,
    ct.tipo AS descripcion,
    ct.fecha_terminacion AS fecha_vencimiento,
    ct.fecha_terminacion - CURRENT_DATE AS dias_restantes,
    ct.fecha_terminacion < CURRENT_DATE AS vencido
   FROM contratos.contrato ct
     JOIN empleados.empleado e ON e.id = ct.empleado_id AND e.estado::text = 'ACTIVO'::text
  WHERE ct.estado::text = 'VIGENTE'::text AND ct.tiene_vencimiento
UNION ALL
 SELECT 'EVALUACION_MEDICA'::character varying AS entidad_tipo,
    em.id AS entidad_id,
    em.empleado_id,
    em.tipo AS descripcion,
    em.proxima_evaluacion_fecha AS fecha_vencimiento,
    em.proxima_evaluacion_fecha - CURRENT_DATE AS dias_restantes,
    em.proxima_evaluacion_fecha < CURRENT_DATE AS vencido
   FROM sst.evaluacion_medica em
     JOIN empleados.empleado e ON e.id = em.empleado_id AND e.estado::text = 'ACTIVO'::text
  WHERE em.proxima_evaluacion_fecha IS NOT NULL;
```

</details>

---

## Anexo A — Orden de ejecución del script DDL

> **Histórico.** Desde el arranque de la construcción, la base la crean las migraciones Flyway V1 a V27 del backend, no este script. V1–V12 reproducen este mismo orden; V13–V27 son los cambios posteriores listados al principio del documento.

El archivo `recuca_esquema_fisico_v2.sql` es la concatenación ordenada de nueve archivos modulares. Ese orden **no es arbitrario**: resuelve las dependencias de creación, incluido el ciclo deliberado entre `seguridad` y `empleados`.

| Archivo | Contenido | Por qué va aquí |
|---|---|---|
| `01_base_empleados.sql` | Extensiones, los 14 esquemas, `cargo`, `catalogo_parametrico`, `elemento_catalogo`, `empleado`, `periodo_laboral`, `campo_empleado` | `empleados` es el agregado raíz: todo lo demás lo referencia |
| `02_seguridad_compartido.sql` | `cuenta_acceso`, `sesion`, `token_recuperacion`, `contrasena_anterior`, `registro_auditoria` y sus particiones, `aviso_vencimiento_emitido` | La cuenta apunta al empleado, ya creado. A partir de aquí toda tabla puede registrar quién actuó |
| `03_documental_solicitud.sql` | Tipos de documento, documentos, versiones, y `solicitud_habilitacion` | `tipo_documento` debe existir antes que la solicitud que lo referencia (DEC-048) |
| `04_contratos_novedades.sql` | Contratos, plantillas, novedades de ausentismo, saldo de vacaciones | — |
| `05_asistencia_pila_notif.sql` | Marcaciones, mapeo de identidad, planillas PILA, notificaciones | — |
| `06_biblioteca_firma.sql` | Bibliotecas, firma digital | — |
| `07_capacitaciones.sql` | Actividades, sesiones, cuestionarios, inducción | — |
| `08_sst.sql` | Profesiograma, evaluaciones médicas, reuniones, indicadores, matriz de cambios | Referencia `novedades` (DEC-049), ya creado |
| `09_vistas_carga_privilegios.sql` | Las 5 vistas, la carga inicial, los 3 roles, los privilegios y la propiedad de los objetos | Va último por construcción: no se pueden conceder privilegios sobre lo que no existe |

**Requisito previo.** El usuario que ejecuta el script debe poder crear extensiones. En Railway, el usuario de la base gestionada lo permite; en local exige superusuario.

---

## Anexo B — Lo que este modelo deliberadamente NO tiene

Tan importante como lo que hay es lo que se decidió no poner. Sin esta lista, alguien lo añadirá «por completitud» y reintroducirá un problema ya resuelto.

| No existe | Por qué |
|---|---|
| Columna `area_dependencia` en la ficha del empleado | Pertenece al cargo (RN-21, DEC-021). En el **contrato** sí existe, y no es contradicción: allí es una fotografía histórica del área en el momento de firmar, para que una reorganización posterior no reescriba el pasado (DEC-056) |
| Columnas `tipo_contrato`, `fecha_ingreso`, `edad`, `vencido` en la ficha | Todas derivadas. Se resuelven en `reportes.v_ficha_empleado` y `reportes.v_vencimiento`. Si no existen como columna, no pueden divergir (RN-21, DEC-031) |
| Tabla de ajustes del saldo de vacaciones | El historial de cambios del saldo se reconstruye desde la bitácora, igual que el del salario (DEC-022, RN-07). Dos mecanismos de historial para lo mismo es uno de más |
| Tabla `configuracion_integracion` con credenciales de Hikvision | Ninguna credencial se almacena en la base, en el código, en archivos de configuración ni en el repositorio (RF-USR-14, RF-USR-16, OWASP A07). Se resuelven contra un gestor de secretos externo |
| Tablas de «informe de riesgo» y «diagnóstico anual» | Son documentos generados y archivados en la biblioteca, no entidades (DEC-040) |
| Tabla de calendario y tabla de consolidado mensual | Son proyecciones sobre marcaciones y novedades, no entidades (DEC-033). Existen como vistas |
| Motor de reglas de asistencia, jornada esperada, saldo de horas | Retirados del alcance: el sistema registra la asistencia, no evalúa cumplimiento (RN-17, RN-18, DEC-010) |
| Tabla de reportes en el esquema `reportes` | Un reporte almacenado es un reporte desactualizado. El esquema solo publica vistas |
| Estado `ELIMINADO` en cualquier tabla | RN-19. Se usan estados de retiro lógico: `RETIRADO_DE_VISTA`, `DESACTIVADO`, `CERRADO` |
| Bytes de los archivos dentro de la base | Los archivos viven en el almacenamiento de objetos compatible con S3; la base guarda ruta, nombre original, formato, tamaño y huella SHA-256 (DEC-041, DEC-042) |

---

## Anexo C — Datos personales sensibles y su tratamiento

El sistema trata datos de la categoría sensible del **artículo 5 de la Ley 1581 de 2012**. Ocho columnas los contienen y las ocho son `bytea` cifrado a nivel de columna con `pgcrypto`:

| Tabla | Columna | Contenido |
|---|---|---|
| `empleados.empleado` | `habitos_vida_salud` | Hábitos de vida y salud del perfil sociodemográfico |
| `novedades.novedad_ausentismo` | `codigo_enfermedad` | Código diagnóstico de la incapacidad |
| `sst.evaluacion_medica` | `concepto_aptitud`, `recomendaciones` | Concepto y recomendaciones del examen ocupacional |
| `sst.registro_salud` | `descripcion`, `resultado` | Seguimiento de salud del trabajador |
| `sst.resultado_examen` | `resultado`, `observaciones` | Resultado de tamizajes |

**Tres consecuencias operativas que no pueden omitirse:**

1. **La clave de cifrado no vive en la base ni en el repositorio.** Se resuelve contra un gestor de secretos externo. Si la clave se guardara junto a los datos, el cifrado no protegería de nada.
2. **Estas columnas no son consultables por contenido.** Filtrar por diagnóstico exige descifrar en la aplicación. Es el precio del cifrado de columna y se acepta: ningún caso de uso lo requiere.
3. **La bitácora nunca registra el valor de estas columnas**, ni siquiera cifrado, ni en `valor_anterior` ni en `valor_nuevo`. Registra que hubo un cambio y quién lo hizo, no qué decía (Anexo H, RN-07).

---

## Anexo D — Lo que quedaba por hacer antes del Sprint 1, y en qué quedó

Ninguno de estos puntos era una decisión abierta de modelo. Estado al 17 de noviembre de 2026:

| # | Tarea | Estado |
|---:|---|---|
| 1 | Convertir el script DDL en migraciones de Flyway | **Hecho.** V1–V12 lo reproducen; V13–V27 son los cambios posteriores |
| 2 | Crear los tres roles con contraseña propia gestionada fuera del repositorio | **Hecho en local** (V12 crea los roles `NOLOGIN`; la contraseña de `recuca_app` se da a mano, ver `recuca-app/LEEME.md`). Pendiente en producción |
| 3 | Elegir el gestor de secretos | Pendiente para producción. En desarrollo las credenciales viven en el `.env` local (plantilla `.env.ejemplo`) |
| 4 | Registrar los cargos y turnos reales antes de crear el primer empleado | Tarea del administrador; la pantalla de cargos y catálogos existe (CU-131, CU-132) |
| 5 | Programar la creación anual de la partición de la bitácora | Existen `registro_auditoria_2026`, `_2027` y la partición `DEFAULT`; la del 2028 debe crearse en el último trimestre de 2027 |
| 6 | Aplicar las seis correcciones de trazabilidad de DEC-056 | Sin cambios desde agosto |

**Las dos dependencias externas de agosto quedaron resueltas.** Firma digital (RF-FIR-03): OpenSign autoalojado, DEC-185. API de Hikvision (RF-ASI-03): Hik-Connect for Teams OpenAPI, DEC-172 a DEC-178. Esa API **no** entrega la cédula, así que `asistencia.mapeo_identidad` sigue siendo necesaria (CU-058).

---

*Fin del Diccionario de Datos v2.0. Generado desde el catálogo de PostgreSQL el 19 de agosto de 2026 y regenerado con las migraciones V1 a V27 aplicadas el 17 de noviembre de 2026, y con V1 a V29 el 30 de noviembre de 2026.*
