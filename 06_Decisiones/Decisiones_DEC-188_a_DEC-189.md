# Decisiones DEC-188 a DEC-189 (14 oct 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** el documento que se envía a
firma, o que respalda un contrato, queda guardado de verdad en el sistema — no
solo enviado a un tercero (M15) ni solo registrado de nombre (M04).

Los números (188 a 189) se tomaron de `Indice_de_Decisiones`, que registraba 187
decisiones.

---

## Contexto común a las dos

Hasta ahora, M15 enviaba los bytes del documento a OpenSign y no guardaba
ninguna copia propia: si el proveedor se caía o se reinstalaba, el documento
que alguien había firmado no quedaba en ningún lado de Recuca. Y M04
(contratos) solo registraba de qué tipo era un contrato y sus fechas — nunca el
archivo real. Sofía pidió cerrar las dos cosas, en sesiones distintas:

1. **M15** (sesión anterior a esta): que el documento enviado a firma quedara
   guardado, y que antes de enviarlo el sistema preguntara bien de qué tipo es
   (DEC-188).
2. **M04** (esta sesión): que el propio módulo de contratos tuviera dónde subir
   el documento real del contrato, no solo registrar su tipo — con la
   instrucción explícita de no asumir nada y preguntar cualquier duda antes de
   tocar código (DEC-189).

---

## DEC-188 — M15 guarda copia propia del documento y resuelve su tipo por tres vías

**Estado:** Aceptada · **Fecha:** construida en la sesión previa a esta,
registrada el 14 de octubre de 2026 · **Trazabilidad:** RF-FIR-01, RF-CON-04,
DEC-155 (patrón `AlmacenDeArchivos`/`ArchivoAlmacenado`), DEC-185 (backend base
de M15), DEC-097 (CU-034/035/036 siguen fuera de alcance).

**Decisión.** Migración V17 (aditiva, nula en solicitudes anteriores): seis
columnas nuevas en `firma.solicitud_firma` — `nombre_documento` y el quinteto
`archivo_*`. `EnviarDocumentoAFirma` ahora guarda el archivo con
`AlmacenDeArchivos.guardar("firma", …)` **antes** de llamar al proveedor (para
no perderlo si el envío falla, CU-122 FE-03) y lo pasa tanto a la solicitud
`ENVIADA` como a la `FALLIDA`.

`EnvioAFirmaControlador` resuelve `documentoTipo`/`documentoId` por tres vías
mutuamente excluyentes, sin que M15 dependa de `documental` ni de `contratos`
para obtener los bytes (Arquitectura.md §3 — el orquestador es
`recuca-arranque`, el único punto permitido de depender de ambos a la vez):

- **Catálogo** (`tipoDocumentoId` + `empleadoId`): el archivo se guarda primero
  como un documento real del empleado vía `CargarDocumentoDeEmpleado` (CU-021);
  por eso aparece después en «Documentos» de su ficha. `documentoTipo` queda en
  `DOCUMENTO_EMPLEADO`.
- **Contrato** (`documentoTipo=CONTRATO` + `documentoId`): el id debe ser un
  contrato real ya existente del empleado.
- **Otro:** `AD_HOC`, sin tipo de catálogo ni contrato — el punto de entrada
  manual que sostiene DEC-097 mientras CU-034/035/036 no existan.

**Hallazgo colateral, corregido en el mismo acto.** Investigando un 500 real en
vivo (el stack de Docker de OpenSign se había caído, nada que ver con el
código), se encontró que `ProveedorDeFirmaDigital.FalloDelProveedor` no tenía
`@ExceptionHandler` propio: caía en el genérico y devolvía un 500 opaco
("Error interno") en vez de un mensaje útil. Se agregó un manejador dedicado
en `ManejadorDeErrores` → 502, código `PROVEEDOR_DE_FIRMA_NO_DISPONIBLE`, sin
exponer la URL interna del proveedor en el mensaje.

**Verificado.** Compilación completa, ArchUnit, pruebas unitarias de
`recuca-firma`/`recuca-documental`/`recuca-seguridad`, `ng build` del frontend
— todo limpio, en la sesión previa a esta.

**Riesgo asumido.** Sin revisión manual de Sofía en un navegador todavía; no se
ha confirmado en vivo que el sondeo programado detecte una firma real disparada
desde la pantalla de tres modos.

---

## DEC-189 — M04 gana el documento real del contrato

