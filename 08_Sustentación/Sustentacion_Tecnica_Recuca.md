# Sustentación técnica del proyecto Recuca

**Sistema Integral de Gestión de Recursos Humanos y Seguridad y Salud en el Trabajo**

| Campo | Detalle |
|---|---|
| Proyecto | SG de SST y RRHH — Recuca |
| Documento | Sustentación técnica y mapa de artefactos |
| Versión | 3.3 |
| Fecha | 2 de diciembre de 2026 (versión 3.2: 1 de diciembre; versión 3.1: 30 de noviembre; versión 3.0: 12 de noviembre; versión 2.1: 21 de agosto de 2026) |
| Autora | Sofía Pérez Vanegas |
| Estado del proyecto | Análisis y diseño cerrados · **los ocho módulos del ciclo construidos** (M01, M02, M03, M04, M05, M07, M11, M14), **y además M15, los reportes de M13 y M09** · M08 y M10 cubiertos con la biblioteca · verificados en vivo |
| Para qué sirve este documento | Explicar qué se ha hecho, dónde está cada cosa y por qué se decidió así |

---

## 1. Para qué sirve este documento

Este documento responde tres preguntas, en este orden:

1. **¿Qué se ha construido hasta hoy?** — sección 2.
2. **¿Por qué cada elección técnica es la que es?** — secciones 4 a 8, cada una con las alternativas que se evaluaron y por qué se descartaron.
3. **¿Dónde está cada cosa?** — sección 9, con el nombre exacto de cada archivo y lo que contiene.

No sustituye a ningún documento del proyecto: los remite. Cuando aquí se resume una decisión, la versión completa —con contexto, alternativas y consecuencias— está en `06_Decisiones`, identificada por su código `DEC-nnn`: hasta DEC-081 en `Decisiones.md`, y a partir de ahí en el extracto que señala `Indice_de_Decisiones.md`.

> **Versión 3.0 (12 nov 2026).** Las secciones 2, 3, 9, 11 y 12 se actualizaron al cierre de la construcción del ciclo. Las secciones 4 a 8 y 10 explican decisiones que siguen vigentes y se conservan; donde una cifra cambió, se corrigió. El anexo conserva las revisiones anteriores y añade la sexta.

> **Versión 3.3 (2 dic 2026).** La ficha muestra en sus tarjetas solo el vínculo vigente y los días de una novedad tienen que caber en sus fechas (DEC-208). El firmante pone su firma donde quiera y Recuca rechaza la que termina sin firma; los correos del sistema quedan con el texto y el diseño de producción (DEC-209). Se actualizaron las cifras de decisiones y de pruebas y el anexo añade la novena revisión.

> **Versión 3.2 (1 dic 2026).** CU-018 se completó: cada vínculo laboral cerrado se consulta aparte, y la carta y la liquidación se pueden cargar después del retiro (DEC-207). Se actualizaron las cifras de decisiones y de pruebas y el anexo añade la octava revisión.

> **Versión 3.1 (30 nov 2026).** M09 se construyó completo (DEC-205), con correo real por SMTP, y Recuca guarda su propia copia del PDF firmado (DEC-206). Se actualizaron las cifras de las secciones 2, 8 y 9, las secciones 11 y 12 y el anexo, que añade la séptima revisión.

**Un criterio recorre todo el proyecto y conviene enunciarlo de entrada:** el riesgo principal de Recuca no es técnico, es de capacidad. Lo desarrolla **una sola persona** (§13 del documento de requisitos). Entre dos opciones válidas, siempre gana la que exige menos trabajo de operación y menos mantenimiento, aunque sea la menos sofisticada. Varias decisiones que a primera vista parecen conservadoras se explican solo con este criterio.

---

## 2. Qué hay hecho, en cifras

### 2.1 Análisis y diseño — cerrado

| Indicador | Valor |
|---|---:|
| Requisitos funcionales | 120 |
| Reglas de negocio | 21 |
| Casos de uso especificados | 117 |
| Casos de uso anulados durante el análisis | 11 |
| Módulos funcionales | 13 |
| Decisiones registradas (diseño y construcción) | 207 (DEC-001 a DEC-211; 3 sustituidas o anuladas y 6 sustituidas parcialmente) |
| Diagramas | 41 imágenes y 26 fuentes |

Los casos de uso anulados no son un descarte: son casos que el análisis demostró innecesarios o duplicados. Están registrados con su motivo en `Catalogo_Casos_de_Uso`, sección 6, y esa lista es tan parte del análisis como los 117 que quedaron.

> **Discrepancia detectada y corregida.** El resumen del catálogo decía «8 casos anulados» mientras su sección 6 listaba **11** (CU-046, 055, 056, 060 a 065, 094 y 125). Se corrigió el resumen a 11, que es la cifra de la sección que tiene el detalle. La fila CU-126 no cuenta entre ellos: es un identificador que nunca llegó a asignarse, no un caso anulado.

### 2.2 Modelo de datos — cerrado y verificado

| Indicador | Valor |
|---|---:|
| Esquemas PostgreSQL | 14 |
| Tablas lógicas | 83 |
| Columnas documentadas | 705 (100 % con comentario) |
| Restricciones CHECK | 191 |
| Claves foráneas | 136 |
| Restricciones UNIQUE | 44 |
| Restricción de exclusión (traslape de contratos) | 1 |
| Índices | 191, de los cuales 27 son parciales y, dentro de esos, 19 son además únicos |
| Vistas de datos derivados | 5 |
| Columnas cifradas (datos de salud) | 8 |
| Puntos de diseño abiertos | **0** |

Todas las cifras de esta tabla excluyen las particiones de la bitácora de auditoría, con el mismo criterio con que se cuentan las 83 tablas lógicas. Son las del esquema con las 29 migraciones aplicadas (V1 a V29) y coinciden con las que publica el `Diccionario_Datos_Recuca_v2.0`, regenerado el 30 de noviembre; si en algún momento no coincidieran, la fuente de verdad es el diccionario, porque se genera desde la base.

### 2.3 Construcción — los ocho módulos del ciclo, M15, los reportes de M13 y M09, terminados; M08 y M10 cubiertos con la biblioteca

| Indicador | Valor |
|---|---:|
| Módulos Maven | 13 (núcleo compartido, arranque y once de negocio) |
| Clases Java | 541 de producción y 54 de prueba y soporte |
| Líneas de código Java | ≈ 64.000 |
| Migraciones Flyway | 29 (≈ 3.400 líneas SQL) |
| Frontend Angular | 66 pantallas y componentes con plantilla, ≈ 29.500 líneas sin contar las pruebas |
| Casos de uso implementados | Los 67 del alcance de DEC-097 (salvo las partes que la tabla de abajo declara), más los 3 de M15, CU-116 y CU-117 de M13 y los 13 de M09 |
| Pruebas automatizadas | **619 del backend, todas en verde** (3 dic) y 146 del frontend |

| Módulo | Casos de uso | Decisiones |
|---|---|---|
| M01 · Seguridad | CU-001 a CU-006, CU-128 a CU-130, CU-133 | DEC-057 a DEC-081, DEC-145 a DEC-150 |
| M02 · Empleados | CU-007 a CU-019, CU-127, CU-131, CU-132; CU-018 con la consulta de cada vínculo cerrado desde el 1 dic; tarjetas de la ficha solo con el vínculo vigente | DEC-082 a DEC-102, DEC-151 a DEC-153, DEC-207, DEC-208 |
| M03 · Gestión documental | CU-020 a CU-030 | DEC-155 a DEC-161, DEC-165, DEC-191, DEC-193, DEC-194 |
| M04 · Contratos | CU-031 a CU-038, con plantillas en Word (CU-034 a CU-036 reabiertos el 13 nov) | DEC-162, DEC-182, DEC-189, DEC-195, DEC-200 a DEC-202 |
| M05 · Novedades y tiempos | CU-039 a CU-054 | DEC-166 a DEC-170, DEC-191, DEC-196, DEC-208 |
| M07 · Asistencia | CU-057, CU-058; CU-059 solo en pantalla | DEC-171 a DEC-181, DEC-184, DEC-192 |
| M11 · Biblioteca | CU-107 a CU-110 (sin CU-109 FA-03/FA-04) | DEC-190 |
| M09 · Capacitaciones | CU-071 a CU-083: plan anual, sesiones con QR, convocatoria por bandeja y correo, cuestionarios, evidencias, externas e inducción | DEC-205 |
| M14 · Notificaciones | CU-119 a CU-121 | DEC-163, DEC-164 |
| M13 · Reportes | CU-116 y CU-117, en pantalla y sin exportar (CU-118-A no se construye; CU-115 opcional) | DEC-204 |
| M15 · Firma digital | CU-122 a CU-124, con copia propia del PDF firmado y la firma ubicada por el firmante | DEC-185 a DEC-188, DEC-190, DEC-206, DEC-209 |
| M08 · PILA y M10 · SG-SST | Cubiertos con la biblioteca: planillas, matrices, planes y PHVA como archivos en carpetas; las gráficas de SST son el perfil sociodemográfico (CU-019) y la caracterización del ausentismo (RGH-008) | DEC-196, DEC-203 |

