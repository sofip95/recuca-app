# Recuca — Guía desde cero

**Para una máquina Windows recién formateada, sin nada instalado.**
Escrita el 4 de septiembre de 2026, verificada contra los archivos reales del
proyecto. **Actualizada el 30 de noviembre de 2026**: Gotenberg, obligatorio
desde el 13 nov (B.2 y B.4), el correo real por SMTP, opcional (B.2), las 29
migraciones (B.4) y las pruebas de hoy (B.10). La actualización anterior, del
12 nov, añadió las variables de M07 y M15 y OpenSign local.

Son dos partes. La **Parte A** instala los programas (una vez en la vida de la
máquina). La **Parte B** pone el sistema en marcha (una vez en la vida del
proyecto). Al final, arrancar todo son dos comandos.

Tiempo estimado: **1 a 2 horas**, casi todo esperando descargas.

> **Regla que evita el 80 % de los problemas:** cada vez que instale algo,
> **cierre la terminal y abra una nueva**. Windows solo actualiza el PATH en
> terminales nuevas. Si un comando "no se reconoce" justo después de
> instalarlo, casi siempre es esto.

---

# PARTE A · Instalar los programas

## A.0 · Abrir la terminal correcta

Presione la tecla **Windows**, escriba `terminal`, y abra **Windows Terminal**
(o **PowerShell** si no aparece). Todo lo de esta guía se escribe ahí.

Compruebe que tiene el instalador de paquetes de Windows:

```powershell
winget --version
```

Si responde con un número (por ejemplo `v1.11.400`), siga por el camino rápido.
Si dice que no se reconoce, use el **camino manual** de A.2.

---

## A.1 · Camino rápido (recomendado)

Cuatro comandos. Cada uno pedirá aceptar los términos de la fuente la primera
vez: responda `Y`.

```powershell
winget install Microsoft.OpenJDK.21
winget install OpenJS.NodeJS.LTS
winget install PostgreSQL.PostgreSQL.18
winget install Microsoft.VisualStudioCode
```

**Atención al tercero.** El instalador de PostgreSQL abre una ventana gráfica y
le pide cosas. Responda así:

| Pantalla | Qué poner |
|---|---|
| Installation Directory | Deje el que propone |
| Select Components | Deje todo marcado |
| Data Directory | Deje el que propone |
| **Password** | **Una contraseña para el usuario `postgres`. ANÓTELA.** La va a necesitar en B.1 y no hay forma fácil de recuperarla |
| Port | **5432** (el que viene) |
| Locale | `Spanish, Colombia` o `Default locale`, cualquiera sirve |
| Stack Builder (al final) | **Desmarque la casilla.** No hace falta |

**Maven no está en la lista y es a propósito:** el proyecto ya trae el *Maven
Wrapper* (`mvnw.cmd`), que descarga Maven solo la primera vez que compile. No
instale Maven.

Ahora **cierre la terminal y abra una nueva.**

---

## A.2 · Camino manual (si no hay `winget`)

Descargue e instale, en este orden. En todos deje las opciones por omisión
salvo donde se indique:

| Programa | Dónde | Nota |
|---|---|---|
| **JDK 21** | <https://learn.microsoft.com/java/openjdk/download> → *Windows x64 .msi* | Marque **"Add to PATH"** y **"Set JAVA_HOME"** si el instalador lo ofrece |
| **Node.js 24 LTS** | <https://nodejs.org/en/download> → *Windows Installer (.msi) LTS* | |
| **PostgreSQL 18** | <https://www.postgresql.org/download/windows/> → *Download the installer* | Siga la tabla de A.1 |
| **VS Code** | <https://code.visualstudio.com/> | Marque *"Agregar al PATH"* |

Cierre la terminal y abra una nueva.

---

## A.3 · Comprobar que quedó todo

Pegue esto tal cual:

```powershell
java -version
node -v
npm -v
```

Debe responder, respectivamente: una versión **21**, una **v24.x** (o v22.22.3
o superior) y un número de npm. Si alguno falla, vuelva a A.1 con ese solo
programa.

`psql` todavía no va a funcionar. Es normal: su carpeta no se agrega al PATH
sola. Eso lo arregla A.5.

---

