import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { CODIGOS_DE_CATALOGO, FilaDeCargo, FilaDeValor } from './empleados';

/**
 * CU-131 (cargos) y CU-132 (catálogos paramétricos), las dos operaciones de
 * administración. Espejo de `CargoControlador` y `CatalogoControlador`, que son
 * **solo de administrador** salvo `/seleccionables`.
 *
 * Las formas no se supusieron (lección de DEC-065): se leyeron de los `record`
 * del controlador y se comprobaron por HTTP, conectado como `recuca_app`, en
 * `CargosYCatalogosComoAplicacionTest` (DEC-151).
 *
 * **RN-19, en toda esta pantalla:** nada se elimina. «Eliminar» en la interfaz es
 * desactivar; quien ya tenía el cargo o el valor asignado lo conserva.
 *
 * **DEC-080 · son DIEZ catálogos, no nueve.** `CODIGOS_DE_CATALOGO` (en
 * `empleados.ts`) son los nueve que la FICHA del empleado resuelve; esta pantalla
 * administra también `ESTADO_CAMBIO_SGSST`, que pertenece a M10 (SG-SST, fuera de
 * este ciclo) pero comparte el mismo mecanismo de catálogos. Por eso el código de
 * catálogo aquí es `string`, no el tipo cerrado `CodigoCatalogo`: restringirlo a
 * los nueve dejaría ese décimo código sin forma de administrarse, que es
 * exactamente lo que DEC-080 decidió no hacer. **El código NO se supuso: se
 * comprobó que el décimo catálogo existe y responde 200** (no 404) en
 * `CargosYCatalogosComoAplicacionTest`, después de que la primera versión de esa
 * prueba asumiera nueve y fallara.
 *
 * El nombre de cada catálogo para mostrar en pantalla (p. ej. «Género») viene del
 * propio backend (`FilaDeCatalogo.nombre`), no de una tabla fija aquí: así un
 * catálogo nuevo no exige tocar el frontend para tener etiqueta.
 */

/** Coincide con `CatalogoControlador.FilaDeCatalogo` (CU-132 paso 2). */
export interface FilaDeCatalogo {
  codigo: string;
  nombre: string;
  esClasificacionOficial: boolean;
  fuenteOficial: string | null;
  valoresActivos: number;
}

/** Coincide con `CatalogoControlador.RespuestaDesactivacion` (CU-132 FE-04). */
export interface ResultadoDeDesactivarValor {
  valor: FilaDeValorConId;
  /** Con texto solo cuando el valor es de una clasificación oficial. No bloqueó la operación. */
  advertencia: string | null;
}

/** `RespuestaValor` del backend: como `FilaDeValor`, con el catálogo al que pertenece. */
export interface FilaDeValorConId extends FilaDeValor {
  catalogo: string;
}

export interface CatalogosAgrupados {
  m02: FilaDeCatalogo[];
  otros: FilaDeCatalogo[];
}

/**
 * DEC-080 · agrupa los catálogos en «de este módulo» y «de otros módulos», sin
 * suponer que el backend diga a cuál pertenece cada uno: lo único que se sabe
 * con certeza son los nueve códigos que la ficha del empleado ya usa
 * (`codigosDeM02`); cualquier otro código —hoy solo `ESTADO_CAMBIO_SGSST`, de
 * M10— cae en «otros». El orden de cada lista es el que trae el backend.
 */
export function agruparCatalogosPorModulo(
  catalogos: readonly FilaDeCatalogo[],
  codigosDeM02: readonly string[],
): CatalogosAgrupados {
  const m02: FilaDeCatalogo[] = [];
  const otros: FilaDeCatalogo[] = [];
  for (const c of catalogos) {
    (codigosDeM02.includes(c.codigo) ? m02 : otros).push(c);
  }
  return { m02, otros };
}

