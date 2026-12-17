import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import {
  Bitacora,
  ETIQUETAS_DE_ENTIDAD,
  GRUPOS_DE_ACCIONES_DE_BITACORA,
  comoFecha,
  etiquetaDeEntidad,
  etiquetaDeOrigen,
  hastaDeLaConsulta,
  instanteDeCabeceraDate,
  problemaDelRango,
  rangoInicial,
  usuarioDe,
} from './bitacora';
import { AsientoDeHistorial, ETIQUETAS_ACCION, etiquetaDeAccion } from './historial';

/**
 * CU-005 · la lógica de la pantalla de la bitácora. La lista de acciones y de entidades
 * sale del backend (`AccionAuditable`, 110 literales; los `entidadTipo` que escriben los
 * casos de uso) y el asiento de prueba es el que devolvió `GET /api/seguridad/bitacora`
 * por HTTP, conectado como `recuca_app`, en `BitacoraComoAplicacionTest` (21 sep).
 */

/** `AccionAuditable`, en el orden del enum. Si el backend añade una, este test falla. */
const ACCIONES_DEL_BACKEND = [
  'SESION_INICIADA',
  'SESION_CERRADA',
  'AUTENTICACION_FALLIDA',
  'CUENTA_BLOQUEADA',
  'ACCESO_CON_CUENTA_DE_RESPALDO',
  'BITACORA_CONSULTADA',
  'CUENTA_CREADA',
  'CUENTA_DESHABILITADA',
  'CUENTA_REHABILITADA',
  'IDENTIFICADOR_CORREGIDO',
  'CONTRASENA_MODIFICADA',
  'CONTRASENA_RESTABLECIDA',
  'CREDENCIAL_INICIAL_REEMITIDA',
  'CUENTAS_ADMINISTRADORAS_APROVISIONADAS',
  'CREDENCIAL_INICIAL_CADUCADA',
  'RECUPERACION_SOLICITADA',
  'RECUPERACION_COMPLETADA',
  'ACCESO_NO_AUTORIZADO_RECHAZADO',
  'EMPLEADO_REGISTRADO',
  'EMPLEADO_MODIFICADO',
  'EMPLEADO_RETIRADO',
  'EMPLEADO_REINTEGRADO',
  'PERFIL_SOCIODEMOGRAFICO_DESCARGADO',
  'CARGO_CREADO',
  'CARGO_MODIFICADO',
  'CARGO_DESACTIVADO',
  'TURNO_CREADO',
  'TURNO_MODIFICADO',
  'TURNO_DESACTIVADO',
  'ELEMENTO_CATALOGO_CREADO',
  'ELEMENTO_CATALOGO_MODIFICADO',
  'ELEMENTO_CATALOGO_DESACTIVADO',
  'TIPO_DOCUMENTO_CREADO',
  'TIPO_DOCUMENTO_MODIFICADO',
  'TIPO_DOCUMENTO_DESACTIVADO',
  'SOLICITUD_CREADA',
  'SOLICITUD_APROBADA',
  'SOLICITUD_RECHAZADA',
  'SOLICITUD_ATENDIDA',
  'SOLICITUD_CANCELADA_POR_RETIRO',
  'DOCUMENTO_CARGADO',
  'DOCUMENTO_DESCARGADO',
  'DOCUMENTO_RETIRADO_DE_VISTA',
  'VENCIMIENTO_CORREGIDO',
  'VERSION_CONSULTADA',
  'CONTRATO_REGISTRADO',
  'CONTRATO_RENOVADO',
  'CONTRATO_TERMINADO',
  'PERIODO_DE_PRUEBA_CORREGIDO',
  'PLANTILLA_CREADA',
  'PLANTILLA_VERSIONADA',
  'PLANTILLA_DESACTIVADA',
  'DOCUMENTO_CONTRATO_GENERADO',
  'CONTRATO_ENVIADO_A_FIRMA',
  'VERIFICACION_DE_VENCIMIENTOS_EJECUTADA',
  'ALERTA_EMITIDA',
  'PROCESO_PROGRAMADO_FALLIDO',
  'NOTIFICACION_GENERADA',
  'NOTIFICACION_FALLIDA',
  'ANTICIPACION_CONFIGURADA',
  'NOVEDAD_RADICADA',
  'NOVEDAD_REGISTRADA',
  'NOVEDAD_RECHAZADA',
  'NOVEDAD_CANCELADA_POR_RETIRO',
  'SOPORTE_DE_NOVEDAD_CARGADO',
  'SOPORTE_DE_NOVEDAD_DESCARGADO',
  'SALDO_DE_VACACIONES_AJUSTADO',
  'MARCACION_MANUAL_REGISTRADA',
  'CARACTERIZACION_DE_AUSENTISMO_DESCARGADA',
  'MAPEO_IDENTIDAD_ASIGNADO',
  'BIBLIOTECA_CREADA',
  'BIBLIOTECA_MODIFICADA',
  'BIBLIOTECA_DESACTIVADA',
  'CARPETA_CREADA',
  'CARPETA_MODIFICADA',
  'CARPETA_RETIRADA_DE_VISTA',
  'CARPETA_RESTAURADA',
  'ARCHIVO_CARGADO',
  'ARCHIVO_DESCARGADO',
  'VERSION_DE_ARCHIVO_CONSULTADA',
  'VERSION_DE_ARCHIVO_RESTAURADA',
  'SOLICITUD_FIRMA_ENVIADA',
  'SOLICITUD_FIRMA_ENVIO_FALLIDO',
  'SOLICITUD_FIRMA_COMPLETADA',
  'SOLICITUD_FIRMA_RECHAZADA',
  'SOLICITUD_FIRMA_CANCELADA_POR_RETIRO',
  'ACTIVIDAD_PROGRAMADA',
  'ACTIVIDAD_REPROGRAMADA',
  'SESION_FECHA_DEFINIDA',
  'QR_GENERADO',
  'QR_REGENERADO',
  'CONVOCATORIA_ENVIADA',
  'CONVOCATORIA_REENVIADA',
  'RECORDATORIO_ENVIADO',
  'ASISTENCIA_CONFIRMADA_POR_QR',
  'ASISTENCIA_REGISTRADA_MANUALMENTE',
  'CUESTIONARIO_CONFIGURADO',
  'CUESTIONARIO_RETIRADO',
  'QUIZ_RESPONDIDO',
  'EVIDENCIA_CARGADA',
  'EVIDENCIA_RETIRADA_DE_VISTA',
  'EVIDENCIA_DESCARGADA',
  'OBSERVACIONES_REGISTRADAS',
  'CAPACITACION_EXTERNA_REGISTRADA',
  'CERTIFICADO_DESCARGADO',
  'INDUCCION_CREADA',
  'INDUCCION_MODIFICADA',
  'INDUCCION_PRESENTADA',
  'INDUCCION_REGISTRADA_MANUALMENTE',
  'VERIFICACION_DE_EJECUCION_EJECUTADA',
];

