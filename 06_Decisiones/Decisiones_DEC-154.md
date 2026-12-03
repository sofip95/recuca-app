# Decisión DEC-154 (22 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de M01/M02, arranque de
M03/M04.

El número (154) se tomó de `Indice_de_Decisiones`, que registraba 153 decisiones.

---

## DEC-154 — `main` no recibe nada hasta que el ciclo completo de DEC-097 esté terminado; no hay lanzamiento por pieza

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
DEC-144 (flujo de ramas), DEC-097/DEC-147 (alcance: 8 módulos, 67 casos de uso) ·
**Afecta a:** el ritmo de lanzamientos; no toca código.

**Contexto.** Al terminar el frontend de M01/M02 —dieciséis de dieciséis casos de
uso, con backend probado y revisión manual de Sofía— se propuso el primer
lanzamiento de `develop` a `main`. Sofía lo rechazó explícitamente: «no, deja en
dev todo, cuando terminemos absolutamente todo el sistema ahí pasamos a main».

**Decisión.** `main` permanece en `ee66fef` (M01/M02 hasta CU-015) hasta que
**los 8 módulos y 67 casos de uso de DEC-097/DEC-147** estén completos —backend y
frontend—, no en cada módulo cerrado. Cada pieza sigue entrando a `develop` por
su propia rama, con `--no-ff`, como manda DEC-144; lo que cambia es que no hay
lanzamientos intermedios a `main` por módulo.

**Alcance de «todo el sistema».** Se interpreta como el alcance ya decidido y
confirmado el mismo día en DEC-147: los 8 módulos de DEC-097 (M01, M02, M03, M04
simplificado, M05, M07, M11, M14). No se reabre aquí si «todo el sistema»
significa los 15 módulos completos del catálogo de casos de uso — DEC-147 ya
resolvió esa pregunta unas horas antes y no hay señal de que Sofía la esté
reabriendo. Si se refería a los 15, lo dirá al llegar al final de estos 8, y esta
decisión se ajusta entonces.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Lanzar M01/M02 a `main` ahora, y el resto después | Es justo lo que Sofía rechazó explícitamente |
| Preguntar de nuevo si «todo el sistema» son 8 o 15 módulos | DEC-147 ya lo resolvió esa misma mañana; volver a preguntarlo sin una señal de que cambió de opinión sería ignorar una decisión reciente |

**Consecuencia.** `develop` va a acumular varios módulos completos antes del
primer lanzamiento. El riesgo de que algo se rompa entre módulos se cubre con las
suites completas (backend y frontend) que se corren antes de cada mezcla a
`develop`, no con lanzamientos frecuentes a `main`.

**Riesgo asumido.** Un lanzamiento grande, al final, es más difícil de acotar si
algo falla que varios pequeños. Es el trueque que Sofía eligió explícitamente.
