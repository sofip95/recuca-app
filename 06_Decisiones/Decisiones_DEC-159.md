# Decisión DEC-159 (22 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-022 a CU-025, cierre
del ciclo de solicitudes de carga de M03.

El número (159) se tomó de `Indice_de_Decisiones`, que registraba 158 decisiones.

---

## DEC-159 — CU-022 a CU-025 construidos: el ciclo de solicitudes de carga, espejo del de M02, con tres correcciones propias atrapadas antes de mezclar

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-04, RN-02, RN-05, RN-07, RN-11, RN-14, RN-19, DEC-037 (una sola tabla,
dos agregados), DEC-089 (el empleado sale de la sesión), DEC-158 (precedente
de defecto propio en M03).

**Contexto.** CU-022 (el administrador habilita), CU-024 (el empleado pide) y
CU-025 (el administrador resuelve) son, en M03, exactamente lo que CU-011,
CU-012 y CU-013 son en M02: dos entradas —habilitar u pedir— que desembocan en
una tercera, CU-023 (cargar el documento), espejo de CU-014. El propio texto
de M03 lo señala: «conviene que ambos módulos compartan el mismo mecanismo de
solicitud […] en lugar de construir dos flujos paralelos».

**Decisión — tres piezas de diseño, siguiendo el precedente de M02 punto por punto.**

**1. `SolicitudDeCargaDeDocumento` es un agregado propio, no una reutilización
de `SolicitudDeActualizacion`.** Misma tabla (`empleados.solicitud_habilitacion`,
DEC-037), dos entidades JPA que filtran por `tipo`, dos agregados de dominio
que no se conocen entre sí. `EstadoDeSolicitud` y `OrigenDeSolicitud` se
duplican en `co.recuca.documental.dominio`, con el mismo razonamiento que ya
llevó a duplicar `EstadoDeCatalogo` y `ActorDeLaOperacion` en CU-020/CU-021: la
frontera entre contextos (Arquitectura.md §3) importa más que evitar seis
líneas de enumerado repetidas.

**2. CU-023 hace imposible por construcción el intento de FE-03** («cargar un
tipo distinto al solicitado»), en vez de detectarlo. La petición de carga solo
lleva el identificador de la solicitud y el archivo; el tipo de documento lo
toma el servidor de la propia solicitud. No hay ningún campo en el que un
cliente manipulado pudiera escribir un tipo distinto, así que no hace falta un
flujo de excepción que lo compruebe — mismo principio que DEC-089 aplica al
empleado de la sesión.

**3. `GET /solicitudes-de-carga/{id}` admite al administrador o al propio
titular**, a diferencia de `GET /solicitudes/{id}` en M02 (DEC-118, solo
administrador). Sin ese acceso directo, un empleado no tendría cómo ver el
tipo y la observación de su propia solicitud antes de cargar (CU-023 pasos 1 y
2) sin pasar por una vía de administrador. La consecuencia práctica: **CU-023
no necesita el filtrado en el cliente que DEC-118 exigió para CU-014** (buscar
la solicitud dentro de `propias()`); pide la solicitud directamente por id y
el servidor decide si el actor puede verla.

**Además, `GET /solicitudes-de-carga/propias`** (sin CU numerado propio, pero
necesario): CU-023 paso 1 dice «desde su perfil», y sin M14 todavía es la
única vía por la que un empleado descubre que tiene una solicitud pendiente de
atender. Se hospeda en `CargarDocumentoSolicitado.misSolicitudes()`, mismo
lugar que ocupa `ActualizarDatosPropios.misSolicitudes()` en M02: el caso de
uso más cercano a la perspectiva del empleado aloja la lectura.

**Tres defectos propios, atrapados por `SolicitudesDeCargaComoAplicacionTest`
antes de mezclar (mismo espíritu que DEC-152, DEC-157 y DEC-158: documentar el
error, no solo la corrección).**

1. **`POST /{id}/carga` sin `@ResponseStatus(CREATED)`.** El primer borrador
   del controlador olvidó la anotación; la prueba HTTP esperaba 201 y recibía
   200. Un detalle menor en sí mismo, pero revela por qué probar por HTTP real
   (DEC-133) importa más que probar el caso de uso en aislamiento: un test de
   caso de uso nunca habría visto este código HTTP, porque el caso de uso no
   sabe de códigos HTTP.
