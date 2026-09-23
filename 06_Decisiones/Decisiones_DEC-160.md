# Decisión DEC-160 (22 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-026 a CU-029, cierre
del ciclo de gestión de documentos de M03.

El número (160) se tomó de `Indice_de_Decisiones`, que registraba 159 decisiones.

---

## DEC-160 — CU-026 a CU-029 construidos: retirar, corregir vencimiento, consultar documentos propios y versiones históricas

**Estado:** Aceptada · **Fecha:** 22 de septiembre de 2026 · **Trazabilidad:**
RF-DOC-04, RF-DOC-06, RF-DOC-08, RF-EMP-03, RN-05, RN-07, RN-13, RN-19,
RF-NOT-07, DEC-028 (motor único de vencimientos), DEC-045 (tabla compartida
de avisos), DEC-091 (qué lectura se audita), DEC-159 (precedente de M03).

**Contexto.** Con CU-026 a CU-029 se cierra la parte de M03 que no depende de
un proceso programado: RETIRAR un documento de la vista activa, CORREGIR su
vencimiento sin recargar el archivo, y las dos consultas —el empleado sobre
sus propios documentos vigentes (CU-027), el administrador sobre las
versiones históricas de cualquier documento, incluidos los retirados
(CU-028)—. Queda pendiente solo CU-030 (verificación automática de
vencimientos, el proceso programado), que depende de un mecanismo —«el motor
único de vencimientos»— que este ciclo empieza a construir sin activarlo
todavía.

**El dominio ya estaba listo.** `DocumentoEmpleado.retirarDeVista` y
`corregirVencimiento`, y `EstadoDelDocumento`, se escribieron durante CU-021
previendo este momento (documentado entonces). Esta tanda fue,
predominantemente, construir el puerto, los casos de uso, los controladores y
el frontend alrededor de un dominio que ya sabía hacer lo que se le pedía.

**Decisión — cuatro piezas de diseño.**

**1. `RegistroDeAvisosDeVencimiento`, un puerto nuevo en `recuca-compartido`.**
CU-029 paso 6 exige reiniciar `compartido.aviso_vencimiento_emitido` al
corregir una fecha, para que el proceso programado (CU-030, no construido
todavía) no dé por cubierto un hito calculado sobre un valor que ya no es
cierto. La tabla existe desde M02 (V3), pensada para cuatro contextos
(DEC-045); el puerto vive en `recuca-compartido`, mismo lugar que
`AlmacenDeArchivos`, con un único método (`reiniciarPara`) porque es lo único
que un caso de uso construido hasta ahora necesita — no hay lectura porque
nada la usa todavía. Implementado con JDBC directo
(`RegistroDeAvisosDeVencimientoJdbc`), mismo motivo que `AuditorJdbc`: no hay
entidad que gestionar, solo un `DELETE`.

**2. Dos controladores, no uno.** `DocumentoEmpleadoControlador` (ya existía,
CU-021) se queda con lo que cuelga de un empleado: cargar y listar. Un
controlador nuevo, `DocumentoControlador` sobre `/api/documental/documentos`,
agrupa lo que le pasa a un documento ya identificado por su propio id:
retirar, corregir vencimiento, consultar versiones y descargar — mismo
criterio que separó `SolicitudDeCargaControlador` de
`DocumentoEmpleadoControlador` en DEC-159. Incluye además
`GET /documentos/{id}` (sin CU propio): sin él, las pantallas de CU-028 y
CU-029 no tendrían cómo prefigurar el formulario si se llega a ellas por
URL directa en vez de navegando desde la ficha.

**3. CU-027 resuelve toda su visibilidad dentro del caso de uso, a
diferencia del patrón de titularidad de DEC-159.** `ConsultarDocumentosPropios
.descargar` comprueba junta —documento del empleado, `estaVigente()`, mismo
periodo laboral vigente (RN-13)— y responde 404 sin distinguir el motivo, en
vez de resolver la identidad en el controlador y delegar el resto al caso de
uso. Dos razones, no una preferencia: primero, `recuca-documental` no
depende de Spring en absoluto (ni `recuca-empleados` ni `recuca-seguridad`,
Arquitectura.md §3), así que no hay forma barata de lanzar
`AccessDeniedException` desde el controlador sin cargar el documento primero
— y cargarlo ya cuesta la misma consulta que resolver la visibilidad
completa. Segundo, y a diferencia de CU-023, este endpoint no lo comparten
dos roles con reglas distintas (`consultar()` de solicitudes sí: admin ve
cualquiera, empleado solo la suya); `/documentos/{id}/descargar` solo lo
llama el empleado sobre su propia sesión, así que no hay una bifurcación de
rol que forzara a resolver la identidad en el borde.

**4. `OrigenDelCambio` viaja `null` en la auditoría de CU-027.** El enum solo
tiene tres valores —`ADMINISTRADOR`, `EMPLEADO_BAJO_SOLICITUD`, `SISTEMA`— y
ninguno describe «el empleado consultando lo suyo, sin que medie una
solicitud»: no es un cambio del administrador, no es una escritura que una
solicitud aprobada habilitó (RN-02, que es lo que `EMPLEADO_BAJO_SOLICITUD`
distingue), y no es el sistema. Se deja `null` en vez de forzar uno de los
tres — `rol_actor`, columna separada del mismo asiento, ya deja constancia de
quién fue.

**Consecuencia adicional, fuera del código de M03.** `ConsultarFichaDeEmpleado`
(M02) todavía listaba `"documentos (M03)"` en `BLOQUES_PENDIENTES` —el aviso
de «módulo no construido» que CU-009 paso 3 le muestra al administrador—. Con
CU-021 y CU-026 a CU-029 construidos, dejarlo habría hecho que la ficha
mostrara a la vez la sección real de documentos y un marcador de «pendiente»
que ya no era cierto. Se retiró de la lista. No es un defecto de esta tanda —
nadie escribió mal nada— sino una consecuencia de que M03 avanzó y M02 no se
había enterado; se documenta porque el patrón («¿algún otro módulo sigue
anunciando como pendiente lo que este ciclo acaba de construir?») vale la
pena repetir al cerrar cualquier bloque de casos de uso.

**Verificado:** 21 pruebas HTTP nuevas conectadas como `recuca_app`
(`RetiroConsultaYCorreccionDeDocumentosComoAplicacionTest`), cubriendo las
cuatro rutas de administrador, las dos de empleado, el 404 sin distinguir
motivo de FE-01, y el reinicio real de `aviso_vencimiento_emitido` contra la
base; suite completa de backend en verde (295 pruebas); frontend `tsc`,
`ng build` y `ng test` (133/133) limpios. Frontend: tarjeta «Documentos» en
la ficha del administrador (retirar con motivo, enlaces a corregir
vencimiento y ver versiones), sección «Mis documentos» en `mi-ficha`
(CU-027), dos pantallas nuevas (`corregir-vencimiento-documento`,
`versiones-de-documento`).

**No verificado todavía por Sofía**, igual que el resto de M03: sin
credencial de sesión disponible en esta conversación.

**Riesgo asumido.** Ninguno nuevo. `RegistroDeAvisosDeVencimiento` se
construyó sin que CU-030 exista todavía: la tabla que reinicia está vacía en
la práctica hasta que ese proceso empiece a escribir en ella, así que el
riesgo es nulo hoy y el puerto queda listo para cuando CU-030 se construya.
