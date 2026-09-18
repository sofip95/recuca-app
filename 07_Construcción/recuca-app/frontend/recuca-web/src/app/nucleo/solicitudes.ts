import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { ErrorDeApi } from './interceptores';

/**
 * Tipos y operaciones de CU-011 a CU-014 (RN-02): el ciclo de vida de las
 * solicitudes de actualización de datos. Espejo de `SolicitudControlador` del
 * backend, igual que `nucleo/empleados.ts` lo es de `EmpleadoControlador` —son
 * recursos REST distintos (`/api/solicitudes` frente a `/api/empleados`), así
 * que es un servicio propio y no más métodos colgados de `Empleados`.
 *
 * `GET /mi-ficha` y `PUT /mi-ficha` (CU-010, CU-014) siguen en `Empleados`:
 * ahí vive el recurso `/api/empleados/mi-ficha` en el backend, y este archivo
 * no lo duplica.
 */

/** Estado de la solicitud. Coincide con `co.recuca.empleados.dominio.EstadoDeSolicitud`. */
export type EstadoDeSolicitud =
  | 'PENDIENTE_DE_APROBACION'
  | 'VIGENTE'
  | 'ATENDIDA'
  | 'RECHAZADA'
  | 'CANCELADA_POR_RETIRO';

/** Quién la inició. Coincide con `co.recuca.empleados.dominio.OrigenDeSolicitud`. */
export type OrigenDeSolicitud = 'ADMINISTRADOR' | 'EMPLEADO';

/** Etiquetas legibles del estado, para las dos pantallas que lo muestran. */
export const ETIQUETAS_ESTADO_SOLICITUD: Record<EstadoDeSolicitud, string> = {
  PENDIENTE_DE_APROBACION: 'Pendiente de aprobación',
  VIGENTE: 'Vigente',
  ATENDIDA: 'Atendida',
  RECHAZADA: 'Rechazada',
  CANCELADA_POR_RETIRO: 'Cancelada por retiro',
};

/**
 * Un campo habilitable (DEC-029: el catálogo vive en metadatos). `grupo`
 * coincide con una de las 6 categorías reales del Anexo D
 * (`IDENTIDAD`, `MEDICA_EMERGENCIA`, `LABORAL`, `SOCIAL`, `INFORMACION_DE_VIDA`,
 * `TALLAS`) — «Seguridad social» no es una de ellas, es una reagrupación visual
 * del frontend (ver `frontend/LEEME.md`).
 */
export interface CampoHabilitable {
  codigo: string;
  nombre: string;
  grupo: string;
}

/** Una solicitud, tal como la devuelve el servidor. Coincide con `SolicitudDto`. */
export interface Solicitud {
  id: number;
  empleadoId: number;
  origen: OrigenDeSolicitud;
  estado: EstadoDeSolicitud;
  campos: string[];
  observacion: string | null;
  motivoEmpleado: string | null;
  motivoResolucion: string | null;
  creadaEn: string;
  resueltaEn: string | null;
  atendidaEn: string | null;
  /** Derivado por el servidor: `estado === 'VIGENTE'`. No se recalcula aquí. */
  habilitaEdicion: boolean;
}

/** CU-011 · el cuerpo de `POST /api/solicitudes`. */
export interface PeticionDelAdministrador {
  empleadoId: number;
  campos: string[];
  observacion: string | null;
}

/** CU-012 · el cuerpo de `POST /api/solicitudes/propias`. Sin `empleadoId`: sale de la sesión (DEC-089). */
export interface PeticionDelEmpleado {
  campos: string[];
  motivo: string;
}

/** CU-013 · el cuerpo de `POST /api/solicitudes/{id}/rechazo`. */
export interface PeticionDeRechazo {
  motivo: string;
}

/**
 * FE-01 de CU-011 y CU-012 (DEC-098): el 409 `SOLICITUD_EN_CURSO`, con las
 * propiedades que `ManejadorDeErrores` añade al ProblemDetail. Los nombres
 * salen del contrato ya documentado en `generarParaEmpleado`.
 */
export interface ConflictoDeSolicitud {
  solicitudId: number;
  estadoDeLaSolicitud: EstadoDeSolicitud;
  camposEnConflicto: string[];
  /** Se conserva tal cual llega; el cliente no la interpreta. */
  accionSugerida: string | null;
  mensaje: string;
}

