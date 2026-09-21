# Decisiones DEC-145 a DEC-146 (21 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** frontend de la gestión de cuentas de
acceso (CU-003, CU-130 y CU-006).

El número de partida (145) se tomó de `Indice_de_Decisiones`, que registraba 144
decisiones. Antes de escribir código se leyeron la especificación de M01, los
endpoints y la respuesta real de roles, y se reportaron cuatro ambigüedades; Sofía
las decidió el 21 de septiembre, las cuatro como se recomendó. No existe diseño de
Figma para estas pantallas (las capturas llegan a la 21 y ninguna es de cuentas ni
de roles): se siguieron los patrones ya construidos.

---

## DEC-145 — `avisoEnviado` no es fiable mientras M14 no exista: la pantalla advierte siempre que el empleado no fue avisado

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
comprobada contra el backend real (el defecto) y en pantalla con la API simulada
(la advertencia); revisada a mano por Sofía en el navegador contra el backend real.** · **Trazabilidad:** CU-003 paso 10 y FE-05, CU-130 paso 9 y FE-03,
RF-USR-13, RF-USR-15, `NotificadorPorRegistro` · **Afecta a:**
`nucleo/cuentas.ts` (`AVISO_SIN_CORREO`), `acciones-de-cuenta.*`. **No cambia el
backend.**

**Contexto — el hallazgo, comprobado y no supuesto.** `CrearCuentaDeEmpleado` (y su
gemelo de restablecimiento) devuelven `avisoEnviado = true` **siempre que el
notificador no lance excepción**. El notificador que hoy está conectado,
`NotificadorPorRegistro`, solo escribe una línea `PENDIENTE M14/RF-USR-13 · Aviso no
enviado…` en el log y regresa con normalidad. Por eso el backend responde «aviso
enviado» cuando no se envió nada. Contra el backend local, al crear la cuenta de un
empleado ficticio y al restablecerla, ambas respuestas trajeron
`"avisoEnviado": true`. Una pantalla que leyera ese campo le diría al administrador
que el empleado ya sabe que tiene cuenta, y el empleado no sabe nada: la credencial
inicial no se entrega por ningún otro medio.

**Decisión.** Mientras M14 (correo) no exista, el frontend **no usa `avisoEnviado`**
y, tras crear una cuenta o restablecer una contraseña, muestra siempre una
advertencia: «El sistema todavía no envía correos (M14): el empleado no ha sido
avisado. Comuníquele usted su usuario (su correo), que su contraseña inicial es su
número de documento y que debe cambiarla en el primer ingreso.» El texto dice cuál es
la credencial (el número de documento, que el empleado ya conoce y que el
administrador ve en la ficha) sin escribir su valor, en la misma línea que el diseño
del aviso, que tampoco la transporta (CU-003, nota del paso 10).

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Fiarse de `avisoEnviado` | Es falso hoy: es exactamente lo que se comprobó |
| Que el notificador provisional lance excepción para que el campo valga `false` | `AprovisionarCuentasAdministradoras` llama al mismo método **sin** atrapar la excepción, así que rompería la puesta en marcha; y dejaría un asiento de fallo en cada alta y restablecimiento |
| Arreglar el contrato del backend ahora | Es de M14: el campo dejará de mentir cuando exista un canal real. Tocar M01 por un estado transitorio es alcance que nadie pidió |

**Consecuencia.** La advertencia sale incluso el día que M14 exista, hasta que alguien la
retire. Queda anotado: **al construir M14, revisar `avisoEnviado` y `AVISO_SIN_CORREO`
juntos**; esta decisión no debe sobrevivir a M14 sin revisarse.

**Riesgo asumido.** Si M14 se construye y nadie revisa esto, la pantalla seguirá
diciendo que no se avisó cuando sí se avisó: un error en la dirección segura, pero
un error.

---

## DEC-146 — Las acciones de cuenta viven en la tarjeta de la ficha; el correo se corrige por CU-008; «Roles» es una pantalla de consulta; el contrato de la ficha no se amplía

