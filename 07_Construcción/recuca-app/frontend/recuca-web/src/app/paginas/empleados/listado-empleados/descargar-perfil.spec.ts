import { describe, expect, it } from 'vitest';
import { cuantosEnElAlcance, etiquetaDeAlcance } from './descargar-perfil';

/**
 * CU-019 paso 2: el diálogo muestra cuántos empleados tiene cada alcance
 * (captura 05: «Solo empleados activos (248)»). Vitest puro.
 */
describe('cuantosEnElAlcance', () => {
  const conteo = { activos: 248, conRetirados: 279 };

  it('devuelve el conteo del alcance elegido', () => {
    expect(cuantosEnElAlcance(conteo, 'activos')).toBe(248);
    expect(cuantosEnElAlcance(conteo, 'conRetirados')).toBe(279);
  });

  it('devuelve null mientras el conteo no se conoce, no 0', () => {
    expect(cuantosEnElAlcance(null, 'activos')).toBeNull();
  });

  it('un alcance con cero empleados es 0, y se distingue de «no se sabe»', () => {
    expect(cuantosEnElAlcance({ activos: 0, conRetirados: 3 }, 'activos')).toBe(0);
  });
});

describe('etiquetaDeAlcance', () => {
  it('lleva el conteo cuando se conoce', () => {
    const conteo = { activos: 248, conRetirados: 279 };
    expect(etiquetaDeAlcance('activos', conteo)).toBe('Solo empleados activos (248)');
    expect(etiquetaDeAlcance('conRetirados', conteo)).toBe('Incluir empleados retirados (279)');
  });

  it('sin conteo, solo el texto', () => {
    expect(etiquetaDeAlcance('activos', null)).toBe('Solo empleados activos');
    expect(etiquetaDeAlcance('conRetirados', null)).toBe('Incluir empleados retirados');
  });
});
