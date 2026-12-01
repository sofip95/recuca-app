# Frontend

La aplicación Angular 22 vive en **`recuca-web/`**. Creada el 4 de septiembre de
2026; al 12 de noviembre cubre los ocho módulos del ciclo (M01, M02, M03, M04
simplificado, M05, M07, M11, M14) y M15. La tabla «Estado» dice qué pantalla
cubre cada caso de uso.

```bash
cd recuca-web
npm install
npm start          # http://localhost:4200
```

El detalle está en `recuca-web/README.md`. Lo esencial:

- **Angular 22.1, sin zone.js.** El andamiaje lo generó `ng new`, así que las
  versiones están resueltas y `package-lock.json` viene incluido.
- **El proxy evita CORS en desarrollo.** `proxy.conf.json` reenvía `/api` al
  backend en el 8080, de modo que el navegador no cruza orígenes.
- **El token vive solo en memoria** (DEC-108): nada en `localStorage`. Al
  recargar la página hay que volver a autenticarse; no es un defecto.
- **La sesión restringida se corta en el cliente** (DEC-109), con la guarda
  `exigeSesionPlena` (RN-20).
- **Los mensajes de error los pone el servidor** (DEC-110): el cliente muestra
  el `ProblemDetail` que llega y solo redacta texto propio cuando no hay
  respuesta.
- **Los estilos salen de Figma** (DEC-107). `src/estilos/_tokens.scss` se generó
  desde las variables del archivo de diseño. No se edita a mano.
- **Los patrones de tabla y de ficha viven en `_base.scss`.** El listado de
  empleados (CU-016) trae `.panel` / `.tabla` / `.marca` / `.paginacion`; la
  ficha (CU-009) trae `.datos-grid` / `.dato` / `.tarjeta--pendiente`; CU-014
  trae `.ficha--por-solicitud`. Son clases base para que las pantallas que
  siguen no copien nada.
- **Los formularios comparten componente.** `paginas/empleados/ficha-compartida/`
  contiene `campos-de-ficha` (los campos del Anexo D), `ficha-form` (el mapeo
  entre formulario y petición, las tablas `RUTA_FICHA_POR_CODIGO` /
  `RUTA_FICHA_POR_RESTRICCION` de errores del servidor, `RUTA_DE_CAMPO` y
  `habilitarSoloLosCampos`) y `ficha-de-prueba` (la ficha del Anexo D que
  comparten las dos suites que la necesitan). Los usan crear, editar,
  reingresar y atender.
- **Ningún control de la ficha usa `type="number"`** (DEC-111): la plantilla
  garantiza que el tipo declarado (`string`) sea real en tiempo de ejecución,
  en vez de confiar en que el mapeo tolere lo que llegue.
- **El diálogo de confirmación es un componente propio**, no `confirm()` del
  navegador: `compartido/dialogo-confirmacion/` (DEC-114).
- **El armazón de navegación** (`compartido/armazon/`, DEC-115) es el segundo
  componente fuera de `paginas/`: barra lateral o inferior según ancho, con
  solo las rutas que existen hoy. Reemplaza el `<router-outlet>` suelto que
  tenía `App` hasta el 16 de septiembre.
- **El armazón es el dueño del desplazamiento** (DEC-130). Tiene altura
  definida y `overflow: hidden`, así que la página **no** se desplaza: lo hace
  `.armazon__contenido`. Ninguna pantalla debe llamar a `window.scrollTo`; para
  subir tras un envío existe `subirAlPrincipio()` en
  `compartido/armazon/desplazamiento.ts`.
- **Las solicitudes de actualización tienen servicio propio**,
  `nucleo/solicitudes.ts`, espejo de `SolicitudControlador`: no cuelga de
  `Empleados` porque `/api/solicitudes` es un recurso REST distinto de
  `/api/empleados`. La lectura del 409 `SOLICITUD_EN_CURSO` también vive ahí
  (`conflictoDeSolicitud()`). `GET` y `PUT /mi-ficha` (CU-010, CU-014) siguen
  en `Empleados`, que es donde vive ese recurso.
- **El selector de campos de las solicitudes** (`compartido/selector-de-campos/`,
  DEC-119, DEC-122) es el tercer componente fuera de `paginas/`: lo usan CU-011
  y CU-012, agrupado por las seis categorías reales del Anexo D.
- **Las cargas asíncronas comparten `EstadoDeCarga`** (DEC-191): descarta una
  respuesta que llega después de que el usuario ya navegó a otro `:id`, el
  defecto de DEC-131 que antes se corregía pantalla por pantalla.
- **Un servicio por módulo del backend en `nucleo/`**: `documental.ts`,
  `contratos.ts`, `ausentismo.ts`, `asistencia.ts`, `biblioteca.ts`,
  `notificaciones.ts`, `firma.ts`, además de los de M01/M02.
- **El rol empleado lee `seleccionables`, nunca `valores`** (DEC-127).
  `/catalogos/{codigo}/valores` y `/cargos` son **solo de administrador**; a un
  empleado le responden 403. Los métodos de `Empleados` lo dicen en su Javadoc,
  porque el nombre no lo delata.

## Estado

> **Al 12 de noviembre de 2026 todas las pantallas de esta tabla están
> revisadas a mano por Sofía en el navegador contra su backend real**,
> incluido M15 de punta a punta. Donde una fila dice «sin revisión manual de
> Sofía todavía», es el texto de la fecha en que se construyó y esa
> condición ya se cumplió. `ng build` limpio y **146 pruebas en 14 archivos**
> (`ng test`, 23 nov). Los reportes de M13 (DEC-204) son del 17 nov y Sofía
> todavía no los revisó. Las pantallas de M09 (DEC-205) son del 23 nov y se
> verificaron en vivo en Edge con Sofía entre el 23 nov y el 1 dic, todas.
> La consulta de cada vínculo cerrado (CU-018, DEC-207) es del 1 dic.