Las pruebas siguen los mismos tres niveles de siempre —dominio, arquitectura (las once reglas de ArchUnit) e integración contra PostgreSQL real—; desde M03, además, cada módulo se prueba **por HTTP conectado como `recuca_app`**, el rol real de la aplicación, porque en septiembre apareció un defecto que solo se veía con sus privilegios (DEC-132 a DEC-135).

A ellas se añaden **38 comprobaciones sobre el esquema original** (`04_Base_de_datos\Esquema\pruebas\01_invariantes.sh`), que no usan la aplicación sino que atacan la base directamente: 26 son negativas —intentan violar una restricción y comprueban que el motor las rechaza— y 12 son controles positivos, que verifican que lo legítimo sí se acepta. Las restricciones añadidas después de agosto (V13 a V27) las cubren las pruebas de integración del backend.

---

## 3. El camino recorrido, y por qué en ese orden

El proyecto sigue el proceso completo de ingeniería de software. No se saltó ninguna etapa, y el orden no es decorativo: cada etapa cierra preguntas que la siguiente necesita respondidas.

| # | Etapa | Resultado | Estado |
|---|---|---|---|
| 1 | Levantamiento de requisitos | `Analisis_Requisitos_Recuca_v3.1` | ✅ |
| 2 | Reglas de negocio | `ReglasNegocio` — 21 reglas | ✅ |
| 3 | Casos de uso | `Catalogo_Casos_de_Uso` + 14 archivos de módulo | ✅ |
| 4 | Modelo de dominio | `ModeloDominio_Recuca_Bloque1..4` | ✅ |
| 5 | Arquitectura | `Arquitectura.md` | ✅ |
| 6 | Modelo entidad-relación | `MER_Recuca_Parte1..3` | ✅ |
| 7 | Stack tecnológico | `StackTecnologico_Recuca` | ✅ |
| 8 | Despliegue y respaldos | `Despliegue_y_Respaldos_Recuca` | ✅ |
| 9 | Esquema físico | `Esquema\recuca_esquema_fisico_v2.sql` | ✅ |
| 10 | Diccionario de datos | `Diccionario_Datos_Recuca_v2.0` | ✅ |
| 11 | **Construcción del backend** | `07_Construcción\recuca-app\backend` | ✅ Ocho módulos del ciclo y M15 |
| 12 | Frontend | `07_Construcción\recuca-app\frontend` | ✅ Todas las pantallas de esos módulos |
| 13 | Pruebas de aceptación | Revisión a mano de Sofía en el navegador, módulo por módulo | ✅ Confirmada el 12 nov 2026 |
| 14 | Despliegue | `05_Infraestructura` | ⬜ Pendiente (ver §11) |

**Por qué el modelo de dominio va antes que el MER.** El modelo de dominio pregunta *qué existe en el negocio*; el MER pregunta *cómo se guarda*. Hacerlo al revés lleva a que la estructura de tablas determine el vocabulario del negocio, que es como se acaba con un sistema donde nadie entiende por qué un campo se llama como se llama. El modelo de dominio de Recuca dejó al descubierto doce preguntas que nadie había hecho —resueltas en DEC-021 a DEC-031— y ninguna habría aparecido dibujando tablas.

**Por qué el stack va antes que el esquema físico.** El esquema usa cinco cosas que solo PostgreSQL tiene. Escribirlo antes de decidir el motor habría significado o bien escribirlo dos veces, o bien decidir el motor sin decirlo.

---

## 4. Decisiones de tecnología

Cada apartado sigue el mismo formato: qué se eligió, por qué, qué se descartó y dónde está la decisión completa.

### 4.1 Backend — Java 21 y Spring Boot 4.1 · DEC-041

**Por qué Java 21 y no la versión más nueva.** Java 21 es LTS, con actualizaciones de seguridad garantizadas durante años. Recuca conserva información de forma **indefinida** (DEC-014, y el Decreto 1072 de 2015 art. 2.2.4.6.13 exige veinte años para los documentos del SG-SST). Para un sistema con esa vida útil y un solo desarrollador, la estabilidad del soporte vale más que las novedades del lenguaje.

**Por qué Spring Boot.** Es el estándar de ingeniería del proyecto (`Arquitectura.md` §1). No se evaluaron alternativas de backend porque la restricción venía dada.

### 4.2 Base de datos — PostgreSQL 18 · DEC-041

No se eligió por costumbre. El esquema de Recuca necesita cinco capacidades concretas, y cada una resuelve un requisito real:

| Capacidad | Qué resuelve |
|---|---|
| `citext` | El correo de acceso es único sin importar mayúsculas (RF-USR-01, DEC-015) |
| Índices únicos parciales | 17 en uso: un solo periodo laboral vigente por empleado, una sola versión vigente por plantilla, una sola cuenta administradora principal |
| `EXCLUDE USING gist` | Impide dos contratos vigentes traslapados **en el motor**, no en el código (INV-CON-02, DEC-050) |
| `pgcrypto` | Cifrado por columna de los datos de salud, categoría sensible bajo la Ley 1581 de 2012 art. 5 |
| Particionado por rango | La bitácora de auditoría crece sin límite y se conserva indefinidamente |

**Alternativas descartadas.** MySQL 8 no ofrece índices únicos parciales, que el modelo usa en diecisiete sitios; replicarlos exigiría disparadores, es decir, mover al código lo que el motor hace mejor. SQL Server y Oracle añaden costo de licencia sin resolver ningún problema del proyecto.

**Por qué la 18 y no la 19.** La 19 estaba en beta. Un sistema que conserva datos veinte años no estrena versiones mayores de su motor.

### 4.3 Frontend — Angular 22 · DEC-041

**El criterio decisivo fue la experiencia previa.** Con un solo desarrollador, el marco que ya se conoce ahorra más tiempo que cualquier ventaja técnica marginal de otro. Angular encaja además con formularios extensos —el Anexo D tiene más de cuarenta campos— y con un backend en Clean Architecture.

**Alternativa evaluada y descartada: Thymeleaf con renderizado en servidor.** Habría eliminado la API REST y el despliegue separado, lo que es una reducción de trabajo real y no menor. Se descartó porque el conocimiento previo de Angular inclina el balance.

### 4.4 Alojamiento — Railway, plan Hobby · DEC-042

Entre 12 y 20 USD al mes. El factor determinante en la comparación fue la **recuperación a un punto en el tiempo**: poder restaurar la base al estado que tenía en un instante concreto, no solo al último respaldo. Para un sistema con datos de veinte años de retención legal, esa diferencia es la que separa perder una hora de trabajo de perder un día.

El análisis completo está en `Despliegue_y_Respaldos_Recuca`.

### 4.5 Respaldos — esquema abuelo-padre-hijo local · DEC-043

