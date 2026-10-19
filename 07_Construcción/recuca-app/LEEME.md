# Recuca — Sistema de Gestión de RRHH y SST

Monolito modular en Clean Architecture (DEC-041). **Un módulo Maven por contexto
delimitado** (`Arquitectura.md` §2 y §3, **DEC-057**): DEC-041 decidió el monolito
modular; DEC-057 decidió cómo se materializa esa modularidad, que es lo que explica
la forma de este repositorio.

| | |
|---|---|
| Java | 21 LTS |
| Spring Boot | 4.1.0 |
| Base de datos | PostgreSQL 18 |
| Migraciones | Flyway |
| Pruebas | JUnit 5 · AssertJ · Testcontainers · ArchUnit |
| Frontend | Angular 22 · 7 pantallas construidas (ver `frontend/LEEME.md`) |

> **El alcance de este ciclo está recortado (DEC-097).** Se construyen ocho módulos y 67
> casos de uso: M01, M02, M03, M04 simplificado, M05, M07, M11 y M14. M08, M09, M10, M12
> y el resto de M13 quedan aplazados con su análisis intacto. El esquema, en cambio,
> sigue creando las 83 tablas de los quince esquemas: **que una tabla exista no significa
> que su módulo esté construido**.
>
> **M15 (Firma Digital) no estaba en el recorte de DEC-097** (dependía de contratar
> Viafirma, sin resolver — DEC-183) **pero ya está construido**: CU-122/123/124
> completos, con OpenSign autoalojado (Docker) en vez de Viafirma (DEC-185 a
> DEC-187). Se adelantó porque M04 (DEC-162) y M10 (DEC-183) ya habían quedado
> con huecos esperándolo.

> **Estado a 14 sep 2026.** M02 cerrado: 16 de 16 casos de uso, 282 pruebas en
> verde (última corrida, 10 sep). El frontend Angular existe desde el 4 de
> septiembre y consume 7 de los 16. Fotografía completa en
> `Estado_M02_cerrado_y_estado_del_frontend`; índice de decisiones en
> `Indice_de_Decisiones`.
>
> **Esta fotografía de «Estado a 14 sep» quedó congelada: M03 a M14 se construyeron
> después y no están aquí.** Para el estado real y más reciente de cada módulo,
> `Indice_de_Decisiones` (bloques, por tanda) y `frontend/LEEME.md` (tabla
> «Estado», por pantalla) son las fuentes que sí se mantienen al día.

## Estructura

```
recuca/
├── pom.xml                      Padre. NO hereda de spring-boot-starter-parent (ver abajo)
├── backend/
│   ├── recuca-compartido/       Núcleo compartido. Java puro, CERO dependencias
│   ├── recuca-seguridad/        M01. Dominio y aplicación. Java puro, sin Spring
│   ├── recuca-empleados/        M02. Ídem. NO depende de recuca-seguridad ni al revés
│   └── recuca-arranque/         Adaptadores, migraciones, configuración y arranque
├── frontend/recuca-web/         Angular 22. Acceso, listado, ficha, crear y editar
├── puesta_en_marcha/            Guiones de instalación inicial. NO son migraciones
└── .env.ejemplo                 Plantilla de variables; el .env real no se versiona
```

**Por qué el padre no hereda de `spring-boot-starter-parent`.** Heredarlo metería
Spring en el classpath de todos los módulos, incluidos los de dominio, y la regla
«el dominio no conoce Spring» dejaría de ser verificable. Spring entra como BOM
importado y solo el módulo de arranque lo declara como dependencia.

## Puesta en marcha local

### 1. Base de datos

```bash
docker run -d --name recuca-bd -p 5432:5432 \
  -e POSTGRES_DB=recuca -e POSTGRES_USER=recuca_migracion -e POSTGRES_PASSWORD=... \
  postgres:18-alpine
```

**Y antes del primer arranque, dar credencial de conexión a `recuca_app`.** `V12`
crea los tres roles si no existen, pero los crea `NOLOGIN` y sin contraseña, a
propósito: una migración versionada no debe llevar credenciales (RF-USR-14). La
aplicación, en cambio, abre el pool como `recuca_app` en el mismo arranque en que
Flyway migra, así que el rol tiene que existir y poder conectarse **antes**:

```sql
CREATE ROLE recuca_app     LOGIN PASSWORD '...';   -- la de RECUCA_BD_CLAVE
CREATE ROLE recuca_lectura NOLOGIN;
```

El `IF NOT EXISTS` de `V12` respeta los roles tal como quedaron y solo les
asigna los privilegios. Sin la primera línea, el primer arranque falla con
`FATAL: role "recuca_app" is not permitted to log in`.

**La segunda línea hace falta si `recuca_migracion` no es superusuario.** Con el
`docker run` de arriba sí lo es —Docker crea `POSTGRES_USER` como superusuario—,
pero contra un PostgreSQL instalado en la máquina no lo es, y entonces `V12`
falla en su línea 16 con `permission denied to create role`: crear roles exige
el atributo `CREATEROLE`, que el rol de migración no tiene ni debe tener
(RN-19, OWASP A01). Creando `recuca_lectura` por fuera, `V12` lo encuentra y se
salta ese `CREATE ROLE`.

Con PostgreSQL instalado en la máquina en vez de Docker, el equivalente completo
del paso 1 —los tres roles y la base con `recuca_migracion` como dueño— está en
**`GUIA_DESDE_CERO.md`**, en la raíz del proyecto, que además detalla los pasos 2
a 5 comando por comando y parte de una máquina sin nada instalado.

**Nota sobre el arranque.** Spring Boot no lee archivos `.env`, así que crear el
`.env` no basta: `application.yml` espera variables de entorno reales. En
desarrollo use `puesta_en_marcha/arrancar_backend.ps1`, que lee el `.env`,
comprueba que no falte ninguna variable y arranca. En despliegue las inyecta el
gestor de secretos, como exige RF-USR-14.

**Y Maven ya no hace falta instalarlo:** el proyecto trae el Maven Wrapper
(`mvnw` / `mvnw.cmd`), que descarga Maven 3.9.16 la primera vez.

