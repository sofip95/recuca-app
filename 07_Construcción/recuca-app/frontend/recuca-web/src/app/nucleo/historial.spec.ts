import { describe, expect, it } from 'vitest';
import {
  AsientoDeHistorial,
  actorDe,
  cambiosDe,
  catalogosQueNecesita,
  etiquetaDeAccion,
  etiquetaDeClave,
  finDelDiaExclusivo,
  inicioDelDia,
  valorLegible,
} from './historial';

/**
 * CU-015 · la lectura de los asientos del historial. Vitest puro, sin TestBed.
 *
 * **Los asientos de prueba no son inventados**: son los que devolvió
 * `GET /api/empleados/{id}/historial` por HTTP, conectado como `recuca_app`,
 * en `HistorialComoAplicacionTest` (21 sep, DEC-140) —alta, edición del
 * administrador, solicitud, edición del empleado bajo solicitud, retiro con su
 * cuenta deshabilitada—, copiados tal cual del informe de esa prueba.
 */

const BASE = {
  conCuentaRespaldo: false,
  resultado: 'EXITOSO',
  direccionOrigen: null,
  empleadoId: 3,
} as const;

const REGISTRADO: AsientoDeHistorial = {
  ...BASE,
  id: 11,
  ocurridoEn: '2026-09-21T13:49:33.665565Z',
  cuentaAccesoId: 1,
  rolActor: 'ADMINISTRADOR',
  accion: 'EMPLEADO_REGISTRADO',
  entidadTipo: 'empleado',
  entidadId: 3,
  motivo: 'Alta de empleado y apertura del vínculo n.º 1 (CU-007, DEC-076)',
  origenCambio: 'ADMINISTRADOR',
  valorAnterior: null,
  valorNuevo:
    '{"estado": "ACTIVO", "nombres": "Hilda", "cargo_id": "1", "apellidos": "Historial", "salario_base": "2100000.00", "fecha_ingreso": "2026-01-15", "identidad_tipo": "CC", "numero_vinculo": 1, "identidad_numero": "8811220002", "edad_al_registrar": 35, "turno_elemento_id": "55"}',
  periodoLaboralId: 3,
};

const EDICION_ADMIN: AsientoDeHistorial = {
  ...BASE,
  id: 13,
  ocurridoEn: '2026-09-21T13:49:33.778702Z',
  cuentaAccesoId: 1,
  rolActor: 'ADMINISTRADOR',
  accion: 'EMPLEADO_MODIFICADO',
  entidadTipo: 'empleado',
  entidadId: 3,
  motivo: 'Edición de ficha por el administrador: 1 campo modificado (CU-008)',
  origenCambio: 'ADMINISTRADOR',
  valorAnterior: '{"celular": "3005550000"}',
  valorNuevo: '{"celular": "3009998888"}',
  periodoLaboralId: 3,
};

const EDICION_EMPLEADO: AsientoDeHistorial = {
  ...EDICION_ADMIN,
  id: 15,
  cuentaAccesoId: 4,
  rolActor: 'EMPLEADO',
  origenCambio: 'EMPLEADO_BAJO_SOLICITUD',
  valorAnterior: '{"celular": "3009998888"}',
  valorNuevo: '{"celular": "3117776666"}',
};

const SOLICITUD: AsientoDeHistorial = {
  ...BASE,
  id: 14,
  ocurridoEn: '2026-09-21T13:49:33.800677Z',
  cuentaAccesoId: 1,
  rolActor: 'ADMINISTRADOR',
  accion: 'SOLICITUD_CREADA',
  entidadTipo: 'solicitud_habilitacion',
  entidadId: 1,
  motivo: 'El administrador habilitó al empleado sobre 1 campo (CU-011)',
  origenCambio: 'ADMINISTRADOR',
  valorAnterior: null,
  valorNuevo: '{"campos": "celular", "estado": "VIGENTE", "observacion": "Actualice su celular"}',
  periodoLaboralId: 3,
};

const RETIRO: AsientoDeHistorial = {
  ...BASE,
  id: 18,
  ocurridoEn: '2026-09-21T13:49:33.968914Z',
  cuentaAccesoId: 1,
  rolActor: 'ADMINISTRADOR',
  accion: 'EMPLEADO_RETIRADO',
  entidadTipo: 'empleado',
  entidadId: 3,
  motivo: 'Retiro por RENUNCIA con fecha 2026-05-31. Renuncia voluntaria (CU-017)',
  origenCambio: 'ADMINISTRADOR',
  valorAnterior: '{"estado": "ACTIVO", "periodo_estado": "VIGENTE"}',
  valorNuevo:
    '{"estado": "RETIRADO", "fecha_retiro": "2026-05-31", "motivo_retiro": "RENUNCIA", "numero_vinculo": 1, "periodo_estado": "CERRADO", "solicitudes_canceladas": 0}',
  periodoLaboralId: 3,
};

