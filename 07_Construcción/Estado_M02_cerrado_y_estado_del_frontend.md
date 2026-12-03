# Estado de M02 (cerrado) y del frontend Angular

> **Documento histórico (nota del 12 nov 2026).** Es la fotografía de M02 a
> mediados de septiembre y no se actualiza más. El estado del proyecto está en
> `README.md` (raíz), `07_Construcción/recuca-app/LEEME.md` y
> `frontend/LEEME.md`; el de las decisiones, en `Indice_de_Decisiones.md`. Lo
> mismo vale para `Arranque_M02_Gestion_Empleados.docx`.

> **Aviso del 18 de septiembre, segunda tanda: la sección 3 (frontend) de este
> documento quedó desactualizada** el mismo 16 de septiembre, unas horas
> después de escrita — dos tandas ese día y una más el 18 construyeron el
> armazón, «Mi ficha» y las cuatro pantallas de solicitudes (CU-010 a CU-014),
> y esta sección no se volvió a tocar. En vez de parchear cada número a mano
> bajo presión de tiempo —que es exactamente el error que este documento
> mismo corrigió una vez (ver el siguiente párrafo)—, se deja señalado: **la
> fuente al día es `frontend/LEEME.md`**, actualizado en cada una de esas
> tres tandas. Un repaso completo de esta sección 3 contra `LEEME.md` queda
> pendiente.

**Fecha:** 16 de septiembre de 2026 · **Última corrida de pruebas verificada:**
10 de septiembre de 2026 (backend) · 16 de septiembre de 2026 (frontend, 18
pruebas, primera suite) · **282 pruebas de backend, 0 fallos, 0 errores**

Sustituye a `Estado_M02_tras_el_retiro_y_el_reingreso` (25 ago 2026), que quedó
obsoleto: declaraba «diez de dieciséis» y listaba como trabajo pendiente tres
casos de uso que ya están construidos y probados.

**Cómo se verificó este documento.** No se tomó de ningún documento previo: se
leyeron los informes de Surefire en `backend/*/target/surefire-reports/` y el
inventario de archivos del proyecto Angular. Advertencia metodológica para quien
repita la comprobación: **los resúmenes `.txt` de Surefire declaran «Tests run:
0» en las clases de dominio**, porque sus pruebas viven en clases `@Nested` y el
resumen de texto solo cuenta las del nivel exterior. El recuento real sale de
contar `<testcase>` en los `TEST-*.xml`. Fiarse del `.txt` da 210 pruebas en vez
de 282.

---

## 1. M02 · Gestión de empleados — dieciséis de dieciséis

| Caso de uso | Estado | Endpoint |
|---|:---:|---|
| CU-131 · Administrar el catálogo de cargos | ✅ | `GET/POST/PUT /api/empleados/cargos` |
| CU-132 · Administrar los catálogos paramétricos | ✅ | `/api/empleados/catalogos` |
| CU-007 · Registrar nuevo empleado | ✅ | `POST /api/empleados` |
| CU-008 · Editar información de un empleado | ✅ | `PUT /api/empleados/{id}` |
| CU-016 · Buscar y filtrar empleados | ✅ | `GET /api/empleados` |
| CU-018 · Consultar el histórico de retirados | ✅ | `GET /api/empleados?incluirRetirados=true` |
| CU-009 · Consultar la ficha completa | ✅ | `GET /api/empleados/{id}` |
| CU-010 · Consultar la información propia | ✅ | `GET /api/empleados/mi-ficha` |
| CU-017 · Registrar retiro | ✅ | `POST /api/empleados/{id}/retiro` |
| CU-127 · Registrar reingreso | ✅ | `POST /api/empleados/{id}/reingreso` |
| **CU-011 · Habilitar campos para actualización** | ✅ | `POST /api/solicitudes` |
| **CU-012 · Solicitar actualización de datos propios** | ✅ | `POST /api/solicitudes/propias` |
| **CU-013 · Aprobar o rechazar una solicitud** | ✅ | `POST /api/solicitudes/{id}/aprobacion` · `/rechazo` |
| **CU-014 · Actualizar los datos habilitados** | ✅ | `PUT /api/empleados/mi-ficha` |
| **CU-015 · Historial de auditoría del empleado** | ✅ | `GET /api/empleados/{id}/historial` |
| **CU-019 · Perfil sociodemográfico en Excel** | ✅ | `GET /api/empleados/perfil-sociodemografico` |

