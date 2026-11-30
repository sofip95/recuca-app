# Decisión DEC-205 (23 nov 2026)

M09 · Capacitaciones queda construido completo: CU-071 a CU-083, backend y
pantallas. Lo pidió Sofía el 18 de noviembre, con M09 como lo único que faltaba
del sistema (DEC-203, DEC-204). Antes de construir se le presentó el diseño, y
ella tomó las cuatro decisiones de la sección «Lo que decidió Sofía».

---

## DEC-205 — Se construye M09 completo, con correo real y QR nativos (18 a 23 nov)

**Contexto.** DEC-097 aplazó M09 con su análisis intacto. El esquema
`capacitaciones` existía desde V8 con sus 14 tablas vacías. Antes de construir
se revisó qué había, para no duplicarlo:

- **Las 14 tablas de V8 alcanzan para casi todo.** Sus CHECK ya separan la
  asistencia por QR de la manual, marcan al asistente no convocado, guardan la
  versión del cuestionario con cada resultado, exigen una sola opción correcta,
  hacen único el resultado de inducción por periodo laboral (RN-13) y retiran
  evidencias sin borrarlas. `recuca_app` tiene SELECT, INSERT y UPDATE, sin
  DELETE (RN-19).
- **Se reutiliza:** `AlmacenDeArchivos` para evidencias y certificados; la
  notificación interna de M14 (CU-119); la búsqueda de empleados de CU-042 y el
  catálogo de cargos y áreas de M02 para el público objetivo; el patrón de
  versión vigente de M05 y M11 para el cuestionario; el armazón y los estilos
  del frontend.
- **`RangoDelReporte` de M13 no se reutiliza.** El periodo de CU-083 es un mes,
  un trimestre o el año del plan, elegidos en una lista; nunca un rango libre
  que pueda llegar invertido. Moverlo a `recuca-compartido` para esto no
  aportaba nada.
- **El sistema no enviaba ningún correo.** `CorreoDeNotificacionPorRegistro`
  solo escribía en la traza, y CU-074 pide enviar el QR por correo.
- **El inicio de sesión siempre llevaba a `/inicio`.** CU-075 paso 2 exige
  volver a la pantalla del QR después de autenticarse.
- **La recuperación de contraseña (CU-128) no tenía pantalla para usar el
  enlace,** porque el enlace nunca salía del sistema.

### Lo que decidió Sofía (18 nov)

1. **Correo (CU-074): los dos canales.** Siempre la notificación interna de
   M14, y además un correo real por SMTP con el QR incrustado. CU-128 y los
   avisos de seguridad salen también por ese SMTP.
2. **Verificar el escaneo en local:** las dos vías. Una prueba automática
   decodifica la imagen del QR, y en vivo se abre el mismo enlace en Edge. Se
   puede probar además con un teléfono en la misma red Wi-Fi, con su permiso.
3. **«Ejecución del plan» (CU-083) se cuenta por sesión.** Una sesión está
   ejecutada cuando tiene evidencias cargadas, o al menos una asistencia
   confirmada por QR. Registrar asistencias a mano no basta: el administrador
   tiene que cargar la evidencia.
4. **El examen de la inducción es nativo,** con el mismo cuestionario de
   CU-076. No se transcribe ningún puntaje de una herramienta externa.
5. **Convocatoria automática:** el día anterior a la sesión, y el mismo día un
   recordatorio a quien aún no ha confirmado.

### La decisión

1. **Módulo Maven nuevo, `recuca-capacitaciones`,** solo con `dominio` y
   `aplicacion`, como los demás (DEC-057). Lo que necesita de empleados (M02),
   cuentas (M01) y notificaciones (M14) llega por puertos pequeños que
   implementa `recuca-arranque` (`EmpleadosParaCapacitaciones`,
   `AvisosDeCapacitacion`, `CodigosQr`). ArchUnit lo aísla en las dos
   direcciones.

2. **V28 complementa el esquema sin editar V8.** Añade:
   - `actividad_area`: el público «por área» no tenía dónde guardar las áreas.
   - Ventana horaria en `actividad`: CU-071 pide la ventana al programar, y
     cada sesión toma la fecha después.
   - `convocatoria_sesion`: cada envío por destinatario, con el resultado de
     cada canal (CU-074 FE-02, FA-01, criterio 3). Es también la lista de
     convocados de la sesión, resuelta al convocar (CU-071 FA-03).
   - `codigo_qr_anterior`: separa un QR regenerado (CU-075 FE-02) de uno que
     nunca existió.
   - Estado `CANCELADA` de sesión, para reprogramar (CU-071 FA-02) sin borrar.
   - El cuestionario puede pertenecer a una inducción, el resultado guarda su
     versión y sus respuestas (`respuesta_induccion`), y `aviso_induccion`
     registra los avisos de inducción pendiente.
   - Dos tipos de notificación: `INDUCCION_PENDIENTE` y
     `RESULTADO_DE_INDUCCION`.

   Las cinco tablas nuevas reciben sus privilegios explícitos, sin DELETE. El
   esquema pasa de 78 a 83 tablas.

