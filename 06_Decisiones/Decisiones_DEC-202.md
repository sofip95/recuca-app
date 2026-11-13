# Decisión DEC-202 (13 nov 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** CU-034 y CU-036 de M04,
reabiertos por DEC-201.

El número se tomó de `Indice_de_Decisiones`, que registraba 201 decisiones.

---

## DEC-202 — Plantillas de contrato en Word, rellenadas en Recuca y convertidas a PDF con Gotenberg (13 nov)

**Contexto.** DEC-201 reabrió CU-034 (generar el contrato desde una plantilla)
y CU-036 (administrar las plantillas). La base ya tenía el modelo desde el
diseño original (V5):

- `plantilla_contrato`: nombre, tipo de contrato y estado;
- `version_plantilla`: el archivo, en PDF o DOCX;
- `campo_variable_plantilla`: los campos que declara cada versión, con origen
  `EMPLEADO` o `CONTRATO`;
- `documento_contrato`: cada documento generado, apuntando a la versión exacta
  que lo produjo.

Faltaba el código. También faltaban dos decisiones de fondo, y se le
preguntaron a Sofía:

| Pregunta | Opciones | Eligió |
|---|---|---|
| Cómo se hace la plantilla | Word con campos `{{campo}}` · editor dentro de Recuca | **Word con campos** |
| Cómo se convierte a PDF (OpenSign firma PDF) | Contenedor Gotenberg (LibreOffice) · librería Java · solo Word y PDF a mano | **Contenedor Gotenberg** |

**Decisión.**

1. **Plantilla = un `.docx` con marcas `{{codigo}}`.** Al subirla, Recuca lee
   todas las marcas (cuerpo, tablas, encabezados y pies) y las compara con el
   catálogo de `CampoDePlantilla`. Si hay una marca desconocida, la plantilla
   se rechaza y el mensaje dice cuál es (CU-036 FE-01). Solo se acepta Word:
   un PDF no se puede rellenar, aunque la columna lo admita desde V5.
2. **Catálogo cerrado de campos.**
   - De la ficha: nombres, apellidos, documento (tipo, número y fecha de
     expedición), fecha de nacimiento, correo, celular, ciudad, profesión,
     salario, EPS, ARL, pensión y caja.
   - Del contrato: tipo, cargo, área, fechas de inicio y terminación, periodo
     de prueba y fecha de generación.
   - Quedan fuera los datos médicos, sociodemográficos y de tallas: un
     contrato no los necesita, y el documento circula fuera del sistema (Ley
     1581, minimización).
   - Los valores salen ya escritos como van en un contrato: «15 de enero de
     2026», «$ 2.100.000», «Cédula de ciudadanía».
3. **Marcas partidas.** Word parte el texto en fragmentos («runs») por motivos
   invisibles para quien escribe, y una marca puede quedar en dos.
   `MotorDePlantillasWord` (Apache POI, que ya estaba en el proyecto para los
   Excel) busca las marcas en el texto unido de cada párrafo y escribe el valor
   en el fragmento donde empieza la marca. Así conserva el formato, por ejemplo
   la negrilla. Tiene una prueba propia con una marca partida a propósito.
4. **Generar (CU-034).** Solo para un contrato vigente y con una plantilla
   activa de su mismo tipo.
   - Si a la ficha o al contrato le falta un dato que la plantilla usa, no se
     genera nada y se dice cuál falta (FE-02). Por ejemplo, la fecha de
     terminación en un contrato indefinido.
   - Si no, se rellena la versión vigente, Gotenberg la convierte a PDF y se
     guarda como documento del contrato.
   - Regenerar crea el documento 2 y deja el 1 como no vigente, todavía
     trazable a su versión (criterio 3, RN-19).
   - Si Gotenberg falla, no se guarda nada y el fallo queda auditado: HTTP 502
     `CONVERSION_A_PDF_NO_DISPONIBLE` (FE-03).
5. **El documento generado es el documento del contrato.** Si existe:
   - «Descargar documento» devuelve ese PDF, no el que se subió a mano al
     registrar (V18), porque el generado siempre es posterior;
   - `tieneArchivoPropio` es verdadero, así que la pantalla «Enviar a firma»
     (modo «Contrato») lo ofrece sin cambios en esa pantalla.

   Eso completa el camino de CU-034 a CU-035, y DEC-200 refleja el resultado
   de la firma en el contrato.
6. **Versiones y desactivación (CU-036 FA-01, FA-02).**
   - Una versión nueva deja la anterior como no vigente, pero conservada.
   - Desactivar saca la plantilla de las opciones de generación; los
     documentos ya hechos no cambian.
   - No hay eliminar (FE-02) ni reactivar: CU-036 no define reactivar, y una
     plantilla corregida es una versión nueva.