### 2. Variables de entorno

```bash
cp .env.ejemplo .env    # y complete los valores
```

Ningún secreto se escribe en `application.yml` ni en el código: RF-USR-14 y
RF-USR-16 lo prohíben expresamente y OWASP A07 lo respalda.

**`RECUCA_CLAVE_DATOS_SENSIBLES` no tiene valor por omisión y la aplicación no
arranca sin ella** (DEC-087). Es la clave con la que pgcrypto cifra
`empleados.empleado.habitos_vida_salud`, que es dato de salud —categoría sensible
del artículo 5 de la Ley 1581— y por eso su columna es `bytea`. Un valor de
reserva habría convertido el cifrado en decorativo el día que alguien desplegara
sin configurarla, sin que nada lo delatara.

> **Cambiarla deja ilegibles los valores ya guardados.** pgcrypto no recifra solo:
> una rotación exige una migración que descifre con la anterior y recifre con la
> nueva.

### 3. Compilar y arrancar

```bash
mvn clean install
mvn -pl backend/recuca-arranque spring-boot:run
```

> **Cuidado (DEC-141).** `-pl backend/recuca-arranque` **no** recompila los
> módulos hermanos: los toma de los jar de `~/.m2`. Si editó código en
> `compartido`, `seguridad` o `empleados` y arranca sin haber hecho `install`,
> corre la versión vieja sin avisar. `puesta_en_marcha\arrancar_backend.ps1`
> ya instala antes de arrancar; úselo.

Flyway aplica las doce migraciones al arrancar. La base queda con 15 esquemas y
83 tablas, exactamente las del `Diccionario_Datos_Recuca_v2.0`.

### 4. Sembrar el administrador (DEC-078)

**Hay un ciclo que romper, y este es el paso que lo rompe.** CU-133 necesita el
empleado que ejercerá las funciones de RRHH y SST; crear ese empleado es CU-007,
que exige sesión de administrador; y antes hacen falta un cargo (CU-131) y un
turno (CU-132), que exigen lo mismo. Los cuatro se necesitan mutuamente y ninguno
puede ser el primero. Los catálogos de cargo y turno se entregan vacíos a
propósito (DEC-074): ningún anexo define los de Recuca y precargarlos con valores
inventados los metería en fichas reales.

Se rompe por fuera de la aplicación, con el rol de migración —nunca con el de la
aplicación— y **una sola vez**:

```bash
# Edite antes los valores del encabezado: son los de una persona real
psql -U recuca_migracion -d recuca -f puesta_en_marcha/01_semilla_administrador.sql
```

Inserta exactamente un cargo, un turno, un empleado y su primer periodo laboral, e
imprime el `empleadoIdAdministrador` que pide el paso siguiente. Las reglas de
negocio **no** se saltan: viven en la base y se aplican igual a quien inserte
(DEC-050). Lo que se salta son las validaciones de formulario. En un sistema ya en
marcha el guion falla solo, contra `uq_empleado_identidad`.

### 5. Aprovisionar las cuentas administradoras (CU-133)

**Este paso va antes que cualquier otro uso del sistema.** Sin él no existe
ninguna cuenta desde la cual operar.

```bash
curl -X POST http://localhost:8080/api/seguridad/aprovisionamiento \
  -H 'Content-Type: application/json' \
  -d '{
        "empleadoIdAdministrador": 1,
        "correoAdministrador":     "admin.rrhh@recuca.com",
        "credencialInicialAdmin":  "<cédula del empleado>",
        "correoRespaldo":          "gerencia.respaldo@recuca.com",
        "credencialRespaldo":      "<credencial que custodia la gerencia>"
      }'
```

Se ejecuta **una sola vez**. Después, el propio caso de uso rechaza cualquier
invocación posterior, y el índice único parcial `uq_cuenta_admin_principal` lo
respalda a nivel de motor aunque alguien modificara el código.

> **Durante la puesta en marcha, este endpoint debe quedar fuera de la red
> pública** —cortafuegos o red interna—. No puede exigir autenticación previa,
> porque es el que crea la primera cuenta; quien lo alcance antes que el
> administrador legítimo se convierte en el administrador. La ventana es breve
> pero real: existe entre el despliegue y el aprovisionamiento.

## Pruebas

```bash
mvn test
```

280 pruebas en tres niveles:

> **Recuento medido el 21 sep 2026: 293 pruebas, 0 fallos** (núcleo compartido 4 ·
> M01 26 · M02 67 · arranque 196). La tabla de niveles que sigue es anterior y no
> se ha recalculado; las 13 de diferencia son las 3 de `SolicitudesComoAplicacionTest`
> (DEC-135) y las 8 de `HistorialComoAplicacionTest` (DEC-140), más 2 que la tabla ya
> no contaba el 14 sep (el encabezado decía 282). Ver DEC-140 sobre el «213».

| Nivel | Cuántas | Qué comprueba |
|---|---:|---|
| Dominio y aplicación | 101 | Reglas de M01 y M02, el Anexo H, los criterios de búsqueda, la máquina de estados de la solicitud y el libro de cálculo de CU-019, sin base de datos ni Spring |
| Arquitectura | 11 | Que las reglas de `Arquitectura.md` se cumplen de verdad, incluida la frontera entre módulos |
| Integración | 168 | 6 sobre las migraciones, 35 sobre M01 y 127 sobre M02 —95 de casos de uso y 32 por HTTP real—, contra PostgreSQL real |

**Dos de ellas prueban lo que ninguna otra puede.** `RetiroYReingresoTest` recorre
el camino completo desde CU-017 hasta la cuenta deshabilitada al otro lado del
evento; y `ReversionDelRetiroTest` provoca un fallo del suscriptor de seguridad
para comprobar que el retiro se revierte entero. La segunda es la única que
detectaría que alguien quitó el `GestorDeTransacciones` de CU-017 o cambió el
`@EventListener` por un `@TransactionalEventListener(AFTER_COMMIT)`: con
cualquiera de esos dos cambios, el camino feliz seguiría funcionando y lo que se
rompería es lo que pasa cuando algo falla.

