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
| Frontend | Angular 22 · todas las pantallas de los módulos construidos, M09 incluido (ver `frontend/LEEME.md`) |

> **El alcance de este ciclo está recortado (DEC-097).** Se construyen ocho módulos y 67
> casos de uso: M01, M02, M03, M04 simplificado, M05, M07, M11 y M14. M08 y M10 quedan
> cubiertos con la biblioteca (DEC-203), de M13 se construyeron los reportes CU-116 y
> CU-117, sin exportar (DEC-204), y M09, que estaba aplazado, se construyó completo
> (DEC-205). El esquema, en cambio, crea las 83 tablas de los catorce esquemas
> (78 hasta V27; V28 añadió cinco de M09): **que una tabla exista no significa que
> su módulo esté construido** (las de M08 y M10 siguen vacías).
>
> **M15 (Firma Digital) no estaba en el recorte de DEC-097** (dependía de contratar
> Viafirma, sin resolver — DEC-183) **pero ya está construido**: CU-122/123/124
> completos, con OpenSign autoalojado (Docker) en vez de Viafirma (DEC-185 a
> DEC-187). Se adelantó porque M04 (DEC-162) y M10 (DEC-183) ya habían quedado
> con huecos esperándolo.

> **Estado al 1 de diciembre de 2026: los ocho módulos comprometidos están
> construidos, más M15, M04 completo, los reportes de M13 y M09 completo
> (DEC-205), y CU-018 completo con la consulta de cada vínculo cerrado
> (DEC-207).** M01, M02, M03, M04, M05, M07, M11 y M14
> completos, revisados a mano por Sofía en el navegador contra su backend real (las
> plantillas de M04, del 13 nov, verificadas en vivo por Claude y sin revisión de Sofía;
> los reportes de M13, del 17 nov, sin revisión de Sofía).
> Esquema en **V29** (copia del PDF firmado, DEC-206). Suite del backend: **615
> pruebas, 0 fallos** (1 dic); frontend: 146 pruebas. Desde DEC-205 hay **correo real por SMTP, opcional**
> (sección «Correo real»). Lo que queda fuera, a propósito, está en «Lo que no se
> construyó» al final de la sección de endpoints.
>
> Las secciones «Estado de M01» y «Estado de M02» de más abajo son la
> fotografía del 14 de septiembre y se conservan como registro; donde algo de
> ellas dejó de ser cierto, lo dice una nota. Para el detalle por tanda,
> `06_Decisiones/Indice_de_Decisiones.md`; por pantalla, `frontend/LEEME.md`.

## Estructura

