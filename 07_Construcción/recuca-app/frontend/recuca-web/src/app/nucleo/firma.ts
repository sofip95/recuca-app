import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { NOMBRE_POR_OMISION, nombreDeArchivo } from './descargas';
import { ArchivoDescargado } from './documental';

/**
 * M15 · Firma digital (CU-122/123/124), por OpenSign autoalojado. Espejo de
 * `EnvioAFirmaControlador` y `EvidenciaDeFirmaControlador`.
 *
 * El sondeo programado (`ActualizarEstadoDeSolicitudesDeFirmaProgramada`, cada
 * 5 minutos) es lo que actualiza el estado cuando alguien firma de verdad en
 * la página de OpenSign: esta pantalla no tiene ninguna acción para "marcar
 * como firmado", solo refrescar y esperar.
 */

/** `ck_solicitud_firma_tipo` (V16). `AD_HOC` es el único sin documento real
 * detrás mientras CU-034/035/036 (M04, contratos) no existan (DEC-097). */
export type TipoDeDocumentoFirma =
  | 'CONTRATO'
  | 'DOCUMENTO_EMPLEADO'
  | 'ACTA_REUNION'
  | 'SANCION_COMUNICADO'
  | 'COMUNICADO_MEDICO'
  | 'AD_HOC';

export const TIPOS_DE_DOCUMENTO_FIRMA: readonly TipoDeDocumentoFirma[] = [
  'AD_HOC',
  'CONTRATO',
  'DOCUMENTO_EMPLEADO',
  'ACTA_REUNION',
  'SANCION_COMUNICADO',
  'COMUNICADO_MEDICO',
];

export const ETIQUETAS_TIPO_DOCUMENTO_FIRMA: Record<TipoDeDocumentoFirma, string> = {
  AD_HOC: 'Otro documento',
  CONTRATO: 'Contrato',
  DOCUMENTO_EMPLEADO: 'Documento de empleado',
  ACTA_REUNION: 'Acta de reunión',
  SANCION_COMUNICADO: 'Sanción o comunicado',
  COMUNICADO_MEDICO: 'Comunicado médico',
};

/** `EstadoDeLaSolicitud`, literales exactos de `ck_solicitud_firma_estado`. */
export type EstadoDeLaSolicitudDeFirma =
  | 'PENDIENTE_DE_FIRMA'
  | 'FIRMADO'
  | 'RECHAZADO'
  | 'CANCELADA_POR_RETIRO'
  | 'FALLIDA';

export const ETIQUETAS_ESTADO_SOLICITUD: Record<EstadoDeLaSolicitudDeFirma, string> = {
  PENDIENTE_DE_FIRMA: 'Pendiente de firma',
  FIRMADO: 'Firmado',
  RECHAZADO: 'Rechazado',
  CANCELADA_POR_RETIRO: 'Cancelada por retiro',
  FALLIDA: 'No se pudo enviar',
};

/** `EstadoIndividualDeFirma`, literales exactos de `ck_firmante_estado`. */
export type EstadoDelFirmante = 'PENDIENTE' | 'FIRMADO' | 'RECHAZADO' | 'CANCELADO';

export const ETIQUETAS_ESTADO_FIRMANTE: Record<EstadoDelFirmante, string> = {
  PENDIENTE: 'Pendiente',
  FIRMADO: 'Firmado',
  RECHAZADO: 'Rechazado',
  CANCELADO: 'Cancelado',
};

/**
 * Reflejo de la firma en el documento dueño (DEC-200): `EstadoDeFirma` del
 * núcleo compartido. Lo traen `Contrato.estadoFirma` y
 * `FilaDeDocumento.estadoFirma`; nulo si nunca se envió a firma.
 */
export type EstadoDeFirma = 'PENDIENTE' | 'FIRMADO' | 'RECHAZADO' | 'CANCELADA';

export const ETIQUETAS_ESTADO_DE_FIRMA: Record<EstadoDeFirma, string> = {
  PENDIENTE: 'Firma pendiente',
  FIRMADO: 'Firmado',
  RECHAZADO: 'Firma rechazada',
  CANCELADA: 'Firma cancelada',
};

/** Clase de `.marca` para cada estado de firma. */
export const MARCA_ESTADO_DE_FIRMA: Record<EstadoDeFirma, string> = {
  PENDIENTE: 'marca--info',
  FIRMADO: 'marca--exito',
  RECHAZADO: 'marca--error',
  CANCELADA: 'marca--neutro',
};

/** Coincide con `EnvioAFirmaControlador.RespuestaSolicitudDeFirma`. */
export interface SolicitudDeFirmaEnviada {
  id: number;
  documentoTipo: TipoDeDocumentoFirma;
  documentoId: number;
  nombreDocumento: string | null;
  estado: EstadoDeLaSolicitudDeFirma;
  firmantes: number[];
}

/** Coincide con `EvidenciaDeFirmaControlador.RespuestaFirmante`. */
export interface FirmanteConEvidencia {
  cuentaId: number;
  /** Nombres y apellidos del titular; `null` en una cuenta sin ficha. */
  nombre: string | null;
  estado: EstadoDelFirmante;
  /** Quién firmó, según el proveedor. `null` mientras no haya firmado. */
  identidad: string | null;
  /** Instante ISO de la firma. `null` mientras no haya firmado. */
  fechaFirma: string | null;
  /** SHA-256 (hex) del documento firmado cuando Recuca registró la firma (DEC-199). `null` si no hay. */
  huellaDocumento: string | null;
  motivoRechazo: string | null;
}