Cifrado AES-256 y credenciales protegidas con DPAPI. Los tres scripts de PowerShell están en `Scripts_Respaldo\`, e incluyen uno de **verificación de restauración**: un respaldo que nadie ha probado restaurar no es un respaldo, es una suposición.

---

## 5. Decisiones de arquitectura

### 5.1 Monolito modular en Clean Architecture, no microservicios

**Decisión.** Una sola aplicación desplegable, dividida internamente en módulos que corresponden uno a uno con los contextos delimitados del negocio.

**Por qué no microservicios.** Los trece módulos serían trece despliegues, trece conjuntos de registros y trece puntos de fallo de red que hoy son llamadas a métodos. Con un solo desarrollador, eso no es escalabilidad: es carga operativa sin contrapartida. Recuca tiene decenas de usuarios, no millones.

**Por qué modular de todos modos.** Un monolito sin fronteras internas se convierte en una maraña en la que cambiar el módulo de contratos rompe el de asistencia. Las fronteras están declaradas en `Arquitectura.md` §3 y —esto es lo importante— **se verifican automáticamente** (sección 5.3).

### 5.2 Un módulo Maven por contexto delimitado · DEC-057

**El problema.** «Modular» es una intención hasta que algo la hace cumplir. En un proyecto de un solo módulo, nada impide que el controlador consulte la base de datos directamente ni que el dominio importe JPA.

**La decisión.** Tres módulos Maven, y los módulos siguientes se añaden con la misma forma:

| Módulo | Qué contiene | Dependencias |
|---|---|---|
| `recuca-compartido` | Tipos, errores y puertos que varios contextos necesitan | **Ninguna** |
| `recuca-seguridad` | M01: dominio y casos de uso | Solo `recuca-compartido` |
| `recuca-arranque` | Adaptadores, migraciones, configuración | Spring, JPA, PostgreSQL |

**Detalle que sustenta lo anterior:** el `pom.xml` padre **no hereda** de `spring-boot-starter-parent`. Heredarlo metería Spring en el classpath de todos los módulos y la regla «el dominio no conoce Spring» dejaría de ser verificable. Spring entra como BOM importado, y solo el módulo de arranque lo declara.

**Consecuencia asumida.** Los casos de uso no llevan `@Service` y se declaran a mano en `ConfiguracionDeCasosDeUso`. Es más verboso. A cambio, las 26 pruebas de dominio corren en tres décimas de segundo porque no levantan Spring ni base de datos.

### 5.3 Las reglas de arquitectura se prueban, no se enuncian · DEC-058

**El problema que resuelve.** Una regla que solo vive en un documento se incumple sin que nadie lo note: basta que alguien con prisa añada un `import` y el compilador no dice nada. Seis meses después, la arquitectura del documento y la del código no se parecen.

**La decisión.** Once reglas de `Arquitectura.md` están escritas como pruebas ejecutables con ArchUnit. Si alguien las viola, **la construcción del proyecto falla**:

1. El dominio no conoce Spring.
2. El dominio no conoce JPA ni ninguna tecnología de persistencia.
3. La capa de aplicación no conoce Spring ni la web.
4. Ni el dominio ni la aplicación dependen de la infraestructura.
5. Los controladores no hablan directamente con los repositorios JPA.
6. Las entidades JPA no salen de la capa de persistencia.
7. Nadie pide la hora al sistema fuera de la capa externa.
8. **Los contextos delimitados no se conocen entre sí**: M02 no depende de M01 ni al revés.
9. **Los módulos de contexto solo tienen dominio y aplicación**: no se puede crear un paquete que escape a las demás reglas.
10. **Los controladores no se saltan el caso de uso** inyectándose el repositorio.
11. **Las reglas se aplican sobre algo**: los cuatro módulos están realmente en el conjunto que se comprueba.

**La séptima merece explicación.** Prohibir la llamada directa al reloj es lo que hace comprobables todas las reglas que dependen del tiempo. La caducidad de la credencial inicial a los treinta días (RF-USR-13) se prueba en milisegundos porque el instante entra como parámetro; con la llamada incrustada en el código, probarla exigiría esperar treinta días.

**Las cuatro últimas se añadieron al empezar M02**, y las cuatro nacieron de la misma pregunta: *¿esta regla comprueba de verdad lo que dice?* La octava era la más importante y la que faltaba —que M01 y M02 no se conozcan lo garantizaba el `pom.xml`, pero añadir cuatro líneas de dependencia compilaba y las siete pruebas seguían en verde—. La undécima es la más incómoda de explicar y la más necesaria: una regla escrita con `noClasses()` es **vacuamente cierta** si el conjunto que examina está vacío, de modo que un cambio de empaquetado podía dejar un módulo fuera y todas las reglas seguirían pasando mientras ese módulo se degradaba.

Es, en la práctica, la respuesta a «¿cómo sabemos que la arquitectura documentada es la que está implementada?». Se ejecuta `mvn test`.

### 5.4 Un esquema PostgreSQL por contexto

Los catorce esquemas de la base reflejan los contextos del dominio. No es cosmético: hace que la frontera entre módulos sea visible también en la base, y que una consulta que cruza contextos sea evidente al leerla en vez de pasar desapercibida entre ochenta y tres tablas planas.

---

## 6. Decisiones de modelo de datos

### 6.1 Once criterios de traducción, aplicados sin excepción

El paso del modelo de dominio al modelo relacional siguió once criterios explícitos (C1 a C11), definidos en `MER_Recuca_Parte1` §3 y aplicados en la Parte 2. Los cuatro con más consecuencias:

**C6 — El sistema no elimina físicamente ninguna información (RN-19).** No hay `DELETE` en el modelo. Lo que la interfaz llama «eliminar» es siempre lógico: el elemento deja de mostrarse y sigue existiendo. Esto no es una preferencia: es el Decreto 1072 de 2015, que exige veinte años de conservación para los documentos del SG-SST.

Tres excepciones, documentadas y acotadas (DEC-055): las contraseñas anteriores más allá de las cinco que exige RF-USR-08, los avisos de vencimiento ya emitidos y las sesiones cerradas. Ninguna es información de negocio; las tres son material operativo cuya conservación indefinida aumentaría la exposición sin aportar nada.

**C9 — Los archivos viven fuera de la base de datos.** En la base están la ruta, el nombre original, el formato, el tamaño y el hash del contenido. El archivo está en almacenamiento de objetos. Guardar archivos dentro de la base infla los respaldos hasta hacerlos inmanejables y convierte cada consulta en un problema de memoria.

**C10 — Los datos de salud se cifran por columna.** Ocho columnas —resultados de evaluaciones médicas, conceptos de aptitud, tamizajes, código de enfermedad, hábitos de vida— se guardan cifradas con `pgcrypto`. Son categoría sensible bajo la Ley 1581 de 2012 art. 5. Las columnas ya existen cifradas en el esquema. **La clave no debe vivir en la base ni en el código**: se resolverá contra un gestor de secretos externo, igual que las credenciales. Esa parte está decidida y documentada pero **todavía no implementada**, porque el cifrado se ejercita al construir M10 y ese módulo aún no existe; conviene no darla por hecha hasta entonces.

**C11 — Lo derivable no se almacena (RN-21).** El MER identifica ocho datos derivables. Los cuatro más visibles: el área de un empleado se deriva de su cargo; el tipo de contrato, del contrato vigente; la fecha de ingreso, del periodo laboral vigente; la edad, de la fecha de nacimiento. Ninguno tiene columna: se calculan al consultarlos, y los que varios módulos necesitan están publicados en las cinco vistas del esquema `reportes`.

**Por qué esto importa.** Un empleado con cargo «Mesero» y área «Contabilidad» no describe ninguna situación real, pero un modelo con dos copias del área lo permite. Y la divergencia entre copias no se manifiesta como un error visible: se manifiesta como un reporte por área que no cuadra, meses después, cuando ya nadie recuerda qué lo causó.

### 6.2 Las reglas las hace cumplir el motor, no el código

Es el criterio que más consecuencias tiene y el más fácil de defender:

| Qué se garantiza | Origen | Cómo se hace cumplir |
|---|---|---|
| Cédula única | RN-01 | Índice único sobre `citext` |
| Un solo periodo laboral vigente por empleado | INV-PER-01 | Índice único **parcial** |
| Una sola cuenta administradora principal | RN-06, INV-CTA-08 | Índice único parcial sobre expresión |
| Sin contratos vigentes traslapados | INV-CON-02 | `EXCLUDE USING gist` sobre rango de fechas |
| Una sola versión vigente por plantilla de contrato | INV-PLA-02 | Índice único parcial |
| La cuenta de respaldo no tiene empleado | RF-USR-16 | `CHECK` bicondicional |

**Sobre la columna «Origen».** Algunas garantías vienen del catálogo de reglas de negocio (`RN-nn`) y otras de las invariantes del modelo de dominio (`INV-xxx-nn`). No son lo mismo y conviene no confundirlas: una regla de negocio la enuncia el cliente y está en `ReglasNegocio`; una invariante la descubre el modelado y está en el MER. Las dos son obligatorias, pero solo las primeras se pueden discutir con Recuca.

**El argumento.** Una regla implementada solo en el código se cumple mientras todos los caminos de escritura la respeten. Basta un proceso de carga, una corrección manual o un módulo futuro escrito con prisa para saltársela, y el dato inconsistente entra sin que nadie lo note. Una restricción en el motor **no se puede saltar**: ni desde la aplicación, ni desde una consola SQL, ni por accidente.

Las seis reglas anteriores se verificaron con pruebas negativas —intentar violarlas y comprobar que la base las rechaza— en `04_Base_de_datos\Esquema\pruebas\01_invariantes.sh`.

### 6.3 El diccionario de datos se genera, no se escribe

`Diccionario_Datos_Recuca_v2.0` no se redactó a mano: se genera desde el catálogo de PostgreSQL, leyendo los comentarios de cada tabla y cada columna con los scripts `gen_dicc_v2.py` y `gen_md_v2.py`.

**Por qué.** Un diccionario escrito a mano empieza a mentir en la primera modificación del esquema que alguien olvide reflejar, y a partir de ahí nadie sabe qué parte es cierta. Generado desde la base, **no puede divergir**: si el esquema cambia y el documento no, es que nadie lo regeneró, y eso se ve. Las 690 columnas tienen comentario, y una prueba automatizada verifica que sigan teniéndolo.

Lo mismo aplica a los quince diagramas entidad-relación: se generan desde el catálogo con `gen_mer.py`. Sus fuentes están en `Diagramas\fuente\`.

---

## 7. Decisiones de seguridad

Todas siguen las prácticas OWASP, que `Arquitectura.md` §6 fija como obligatorias.

### 7.1 Ningún secreto en el código, la configuración ni el repositorio

Lo exigen RF-USR-14 y RF-USR-16 de forma expresa, y OWASP A07 lo respalda. Alcanza a las credenciales de la base, las de Hikvision, las de la cuenta administradora de respaldo y la clave de cifrado de los datos de salud.

En la práctica: `application.yml` **no contiene ni un valor sensible**; todos llegan por variable de entorno. El archivo `.env` está excluido del control de versiones y hay una plantilla `.env.ejemplo` sin valores.

### 7.2 Tres roles de base de datos con permisos distintos · DEC-055

| Rol | Permisos | Para qué |
|---|---|---|
| `recuca_migracion` | Dueño del esquema, DDL completo | Flyway, y nada más |
| `recuca_app` | SELECT, INSERT, UPDATE. **DELETE solo en tres tablas** | La aplicación |
| `recuca_lectura` | SELECT | Reportes y consultas externas |

**El argumento.** Aunque la aplicación quedara comprometida, no puede alterar su propia estructura, quitarse una restricción ni borrar la bitácora: **no es dueña de nada**. Es la diferencia entre un incidente acotado y la pérdida de la trazabilidad completa.

### 7.3 La bitácora es de solo inserción

Nadie puede modificar ni borrar un asiento de auditoría, ni siquiera la aplicación. Y se registran también los **intentos fallidos**, no solo los éxitos. Lo exigen RF-USR-09 —que obliga a registrar el bloqueo en la auditoría— y RN-07 de forma transversal; sin ello, un ataque de fuerza bruta sería invisible en la bitácora.

Para que eso funcione, el asiento se escribe en su **propia transacción** (DEC-060). Si compartiera la del caso de uso, la excepción que lanza un intento fallido retrocedería también el asiento, y el sistema no dejaría rastro justo de lo que más interesa vigilar.

**Ningún asiento contiene contraseñas, hashes ni tokens**, ni siquiera cifrados (Anexo H). Hay una prueba automatizada que lo verifica buscando esos patrones en la bitácora.

### 7.4 Sesiones con token opaco, no JWT · DEC-059

**Qué se hizo.** Token de 256 bits de entropía, entregado una sola vez. En la base se guarda su huella SHA-256; el token en claro nunca se persiste.

**Por qué no JWT, que es lo habitual.** RF-USR-10 exige invalidar la sesión **en el servidor** al cerrar sesión, y RF-USR-11 cerrar de inmediato las sesiones activas al registrar un retiro. Un JWT sigue siendo válido hasta que expira, de modo que cumplir esos dos requisitos obligaría a mantener una lista de revocados consultada en cada petición: exactamente la tabla de sesiones que ya existe, más un token descifrable que no aporta nada.

**Por qué la huella y no el token.** Un volcado de la tabla de sesiones con tokens en claro es suplantación inmediata de todas las sesiones abiertas. Con la huella, ese mismo volcado no sirve para entrar.

### 7.5 Política de contraseñas — y lo que deliberadamente NO exige · DEC-064

RF-USR-08 fija cuatro reglas: mínimo doce caracteres, no figurar en listas de contraseñas filtradas, no repetir las cinco anteriores y no coincidir con el documento del titular.

**No se exige mezclar mayúsculas, dígitos y símbolos, y es deliberado.** Las guías vigentes —NIST SP 800-63B— desaconsejan esas reglas de composición: no aumentan la entropía real y empujan a patrones predecibles del tipo `Recuca2026!`, que un atacante prueba antes que una cadena aleatoria de la misma longitud.

Se documenta porque es un cambio silencioso en potencia: si alguien añade «debe incluir un número y un símbolo» creyendo que refuerza la política, estará contradiciendo esta decisión sin saberlo.

### 7.6 Un mensaje idéntico para credenciales inválidas

Cuando el correo no existe y cuando la contraseña es incorrecta, el sistema responde **exactamente lo mismo**. Distinguirlos convertiría el formulario de acceso en un oráculo que confirma qué correos están registrados (OWASP A07). Hay una prueba automatizada que compara ambos mensajes.

---

## 8. Cómo se sabe que lo construido funciona

### 8.1 Las pruebas de integración usan PostgreSQL real, no una base en memoria

**Es una decisión, no una comodidad.** El esquema depende de `citext`, `EXCLUDE USING gist`, índices únicos parciales, particionado y `daterange`. Una prueba contra H2 pasaría en verde **sin haber ejercitado ninguna de las restricciones que sostienen las reglas de negocio**.

Eso es peor que no probar: da confianza sin fundamento. Testcontainers levanta un PostgreSQL real, aplica las veintinueve migraciones y ejecuta las pruebas contra él.

### 8.2 Las migraciones se verifican contra el diccionario

Una prueba comprueba que la base creada tenga los 14 esquemas, las 83 tablas y las 4 extensiones, y que **ninguna columna quede sin comentario**. Es la prueba que evita la avería más silenciosa de todas: que el documento de diseño diga una cosa y la base creada diga otra.

### 8.3 Defectos encontrados y corregidos

Vale la pena documentarlos porque muestran que los controles funcionan.

**Durante el diseño del esquema** se detectaron seis defectos de documentación y uno de modelado, registrados en DEC-056. El de modelado: la restricción de la cuenta de respaldo estaba escrita como implicación y dejaba pasar una cuenta de respaldo **con** empleado asociado, que es justo lo que RF-USR-16 prohíbe.

**Durante la construcción** aparecieron dos que ninguna revisión sobre documento había encontrado, porque solo se ven ejecutando:

1. **Hueco de privilegios en la bitácora.** El script revocaba `UPDATE` sobre la tabla de auditoría, pero no sobre sus particiones. Una sentencia dirigida a la partición se valida contra el permiso de la partición, no del padre: la aplicación **podía modificar la bitácora** pese a la revocación. Corregido, y además se añadió una función que es el único camino admitido para crear particiones nuevas, porque sin ella el invariante volvería a romperse solo el 1 de enero.

2. **Valores fuera del dominio permitido en la auditoría.** El código escribía `AUTENTICACION` en una columna restringida a tres valores. Corregido sustituyendo las cadenas por una enumeración, de modo que un valor inválido deje de compilar en vez de fallar al guardar.

**Y uno de trazabilidad, encontrado al redactar este documento:** el código referenciaba `CU-002` para el cambio de contraseña, cuando `CU-002` es cerrar sesión y el cambio de contraseña es `CU-129`. Corregido en las cinco referencias afectadas.

---

## 9. Mapa de archivos — dónde está cada cosa

Todo vive en `C:\Users\recur\Downloads\RECUCA`, **organizado en ocho carpetas que
siguen el orden del proceso de ingeniería**: cada una contiene el resultado de una etapa, y
leerlas en orden es recorrer el proyecto desde la primera pregunta hasta el código.

```
RECUCA\
├── 01_Análisis\           Qué debe hacer el sistema
├── 02_Casos_de_uso\       Cómo lo hace, caso por caso — un archivo por módulo
├── 03_Diseño\             Modelo de dominio, arquitectura, MER y los 41 diagramas
├── 04_Base_de_datos\      Diccionario de datos y el esquema físico original
├── 05_Infraestructura\    Stack, despliegue, respaldos y sus guiones
├── 06_Decisiones\         Las 207 decisiones; se empieza por Indice_de_Decisiones.md
├── 07_Construcción\       El código: backend y frontend en recuca-app
└── 08_Sustentación\       Este documento
```

**Por qué numeradas.** Sin el número, el explorador las ordena alfabéticamente y
«Análisis» quedaría junto a «Base de datos» sin que nada indique cuál va antes. El número
hace que el orden de la carpeta sea el orden en que se hicieron las cosas, que es también
el orden en que conviene leerlas.

### 9.1 Carpeta `01_Análisis\` — qué debe hacer el sistema

| Archivo | Qué contiene | Cuándo se consulta |
|---|---|---|
| `Analisis_Requisitos_Recuca_v3.1.docx` | **Documento maestro.** 120 requisitos funcionales, requisitos no funcionales, alcance y anexos A a H | Ante cualquier duda sobre qué debe hacer el sistema |
| `ReglasNegocio.md.docx` | Las 21 reglas, con su tipo, requisitos y casos de uso afectados | Al implementar una validación |
| `Glosario.md.docx` | Vocabulario del negocio | Al nombrar cualquier cosa |
| `Catalogo_Casos_de_Uso.md.docx` | Índice de los 117 casos de uso, distribución por módulo y **orden de desarrollo** | Al planificar qué sigue |
| `PreguntasPendientes.md.docx` | Preguntas abiertas hacia el cliente | En cada reunión con Recuca |

**Y los demás documentos, en la carpeta de su etapa:**

| Archivo | Carpeta | Cuándo se consulta |
|---|---|---|
| `Arquitectura.md.docx` | `03_Diseño\` | Antes de crear cualquier clase |
| `StackTecnologico_Recuca.docx` | `05_Infraestructura\` | Ante cualquier pregunta sobre herramientas o licencias |
| `Despliegue_y_Respaldos_Recuca.docx` | `05_Infraestructura\` | Al desplegar |
| `Resumen_Ejecutivo_Decisiones_Infraestructura.docx` | `05_Infraestructura\` | **Para presentar a la dirección** |
| `Decisiones.md.docx` | `06_Decisiones\` | Ante cualquier «¿por qué esto es así?» |
| `Arranque_M02_Gestion_Empleados.docx` | `07_Construcción\` | **Antes de escribir la primera línea de M02** |
| `Sustentacion_Tecnica_Recuca.docx` | `08_Sustentación\` | Al sustentar el trabajo ante un tercero |

### 9.2 Carpeta `02_Casos_de_uso\` — un archivo por módulo

Un archivo por módulo, cada caso de uso con nombre, objetivo, actores, disparador, precondiciones, flujo principal, flujos alternativos, flujos de excepción, postcondiciones, reglas aplicadas y criterios de aceptación.

| Archivo | Módulo | CU | Prioridad |
|---|---|---:|---|
| `M01_Seguridad_Usuarios.md.docx` | Seguridad y usuarios | 10 | Must |
| `M02_Gestion_Empleados.md.docx` | Gestión de empleados | 16 | Must |
| `M03_Gestion_Documental.md.docx` | Gestión documental | 11 | Must |
| `M04_Gestion_Contratos.md.docx` | Contratos | 8 | Must |
| `M05_Novedades_Tiempos.md.docx` | Novedades y tiempos | 15 | Must |
| `M07_Control_Asistencia.md.docx` | Asistencia (Hikvision) | 3 | Should |
| `M08_Seguridad_Social_PILA.md.docx` | Seguridad social (PILA) | 5 | Should |
| `M09_Capacitaciones.md.docx` | Capacitaciones | 13 | Could |
| `M10_Sistema_Gestion_SST.md.docx` | Sistema de gestión SST | 22 | Could |
| `M11_Biblioteca_Documental.md.docx` | Biblioteca documental | 4 | Must |
| `M13_Reportes.md.docx` | Reportes | 4 | Should |
| `M14_Notificaciones.md.docx` | Notificaciones | 3 | Must |
| `M15_Firma_Digital.md.docx` | Firma digital | 3 | Should |

**No existe M06.** La numeración lo salta porque ese módulo se absorbió en M05 durante el análisis. No es un archivo que falte.

### 9.3 Carpetas `03_Diseño\` y `04_Base_de_datos\` — del dominio a las tablas

| Archivo | Qué contiene |
|---|---|
| `ModeloDominio_Recuca_Bloque1..4.docx` | Modelo de dominio: agregados, entidades, objetos de valor e invariantes |
| `MER_Recuca_Parte1.docx` | **Criterios de traducción C1 a C11**, convenciones de nombres y primera parte del modelo |
| `MER_Recuca_Parte2.docx` | Entidades por contexto, aplicando los criterios de la Parte 1 |
| `MER_Recuca_Parte3_Diagramas.docx` | Los 15 diagramas MER y cómo se generan |
| `Diccionario_Datos_Recuca_v2.0.docx` | **Diccionario completo**: 83 tablas, 705 columnas, tipos, restricciones e índices |
| `Diccionario_Datos_Recuca_v2.0.md` | Lo mismo en Markdown, para búsquedas y control de versiones |

### 9.4 Carpeta `04_Base_de_datos\Esquema\` — el esquema físico

| Archivo | Qué contiene |
|---|---|
| `recuca_esquema_fisico_v2.sql` | **El esquema completo en un solo archivo.** Ejecutable de principio a fin en una base vacía |
| `01_base_empleados.sql` … `09_vistas_carga_privilegios.sql` | El mismo esquema troceado por contexto, para lectura y revisión |
| `gen_dicc_v2.py` | Extrae del catálogo de PostgreSQL la estructura y los comentarios |
| `gen_md_v2.py` | Genera el diccionario en Markdown a partir de lo anterior |
| `gen_mer.py` | Genera los quince diagramas entidad-relación desde el catálogo |
| `pruebas\00_semilla_pruebas.sql` | Datos mínimos para las pruebas del esquema |
| `pruebas\01_invariantes.sh` | **38 comprobaciones de invariantes**: 26 negativas —intentan violar una regla y comprueban que la base las rechaza— y 12 positivas, que comprueban que lo legítimo sí se acepta |

### 9.5 Carpeta `03_Diseño\Diagramas\` — 41 diagramas

`INDICE.md` describe cada uno. Las familias:

| Familia | Cuántos | Qué muestran |
|---|---:|---|
| `MER_00..15` | 15 | Modelo entidad-relación por módulo |
| `Contexto*` | 14 | Modelo de dominio de cada contexto: agregados, entidades y objetos de valor |
| `MapaContextos*` | 4 | Dependencias entre contextos y con sistemas externos |
| `CicloDeVida*` | 7 | Máquinas de estados de los agregados con transiciones restringidas |
| `DESP_01` | 1 | Piezas del despliegue |

**Los quince diagramas MER se generan, no se dibujan**, con `04_Base_de_datos\Esquema\gen_mer.py` a partir del catálogo de la base; sus fuentes `.mmd` están en `fuente\`. Si el esquema cambia y el diagrama no, el diagrama está mal y se regenera.

De los veintiséis restantes, **once también se generan** desde fuente `.mmd`: las cinco máquinas de estado derivadas de las restricciones `CHECK` del esquema —contrato, cuenta de acceso, documento del empleado, solicitud de firma y solicitud de habilitación—, los dos diagramas de clases de M09 y M10, el de despliegue y tres mapas de contexto. Los otros quince **se dibujaron a mano** y no tienen fuente: describen el dominio y las fronteras entre módulos, que no son derivables de la base.

Es la diferencia práctica que conviene tener presente: los diagramas generados no pueden quedar desactualizados sin que se note, los dibujados sí, y por eso hay que revisarlos cada vez que el diseño cambia.

### 9.6 Carpeta `07_Construcción\recuca-app\` — el código

```
recuca-app/
├── pom.xml                       Padre. Importa el BOM de Spring, no hereda de él
├── LEEME.md                      Cómo compilar y arrancar, endpoints de todos los módulos, estado
├── .env.ejemplo                  Plantilla de variables; el .env real no se versiona
├── backend/
│   ├── recuca-compartido/        Núcleo compartido. CERO dependencias
│   ├── recuca-seguridad/         M01 · dominio y aplicación, sin Spring
│   ├── recuca-empleados/         M02 · ídem
│   ├── recuca-documental/        M03 · ídem
│   ├── recuca-contratos/         M04 · ídem
│   ├── recuca-novedades/         M05 · ídem
│   ├── recuca-asistencia/        M07 · ídem
│   ├── recuca-biblioteca/        M11 · ídem
│   ├── recuca-notificaciones/    M14 · ídem
│   ├── recuca-firma/             M15 · ídem
│   ├── recuca-reportes/          M13 · solo lectura: dos puertos y ninguna entidad
│   └── recuca-arranque/          Adaptadores, controladores, persistencia, tareas programadas
│       └── src/main/resources/db/migration/    Las 27 migraciones Flyway
├── puesta_en_marcha/             Semilla del administrador y arrancar_backend.ps1. NO son migraciones
└── frontend/recuca-web/          Angular 22: nucleo/ (un servicio por módulo) y paginas/
```

La tabla que sigue usa `recuca-seguridad` como ejemplo; vale igual para cualquier módulo de negocio.

**Dónde va cada tipo de cosa** — esta es la tabla que conviene tener a mano al escribir código nuevo:

| Si va a escribir… | Va en… | Puede usar |
|---|---|---|
| Una regla de negocio, un agregado, un objeto de valor | `recuca-seguridad/…/dominio/` | Solo Java y `recuca-compartido` |
| Un caso de uso | `recuca-seguridad/…/aplicacion/casodeuso/` | Dominio y puertos |
| La declaración de algo que el dominio necesita del exterior | `recuca-seguridad/…/aplicacion/puerto/` | Solo tipos del dominio |
| Un repositorio, una entidad JPA | `recuca-arranque/…/persistencia/` | Todo |
| Un controlador REST | `recuca-arranque/…/web/` | Casos de uso, **nunca repositorios** |
| Un adaptador de un puerto | `recuca-arranque/…/adaptador/` | Todo |
| Un cambio de esquema | Una migración **nueva** en `db/migration/` | — |
| Algo que dos contextos necesitan | `recuca-compartido/` | Nada |

**Las migraciones nunca se editan una vez aplicadas.** Flyway guarda la suma de verificación de cada archivo y el arranque falla si un archivo ya aplicado cambió. Un cambio de esquema es siempre una migración nueva. No es una convención: es un mecanismo.

### 9.7 Carpeta `06_Decisiones\` — el porqué de todo

| Archivo | Qué contiene |
|---|---|
| `Indice_de_Decisiones.md` | **La puerta de entrada.** Las 207 decisiones, una fila cada una, agrupadas por bloque; dice dónde está el texto completo de cada una, cuáles ya no están vigentes y qué queda pendiente (hoy, nada). El número de una decisión nueva se toma de aquí |
| `Decisiones.md` y su `.docx` | El registro consolidado: el texto completo de las 207 decisiones, con contexto, alternativas, decisión y consecuencias. DEC-001 a DEC-081 se escribieron ahí directamente; desde DEC-082 reúne, copiados sin redactar de nuevo, los extractos de cada tanda (completado el 12 nov) |
| `Extractos_por_tanda\` | DEC-057 a DEC-102, en `.docx`, agrupadas por el momento en que se tomaron |
| `Decisiones_DEC-nnn….md` | DEC-103 en adelante, un extracto en Markdown por tanda |

**Si dos fuentes discrepan, manda el extracto de la tanda** sobre qué dice una decisión, y el índice sobre cuáles existen y si siguen vigentes.

### 9.8 Carpeta `05_Infraestructura\Scripts_Respaldo\`

| Archivo | Qué hace |
|---|---|
| `respaldo-bd.ps1` | Respaldo de la base con esquema abuelo-padre-hijo y cifrado AES-256 |
| `respaldo-archivos.ps1` | Respaldo del almacenamiento de archivos |
| `verificar-restauracion.ps1` | **Restaura un respaldo y verifica que sirve.** Sin esto, un respaldo es una suposición |

---

## 10. Trazabilidad — cómo se sigue un requisito hasta el código

Es la pregunta que suele aparecer en una revisión: *«¿cómo sé que el requisito X está implementado?»*. La cadena es esta, y se puede recorrer en ambos sentidos.

**Ejemplo con RF-USR-09** (bloqueo tras intentos fallidos):

| Paso | Dónde | Qué dice |
|---|---|---|
| Requisito | `Analisis_Requisitos_Recuca_v3.1` | «Bloquear temporalmente la cuenta tras un número configurable de intentos fallidos de autenticación (propuesto: 5 intentos, bloqueo de 15 minutos), registrando el evento en la auditoría y notificando al administrador» |
| Regla | `ReglasNegocio` | RN-07 obliga a auditar el evento con usuario, fecha y hora |
| Caso de uso | `M01_Seguridad_Usuarios`, CU-001 | Flujo de excepción correspondiente |
| Modelo de dominio | `ContextoSeguridad.png` | Objeto de valor del bloqueo dentro del agregado `CuentaAcceso` |
| Esquema | `Diccionario_Datos_Recuca_v2.0`, `seguridad.cuenta_acceso` | Columnas `intentos_fallidos` y `bloqueada_hasta` |
| Migración | `V3__contexto_seguridad_y_compartido.sql` | Las crea, con su comentario y la restricción `intentos_fallidos >= 0` |
| Dominio | `Bloqueo.java`, `CuentaAcceso.java` | La regla, sin base de datos ni Spring |
| Caso de uso | `AutenticarCuenta.java` | La aplica y audita el evento |
| Prueba | `CuentaAccesoTest`, bloque «RF-USR-09» | Cuatro fallos no bloquean, el quinto sí, expira a los 15 minutos |
| Prueba de integración | `AutenticacionTest`, prueba 10 | Lo mismo contra PostgreSQL real |

**Cada tabla y cada columna del esquema lleva escrito en su comentario el requisito que la justifica**, y ese comentario es el que aparece en el diccionario. Es decir: la trazabilidad no es un documento aparte que hay que mantener sincronizado, **está dentro de la base de datos**.

---

## 11. Lo que falta, y en qué orden

### 11.1 Lo que se construyó, y en qué orden

El orden de `Catalogo_Casos_de_Uso` §7 se ajustó dos veces, cada una con su decisión: DEC-097 recortó el alcance del ciclo a ocho módulos, y DEC-147 y DEC-171 reordenaron el bloque 2. M15 no estaba en el recorte y se adelantó porque M04 y M10 lo esperaban (DEC-185).

| Orden real | Módulo | Cerrado |
|---|---|---|
| 1 | M01 · Seguridad | Agosto |
| 2 | M02 · Empleados | 26 ago (backend) · 22 sep (frontend) |
| 3 | M03 · Gestión documental | 23 sep |
| 4 | M04 · Contratos (simplificado) | 23 sep |
| 5 | M14 · Notificaciones | 23 sep |
| 6 | M05 · Novedades y tiempos | 24 sep |
| 7 | M07 · Asistencia | 1 oct |
| 8 | M15 · Firma digital | 19 oct |
| 9 | M11 · Biblioteca documental | 19 oct |
| — | Ampliaciones a pedido de Sofía (periodo de prueba, «Otro», alertas de atraso, RGH-008) | 9 nov |
| 10 | M13 · Reportes de asistencia y de ausentismos, sin exportar | 17 nov |
| 11 | M09 · Capacitaciones, con QR y correo real (DEC-205) | 23 nov (verificado en vivo el 30 nov) |
| — | Copia propia del PDF firmado (DEC-206) | 27 nov |
| — | CU-018 completo: consulta de cada vínculo cerrado y carga después del retiro (DEC-207) | 1 dic |
| — | Ficha solo con el vínculo vigente y días dentro del rango (DEC-208) | 2 dic |
| — | Firma ubicada por el firmante y correos de producción (DEC-209) | 2 dic |

### 11.2 Lo que queda fuera de este ciclo, a propósito

- **La exportación de reportes (CU-118-A)**, por decisión de Sofía (DEC-204): la exportación que la empresa necesita ya la da la caracterización de ausentismo RGH-008. Los reportes de asistencia y de ausentismos (CU-116, CU-117) sí están construidos, en pantalla. CU-115 (vencimientos) sigue opcional.
- **M08 y M10**, cubiertos con la biblioteca por decisión de Sofía (DEC-203): no se construyen como módulos. Sus tablas existen y están vacías.
- **CU-109 FA-03 y FA-04 de M11** (exportar e importar carpetas completas, la migración desde Google Drive).
- **CU-059 en el backend**: las horas trabajadas se calculan en pantalla.

### 11.3 Dependencias externas — resueltas las tres

| Pendiente | Cómo se resolvió |
|---|---|
| Proveedor y costos de firma digital (M15) | OpenSign autoalojado en vez de Viafirma, **por el costo de Viafirma**: volumen mensual mínimo sin verificar y un redondeo que multiplicaba el costo (DEC-183, DEC-185) |
| API de Hikvision (M07) | Hik-Connect for Teams OpenAPI, por la nube de Hikvision, porque el terminal no es alcanzable desde donde corre el backend (DEC-172 a DEC-178) |
| Aceptación del alcance de SST (M10) | Firmada, antes del 12 de noviembre de 2026; M10 quedó cubierto con la biblioteca (DEC-203) |

El puerto de firma digital que esta sección pedía declarar antes de empezar M15 se declaró (`ProveedorDeFirmaDigital`): cambiar de OpenSign a otro proveedor es escribir un adaptador nuevo, sin tocar el dominio.

### 11.4 Lo que falta para producción

1. **Despliegue**: gestor de secretos, base gestionada y almacenamiento de archivos (`05_Infraestructura`).
2. **Gotenberg y su variable `RECUCA_GOTENBERG_URL`**: sin ella el backend no arranca (DEC-202).
3. **Una instancia propia de OpenSign**: la de desarrollo está versionada en `puesta_en_marcha/opensign/`, pero usa certificado de prueba, MailHog e imágenes sin versión fija.
4. **La fusión de `develop` a `main`**, que DEC-154 retiene hasta que Sofía la autorice.
5. **Una cuenta de correo propia para el SMTP** (`RECUCA_SMTP_*`). En desarrollo se usa una cuenta de Gmail con contraseña de aplicación, que Google puede revocar.

---

## 12. Resumen para la dirección

**Qué se ha hecho.** El análisis y el diseño están cerrados: 120 requisitos, 21 reglas de negocio, 117 casos de uso especificados y un modelo de datos de 78 tablas (83 en la base actual). **Los ocho módulos comprometidos para este ciclo están construidos** —seguridad, empleados, gestión documental, contratos, novedades y tiempos, asistencia con Hikvision, biblioteca documental y notificaciones— **y además la firma digital, los reportes de asistencia y de ausentismos y las capacitaciones**, con backend, pantallas y 619 pruebas automatizadas en verde. El sistema envía correo real (convocatorias con QR, credenciales, recuperación de contraseña e invitaciones a firmar). M04 quedó completo, con plantillas en Word, y SST y PILA quedaron cubiertos con la biblioteca. Sofía revisó a mano cada módulo contra el sistema real, incluida una firma de punta a punta; los reportes, del 17 de noviembre, están pendientes de su revisión. Las capacitaciones se verificaron en vivo con ella entre el 23 y el 30 de noviembre.

**Qué distingue este trabajo de una implementación al uso.**

- **Cada decisión está registrada con sus alternativas**: 207 decisiones numeradas que se pueden auditar una por una, con un índice que dice cuáles siguen vigentes.
- **Las reglas de negocio las hace cumplir la base de datos**, no el código. Un dato inconsistente no puede entrar, venga por donde venga.
- **La arquitectura documentada es verificable**: once reglas se comprueban solas en cada compilación, incluida la frontera entre módulos.
- **La documentación no puede mentir**: el diccionario de datos y los diagramas MER se generan desde la base.
- **Se evitó un costo recurrente**: el modelo de cobro de Viafirma, sustituido por OpenSign autoalojado.

**Qué falta.** Desplegar en producción (secretos, Gotenberg, instancia propia de OpenSign, cuenta de correo propia) y fusionar `develop` a `main` cuando Sofía lo autorice. No queda ningún módulo por construir ni ninguna dependencia externa abierta.

---

## Anexo · Cómo se verificó este documento

Ninguna cifra de este documento se escribió de memoria. Todas se comprobaron contra su fuente antes de publicarlo:

| Tipo de dato | Cómo se comprobó |
|---|---|
| Requisitos, reglas, casos de uso, módulos | Conteo directo sobre los documentos de análisis |
| Tablas, columnas, restricciones, índices, vistas | Consultas al catálogo de la base con el esquema aplicado |
| Clases, líneas de código, migraciones | Conteo sobre el repositorio |
| Pruebas | Informes de ejecución de la suite |
| Nombres de archivo | Listado de la carpeta real |
| Referencias a requisitos y decisiones | Lectura del texto citado, uno por uno |

La revisión encontró **once errores y once imprecisiones** en el borrador, todos corregidos. Vale la pena nombrar los tres de más peso, porque tres de ellos no nacieron aquí sino en documentos anteriores, y quedaron corregidos también en su origen:

1. **El número de requisitos funcionales era 120, no 117.** Tres requisitos de SST viven en una tabla con formato distinto y se escapaban al contarlos.
2. **Tres invariantes del modelo estaban citadas como reglas de negocio que tratan de otra cosa.** El no traslape de contratos se atribuía a RN-09, que habla del acceso del empleado a su historial de asistencia. El error venía de `DEC-050` y del script de pruebas del esquema; se corrigió en los tres sitios.
3. **El recuento de pruebas omitía las de migraciones.** Son 53, no 47.

Se deja constancia porque es la respuesta honesta a «¿y cómo sé que este documento es fiable?»: no lo es por estar bien escrito, sino porque se contrastó y porque los errores que aparecieron están dichos.

### Segunda revisión · versión 2.0

Al completar M01 apareció un error de otra clase, y merece quedar registrado porque no era un dato mal contado sino una decisión mal tomada:

**Se había decidido lo contrario de lo que la especificación ya establecía.** La decisión DEC-063 estableció que cambiar la contraseña cerrara todas las sesiones del usuario. Suena razonable y las pruebas pasaban en verde. Pero CU-129 ya lo había resuelto en sentido contrario, con argumento propio: el cambio de contraseña **no** cierra las demás sesiones, porque el usuario acaba de acreditar su identidad tecleando su contraseña actual; el que sí las cierra es CU-128, donde el usuario solo demostró tener acceso a su buzón.

DEC-063 quedó anulada por DEC-065 y el código se corrigió. La lección es la que conviene llevarse: **unas pruebas verdes solo demuestran que el código hace lo que el programador creyó, no que sea lo acordado.** La especificación de un caso de uso se lee antes de implementarlo.

También se corrigieron, en el mismo repaso, la contradicción del catálogo sobre los casos anulados y los siete diagramas que faltaban.

### Tercera revisión · el mismo error, otra vez

Al verificar la versión 2.0 apareció **el mismo patrón por segunda vez**, y por eso conviene dejarlo escrito con nombre propio.

`AutenticarCuenta` comprobaba si la cuenta estaba bloqueada **antes** de validar la contraseña. Parece lo sensato —ahorra una verificación de hash costosa— y así estaba escrito, con su comentario justificándolo. Pero CU-001 fija expresamente el orden inverso, y explica por qué:

> «Las credenciales se validan antes de revelar el estado de la cuenta. Informar "cuenta bloqueada" ante una contraseña errónea confirmaría que ese correo existe, que es el vector de enumeración que RF-USR-06 prohíbe.»

El argumento de la especificación es mejor que el del código: el ahorro de una verificación de hash dura quince minutos, mientras que confirmar qué correos están registrados no caduca nunca. Se corrigió el orden y se añadió una prueba que comprueba que una cuenta bloqueada responde exactamente lo mismo que un correo inexistente cuando la contraseña es errónea.

**Es la segunda vez en dos revisiones que el mismo tipo de error se cuela**, y la conclusión práctica ya no es una anécdota sino una regla de trabajo: **antes de implementar un caso de uso hay que leer su especificación completa, incluidas sus notas de diseño**, que es donde suele estar el razonamiento que uno está a punto de repetir peor. Las notas de CU-001 y CU-129 existían desde julio; en ambos casos el código tardó semanas en enterarse.

En la misma revisión se cerraron otros tres huecos que ninguna prueba cubría: CU-129 no notificaba al titular el cambio de contraseña, la expiración de sesión no se auditaba como tal, y CU-128 no tenía la limitación de tasa que su FE-05 exige. Y se registró como DEC-071 una desviación consciente que hasta entonces solo vivía en un comentario del código: CU-133 recibe la credencial de la cuenta de respaldo en vez de generarla y enviarla, porque el canal de correo aún no existe.

### Cuarta revisión · al preparar el arranque de M02

La preparación del módulo siguiente obligó a releer la especificación de M02 con la
misma lupa con que se había leído la de M01, y aparecieron **tres huecos de
especificación** que ninguna prueba habría detectado, porque no eran errores de código
sino ausencias en el documento. Los tres quedaron cerrados como decisiones antes de
escribir la primera línea de M02, que es exactamente el orden que la tercera revisión
había establecido como regla de trabajo.

1. **Nadie abría el primer periodo laboral.** CU-007 terminaba en «el sistema crea el
   registro en estado activo». El periodo laboral —la entidad que DEC-023 introdujo para
   sostener el archivado del vínculo y de la que se deriva la fecha de ingreso— no lo
   creaba ningún caso de uso. El índice `uq_periodo_uno_vigente` garantiza *a lo sumo*
   un periodo vigente por empleado, **no al menos uno**, de modo que la base habría
   aceptado el estado inválido sin protestar y el síntoma habría aparecido meses después,
   en M03 o M04, cuando un documento no supiera a qué vínculo pertenece. Cerrado por
   **DEC-076**.
2. **Un criterio de aceptación incumplible.** CU-132 exigía que «los nueve catálogos se
   entreguen precargados con los valores del Anexo D», pero el Anexo D no fija valores
   para los turnos: remite al catálogo administrable. Son ocho los que se precargan.
   Cerrado por **DEC-074**.
3. **Dos literales de auditoría válidos para el mismo hecho.** El Anexo H ofrece
   `TURNO_*` y `ELEMENTO_CATALOGO_*`, ambos aplicables a CU-132. Cerrado por **DEC-075**:
   el específico manda cuando existe.

En el mismo repaso se alineó el enumerado `AccionAuditable` con el Anexo H —siete
literales se habían escrito «como sonaban» y hubo que renombrarlos en todo el código— y
se incorporaron al Anexo H los cinco hechos auditables que M01 produce y que el análisis
no había previsto (**DEC-073**).

**Lo que este documento tenía mal.** Cuatro cifras y una afirmación de estado: el
recuento de pruebas decía 71 donde ahora son 74; las comprobaciones del esquema se
describían todas como negativas cuando 10 de las 35 son controles positivos; la enumeración de
diagramas generados contaba nueve elementos bajo el rótulo «ocho», porque el ciclo de
vida de la firma ya estaba incluido entre las cinco máquinas de estado; y la §11.4 seguía
señalando como pendiente una carpeta ajena que ya se había retirado.

**Y una prueba que pasaba por la razón equivocada.** Al volver a correr la batería del
esquema se revisó, además del resultado, el mensaje de error que devuelve cada rechazo.
La comprobación de RN-06 —«no puede haber dos cuentas administradoras principales»—
pasaba en verde, pero el motor la rechazaba por `ck_cuenta_respaldo`, no por
`uq_cuenta_admin_principal`: la sentencia insertaba la cuenta sin empleado asociado y
chocaba antes con otra restricción, de modo que el índice que hace cumplir RN-06 **nunca
llegaba a ejercitarse**. Se corrigió la semilla y la sentencia, y se añadió el control
positivo que faltaba: una segunda cuenta administradora de *respaldo* sí debe permitirse.
La batería pasó de 34 a 35 comprobaciones. La lección es corta: **en una prueba negativa
no basta con que falle, tiene que fallar por lo que se está probando.**

**Y cuatro afirmaciones falsas más, que solo aparecieron al contrastar los documentos
con el código y no entre sí.** Se someten los documentos corregidos a una segunda
revisión independiente, y encontró esto:

- **`DEC-073` afirmaba y negaba lo mismo con dieciocho líneas de diferencia.** Su
  decisión decía que se copian del Anexo H «el enumerado y la tabla
  `compartido.accion_auditable`»; sus consecuencias decían que «no existe tabla de
  acciones auditables ni clave foránea». Lo cierto es lo segundo: esa tabla nunca ha
  existido, y no debe existir.
- **El documento de arranque de M02 daba por construido un mecanismo inexistente.**
  Afirmaba que `ManejadorDeErrores` «ya traduce los errores de la base» de M01, y no
  lo hace: sus nueve manejadores son de excepciones de dominio, no hay ninguno para
  `DataIntegrityViolationException` y hoy una cédula duplicada devolvería un 500. Un
  implementador de M02 habría dado por hecho ese mecanismo y no lo habría construido.
- **`CU-007` conservaba un criterio de aceptación que contradecía sus propios pasos**,
  diciendo que la fecha de ingreso no se digita cuando el paso 2, el paso 7, FE-05 y
  DEC-076 dicen lo contrario.
- **Un javadoc certificaba una corrección que no se había hecho.** El de
  `DeshabilitarCuentaPorRetiro` seguía afirmando que «el criterio es explícito en el
  caso de uso», que es justamente la frase que la revisión anterior había declarado
  falsa. Se corrigió, y el criterio quedó registrado con nombre propio: **DEC-077**.

En la misma revisión salió a la luz **un ciclo que ninguna especificación resolvía**:
CU-133 necesita un empleado, crearlo es CU-007, que exige sesión de administrador, y
esa sesión solo existe tras CU-133. Los cuatro casos de uso implicados se necesitaban
mutuamente. Se resolvió con **DEC-078**, comparando tres alternativas y eligiendo la
única que no abre una vía sin autenticar. Y se cerraron dos literales del Anexo H que
estaban declarados pero que ningún caso de uso emitía —`CREDENCIAL_INICIAL_CADUCADA` y
`ACCESO_NO_AUTORIZADO_RECHAZADO`—, implementando su emisión en vez de dejarlos muertos.

**El patrón que va quedando claro después de cuatro revisiones** es que los errores no
aparecen donde se pone atención —el código se prueba, el esquema se verifica solo— sino
en las costuras: entre lo que un documento afirma y lo que otro afirma, y entre lo que
la especificación decidió y lo que la implementación supuso. Por eso cada revisión se
hace contrastando documentos entre sí, y no leyendo cada uno por separado.

### Quinta revisión · el arranque de M02

Se sometió el código nuevo de M02 —el módulo, sus dos primeros casos de uso, los
eventos de dominio y la capa web— a una revisión independiente antes de entregarlo.
Encontró **seis defectos graves**, y merece la pena nombrarlos porque tres de ellos
pertenecen a una misma familia que ya había aparecido antes.

**Los que habrían producido un dato falso o un agujero:**

1. **A la consulta de uso de los catálogos le faltaba una columna.** `nivel_sisben_elemento_id`
   es la única de las nueve columnas de selección del empleado que admite nulos, y por
   eso es la que se cae de una consulta escrita a mano. El efecto no era cosmético:
   todos los valores de nivel Sisbén habrían aparecido con «0 empleados asignados», y
   ese cero se combina de la peor manera con FE-04 —el administrador ve que nadie usa
   «Grupo B», lo desactiva, y el dato en el que se apoyó era falso—.
2. **La lista de clasificaciones oficiales estaba duplicada en Java.** Vivía a la vez en
   `catalogo_parametrico.es_clasificacion_oficial` y en una constante del código. La
   pantalla leía la columna y la advertencia leía la constante: dos verdades sobre lo
   mismo, y marcar un catálogo nuevo como oficial por migración habría cambiado una y no
   la otra. Es exactamente lo que DEC-050 existe para impedir, cometido en el módulo
   siguiente.
3. **Ninguna regla de arquitectura comprobaba la frontera entre módulos.** Las siete
   reglas hablaban de capas, no de contextos. Que M01 y M02 no se conozcan lo garantizaba
   el `pom.xml`, y un `pom.xml` no es una prueba.

**Y los tres de la familia que ya conocíamos —comentarios que afirman que algo está
verificado cuando no lo está:**

4. **`ConfiguracionDeSeguridadWeb` decía que había una prueba que comprobaba
   `@EnableMethodSecurity`.** No la había. Sin esa anotación las comprobaciones de rol se
   ignoran **en silencio** y todo endpoint queda accesible a cualquier sesión autenticada,
   y el comentario describía ese peligro con precisión antes de afirmar falsamente que
   estaba cubierto: la peor combinación posible, porque apaga la sospecha justo donde
   hacía falta. **Ninguna prueba del proyecto pasaba por HTTP**, de modo que ni un solo
   `@PreAuthorize` estaba ejercitado. Ahora hay una clase entera que sí lo hace.
5. **Un javadoc decía que el motivo del asiento distinguía una reactivación de un
   renombrado**, y el código pasaba nulo en esa posición.
6. **Dos criterios de aceptación de cada caso de uso no tenían prueba.** «Desactivar no
   afecta a los empleados asignados» y «la auditoría conserva el nombre anterior»
   parecían cubiertos y no lo estaban: ninguna prueba creaba un empleado, y ninguna leía
   jamás el contenido de un asiento —solo los contaba—. Ese hueco es justamente el que
   había ocultado el defecto número 1.

**Lo que se hizo además de corregirlos.** Se demarcaron las transacciones con un puerto
propio, `GestorDeTransacciones`, porque sin él dos administradores que tocaran el mismo
cargo a la vez producían una actualización perdida con las dos operaciones registradas
como exitosas —y, sobre todo, porque **CU-017 no podía funcionar sin eso**: DEC-077 exige
que el fallo del suscriptor de seguridad revierta el retiro, y un suscriptor síncrono
solo puede revertir algo si hay una transacción a la que sumarse. Se sustituyó el JSON de
la auditoría, que se concatenaba a mano, por un constructor que escapa los caracteres de
control: un cargo con un salto de línea en el nombre —pegado desde un documento, que es
como se cargan estos catálogos— quedaba guardado y su asiento estallaba, dejando un
cambio sin auditar. Y se registraron como decisiones dos ampliaciones de alcance que
estaban en el código sin estarlo en ningún documento: **DEC-079** (reactivar) y
**DEC-080** (el décimo catálogo).

**La conclusión, después de cinco revisiones,** es la misma que la anterior con una
precisión añadida: los errores no están donde se pone atención, sino en las costuras; y
la costura más traicionera es la que hay entre lo que un comentario afirma y lo que el
código hace. Un comentario equivocado no es un defecto menor de documentación: es una
prueba falsa que nadie ejecuta.

### Sexta revisión · versión 3.0, al cierre de la construcción (12 nov 2026)

Las cifras de las secciones 2.2 y 2.3 se tomaron del catálogo de una base con las 25 migraciones aplicadas, de un conteo sobre el repositorio y de los informes de Surefire de una ejecución completa de la suite el mismo día (520 pruebas, 0 fallos). Al preparar esta versión se encontraron, y se corrigieron en su origen, estos vacíos de documentación:

1. **Seis tandas de código sin decisión registrada** (19 oct a 9 nov). Se reconstruyeron como DEC-190 a DEC-196 a partir de los mensajes de commit, las migraciones y el javadoc.
2. **El motivo de elegir OpenSign no constaba** (DEC-185 lo advertía). Confirmado por Sofía: el costo de Viafirma.
3. **El README raíz, el LEEME del backend y esta sustentación describían el proyecto de agosto o septiembre.** El LEEME del backend solo documentaba los endpoints de M01 y M02.
4. **Faltaba `.env.ejemplo`**, que tres documentos mandaban copiar, y ni la guía ni `arrancar_backend.ps1` contemplaban las siete variables de Hik-Connect y OpenSign sin las cuales el backend no arranca.
5. **El diccionario de datos no incluía V13 a V25.** Se regeneró con sus propios guiones contra la base real.

### Séptima revisión · versión 3.1, con M09 y la copia del PDF firmado (30 nov 2026)

Las cifras de la sección 2.2 se tomaron del catálogo de la base local con las 29 migraciones aplicadas, con los mismos guiones que regeneraron el diccionario ese día. Las de la sección 2.3 salen de un conteo sobre el repositorio y de la ejecución completa de la suite del 27 de noviembre (609 pruebas, 0 fallos); la prueba de migraciones exige las 83 tablas. Al prepararla:

1. **Este documento seguía dando a M09 por aplazado y al correo por inexistente.** DEC-205 construyó los dos; las secciones 11 y 12 se reescribieron en esa parte.
2. **El registro consolidado no tenía DEC-205 ni DEC-206.** Se copiaron completos al final de la Parte II y se regeneró su `.docx`.
3. **El diccionario de datos no incluía V28 ni V29.** Se regeneró contra la base real.

### Octava revisión · versión 3.2, con CU-018 completo (1 dic 2026)

En la revisión en vivo del 1 de diciembre, la ficha de un empleado que reingresó decía que la consulta de sus vínculos cerrados era «CU-018, pendiente de construcción», mientras este documento daba M02 por completo. Era cierto solo a medias: el listado de retirados existía, pero no la consulta de cada vínculo cerrado con sus documentos, contratos, novedades y capacitaciones. Al mismo tiempo apareció que CU-017 FA-01 no se podía cumplir: después del retiro, la carta y la liquidación ya no se podían cargar. Las dos cosas se construyeron (DEC-207) y la suite completa quedó en 615 pruebas, 0 fallos. La lección: un «completo» en un resumen se contrasta contra todos los flujos del caso de uso, no solo contra el principal.

### Novena revisión · versión 3.3, ficha, firma y correos (2 dic 2026)

La revisión en vivo del 1 y 2 de diciembre dejó tres hallazgos. Las tarjetas de contratos y novedades de la ficha mezclaban vínculos cerrados con el vigente, y una novedad podía registrar más días de los que caben entre sus fechas; las dos cosas se corrigieron (DEC-208). El recuadro de firma que Recuca mandaba a OpenSign quedaba fijo en una esquina; ahora el firmante pone la firma donde quiera, y como OpenSign deja finalizar sin firmar, Recuca revisa el resultado y rechaza la solicitud que llega sin firma para reenviarla (DEC-209). Al probarlo, dos invitaciones llegaron con correos idénticos y con el nombre de la cuenta de prueba de OpenSign: todos los correos del sistema se reescribieron con el texto y el diseño de producción. La lección: los correos son parte de la interfaz y se revisan con el mismo cuidado que una pantalla.
