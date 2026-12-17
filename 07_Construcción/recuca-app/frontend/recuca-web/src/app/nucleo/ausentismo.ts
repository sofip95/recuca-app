import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { codigoDeError } from './solicitudes';
import { NOMBRE_POR_OMISION, nombreDeArchivo } from './descargas';

/**
 * M05 (DEC-166) · CU-039 a CU-045, CU-047 a CU-049, CU-051 a CU-054. Espejo
 * de los controladores de `recuca-arranque`: `SolicitudDeAusentismoControlador`,
 * `NovedadDeAusentismoControlador`, `SaldoDeVacacionesControlador`,
 * `PanelDeAusentismoControlador`, `MarcacionManualControlador`.
 */

/** El mes actual en formato AAAA-MM, para que el calendario abra ahí por omisión. */
export function mesActual(): string {
  const hoy = new Date();
  return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}`;
}

/** Cuántos días tiene el mes AAAA-MM (28 a 31). */
export function diasDelMes(mes: string): number {
  const [anio, m] = mes.split('-').map(Number);
  return new Date(anio, m, 0).getDate();
}

/** En qué columna de la cuadrícula cae el día 1 del mes: 0 = lunes … 6 = domingo. */
export function primerDiaDeSemana(mes: string): number {
  const [anio, m] = mes.split('-').map(Number);
  const diaSemana = new Date(anio, m - 1, 1).getDay();
  return (diaSemana + 6) % 7;
}

export type TipoDeNovedad =
  | 'VACACIONES'
  | 'PERMISO'
  | 'LICENCIA_DE_MATERNIDAD'
  | 'LICENCIA_DE_PATERNIDAD'
  | 'LICENCIA_DE_LUTO'
  | 'LICENCIA_DE_CALAMIDAD_DOMESTICA'
  | 'INCAPACIDAD_DE_ORIGEN_COMUN'
  | 'AUSENCIA_INJUSTIFICADA'
  | 'EVENTO_CAPACITACION'
  | 'ACCIDENTE_DE_TRABAJO'
  | 'ENFERMEDAD_LABORAL'
  | 'SANCION_DISCIPLINARIA';

/** Los doce tipos del Anexo E, en el orden en que se ofrecen (V19 agrega SANCION_DISCIPLINARIA). */
export const TIPOS_DE_NOVEDAD: readonly TipoDeNovedad[] = [
  'VACACIONES',
  'PERMISO',
  'LICENCIA_DE_MATERNIDAD',
  'LICENCIA_DE_PATERNIDAD',
  'LICENCIA_DE_LUTO',
  'LICENCIA_DE_CALAMIDAD_DOMESTICA',
  'AUSENCIA_INJUSTIFICADA',
  'EVENTO_CAPACITACION',
  'SANCION_DISCIPLINARIA',
];

/** CU-039 paso 2 · lo único que el empleado puede radicar (RF-AUS-06). */
export const TIPOS_RADICABLES: readonly TipoDeNovedad[] = ['VACACIONES', 'PERMISO'];

/** CU-044 paso 2 · los tres tipos de incapacidad. */
export const TIPOS_DE_INCAPACIDAD: readonly TipoDeNovedad[] = [
  'INCAPACIDAD_DE_ORIGEN_COMUN',
  'ACCIDENTE_DE_TRABAJO',
  'ENFERMEDAD_LABORAL',
];

export const ETIQUETAS_TIPO_NOVEDAD: Record<TipoDeNovedad, string> = {
  VACACIONES: 'Vacaciones',
  PERMISO: 'Permiso',
  LICENCIA_DE_MATERNIDAD: 'Licencia de maternidad',
  LICENCIA_DE_PATERNIDAD: 'Licencia de paternidad',
  LICENCIA_DE_LUTO: 'Licencia de luto',
  LICENCIA_DE_CALAMIDAD_DOMESTICA: 'Licencia de calamidad doméstica',
  INCAPACIDAD_DE_ORIGEN_COMUN: 'Incapacidad de origen común',
  AUSENCIA_INJUSTIFICADA: 'Ausencia injustificada',
  EVENTO_CAPACITACION: 'Evento o capacitación',
  ACCIDENTE_DE_TRABAJO: 'Accidente de trabajo',
  ENFERMEDAD_LABORAL: 'Enfermedad laboral',
  SANCION_DISCIPLINARIA: 'Sanción disciplinaria',
};

/** Código de tres dígitos para la caracterización de ausentismo (RGH-008), espejo de {@code TipoDeNovedad.codigo()}. */
export const CODIGO_TIPO_NOVEDAD: Record<TipoDeNovedad, string> = {
  VACACIONES: '001',
  PERMISO: '002',
  LICENCIA_DE_MATERNIDAD: '003',
  LICENCIA_DE_PATERNIDAD: '004',
  LICENCIA_DE_LUTO: '005',
  LICENCIA_DE_CALAMIDAD_DOMESTICA: '006',
  INCAPACIDAD_DE_ORIGEN_COMUN: '007',
  AUSENCIA_INJUSTIFICADA: '008',
  EVENTO_CAPACITACION: '009',
  ACCIDENTE_DE_TRABAJO: '010',
  ENFERMEDAD_LABORAL: '011',
  SANCION_DISCIPLINARIA: '012',
};

/**
 * Un color distinto por tipo, para el calendario del empleado (DEC-169): un
 * vistazo al mes basta para distinguir vacaciones de una incapacidad sin
 * leer cada celda. Se usa también junto al nombre de cada tipo en los
 * `<select>` de registrar/radicar, para que el color se aprenda una sola vez
 * y sirva en los dos sitios.
 */
export const COLOR_TIPO_NOVEDAD: Record<TipoDeNovedad, string> = {
  VACACIONES: '#4C9AFF',
  PERMISO: '#FFAB00',
  LICENCIA_DE_MATERNIDAD: '#FF8ED4',
  LICENCIA_DE_PATERNIDAD: '#79E2F2',
  LICENCIA_DE_LUTO: '#6B778C',
  LICENCIA_DE_CALAMIDAD_DOMESTICA: '#998DD9',
  INCAPACIDAD_DE_ORIGEN_COMUN: '#FF7452',
  AUSENCIA_INJUSTIFICADA: '#DE350B',
  EVENTO_CAPACITACION: '#00B8D9',
  ACCIDENTE_DE_TRABAJO: '#BF2600',
  ENFERMEDAD_LABORAL: '#403294',
  SANCION_DISCIPLINARIA: '#5E4200',
};

/** Día con marcación de asistencia (llegó a trabajar), distinto de cualquier color de novedad. */
export const COLOR_ASISTENCIA = '#17ce82';

export type EstadoDeNovedad = 'PENDIENTE' | 'APROBADA' | 'RECHAZADA' | 'CANCELADA_POR_RETIRO';

export const ETIQUETAS_ESTADO_NOVEDAD: Record<EstadoDeNovedad, string> = {
  PENDIENTE: 'Pendiente',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
  CANCELADA_POR_RETIRO: 'Cancelada por retiro',
};

/** Coincide con `RespuestaNovedad`/`RespuestaSolicitud` de los controladores. */
export interface Novedad {
  id: number;
  empleadoId: number;
  tipo: TipoDeNovedad;
  fechaInicio: string;
  fechaFin: string;
  diasHabiles: number | null;
  diasTotales: number | null;
  motivo: string | null;
  remunerada?: boolean;
  entidadExpedidora?: string | null;
  estado: EstadoDeNovedad;
  origen: 'ADMINISTRADOR' | 'SOLICITUD_EMPLEADO';
  motivoResolucion: string | null;
}

export interface EmpleadoBuscado {
  id: number;
  nombreCompleto: string;
  retirado: boolean;
}

export interface Soporte {
  id: number;
  novedadId: number;
  numero: number;
  vigente: boolean;
}

export interface SaldoDeVacaciones {
  empleadoId: number;
  diasDisponibles: number;
  observacion: string | null;
}

export interface CausaDeAusentismo {
  tipo: TipoDeNovedad;
  diasTotales: number;
  cantidad: number;
}

export interface ResumenDeIndicadores {
  diasPerdidos: number;
  ausentesHoy: number;
  incapacidadesActivas: number;
  ausenciasInjustificadas: number;
  causas: CausaDeAusentismo[];
}

export interface ArchivoDescargado {
  archivo: Blob;
  nombre: string;
}

export interface Marcacion {
  fechaLocal: string;
  ocurridaEn: string;
  tipo: 'ENTRADA' | 'SALIDA';
  origen: 'DISPOSITIVO' | 'MANUAL';
}

/** Zona horaria del negocio (DEC comentario de `Reloj`): Colombia no tiene horario de verano. */
const ZONA_HORARIA_NEGOCIO = 'America/Bogota';

const FORMATO_HORA = new Intl.DateTimeFormat('es-CO', {
  hour: '2-digit',
  minute: '2-digit',
  hour12: true,
  timeZone: ZONA_HORARIA_NEGOCIO,
});

/** La hora de una marcación, en la zona del negocio y no la del navegador (ej. «8:03 a. m.»). */
export function formatearHora(ocurridaEn: string): string {
  return FORMATO_HORA.format(new Date(ocurridaEn));
}

/** Duración entre dos marcaciones, ej. «8h 50min». */
export function formatearDuracion(entrada: string, salida: string): string {
  const minutos = Math.round((new Date(salida).getTime() - new Date(entrada).getTime()) / 60000);
  const horas = Math.floor(minutos / 60) - 1; // -1 porque la hora de almuerzo no se cuenta
  const resto = minutos % 60;
  return horas > 0 ? `${horas}h ${resto}min` : `${resto}min`;
}

export interface ParDeMarcacion {
  entrada: Marcacion | null;
  salida: Marcacion | null;
}

/**
 * CU-059 · empareja las marcaciones de un día: entrada con su salida
 * correspondiente. Varios pares en el mismo día (FA-01, ej. salir y volver)
 * quedan como varias filas. Una entrada sin salida, o una salida sin
 * entrada, queda con el otro lado en `null` (FE-01/FE-02): el llamador la
 * muestra como «--», nunca inventa la que falta. 
 */
export function emparejarMarcacionesDelDia(marcaciones: Marcacion[]): ParDeMarcacion[] {
  const ordenadas = [...marcaciones].sort((a, b) => a.ocurridaEn.localeCompare(b.ocurridaEn));
  const pares: ParDeMarcacion[] = [];
  let abierta: ParDeMarcacion | null = null;

  for (const m of ordenadas) {
    if (m.tipo === 'ENTRADA') {
      if (abierta) pares.push(abierta);
      abierta = { entrada: m, salida: null };
    } else if (abierta && !abierta.salida) {
      abierta.salida = m;
      pares.push(abierta);
      abierta = null;
    } else {
      pares.push({ entrada: null, salida: m });
    }
  }
  if (abierta) pares.push(abierta);
  return pares;
}

export interface Calendario {
  mes: string;
  novedades: Novedad[];
  marcaciones: Marcacion[];
}

export interface FilaConsolidado {
  empleadoId: number;
  nombreCompleto: string;
  cargo: string | null;
  area: string | null;
  diasConMarcacion: number;
  diasCubiertosPorNovedades: number;
}

/** DEC-167 · una fila del calendario general del panel de ausentismo. */
export interface NovedadDelMes {
  empleadoId: number;
  nombreEmpleado: string;
  tipo: TipoDeNovedad;
  fechaInicio: string;
  fechaFin: string;
  estado: EstadoDeNovedad;
}

/** Una marcación del día seleccionado en el panel general, con el nombre ya resuelto. */
export interface MarcacionDelDia {
  empleadoId: number;
  nombreEmpleado: string;
  tipo: 'ENTRADA' | 'SALIDA';
  ocurridaEn: string;
  origen: 'DISPOSITIVO' | 'MANUAL';
}

/**
 * Advertencias que se aceptan confirmando (CU-040 FE-03, DEC-214): otra ausencia
 * en las mismas fechas, o fechas anteriores al ingreso. Cualquier otro error, no.
 */
export function advertenciaDeFechas(e: unknown): string | null {
  const codigo = codigoDeError(e);
  return (codigo === 'NOVEDAD_TRASLAPADA' || codigo === 'NOVEDAD_ANTERIOR_AL_INGRESO') && e instanceof Error
    ? e.message
    : null;
}

@Injectable({ providedIn: 'root' })
export class Ausentismo {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/ausentismo`;

  /** CU-040. 409 `FECHAS_INCOHERENTES`, `EMPLEADO_NO_ACTIVO`, `NOVEDAD_TRASLAPADA` (FE-03, requiere confirmar). */
  registrarNovedad(
    empleadoId: number,
    tipo: TipoDeNovedad,
    fechaInicio: string,
    fechaFin: string,
    diasHabiles: number,
    diasTotales: number,
    motivo: string,
    remunerada: boolean,
    confirmarTraslape: boolean,
  ): Observable<Novedad> {
    return this.http.post<Novedad>(`${this.base}/empleados/${empleadoId}/novedades`, {
      tipo,
      fechaInicio,
      fechaFin,
      diasHabiles,
      diasTotales,
      motivo,
      remunerada,
      confirmarTraslape,
    });
  }

  /** CU-044. 409 `ENTIDAD_EXPEDIDORA_OBLIGATORIA`, `TIPO_NO_ES_INCAPACIDAD`, `NOVEDAD_TRASLAPADA`. */
  registrarIncapacidad(
    empleadoId: number,
    tipo: TipoDeNovedad,
    fechaInicio: string,
    fechaFin: string,
    entidadExpedidora: string,
    diasHabiles: number,
    diasTotales: number,
    remunerada: boolean,
    confirmarTraslape: boolean,
  ): Observable<Novedad> {
    return this.http.post<Novedad>(`${this.base}/empleados/${empleadoId}/incapacidades`, {
      tipo,
      fechaInicio,
      fechaFin,
      entidadExpedidora,
      diasHabiles,
      diasTotales,
      remunerada,
      confirmarTraslape,
    });
  }

  /** CU-043. Solo PDF, JPG o PNG. */
  adjuntarSoporte(novedadId: number, formato: string, archivo: File): Observable<Soporte> {
    const datos = new FormData();
    datos.append('formato', formato);
    datos.append('archivo', archivo);
    return this.http.post<Soporte>(`${this.base}/empleados/novedades/${novedadId}/soporte`, datos);
  }

  /** CU-049. Con `periodoLaboralId`, solo las de ese vínculo (CU-018, DEC-207). */
  historial(empleadoId: number, periodoLaboralId?: number): Observable<Novedad[]> {
    const params = periodoLaboralId ? { periodoLaboralId } : undefined;
    return this.http.get<Novedad[]>(`${this.base}/empleados/${empleadoId}/historial`, { params });
  }

  /** CU-051, CU-052 · `mes` en formato AAAA-MM; sin él, el mes actual. */
  calendario(empleadoId: number, mes?: string): Observable<Calendario> {
    let parametros = new HttpParams();
    if (mes) parametros = parametros.set('mes', mes);
    return this.http.get<Calendario>(`${this.base}/empleados/${empleadoId}/calendario`, { params: parametros });
  }

  /** CU-039. El empleado sale de la sesión (DEC-089): sin id en la ruta. */
  radicarSolicitud(
    tipo: TipoDeNovedad,
    fechaInicio: string,
    fechaFin: string,
    motivo: string,
    confirmarTraslape: boolean,
  ): Observable<Novedad> {
    return this.http.post<Novedad>(`${this.base}/mi-ausentismo/solicitudes`, {
      tipo,
      fechaInicio,
      fechaFin,
      motivo,
      confirmarTraslape,
    });
  }

  /** CU-041 paso 1. */
  pendientes(): Observable<Novedad[]> {
    return this.http.get<Novedad[]>(`${this.base}/solicitudes/pendientes`);
  }

  consultarSolicitud(id: number): Observable<Novedad> {
    return this.http.get<Novedad>(`${this.base}/solicitudes/${id}`);
  }

  /** CU-041 paso 4. */
  aprobarSolicitud(
    id: number,
    diasHabiles: number,
    diasTotales: number,
    confirmarTraslape: boolean,
  ): Observable<Novedad> {
    return this.http.post<Novedad>(`${this.base}/solicitudes/${id}/aprobacion`, {
      diasHabiles,
      diasTotales,
      confirmarTraslape,
    });
  }

  /** CU-041 paso 5. */
  rechazarSolicitud(id: number, motivo: string): Observable<Novedad> {
    return this.http.post<Novedad>(`${this.base}/solicitudes/${id}/rechazo`, { motivo });
  }

  /** CU-042. 404 si la cédula no coincide con ningún empleado. */
  buscarPorCedula(cedula: string): Observable<EmpleadoBuscado> {
    return this.http.get<EmpleadoBuscado>(`${this.base}/empleados`, { params: { cedula } });
  }

  /** CU-045. */
  consultarSaldo(empleadoId: number): Observable<SaldoDeVacaciones> {
    return this.http.get<SaldoDeVacaciones>(`${this.base}/empleados/${empleadoId}/saldo-vacaciones`);
  }

  /** CU-045. 409 `SALDO_NEGATIVO`. */
  ajustarSaldo(empleadoId: number, diasDisponibles: number, observacion: string): Observable<SaldoDeVacaciones> {
    return this.http.put<SaldoDeVacaciones>(`${this.base}/empleados/${empleadoId}/saldo-vacaciones`, {
      diasDisponibles,
      observacion,
    });
  }

  /** CU-047. */
  panelDeIndicadores(desde: string, hasta: string, cargoId?: number, area?: string): Observable<ResumenDeIndicadores> {
    let parametros = new HttpParams().set('desde', desde).set('hasta', hasta);
    if (cargoId) parametros = parametros.set('cargoId', cargoId);
    if (area) parametros = parametros.set('area', area);
    return this.http.get<ResumenDeIndicadores>(`${this.base}/panel-de-indicadores`, { params: parametros });
  }

  /** CU-048 · `fecha` sin ella, hoy. */
  ausentesDelDia(fecha?: string): Observable<Novedad[]> {
    let parametros = new HttpParams();
    if (fecha) parametros = parametros.set('fecha', fecha);
    return this.http.get<Novedad[]>(`${this.base}/ausentes-del-dia`, { params: parametros });
  }

  /** CU-053 · `mes` sin él, el mes actual. */
  consolidadoGeneral(mes?: string, cargoId?: number, area?: string): Observable<FilaConsolidado[]> {
    let parametros = new HttpParams();
    if (mes) parametros = parametros.set('mes', mes);
    if (cargoId) parametros = parametros.set('cargoId', cargoId);
    if (area) parametros = parametros.set('area', area);
    return this.http.get<FilaConsolidado[]>(`${this.base}/consolidado-general`, { params: parametros });
  }

  /** DEC-167 · calendario general (todas las novedades aprobadas del mes) · `mes` sin él, el mes actual. */
  calendarioGeneral(mes?: string): Observable<NovedadDelMes[]> {
    let parametros = new HttpParams();
    if (mes) parametros = parametros.set('mes', mes);
    return this.http.get<NovedadDelMes[]>(`${this.base}/calendario-general`, { params: parametros });
  }

  /** Marcaciones del día en el panel general (M07) · `fecha` sin ella, hoy. */
  marcacionesDelDia(fecha?: string): Observable<MarcacionDelDia[]> {
    let parametros = new HttpParams();
    if (fecha) parametros = parametros.set('fecha', fecha);
    return this.http.get<MarcacionDelDia[]>(`${this.base}/marcaciones-del-dia`, { params: parametros });
  }

  /**
   * Caracterización de ausentismo (RGH-008) · `anio` sin él, el año en curso.
   * 409 `SIN_NOVEDADES_EN_EL_ANIO` si ningún año tiene novedades aprobadas.
   */
  descargarCaracterizacion(anio?: number): Observable<ArchivoDescargado> {
    let parametros = new HttpParams();
    if (anio) parametros = parametros.set('anio', anio);
    return this.http
      .get(`${this.base}/caracterizacion`, { params: parametros, observe: 'response', responseType: 'blob' })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
        })),
      );
  }

  /**
   * Soporte de una novedad (DEC-204, CU-117 paso 5) · sin `numero`, el
   * vigente. 404 si no tiene. El servidor audita la descarga.
   */
  descargarSoporte(novedadId: number, numero?: number): Observable<ArchivoDescargado> {
    let parametros = new HttpParams();
    if (numero) parametros = parametros.set('numero', numero);
    return this.http
      .get(`${this.base}/empleados/novedades/${novedadId}/soporte/descargar`, {
        params: parametros,
        observe: 'response',
        responseType: 'blob',
      })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), `soporte-novedad-${novedadId}`),
        })),
      );
  }

  /** CU-054 · rama de marcación. 409 `FECHA_FUTURA`, `EMPLEADO_NO_ACTIVO`, `MARCACION_DE_DISPOSITIVO_EXISTENTE`. */
  registrarMarcacionManual(
    empleadoId: number,
    fecha: string,
    horaEntrada: string,
    horaSalida: string,
    confirmarSincronizada: boolean,
  ): Observable<void> {
    return this.http.post<void>(`${this.base}/empleados/${empleadoId}/marcaciones-manuales`, {
      fecha,
      horaEntrada,
      horaSalida,
      confirmarSincronizada,
    });
  }
}
