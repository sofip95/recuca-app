# Decisiones DEC-132 a DEC-134 (18 sep 2026, segunda tanda)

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

## DEC-132 — `SolicitudAdaptador.guardar()` fija los campos de una solicitud solo al crearla; el privilegio no se toca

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

## DEC-133 — Las 282 pruebas de integración conectan como `recuca_migracion`, no como `recuca_app`: el modelo de privilegios nunca se ejerce en la suite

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

## DEC-134 — `EMPLEADO_RETIRADO` en `ActualizarDatosPropios` es inalcanzable por la vía HTTP normal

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
