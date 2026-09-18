import { FormBuilder } from '@angular/forms';
import { describe, expect, it } from 'vitest';
import { ETIQUETAS_CAMPO_EMPLEADO } from '../../../nucleo/empleados';
import {
  RUTA_DE_CAMPO,
  aPeticionDeFicha,
  construirGrupoDeFicha,
  habilitarSoloLosCampos,
  rellenarGrupoDeFicha,
} from '../../empleados/ficha-compartida/ficha-form';
import { Solicitud } from '../../../nucleo/solicitudes';
import { conservandoElValorActual, solicitudDeLaLista } from './atender-solicitud';
import { FICHA_DE_PRUEBA } from '../../empleados/ficha-compartida/ficha-de-prueba';

/**
 * CU-014. Vitest puro, sin TestBed: las tres reglas que pueden romperse en
 * silencio son funciones —qué queda editable, cómo se resuelve la solicitud y
 * cómo se conserva el valor de un `<select>`— y se prueban como tales, igual
 * que `ficha-form.spec.ts`.
 *
 * Lo que NO se prueba aquí, y conviene saberlo: que el servidor rechace un
 * campo no habilitado. Eso es de `ActualizarDatosPropios` y está cubierto por
 * las pruebas de integración del backend. Deshabilitar controles en el cliente
 * es comodidad, no la garantía (FE-02).
 */

function grupoRelleno() {
  const grupo = construirGrupoDeFicha(new FormBuilder());
  rellenarGrupoDeFicha(grupo, FICHA_DE_PRUEBA);
  return grupo;
}

function solicitud(parcial: Partial<Solicitud> = {}): Solicitud {
  return {
    id: 7,
    empleadoId: 3,
    origen: 'ADMINISTRADOR',
    estado: 'VIGENTE',
    campos: ['celular', 'eps'],
    observacion: null,
    motivoEmpleado: null,
    motivoResolucion: null,
    creadaEn: '2026-09-17T10:00:00Z',
    resueltaEn: null,
    atendidaEn: null,
    habilitaEdicion: true,
    ...parcial,
  };
}

describe('habilitarSoloLosCampos', () => {
  it('deja editables solo los campos de la solicitud', () => {
    const grupo = grupoRelleno();
    habilitarSoloLosCampos(grupo, ['celular', 'eps']);

    expect(grupo.get('identidad.celular')!.enabled).toBe(true);
    expect(grupo.get('laboral.eps')!.enabled).toBe(true);
  });

  it('deja el resto de la ficha en consulta, incluido lo de su mismo grupo', () => {
    const grupo = grupoRelleno();
    habilitarSoloLosCampos(grupo, ['celular']);

    // Mismo grupo que el habilitado: habilitar un hijo reactiva el padre, y eso
    // no debe arrastrar a sus hermanos.
    expect(grupo.get('identidad.nombres')!.disabled).toBe(true);
    expect(grupo.get('identidad.correo')!.disabled).toBe(true);
    expect(grupo.get('laboral.salarioBase')!.disabled).toBe(true);
    expect(grupo.get('tallas.superior')!.disabled).toBe(true);
  });

  it('con la lista vacía no queda nada editable (RN-02: eso es el estado por omisión)', () => {
    const grupo = grupoRelleno();
    habilitarSoloLosCampos(grupo, []);

    const editables = Object.values(RUTA_DE_CAMPO).filter((r) => grupo.get(r)?.enabled);
    expect(editables).toEqual([]);
  });

  it('envía la ficha entera aunque casi todo esté deshabilitado (getRawValue los incluye)', () => {
    const grupo = grupoRelleno();
    habilitarSoloLosCampos(grupo, ['celular']);

    // Es la razón por la que los campos en consulta son controles deshabilitados
    // y no marcado distinto: el cuerpo de PUT /mi-ficha lleva la ficha completa.
    expect(aPeticionDeFicha(grupo.getRawValue())).toEqual(FICHA_DE_PRUEBA);
  });

  it('un campo deshabilitado y obligatorio no invalida el formulario', () => {
    const grupo = grupoRelleno();
    grupo.get('identidad.nombres')!.setValue('');
    habilitarSoloLosCampos(grupo, ['celular']);

    // Si contara, el empleado no podría guardar nunca un campo que sí le
    // habilitaron por culpa de otro que no puede tocar.
    expect(grupo.valid).toBe(true);
  });

  it('reporta los códigos que RUTA_DE_CAMPO no traduce, en vez de descartarlos', () => {
    const grupo = grupoRelleno();
    const { habilitados, sinRuta } = habilitarSoloLosCampos(grupo, [
      'celular',
      'campo_que_no_existe',
    ]);

    expect(habilitados).toEqual(['identidad.celular']);
    expect(sinRuta).toEqual(['campo_que_no_existe']);
  });

  it('habilita cualquiera de los 23 campos habilitables sin dejar ninguno fuera', () => {
    // Recorre todo el catálogo: si RUTA_DE_CAMPO se desincroniza del Anexo D,
    // esto falla antes de que un empleado se quede sin poder editar.
    const grupo = grupoRelleno();
    const todos = Object.keys(ETIQUETAS_CAMPO_EMPLEADO);
    const { sinRuta } = habilitarSoloLosCampos(grupo, todos);

    expect(sinRuta).toEqual([]);
  });
});