| Pantalla | Caso de uso | Estado |
|---|---|---|
| Inicio de sesión | CU-001 | Construida |
| Cambio obligatorio de contraseña | CU-129, RN-20 | Construida |
| Recuperar contraseña | CU-128 | Construida |
| Listado de empleados | CU-016 · CU-018 | Construida |
| Ficha del empleado | CU-009 | Construida · 1 dic: tarjeta «Vínculos laborales cerrados» (activos que reingresaron y retirados), con enlace a la consulta de cada uno; reemplaza al marcador «CU-018, pendiente de construcción» (DEC-207) |
| Vínculo laboral cerrado | CU-018 paso 5 y FA-01 · CU-017 FA-01 | 1 dic (DEC-207): `/empleados/:id/vinculos/:periodoId`, en modo consulta: fechas y motivo del retiro, contratos (con descarga), documentos (enlace a versiones y descarga), novedades y capacitaciones de ese vínculo, nada del vigente (RN-13) · en el vínculo que cerró el retiro de un retirado, «Cargar documento» · comprobada por HTTP como `recuca_app` (`PeriodosCerradosComoAplicacionTest`, 6 pruebas) · `ng build` y `ng test` limpios · **verificada en vivo en Edge el 1 dic**: #2 y #3 (reingresados), carga de una carta en el vínculo cerrado del #48 (retirado), con su auditoría y sus versiones |
| Crear empleado | CU-007 | Construida |
| Editar empleado | CU-008 | Construida |
| Registrar retiro | CU-017 | Construida |
| Registrar reingreso | CU-127 | Construida |
| Mi ficha | CU-010 | Construida · verificada visualmente el 18 sep · 1 dic: se quitó la tarjeta «Documentos · Módulo pendiente de construcción · M03», que quedó junto a «Mis documentos» (DEC-207) |
| Generar solicitud de actualización | CU-011 | Construida |
| Solicitar actualización de datos propios | CU-012 | Construida |
| Bandeja y resolución de solicitudes | CU-013 | Construida · **estuvo bloqueada contra el backend real hasta el 18 sep, 2.ª tanda** |
| Actualizar los datos habilitados | CU-014 | Construida · verificada visualmente el 18 sep · **guardar con cambios estuvo bloqueado contra el backend real hasta el 18 sep, 2.ª tanda** |
| Historial de cambios del empleado | CU-015 | Construida el 21 sep · verificada visualmente (1366 y 390 px) en un entorno aislado contra PostgreSQL 18 real con `recuca_app` · **revisada a mano por Sofía contra su base local el 21 sep** (escritorio, 390 px, rango y rango invertido) · comprobada además por API contra esa base por Claude (empleado 3); sin comprobar: más de 100 filas y el texto de «id inexistente» en pantalla (DEC-136 a DEC-140) |
| Descargar el perfil sociodemográfico | CU-019 | Construida el 21 sep · comprobada por API contra la base local (200, `.xlsx` válido, nombre, conteo, 409, auditoría) y en pantalla a 1366 y 390 px **con la API simulada** · **sin abrir el archivo en Excel** · sin datos que distingan los dos alcances (DEC-142, DEC-143) |
| Cuenta de acceso: crear y restablecer contraseña | CU-003 · CU-130 | Construida el 21 sep, como acciones de la tarjeta de la ficha · comprobada por API contra el backend real (empleado ficticio) y en pantalla a 1366 y 390 px **con la API simulada** · **revisada a mano por Sofía en el navegador contra el backend real el 21 sep** · el correo se corrige por CU-008 (DEC-145, DEC-146) |
| Roles y permisos | CU-006 | Construida el 21 sep · solo consulta · comprobada en pantalla con la API simulada y contra la respuesta real de roles · revisada a mano por Sofía contra el backend real (DEC-146) |
| Bitácora de auditoría | CU-005 | Construida el 21 sep en `feature/cu-005-bitacora` · comprobada por HTTP como `recuca_app` (20 pruebas), por API contra la base local y en pantalla con la API simulada · **revisada a mano por Sofía en el navegador contra el backend real el 22 sep** (confirmó el rechazo de rangos de más de un año y los filtros) (DEC-148 a DEC-150) |
| Cargos | CU-131 | Construida el 22 sep · comprobada por HTTP como `recuca_app` (21 pruebas, junto con catálogos) y en pantalla a 1366 y 390 px con la API simulada · **revisada a mano por Sofía contra el backend real el 22 sep** (DEC-151) |
| Catálogos paramétricos | CU-132 | Construida el 22 sep, los **diez** catálogos de DEC-080 agrupados por módulo (M02 / otros) · comprobada por HTTP como `recuca_app` y en pantalla con la API simulada · **revisada a mano por Sofía contra el backend real el 22 sep** (DEC-151, DEC-152) |
| Tipos de documento (M03) | CU-020 | Construida el 22 sep, primera pantalla de M03 · comprobada por HTTP como `recuca_app` (12 pruebas, módulo `recuca-documental` nuevo) · `tsc`/`ng test`/`ng build` limpios · **sin revisión manual de Sofía todavía** (sin credencial de sesión disponible en esta conversación) (DEC-155 a DEC-157) |
| Cargar documento (M03) | CU-021 | Construida el 22 sep, primer archivo real del sistema · formato validado por el contenido, no por el nombre (Arquitectura.md §6) · comprobada por HTTP como `recuca_app` (9 pruebas, subiendo bytes con firmas reales de PDF/JPG/PNG/DOCX) · `tsc`/`ng test`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-158) · 1 dic: con `?vinculo=` carga en el vínculo que cerró el retiro de un retirado, la carta y la liquidación de CU-017 FA-01 (DEC-207) |
| Solicitudes de carga de documento (M03) | CU-022 a CU-025 | Construidas el 22 sep, ciclo completo (habilitar, pedir, resolver, atender) espejo del de M02 · `GET /{id}` admite al propio titular, a diferencia de M02 (DEC-118) · comprobadas por HTTP como `recuca_app` (16 pruebas) · `tsc`/`ng test`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-159) |
| Retirar, corregir vencimiento y consultar documentos (M03) | CU-026 a CU-029 | Construidas el 22 sep, cierra la gestión de documentos salvo el proceso programado (CU-030) · tarjeta «Documentos» en la ficha (retirar con motivo, enlaces a corregir vencimiento y versiones), sección «Mis documentos» en `mi-ficha` · nuevo puerto compartido `RegistroDeAvisosDeVencimiento` (CU-029 paso 6) · comprobadas por HTTP como `recuca_app` (21 pruebas) · `tsc`/`ng test`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-160) · 27 nov: en las versiones, el origen `FIRMA_DIGITAL` se muestra como «Copia firmada, guardada al completarse la firma digital» (DEC-206) |
| Verificación automática de vencimientos (M03) | CU-030 | Construida el 23 sep, **cierra M03 del todo** · primer trabajo programado del sistema (`@Scheduled`, 6 a. m.) · escotilla operativa `POST /verificaciones-de-vencimiento` para forzarla y para probarla por HTTP · marca «Vencido» añadida en la ficha y en «Mis documentos» (no existía en ningún lado hasta ahora) · comprobada por HTTP como `recuca_app` (4 pruebas) · `tsc`/`ng test`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-161) |
| Contratos: registrar, renovar, historial, terminar y verificar vencimientos (M04) | CU-031, CU-032, CU-033, CU-037, CU-038 | Construidas el 23 sep, **M04 simplificado completo** (DEC-097: sin CU-034/035/036, dependen de la firma de M15) · módulo backend `recuca-contratos` nuevo · tarjeta «Contratos» en la ficha (registrar, renovar y terminar, historial completo, marca «Vencido») · `@Scheduled` compartido con M03 (`VerificacionDeVencimientosProgramada`) · comprobadas por HTTP como `recuca_app` (16 pruebas) · `tsc`/`ng test`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-162) · **14 oct: «Registrar» y «Renovar» ganan un archivo opcional** (el documento real del contrato, V18, mismo patrón que M15) · botón «Descargar documento» en la tarjeta cuando aplica · compilación/ArchUnit/`ng build` limpios, **prueba de integración HTTP sin ejecutar (Docker Desktop apagado en esta máquina)**, **V18 no desplegada todavía** (DEC-189) |
| Bandeja de notificaciones y configuración de anticipación (M14) | CU-119, CU-120, CU-121 | Construidas el 23 sep, **M14 completo, sin huecos conocidos desde DEC-164** · módulo backend `recuca-notificaciones` nuevo · CU-119 conecta los tres puertos que ya estaban «PENDIENTE M14» (M01 seguridad, M03 CU-030, M04 CU-037) **y, desde DEC-164 el mismo día, el ciclo de solicitudes de M02 (CU-011 a CU-014) y M03 (CU-022 a CU-025)**; M05/M09/M10 quedan para cuando se construyan · entrada «Notificaciones» en el armazón con indicador de pendientes (FA-03), entrada «Anticipación de alertas» solo administrador · sin enlace al elemento de origen desde la bandeja (brecha deliberada, ver `BandejaDeNotificaciones`) · sin correo real (`CorreoDeNotificacionPorRegistro`, solo registro: no hay infraestructura de correo en el proyecto; **desde el 23 nov hay correo real por SMTP, opcional**, DEC-205) · comprobadas por HTTP como `recuca_app` (13 pruebas de M14 + 2 sobre las suites de M02/M03) · `tsc`/`ng build`/`ng test` limpios (355 backend, 133 frontend) · **sin revisión manual de Sofía todavía, y sin probarse en un navegador real** (DEC-163, DEC-164) |
| Novedades y tiempos: radicar, registrar, aprobar/rechazar, incapacidades, soporte, saldo de vacaciones, calendario del empleado, marcación manual (M05) | CU-039 a CU-054 | Construidas el 23 sep, **M05 completo** · módulo backend `recuca-novedades` nuevo · tarjeta «Novedades y tiempos» en la ficha (historial, saldo, adjuntar soporte inline) · formulario combinado para registrar novedad/incapacidad · calendario mensual del empleado con marcación manual inline · «Radicar ausentismo» en `mi-ficha` (sin listado de solicitudes propias: el backend no expone ese `GET` al titular, a diferencia de M03) · de paso, DEC-165 cierra un hueco de RN-14 que llevaba abierto en M03 desde que el módulo existe (las solicitudes de carga nunca se cancelaban al retirar) · comprobadas por HTTP como `recuca_app` (23 pruebas nuevas, 378 en total) · `tsc`/`ng build` limpios · **sin `ng test` en las pantallas nuevas** · marcación manual verificada a mano por Sofía y por Claude contra el backend real, con un defecto encontrado y corregido (DEC-168) (DEC-165, DEC-166) |
| Panel general de ausentismo: calendario mensual, indicadores, solicitudes pendientes, consolidado y buscar-y-registrar un empleado inline (M05) | CU-042, CU-047, CU-048, CU-053, + CU-040/044/045/049/054 inline | Construido el 24 sep tras la primera revisión de M05 en el navegador real de Sofía, **reemplaza** las tres pantallas de arriba (`PanelDeAusentismo`, `BandejaSolicitudesDeAusentismo`, `ConsolidadoGeneral`, `ResolverSolicitudDeAusentismo`) por una sola en `/ausentismo` · endpoint nuevo `GET /calendario-general` (`ConsultarCalendarioGeneralMensual`) trae en una consulta todas las novedades aprobadas del mes con nombre resuelto · cuadrícula de 7 columnas con un contador por día, detalle de quién falta al hacer clic · indicadores y consolidado atados al mismo mes visible · `FichaRapidaDeEmpleado` (buscar por cédula → historial, saldo, registrar novedad/incapacidad, marcación manual, todo sin navegar) · comprobado por HTTP como `recuca_app` (1 prueba nueva) y `tsc`/`ng build` limpios · **sin `ng test`, sin revisión manual de Sofía todavía, sin probarse en un navegador real** (DEC-167) |
| Enviar documento a firma (M15) | CU-122 | Construida el 13 oct · punto de entrada manual/genérico mientras CU-034/035/036 (M04) no existan (DEC-097) · busca empleados por cédula/nombre (como CU-042) y resuelve el `cuentaAccesoId` de cada uno al agregarlo como firmante, con `Cuentas.porEmpleado` (endpoint nuevo, ver abajo) · Reactive Forms · `tsc`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-185, DEC-186) · **14 oct: reconstruida con tres modos** para decir de qué documento se trata antes de enviarlo (Catálogo → aparece en «Documentos» de la ficha, Contrato → vinculado a un contrato real, Otro → solo etiqueta), con un buscador de «dueño del documento» separado del de firmantes; el documento queda guardado como copia propia de Recuca en los tres casos (V17) (DEC-188) · **14 oct: si el contrato elegido ya tiene su propio archivo (V18), pregunta en pantalla si usarlo o subir uno distinto** (DEC-189) |
| Plantillas de contrato y «Generar documento» en la ficha (M04) | CU-034, CU-036 | Construidas el 13 nov (DEC-201, DEC-202) · pantalla «Plantillas de contrato» en el menú: alta de un Word con marcas `{{campo}}`, lista de campos disponibles, versión nueva, descargar el Word, desactivar · en la tarjeta «Contratos» de la ficha, «Generar documento» para un contrato vigente: elige la plantilla, muestra qué dato falta (FE-02) o si la conversión falló (FE-03), y después dice desde qué plantilla y versión se generó · la marca de firma (pendiente, firmado, rechazado con motivo) en contratos y documentos (DEC-200) · `ng build` y pruebas limpias · **sin revisión manual de Sofía todavía** |
| Evidencia de trazabilidad de una solicitud de firma (M15) | CU-124 | Construida el 13 oct, por id de solicitud (lo entrega la pantalla de envío o el panel de abajo) · sin acciones: la firma ocurre en OpenSign, esta pantalla solo refresca lo que el sondeo programado (cada 5 min) ya trajo · `tsc`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-186) · **14 oct: botón «Descargar documento»** (la copia propia de Recuca, V17; 404 si es anterior a esa migración) (DEC-188) · **27 nov: «Descargar firmado» y «Descargar original (sin firma)»** cuando el sondeo ya guardó el PDF firmado; mientras no, un aviso lo explica (DEC-206) |
| Mis firmas (M15) | CU-124 FA-03 | Construida el 13 oct, en `mi-ficha` · sin id en la ruta (DEC-089): sale de la sesión · el backend no distingue cuál firmante es «yo» en la respuesta (el frontend no conoce su propio `cuentaAccesoId`), así que lista todos los firmantes de cada solicitud sin resaltar ninguna fila como propia · `tsc`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-186) |
| Mapeo de identidad biométrica y sincronización con Hik-Connect (M07) | CU-058 · CU-057 | Construida el 30 sep a partir del wireframe de Figma (DEC-181, DEC-184), en `/asistencia/mapeo-de-identidad`: identificadores pendientes con «Resolver», asignar y reasignar (FA-02), tabla de empleados con su identificador, botón para sincronizar · **5 nov: un solo dispositivo activo por empleado** (DEC-192) · revisada por Sofía |
| Horas de entrada y salida en el calendario del empleado (M07) | CU-059 (parte visible) | En el calendario del empleado: empareja entrada/salida por día, en hora de Colombia, «--» si falta un lado (DEC-179); desfase de una hora corregido el 19 oct (DEC-190) |
| Biblioteca documental: listado y explorar carpeta (M11) | CU-107 a CU-110 | Construidas en octubre (DEC-190), en `/biblioteca` y `/biblioteca/carpetas/:id`: crear, renombrar, desactivar bibliotecas; subcarpetas, mover, retirar y **restaurar** carpetas; subir, versionar, descargar y restaurar versiones de archivo · sin exportar/importar carpetas completas (CU-109 FA-03/FA-04) · revisada por Sofía |
| Firmas de un empleado, en su ficha (M15) | CU-124 | Sección «Firmas» de la ficha (`firmas-del-empleado`): resuelve la cuenta del empleado (sin cuenta es un estado neutro, no un error) y lista lo que firmó o debe firmar |
| Corregir el periodo de prueba (M04) | CU-031/CU-032 ampliados | Construida el 9 nov (DEC-195), en `/empleados/:id/contratos/:contratoId/periodo-de-prueba`: corregir la duración o quitarla, reiniciando los avisos · «Registrar» y «Renovar» contrato ganan los campos de periodo de prueba · verificada en vivo por Sofía |
| «Otro» al cargar y al solicitar un documento (M03) | CU-021 · CU-022 · CU-024 | 5 y 9 nov (DEC-191, DEC-193): nombre libre en vez de tipo del catálogo; el nombre de la solicitud sale de una sola función compartida (`nombreDeTipoDeSolicitud`) |
| Caracterización de ausentismo RGH-008 (M05) | — (formato propio de Recuca) | 5 nov (DEC-196): botón de descarga en el panel general de ausentismo, por año · el tipo `SANCION_DISCIPLINARIA` aparece en los formularios de novedad (DEC-191) |
| Panel de solicitudes en curso (M15) | — (vacío de seguimiento, sin CU propio) | Construido el 13 oct: hasta entonces la única forma de ver una solicitud era conociendo de antemano su id · lista lo `PENDIENTE_DE_FIRMA` (endpoint nuevo `GET /api/firma/solicitudes`), con enlace a la evidencia de cada una y botón «Enviar a firma» · reemplazó la entrada de navegación «Enviar a firma» por «Solicitudes de firma» · `tsc`/`ng build` limpios · **sin revisión manual de Sofía todavía** (DEC-187) |
| Reportes de asistencia y de ausentismos (M13) | CU-116 · CU-117 | 17 nov (DEC-204): entrada «Reportes» del administrador, con dos pestañas en `/reportes/asistencia` y `/reportes/ausentismos`; las dos abren con el mes en curso · CU-116: por empleado activo, días con marcación y días cubiertos, con una columna por cada tipo que aparece en el periodo, totales por cargo opcionales (FA-01) y enlace al calendario del empleado abierto en el mes del reporte (el calendario acepta `?mes=`) · CU-117: filtros por tipo, estado, cargo, área y cédula, «solo causa médica» (FA-01) e «incluir periodos laborales anteriores» (RN-13); totales y distribución por causa (FA-02) solo de las aprobadas; aviso expreso si no hay novedades (FE-01); detalle en la misma pantalla con el código de enfermedad y los soportes para descargar (descarga auditada) · **sin botón de exportar** (CU-118-A no se construye) · `nucleo/reportes.ts` con 6 pruebas de sus funciones puras · comprobado por HTTP como `recuca_app` (`ReportesComoAplicacionTest`, 10 pruebas) · verificado en vivo por Claude el 18 nov en Edge con los empleados #3 y #47 (cifras contrastadas contra la base); el reporte anterior ya no queda visible bajo un error de rango (corregido y verificado ese día), y «incluir periodos anteriores» verificado con el #48, un empleado de prueba retirado · **sin revisión manual de Sofía todavía** |
| Capacitaciones (M09): planes SST y Talento Humano, programar, actividad, sesión, externas, inducciones | CU-071 a CU-083 | 23 nov (DEC-205): entrada «Capacitaciones» del administrador con cuatro pestañas (`/capacitaciones/plan/SST`, `/capacitaciones/plan/TALENTO_HUMANO`, `/capacitaciones/externas`, `/capacitaciones/inducciones`) · el plan muestra el porcentaje de ejecución por sesiones con su periodo (año, trimestre o mes) y los grupos ejecutadas/pendientes/vencidas (CU-083), y la cuadrícula anual actividad × mes (CU-072) · `/capacitaciones/actividades/nueva` programa con público, meses y ventana del QR, con vista previa de destinatarios (CU-071) · `/capacitaciones/actividades/:id`: sesiones, reprogramar meses (FA-02), destinatarios y el editor del cuestionario versionado (CU-076) · `/capacitaciones/sesiones/:id`: fecha y QR para proyectar o imprimir, regenerar (CU-073), convocar y cada envío con su resultado por bandeja y correo, reenviar (CU-074), asistentes con origen y quiz y convocados ausentes (CU-078), registro manual de varios (CU-079), evidencias y observaciones (CU-080) · externas con certificado general o individual y «Cargar como documento» (CU-081 FA-02) · inducciones con examen nativo, resultados, pendientes y registro presencial (CU-082) · botón «Ejecutar tarea diaria» (escotilla) · `nucleo/capacitaciones.ts` con 7 pruebas de sus funciones puras · comprobado por HTTP como `recuca_app` (`CapacitacionesComoAplicacionTest`, 26 pruebas) · **verificada en vivo en Edge el 23 y el 30 nov**: programar, fecha y QR, convocar y reenviar con correo real, registro manual, evidencias y observaciones, externa con certificado general, inducción con su resultado |
| Mis capacitaciones, confirmar con el QR, quiz e inducción (M09) | CU-075 · CU-077 · CU-082 | 23 nov (DEC-205): «Mis capacitaciones» en el menú del empleado y del administrador (`/mis-capacitaciones`) · el QR abre `/capacitaciones/asistencia/:codigo`; sin sesión, el inicio de sesión vuelve ahí (`?volverA=`, solo rutas internas, también tras el cambio obligatorio de contraseña) · quiz en `/mis-capacitaciones/quiz/:asistenciaId` sin la respuesta correcta, con las faltantes señaladas · inducción en `/mis-capacitaciones/inducciones/:id`: el examen se abre después de abrir el contenido · **verificada en vivo en Edge el 30 nov** como el #47: QR sin sesión → inicio de sesión → vuelta a confirmar, quiz de 100 y de 50 (bajo el mínimo), «ya consta» al reabrir, inducción presentada con 100 |
| Tarjeta «Capacitaciones» en la ficha (M09) | CU-078 FA-01 | 23 nov (DEC-205): sesiones a las que asistió (con origen y quiz), externas e inducciones; solo el periodo vigente salvo que se pidan los anteriores · **verificada en vivo en Edge el 1 dic** con el #47: dos sesiones (QR con quiz 100, manual con quiz 50), la externa y la inducción; el enlace lleva a la sesión · 1 dic: con `periodoLaboralId` muestra un solo vínculo, sin la casilla (CU-018, DEC-207) |
| Restablecer la contraseña desde el correo | CU-128 pasos 5 a 10 | 23 nov (DEC-205): `/acceso/restablecer?token=`, la pantalla que faltaba ahora que el enlace sale por correo real · muestra los incumplimientos de la política · **verificada en vivo en Edge el 1 dic** con el #47: enlace por correo a la EAM, contraseña nueva, inicio de sesión, aviso de contraseña modificada por correo; token marcado como usado y auditoría `RECUPERACION_SOLICITADA`/`RECUPERACION_COMPLETADA` |

