import { Routes } from '@angular/router';
import { exigeAdministrador, exigeSesion, exigeSesionPlena, soloSinSesion } from './nucleo/guardas';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'inicio' },

  // --- Acceso (sin sesión, o con sesión restringida) --------------------------
  // Fuera del armazón (DEC-115) a propósito: son pantallas de pre-sesión o de
  // sesión restringida, y un menú de navegación ahí no llevaría a ninguna parte.
  {
    path: 'acceso',
    canActivate: [soloSinSesion],
    loadComponent: () =>
      import('./paginas/acceso/inicio-sesion/inicio-sesion').then((m) => m.InicioSesion),
  },
  {
    path: 'acceso/recuperar',
    canActivate: [soloSinSesion],
    loadComponent: () => import('./paginas/acceso/recuperar/recuperar').then((m) => m.Recuperar),
  },
  {
    // CU-128 pasos 5 a 10 · el enlace que llega por correo (DEC-205).
    path: 'acceso/restablecer',
    canActivate: [soloSinSesion],
    loadComponent: () => import('./paginas/acceso/restablecer/restablecer').then((m) => m.Restablecer),
  },
  {
    // Aquí NO va soloSinSesion: se entra precisamente con sesión restringida.
    path: 'acceso/cambiar-contrasena',
    canActivate: [exigeSesion],
    loadComponent: () =>
      import('./paginas/acceso/cambiar-contrasena/cambiar-contrasena').then(
        (m) => m.CambiarContrasena,
      ),
  },

  // ==============================================================================
  // Con armazón (DEC-115): barra lateral / inferior según ancho, encabezado con
  // la sesión y cerrar sesión. exigeSesion aquí evita que el armazón llegue a
  // montarse sin sesión; cada ruta hija conserva además su propia guarda, sin
  // cambios respecto a antes de esta tanda.
  // ==============================================================================
  {
    path: '',
    canActivate: [exigeSesion],
    loadComponent: () => import('./compartido/armazon/armazon').then((m) => m.Armazon),
    children: [
      // --- Administrador ------------------------------------------------------
      {
        path: 'inicio',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () => import('./paginas/inicio/inicio').then((m) => m.Inicio),
      },
      {
        // CU-016 · buscar y filtrar empleados. CU-018 es este mismo listado con
        // «Incluir retirados» activado.
        path: 'empleados',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/listado-empleados/listado-empleados').then(
            (m) => m.ListadoEmpleados,
          ),
      },
      {
        // CU-131 · administrar el catálogo de cargos. Antes de `empleados/:id`
        // para que la ruta literal gane a la variable.
        path: 'empleados/cargos',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () => import('./paginas/seguridad/cargos/cargos').then((m) => m.Cargos),
      },
      {
        // CU-132 · administrar los diez catálogos paramétricos (DEC-080).
        path: 'empleados/catalogos',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/seguridad/catalogos/catalogos').then((m) => m.Catalogos),
      },
      {
        // CU-036 · administrar las plantillas de contrato (M04, DEC-202).
        path: 'contratos/plantillas',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/contratos/plantillas-de-contrato/plantillas-de-contrato').then(
            (m) => m.PlantillasDeContrato,
          ),
      },
      {
        // CU-020 · administrar el catálogo de tipos de documento (M03).
        path: 'documental/tipos-documento',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/documental/tipos-documento/tipos-documento').then(
            (m) => m.TiposDeDocumento,
          ),
      },
      {
        // CU-007 · registrar nuevo empleado. Antes de `empleados/:id` para que la
        // ruta literal gane a la variable.
        path: 'empleados/nuevo',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/crear-empleado/crear-empleado').then(
            (m) => m.CrearEmpleado,
          ),
      },
      {
        // CU-009 · ficha completa.
        path: 'empleados/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/ficha-empleado/ficha-empleado').then(
            (m) => m.FichaEmpleado,
          ),
      },
      {
        // CU-008 · editar la ficha. Solo administrador; el backend además exige que el
        // empleado esté activo (RN-04) y devuelve la pantalla a modo consulta si no.
        path: 'empleados/:id/editar',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/editar-empleado/editar-empleado').then(
            (m) => m.EditarEmpleado,
          ),
      },
      {
        // CU-017 · registrar el retiro. Acción en la ficha, visible solo si el
        // empleado está activo; el backend vuelve a exigirlo (FE-01).
        path: 'empleados/:id/retiro',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/retirar-empleado/retirar-empleado').then(
            (m) => m.RetirarEmpleado,
          ),
      },
      {
        // CU-127 · registrar el reingreso. Dos entradas, la misma ruta (DEC-113):
        // la acción en la ficha del retirado y el aviso de CU-007 FA-02.
        path: 'empleados/:id/reingreso',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/reingresar-empleado/reingresar-empleado').then(
            (m) => m.ReingresarEmpleado,
          ),
      },

      {
        // CU-015 · historial de auditoría del empleado. Solo administrador, igual
        // que en el backend. También para un retirado: la auditoría se conserva y
        // se consulta incluidos los periodos cerrados (RN-19, criterio 2).
        path: 'empleados/:id/historial',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/historial-empleado/historial-empleado').then(
            (m) => m.HistorialEmpleado,
          ),
      },

      {
        // CU-011 · habilitar campos para que el empleado los actualice. Acción en la
        // ficha, visible solo si está activo y tiene cuenta (DEC-120); la pantalla
        // lo vuelve a comprobar y el backend también (EMPLEADO_SIN_CUENTA).
        path: 'empleados/:id/solicitud-de-actualizacion',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/solicitar-actualizacion/solicitar-actualizacion').then(
            (m) => m.SolicitarActualizacion,
          ),
      },
      {
        // CU-021 · cargar documento a la ficha del empleado (M03). Acción en la
        // ficha, visible solo si está activo (RN-11, CU-021 FE-03).
        path: 'empleados/:id/documentos/nuevo',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/cargar-documento/cargar-documento').then(
            (m) => m.CargarDocumento,
          ),
      },
      {
        // CU-029 · corregir el vencimiento de un documento, sin recargar el
        // archivo (M03). Enlace desde la tarjeta «Documentos» de la ficha.
        path: 'empleados/:id/documentos/:documentoId/vencimiento',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/corregir-vencimiento-documento/corregir-vencimiento-documento').then(
            (m) => m.CorregirVencimientoDocumento,
          ),
      },
      {
        // CU-028 · consultar y descargar las versiones históricas de un
        // documento (M03). Enlace desde la tarjeta «Documentos» de la ficha.
        path: 'empleados/:id/documentos/:documentoId/versiones',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/versiones-de-documento/versiones-de-documento').then(
            (m) => m.VersionesDeDocumento,
          ),
      },
      {
        // CU-018 paso 5 y FA-01 · un vínculo laboral cerrado, en modo consulta,
        // con la carga del retiro de CU-017 FA-01 en el último (DEC-207).
        path: 'empleados/:id/vinculos/:periodoId',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/vinculo-cerrado/vinculo-cerrado').then((m) => m.VinculoCerrado),
      },
      {
        // CU-031 · registrar contrato laboral (M04 simplificado). Acción en
        // la tarjeta «Contratos» de la ficha.
        path: 'empleados/:id/contratos/nuevo',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/registrar-contrato/registrar-contrato').then(
            (m) => m.RegistrarContrato,
          ),
      },
      {
        // CU-032 · renovar un contrato vigente (M04). Enlace desde la
        // tarjeta «Contratos» de la ficha.
        path: 'empleados/:id/contratos/:contratoId/renovacion',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/renovar-contrato/renovar-contrato').then(
            (m) => m.RenovarContrato,
          ),
      },
      {
        // Ampliación de CU-031/CU-032 · corregir el periodo de prueba de un
        // contrato vigente (M04). Enlace desde la tarjeta «Contratos» de la
        // ficha.
        path: 'empleados/:id/contratos/:contratoId/periodo-de-prueba',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/corregir-periodo-de-prueba/corregir-periodo-de-prueba').then(
            (m) => m.CorregirPeriodoDePrueba,
          ),
      },
      {
        // CU-022 · solicitar que el empleado cargue un documento (M03). Acción
        // en la ficha, visible solo si está activo.
        path: 'empleados/:id/solicitudes-de-carga/nueva',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/solicitar-documento/solicitar-documento').then(
            (m) => m.SolicitarDocumento,
          ),
      },
      {
        // CU-040/CU-044 · registrar novedad o incapacidad (M05). Acción en
        // la tarjeta «Novedades y tiempos» de la ficha.
        path: 'empleados/:id/novedades/nueva',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/registrar-novedad/registrar-novedad').then(
            (m) => m.RegistrarNovedad,
          ),
      },
      {
        // CU-051/CU-052/CU-054 · calendario mensual y marcación manual (M05).
        // Enlace desde la tarjeta «Novedades y tiempos» de la ficha.
        path: 'empleados/:id/calendario',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/empleados/calendario-de-empleado/calendario-de-empleado').then(
            (m) => m.CalendarioDeEmpleado,
          ),
      },
      {
        // Panel general de ausentismo (DEC-167) · calendario del mes,
        // indicadores (CU-047/048), solicitudes pendientes (CU-041),
        // consolidado (CU-053) y buscar-y-registrar un empleado (CU-042,
        // CU-040/044/045/049/054) inline, todo en una sola pantalla —
        // reemplaza las tres pantallas separadas que existían antes.
        path: 'ausentismo',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/ausentismo/panel-general-de-ausentismo/panel-general-de-ausentismo').then(
            (m) => m.PanelGeneralDeAusentismo,
          ),
      },
      {
        // M13 (DEC-204) · los dos reportes, cada uno con su ruta para que la
        // pestaña elegida sobreviva a «Atrás». Sin exportar: CU-118-A no se
        // construye (la exportación es la caracterización RGH-008, DEC-196).
        path: 'reportes',
        pathMatch: 'full',
        redirectTo: 'reportes/asistencia',
      },
      {
        // CU-116 · asistencia y novedades por empleado y por cargo.
        path: 'reportes/asistencia',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/reportes/reporte-de-asistencia/reporte-de-asistencia').then(
            (m) => m.ReporteDeAsistencia,
          ),
      },
      {
        // CU-117 · ausentismos por periodo, con su detalle y soporte.
        path: 'reportes/ausentismos',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/reportes/reporte-de-ausentismos/reporte-de-ausentismos').then(
            (m) => m.ReporteDeAusentismos,
          ),
      },
      {
        // M09 (DEC-205) · «Capacitaciones»: un plan por pestaña, cada uno con su
        // ruta (RF-CAP-02), más externas (CU-081) e inducciones (CU-082).
        path: 'capacitaciones',
        pathMatch: 'full',
        redirectTo: 'capacitaciones/plan/SST',
      },
      {
        // CU-072 calendario y CU-083 ejecución del plan.
        path: 'capacitaciones/plan/:plan',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/capacitaciones/plan-de-capacitaciones/plan-de-capacitaciones').then(
            (m) => m.PlanDeCapacitaciones,
          ),
      },
      {
        // CU-071 · programar.
        path: 'capacitaciones/actividades/nueva',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/capacitaciones/programar-actividad/programar-actividad').then(
            (m) => m.ProgramarActividad,
          ),
      },
      {
        // CU-072 paso 3, CU-071 FA-02, CU-076.
        path: 'capacitaciones/actividades/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/capacitaciones/detalle-de-actividad/detalle-de-actividad').then(
            (m) => m.DetalleDeActividad,
          ),
      },
      {
        // CU-073, CU-074, CU-078, CU-079, CU-080.
        path: 'capacitaciones/sesiones/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/capacitaciones/sesion-de-capacitacion/sesion-de-capacitacion').then(
            (m) => m.SesionDeCapacitacion,
          ),
      },
      {
        // CU-081.
        path: 'capacitaciones/externas',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/capacitaciones/capacitaciones-externas/capacitaciones-externas').then(
            (m) => m.CapacitacionesExternas,
          ),
      },
      {
        // CU-082 (administrador).
        path: 'capacitaciones/inducciones',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/capacitaciones/inducciones/inducciones').then((m) => m.Inducciones),
      },
      {
        path: 'capacitaciones/inducciones/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/capacitaciones/detalle-de-induccion/detalle-de-induccion').then(
            (m) => m.DetalleDeInduccion,
          ),
      },
      {
        // CU-075 · el QR abre esta ruta. Sin restricción de rol: confirma
        // cualquier cuenta asociada a un empleado, a su propio nombre. Sin
        // sesión, la guarda lleva al inicio de sesión y lo devuelve aquí.
        path: 'capacitaciones/asistencia/:codigo',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/capacitaciones/confirmar-asistencia/confirmar-asistencia').then(
            (m) => m.ConfirmarAsistencia,
          ),
      },
      {
        // CU-025 paso 1 · bandeja de solicitudes de carga pendientes (M03).
        path: 'documental/solicitudes-de-carga',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/documental/bandeja-solicitudes-de-carga/bandeja-solicitudes-de-carga').then(
            (m) => m.BandejaSolicitudesDeCarga,
          ),
      },
      {
        // CU-025 · revisar, aprobar o rechazar una solicitud de carga (M03).
        path: 'documental/solicitudes-de-carga/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/documental/resolver-solicitud-de-carga/resolver-solicitud-de-carga').then(
            (m) => m.ResolverSolicitudDeCarga,
          ),
      },
      {
        // CU-006 · roles y permisos (solo consulta). Solo administrador, igual que
        // `GET /api/seguridad/cuentas/roles` en el backend.
        path: 'seguridad/roles',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/seguridad/roles-y-permisos/roles-y-permisos').then(
            (m) => m.RolesYPermisosPagina,
          ),
      },
      {
        // CU-005 · bitácora de auditoría (solo lectura). Solo administrador, igual que
        // `GET /api/seguridad/bitacora` en el backend.
        path: 'seguridad/bitacora',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/seguridad/bitacora/bitacora').then((m) => m.BitacoraPagina),
      },
      {
        // CU-058 · mapeo de identidad biométrica (M07). Solo administrador, igual
        // que `/api/asistencia/mapeo-de-identidad` en el backend.
        path: 'asistencia/mapeo-de-identidad',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/asistencia/mapeo-de-identidad/mapeo-de-identidad').then(
            (m) => m.MapeoDeIdentidad,
          ),
      },
      {
        // CU-122 · enviar un documento a firma (M15). Punto de entrada manual
        // mientras CU-034/035/036 (M04) no existan (DEC-097).
        path: 'firma/nueva',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/firma/enviar-a-firma/enviar-a-firma').then((m) => m.EnviarAFirma),
      },
      {
        // Panel del administrador: solicitudes de firma en curso (M15). Antes
        // de `firma/solicitudes/:id` para que la ruta literal gane a la variable.
        path: 'firma/solicitudes',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/firma/solicitudes-en-curso/solicitudes-en-curso').then(
            (m) => m.SolicitudesEnCurso,
          ),
      },
      {
        // CU-124 · evidencia de trazabilidad de una solicitud de firma (M15).
        path: 'firma/solicitudes/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/firma/evidencia-de-firma/evidencia-de-firma').then((m) => m.EvidenciaDeFirma),
      },
      {
        // CU-107 · administrar el catálogo de bibliotecas (M11). Solo administrador
        // (DEC-039), igual que todo `/api/biblioteca/...` en el backend.
        path: 'biblioteca',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/biblioteca/listado-de-bibliotecas/listado-de-bibliotecas').then(
            (m) => m.ListadoDeBibliotecas,
          ),
      },
      {
        // CU-108, CU-109, CU-110 · navegar una carpeta: subcarpetas, archivos,
        // subir, descargar e historial de versiones.
        path: 'biblioteca/carpetas/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/biblioteca/explorar-carpeta/explorar-carpeta').then(
            (m) => m.ExplorarCarpeta,
          ),
      },
      {
        // CU-013 paso 1 · bandeja de solicitudes pendientes de aprobación.
        path: 'solicitudes',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/solicitudes/bandeja-solicitudes/bandeja-solicitudes').then(
            (m) => m.BandejaSolicitudes,
          ),
      },
      {
        // CU-013 · revisar, aprobar o rechazar. `GET /solicitudes/{id}` es solo de
        // administrador en el backend (DEC-118).
        path: 'solicitudes/:id',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/solicitudes/resolver-solicitud/resolver-solicitud').then(
            (m) => m.ResolverSolicitud,
          ),
      },

      {
        // CU-121 · configurar la anticipación de las alertas de vencimiento (M14).
        // Solo administrador.
        path: 'notificaciones/configuracion-de-anticipacion',
        canActivate: [exigeSesionPlena, exigeAdministrador],
        loadComponent: () =>
          import('./paginas/configuracion/anticipacion-de-alertas/anticipacion-de-alertas').then(
            (m) => m.AnticipacionDeAlertas,
          ),
      },

      // --- Empleado -------------------------------------------------------------
      {
        // CU-120 · bandeja de notificaciones (M14). Sin restricción de rol: cada
        // quien ve la suya (RN-09), igual que `mi-ficha`.
        path: 'notificaciones',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/notificaciones/bandeja-de-notificaciones/bandeja-de-notificaciones').then(
            (m) => m.BandejaDeNotificaciones,
          ),
      },
      {
        // CU-010 · información propia. Sin restricción de rol: un administrador
        // también es un empleado con ficha (DEC-089).
        path: 'mi-ficha',
        canActivate: [exigeSesionPlena],
        loadComponent: () => import('./paginas/mi-ficha/mi-ficha').then((m) => m.MiFicha),
      },
      {
        // CU-012 · pedir la actualización de datos propios. Sin id: el empleado sale
        // de la sesión (DEC-089). Sin restricción de rol, igual que `mi-ficha`.
        path: 'mi-ficha/solicitar',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import(
            './paginas/mi-ficha/solicitar-actualizacion-propia/solicitar-actualizacion-propia'
          ).then((m) => m.SolicitarActualizacionPropia),
      },
      {
        // CU-014 · atender una solicitud vigente y actualizar los datos que
        // habilita. Sin restricción de rol, igual que `mi-ficha`: un
        // administrador con una solicitud a su nombre también pasa por aquí
        // —RN-02 no hace excepciones por rol, y editarse a sí mismo por CU-008
        // sería exactamente la excepción que no existe—.
        //
        // El `:id` es de la solicitud, no del empleado, y la pantalla la
        // resuelve filtrando `GET /solicitudes/propias` en el cliente: no hay
        // ruta de servidor para que un empleado consulte una solicitud propia
        // por identificador (DEC-118). Un id ajeno o inexistente acaba en «no
        // encontrada», que es lo mismo que responde el backend al guardar, y
        // por el mismo motivo: nadie averigua qué solicitudes existen probando
        // identificadores.
        path: 'mi-ficha/solicitudes/:id',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/mi-ficha/atender-solicitud/atender-solicitud').then(
            (m) => m.AtenderSolicitud,
          ),
      },
      {
        // «Mis capacitaciones» (M09, DEC-205): sesiones convocadas, quiz
        // pendiente e inducciones. Titular: sale de la sesión (DEC-089).
        path: 'mis-capacitaciones',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/capacitaciones/mis-capacitaciones/mis-capacitaciones').then((m) => m.MisCapacitaciones),
      },
      {
        // CU-077.
        path: 'mis-capacitaciones/quiz/:asistenciaId',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/capacitaciones/responder-quiz/responder-quiz').then((m) => m.ResponderQuiz),
      },
      {
        // CU-082 (empleado).
        path: 'mis-capacitaciones/inducciones/:id',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/capacitaciones/presentar-induccion/presentar-induccion').then(
            (m) => m.PresentarInduccion,
          ),
      },
      {
        // CU-124 FA-03 · lo que a la cuenta de la sesión le corresponde firmar
        // o ya firmó (M15). Sin id: sale de la sesión (DEC-089).
        path: 'mi-ficha/mis-firmas',
        canActivate: [exigeSesionPlena],
        loadComponent: () => import('./paginas/mi-ficha/mis-firmas/mis-firmas').then((m) => m.MisFirmas),
      },
      {
        // CU-039 · radicar solicitud de ausentismo propia (M05). Sin id: el
        // empleado sale de la sesión (DEC-089).
        path: 'mi-ficha/radicar-ausentismo',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/mi-ficha/radicar-ausentismo/radicar-ausentismo').then(
            (m) => m.RadicarAusentismo,
          ),
      },
      {
        // CU-024 · pedir la carga de un documento propio (M03). Sin id: el
        // empleado sale de la sesión (DEC-089).
        path: 'mi-ficha/solicitar-documento',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/mi-ficha/solicitar-documento-propio/solicitar-documento-propio').then(
            (m) => m.SolicitarDocumentoPropio,
          ),
      },
      {
        // CU-023 · atender una solicitud de carga vigente. A diferencia de
        // `mi-ficha/solicitudes/:id` (M02, DEC-118), aquí `GET
        // /solicitudes-de-carga/{id}` sí admite al propio titular en el
        // backend, así que no hace falta filtrar `propias()` en el cliente.
        path: 'mi-ficha/solicitudes-de-carga/:id',
        canActivate: [exigeSesionPlena],
        loadComponent: () =>
          import('./paginas/mi-ficha/atender-solicitud-de-carga/atender-solicitud-de-carga').then(
            (m) => m.AtenderSolicitudDeCarga,
          ),
      },
    ],
  },

  { path: '**', redirectTo: 'inicio' },
];
