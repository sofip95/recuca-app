import { describe, expect, it } from 'vitest';
import { AVISO_SIN_CORREO, accionesDeCuenta } from './cuentas';

/**
 * CU-003 y CU-130 desde la ficha (DEC-146). La función decide qué botones se
 * dibujan; el servidor vuelve a comprobarlo todo. Vitest puro, sin TestBed.
 */
describe('accionesDeCuenta', () => {
  const habilitada = (yaInicioSesion: boolean) => ({ estado: 'HABILITADA' as const, yaInicioSesion });

  it('sin cuenta y activo: solo crear (CU-003; un empleado puede existir sin cuenta, DEC-017)', () => {
    expect(accionesDeCuenta('ACTIVO', null)).toEqual({
      crear: true,
      restablecer: false,
      corregirCorreo: false,
      motivoSinAcciones: null,
    });
  });

  it('cuenta habilitada que ya inició sesión: restablecer, y el correo ya no se corrige (RF-USR-01)', () => {
    expect(accionesDeCuenta('ACTIVO', habilitada(true))).toEqual({
      crear: false,
      restablecer: true,
      corregirCorreo: false,
      motivoSinAcciones: null,
    });
  });

  it('cuenta habilitada que aún no inició sesión: restablecer y corregir el correo (CU-003 FA-01)', () => {
    const a = accionesDeCuenta('ACTIVO', habilitada(false));
    expect(a.restablecer).toBe(true);
    expect(a.corregirCorreo).toBe(true);
    expect(a.crear).toBe(false);
  });

  it('retirado sin cuenta: ninguna acción y dice por qué (RN-11)', () => {
    const a = accionesDeCuenta('RETIRADO', null);
    expect(a.crear || a.restablecer || a.corregirCorreo).toBe(false);
    expect(a.motivoSinAcciones).toContain('Solo los empleados activos');
  });

  it('retirado con cuenta: ninguna acción, aunque la cuenta figure habilitada', () => {
    const a = accionesDeCuenta('RETIRADO', habilitada(false));
    expect(a.crear || a.restablecer || a.corregirCorreo).toBe(false);
    expect(a.motivoSinAcciones).not.toBeNull();
  });

  it('cuenta deshabilitada de un activo: ninguna acción; se rehabilita al reingresar, no a mano', () => {
    const a = accionesDeCuenta('ACTIVO', { estado: 'DESHABILITADA', yaInicioSesion: true });
    expect(a.crear || a.restablecer || a.corregirCorreo).toBe(false);
    expect(a.motivoSinAcciones).toContain('reingresa');
  });
});

describe('AVISO_SIN_CORREO', () => {
  it('no afirma que se avisó: dice lo contrario y por qué (DEC-205)', () => {
    expect(AVISO_SIN_CORREO).toContain('no ha sido avisado');
    expect(AVISO_SIN_CORREO).toContain('servidor de correo');
    expect(AVISO_SIN_CORREO.toLowerCase()).not.toContain('se envió');
  });
});
