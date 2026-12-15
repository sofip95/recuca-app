# Decisión DEC-211 (15 dic 2026)

Recuca en producción · Despliegue en Railway, datos que pasan desde la base de
desarrollo, gasto sin tope, custodia de la clave y textos sin lenguaje técnico.

El número se tomó de `Indice_de_Decisiones`, que llegaba hasta DEC-210.

---

## DEC-211 — Despliegue en Railway y datos iniciales de producción

**Contexto.** DEC-210 dejó lista la imagen y el adaptador del bucket. Faltaba lo
que dependía de la empresa:

- La empresa pagó el plan Pro y abrió la cuenta con `recursoshumanos@recuca.com`.
- La empresa preguntó por la factura electrónica. Railway no emite factura DIAN. El
  gasto se soporta con el documento soporte de adquisiciones a no obligados a
  facturar (Resolución DIAN 167 de 2021), que genera el contador de la empresa.

**Decisiones de Sofía (15 dic).**

1. **Producción no arranca vacía.** Se sube una copia de la base de desarrollo, que
   ya tiene los empleados, los cargos y los datos de Hik-Connect reales, sin las
   pruebas. Se borra:
   - Los empleados #3, #4, #47 y #48, que eran de prueba, con todo lo suyo: cuentas,
     contratos, documentos, novedades, solicitudes y marcaciones.
   - Las 22 marcaciones de la huella de Jhon (#7) que quedaron a nombre del #3. Sofía
     eligió borrarlas, no pasárselas a Jhon.
   - Todas las capacitaciones e inducciones.
   - Todas las solicitudes de firma.
   - La plantilla «Prueba QA indefinido parcial».
   - Dos documentos de Juan David (#23).
   - La biblioteca completa.
   - Las notificaciones.
   - De la bitácora, solo los 153 registros ligados a lo de prueba. Los demás quedan
     intactos, porque la bitácora es la traza legal.

   Quedan:
   - 44 empleados;
   - 23 cargos;
   - 31 identificadores de Hik-Connect;
   - 1.641 marcaciones;
   - 792 registros de bitácora;
   - 2 cuentas, las de Mauricio López Castrillón: la principal y la de respaldo.

   No queda ningún archivo, así que no hubo nada que subir al bucket. El script es
   `recuca-app/puesta_en_marcha/02_limpieza_para_produccion.sql`. Corre sobre una
   copia, nunca sobre la base de desarrollo.
2. **La clave de cifrado es la misma de desarrollo.** Seis empleados tienen cifrados
   sus hábitos de vida y salud, y con otra clave no se podrían leer.
   **Mauricio (RRHH) guarda la copia de la empresa.**
3. **Dirección:** la gratuita de Railway, `recuca-production.up.railway.app`.
4. **Gasto:**
   - Alerta por correo a los US$20.
   - **Sin tope duro.** Con un tope, Railway apaga los servicios al alcanzarlo, y la
     empresa prefiere que el sistema nunca se detenga.
   - Para mantener el gasto cerca de los US$20 del plan:
     - límite de memoria de Java;
     - modo reposo para Gotenberg y la página de OpenSign;
     - límite de caché de MongoDB.
   - La estimación inicial, sin ajustes, era de US$25 a 35. La empresa la consideró
     alta.
5. **La cuenta de servicio de OpenSign** se llama «Recuca» y usa
   `recursoshumanos@recuca.com`. Ese nombre es el que ven los empleados en los
   correos de firma, y sus respuestas llegan a ese buzón.
6. **Poca intervención después de la entrega.** Por eso:
   - las versiones de OpenSign y Gotenberg están fijas;
   - las copias son automáticas;
   - el sistema no se apaga por gasto.

**Lo que se montó.** Detalle técnico en `recuca-app/puesta_en_marcha/railway/LEEME.md`.

- **Proyecto `recuca`, todo en US East**, con estos servicios:
  - Recuca;
  - PostgreSQL 18;
  - el bucket `archivos`;
  - Gotenberg;
  - OpenSign, en tres partes (Caddy, servidor y página) más MongoDB.
- **Copias automáticas:**
  - base de Recuca: diarias, semanales y mensuales;
  - OpenSign: diarias y semanales;
  - una copia manual de la carga inicial.
- **Secretos:**
  - las contraseñas de la base, la clave maestra y el certificado de OpenSign se
    generaron al montar todo;
  - los demás secretos salieron del `.env` de desarrollo;
  - todos fueron directo a las variables de Railway, sin mostrarse en pantalla;
  - el acceso público temporal a la base se borró al terminar la carga.

**Verificado en producción el 15 dic:**

- **Arranque:** Recuca arrancó, Flyway validó las 29 migraciones sin aplicar
  ninguna y el bucket respondió.
- **Respuestas públicas:** la API sin sesión da 401, y en las respuestas aparecen
  HSTS, `nosniff` y `X-Frame-Options`.
- **OpenSign:** responde, su correo conectó y la cuenta de servicio inicia sesión.
- **Pantallas,** con la sesión de Sofía y sin crear datos:
  - el listado de 44 empleados;
  - la ficha de Mauricio con sus hábitos de vida descifrados, lo que confirma la
    clave;
  - cargos, mapeo de Hik-Connect, ausentismo, reportes, bitácora y biblioteca vacía.
- **Alerta de seguridad:** el aviso de uso de la cuenta de respaldo llegó a la
  bandeja.

**Correcciones durante el despliegue:**

- **Región:** Railway creó las bases en Ámsterdam. Se movieron a US East antes de
  cargar datos.
- **Chequeo de salud:** `/actuator/health` no existe, porque el proyecto no trae el
  actuator de Spring. El chequeo de Railway usa `/`.
- **Textos:**
  - La limpieza de textos (`fix/textos-sin-codigos`) quitó los códigos internos y
    el lenguaje técnico de lo que ve el usuario.
  - En producción aparecieron dos frases más, en Biblioteca y en Firmas, que también
    se corrigieron.

**No verificado en producción:** generar un contrato en PDF y una firma real. Se
probará con el primer uso real, cuando la empresa cargue su plantilla, porque todo
lo que se crea en producción queda en la bitácora para siempre.

**Consecuencias.**

- Cierra lo que DEC-210 dejó como «no verificado todavía».
- DEC-042 queda así: Railway y US East siguen vigentes; el plan es Pro (DEC-210).

**Sin migración.**
