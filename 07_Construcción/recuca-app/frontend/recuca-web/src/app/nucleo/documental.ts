import { HttpClient } from '@angular/common/http';
import type { EstadoDeFirma } from './firma';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { NOMBRE_POR_OMISION, nombreDeArchivo } from './descargas';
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
  /** `FIRMA_DIGITAL`: la copia firmada que guarda M15 al completarse la firma (DEC-206). */
  origen: 'ADMINISTRADOR' | 'EMPLEADO_BAJO_SOLICITUD' | 'FIRMA_DIGITAL';
}

/**
 * Coincide con `DocumentoEmpleadoControlador.RespuestaDocumento`.
 *
 * `versionActual` viaja nula en las respuestas de CU-026, CU-027 y CU-029: no
 * son operaciones de carga y no tienen por qué resolver la versión vigente
 * solo para completar un campo que esas pantallas no muestran.
 */
export interface FilaDeDocumento {
  id: number;
  /** Nulo cuando el documento es «Otro»: nombre libre, sin tipo del catálogo (CU-021 FA-04). */
  tipoDocumentoId: number | null;
  nombre: string;
  tieneVencimiento: boolean;
  fechaVencimiento: string | null;
  estado: 'VIGENTE' | 'RETIRADO_DE_VISTA';
  versionActual: FilaDeVersion | null;
  /** DEC-200 · en qué va su firma digital; nulo si nunca se envió a firma. */
  estadoFirma: EstadoDeFirma | null;
  /** Solo cuando `estadoFirma` es `RECHAZADO`. */
  motivoRechazoFirma: string | null;
}

/**
 * CU-030 paso 5, DEC-031 · «vencido» no es un estado que el servidor
 * almacene ni envíe: se determina en cada consulta comparando la fecha de
 * vencimiento con la de hoy, igual que hace {@code DocumentoEmpleado
 * .estaVencido(LocalDate)} en el backend. Un documento sin vencimiento
 * nunca está vencido.
 */
export function estaVencido(fechaVencimiento: string | null): boolean {
  if (!fechaVencimiento) return false;
  const hoy = new Date();
  hoy.setHours(0, 0, 0, 0);
  return new Date(fechaVencimiento + 'T00:00:00') < hoy;
}

/** Coincide con `DocumentoControlador.RespuestaVersionDetallada` (CU-028). */
export interface FilaDeVersionDetallada {
  numero: number;
  nombreOriginal: string;
  formato: FormatoDeArchivo;
  tamanoBytes: number;
  /** `FIRMA_DIGITAL`: la copia firmada que guarda M15 al completarse la firma (DEC-206). */
  origen: 'ADMINISTRADOR' | 'EMPLEADO_BAJO_SOLICITUD' | 'FIRMA_DIGITAL';
  fechaCarga: string;
  cargadoPor: number | null;
  solicitudHabilitacionId: number | null;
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
   *
   * CU-021 FA-04 · `tipoDocumentoId` nulo carga el documento como «Otro»: sin
   * tipo del catálogo, solo el nombre libre.
   *
   * CU-017 FA-01 (DEC-207) · con `periodoLaboralId`, la carga va al vínculo que
   * cerró el retiro de un empleado retirado (la carta, la liquidación). Con
   * cualquier otro vínculo, 409 `VINCULO_NO_ADMITE_CARGA`.
   */
  cargar(empleadoId: number, tipoDocumentoId: number | null, nombre: string, tieneVencimiento: boolean,
         fechaVencimiento: string | null, archivo: File, periodoLaboralId?: number): Observable<FilaDeDocumento> {
    const datos = new FormData();
    if (periodoLaboralId) datos.set('periodoLaboralId', String(periodoLaboralId));
    if (tipoDocumentoId !== null) datos.set('tipoDocumentoId', String(tipoDocumentoId));
    datos.set('nombre', nombre);
    datos.set('tieneVencimiento', String(tieneVencimiento));
    if (fechaVencimiento) datos.set('fechaVencimiento', fechaVencimiento);
    datos.set('archivo', archivo, archivo.name);
    return this.http.post<FilaDeDocumento>(`${this.base}/${empleadoId}/documentos`, datos);
  }