Cada clase de integración limpia las tablas de seguridad antes de su primera
prueba (DEC-070). Sin eso, el resultado dependería del orden en que JUnit ejecute
las clases —RN-06 admite una sola cuenta administradora principal— y una suite que
pasa o falla según el día deja de ser una red de seguridad.

**Las pruebas de integración usan PostgreSQL real, no H2.** El esquema depende de
`citext`, `EXCLUDE USING gist`, índices únicos parciales, particionado por rango y
`daterange`: una prueba contra una base en memoria pasaría en verde sin haber
ejercitado ninguna de las restricciones que sostienen las reglas de negocio, y eso
es peor que no probar, porque da confianza sin fundamento.

Testcontainers levanta el contenedor solo. Si en su entorno no hay Docker:

```bash
export RECUCA_TEST_JDBC_URL=jdbc:postgresql://localhost:5432/recuca_prueba
export RECUCA_TEST_BD_USUARIO=... RECUCA_TEST_BD_CLAVE=...
mvn test
```

## Migraciones

Están en `backend/recuca-arranque/src/main/resources/db/migration`. Ocho van por
contexto delimitado; las otras cuatro son transversales: V1 crea extensiones y
esquemas, V10 las vistas de lo derivable, V11 la carga inicial de catálogos y V12 los
roles y privilegios. **Nunca se edita una migración ya aplicada**: Flyway guarda la suma de
verificación de cada archivo y el arranque falla si un archivo aplicado cambió.
Un cambio de esquema es siempre una migración nueva.

`V12` crea tres roles de base de datos con propósitos distintos, y esa separación
es la que sostiene RN-19:

| Rol | Permisos | Para qué |
|---|---|---|
| `recuca_migracion` | Dueño del esquema, DDL completo | Flyway, y nada más |
| `recuca_app` | SELECT, INSERT, UPDATE. **DELETE solo en tres tablas** | La aplicación |
| `recuca_lectura` | SELECT | Reportes y consultas externas |

Aunque la aplicación quedara comprometida, no puede alterar su propia estructura,
quitarse una restricción ni borrar la bitácora: no es dueña de nada.

Las tres excepciones al no borrado están documentadas en DEC-055:
`contrasena_anterior` (retirar la sexta), `aviso_vencimiento_emitido` (control
operativo) y `sesion` (cierre de sesión). Ninguna es información de negocio.

## Endpoints de M01

| Método | Ruta | Caso de uso | Autenticación |
|---|---|---|---|
| POST | `/api/seguridad/aprovisionamiento` | CU-133 · aprovisionar | Ninguna, una sola vez |
| POST | `/api/seguridad/sesiones` | CU-001 · iniciar sesión | Ninguna |
| DELETE | `/api/seguridad/sesiones/actual` | CU-002 · cerrar sesión | Token |
| POST | `/api/seguridad/contrasena` | CU-129 · cambiar contraseña | Token, admite sesión restringida |
| GET | `/api/seguridad/yo` | Identidad de la sesión | Token |
| POST | `/api/seguridad/recuperacion` | CU-128 · solicitar enlace | Ninguna |
| POST | `/api/seguridad/recuperacion/confirmacion` | CU-128 · restablecer con token | Ninguna |
| POST | `/api/seguridad/cuentas` | CU-003 · crear cuenta | Token de administrador |
| PATCH | `/api/seguridad/cuentas/{id}/correo` | CU-003 FA-01 · corregir correo | Token de administrador |
| POST | `/api/seguridad/cuentas/empleado/{id}/restablecimiento` | CU-130 · restablecer acceso | Token de administrador |
| GET | `/api/seguridad/cuentas/roles` | CU-006 · roles y permisos | Token de administrador |
| GET | `/api/seguridad/bitacora` | CU-005 · consultar bitácora | Token de administrador |

**CU-004 no tiene endpoint**, y es deliberado: no lo inicia una persona sino el
evento de dominio `EmpleadoRetirado` que emite CU-017 al registrar un retiro. Una
llamada directa acoplaría el módulo de empleados al de seguridad, en contra de las
fronteras de `Arquitectura.md` §3.

## Endpoints de M02

| Método | Ruta | Caso de uso | Autenticación |
|---|---|---|---|
| GET | `/api/empleados/cargos` | CU-131 paso 2 · catálogo con su uso | Token de administrador |
| GET | `/api/empleados/cargos/seleccionables` | Lista para el formulario de CU-007 | Token |
| POST | `/api/empleados/cargos` | CU-131 · crear cargo | Token de administrador |
| PUT | `/api/empleados/cargos/{id}` | CU-131 FA-02 · renombrar o reubicar | Token de administrador |
| POST | `/api/empleados/cargos/{id}/desactivacion` | CU-131 FA-01 · desactivar | Token de administrador |
| GET | `/api/empleados/catalogos` | CU-132 paso 2 · los diez catálogos | Token de administrador |
| GET | `/api/empleados/catalogos/{codigo}/valores` | CU-132 paso 4 · valores con su uso | Token de administrador |
| GET | `/api/empleados/catalogos/{codigo}/seleccionables` | Lista para el formulario de CU-007 | Token |
| POST | `/api/empleados/catalogos/{codigo}/valores` | CU-132 · crear valor | Token de administrador |
| PUT | `/api/empleados/catalogos/valores/{id}` | CU-132 FA-02 · renombrar o reordenar | Token de administrador |
| POST | `/api/empleados/catalogos/valores/{id}/desactivacion` | CU-132 FA-01 · desactivar | Token de administrador |
| POST | `/api/empleados` | CU-007 · registrar empleado | Token de administrador |
| PUT | `/api/empleados/{id}` | CU-008 · editar la ficha | Token de administrador |
| GET | `/api/empleados` | CU-016 · buscar y filtrar · CU-018 con `incluirRetirados` | Token de administrador |
| GET | `/api/empleados/areas` | Áreas para el filtro, tomadas del cargo | Token de administrador |
| GET | `/api/empleados/{id}` | CU-009 · ficha completa | Token de administrador |
| GET | `/api/empleados/mi-ficha` | CU-010 · información propia | Token, sesión plena |
| GET | `/api/empleados/{id}/retiro/previsualizacion` | CU-017 paso 4 · qué se cancelará | Token de administrador |
| POST | `/api/empleados/{id}/retiro` | CU-017 · registrar retiro | Token de administrador |
| POST | `/api/empleados/{id}/reingreso` | CU-127 · registrar reingreso | Token de administrador |