/** Un asiento real: la consulta de la bitácora que hizo el administrador. */
const CONSULTA: AsientoDeHistorial = {
  id: 25,
  ocurridoEn: '2026-09-21T21:04:03.646458Z',
  cuentaAccesoId: 1,
  rolActor: 'ADMINISTRADOR',
  conCuentaRespaldo: false,
  accion: 'BITACORA_CONSULTADA',
  entidadTipo: 'registro_auditoria',
  entidadId: null,
  empleadoId: null,
  resultado: 'EXITOSO',
  motivo: 'Consulta de 4 registros de 4',
  origenCambio: 'ADMINISTRADOR',
  direccionOrigen: null,
  valorAnterior: null,
  valorNuevo: null,
  periodoLaboralId: null,
};

describe('las acciones que la pantalla sabe nombrar', () => {
  const enGrupos = GRUPOS_DE_ACCIONES_DE_BITACORA.flatMap((g) => g.acciones);

  it('los grupos del filtro cubren las 110 acciones del backend, cada una una sola vez', () => {
    expect(ACCIONES_DEL_BACKEND).toHaveLength(110);
    expect(enGrupos).toHaveLength(110);
    expect(new Set(enGrupos).size).toBe(110);
    expect([...enGrupos].sort()).toEqual([...ACCIONES_DEL_BACKEND].sort());
  });

  it('las 110 tienen etiqueta propia: ninguna se muestra con su literal', () => {
    for (const accion of ACCIONES_DEL_BACKEND) {
      expect(ETIQUETAS_ACCION[accion], accion).toBeDefined();
      expect(etiquetaDeAccion(accion), accion).not.toBe(accion);
    }
  });

  it('no hay etiquetas de acciones que el backend no tenga', () => {
    for (const accion of Object.keys(ETIQUETAS_ACCION)) {
      expect(ACCIONES_DEL_BACKEND, accion).toContain(accion);
    }
  });

  it('un literal que no se conoce no se pierde y se puede leer', () => {
    expect(etiquetaDeAccion('ACCION_FUTURA')).toBe('Accion futura');
  });
});