  /**
   * Soporte de la ficha del administrador: los documentos del periodo
   * vigente del empleado, vigentes y retirados de la vista (CU-026, CU-028
   * FA-01, CU-029). Sin CU numerado propio (DEC-159). Con `periodoLaboralId`,
   * los de ese vínculo (CU-018, DEC-207).
   */
  listar(empleadoId: number, periodoLaboralId?: number): Observable<FilaDeDocumento[]> {
    const params = periodoLaboralId ? { periodoLaboralId } : undefined;
    return this.http.get<FilaDeDocumento[]>(`${this.base}/${empleadoId}/documentos`, { params });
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

/**
 * Coincide con `SolicitudDeCargaControlador.SolicitudDto`. `tipoDocumentoId`
 * nulo es «Otro» (V23): entonces `nombreDocumento` trae el nombre libre.
 */
export interface SolicitudDeCarga {
  id: number;
  empleadoId: number;
  tipoDocumentoId: number | null;
  nombreDocumento: string | null;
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
 * El nombre a mostrar del documento que una solicitud pide: del catálogo, o
 * el nombre libre de «Otro» (V23). Única implementación de este criterio
 * (hallazgo de revisión: cinco pantallas lo repetían cada una con su propio
 * fallback) — `nombreDelTipo` deja que cada pantalla resuelva el catálogo
 * con su propia estructura (`Map` o arreglo) sin que esta función lo sepa.
 */
export function nombreDeTipoDeSolicitud(
  s: SolicitudDeCarga,
  nombreDelTipo: (tipoDocumentoId: number) => string | undefined,
): string {
  if (s.tipoDocumentoId === null) return s.nombreDocumento ?? 'Otro';
  return nombreDelTipo(s.tipoDocumentoId) ?? `Tipo #${s.tipoDocumentoId}`;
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
   * CU-022 · el administrador habilita. Nace `VIGENTE`. `tipoDocumentoId`
   * nulo pide «Otro»: entonces `nombreDocumento` es obligatorio (V23). 409
   * con `codigo`: `EMPLEADO_NO_ACTIVO`, `SOLICITUD_DE_CARGA_EN_CURSO` (FE-01).
   */
  generarParaEmpleado(empleadoId: number, tipoDocumentoId: number | null, nombreDocumento: string | null,
                      observacion: string | null): Observable<SolicitudDeCarga> {
    return this.http.post<SolicitudDeCarga>(this.base,
        { empleadoId, tipoDocumentoId, nombreDocumento, observacion });
  }

  /** CU-024 · el empleado pide. Nace `PENDIENTE_DE_APROBACION`. Mismos 409 que CU-022. */
  iniciarPropia(tipoDocumentoId: number | null, nombreDocumento: string | null,
                motivo: string): Observable<SolicitudDeCarga> {
    return this.http.post<SolicitudDeCarga>(`${this.base}/propias`, { tipoDocumentoId, nombreDocumento, motivo });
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

// ============================================================================
// CU-026 a CU-029 · lo que le pasa a un documento ya cargado
// ============================================================================

/** El archivo de una descarga (CU-027, CU-028), con el nombre que le puso el servidor. */
export interface ArchivoDescargado {
  archivo: Blob;
  nombre: string;
}

/**
 * CU-026 (retirar), CU-027 (documentos propios), CU-028 (versiones
 * históricas) y CU-029 (corregir vencimiento). Espejo de `DocumentoControlador`
 * — un solo servicio porque el controlador también mezcla rutas de
 * administrador y de empleado bajo el mismo recurso `/documentos`.
 */
@Injectable({ providedIn: 'root' })
export class Documentos {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/documental/documentos`;

  /**
   * CU-026 pasos 3 a 7. 409 `DOCUMENTO_YA_RETIRADO` si ya estaba retirado.
   * FE-01 (documento obligatorio) es una advertencia de interfaz: quien llama
   * ya tiene la obligatoriedad del tipo por el catálogo de CU-020 y decide
   * si la muestra antes de confirmar; el servidor no la comprueba.
   */
  retirar(id: number, motivo: string): Observable<FilaDeDocumento> {
    return this.http.post<FilaDeDocumento>(`${this.base}/${id}/retiro`, { motivo });
  }

  /**
   * CU-029 pasos 3 a 7. 409 `VENCIMIENTO_INCOHERENTE` (FE-01, indicador
   * marcado sin fecha), 409 `DOCUMENTO_RETIRADO_DE_VISTA` (precondición: solo
   * documentos en la vista activa). FE-02 (fecha ya vencida) es, otra vez,
   * una advertencia de interfaz: el servidor no bloquea la corrección.
   */
  corregirVencimiento(id: number, tieneVencimiento: boolean, fechaVencimiento: string | null): Observable<FilaDeDocumento> {
    return this.http.post<FilaDeDocumento>(`${this.base}/${id}/vencimiento`, { tieneVencimiento, fechaVencimiento });
  }

  /**
   * El documento, sin `versionActual`: para prefigurar CU-028 y CU-029 sin
   * depender de haber llegado desde el listado de la ficha. Solo administrador.
   */
  consultar(id: number): Observable<FilaDeDocumento> {
    return this.http.get<FilaDeDocumento>(`${this.base}/${id}`);
  }

  /** CU-028 paso 2 · las versiones de un documento, de la más reciente a la más antigua. Solo administrador. */
  versiones(id: number): Observable<FilaDeVersionDetallada[]> {
    return this.http.get<FilaDeVersionDetallada[]>(`${this.base}/${id}/versiones`);
  }

  /** CU-028 pasos 3 y 4 · descargar una versión concreta, la vigente o una histórica. Solo administrador. */
  descargarVersion(id: number, numero: number): Observable<ArchivoDescargado> {
    return this.http
      .get(`${this.base}/${id}/versiones/${numero}/descargar`, { observe: 'response', responseType: 'blob' })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
        })),
      );
  }

  /** CU-027 paso 2 · los documentos vigentes del empleado de la sesión, en su periodo laboral actual (RN-13). */
  propios(): Observable<FilaDeDocumento[]> {
    return this.http.get<FilaDeDocumento[]>(`${this.base}/propios`);
  }

  /**
   * CU-027 pasos 3 y 4 · descargar un documento propio. FE-01 (documento de
   * otro empleado, o fuera del periodo vigente, o retirado de la vista): 404,
   * sin distinguir el motivo — el servidor no revela cuál de los tres fue.
   */
  descargarPropio(id: number): Observable<ArchivoDescargado> {
    return this.http
      .get(`${this.base}/${id}/descargar`, { observe: 'response', responseType: 'blob' })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
        })),
      );
  }
}