7. **Gotenberg** (`gotenberg/gotenberg:8`), receta en
   `puesta_en_marcha/gotenberg/`:
   - corre en el puerto 3012, con `restart: unless-stopped`;
   - no tiene volúmenes ni secretos;
   - Recuca lo encuentra en `RECUCA_GOTENBERG_URL`, que no tiene valor por
     omisión: sin la variable, el backend no arranca, igual que pasa con
     OpenSign;
   - en producción (Railway) es un servicio más, alcanzable solo desde el
     backend.
8. **Auditoría con los literales del Anexo H**, que estaban transcritos desde
   el principio: `PLANTILLA_CREADA`, `PLANTILLA_VERSIONADA`,
   `PLANTILLA_DESACTIVADA`, `DOCUMENTO_CONTRATO_GENERADO` (éxito o fallo) y
   `CONTRATO_ENVIADO_A_FIRMA` (DEC-200).

**Pantallas.**

- *Plantillas de contrato* (menú lateral): lista, alta, versión nueva,
  descargar el Word y desactivar. Incluye la lista de campos disponibles, para
  copiarlos tal cual.
- En la ficha, cada contrato vigente tiene «Generar documento»: se elige la
  plantilla, se genera, y la tarjeta dice desde qué plantilla y versión se
  hizo.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Editor de plantillas dentro de Recuca | Sofía eligió Word: es como ya redactan los contratos y admite membretes y tablas sin construir un editor |
| Convertir a PDF con una librería Java | El formato puede variar (fuentes, márgenes, tablas); un contrato legal debe quedar igual al Word |
| Generar solo Word y que el administrador lo pase a PDF | Un paso manual en cada contrato, y el PDF firmado dejaría de ser el que Recuca generó |
| Ofrecer cualquier campo de la ficha | Pondría datos médicos y sociales al alcance de un documento que sale del sistema |

**Verificado.**

- `MotorDePlantillasWordTest` (3 pruebas): marcas partidas, tablas,
  encabezado, formato conservado, archivo ilegible.
- `PlantillasDeContratoComoAplicacionTest` (11 pruebas por HTTP, como
  `recuca_app`, con el conversor sustituido por uno falso):
  - catálogo de campos; alta y campos detectados;
  - FE-01; solo Word y nombre único;
  - plantillas disponibles por tipo; generar, con el Word rellenado revisado
    texto por texto;
  - FE-03 (502, nada guardado, fallo auditado); versión nueva y regenerar;
  - FE-02 (dice qué falta); plantilla de otro tipo; desactivar.
- Suite completa del backend, y build y pruebas del frontend.
- Gotenberg levantado con la receta: convierte un Word de prueba a PDF.

**Verificado en vivo (13 nov, tras reiniciar el backend, que aplicó V26).**
Con el empleado de prueba «prueba contrato» (#47):

1. La ficha mostró las marcas que dejó V26: el contrato #3 y el documento de
   Inducción como «Firma rechazada», con su motivo, y vigentes (DEC-200).
2. Plantilla «Prueba QA indefinido parcial» creada desde un Word con 12 marcas,
   una de ellas (`{{apellidos}}`) partida en dos fragmentos a propósito: las
   detectó todas.
3. «Generar documento» en el contrato #3 produjo `Contrato_3_v1.pdf` con
   Gotenberg. El texto del PDF trae nombre, cédula, cargo, área, fechas en
   letras, salario y periodo de prueba correctos, con tildes.
4. «Enviar a firma» (modo Contrato) ofreció ese PDF; la solicitud #18 guardó
   el mismo hash. La ficha pasó a «Firma pendiente» y el motivo del rechazo
   anterior desapareció.
5. Sofía firmó en OpenSign (invitación en MailHog); el sondeo dejó la
   solicitud #18 FIRMADA y el contrato #3 con estado de firma FIRMADO y
   `pendiente_de_firma` falso.
6. Auditoría: PLANTILLA_CREADA, DOCUMENTO_CONTRATO_GENERADO y
   CONTRATO_ENVIADO_A_FIRMA (origen SISTEMA, solicitud #18).

**Hallazgo y corrección.** En el paso 4, «Usar el archivo guardado» no
aparecía: la lista de contratos de «Enviar a firma» usaba `[value]`, el
control recibía el id como texto y la comparación con el número fallaba. El
defecto venía de DEC-189 (19 oct) y ninguna prueba cubría esa pantalla. Se
cambió a `[ngValue]` y se corrigió el texto que decía que M04 no guarda
archivos; con eso el paso 4 pasó.

**No se vio en pantalla:** la marca «Firmado» en la ficha, porque la sesión
de la pestaña había expirado; el estado se comprobó en la base de datos.