**Estado:** Aceptada · **Fecha:** 21 de septiembre de 2026 · **Construida;
comprobada contra el backend real y en pantalla con la API simulada, y revisada a
mano por Sofía en el navegador contra el backend real — ver «Qué se comprobó y qué
no».** · **Trazabilidad:** CU-003 (pasos 4 y 10, FA-01, FE-01 a FE-06),
CU-130, CU-006, RN-06, RN-11, RF-USR-01, RF-USR-14, DEC-017, DEC-114, DEC-115 ·
**Afecta a:** `nucleo/cuentas.ts` (nuevo), `ficha-empleado/acciones-de-cuenta.*`
(nuevos), `ficha-empleado.*`, `paginas/seguridad/roles-y-permisos/*` (nuevos),
`app.routes.ts`, `armazon.ts`. **No cambia el backend.**

**Decisiones de fondo (las cuatro que Sofía tomó).**

1. **Ubicación.** «Crear cuenta de acceso» y «Restablecer contraseña» son acciones de
   la tarjeta «Cuenta de acceso» de la ficha, con el diálogo de confirmación propio
   (DEC-114), que la especificación exige en CU-003 paso 4 y CU-130 paso 2. No hay
   pantalla de listado de cuentas: no existe endpoint que las liste y crearlo era
   cambio de backend sin diseño.
2. **Corregir el correo (CU-003 FA-01).** No hay acción propia: se hace editando la
   ficha (CU-008), que ya lo corrige mientras el empleado no haya entrado y lo propaga a
   la cuenta (`12bb2a8`), y que ya lo bloquea después. La tarjeta muestra un enlace
   «Corregir el correo» solo antes del primer ingreso. El `PATCH /{cuentaId}/correo`
   necesitaba un id de cuenta que la ficha no expone.
3. **CU-006.** Nueva entrada «Roles» en el menú del administrador y pantalla de **solo
   consulta**: los dos roles con su número de cuentas, la matriz de permisos y la
   cuenta de respaldo con su correo y su último uso. Nunca credenciales (criterio 3).
   Sin ninguna acción de edición (criterio 2). La matriz es la de **todo el sistema**,
   incluidas áreas de módulos que aún no existen, y la pantalla lo dice.
4. **Contrato de la ficha.** No se amplía: la tarjeta sigue sin saber si la cuenta está
   bloqueada ni cuándo caduca su credencial, ni su rol. «Restablecer» queda disponible
   para toda cuenta habilitada de un empleado activo.

**Qué acciones se dibujan** lo decide una función pura con pruebas (`accionesDeCuenta`):
retirado → ninguna (RN-11); sin cuenta → crear; habilitada → restablecer, y corregir
el correo solo si no ha iniciado sesión; deshabilitada de un activo → ninguna, porque
se rehabilita al reingresar (CU-127). El servidor vuelve a comprobarlo todo; cuando
responde que la ficha ya no es como se creía (`EMPLEADO_YA_TIENE_CUENTA`,
`EMPLEADO_NO_ACTIVO`, `EMPLEADO_SIN_CUENTA`) la pantalla la vuelve a leer.

**Detalles de comportamiento.**

- Tras crear o restablecer, la ficha se **refresca sin vaciarse** y el resultado —con la
  fecha de caducidad y la advertencia de DEC-145— se conserva y se lleva a la vista. Se
  quitó el `subirAlPrincipio()` que se había puesto al principio: llevaba la página
  arriba y dejaba el resultado fuera de la vista; se comprobó en pantalla.
- El desplazamiento se repite cuando llega la ficha refrescada, porque esa respuesta
  añade contenido sobre el resultado y lo empuja hacia abajo justo después.

**Qué se comprobó y qué no (21 sep).**

