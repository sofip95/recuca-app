import { describe, expect, it } from 'vitest';
import {
  Cuestionario,
  aPeticion,
  horaDe,
  mesCorto,
  preguntasSinResponder,
  problemasDelCuestionario,
  rutaDeConfirmacion,
  textoDelPorcentaje,
} from './capacitaciones';
import { rutaDeRegreso } from './guardas';

/** M09 (DEC-205) · las funciones puras de capacitaciones y la ruta de regreso del QR. Vitest puro, sin TestBed. */
describe('capacitaciones', () => {
  const cuestionario: Cuestionario = {
    id: 1,
    version: 2,
    puntajeMinimo: 60,
    creadoEn: '2026-11-23T12:00:00Z',
    preguntas: [
      { id: 10, enunciado: '¿A?', opciones: [{ id: 100, texto: 'a', correcta: false }, { id: 101, texto: 'b', correcta: true }] },
      { id: 11, enunciado: '¿B?', opciones: [{ id: 110, texto: 'a', correcta: true }, { id: 111, texto: 'b', correcta: false }] },
    ],
  };

  it('CU-083 FE-01 · sin programadas no muestra 0 %', () => {
    expect(textoDelPorcentaje({ porcentaje: null, programadas: 0 })).toBe('Sin actividades programadas en el periodo');
    expect(textoDelPorcentaje({ porcentaje: 33.3, programadas: 3 })).toContain('33,3');
  });

  it('CU-076 · señala preguntas sin opciones suficientes o sin respuesta correcta', () => {
    expect(problemasDelCuestionario({ puntajeMinimo: null, preguntas: [] })).toHaveLength(1);
    const p = problemasDelCuestionario({
      puntajeMinimo: 120,
      preguntas: [{ enunciado: '¿?', opciones: ['Sí', ''], indiceCorrecta: null }],
    });
    expect(p.some((x) => x.includes('dos opciones'))).toBe(true);
    expect(p.some((x) => x.includes('respuesta correcta'))).toBe(true);
    expect(p.some((x) => x.includes('0 a 100'))).toBe(true);
    expect(
      problemasDelCuestionario({ puntajeMinimo: 60, preguntas: [{ enunciado: '¿?', opciones: ['a', 'b'], indiceCorrecta: 1 }] }),
    ).toEqual([]);
  });

  it('CU-076 FA-02 · la versión vigente es el punto de partida de la siguiente', () => {
    const p = aPeticion(cuestionario);
    expect(p.puntajeMinimo).toBe(60);
    expect(p.preguntas.map((q) => q.indiceCorrecta)).toEqual([1, 0]);
    expect(aPeticion(null).preguntas).toHaveLength(1);
  });

  it('CU-077 FE-01 · las preguntas sin opción válida elegida', () => {
    expect(preguntasSinResponder(cuestionario, { 10: 101 })).toEqual([11]);
    expect(preguntasSinResponder(cuestionario, { 10: 110, 11: 110 })).toEqual([10]);
    expect(preguntasSinResponder(cuestionario, { 10: 100, 11: 111 })).toEqual([]);
  });

  it('el enlace del QR se convierte en ruta interna, y nada más', () => {
    expect(rutaDeConfirmacion('http://192.168.1.5:4200/capacitaciones/asistencia/abc_DEF-123')).toBe(
      '/capacitaciones/asistencia/abc_DEF-123',
    );
    expect(rutaDeConfirmacion('https://otro.sitio/robar')).toBeNull();
    expect(rutaDeConfirmacion(null)).toBeNull();
  });

  it('horas en la zona del negocio y meses cortos', () => {
    expect(horaDe('2026-11-23T13:00:00Z')).toBe('08:00');
    expect(mesCorto(1)).toBe('Ene');
    expect(mesCorto(12)).toBe('Dic');
  });

  it('CU-075 paso 2 · solo se vuelve a rutas internas que no sean del acceso', () => {
    expect(rutaDeRegreso('/capacitaciones/asistencia/abc')).toBe('/capacitaciones/asistencia/abc');
    expect(rutaDeRegreso('//evil.com')).toBeNull();
    expect(rutaDeRegreso('https://evil.com')).toBeNull();
    expect(rutaDeRegreso('/\\evil.com')).toBeNull();
    expect(rutaDeRegreso('/acceso/cambiar-contrasena')).toBeNull();
    expect(rutaDeRegreso('/')).toBeNull();
    expect(rutaDeRegreso(null)).toBeNull();
  });
});
