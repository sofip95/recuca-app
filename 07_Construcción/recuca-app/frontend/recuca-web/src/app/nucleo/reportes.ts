import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { EstadoDeNovedad, TipoDeNovedad } from './ausentismo';

/**
 * M13 (DEC-204) · CU-116 (asistencia y novedades) y CU-117 (ausentismos por
 * periodo). Espejo de `ReportesControlador`. Ningún método exporta:
 * CU-118-A no se construye, la exportación la da la caracterización RGH-008
 * del panel de ausentismo (DEC-196).
 */

/** Lo mismo que `RangoDelReporte.MAXIMO_DE_DIAS` en el servidor. */
export const MAXIMO_DE_DIAS = 366;

/** Los tres tipos de origen médico (CU-117 FA-01, artículo 30 de la Resolución 0312 de 2019). */
export const TIPOS_DE_CAUSA_MEDICA: readonly TipoDeNovedad[] = [
  'INCAPACIDAD_DE_ORIGEN_COMUN',
  'ACCIDENTE_DE_TRABAJO',
  'ENFERMEDAD_LABORAL',
];

/** Los doce tipos en el orden del catálogo (`TipoDeNovedad` del servidor), para ordenar columnas y filtros. */
export const ORDEN_DE_TIPOS: readonly TipoDeNovedad[] = [
  'VACACIONES',
  'PERMISO',
  'LICENCIA_DE_MATERNIDAD',
  'LICENCIA_DE_PATERNIDAD',
  'LICENCIA_DE_LUTO',
  'LICENCIA_DE_CALAMIDAD_DOMESTICA',
  'INCAPACIDAD_DE_ORIGEN_COMUN',
  'AUSENCIA_INJUSTIFICADA',
  'EVENTO_CAPACITACION',
  'ACCIDENTE_DE_TRABAJO',
  'ENFERMEDAD_LABORAL',
  'SANCION_DISCIPLINARIA',
];

export interface FilaDeAusentismo {
  novedadId: number;
  empleadoId: number;
  nombreEmpleado: string;
  cedula: string;
  cargo: string | null;
  area: string | null;
  tipo: TipoDeNovedad;
  fechaInicio: string;
  fechaFin: string;
  diasHabiles: number | null;
  diasTotales: number | null;
  estado: EstadoDeNovedad;
  remunerada: boolean;
  tieneSoporte: boolean;
  delPeriodoVigente: boolean;
}

export interface TotalPorTipo {
  tipo: TipoDeNovedad;
  causaMedica: boolean;
  cantidad: number;
  diasHabiles: number;
  diasTotales: number;
  porcentajeDeDias: number;
}

export interface ReporteDeAusentismos {
  desde: string;
  hasta: string;
  filas: FilaDeAusentismo[];
  totalesPorTipo: TotalPorTipo[];
  totales: { novedades: number; aprobadas: number; diasHabiles: number; diasTotales: number };
  /** FE-01 · la pantalla lo dice expresamente en vez de dibujar una tabla vacía. */
  sinNovedades: boolean;
}

export interface SoporteDeNovedad {
  numero: number;
  nombreOriginal: string;
  formato: string;
  tamanoBytes: number;
  fechaCarga: string;
  vigente: boolean;
}

export interface DetalleDeNovedad {
  novedad: FilaDeAusentismo;
  motivo: string | null;
  /** Dato de salud (Ley 1581, art. 5): solo viaja en el detalle, nunca en la tabla. */
  codigoEnfermedad: string | null;
  entidadExpedidora: string | null;
  origen: string;
  motivoResolucion: string | null;
  creadaEn: string;
  soportes: SoporteDeNovedad[];
}

export interface FiltroDeAusentismos {
  desde: string;
  hasta: string;
  tipo?: TipoDeNovedad | '';
  causaMedica?: boolean;
  estado?: EstadoDeNovedad | '';
  cargoId?: number | null;
  area?: string;
  empleadoId?: number | null;
  incluirPeriodosAnteriores?: boolean;
}

export interface FilaDeAsistencia {
  empleadoId: number;
  nombreCompleto: string;
  cedula: string;
  cargoId: number | null;
  cargo: string | null;
  area: string | null;
  diasConMarcacion: number;
  diasCubiertosPorNovedades: number;
  diasPorTipo: Partial<Record<TipoDeNovedad, number>>;
}

