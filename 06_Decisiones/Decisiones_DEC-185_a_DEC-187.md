# Decisiones DEC-185 a DEC-187 (13 oct 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M15 (Firma Digital) completo
— backend con OpenSign autoalojado, las tres pantallas Angular que le faltaban,
y un panel de seguimiento que tampoco existía.

Los números (185 a 187) se tomaron de `Indice_de_Decisiones`, que registraba 184
decisiones.

---

## Contexto común a las tres

M15 no estaba en el recorte de alcance de DEC-097 (ocho módulos, 67 casos de
uso), y la «decisión pendiente de tomar» que este índice registraba desde su
origen —proveedor y costos de firma digital, Viafirma, RF-FIR-03— seguía sin
resolver. Pero dos decisiones posteriores ya habían dejado huecos esperando a
M15: DEC-162 excluyó CU-034/035/036 de M04 («dependen de la firma de M15») y
DEC-183 hizo que los tres flujos de M10 dejaran de enrutar su firma a M15
precisamente porque el modelo de cobro de Viafirma no se podía verificar.

El trabajo llegó en tres tandas separadas, sin que ninguna quedara registrada
aquí hasta ahora:

1. **Backend completo** (sesión previa a esta, sin comitear): módulo
   `recuca-firma`, los tres casos de uso, los adaptadores, la migración V16, y
   una prueba en vivo contra un empleado real. Se decidió usar **OpenSign
   autoalojado** en lugar de contratar Viafirma, lo que resuelve por fin la
   decisión pendiente — pero nadie dejó escrito en su momento el motivo de
   negocio de esa elección (¿costo?, ¿control de los datos?, ¿preferencia por
   software libre?). Se documenta aquí el hecho, no la razón.
2. **Frontend** (sesión siguiente a la del backend): las tres pantallas que el
   backend necesitaba para ser usable sin la consola del navegador, más un
   endpoint de apoyo que resultó faltar.
3. **Revisión y panel de seguimiento** (esta tanda): Sofía pidió revisar todo
   de nuevo y construir el panel de «solicitudes en curso» que la tanda
   anterior había señalado como limitación conocida.

---

## DEC-185 — Backend de M15 completo, con OpenSign autoalojado en vez de Viafirma

**Estado:** Aceptada · **Fecha:** construida en la sesión previa a esta,
registrada el 13 de octubre de 2026 · **Trazabilidad:** RF-FIR-01 a RF-FIR-03,
DEC-162 (M04 espera esta firma), DEC-183 (M10 dejó de esperarla), DEC-097
(AD_HOC compensa la ausencia de CU-034/035/036).

**Decisión.** CU-122 (enviar a firma), CU-123 (actualizar estado) y CU-124
(consultar evidencia) completos, contra **OpenSign autoalojado en Docker**, no
Viafirma. Resuelve la decisión pendiente que este índice registraba desde su
creación.

**Por qué por sondeo y no por webhook.** La instancia autoalojada de OpenSign
no expone webhooks, así que `ActualizarEstadoDeSolicitudesDeFirmaProgramada`
(`@Scheduled`, cada 5 minutos por defecto, configurable) es quien reconcilia el
estado: pregunta por cada solicitud `PENDIENTE_DE_FIRMA`
(`SolicitudDeFirmaRepositorio.pendientesDeActualizacion()`) contra el proveedor
y traduce la respuesta al agregado. Ninguna pantalla tiene ni tendrá una acción
de «marcar como firmado»: la firma ocurre en la página de OpenSign, fuera de
Recuca.

**Piezas nuevas.**
- Módulo Maven `recuca-firma` (dominio + aplicación): `SolicitudDeFirma`
  (agregado), `Firmante`, `EvidenciaDeFirma`, `EstadoDeLaSolicitud` (cinco
  literales: `PENDIENTE_DE_FIRMA`, `FIRMADO`, `RECHAZADO`,
  `CANCELADA_POR_RETIRO`, `FALLIDA`), `EstadoIndividualDeFirma`. Casos de uso:
  `EnviarDocumentoAFirma`, `ActualizarEstadoDeSolicitudesDeFirma`,
  `ConsultarEvidenciaDeTrazabilidadDeUnaFirma`,
  `CancelarSolicitudesDeFirmaPorRetiro` (mismo patrón RN-14 que M03/M05:
  DEC-165/166).
