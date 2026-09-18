# recuca-web · frontend de Recuca

Aplicación Angular 22 del Sistema de gestión de RRHH y SST. Cubre el frente de
acceso de M01 (CU-001, CU-128, CU-129) y el núcleo de la ficha de M02: el
listado y el histórico (CU-016, CU-018), la ficha completa (CU-009), el alta y
la edición (CU-007, CU-008), el retiro y el reingreso (CU-017, CU-127), la ficha
propia del empleado (CU-010) y el ciclo completo de solicitudes de actualización
de datos (CU-011 a CU-014).

El estado pantalla por pantalla, con lo que está verificado y lo que no, está en
`../LEEME.md`. Este archivo describe cómo está organizado el código.

## Puesta en marcha

```bash
cd frontend/recuca-web
npm install
npm start          # http://localhost:4200
```

`npm start` levanta el servidor de desarrollo con el proxy de `proxy.conf.json`
apuntando al backend en `http://localhost:8080`. Las peticiones salen a rutas
relativas (`/api/...`), así que el navegador nunca cruza orígenes y **no hace
falta configurar CORS para trabajar**.

Con el backend apagado la aplicación arranca igual; el formulario de acceso
mostrará «No se pudo contactar al servidor».

```bash
npm test           # 50 pruebas en 4 archivos (Vitest)
npm run build
```

## Cómo está organizado

```
src/
  estilos/
    _tokens.scss     Los tokens, GENERADOS desde las variables de Figma
    _base.scss       Los nueve estilos de texto y las piezas base compartidas
  entornos/
    entorno.ts       baseApi por entorno
  app/
    nucleo/
      sesion.ts          Tipos que reflejan el contrato del backend
      autenticacion.ts   Estado de sesión y operaciones de M01
      empleados.ts       Tipos y operaciones de /api/empleados
      solicitudes.ts     Tipos y operaciones de /api/solicitudes
      interceptores.ts   Token y traducción de ProblemDetail
      guardas.ts         Sesión, sesión plena (RN-20) y rol
    compartido/
      armazon/               Navegación por rol y dueño del desplazamiento
      dialogo-confirmacion/  El diálogo propio, no confirm()
      selector-de-campos/    Elegir campos, para CU-011 y CU-012
    paginas/
      acceso/            Las tres pantallas de acceso (fuera del armazón)
      inicio/            Marcador de posición del administrador
      empleados/         Listado, ficha, alta, edición, retiro, reingreso, CU-011
        ficha-compartida/  Los campos del Anexo D y el mapeo, compartidos
      mi-ficha/          La ficha propia (CU-010), CU-012 y CU-014
      solicitudes/       Bandeja y resolución (CU-013)
```

## Cinco decisiones que conviene no deshacer

**El token vive solo en memoria.** No está en `localStorage` ni en
`sessionStorage`: cualquier script inyectado en la página puede leer de ahí, y
este sistema maneja datos de salud bajo la Ley 1581 de 2012. El precio es que al
recargar hay que volver a autenticarse. Se paga a gusto. (DEC-108)

**La sesión restringida se corta en el cliente, no solo en el servidor.** Cuando
`POST /api/seguridad/sesiones` responde `debeCambiarContrasena: true`, la guarda
`exigeSesionPlena` lleva a la pantalla de cambio y no deja llegar a ninguna otra
(RN-20). El servidor ya rechaza el resto, pero una interfaz que muestre menús
que fallan al pulsarlos es una interfaz rota. (DEC-109)

**Los mensajes de error los pone el servidor.** El backend devuelve mensajes
genéricos a propósito donde detallar ayudaría a quien tantea el sistema —si un
correo existe, cuánto falta para que termine un bloqueo—. El cliente muestra lo
que llega y **no inventa** uno más específico. (DEC-110)

**El armazón es el dueño del desplazamiento.** `.armazon` tiene altura definida
y `overflow: hidden`, así que **la página no se desplaza**: lo hace
`.armazon__contenido`. Por eso `window.scrollTo` no sirve de nada dentro del
armazón —falla en silencio, que es cómo se descubrió— y para subir tras un envío
existe `subirAlPrincipio()` en `compartido/armazon/desplazamiento.ts`. (DEC-130)