/**
 * Extrae el conflicto de un error, o `null` si el error no es un 409
 * `SOLICITUD_EN_CURSO` bien formado. Un conflicto sin `solicitudId` numérico
 * se trata como error genérico: la pantalla ofrecería un enlace roto.
 */
export function conflictoDeSolicitud(error: unknown): ConflictoDeSolicitud | null {
  if (!(error instanceof ErrorDeApi) || error.estado !== 409) return null;
  const p = error.problema as Record<string, unknown> | null;
  if (!p || p['codigo'] !== 'SOLICITUD_EN_CURSO' || typeof p['solicitudId'] !== 'number') {
    return null;
  }
  const campos = Array.isArray(p['camposEnConflicto'])
    ? (p['camposEnConflicto'] as unknown[]).filter((c): c is string => typeof c === 'string')
    : [];
  return {
    solicitudId: p['solicitudId'] as number,
    estadoDeLaSolicitud: p['estadoDeLaSolicitud'] as EstadoDeSolicitud,
    camposEnConflicto: campos,
    accionSugerida: typeof p['accionSugerida'] === 'string' ? (p['accionSugerida'] as string) : null,
    mensaje: error.message,
  };
}

/** El `codigo` del ProblemDetail, si lo trae. */
export function codigoDeError(error: unknown): string | null {
  if (!(error instanceof ErrorDeApi)) return null;
  const codigo = (error.problema as Record<string, unknown> | null)?.['codigo'];
  return typeof codigo === 'string' ? codigo : null;
}

@Injectable({ providedIn: 'root' })
export class Solicitudes {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/solicitudes`;

  /** Paso 2 de CU-011 y de CU-012: los mismos campos para las dos vías. */
  camposHabilitables(): Observable<CampoHabilitable[]> {
    return this.http.get<CampoHabilitable[]>(`${this.base}/campos-habilitables`);
  }

  /**
   * CU-011 · el administrador habilita. Nace `VIGENTE`. 409 con `codigo`:
   * - `EMPLEADO_RETIRADO`, `EMPLEADO_SIN_CUENTA` (precondiciones RN-11).
   * - `CAMPO_NO_HABILITABLE`, `SOLICITUD_SIN_CAMPOS`.
   * - `SOLICITUD_EN_CURSO` (FE-01, DEC-098): trae `solicitudId`,
   *   `estadoDeLaSolicitud`, `camposEnConflicto`, `accionSugerida`.
   */
  generarParaEmpleado(peticion: PeticionDelAdministrador): Observable<Solicitud> {
    return this.http.post<Solicitud>(this.base, peticion);
  }

  /**
   * CU-012 · el empleado pide. Nace `PENDIENTE_DE_APROBACION`. Mismos 409 que
   * CU-011 salvo `EMPLEADO_SIN_CUENTA` (no aplica: quien llama ya tiene sesión).
   */
  iniciarPropia(peticion: PeticionDelEmpleado): Observable<Solicitud> {
    return this.http.post<Solicitud>(`${this.base}/propias`, peticion);
  }

  /** CU-014 paso 1 · las solicitudes del empleado de la sesión, la última primero. */
  propias(): Observable<Solicitud[]> {
    return this.http.get<Solicitud[]>(`${this.base}/propias`);
  }

  /** CU-013 paso 1 · la bandeja del administrador. */
  pendientes(): Observable<Solicitud[]> {
    return this.http.get<Solicitud[]>(`${this.base}/pendientes`);
  }

  /** CU-013 · la solicitud concreta, con sus campos y su motivo. */
  consultar(id: number): Observable<Solicitud> {
    return this.http.get<Solicitud>(`${this.base}/${id}`);
  }

  /** CU-013 · aprobar. 409 `SOLICITUD_NO_PENDIENTE` (FE-01, incluye cancelada por retiro). */
  aprobar(id: number): Observable<Solicitud> {
    return this.http.post<Solicitud>(`${this.base}/${id}/aprobacion`, {});
  }

  /** CU-013 · rechazar, con motivo obligatorio. Mismo 409 que aprobar. */
  rechazar(id: number, motivo: string): Observable<Solicitud> {
    const cuerpo: PeticionDeRechazo = { motivo };
    return this.http.post<Solicitud>(`${this.base}/${id}/rechazo`, cuerpo);
  }
}