const CUENTA_DESHABILITADA: AsientoDeHistorial = {
  ...BASE,
  id: 17,
  ocurridoEn: '2026-09-21T13:49:33.968914Z',
  cuentaAccesoId: null,
  rolActor: 'ADMINISTRADOR',
  accion: 'CUENTA_DESHABILITADA',
  entidadTipo: 'cuenta_acceso',
  entidadId: 4,
  motivo: 'Retiro del empleado: RENUNCIA. Sesiones cerradas: 0',
  origenCambio: 'SISTEMA',
  valorAnterior: null,
  valorNuevo: null,
  periodoLaboralId: null,
};

const SIN_NOMBRES = { catalogos: {} };

describe('cambiosDe', () => {
  it('una edición: el campo con su valor anterior y el nuevo (paso 3)', () => {
    expect(cambiosDe(EDICION_ADMIN)).toEqual([
      { clave: 'celular', antes: '3005550000', despues: '3009998888' },
    ]);
  });

  it('un alta no tiene «antes»: todas las claves con antes indefinido', () => {
    const cambios = cambiosDe(REGISTRADO);
    expect(cambios.every((c) => c.antes === undefined)).toBe(true);
    expect(cambios.map((c) => c.clave)).toContain('cargo_id');
  });

  it('ordena las claves para leerlas, no en el orden de jsonb', () => {
    expect(cambiosDe(REGISTRADO).map((c) => c.clave)).toEqual([
      'identidad_tipo',
      'identidad_numero',
      'estado',
      'numero_vinculo',
      'fecha_ingreso',
      'nombres',
      'apellidos',
      'cargo_id',
      'turno_elemento_id',
      'salario_base',
      'edad_al_registrar',
    ]);
  });

  it('un retiro une las claves de los dos lados sin repetirlas', () => {
    const claves = cambiosDe(RETIRO).map((c) => c.clave);
    expect(claves).toContain('estado');
    expect(claves).toContain('periodo_estado');
    expect(new Set(claves).size).toBe(claves.length);
    expect(cambiosDe(RETIRO).find((c) => c.clave === 'estado')).toEqual({
      clave: 'estado',
      antes: 'ACTIVO',
      despues: 'RETIRADO',
    });
  });

  it('los asientos de cuenta no traen valores: lista vacía', () => {
    expect(cambiosDe(CUENTA_DESHABILITADA)).toEqual([]);
  });

  it('un texto que no es JSON de objeto no se pierde: sale como «valor»', () => {
    expect(cambiosDe({ valorAnterior: null, valorNuevo: 'texto suelto' })).toEqual([
      { clave: 'valor', antes: undefined, despues: 'texto suelto' },
    ]);
  });
});

describe('actorDe (DEC-138)', () => {
  it('distingue al administrador del empleado bajo solicitud (CU-014 criterio 3)', () => {
    expect(actorDe(EDICION_ADMIN)).toBe('Administrador');
    expect(actorDe(EDICION_EMPLEADO)).toBe('El empleado, bajo solicitud');
  });

  it('la cuenta deshabilitada por el retiro es automática, no un acto a mano', () => {
    expect(actorDe(CUENTA_DESHABILITADA)).toBe('Sistema, por una acción del administrador');
  });

  it('la cuenta de respaldo se nombra como tal', () => {
    expect(actorDe({ ...EDICION_ADMIN, conCuentaRespaldo: true })).toBe(
      'Administrador (cuenta de respaldo)',
    );
  });

  it('sin rol es el sistema', () => {
    expect(actorDe({ rolActor: null, conCuentaRespaldo: false, origenCambio: 'SISTEMA' })).toBe(
      'Sistema',
    );
  });
});

