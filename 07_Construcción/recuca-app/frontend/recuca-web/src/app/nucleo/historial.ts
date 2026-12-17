import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { ETIQUETAS_TIPO_NOVEDAD } from './ausentismo';
import { ETIQUETAS_ESTADO_ACTIVIDAD, ETIQUETAS_ORIGEN, ETIQUETAS_PLAN, ETIQUETAS_PUBLICO } from './capacitaciones';
import { ETIQUETAS_MOTIVO_TERMINACION, ETIQUETAS_TIPO_CONTRATO } from './contratos';
import {
  CodigoCatalogo,
  ETIQUETAS_CAMPO_EMPLEADO,
  ETIQUETAS_MOTIVO_RETIRO,
  ETIQUETAS_TIPO_DOCUMENTO,
  MotivoRetiro,
  TipoDocumento,
} from './empleados';
import { ETIQUETAS_TIPO_DOCUMENTO_FIRMA } from './firma';
import { ETIQUETAS_TIPO_NOTIFICACION, ETIQUETAS_UNIDAD_HITO } from './notificaciones';
import { ETIQUETAS_ESTADO_SOLICITUD, EstadoDeSolicitud } from './solicitudes';

/**
 * CU-015 · historial de auditoría de un empleado.
 *
 * Espejo de `GET /api/empleados/{id}/historial` (`EmpleadoControlador.historial`),
 * que devuelve `ConsultaDeBitacora.Pagina` tal cual. **La forma de estos tipos
 * no se supuso** (lección de DEC-065): se leyó del backend y se comprobó por
 * HTTP, conectado como `recuca_app`, en `HistorialComoAplicacionTest` (DEC-140),
 * que imprime la respuesta real en su informe.
 *
 * Lo que esa comprobación dejó a la vista y este archivo respeta:
 * - `valorAnterior` y `valorNuevo` llegan como **texto que contiene JSON** (el
 *   `jsonb` leído con `::text`), no como objeto. Se parsean aquí y, si un texto
 *   no fuera JSON, se muestra tal cual en vez de perderse.
 * - Las **claves de esos JSON dependen de la acción**: en una edición son los
 *   códigos de campo de la ficha (`celular`, `cargo_id`…); en un retiro,
 *   `estado`, `motivo_retiro`, `numero_vinculo`…; en una solicitud, `campos`,
 *   `estado`, `observacion`. PostgreSQL además reordena las claves (`jsonb`).
 * - El historial de una persona trae **también los asientos de su cuenta y de
 *   su acceso** (`CUENTA_CREADA`, `SESION_INICIADA`, `CONTRASENA_MODIFICADA`…),
 *   porque se escriben con su `empleado_id`. Esos llegan sin valores y con
 *   `periodoLaboralId` nulo: pertenecen a la persona, no a un vínculo suyo.
 * - El actor llega como `cuentaAccesoId` + `rolActor` + `conCuentaRespaldo` +
 *   `origenCambio`, **sin nombre** (DEC-138).
 */

/** Un asiento. Coincide con `ConsultaDeBitacora.Asiento`. */
export interface AsientoDeHistorial {
  id: number;
  /** Instante ISO-8601 en UTC (`Instant` en el backend). */
  ocurridoEn: string;
  cuentaAccesoId: number | null;
  rolActor: string | null;
  conCuentaRespaldo: boolean;
  accion: string;
  entidadTipo: string | null;
  entidadId: number | null;
  empleadoId: number | null;
  resultado: 'EXITOSO' | 'FALLIDO' | string;
  motivo: string | null;
  origenCambio: 'ADMINISTRADOR' | 'EMPLEADO_BAJO_SOLICITUD' | 'SISTEMA' | string | null;
  direccionOrigen: string | null;
  /** Texto con JSON, o `null`. Ver `cambiosDe`. */
  valorAnterior: string | null;
  valorNuevo: string | null;
  periodoLaboralId: number | null;
}

/** Coincide con `ConsultaDeBitacora.Pagina`. Sin `paginas`: se calcula con `total`. */
export interface PaginaDeHistorial {
  asientos: AsientoDeHistorial[];
  total: number;
  pagina: number;
  tamanoPagina: number;
}

/** Filtros de CU-015 paso 4. Cualquiera puede faltar (DEC-100, DEC-136). */
export interface FiltroDeHistorial {
  /** Instante ISO inclusivo. */
  desde?: string;
  /** Instante ISO **exclusivo**: el backend compara `ocurrido_en < hasta`. */
  hasta?: string;
  accion?: string;
  pagina: number;
  tamanoPagina: number;
}