## A.4 · Definir `JAVA_HOME` (obligatorio)

**Este paso no es opcional.** `mvnw.cmd` lee `JAVA_HOME` y se niega a
compilar si no existe, aunque `java -version` funcione. Lo comprobé en el
propio script.

Primero mire si ya está definida:

```powershell
$env:JAVA_HOME
```

Si no imprime nada, defínala. Este comando busca el JDK y la escribe sola:

```powershell
$jdk = (Get-ChildItem "C:\Program Files\Microsoft" -Directory -ErrorAction SilentlyContinue |
        Where-Object Name -like "jdk-21*" | Select-Object -First 1).FullName
if (-not $jdk) {
    $jdk = (Get-ChildItem "C:\Program Files\Eclipse Adoptium","C:\Program Files\Java" -Directory -ErrorAction SilentlyContinue |
            Where-Object Name -like "*21*" | Select-Object -First 1).FullName
}
if ($jdk) {
    [Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk, "User")
    Write-Host "JAVA_HOME = $jdk"
} else {
    Write-Host "No encontré el JDK. Búsquelo a mano en C:\Program Files" -ForegroundColor Red
}
```

**Cierre la terminal, abra una nueva** y verifique:

```powershell
$env:JAVA_HOME
```

Debe imprimir una ruta que termine en algo como `jdk-21.0.x`.

---

## A.5 · Agregar `psql` al PATH

```powershell
$pg = "C:\Program Files\PostgreSQL\18\bin"
if (Test-Path $pg) {
    $actual = [Environment]::GetEnvironmentVariable("Path", "User")
    if ($actual -notlike "*$pg*") {
        $nuevo = if ([string]::IsNullOrEmpty($actual)) { $pg } else { "$actual;$pg" }
        [Environment]::SetEnvironmentVariable("Path", $nuevo, "User")
        Write-Host "psql agregado al PATH"
    } else { Write-Host "Ya estaba" }
} else { Write-Host "No existe $pg — revise dónde quedó instalado PostgreSQL" -ForegroundColor Red }
```

**Cierre la terminal, abra una nueva** y verifique:

```powershell
psql --version
```

Debe decir `psql (PostgreSQL) 18.x`.

---

## A.6 · Extensiones de VS Code

```powershell
code --install-extension vscjava.vscode-java-pack
code --install-extension vmware.vscode-boot-dev-pack
code --install-extension Angular.ng-template
code --install-extension ms-ossdata.vscode-pgsql
```

Si `code` no se reconoce, abra VS Code a mano y busque esas cuatro en el panel
de extensiones (el icono de los cuadritos).

**Fin de la Parte A.** Los programas están. Nada de esto se repite.

---

# PARTE B · Poner el sistema en marcha

A partir de aquí trabajamos dentro de la carpeta del proyecto:

```powershell
cd "C:\Users\recur\Downloads\RECUCA\07_Construcción\recuca-app"
```

*(Consejo: escriba `cd "C:\Users\recur\Downloads\RECUCA\07_Con` y pulse **Tab**;
PowerShell completa el nombre con la tilde.)*

---

## B.1 · Crear la base de datos y los dos roles

Entre a PostgreSQL como superusuario. Le va a pedir la contraseña que anotó en
A.1:

```powershell
psql -U postgres
```

El prompt cambia a `postgres=#`. Pegue esto **cambiando solo las dos
contraseñas** (invente dos, anótelas):

```sql
CREATE ROLE recuca_migracion LOGIN PASSWORD 'clave_migracion_123';
CREATE ROLE recuca_app       LOGIN PASSWORD 'clave_app_456';
CREATE ROLE recuca_lectura   NOLOGIN;
CREATE DATABASE recuca OWNER recuca_migracion;
```

Compruebe que quedaron los tres antes de seguir:

```sql
SELECT rolname, rolcanlogin FROM pg_roles WHERE rolname LIKE 'recuca%';
```

Deben salir **tres** filas: `recuca_app` y `recuca_migracion` con `t`,
`recuca_lectura` con `f`.

Cada línea debe responder `CREATE ROLE` / `CREATE DATABASE`. Salga con:

```sql
\q
```

