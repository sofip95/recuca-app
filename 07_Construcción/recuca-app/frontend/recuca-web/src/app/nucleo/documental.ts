import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';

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