- En `recuca-arranque`: `EnvioAFirmaControlador` (`POST /api/firma/solicitudes`,
  multipart, solo administrador), `EvidenciaDeFirmaControlador`
  (`GET /api/firma/solicitudes/{id}` admin, `GET /api/firma/mis-firmas`
  empleado — mismo patrón de `EmpleadoControlador.miFicha`: sin id en la ruta
  porque sale de la sesión), `SolicitudDeFirmaAdaptador` (JDBC),
  `ProveedorDeFirmaDigitalOpenSign`, `ActualizarEstadoDeSolicitudesDeFirmaProgramada`.
- `V16__firma_indice_y_tipo_ad_hoc.sql`: índice `ix_firmante_cuenta` (CU-124,
  buscar por `cuenta_acceso_id` no tenía soporte) y amplía
  `ck_solicitud_firma_tipo` con el sexto literal `AD_HOC` — el único
  `documento_tipo` sin tabla real detrás, mientras CU-034/035/036 no existan
  (DEC-097). Las tablas `firma.solicitud_firma`/`firma.firmante` ya existían
  desde V7, sin usar hasta ahora.

**Probado en vivo.** Un contrato real enviado al empleado de prueba
(`empleados.empleado` id 3, «Prueba QA Empleado De Prueba», cuenta
`seguridad.cuenta_acceso` id 3, correo `prueba.qa.empleado@example.test`),
correo de invitación a firmar capturado en MailHog.

**Sin confirmar todavía.** Que el sondeo programado detecte correctamente una
firma real hecha de punta a punta orquestada desde Recuca — solo se probó
OpenSign aislado, sin una pantalla que disparara el envío.

**Motivo de negocio no registrado.** Por qué OpenSign autoalojado en vez de
Viafirma no quedó documentado en el momento de decidirse. Si hace falta para
sustentar el proyecto, confirmarlo con Sofía antes de darlo por sabido.

---

## DEC-186 — M15 gana frontend: tres pantallas y un endpoint de apoyo que faltaba

**Estado:** Aceptada · **Fecha:** 13 de octubre de 2026 · **Trazabilidad:**
CU-122, CU-124, CU-124 FA-03, DEC-089 (la ficha propia sale de la sesión),
DEC-108 (token solo en memoria).

**Contexto.** El backend de DEC-185 llevaba cero pantallas: se había probado
llamando a la API a mano desde la consola del navegador. Sofía pidió
construir las tres que le faltaban, con la instrucción explícita de no tocar
la lógica del backend y de preguntar antes de hacerlo si hiciera falta.

**Hueco real encontrado antes de poder construir la primera.**
`EnvioAFirmaControlador` exige los firmantes como `cuentaAccesoId`, pero
ningún endpoint del frontend traducía un empleado a su cuenta: la ficha, el
listado y la bitácora trabajan con `empleado.id`; el `cuentaAccesoId` solo se
ve una vez, al crearla (CU-003), y nunca más. Planteadas tres opciones a
Sofía, eligió agregar un endpoint de solo lectura. Se construyó con el menor
alcance posible: ningún puerto ni adaptador nuevo (`CuentaAccesoRepositorio.porEmpleado`
ya existía), solo un caso de uso nuevo que lo envuelve
(`ConsultarCuentaDeEmpleado`, en `recuca-seguridad`) y un endpoint
(`GET /api/seguridad/cuentas/empleado/{empleadoId}`, 404 si no tiene cuenta,
mismo `@PreAuthorize` de clase que el resto de `CuentaControlador`).

**Las tres pantallas, en `paginas/firma/` y `paginas/mi-ficha/mis-firmas/`.**
- **`EnviarAFirma`** (CU-122, ruta `/firma/nueva`): sube el PDF, busca
  empleados por cédula o nombre (como CU-042) y agrega firmantes resolviendo
  su `cuentaAccesoId` uno por uno; avisa si la cuenta no existe o está
  deshabilitada. Reactive Forms en todo el formulario, incluida la búsqueda —
  se detectó y corrigió en la misma tanda un uso de `ngModel` que no tenía
  precedente en todo el repositorio (`FormsModule`/`ngModelOptions` no
  aparecen en ningún otro archivo), antes de que Sofía lo viera.
- **`EvidenciaDeFirma`** (CU-124, ruta `/firma/solicitudes/:id`): consulta una
  solicitud por id, sin ninguna acción — la firma ocurre en OpenSign.
- **`MisFirmas`** (CU-124 FA-03, ruta `/mi-ficha/mis-firmas`, sin id: DEC-089):
  lo que la cuenta de la sesión debe firmar o ya firmó. El backend no marca
  en la respuesta cuál firmante es «yo»: la sesión (`nucleo/sesion.ts`) no
  expone el `cuentaAccesoId` propio, solo correo, rol, tipo de sesión y
  expiración. En vez de inventar un rodeo, la pantalla lista todos los
  firmantes de cada solicitud sin resaltar ninguna fila como propia.

