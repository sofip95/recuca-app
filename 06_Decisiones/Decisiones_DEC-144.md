# Decisión DEC-144 (21 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** flujo de ramas del repositorio.

El número (144) se tomó de `Indice_de_Decisiones`, que registraba 143 decisiones.

---

## DEC-144 — `main` es producción, `develop` es integración, y todo el trabajo entra por ramas

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida** (las
ramas existen y `feature/cu-019` ya siguió el camino); **sin protección de ramas
en GitHub ni integración continua.** · **Trazabilidad:** DEC-141 (arranque del
backend), DEC-133 (pruebas como `recuca_app`) · **Afecta a:** el repositorio y
`FLUJO_DE_RAMAS.md` (nuevo)

**Contexto.** Hasta el 21 de septiembre todo el trabajo se commiteaba en `main` y se
subía directamente. Ese día Sofía pidió cambiar de práctica: el trabajo va «por
ramitas»; cuando está bien, a `develop`; y a `main` solo al sacar a producción.
El motivo es concreto y ya ocurrió: DEC-141 muestra que algo puede pasar todas las
pruebas en la máquina y fallar al ejecutarse de verdad, y `main` no debe recibir
eso.

**Decisión.**

1. **`main`** es lo que está en producción (o lo que lo estará en el próximo
   lanzamiento). Solo recibe merges de `develop` cuando Sofía confirma un
   lanzamiento, con etiqueta anotada. **Todo push a `main` lo confirma Sofía**, cada
   vez.
2. **`develop`** es la integración: recibe ramas de trabajo ya verificadas, siempre
   con `git merge --no-ff` para que cada pieza quede visible en el historial.
3. **Ramas de trabajo** —`feature/cu-NNN-…`, `fix/…`, `docs/…`— salen de `develop`.
   Un defecto urgente en producción sale de `main` y se mezcla también a `develop`.
4. **Nunca commit directo a `main` ni a `develop`; nunca `push --force`** a ninguna
   de las dos.
5. **Un merge a `develop` declara lo verificado y lo no verificado** en su mensaje,
   con la misma honestidad que la documentación de estado.
6. Se mantienen las reglas de siempre: archivos por nombre (nunca `git add -A`), el
   `.sql` de la semilla con datos reales y las carpetas `Claude outputs/` fuera de
   git.

**Punto de partida, dicho como es.** `main` está en `ee66fef` (CU-015), que se subió
directamente **antes** de acordar este flujo. `develop` lleva encima tres cambios
que aún no están en `main`: DEC-141, la constancia de la comprobación de CU-015 y
CU-019. La primera prueba del flujo fue CU-019 (`feature/cu-019` → `develop`).

**Lo que NO está resuelto.**

- **No hay integración continua.** `.github/` no trae flujos de trabajo, así que
  «las suites pasan» significa que se corrieron en la máquina de quien mezcla.
- **No hay protección de ramas en GitHub**: lo que evita un commit directo a `main`
  es la regla escrita aquí, no el repositorio. Activarla es de Sofía (Settings →
  Branches); no se hizo desde la sesión porque cambia una configuración compartida.
- **El despliegue no está atado a `main`** en ningún documento leído
  (`05_Infraestructura/`): el flujo asume que `main` será la rama que se despliegue,
  pero eso se decide al configurar el despliegue, no aquí.
- **El esquema de versiones** de las etiquetas de lanzamiento se decide en el primer
  lanzamiento; el proyecto sigue en `0.1.0-SNAPSHOT`.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Seguir con todo en `main` | Es lo que se quiere dejar: no distingue lo verificado de lo publicado |
| Solo `main` con ramas de trabajo (sin `develop`) | Sofía pidió expresamente una etapa intermedia de integración antes de producción |
| Un flujo con ramas `release/*` | Sobredimensionado para un equipo de una persona sin CI; se puede añadir cuando haya varios lanzamientos en paralelo |
| Proteger las ramas desde la sesión con `gh` | Cambia configuración compartida del repositorio; requiere la decisión y los permisos de Sofía |

**Consecuencia.** Cada pieza de trabajo cuesta una rama y un merge; a cambio,
`develop` siempre dice qué entró y con qué comprobación, y `main` queda libre de
lo que nadie ha visto ejecutarse.

**Riesgo asumido.** Sin protección de ramas ni CI, el flujo depende de que se
cumpla. Un descuido puede volver a poner algo en `main` sin pasar por `develop`; la
protección de ramas lo evitaría y queda como siguiente paso.