@Injectable({ providedIn: 'root' })
export class Historial {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/empleados`;

  /**
   * Tamaño de página: 100 (DEC-139). Cada petición deja un asiento
   * `BITACORA_CONSULTADA` (DEC-068); con páginas más grandes, leer el historial
   * de una persona deja menos asientos de consulta. El backend admite hasta 200.
   */
  static readonly TAMANO_PAGINA = 100;

  /**
   * CU-015 · el historial. 404 si el empleado no existe; 409
   * `RANGO_DE_FECHAS_INVALIDO` si `hasta` es anterior a `desde`.
   */
  consultar(empleadoId: number, filtro: FiltroDeHistorial): Observable<PaginaDeHistorial> {
    let params = new HttpParams()
      .set('pagina', filtro.pagina)
      .set('tamanoPagina', filtro.tamanoPagina);
    if (filtro.desde) params = params.set('desde', filtro.desde);
    if (filtro.hasta) params = params.set('hasta', filtro.hasta);
    if (filtro.accion) params = params.set('accion', filtro.accion);
    return this.http.get<PaginaDeHistorial>(`${this.base}/${empleadoId}/historial`, { params });
  }
}

// ---------------------------------------------------------------------------
// Acciones: etiquetas y grupos del filtro «tipo de cambio» (CU-015 paso 4)
// ---------------------------------------------------------------------------

/**
 * Las acciones que pueden aparecer en el historial de una persona, agrupadas
 * para el filtro. Son las que se escriben con `empleado_id` (verificado en los
 * casos de uso del backend, 21 sep): las de M02 sobre el empleado y sus
 * solicitudes, y las de M01 sobre su cuenta y su acceso. Las de catálogos,
 * CU-019 y la consulta de la bitácora se escriben sin `empleado_id` y nunca
 * aparecen aquí, así que no se ofrecen.
 */
export const GRUPOS_DE_ACCIONES: readonly { grupo: string; acciones: readonly string[] }[] = [
  {
    grupo: 'Ficha y vínculo',
    acciones: [
      'EMPLEADO_REGISTRADO',
      'EMPLEADO_MODIFICADO',
      'EMPLEADO_RETIRADO',
      'EMPLEADO_REINTEGRADO',
    ],
  },
  {
    grupo: 'Solicitudes de actualización',
    acciones: [
      'SOLICITUD_CREADA',
      'SOLICITUD_APROBADA',
      'SOLICITUD_RECHAZADA',
      'SOLICITUD_ATENDIDA',
      'SOLICITUD_CANCELADA_POR_RETIRO',
    ],
  },
  {
    grupo: 'Cuenta de acceso',
    acciones: [
      'CUENTA_CREADA',
      'CUENTA_DESHABILITADA',
      'CUENTA_REHABILITADA',
      'IDENTIFICADOR_CORREGIDO',
      'CONTRASENA_MODIFICADA',
      'CONTRASENA_RESTABLECIDA',
      'CREDENCIAL_INICIAL_REEMITIDA',
      'CREDENCIAL_INICIAL_CADUCADA',
      'RECUPERACION_SOLICITADA',
      'RECUPERACION_COMPLETADA',
    ],
  },
  {
    grupo: 'Acceso al sistema',
    acciones: [
      'SESION_INICIADA',
      'AUTENTICACION_FALLIDA',
      'CUENTA_BLOQUEADA',
      'ACCESO_NO_AUTORIZADO_RECHAZADO',
    ],
  },
  {
    grupo: 'Documentos',
    acciones: [
      'DOCUMENTO_CARGADO',
      'DOCUMENTO_DESCARGADO',
      'DOCUMENTO_RETIRADO_DE_VISTA',
      'VENCIMIENTO_CORREGIDO',
      'VERSION_CONSULTADA',
    ],
  },
  {
    grupo: 'Contratos',
    acciones: [
      'CONTRATO_REGISTRADO',
      'CONTRATO_RENOVADO',
      'CONTRATO_TERMINADO',
      'PERIODO_DE_PRUEBA_CORREGIDO',
      'DOCUMENTO_CONTRATO_GENERADO',
      'CONTRATO_ENVIADO_A_FIRMA',
    ],
  },
  {
    grupo: 'Ausentismo y asistencia',
    acciones: [
      'NOVEDAD_RADICADA',
      'NOVEDAD_REGISTRADA',
      'NOVEDAD_RECHAZADA',
      'NOVEDAD_CANCELADA_POR_RETIRO',
      'SOPORTE_DE_NOVEDAD_CARGADO',
      'SOPORTE_DE_NOVEDAD_DESCARGADO',
      'SALDO_DE_VACACIONES_AJUSTADO',
      'MARCACION_MANUAL_REGISTRADA',
      'MAPEO_IDENTIDAD_ASIGNADO',
    ],
  },
  {
    grupo: 'Firma digital',
    acciones: [
      'SOLICITUD_FIRMA_ENVIADA',
      'SOLICITUD_FIRMA_ENVIO_FALLIDO',
      'SOLICITUD_FIRMA_COMPLETADA',
      'SOLICITUD_FIRMA_RECHAZADA',
      'SOLICITUD_FIRMA_CANCELADA_POR_RETIRO',
    ],
  },
];

/**
 * Un código que nadie tradujo, en algo que se pueda leer (DEC-212):
 * `nombreArchivo` → «Nombre archivo», `ACCION_NUEVA` → «Accion nueva».
 */
export function legible(codigo: string): string {
  const palabras = codigo
    .replace(/([a-z0-9])([A-Z])/g, '$1 $2')
    .replace(/_/g, ' ')
    .trim()
    .toLowerCase();
  return palabras.charAt(0).toUpperCase() + palabras.slice(1);
}

/** Literal del Anexo H → texto legible. */
export const ETIQUETAS_ACCION: Record<string, string> = {
  EMPLEADO_REGISTRADO: 'Empleado registrado',
  EMPLEADO_MODIFICADO: 'Ficha modificada',
  EMPLEADO_RETIRADO: 'Retiro registrado',
  EMPLEADO_REINTEGRADO: 'Reingreso registrado',
  SOLICITUD_CREADA: 'Solicitud de actualización creada',
  SOLICITUD_APROBADA: 'Solicitud aprobada',
  SOLICITUD_RECHAZADA: 'Solicitud rechazada',
  SOLICITUD_ATENDIDA: 'Solicitud atendida',
  SOLICITUD_CANCELADA_POR_RETIRO: 'Solicitud cancelada por retiro',
  CUENTA_CREADA: 'Cuenta de acceso creada',
  CUENTA_DESHABILITADA: 'Cuenta de acceso deshabilitada',
  CUENTA_REHABILITADA: 'Cuenta de acceso rehabilitada',
  IDENTIFICADOR_CORREGIDO: 'Identificador de acceso corregido',
  CONTRASENA_MODIFICADA: 'Contraseña cambiada',
  CONTRASENA_RESTABLECIDA: 'Contraseña restablecida',
  CREDENCIAL_INICIAL_REEMITIDA: 'Credencial inicial reemitida',
  CREDENCIAL_INICIAL_CADUCADA: 'Credencial inicial caducada',
  RECUPERACION_SOLICITADA: 'Recuperación de contraseña solicitada',
  RECUPERACION_COMPLETADA: 'Recuperación de contraseña completada',
  SESION_INICIADA: 'Inicio de sesión',
  SESION_CERRADA: 'Cierre de sesión',
  AUTENTICACION_FALLIDA: 'Intento de acceso fallido',
  CUENTA_BLOQUEADA: 'Cuenta bloqueada',
  ACCESO_NO_AUTORIZADO_RECHAZADO: 'Acceso no autorizado rechazado',
  // Todas las de `AccionAuditable` tienen nombre (DEC-212): la bitácora general las muestra todas.
  ACCESO_CON_CUENTA_DE_RESPALDO: 'Acceso con la cuenta de respaldo',
  BITACORA_CONSULTADA: 'Consulta de la bitácora',
  CUENTAS_ADMINISTRADORAS_APROVISIONADAS: 'Cuentas administradoras aprovisionadas',
  PERFIL_SOCIODEMOGRAFICO_DESCARGADO: 'Perfil sociodemográfico descargado',
  CARGO_CREADO: 'Cargo creado',
  CARGO_MODIFICADO: 'Cargo modificado',
  CARGO_DESACTIVADO: 'Cargo desactivado',
  TURNO_CREADO: 'Turno creado',
  TURNO_MODIFICADO: 'Turno modificado',
  TURNO_DESACTIVADO: 'Turno desactivado',
  ELEMENTO_CATALOGO_CREADO: 'Valor de catálogo creado',
  ELEMENTO_CATALOGO_MODIFICADO: 'Valor de catálogo modificado',
  ELEMENTO_CATALOGO_DESACTIVADO: 'Valor de catálogo desactivado',
  TIPO_DOCUMENTO_CREADO: 'Tipo de documento creado',
  TIPO_DOCUMENTO_MODIFICADO: 'Tipo de documento modificado',
  TIPO_DOCUMENTO_DESACTIVADO: 'Tipo de documento desactivado',
  DOCUMENTO_CARGADO: 'Documento cargado',
  DOCUMENTO_DESCARGADO: 'Documento descargado',
  DOCUMENTO_RETIRADO_DE_VISTA: 'Documento retirado de la vista',
  VENCIMIENTO_CORREGIDO: 'Vencimiento corregido',
  VERSION_CONSULTADA: 'Versión anterior consultada',
  CONTRATO_REGISTRADO: 'Contrato registrado',
  CONTRATO_RENOVADO: 'Contrato renovado',
  CONTRATO_TERMINADO: 'Contrato terminado',
  PERIODO_DE_PRUEBA_CORREGIDO: 'Periodo de prueba corregido',
  PLANTILLA_CREADA: 'Plantilla creada',
  PLANTILLA_VERSIONADA: 'Versión nueva de una plantilla',
  PLANTILLA_DESACTIVADA: 'Plantilla desactivada',
  DOCUMENTO_CONTRATO_GENERADO: 'Documento del contrato generado',
  CONTRATO_ENVIADO_A_FIRMA: 'Contrato enviado a firma',
  NOVEDAD_RADICADA: 'Solicitud de ausentismo radicada',
  NOVEDAD_REGISTRADA: 'Ausentismo registrado',
  NOVEDAD_RECHAZADA: 'Solicitud de ausentismo rechazada',
  NOVEDAD_CANCELADA_POR_RETIRO: 'Solicitud de ausentismo cancelada por retiro',
  SOPORTE_DE_NOVEDAD_CARGADO: 'Soporte de ausentismo cargado',
  SOPORTE_DE_NOVEDAD_DESCARGADO: 'Soporte de ausentismo descargado',
  SALDO_DE_VACACIONES_AJUSTADO: 'Saldo de vacaciones ajustado',
  MARCACION_MANUAL_REGISTRADA: 'Marcación manual registrada',
  CARACTERIZACION_DE_AUSENTISMO_DESCARGADA: 'Caracterización de ausentismo descargada',
  MAPEO_IDENTIDAD_ASIGNADO: 'Identificador del reloj asignado',
  SOLICITUD_FIRMA_ENVIADA: 'Documento enviado a firma',
  SOLICITUD_FIRMA_ENVIO_FALLIDO: 'Envío a firma fallido',
  SOLICITUD_FIRMA_COMPLETADA: 'Firma completada',
  SOLICITUD_FIRMA_RECHAZADA: 'Firma rechazada',
  SOLICITUD_FIRMA_CANCELADA_POR_RETIRO: 'Firma cancelada por retiro',
  ACTIVIDAD_PROGRAMADA: 'Actividad programada',
  ACTIVIDAD_REPROGRAMADA: 'Actividad reprogramada',
  SESION_FECHA_DEFINIDA: 'Fecha de la sesión definida',
  QR_GENERADO: 'Código QR generado',
  QR_REGENERADO: 'Código QR renovado',
  CONVOCATORIA_ENVIADA: 'Convocatoria enviada',
  CONVOCATORIA_REENVIADA: 'Convocatoria reenviada',
  RECORDATORIO_ENVIADO: 'Recordatorio enviado',
  ASISTENCIA_CONFIRMADA_POR_QR: 'Asistencia confirmada con el QR',
  ASISTENCIA_REGISTRADA_MANUALMENTE: 'Asistencia registrada manualmente',
  CUESTIONARIO_CONFIGURADO: 'Cuestionario configurado',
  CUESTIONARIO_RETIRADO: 'Cuestionario retirado',
  QUIZ_RESPONDIDO: 'Cuestionario respondido',
  EVIDENCIA_CARGADA: 'Evidencia cargada',
  EVIDENCIA_RETIRADA_DE_VISTA: 'Evidencia retirada de la vista',
  EVIDENCIA_DESCARGADA: 'Evidencia descargada',
  OBSERVACIONES_REGISTRADAS: 'Observaciones registradas',
  CAPACITACION_EXTERNA_REGISTRADA: 'Capacitación externa registrada',
  CERTIFICADO_DESCARGADO: 'Certificado descargado',
  INDUCCION_CREADA: 'Inducción creada',
  INDUCCION_MODIFICADA: 'Inducción modificada',
  INDUCCION_PRESENTADA: 'Inducción presentada',
  INDUCCION_REGISTRADA_MANUALMENTE: 'Inducción registrada manualmente',
  BIBLIOTECA_CREADA: 'Biblioteca creada',
  BIBLIOTECA_MODIFICADA: 'Biblioteca modificada',
  BIBLIOTECA_DESACTIVADA: 'Biblioteca desactivada',
  CARPETA_CREADA: 'Carpeta creada',
  CARPETA_MODIFICADA: 'Carpeta modificada',
  CARPETA_RETIRADA_DE_VISTA: 'Carpeta retirada de la vista',
  CARPETA_RESTAURADA: 'Carpeta restaurada',
  ARCHIVO_CARGADO: 'Archivo cargado',
  ARCHIVO_DESCARGADO: 'Archivo descargado',
  VERSION_DE_ARCHIVO_CONSULTADA: 'Versión anterior de un archivo consultada',
  VERSION_DE_ARCHIVO_RESTAURADA: 'Versión anterior de un archivo restaurada',
  NOTIFICACION_GENERADA: 'Notificación enviada',
  NOTIFICACION_FALLIDA: 'Notificación no entregada',
  ANTICIPACION_CONFIGURADA: 'Anticipación de alertas modificada',
  ALERTA_EMITIDA: 'Alerta de vencimiento emitida',
  VERIFICACION_DE_VENCIMIENTOS_EJECUTADA: 'Revisión diaria de vencimientos',
  VERIFICACION_DE_EJECUCION_EJECUTADA: 'Revisión diaria de capacitaciones',
  PROCESO_PROGRAMADO_FALLIDO: 'Proceso automático con error',
};

export function etiquetaDeAccion(accion: string): string {
  return ETIQUETAS_ACCION[accion] ?? legible(accion);
}

// ---------------------------------------------------------------------------
// Quién ejecutó (CU-015 paso 3, DEC-138)
// ---------------------------------------------------------------------------

/**
 * «Usuario que ejecutó», a partir de lo que el asiento trae — que no incluye
 * nombre (DEC-138). Por RN-06 hay un administrador, una cuenta de respaldo y
 * una cuenta por empleado, así que rol + respaldo + origen identifican a la
 * persona sin ambigüedad en el historial de un empleado.
 *
 * `origenCambio = SISTEMA` con rol de administrador es una consecuencia
 * automática de algo que hizo el administrador (p. ej. la cuenta que se
 * deshabilita al registrar el retiro, CU-004): se dice así, en vez de atribuirle
 * al administrador un acto que no ejecutó a mano.
 */
export function actorDe(
  a: Pick<AsientoDeHistorial, 'rolActor' | 'conCuentaRespaldo' | 'origenCambio'>,
): string {
  if (a.conCuentaRespaldo) return 'Administrador (cuenta de respaldo)';
  if (a.rolActor === 'ADMINISTRADOR') {
    return a.origenCambio === 'SISTEMA'
      ? 'Sistema, por una acción del administrador'
      : 'Administrador';
  }
  if (a.rolActor === 'EMPLEADO') {
    return a.origenCambio === 'EMPLEADO_BAJO_SOLICITUD'
      ? 'El empleado, bajo solicitud'
      : 'El empleado';
  }
  return 'Sistema';
}

// ---------------------------------------------------------------------------
// Qué cambió (CU-015 paso 3: campo, valor anterior y valor nuevo)
// ---------------------------------------------------------------------------

/** Una clave de los JSON del asiento, con sus dos valores ya en texto crudo. */
export interface CambioDeAsiento {
  clave: string;
  /** `undefined`: la clave no está en ese lado (p. ej. un alta no tiene «antes»). */
  antes: unknown;
  despues: unknown;
}

/**
 * Las claves de `valorAnterior` ∪ `valorNuevo`, en el orden en que aparecen
 * (primero las del nuevo, que es el que describe el hecho). Si uno de los dos
 * textos no es JSON de objeto, se devuelve como una única entrada `valor`, para
 * que nada de lo registrado se pierda de la pantalla.
 */
export function cambiosDe(
  a: Pick<AsientoDeHistorial, 'valorAnterior' | 'valorNuevo'>,
): CambioDeAsiento[] {
  const antes = comoObjeto(a.valorAnterior);
  const despues = comoObjeto(a.valorNuevo);
  if (antes === 'no-json' || despues === 'no-json') {
    return [
      { clave: 'valor', antes: a.valorAnterior ?? undefined, despues: a.valorNuevo ?? undefined },
    ];
  }
  const claves: string[] = [];
  for (const k of Object.keys(despues ?? {})) claves.push(k);
  for (const k of Object.keys(antes ?? {})) if (!claves.includes(k)) claves.push(k);
  // `jsonb` no conserva el orden en que se escribieron las claves (las ordena por
  // longitud): sin esto un alta se leería «Estado, Nombres, Cargo, Apellidos…».
  claves.sort((x, y) => posicion(x) - posicion(y));
  return claves.map((clave) => ({
    clave,
    antes: antes && clave in antes ? antes[clave] : undefined,
    despues: despues && clave in despues ? despues[clave] : undefined,
  }));
}

/**
 * Orden de lectura de las claves: primero quién es y en qué situación queda, luego
 * los campos de la ficha en el orden del Anexo D (el de `ETIQUETAS_CAMPO_EMPLEADO`)
 * y al final los datos de la operación. Una clave desconocida va al final, en el
 * orden en que llegó (`sort` es estable).
 */
const ORDEN_DE_CLAVES: readonly string[] = [
  'identidad_tipo',
  'identidad_numero',
  'estado',
  'periodo_estado',
  'numero_vinculo',
  'fecha_ingreso',
  'fecha_retiro',
  'motivo_retiro',
  'fecha_reingreso',
  ...Object.keys(ETIQUETAS_CAMPO_EMPLEADO),
  'edad_al_registrar',
  'campos',
  'campos_no_habilitados',
  'observacion',
  'motivo_empleado',
  'motivo_resolucion',
  'solicitud_id',
  'campos_actualizados',
  'campos_modificados',
  'solicitudes_canceladas',
];

function posicion(clave: string): number {
  const i = ORDEN_DE_CLAVES.indexOf(clave);
  return i < 0 ? ORDEN_DE_CLAVES.length : i;
}

function comoObjeto(texto: string | null): Record<string, unknown> | null | 'no-json' {
  if (texto === null || texto === '') return null;
  try {
    const v: unknown = JSON.parse(texto);
    return v !== null && typeof v === 'object' && !Array.isArray(v)
      ? (v as Record<string, unknown>)
      : 'no-json';
  } catch {
    return 'no-json';
  }
}

/**
 * Etiquetas de las claves que NO son campos de la ficha: las que escriben el
 * alta, el retiro, el reingreso y las solicitudes. Las de la ficha salen de
 * `ETIQUETAS_CAMPO_EMPLEADO`, que es la misma tabla de CU-008.
 */
const ETIQUETAS_CLAVE_ASIENTO: Record<string, string> = {
  estado: 'Estado',
  periodo_estado: 'Estado del vínculo',
  numero_vinculo: 'Vínculo n.º',
  fecha_ingreso: 'Fecha de ingreso',
  fecha_retiro: 'Fecha de retiro',
  motivo_retiro: 'Motivo del retiro',
  solicitudes_canceladas: 'Solicitudes canceladas',
  fecha_reingreso: 'Fecha de reingreso',
  campos_actualizados: 'Campos actualizados',
  identidad_tipo: 'Tipo de documento',
  identidad_numero: 'Número de documento',
  edad_al_registrar: 'Edad al registrar',
  campos: 'Campos habilitados',
  campos_modificados: 'Campos modificados',
  campos_no_habilitados: 'Campos no habilitados (intento rechazado)',
  observacion: 'Observación',
  motivo_empleado: 'Motivo del empleado',
  motivo_resolucion: 'Motivo de la resolución',
  solicitud_id: 'Solicitud n.º',
  valor: 'Valor registrado',
  adicionalAlPublico: 'Adicional al público convocado',
  alertasEmitidas: 'Alertas emitidas',
  anio: 'Año',
  apruebaMinimo: 'Alcanza el puntaje mínimo',
  area: 'Área',
  bibliotecaId: 'Biblioteca n.º',
  busqueda: 'Búsqueda',
  cambiaronDeEstado: 'Cambiaron de estado',
  carpetaPadreId: 'Carpeta que la contiene n.º',
  catalogo: 'Catálogo',
  cedula: 'Cédula',
  certificadosIndividuales: 'Certificados individuales',
  contratoAnteriorId: 'Contrato anterior n.º',
  contratosConError: 'Contratos con error',
  contratosEvaluados: 'Contratos revisados',
  correoNoEnviado: 'Correo no enviado',
  cuestionarioId: 'Cuestionario n.º',
  descripcion: 'Descripción',
  destinatarioCuentaId: 'Cuenta que lo recibe n.º',
  diasDisponibles: 'Días disponibles',
  diasHabiles: 'Días hábiles',
  diasTotales: 'Días totales',
  documentoEmpleadoId: 'Documento n.º',
  documentoId: 'Documento n.º',
  documentoTipo: 'Tipo de documento',
  documentosConError: 'Documentos con error',
  documentosEvaluados: 'Documentos revisados',
  duracionPeriodoDePrueba: 'Duración del periodo de prueba',
  empleadoId: 'Empleado n.º',
  empleados_exportados: 'Empleados incluidos',
  entidadExpedidora: 'Entidad que expide',
  estadoFirma: 'Estado de la firma',
  evaluadas: 'Revisadas',
  fechaFin: 'Fecha final',
  fechaFinPeriodoDePrueba: 'Fin del periodo de prueba',
  fechaInicio: 'Fecha inicial',
  fechaTerminacion: 'Fecha de terminación',
  fechaTerminacionEfectiva: 'Fecha de terminación efectiva',
  fechaVencimiento: 'Fecha de vencimiento',
  hash: 'Huella del archivo',
  hitoCantidad: 'Anticipación del aviso',
  hitoUnidad: 'Anticipación medida en',
  hitos: 'Anticipación de los avisos',
  horaEntrada: 'Hora de entrada',
  horaSalida: 'Hora de salida',
  identificadorDispositivo: 'Identificador en el reloj',
  incluye_retirados: 'Incluye retirados',
  induccionId: 'Inducción n.º',
  mesesAnteriores: 'Meses anteriores',
  mesesNuevos: 'Meses nuevos',
  motivoTerminacion: 'Motivo de la terminación',
  nombreArchivo: 'Nombre del archivo',
  nombreDocumento: 'Nombre del documento',
  novedades_exportadas: 'Novedades incluidas',
  numeroNuevo: 'Versión nueva',
  numeroRestaurado: 'Versión restaurada',
  numeroVersion: 'Versión',
  publico: 'Público',
  puntajeMinimo: 'Puntaje mínimo',
  sesionId: 'Sesión n.º',
  solicitudFirma: 'Solicitud de firma n.º',
  solicitudesConError: 'Solicitudes con error',
  solicitudesEvaluadas: 'Solicitudes revisadas',
  soporteId: 'Soporte n.º',
  tamanoBytes: 'Tamaño del archivo',
  tieneArchivo: 'Tiene archivo',
  tienePeriodoDePrueba: 'Tiene periodo de prueba',
  tieneVencimiento: 'Tiene vencimiento',
  tipoContrato: 'Tipo de contrato',
  tipoDocumentoId: 'Tipo de documento n.º',
  umbralDias: 'Plazo en días',
  unidadPeriodoDePrueba: 'Periodo de prueba medido en',
  urlContenido: 'Enlace del contenido',
  ventanaFin: 'Cierre del registro',
  ventanaInicio: 'Apertura del registro',
  version: 'Versión',
  versionPlantilla: 'Versión de la plantilla',
};

export function etiquetaDeClave(clave: string): string {
  return ETIQUETAS_CAMPO_EMPLEADO[clave] ?? ETIQUETAS_CLAVE_ASIENTO[clave] ?? legible(clave);
}

/** Clave de la ficha que guarda un id de catálogo → su catálogo (DEC-137). */
export const CATALOGO_DE_CLAVE: Readonly<Record<string, CodigoCatalogo>> = {
  turno_elemento_id: 'TURNO',
  genero_elemento_id: 'GENERO',
  etnia_elemento_id: 'ETNIA',
  discapacidad_elemento_id: 'DISCAPACIDAD',
  estado_civil_elemento_id: 'ESTADO_CIVIL',
  tipo_vivienda_elemento_id: 'TIPO_VIVIENDA',
  medio_transporte_elemento_id: 'MEDIO_TRANSPORTE',
  nivel_escolaridad_elemento_id: 'NIVEL_ESCOLARIDAD',
  nivel_sisben_elemento_id: 'NIVEL_SISBEN',
};

/** Nombres actuales para resolver ids (DEC-137). Un mapa ausente = aún no cargado. */
export interface NombresActuales {
  cargos?: ReadonlyMap<number, string>;
  catalogos: Partial<Record<CodigoCatalogo, ReadonlyMap<number, string>>>;
}

/** Máscara que el backend escribe en lugar de un dato de salud (DEC-085). */
const PREFIJO_DATO_SENSIBLE = '«dato sensible';

const ETIQUETAS_ESTADO: Record<string, string> = {
  ACTIVO: 'Activo',
  RETIRADO: 'Retirado',
  CERRADO: 'Cerrado',
  ...ETIQUETAS_ESTADO_SOLICITUD,
} satisfies Record<EstadoDeSolicitud | 'ACTIVO' | 'RETIRADO' | 'CERRADO', string>;

/**
 * Un valor del asiento, en texto para la pantalla.
 *
 * - `null` o vacío → «—».
 * - Máscara de dato de salud → «valor no mostrado (dato de salud)», igual que
 *   la confirmación de CU-008.
 * - `cargo_id` y los `*_elemento_id` → **nombre actual** del cargo o del valor
 *   de catálogo (DEC-137). Si todavía no cargó, «…»; si no existe, `#id`.
 * - Enumerados conocidos (estado, motivo de retiro, tipo de documento) → su
 *   etiqueta; listas de códigos de campo (`campos`) → sus etiquetas.
 * - Cualquier otro código en mayúsculas (`TERMINO_FIJO_PRESENCIAL`) → su etiqueta.
 * - Fechas `yyyy-MM-dd` → `dd/MM/yyyy`; `salario_base` → pesos.
 */
export function valorLegible(clave: string, valor: unknown, nombres: NombresActuales): string {
  if (valor === undefined || valor === null || valor === '') return '—';
  if (typeof valor === 'boolean') return valor ? 'Sí' : 'No';
  const texto = String(valor);
  if (texto.startsWith(PREFIJO_DATO_SENSIBLE)) return 'valor no mostrado (dato de salud)';

  if (clave === 'cargo_id') return nombrePorId(texto, nombres.cargos);
  const catalogo = CATALOGO_DE_CLAVE[clave];
  if (catalogo) return nombrePorId(texto, nombres.catalogos[catalogo]);

  if (clave === 'estado' || clave === 'periodo_estado') return ETIQUETAS_ESTADO[texto] ?? codigoLegible(clave, texto);
  if (clave === 'motivo_retiro') return ETIQUETAS_MOTIVO_RETIRO[texto as MotivoRetiro] ?? texto;
  if (clave === 'identidad_tipo') return ETIQUETAS_TIPO_DOCUMENTO[texto as TipoDocumento] ?? texto;
  if (clave === 'campos' || clave === 'campos_no_habilitados') {
    return texto
      .split(',')
      .map((c) => c.trim())
      .filter(Boolean)
      .map((c) => ETIQUETAS_CAMPO_EMPLEADO[c] ?? c)
      .join(', ');
  }
  if (clave === 'salario_base' && /^\d+(\.\d+)?$/.test(texto)) {
    return new Intl.NumberFormat('es-CO', {
      style: 'currency',
      currency: 'COP',
      maximumFractionDigits: 0,
    }).format(Number(texto));
  }
  const fecha = /^(\d{4})-(\d{2})-(\d{2})$/.exec(texto);
  if (fecha) return `${fecha[3]}/${fecha[2]}/${fecha[1]}`;
  if (clave === 'tamanoBytes' && /^\d+$/.test(texto)) {
    return `${new Intl.NumberFormat('es-CO').format(Math.max(1, Math.round(Number(texto) / 1024)))} KB`;
  }
  const fechaYHora = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}:\d{2})(:[\d.]+)?(Z)?$/.exec(texto);
  if (fechaYHora) {
    return fechaYHora[6]
      ? new Intl.DateTimeFormat('es-CO', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(texto))
      : `${fechaYHora[3]}/${fechaYHora[2]}/${fechaYHora[1]} ${fechaYHora[4]}`;
  }
  return codigoLegible(clave, texto);
}

