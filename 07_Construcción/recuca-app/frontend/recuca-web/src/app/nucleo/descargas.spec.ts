import { describe, expect, it } from 'vitest';
import { nombreDeArchivo } from './descargas';

/**
 * CU-019. El nombre del archivo lo compone el servidor con la fecha y con si
 * incluye retirados; el cliente debe respetarlo y no aceptar uno que no sea un
 * nombre plano. Vitest puro.
 */
describe('nombreDeArchivo', () => {
  const RESERVA = 'descarga.xlsx';

  it('lee el filename entre comillas que arma ContentDisposition del servidor', () => {
    expect(
      nombreDeArchivo('attachment; filename="perfil-sociodemografico-2026-09-21.xlsx"', RESERVA),
    ).toBe('perfil-sociodemografico-2026-09-21.xlsx');
  });

  it('lee el nombre con el sufijo «-con-historico»', () => {
    expect(
      nombreDeArchivo(
        'attachment; filename="perfil-sociodemografico-2026-09-21-con-historico.xlsx"',
        RESERVA,
      ),
    ).toBe('perfil-sociodemografico-2026-09-21-con-historico.xlsx');
  });

  it('lee filename sin comillas', () => {
    expect(nombreDeArchivo('attachment; filename=perfil.xlsx', RESERVA)).toBe('perfil.xlsx');
  });

  it('prefiere filename* (UTF-8) y lo decodifica', () => {
    const cabecera = `attachment; filename="perfil.xlsx"; filename*=UTF-8''perfil%20%C3%B1and%C3%BA.xlsx`;
    expect(nombreDeArchivo(cabecera, RESERVA)).toBe('perfil ñandú.xlsx');
  });

  it('cae al filename simple si el filename* está mal codificado', () => {
    const cabecera = `attachment; filename="perfil.xlsx"; filename*=UTF-8''%E0%A4%A`;
    expect(nombreDeArchivo(cabecera, RESERVA)).toBe('perfil.xlsx');
  });

  it('usa la reserva si no hay cabecera o no trae nombre', () => {
    expect(nombreDeArchivo(null, RESERVA)).toBe(RESERVA);
    expect(nombreDeArchivo('attachment', RESERVA)).toBe(RESERVA);
  });

  it('descarta un nombre con separadores de ruta', () => {
    expect(nombreDeArchivo('attachment; filename="../../etc/passwd"', RESERVA)).toBe(RESERVA);
    expect(nombreDeArchivo('attachment; filename="a\\b.xlsx"', RESERVA)).toBe(RESERVA);
  });
});