```
recuca/
├── pom.xml                      Padre. NO hereda de spring-boot-starter-parent (ver abajo)
├── backend/
│   ├── recuca-compartido/       Núcleo compartido. Java puro, CERO dependencias
│   ├── recuca-seguridad/        M01. Dominio y aplicación. Java puro, sin Spring
│   ├── recuca-empleados/        M02. Ídem. NO depende de recuca-seguridad ni al revés
│   ├── recuca-documental/       M03. Gestión documental del empleado
│   ├── recuca-contratos/        M04 simplificado. Contratos y periodo de prueba
│   ├── recuca-novedades/        M05. Novedades, ausentismo y tiempos
│   ├── recuca-asistencia/       M07. Hik-Connect y mapeo de identidad
│   ├── recuca-biblioteca/       M11. Biblioteca documental genérica
│   ├── recuca-notificaciones/   M14. Bandeja y anticipación de alertas
│   ├── recuca-firma/            M15. Firma digital (OpenSign)
│   ├── recuca-reportes/         M13. Reportes de solo lectura (CU-116, CU-117)
│   ├── recuca-capacitaciones/   M09. Planes, sesiones con QR, quiz, inducciones (DEC-205)
│   └── recuca-arranque/         Adaptadores, controladores, migraciones, tareas programadas
├── frontend/recuca-web/         Angular 22. Todas las pantallas (ver frontend/LEEME.md)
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

Flyway aplica las veintisiete migraciones (V1 a V27) al arrancar. La base queda
con 14 esquemas y 78 tablas, las del `Diccionario_Datos_Recuca_v2.0`
(regenerado contra V27 el 17 nov).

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

> **Recuento medido el 17 nov 2026: 565 pruebas, 0 fallos** (arranque 446 ·
> M02 67 · M01 26 · M15 12 · M13 10 · núcleo compartido 4). Se corrió con
> `.\mvnw.cmd test` desde PowerShell, con las variables del `.env` cargadas
> en el proceso y Docker activo para Testcontainers: **las pruebas de
> integración no arrancan sin `RECUCA_HIKCONNECT_*` y `RECUCA_OPENSIGN_*`
> definidas**, aunque no llamen a esos servicios, porque levantan el contexto
> completo de Spring. Los módulos `recuca-documental`, `-contratos`,
> `-novedades`, `-asistencia`, `-biblioteca` y `-notificaciones` no tienen
> pruebas propias: se prueban por HTTP, como `recuca_app`, desde
> `recuca-arranque/src/test/.../integracion`. Lo que dice el resto de esta
> sección es la fotografía de septiembre.

En septiembre eran 280 pruebas, en tres niveles:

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

Están en `backend/recuca-arranque/src/main/resources/db/migration`. De V1 a V12
reproducen el diseño original: ocho van por contexto delimitado y cuatro son
transversales (V1 extensiones y esquemas, V10 vistas de lo derivable, V11 carga
inicial de catálogos, V12 roles y privilegios). De V13 a V27 son los cambios
posteriores, cada uno con su decisión:

| Migración | Qué cambia | Decisión |
|---|---|---|
| V13–V15 | Privilegios puntuales y semilla de anticipación | CU-020, CU-121, CU-054 |
| V16 | `AD_HOC` en `firma.solicitud_firma`, índice del sondeo | DEC-185 |
| V17 | Copia propia del documento enviado a firma | DEC-188 |
| V18 | Documento real del contrato | DEC-189 |
| V19 | Novedad `SANCION_DISCIPLINARIA` | DEC-191 |
| V20 | Documento «Otro» en CU-021 | DEC-191 |
| V21 | Comentarios faltantes de V17 | DEC-192 |
| V22 | Un solo dispositivo activo por empleado | DEC-192 |
| V23 | Solicitud de carga «Otro» | DEC-193 |
| V24 | Aviso de solicitud vigente atrasada | DEC-194 |
| V25 | Periodo de prueba del contrato | DEC-195 |
| V26 | Estado de la firma en el contrato y en el documento de la ficha | DEC-200 |
| V27 | Retira un esquema de cinco tablas que ningún caso de uso usaba; actualiza diecisiete comentarios | DEC-203 |

 **Nunca se edita una migración ya aplicada**: Flyway guarda la suma de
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

## Endpoints de M03 a M15

Todos exigen token. «Admin» significa `hasRole('ADMINISTRADOR')` en el
servidor; «Titular» significa que el recurso sale de la sesión, nunca de un
id en la ruta (DEC-089). Las rutas de «verificación» son escotillas
operativas: ejecutan a mano la misma tarea que corre sola cada día a las
6 a. m. (`VerificacionDeVencimientosProgramada`), para forzarla o probarla.

**Lo que se añadió a M01 después de septiembre:** `GET
/api/seguridad/cuentas/empleado/{empleadoId}` (admin, 404 si no tiene cuenta),
que traduce `empleado.id` a `cuenta_acceso.id` para M15 (DEC-186).

### M03 · Gestión documental

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| GET · POST | `/api/documental/tipos-documento` | CU-020 · catálogo de tipos | Admin |
| GET | `/api/documental/tipos-documento/seleccionables` | CU-020 · tipos activos | Token |
| PUT | `/api/documental/tipos-documento/{id}` | CU-020 · editar | Admin |
| POST | `/api/documental/tipos-documento/{id}/desactivacion` · `/reactivacion` | CU-020 | Admin |
| POST | `/api/documental/empleados/{empleadoId}/documentos` | CU-021 · cargar (multipart; tipo del catálogo u «Otro»). Con `periodoLaboralId`, CU-017 FA-01: solo el vínculo que cerró el retiro de un retirado; si no, 409 `VINCULO_NO_ADMITE_CARGA` (DEC-207) | Admin |
| GET | `/api/documental/empleados/{empleadoId}/documentos[?periodoLaboralId]` | Documentos del vínculo vigente (tarjeta de la ficha); con `periodoLaboralId`, los de ese vínculo (CU-018, DEC-207) | Admin |
| GET | `/api/documental/documentos/{id}` | Detalle (pantallas de CU-028 y CU-029) | Admin |
| POST | `/api/documental/documentos/{id}/retiro` | CU-026 · retirar con motivo | Admin |
| POST | `/api/documental/documentos/{id}/vencimiento` | CU-029 · corregir vencimiento | Admin |
| GET | `/api/documental/documentos/{id}/versiones` | CU-028 · versiones históricas | Admin |
| GET | `/api/documental/documentos/{id}/versiones/{numero}/descargar` | CU-028 | Admin |
| GET | `/api/documental/documentos/propios` | CU-027 · mis documentos | Titular |
| GET | `/api/documental/documentos/{id}/descargar` | Descargar | Admin o titular |
| POST | `/api/documental/solicitudes-de-carga` | CU-022 · habilitar una carga (tipo u «Otro») | Admin |
| POST · GET | `/api/documental/solicitudes-de-carga/propias` | CU-024 · pedir y ver las propias | Titular |
| GET | `/api/documental/solicitudes-de-carga/pendientes` | CU-025 · bandeja | Admin |
| GET | `/api/documental/solicitudes-de-carga/{id}` | Detalle | Admin o titular |
| POST | `/api/documental/solicitudes-de-carga/{id}/aprobacion` · `/rechazo` | CU-025 · resolver | Admin |
| POST | `/api/documental/solicitudes-de-carga/{id}/carga` | CU-023 · atender (multipart) | Titular |
| POST | `/api/documental/verificaciones-de-vencimiento` | CU-030 · escotilla | Admin |
| POST | `/api/documental/verificaciones-de-solicitudes-de-carga` | Solicitudes atrasadas (DEC-194) · escotilla | Admin |

### M02, añadido después de septiembre

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| POST | `/api/solicitudes/verificaciones-de-atraso` | Solicitudes de actualización atrasadas (DEC-194) · escotilla | Admin |

### M04 · Contratos (simplificado)

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| POST | `/api/empleados/{empleadoId}/contratos` | CU-031 · registrar (multipart: archivo y periodo de prueba opcionales; FA-02 histórico) | Admin |
| GET | `/api/empleados/{empleadoId}/contratos[?periodoLaboralId]` | CU-033 · historial; con `periodoLaboralId`, solo ese vínculo (CU-018, DEC-207) | Admin |
| POST | `/api/contratos/{id}/renovacion` | CU-032 · renovar (multipart) | Admin |
| POST | `/api/contratos/{id}/terminacion` | CU-038 · terminar | Admin |
| POST | `/api/contratos/{id}/periodo-de-prueba` | Corregir o quitar el periodo de prueba (DEC-195) | Admin |
| GET | `/api/contratos/{id}/descargar` | Documento del contrato: el generado desde plantilla si lo hay (DEC-202), si no el subido a mano (DEC-189) | Admin |
| GET | `/api/contratos/plantillas` | CU-036 · plantillas con su versión vigente | Admin |
| GET | `/api/contratos/plantillas/campos` | CU-036 · campos `{{codigo}}` que una plantilla puede usar | Admin |
| POST | `/api/contratos/plantillas` | CU-036 · plantilla nueva (multipart: nombre, tipoContrato, archivo .docx) | Admin |
| POST | `/api/contratos/plantillas/{id}/versiones` | CU-036 FA-02 · versión nueva (multipart) | Admin |
| POST | `/api/contratos/plantillas/{id}/desactivacion` | CU-036 FA-01 · desactivar | Admin |
| GET | `/api/contratos/plantillas/{id}/versiones` | CU-036 · versiones de una plantilla | Admin |
| GET | `/api/contratos/plantillas/versiones/{versionId}/descargar` | CU-036 · el Word de una versión | Admin |
| GET | `/api/contratos/{id}/plantillas-disponibles` | CU-034 paso 2 · plantillas activas del tipo del contrato | Admin |
| POST | `/api/contratos/{id}/documentos-generados` | CU-034 · generar desde `{plantillaId}` (409 FE-02, 502 FE-03) | Admin |
| GET | `/api/contratos/{id}/documentos-generados` | CU-034 · documentos generados, el vigente primero | Admin |
| POST | `/api/contratos/verificaciones-de-vencimiento` | CU-037 · escotilla | Admin |
| POST | `/api/contratos/verificaciones-de-periodo-de-prueba` | CU-037 ampliado (DEC-195) · escotilla | Admin |

### M05 · Novedades y tiempos

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| POST | `/api/ausentismo/mi-ausentismo/solicitudes` | CU-039 · radicar | Titular |
| GET | `/api/ausentismo/solicitudes/pendientes` | CU-041 · bandeja | Admin |
| GET | `/api/ausentismo/solicitudes/{id}` | Detalle | Admin |
| POST | `/api/ausentismo/solicitudes/{id}/aprobacion` · `/rechazo` | CU-041 · resolver | Admin |
| POST | `/api/ausentismo/empleados/{empleadoId}/novedades` | CU-040 · registrar novedad | Admin |
| POST | `/api/ausentismo/empleados/{empleadoId}/incapacidades` | CU-044 · registrar incapacidad | Admin |
| POST | `/api/ausentismo/empleados/novedades/{novedadId}/soporte` | CU-043 · soporte (multipart) | Admin |
| GET | `/api/ausentismo/empleados/{empleadoId}/historial[?periodoLaboralId]` | CU-049 · historial; con `periodoLaboralId`, solo ese vínculo (CU-018, DEC-207) | Admin |
| GET | `/api/ausentismo/empleados/{empleadoId}/calendario` | CU-051, CU-052 · calendario del empleado | Admin |
| GET · PUT | `/api/ausentismo/empleados/{empleadoId}/saldo-vacaciones` | CU-045 · saldo | Admin |
| POST | `/api/ausentismo/empleados/{empleadoId}/marcaciones-manuales` | CU-054 · marcación manual | Admin |
| GET | `/api/ausentismo/empleados` | CU-042 · buscar empleado | Admin |
| GET | `/api/ausentismo/panel-de-indicadores` | CU-047 · indicadores | Admin |
| GET | `/api/ausentismo/ausentes-del-dia` | CU-048 · ausentes del día | Admin |
| GET | `/api/ausentismo/marcaciones-del-dia` | Marcaciones del día (panel) | Admin |
| GET | `/api/ausentismo/consolidado-general` | CU-053 · consolidado | Admin |
| GET | `/api/ausentismo/calendario-general` | Panel general (DEC-167) | Admin |
| GET | `/api/ausentismo/caracterizacion` | RGH-008 en Excel, auditado (DEC-196) | Admin |
| GET | `/api/ausentismo/empleados/novedades/{novedadId}/soporte/descargar` | Soporte de la novedad (vigente, o `?numero=`), auditado (DEC-204) | Admin |

### M07 · Asistencia

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| POST | `/api/asistencia/sincronizacion` | CU-057 · sincronizar desde Hik-Connect | Admin |
| GET | `/api/asistencia/mapeo-de-identidad` | CU-058 · empleados y su identificador | Admin |
| GET | `/api/asistencia/mapeo-de-identidad/pendientes` | CU-058 paso 3 · identificadores sin mapear | Admin |
| POST | `/api/asistencia/mapeo-de-identidad` | CU-058 · asignar (un dispositivo por empleado, DEC-192) | Admin |
| POST | `/api/asistencia/mapeo-de-identidad/reasignar` | CU-058 FA-02 | Admin |

### M11 · Biblioteca documental

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| GET · POST | `/api/biblioteca/bibliotecas` | CU-107 · listar y crear (con su carpeta raíz) | Admin |
| POST | `/api/biblioteca/bibliotecas/{id}/renombrar` · `/desactivacion` · `/reactivacion` | CU-107 | Admin |
| GET | `/api/biblioteca/bibliotecas/{id}/raiz` · `/carpetas` | CU-108 | Admin |
| GET | `/api/biblioteca/carpetas/{id}` | CU-108 · contenido | Admin |
| POST | `/api/biblioteca/carpetas/{padreId}/subcarpetas` | CU-108 · crear | Admin |
| POST | `/api/biblioteca/carpetas/{id}/renombrar` · `/movimiento` | CU-108 | Admin |
| GET | `/api/biblioteca/carpetas/{id}/conteo-de-archivos` | CU-108 · antes de retirar | Admin |
| POST | `/api/biblioteca/carpetas/{id}/retiro` · `/restauracion` | CU-108 · retirar y restaurar (FA-03) | Admin |
| POST | `/api/biblioteca/carpetas/{carpetaId}/archivos` | CU-109 · subir o versionar (multipart) | Admin |
| GET | `/api/biblioteca/archivos/{id}/descargar` | CU-109 FA-02 | Admin |
| GET | `/api/biblioteca/archivos/{id}/versiones` | CU-110 · historial | Admin |
| GET | `/api/biblioteca/archivos/{id}/versiones/{numero}/descargar` | CU-110 | Admin |
| POST | `/api/biblioteca/archivos/{id}/versiones/{numero}/restauracion` | CU-110 FA-02 · restaurar como vigente | Admin |

### M09 · Capacitaciones

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| POST | `/api/capacitaciones/actividades/vista-previa-destinatarios` | CU-071 paso 6, FE-01 · a quiénes alcanza el público (solo activos) | Admin |
| POST | `/api/capacitaciones/actividades` | CU-071 · programar (FA-01 una sesión por mes, FE-02 ventana, FE-03 meses pasados) | Admin |
| GET | `/api/capacitaciones/actividades?plan&anio` | CU-072 · calendario de un plan | Admin |
| GET | `/api/capacitaciones/actividades/{id}` | CU-072 paso 3 · detalle con sesiones, destinatarios y cuestionario | Admin |
| POST | `/api/capacitaciones/actividades/{id}/reprogramacion` | CU-071 FA-02 · cambiar los meses (409 `SESION_CON_REGISTROS`) | Admin |
| GET · PUT | `/api/capacitaciones/actividades/{id}/cuestionario` | CU-076 · ver o guardar (versión nueva) | Admin |
| POST | `/api/capacitaciones/actividades/{id}/cuestionario/retiro` | CU-076 FA-01 · dejar sin cuestionario | Admin |
| GET | `/api/capacitaciones/sesiones/{id}` | La sesión, con su enlace si tiene QR | Admin |
| PUT | `/api/capacitaciones/sesiones/{id}/fecha` | Fecha y ventana; genera el QR (CU-073) | Admin |
| GET | `/api/capacitaciones/sesiones/{id}/qr` | CU-073 · imagen PNG del QR vigente | Admin |
| POST | `/api/capacitaciones/sesiones/{id}/qr/regeneracion` | CU-073 FA-01 | Admin |
| POST | `/api/capacitaciones/sesiones/{id}/convocatoria` | CU-074 · convocar (bandeja + correo con QR) | Admin |
| POST | `/api/capacitaciones/sesiones/{id}/convocatoria/{empleadoId}/reenvio` | CU-074 FA-01 · mismo QR | Admin |
| GET | `/api/capacitaciones/sesiones/{id}/convocatorias` | CU-074 criterio 3 · cada envío con su resultado | Admin |
| GET | `/api/capacitaciones/sesiones/{id}/asistencias` | CU-078 · asistentes, origen, quiz y convocados ausentes | Admin |
| GET | `/api/capacitaciones/asistencias/{id}/respuestas` | CU-078 paso 4 · contra la versión respondida | Admin |
| POST | `/api/capacitaciones/sesiones/{id}/asistencias-manuales` | CU-079 · varios a la vez, resultado por empleado | Admin |
| GET · POST | `/api/capacitaciones/sesiones/{id}/evidencias` | CU-080 · listar (`?incluirRetiradas`) y cargar (multipart: PDF, JPG o PNG) | Admin |
| POST | `/api/capacitaciones/evidencias/{id}/retiro` | CU-080 FA-02 | Admin |
| GET | `/api/capacitaciones/evidencias/{id}/descargar` | Descarga auditada | Admin |
| PUT | `/api/capacitaciones/sesiones/{id}/observaciones` | CU-080 · observaciones, aparte de los archivos (FE-02) | Admin |
| GET | `/api/capacitaciones/ejecucion?plan&anio[&mes][&trimestre]` | CU-083 · porcentaje por sesiones (FE-01 sin porcentaje) | Admin |
| POST | `/api/capacitaciones/verificaciones` | Escotilla de la tarea de las 6 a. m. | Admin |
| GET · POST | `/api/capacitaciones/externas` | CU-081 · listar y registrar (multipart: `participantes`, `certificado`, `certificado_<empleadoId>`) | Admin |
| GET | `/api/capacitaciones/externas/{id}` · `/certificado[?empleadoId]` | CU-081 · detalle y certificado (auditado) | Admin |
| GET · POST | `/api/capacitaciones/inducciones` | CU-082 · listar con pendientes y crear | Admin |
| GET · PUT | `/api/capacitaciones/inducciones/{id}` | CU-082 · detalle (resultados y pendientes) y modificar o desactivar | Admin |
| PUT | `/api/capacitaciones/inducciones/{id}/examen` | Examen nativo, versionado como CU-076 | Admin |
| POST | `/api/capacitaciones/inducciones/{id}/resultados-manuales` | CU-082 FA-02 · inducción presencial | Admin |
| GET | `/api/capacitaciones/empleados/{id}/historial[?incluirPeriodosAnteriores][?periodoLaboralId]` | CU-078 FA-01 · tarjeta de la ficha; con `periodoLaboralId`, solo ese vínculo, y manda sobre la casilla (CU-018, DEC-207) | Admin |
| GET | `/api/capacitaciones/asistencia/{codigo}` | CU-075 · lo que muestra el QR (409 `QR_INVALIDADO`, 404 si no existe) | Titular |
| POST | `/api/capacitaciones/asistencia/{codigo}/confirmacion` | CU-075 · confirmar (fuera de ventana 409) | Titular |
| GET | `/api/capacitaciones/mis-capacitaciones` | Sesiones convocadas, quiz pendiente e inducciones | Titular |
| GET · POST | `/api/capacitaciones/mis-asistencias/{id}/quiz` | CU-077 · sin la respuesta correcta; 409 `PREGUNTAS_SIN_RESPONDER` con la lista | Titular |
| GET | `/api/capacitaciones/mis-inducciones/{id}` | CU-082 · contenido y examen, o el resultado | Titular |
| POST | `/api/capacitaciones/mis-inducciones/{id}/examen` | CU-082 · presentar; avisa al administrador | Titular |

Módulo `recuca-capacitaciones` (DEC-205), con `dominio` y `aplicacion`. Lee de
M02 por `EmpleadosParaCapacitaciones` y avisa por `AvisosDeCapacitacion`
(bandeja de M14 y correo SMTP); el QR lo genera ZXing (`CodigosQrZxing`). Los
adaptadores JDBC son `ActividadJdbc`, `SesionJdbc`, `ConvocatoriaJdbc`,
`AsistenciaJdbc`, `CuestionarioJdbc`, `EvidenciaJdbc`, `CapacitacionExternaJdbc`
e `InduccionJdbc`. La tarea `CapacitacionesProgramada` corre a las 6 a. m.:
convoca las sesiones de mañana que nadie convocó, manda el recordatorio del día
a quien no ha confirmado, actualiza el estado de las actividades y avisa las
inducciones pendientes. El esquema lo complementa **V28** (cinco tablas, de 78
a 83). Las exportaciones de CU-072, CU-078 y CU-083 no se construyen
(CU-118-A, DEC-204).

### Correo real (DEC-205)

`ServidorDeCorreo` envía por SMTP si hay `RECUCA_SMTP_HOST`; si no, el backend
arranca igual y nada se finge: la convocatoria queda «sin servidor de correo» y
el enlace de CU-128 como fallo de envío (FE-04). Variables opcionales:
`RECUCA_SMTP_HOST`, `RECUCA_SMTP_PUERTO` (587), `RECUCA_SMTP_USUARIO`,
`RECUCA_SMTP_CLAVE`, `RECUCA_SMTP_STARTTLS` (false), `RECUCA_CORREO_REMITENTE` y
`RECUCA_URL_PUBLICA_WEB` (`http://localhost:4200`, base del enlace del QR y del
de recuperación). En local: `RECUCA_SMTP_HOST=localhost`, `RECUCA_SMTP_PUERTO=1026`
(el MailHog de OpenSign; el buzón en http://localhost:8026). Salen por ahí:
- la convocatoria de M09 con el QR;
- el enlace de CU-128, que se abre en `/acceso/restablecer`;
- el aviso de contraseña modificada;
- el aviso de cuenta deshabilitada por retiro;
- los avisos de seguridad de RF-USR-15.

**Para producción falta elegir proveedor SMTP y sus credenciales.**

### M13 · Reportes

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| GET | `/api/reportes/ausentismos?desde&hasta` | CU-117 · novedades del periodo, totales por tipo (FA-02) y totales. Filtros: `tipo`, `causaMedica` (FA-01), `estado`, `cargoId`, `area`, `empleadoId`, `incluirPeriodosAnteriores` (RN-13) | Admin |
| GET | `/api/reportes/ausentismos/{novedadId}` | CU-117 paso 5 · detalle con código de enfermedad y versiones del soporte | Admin |
| GET | `/api/reportes/asistencia?desde&hasta[&cargoId][&area]` | CU-116 · por empleado activo y totales por cargo (FA-01) | Admin |

Módulo `recuca-reportes` (DEC-204): solo lee, por dos puertos que implementa
`recuca-arranque` (`LecturaDeAusentismosJdbc`, `LecturaDeAsistenciaJdbc`, este
sobre `reportes.v_calendario_empleado`). Un rango invertido responde 409
`RANGO_INCOHERENTE`, y uno de más de 366 días, 409 `RANGO_DEMASIADO_AMPLIO`. En
CU-117 los totales suman solo las novedades aprobadas, con sus días digitados
completos; en CU-116 se cuentan días calendario distintos. **No hay
exportación**: CU-118-A no se construye, porque la exportación la da la
caracterización RGH-008 (`/api/ausentismo/caracterizacion`).

### M14 · Notificaciones

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| GET | `/api/notificaciones` | CU-120 · bandeja | Titular |
| GET | `/api/notificaciones/no-leidas/contador` | CU-120 FA-03 | Titular |
| POST | `/api/notificaciones/{id}/leida` · `/api/notificaciones/leidas` | CU-120 · marcar leída(s) | Titular |
| GET · PUT | `/api/notificaciones/configuracion-de-anticipacion` | CU-121 | Admin |
| POST | `/api/notificaciones/configuracion-de-anticipacion/restablecer` | CU-121 | Admin |

CU-119 (generar la notificación) no tiene endpoint: lo invocan los demás
módulos por puerto.

### M15 · Firma digital

| Método | Ruta | Caso de uso | Quién |
|---|---|---|---|
| POST | `/api/firma/solicitudes` | CU-122 · enviar (multipart; catálogo, contrato u «Otro»; orden secuencial opcional) | Admin |
| GET | `/api/firma/solicitudes` | Panel: solo `PENDIENTE_DE_FIRMA` (DEC-187) | Admin |
| GET | `/api/firma/solicitudes/todas` | Todas, cualquier estado | Admin |
| GET | `/api/firma/solicitudes/firmante/{cuentaId}` | Lo que firmó o debe firmar una cuenta | Admin |
| GET | `/api/firma/solicitudes/{id}` | CU-124 · evidencia (identidad, fecha y huella SHA-256 del documento firmado, DEC-199) | Admin |
| GET | `/api/firma/solicitudes/{id}/descargar` | Copia propia: `?copia=firmada` (el PDF firmado, DEC-206), `?copia=original` (lo enviado, DEC-188); sin parámetro, la firmada si existe | Admin |
| GET | `/api/firma/mis-firmas` | CU-124 FA-03 | Titular |

CU-123 no tiene endpoint: OpenSign autoalojado no tiene webhooks y el estado lo
trae un sondeo programado cada 5 minutos
(`ActualizarEstadoDeSolicitudesDeFirmaProgramada`). Si OpenSign no responde,
el envío queda guardado como `FALLIDA` y la API responde **502
`PROVEEDOR_DE_FIRMA_NO_DISPONIBLE`**.

**Copia del PDF firmado (DEC-206).** En cada vuelta, el mismo sondeo descarga de
OpenSign el PDF de toda solicitud `FIRMADO` que todavía no tenga copia propia
(`archivo_firmado_*`, V29) y lo guarda en la carpeta `firma` del almacén. Si
OpenSign no lo entrega, lo reintenta en la vuelta siguiente; el log dice
cuántas quedan pendientes. Si el documento es del catálogo, la copia queda
además como versión nueva en la ficha (origen `FIRMA_DIGITAL`).

### M15 · OpenSign local, para desarrollo

La receta está en `puesta_en_marcha/opensign/` (`docker-compose.yml`,
`Caddyfile`, `.env.ejemplo` y su `LEEME.md`). Son cinco servicios en la red
`opensign-test_app-network`:

| Contenedor | Puerto | Para qué |
|---|---|---|
| `opensign-test-mongo` | 27019 | Base de OpenSign |
| `opensign-test-server` | 8090→8080 | Servidor (parse-server) |
| `opensign-test-client` | 3010→3000 | Interfaz web de OpenSign |
| `opensign-test-caddy` | 3011 | Proxy inverso: **es la URL que va en `RECUCA_OPENSIGN_URL`** |
| `opensign-test-mailhog` | 1026, 8026 | Captura los correos de invitación a firmar |

```powershell
cd puesta_en_marcha\opensign
docker compose up -d        # copiar antes .env.ejemplo a .env y llenarlo
```

**Se detienen solos** (por ejemplo, al reiniciar Docker Desktop). Si «Enviar a
firma» responde 502 `PROVEEDOR_DE_FIRMA_NO_DISPONIBLE` o la traza muestra
`ConnectException` hacia `localhost:3011`, no es un defecto del código: vuelva a
correr `docker compose up -d` en esa carpeta. Nunca `docker compose down -v`,
que borra la cuenta y los documentos de OpenSign.

La receta se reconstruyó el 12 de noviembre de 2026 desde los contenedores de
agosto, cuyo `docker-compose.yml` original se había perdido; cómo, y qué se
comprobó, está en `puesta_en_marcha/opensign/LEEME.md`, junto con los pasos
para una máquina nueva. Para producción hace falta una instancia propia
(certificado y correo reales, imágenes con versión fija) y cambiar las cuatro
variables `RECUCA_OPENSIGN_*`.

### Lo que no se construyó, a propósito

- ~~M09~~: estaba aquí hasta el 23 nov 2026. DEC-205 lo construyó completo
  (CU-071 a CU-083), sin las exportaciones que invocaban CU-118-A.
- **M13 · CU-118-A** (exportar un reporte a Excel o PDF): no se construye. La
  exportación que la empresa necesita ya la da la caracterización RGH-008
  (DEC-196, DEC-204). **CU-115** (reporte de vencimientos) sigue opcional.
- **M08 y M10**: cubiertos con la biblioteca (DEC-203): sus planillas, matrices,
  planes y PHVA se organizan como archivos en carpetas. Sus tablas existen y
  están vacías.
- ~~M04 · CU-034, CU-035 y CU-036~~: estaban aquí hasta el 13 nov 2026.
  DEC-201 los reabrió y DEC-200 y DEC-202 los construyeron: plantillas en Word,
  conversión a PDF con Gotenberg (`puesta_en_marcha/gotenberg/`) y estado de la
  firma en el contrato.
- **M11 · CU-109 FA-03 y FA-04** (exportar e importar una carpeta completa):
  son la migración desde Google Drive, no el uso diario (DEC-190).
- **M07 · CU-059 en el backend**: las horas trabajadas se calculan en el
  frontend sobre lo que el backend ya entrega (DEC-179, DEC-180).
- ~~Correo real~~: desde DEC-205 hay SMTP opcional (ver «Correo real» arriba).
  Sin `RECUCA_SMTP_HOST` sigue sin salir ningún correo, y queda dicho en la
  traza y en cada envío.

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
como insumo «del PVL y de la matriz de riesgos SST». Esa matriz es un archivo que SST
mantiene en la biblioteca (DEC-203), fuera de los datos del sistema. Lejos de dejar el caso de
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

> **Nota del 12 nov.** Desde M03, M04 y M05, `bloquesPendientesDeConstruir`
> trae una sola entrada: capacitaciones (M09, aplazado). Lo que sigue es el
> texto de septiembre.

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

- **[Resuelto el 23 sep por DEC-163 y DEC-164: las solicitudes notifican por la
  bandeja de M14; lo que sigue sin existir es el correo.] Las solicitudes no
  notifican a nadie.** CU-011 paso 5 dice «registra en la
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

**Nada de esto exigió tocar el esquema.** Las doce migraciones que existían entonces ya crean
todo lo que M02 necesita.
