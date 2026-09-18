import { describe, expect, it } from 'vitest';
import { CampoHabilitable } from '../../nucleo/solicitudes';
import { ETIQUETAS_GRUPO_CAMPO, ORDEN_DE_GRUPOS, agruparCampos, alternarCampo } from './agrupacion';

/**
 * Protege la agrupación del selector de campos de CU-011 y CU-012 (DEC-119).
 * Mismo patrón que `ficha-form.spec.ts`: Vitest puro, sin TestBed, porque lo
 * que se prueba son funciones y no la plantilla.
 */

// Desordenado a propósito: el servidor no garantiza el orden de los grupos.
const CATALOGO: CampoHabilitable[] = [
  { codigo: 'talla_calzado', nombre: 'Talla de calzado', grupo: 'TALLAS' },
  { codigo: 'celular', nombre: 'Celular', grupo: 'IDENTIDAD' },
  { codigo: 'eps', nombre: 'EPS', grupo: 'LABORAL' },
  { codigo: 'nombres', nombre: 'Nombres', grupo: 'IDENTIDAD' },
  { codigo: 'arl', nombre: 'ARL', grupo: 'LABORAL' },
];

describe('agruparCampos', () => {
  it('ordena los grupos como el Anexo D y conserva el orden de llegada dentro de cada uno', () => {
    const grupos = agruparCampos(CATALOGO);
    expect(grupos.map((g) => g.grupo)).toEqual(['IDENTIDAD', 'LABORAL', 'TALLAS']);
    expect(grupos[0].campos.map((c) => c.codigo)).toEqual(['celular', 'nombres']);
    expect(grupos[1].campos.map((c) => c.codigo)).toEqual(['eps', 'arl']);
  });

  it('no inventa «Seguridad social»: EPS y ARL quedan dentro de Datos laborales', () => {
    const titulos = agruparCampos(CATALOGO).map((g) => g.titulo);
    expect(titulos).toContain('Datos laborales');
    expect(titulos.some((t) => /seguridad social/i.test(t))).toBe(false);
  });

  it('no descarta un grupo desconocido: lo pone al final con su código como título', () => {
    const grupos = agruparCampos([...CATALOGO, { codigo: 'x', nombre: 'X', grupo: 'NUEVO' }]);
    const ultimo = grupos[grupos.length - 1];
    expect(ultimo.grupo).toBe('NUEVO');
    expect(ultimo.titulo).toBe('NUEVO');
    expect(ultimo.campos).toHaveLength(1);
  });

  it('devuelve una lista vacía para un catálogo vacío', () => {
    expect(agruparCampos([])).toEqual([]);
  });

  it('tiene título para las seis categorías y solo para ellas', () => {
    expect(ORDEN_DE_GRUPOS).toHaveLength(6);
    expect(Object.keys(ETIQUETAS_GRUPO_CAMPO).sort()).toEqual([...ORDEN_DE_GRUPOS].sort());
  });
});

describe('alternarCampo', () => {
  it('marca un campo que no estaba', () => {
    expect(alternarCampo([], 'eps', CATALOGO)).toEqual(['eps']);
  });

  it('desmarca un campo que estaba', () => {
    expect(alternarCampo(['eps', 'arl'], 'eps', CATALOGO)).toEqual(['arl']);
  });

  it('ordena por el catálogo, no por el orden de los clics', () => {
    let s: string[] = [];
    s = alternarCampo(s, 'arl', CATALOGO);
    s = alternarCampo(s, 'celular', CATALOGO);
    s = alternarCampo(s, 'talla_calzado', CATALOGO);
    expect(s).toEqual(['talla_calzado', 'celular', 'arl']);
  });

  it('no muta la selección recibida', () => {
    const original = ['eps'];
    alternarCampo(original, 'arl', CATALOGO);
    expect(original).toEqual(['eps']);
  });

  it('no pierde en silencio un código que no está en el catálogo', () => {
    expect(alternarCampo(['desconocido'], 'eps', CATALOGO)).toEqual(['eps', 'desconocido']);
  });
});
