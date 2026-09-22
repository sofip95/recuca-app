import { describe, expect, it } from 'vitest';
import { agruparCatalogosPorModulo, FilaDeCatalogo } from './catalogos-admin';

/**
 * DEC-080. Son diez catálogos, no nueve, y la pantalla tiene que agruparlos y
 * señalar a cuál pertenece cada uno. Vitest puro.
 */
describe('agruparCatalogosPorModulo', () => {
  const CODIGOS_DE_M02 = ['TURNO', 'GENERO', 'ETNIA'] as const;

  const catalogo = (codigo: string): FilaDeCatalogo => ({
    codigo,
    nombre: codigo,
    esClasificacionOficial: false,
    fuenteOficial: null,
    valoresActivos: 0,
  });

  it('separa los códigos de M02 de los que no lo son', () => {
    const r = agruparCatalogosPorModulo(
      [catalogo('TURNO'), catalogo('ESTADO_CAMBIO_SGSST'), catalogo('ETNIA')],
      CODIGOS_DE_M02,
    );
    expect(r.m02.map((c) => c.codigo)).toEqual(['TURNO', 'ETNIA']);
    expect(r.otros.map((c) => c.codigo)).toEqual(['ESTADO_CAMBIO_SGSST']);
  });

  it('con los diez catálogos reales, el décimo (SG-SST) es el único de «otros»', () => {
    const NUEVE = ['TURNO', 'GENERO', 'ETNIA', 'DISCAPACIDAD', 'ESTADO_CIVIL',
      'TIPO_VIVIENDA', 'MEDIO_TRANSPORTE', 'NIVEL_SISBEN', 'NIVEL_ESCOLARIDAD'];
    const diez = [...NUEVE, 'ESTADO_CAMBIO_SGSST'].map(catalogo);
    const r = agruparCatalogosPorModulo(diez, NUEVE);
    expect(r.m02).toHaveLength(9);
    expect(r.otros).toHaveLength(1);
    expect(r.otros[0].codigo).toBe('ESTADO_CAMBIO_SGSST');
  });

  it('sin catálogos de otro módulo, «otros» queda vacío, no null', () => {
    const r = agruparCatalogosPorModulo([catalogo('TURNO')], CODIGOS_DE_M02);
    expect(r.otros).toEqual([]);
  });

  it('conserva el orden en que llegó del backend dentro de cada grupo', () => {
    const r = agruparCatalogosPorModulo(
      [catalogo('ETNIA'), catalogo('TURNO'), catalogo('GENERO')],
      CODIGOS_DE_M02,
    );
    expect(r.m02.map((c) => c.codigo)).toEqual(['ETNIA', 'TURNO', 'GENERO']);
  });
});
