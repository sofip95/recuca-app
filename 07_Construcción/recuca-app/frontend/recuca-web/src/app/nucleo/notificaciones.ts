import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { entorno } from '../../entornos/entorno';

/**
 * M14 · CU-119 (recibido, no expuesto por HTTP), CU-120 (bandeja) y CU-121
 * (anticipación). Espejo de `NotificacionControlador` y
 * `ConfiguracionDeAnticipacionControlador`.
 */

/**
 * Solo los tipos que este ciclo emite de verdad (M01 seguridad, M03 CU-030,
 * M04 CU-037, y desde DEC-164 el ciclo de solicitudes de M02/M03). `ck_notificacion_tipo`
 * en la base admite más —para M05, M09 y M10, que llegarán con esos
 * módulos—, pero listarlos aquí antes de que exista quien los emita
 * anunciaría un filtro que nunca encontraría nada (DEC-115, mismo criterio
 * que las entradas de navegación).
 */
export type TipoDeNotificacion =
  | 'DOCUMENTO_PROXIMO_A_VENCER'
  | 'CONTRATO_PROXIMO_A_VENCER'
  | 'SEGURIDAD_DE_CUENTA'
  | 'SOLICITUD_HABILITACION';

export const ETIQUETAS_TIPO_NOTIFICACION: Record<TipoDeNotificacion, string> = {
  DOCUMENTO_PROXIMO_A_VENCER: 'Documento próximo a vencer',
  CONTRATO_PROXIMO_A_VENCER: 'Contrato próximo a vencer',
  SEGURIDAD_DE_CUENTA: 'Seguridad de la cuenta',
  SOLICITUD_HABILITACION: 'Solicitud de habilitación',
};

export type EstadoDeNotificacion = 'NO_LEIDA' | 'LEIDA';

/** Coincide con `NotificacionControlador.RespuestaNotificacion`. */
export interface Notificacion {
  id: number;
  tipo: TipoDeNotificacion;
  titulo: string;
  descripcion: string | null;
  origenEntidadTipo: string | null;
  origenEntidadId: number | null;
  estado: EstadoDeNotificacion;
  canal: 'INTERNO' | 'INTERNO_Y_CORREO';
  emitidaEn: string;
  leidaEn: string | null;
}

/** Coincide con `HitosDeAnticipacion.Hito` y `ck_hito_unidad`. */
export type UnidadDeHito = 'DIAS_CALENDARIO' | 'MESES';

export interface Hito {
  cantidad: number;
  unidad: UnidadDeHito;
}

export const ETIQUETAS_UNIDAD_HITO: Record<UnidadDeHito, string> = {
  DIAS_CALENDARIO: 'días',
  MESES: 'meses',
};

@Injectable({ providedIn: 'root' })
export class Notificaciones {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/notificaciones`;

  /**
   * CU-120 FA-03 · el indicador de pendientes visible en todas las pantallas
   * (armazón). Es responsabilidad de quien llama refrescarlo tras un cambio
   * (abrir una notificación, marcar varias): el servicio no adivina cuándo
   * cambió, solo guarda el último valor conocido.
   */
  readonly contadorNoLeidas = signal(0);

  /** CU-120 pasos 1 y 2, FA-01 (filtro opcional por tipo o por estado). */
  bandeja(tipo?: TipoDeNotificacion | null, estado?: EstadoDeNotificacion | null): Observable<Notificacion[]> {
    let parametros = new HttpParams();
    if (tipo) parametros = parametros.set('tipo', tipo);
    if (estado) parametros = parametros.set('estado', estado);
    return this.http.get<Notificacion[]>(this.base, { params: parametros });
  }

  /** Refresca {@link contadorNoLeidas} desde el servidor. */
  refrescarContador(): void {
    this.http.get<number>(`${this.base}/no-leidas/contador`).subscribe({
      next: (n) => this.contadorNoLeidas.set(n),
      error: () => undefined, // El indicador es un lujo: si falla, se queda con el último valor conocido.
    });
  }

  /** CU-120 pasos 3 y 4 · abrir marca como leída. */
  abrir(id: number): Observable<Notificacion> {
    return this.http.post<Notificacion>(`${this.base}/${id}/leida`, {}).pipe(tap(() => this.refrescarContador()));
  }

  /** CU-120 FA-02 · marcar varias como leídas sin abrirlas una a una. */
  marcarVariasComoLeidas(ids: readonly number[]): Observable<number> {
    return this.http
      .post<number>(`${this.base}/leidas`, { ids })
      .pipe(tap(() => this.refrescarContador()));
  }

  /** CU-121 paso 2. */
  leerConfiguracionDeAnticipacion(): Observable<Hito[]> {
    return this.http.get<Hito[]>(`${this.base}/configuracion-de-anticipacion`);
  }

  /**
   * CU-121 pasos 3 a 6. 409 `SIN_HITOS` (FE-01), `HITO_DUPLICADO` o
   * `HITO_NO_POSITIVO` (FE-02).
   */
  actualizarConfiguracionDeAnticipacion(hitos: readonly Hito[]): Observable<Hito[]> {
    return this.http.put<Hito[]>(`${this.base}/configuracion-de-anticipacion`, { hitos });
  }

  /** CU-121 FA-01 · restablecer un mes, quince días y ocho días. */
  restablecerConfiguracionPorDefecto(): Observable<Hito[]> {
    return this.http.post<Hito[]>(`${this.base}/configuracion-de-anticipacion/restablecer`, {});
  }
}
