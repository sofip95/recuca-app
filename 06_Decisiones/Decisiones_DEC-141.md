# Decisión DEC-141 (21 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** hallazgo de la revisión manual
de CU-015 contra la base local.

El número (141) se tomó de `Indice_de_Decisiones`, que registraba 140 decisiones.

---

## DEC-141 — El backend arrancado con `spring-boot:run -pl backend/recuca-arranque` carga los módulos hermanos desde `~/.m2`, no desde el código editado; el guion de arranque los instala antes

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida y
verificada.** · **Trazabilidad:** DEC-136, DEC-140, `arrancar_backend.ps1`,
`GUIA_DESDE_CERO.md` · **Afecta a:** `puesta_en_marcha/arrancar_backend.ps1`

**Contexto — el hallazgo.** Al revisar CU-015 a mano contra la base local, Sofía
probó un rango de fechas de más de un año en el historial de un empleado y el
servidor respondió `409`: «El rango no puede superar un año. Consulte por
tramos.» DEC-136 había eliminado ese tope para la consulta con filtro por
empleado, y `HistorialComoAplicacionTest.elTramoPuedeSuperarElAno` (2020 a
2030, por HTTP, como `recuca_app`) pasaba en verde en la suite de 293 pruebas.

**Causa, verificada leyendo el classpath del proceso y los jar, no supuesta.**
`arrancar_backend.ps1` ejecutaba `mvnw -pl backend/recuca-arranque
spring-boot:run`, **sin `-am`**. Con `-pl` solo se compila el módulo
`recuca-arranque`; sus dependencias —`recuca-compartido`, `recuca-seguridad`,
`recuca-empleados`— se resuelven desde el repositorio Maven local. El
argfile del proceso en marcha lo mostraba: `recuca-arranque/target/classes`
(fresco) y los tres jar de `~/.m2/repository/co/recuca/...` con fecha del **10
de septiembre**. `ConsultarBitacora` vive en `recuca-seguridad`, así que el
backend corría la versión anterior a DEC-136. La suite no lo veía porque
`mvnw test` compila y prueba en el reactor, con el código actual.

Un reinicio del backend no lo arreglaba —se comprobó: se reinició a las 09:14 y
el jar seguía siendo el viejo—. Lo que lo arregla es instalar los módulos
(`install`) antes de arrancar.

**Alcance del daño, medido y no supuesto.** Se comparó la fecha de cada fuente de
los tres módulos con la de su jar: el único fuente posterior era
`ConsultarBitacora.java` (21 sep, 09:06); los jar de `recuca-empleados` y
`recuca-compartido` eran idénticos al código actual (`cmp` de clases
compiladas). Es decir: **las verificaciones contra el backend real de las
sesiones anteriores no se vieron afectadas**; lo afectado fue solo la regla de
rango del historial de CU-015 en la revisión del 21 de septiembre.

**Decisión.** `arrancar_backend.ps1` ejecuta `mvnw -q -pl backend/recuca-arranque
-am install -DskipTests` antes de `spring-boot:run` y no arranca si eso
falla. Cuesta unos 20 segundos por arranque a cambio de que el backend en marcha
sea siempre el código que hay en el disco.

**Verificado.** Tras `install`, el jar de `recuca-seguridad` en `~/.m2` es
idéntico a `target/classes` (`cmp`); se reinició el backend y Sofía repitió la
prueba con más de un año: **cargó sin error**.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Añadir `-am` a `spring-boot:run` | `spring-boot:run` se ejecutaría también en `compartido`, `seguridad` y `empleados`, que no tienen clase principal y fallarían |
| Avisar en la guía «acuérdese de hacer `install`» | Es exactamente el paso que se olvidó; depender de la memoria de quien arranca es el defecto, no la solución |
| Que la suite arranque el backend real | Desproporcionado: la suite ya prueba el código actual; lo que falló fue el arranque manual, no las pruebas |

**Consecuencia.** Quien arranque el backend con otro comando que no sea el guion
(`mvnw spring-boot:run -pl ...` a mano) vuelve a exponerse a esto. `LEEME.md` y
`GUIA_DESDE_CERO.md` lo advierten.

**Riesgo asumido.** El paso de `install` reescribe los jar de `~/.m2` de la
máquina de desarrollo; es lo esperado en un `SNAPSHOT` local y no toca nada
fuera de él.

**Lo que NO se investigó.** Si la revisión manual del 21 de septiembre vio otras
diferencias entre la pantalla y el backend por el mismo motivo: por lo medido
arriba no hay otro fuente afectado, pero la comprobación fue de fechas y de
contenido de los jar, no una repetición de la revisión completa.