**Los dos últimos exigen rol de administrador sin excepción**, a diferencia de los
`seleccionables`. Lo que se hace cumplir ahí es RN-02: el empleado no edita sus
datos por sí mismo, y el criterio de aceptación 4 de CU-008 dice que «no puede
llegar a esta funcionalidad por ninguna vía». La vía del empleado es CU-014,
condicionada a una solicitud vigente, y será otro controlador.

**El registro es `POST /api/empleados` y la edición `PUT`, no `PATCH`.** El
formulario envía la ficha completa —es lo que el administrador tiene delante— y el
caso de uso calcula qué cambió. Con `PATCH`, un campo ausente sería ambiguo entre
«no lo toques» y «déjalo vacío», y esa ambigüedad acaba borrando datos.

**Una cédula repetida devuelve 409 en los dos casos, pero con códigos distintos.**
Si pertenece a un empleado activo, `CEDULA_YA_REGISTRADA` (CU-007 FE-01). Si
pertenece a uno retirado, `EMPLEADO_EN_EL_HISTORICO` **con el identificador de esa
persona**, para que la interfaz ofrezca el reingreso en lugar de pedir que se
corrija la cédula (CU-007 FA-02, CU-127). Los dos son conflictos; lo que los
distingue es el código, no el estado HTTP.

**`GET /api/empleados` excluye a los retirados salvo que se pida lo contrario**
(RN-04). CU-018 —consultar el histórico— es este mismo endpoint con
`incluirRetirados=true`: su paso 1 dice «el administrador activa la consulta
histórica desde el listado» y su paso 3, «busca o filtra por los mismos criterios
de CU-016». Dos endpoints habrían sido dos consultas que se separarían en el
primer filtro nuevo (DEC-088). El tamaño de página tiene tope de 100: un listado
no debe poder convertirse en una exportación de datos sensibles sin auditar; para
eso está CU-019.

**`GET /api/empleados/mi-ficha` no lleva identificador, y eso es lo importante.**
El empleado sale de la sesión, de modo que no hay parámetro que manipular para
apuntar a otra persona: el criterio de aceptación 3 de CU-010 se cumple porque la
petición que habría que rechazar no existe (DEC-089). Quien pruebe la ruta de
administrador recibe 403 y el intento queda auditado.

**Ninguna de las cuatro consultas se audita** (DEC-091). El Anexo H no tiene
literal para ellas y no se inventa (DEC-073); además, un listado que se consulta
decenas de veces al día llenaría de ruido la bitácora justo donde CU-005 tiene que
ser legible. La lectura que sí se audita es CU-019, donde la información sale del
sistema en un archivo.

**El retiro es `POST /{id}/retiro`, no `DELETE /{id}`.** Un empleado no se elimina:
se archiva su vínculo (RN-19). El verbo tiene que decir lo que ocurre.

**Y el reingreso es `POST /{id}/reingreso` sobre el empleado que ya existe**, no un
alta nueva. Esa ruta *es* el criterio de aceptación 1 de CU-127: la cédula es
única (RN-01) y lo que nace es el vínculo, no la persona. Al administrador que
teclea una cédula del histórico en el alta lo trae aquí CU-007 FA-02, que devuelve
el identificador de esa persona justamente para que la interfaz pueda ofrecer esta
ruta.

**Si la cuenta de acceso no puede deshabilitarse, el retiro devuelve error y no
queda registrado.** No es un fallo del endpoint: es CU-017 FE-03. Un empleado
retirado que todavía pudiera entrar es el estado que `Arquitectura.md` §4 declara
inválido, «no un estado transitorio aceptable».

**No hay DELETE en ninguna de las dos, y no es un olvido.** RN-19: los cargos y
los valores de catálogo se desactivan, nunca se eliminan. Por eso la ruta es
`POST /{id}/desactivacion` y no `DELETE /{id}`: un verbo que dijera «borrar»
invitaría a creer que existe un borrado. El rol de base de datos lo refuerza por
debajo, sin privilegio de `DELETE` sobre ninguna de las dos tablas.

**Los `seleccionables` no exigen rol de administrador**, el resto sí: el
formulario de registro de empleado necesita poblar sus desplegables y quien llega
ahí ya tiene sesión válida.

**La bitácora solo expone GET.** No hay PUT, PATCH ni DELETE, y esa ausencia es el
criterio de aceptación 2 de CU-005. El rol de base de datos lo refuerza por debajo:
ni añadiendo un método aquí se podría alterar un asiento.

Autenticación por cabecera `Authorization: Bearer <token>`.

**Todo esto va por HTTPS en producción.** El `http://localhost:8080` de los ejemplos es
solo para desarrollo local. El certificado lo termina el proxy del proveedor y la
aplicación recibe la petición en claro por la red interna, de modo que necesita
`server.forward-headers-strategy: framework` para ver la dirección real del cliente y no
la del balanceador: de ella dependen el campo `direccion_origen` de la bitácora y la
limitación de tasa por origen de CU-128. Está explicado en `application.yml` y en
**DEC-081**.

**No se usa JWT, y es deliberado.** RF-USR-10 exige invalidar la sesión en el
servidor al cerrar sesión, y RF-USR-11 cerrar de inmediato las sesiones activas al
retirar a un empleado. Un JWT autocontenido sigue siendo válido hasta que expira,
de modo que cumplir esos dos requisitos obligaría a mantener una lista de
revocados: exactamente la tabla `seguridad.sesion` que el MER ya definió, pero con
un token descifrable de propina. Lo que se guarda es la huella SHA-256 del token,
no el token: un volcado de esa tabla no sirve para suplantar a nadie.

## Endpoints de las solicitudes de actualización (CU-011 a CU-014)

