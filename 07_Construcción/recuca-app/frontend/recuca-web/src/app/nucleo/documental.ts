import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { ErrorDeApi } from './interceptores';

/**
 * CU-020 · catálogo de tipos de documento. Espejo de `TipoDocumentoControlador`
 * (M03), igual que `CatalogosAdmin` lo es de `CargoControlador`/`CatalogoControlador`.
 *
 * Las formas se leyeron de los `record` del controlador y se comprobaron por
 * HTTP, conectado como `recuca_app`, en `TiposDeDocumentoComoAplicacionTest`.
 *
 * **RN-19:** nada se elimina. «Eliminar» en la interfaz es desactivar; los
 * documentos ya cargados bajo un tipo desactivado permanecen (CU-020 FA-01).
 */

export type Obligatoriedad = 'OBLIGATORIO' | 'OPCIONAL' | 'CONDICIONADO_AL_CARGO';
export type FormatoDeArchivo = 'PDF' | 'JPG' | 'PNG' | 'DOCX' | 'XLSX';

/** La lista cerrada del sistema (RF-DOC-05, DEC-030): no se ofrece ningún otro formato. */
export const FORMATOS_ADMITIDOS: readonly FormatoDeArchivo[] = ['PDF', 'JPG', 'PNG', 'DOCX', 'XLSX'];

/** Coincide con `TipoDocumentoControlador.RespuestaTipoDocumento`. */
export interface FilaDeTipoDocumento {
  id: number;
  nombre: string;
  obligatoriedad: Obligatoriedad;
  formatosAdmitidos: FormatoDeArchivo[];
  cargosQueExigen: number[];
  estado: string;
}

@Injectable({ providedIn: 'root' })
export class TiposDeDocumentoAdmin {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/documental/tipos-documento`;

  /** CU-020 paso 2 · el catálogo completo. Solo administrador. */
  listar(): Observable<FilaDeTipoDocumento[]> {
    return this.http.get<FilaDeTipoDocumento[]>(this.base);
  }

  /**
   * Los tipos activos, para el selector de CU-021/CU-022/CU-023/CU-024. Sin
   * restricción de rol: a diferencia de {@link listar}, esta la necesita
   * también el rol empleado (CU-023, CU-024), y `listar()` le respondería 403
   * — el mismo error silencioso que ya documentó `MiFicha.resolverCatalogos`
   * para los catálogos paramétricos.
   */
  seleccionables(): Observable<FilaDeTipoDocumento[]> {
    return this.http.get<FilaDeTipoDocumento[]>(`${this.base}/seleccionables`);
  }

  /**
   * CU-020 pasos 4 a 9. 409 `REGLA_DE_INTEGRIDAD` con
   * `restriccion: 'uq_tipo_documento_nombre'` si el nombre ya existe (FE-01);
   * 409 `TIPO_DOCUMENTO_SIN_FORMATOS` sin ningún formato; 409
   * `TIPO_DOCUMENTO_CONDICIONADO_SIN_CARGOS` si es condicionado sin cargos (paso 5).
   */
  crear(nombre: string, obligatoriedad: Obligatoriedad, formatosAdmitidos: FormatoDeArchivo[],
        cargosQueExigen: number[]): Observable<FilaDeTipoDocumento> {
    return this.http.post<FilaDeTipoDocumento>(this.base, { nombre, obligatoriedad, formatosAdmitidos, cargosQueExigen });
  }

  /** CU-020 FA-02 · editar. El cambio aplica hacia adelante, sin afectar los documentos ya cargados. */
  editar(id: number, nombre: string, obligatoriedad: Obligatoriedad, formatosAdmitidos: FormatoDeArchivo[],
         cargosQueExigen: number[]): Observable<FilaDeTipoDocumento> {
    return this.http.put<FilaDeTipoDocumento>(`${this.base}/${id}`,
        { nombre, obligatoriedad, formatosAdmitidos, cargosQueExigen });
  }

  /** CU-020 FA-01 · desactivar. Los documentos ya cargados bajo el tipo permanecen. */
  desactivar(id: number): Observable<FilaDeTipoDocumento> {
    return this.http.post<FilaDeTipoDocumento>(`${this.base}/${id}/desactivacion`, {});
  }

  /** DEC-079 · reactivar un tipo desactivado. */
  reactivar(id: number): Observable<FilaDeTipoDocumento> {
    return this.http.post<FilaDeTipoDocumento>(`${this.base}/${id}/reactivacion`, {});
  }
}

/** Coincide con `DocumentoEmpleadoControlador.RespuestaVersion`. */
export interface FilaDeVersion {
  numero: number;
  nombreOriginal: string;
  formato: FormatoDeArchivo;
  tamanoBytes: number;
  origen: 'ADMINISTRADOR' | 'EMPLEADO_BAJO_SOLICITUD';
}

/** Coincide con `DocumentoEmpleadoControlador.RespuestaDocumento`. */
export interface FilaDeDocumento {
  id: number;
  tipoDocumentoId: number;
  nombre: string;
  tieneVencimiento: boolean;
  fechaVencimiento: string | null;
  estado: string;
  versionActual: FilaDeVersion;
}

/**
 * CU-021 · cargar un documento a la ficha del empleado. Espejo de
 * `DocumentoEmpleadoControlador`.
 *
 * **Sin campo «formato».** El servidor lo determina inspeccionando el
 * contenido real del archivo (Arquitectura.md §6, DEC-030): declarar un
 * formato aquí no cambiaría nada y daría a entender, equivocadamente, que el
 * cliente decide el formato.
 */
@Injectable({ providedIn: 'root' })
export class DocumentosDeEmpleadoAdmin {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/documental/empleados`;