En negrita, los seis que el documento anterior daba por pendientes.

**M02 queda cerrado, y con él el bloque 1 del catálogo de casos de uso.**

## 2. Las pruebas

| Módulo Maven | Casos de prueba | Qué cubre |
|---|---:|---|
| `recuca-empleados` | 67 | Dominio y puertos de M02 |
| `recuca-seguridad` | 26 | Dominio de M01 |
| `recuca-compartido` | 4 | Catálogo de acciones auditables |
| `recuca-arranque` | 185 | Integración, seguridad web, arquitectura |
| **Total** | **282** | **0 fallos, 0 errores, 0 omitidas** |

Por nivel, comparado con la fotografía de agosto:

| Nivel | 25 ago | 10 sep |
|---|---:|---:|
| Dominio y aplicación | 82 | 97 |
| Arquitectura | 11 | 11 |
| Integración y web | 141 | 174 |
| **Total** | **234** | **282** |

Las clases que no existían en agosto y que sostienen el cierre del módulo:

| Clase | Pruebas | Cubre |
|---|---:|---|
| `SolicitudesDeM02Test` | 14 | CU-011 a CU-014, ciclo completo |
| `SolicitudDeActualizacionTest` | 15 | Dominio de la solicitud |
| `HistorialYPerfilDeM02Test` | 13 | CU-015 y el acceso a CU-019 |
| `LibroDePerfilSociodemograficoTest` | 4 | Generación del `.xlsx` con Apache POI |

`ReglasDeArquitecturaTest` sigue en 11 pruebas: los límites de Clean
Architecture no se relajaron para que entrara nada de esta tanda.

## 3. Frontend Angular — cinco pantallas menos que el backend

El proyecto vive en `07_Construcción/recuca-app/frontend/recuca-web/`. Existe
desde el 4 de septiembre. Angular 22.1 sin zone.js, tokens generados desde Figma
(DEC-107), token de sesión solo en memoria (DEC-108).

| Pantalla | Caso de uso | Estado |
|---|---|:---:|
| Inicio de sesión | CU-001 | ✅ |
| Cambio obligatorio de contraseña | CU-129 · RN-20 | ✅ |
| Recuperar contraseña | CU-128 | ✅ |
| Listado de empleados | CU-016 · CU-018 | ✅ |
| Ficha del empleado | CU-009 | ✅ |
| Crear empleado | CU-007 | ✅ |
| Editar empleado | CU-008 | ✅ |
| Registrar retiro | CU-017 | ✅ |
| Registrar reingreso | CU-127 | ✅ |
| Mi ficha | CU-010 | ✅ · sin verificación visual¹ |
| Solicitudes de actualización | CU-011 a CU-014 | ❌ · criterio acordado² |
| Historial de auditoría | CU-015 | ✅ construida el 21 sep · verificada en entorno aislado y **revisada a mano por Sofía contra su base local el 21 sep** (escritorio y 390 px, rango, rango invertido); comprobada además por API contra esa base por Claude (empleado 3); sin comprobar: más de 100 filas y el texto de «id inexistente» en pantalla (DEC-136 a DEC-140) |
| Descarga del perfil sociodemográfico | CU-019 | ✅ construida el 21 sep en `feature/cu-019` · comprobada por API contra la base local y en pantalla con la API simulada; **falta abrir el archivo en Excel** (DEC-142, DEC-143) |
| Administración de cargos | CU-131 | ✅ construida el 22 sep · comprobada por HTTP como `recuca_app` (21 pruebas) y en pantalla con API simulada · **revisada a mano por Sofía contra el backend real** (DEC-151) |
| Administración de catálogos | CU-132 | ✅ construida el 22 sep, los **diez** catálogos de DEC-080, agrupados por módulo · comprobada por HTTP como `recuca_app` y en pantalla con API simulada · **revisada a mano por Sofía contra el backend real** (DEC-151, DEC-152) |
| Gestión de cuentas de acceso | CU-003 · CU-130 · CU-006 | ✅ construida el 21 sep · comprobada por API contra el backend real y en pantalla con API simulada · **revisada a mano por Sofía en el navegador contra el backend real** (DEC-145, DEC-146) |
| Consulta de la bitácora | CU-005 | ✅ construida el 21 sep en `feature/cu-005-bitacora` (DEC-148 a DEC-150) · comprobada por HTTP como `recuca_app` y en pantalla con API simulada · **revisada a mano por Sofía en el navegador contra el backend real el 22 sep** (confirmó el rechazo de rangos de más de un año y los filtros) · exportar (FA-01) fuera de este ciclo |