describe('entidad afectada', () => {
  it('todas las que el backend escribe tienen nombre', () => {
    expect(Object.keys(ETIQUETAS_DE_ENTIDAD).sort()).toEqual(
      [
        'actividad',
        'archivo_biblioteca',
        'asistencia_actividad',
        'biblioteca_documental',
        'capacitacion_externa',
        'cargo',
        'carpeta_biblioteca',
        'configuracion_anticipacion',
        'contrato',
        'cuenta_acceso',
        'documento_empleado',
        'elemento_catalogo',
        'empleado',
        'evidencia_sesion',
        'induccion',
        'mapeo_identidad',
        'marcacion',
        'notificacion',
        'novedad_ausentismo',
        'peticion_http',
        'plantilla_contrato',
        'registro_auditoria',
        'resultado_induccion',
        'saldo_vacaciones',
        'sesion',
        'sesion_actividad',
        'solicitud_firma',
        'solicitud_habilitacion',
        'tipo_documento',
        'version_archivo',
        'version_documento',
      ].sort(),
    );
  });

  it('nombre legible; nulo y desconocido no se pierden', () => {
    expect(etiquetaDeEntidad('cuenta_acceso')).toBe('Cuenta de acceso');
    expect(etiquetaDeEntidad(null)).toBe('Sin entidad');
    expect(etiquetaDeEntidad('entidad_nueva')).toBe('Entidad nueva');
  });

  it('origen del cambio', () => {
    expect(etiquetaDeOrigen('EMPLEADO_BAJO_SOLICITUD')).toBe('El empleado, bajo solicitud');
    expect(etiquetaDeOrigen(null)).toBe('—');
    expect(etiquetaDeOrigen('OTRO')).toBe('OTRO');
  });
});

describe('usuarioDe (DEC-138): rol y número de cuenta, sin nombre', () => {
  it('el administrador con su cuenta', () => {
    expect(usuarioDe(CONSULTA)).toBe('Administrador · cuenta n.º 1');
  });

  it('la cuenta de respaldo se nombra como tal y con su número', () => {
    expect(usuarioDe({ ...CONSULTA, conCuentaRespaldo: true, cuentaAccesoId: 2 })).toBe(
      'Administrador (cuenta de respaldo) · cuenta n.º 2',
    );
  });

  it('sin cuenta (p. ej. un acceso rechazado sin sesión) no inventa un número', () => {
    const anonimo = { ...CONSULTA, rolActor: null, cuentaAccesoId: null, origenCambio: null };
    expect(usuarioDe(anonimo)).toBe('Sistema');
  });
});

