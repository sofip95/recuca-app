# Decisiones DEC-148 a DEC-150 (21 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de CU-005, la bitácora de auditoría.

Los números (148 a 150) se tomaron de `Indice_de_Decisiones`, que registraba 147
decisiones.

Antes de escribir código se leyeron la especificación de CU-005 (`M01_Seguridad_Usuarios`),
el endpoint (`BitacoraControlador`, `ConsultarBitacora`, `ConsultaDeBitacoraJdbc`), la
pantalla de CU-015, que consume la misma consulta, y `Recuca_Alcance_Practica`. Sofía
decidió el alcance y el filtro de usuario el 21 de septiembre, antes de construir. La
tercera decisión (DEC-150) **no se previó**: salió de la verificación.

**No hay diseño en Figma para la bitácora.** Las capturas 17 y 18 de
`03_Diseño/Capturas` son de catálogos. La pantalla sigue el patrón visual de CU-015
(DEC-136 a DEC-140): la misma lista de asientos, los mismos tipos y la misma barra de
filtros.

---

## DEC-148 — CU-005 es una pantalla de consulta general: últimos siete días al abrir, hasta 366, sin exportar, detalle armado con la fila

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Trazabilidad:** CU-005
(RF-USR-04, RF-EMP-05, RN-07, RN-19), DEC-068, DEC-100, DEC-136, DEC-138, DEC-139,
DEC-147 · **Afecta a:** `frontend/recuca-web/src/app/paginas/seguridad/bitacora/`,
`nucleo/bitacora.ts`, `app.routes.ts` y `armazon.ts` (entrada «Bitácora» del menú del
administrador). El backend no cambia.

**Contexto.** El endpoint `GET /api/seguridad/bitacora` existe y devuelve la misma
`Pagina`/`Asiento` que el historial de CU-015. `desde` y `hasta` son obligatorios, `hasta`
es exclusivo y el tope es de 366 días (409 `RANGO_DE_FECHAS_DEMASIADO_AMPLIO`). Los filtros
por acción, entidad y cuenta son opcionales y combinables. **No hay endpoint de detalle**
(`porId` no está expuesto) ni endpoint que liste cuentas o acciones.

**Decisión.**

1. **Ruta y menú.** `/seguridad/bitacora`, solo administrador con sesión plena, y una
   entrada «Bitácora» en el menú del administrador.
2. **Paso 1.** Al abrir se consultan **los últimos siete días de calendario, hoy incluido**;
   el administrador puede ampliar el rango hasta 366 días. Se comprueba **antes de
   consultar** (FE-02): un rango mayor, invertido o con inicio futuro no se envía, porque
   cada consulta deja un asiento. Si el servidor igualmente responde 409, se muestra su
   mensaje como problema del filtro.
3. **Paso 2.** Cada asiento muestra fecha y hora, usuario, acción, entidad afectada y
   resultado (Exitoso o Fallido, siempre visible). Páginas de **100** por la misma razón que
   en CU-015 (DEC-139): cada petición deja un asiento y con páginas más grandes hay menos.
4. **Paso 3.** Rango, tipo de acción (las 37 de `AccionAuditable`, agrupadas) y entidad
   afectada (las ocho que el backend escribe hoy) se eligen en una barra y **se aplican al
   pulsar «Aplicar»**, no al teclear.
5. **Pasos 5 y 6.** El detalle es un panel que se abre en el propio asiento y se arma **con
   la fila**, que ya trae los valores anterior y nuevo, el motivo, la dirección de origen y
   el vínculo laboral. Los id de cargo y de catálogo se muestran con su nombre actual, con
   el mismo aviso de DEC-137.
6. **FA-01 · Exportar queda fuera de este ciclo.** CU-118-A es de M13 y
   `Recuca_Alcance_Practica` deja fuera «M13 (resto)»: M13 tiene cinco casos de uso, CU-115
   es la extensión opcional y el resto suma cuatro (CU-116, CU-117, CU-118-A y CU-118-B).
   La pantalla no tiene botón de exportar. **Sofía lo confirmó el 21 de septiembre.**
7. **FA-02** (auditoría de un empleado) no se construye aquí: ya la cubre CU-015.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Ocultar los asientos `BITACORA_CONSULTADA` de la lista | Son asientos reales que RN-07 y DEC-068 exigen; ocultarlos haría que la bitácora no cuente todo lo que ocurrió |
| Aplicar los filtros al teclear o al elegir | Una consulta por pulsación llenaría la bitácora de ruido (DEC-139) |
| Abrir con todo el rango permitido (366 días) | Trae más de lo que se necesita para «lo más reciente» y carga la tabla que más crece |
| Un endpoint nuevo de detalle | El listado ya trae todo el contenido del evento; el endpoint solo repetiría la fila |
| Construir la exportación (FA-01) | Reabre el alcance de M13 sin una decisión que lo reabra (DEC-147) |

**Consecuencias.**

- La pantalla no tiene ninguna acción de edición ni de borrado, y el servidor solo expone
  `GET`: el criterio de aceptación 2 se cumple en interfaz y en API. Lo comprueba
  `BitacoraComoAplicacionTest` (POST, PUT, PATCH y DELETE devuelven 405 y la tabla no
  cambia).
