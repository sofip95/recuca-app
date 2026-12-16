# Recuca en Railway (producción)

Montado el 15 de diciembre de 2026 (DEC-210 y DEC-211). Esta guía es para quien
tenga que tocar el despliegue. Para la empresa hay una hoja más corta:
`05_Infraestructura/Entrega_a_la_empresa.md`.

## Dónde está

- **Cuenta:** la de la empresa, `recursoshumanos@recuca.com`, plan Pro, con la
  tarjeta de la empresa.
- **Proyecto:** `recuca`, entorno `production`.
- **Región:** US East (Virginia) para todo. El bucket está en `iad`, que también
  es US East.

| Servicio | Qué es | Dirección |
|---|---|---|
| `recuca` | Recuca: API y pantallas, construido desde el `Dockerfile` | https://recuca-production.up.railway.app |
| `Postgres` | PostgreSQL 18, base `recuca` | solo red interna |
| bucket `archivos` | Los archivos que se suben a Recuca | S3 de Railway |
| `gotenberg` | Convierte los Word a PDF | `gotenberg.railway.internal:3000` |
| `opensign` | Caddy, la puerta de entrada de OpenSign | https://opensign-production-0dab2c76.up.railway.app |
| `opensign-servidor` | Servidor de OpenSign (Parse) | interno, con volumen en `/usr/src/app/files` |
| `opensign-web` | Página de OpenSign | interno |
| `MongoDB` | Base de datos de OpenSign | interno |

**Versiones fijas.** Las imágenes de OpenSign y de Gotenberg están fijadas por su
huella `@sha256:…`, que es la misma que se probó en desarrollo. Así no cambian solas.
Caddy usa `caddy:2`.

## Variables

Los valores están solo en Railway. Ninguno está en el repositorio.

- **`recuca`:**
  - las variables de `.env.ejemplo`;
  - `RECUCA_S3_*`, que salen de `railway bucket credentials --bucket archivos`;
  - `RECUCA_URL_PUBLICA_WEB`;
  - `PORT=8080`;
  - `JAVA_TOOL_OPTIONS` con `-Xmx384m` y SerialGC, para que Java no ocupe más
    memoria de la necesaria.
  - `RECUCA_BD_URL` usa referencias de Railway:
    `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/recuca`.
- **Roles de la base:**
  - `recuca_migracion` es dueño de los esquemas y lo usa Flyway;
  - `recuca_app` es el que usa la aplicación;
  - `recuca_lectura` no puede iniciar sesión.
  - Sus contraseñas se generaron al montar la base y están en
    `RECUCA_BD_MIGRACION_CLAVE` y `RECUCA_BD_CLAVE`.
- **`RECUCA_CLAVE_DATOS_SENSIBLES`:** es la misma del `.env` de desarrollo. Con ella
  se cifraron los hábitos de vida y salud. Si se cambia o se pierde, esos datos no se
  pueden volver a leer. Mauricio guarda una copia (ver la hoja de entrega).
- **OpenSign:**
  - `MASTER_KEY` y el certificado `PFX_BASE64` / `PASS_PHRASE` se generaron al
    montarlo. El certificado es autofirmado, «Recuca Firma Digital», y vale 10 años.
  - El correo sale por el mismo SMTP de la empresa.
  - La cuenta de servicio que usa Recuca es `recursoshumanos@recuca.com`, con el
    nombre «Recuca». Su clave está en `RECUCA_OPENSIGN_CLAVE`.

## Cómo se subió la base

1. Se restauró una copia de la base local, limpiada con
   `puesta_en_marcha/02_limpieza_para_produccion.sql` (ver DEC-211).
2. La copia se cargó con `pg_restore` como `postgres` por un proxy TCP temporal. El
   proxy se borró al terminar.
3. Quedaron:
   - 44 empleados;
   - 23 cargos;
   - 31 identificadores de Hik-Connect;
   - 1.641 marcaciones;
   - 792 registros de bitácora;
   - 2 cuentas, las de Mauricio.

## Copias de seguridad

Railway las saca solo:

- **Base de Recuca:** diarias, semanales y mensuales.
- **MongoDB y el volumen de OpenSign:** diarias y semanales.
- **Copia inicial:** «Carga inicial 15 dic 2026».

Para restaurar una copia: en el panel, abrir el servicio, ir a **Backups** y elegir
**Restore**.

## Costo

Railway cobra el consumo minuto a minuto. El plan Pro cuesta US$20 e incluye US$20
de consumo.

**Para que el gasto quede en ese valor:**

- **Modo reposo (`sleepApplication`):** `gotenberg`, `opensign` y `opensign-web` se
  apagan después de 10 minutos sin uso y despiertan con la siguiente petición. La
  primera conversión a PDF después de un rato tarda unos segundos más.
- **Siempre encendidos:** `recuca`, `Postgres`, `MongoDB` y `opensign-servidor`.
  Recuca trae las marcaciones de Hik-Connect cada hora y revisa las firmas cada 5
  minutos.
- **Límite de MongoDB:** arranca con `--wiredTigerCacheSizeGB 0.25`.

**Alertas:** hay una alerta de gasto a US$20 que llega al correo de la cuenta.
**No hay tope duro**, a propósito: con un tope Railway apaga los servicios, y la
empresa prefiere pagar el excedente antes que quedarse sin sistema. Para consultarlo:

```
railway usage
railway usage limit status
```

## Volver a desplegar Recuca

**Nunca** desde la carpeta de trabajo. Ahí hay `.env`, respaldos y datos locales:
`.railwayignore` los excluye, pero lo seguro es subir solo lo que está en git.

```bash
# desde la raíz del repositorio, con la rama que se quiere publicar
D=$(mktemp -d)
git archive HEAD "07_Construcción/recuca-app" | tar -x -C "$D"
cd "$D/07_Construcción/recuca-app"
railway up --project <id del proyecto> --environment production --service recuca --detach
```

Flyway aplica solo las migraciones nuevas al arrancar.

**Chequeo de salud:** Railway revisa `/`, la página de inicio. `/actuator/health`
no existe, porque el proyecto no incluye el actuator de Spring.

## Trampas conocidas

- **Git Bash en Windows** convierte en rutas de Windows los valores que empiezan con
  `/`. Por ejemplo, `PARSE_MOUNT=/app` quedó como `C:/Program Files/Git/app` y
  OpenSign no arrancó. Use `MSYS_NO_PATHCONV=1` antes de `railway variable set`.
- **Región por defecto:** Railway crea los servicios en Ámsterdam. Hay que moverlos
  con `railway scale --service X us-east=1 ams=0`.
- **`railway redeploy`** repite el despliegue anterior con su configuración vieja.
  Para aplicar un cambio de configuración, como el comando de arranque, el chequeo
  de salud o el modo reposo, use `railway up` o la mutación `serviceInstanceDeployV2`
  (`railway api`).
- **Backend local:** si queda encendido, también consulta Hik-Connect. No duplica
  nada en producción, porque cada uno tiene su propia base, pero conviene apagarlo.
