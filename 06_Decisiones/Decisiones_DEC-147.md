# Decisión DEC-147 (21 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** alcance del ciclo de práctica.

El número (147) se tomó de `Indice_de_Decisiones`, que registraba 146 decisiones.

---

## DEC-147 — Se mantiene el alcance de DEC-097: ocho módulos y 67 casos de uso

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Documental**, sin
cambio de código · **Trazabilidad:** DEC-097 (recorte del alcance, 26 ago),
`Catalogo_Casos_de_Uso` §7 (orden de construcción) · **Afecta a:** la
planificación del resto del ciclo; no cambia ningún documento de requisitos.

**Contexto.** DEC-097 recortó el ciclo a un núcleo de ocho módulos y 67 casos de
uso —M01, M02, M03, M04 simplificado, M05, M07, M11 y M14— y dejó fuera M08, M09,
M10, M12, M15, la parte de M04 que depende de la firma digital y el resto de M13.
El 21 de septiembre, al dar las instrucciones del siguiente tramo, Sofía habló de
«terminar todo el sistema». Esa frase y DEC-097 no dicen lo mismo, así que antes
de seguir se le preguntó si mantenía el recorte o lo reabría (del todo, en parte
o después del primer lanzamiento).

**Decisión.** Sofía respondió **mantener DEC-097**. El ciclo sigue comprometido
con los ocho módulos y los 67 casos de uso; lo aplazado sigue aplazado. Dentro de
este ciclo, «terminar el sistema» significa terminar esos ocho módulos.

El orden de trabajo no cambia:

1. Cerrar M01 y M02 en el frontend (CU-005 bitácora, CU-131 cargos, CU-132
   catálogos paramétricos) y proponer el primer lanzamiento a `main`.
2. M03 documental y M04 contratos (backend y frontend).
3. M14 → M05 → M11.
4. M07, que depende de la API de Hikvision (pendiente externo).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Reabrir el alcance entero (los catorce módulos) | Sofía eligió mantener el recorte. Los motivos de DEC-097 siguen en pie: una sola desarrolladora y un cierre de práctica fijado para el 10 de enero de 2027 |
| Reabrir en parte (sumar algunos módulos aplazados) | No elegida |
| Mantenerlo solo hasta el primer lanzamiento y revisarlo entonces | No elegida: la decisión se toma firme, no provisional |

**Consecuencias.**

- Siguen vigentes todas las consecuencias de DEC-097: el análisis de lo aplazado
  no se retira de los documentos, las tablas de los módulos aplazados siguen en el
  esquema sin poblar, y cualquier solicitud nueva de la empresa se revisa en el
  punto de control más cercano antes de comprometerla.
- Ninguna rama de este ciclo debe construir casos de uso de M08, M09, M10, M12,
  M15 ni del resto de M13 sin una decisión nueva que reabra el alcance.

**Riesgo asumido.**

- Los mismos de DEC-097: SST se cubre con acceso documental básico (biblioteca
  de M11), que **no equivale** al sistema de gestión de SST completo. Le toca a la
  empresa evaluar si ese nivel le basta para su cumplimiento (DEC-097).
- M07 sigue comprometido aunque depende de un tercero (la API de Hikvision). Si
  ese insumo no llega a tiempo, el núcleo comprometido no se completa entero; eso
  no lo resuelve esta decisión.
- La frase «terminar todo el sistema» puede entenderse fuera del equipo como los
  catorce módulos. Esta decisión deja por escrito que no es así en este ciclo.