- Consultar la bitácora también la escribe: cada consulta, y cada cambio de página, deja un
  asiento `BITACORA_CONSULTADA`. La pantalla lo dice en un aviso. Ese asiento aparece en la
  consulta siguiente, no en la que lo genera (ver DEC-150).
- La lista de acciones y de entidades está fijada en el frontend. Si el backend añade una,
  `bitacora.spec.ts` falla y obliga a darle etiqueta.

**Riesgo asumido.**

- **Sin diseño en Figma**: la disposición es la de CU-015. Si Sofía o la empresa quieren un
  diseño propio para la bitácora, hay que dibujarlo aparte.
- El detalle se arma con la fila del listado: si el backend deja de incluir algún campo en el
  listado (por ejemplo, para aligerarlo), el detalle lo perdería sin aviso. `BitacoraComoAplicacionTest`
  fija hoy los dieciséis campos.
- `bitacora.ts` (página) repite la resolución de nombres de cargo y catálogo de
  `historial-empleado.ts`. No se unificaron para no tocar CU-015, que Sofía revisó a mano.

---

## DEC-149 — El filtro «usuario» de CU-005 se aplica desde cada asiento («Ver solo este usuario») y el usuario es el actor: rol y número de cuenta, sin nombre

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Trazabilidad:** CU-005 pasos
2 y 3, criterio 3, DEC-138 (el actor sin nombre), RN-06 (un administrador, una cuenta de
respaldo, una cuenta por empleado) · **Afecta a:** `paginas/seguridad/bitacora/`,
`nucleo/bitacora.ts` (`usuarioDe`).

**Contexto.** El paso 3 pide filtrar por usuario. El backend filtra por `cuentaAccesoId`, pero
no hay endpoint que liste cuentas, y el asiento no trae nombre (DEC-138). Un campo donde
teclear un número de cuenta sería inutilizable: nadie conoce de memoria el número de cuenta
de una persona.

**Decisión.** Sofía decidió que el «usuario» de cada asiento es **el actor**, mostrado con su
rol y su número de cuenta (por ejemplo, «Administrador · cuenta n.º 1»; con la cuenta de
respaldo, «Administrador (cuenta de respaldo) · cuenta n.º 2»). En cada asiento con cuenta,
el botón **«Ver solo este usuario»** aplica `cuentaAccesoId` como filtro; se ve como un chip
encima de la lista y se quita con la «×». Combina con los demás filtros. Sin endpoint nuevo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Un endpoint que liste las cuentas para un selector | Cambia el backend por un dato que, con RN-06, el asiento ya permite identificar |
| Un campo para teclear el número de cuenta | Nadie lo sabe de memoria |
| Mostrar el nombre de la persona | El asiento no lo trae; añadirlo cambia la consulta compartida con CU-015 (DEC-138) |

**Consecuencias.**

- Solo se puede filtrar por una cuenta que aparezca en los asientos ya cargados. Para ver
  la actividad de una persona concreta, la vía es CU-015 desde su ficha.
- Un asiento sin cuenta (un intento de acceso fallido sin sesión, por ejemplo) no ofrece el
  botón y se muestra como «Sistema».
- Con el usuario ya filtrado, el botón no se ofrece en las filas de esa cuenta.

**Riesgo asumido.**

- Con RN-06 el rol y el número de cuenta identifican a la persona sin ambigüedad, pero **el
  administrador debe saber qué número es de quién**: la pantalla no se lo dice. Si esa
  correspondencia deja de ser evidente, habrá que revisar DEC-138.

---

## DEC-150 — La pantalla fija «hasta» con la hora del servidor (cabecera `Date` de `GET /api/seguridad/yo`), para que la propia consulta no desplace las páginas

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Trazabilidad:** DEC-068 (la
consulta se audita), DEC-139 · **Afecta a:** `nucleo/bitacora.ts` (`horaDelServidor`,
`hastaDeLaConsulta`), `paginas/seguridad/bitacora/`. El backend no cambia.

**Contexto.** Cada consulta escribe su propio asiento `BITACORA_CONSULTADA`, **después** de
leer, con el `now()` de PostgreSQL (`AuditorJdbc`). Si `hasta` deja ese asiento dentro del
rango, la consulta siguiente lo incluye y lo pone arriba: al pasar de la página 1 a la 2, la
última fila de la primera reaparece al principio de la segunda y el total crece en uno. Se
vio dos veces, por caminos distintos:

- En la prueba HTTP (`BitacoraComoAplicacionTest`), con `hasta` en el futuro, las páginas se
  solapan.
- En pantalla, la primera versión fijaba `hasta` con el reloj del **navegador**. En una
  corrida, ese reloj iba **4 ms adelantado** respecto al del servidor simulado, el asiento
  cayó dentro del rango y el total pasó de 250 a 251 entre páginas. Con un desfase real
  entre dos máquinas sería lo normal, no una casualidad.