**Por qué así, y no dejando que la migración lo haga.** La migración `V12` crea
esos roles si faltan, pero los crea `NOLOGIN` y sin contraseña — a propósito:
una migración versionada no debe llevar credenciales (RF-USR-14). Y la
aplicación necesita conectarse como `recuca_app` en el **mismo** arranque en
que Flyway migra. Si los crea la migración, el arranque falla con
`FATAL: role "recuca_app" is not permitted to log in`. Creándolos antes con
contraseña, el `IF NOT EXISTS` de `V12` los respeta y solo les da privilegios.

Y `recuca_migracion` tiene que ser **dueño** de la base, no solo tener permisos:
la migración `V1` instala las extensiones `citext`, `btree_gist`, `pgcrypto` y
`pg_trgm`, y eso lo puede hacer el dueño de la base.

**Y `recuca_lectura` hay que crearlo aunque nadie se conecte con él.** `V12`
intenta crearlo, y crear roles exige el atributo `CREATEROLE`, que
`recuca_migracion` no tiene. Si falta, la migración falla con
`se ha denegado el permiso para crear el rol`. Va sin `LOGIN` y sin contraseña
—es el rol de solo lectura para reportes— exactamente como `V12` lo habría
creado.

La razón de fondo: `V12` se escribió para el montaje con Docker del `LEEME.md`,
donde `POSTGRES_USER=recuca_migracion` queda creado **como superusuario** y
`CREATE ROLE` sí funciona. En una instalación normal de PostgreSQL en Windows,
`recuca_migracion` es un rol corriente. Creando los tres antes, el
`IF NOT EXISTS` de `V12` los salta y la migración solo reparte privilegios, que
sí puede hacer porque es dueño de todo.

---

## B.2 · Crear el archivo `.env`

```powershell
Copy-Item .env.ejemplo .env
notepad .env
```

Se abre el Bloc de notas. Complete las claves para que quede así (cambie los
valores por los suyos de B.1):

```
RECUCA_BD_URL=jdbc:postgresql://localhost:5432/recuca
RECUCA_BD_USUARIO=recuca_app
RECUCA_BD_CLAVE=clave_app_456

RECUCA_BD_MIGRACION_USUARIO=recuca_migracion
RECUCA_BD_MIGRACION_CLAVE=clave_migracion_123

RECUCA_BD_POOL_MAXIMO=10

RECUCA_CLAVE_DATOS_SENSIBLES=una-frase-larga-que-no-voy-a-cambiar-nunca-2026

RECUCA_HIKCONNECT_URL=...
RECUCA_HIKCONNECT_APP_KEY=...
RECUCA_HIKCONNECT_APP_SECRET=...

RECUCA_OPENSIGN_URL=http://localhost:3011
RECUCA_OPENSIGN_APP_ID=...
RECUCA_OPENSIGN_CORREO=...
RECUCA_OPENSIGN_CLAVE=...

RECUCA_GOTENBERG_URL=http://localhost:3012
```

Guarde (Ctrl+S) y cierre.

**Las ocho de Hik-Connect, OpenSign y Gotenberg son obligatorias para
arrancar**, aunque no vaya a sincronizar asistencia, firmar ni generar
contratos: no tienen valor por omisión
y sin ellas Spring no levanta. Si todavía no tiene las credenciales reales,
ponga cualquier valor: el backend arranca, y solo fallarán (con un mensaje
claro) la sincronización de M07 y el envío a firma de M15.

- **Hik-Connect (M07):** el AppKey y el AppSecret se generan en el portal de
  Hik-Connect for Teams (Open API). La URL es la de la API, no la de la
  página de inicio de sesión (DEC-175 a DEC-177).
- **OpenSign (M15):** en desarrollo, la URL del proxy Caddy de la pila local
  (ver B.4); el App ID, el correo y la clave son los de la cuenta creada en esa
  instancia de OpenSign.
- **Gotenberg (M04):** convierte a PDF el contrato generado desde una
  plantilla de Word (DEC-202). En desarrollo es un contenedor en el puerto
  3012 (ver B.4). Si no está corriendo, el backend arranca igual y solo falla
  «Generar documento».

