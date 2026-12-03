# Decisión DEC-158 (22 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-021, primer archivo
real de M03.

El número (158) se tomó de `Indice_de_Decisiones`, que registraba 157 decisiones.

---

## DEC-158 — CU-021 construido: primer archivo real del sistema, formato validado por contenido (Arquitectura.md §6), dos defectos propios atrapados por la prueba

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
