# Decisión DEC-215 (18 dic 2026)

Terminar un contrato sin fecha futura.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-214.

---

## DEC-215 — La terminación de un contrato no admite fecha futura

**Contexto.** Al cerrar DEC-214 quedó un detalle aparte: **Terminar** aceptaba una fecha
futura, pero el contrato quedaba terminado en el momento de registrarlo. Si el
administrador registraba hoy un contrato que vence el 10 de enero, la ficha mostraba a la
persona sin contrato vigente durante esas semanas y se apagaban los avisos de
vencimiento. Sofía preguntó si no era correcto que terminara en su fecha. Ya es así sin
hacer nada: el contrato sigue vigente hasta su fecha y el sistema avisa antes
(CU-037). Sofía pidió aplicar la misma regla que en el retiro.

**Decisión.** La fecha de terminación puede ser hoy o una fecha anterior. Si el contrato
todavía no empieza, el límite es su fecha de inicio, para que se pueda cancelar uno
registrado por error o que la persona no llegó a firmar. Una fecha posterior responde
409 `TERMINACION_EN_FECHA_FUTURA` con la explicación. La pantalla no deja elegir una
fecha posterior y lo indica debajo del campo. El manual del administrador lo explica en
«Acciones sobre un contrato».

**Alternativas.** Programar la terminación para que se aplique sola ese día se descartó:
exige una tarea diaria nueva y no aporta, porque la fecha final ya está en el contrato.

**Consecuencias.** Sin migraciones. El registro de contratos históricos ya terminados
(CU-031 FA-02) no cambia.
