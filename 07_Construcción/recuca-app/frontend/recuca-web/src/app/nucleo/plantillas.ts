import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import type { TipoContrato } from './contratos';
import { NOMBRE_POR_OMISION, nombreDeArchivo } from './descargas';

/**
 * CU-036 (plantillas de contrato) y CU-034 (generar el documento del
 * contrato), DEC-202. Coincide con `PlantillaDeContratoControlador`.
 */

/** Un campo que una plantilla puede usar, escrito en el Word como `{{codigo}}`. */
export interface CampoDePlantilla {
  codigo: string;
  origen: 'EMPLEADO' | 'CONTRATO';
  descripcion: string;
}

export interface VersionDePlantilla {
  id: number;
  numero: number;
  nombreOriginal: string;
  creadaEn: string;
  vigente: boolean;
  campos: CampoDePlantilla[];
}

export interface PlantillaDeContrato {
  id: number;
  nombre: string;
  tipoContrato: TipoContrato;
  estado: 'ACTIVO' | 'DESACTIVADO';
  versionVigente: VersionDePlantilla;
}

/** CU-034 paso 2 · solo lo necesario para elegir. */
export interface PlantillaDisponible {
  id: number;
  nombre: string;
  tipoContrato: TipoContrato;
}

export interface DocumentoGeneradoDeContrato {
  numero: number;
  plantilla: string | null;
  versionPlantilla: number | null;
  generadoEn: string;
  vigente: boolean;
  nombreArchivo: string;
}

export interface ArchivoDescargado {
  archivo: Blob;
  nombre: string;
}

@Injectable({ providedIn: 'root' })
export class PlantillasDeContrato {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/contratos`;

  campos(): Observable<CampoDePlantilla[]> {
    return this.http.get<CampoDePlantilla[]>(`${this.base}/plantillas/campos`);
  }

  listar(): Observable<PlantillaDeContrato[]> {
    return this.http.get<PlantillaDeContrato[]>(`${this.base}/plantillas`);
  }

  /**
   * CU-036 · 409 `PLANTILLA_NO_ES_WORD`, `CAMPO_VARIABLE_INEXISTENTE` (FE-01,
   * el detalle dice cuáles), `PLANTILLA_DUPLICADA`, `PLANTILLA_ILEGIBLE`.
   */
  crear(nombre: string, tipoContrato: TipoContrato, archivo: File): Observable<PlantillaDeContrato> {
    const datos = new FormData();
    datos.append('nombre', nombre);
    datos.append('tipoContrato', tipoContrato);
    datos.append('archivo', archivo);
    return this.http.post<PlantillaDeContrato>(`${this.base}/plantillas`, datos);
  }

  /** CU-036 FA-02 · mismos errores que `crear`, más `PLANTILLA_DESACTIVADA`. */
  nuevaVersion(id: number, archivo: File): Observable<PlantillaDeContrato> {
    const datos = new FormData();
    datos.append('archivo', archivo);
    return this.http.post<PlantillaDeContrato>(`${this.base}/plantillas/${id}/versiones`, datos);
  }

  /** CU-036 FA-01. No hay eliminar (FE-02, RN-19). */
  desactivar(id: number): Observable<PlantillaDeContrato> {
    return this.http.post<PlantillaDeContrato>(`${this.base}/plantillas/${id}/desactivacion`, {});
  }

  descargarVersion(versionId: number): Observable<ArchivoDescargado> {
    return this.descargar(`${this.base}/plantillas/versiones/${versionId}/descargar`);
  }

  /** CU-034 paso 2 · vacío = FE-01: no hay plantilla activa para ese tipo. */
  disponiblesPara(contratoId: number): Observable<PlantillaDisponible[]> {
    return this.http.get<PlantillaDisponible[]>(`${this.base}/${contratoId}/plantillas-disponibles`);
  }

  /**
   * CU-034 · 409 `DATOS_INCOMPLETOS_PARA_PLANTILLA` (FE-02, dice qué falta),
   * `CONTRATO_NO_VIGENTE`, `PLANTILLA_DESACTIVADA`, `PLANTILLA_DE_OTRO_TIPO`;
   * 502 `CONVERSION_A_PDF_NO_DISPONIBLE` (FE-03, no se guardó nada).
   */
  generar(contratoId: number, plantillaId: number): Observable<DocumentoGeneradoDeContrato> {
    return this.http.post<DocumentoGeneradoDeContrato>(`${this.base}/${contratoId}/documentos-generados`,
        { plantillaId });
  }

  documentosGenerados(contratoId: number): Observable<DocumentoGeneradoDeContrato[]> {
    return this.http.get<DocumentoGeneradoDeContrato[]>(`${this.base}/${contratoId}/documentos-generados`);
  }

  private descargar(url: string): Observable<ArchivoDescargado> {
    return this.http.get(url, { observe: 'response', responseType: 'blob' }).pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
        })),
    );
  }
}
