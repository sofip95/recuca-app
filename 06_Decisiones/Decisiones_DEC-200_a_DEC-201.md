# Decisiones DEC-200 a DEC-201 (13 nov 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** cierre de M04 después de
la prueba en vivo de M15 (DEC-199), pedido por Sofía.

Los números se tomaron de `Indice_de_Decisiones`, que registraba 199
decisiones.

---

## DEC-200 — El contrato y el documento de la ficha muestran en qué va su firma (13 nov)

**Contexto.** En la prueba en vivo de DEC-199 se rechazaron en OpenSign un
contrato (solicitud #16) y un documento del catálogo (solicitud #17). M15
registró los dos rechazos, pero fuera de M15 no se veía nada:

- el contrato #3 seguía igual, y la columna `contratos.contrato.pendiente_de_firma`,
  prevista desde V5 para esto, nunca había cambiado de `false`;
- el documento #4 seguía `VIGENTE` en la ficha del empleado, sin ninguna
  marca de que su firma se había rechazado.

La causa era la misma en los dos casos: `SolicitudDeFirmaResuelta` se
publicaba desde M15, pero nadie lo escuchaba. Su propio Javadoc lo decía: el
suscriptor dependía de CU-035, aplazado por DEC-097.

Se le propusieron a Sofía tres caminos para el documento rechazado: marcarlo en
la ficha, retirarlo de la vista o dejarlo como estaba. Eligió **marcarlo**, y
además pidió terminar M04 (DEC-201).

**Decisión.**

1. El contrato y el documento de la ficha guardan su propio reflejo de la
   firma: `estado_firma` (`PENDIENTE`, `FIRMADO`, `RECHAZADO` o `CANCELADA`;
   nulo si nunca se envió) y `motivo_rechazo_firma`. Migración V26. En el
   contrato, `pendiente_de_firma` queda atada a `estado_firma = PENDIENTE` por
   un CHECK.
2. No se deriva de `firma.solicitud_firma` en cada consulta, por la misma
   razón que ya daba V5: firma depende de contratos y documental, no al revés
   (Arquitectura.md §3). El vocabulario común es `EstadoDeFirma`, en el núcleo
   compartido.
3. M15 publica un evento nuevo, `SolicitudDeFirmaEnviada`, cuando el proveedor
   recibe el documento; uno que falla (`FALLIDA`) no lo publica.
   `SolicitudDeFirmaResuelta` gana `motivoRechazo`.
4. `ReaccionesAlEstadoDeFirma` (`recuca-arranque`) escucha los dos eventos y,
   según `documentoTipo`, llama a `RegistrarEstadoDeFirmaDelContrato` (M04) o a
   `RegistrarEstadoDeFirmaDelDocumento` (M03). `AD_HOC` se ignora: no tiene
   dónde reflejarse.
5. **Un rechazo no retira nada.** El contrato sigue vigente y el documento
   sigue en la ficha. Los dos quedan marcados con «Firma rechazada» y el
   motivo; reemplazar, retirar o reenviar sigue siendo decisión del
   administrador.
6. Cargar una versión nueva de un documento borra su estado de firma, porque
   se refería al archivo anterior. Renovar un contrato no hereda el estado: el
   contrato nuevo no se ha enviado a firma.
7. La ficha (tarjetas de documentos y de contratos) muestra la marca y, si hubo
   rechazo, el motivo.

**Por qué el suscriptor captura sus fallos.** Corre sincrónico, dentro de la
transacción de M15. Si lanzara una excepción al enviar, se perdería la
solicitud que el proveedor ya recibió. Si lanzara al sondear, el mismo fallo se
repetiría en cada vuelta y la firma no se registraría nunca. Un reflejo
desactualizado se puede corregir; la firma y su evidencia, no. Por eso registra
el fallo en el log y deja seguir a M15.

Hay un límite: capturar la excepción en Java no deshace un error de la base.
Si una sentencia SQL del suscriptor fallara, PostgreSQL abortaría la
transacción entera y M15 tampoco guardaría. El suscriptor está escrito para no
llegar a eso: un documento inexistente se comprueba antes de escribir, sin
error de SQL. Se acepta el mismo riesgo que ya tienen los suscriptores de
`EmpleadoRetirado`.

**Auditoría.** M15 ya audita el envío y el resultado (`SOLICITUD_FIRMA_ENVIADA`,
`_COMPLETADA`, `_RECHAZADA`) con la referencia al documento, así que el reflejo
del resultado no se audita aparte. El envío de un contrato sí deja
`CONTRATO_ENVIADO_A_FIRMA`: es el literal del Anexo H para CU-035 paso 5, y se
activó junto con DEC-202.

**Datos existentes.** V26 rellena el reflejo con la última solicitud no
fallida de cada contrato y documento. Se probó contra la base real dentro de
una transacción que se revirtió. Resultado:

- contrato #3 y documento #4 quedan `RECHAZADO`, con los motivos de las
  pruebas #16 y #17;
- contratos #1 y #2 quedan `PENDIENTE`, porque las solicitudes #1 y #2 (9 oct)
  siguen sin firmar.

**Verificado.** Ocho pruebas nuevas por HTTP, conectadas como `recuca_app`:

- `ContratosComoAplicacionTest`, 24 a 27: el contrato nuevo no tiene estado;
  pendiente con `pendiente_de_firma`; rechazado sigue vigente y conserva el
  motivo; firmado; la renovación no hereda el estado.
- `CargarDocumentoDeEmpleadoComoAplicacionTest`, 10 a 13: pendiente; rechazado
  sigue vigente; una versión nueva borra el estado; firmado; cancelado; un id
  inexistente no rompe la firma.

También pasan la suite completa del backend y el build y las pruebas del
frontend.

**Verificado en vivo (13 nov).** El backend reiniciado aplicó V26 a las
11:56. La ficha de «prueba contrato» (#47) mostró «Firma rechazada» con su
motivo en el contrato #3 y en el documento de Inducción, ambos vigentes. Al
enviar el contrato #3 de nuevo (solicitud #18) pasó a «Firma pendiente» y
perdió el motivo anterior, con su auditoría CONTRATO_ENVIADO_A_FIRMA; al
firmarla Sofía, el sondeo lo dejó FIRMADO. El detalle está en DEC-202, que
usó ese mismo recorrido.

---

## DEC-201 — Se reabre la parte de M04 aplazada: CU-034 y CU-036 (13 nov)

**Contexto.** DEC-097 (26 ago) dejó fuera de este ciclo CU-034 (generar el
contrato desde una plantilla), CU-035 (enviarlo a firma) y CU-036
(administrar las plantillas), porque dependían de la firma digital. DEC-147
(21 sep) mantuvo ese recorte por decisión de Sofía. DEC-189 (oct) confirmó que
adjuntar el archivo del contrato no los reabría.

Desde entonces cambió lo que justificaba el aplazamiento: M15 está construido
(DEC-185) y verificado en vivo (DEC-199). Al preguntar por qué M04 no estaba
terminado, a Sofía se le explicó el recorte y se le ofrecieron tres alcances.
Eligió **«firma y plantillas»**.

**Decisión.**

- **CU-035** queda cubierto: el envío del contrato a firma ya existía en M15
  (modo «Contrato» de CU-122), y DEC-200 añade su reflejo en el contrato.
- **CU-034 y CU-036 se construyen en este ciclo.** Antes de construir, se le
  presenta a Sofía la propuesta de diseño para que la apruebe. Es la parte
  grande: plantillas con campos variables, versiones y generación del
  documento.

**Qué sustituye.** Sustituye parcialmente a DEC-097 y a DEC-147, solo en lo que
toca a CU-034, CU-035 y CU-036 de M04. El resto del recorte sigue igual: M08,
M09, M10, M12 y el resto de M13 siguen aplazados. DEC-147 pedía exactamente
esto, que reabrir algo aplazado necesitara «una decisión nueva». Esta es esa
decisión.

**Riesgo asumido.** Más trabajo antes del cierre de la práctica (10 ene 2027,
DEC-097), con una sola desarrolladora.