**M15 (Firma Digital) usa OpenSign autoalojado (Docker), no Viafirma** (DEC-185):
con un proveedor sin webhooks, el estado de una solicitud solo se actualiza
cuando el sondeo programado la revisa, cada 5 minutos — ninguna pantalla de
arriba tiene una acción para «marcar como firmado». Probado en vivo el envío
de un contrato real a un empleado de prueba, con el correo de invitación
capturado en MailHog. **Confirmado por Sofía el 12 nov: el sondeo detecta la
firma real hecha de punta a punta desde estas pantallas.** El panel
`/firma/solicitudes` tiene dos pestañas, «En curso» (por omisión) y «Todas»
(`GET /api/firma/solicitudes/todas`), y «Enviar a firma» admite orden
secuencial de firmantes (DEC-190).

**El ciclo de solicitudes de actualización (CU-011 a CU-014) quedó cerrado en
el cliente el 18 de septiembre, y en el sistema completo unas horas después,
en una segunda tanda ese mismo día.** No es la misma afirmación: «cerrado en el
cliente» era cierto del código Angular y, sin la segunda tanda, habría sido
falso leído como «cerrado» a secas — `POST /aprobacion`, `POST /rechazo`
(CU-013) y `PUT /mi-ficha` con cambios (CU-014) fallaban con 500 contra
Postgres con los privilegios reales de `recuca_app` (un defecto real de
persistencia, no del modelo de privilegios; corregido y verificado en
`Decisiones_DEC-132_a_DEC-134`, DEC-132). Quedan fuera, con backend ya probado:
**M01 y M02 quedan con frontend completo.** El orden en que se construyeron los
últimos está en `Estado_M02_cerrado_y_estado_del_frontend`.

