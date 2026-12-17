import { HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { describe, expect, it } from 'vitest';
import { ErrorDeApi, MAXIMO_DE_ARCHIVO, archivoDemasiadoGrande, conCuerpoLegible } from './interceptores';
import { advertenciaDeFechas } from './ausentismo';
import { codigoDeError } from './solicitudes';

/**
 * DEC-143. Una descarga pide el cuerpo como `Blob` (CU-019); cuando el servidor
 * responde con un error, el `ProblemDetail` llega también como `Blob`. Sin
 * leerlo, `ErrorDeApi` lo tomaba por el problema (es un objeto), no hallaba
 * `detail` y mostraba «Ocurrió un error inesperado». Vitest puro.
 */

function errorConBlob(status: number, texto: string): HttpErrorResponse {
  return new HttpErrorResponse({
    status,
    statusText: 'x',
    url: '/api/empleados/perfil-sociodemografico',
    error: new Blob([texto], { type: 'application/problem+json' }),
  });
}

const GENERICO = 'Ocurrió un error inesperado. Inténtelo de nuevo.';

describe('conCuerpoLegible', () => {
  const PROBLEMA = {
    status: 409,
    title: 'Conflict',
    detail:
      'Ningún empleado cumple los criterios seleccionados, de modo que no hay archivo que generar (CU-019 FE-01).',
    codigo: 'SIN_EMPLEADOS_EN_EL_ALCANCE',
  };

  it('convierte el Blob con un ProblemDetail en el mensaje del servidor (FE-01)', async () => {
    const legible = await firstValueFrom(conCuerpoLegible(errorConBlob(409, JSON.stringify(PROBLEMA))));
    const api = new ErrorDeApi(legible);
    expect(api.message).toBe(PROBLEMA.detail);
    expect(api.estado).toBe(409);
    expect(codigoDeError(api)).toBe('SIN_EMPLEADOS_EN_EL_ALCANCE');
  });

  it('conserva estado y url del error original', async () => {
    const legible = await firstValueFrom(conCuerpoLegible(errorConBlob(409, JSON.stringify(PROBLEMA))));
    expect(legible.status).toBe(409);
    expect(legible.url).toBe('/api/empleados/perfil-sociodemografico');
  });

  it('sin este paso el Blob se tomaría por problema y perdería el mensaje (el defecto que corrige)', () => {
    const api = new ErrorDeApi(errorConBlob(409, JSON.stringify(PROBLEMA)));
    expect(api.message).not.toBe(PROBLEMA.detail);
  });

  it('un Blob que no es JSON cae al mensaje genérico, no rompe', async () => {
    const legible = await firstValueFrom(conCuerpoLegible(errorConBlob(500, '<html>Internal error</html>')));
    expect(new ErrorDeApi(legible).message).toBe(GENERICO);
  });

  it('un Blob vacío también cae al mensaje genérico', async () => {
    const legible = await firstValueFrom(conCuerpoLegible(errorConBlob(500, '')));
    expect(new ErrorDeApi(legible).message).toBe(GENERICO);
  });

  it('no toca un error cuyo cuerpo ya es un objeto (todas las demás pantallas)', async () => {
    const original = new HttpErrorResponse({ status: 409, error: PROBLEMA });
    expect(await firstValueFrom(conCuerpoLegible(original))).toBe(original);
  });

  it('no toca un error sin cuerpo', async () => {
    const original = new HttpErrorResponse({ status: 0 });
    expect(await firstValueFrom(conCuerpoLegible(original))).toBe(original);
  });
});

/** DEC-214 · el tamaño se revisa antes de enviar, con un mensaje en español. */
describe('archivoDemasiadoGrande', () => {
  const conArchivo = (bytes: number) => {
    const datos = new FormData();
    datos.append('nombre', 'x');
    datos.append('archivo', new File([new Uint8Array(bytes)], 'escaneado.pdf'));
    return datos;
  };

  it('deja pasar un archivo de 10 MB exactos y cualquier cuerpo que no sea un formulario', () => {
    expect(archivoDemasiadoGrande(conArchivo(MAXIMO_DE_ARCHIVO))).toBeNull();
    expect(archivoDemasiadoGrande({ nombre: 'x' })).toBeNull();
    expect(archivoDemasiadoGrande(null)).toBeNull();
  });

  it('rechaza el que se pasa, nombrándolo', () => {
    const rechazo = archivoDemasiadoGrande(conArchivo(MAXIMO_DE_ARCHIVO + 1));
    const api = new ErrorDeApi(rechazo!);
    expect(api.estado).toBe(413);
    expect(api.message).toBe(
      'El archivo «escaneado.pdf» pesa 10,1 MB y el máximo es 10 MB. Redúzcalo e intente de nuevo.',
    );
  });
});

describe('advertenciaDeFechas', () => {
  const error = (codigo: string) =>
    new ErrorDeApi(new HttpErrorResponse({ status: 409, error: { detail: 'Aviso.', codigo } }));

  it('solo reconoce las dos advertencias que se pueden confirmar', () => {
    expect(advertenciaDeFechas(error('NOVEDAD_TRASLAPADA'))).toBe('Aviso.');
    expect(advertenciaDeFechas(error('NOVEDAD_ANTERIOR_AL_INGRESO'))).toBe('Aviso.');
    expect(advertenciaDeFechas(error('FECHA_IMPROBABLE'))).toBeNull();
    expect(advertenciaDeFechas(new Error('x'))).toBeNull();
  });
});
