# Decisión DEC-166 (23 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** M05 completo — Novedades y Tiempos.

El número (166) se tomó de `Indice_de_Decisiones`, que registraba 165 decisiones
(incluida DEC-165, registrada en la misma tanda).

---

## DEC-166 — M05 (Novedades y Tiempos) completo: CU-039 a CU-054, backend y frontend, contra el orden de DEC-147

**Estado:** Aceptada · **Fecha:** 23 de septiembre de 2026 · **Trazabilidad:**
RF-AUS-01 a RF-AUS-10, RN-07, RN-08, RN-11, RN-12, RN-14, RN-15, RN-16,
RN-19, DEC-032 (una sola entidad para solicitud y novedad), DEC-033 (calendario
y consolidado son proyecciones, no entidades), DEC-147 (orden del ciclo: M14 →
M05 → M11 → M07).

**Contexto.** Cuarto módulo del bloque, después de M14 (DEC-163), el cierre
de M02/M03 hacia M14 (DEC-164) y el hueco de RN-14 en M03 (DEC-165, misma
tanda). Sofía pidió continuar con «los módulos correspondientes» y revisar
todo con cuidado; el orden de DEC-147 ponía M05 antes de M11 y M07. Catorce
casos de uso (CU-039 a CU-054, sin CU-046 —no existe en la numeración— y sin
CU-050 —ver pieza 6—), backend y frontend completos en la misma tanda.

**Decisión — nueve piezas de diseño.**

**1. Un solo agregado para radicar, registrar, aprobar, rechazar e incapacitar
— `NovedadDeAusentismo`, mismo criterio que DEC-032.** El empleado radica
(CU-039, nace `PENDIENTE`, origen `SOLICITUD_EMPLEADO`) o el administrador
registra directamente (CU-040/CU-044, nace con el estado que el propio caso
de uso decida, origen `ADMINISTRADOR`); ambos caminos construyen el mismo
agregado, con las mismas invariantes de fecha (`ck_novedad_fechas`) y de días
(`ck_novedad_dias`, `ck_novedad_dias_aprobada`) validadas en el dominio, no
solo en la base. `TipoDeNovedad` declara qué subconjunto es radicable por el
empleado (`RADICABLES_POR_EL_EMPLEADO = {VACACIONES, PERMISO}`, RF-AUS-06) y
cuál es incapacidad (`INCAPACIDADES`, los tres tipos con `entidadExpedidora`
obligatoria, RF-AUS-10) — la regla vive en el enum, no repetida en cada caso
de uso que la necesita.

**2. Orden de validación invertido frente al primer intento: construir el
agregado antes de consultar el traslape, no al revés.** `RegistrarNovedadDeAusentismo`
y `RegistrarIncapacidad` primero llaman a `NovedadDeAusentismo.registrarPorElAdministrador(...)`
(dispara la validación de fechas del dominio, lanza `FECHAS_INCOHERENTES`
limpio si `fechaFin < fechaInicio`) y **después** consultan
`NovedadRepositorio.seSolapaConOtra(...)`, que construye un `daterange` en
SQL. En el orden original, un caso de prueba intencionalmente inválido
(fechas invertidas) llegaba a Postgres antes de que el dominio lo rechazara y
volvía como `PSQLException: range lower bound must be less than or equal to
range upper bound` — un 500 en vez del 409 de dominio que FE-02 espera.
Corregido antes de que la suite se diera por buena; documentado en el
javadoc de ambos casos de uso para que no se repita al escribir el próximo
caso de uso con la misma forma.

**3. `codigoEnfermedad` cifrado con la misma clave que los datos de salud de
M02.** `novedades.novedad_ausentismo.codigoEnfermedad` usa
`pgp_sym_encrypt`/`pgp_sym_decrypt` en SQL crudo, igual que
`empleado.habitos_vida_salud`, y toma la misma
`recuca.cifrado.clave-datos-sensibles` — una sola clave para todo dato de
salud del sistema, no una por módulo, porque no hay ningún requisito que pida
aislarlas y una clave por dato sensible multiplicaría la superficie de
rotación sin beneficio de seguridad adicional.