2. **Verificación de titularidad ausente en el endpoint de carga.** El primer
   borrador delegaba por completo en el caso de uso, que rechaza con 409
   `SOLICITUD_DE_OTRO_EMPLEADO` (una regla de negocio). Pero «esta solicitud no
   es suya» es un control de acceso, no una regla de negocio, y el criterio ya
   establecido en `consultar()` (403, sin revelar si el identificador existe)
   no se había replicado en `cargarDocumento()`. Se añadió `exigirTitular()`,
   que corre antes de tocar el caso de uso — el 409 del caso de uso queda como
   defensa en profundidad, ya inalcanzable por un cliente legítimo.
3. **El colaborador compartido con CU-021 sobrescribía la clasificación del
   documento al reemplazar, incluso cuando quien cargaba era el empleado.**
   `RegistradorDeCargaDeDocumento` (extraído de CU-021 para compartirse con
   CU-023) llamaba `documento.actualizarClasificacion(...)` sin condición en
   todo reemplazo. Eso es correcto para CU-021 —el administrador acaba de
   diligenciar nombre y vencimiento de nuevo— pero **incorrecto para CU-023**:
   el empleado no diligencia clasificación (paso 3 no la pide), y sobrescribir
   habría borrado un vencimiento que el administrador ya había registrado
   (RF-DOC-03: «el empleado no la registra; quien la establece es el
   administrador»). Se encontró revisando el diseño antes de escribir la
   prueba, no por un test que fallara — el colaborador se corrigió con un
   parámetro `reclasificarSiExiste` explícito (`true` en CU-021, `false` en
   CU-023) antes de que el defecto llegara a ejecutarse.

**Un cuarto hallazgo, de scope y no de código:** dos de las tres pantallas
empleado-facing del frontend (`solicitar-documento-propio`,
`atender-solicitud-de-carga`, y la propia `mi-ficha`) se escribieron primero
llamando a `TiposDeDocumentoAdmin.listar()` —el mismo error que
`MiFicha.resolverCatalogos()` ya documentó y corrigió para los catálogos
paramétricos («`/valores` lleva `@PreAuthorize('ADMINISTRADOR')` y a un
empleado le responde 403»)—. Se añadió `TiposDeDocumentoAdmin.seleccionables()`
(sin restricción de rol, sobre `GET /tipos-documento/seleccionables`, ya
existente en el backend desde CU-021) y se corrigieron las tres llamadas antes
de ejecutar nada en el navegador. El propio comentario de `resolverCatalogos`
avisaba de esta clase exacta de error, y no evitó que volviera a ocurrir en un
módulo distinto: queda anotado para que la próxima pantalla empleado-facing
revise esto desde el principio.

**Consecuencia.** El ciclo de M03 queda construido de punta a punta: dominio
(`SolicitudDeCargaDeDocumento`), puerto (`SolicitudDeCargaRepositorio`), cuatro
casos de uso (`GenerarSolicitudDeCargaDeDocumento`,
`IniciarSolicitudDeCargaDeDocumento`, `ResolverSolicitudDeCarga`,
`CargarDocumentoSolicitado`), persistencia JPA (`SolicitudCargaDocumentoEntidad`,
tabla compartida con M02 filtrada por tipo), controlador
(`SolicitudDeCargaControlador`, `/api/documental/solicitudes-de-carga`), y
cinco pantallas Angular (solicitar para otro, bandeja, resolver, solicitar
propio, atender). Verificado: backend completo en `recuca-arranque` (16
pruebas HTTP nuevas conectadas como `recuca_app`, cubriendo los dos orígenes,
las tres transiciones de estado, el aislamiento entre empleados y la
detección de formato heredada de CU-021/DEC-158); frontend `tsc`, `ng build` y
`ng test` (133/133) limpios.

**No verificado todavía por Sofía**, igual que CU-020 y CU-021: sin credencial
de sesión disponible en esta conversación.

**Riesgo asumido.** Ninguno nuevo: los tres defectos propios se corrigieron
antes de mezclar, no después, y el patrón que los originó —seguir el espejo de
M02 sin releer con cuidado dónde M02 difiere realmente de M03 (titularidad,
clasificación diligenciada)— es el mismo que ya documentó DEC-157 para
`rehidratar()`. Se deja constancia explícita para que quien construya CU-026 a
CU-030 lo tenga presente desde el principio, en vez de volver a descubrirlo.