**Estado:** Aceptada · **Fecha:** 14 de octubre de 2026 · **Trazabilidad:**
RF-CON-01, RF-CON-02, RN-03, DEC-155 (mismo patrón de archivo), DEC-162 (M04
simplificado), DEC-097 (CU-034/035/036 siguen fuera de alcance), DEC-188
(mismo patrón aplicado primero en M15).

**Punto de partida.** Sofía pidió: «el documento necesito que quede en el
sistema […] no asumas nada, pregúntame cualquier duda». Antes de tocar código
se resolvieron tres puntos genuinamente ambiguos, con preguntas explícitas:

1. **Periodo laboral.** Su mensaje decía que, al generar un contrato nuevo
   sobre alguien que ya tiene uno, «se abre un nuevo periodo laboral» — pero
   CU-032 (renovar) nunca abre un periodo laboral nuevo, se queda en el mismo
   (el periodo laboral es el vínculo laboral completo del empleado, M02, no
   algo por contrato). **Confirmado:** describía la renovación ya existente,
   sin cambiar el modelo de M02.
2. **Alcance.** **Confirmado:** solo adjuntar el archivo ya redactado, sin
   reabrir CU-034/036 (generación desde plantilla, administrar plantillas).
3. **Vínculo con M15.** La pantalla «Enviar a firma» (modo Contrato) ya existía
   y pedía subir el archivo de nuevo, porque M04 no guardaba ninguno.
   **Confirmado:** cuando el contrato elegido ya tiene archivo propio, se
   pregunta en pantalla si usarlo o subir uno distinto — sin automatizarlo.

**Decisión.** Migración V18 (aditiva, nula en contratos anteriores): el mismo
quinteto `archivo_*` en `contratos.contrato` — **no** en
`contratos.documento_contrato`, que exige `version_plantilla_id NOT NULL` y
sigue atada a la generación desde plantilla (CU-034/036, fuera de alcance);
tocar esa tabla habría significado reabrir parte de esas historias de usuario
sin que Sofía lo pidiera.

`RegistrarContrato` (CU-031) y `RenovarContrato` (CU-032) aceptan ahora un
archivo opcional: si llega, se guarda con `AlmacenDeArchivos` antes de
persistir el contrato, igual que en M15. `Contrato.renovarComoNuevo` solo
asigna el archivo nuevo al contrato renovado — el anterior conserva el suyo
sin cambios. `ContratoControlador.registrar`/`renovar` pasan de JSON
(`@RequestBody`) a multipart (`@RequestParam`, archivo opcional), mismo
patrón que `EnvioAFirmaControlador`. Nuevo endpoint de solo lectura,
`GET /api/contratos/{id}/descargar` (404 si el contrato no tiene archivo
propio), y un método nuevo en el caso de uso de solo lectura ya existente
(`ConsultarHistorialDeContratos.porId`) para que el controlador no dependa
directamente del repositorio.

En el frontend: «Registrar contrato» y «Renovar contrato» ganan un campo de
archivo opcional; la tarjeta «Contratos» de la ficha ofrece «Descargar
documento» cuando aplica; y «Enviar a firma» (modo Contrato), al elegir un
contrato con archivo propio, pregunta explícitamente si usarlo (lo descarga y
lo reenvía como si el administrador lo hubiera subido de nuevo, sin tocar
ningún caso de uso ni puerto de M15) o subir uno distinto.

**Verificado.** Compilación completa (`recuca-compartido`, `recuca-contratos`,
`recuca-arranque`, con pruebas), 11/11 reglas de ArchUnit, `ng build` del
frontend — todo limpio. `ContratosComoAplicacionTest` ganó dos pruebas nuevas
(subir el documento real al registrar y descargarlo; un contrato sin archivo
no se descarga, 404) y las tres existentes que usaban `@RequestBody` se
migraron a multipart.

**Riesgo asumido.** La prueba de integración por HTTP
(`ContratosComoAplicacionTest`, Testcontainers) no se pudo ejecutar en esta
sesión: Docker Desktop no estaba activo en esta máquina, y no se arrancó sin
que Sofía lo pidiera. Tampoco hay revisión manual en navegador todavía. La
migración V18 y todo el código de esta tanda **no están desplegados**: falta
que Sofía reinicie el backend (instrucción vigente desde el incidente de
memoria de una sesión anterior: no reiniciarlo sin que lo pida).