**Decisión.** Al aplicar, actualizar o reintentar, la pantalla lee la hora del servidor de la
cabecera `Date` de `GET /api/seguridad/yo` (que no escribe ningún asiento) y fija
`hasta` en **el menor** entre el fin del día elegido y esa hora. Pasar de página reutiliza el
mismo `hasta`. La cabecera trae segundos enteros y **trunca**: nunca es posterior a la hora
real, que es el lado seguro. Si la cabecera falta o `/yo` falla, se usa el reloj del
navegador y la consulta sigue. La pantalla muestra «consultado a las HH:mm:ss» y un botón
**«Actualizar»**, que repite lo aplicado con una hora nueva y trae lo ocurrido desde entonces.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Fijar `hasta` con el reloj del navegador | Falló en la verificación: con el navegador adelantado, aun por milisegundos, el asiento propio entra en el rango |
| No fijar `hasta` (dejar el fin del día) | Las páginas se solapan; lo demuestra `BitacoraComoAplicacionTest` |
| Excluir `BITACORA_CONSULTADA` de la lista | Oculta asientos reales (ver DEC-148) |
| Tomar la hora de la cabecera de la propia respuesta de la consulta | Llega después de haber elegido `hasta`; serviría solo para las páginas siguientes y no para la primera |
| Un endpoint nuevo que devuelva la hora | Cambia el backend por algo que una cabecera estándar ya da |

**Consecuencias.**

- **Cada consulta va precedida de un `GET /api/seguridad/yo`.** No deja asiento
  (`BitacoraComoAplicacionTest` lo comprueba) y es una petición ligera, pero es una más.
- Lo escrito en el último segundo no aparece hasta pulsar «Actualizar» (la cabecera trunca).
  Pulsar «Actualizar» dentro del mismo segundo de la consulta anterior puede no traer nada
  nuevo.
- El historial de un empleado (CU-015) **no tiene este problema**: el asiento que deja
  cada consulta se escribe sin `empleado_id`, así que el filtro por empleado nunca lo incluye.

**Riesgo asumido.**

- Se da por bueno que el reloj de la aplicación (el de la cabecera) y el de PostgreSQL (el
  que sella `ocurrido_en`) coinciden. En desarrollo y en las pruebas es el mismo equipo. **Si
  en producción la base de datos corre en otra máquina sin sincronizar, el desfase reaparece**
  y hay que sincronizarlas por NTP; esta decisión no lo detecta.
- La corrección se comprobó en pantalla **con la API simulada** (reloj del servidor simulado
  7 s atrasado): la premisa real —que `/yo` trae `Date`, que está por debajo de `now()` de la
  base y a menos de un segundo, y que no audita— la fija `BitacoraComoAplicacionTest` contra
  el servidor real y PostgreSQL. No se ha comprobado con el navegador contra el backend real.

---

## Lo que se verificó y lo que no

| Qué | Con qué | Estado |
|---|---|---|
| El endpoint por HTTP como `recuca_app` (forma, filtros, combinación, tope de 366 días, `hasta` exclusivo, 400 sin rango, 409, 405 en POST/PUT/PATCH/DELETE, 403 y 401, asiento de consulta, `Date` de `/yo`) | `BitacoraComoAplicacionTest`, 20 pruebas, Testcontainers | **Verificado**, 21 sep |
| La lógica de la pantalla (rango, `hasta`, las 37 acciones y las 8 entidades, el usuario, el servicio) | `bitacora.spec.ts`, 30 pruebas (Vitest) | **Verificado**, 21 sep |
| La pantalla: menú, primera consulta, filas, detalle, paginación estable, filtros, chip de usuario, FE-01, FE-02, 409, 500, 390 px | Edge headless con la API **simulada**, 37 comprobaciones, tres corridas | **Verificado en pantalla con API simulada**, 21 sep |
| La pantalla contra el backend real, en el navegador | Revisión a mano de Sofía, 22 sep | **Verificado**: confirmó que un rango de más de un año se rechaza y que los filtros funcionan bien. No detalló el panel de detalle ni el chip «Ver solo este usuario» uno por uno |
| Contra la base local de Sofía, por API (16 comprobaciones: forma de los 16 campos, 400 sin rango, rango invertido y de más de 366 días, filtro por acción, filtro por `cuentaAccesoId` —comprobado que todas las filas devueltas son de esa cuenta—, 405 en POST/PUT/DELETE, la hora del servidor por `GET /yo`) | Con la cuenta de respaldo, 22 sep | **Verificado.** Las 37 acciones y los 8 tipos de entidad del frontend coinciden exactamente con `AccionAuditable` y los literales que escriben los casos de uso (comprobado con `grep` contra el código, no solo leído). Un detalle que confirma DEC-150 en vivo: al fijar `hasta` en el instante de la primera consulta, dos consultas posteriores **no** aumentaron el total de `BITACORA_CONSULTADA` de esa ventana —sus propios asientos, escritos después, cayeron fuera del rango fijo—, que es exactamente el comportamiento que la decisión busca |
| La bitácora en un despliegue con la base en otra máquina | — | **Sin verificar** (ver el riesgo de DEC-150) |