**Servicio nuevo `nucleo/firma.ts`**, espejo de `EnvioAFirmaControlador` y
`EvidenciaDeFirmaControlador`, y el método nuevo `Cuentas.porEmpleado` en
`nucleo/cuentas.ts`.

**Verificado.** Backend: `mvnw compile` de `recuca-seguridad`/`recuca-arranque`
limpio, 11/11 reglas de arquitectura (`ReglasDeArquitecturaTest`), pruebas
unitarias de `recuca-seguridad` en verde. Frontend: `ng build --configuration
development` limpio, con los tres `chunk` nuevos confirmados por nombre.
**Sin probarse en un navegador real ni revisado a mano por Sofía todavía.**
Las pruebas de integración completas (`*ComoAplicacionTest`) no corrieron en
esta tanda: exigen un `.env` con variables (`RECUCA_HIKCONNECT_URL`,
`RECUCA_OPENSIGN_*`) que no está cargado en este entorno — condición
preexistente, no introducida por este cambio.

**Riesgo asumido.** Ninguno sobre lo ya construido: el endpoint nuevo es
aditivo y de solo lectura, reusa un método de puerto que ya existía, y no
cambia ninguna regla de `recuca-firma`.

---

## DEC-187 — Panel «Solicitudes en curso»: la puerta de entrada que M15 no tenía

**Estado:** Aceptada · **Fecha:** 13 de octubre de 2026 · **Trazabilidad:**
DEC-185, DEC-186.

**Contexto.** Al revisar todo de nuevo, Sofía pidió construir el panel que
DEC-186 había dejado señalado como limitación conocida: hasta entonces, la
única forma de llegar a la evidencia de una solicitud era conocer de antemano
su id (el que `EnviarAFirma` muestra justo al enviarla) — no existía ningún
listado para el administrador.

**Decisión — reusar, no ampliar el puerto.**
`SolicitudDeFirmaRepositorio.pendientesDeActualizacion()` ya existía y ya
hacía exactamente lo que un panel de seguimiento necesita: todas las
solicitudes `PENDIENTE_DE_FIRMA`, que es lo mismo que el sondeo programado de
CU-123 revisa cada 5 minutos. Se expuso con el menor cambio posible: un
método nuevo en el caso de uso que ya existía
(`ConsultarEvidenciaDeTrazabilidadDeUnaFirma.enCurso()`) y un endpoint nuevo
(`GET /api/firma/solicitudes`, solo administrador) en
`EvidenciaDeFirmaControlador` — **sin tocar el puerto, el adaptador JDBC ni
ninguna regla de `recuca-firma`**. De paso, `RespuestaSolicitudDeFirma` ganó
el campo `enviadaEn` (aditivo), para poder ordenar y mostrar fecha de envío
en el panel.

**Pantalla nueva `SolicitudesEnCurso`** (`paginas/firma/solicitudes-en-curso/`,
ruta `/firma/solicitudes`, antes de `/firma/solicitudes/:id` para que la ruta
literal gane a la variable): lista cada solicitud pendiente con su documento,
fecha de envío y cuántos firmantes ya firmaron, con enlace a la evidencia de
cada una y un botón para enviar un documento nuevo. La entrada de navegación
del administrador «Enviar a firma» se reemplazó por «Solicitudes de firma»,
que ahora lleva primero al panel — enviar sigue siendo un botón, no una
entrada de menú aparte.

**Deliberadamente solo «en curso», no «todas».** `EvidenciaDeFirmaControlador`
sigue sin un listado general; lo que un panel de seguimiento necesita es la
cola de lo que falta por resolver, no el historial completo. Si más adelante
hace falta ver solicitudes ya firmadas, rechazadas o fallidas sin conocer su
id, eso es un endpoint nuevo, no una ampliación de este.

**Verificado.** Backend: `mvnw compile` de `recuca-arranque` limpio tras el
cambio del controlador, 11/11 reglas de arquitectura. Frontend: `ng build`
limpio, con el `chunk` `solicitudes-en-curso` confirmado. **Sin probarse en
un navegador real ni revisado a mano por Sofía todavía.**

**Sigue sin confirmarse** (ya señalado en DEC-185 y repetido aquí porque sigue
abierto): que el sondeo programado detecte una firma real hecha de punta a
punta orquestada desde estas pantallas.

**Riesgo asumido.** Ninguno: el cambio en `EvidenciaDeFirmaControlador` es
aditivo (un campo nuevo en la respuesta, un endpoint nuevo), y el método nuevo
del caso de uso delega en una consulta que ya existía y ya se ejercitaba desde
el sondeo programado.