| Método | Ruta | Caso de uso | Autenticación |
|---|---|---|---|
| GET | `/api/solicitudes/campos-habilitables` | CU-011 y CU-012 paso 2 · qué campos admiten habilitación | Token |
| POST | `/api/solicitudes` | CU-011 · el administrador habilita | Token de administrador |
| POST | `/api/solicitudes/propias` | CU-012 · el empleado pide | Token, sesión plena |
| GET | `/api/solicitudes/propias` | CU-014 paso 1 · las mías, desde mi perfil | Token, sesión plena |
| GET | `/api/solicitudes/pendientes` | CU-013 paso 1 · la bandeja del administrador | Token de administrador |
| GET | `/api/solicitudes/{id}` | CU-013 paso 1 · la solicitud, con campos y motivo | Token de administrador |
| POST | `/api/solicitudes/{id}/aprobacion` | CU-013 paso 3 · aprobar | Token de administrador |
| POST | `/api/solicitudes/{id}/rechazo` | CU-013 paso 4 · rechazar, con motivo | Token de administrador |
| PUT | `/api/empleados/mi-ficha` | CU-014 · actualizar lo habilitado | Token, sesión plena |

**La actualización es `PUT /api/empleados/mi-ficha`, no una ruta bajo `/solicitudes`.** Lo
que cambia es la ficha; la solicitud solo dice qué está permitido cambiar, y viaja en el
cuerpo. La ruta es la hermana del `GET /mi-ficha` de CU-010 y comparte lo esencial: **no
lleva identificador**, porque el empleado sale de la sesión (DEC-089).

**Crear son dos rutas y no una con un indicador.** `POST /api/solicitudes` es la del
administrador y `POST /api/solicitudes/propias` la del empleado. Son dos casos de uso con
dos actores, dos precondiciones y dos estados iniciales; una sola ruta que mirara el rol
de quien llama haría que RN-02 dependiera de esa comprobación en tiempo de ejecución. Con
dos rutas, lo hace la anotación de control de acceso.

**Aprobar y rechazar son `POST` sobre un subrecurso**, no un `PATCH` con el estado en el
cuerpo. Un `PATCH {"estado":"ATENDIDA"}` dejaría que el cliente escogiera cualquier
transición y obligaría al servidor a validarlas todas; con dos rutas, las únicas que
existen son las dos que el caso de uso describe. Es la misma razón por la que el retiro es
`POST /retiro` y no `DELETE`.

**Ninguna ruta borra nada** (RN-19): una solicitud se resuelve o se cancela, y el rol de la
aplicación no tiene privilegio de `DELETE` sobre su tabla.

**El conflicto por duplicado devuelve a dónde ir.** CU-011 FE-01 y CU-012 FE-01 responden
409 con `solicitudId`, `estadoDeLaSolicitud` y `camposEnConflicto`, para que la interfaz
pueda ofrecer «consultarla» —que es lo que el flujo pide— en lugar de un mensaje de error
sin salida. Es el mismo patrón que CU-007 FA-02 con el reingreso.

## Endpoints de CU-015 y CU-019

| Método | Ruta | Caso de uso | Autenticación |
|---|---|---|---|
| GET | `/api/empleados/{id}/historial` | CU-015 · historial de auditoría del empleado | Token de administrador |
| GET | `/api/empleados/perfil-sociodemografico` | CU-019 · descarga del `.xlsx` | Token de administrador |

**El historial no tiene caso de uso propio, y es lo que la especificación pide.** Su
diagrama dice «CU-015 *include* CU-005» y su paso 2, «el sistema invoca CU-005 con el
filtro por empleado ya aplicado». Esta ruta es esa invocación: la misma consulta, la misma
auditoría de la consulta, con `empleadoId` puesto por el servidor. Escribir una consulta
paralela habría duplicado la única lectura de la bitácora que existe, con el riesgo de que
una de las dos acabara sin filtro o sin auditar.

**Su rango de fechas es opcional** (DEC-100). Sin él se devuelve el historial completo, que
es lo que FA-01 describe para alguien que reingresó años después: pedirlo por tramos de un
año convertiría una consulta en cinco. Sin filtro por empleado, en cambio, el tope de un
año de CU-005 sigue vigente y el rango sigue siendo obligatorio.

**Con el filtro por empleado basta una de las dos fechas, y el tramo puede pasar del año**
(DEC-136, 21 de septiembre). DEC-100 solo había liberado el caso «sin ninguna fecha»: con
una sola, la consulta respondía `RANGO_DE_FECHAS_OBLIGATORIO`, y con dos separadas más de
un año, `RANGO_DE_FECHAS_DEMASIADO_AMPLIO` —las dos cosas contra el argumento de la propia
DEC-100—. Sigue rechazándose un rango invertido (409 `RANGO_DE_FECHAS_INVALIDO`). La
consulta general de CU-005 no cambia. Cubierto por `HistorialComoAplicacionTest`, que
además es la primera prueba HTTP de esta ruta y corre conectada como `recuca_app` (DEC-140).

**Cada asiento trae ahora `valorAnterior`, `valorNuevo` y `periodoLaboralId`.** Los dos
primeros son lo que el paso 3 exige mostrar; el tercero es lo que permite distinguir a qué
vínculo pertenece cada registro (RN-13), porque la fecha no basta: un asiento del día del
reingreso puede pertenecer a cualquiera de los dos. Los asientos de acceso y de cuentas lo
traen nulo, y así deben mostrarse: pertenecen a la persona, no a un contrato suyo.

**La descarga no lleva `pagina` ni `tamanoPagina`, a diferencia del listado.** Exporta el
alcance completo: una exportación paginada obliga a pegar trozos a mano y produce archivos
distintos según cuándo se pidió cada página. El tope de cien filas de CU-016 existe para
impedir que un listado se convierta en una exportación silenciosa; esta lo es
declaradamente, y por eso se audita (DEC-101).

**Sus filtros son los de CU-016** —`busqueda`, `cargo`, `area`, `turno`, `tipoContrato`,
`incluirRetirados`— y no por comodidad: el paso 2 ofrece exportar «un subconjunto según los
filtros vigentes de CU-016». La consulta reutiliza literalmente el mismo origen y las
mismas condiciones que la búsqueda, de modo que el archivo y la pantalla no pueden
discrepar.

