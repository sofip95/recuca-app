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
 * Los tipos que el sistema emite (`TipoDeNotificacion` del backend, menos los dos
 * que nadie emite: `EXAMEN_MEDICO_PROXIMO` y `RETIRO_PROCESADO`). Con DEC-212 están
 * todos: antes faltaban siete y la columna «Tipo» de esos avisos salía vacía.
 */
export type TipoDeNotificacion =
  | 'CONTRATO_PROXIMO_A_VENCER'
  | 'PERIODO_DE_PRUEBA_POR_VENCER'
  | 'DOCUMENTO_PROXIMO_A_VENCER'
  | 'SOLICITUD_HABILITACION'
  | 'SOLICITUD_AUSENTISMO_PENDIENTE'
  | 'SOLICITUD_AUSENTISMO_RESUELTA'
  | 'FIRMA_PENDIENTE'
  | 'ACTIVIDAD_PROGRAMADA'
  | 'INDUCCION_PENDIENTE'
  | 'RESULTADO_DE_INDUCCION'
  | 'SEGURIDAD_DE_CUENTA';

export const ETIQUETAS_TIPO_NOTIFICACION: Record<TipoDeNotificacion, string> = {
  CONTRATO_PROXIMO_A_VENCER: 'Contrato próximo a vencer',
  PERIODO_DE_PRUEBA_POR_VENCER: 'Periodo de prueba',
  DOCUMENTO_PROXIMO_A_VENCER: 'Documento próximo a vencer',
  SOLICITUD_HABILITACION: 'Solicitud de actualización',
  SOLICITUD_AUSENTISMO_PENDIENTE: 'Solicitud de ausentismo',
  SOLICITUD_AUSENTISMO_RESUELTA: 'Respuesta a una solicitud de ausentismo',
  FIRMA_PENDIENTE: 'Documento pendiente de firma',
  ACTIVIDAD_PROGRAMADA: 'Capacitación',
  INDUCCION_PENDIENTE: 'Inducción pendiente',
  RESULTADO_DE_INDUCCION: 'Resultado de inducción',
  SEGURIDAD_DE_CUENTA: 'Seguridad de la cuenta',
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