describe('solicitudDeLaLista', () => {
  it('encuentra la solicitud por id dentro de las propias (DEC-118)', () => {
    const lista = [solicitud({ id: 4 }), solicitud({ id: 7 })];
    expect(solicitudDeLaLista(lista, 7)?.id).toBe(7);
  });

  it('devuelve null si el id no está entre las propias (ajena o inexistente)', () => {
    expect(solicitudDeLaLista([solicitud({ id: 4 })], 7)).toBeNull();
  });

  it('devuelve null con un id no válido', () => {
    expect(solicitudDeLaLista([solicitud({ id: 4 })], null)).toBeNull();
  });

  it('trata la respuesta como lista: varias vigentes a la vez es un estado válido (DEC-117)', () => {
    const lista = [
      solicitud({ id: 4, campos: ['celular'] }),
      solicitud({ id: 7, campos: ['eps', 'arl'] }),
    ];
    expect(lista.filter((s) => s.habilitaEdicion)).toHaveLength(2);
    expect(solicitudDeLaLista(lista, 4)?.campos).toEqual(['celular']);
    expect(solicitudDeLaLista(lista, 7)?.campos).toEqual(['eps', 'arl']);
  });
});

describe('conservandoElValorActual', () => {
  const opciones = [
    { id: 1, nombre: 'Soltero' },
    { id: 2, nombre: 'Casado' },
  ];
  const crear = (id: number) => ({ id, nombre: `#${id}` });

  it('añade el valor actual cuando seleccionables no lo trae (está desactivado)', () => {
    expect(conservandoElValorActual(opciones, 9, crear)).toEqual([
      { id: 1, nombre: 'Soltero' },
      { id: 2, nombre: 'Casado' },
      { id: 9, nombre: '#9' },
    ]);
  });

  it('no duplica el valor actual cuando ya está entre las opciones', () => {
    expect(conservandoElValorActual(opciones, 2, crear)).toEqual(opciones);
  });

  it('no añade nada cuando el campo es opcional y viene nulo', () => {
    expect(conservandoElValorActual(opciones, null, crear)).toEqual(opciones);
    expect(conservandoElValorActual(opciones, undefined, crear)).toEqual(opciones);
  });

  it('el valor conservado sobrevive la ida y vuelta del formulario', () => {
    // El fallo que esto evita: sin la opción, el <select> deja el control en
    // null, el cuerpo entero viaja con ese null y el servidor lo lee como un
    // cambio no habilitado sobre un campo en modo consulta.
    const grupo = grupoRelleno();
    habilitarSoloLosCampos(grupo, ['celular']);

    const enviado = aPeticionDeFicha(grupo.getRawValue());
    expect(enviado.social.estadoCivilElementoId).toBe(
      FICHA_DE_PRUEBA.social.estadoCivilElementoId,
    );
  });
});