export interface TotalPorCargo {
  cargoId: number | null;
  cargo: string;
  area: string | null;
  empleados: number;
  diasConMarcacion: number;
  diasCubiertosPorNovedades: number;
  diasPorTipo: Partial<Record<TipoDeNovedad, number>>;
}

export interface ReporteDeAsistencia {
  desde: string;
  hasta: string;
  filas: FilaDeAsistencia[];
  totalesPorCargo: TotalPorCargo[];
}

/** Primer y último día del mes AAAA-MM: el periodo con el que abren los dos reportes. */
export function rangoDelMes(mes: string): { desde: string; hasta: string } {
  const [anio, m] = mes.split('-').map(Number);
  const ultimo = new Date(anio, m, 0).getDate();
  return { desde: `${mes}-01`, hasta: `${mes}-${String(ultimo).padStart(2, '0')}` };
}

/**
 * Las mismas reglas que `RangoDelReporte` en el servidor, para avisar antes de
 * pedir. Devuelve el mensaje, o `null` si el rango sirve.
 */
export function problemaDelRango(desde: string, hasta: string): string | null {
  if (!desde || !hasta) return 'Elija la fecha inicial y la final.';
  if (hasta < desde) return 'La fecha final no puede ser anterior a la inicial.';
  const dias = (Date.parse(`${hasta}T00:00:00Z`) - Date.parse(`${desde}T00:00:00Z`)) / 86_400_000 + 1;
  if (dias > MAXIMO_DE_DIAS) return `Un reporte abarca como máximo ${MAXIMO_DE_DIAS} días; acote el periodo.`;
  return null;
}

/** CU-116 · los tipos que aparecen en alguna fila, en el orden del catálogo: son las columnas del desglose. */
export function tiposPresentes(filas: { diasPorTipo: Partial<Record<TipoDeNovedad, number>> }[]): TipoDeNovedad[] {
  const presentes = new Set<string>();
  for (const f of filas) for (const [tipo, dias] of Object.entries(f.diasPorTipo)) if (dias) presentes.add(tipo);
  return ORDEN_DE_TIPOS.filter((t) => presentes.has(t));
}

/** Los días digitados admiten medios (RN-12): 2.5 se muestra «2,5»; un valor ausente, «—». */
export function formatearDias(dias: number | null | undefined): string {
  if (dias === null || dias === undefined) return '—';
  return Number.isInteger(dias) ? String(dias) : String(dias).replace('.', ',');
}

/** Las áreas distintas de los cargos, ordenadas, para el filtro por área. */
export function areasDe(cargos: { areaDependencia: string | null }[]): string[] {
  return [...new Set(cargos.map((c) => c.areaDependencia).filter((a): a is string => !!a))].sort((a, b) =>
    a.localeCompare(b, 'es'),
  );
}

@Injectable({ providedIn: 'root' })
export class Reportes {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/reportes`;

  /** CU-117. 409 `RANGO_INCOHERENTE`, `RANGO_DEMASIADO_AMPLIO`, `TIPO_DE_NOVEDAD_DESCONOCIDO`. */
  ausentismos(f: FiltroDeAusentismos): Observable<ReporteDeAusentismos> {
    let p = new HttpParams().set('desde', f.desde).set('hasta', f.hasta);
    if (f.tipo) p = p.set('tipo', f.tipo);
    if (f.causaMedica) p = p.set('causaMedica', true);
    if (f.estado) p = p.set('estado', f.estado);
    if (f.cargoId) p = p.set('cargoId', f.cargoId);
    if (f.area) p = p.set('area', f.area);
    if (f.empleadoId) p = p.set('empleadoId', f.empleadoId);
    if (f.incluirPeriodosAnteriores) p = p.set('incluirPeriodosAnteriores', true);
    return this.http.get<ReporteDeAusentismos>(`${this.base}/ausentismos`, { params: p });
  }

  /** CU-117 paso 5 · 404 si la novedad no existe. */
  detalle(novedadId: number): Observable<DetalleDeNovedad> {
    return this.http.get<DetalleDeNovedad>(`${this.base}/ausentismos/${novedadId}`);
  }

  /** CU-116. */
  asistencia(desde: string, hasta: string, cargoId?: number | null, area?: string): Observable<ReporteDeAsistencia> {
    let p = new HttpParams().set('desde', desde).set('hasta', hasta);
    if (cargoId) p = p.set('cargoId', cargoId);
    if (area) p = p.set('area', area);
    return this.http.get<ReporteDeAsistencia>(`${this.base}/asistencia`, { params: p });
  }
}