**4. `asistencia.marcacion` se usa de solo lo mínimo que CU-051/052/054
necesitan, sin construir M07.** M07 (Control de Asistencia biométrico) sigue
bloqueado por una dependencia externa (API de Hikvision, DEC-147). El
esquema `asistencia.marcacion` ya existe desde el modelo físico, vacío, con
un comentario que anticipaba a CU-054 como su primer escritor. Se construyó
únicamente el puerto diminuto de lectura (`MarcacionesDelEmpleado`, DEC-066)
y el de escritura manual (`RegistroDeMarcacionManual`, CU-054), sin ningún
sincronizador ni mapeo de identidad — esa es la parte de M07 que sigue
bloqueada y fuera de esta tanda. `PeriodoLaboralVigenteDelEmpleadoAdaptador`
pasó a implementar un tercer puerto (ya implementaba el de M02 y el de M04)
en vez de duplicar la consulta una tercera vez.

**5. Migración V15, "sexta excepción" a la regla de no-DELETE (RN-19,
criterio C6).** `GRANT DELETE ON asistencia.marcacion TO recuca_app` — CU-054
paso 4 reemplaza las marcaciones manuales de un día si se registran de nuevo
(`reemplazarManualesDelDia`), y ese reemplazo necesita borrar las filas
manuales previas del mismo día antes de insertar las nuevas. Sigue la
numeración de excepciones ya establecida (contrasena_anterior,
aviso_vencimiento_emitido, sesion, tipo_documento_formato,
tipo_documento_cargo, hito_anticipacion — "quinta" en DEC-... del modelo
físico), documentada como la sexta.

**6. CU-050 no tiene código propio, a propósito.** DEC-033 ya estableció que
el calendario y el consolidado son proyecciones, no entidades — CU-050
("calcular y mostrar el calendario") se resuelve enteramente calculando
sobre `novedad_ausentismo` y `asistencia.marcacion` en el momento de la
consulta (`ConsultarCalendarioMensualDelEmpleado`, que ya cubre CU-051/052).
No hay tabla de "calendario" que sincronizar ni caso de uso separado que
escribirla; documentado así en el pom.xml del módulo y en el javadoc de la
consulta, para que no se lea como un olvido.

**7. `esCancelablePorRetiro()` solo cancela `PENDIENTE`, no `APROBADA` — una
lectura de RN-14 distinta de la que ya tiene M02/M03.** M02 y M03 cancelan
tanto `PENDIENTE_DE_APROBACION` como `VIGENTE` al retirar (DEC-094); M05
cancela solo `PENDIENTE`. Razón: una novedad `APROBADA` (unas vacaciones ya
concedidas, una incapacidad ya registrada) es un hecho histórico o futuro ya
decidido, no una habilitación pendiente que el empleado todavía necesite
usar — cancelarla borraría información real sobre lo que ocurrió, mientras
que cancelar una `PENDIENTE` sin decidir es equivalente a lo que M02/M03 ya
hacen con sus solicitudes sin resolver. Reacción implementada en
`CancelarNovedadesPendientesPorRetiro` + `ReaccionesDeNovedades`
(`recuca-arranque`), mismo patrón exception-swallowing que
`ReaccionesDeSolicitudes` (M02) y `ReaccionesDocumentales` (M03, DEC-165):
solo el suscriptor de seguridad revierte el retiro completo (DEC-077).

**8. Siete literales nuevos del Anexo H, ampliación documentada como en
DEC-073/DEC-163: `NOVEDAD_RADICADA`, `NOVEDAD_REGISTRADA`,
`NOVEDAD_RECHAZADA`, `NOVEDAD_CANCELADA_POR_RETIRO`,
`SOPORTE_DE_NOVEDAD_CARGADO`, `SALDO_DE_VACACIONES_AJUSTADO`,
`MARCACION_MANUAL_REGISTRADA`.** El Anexo H transcrito no traía un literal
propio para el ciclo de novedades; se siguió el mismo criterio ya usado en
M02 y M14: un bloque nuevo con comentario que cita el precedente, y la lista
transcrita de `AccionAuditableTest` actualizada en el mismo cambio. Aprobar y
registrar comparten `NOVEDAD_REGISTRADA` (es el mismo hecho — «queda una
novedad con estos días» — sea que lo haga directamente el administrador o
que resuelva una solicitud del empleado).

