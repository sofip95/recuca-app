# Decisión DEC-135 (18 sep 2026, tercera tanda)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierra el bloqueo que
DEC-133 dejó pendiente — construir y correr una prueba de integración
conectada como `recuca_app`.

El número de partida (135) se tomó de `Indice_de_Decisiones`, que registraba
134 decisiones al empezar esta tanda.

---

## DEC-135 — Se construyó y corrió la primera prueba de integración conectada como `recuca_app`; cierra el bloqueo de DEC-133

**Estado:** Aceptada · **Fecha:** 18 de septiembre de 2026 · **Construida,
compilada y corrida contra PostgreSQL real (Docker, no supuesto).** ·
**Trazabilidad:** DEC-132, DEC-133, RN-19/criterio C6, `V12__roles_privilegios_y_propiedad.sql`,
`GUIA_DESDE_CERO.md §B.1` · **Afecta a:** dos archivos nuevos en
`recuca-arranque/src/test/java/co/recuca/arranque/`

**Contexto.** DEC-133 dejó escrito el criterio —todo módulo de escritura
cierra con al menos una prueba conectada como `recuca_app`— pero no pudo
construir la prueba: Docker Desktop no corría en esa sesión. En esta tanda
Docker se arrancó, se verificó con `docker info`, y se construyó la prueba
tal como DEC-133 ya la había diseñado por escrito.

**Decisión — el mecanismo.**

1. **`BaseDeDatosDePruebasComoAplicacion`** (nueva, hermana de
   `BaseDeDatosDePruebas`, con su propio contenedor Testcontainers
   independiente): antes de que Flyway corra, crea el rol `recuca_app` con
   `LOGIN` y contraseña por una conexión JDBC directa al superusuario del
   contenedor — exactamente el paso que `GUIA_DESDE_CERO.md §B.1` documenta
   para producción. Así `V12`, que solo crea el rol si falta, se limita a
   otorgarle privilegios sin tocar la credencial. `spring.flyway.user`/
   `password` quedan explícitamente en el superusuario del contenedor;
   `spring.datasource.username`/`password` —lo que usan JPA, JdbcTemplate e
   Hikari— quedan en `recuca_app`. `@DynamicPropertySource` tiene la mayor
   precedencia de propiedades, así que estas dos claves ganan sobre
   `application-prueba.yml`, que por omisión hace que Flyway use el mismo
   usuario que el datasource.
2. **`SolicitudesComoAplicacionTest`**: repite, bajo `recuca_app` real, las
   tres vías que fallaban en DEC-132 —aprobar, rechazar, atender con
   cambios— y en las tres comprueba, además de que la operación no lance,
   que las filas de `solicitud_campo` conservan su `ctid`: la misma
   verificación de identidad de fila que se hizo a mano el 18 de septiembre
   contra el backend real, aquí automatizada y repetible.

**Un hallazgo al construirla, corregido en el mismo acto.** La primera
versión de `BaseDeDatosDePruebasComoAplicacion` limpiaba entre pruebas con el
`JdbcTemplate` inyectado —el que ya va conectado como `recuca_app`— y falló
de inmediato: `permission denied for table registro_auditoria`. Es RN-19/C6
funcionando correctamente, no un defecto: `recuca_app` no puede borrar la
bitácora, ni siquiera para limpiar entre pruebas. La limpieza se movió a una
conexión JDBC aparte, con el superusuario del contenedor — la misma
distinción de identidades que ya separa Flyway del datasource de la
aplicación, aplicada también a la higiene de la prueba.

**Verificado, no supuesto.**

| Prueba | Resultado |
|---|---|
| `SolicitudesComoAplicacionTest` (3 pruebas: aprobar, rechazar, atender con cambios) | 3/3, sin fallos, conectada como `recuca_app` |
| Suite completa del backend tras el cambio | 213 pruebas, 0 fallos, 0 errores (incluye `ReglasDeArquitecturaTest`, que no reportó ninguna violación con las clases nuevas) |

El número de pruebas de la suite (213) no coincide con el «282» citado en
sesiones anteriores; no se investigó la diferencia porque no es objeto de
esta tanda — puede ser un conteo de otro momento del proyecto o incluir
categorías distintas. Se deja anotado en vez de repetir la cifra antigua sin
haberla verificado aquí.

**Alcance deliberadamente no cubierto.** `BaseDeDatosDePruebasComoAplicacion`
no tiene el escape `RECUCA_TEST_JDBC_URL` que `BaseDeDatosDePruebas` sí
tiene para CI sin Docker: ese camino exigiría una base externa ya
aprovisionada con `recuca_app` con una credencial conocida, y no se verificó.
Se omite en vez de afirmar un soporte no probado.

Esta primera prueba cubre M02 (solicitudes de actualización). El criterio de
DEC-133 —cada módulo de escritura, no solo M02— sigue abierto para los
módulos que se construyan de aquí en adelante; esta decisión cierra el
bloqueo de *cómo* construirla, no la obligación de repetirla en cada módulo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Reutilizar el contenedor estático de `BaseDeDatosDePruebas` (compartir el mismo Postgres, solo cambiando credenciales) | Ese contenedor es un campo estático `private` de la clase hermana, compartido entre TODAS sus subclases en el mismo proceso; acoplar esta prueba a su ciclo de vida haría que el orden en que JUnit decida ejecutar las clases importara, justo el defecto que `BaseDeDatosDePruebas` ya documenta haber resuelto para sí misma. Un contenedor propio cuesta unos segundos más de arranque y evita ese acoplamiento. |
| Limpiar entre pruebas con `recuca_app` en vez de con el superusuario | Es literalmente imposible: `recuca_app` no tiene `DELETE` en la bitácora ni en las tablas de solicitud — es la restricción que la prueba existe para ejercer, no algo que deba rodearse. |

**Consecuencia.** Dos archivos nuevos de prueba; ningún cambio en código de
producción. La próxima vez que un `@ElementCollection` (o cualquier ruta de
escritura nueva) se reasigne sin necesidad, esta prueba —no una verificación
manual— es la que lo atrapa.

**Riesgo asumido.** El criterio de DEC-133 sigue dependiendo de que cada
módulo futuro efectivamente añada su propia prueba `recuca_app`; esta
decisión da el patrón y la prueba de que funciona, no una garantía de que se
repita sin que alguien lo revise en cada cierre de módulo.