¹ El conector de Chrome no se conectó en ninguna de las dos sesiones que lo
intentaron (14 y 16 de sep): nadie ha visto todavía el armazón ni «Mi ficha»
renderizados, ni la barra inferior a 390 ni a 360 px —el ancho exacto para el
que existe DEC-104—, ni el indicador de entrada activa con sus tres señales.
Verificado en cambio contra el backend real: sesión completa con un empleado de
prueba ficticio (id 3, creado por `POST /api/empleados`, no el id 2, que es una
persona real), incluido el cambio de contraseña obligatorio; `GET /mi-ficha` y
`GET /solicitudes/propias` devolvieron exactamente lo esperado, y `GET
/api/empleados` respondió 403 con esa sesión.

² `Decisiones_DEC-115_a_DEC-121` (DEC-116 a DEC-120): el análisis de diseño de
las cuatro pantallas está hecho y decidido, no solo conversado. Falta
construirlas.

Los componentes reutilizables viven en `paginas/empleados/ficha-compartida/`
(`campos-de-ficha`, `ficha-form`), en `compartido/dialogo-confirmacion/` (DEC-114)
y, desde esta tanda, en `compartido/armazon/` (DEC-115) y `nucleo/solicitudes.ts`
(espejo de `SolicitudControlador`, recurso REST propio); los patrones de tabla,
de ficha y de lista de cambios viven en `estilos/_base.scss`, para que las
pantallas que faltan no copien nada.

**El desfase sigue siendo el hecho central de este documento.** El backend
expone M02 completo; la aplicación cubre ocho de dieciséis casos de uso —no
nueve: **el conteo anterior de esta misma sección estaba mal** (contaba «Mi
ficha» como si ya sumara, cuando la tabla de arriba la marcaba esqueleto).
Corregido en esta revisión, junto con los ocho CU que sí están: 007, 008, 009,
016, 017, 018, 127 y, desde hoy, 010. Los ocho que faltan —011 a 015, 019, 131,
132— son todos de lectura, de administración de catálogo, o de las cuatro
solicitudes cuyo criterio ya está decidido (nota ² arriba) pero sin pantalla.

## 4. Orden recomendado para cerrar el frontend de M02

1. ~~**Retiro y reingreso (CU-017, CU-127).**~~ **Construido el 14 de
   septiembre de 2026.** Con ellos RRHH ya puede cerrar el ciclo de vida
   completo de un empleado desde la interfaz: alta, edición, retiro y
   reingreso. Detalle en `frontend/LEEME.md` y en
   `Decisiones_DEC-111_a_DEC-114`.
2. ~~**Armazón por rol y «Mi ficha» real (CU-010).**~~ **Construido el 16 de
   septiembre de 2026**, primera mitad de la tanda de solicitudes. Es el
   bloque que estrena el rol empleado: primera navegación real de la
   aplicación (DEC-115) y primera pantalla diseñada desde 390 px (DEC-103).
   Sin verificación visual — ver la nota ¹ de la sección 3. Detalle en
   `frontend/LEEME.md` y en `Decisiones_DEC-115_a_DEC-121`.
3. **Solicitudes de actualización (CU-011 a CU-014).** El criterio de diseño
   ya está decidido (DEC-116 a DEC-120, `Decisiones_DEC-115_a_DEC-121`); falta
   construir las cuatro pantallas. Es lo único que impide que un empleado
   corrija un dato de su ficha sin pasar por CU-008 del administrador (RN-02).
4. ~~**Cargos y catálogos (CU-131, CU-132).**~~ Construidas y revisadas a
   mano por Sofía contra el backend real el 22 sep (DEC-151, DEC-152) — ver
   la tabla de arriba.
5. **Historial (CU-015) y descarga del perfil (CU-019).** Los dos son lectura y
   ninguno bloquea la operación diaria.

## 5. Deuda abierta

Heredada, sin cambios en esta revisión:

- **Deuda de DEC-084:** los asientos de éxito de M01 distintos del de CU-004
  siguen escribiéndose en transacción propia.