@Injectable({ providedIn: 'root' })
export class CatalogosAdmin {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/empleados`;

  /** Los nueve códigos que además usa la ficha del empleado, para saber cuáles son de M02 (DEC-080). */
  readonly codigosDeM02: readonly string[] = CODIGOS_DE_CATALOGO;

  // --- CU-131 · cargos -------------------------------------------------------

  /** CU-131 paso 2 · el catálogo con el uso de cada cargo. Solo administrador. */
  cargos(): Observable<FilaDeCargo[]> {
    return this.http.get<FilaDeCargo[]>(`${this.base}/cargos`);
  }

  /** CU-131 pasos 4 a 8. 409 `REGLA_DE_INTEGRIDAD` con `restriccion: 'uq_cargo_nombre'` si el nombre ya existe (FE-01). */
  crearCargo(nombre: string, areaDependencia: string): Observable<FilaDeValorConId> {
    return this.http.post<FilaDeValorConId>(`${this.base}/cargos`, { nombre, areaDependencia });
  }

  /** CU-131 FA-02 · renombrar o reubicar. Se propaga a todos los empleados con ese cargo. */
  modificarCargo(id: number, nombre: string, areaDependencia: string): Observable<FilaDeValorConId> {
    return this.http.put<FilaDeValorConId>(`${this.base}/cargos/${id}`, { nombre, areaDependencia });
  }

  /** CU-131 FA-01 · desactivar. Quien lo tiene asignado lo conserva. */
  desactivarCargo(id: number): Observable<FilaDeValorConId> {
    return this.http.post<FilaDeValorConId>(`${this.base}/cargos/${id}/desactivacion`, {});
  }

  /** DEC-079 · reactivar un cargo desactivado. */
  reactivarCargo(id: number): Observable<FilaDeValorConId> {
    return this.http.post<FilaDeValorConId>(`${this.base}/cargos/${id}/reactivacion`, {});
  }

  // --- CU-132 · catálogos paramétricos ---------------------------------------

  /** CU-132 paso 2 · los diez catálogos (DEC-080) con su número de valores activos. */
  catalogos(): Observable<FilaDeCatalogo[]> {
    return this.http.get<FilaDeCatalogo[]>(`${this.base}/catalogos`);
  }

  /** CU-132 paso 4 · los valores de un catálogo, activos e inactivos, con su uso. */
  valoresDeCatalogo(codigo: string): Observable<FilaDeValor[]> {
    return this.http.get<FilaDeValor[]>(`${this.base}/catalogos/${codigo}/valores`);
  }

  /** CU-132 pasos 5 a 10. 409 `REGLA_DE_INTEGRIDAD` con `restriccion: 'uq_elemento_nombre'` si el nombre ya existe en ese catálogo (FE-01). */
  crearValor(codigo: string, nombre: string, orden: number): Observable<FilaDeValorConId> {
    return this.http.post<FilaDeValorConId>(`${this.base}/catalogos/${codigo}/valores`, { nombre, orden });
  }

  /** CU-132 FA-02 · renombrar o reordenar. */
  modificarValor(id: number, nombre: string, orden: number): Observable<FilaDeValorConId> {
    return this.http.put<FilaDeValorConId>(`${this.base}/catalogos/valores/${id}`, { nombre, orden });
  }

  /**
   * CU-132 FA-01 · desactivar un valor. FE-04: si pertenece a una clasificación
   * oficial (etnia, discapacidad, nivel Sisbén), la respuesta trae una
   * advertencia — la operación **ya se hizo**, la advertencia no la impide.
   */
  desactivarValor(id: number): Observable<ResultadoDeDesactivarValor> {
    return this.http.post<ResultadoDeDesactivarValor>(`${this.base}/catalogos/valores/${id}/desactivacion`, {});
  }

  /** DEC-079 · reactivar un valor desactivado. */
  reactivarValor(id: number): Observable<FilaDeValorConId> {
    return this.http.post<FilaDeValorConId>(`${this.base}/catalogos/valores/${id}/reactivacion`, {});
  }
}
