# Decisión DEC-164 (23 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre del ciclo de solicitudes de M02 y M03 hacia M14.

El número (164) se tomó de `Indice_de_Decisiones`, que registraba 163 decisiones.

---

## DEC-164 — Conecta el ciclo de solicitudes de M02 y M03 a M14, en vez de dejarlo para cuando se construya M05

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-EMP-04, RF-DOC-04, RF-NOT-03, RN-02, RN-07, RN-09, DEC-163 (M14 completo,
donde este hueco quedó documentado y explícitamente aplazado).

**Contexto.** DEC-163 cerró M14 conectando los tres puertos que ya estaban
«PENDIENTE M14» —M01, M03 CU-030 y M04 CU-037— y dejó fuera, a propósito, el
ciclo de solicitudes de habilitación de M02 (CU-011 a CU-014) y M03 (CU-022 a
CU-025): a diferencia de los otros tres, ese ciclo se construyó antes de que
M14 existiera y no quedó con un puerto a la espera, solo con un comentario en
el javadoc («lo que este caso de uso todavía no hace»). Al preguntársele si
convenía cerrarlo ya o dejarlo para M05, Sofía pidió avanzar con la mejor
opción. Se decidió cerrarlo ahora: la infraestructura pesada (el motor de
notificaciones, la bandeja, la configuración) ya está construida desde
DEC-163, de modo que conectar seis casos de uso existentes es una tanda más
pequeña que abrir un módulo nuevo, y deja M14 genuinamente completo en vez de
completo-con-un-hueco-conocido antes de pasar a M05.

**Decisión — cuatro piezas de diseño.**

**1. Dos puertos nuevos, duplicados por la misma frontera de siempre.**
`NotificadorDeSolicitudes` (M02, `recuca-empleados.aplicacion.puerto`) y
`NotificadorDeSolicitudesDeCarga` (M03, `recuca-documental.aplicacion.puerto`),
con la misma forma: `habilitacionConcedida`, `pendienteDeAprobacion` y
`resuelta`, cada uno recibiendo el agregado de la solicitud y el {@code
ActorDeLaOperacion} propio del módulo. Ninguno importa nada de M14: la regla
de ArchUnit M02/M03 ↔ M14 (DEC-163) sigue intacta porque los puertos solo
declaran tipos de su propio módulo.

**2. Las tres direcciones del evento «solicitud de datos o de documento
generada o resuelta» de la tabla de CU-119.**

   - CU-011 (M02) y CU-022 (M03): el administrador habilita al empleado —la
     solicitud nace vigente—, se notifica al **empleado** (`habilitacionConcedida`).
   - CU-012 (M02) y CU-024 (M03): el empleado pide aprobación —la solicitud
     nace pendiente—, se notifica al **administrador** (`pendienteDeAprobacion`).
   - CU-013 (M02) y CU-025 (M03): se resuelve (aprobada o rechazada), se
     notifica al **empleado** (`resuelta`).

**3. El destinatario se resuelve en el adaptador de `recuca-arranque`, no en
el puerto.** `NotificadorDeSolicitudesPorNotificaciones` y `NotificadorDeSolicitudesDeCargaPorNotificaciones`
llaman a `CuentaAccesoRepositorio.porEmpleado(...)` (para notificar al
empleado) o `.administradorPrincipal()` (para notificar al administrador),
exactamente como los tres adaptadores de DEC-163: M02 y M03 no conocen
`CuentaAccesoId` de un tercero, y `recuca-arranque` sí puede, porque depende
de todo. Sin cuenta (empleado sin cuenta, o sin administrador principal
aprovisionado), el adaptador registra una advertencia y no llama a M14 —mismo
criterio de FE-01 que ya cubre `GenerarNotificacionPorEvento` un nivel más
abajo, aplicado aquí también porque la ausencia de cuenta se detecta antes de
construir el evento—.

**4. Sin literales nuevos del Anexo H.** `NOTIFICACION_GENERADA` y
`NOTIFICACION_FALLIDA` (DEC-163) ya cubren «se generó una notificación» y «no
se pudo»; no hay un paso de auditoría distinto que describir. El actor real
(el administrador o el empleado que disparó el evento) viaja en los campos
de identidad del asiento (`cuenta_acceso_id`, `rol_actor`,
`con_cuenta_respaldo`) aunque `origen_cambio` siga siendo `SISTEMA` —mismo
razonamiento que en DEC-163: la fila de `NOTIFICACION_GENERADA` no es un
cambio de datos que RN-02 tenga que distinguir por origen, es el propio
subproceso de M14 dejando constancia de a quién avisó; a diferencia de los
tres bridges de DEC-163 (donde no había un actor real, solo `SISTEMA`), aquí
sí lo hay, y se conserva en la identidad sin tocar la clasificación.

**Verificado:** 2 pruebas HTTP nuevas sobre las suites existentes —`SolicitudesComoAplicacionTest`
(M02: CU-012 notifica al administrador, CU-013 notifica al empleado) y
`SolicitudesDeCargaComoAplicacionTest` (M03: CU-022 notifica al empleado
habilitado, CU-024 notifica al administrador dos veces, CU-025 notifica al
empleado los dos desenlaces)—, más un defecto de limpieza atrapado y
corregido: `SolicitudesDeM02Test` tenía su propio `DELETE FROM
seguridad.cuenta_acceso` en `@AfterAll`, y con el ciclo notificando ahora
falla contra la misma restricción de clave foránea que DEC-163 ya había
corregido en las dos bases de prueba compartidas; se añadió la limpieza de
`notificaciones.notificacion` antes, en el archivo que quedaba suelto. Suite
completa de backend en verde (355 pruebas, +2 sobre las 353 de DEC-163);
frontend `tsc`, `ng build` y `ng test` (133/133) limpios, con
`SOLICITUD_HABILITACION` incorporado al tipo y a las etiquetas del cliente de
notificaciones.

**No verificado todavía**, mismo alcance que DEC-163: ni por Sofía en su
navegador, ni por Claude en un navegador real contra el backend.

**Riesgo asumido.** Ninguno nuevo. El correo de seguridad sigue sin salir de
verdad (sin infraestructura de correo, DEC-163) y este ciclo no lo usa de
todos modos —RF-NOT-03 no lo pide, solo el canal interno—.

**Con esto, M14 queda completo sin huecos conocidos** entre los módulos ya
construidos. Sigue M05.
