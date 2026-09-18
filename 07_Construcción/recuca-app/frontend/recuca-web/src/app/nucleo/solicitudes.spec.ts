import { HttpErrorResponse } from '@angular/common/http';
import { describe, expect, it } from 'vitest';
import { ErrorDeApi } from './interceptores';
import { codigoDeError, conflictoDeSolicitud } from './solicitudes';

/**
 * Protege la lectura del 409 `SOLICITUD_EN_CURSO` (FE-01 de CU-011 y CU-012,
 * DEC-098), que dos pantallas usan para resaltar los campos en conflicto y
 * enlazar la solicitud existente. Vitest puro, sin TestBed.
 */

function error(status: number, cuerpo: unknown): ErrorDeApi {
  return new ErrorDeApi(new HttpErrorResponse({ status, error: cuerpo }));
}

const CONFLICTO = {
  status: 409,
  detail: 'Ya hay una solicitud en curso sobre esos campos.',
  codigo: 'SOLICITUD_EN_CURSO',
  solicitudId: 41,
  estadoDeLaSolicitud: 'VIGENTE',
  camposEnConflicto: ['celular', 'eps'],
  accionSugerida: 'CONSULTAR_SOLICITUD',
};

describe('conflictoDeSolicitud', () => {
  it('lee las cuatro propiedades y el mensaje del servidor', () => {
    expect(conflictoDeSolicitud(error(409, CONFLICTO))).toEqual({
      solicitudId: 41,
      estadoDeLaSolicitud: 'VIGENTE',
      camposEnConflicto: ['celular', 'eps'],
      accionSugerida: 'CONSULTAR_SOLICITUD',
      mensaje: 'Ya hay una solicitud en curso sobre esos campos.',
    });
  });

  it('devuelve null para otro código 409', () => {
    expect(
      conflictoDeSolicitud(error(409, { ...CONFLICTO, codigo: 'EMPLEADO_RETIRADO' })),
    ).toBeNull();
  });

  it('devuelve null si falta solicitudId: no se ofrece un enlace roto', () => {
    const sinId: Record<string, unknown> = { ...CONFLICTO };
    delete sinId['solicitudId'];
    expect(conflictoDeSolicitud(error(409, sinId))).toBeNull();
  });

  it('devuelve null para un error que no es de la API', () => {
    expect(conflictoDeSolicitud(new Error('x'))).toBeNull();
  });

  it('tolera camposEnConflicto ausente o con valores que no son texto', () => {
    const sinCampos = conflictoDeSolicitud(
      error(409, { ...CONFLICTO, camposEnConflicto: undefined }),
    );
    expect(sinCampos?.camposEnConflicto).toEqual([]);
    const conBasura = conflictoDeSolicitud(
      error(409, { ...CONFLICTO, camposEnConflicto: ['eps', 3] }),
    );
    expect(conBasura?.camposEnConflicto).toEqual(['eps']);
  });
});

describe('codigoDeError', () => {
  it('extrae el código del ProblemDetail', () => {
    expect(codigoDeError(error(409, { codigo: 'SOLICITUD_NO_PENDIENTE' }))).toBe(
      'SOLICITUD_NO_PENDIENTE',
    );
  });

  it('devuelve null sin cuerpo o sin código', () => {
    expect(codigoDeError(error(0, null))).toBeNull();
    expect(codigoDeError(error(500, { detail: 'x' }))).toBeNull();
    expect(codigoDeError('no es un error')).toBeNull();
  });
});
