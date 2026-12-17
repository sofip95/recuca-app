# Decisión DEC-212 (17 dic 2026)

Firma de archivos con tildes en el nombre, pantallas sin códigos internos y
manual de usuario del administrador.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-211.

---

## DEC-212 — Correcciones encontradas al escribir el manual del administrador

**Contexto.** Al recorrer el sistema para escribir el manual aparecieron dos
problemas en producción. Sofía pidió corregirlos y volver a desplegar.

1. **Enviar a firma fallaba si el nombre del PDF tenía tildes, ñ, espacios o
   paréntesis.** OpenSign solo admite nombres simples y rechazaba el archivo. Los
   contratos generados desde una plantilla no fallaban, porque su nombre ya es simple.
2. **Había textos falsos o técnicos a la vista del cliente:**
   - mensajes de módulos «no construidos», que ya no eran ciertos;
   - avisos con «empleado 13», «1 MESES» y fechas `2026-12-31`;
   - códigos como `INCAPACIDAD_DE_ORIGEN_COMUN` en Ausentismo, la bitácora y el
     historial;
   - «Cuenta #3» en la evidencia de firma.

**Decisión.**

1. OpenSign recibe un nombre simplificado (`nombreParaElProveedor`). Recuca conserva
   el original, y el firmante sigue viendo el nombre del documento.
2. Los avisos dicen el nombre de la persona, la fecha como `31/12/2026` y el plazo en
   palabras (`TextosParaAvisos`). La migración **V30** corrige la redacción de los ya
   emitidos. No toca la bitácora, que es inmutable.
3. Todas las acciones (110) y todos los registros de la bitácora tienen nombre
   legible. Una prueba compara la lista con el backend. Un código futuro sin nombre se
   muestra en palabras, no con guiones bajos.
4. La bandeja de notificaciones nombra y filtra los 11 tipos que se emiten. Antes
   faltaban siete y la columna «Tipo» salía vacía.
5. La evidencia de firma muestra el nombre de cada firmante (campo nuevo `nombre` en
   `RespuestaFirmante`).
6. «Anticipación de alertas» mostraba «días» aunque el aviso estuviera guardado en
   meses. El valor guardado era correcto. La lista ya muestra la unidad real.
7. El enlace a Cargos de «Registrar contrato» llevaba a una ruta inexistente.

**Verificación.** Suite del backend y del frontend sin fallos. Envío real a OpenSign
local de «Entrega de dotación año (2).pdf». Recorrido automático de 29 pantallas del
administrador sin códigos a la vista. La V30 se ensayó sobre la base de demostración.

**Manual.** `09_Manuales/Manual_de_usuario_Administrador` (`.docx` y `.pdf`), con
capturas de una base de demostración de empleados ficticios. El manual del empleado
queda pendiente.

**Despliegue.** La exportación debe hacerse como dice
`puesta_en_marcha/railway/LEEME.md` (`git archive HEAD "07_Construcción/recuca-app"`).
Con `git archive HEAD:07_Construcción/recuca-app` no se aplica `.gitattributes`,
`mvnw` sale con finales de línea de Windows y la construcción falla.