/** Códigos que la bitácora guarda como valor y que no son del estado ni de la ficha. */
const ETIQUETAS_VALOR: Readonly<Record<string, string>> = {
  ...ETIQUETAS_MOTIVO_TERMINACION,
  ...ETIQUETAS_TIPO_CONTRATO,
  ...ETIQUETAS_TIPO_NOVEDAD,
  ...ETIQUETAS_TIPO_DOCUMENTO_FIRMA,
  ...ETIQUETAS_TIPO_NOTIFICACION,
  ...ETIQUETAS_PUBLICO,
  ...ETIQUETAS_PLAN,
  ...ETIQUETAS_ESTADO_ACTIVIDAD,
  ...ETIQUETAS_ORIGEN,
  ...ETIQUETAS_UNIDAD_HITO,
  INTERNO: 'Bandeja del sistema',
  INTERNO_Y_CORREO: 'Bandeja del sistema y correo',
  TERMINADO_POR_RENOVACION: 'Terminado por renovación',
  PENDIENTE_DE_FIRMA: 'Pendiente de firma',
  CARGA_ADMINISTRADOR: 'Cargado por el administrador',
  FIRMA_DIGITAL: 'Firma digital',
};

/** Lo que escribió una persona o el nombre de un archivo: nunca se traduce. */
const CLAVES_DE_TEXTO_LIBRE = /^(nombre|observacion|motivo(?!_retiro|Terminacion)|descripcion|busqueda|hash|url|documento$)/;

