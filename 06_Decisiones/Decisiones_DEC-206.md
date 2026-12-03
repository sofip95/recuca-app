# Decisión DEC-206 (26 y 27 nov 2026)

M15 · Recuca guarda su propia copia del PDF ya firmado. Hasta ahora solo
existía dentro de OpenSign.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-205.

---

## DEC-206 — Recuca guarda la copia firmada y, si el documento es del catálogo, la deja en la ficha

**Contexto.** En la prueba en vivo del 26 de noviembre (DEC-205, solicitud
#19), Sofía firmó el documento, lo descargó desde la evidencia de la firma y
le llegó **sin firma**. La revisión del código lo explicó:

- DEC-188 (V17) guardó en Recuca la copia de lo que se **envió** a firma. Eso
  es lo que entregaba «Descargar documento».
- El PDF **firmado** vivía solo en el almacenamiento de OpenSign. El sondeo
  (CU-123) lo descargaba un momento para calcular su huella SHA-256
  (DEC-199), la guardaba como evidencia y descartaba el archivo.
- El enlace al firmado que queda en la evidencia trae un token que vence a
  los pocos minutos. Si OpenSign se reinstala o pierde su volumen, el
  documento firmado se pierde.

### Lo que decidió Sofía (26 nov)

1. **Guardar el firmado.** El sondeo descarga el PDF firmado y lo guarda en
   el almacén de Recuca. «Descargar» entrega el firmado, y el original sigue
   disponible. Las solicitudes ya firmadas se recuperan desde OpenSign.
2. **En la ficha, como versión nueva.** Si el documento firmado es del
   catálogo, la copia firmada queda como versión nueva del documento en la
   ficha del empleado. La original queda en el historial de versiones.

### La decisión

1. **V29.** `firma.solicitud_firma` gana el quinteto `archivo_firmado_*`
   (ruta, nombre, formato, tamaño y huella), nulo hasta que se guarda. Los
   CHECK exigen las cinco columnas juntas, solo con estado `FIRMADO`, y
   formato `PDF`. `documental.version_documento.origen` acepta el valor nuevo
   `FIRMA_DIGITAL`.
2. **Dominio.** `SolicitudDeFirma.adjuntarCopiaFirmada` solo procede sobre
   una solicitud firmada y una sola vez. El puerto `ProveedorDeFirmaDigital`
   gana `descargarDocumentoFirmado(referencia)`. OpenSign vuelve a pedir el
   documento para obtener un `SignedUrl` vigente, porque el de la consulta de
   estado puede haber vencido.
3. **Sondeo (CU-123).** Después del barrido de pendientes, cada solicitud
   `FIRMADO` sin copia (`firmadasSinCopiaFirmada`) descarga el PDF firmado y
   lo guarda en la carpeta `firma` con el nombre del original más
   `-firmado.pdf`. Es un paso aparte de la transición a firmado: si la
   descarga falla, la firma ya quedó registrada y la copia se reintenta en la
   vuelta siguiente. El registro del sondeo dice cuántas copias guardó y
   cuántas siguen pendientes. El mismo paso recupera las firmadas antes de
   DEC-206.
4. **Evento `CopiaFirmadaGuardada`** (en `recuca-compartido`). Lo escucha
   `ReaccionesAlEstadoDeFirma`. Si el documento es `DOCUMENTO_EMPLEADO`,
   `RegistrarEstadoDeFirmaDelDocumento.alGuardarseCopiaFirmada` agrega la
   versión siguiente:
   - Origen `FIRMA_DIGITAL`, sin `cargadoPor`.
   - **No borra la marca de firmado.** Una carga normal (CU-021 FA-01) sí la
     borra (DEC-200); por eso no pasa por `actualizarClasificacion`.
   - Solo si la versión vigente sigue siendo el archivo que se envió a firma
     (misma huella). Si alguien cargó otro mientras la firma estaba en curso,
     no se apila el firmado encima: queda en la solicitud de firma y se
     registra un aviso en el log. Si la versión vigente ya es la copia, no
     hace nada.
   - Los contratos y los documentos «Otro» no cambian en otro módulo: su
     copia firmada se descarga desde la solicitud de firma.
5. **Descarga.** `GET /api/firma/solicitudes/{id}/descargar` admite
   `?copia=firmada` u `?copia=original`. Sin parámetro, entrega la firmada si
   existe y, si no, la original. La respuesta de la solicitud gana
   `tieneArchivoFirmado`.
6. **Pantallas.**
   - **Evidencia de la firma:** «Descargar firmado» y «Descargar original (sin
     firma)». Mientras la copia no está guardada, la pantalla lo explica.
   - **Versiones del documento en la ficha:** el origen nuevo se muestra como
     «Copia firmada, guardada al completarse la firma digital».

**Qué no cambia.** La huella de la evidencia (DEC-199) se sigue calculando
igual. En una solicitud con varios firmantes, la huella de un firmante
intermedio es la del documento cuando él firmó, y no tiene por qué coincidir
con la copia final. La del último firmante sí coincide.

**Verificado.**

- **Pruebas:**
  - 2 pruebas de dominio nuevas (`SolicitudDeFirmaTest`).
  - 1 prueba HTTP nueva en `AvisoDeFirmaPendienteComoAplicacionTest`, con
    OpenSign simulado. Envía un documento del catálogo, el sondeo detecta la
    firma y se comprueba:
    - la copia guardada y su nombre;
    - `tieneArchivoFirmado`;
    - las tres formas de descargar;
    - la versión 2 `FIRMA_DIGITAL` vigente y la 1 no vigente;
    - que la ficha sigue en `FIRMADO`;
    - que una segunda vuelta del sondeo no repite nada.
  - ArchUnit sin cambios.
  - Suite completa del backend el 27 nov: 609 pruebas, 0 fallos (eran 606).
- **Frontend:** `ng build` sin errores y 146 pruebas.
- **En vivo, 27 nov:** V29 se aplicó a la base local al arrancar el backend.
  En su primera vuelta con OpenSign arriba, el sondeo recuperó las 5
  solicitudes firmadas:
  - #9 y #18 (contratos);
  - #12, #15 y #19 (tipo «Otro»).
  
  En la #19 y la #18, la huella de la copia coincide con la de la evidencia de
  la firma. En la #15 coincide la del último firmante.

- **En vivo en Edge, 27 nov:**
  - **Descarga desde la evidencia (#19).** «Descargar firmado» entrega
    `prueba-m15-correo-firmado.pdf` (44.330 bytes), con la misma huella que la
    evidencia de la firma. «Descargar original (sin firma)» entrega el de 410
    bytes.
  - **Documento del catálogo (#20).** «Acta de dotación», tipo Dotación,
    enviada solo al empleado #47 «prueba contrato» y firmada por Sofía desde
    el correo. En la vuelta de las 9:15 el sondeo la pasó a `FIRMADO` y guardó
    la copia (el log dice «1 copia(s) del PDF firmado guardadas»).
  - **La ficha del #47** muestra la versión 2 vigente, «Copia firmada,
    guardada al completarse la firma digital», sin `cargadoPor`, y la versión
    1 del administrador en el historial. El documento sigue `VIGENTE` y
    `FIRMADO`. La versión 2 se descarga desde la ficha con la misma huella
    que la evidencia de la firma (45.313 bytes).
  - La invitación de la #20 también salió por el SMTP de Recuca: MailHog
    quedó vacío.