describe('rango de fechas (FE-02)', () => {
  // Miércoles 30 de septiembre de 2026, 15:00 en la hora local del navegador.
  const AHORA = new Date(2026, 8, 30, 15, 0, 0);

  it('al abrir: los últimos siete días de calendario, hoy incluido', () => {
    expect(rangoInicial(AHORA)).toEqual({ desde: '2026-09-24', hasta: '2026-09-30' });
  });

  it('el rango inicial cruza el fin de mes y el de año', () => {
    expect(rangoInicial(new Date(2026, 9, 3))).toEqual({ desde: '2026-09-27', hasta: '2026-10-03' });
    expect(rangoInicial(new Date(2027, 0, 2))).toEqual({ desde: '2026-12-27', hasta: '2027-01-02' });
  });

  it('comoFecha rellena con ceros', () => {
    expect(comoFecha(new Date(2026, 0, 5))).toBe('2026-01-05');
  });

  it('el rango inicial nunca supera lo que el servidor admite', () => {
    const r = rangoInicial(AHORA);
    expect(problemaDelRango(r.desde, r.hasta, AHORA)).toBeNull();
  });

  it('faltan fechas: se piden antes de consultar', () => {
    expect(problemaDelRango('', '2026-09-30', AHORA)).toContain('Indique');
    expect(problemaDelRango('2026-09-01', '', AHORA)).toContain('Indique');
  });

  it('rango invertido: el mismo motivo que el servidor (RANGO_DE_FECHAS_INVALIDO)', () => {
    expect(problemaDelRango('2026-09-30', '2026-09-01', AHORA)).toContain('anterior');
  });

  it('un solo día es válido', () => {
    expect(problemaDelRango('2026-09-30', '2026-09-30', AHORA)).toBeNull();
  });

  it('una fecha inicial en el futuro no se consulta: el servidor devolvería 409 con un hasta en «ahora»', () => {
    expect(problemaDelRango('2026-10-01', '2026-10-01', AHORA)).toContain('posterior');
  });

  it('366 días de calendario, extremos incluidos, es el máximo; 367 pide acotar', () => {
    // 2025-09-30 → 2026-09-30 son 366 días de calendario con los dos extremos.
    expect(problemaDelRango('2025-09-30', '2026-09-30', AHORA)).toBeNull();
    const demasiado = problemaDelRango('2025-09-29', '2026-09-30', AHORA);
    expect(demasiado).toContain('366');
    expect(demasiado).toContain('Acote');
  });

  it('el cálculo no depende de años bisiestos ni de cambios de hora', () => {
    const ahora = new Date(2028, 5, 1);
    // 2028 es bisiesto: del 2027-06-01 al 2028-06-01 hay 367 días con los dos extremos.
    expect(problemaDelRango('2027-06-01', '2028-06-01', ahora)).toContain('366');
    expect(problemaDelRango('2027-06-02', '2028-06-01', ahora)).toBeNull();
  });
});

describe('hastaDeLaConsulta: la propia consulta no desplaza las páginas', () => {
  const AHORA = new Date(2026, 8, 30, 15, 0, 0);

  it('si el día elegido es hoy, «hasta» es el instante de consultar, no la medianoche que viene', () => {
    expect(hastaDeLaConsulta('2026-09-30', AHORA)).toBe(AHORA.toISOString());
  });

  it('si el día ya pasó, «hasta» es el inicio del día siguiente (exclusivo)', () => {
    expect(hastaDeLaConsulta('2026-09-29', AHORA)).toBe(new Date(2026, 8, 30).toISOString());
  });

  it('el instante que se envía es siempre posterior o igual a las 00:00 del día que empieza', () => {
    const desde = new Date(2026, 8, 30).getTime();
    expect(new Date(hastaDeLaConsulta('2026-09-30', AHORA)).getTime()).toBeGreaterThan(desde);
  });
});

