# Decisión DEC-213 (17 dic 2026)

Textos que ve el empleado y manual de usuario del empleado.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-212.

---

## DEC-213 — Correcciones encontradas al escribir el manual del empleado

**Contexto.** Al recorrer el sistema con una cuenta de empleado aparecieron cuatro
detalles. Ninguno impedía usarlo. Sofía pidió corregirlos y volver a desplegar.

**Decisión.**

1. La confirmación de «Radicar ausentismo» muestra las fechas como `08/02/2027`, no
   como `2027-02-08`.
2. El correo y el aviso de firma ya no dicen que el documento por firmar está en «Mis
   firmas». Esa pantalla solo muestra el estado; el enlace para firmar llega únicamente
   por correo, y ahora los textos lo dicen así.
3. Si se rechaza una solicitud de ausentismo, el aviso al empleado incluye el motivo.
   Antes solo quedaba en la bitácora y el empleado no tenía dónde leerlo. Al rechazar,
   la pantalla le advierte al administrador que el empleado lo leerá.
4. Cuando no hay tipos de documento en el catálogo, «Solicitar carga de documento»
   indica qué hacer: usar «Otro» y escribir el nombre.

Los avisos ya emitidos conservan su texto. Sin migraciones ni cambios en la API.

**Verificación.** Suite del backend y del frontend sin fallos, con dos comprobaciones
nuevas sobre el texto de los avisos. Recorrido en la base de demostración: rechazo con
motivo, confirmación de vacaciones y envío real a OpenSign local.

**Manuales.** `09_Manuales/Manual_de_usuario_Empleado` (`.docx` y `.pdf`), con
empleados ficticios. Se actualizó una línea del manual del administrador (motivo del
rechazo).