/** Coincide con `EvidenciaDeFirmaControlador.RespuestaSolicitudDeFirma`. */
export interface SolicitudDeFirma {
  id: number;
  documentoTipo: TipoDeDocumentoFirma;
  documentoId: number;
  /** Etiqueta legible (p. ej. «Carta de recomendación»); `null` si no se dio. */
  nombreDocumento: string | null;
  estado: EstadoDeLaSolicitudDeFirma;
  /** Instante ISO de envío a firma. */
  enviadaEn: string;
  /** Si hay copia propia de Recuca descargable (V17); `false` en solicitudes anteriores. */
  tieneArchivoPropio: boolean;
  /** Si ya está guardada la copia propia del PDF firmado (DEC-206); la guarda el sondeo al completarse la firma. */
  tieneArchivoFirmado: boolean;
  firmantes: FirmanteConEvidencia[];
}

@Injectable({ providedIn: 'root' })
export class Firma {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/firma`;

  /**
   * CU-122 · solo administrador. Tres formas de referenciar el documento,
   * mutuamente excluyentes:
   *
   * - **Catálogo (`tipoDocumentoId` + `empleadoId`):** el archivo se guarda
   *   primero como un documento real de ese empleado (CU-021) y por eso
   *   aparece después en su ficha; el servidor fija `documentoTipo` en
   *   `DOCUMENTO_EMPLEADO`.
   * - **Contrato (`documentoTipo: 'CONTRATO'` + `documentoId`):** `documentoId`
   *   debe ser un contrato real del empleado (ver `Contratos.historial`); no
   *   se guarda archivo en M03, M04 no tiene dónde.
   * - **Otro:** ninguno de los dos anteriores — el servidor usa `AD_HOC`.
   *
   * En los tres casos el archivo queda guardado como copia propia de Recuca
   * dentro de la misma solicitud (V17), descargable con {@link descargar}.
   * `firmantes` son cuentaAccesoId, no empleadoId (ver `Cuentas.porEmpleado`).
   */
  enviar(
    archivo: File,
    documentoTipo: TipoDeDocumentoFirma,
    documentoId: number | null,
    tipoDocumentoId: number | null,
    empleadoId: number | null,
    nombreDocumento: string | null,
    firmantes: number[],
    ordenSecuencial: boolean,
  ): Observable<SolicitudDeFirmaEnviada> {
    const datos = new FormData();
    datos.append('archivo', archivo);
    datos.append('documentoTipo', documentoTipo);
    if (documentoId !== null) datos.append('documentoId', String(documentoId));
    if (tipoDocumentoId !== null) datos.append('tipoDocumentoId', String(tipoDocumentoId));
    if (empleadoId !== null) datos.append('empleadoId', String(empleadoId));
    if (nombreDocumento) datos.append('nombreDocumento', nombreDocumento);
    firmantes.forEach((f) => datos.append('firmantes', String(f)));
    datos.append('ordenSecuencial', String(ordenSecuencial));
    return this.http.post<SolicitudDeFirmaEnviada>(`${this.base}/solicitudes`, datos);
  }

  /** CU-124 · el administrador consulta cualquier solicitud por id. */
  porId(id: number): Observable<SolicitudDeFirma> {
    return this.http.get<SolicitudDeFirma>(`${this.base}/solicitudes/${id}`);
  }

  /** CU-124 FA-03 · lo que a la cuenta de la sesión le corresponde firmar o ya firmó. */
  misFirmas(): Observable<SolicitudDeFirma[]> {
    return this.http.get<SolicitudDeFirma[]>(`${this.base}/mis-firmas`);
  }

  /** Panel del administrador: solicitudes todavía `PENDIENTE_DE_FIRMA`. */
  enCurso(): Observable<SolicitudDeFirma[]> {
    return this.http.get<SolicitudDeFirma[]>(`${this.base}/solicitudes`);
  }

  /** Trazabilidad completa del administrador: todas, sin importar el estado. */
  todas(): Observable<SolicitudDeFirma[]> {
    return this.http.get<SolicitudDeFirma[]>(`${this.base}/solicitudes/todas`);
  }

  /**
   * Trazabilidad por cuenta, para el administrador (la ficha del empleado).
   * A diferencia de `misFirmas`, recibe el `cuentaAccesoId` porque quien
   * pregunta no es el titular — resuélvalo primero con `Cuentas.porEmpleado`.
   */
  porFirmante(cuentaId: number): Observable<SolicitudDeFirma[]> {
    return this.http.get<SolicitudDeFirma[]>(`${this.base}/solicitudes/firmante/${cuentaId}`);
  }

  /**
   * Una copia propia de Recuca (DEC-188, DEC-206): `firmada` (el PDF firmado),
   * `original` (lo que se envió a firma) o, sin indicar, la firmada si existe y
   * si no la original. 404 si la pedida no existe.
   */
  descargar(id: number, copia?: 'firmada' | 'original'): Observable<ArchivoDescargado> {
    const consulta = copia ? `?copia=${copia}` : '';
    return this.http
      .get(`${this.base}/solicitudes/${id}/descargar${consulta}`, { observe: 'response', responseType: 'blob' })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
        })),
      );
  }
}