describe('instanteDeCabeceraDate', () => {
  it('lee la cabecera Date de HTTP (RFC 9110), en segundos enteros', () => {
    expect(instanteDeCabeceraDate('Mon, 21 Sep 2026 21:13:06 GMT')?.toISOString()).toBe('2026-09-21T21:13:06.000Z');
  });

  it('sin cabecera o ilegible: null, para que la pantalla use el reloj del navegador', () => {
    expect(instanteDeCabeceraDate(null)).toBeNull();
    expect(instanteDeCabeceraDate('')).toBeNull();
    expect(instanteDeCabeceraDate('no es una fecha')).toBeNull();
  });
});

describe('Bitacora (servicio)', () => {
  function servicio() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { bitacora: TestBed.inject(Bitacora), http: TestBed.inject(HttpTestingController) };
  }

  it('desde y hasta siempre viajan; los filtros vacíos no', () => {
    const { bitacora, http } = servicio();
    bitacora
      .consultar({ desde: '2026-09-24T05:00:00.000Z', hasta: '2026-09-30T20:00:00.000Z', pagina: 0, tamanoPagina: 100 })
      .subscribe();
    const r = http.expectOne((req) => req.url.endsWith('/api/seguridad/bitacora'));
    expect(r.request.method).toBe('GET');
    expect(r.request.params.get('desde')).toBe('2026-09-24T05:00:00.000Z');
    expect(r.request.params.get('hasta')).toBe('2026-09-30T20:00:00.000Z');
    expect(r.request.params.get('pagina')).toBe('0');
    expect(r.request.params.get('tamanoPagina')).toBe('100');
    for (const opcional of ['cuentaAccesoId', 'accion', 'entidadTipo', 'empleadoId']) {
      expect(r.request.params.has(opcional), opcional).toBe(false);
    }
    http.verify();
  });

  it('los tres filtros se envían con los nombres del backend', () => {
    const { bitacora, http } = servicio();
    bitacora
      .consultar({
        desde: '2026-09-24T05:00:00.000Z',
        hasta: '2026-09-30T20:00:00.000Z',
        cuentaAccesoId: 7,
        accion: 'SESION_INICIADA',
        entidadTipo: 'cuenta_acceso',
        pagina: 2,
        tamanoPagina: 100,
      })
      .subscribe();
    const r = http.expectOne((req) => req.url.endsWith('/api/seguridad/bitacora'));
    expect(r.request.params.get('cuentaAccesoId')).toBe('7');
    expect(r.request.params.get('accion')).toBe('SESION_INICIADA');
    expect(r.request.params.get('entidadTipo')).toBe('cuenta_acceso');
    expect(r.request.params.get('pagina')).toBe('2');
    http.verify();
  });

  it('horaDelServidor lee Date de /yo, que no audita', () => {
    const { bitacora, http } = servicio();
    let hora: Date | null | undefined;
    bitacora.horaDelServidor().subscribe((h) => (hora = h));
    const r = http.expectOne((req) => req.url.endsWith('/api/seguridad/yo'));
    expect(r.request.method).toBe('GET');
    r.flush('{}', { headers: { Date: 'Mon, 21 Sep 2026 21:13:06 GMT' } });
    expect(hora?.toISOString()).toBe('2026-09-21T21:13:06.000Z');
    http.verify();
  });

  it('si /yo falla, horaDelServidor devuelve null y no rompe la consulta', () => {
    const { bitacora, http } = servicio();
    let hora: Date | null | undefined;
    bitacora.horaDelServidor().subscribe((h) => (hora = h));
    http.expectOne((req) => req.url.endsWith('/api/seguridad/yo')).flush('x', { status: 500, statusText: 'Error' });
    expect(hora).toBeNull();
    http.verify();
  });

  it('el tope de días y el tamaño de página son los del servidor', () => {
    expect(Bitacora.VENTANA_MAXIMA_DIAS).toBe(366);
    expect(Bitacora.TAMANO_PAGINA).toBeLessThanOrEqual(200);
  });
});
