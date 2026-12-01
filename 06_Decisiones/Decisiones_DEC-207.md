# Decisión DEC-207 (1 dic 2026)

M02 y M03 · Se completa CU-018: cada vínculo laboral cerrado se consulta
aparte, con sus contratos, documentos, novedades y capacitaciones. Y la carta y
la liquidación se pueden cargar después del retiro, como pide CU-017 FA-01.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-206.

---

## DEC-207 — Consulta por vínculo cerrado (CU-018) y carga del retiro en el vínculo que el retiro cerró (CU-017 FA-01)

**Contexto.** En la revisión en vivo del 1 de diciembre, la ficha del
empleado #2, que reingresó y tiene dos vínculos cerrados, decía: «la consulta
de los periodos cerrados y sus bloques es CU-018, pendiente de construcción».
El README y la sustentación daban M02 por completo. Lo construido de CU-018
era solo la parte del listado: «Incluir retirados» y la ficha del retirado en
modo consulta. Faltaban el paso 5 («el sistema muestra los periodos
laborales cerrados con sus documentos, contratos, novedades y
capacitaciones») y FA-01 (los periodos cerrados de un empleado activo que
reingresó).

Lo que se veía antes de esta decisión:

- **Documentos.** La tarjeta de la ficha mostraba solo los del vínculo
  vigente. En un retirado, que no tiene vínculo vigente, salía vacía: sus
  documentos existían pero no se podían consultar desde ninguna pantalla.
- **Contratos y novedades.** Las tarjetas muestran el historial completo, de
  todos los vínculos juntos.
- **Capacitaciones.** La tarjeta ya tenía la casilla «Incluir periodos
  laborales anteriores» (DEC-205), que los mezcla todos.

En la misma revisión apareció un segundo hueco. CU-017 FA-01 dice que el
retiro se registra aunque falten documentos, «que pueden cargarse después
(CU-021)». Pero CU-021 FE-03 rechaza toda carga a un empleado retirado
(`EMPLEADO_NO_ACTIVO`). Una vez registrado el retiro, la carta y la
liquidación ya no se podían subir. La pantalla del retiro, además, seguía
diciendo que M03 era un «módulo pendiente de construcción» (texto de DEC-112,
del 14 sep).

### Lo que decidió Sofía (1 dic)

1. **Construir la consulta de CU-018** en esta misma tanda (opción B de la
   revisión).
2. **Incluir la carga después del retiro**, solo en el vínculo que el retiro
   cerró.

### La decisión

1. **Una pantalla por vínculo cerrado**, `/empleados/:id/vinculos/:periodoId`,
   en modo consulta: fechas y motivo del retiro, contratos (con descarga),
   documentos (con enlace a sus versiones y la descarga), novedades y
   capacitaciones de ese vínculo, y nada del vigente (RN-13). Se llega desde
   la tarjeta nueva «Vínculos laborales cerrados» de la ficha, que aparece en
   los activos que reingresaron y en los retirados, con el más reciente
   primero. Reemplaza al marcador «pendiente de construcción».
2. **Sin endpoints nuevos.** Las cuatro consultas que ya usaba la ficha
   aceptan un `periodoLaboralId` opcional:
   - `GET /api/documental/empleados/{id}/documentos`
   - `GET /api/empleados/{id}/contratos`
   - `GET /api/ausentismo/empleados/{id}/historial`
   - `GET /api/capacitaciones/empleados/{id}/historial` (ahí manda sobre
     `incluirPeriodosAnteriores`)

   Cada módulo filtra en su propio caso de uso, con el `periodo_laboral_id`
   que sus tablas ya tenían. Sin el parámetro responden lo mismo que antes. Un
   vínculo de otro empleado responde vacío, no los datos de ese otro.
3. **CU-017 FA-01.** `POST /api/documental/empleados/{id}/documentos` acepta
   `periodoLaboralId`. Solo lo admite si el empleado está retirado y el
   vínculo es el que cerró su retiro (el de número más alto). Con un empleado
   activo, o con un vínculo cerrado más antiguo, responde 409
   `VINCULO_NO_ADMITE_CARGA`. Sin el parámetro, FE-03 sigue igual. El puerto
   nuevo `VinculoCerradoDelRetirado` (M03) lo implementa el mismo adaptador
   del vínculo vigente. La carga se audita como cualquier otra
   (`DOCUMENTO_CARGADO`, con el vínculo cerrado y el motivo «CU-017 FA-01»).
   En pantalla: «Cargar documento» en la consulta de ese vínculo, que abre la
   carga normal con `?vinculo=`.
4. **Textos corregidos.** «Mi ficha» del empleado perdió la tarjeta
   «Documentos · Módulo pendiente de construcción · M03», que convivía con «Mis
   documentos». La pantalla del retiro explica dónde se cargan después la
   carta y la liquidación.

### Lo que no cambia

- Las tarjetas de contratos y novedades de la ficha siguen mostrando todos
  los vínculos juntos, como antes. Ajustarlas al vínculo vigente cambiaría
  pantallas que Sofía ya revisó; queda para cuando ella lo decida.
- Un vínculo cerrado no recibe contratos, novedades ni capacitaciones nuevos.
  Solo documentos, y solo el último de un retirado.
- Las acciones sobre un documento de un vínculo cerrado (corregir el
  vencimiento, retirarlo de la vista) siguen sin ofrecerse desde la consulta.

### Consecuencias

- **Sustituye parcialmente a CU-021 FE-03** en ese único caso, como lo pide
  el propio CU-017 FA-01. **Complementa a DEC-112:** la pantalla del retiro
  sigue sin cargador propio, pero ya no remite a un módulo pendiente.
- **Pruebas.** `PeriodosCerradosComoAplicacionTest`, 6 pruebas por HTTP como
  `recuca_app`, con un empleado que recorre vínculo 1, retiro, carta después
  del retiro, reingreso y segundo retiro, usando los casos de uso reales.
  Frontend: `ng build` y las 146 pruebas en verde.
- **Sin migración.** El esquema ya tenía todo lo necesario.

### Verificado en vivo

Verificado en vivo en Edge el 1 de diciembre, con el backend reiniciado con
este código:

- **Empleado #2** (reingresó, dos vínculos cerrados): la tarjeta lista los dos,
  el más reciente primero. El vínculo 1 se abre en modo consulta con fechas,
  motivo y observaciones del retiro; vacío, como confirma la base.
- **Empleado #3** (reingresó, con datos en el vínculo vigente): las tarjetas de
  documentos, contratos y capacitaciones de la ficha siguen como antes, y la
  tarjeta nueva lista su vínculo cerrado.
- **Empleado #48** (de prueba, retirado): la consulta de su vínculo muestra la
  licencia de luto de ese vínculo y el botón «Cargar documento». Se cargó
  «Carta de renuncia (prueba DEC-207)» como «Otro»: quedó en el vínculo 51,
  auditada como `DOCUMENTO_CARGADO` con el motivo «CU-017 FA-01», y la pantalla
  de versiones la muestra con su descarga. El documento queda como dato de
  prueba.
- **Retiro:** la pantalla del #47 muestra el texto nuevo, sin registrar ningún
  retiro.
- **No verificado en vivo:** «Mi ficha» sin la tarjeta vieja (exige entrar como
  empleado) y el rechazo `VINCULO_NO_ADMITE_CARGA`, que cubre la prueba de
  integración.
