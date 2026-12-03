import { describe, expect, it } from 'vitest';
import { areasDe, formatearDias, problemaDelRango, rangoDelMes, tiposPresentes } from './reportes';

/** M13 (DEC-204) · las funciones puras de los reportes de CU-116 y CU-117. Vitest puro, sin TestBed. */
describe('reportes', () => {
  describe('rangoDelMes', () => {
    it('va del primero al último día, también en febrero bisiesto', () => {
      expect(rangoDelMes('2026-03')).toEqual({ desde: '2026-03-01', hasta: '2026-03-31' });
      expect(rangoDelMes('2028-02')).toEqual({ desde: '2028-02-01', hasta: '2028-02-29' });
      expect(rangoDelMes('2026-11')).toEqual({ desde: '2026-11-01', hasta: '2026-11-30' });
    });
  });

  describe('problemaDelRango (las reglas de RangoDelReporte)', () => {
    it('acepta un mes y un año bisiesto completo', () => {
      expect(problemaDelRango('2026-03-01', '2026-03-31')).toBeNull();
      expect(problemaDelRango('2028-01-01', '2028-12-31')).toBeNull();
      expect(problemaDelRango('2026-03-01', '2026-03-01')).toBeNull();
    });

    it('rechaza fechas faltantes, invertidas o un rango de más de 366 días', () => {
      expect(problemaDelRango('', '2026-03-31')).toMatch(/fecha inicial/);
      expect(problemaDelRango('2026-03-31', '2026-03-01')).toMatch(/anterior/);
      expect(problemaDelRango('2026-01-01', '2027-01-02')).toMatch(/366/);
    });
  });

  describe('tiposPresentes', () => {
    it('devuelve las columnas del desglose en el orden del catálogo, sin los tipos en cero', () => {
      const filas = [
        { diasPorTipo: { PERMISO: 2, ENFERMEDAD_LABORAL: 0 } },
        { diasPorTipo: { INCAPACIDAD_DE_ORIGEN_COMUN: 3, VACACIONES: 5 } },
        { diasPorTipo: {} },
      ];
      expect(tiposPresentes(filas)).toEqual(['VACACIONES', 'PERMISO', 'INCAPACIDAD_DE_ORIGEN_COMUN']);
      expect(tiposPresentes([])).toEqual([]);
    });
  });

  describe('formatearDias', () => {
    it('muestra los medios días con coma y un valor ausente con raya', () => {
      expect(formatearDias(5)).toBe('5');
      expect(formatearDias(2.5)).toBe('2,5');
      expect(formatearDias(null)).toBe('—');
      expect(formatearDias(0)).toBe('0');
    });
  });

  describe('areasDe', () => {
    it('las áreas distintas de los cargos, ordenadas y sin vacías', () => {
      expect(
        areasDe([
          { areaDependencia: 'Producción' },
          { areaDependencia: 'Administración' },
          { areaDependencia: 'Producción' },
          { areaDependencia: null },
        ]),
      ).toEqual(['Administración', 'Producción']);
    });
  });
});