/**
 * Un código (`TERMINO_FIJO_PRESENCIAL`) → su etiqueta, también dentro de la lista de
 * anticipaciones («1 MESES, 15 DIAS_CALENDARIO»). Lo demás queda igual.
 */
function codigoLegible(clave: string, texto: string): string {
  if (CLAVES_DE_TEXTO_LIBRE.test(clave)) return texto;
  if (clave === 'hitos') {
    return texto.replace(/\b(\d+) (MESES|DIAS_CALENDARIO)\b/g, (_, n: string, unidad: string) => {
      const meses = unidad === 'MESES';
      return `${n} ${n === '1' ? (meses ? 'mes' : 'día') : meses ? 'meses' : 'días'}`;
    });
  }
  if (ETIQUETAS_VALOR[texto]) return ETIQUETAS_VALOR[texto];
  const esCodigo = /^[A-Z]+(_[A-Z]+)+$/.test(texto) || (clave.startsWith('estado') && /^[A-Z]+$/.test(texto));
  return esCodigo ? legible(texto) : texto;
}

function nombrePorId(texto: string, mapa: ReadonlyMap<number, string> | undefined): string {
  const id = Number(texto);
  if (!Number.isInteger(id)) return texto;
  if (!mapa) return '…';
  return mapa.get(id) ?? `#${id}`;
}