- **Cuatro suscriptores pendientes de `EmpleadoRetirado`** —M03, M05, M14,
  M15—. La regla ya está escrita en `ReaccionesDeSeguridad`: **sí** capturan sus
  excepciones, al revés que el de seguridad.
- **`tipoContratoVigente` llega siempre nulo** hasta que exista M04. El filtro
  por tipo de contrato del listado queda sin efecto hasta entonces.
- **Cifrado de datos sensibles:** evaluar el paso de pgcrypto a AES-GCM en la
  aplicación (DEC-087).

Detectada en esta revisión:

- **`recuca-app/LEEME.md` declaraba el frontend como «pendiente»** en sus líneas
  15 y 33, diez días después de que existiera. **Corregido**, con una nota de
  estado que apunta a este documento.
- **`frontend/LEEME.md` iba una tanda por detrás:** su tabla de estado no
  incluía crear ni editar empleado. **Corregido.**
- **El bloque de cuenta de acceso de CU-009 muestra solo `estado` y
  `yaInicioSesion`**, porque es lo que expone el puerto `AccesoDelEmpleado`. No
  hay ninguna decisión que excluya el rol y el bloqueo a propósito: es una
  limitación del contrato, no un criterio. Conviene decidirlo explícitamente
  antes de construir la gestión de cuentas.
- **Choque de numeración en el registro de decisiones**, resuelto en
  `Decisiones_DEC-103_a_DEC-110`: **cuatro números estaban asignados dos veces**
  (DEC-097 a DEC-100). Dos frentes simultáneos —el backend de M02 y el diseño en
  Figma— numeraban cada uno desde su último documento, sin verse. La serie de
  diseño se renumeró a 103-107. El índice
  `Indice_de_Decisiones` existe para que no se repita — renombrado el 16 de
  septiembre: el rango en el nombre caducaba en cada tanda.
- **El registro consolidado `Decisiones.md` se quedó en DEC-081** (21 ago). Las
  treinta y tres posteriores viven solo en extractos por tanda.

Detectada al construir el retiro y el reingreso (14 de septiembre):

- **`RUTA_FICHA_POR_CODIGO`/`RUTA_FICHA_POR_RESTRICCION` estaban duplicadas**,
  casi idénticas, en `crear-empleado.ts` y `editar-empleado.ts`. Al construir
  el reingreso —que dispara los mismos códigos de error de la ficha— se
  unificaron en `ficha-form.ts`, de donde las tres pantallas las importan.
  **Corregido.**
- **`editar-empleado.ts` tenía dos entradas muertas** en su tabla de errores
  (`EXPEDICION_ANTERIOR_AL_NACIMIENTO`, `EXPEDICION_FUTURA` y la restricción
  `ck_empleado_expedicion`), residuo de una copia de `crear-empleado.ts`:
  `PUT /{id}` no recibe el documento y nunca puede emitir esos códigos.
  **Corregido**, al extraer la tabla compartida.
- **`.cambios` (la lista de campos modificados de la confirmación) vivía como
  CSS local de `editar-empleado.scss`.** La confirmación del reingreso
  necesitaba la misma lista; se movió a `_base.scss`. **Corregido.**

Detectada al construir el armazón y «Mi ficha» (16 de septiembre):

- **La sección 3 de este mismo documento declaraba «nueve de dieciséis» casos
  de uso cubiertos, y el número estaba mal desde la tanda anterior**: contaba
  «Mi ficha» como cubierta mientras la tabla, dos líneas arriba, la marcaba
  esqueleto. El recuento correcto era siete de dieciséis. **Corregido**, junto
  con la actualización a ocho de dieciséis que trae «Mi ficha» real.
- **`App` no tenía ninguna navegación**, para ningún rol: `<router-outlet>`
  suelto, sin botón de cerrar sesión fuera de `/inicio`. No es una omisión de
  esta tanda ni de una anterior — es el estado del proyecto desde el 4 de
  septiembre, nunca antes señalado en este documento porque nadie había
  necesitado construir una segunda pantalla para el rol empleado. **Corregido**
  con el armazón (DEC-115).

## 6. Preguntas abiertas resueltas en esta tanda

