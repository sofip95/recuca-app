# Decisión DEC-168 (24 sep 2026)

**Proyecto:** SG de SST y RRHH – Recuca · **Tanda:** defecto real en «Calendario del empleado» — marcación manual cerraba la sesión.

El número (168) se tomó de `Indice_de_Decisiones`, que registraba 167 decisiones.

---

## DEC-168 — `CalendarioDeEmpleado` usaba `(ngSubmit)` sin `FormsModule`/`ReactiveFormsModule`: el botón «Registrar marcación» disparaba además el envío nativo del formulario, recargaba la SPA y perdía la sesión en memoria

**Estado:** Aceptada · **Fecha:** 24 de septiembre de 2026 · **Trazabilidad:**
CU-054, DEC-108 (el token de sesión vive solo en memoria).

**Contexto.** Sofía reportó, con la marcación manual del calendario del
empleado (`/empleados/:id/calendario`), que registrar la devolvía al login
sin guardar nada — «es como si el botón fuera el de cerrar sesión». Dos
hipótesis previas se descartaron con evidencia: no era el servidor de
desarrollo recargando por cambios de archivo (ella reinició todo y persistía)
ni un 401 del backend (se comprobó con Claude en Chrome conectado a su
sesión real: la petición `POST /marcaciones-manuales` respondía **201**,
la fila sí quedaba en `asistencia.marcacion` — es decir, «no se guarda» era
una lectura razonable pero incorrecta de lo que ella veía, porque la
recarga inmediata no dejaba ver la confirmación).

**Causa raíz.** `CalendarioDeEmpleado` (`calendario-de-empleado.ts`) declara
`imports: [RouterLink]` — sin `FormsModule` ni `ReactiveFormsModule` — y su
plantilla envolvía el formulario de marcación manual en
`<form (ngSubmit)="registrarMarcacion()">` con un
`<button type="submit">`. La directiva `NgForm`, que es la que intercepta el
evento `submit` nativo y llama a `preventDefault()` para que Angular pueda
manejarlo con `(ngSubmit)`, solo está disponible cuando el componente
importa `FormsModule` (standalone components no heredan directivas de
ningún módulo que no esté en su propio `imports`, a diferencia de los
módulos clásicos de Angular). Sin `NgForm`, el clic disparaba
`registrarMarcacion()` igualmente —la función sí corría, la petición sí
salía y el backend sí la aceptaba— pero **también** el navegador ejecutaba
el envío nativo del `<form>`, que sin `action` ni `method` declarados
navega por GET a la URL actual: una recarga completa de la SPA. Como el
token de sesión vive **solo en memoria** (DEC-108, nunca en el navegador,
a propósito), esa recarga lo borra sin ningún error visible, y el guardia
de rutas devuelve a `/acceso`.

**Por qué no se vio antes.** Es el único formulario del módulo M05 que usa
señales planas con `(input)` en vez de Angular Reactive Forms
(`formControlName`); todos los demás —`RegistrarNovedad`, `RadicarAusentismo`,
`FichaRapidaDeEmpleado`— importan `ReactiveFormsModule` porque usan
`[formGroup]`, así que `NgForm`/`FormGroupDirective` siempre estuvo
disponible en ellos. Este fue el único con un `<form (ngSubmit)>` «suelto»
sin el módulo de formularios detrás, y el compilador de Angular no lo marcó
como error en este proyecto (no usa `strictTemplates`, así que un enlace de
salida sin directiva que lo reclame no interrumpe el build).

**Corrección.** Se quitó el `<form>` y `(ngSubmit)` por completo:
el contenedor pasó a ser un `<div>` con la misma clase para conservar el
estilo, y el botón cambió a `type="button"` con `(click)="registrarMarcacion()"`
—sin ninguna semántica de formulario nativo que el navegador pueda
interceptar—, mismo patrón que ya usan los diálogos de esta aplicación
(`DialogoConfirmacion` nunca envuelve su contenido en un `<form>`). Se
revisaron los otros 24 archivos del proyecto que usan `(ngSubmit)`: todos
importan `ReactiveFormsModule`, así que el defecto era exclusivo de este
archivo.

**Cómo se diagnosticó.** Con permiso explícito de Sofía, Claude se conectó
a su navegador (Claude en Chrome) e inició sesión él mismo con una cuenta
de prueba —nunca escribió su contraseña, ella inició sesión en la pestaña
que Claude abrió— y reprodujo la acción exacta dos veces: una en el panel
general de ausentismo (`FichaRapidaDeEmpleado`, que sí usa
`ReactiveFormsModule` y **no** falló) y otra en `/empleados/:id/calendario`
(que sí falló, reproduciendo el cierre de sesión al instante). Leer la red
y la consola del propio navegador —no capturas de pantalla sucesivas—
permitió ver que la petición HTTP nunca devolvía 401 y que el patrón
`[vite] connecting… / connected.` en la consola, justo después del clic,
correspondía a una recarga completa de página, no a un error del servidor.

**Verificado:** reproducido el defecto y luego la corrección, ambos en el
navegador real de Sofía contra su backend local: tras el arreglo,
«Marcación manual registrada (CU-054)» aparece en pantalla y la sesión
sigue activa. `tsc --noEmit` y `ng build` limpios. Sin prueba automatizada
nueva: el defecto es puramente de enlace de plantilla (el backend nunca
tuvo nada que ver), y este proyecto no tiene `TestBed` configurado para
pruebas de componentes Angular.

**Riesgo asumido.** Ninguno nuevo. Se documenta como recordatorio para
cualquier formulario futuro basado en señales planas (sin Reactive Forms):
o se importa `FormsModule` para que `(ngSubmit)` funcione de verdad, o se
evita `<form (ngSubmit)>` del todo y se usa `(click)` en un botón
`type="button"`, como quedó aquí.