/** ¿El asiento guarda algún id que haya que resolver con catálogos? */
export function catalogosQueNecesita(asientos: readonly AsientoDeHistorial[]): {
  cargos: boolean;
  catalogos: CodigoCatalogo[];
} {
  let cargos = false;
  const catalogos = new Set<CodigoCatalogo>();
  for (const a of asientos) {
    for (const c of cambiosDe(a)) {
      if (c.clave === 'cargo_id') cargos = true;
      const cat = CATALOGO_DE_CLAVE[c.clave];
      if (cat) catalogos.add(cat);
    }
  }
  return { cargos, catalogos: [...catalogos] };
}

// ---------------------------------------------------------------------------
// Rango de fechas (CU-015 paso 4)
// ---------------------------------------------------------------------------

/**
 * Un `yyyy-MM-dd` del `<input type="date">` → el instante de las 00:00 de ese
 * día **en la hora local del navegador**, en ISO. Es el `desde` inclusivo.
 */
export function inicioDelDia(fecha: string): string {
  const [a, m, d] = fecha.split('-').map(Number);
  return new Date(a, m - 1, d).toISOString();
}

/**
 * El `hasta` que se envía es **exclusivo** (`ocurrido_en < hasta`), así que
 * para incluir el día elegido completo se envía las 00:00 del día siguiente.
 */
export function finDelDiaExclusivo(fecha: string): string {
  const [a, m, d] = fecha.split('-').map(Number);
  return new Date(a, m - 1, d + 1).toISOString();
}
