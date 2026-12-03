import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import {
  CodigoCatalogo,
  ETIQUETAS_CAMPO_EMPLEADO,
  ETIQUETAS_MOTIVO_RETIRO,
  ETIQUETAS_TIPO_DOCUMENTO,
  MotivoRetiro,
  TipoDocumento,
} from './empleados';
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
];

/** Literal del Anexo H → texto legible. Uno desconocido se muestra tal cual. */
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
  // Las que el historial de una persona nunca muestra (se escriben sin `empleado_id`)
  // pero la bitácora general sí (CU-005): las 37 de `AccionAuditable` quedan cubiertas.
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
};

export function etiquetaDeAccion(accion: string): string {
  return ETIQUETAS_ACCION[accion] ?? accion;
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
};

export function etiquetaDeClave(clave: string): string {
  return ETIQUETAS_CAMPO_EMPLEADO[clave] ?? ETIQUETAS_CLAVE_ASIENTO[clave] ?? clave;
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

  if (clave === 'estado' || clave === 'periodo_estado') return ETIQUETAS_ESTADO[texto] ?? texto;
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
  return texto;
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
