import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';

/**
 * M07 · Control de asistencia (DEC-171 a DEC-181) · CU-058, mapeo de
 * identidad. Espejo de `MapeoDeIdentidadControlador`.
 *
 * **CU-057 (sincronización con Hik-Connect) corre programada cada hora**
 * (`SincronizacionHikvisionProgramada`), sin pantalla propia; `sincronizarAhora`
 * expone su escotilla operativa (FA-01, `SincronizacionHikvisionControlador`)
 * en la misma pantalla de mapeo, para no esperar al tope de la hora. CU-059
 * (horas trabajadas) vive en `nucleo/ausentismo.ts`, sobre datos que ya
 * entrega `CalendarioDeEmpleado` (DEC-179).
 */

/**
 * CU-058 paso 2 · una fila del panel de configuración del mapeo. Una lista
 * vacía es «sin asignar»; el dominio permite más de un identificador activo
 * por empleado (más de un dispositivo, DEC-184).
 */
export interface ConfiguracionDeMapeo {
  empleadoId: number;
  cedula: string;
  nombreCompleto: string;
  identificadoresDispositivo: string[];
}

/**
 * CU-058 paso 3 · un identificador con eventos que no corresponden a ningún
 * empleado todavía.
 *
 * `nombreSugerido`/`cedulaSugerida`: lo que Hik-Connect mandó en el evento más
 * reciente de ese identificador. Es un dato del proveedor, no verificado por
 * Recuca — una sugerencia para elegir más rápido en el paso 6, nunca la
 * fuente de la verdad (esa sigue siendo la decisión del administrador).
 */
export interface IdentificadorPendiente {
  identificadorDispositivo: string;
  cantidad: number;
  masReciente: string;
  nombreSugerido: string | null;
  cedulaSugerida: string | null;
}

/** CU-058 pasos 6 y 7 · el mapeo que queda activo, y cuántos eventos pendientes se reincorporaron. */
export interface ResultadoDeAsignacion {
  empleadoId: number;
  identificadorDispositivo: string;
  eventosReprocesados: number;
}

/** CU-057 FA-01 · resultado de una sincronización, programada o manual. */
export interface ResultadoDeSincronizacion {
  resultado: 'EXITOSA' | 'PARCIAL' | 'FALLIDA';
  recibidos: number;
  incorporados: number;
  descartados: number;
  noResueltos: number;
  detalleFallo: string | null;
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

  /**
   * CU-057 FA-01 · dispara la sincronización sin esperar al tope de la hora.
   * Sin `desde`/`hasta`: retoma desde la última sincronización exitosa hasta
   * ahora, igual que el trabajo programado.
   */
  sincronizarAhora(): Observable<ResultadoDeSincronizacion> {
    return this.http.post<ResultadoDeSincronizacion>(`${entorno.baseApi}/api/asistencia/sincronizacion`, {});
  }
}
