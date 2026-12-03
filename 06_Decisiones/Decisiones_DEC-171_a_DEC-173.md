# Decisiones DEC-171 a DEC-173 (24 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** arranque de M07 (Control de
asistencia, integración Hikvision), adelantado sobre M11.

Los números (171 a 173) se tomaron de `Indice_de_Decisiones`, que registraba 170
decisiones.

---

## DEC-171 — Se reordena DEC-147: M07 se construye antes que M11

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

## DEC-172 — RF-ASI-03 parcialmente resuelto a partir de la documentación ISAPI entregada por Sofía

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

## DEC-173 — CU-058 construido (sin el paso 7); CU-057 y CU-059 quedan bloqueados por una pregunta sin responder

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
