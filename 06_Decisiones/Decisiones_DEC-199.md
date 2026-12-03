# Decisión DEC-199 (12 nov 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** prueba en vivo de M15
(firma digital) con los dos empleados de prueba, pedida por Sofía.

El número se tomó de `Indice_de_Decisiones`, que registraba 198 decisiones.

---

## DEC-199 — CU-123 detecta el rechazo por el documento, no por la auditoría (12 nov)

**Contexto.** Sofía pidió probar en vivo la firma digital con los empleados de
prueba (#3 «Prueba QA Empleado De Prueba» y #47 «prueba contrato»). Se hicieron
dos envíos «Otro» desde la pantalla de Recuca, contra la pila local de
OpenSign, y se firmó o rechazó desde los enlaces que llegaron a MailHog.

| Solicitud | Qué se probó | Resultado |
|---|---|---|
| #12 | Dos firmantes, orden secuencial; la segunda intenta firmar primero | OpenSign lo impide («Strict signing order is enabled»). Después firman en orden; el sondeo marca la solicitud `FIRMADO` en el siguiente ciclo, con hora e identidad de cada firma |
| #13 | Un firmante rechaza con motivo | OpenSign registra el rechazo, pero **Recuca la dejó en `PENDIENTE_DE_FIRMA` indefinidamente** |

**El defecto.** `ProveedorDeFirmaDigitalOpenSign.consultarEstado` buscaba el
rechazo como una entrada `Declined`/`Rejected` en el `AuditTrail` del
documento. El propio código advertía que eso no se había verificado contra un
rechazo real. Un rechazo real no deja esa entrada: el `AuditTrail` solo dice
`Viewed`, y el rechazo queda en el documento con `IsDeclined = true`,
`DeclineReason` (el motivo escrito) y `DeclineBy`, que apunta al `_User` del
firmante y no a su contacto. CU-123 nunca habría detectado un rechazo.

**Decisión.** Si el documento trae `IsDeclined = true` y la auditoría no dio
ningún rechazo, el adaptador busca entre los `Signers` el contacto cuyo
`UserId` es `DeclineBy`. Con su correo arma la evidencia de rechazo (motivo =
`DeclineReason`, fecha = `updatedAt`). El `_User` no se puede leer con la
sesión de Recuca (responde 404), por eso se pasa por los contactos. Si
`DeclineBy` no corresponde a ningún firmante, por ejemplo porque fue Recuca
quien anuló el documento al retirar al empleado (RN-14), no se inventa un
rechazo. La lectura por auditoría se conserva por si otra versión de OpenSign
sí la escribe.

**Corrección de documentación.** DEC-190 decía que en orden secuencial «cada
uno recibe la invitación cuando firma el anterior». La prueba mostró otra
cosa: Recuca envía la invitación a todos al crear la solicitud, OpenSign
reenvía la del siguiente cuando firma el anterior, y lo que garantiza el orden
es `SendInOrderStrict`, que impide finalizar fuera de turno. Se corrigió en
DEC-190, en `Decisiones.md` y en el anexo del caso de uso M15.

**Verificado.**

- La solicitud #12 de punta a punta en vivo.
- El bloqueo de orden.
- La forma real de un rechazo en OpenSign, leída del documento de la #13.
- Que la correspondencia `DeclineBy` → `Signers` → `UserId` → correo da el
  firmante correcto.
- El arreglo compila y pasan ArchUnit y las pruebas de dominio de `recuca-firma`.

**Rechazo verificado en vivo (12 nov, tras reiniciar el backend).** En el
primer ciclo del sondeo con el arreglo, la #13 pasó a `RECHAZADO` con el
motivo escrito en OpenSign. El rechazo guarda el motivo y no una evidencia de
firma, tal como está diseñado (`Firmante.registrarRechazo`).

**Arreglado también el mismo día, a pedido de Sofía.** La prueba dejó ver tres
detalles más, y los tres se corrigieron:

1. **Huella del documento firmado.** `evidencia_huella_documento` quedaba
   siempre vacía: el caso de uso pasaba `null` y el puerto no tenía de dónde
   sacarla. `EvidenciaExterna` gana `huellaDocumento`. Al registrar una firma,
   el adaptador descarga el `SignedUrl` del documento en esa misma vuelta del
   sondeo y guarda su SHA-256. Ese enlace trae un token que OpenSign regenera
   en cada consulta y que vence en minutos; los `SignedUrl` de cada entrada de
   auditoría ya están vencidos (400). Por eso la huella es la del documento
   **tal como el proveedor lo entrega cuando Recuca registra la firma**. Si la
   descarga falla, la firma se registra igual, sin huella. La API de CU-124
   (`huellaDocumento`) y la pantalla de evidencia la muestran (16 caracteres y
   la huella completa al pasar el cursor). La #12 se queda sin huella: la
   evidencia es inmutable (INV-FIR-11).
2. **Búsqueda por nombre completo.** `ConsultaDeEmpleadosJdbc` solo comparaba
   contra «apellidos nombres», así que «prueba contrato» (nombres apellidos) no
   aparecía. Esto afectaba también al listado de empleados (CU-016), que usa la
   misma consulta. Ahora compara en los dos órdenes. Prueba nueva en
   `ConsultasDeM02Test`.
3. **Pantalla de envío.** Con orden secuencial solo nombraba al primer
   firmante. Ahora lista el orden completo y explica cómo funciona de verdad:
   todos reciben la invitación, y nadie puede firmar antes que el anterior.

**Los tres arreglos, verificados en vivo (13 nov, tras reiniciar el backend).**

- La búsqueda «prueba contrato» encuentra al empleado #47, tanto en el listado
  de empleados como al elegir firmantes.
- Con los dos empleados de prueba y orden secuencial, la pantalla de envío
  dice «1. Prueba QA Empleado De Prueba, 2. prueba contrato».
- Se envió la solicitud #15 y firmaron los dos en orden. El sondeo la marcó
  `FIRMADO` y guardó una huella por firmante. La segunda huella coincide con
  la del PDF final que entrega OpenSign. La primera es distinta porque esa
  firma se registró un ciclo antes, cuando el PDF solo tenía la primera firma:
  cada huella es del documento tal como estaba al registrarse esa firma. La
  pantalla de evidencia muestra las dos.

**OpenSign no vuelve solo tras reiniciar Docker.** El primer intento de envío
(#14) falló porque los contenedores `opensign-test-*` estaban detenidos: Docker
se había reiniciado y no tenían política de reinicio (`recuca-postgres` sí la
tiene). Recuca hizo lo previsto: dejó la #14 en `FALLIDA` con la causa y mostró
el aviso de proveedor caído. Se arrancaron los contenedores existentes, sin
tocar datos, y la #15 salió bien. La receta (`puesta_en_marcha/opensign/
docker-compose.yml`) ahora declara `restart: unless-stopped` en los cinco
servicios, y a los contenedores actuales se les aplicó con `docker update`.

**Rechazo de un contrato, verificado en vivo (13 nov).** Los rechazos
anteriores se habían probado con documentos «Otro». La solicitud #16 envió el
contrato #3 del empleado #47 y el firmante lo rechazó en OpenSign con motivo.
En el siguiente ciclo del sondeo la #16 pasó a `RECHAZADO`, y la pantalla de
evidencia muestra «Contrato · documento #3» y el motivo. El contrato no cambió:
sigue `VIGENTE` y `pendiente_de_firma = false`, porque el evento
`SolicitudDeFirmaResuelta` todavía no tiene suscriptor (M04, DEC-097). Como
está diseñado, el rechazo guarda solo el motivo: sin identidad, fecha ni
huella.

**Rechazo de un documento del catálogo, verificado en vivo (13 nov).** La
solicitud #17 envió un documento «Inducción» del empleado #47. Antes de enviar
a firma, Recuca lo guardó en su ficha como documento #4 (CU-021). El firmante lo
rechazó en OpenSign con motivo; en el siguiente ciclo la #17 pasó a
`RECHAZADO`, y la evidencia muestra «Documento de empleado · documento #4» y el
motivo.

**Hallazgo, sin decidir.** El documento #4 sigue `VIGENTE` en la ficha después
del rechazo, igual que el contrato en la #16: nadie escucha
`SolicitudDeFirmaResuelta`. En un contrato no se nota, porque M04 todavía no
muestra estado de firma. En la ficha, en cambio, un documento rechazado aparece
como vigente, sin ninguna marca de que la firma se rechazó. Queda pendiente que
Sofía decida qué hacer.