**Un alcance vacío devuelve 409 y ningún archivo** (FE-01). Un libro con solo encabezados
se lee como «Recuca no tiene empleados con ese perfil», que es una afirmación falsa sobre
la empresa en lugar de una sobre el filtro.

**El archivo lleva dos hojas.** La primera es la tabla, limpia y con autofiltro, porque
quien la recibe la va a tabular para el Programa de Vigilancia Laboral. La segunda lleva la
advertencia de protección de datos, la fecha y el alcance —dentro del archivo, no en la
pantalla de descarga—: el archivo se va del sistema y tiene que poder explicarse solo
cuando ya lleve meses circulando por correo.

## Estado de M01

**Los diez casos de uso están implementados**: CU-001, CU-002, CU-003 (con sus dos
flujos alternativos), CU-004, CU-005, CU-006, CU-128, CU-129, CU-130 y CU-133.

Lo que queda pendiente no son casos de uso sino cuatro carencias, todas señaladas
dentro del código con el requisito que las exige:

- **Los avisos de seguridad no se envían.** `NotificadorPorRegistro` los escribe en
  la traza en lugar de enviarlos: RF-USR-15 exige correo y eso es M14, que va en el
  bloque 2. La clase escribe una línea WARN en cada aviso no enviado justamente
  para que la ausencia se note.
- **El contraste contra contraseñas filtradas es una lista local corta.**
  RF-USR-08 pide listas reales; la versión definitiva debe consultar Have I Been
  Pwned por k-anonimato —se envían los cinco primeros caracteres del SHA-1 y nunca
  la contraseña ni su hash completo—.
- **El aseo de sesiones expiradas no está programado.** El método existe
  (`SesionRepositorio.eliminarExpiradas`) pero nadie lo llama todavía.
- **CU-004 cancela ya una parte de los procesos en curso, no todos.** Deshabilita
  la cuenta y cierra las sesiones, que es la parte prioritaria, y CU-017 cancela
  además las solicitudes de actualización de datos, que son de M02 y son un efecto
  **interno** suyo, no consumo del evento. Lo que falta son las cargas de documento
  (M03), los ausentismos (M05) y el aviso al administrador (M14): los tres se
  suscribirán al mismo evento cuando se construyan. Las firmas de M15 ya no entran en
  esa cuenta, porque el módulo quedó aplazado (DEC-097). **M02 no es
  suscriptor**, es el publicador (Arquitectura.md §4).

**Consecuencia práctica de la primera carencia:** CU-128 emite el token de
recuperación y lo guarda, pero el enlace no llega a nadie hasta que exista M14. El
adaptador provisional escribe una advertencia en la traza y **no vuelca el token**,
porque un registro de aplicación se conserva y lo lee gente que no debería poder
tomar la cuenta de otro.

**Y una desviación consciente respecto de la especificación, registrada en DEC-071:**
CU-133 pide generar una credencial aleatoria para la cuenta de respaldo y enviarla al
buzón institucional. Como el correo es M14, hoy la credencial **se recibe** en la
petición. Generarla sin poder enviarla produciría una cuenta de respaldo cuya
contraseña no conoce nadie, que es lo contrario de una vía de recuperación. Cuando
M14 exista, este caso de uso debe volver al comportamiento de la especificación.

---

## Estado de M02

**Los dieciséis casos de uso están implementados.** M02 queda cerrado:

| Caso de uso | Qué hace | Estado |
|---|---|---|
| **CU-131** | Administrar el catálogo de cargos | ✅ |
| **CU-132** | Administrar los nueve catálogos paramétricos | ✅ |
| **CU-007** | Registrar nuevo empleado, y abrir su primer vínculo | ✅ |
| **CU-008** | Editar la ficha, auditando campo a campo | ✅ |
| **CU-009** | Consultar la ficha completa | ✅ |
| **CU-010** | Consultar la información propia, con el alcance de RN-09 | ✅ |
| **CU-016** | Buscar y filtrar, excluyendo retirados por defecto | ✅ |
| **CU-018** | Consultar el histórico de retirados | ✅ |
| **CU-017** | Registrar retiro, y con él deshabilitar la cuenta | ✅ |
| **CU-127** | Registrar reingreso, y con él rehabilitarla | ✅ |
| **CU-011** | Generar solicitud de actualización, habilitando campos concretos | ✅ |
| **CU-012** | Iniciar solicitud propia, que nace pendiente de aprobación | ✅ |
| **CU-013** | Aprobar o rechazar, conservando el motivo | ✅ |
| **CU-014** | Actualizar los datos que la solicitud habilita, y consumirla | ✅ |
| **CU-015** | Consultar el historial de auditoría de un empleado | ✅ |
| **CU-019** | Descargar el perfil sociodemográfico en Excel | ✅ |

### Lo que CU-015 y CU-019 cerraron

**El sistema ya puede responder «quién cambió qué y cuándo» sobre una persona.** Era
posible desde M01 —la bitácora existía y se llenaba— pero no era consultable por empleado
sin construir la consulta a mano, y sobre todo no mostraba los valores: el detalle de un
registro devolvía exactamente lo mismo que el listado. Ahora la consulta trae el valor
anterior y el nuevo, que es lo que el paso 3 de CU-015 exige y lo que el paso 6 de CU-005
llamaba «la información completa del evento».

**Los periodos laborales dejaron de estar mezclados.** `periodo_laboral_id` se escribía
desde M02 y no se leía en ninguna parte. Ahora vuelve en cada asiento, y con él se cumple
CU-015 FA-01: el historial de quien reingresó distingue a qué vínculo pertenece cada
registro. La fecha no habría bastado —un asiento del día del reingreso puede ser de
cualquiera de los dos— y esa es la razón entera de que la columna exista.