describe('valorLegible', () => {
  it('cargo y catálogos: nombre actual, «…» mientras carga, #id si no existe (DEC-137)', () => {
    const nombres = {
      cargos: new Map([[1, 'Auxiliar de historial']]),
      catalogos: { TURNO: new Map([[55, 'Turno de historial']]) },
    };
    expect(valorLegible('cargo_id', '1', nombres)).toBe('Auxiliar de historial');
    expect(valorLegible('turno_elemento_id', '55', nombres)).toBe('Turno de historial');
    expect(valorLegible('turno_elemento_id', '99', nombres)).toBe('#99');
    expect(valorLegible('cargo_id', '1', SIN_NOMBRES)).toBe('…');
  });

  it('enumerados, fechas, listas de campos y salario', () => {
    expect(valorLegible('estado', 'RETIRADO', SIN_NOMBRES)).toBe('Retirado');
    expect(valorLegible('estado', 'VIGENTE', SIN_NOMBRES)).toBe('Vigente');
    expect(valorLegible('motivo_retiro', 'RENUNCIA', SIN_NOMBRES)).not.toBe('RENUNCIA');
    expect(valorLegible('fecha_retiro', '2026-05-31', SIN_NOMBRES)).toBe('31/05/2026');
    expect(valorLegible('campos', 'celular, eps', SIN_NOMBRES)).toBe('Celular, EPS');
    expect(valorLegible('salario_base', '2100000.00', SIN_NOMBRES)).toContain('2.100.000');
    expect(valorLegible('solicitudes_canceladas', 0, SIN_NOMBRES)).toBe('0');
  });

  it('los códigos de otros módulos se leen y lo que escribió una persona no se toca (DEC-212)', () => {
    expect(valorLegible('tipo', 'INCAPACIDAD_DE_ORIGEN_COMUN', SIN_NOMBRES)).toBe('Incapacidad de origen común');
    expect(valorLegible('tipo', 'CODIGO_NUEVO', SIN_NOMBRES)).toBe('Codigo nuevo');
    expect(valorLegible('estado', 'PENDIENTE_DE_FIRMA', SIN_NOMBRES)).toBe('Pendiente de firma');
    expect(valorLegible('hitoUnidad', 'DIAS_CALENDARIO', SIN_NOMBRES)).toBe('días');
    expect(valorLegible('hitos', '1 MESES, 15 DIAS_CALENDARIO', SIN_NOMBRES)).toBe('1 mes, 15 días');
    expect(valorLegible('nombreArchivo', 'ACTA_FINAL', SIN_NOMBRES)).toBe('ACTA_FINAL');
    expect(valorLegible('formato', 'PDF', SIN_NOMBRES)).toBe('PDF');
    expect(valorLegible('ventanaInicio', '2026-12-17T07:00', SIN_NOMBRES)).toBe('17/12/2026 07:00');
  });

  it('vacío es «—» y el dato de salud enmascarado no se muestra (DEC-085)', () => {
    expect(valorLegible('celular', undefined, SIN_NOMBRES)).toBe('—');
    expect(valorLegible('celular', null, SIN_NOMBRES)).toBe('—');
    expect(
      valorLegible(
        'habitos_vida_salud',
        '«dato sensible: no se registra en la bitácora»',
        SIN_NOMBRES,
      ),
    ).toBe('valor no mostrado (dato de salud)');
  });
});

describe('etiquetas', () => {
  it('campo de ficha, clave de asiento y código desconocido', () => {
    expect(etiquetaDeClave('celular')).toBe('Celular');
    expect(etiquetaDeClave('periodo_estado')).toBe('Estado del vínculo');
    expect(etiquetaDeClave('clave_nueva')).toBe('Clave nueva');
    expect(etiquetaDeAccion('EMPLEADO_MODIFICADO')).toBe('Ficha modificada');
    expect(etiquetaDeAccion('LITERAL_NUEVO')).toBe('Literal nuevo');
  });
});

describe('catalogosQueNecesita', () => {
  it('solo pide lo que los asientos referencian', () => {
    expect(catalogosQueNecesita([REGISTRADO, EDICION_ADMIN, SOLICITUD])).toEqual({
      cargos: true,
      catalogos: ['TURNO'],
    });
    expect(catalogosQueNecesita([EDICION_ADMIN, CUENTA_DESHABILITADA])).toEqual({
      cargos: false,
      catalogos: [],
    });
  });
});

describe('rango de fechas (hasta exclusivo)', () => {
  it('«hasta» es el inicio del día siguiente, para incluir el día elegido entero', () => {
    const desde = new Date(inicioDelDia('2026-05-31'));
    const hasta = new Date(finDelDiaExclusivo('2026-05-31'));
    expect(hasta.getTime() - desde.getTime()).toBe(24 * 60 * 60 * 1000);
    expect(desde.getHours()).toBe(0);
    expect(desde.getDate()).toBe(31);
  });

  it('cruza fin de mes', () => {
    expect(new Date(finDelDiaExclusivo('2026-01-31')).getMonth()).toBe(1);
  });
});
