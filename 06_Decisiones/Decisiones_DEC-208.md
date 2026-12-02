# Decisión DEC-208 (1 dic 2026)

M02 y M05 · Las tarjetas de contratos y novedades de la ficha muestran solo el
vínculo vigente. Y los días de una novedad tienen que caber en sus fechas.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-207.

---

## DEC-208 — Tarjetas de la ficha solo con el vínculo vigente, y días de la novedad dentro de su rango

**Contexto.** En la revisión en vivo del 1 de diciembre, después de DEC-207,
quedaron tres hallazgos:

1. Las tarjetas «Contratos» y «Novedades y tiempos» de la ficha mostraban el
   historial de todos los vínculos juntos. Documentos y capacitaciones ya
   mostraban solo el vigente.
2. El permiso del #3 del 28 al 30 de septiembre de 2026 tiene 4 días hábiles y
   4 totales en un rango de 3 días calendario. RN-12 guarda los días tal como
   se digitan, sin recalcularlos, y nada impedía que se digitaran más días de
   los que caben en las fechas.
3. En los dos reportes de M13 las casillas («Mostrar también los totales por
   cargo», «Incluir periodos laborales anteriores») salían centradas encima de
   su texto.

**Decisiones de Sofía (1 dic).**

- Las tarjetas de contratos y novedades tienen solo el vínculo vigente.
- Se agrega la validación de los días.
- Se corrige la casilla.
- El orden de las novedades en la ficha se deja como está: por fecha de
  registro, la más reciente primero.

**Decisión.**

1. **Tarjetas de la ficha.** `ContratosDelEmpleado` y `AusentismoDelEmpleado`
   reciben el `periodoLaboralId` del vínculo vigente y lo pasan a las
   consultas que DEC-207 ya admitía, sin endpoints nuevos. En un retirado, que
   no tiene vínculo vigente, las dos tarjetas remiten a «Vínculos laborales
   cerrados», donde cada vínculo tiene su pantalla (CU-018).
2. **Días dentro del rango.** Al registrar una novedad (CU-040, CU-044) o al
   aprobar una solicitud (CU-041), los días totales no pueden superar los días
   calendario entre la fecha de inicio y la de fin, ambas incluidas. Los días
   hábiles no pueden superar los totales. Si no se cumple, la respuesta es
   409 `DIAS_FUERA_DEL_RANGO`, con un mensaje que dice cuántos días caben.
   RN-12 sigue igual: los días no se recalculan, solo se rechaza lo
   imposible. La regla está en `NovedadDeAusentismo` y no se aplica al
   rehidratar: las novedades ya guardadas, como el permiso del #3, se leen tal
   cual.
3. **Casilla.** `.campo--linea` agrega `flex-direction: row`, porque el estilo
   global `.campo` la ponía en columna. El mismo arreglo se aplica a la
   biblioteca, que tenía la misma clase.

**Pruebas.** Una prueba nueva por HTTP en `AusentismoComoAplicacionTest`:
4 días totales en un rango de 3 responde 409, y 3 hábiles con 2 totales,
también.

Suite completa: 616 pruebas, 0 fallos. Frontend: 146.

**Sin migración.**

**Verificado en vivo (Edge, 2 dic).** Un permiso del #3 del 14 al 16 de
diciembre con 4 días totales se rechazó con el mensaje «Los días totales (4)
no pueden superar los 3 días calendario…» y no quedó guardado (siguen 6
novedades). Las casillas de los dos reportes quedan al lado de su texto. Las
tarjetas de la ficha se verificaron el 1 dic con el #3 (vigente) y el #48
(retirado).
