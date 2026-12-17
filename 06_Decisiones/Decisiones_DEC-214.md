# Decisión DEC-214 (17 dic 2026)

Correcciones de la revisión final.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-213.

---

## DEC-214 — Ocho puntos encontrados al revisar todo el sistema

**Contexto.** Sofía pidió buscar cualquier otro detalle, falla o error. Se revisaron los
permisos de todas las operaciones, las pantallas con los dos roles en computador y
teléfono, los registros de producción y casos de uso poco comunes. No aparecieron fallas
de seguridad ni pérdida de datos, pero sí ocho puntos. Sofía pidió corregirlos todos.

**Decisión.**

1. **Regla de la contraseña.** Las pantallas pedían «mínimo 8 caracteres con mayúscula,
   minúscula y número», pero el sistema exige 12 y no pide combinaciones (RF-USR-08,
   DEC-064). La regla no cambia; se corrigen los textos.
2. **Contraseña actual equivocada.** Al cambiarla, la respuesta era 401 y la pantalla la
   tomaba por una sesión vencida: sacaba a la persona sin explicación, incluso en su
   primer ingreso. Ahora es 409 `CONTRASENA_ACTUAL_INCORRECTA` y el mensaje sale en el
   mismo formulario.
3. **Enlace de recuperación vencido y sesión vencida.** El enlace vencido, usado o
   inexistente responde 409 con «El enlace venció o ya se usó. Solicite uno nuevo». Si
   vence la sesión, el ingreso lo dice.
4. **Volver a donde estaba.** Equivocarse de contraseña al entrar ya no cambia la
   dirección, así que se conserva el regreso a la confirmación del código QR. También se
   vuelve a la misma pantalla después de una sesión vencida.
5. **Archivos grandes.** El navegador revisa el tamaño antes de enviar y lo explica. Se
   admite un archivo de 10 MB exactos y la petición completa puede sumar 30 MB, porque
   las capacitaciones externas llevan varios certificados. Los errores que genera Spring
   ya no llegan en inglés. Las pantallas indican el límite.
6. **Fechas de las ausencias.** Se rechazan los años mal escritos (antes del 2000 o a más
   de dos años) y los rangos de más de 366 días. Se advierte, y se admite al confirmar,
   si hay otra ausencia en esas fechas o si son anteriores al ingreso. Vale para la
   solicitud del empleado y para el registro del administrador. Aprobar sobre otra
   ausencia ya aprobada también pide confirmación.
7. **Retiro.** No admite fecha futura: surte efecto al registrarse y dejaría sin acceso a
   quien todavía trabaja.
8. **Marcaciones que llegan tarde.** Cada sincronización vuelve a mirar los tres días
   anteriores a la última. Un lector sin internet entrega después las marcaciones, con su
   hora real, y antes quedaban fuera. Las ya registradas se descartan por su
   identificador. Si una corrida falla a la mitad, la marca guardada no retrocede.

**Alternativas.** Prohibir las ausencias anteriores al ingreso se descartó: en los datos
reales hay una, y la fecha de ingreso registrada puede no ser exacta. Programar retiros a
futuro se descartó por el alcance: exigiría una tarea que los aplique en su día.

**Consecuencias.** Sin migraciones. En la API cambian los dos códigos de respuesta de los
puntos 2 y 3, y hay un campo opcional, `confirmarTraslape`, al solicitar y al aprobar una
ausencia.