`ng build` y `ng test` compilan y pasan sin errores ni avisos: **129 pruebas en 11
archivos** (`nucleo/bitacora.spec.ts` 30, `ficha-form.spec.ts` 18, `nucleo/historial.spec.ts` 17,
`atender-solicitud.spec.ts` 15, `compartido/selector-de-campos/agrupacion.spec.ts`
10, `nucleo/solicitudes.spec.ts` 7, `nucleo/interceptores.spec.ts` 7,
`nucleo/descargas.spec.ts` 7, `nucleo/perfil-sociodemografico.spec.ts` 6,
`listado-empleados/descargar-perfil.spec.ts` 5, `nucleo/cuentas.spec.ts` 7). Medido el 21 sep, en Windows, con `bitacora.spec.ts` ya añadido (la rama `feature/cu-005-bitacora`).

### CU-005 · bitácora de auditoría (21 sep)

Entrada «Bitácora» del menú del administrador → `seguridad/bitacora` (DEC-148 a DEC-150).
Sin diseño de Figma: sigue el patrón de CU-015 y usa sus mismos tipos (`AsientoDeHistorial`,
`PaginaDeHistorial`). La forma y las reglas del endpoint **no se supusieron**: las fija
`BitacoraComoAplicacionTest` (20 pruebas, por HTTP y como `recuca_app`), que antes no existía:
ninguna prueba llamaba a la ruta. Lo que conviene saber antes de tocarla:

- **Cada consulta escribe su propio asiento** (`BITACORA_CONSULTADA`), y lo hace después de
  leer. Si `hasta` lo deja dentro del rango, desplaza las páginas. Por eso `hasta` se fija con la
  **hora del servidor** (cabecera `Date` de `GET /api/seguridad/yo`), no con el reloj del
  navegador: con el navegador 4 ms adelantado el asiento ya cayó dentro del rango (DEC-150).
- Se abre con los últimos 7 días y admite hasta 366; un rango mayor, invertido o futuro **no se
  consulta** (FE-02), porque cada consulta deja un asiento.
- El «usuario» de un asiento es rol + número de cuenta, sin nombre (DEC-138); «Ver solo este
  usuario» lo aplica como filtro (DEC-149). `SESION_INICIADA` se escribe sobre la entidad
  `cuenta_acceso`, no `sesion`: el filtro «entidad» es la entidad afectada.
- Las 37 acciones del backend y las 8 entidades están fijadas; `bitacora.spec.ts` falla si el
  backend añade una acción sin etiqueta. **Exportar (FA-01) queda fuera** de este ciclo.
- Verificada en pantalla **con la API simulada** (Edge headless, 1280 y 390 px, 37
  comprobaciones). **Sin verificar contra el backend real en el navegador.**

### CU-015 · historial de cambios (21 sep)

Botón «Historial de cambios» en la ficha —también en la de un retirado— →
`empleados/:id/historial`. La forma del JSON **no se supuso** (DEC-065): se fijó
con `HistorialComoAplicacionTest`, por HTTP y como `recuca_app` (DEC-140), y los
asientos de `nucleo/historial.spec.ts` están copiados de su respuesta real. Lo
que conviene saber antes de tocarla:

- `valorAnterior`/`valorNuevo` llegan como **texto con JSON** y sus claves
  dependen de la acción; `jsonb` las reordena. `cambiosDe()` las une y las
  ordena para leerlas (DEC-139).
- El historial trae también los asientos de **cuenta y acceso** de la persona
  (inicios de sesión, cambio de contraseña, accesos rechazados). No se ocultan;
  el filtro por tipo de cambio los aísla (DEC-139).
- Cargo y catálogos: **nombre actual**, con nota al pie (DEC-137). Quién actuó:
  por rol, respaldo y origen, sin nombre (DEC-138).
- Los filtros se aplican al pulsar «Aplicar» porque **cada consulta queda
  auditada** (DEC-068); página de 100. `hasta` se envía como el inicio del día
  siguiente (el backend lo trata como exclusivo). Con empleado basta una fecha
  (DEC-136).

### Sobre la verificación visual (leer antes de fiarse de ella)

**El 18 de septiembre hubo verificación visual por fin, y encontró tres
defectos.** Van tres tandas —retiro/reingreso el 14, CU-011 a CU-013 el 16— en
las que el conector de Chrome no conectó; el 18 tampoco. Lo que funcionó fue
otra vía: **renderizar la aplicación compilada en Chromium sin interfaz, con
sesión de empleado real** —se llena el formulario de CU-001, porque el token
vive en memoria y no hay atajo por almacenamiento— **y `/api/**` interceptado
con datos ficticios con la forma de los tipos de `nucleo/`**.

Se renderizaron a 1440 y 390 px: el armazón, «Mi ficha», y los cuatro estados de
CU-014 (solicitud vigente, FE-01 no vigente, no encontrada, y la confirmación
del paso 7). Cero errores de consola. Se comprobó además, midiendo en el DOM, que
de los 35 campos del Anexo D quedan editables **exactamente** los de la
solicitud y los otros 30 deshabilitados.

**Qué NO demuestra esta primera vuelta.** Los contratos contra el backend real:
aquí `/api/**` estaba interceptado con datos ficticios. Ver la segunda vuelta,
más abajo.

**Los tres defectos que encontró**, detallados en
`Decisiones_DEC-127_a_DEC-131`:

1. **CU-010 mostraba `#3` en lugar de «Soltero»** en los nueve campos de
   catálogo, desde que se construyó: pedía la vía de administrador y el 403 se
   descartaba en silencio (DEC-127).
2. **La barra inferior no quedaba fija a 390 px** (el defecto anotado el 16 de
   septiembre). La causa era `min-height: 100vh` en el armazón, no la barra
   (DEC-130).
3. **`window.scrollTo` dejó de funcionar en siete pantallas** al corregir el
   punto 2, sin error ni aviso: tras guardar, el usuario se quedaba mirando la
   mitad del formulario (DEC-130).

A eso se suma un cuarto, propio de la tanda y encontrado igual: **CU-014 no
recargaba al cambiar de solicitud** porque leía el `snapshot` de la ruta
(DEC-131).

Los tres primeros compilaban y ninguno lanzaba un error. Es la moraleja que
conviene no perder: en este proyecto, **compilar y pasar las pruebas no es haber
mirado la pantalla**.

### La segunda vuelta: contra el backend real (18 de septiembre, 2.ª tanda)

Con el empleado de prueba (id 3, cuenta activa; **nunca el id 2, que es una
persona real**), se ejercieron de verdad `POST /aprobacion`, `POST /rechazo` y
`PUT /mi-ficha` con cambios — lo que la primera vuelta no había podido tocar.
**Las tres fallaban con 500** (`permission denied for table solicitud_campo`):
un defecto real de persistencia en `SolicitudAdaptador.guardar()`, corregido y
reverificado la misma tanda — detalle completo, con el porqué y las dos
salidas que deliberadamente no se tomaron, en `Decisiones_DEC-132_a_DEC-134`
(DEC-132). Tras el arreglo, las tres responden 200 y las filas de
`solicitud_campo` quedan con el mismo `ctid`/`xmin` de antes: cero escrituras
de más, no un permiso nuevo.

De paso, esta segunda vuelta volvió a pasar por Chromium sin interfaz —el
conector de Chrome no conectó por cuarta tanda seguida— pero esta vez con
`puppeteer-core` apuntando al Edge ya instalado en la máquina
(`C:\Program Files (x86)\Microsoft\Edge\...`), sin descargar un Chromium
propio, para reconfirmar DEC-127 y DEC-129 con datos reales del servidor (no
simulados): los nueve campos de catálogo de «Mi ficha» siguen mostrando nombre,
y en «Atender solicitud» exactamente los campos habilitados de una solicitud
real quedan sin `disabled`. **Un tropiezo que vale la pena dejar escrito,
porque ya costó dos tandas seguidas**: tras el login, que ya deja al empleado
en `/mi-ficha`, un `page.goto()` de más hacia esa misma ruta **recarga la SPA
entera** y con ella se pierde el token —vive solo en memoria, DEC-108—; la
página vuelve a verse "vacía" sin ningún error que lo explique. La regla es
navegar **solo** dentro de la SPA una vez iniciada la sesión —clics en enlaces
reales, o esperar a que el propio login redirija— y nunca con `page.goto()`
salvo la primera carga de `/acceso`.

También se confirmó, ejerciéndolo y no solo leyéndolo, que `EMPLEADO_RETIRADO`
de `ActualizarDatosPropios` es inalcanzable por HTTP: retirar al empleado de
prueba y reusar su token dio **401**, no 409 — el cierre de sesión de CU-004
llega primero. Documentado como DEC-134 para que nadie vuelva a intentar
reproducirlo por esta vía.

**Lo que esta segunda vuelta no pudo cerrar: una prueba de integración conectada
como `recuca_app`.** Las 282 pruebas del backend corren como `recuca_migracion`
(`GRANT ALL`), que es por lo que este defecto nunca había aparecido en la
suite — ver DEC-133. Construir esa prueba necesita Docker (no disponible en
esta sesión) o la contraseña del superusuario `postgres` para crear una base
`recuca_prueba` aislada (`GUIA_DESDE_CERO.md` §B.1); ninguna de las dos estaba
al alcance en esa sesión.

