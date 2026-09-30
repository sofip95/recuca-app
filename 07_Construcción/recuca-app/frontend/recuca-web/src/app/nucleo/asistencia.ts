import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';

/**
 * M07 · Control de asistencia (DEC-171 a DEC-181) · CU-058, mapeo de
 * identidad. Espejo de `MapeoDeIdentidadControlador`.
 *
 * **Solo esta pieza de M07 tiene pantalla propia.** CU-057 (sincronización
 * con Hik-Connect) es un proceso programado sin interfaz; CU-059 (horas
 * trabajadas) vive en `nucleo/ausentismo.ts`, sobre datos que ya entrega
 * `CalendarioDeEmpleado` (DEC-179).
 */

/** CU-058 paso 2 · una fila del panel de configuración del mapeo. */
export interface ConfiguracionDeMapeo {
  empleadoId: number;
  cedula: string;
  nombreCompleto: string;
  identificadorDispositivo: string | null;
}

/** CU-058 paso 3 · un identificador con eventos que no corresponden a ningún empleado todavía. */
export interface IdentificadorPendiente {
  identificadorDispositivo: string;
  cantidad: number;
  masReciente: string;
}

/** CU-058 pasos 6 y 7 · el mapeo que queda activo, y cuántos eventos pendientes se reincorporaron. */
export interface ResultadoDeAsignacion {
  empleadoId: number;
  identificadorDispositivo: string;
  eventosReprocesados: number;
}

@Injectable({ providedIn: 'root' })
export class Asistencia {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/asistencia/mapeo-de-identidad`;

  /** CU-058 paso 2 · empleados activos, con su identificador o `null` si aún no lo tienen. */
  listar(): Observable<ConfiguracionDeMapeo[]> {
    return this.http.get<ConfiguracionDeMapeo[]>(this.base);
  }

  /** CU-058 paso 3 · identificadores con eventos sin resolver, agrupados. */
  pendientes(): Observable<IdentificadorPendiente[]> {
    return this.http.get<IdentificadorPendiente[]>(`${this.base}/pendientes`);
  }

  /**
   * CU-058 pasos 4 a 8 · asigna un identificador nuevo o confirma el que ya
   * tenía ese mismo empleado, y reprocesa sus eventos pendientes (paso 7).
   * 409 `IDENTIFICADOR_YA_ASOCIADO` (FE-01, el mensaje nombra al otro
   * empleado — usar {@link reasignar} si el dispositivo lo reutilizó),
   * `EMPLEADO_RETIRADO` (FE-02), `EMPLEADO_INEXISTENTE`.
   */
  asignar(identificadorDispositivo: string, empleadoId: number): Observable<ResultadoDeAsignacion> {
    return this.http.post<ResultadoDeAsignacion>(this.base, { identificadorDispositivo, empleadoId });
  }

  /**
   * CU-058 FA-02 · reasignación deliberada: igual que {@link asignar} pero
   * sin el rechazo de FE-01, para cuando el dispositivo reutilizó el
   * identificador de verdad. El mapeo anterior queda `REASIGNADO`, nunca se
   * pierde; las marcaciones ya incorporadas no cambian de dueño.
   */
  reasignar(identificadorDispositivo: string, empleadoId: number): Observable<ResultadoDeAsignacion> {
    return this.http.post<ResultadoDeAsignacion>(`${this.base}/reasignar`, { identificadorDispositivo, empleadoId });
  }
}