**Correo real (opcional, DEC-205).** Sin estas variables el backend arranca y
los avisos llegan solo a la bandeja interna. Con ellas salen por correo la
convocatoria a capacitaciones con su QR, el recordatorio, la credencial de una
cuenta nueva o restablecida, el enlace de recuperación de contraseña y la
invitación a firmar. Para una cuenta de Gmail con contraseña de aplicación:

```
RECUCA_SMTP_HOST=smtp.gmail.com
RECUCA_SMTP_PUERTO=587
RECUCA_SMTP_USUARIO=la-cuenta@gmail.com
RECUCA_SMTP_CLAVE=la-contraseña-de-aplicación
RECUCA_SMTP_STARTTLS=true
RECUCA_CORREO_REMITENTE=la-cuenta@gmail.com
RECUCA_URL_PUBLICA_WEB=http://localhost:4200
```

La contraseña de aplicación se crea en la cuenta de Google (requiere la
verificación en dos pasos). **Google puede revocarla**: si pasa, los envíos
quedan como «Falló» con `MailAuthenticationException` hasta poner una nueva
y reiniciar el backend; luego se reenvían con «Reenviar». Para probar sin
mandar correos de verdad, use el MailHog de OpenSign: `RECUCA_SMTP_HOST=localhost`
y `RECUCA_SMTP_PUERTO=1026`, con el buzón en <http://localhost:8026>.
`RECUCA_URL_PUBLICA_WEB` es la base de los enlaces del QR y de recuperación;
para abrir el QR desde un teléfono, ponga la IP del equipo en la red local.

**Sobre `RECUCA_CLAVE_DATOS_SENSIBLES`.** Es la clave con la que pgcrypto cifra
`empleados.empleado.habitos_vida_salud`, que es dato de salud bajo el artículo 5
de la Ley 1581. La aplicación no arranca sin ella, a propósito. Ponga una frase
larga y **guárdela donde no se pierda**: si la cambia, todo lo ya guardado con
la anterior queda ilegible, y recuperarlo exige una migración que descifre con
la vieja y recifre con la nueva.

`.env` está en `.gitignore` y no se sube nunca al repositorio.

---

## B.3 · Compilar el backend

**Antes de nada, confirme que está en la carpeta correcta.** El `.\` de
PowerShell busca en el directorio actual, y una terminal recién abierta arranca
en `C:\Users\recur`, no en el proyecto:

```powershell
Get-Location
Get-ChildItem mvnw.cmd
```

`Get-Location` debe terminar en `recuca-app`, y `Get-ChildItem` debe listar el
archivo. Si no, vuelva al `cd` del principio de la Parte B.

Ahora sí:

```powershell
.\mvnw.cmd clean install -DskipTests
```

**La primera vez tarda entre 5 y 15 minutos** y parece que no hace nada:
está descargando Maven y luego todas las dependencias de Spring Boot. Es normal.
Las siguientes veces tarda menos de un minuto.

Termina bien si ve `BUILD SUCCESS`.

*(El `-DskipTests` es solo para esta primera vez, para separar "compila" de
"pasan las pruebas". Las pruebas (609) se corren después, en B.10.)*

---

## B.4 · Arrancar el backend

```powershell
.\puesta_en_marcha\arrancar_backend.ps1
```

Ese guion lee el `.env`, comprueba que no falte ninguna variable y arranca la
aplicación. **Es necesario porque Spring Boot no lee archivos `.env` por sí
solo** — `application.yml` resuelve todo con `${VARIABLE}`, es decir, variables
de entorno de verdad. Sin el guion habría que exportar seis variables a mano en
cada terminal.

Si Windows bloquea el guion con un mensaje sobre *execution policy*, ejecute una
sola vez:

```powershell
Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned
```

En este arranque **Flyway aplica las veintinueve migraciones** (V1 a V29). Va a ver muchas líneas
de log. Sabe que salió bien cuando aparece algo como
`Started AplicacionRecuca in X seconds`.

**Deje esta terminal abierta y corriendo.** Los pasos B.6 y B.7 la necesitan.

Compruebe la base en **otra terminal**:

```powershell
psql -U recuca_migracion -d recuca -c "SELECT count(*) FROM information_schema.tables WHERE table_schema NOT IN ('pg_catalog','information_schema');"
```

Debe dar **92**: las 83 tablas del modelo, las 3 particiones de la bitácora, las 5
vistas de `reportes` y la tabla de control de Flyway (`flyway_schema_history`).

**Si va a usar firma digital (M15) en esta máquina**, la pila local de
OpenSign tiene que estar corriendo. La receta está en
`07_Construcción\recuca-app\puesta_en_marcha\opensign\`:

```powershell
cd "$env:USERPROFILE\Downloads\RECUCA\07_Construcción\recuca-app\puesta_en_marcha\opensign"
docker compose up -d
```

La primera vez hay que copiar `.env.ejemplo` a `.env` en esa carpeta y llenarlo,
y crear en `http://localhost:3011` la cuenta que usará Recuca. Los pasos
completos están en el `LEEME.md` de esa carpeta. Si se detiene (pasa al
reiniciar Docker Desktop), basta con volver a correr `docker compose up -d`.

