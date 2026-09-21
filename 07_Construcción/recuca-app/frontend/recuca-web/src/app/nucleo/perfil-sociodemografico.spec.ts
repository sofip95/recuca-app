import { describe, expect, it } from 'vitest';
import { criteriosDeExportacion, parametrosDePerfil } from './empleados';

/**
 * CU-019. La exportación recibe `cargo` y `turno` donde el listado recibe
 * `cargoId` y `turnoId`: enviar los del listado no da error, el servidor los
 * ignora y exporta a todos. Estas pruebas fijan los nombres que el backend
 * espera (`EmpleadoControlador.perfilSociodemografico`). Vitest puro.
 */
describe('parametrosDePerfil', () => {
  it('usa cargo y turno, no cargoId ni turnoId', () => {
    const p = parametrosDePerfil(
      { busqueda: 'lópez', cargoId: 7, area: 'Producción', turnoId: 3, tipoContrato: 'TERMINO_INDEFINIDO' },
      false,
    );
    expect(p.get('cargo')).toBe('7');
    expect(p.get('turno')).toBe('3');
    expect(p.has('cargoId')).toBe(false);
    expect(p.has('turnoId')).toBe(false);
    expect(p.get('busqueda')).toBe('lópez');
    expect(p.get('area')).toBe('Producción');
    expect(p.get('tipoContrato')).toBe('TERMINO_INDEFINIDO');
  });

  it('envía incluirRetirados siempre', () => {
    expect(parametrosDePerfil({}, false).get('incluirRetirados')).toBe('false');
    expect(parametrosDePerfil({}, true).get('incluirRetirados')).toBe('true');
  });

  it('no envía un filtro que no está puesto, y sí un id 0 válido', () => {
    expect(parametrosDePerfil({}, false).keys()).toEqual(['incluirRetirados']);
    expect(parametrosDePerfil({ cargoId: 0 }, false).get('cargo')).toBe('0');
  });

  it('no manda paginación: la exportación no pagina', () => {
    const p = parametrosDePerfil({ cargoId: 1 }, true);
    expect(p.has('pagina')).toBe(false);
    expect(p.has('tamano')).toBe(false);
    expect(p.has('tamanoPagina')).toBe(false);
  });
});

describe('criteriosDeExportacion', () => {
  it('limpia como la búsqueda: recorta el texto, vacío es sin filtro, ids a número', () => {
    expect(
      criteriosDeExportacion({
        busqueda: '  ana  ',
        area: '',
        cargoId: '12',
        turnoId: '',
        tipoContrato: '',
      }),
    ).toEqual({
      busqueda: 'ana',
      area: undefined,
      cargoId: 12,
      turnoId: undefined,
      tipoContrato: undefined,
    });
  });

  it('una búsqueda solo de espacios no filtra', () => {
    const c = criteriosDeExportacion({
      busqueda: '   ',
      area: '',
      cargoId: '',
      turnoId: '',
      tipoContrato: '',
    });
    expect(c.busqueda).toBeUndefined();
  });
});