3. **Una sesión por mes, y el QR nace al fijar la fecha.** Se programa por mes
   (RF-CAP-01), y la ventana concreta solo existe cuando se conoce la fecha. Al
   fijarla se generan el código (32 bytes aleatorios en base64url) y el enlace
   `<url pública>/capacitaciones/asistencia/<código>`. Si la ventana ya cerró,
   la sesión queda como histórico, sin QR ni convocatoria (CU-071 FE-03).
   Cambiar la fecha conserva el QR; regenerarlo invalida el anterior y conserva
   las asistencias. La imagen PNG la genera ZXing en el backend, y es la misma
   para la pantalla, la impresión y el correo.

4. **Correo real, opcional y nunca simulado.** `ServidorDeCorreo` envía por
   SMTP (`spring-boot-starter-mail`) con las variables opcionales
   `RECUCA_SMTP_*`. Sin `RECUCA_SMTP_HOST`, el backend arranca igual y cada
   envío queda registrado como «sin servidor de correo». En local apunta al
   MailHog de OpenSign (SMTP 1026, buzón en http://localhost:8026). El mismo
   servidor atiende:
   - el enlace de recuperación (CU-128), con su pantalla nueva
     `/acceso/restablecer`;
   - el aviso de contraseña modificada al titular;
   - el aviso de cuenta deshabilitada por retiro al administrador (CU-004
     paso 5);
   - los avisos de seguridad de RF-USR-15, que ya iban por la bandeja y ahora
     también por correo.

   La URL pública de los enlaces es `RECUCA_URL_PUBLICA_WEB`, por omisión
   `http://localhost:4200`. Producción necesita elegir proveedor y
   credenciales SMTP, que queda como decisión de operación pendiente.

5. **La tarea de las 6 a. m.** (`CapacitacionesProgramada`, y la escotilla
   `POST /api/capacitaciones/verificaciones`) hace tres cosas:
   - Convoca las sesiones de mañana que nadie convocó, y también las de hoy si
     el día anterior el backend estaba apagado. Mientras la ventana no haya
     cerrado, nada se pierde.
   - El día de la sesión, envía un recordatorio a los convocados que aún no
     registran asistencia.
   - Recalcula el estado de las actividades (vencida sin ejecutar) y avisa las
     inducciones pendientes, una vez por periodo laboral.

   Ninguna de las tres genera un QR nuevo.

6. **CU-075: la identidad sale de la sesión.** El empleado nunca digita nada.
   Sin sesión, la guarda lleva al inicio de sesión con
   `?volverA=/capacitaciones/asistencia/<código>`, y después del inicio, o del
   cambio obligatorio de contraseña, vuelve ahí. Solo se aceptan rutas internas
   que no sean del acceso. Fuera de la ventana se rechaza. Escanear dos veces
   no duplica. Quien no estaba convocado queda como asistente adicional.

7. **CU-076: guardar crea siempre una versión nueva.** Sin DELETE sobre
   preguntas ni opciones, editar en el sitio no es posible. Una versión que
   nadie respondió queda sin uso y no estorba. El empleado nunca recibe cuál
   opción es la correcta; el administrador sí, al revisar las respuestas.

8. **CU-081 FA-02 no se acopla a M03.** Tras registrar una capacitación
   externa, cada participante tiene «Cargar como documento», que abre la carga
   ya existente de CU-021. Ahí el certificado entra al control de vencimientos.

9. **CU-082: a quién aplica una inducción.** Toda inducción activa aplica a
   todo empleado activo que no la tenga presentada en su periodo laboral
   vigente. Quien reingresa la presenta de nuevo (FA-01) sin necesitar una
   tabla de asignación. Sin enlace al contenido, el examen no se ofrece
   (FE-01).

10. **Las exportaciones de CU-072 FA-02, CU-078 FA-02 y CU-083 FA-02 no se
    construyen:** invocaban CU-118-A, que no se construye (DEC-204).

11. **La ficha del empleado gana la tarjeta «Capacitaciones»** (CU-078 FA-01).
    Ya no anuncia M09 como bloque pendiente: la lista
    `bloquesPendientesDeConstruir` llega vacía.

12. **Anexo H:** se añaden 24 literales de M09 con el mismo mecanismo de
    DEC-166:
    - Actividad y sesión: `ACTIVIDAD_PROGRAMADA`, `ACTIVIDAD_REPROGRAMADA`,
      `SESION_FECHA_DEFINIDA`, `QR_GENERADO`, `QR_REGENERADO`.
    - Convocatoria: `CONVOCATORIA_ENVIADA`, `CONVOCATORIA_REENVIADA`,
      `RECORDATORIO_ENVIADO`.
    - Asistencia y cuestionario: `ASISTENCIA_CONFIRMADA_POR_QR`,
      `ASISTENCIA_REGISTRADA_MANUALMENTE`, `CUESTIONARIO_CONFIGURADO`,
      `CUESTIONARIO_RETIRADO`, `QUIZ_RESPONDIDO`.
    - Evidencias: `EVIDENCIA_CARGADA`, `EVIDENCIA_RETIRADA_DE_VISTA`,
      `EVIDENCIA_DESCARGADA`, `OBSERVACIONES_REGISTRADAS`.
    - Capacitación externa: `CAPACITACION_EXTERNA_REGISTRADA`,
      `CERTIFICADO_DESCARGADO`.
    - Inducción: `INDUCCION_CREADA`, `INDUCCION_MODIFICADA`,
      `INDUCCION_PRESENTADA`, `INDUCCION_REGISTRADA_MANUALMENTE`.
    - Tarea diaria: `VERIFICACION_DE_EJECUCION_EJECUTADA`.

**Endpoints.** El detalle está en `recuca-app/LEEME.md` §«M09». Todos son solo
del administrador, salvo:

- confirmar con el QR: `/api/capacitaciones/asistencia/{codigo}`;
- el quiz: `/mis-asistencias/{id}/quiz`;
- «Mis capacitaciones»: `/mis-capacitaciones`;
- presentar la inducción: `/mis-inducciones/{id}`.

En estas cuatro, el empleado sale de la sesión (DEC-089).

**Pantallas.**

- **Administrador:** entrada «Capacitaciones», después de «Ausentismo», con
  cuatro pestañas: Plan SST, Plan Talento Humano, Externas e Inducciones. Tiene
  además las pantallas de programar, de detalle de la actividad, de la sesión
  (fecha y QR, convocatoria, asistencia, registro manual y evidencias) y de
  detalle de la inducción.
- **Empleado y administrador:** «Mis capacitaciones», la confirmación del QR,
  el quiz y la inducción. El administrador también es empleado y presenta su
  propia inducción.
- **Ficha del empleado:** la tarjeta «Capacitaciones».
- **Acceso:** la pantalla nueva `/acceso/restablecer` para CU-128.

**Qué sustituye.** Sustituye parcialmente a DEC-097 y DEC-147 en lo que toca a
M09: el módulo vuelve a este ciclo y se construye. Con esto no queda ningún
módulo aplazado. CU-115 sigue opcional, y CU-118-A, descartado (DEC-204).

**Verificado.**

- **Backend:**
  - 14 pruebas de dominio del módulo nuevo: ventana, público, QR, histórico,
    regeneración, reprogramación, validación y calificación del cuestionario,
    y porcentaje de ejecución.
  - 26 pruebas HTTP conectadas como `recuca_app` en
    `CapacitacionesComoAplicacionTest`, con un servidor SMTP en memoria
    (GreenMail). Cubren:
    - que la imagen del QR, decodificada con ZXing, es el enlace de la sesión;
    - que el correo llega con el QR incrustado y el enlace;
    - CU-075 completo, con duplicado, asistente adicional, regeneración y
      código inválido;
    - el quiz con faltantes, la repetición y el versionado;
    - el registro manual sobre un retirado;
    - evidencias con formato falso;
    - la reprogramación;
    - el porcentaje, con FE-01;
    - la convocatoria del día anterior por la tarea;
    - las capacitaciones externas;
    - la inducción con aviso al administrador;
    - el histórico;
    - el 403 al empleado;
    - el enlace de CU-128 por correo real;
    - 19 literales de auditoría.
  - Anexo H y ArchUnit ampliados.
  - Suite completa: 605 pruebas, 0 fallos (eran 565).
- **Frontend:** `ng build` sin errores y 146 pruebas (7 nuevas: funciones de
  capacitaciones y la ruta de regreso).

**Verificado en vivo en Edge** con el backend reiniciado con este código, que
aplicó V28 a la base local:

- **23 nov.** Actividad #1 «Prueba M09 · Manejo de extintores», solo para el
  empleado #47:
  - fecha y QR de la sesión de noviembre;
  - convocatoria y recordatorio del día, por bandeja y por correo real;
  - confirmación por QR de un asistente no convocado, con quiz de 100;
  - registro manual del #47.
- **30 nov.** Actividad #2 «Prueba M09 · QR del #47», con una sesión el mismo
  día, de 07:00 a 18:00, y un cuestionario de una pregunta con mínimo de 60.
  - **QR con inicio de sesión.** Sin sesión, el enlace del QR lleva a
    `/acceso?volverA=…`. Al iniciar sesión como el #47 vuelve a «Confirmar
    asistencia», registra la asistencia y pasa al cuestionario: 100 sobre
    100. Reabrir el QR responde «Su asistencia ya consta». La sesión queda
    `Ejecutada`.
  - **Quiz tras registro manual.** Responde la sesión del 23 nov: 50 sobre
    100, «por debajo del mínimo (60)», y la asistencia se conserva.
  - **Registro manual.** Asistencia manual de un no convocado, con motivo.
  - **Evidencias.** Carga, «Retirar de la vista», «Incluir las retiradas» y
    descarga de la retirada. Las observaciones también se guardan.
  - **Capacitación externa.** Certificado general y un participante.
    «Cargar como documento» lleva a la carga normal en la ficha.
  - **Inducción.** Contenido enlazado, con un examen de mínimo 60. Sale
    pendiente para los 46 activos. El #47 la presenta: el examen se
    desbloquea al abrir el contenido y saca 100. El administrador ve el
    resultado y recibe «Inducción presentada». Después se desactivó para que
    la tarea diaria no avise a los demás.
  - **Correo.** La convocatoria del 30 nov falló con
    `MailAuthenticationException`: Gmail había revocado la contraseña de
    aplicación. Sofía puso una nueva en el `.env`. Tras reiniciar, el
    «Reenviar» quedó `Enviado` y le llegó al #47 con el QR. Los intentos
    fallidos quedaron registrados como «Falló», con el botón «Reenviar».

### Ampliación del 23 de noviembre: el correo real llega también a M01 y M15

Con el SMTP ya configurado (Gmail con contraseña de aplicación), Sofía pidió
que los demás avisos que antes no salían del sistema llegaran de verdad
(commit df0f5ba):

- **CU-003 y CU-130 (M01).** Al crear o restablecer una cuenta, el titular
  recibe un correo con su usuario, la indicación de que la contraseña inicial
  es su número de documento (nunca la contraseña misma) y su vencimiento. El
  puerto `NotificadorDeSeguridad.credencialInicialEmitida` devuelve si el
  correo salió, y la tarjeta de la cuenta en la ficha usa por fin
  `avisoEnviado`.
- **CU-122 paso 7 (M15).** La invitación a firmar sale por el SMTP de Recuca,
  con el enlace de OpenSign. Si no hay SMTP o el envío falla, se usa
  `sendmailv3` de OpenSign, como antes (en local, ese correo solo llega a su
  MailHog). Además, cada firmante recibe `FIRMA_PENDIENTE` en su bandeja
  (`AvisosDeFirmaPorNotificaciones`): ese tipo de aviso existía, pero nadie lo
  emitía.
- **Las pruebas nunca envían correo real.** `application-prueba.yml` deja el
  SMTP vacío, y la suite se corre sin las variables `RECUCA_SMTP_*`. La
  limpieza de pruebas borra también `firma.*`.

**Verificado.** Prueba HTTP nueva del aviso de firma pendiente
(`AvisoDeFirmaPendienteComoAplicacionTest`). Suite completa el 26 nov: 606
pruebas, 0 fallos. Sofía verificó en vivo el correo de convocatoria y el de
credencial. **El 26 nov se verificó en vivo la firma**, con la solicitud #19
(tipo «Otro», solo al empleado #47): la invitación salió por el SMTP de
Recuca, MailHog quedó vacío, el aviso `FIRMA_PENDIENTE` quedó en la bandeja
del #47 y Sofía firmó desde el enlace del correo. El sondeo la pasó a
`FIRMADO`. Esa prueba mostró el defecto que corrige DEC-206.