**Si va a generar contratos desde una plantilla (M04)**, levante también
Gotenberg. No tiene volúmenes ni secretos:

```powershell
cd "$env:USERPROFILE\Downloads\RECUCA\07_Construcción\recuca-app\puesta_en_marcha\gotenberg"
docker compose up -d
```

Queda en `http://localhost:3012`; `http://localhost:3012/health` debe
responder. Detalle en el `LEEME.md` de esa carpeta.

---

## B.5 · Editar la semilla del administrador

Abra el archivo:

```powershell
notepad .\puesta_en_marcha\01_semilla_administrador.sql
```

Cerca del principio hay un bloque de `\set`. **Cambie esos valores por los de la
persona real** que será responsable de RRHH y SST:

```
\set cedula              '\'1010101010\''
\set fecha_expedicion    '\'2010-05-14\''
\set nombres             '\'NOMBRES DEL RESPONSABLE\''
\set apellidos           '\'APELLIDOS DEL RESPONSABLE\''
\set fecha_nacimiento    '\'1990-01-01\''
\set correo              '\'admin.rrhh@recuca.com\''
\set celular             '\'3000000000\''
\set nombre_cargo        '\'Responsable de RRHH y SST\''
\set area_cargo          '\'Administración\''
\set nombre_turno        '\'Administrativo\''
\set fecha_ingreso       '\'2026-01-02\''
```

Respete las comillas raras (`'\'...\''`): son la forma en que `psql` pasa un
texto entrecomillado.

> **El correo es el único que no se puede corregir después.** En cuanto ese
> administrador inicie sesión por primera vez, el correo queda fijado como su
> identidad de acceso y se vuelve inmutable (DEC-017, INV-CTA-05). Los demás
> campos se corrigen luego desde la aplicación.

---

## B.6 · Ejecutar la semilla

```powershell
psql -U recuca_migracion -d recuca -f .\puesta_en_marcha\01_semilla_administrador.sql
```

Al final imprime un número: el **`empleadoIdAdministrador`**. **Anótelo.**
Normalmente es `1`.

Esto rompe un ciclo que no se puede romper desde dentro: CU-133 necesita un
empleado, crear un empleado es CU-007, y CU-007 exige un administrador con
sesión. Se corre **una sola vez**; en un sistema ya en marcha falla solo.

---

## B.7 · Crear la primera cuenta (CU-133)

Con el backend corriendo, en la **segunda** terminal:

```powershell
$cuerpo = @{
  empleadoIdAdministrador = 1
  correoAdministrador     = "admin.rrhh@recuca.com"
  credencialInicialAdmin  = "1010101010"
  correoRespaldo          = "gerencia.respaldo@recuca.com"
  credencialRespaldo      = "credencial-de-respaldo-larga-2026"
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://localhost:8080/api/seguridad/aprovisionamiento" `
                  -Method Post -ContentType "application/json" -Body $cuerpo