  /**
   * CU-021 pasos 2 a 9. FA-01: si ya hay un documento vigente de ese tipo, el
   * servidor lo trata como reemplazo (misma respuesta, `versionActual.numero`
   * mayor que 1) en vez de crear uno nuevo.
   *
   * Errores esperados: 409 `FORMATO_NO_RECONOCIDO` (el contenido no coincide
   * con ningún formato admitido por el sistema), 409 `FORMATO_NO_ADMITIDO`
   * (coincide con un formato, pero el tipo no lo admite), 409
   * `EMPLEADO_NO_ACTIVO` (CU-021 FE-03), 404 si el tipo no existe.
   */
  cargar(empleadoId: number, tipoDocumentoId: number, nombre: string, tieneVencimiento: boolean,
         fechaVencimiento: string | null, archivo: File): Observable<FilaDeDocumento> {
    const datos = new FormData();
    datos.set('tipoDocumentoId', String(tipoDocumentoId));
    datos.set('nombre', nombre);
    datos.set('tieneVencimiento', String(tieneVencimiento));
    if (fechaVencimiento) datos.set('fechaVencimiento', fechaVencimiento);
    datos.set('archivo', archivo, archivo.name);
    return this.http.post<FilaDeDocumento>(`${this.base}/${empleadoId}/documentos`, datos);
  }
}

// ============================================================================
// CU-022 a CU-025 · solicitudes de carga de documento
// ============================================================================

/** Coincide con `co.recuca.documental.dominio.EstadoDeSolicitud`. */
export type EstadoDeSolicitudDeCarga =
  | 'PENDIENTE_DE_APROBACION'
  | 'VIGENTE'
  | 'ATENDIDA'
  | 'RECHAZADA'
  | 'CANCELADA_POR_RETIRO';

/** Coincide con `co.recuca.documental.dominio.OrigenDeSolicitud`. */
export type OrigenDeSolicitudDeCarga = 'ADMINISTRADOR' | 'EMPLEADO';

export const ETIQUETAS_ESTADO_SOLICITUD_DE_CARGA: Record<EstadoDeSolicitudDeCarga, string> = {
  PENDIENTE_DE_APROBACION: 'Pendiente de aprobación',
  VIGENTE: 'Vigente',
  ATENDIDA: 'Atendida',
  RECHAZADA: 'Rechazada',
  CANCELADA_POR_RETIRO: 'Cancelada por retiro',
};

/** Coincide con `SolicitudDeCargaControlador.SolicitudDto`. */
export interface SolicitudDeCarga {
  id: number;
  empleadoId: number;
  tipoDocumentoId: number;
  origen: OrigenDeSolicitudDeCarga;
  estado: EstadoDeSolicitudDeCarga;
  observacion: string | null;
  motivoEmpleado: string | null;
  motivoResolucion: string | null;
  creadaEn: string;
  resueltaEn: string | null;
  atendidaEn: string | null;
}

/**
 * CU-022 a CU-025 · el ciclo de vida de las solicitudes de carga de
 * documento. Espejo de `SolicitudDeCargaControlador`, igual que
 * `nucleo/solicitudes.ts` lo es de `SolicitudControlador` (M02): son
 * recursos REST distintos, así que es un servicio propio.
 *
 * **Sin `conflictoDeSolicitud`/`codigoDeError` propios.** Reutiliza los de
 * `nucleo/solicitudes.ts` con el código `SOLICITUD_DE_CARGA_EN_CURSO` en vez
 * de `SOLICITUD_EN_CURSO`: la forma del 409 es la misma (`solicitudId`,
 * `estadoDeLaSolicitud`, `accionSugerida`), solo cambia `tipoDocumentoId` por
 * `camposEnConflicto` — ver {@link conflictoDeSolicitudDeCarga}.
 */