**¿Dónde vive el contrato de tipos entre las plantillas y el mapeo de la
ficha?** El 14 de septiembre, el registro de empleado fallaba con
`TypeError: s.trim is not a function`: el mapeo asumía que todo campo llega como
texto y recibía un número. El fallo dejaba la pantalla muda, sin mensaje, porque
la excepción ocurría antes de cualquier petición. **Resuelto como DEC-111**, el
mismo día: la plantilla garantiza el tipo —ningún control de la ficha usa
`type="number"`— y el ayudante de mapeo queda como defensa en profundidad, no
como la garantía principal. Aplicado de inmediato en `campos-de-ficha.html`
(`salarioBase`, `personasACargo`, `ingresosAdicionales`), que el reingreso
reutiliza sin cambios.

**¿Qué parte de CU-017 queda sin cubrir por no existir M03?** Los documentos
del retiro (carta, liquidación) no tienen cargador: `PeticionDeRetiro` no los
acepta. **Resuelto como DEC-112**: la pantalla pide observaciones de texto (lo
único que el backend persiste) y declara la carga de documentos como pendiente
de CU-021 (M03), con el mismo tratamiento visual que el resto de bloques
pendientes de la ficha — no se omite ni se simula.

**¿Desde dónde se dispara el reingreso?** CU-127 paso 1 empieza en una
búsqueda de cédula, no en la ficha. **Resuelto como DEC-113**: dos puntos de
entrada — la acción en la ficha del retirado y el panel de CU-007 FA-02 en el
alta — hacia la misma pantalla, sin duplicar lógica.

## 7. Cierre de la tanda del 16 de septiembre (armazón + CU-010)

Sesión cerrada a mitad de camino, a propósito: el armazón y «Mi ficha» quedaron
construidos y verificados contra el backend real; las cuatro pantallas de
solicitudes (CU-011 a CU-014) quedaron con el criterio de diseño decidido pero
sin construir. Las siete preguntas que se resolvieron —una sobre el propio
armazón, seis sobre cómo construir las solicitudes— están en
`Decisiones_DEC-115_a_DEC-121`, y resumidas aquí para quien retome sin abrir
ese documento primero:

**¿Cómo dimensionar el armazón sin rediseñar toda la navegación de una vez?**
Resuelto como **DEC-115**: entradas por las rutas que existen hoy (dos para el
administrador, una para el empleado), no las catorce del sistema de diseño
completo. Crece de a una línea cuando exista la pantalla siguiente.

**¿Cómo traducir entre el código snake_case del catálogo de metadatos y las
rutas camelCase del formulario compartido, que CU-014 necesita para saber qué
controles habilitar?** Resuelto como **DEC-116**: la tabla `RUTA_DE_CAMPO`,
construida y protegida por prueba de exhaustividad. Se comprobó que no es
derivable por convención —`contacto_emergencia_*` y `talla_*` no siguen una
transformación regular— así que se mantiene a mano, a propósito.

**¿Puede un empleado tener más de una solicitud vigente a la vez?** Sí —DEC-098
prohíbe compartir campo, no pluralidad—. Resuelto como **DEC-117**: toda
pantalla que muestre solicitudes las trata como lista.

**¿Cómo abre el empleado una solicitud propia concreta, si `GET
/solicitudes/{id}` exige rol administrador?** Resuelto como **DEC-118**:
filtrando por id en el cliente desde `GET /solicitudes/propias`, que ya
devuelve la lista completa. No se añade ruta nueva al backend por esto.

**¿Un componente de selección de campos por pantalla, o uno compartido?**
Resuelto como **DEC-119**: uno solo, para CU-011 y CU-012 —piden exactamente el
mismo catálogo—, agrupado por las seis categorías reales del Anexo D
(`CampoDto.grupo`), no por la reagrupación visual «Seguridad social».

**¿Dónde vive la acción de CU-011, y bajo qué condición se muestra?** Resuelto
como **DEC-120**: en `ficha-empleado.html`, junto a retiro y reingreso,
condicionada a `f.editable && f.cuentaDeAcceso !== null` — cita literal de la
precondición del caso de uso («el empleado está activo y tiene cuenta»), no un
criterio inventado.

**¿«Mis solicitudes» debía anticipar los botones de CU-012/CU-013/CU-014?**
Resuelto como **DEC-121**, y no: la sección muestra el historial sin ninguna
acción. Mismo criterio que DEC-112 aplicó a los documentos del retiro y DEC-115
a las entradas de navegación — no se pinta lo que no lleva a ninguna parte.
