# OpenSign local (M15 · firma digital)

Pila de OpenSign autoalojado para desarrollo y pruebas de M15 (DEC-185). Recuca
habla con ella por la URL del proxy, `http://localhost:3011/api/app`
(`RECUCA_OPENSIGN_URL`).

| Archivo | Qué es | ¿Se versiona? |
|---|---|---|
| `docker-compose.yml` | Los cinco servicios | Sí |
| `Caddyfile` | Proxy: `/api/*` al servidor, el resto al cliente web | Sí |
| `.env.ejemplo` | Nombres de las cuatro variables secretas, sin valores | Sí |
| `.env` | Los valores reales | **Nunca** (`.gitignore`) |

| Servicio (contenedor) | Puerto en la máquina | Para qué |
|---|---|---|
| `mongo` (`opensign-test-mongo`) | 27019 | Base de OpenSign |
| `server` (`opensign-test-server`) | 8090 | Servidor (Parse, montado en `/app`) |
| `client` (`opensign-test-client`) | 3010 | Interfaz web de OpenSign |
| `caddy` (`opensign-test-caddy`) | **3011** | Proxy: **la URL que usa Recuca** |
| `mailhog` (`opensign-test-mailhog`) | 1026 (SMTP), 8026 (web) | Captura los correos de invitación a firmar |

## De dónde sale

La pila se montó en agosto con un `docker-compose.yml` que quedó en una
carpeta temporal y se perdió. El 12 de noviembre de 2026 se reconstruyó desde
los contenedores existentes (`docker inspect`: imágenes, puertos, variables,
red y volúmenes) y el `Caddyfile` desde la configuración que Caddy guarda en su
volumen. Se comprobó levantándola completa con otro nombre de proyecto: el
proxy respondió `{"status":"ok"}` en `http://localhost:3011/api/app/health`, y
el cliente web y MailHog respondieron 200.

El nombre de proyecto (`opensign-test`) y los nombres de volumen son los
originales: en la máquina donde ya existían los contenedores, este archivo
reutiliza los datos (la cuenta de OpenSign que usa Recuca y los documentos de
prueba).

## Arrancar

```powershell
cd 07_Construcción\recuca-app\puesta_en_marcha\opensign
docker compose up -d
```

La primera vez en la máquina de desarrollo original, `up -d` **recrea** los
cinco contenedores `opensign-test-*` (los viejos apuntaban a un `Caddyfile`
que ya no existe) y conserva los volúmenes. Después, para detenerla o volverla a
arrancar: `docker compose stop` / `docker compose up -d`. **No usar
`docker compose down -v`**: `-v` borra los volúmenes, y con ellos la cuenta y
los documentos de OpenSign.

Los cinco servicios tienen `restart: unless-stopped`, así que vuelven solos
cuando Docker o el equipo se reinician (salvo que se hayan detenido a mano con
`stop`). Antes del 13 nov 2026 no lo tenían, y un reinicio de Docker dejaba
OpenSign apagado y «Enviar a firma» fallando (DEC-199).

Si «Enviar a firma» responde 502 `PROVEEDOR_DE_FIRMA_NO_DISPONIBLE` o la traza
muestra `ConnectException` hacia `localhost:3011`, la pila está detenida: no es
un defecto del código.

## En una máquina nueva

1. Copiar `.env.ejemplo` a `.env` y llenarlo. El certificado `.pfx` puede ser
   autofirmado para pruebas (los comandos están en `.env.ejemplo`).
2. `docker compose up -d` y esperar a que
   `http://localhost:3011/api/app/health` responda `{"status":"ok"}`.
3. Entrar a `http://localhost:3011`, crear la cuenta que usará Recuca.
4. En el `.env` de `recuca-app`: `RECUCA_OPENSIGN_URL=http://localhost:3011/api/app`,
   `RECUCA_OPENSIGN_APP_ID=opensign`, y el correo y la clave de esa cuenta en
   `RECUCA_OPENSIGN_CORREO` / `RECUCA_OPENSIGN_CLAVE`.

## Producción

Esta pila es solo para desarrollo: imágenes `:main` y `:latest` sin fijar,
MailHog en lugar de correo real, certificado de prueba. Producción necesita una
instancia propia con certificado real, correo real e imágenes con versión fija
(`Sustentacion_Tecnica_Recuca` §11.4).