**Las pantallas del rol empleado leen `seleccionables`, nunca `valores`.**
`/api/empleados/catalogos/{codigo}/valores` y `/api/empleados/cargos` llevan
`@PreAuthorize("hasRole('ADMINISTRADOR')")` y a un empleado le responden 403;
sus variantes `/seleccionables` no tienen restricción de rol. El nombre no lo
delata, así que el Javadoc de los cuatro métodos de `Empleados` lo dice.
(DEC-127)

## Los tokens no se editan a mano

`src/estilos/_tokens.scss` se generó desde las variables del archivo de Figma
«Recuca — Sistema de RRHH y SST». Si un color cambia, cambia primero en Figma y
se vuelve a exportar. Ningún componente declara un color literal: si un valor no
está en los tokens, la pregunta correcta no es qué hexadecimal usar sino qué
token falta.

## Los patrones compartidos

Las piezas visuales viven en `estilos/_base.scss`, no en los componentes, para
que las pantallas que siguen las hereden sin copiar nada:

- **Tabla** (listado de empleados, CU-016): `.panel`, `.panel__barra`, `.tabla`,
  `.celda-persona`, `.marca`, `.paginacion`.
- **Ficha** (CU-009): `.datos-grid`, `.dato`, `.tarjeta--pendiente`.
- **Formulario**: `.campo` y sus modificadores, `.rejilla`, `.interruptor`.
- **Ficha habilitada por solicitud** (CU-014): `.ficha--por-solicitud`, que
  distingue el campo editable del que está en consulta con tres señales a la vez
  —borde, peso y texto— y no solo con color.

Cada componente solo aporta su disposición de página.

Los tipos de `nucleo/` reflejan el contrato real del backend, no una
conveniencia del cliente: `empleados.ts` refleja `EmpleadoControlador`,
`RespuestaDeFicha` y los enumerados del dominio; `solicitudes.ts` refleja
`SolicitudControlador`; `sesion.ts`, M01. Si el backend cambia una forma, se
cambia ahí.

## Las pruebas

50 pruebas en 4 archivos, Vitest puro y sin `TestBed` donde no hace falta:

| Archivo | Pruebas | Qué protege |
|---|---:|---|
| `ficha-compartida/ficha-form.spec.ts` | 18 | El mapeo formulario ↔ `PeticionDeFicha`, la regresión de CU-007, y que `RUTA_DE_CAMPO` cubra el Anexo D entero |
| `mi-ficha/atender-solicitud/atender-solicitud.spec.ts` | 15 | Qué queda editable en CU-014, cómo se resuelve la solicitud y cómo se conserva el valor de un `<select>` |
| `compartido/selector-de-campos/agrupacion.spec.ts` | 10 | La agrupación por las seis categorías del Anexo D |
| `nucleo/solicitudes.spec.ts` | 7 | La lectura del 409 `SOLICITUD_EN_CURSO` |

La lógica que puede romperse en silencio se extrae a funciones para poder
probarla así: `habilitarSoloLosCampos`, `solicitudDeLaLista` y
`conservandoElValorActual` existen como funciones por ese motivo, no por
estética.

`ficha-de-prueba.ts` tiene la ficha del Anexo D que comparten las dos suites que
la necesitan. Está aparte porque dos copias se desincronizan en el primer campo
nuevo del Anexo D —una suite lo cubriría y la otra no, en silencio—.

## Verificado, y hasta dónde

`ng build` compila sin errores ni avisos, con las rutas cargadas de forma
diferida. `ng test` pasa las 50.

El 18 de septiembre se renderizaron en Chromium sin interfaz, a 1440 y 390 px y
con sesión de empleado real, el armazón, «Mi ficha» y los cuatro estados de
CU-014, sin errores de consola. **Eso confirma la maquetación y los flujos, no
los contratos**: los de CU-014 se leyeron del backend pero no se han ejercido
contra el servidor. `../LEEME.md` tiene el detalle, incluidos los cuatro
defectos que esa verificación encontró y que compilaban sin quejarse.
