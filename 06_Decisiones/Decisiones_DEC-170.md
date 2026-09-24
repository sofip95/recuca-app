# Decisión DEC-170 (24 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** revisión general de M05 antes de seguir con otro módulo, dos defectos encontrados en vivo.

El número (170) se tomó de `Indice_de_Decisiones`, que registraba 169 decisiones.

---

## DEC-170 — Dos defectos encontrados probando en vivo: el punto de color rompía la búsqueda por teclado del `<select>`, y el historial de novedades mostraba lo más reciente al final

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
CU-040, CU-044, CU-049, DEC-169 (de donde sale el primer defecto).

**Contexto.** Sofía pidió revisar todo lo construido hasta ahora en busca de
fallos antes de seguir con otra cosa. Se hizo una pasada estática (buscando
la misma clase de defecto de DEC-168 y referencias rotas a las rutas
retiradas en DEC-167 — ninguna encontrada) y después una prueba en vivo en
el navegador real de Sofía, con su sesión iniciada por ella, cubriendo
registrar incapacidad, ajustar saldo, adjuntar soporte (subida de archivo
real) y el consolidado general. Dos defectos salieron de esa prueba en
vivo, ninguno de la revisión estática.

**Decisión — dos correcciones.**

**1. El punto de color (●) antepuesto al nombre en los `<select>` de tipo de
novedad (DEC-169) rompía la búsqueda por teclado nativa del navegador.**
Al escribir «Incapacidad» con el `<select>` enfocado, el navegador no
encontraba ninguna opción, porque el texto de cada `<option>` ya no
empezaba por el nombre sino por el carácter «●» — la búsqueda por teclado
de un `<select>` nativo compara desde el primer carácter visible, no
ignora símbolos iniciales. Corrección: se quita el «● » y se deja solo
`[style.color]` tiñendo el texto completo de la opción, sin bullet. El
color sigue apareciendo junto al nombre (es el nombre mismo el que queda
coloreado), pero ya no interfiere con el teclado. Corregido en los tres
`<select>` de DEC-169 (`RegistrarNovedad`, `FichaRapidaDeEmpleado`,
`RadicarAusentismo`).

**2. El historial de novedades mostraba primero lo más antiguo, no lo más
reciente.** `NovedadRepositorio.historialDe()` ya devuelve «de la más
reciente a la más antigua» (su propio javadoc lo dice, CU-049); pero
`AusentismoDelEmpleado` y `FichaRapidaDeEmpleado` aplicaban
`[...h].reverse()` sobre la respuesta, invirtiendo un orden que ya era
correcto. El copiado vino de `ContratosDelEmpleado`, que sí necesita
invertir porque **su** backend (`Contratos.historial()`) devuelve en el
sentido contrario — se copió el patrón sin comprobar que el contrato del
endpoint de origen era distinto. Se descubrió probando en vivo: al
registrar la incapacidad de la pieza 1, quedó al final de la lista en vez
de aparecer arriba. Corrección: se quita `.reverse()` en los dos archivos;
el arreglo de `ContratosDelEmpleado` no se toca, sigue siendo correcto para
su propio endpoint.

**Verificado:** las dos correcciones reproducidas y confirmadas en el
navegador real de Sofía (la búsqueda por teclado encuentra «Incapacidad de
origen común»; la incapacidad recién registrada aparece primero en el
historial). Además, en la misma sesión de pruebas: ajustar saldo (200,
saldo actualizado en pantalla), adjuntar soporte con un archivo real vía
`file_upload` (201, aviso «Soporte adjuntado»), y el consolidado general
(carga y muestra datos reales) — sin defectos nuevos en ninguno de los
tres. `tsc --noEmit` limpio; sin cambios de backend en esta tanda.

**No verificado en esta tanda:** aprobar/rechazar una solicitud pendiente y
radicar como empleado (CU-039) — ninguno de los dos se pudo probar en vivo
porque requieren credenciales de una cuenta de empleado, que Claude no
maneja por regla de seguridad del proyecto. El contrato HTTP de ambos está
cubierto por la suite automatizada (`AusentismoComoAplicacionTest`), y el
mecanismo de diálogo que usa «Aprobar/Rechazar» en el panel general es el
mismo `DialogoConfirmacion` ya confirmado funcionando en «Ajustar saldo»
durante esta misma sesión.

**Riesgo asumido.** Ninguno nuevo.
