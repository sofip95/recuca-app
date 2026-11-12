# Flujo de ramas de Recuca

Decisión: **DEC-144** (`06_Decisiones/Decisiones_DEC-144.md`). Esta es la versión
corta y operativa.

## Las ramas

| Rama | Qué es | Quién escribe en ella |
|---|---|---|
| `main` | Lo que está en producción, o lo que lo estará en el próximo lanzamiento | **Solo** merges de `develop` en un lanzamiento que Sofía confirma |
| `develop` | Integración: todo lo terminado y verificado, todavía sin lanzar | Solo merges de ramas de trabajo (`--no-ff`) |
| `feature/cu-NNN-…` | Una pieza de trabajo: un caso de uso, una pantalla | Quien la construye; sale de `develop` |
| `fix/…` | Un defecto | Sale de `develop`; si es urgente en producción, sale de `main` |
| `docs/…` | Solo documentación | Sale de `develop` |

Nunca se hace commit directo a `main` ni a `develop`.

## El camino de un cambio

```bash
git switch develop && git pull
git switch -c feature/cu-0NN-nombre-corto      # 1. rama desde develop

# … trabajo, commits pequeños, archivos por nombre …

# 2. ANTES de mezclar: las suites, y lo que se pueda comprobar
.\mvnw.cmd test                                # backend (desde 07_Construcción\recuca-app)
npm test -- --watch=false ; npx ng build       # frontend (desde frontend\recuca-web)

# 3. A develop, cuando Sofía dé el visto bueno
git switch develop
git merge --no-ff feature/cu-0NN-nombre-corto  # el mensaje dice qué se verificó y qué NO
git push origin develop
```

## El lanzamiento (`develop` → `main`)

Solo cuando Sofía lo pide, y con todo lo de `develop` verificado:

```bash
git switch main && git pull
git merge --no-ff develop
git tag -a <versión> -m "…"                    # cada lanzamiento lleva su etiqueta
git push origin main --follow-tags
```

**Un defecto urgente en producción** sale de `main` (`fix/…`), se mezcla a `main` y
**de vuelta a `develop`**, para que no se pierda en el siguiente lanzamiento.

## Reglas que no se saltan

- **Nunca `git add -A` ni `git add .`**: se agregan los archivos por nombre.
- **`puesta_en_marcha/01_semilla_administrador.sql`** trae datos personales reales
  en la máquina de Sofía: nunca se agrega ni se commitea. Ni las carpetas
  `Claude outputs/`.
- **Nunca `push --force`** a `main` ni a `develop`.
- **Todo push a `main` lo confirma Sofía**, cada vez: una autorización no vale para
  la siguiente.
- **Un merge a `develop` dice la verdad sobre lo verificado**: qué se comprobó, con
  qué (pruebas, API real, pantalla simulada, revisión a mano) y qué **no**.
- **Backend: arrancar con `puesta_en_marcha\arrancar_backend.ps1`**, no con
  `spring-boot:run` a mano (DEC-141).

## Lo que este flujo todavía no tiene

- **Del 30 de septiembre al 9 de noviembre la regla «nunca commit directo a
  `develop`» no se cumplió**: los once commits de ese periodo (`750fa9e` a
  `ec9b0d2`) se hicieron directamente sobre `develop`. El 12 de noviembre Sofía
  decidió volver a trabajar por ramas (**DEC-197**): la regla de arriba sigue
  vigente tal cual, y esos once commits se quedan como están, porque reescribir
  historia ya publicada está prohibido aquí mismo (`push --force`).

- **No hay integración continua** (`.github/` no trae flujos de trabajo): «las
  suites pasan» significa que se corrieron en la máquina de quien mezcla.
- **No hay protección de ramas en GitHub.** Lo que impide un commit directo a
  `main` hoy es esta regla, no el repositorio. Activarla (Settings → Branches)
  es de Sofía.
- **El despliegue a producción no está atado a `main`** en ningún documento leído
  (`05_Infraestructura/`). Cuando se configure, la regla natural es que `main` sea
  la rama que se despliega.