```

Ajuste los cuatro valores:

- `empleadoIdAdministrador` — el número de B.6.
- `correoAdministrador` — **el mismo correo** que puso en la semilla.
- `credencialInicialAdmin` — **la cédula** que puso en la semilla. Es de un solo
  uso: al entrar, el sistema obliga a cambiarla.
- `credencialRespaldo` — invente una larga. Es la cuenta sellada que custodia la
  gerencia por si se pierde el acceso principal.

> **No use `curl` aquí.** En PowerShell, `curl` es un alias de otro comando con
> sintaxis distinta y el ejemplo del `LEEME.md` fallaría. Este bloque es el
> equivalente correcto.

Se ejecuta **una sola vez**. Después el propio caso de uso rechaza cualquier
intento posterior.

---

## B.8 · Arrancar el frontend

En una **tercera** terminal:

```powershell
cd "C:\Users\recur\Downloads\RECUCA\07_Construcción\recuca-app\frontend\recuca-web"
npm install
npm start
```

`npm install` tarda unos minutos la primera vez y no se repite.

Abra <http://localhost:4200>.

*(El `proxy.conf.json` reenvía `/api` al puerto 8080, así que el navegador no
cruza orígenes y no hay CORS que configurar.)*

---

## B.9 · Entrar por primera vez

1. En <http://localhost:4200> aparece la pantalla de inicio de sesión.
2. **Correo:** el del administrador. **Contraseña:** la cédula.
3. El sistema **obliga a cambiar la contraseña**. Es la sesión `RESTRINGIDA` de
   RN-20: hasta que la cambie no puede ir a ninguna otra pantalla. Eso está
   bien, es la regla funcionando.
4. **Lo primero que debería hacer al entrar:** corregir los campos
   sociodemográficos de su propia ficha. La semilla los rellenó con el primer
   valor de cada catálogo porque las columnas son `NOT NULL`, así que el
   responsable de RRHH quedó registrado con un género, una etnia y una
   discapacidad que nadie declaró — datos sensibles inventados sobre una persona
   real.
5. Después, cargue los cargos y turnos reales de Recuca.

---

## B.10 · Correr las pruebas (opcional, pero vale la pena verlo)

```powershell
cd "C:\Users\recur\Downloads\RECUCA\07_Construcción\recuca-app"
Get-Content .env | Where-Object { $_ -match '^\s*([A-Z_]+)=(.+)$' } | ForEach-Object { [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], "Process") }
.\mvnw.cmd test
```

Son **609 pruebas** (27 nov 2026). La segunda línea carga el `.env` en la
terminal (el perfil de pruebas deja vacío el servidor SMTP, así que no sale
ningún correo aunque el `.env` lo tenga configurado): **sin ella fallan todas las de integración**, porque levantan Spring
completo y Spring no arranca sin las variables de B.2. Por omisión, además,
**levantan un contenedor Docker** con PostgreSQL, así que sin Docker Desktop
corriendo también fallarán.

Para correrlas sin Docker, cree una base vacía:

```powershell
psql -U postgres -c "CREATE DATABASE recuca_prueba OWNER recuca_migracion;"
```

y descomente y complete las tres últimas líneas del `.env`:

```
RECUCA_TEST_JDBC_URL=jdbc:postgresql://localhost:5432/recuca_prueba
RECUCA_TEST_BD_USUARIO=recuca_migracion
RECUCA_TEST_BD_CLAVE=clave_migracion_123
```

Este paso es opcional: no hace falta para usar el sistema.

---

# El día a día, de aquí en adelante

Nada de la Parte A ni de la Parte B se repite. Para trabajar:

**Terminal 1 — backend:**
```powershell
cd "C:\Users\recur\Downloads\RECUCA\07_Construcción\recuca-app"
.\puesta_en_marcha\arrancar_backend.ps1
```

**Terminal 2 — frontend:**
```powershell
cd "C:\Users\recur\Downloads\RECUCA\07_Construcción\recuca-app\frontend\recuca-web"
npm start
```

Y abrir <http://localhost:4200>. En VS Code puede tener las dos terminales
abiertas en pestañas con el botón `+` del panel inferior.

---

# Si algo falla

| Lo que ve | Qué significa | Qué hacer |
|---|---|---|
| `'.\mvnw.cmd' no se reconoce` con `ObjectNotFound` | **No es que falte el archivo: la terminal no está en `recuca-app`.** `.\` busca en el directorio actual | `Get-Location` para ver dónde está, luego el `cd` del principio de la Parte B. Confirme con `Get-ChildItem mvnw.cmd` |
| `cd` falla por la tilde de `07_Construcción` | El acento se pega mal al copiar | Escriba `cd C:\Users\recur\Downloads\RECUCA`, luego `cd 07_Con` y pulse **Tab** para que PowerShell complete el nombre |
| `no se reconoce como un comando` | PATH viejo | Cierre la terminal y abra una nueva. Si sigue, repita A.4 o A.5 |
| `Error: JAVA_HOME not found` | Falta la variable | Repita A.4 y **abra una terminal nueva** |
| `FATAL: password authentication failed` | La clave del `.env` no es la de B.1 | Revise `.env`. Si perdió la clave, en `psql -U postgres`: `ALTER ROLE recuca_app PASSWORD 'nueva';` |
| `FATAL: role "recuca_app" is not permitted to log in` | Se saltó B.1 | `ALTER ROLE recuca_app WITH LOGIN PASSWORD 'clave';` |
| `se ha denegado el permiso para crear el rol` / `permission denied to create role` en `V12` | Falta `recuca_lectura`. `V12` intenta crearlo y `recuca_migracion` no tiene `CREATEROLE` | `psql -U postgres -c "CREATE ROLE recuca_lectura NOLOGIN;"` y vuelva a arrancar. Flyway retoma en `V12` sola. **No** le dé `CREATEROLE` a `recuca_migracion`: rompería el privilegio mínimo de RN-19 |
| `permission denied to create extension` | `recuca_migracion` no es dueño | Como `postgres`: `ALTER DATABASE recuca OWNER TO recuca_migracion;` |
| No arranca y menciona `clave-datos-sensibles` | Falta `RECUCA_CLAVE_DATOS_SENSIBLES` | Complétela en `.env` |
| `Could not resolve placeholder 'RECUCA_...'` | Arrancó sin el guion, o falta una variable en `.env` (las de Hik-Connect, OpenSign y Gotenberg también son obligatorias) | Use `.\puesta_en_marcha\arrancar_backend.ps1`, no `mvnw` directo, y revise B.2 |
| «Enviar a firma» responde 502 `PROVEEDOR_DE_FIRMA_NO_DISPONIBLE` | La pila local de OpenSign está detenida | `docker compose up -d` en `puesta_en_marcha\opensign` (final de B.4) |
| «Generar documento» responde 502 `CONVERSION_A_PDF_NO_DISPONIBLE` | Gotenberg está detenido | `docker compose up -d` en `puesta_en_marcha\gotenberg` (final de B.4) |
| Un correo queda «Falló» con `MailAuthenticationException` | La contraseña de aplicación de Gmail se revocó o es incorrecta | Cree una nueva, póngala en `RECUCA_SMTP_CLAVE`, reinicie el backend y use «Reenviar» |
| `Port 8080 was already in use` | Quedó un backend corriendo | Cierre la otra terminal, o `Get-Process java \| Stop-Process` |
| `no se puede cargar el archivo ... ps1` | Política de ejecución | `Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned` |
| El navegador muestra la página pero el login falla | El backend no está corriendo | Revise la Terminal 1 |
| `psql: could not connect to server` | El servicio de PostgreSQL está parado | `Get-Service postgresql*` y `Start-Service` el que aparezca |

---

# Dos cosas que esta guía corrige del `LEEME.md`

Se detectaron al verificar los archivos, y ninguna de las dos está resuelta en la
documentación original. Vale la pena arreglarlas en el código antes de la
entrega:

1. **`recuca_app` sin credencial.** `.env.ejemplo` pide una contraseña que
   ninguna migración ni ningún paso documentado crea, y `V12` deja el rol
   `NOLOGIN`. Lo resuelve B.1, y ya quedó anotado en `LEEME.md` §1.

2. **Nadie lee el `.env`.** El `LEEME.md` dice `cp .env.ejemplo .env` y sigue
   como si eso bastara, pero no hay ninguna dependencia ni código que lea ese
   archivo: `application.yml` espera variables de entorno reales. Lo resuelve el
   guion `arrancar_backend.ps1`, que es una comodidad de desarrollo y no toca
   nada de producción — allí las variables las inyecta el gestor de secretos,
   como exige RF-USR-14.