### La tercera vuelta: la prueba conectada como `recuca_app` (18 de septiembre, 3.ª tanda)

Con Docker ya disponible, se construyó lo que DEC-133 había dejado diseñado
pero bloqueado: `BaseDeDatosDePruebasComoAplicacion` (contenedor propio de
Testcontainers, que crea `recuca_app` con `LOGIN` y contraseña ANTES de que
Flyway corra — el mismo paso que `GUIA_DESDE_CERO.md §B.1` documenta para
producción) y `SolicitudesComoAplicacionTest`, que repite bajo `recuca_app`
real las tres vías que DEC-132 corrigió —aprobar, rechazar, atender con
cambios— y comprueba en cada una que las filas de `solicitud_campo`
conservan su `ctid`. **3/3 en verde**, y la suite completa del backend queda
en **213/213**, sin fallos. Detalle completo en DEC-135.

Un detalle que costó un intento: la limpieza entre pruebas no puede usar el
`JdbcTemplate` inyectado —va conectado como `recuca_app`, que no tiene
`DELETE` en la bitácora ni en las tablas de solicitud por RN-19/C6, así que
intentarlo con él falla con el mismo `permission denied` que la prueba existe
para ejercer—. La limpieza corre por una conexión JDBC aparte, con el
superusuario del contenedor.

El criterio de DEC-133 —cada módulo de escritura cierra con una prueba
`recuca_app`— sigue abierto para los módulos que vengan; esta vuelta cierra
el *cómo*, con un patrón ya probado, no la obligación de repetirlo cada vez.

---

El listado (`/empleados`) abre solo con activos (RN-04); la casilla «Incluir
retirados» activa CU-018. Los filtros de RF-EMP-06 —cargo, área, turno y tipo de
contrato— se combinan y rebuscan solos. El filtro por tipo de contrato queda sin
efecto hasta que M04 (contratos) exista: `tipoContratoVigente` llega nulo en
cada fila. Contra un backend apagado, la pantalla muestra el aviso de siempre.

La ficha (`/empleados/:id`) muestra el catálogo completo del Anexo D. Los id de
catálogo (turno y los ocho sociales) se resuelven a nombre con
`/catalogos/{codigo}/valores` —que incluye los desactivados, a diferencia de
`seleccionables`, y que esta pantalla sí puede pedir porque es de
administrador— y el cargo con `/cargos`; todo se cachea por sesión. Documentos,
contratos, novedades, firmas y capacitaciones ya están construidos. Hasta el 23
nov el bloque de capacitaciones (M09) se dibujaba como «pendiente de
construcción», a partir de `bloquesPendientesDeConstruir`; desde DEC-205 es la
tarjeta real «Capacitaciones» y esa lista llega vacía. Retirado → modo consulta con fecha y motivo (FA-01);
reingresado → solo el vínculo vigente, con nota a CU-018 (FA-02); id inexistente
→ «no encontrado», no un error técnico (FE-01).

El retiro (`/empleados/:id/retiro`, solo si el empleado está activo) sigue los
pasos de CU-017 al pie de la letra: fecha y motivo → `GET
/retiro/previsualizacion` (paso 4, no decorativo) → diálogo de confirmación
propio, con lo que se va a cancelar → `POST /retiro` → resultado con el
detalle de las cancelaciones. No ofrece cargar documentos: `PeticionDeRetiro`
no los acepta, son de M03 y se cargan después con CU-021 contra el vínculo ya
cerrado (DEC-112); la pantalla lo dice, no lo oculta.

El reingreso (`/empleados/:id/reingreso`, solo si está retirado) reutiliza el
formulario completo de la ficha —`PeticionDeReingreso.ficha` es obligatoria,
paso 3: «actualiza los datos de registro»— precargado con lo que la persona
tenía antes de retirarse. Dos puntos de entrada, la misma pantalla (DEC-113):
la acción en la ficha del retirado, y el panel de CU-007 FA-02 cuando el alta
detecta que la cédula ya existe en el histórico.

## El ciclo de solicitudes de actualización (CU-011 a CU-014)

Sigue el criterio de DEC-116 a DEC-121, lo que la construcción del 16 de
septiembre añadió en DEC-122 a DEC-126, y lo que la del 18 añadió en
DEC-127 a DEC-131.

**CU-011** (`/empleados/:id/solicitud-de-actualizacion`) se abre desde la ficha
solo si el empleado está activo y tiene cuenta, y lo vuelve a comprobar al
cargar; su FE-01 resalta los campos en conflicto y enlaza la solicitud
existente.

**CU-012** (`/mi-ficha/solicitar`) pide campos y motivo, y deja claro que la
solicitud nace pendiente y todavía no habilita nada.

**CU-013** es una bandeja (`/solicitudes`, entrada del armazón del
administrador) y una pantalla por solicitud (`/solicitudes/:id`) que aprueba o
rechaza con el diálogo propio; una solicitud que no está pendiente se muestra en
modo consulta.

**CU-014** (`/mi-ficha/solicitudes/:id`) es la única vía por la que el empleado
modifica su ficha (RN-02). Cuatro cosas que conviene tener claras antes de
tocarla:

- **La solicitud se resuelve filtrando `GET /solicitudes/propias` en el
  cliente** (DEC-118): `GET /api/solicitudes/{id}` exige rol administrador y no
  existe ninguna ruta por la que el empleado consulte una propia por id. Una
  solicitud ajena y una inexistente dan lo mismo —«no encontrada»—, igual que
  responde el servidor, y por el mismo motivo: nadie averigua qué solicitudes
  existen probando identificadores.
- **Se envía la ficha entera, no solo lo habilitado.** El servidor calcula el
  diferencial y comprueba que todo lo cambiado esté habilitado (FE-02). De ahí
  que los campos en consulta sean controles **deshabilitados** —`getRawValue()`
  los incluye— y no marcado distinto (DEC-129).
- **El valor actual de un `<select>` se conserva aunque `seleccionables` no lo
  traiga** (DEC-128). Sin eso, un valor desactivado se enviaría como `null`, el
  servidor lo leería como un cambio, y rechazaría la petición con
  `CAMPO_NO_HABILITADO` sobre un campo que el empleado tiene en consulta.
- **Guardar sin cambiar nada no consume la solicitud.** Lo decide el servidor
  —abrir el formulario y pulsar guardar es un accidente frecuente, no una
  actualización— y manda el texto en `aviso`; la pantalla lo muestra tal cual
  (DEC-110).

«Mi ficha» (`/mi-ficha`) es la primera pantalla del rol empleado y la primera
diseñada desde 390 px (DEC-103). Es de solo lectura por completo (RN-02): el
mismo Anexo D de `ficha-empleado`, con `FichaPropia` —un tipo distinto de
`FichaCompleta` (DEC-089), sin periodos cerrados ni cuenta de acceso—, más una
sección «Mis solicitudes» con el historial de `GET /solicitudes/propias`, la
acción «Solicitar actualización» (CU-012) y **«Atender» en cada solicitud
vigente** (CU-014). Las dos acciones se añadieron al existir su pantalla, no
antes (DEC-121). «Atender» va **por solicitud** y no una vez en la sección: un
empleado puede tener varias vigentes a la vez mientras no compartan campo
(DEC-117).

Dos puntos de trazabilidad que conviene tener claros:

- **«Seguridad social» es una reagrupación visual del frontend, no un grupo del
  Anexo D.** El Anexo D define 6 grupos (`IDENTIDAD`, `MEDICA_EMERGENCIA`,
  `LABORAL`, `SOCIAL`, `INFORMACION_DE_VIDA`, `TALLAS`) y `RespuestaDeFicha` los
  respeta. EPS, ARL, fondo de pensión y caja de compensación están dentro de
  `LABORAL`; la pantalla los muestra en una sección propia solo por
  legibilidad. CU-011 a CU-014 operan sobre la categoría `LABORAL` real.