**CU-019 es la única operación de M02 por la que sale información del sistema**, y la única
lectura que deja asiento. Las otras cuatro consultas no auditan (DEC-091) porque el Anexo H
no tiene literal para ellas y un listado que se abre a diario llenaría la bitácora de
ruido; esta tiene literal propio —`PERFIL_SOCIODEMOGRAFICO_DESCARGADO`— porque el archivo
se va, y una vez fuera Recuca no puede saber quién lo abre, ni retirarlo, ni borrarlo. En
el asiento va el alcance, nunca los datos: volcar las filas exportadas duplicaría en una
tabla de retención indefinida justo los datos sensibles que el caso de uso advierte que hay
que limitar.

**El dato de salud viaja descifrado en ese archivo, y es deliberado.**
`habitos_vida_salud` se guarda cifrado (DEC-087) y se enmascara en la bitácora (DEC-085),
pero el archivo existe para el Programa de Vigilancia Laboral y cifrarlo ahí lo dejaría sin
su única razón de ser. Lo que compensa esa apertura es todo lo demás: rol de administrador,
alcance acotado por los filtros de CU-016, descarga auditada y el aviso de protección de
datos dentro del propio archivo (DEC-101).

**Una nota que el recorte de alcance vuelve importante.** RF-EMP-09 justifica esta descarga
como insumo «del PVL y de la matriz de riesgos SST». Esa matriz no se construye en este
ciclo (DEC-097), de modo que RRHH tendrá que armarla por fuera. Lejos de dejar el caso de
uso sin sentido, eso lo convierte en el **único puente** entre los datos del sistema y el
trabajo de SST que se hará aparte: más necesario, y por lo mismo más delicado.

**Ninguno de los dos exigió tocar el esquema.** La bitácora ya tenía sus tres columnas y
los cuarenta y dos campos del Anexo D ya estaban en la ficha; lo que faltaba era leerlos.

### Lo que CU-011 a CU-014 cerraron

**RN-02 dejó de cumplirse por ausencia y pasa a cumplirse por comprobación.** Hasta esta
tanda, que el empleado no pudiera editar su ficha era cierto porque no existía ninguna
ruta que se lo permitiera. Ahora existe una, y la regla la sostiene el servidor: CU-014
recibe la ficha entera, calcula qué cambió comparándola con la guardada y **rechaza la
petición completa si algún campo modificado queda fuera de la solicitud** (FE-02). Que la
pantalla presente el resto en modo consulta es comodidad; lo que hace cumplir la regla es
esa comparación.

**El intento rechazado se audita aunque la transacción se retroceda.** Se escribe con
`registrar` —transacción propia, DEC-084— precisamente porque el caso de uso va a lanzar
una excepción: con el asiento dentro de la transacción se perdería justo el hecho que
interesa vigilar. Es la misma razón por la que se auditan los intentos fallidos de
autenticación. En el asiento van los **códigos** de los campos que se intentaron cambiar,
nunca los valores: los hábitos de vida y salud son habilitables y la bitácora es de
retención indefinida.

**La auditoría distingue quién cambió la ficha.** CU-008 emite `EMPLEADO_MODIFICADO` con
origen `ADMINISTRADOR` y CU-014 el mismo literal con `EMPLEADO_BAJO_SOLICITUD`. El literal
es el mismo a propósito: lo ocurrido es lo mismo —la ficha cambió— y CU-015 tendrá que
mostrar las dos ediciones juntas en el historial. Lo que las separa es una columna, no una
frase en el motivo, para que quien filtre la bitácora no tenga que leer prosa.

**La solicitud es una llave de un solo uso.** Al guardar pasa a `ATENDIDA` y deja de
habilitar (criterio 4 de CU-014). Con una excepción deliberada: si la ficha recibida es
idéntica a la guardada no hay nada que auditar —la misma regla de CU-008— y la solicitud
**sigue vigente**. Consumirla ahí dejaría al empleado sin su autorización por haber abierto
el formulario y pulsado guardar.

**Dos solicitudes en curso no pueden compartir un campo** (DEC-098). La especificación dice
«sobre los mismos campos» y se interpreta como solapamiento, no como conjuntos idénticos:
si dos vigentes compartieran `eps`, al guardar ese cambio no habría forma de decidir cuál
de las dos se consume, y la que quedara seguiría habilitando un campo ya editado. Es una de
las dos reglas de M02 que la base no hace cumplir —el índice `ix_solicitud_en_curso` no es
único y no podría serlo, porque los campos viven en otra tabla—, de modo que está escrita
una sola vez, en `CamposHabilitables`, y la comparten las dos vías.

**Nada de esto exigió tocar el esquema.** `solicitud_habilitacion`, `solicitud_campo` y
`campo_empleado` existían desde el MER, con sus 42 campos ya cargados por V11 y sus 23
marcados como habilitables.

### Lo que CU-017 y CU-127 cerraron

**M01 dejó de tener código muerto.** `DeshabilitarCuentaPorRetiro` llevaba meses
escrito, probado y **nunca ejecutado**: nadie publicaba el evento que lo dispara.
Lo mismo con el FA-02 de `CrearCuentaDeEmpleado`, escrito antes que su publicador.
Los dos se ejecutan ahora, y hay pruebas que recorren el camino entero.

**Todo el retiro ocurre en una transacción, y de eso depende su corrección.** El
suscriptor de seguridad se ejecuta *dentro* de ella, de modo que si la cuenta no
puede deshabilitarse, el retiro se revierte entero: empleado, vínculo y asiento de
auditoría. Es lo que `Arquitectura.md` §4 exige al declarar inválido el estado
«retirado con cuenta habilitada».

**La regla para los suscriptores que vengan es la contraria.** M03, M05, M14 y M15
también escucharán `EmpleadoRetirado`, y ellos **sí** deben capturar sus
excepciones y no dejarlas escapar: una carga de documento sin cancelar es un
residuo subsanable, no un estado inválido, y su fallo no puede impedir que se
registre un retiro que ya ocurrió en la realidad (RN-14, DEC-077).

### Lo que CU-007 hace y que no se ve en su nombre

**Abre el periodo laboral número 1, en la misma transacción que la ficha**
(DEC-076). Es lo que cierra el agujero más peligroso de M02:
`uq_periodo_uno_vigente` garantiza *a lo sumo* un periodo vigente por empleado,
no *al menos* uno, de modo que la base habría aceptado sin protestar un empleado
activo sin vínculo. El síntoma no habría aparecido aquí sino mucho después, en
M03 o M04, cuando un documento o un contrato no supiera a qué vínculo pertenece.