export interface ConflictoDeSolicitudDeCarga {
  solicitudId: number;
  estadoDeLaSolicitud: EstadoDeSolicitudDeCarga;
  tipoDocumentoId: number;
  mensaje: string;
}

export function conflictoDeSolicitudDeCarga(error: unknown): ConflictoDeSolicitudDeCarga | null {
  if (!(error instanceof ErrorDeApi) || error.estado !== 409) return null;
  const p = error.problema as Record<string, unknown> | null;
  if (!p || p['codigo'] !== 'SOLICITUD_DE_CARGA_EN_CURSO' || typeof p['solicitudId'] !== 'number') {
    return null;
  }
  return {
    solicitudId: p['solicitudId'] as number,
    estadoDeLaSolicitud: p['estadoDeLaSolicitud'] as EstadoDeSolicitudDeCarga,
    tipoDocumentoId: p['tipoDocumentoId'] as number,
    mensaje: error.message,
  };
}

@Injectable({ providedIn: 'root' })
export class SolicitudesDeCarga {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/documental/solicitudes-de-carga`;

  /**
   * CU-022 · el administrador habilita. Nace `VIGENTE`. 409 con `codigo`:
   * `EMPLEADO_NO_ACTIVO`, `SOLICITUD_DE_CARGA_EN_CURSO` (FE-01).
   */
  generarParaEmpleado(empleadoId: number, tipoDocumentoId: number,
                      observacion: string | null): Observable<SolicitudDeCarga> {
    return this.http.post<SolicitudDeCarga>(this.base, { empleadoId, tipoDocumentoId, observacion });
  }

  /** CU-024 · el empleado pide. Nace `PENDIENTE_DE_APROBACION`. Mismos 409 que CU-022. */
  iniciarPropia(tipoDocumentoId: number, motivo: string): Observable<SolicitudDeCarga> {
    return this.http.post<SolicitudDeCarga>(`${this.base}/propias`, { tipoDocumentoId, motivo });
  }

  /** CU-025 paso 1 · la bandeja del administrador. */
  pendientes(): Observable<SolicitudDeCarga[]> {
    return this.http.get<SolicitudDeCarga[]>(`${this.base}/pendientes`);
  }

  /** CU-023 paso 1 · «desde su perfil»: las solicitudes del empleado de la sesión. */
  propias(): Observable<SolicitudDeCarga[]> {
    return this.http.get<SolicitudDeCarga[]>(`${this.base}/propias`);
  }

  /** CU-023 pasos 1 y 2 / CU-025 · la solicitud concreta. Admin o el propio titular (403 para cualquier otro). */
  consultar(id: number): Observable<SolicitudDeCarga> {
    return this.http.get<SolicitudDeCarga>(`${this.base}/${id}`);
  }

  /** CU-025 · aprobar. 409 `SOLICITUD_NO_PENDIENTE` (FE-01). */
  aprobar(id: number): Observable<SolicitudDeCarga> {
    return this.http.post<SolicitudDeCarga>(`${this.base}/${id}/aprobacion`, {});
  }

  /** CU-025 · rechazar, con motivo obligatorio. Mismo 409 que aprobar. */
  rechazar(id: number, motivo: string): Observable<SolicitudDeCarga> {
    return this.http.post<SolicitudDeCarga>(`${this.base}/${id}/rechazo`, { motivo });
  }

  /**
   * CU-023 · el empleado atiende la solicitud cargando el archivo. Sin
   * `tipoDocumentoId` ni `formato`: los fija la solicitud y el contenido real
   * del archivo (Arquitectura.md §6). 409 `SOLICITUD_NO_VIGENTE` (FE-01), 409
   * `FORMATO_NO_RECONOCIDO`/`FORMATO_NO_ADMITIDO` (FE-02), 403 si la
   * solicitud no es del empleado de la sesión.
   */
  cargarDocumento(solicitudId: number, archivo: File): Observable<FilaDeDocumento> {
    const datos = new FormData();
    datos.set('archivo', archivo, archivo.name);
    return this.http.post<FilaDeDocumento>(`${this.base}/${solicitudId}/carga`, datos);
  }
}
