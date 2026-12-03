# Decisión DEC-209 (2 dic 2026)

M15 · El firmante pone su firma donde quiera, y Recuca rechaza la que termina
sin firma. Los correos del sistema quedan con el texto y el diseño de
producción.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-208.

---

## DEC-209 — Firma ubicada por el firmante, revisión de la firma vacía y correos de producción

**Contexto.** Recuca mandaba a OpenSign un recuadro de firma fijo: página 1,
abajo a la izquierda. El firmante no podía moverlo. Sofía pidió el 2 de
diciembre que el firmante pudiera deslizar el recuadro hasta donde quiere
firmar.

**Lo que se probó en vivo (2 dic, con el #47).**

1. **`AllowModifications` sin recuadro fijo** (solicitud #21). OpenSign muestra
   al firmante un panel de campos para arrastrar la firma a cualquier página.
   Pero deja finalizar sin poner ninguna firma, y aun así anuncia «¡El
   documento ha sido firmado con éxito!».
2. **Recuadro obligatorio ubicado por el administrador al enviar** (solicitud
   #22). Se construyó una vista del PDF en «Enviar a firma» para arrastrar el
   recuadro de cada firmante. OpenSign lo respetó (página 2, en el sitio
   elegido) y no dejó finalizar sin firmar. Pero el firmante sigue sin poder
   moverlo: OpenSign bloquea los campos que asigna el remitente
   (`Placeholder.jsx`, `assignedWidgetId`). Sofía no lo eligió; el borrador
   quedó en un `git stash` («DEC-209 borrador: el admin ubica la firma al
   enviar»).
3. La tercera opción, modificar el código de OpenSign para que el firmante
   mueva su recuadro obligatorio, no se eligió. Exigía una imagen propia de
   OpenSign, mantener el cambio en cada actualización y publicarlo por su
   licencia AGPL.

**Decisión de Sofía (2 dic).** El firmante pone la firma donde quiera, y Recuca
revisa después.

1. **Envío.** El documento va a OpenSign con `AllowModifications: true` y sin
   recuadro fijo. Cada firmante arrastra el campo «Firma» desde el panel a la
   página y el lugar que elija.
2. **Revisión.** Cuando el firmante finaliza sin firmar, la entrada `Signed`
   de su `AuditTrail` queda con `Signature` vacío; cuando firma, trae la imagen
   de la firma (verificado en vivo con las dos). El adaptador de OpenSign
   convierte la entrada vacía en un rechazo, con el motivo «Finalizó en
   OpenSign sin poner su firma en el documento. Hay que enviárselo de nuevo.».
   Así la solicitud queda `RECHAZADO` por el camino que ya existía: no se
   guarda como firmada en la ficha, el administrador recibe el aviso y la puede
   volver a enviar. No hace falta un estado nuevo ni una migración.
3. **Nombre del documento.** El correo y OpenSign muestran el nombre que el
   documento tiene en Recuca, no el del archivo. Antes, dos solicitudes con el
   mismo PDF llegaban con correos idénticos. `DocumentoAFirmar` lleva ahora
   `nombreParaMostrar`.
4. **Correos de producción.** Todos los correos del sistema salen con el mismo
   diseño (`ServidorDeCorreo`): encabezado «Recuca», el contenido y un pie de
   correo automático («Recuca · Recorrido de la Cultura Cafetera. Este es un
   correo automático: por favor no lo responda. Si tiene dudas, comuníquese
   con el área de Talento Humano.»), también en el texto plano. Además:
   - La invitación a firmar ya no dice «Prueba Recuca (RECUCA (prueba)) le
     solicitó…», el nombre de la cuenta de servicio de OpenSign. Dice «Recuca
     le envió el documento «…» para que lo revise y lo firme», explica cómo
     firmar y enlaza «Mis firmas».
   - Acceso, recuperación de contraseña y contraseña cambiada: saludo, botón
     para la acción principal y «avise al área de Talento Humano».
   - Se quitaron los códigos internos (RF-USR-15, CU-004…) de los textos que
     llegan por correo o a la bandeja.

**Pruebas.** `ServidorDeCorreoTest` (3 pruebas: párrafos, encabezado y pie,
botón). La revisión de la firma vacía se verificó en vivo: la solicitud #24
quedó `RECHAZADO` con el motivo, y la #23, firmada con firma escrita en la
página 2, quedó `FIRMADO` con la copia guardada y la imagen de la firma en la
página 2.

**Sin migración.**