**9. Frontend: nueve pantallas/componentes, no uno por caso de uso.**
`nucleo/ausentismo.ts` (cliente único, espejo de `nucleo/contratos.ts`), un
componente embebido en la ficha (`ausentismo-del-empleado`, CU-045/CU-049,
con CU-043 —adjuntar soporte— como acción inline por fila, mismo criterio
que `ContratosDelEmpleado`), un formulario combinado para CU-040 y CU-044
(`registrar-novedad`: comparten todos los campos salvo `entidadExpedidora`,
que aparece condicional al tipo elegido — separar los dos casos de uso en
dos pantallas casi idénticas no habría añadido claridad), un calendario con
la marcación manual inline (`calendario-de-empleado`, CU-051/052/054 —una
sola acción puntual de tres campos no justifica pantalla propia, mismo
criterio que `AccionesDeCuenta`, DEC-146), una bandeja que combina CU-041
paso 1 con el buscador de CU-042 (`bandeja-solicitudes-de-ausentismo` — CU-042
no tenía un lugar natural propio en el armazón), la resolución de CU-041
(`resolver-solicitud-de-ausentismo`, con los días hábiles/totales que el
administrador completa al aprobar — RF-AUS-02, a diferencia de
`ResolverSolicitud`/`ResolverSolicitudDeCarga`, que solo aprueban o
rechazan sin capturar nada más), CU-047 y CU-048 combinados
(`panel-de-ausentismo` — ambas son lectura pura sobre un rango de fechas),
CU-053 (`consolidado-general`) y CU-039 (`radicar-ausentismo`, bajo
`mi-ficha/`, sin `empleadoId` en la ruta — DEC-089).

**Un hueco frontend honesto, no llenado con un dato inventado:** `mi-ficha.html`
no lista «mis solicitudes de ausentismo», a diferencia del bloque análogo de
documentos (M03). A diferencia de `GET /solicitudes-de-carga/{id}`, que
DEC-118 hizo accesible también al titular, `GET /api/ausentismo/solicitudes/{id}`
quedó exclusivo del administrador (`SolicitudDeAusentismoControlador`,
`@PreAuthorize("hasRole('ADMINISTRADOR')")`) y no hay un `GET` de «mis
solicitudes de ausentismo» propio. La pantalla ofrece solo el punto de
entrada para radicar (CU-039), con un comentario que documenta por qué no
hay listado, en vez de simular uno con datos que el backend no expone.

**`BLOQUES_PENDIENTES` de M02 corregido:** `ConsultarFichaDeEmpleado` ya no
anuncia «novedades (M05)» como módulo pendiente de construir — mismo
criterio que DEC-160/DEC-162 con documentos y contratos.

**Verificado:** 378 pruebas de backend en verde (`./mvnw clean install`, +23
sobre las 355 previas a esta tanda: 22 de `AusentismoComoAplicacionTest` más
1 de la corrección de RN-14 en M03, DEC-165), incluidas ArchUnit (M05
aislado del resto salvo `recuca-compartido`, séptimo módulo de contexto) y
las dos bases de prueba compartidas con su limpieza de las cuatro tablas
nuevas en orden de FK. Frontend: `tsc --noEmit` limpio y `ng build`
(`--configuration development`) genera los nueve chunks nuevos sin errores
de plantilla ni de tipos.

**No verificado todavía:** `ng test` no se corrió en esta tanda (los
componentes nuevos no tienen specs propios, igual que la mayoría de
pantallas de M02/M03/M04 en tandas previas); ninguna pantalla se abrió en un
navegador real — ni por Sofía, ni por Claude contra un backend real.

**Riesgo asumido.** Las nueve pantallas frontend no tienen prueba automática
ni revisión visual: el riesgo se concentra ahí, no en el backend (378/378 con
HTTP real contra Postgres). El listado de «mis solicitudes de ausentismo» que
falta en `mi-ficha` es una limitación de contrato conocida (ver arriba), no
un olvido — se documenta para decidir en una tanda futura si vale la pena
ampliar `GET /solicitudes/{id}` al titular, como ya se hizo en M03.

**Con esto, M05 queda completo (CU-039 a CU-054).** Sigue M11 (Biblioteca
Documental) según el orden de DEC-147; M07 permanece fuera de alcance por su
dependencia externa.
