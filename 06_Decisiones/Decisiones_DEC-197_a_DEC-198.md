# Decisiones DEC-197 a DEC-198 (12 nov 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de la revisión
documental del 12 de noviembre.

Los números (197 y 198) se tomaron de `Indice_de_Decisiones`, que registraba
196 decisiones. Las dos salen de preguntas explícitas a Sofía al cerrar la
revisión documental, no de suposiciones.

---

## DEC-197 — Se vuelve a trabajar por ramas; DEC-144 sigue vigente (12 nov)

**Contexto.** DEC-144 fijó el flujo de ramas: `develop` solo recibe merges
`--no-ff` de ramas de trabajo (`feature/…`, `fix/…`, `docs/…`), nunca un
commit directo. Desde el 30 de septiembre esa regla no se cumplió: los once
commits de `develop` entre `750fa9e` y `ec9b0d2` (30 sep a 9 nov) se hicieron
directamente sobre `develop`. La revisión del 12 nov lo encontró y preguntó si
se volvía a la regla o se registraba una que la cambiara.

**Decisión (Sofía).** Se vuelve a trabajar por ramas. **DEC-144 no cambia** y
`FLUJO_DE_RAMAS.md` sigue siendo la versión operativa.

- La primera rama de esta etapa es `docs/actualizacion-12-nov`, con la propia
  revisión documental, mezclada a `develop` con `--no-ff`.
- Los once commits directos **se quedan como están**: reescribir la historia de
  una rama ya publicada (`origin/develop`) costaría más que lo que arregla, y
  DEC-144 prohíbe `push --force` a `develop`. Cada uno está explicado en su
  mensaje y, desde el 12 nov, en DEC-185 a DEC-196.

**Consecuencias.**

- La nota de `FLUJO_DE_RAMAS.md` que dejaba constancia del incumplimiento pasa a
  ser histórica: dice qué pasó y que se cerró con esta decisión.
- Lo que hace cumplir la regla sigue siendo la disciplina, no el repositorio: no
  hay protección de ramas en GitHub. Activarla (Settings → Branches) es de
  Sofía y no se decide aquí.
- Toda rama que cambie comportamiento lleva en el mismo merge su decisión y su
  fila en el índice. Es la lección de DEC-190 a DEC-196, que hubo que
  reconstruir después porque no la llevaron.

---

## DEC-198 — La pila local de OpenSign se versiona en el repositorio (12 nov)

**Contexto.** M15 (DEC-185) habla con OpenSign autoalojado. En desarrollo son
cinco contenedores `opensign-test-*` (mongo, server, client, caddy, mailhog).
El `docker-compose.yml` y el `Caddyfile` con que se crearon en agosto quedaron
en una carpeta temporal, fuera del repositorio, y esa carpeta ya no existe. La
consecuencia era doble: en una máquina nueva no había cómo levantar OpenSign, y
en la máquina original el contenedor `opensign-test-caddy` apuntaba a un
`Caddyfile` borrado. Sofía, preguntada el 12 nov: «súbelo al repo».

**Decisión.** La receta vive en
`07_Construcción/recuca-app/puesta_en_marcha/opensign/`:

| Archivo | Contenido | ¿Se versiona? |
|---|---|---|
| `docker-compose.yml` | Los cinco servicios | Sí |
| `Caddyfile` | `/api/*` al servidor sin el prefijo; el resto al cliente | Sí |
| `.env.ejemplo` | Las cuatro variables secretas, sin valores | Sí |
| `.env` | Los valores reales | **Nunca** |
| `LEEME.md` | Arranque, máquina nueva, qué no sirve para producción | Sí |

**Cómo se reconstruyó.** Desde los contenedores existentes con `docker inspect`
(imágenes, puertos, variables, red, volúmenes) y desde la configuración que
Caddy guarda en su volumen (`/config/caddy/autosave.json`). No se inventó
ningún valor. Las cuatro variables secretas (`MASTER_KEY`, `PASS_PHRASE`,
`PFX_BASE64`, `SMTP_PASS`) pasan a un `.env` local que `.gitignore` ya excluye.
El nombre de proyecto (`opensign-test`) y los de los volúmenes son los
originales, para que en la máquina de Sofía la receta reutilice los datos ya
creados (la cuenta de OpenSign que usa Recuca y los documentos de prueba).

**Comprobación.** La receta se levantó completa con otro nombre de proyecto y un
certificado autofirmado. El proxy respondió `{"status":"ok"}` en
`http://localhost:3011/api/app/health`, y el cliente web y MailHog respondieron
200. Después se desmontó; los contenedores de Sofía no se tocaron.

**Lo que no se comprobó.** No se recrearon los contenedores reales de Sofía con
la receta: recrearlos los cambia, y queda como paso suyo
(`docker compose up -d` en esa carpeta). Por eso tampoco está verificado
contra su base de OpenSign que la cuenta de Recuca siga entrando después de
recrearlos. Debería, porque los volúmenes son los mismos.

**Consecuencias.**

- `recuca-app/LEEME.md` §«M15 · OpenSign local», `GUIA_DESDE_CERO.md` B.4 y
  `Sustentacion_Tecnica_Recuca` §11.4 dejan de decir que falta la receta. El
  arranque pasa de `docker start …` a `docker compose up -d`.
- Sigue siendo solo para desarrollo: las imágenes son `:main` y `:latest` sin
  versión fija, el correo va a MailHog y el certificado es de prueba.
  Producción necesita una instancia propia.