| Comprobación | Resultado |
|---|---|
| `ng build` y `ng test` | Sin errores ni avisos; **99 pruebas** (92 previas + 7 nuevas: la regla de acciones y el texto de la advertencia) |
| **Backend real, con un empleado ficticio nuevo (id 4)** | Crear → 201; la ficha pasa de «sin cuenta» a `HABILITADA, yaInicioSesion: false`; crear otra vez → 409 `EMPLEADO_YA_TIENE_CUENTA`; el empleado entra con su correo y su cédula → **sesión `RESTRINGIDA`, `debeCambiarContrasena: true`**, y la ficha pasa a `yaInicioSesion: true`; restablecer → 200 con `sesionesCerradas: 1`; roles: 2 y 2 cuentas; retiro → restablecer a un retirado → 409 `EMPLEADO_NO_ACTIVO`; restablecer al administrador (empleado 1) → 409 `ADMINISTRADOR_NO_SE_RESTABLECE` |
| **Pantalla en Edge a 1366 y 390 px, con la API simulada** (empleados ficticios 201 a 205; la forma de la ficha y los catálogos se leyeron del backend local) | Sin cuenta → solo «Crear cuenta de acceso»; con cuenta sin ingreso → «Restablecer contraseña» y «Corregir el correo»; con cuenta ya usada → solo «Restablecer contraseña»; retirado → ningún botón y el texto de RN-11; el diálogo muestra las advertencias de la especificación; al confirmar, la tarjeta pasa a «Habilitada» y aparece el resultado con la advertencia de M14, **visible sin desplazarse**; el 409 sale con el mensaje del servidor dentro del diálogo; «Roles» aparece en el menú y la pantalla muestra los roles, el respaldo y la matriz |

**Revisión manual de Sofía (21 de septiembre).** Sofía revisó las pantallas en el
navegador contra el backend real y las dio por buenas, «todo súper bien»; no detalló
caso por caso qué probó ni reportó defectos. Esa revisión sustituye a «solo API y
API simulada» para la interfaz, pero no convierte en comprobado lo que sigue.

**Lo que NO está comprobado, y conviene saberlo.**

- **Qué casos concretos recorrió Sofía**: no se detallaron (crear la cuenta, restablecer,
  el retirado, roles); lo que sí está comprobado caso por caso es lo de la tabla de
  arriba, por API y con la API simulada.
- **El botón «Restablecer contraseña» aparece también en la ficha del administrador**
  (empleado 1): la ficha no expone el rol, así que no puede saberlo. El servidor lo
  rechaza con un mensaje claro (`ADMINISTRADOR_NO_SE_RESTABLECE`), pero el botón no
  debería estar. Es la consecuencia directa de no ampliar el contrato (punto 4).
- **`CORREO_YA_ASOCIADO` y `EMPLEADO_SIN_CORREO`** (CU-003 FE-01 y FE-04) no se
  provocaron: el primero no se reprodujo y el segundo no puede darse desde la interfaz
  (el correo es obligatorio en la ficha).
- **No hay prueba automatizada del componente** (el proyecto no usa `TestBed`) ni una
  prueba HTTP como `recuca_app` para estos endpoints (DEC-133); el backend no se tocó.
- **Efecto colateral en la base local**: la verificación por API creó el empleado
  ficticio **id 4** («Cuentas Ficticio Prueba», `cuentas.prueba@example.test`), le
  creó y restableció la cuenta y lo **retiró**; su cuenta queda deshabilitada. Dejó
  además sus asientos de auditoría. No se puede borrar (RN-19), es dato de prueba.

**Alternativas descartadas.**

| Alternativa | Por qué no |
|---|---|
| Pantalla aparte «Cuentas» con listado | Exige un endpoint que no existe y un diseño que no existe |
| Acción propia para corregir el correo en la tarjeta | Duplica CU-008 y exige exponer el id de la cuenta en la ficha |
| Ocultar el correo de la cuenta de respaldo | Más restrictivo que la especificación (existencia y último uso) y el administrador ya lo conoce; el correo no es una credencial |
| Ampliar `ResumenDeCuenta` con bloqueo, caducidad y rol | Toca dos módulos y amplía el alcance; se puede hacer después con su propia decisión |

**Consecuencia.** M01 y M02 quedan sin pantalla solo en la bitácora (CU-005) y en los
catálogos de cargos y paramétricos (CU-131 y CU-132).

**Riesgo asumido.** El botón de restablecer visible para el administrador (arriba). Y
que la advertencia de DEC-145 se lea como ruido cuando M14 exista si no se revisa.
