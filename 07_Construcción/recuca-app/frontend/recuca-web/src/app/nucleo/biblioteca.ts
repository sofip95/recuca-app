import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { NOMBRE_POR_OMISION, nombreDeArchivo } from './descargas';

/**
 * M11 · Biblioteca documental genérica (CU-107 a CU-110).
 *
 * **FA-03/FA-04 de CU-109 (exportar/importar estructuras comprimidas) no
 * están construidos todavía** (ver `GestionarArchivos` en el backend): esta
 * pantalla sube y descarga de a un archivo.
 */

/** CU-107 · una biblioteca del catálogo. */
export interface Biblioteca {
  id: number;
  nombre: string;
  descripcion: string | null;
  estado: 'ACTIVO' | 'DESACTIVADO';
  carpetaRaizId: number | null;
  cantidadDeArchivos: number;
}

/** CU-108 · una carpeta de la estructura jerárquica. */
export interface Carpeta {
  id: number;
  bibliotecaId: number;
  carpetaPadreId: number | null;
  nombre: string;
  estado: 'VISIBLE' | 'RETIRADO_DE_VISTA';
}

/** CU-108/CU-109 paso 2 · un archivo, sin su historial de versiones. */
export interface ArchivoResumen {
  id: number;
  nombre: string;
  estado: 'VISIBLE' | 'RETIRADO_DE_VISTA';
}

/** CU-108 paso 2 · el contenido de un nivel, de una sola vez. */
export interface ContenidoDeCarpeta {
  carpeta: Carpeta;
  subcarpetas: Carpeta[];
  archivos: ArchivoResumen[];
}

/** CU-109/CU-110 · una versión de un archivo. */
export interface Version {
  numero: number;
  nombreOriginal: string;
  formato: string;
  tamanoBytes: number;
  fechaCarga: string;
  cargadoPor: number | null;
  vigente: boolean;
}

/** CU-109 paso 5 · resultado de subir un archivo, nuevo o como versión. */
export interface ArchivoCargado {
  archivoId: number;
  nombre: string;
  version: Version;
}

export interface ArchivoDescargado {
  archivo: Blob;
  nombre: string;
}

@Injectable({ providedIn: 'root' })
export class BibliotecaDocumental {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/biblioteca`;

  // ----------------------------------------------------------------
  // CU-107 · bibliotecas
  // ----------------------------------------------------------------

  listarBibliotecas(): Observable<Biblioteca[]> {
    return this.http.get<Biblioteca[]>(`${this.base}/bibliotecas`);
  }

  crearBiblioteca(nombre: string, descripcion: string | null): Observable<Biblioteca> {
    return this.http.post<Biblioteca>(`${this.base}/bibliotecas`, { nombre, descripcion });
  }

  renombrarBiblioteca(id: number, nombre: string): Observable<Biblioteca> {
    return this.http.post<Biblioteca>(`${this.base}/bibliotecas/${id}/renombrar`, { nombre });
  }

  desactivarBiblioteca(id: number): Observable<Biblioteca> {
    return this.http.post<Biblioteca>(`${this.base}/bibliotecas/${id}/desactivacion`, {});
  }

  reactivarBiblioteca(id: number): Observable<Biblioteca> {
    return this.http.post<Biblioteca>(`${this.base}/bibliotecas/${id}/reactivacion`, {});
  }

  /** Punto de entrada de la navegación: la carpeta raíz de la biblioteca. */
  raizDe(bibliotecaId: number): Observable<Carpeta> {
    return this.http.get<Carpeta>(`${this.base}/bibliotecas/${bibliotecaId}/raiz`);
  }

  /** CU-108 FA-01 · todas las carpetas visibles de la biblioteca, para el selector de destino al mover. */
  carpetasDe(bibliotecaId: number): Observable<Carpeta[]> {
    return this.http.get<Carpeta[]>(`${this.base}/bibliotecas/${bibliotecaId}/carpetas`);
  }

  // ----------------------------------------------------------------
  // CU-108 · carpetas
  // ----------------------------------------------------------------

  /** CU-108 paso 2 · el contenido del nivel. {@code incluirRetiradas} para CU-110 FA-01. */
  contenidoDeCarpeta(id: number, incluirRetiradas = false): Observable<ContenidoDeCarpeta> {
    return this.http.get<ContenidoDeCarpeta>(
      `${this.base}/carpetas/${id}?incluirRetiradas=${incluirRetiradas}`,
    );
  }

  crearSubcarpeta(carpetaPadreId: number, bibliotecaId: number, nombre: string): Observable<Carpeta> {
    return this.http.post<Carpeta>(
      `${this.base}/carpetas/${carpetaPadreId}/subcarpetas?bibliotecaId=${bibliotecaId}`,
      { nombre },
    );
  }

  renombrarCarpeta(id: number, nombre: string): Observable<Carpeta> {
    return this.http.post<Carpeta>(`${this.base}/carpetas/${id}/renombrar`, { nombre });
  }

  /** CU-108 FA-02, antes de pedir confirmación: cuántos archivos quedarían fuera de la vista. */
  conteoDeArchivos(id: number): Observable<number> {
    return this.http.get<number>(`${this.base}/carpetas/${id}/conteo-de-archivos`);
  }

  retirarCarpeta(id: number): Observable<Carpeta> {
    return this.http.post<Carpeta>(`${this.base}/carpetas/${id}/retiro`, {});
  }

  /** CU-108 FA-03 · restaurar a la vista una carpeta antes retirada. */
  restaurarCarpeta(id: number): Observable<Carpeta> {
    return this.http.post<Carpeta>(`${this.base}/carpetas/${id}/restauracion`, {});
  }

  /** CU-108 FA-01 · mueve la carpeta, con toda su descendencia, a un nuevo contenedor. */
  moverCarpeta(id: number, carpetaPadreId: number): Observable<Carpeta> {
    return this.http.post<Carpeta>(`${this.base}/carpetas/${id}/movimiento`, { carpetaPadreId });
  }

  // ----------------------------------------------------------------
  // CU-109 · archivos
  // ----------------------------------------------------------------

  subirArchivo(carpetaId: number, archivo: File): Observable<ArchivoCargado> {
    const formulario = new FormData();
    formulario.append('archivo', archivo);
    return this.http.post<ArchivoCargado>(`${this.base}/carpetas/${carpetaId}/archivos`, formulario);
  }

  descargar(archivoId: number): Observable<ArchivoDescargado> {
    return this.http
      .get(`${this.base}/archivos/${archivoId}/descargar`, { observe: 'response', responseType: 'blob' })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
        })),
      );
  }

  // ----------------------------------------------------------------
  // CU-110 · versiones
  // ----------------------------------------------------------------

  /** CU-110 paso 2 · de la más reciente a la más antigua. */
  versiones(archivoId: number): Observable<Version[]> {
    return this.http.get<Version[]>(`${this.base}/archivos/${archivoId}/versiones`);
  }

  descargarVersion(archivoId: number, numero: number): Observable<ArchivoDescargado> {
    return this.http
      .get(`${this.base}/archivos/${archivoId}/versiones/${numero}/descargar`,
        { observe: 'response', responseType: 'blob' })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
        })),
      );
  }

  /** CU-110 FA-02 · no revierte el historial, agrega una versión nueva (INV-VAR-02). */
  restaurarVersion(archivoId: number, numero: number): Observable<Version> {
    return this.http.post<Version>(`${this.base}/archivos/${archivoId}/versiones/${numero}/restauracion`, {});
  }
}