- **El bloque de cuenta de acceso muestra `estado` y `yaInicioSesion`, y nada
  más, porque es todo lo que expone el puerto `AccesoDelEmpleado`.** El rol y el
  estado de bloqueo no están en ese contrato. No hay ninguna decisión
  documentada que los excluya a propósito de CU-009: es una limitación del
  contrato actual.

De los 42 campos del Anexo D, **23 son habilitables por solicitud**. No lo son
el número de documento (RN-01), el correo (RF-USR-01), los cuatro derivados de
RN-21, ni —esto sorprende— cargo, turno, género, etnia y discapacidad. Cinco de
los 23 sí son `<select>` de catálogo, y ahí vive DEC-128.

## Preguntas resueltas

**¿Dónde vive el contrato de tipos entre plantilla y mapeo?** El 14 de
septiembre, CU-007 fallaba con `TypeError: s.trim is not a function`: un ayudante
de `ficha-form` asumía que todo campo llega como texto y recibía un número. La
excepción ocurría antes de la petición, así que la pantalla quedaba muda.
Resuelto como **DEC-111**: la plantilla garantiza el tipo (ningún control de la
ficha usa `type="number"`); el ayudante de mapeo queda como defensa en
profundidad. Protegido desde el 16 de septiembre por `ficha-form.spec.ts`.

**¿Cómo se fija la barra inferior a 390 px?** Cuestión abierta del 16 de
septiembre, resuelta como **DEC-130**: no era la barra, era `min-height: 100vh`
en el armazón. El contenedor pasa a tener altura definida y el desplazamiento
vive en el contenido.

**¿Por qué `aprobar`, `rechazar` y guardar con cambios respondían 500 contra el
backend real?** Resuelto como **DEC-132**: `SolicitudAdaptador.guardar()`
reasignaba los campos de la solicitud en cada guardado, también cuando no
cambiaban; Hibernate programaba un `DELETE` sobre `solicitud_campo` que
`recuca_app` no tiene por RN-19/criterio C6. Se corrigió asignando los campos
solo al crear, con una guardia que falla fuerte si alguna vez se intentara
cambiar el alcance de una solicitud existente.

**¿Es alcanzable `EMPLEADO_RETIRADO` en CU-014 por HTTP?** No — **DEC-134**: el
cierre de sesión del retiro (CU-004, RN-11) responde 401 antes de que la
petición llegue al caso de uso. Comprobación defensiva, documentada para que
nadie la busque de nuevo sin salida.

## Lo que sigue

0. ~~**M01 y M02, frontend completo**~~ — la última pieza, cargos y catálogos
   (CU-131, CU-132), se construyó el 22 sep (DEC-151 a DEC-153), agrupando los
   **diez** catálogos de DEC-080 por módulo. Comprobado por HTTP como `recuca_app`
   y en pantalla con la API simulada; **revisada a mano por Sofía contra el
   backend real el mismo día** (sin defectos; no detalló los casos).
   Antes: cuentas de acceso (CU-003, CU-130, CU-006, DEC-145/146) y bitácora
   (CU-005, DEC-148 a DEC-150), las dos revisadas a mano por Sofía contra el
   backend real. Ojo: el backend responde `avisoEnviado: true` aunque no se
   envíe ningún correo de verdad — **actualizado el 23 sep tras DEC-163**: ya
   no es que M14 no exista (existe, y desde DEC-163 la notificación interna sí
   llega a la bandeja del administrador), es que el proyecto no tiene
   infraestructura de correo (`CorreoDeNotificacionPorRegistro`, solo
   registro). La pantalla de cuentas sigue sin fiarse de `avisoEnviado`.

1. ~~Una prueba de integración conectada como `recuca_app`~~ — **hecho el 18 de
   septiembre, 3.ª tanda**: `BaseDeDatosDePruebasComoAplicacion` y
   `SolicitudesComoAplicacionTest`, 3/3 en verde, suite completa 213/213. Ver
   DEC-135. El criterio de DEC-133 —cada módulo de escritura, no solo
   M02— sigue abierto para los módulos que vengan.
2. ~~**CU-015**~~ — **construido el 21 sep** (DEC-136 a DEC-140), verificado
   en un entorno aislado y **revisado a mano por Sofía contra su base local el
   mismo día**. Su hallazgo del «tope de un año» en el rango era un backend que
   cargaba un jar viejo (DEC-141), no un defecto de CU-015: resuelto, y
   repetida la prueba con más de un año carga sin error. Además Claude lo
   comprobó por API contra la base local con el empleado 3 (forma del JSON,
   «solo desde/hasta», más de un año, rango invertido 409, id inexistente 404,
   paginación y filtro por acción). Sin comprobar: paginación de más de 100
   filas y el texto de la pantalla ante un id inexistente.
3. ~~**CU-019**~~ — **construido el 21 sep** en la rama `feature/cu-019` (DEC-142 y
   DEC-143). Comprobado por API contra la base local y en pantalla con la API
   simulada; **falta abrir el archivo descargado en Excel** (lo hace Sofía) y
   comprobarlo con datos que distingan los dos alcances (la base local tiene 3
   empleados, ninguno retirado).
4. ~~**La deuda de DEC-131**~~ — **cerrada el 21 sep**. Quedaba una sola pantalla,
   `editar-empleado`, y ya se suscribe a `paramMap` como las otras cinco. Comprobada
   en el navegador con una API simulada y dos empleados ficticios: con el código
   anterior, al cambiar de `:id` el formulario seguía mostrando al primer empleado y
   «Guardar» enviaba el `PUT` al primero. Sin prueba automatizada (el proyecto no
   usa `TestBed`) ni contra el backend real.
5. ~~Las dos cuestiones abiertas de `Decisiones_DEC-122_a_DEC-126`~~ — **respondidas
   el 21 sep**, leyendo el backend: `campos-habilitables` **nunca** ofrece el correo
   (es `habilitable_por_solicitud = false`, y el servidor rechaza pedirlo a mano con
   409 `CAMPO_NO_HABILITABLE`, comprobado en vivo), y `accionSugerida` tiene un solo
   valor, `CONSULTAR_SOLICITUD` (leído del código, no provocado en vivo).
6. **M03 (Gestión documental) arrancó el 22 sep** con CU-020 (DEC-155 a
   DEC-157): catálogo de tipos de documento, módulo backend `recuca-documental`
   nuevo. **CU-021 (cargar documento) construido el mismo día** (DEC-158):
   primer archivo real del sistema, `AlmacenDeArchivos` local (DEC-155),
   formato validado por contenido (Arquitectura.md §6). **CU-022 a CU-025
   (ciclo de solicitudes de carga) construidos el mismo día** (DEC-159): espejo
   del ciclo de M02, con `GET /{id}` accesible al propio titular (a diferencia
   de M02, DEC-118) para que CU-023 no necesite el filtrado en el cliente que
   CU-014 sí necesita. **CU-026 a CU-029 (retirar, corregir vencimiento,
   documentos propios, versiones históricas) construidos el mismo día**
   (DEC-160): nuevo puerto compartido `RegistroDeAvisosDeVencimiento` para el
   paso 6 de CU-029, listo para cuando exista CU-030. **CU-030 (verificación
   automática de vencimientos) construido el 23 sep** (DEC-161): primer
   trabajo programado (`@Scheduled`) del sistema entero, con una escotilla
   operativa manual y una marca «Vencido» que hasta ahora no existía en
   ningún lado del frontend. **M03 queda cerrado del todo** (CU-020 a
   CU-030). **M04 simplificado construido el mismo 23 sep** (DEC-162):
   CU-031, CU-032, CU-033, CU-037 y CU-038, módulo backend
   `recuca-contratos` nuevo, `HitosDeAnticipacion` extraído a
   `recuca-compartido` (segundo consumidor real del motor de vencimientos),
   y `VerificacionDeVencimientosProgramada` —un solo `@Scheduled` que ahora
   llama a M03 y a M04—. Sin CU-034/035/036 (generar contrato desde
   plantilla, enviar a firma, administrar plantillas): dependen del flujo de
   firma de M15, fuera de alcance de este ciclo (DEC-097). Con esto, los dos
   primeros módulos del Bloque 2 (M03 y M04) quedan cerrados; sigue M14 →
   M05 → M11 (DEC-147).