**No crea la cuenta de acceso.** CU-007 no incluye a CU-003 (RF-USR-01): un
empleado sin cuenta es un estado válido y frecuente. La respuesta lo dice
explícitamente, porque es información del caso de uso y no de la pantalla.

**Comprueba que cada valor de selección pertenezca a su catálogo** (DEC-086). La
clave foránea apunta a `elemento_catalogo` en general, no al catálogo que le toca
a cada columna: el motor aceptaría un valor de ETNIA en `turno_elemento_id` y la
ficha quedaría con un turno llamado «Afrodescendiente». Nada fallaría; solo
saldrían números equivocados en CU-016 y CU-019.

### Lo que CU-008 audita, y lo que no

Un asiento por edición con **solo los campos que cambiaron** y sus dos valores
(RF-EMP-05). Una edición que no cambia nada no deja asiento: abrir una ficha y
pulsar guardar es frecuente, y un asiento por cada vez llenaría la bitácora de
ruido justo donde CU-015 tiene que ser legible.

**Los hábitos de vida y salud son la excepción** (DEC-085): la bitácora registra
*que* cambiaron, quién y cuándo, con el valor sustituido por una máscara. Volcar
ese texto en `valor_nuevo` —`jsonb` en claro, de solo inserción y retención
indefinida— dejaría expuesto para siempre un dato de salud que la propia ficha
guarda cifrado, y anularía ese cifrado: bastaría leer la bitácora.

### Lo que las consultas todavía no muestran

CU-009 paso 3 enumera los bloques del periodo vigente: documentos, contratos,
novedades, capacitaciones y estado de la cuenta de acceso. **El último existe; los
otros cuatro son M03, M04, M05 y M09.** La respuesta los nombra en
`bloquesPendientesDeConstruir` en lugar de omitirlos: una ficha que no menciona
los contratos se lee como «este empleado no tiene contratos», que es una
afirmación falsa. Cada entrada desaparecerá cuando su módulo exista.

**La cuarta dice además que no llegará en este ciclo.** M03, M04 y M05 están
comprometidos y aparecerán; M09 quedó aplazado por DEC-097, y por eso su entrada
lo declara. Un «pendiente» sin más haría esperar indefinidamente un bloque que
nadie va a construir ahora, y la interfaz necesita la distinción para no anunciar
una pestaña que no va a existir.

Lo mismo con `tipoContratoVigente`, que hoy viene siempre nulo: la vista lo
resuelve desde `contratos.contrato`, y esa tabla está vacía hasta M04.

### Carencias conocidas y una cuestión abierta, señaladas dentro del código

- **Los asientos de éxito de M01 siguen escribiéndose en transacción propia**
  (DEC-084), de modo que sobrevivirían al retroceso de su caso de uso y
  afirmarían un hecho que no ocurrió. La regla correcta ya está escrita en el
  puerto `Auditor` y M02 la aplica; corregir las más de treinta llamadas de M01 es
  una revisión pendiente, no un cambio para hacer de paso.

- **Las solicitudes no notifican a nadie.** CU-011 paso 5 dice «registra en la
  auditoría y notifica al empleado», y CU-012 paso 5 lo mismo hacia el
  administrador. Lo primero se hace; lo segundo es M14, del bloque 2. No se
  simula: una notificación fingida haría creer al administrador que el empleado ya
  sabe que puede corregir sus datos. Hasta entonces, avisarle queda fuera del
  sistema.

- **Cuestión abierta · `origen_cambio` no tiene un valor para el empleado que
  todavía no está habilitado** (DEC-099). La columna admite `ADMINISTRADOR`,
  `EMPLEADO_BAJO_SOLICITUD` y `SISTEMA`, y ninguno describe CU-012: el empleado
  actúa, pero está pidiendo la habilitación, no usándola. El asiento se escribe
  con la columna nula —que es lo que su restricción permite— y quién lo hizo consta
  en `rol_actor`. Añadir un cuarto valor `EMPLEADO` es una migración de una línea y
  probablemente lo correcto cuando M03 traiga la segunda acción del empleado sobre
  sus propios datos (CU-022 a CU-025); no se hace ahora porque una migración de
  esquema no se cuela en una tanda de casos de uso.

**Por qué CU-131 y CU-132 primero.** `empleado.cargo_id` y
`empleado.turno_elemento_id` son `NOT NULL`, y los dos catálogos se entregan
**vacíos** a propósito (DEC-074): ningún anexo define los cargos ni los turnos de
Recuca, y precargarlos con valores inventados los metería en fichas reales. Sin al
menos un cargo y un turno no puede registrarse ningún empleado, que es lo que
CU-007 FE-04 describe.

**Lo que el esqueleto de M02 ya tiene además de esos dos casos de uso:**

- Los **diecinueve literales de auditoría** de M02, copiados literal del Anexo H
  (DEC-073), incluida la regla de DEC-075: `TURNO_*` para el catálogo de turnos,
  `ELEMENTO_CATALOGO_*` para los otros ocho.
- Los **tres eventos de dominio** —`EmpleadoRetirado`, `EmpleadoReintegrado` y
  `PeriodoLaboralCerrado`— en `recuca-compartido`, con el puerto
  `PublicadorDeEventos`. Viven en el núcleo compartido y no en `recuca-empleados`
  porque, si vivieran allí, M01 tendría que declararlo como dependencia de
  compilación para suscribirse y la frontera entre contextos dejaría de ser
  verificable.
- La **traducción de los errores de la base a HTTP** (`TraduccionDeRestricciones`).
  Hasta ahora una cédula duplicada devolvía un `500 Ocurrió un error inesperado`;
  ahora devuelve un `409` con el mensaje del flujo de excepción que la exige. M01
  no lo necesitó porque su única restricción de ese tipo la comprueba antes el caso
  de uso; M02 tiene siete.

**Nada de esto exigió tocar el esquema.** Las doce migraciones existentes ya crean
todo lo que M02 necesita.