7. **M14 (Notificaciones) construido el 23 sep** (DEC-163): módulo backend
   `recuca-notificaciones` nuevo, CU-119 (generar notificación por evento,
   subproceso sin pantalla propia), CU-120 (bandeja) y CU-121 (configurar la
   anticipación, hasta ahora codificada en `HitosDeAnticipacion.ESTANDAR`,
   ahora en `notificaciones.hito_anticipacion` y editable por el
   administrador). Conecta los tres puertos «PENDIENTE M14» que ya existían
   (M01, M03 CU-030, M04 CU-037) reemplazando sus adaptadores de solo
   registro por adaptadores reales que llaman a `GenerarNotificacionPorEvento`;
   dos literales de auditoría nuevos (`NOTIFICACION_GENERADA`,
   `NOTIFICACION_FALLIDA`) y uno más (`ANTICIPACION_CONFIGURADA`), ampliación
   del Anexo H documentada en la propia decisión, mismo mecanismo que
   DEC-073. El ciclo de solicitudes de M02/M03 y los productores futuros
   (M05, M09, M10) quedan sin conectar todavía: es trabajo pendiente, no un
   olvido (la propia decisión lo dice).
8. ~~El ciclo de solicitudes de M02/M03 sin conectar a M14~~ — **cerrado el
   mismo 23 sep** (DEC-164), a pedido de Sofía en vez de aplazarlo hasta M05:
   dos puertos nuevos duplicados, `NotificadorDeSolicitudes` (M02) y
   `NotificadorDeSolicitudesDeCarga` (M03), cada uno cubriendo las tres
   direcciones del ciclo (CU-011/CU-022 notifican al empleado habilitado,
   CU-012/CU-024 notifican al administrador que hay algo pendiente,
   CU-013/CU-025 notifican al empleado el desenlace). Sin literales nuevos
   del Anexo H: reutiliza los de DEC-163. M14 queda completo sin huecos
   conocidos entre los módulos ya construidos. Con esto se completa el orden
   de DEC-147; sigue M05.
9. **M05 (Novedades y Tiempos) construido el mismo 23 sep** (DEC-166): módulo
   backend `recuca-novedades` nuevo, catorce casos de uso (CU-039 a CU-054,
   sin CU-046 ni CU-050 —proyección sin código propio, DEC-033—). Un solo
   agregado (`NovedadDeAusentismo`) para radicar, registrar, aprobar,
   rechazar e incapacitar, mismo criterio que DEC-032. `asistencia.marcacion`
   (M07) se usa solo con el puerto diminuto mínimo que el calendario y la
   marcación manual necesitan, sin construir el sincronizador bloqueado por
   Hikvision. Nueve pantallas frontend, ninguna con prueba automática ni
   revisión visual todavía. De paso, **DEC-165** cierra un hueco de RN-14 que
   llevaba abierto en M03 desde que el módulo existe: las solicitudes de
   carga de documento nunca se cancelaban al retirar al empleado, pese a que
   el propio código ya lo anticipaba. Con esto, M05 queda completo; sigue
   M11 (Biblioteca Documental) según el orden de DEC-147.
10. **Panel general de ausentismo construido el 24 sep** (DEC-167), primera
    corrección tras la revisión de M05 en el navegador real de Sofía. Pidió
    fusionar el panel de indicadores, la bandeja de solicitudes y el
    consolidado en una sola pantalla con un calendario grande, las métricas
    ahí mismo, y buscar-y-registrar un empleado sin cambiar de pantalla; las
    tres pantallas separadas se retiraron. También reportó que registrar una
    marcación manual la desconectaba — hipótesis inicial de inactividad de
    sesión, descartada al persistir tras reiniciar todo. **Causa real
    encontrada y corregida el mismo 24 sep** (DEC-168): diagnosticado
    conectando Claude en Chrome a la sesión real de Sofía (con su permiso;
    ella escribió su propia contraseña) y reproduciendo la acción
    directamente. `CalendarioDeEmpleado` (la pantalla dedicada de calendario
    por empleado, NO el panel general nuevo) usaba `<form (ngSubmit)>` sin
    `FormsModule` importado — sin `NgForm`, el navegador ejecutaba también
    el envío nativo del formulario, recargando la SPA entera y perdiendo el
    token de sesión (vive solo en memoria, DEC-108). El backend nunca falló
    (la petición devolvía 201; el registro sí se guardaba, solo que la
    recarga inmediata no dejaba verlo). Corregido cambiando el botón a
    `type="button" (click)="registrarMarcacion()"`, sin `<form>` de por
    medio. Reproducido el defecto y verificada la corrección en el
    navegador real de Sofía.
11. **Calendario del propio empleado a color, construido el mismo 24 sep**
    (DEC-169): la misma cuadrícula visual del panel general (DEC-167) pero
    por empleado, con verde para los días con marcación y un color por
    tipo de novedad (`COLOR_TIPO_NOVEDAD`/`COLOR_ASISTENCIA`, nuevos en
    `nucleo/ausentismo.ts`), y ese mismo color junto al nombre del tipo en
    los tres `<select>` de registrar/radicar (`RegistrarNovedad`,
    `FichaRapidaDeEmpleado`, `RadicarAusentismo`). Verificado en el
    navegador real de Sofía; el color dentro del `<select>` desplegado no
    se pudo confirmar visualmente (limitación de las herramientas de
    automatización con listas nativas). A pedido explícito de Sofía, no se
    tocó qué tipos puede radicar el empleado (sigue solo vacaciones y
    permiso, RF-AUS-06).
12. **Revisión general de M05, dos defectos encontrados en vivo, el mismo
    24 sep** (DEC-170): a pedido de Sofía, revisión de todo lo construido
    antes de seguir con otro módulo. El «●» de DEC-169 resultó romper la
    búsqueda por teclado del `<select>` nativo (se quitó, el color se
    queda en el texto); y el historial de novedades mostraba lo más
    reciente al final por un `.reverse()` copiado de
    `ContratosDelEmpleado` sin comprobar que ese backend ordena al revés
    (se quitó en `AusentismoDelEmpleado` y `FichaRapidaDeEmpleado`; el
    backend de novedades ya entrega de más reciente a más antiguo).
    Probados también sin defectos nuevos: ajustar saldo, adjuntar soporte
    (archivo real) y consolidado general. Aprobar/rechazar y radicar como
    empleado quedaron sin probar en vivo — necesitan credenciales de una
    cuenta de empleado, que Claude no maneja.
13. **M07 cerrado el 30 sep y el 1 oct** (DEC-184, DEC-190): pantalla de mapeo
    de identidad y sincronización con Hik-Connect; **el 5 nov vuelve a un solo
    dispositivo por empleado** (DEC-192).
14. **M15 y M11 cerrados el 19 oct** (DEC-185 a DEC-190): cuatro pantallas de
    firma más la sección «Firmas» de la ficha, y las dos de la biblioteca.
15. **Ampliaciones de noviembre, a pedido de Sofía** (DEC-191 a DEC-196):
    «Otro» al cargar y al solicitar documentos, alerta de solicitud atrasada
    (sin pantalla: llega a la bandeja de notificaciones), periodo de prueba
    del contrato con su pantalla de corrección, `SANCION_DISCIPLINARIA` y la
    descarga de la caracterización de ausentismo RGH-008.
16. **Con esto, los ocho módulos del ciclo tienen su frontend completo y
    revisado** (confirmado el 12 nov). No queda ninguna pantalla pendiente
    dentro del alcance de DEC-097.
