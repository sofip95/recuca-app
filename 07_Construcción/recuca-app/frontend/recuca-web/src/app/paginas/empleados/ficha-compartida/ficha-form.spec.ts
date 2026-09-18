import { FormBuilder } from '@angular/forms';
import { describe, expect, it } from 'vitest';
import { ETIQUETAS_CAMPO_EMPLEADO, Ficha } from '../../../nucleo/empleados';
// La ficha de prueba vive aparte: la comparte `atender-solicitud.spec.ts`
// (CU-014), y dos copias se desincronizarían en el primer campo nuevo.
import { FICHA_CON_OPCIONALES_VACIOS, FICHA_DE_PRUEBA } from './ficha-de-prueba';
import {
  RUTA_DE_CAMPO,
  aPeticionDeFicha,
  construirGrupoDeFicha,
  enteroNoNegativo,
  importeNoNegativo,
  importeNoNegativoOpcional,
  rellenarGrupoDeFicha,
} from './ficha-form';

/**
 * Protege el mapeo entre el formulario y `PeticionDeFicha`. Aquí vivió el
 * incidente del 14 de septiembre de 2026 (CU-007, `TypeError: s.trim is not a
 * function`): un `<input type="number">` dejaba el control como `number` en
 * vez de `string`, y `numOpc` no lo toleraba. DEC-111 cerró la causa en la
 * plantilla (ningún control usa ya `type="number"`), pero estas pruebas
 * verifican también el síntoma directamente, como defensa en profundidad: si
 * alguna vez un control vuelve a entregar un tipo distinto de `string`, el
 * mapeo no debe lanzar.
 */

function grupoRelleno(ficha: Ficha) {
  const grupo = construirGrupoDeFicha(new FormBuilder());
  rellenarGrupoDeFicha(grupo, ficha);
  return grupo;
}

describe('aPeticionDeFicha', () => {
  it('recorta los textos y convierte los id de catálogo a número', () => {
    const grupo = grupoRelleno(FICHA_DE_PRUEBA);
    grupo.controls.identidad.controls.nombres.setValue('  Ana  ');
    const peticion = aPeticionDeFicha(grupo.getRawValue());

    expect(peticion.identidad.nombres).toBe('Ana');
    expect(peticion.laboral.cargoId).toBe(3);
    expect(peticion.social.generoElementoId).toBe(3);
  });

  it('hace ida y vuelta sin perder datos cuando todo viene diligenciado', () => {
    const grupo = grupoRelleno(FICHA_DE_PRUEBA);
    expect(aPeticionDeFicha(grupo.getRawValue())).toEqual(FICHA_DE_PRUEBA);
  });

  it('hace ida y vuelta cuando los opcionales vienen vacíos (unifica "" con null)', () => {
    const grupo = grupoRelleno(FICHA_CON_OPCIONALES_VACIOS);
    expect(aPeticionDeFicha(grupo.getRawValue())).toEqual(FICHA_CON_OPCIONALES_VACIOS);
  });

  it('regresión CU-007 (14 sep 2026): no lanza si un control llega como number, no string', () => {
    const grupo = grupoRelleno(FICHA_DE_PRUEBA);
    // Reproduce el síntoma original sin depender de type="number": fuerza el
    // valor de un control opcional a un número, como si un accesor de Angular
    // lo hubiera convertido por debajo del tipo `string` declarado.
    grupo.controls.social.controls.ingresosAdicionales.setValue(300000 as unknown as string);

    expect(() => aPeticionDeFicha(grupo.getRawValue())).not.toThrow();
    expect(aPeticionDeFicha(grupo.getRawValue()).social.ingresosAdicionales).toBe(300000);
  });

  it('regresión: tampoco lanza si el control llega como null', () => {
    const grupo = grupoRelleno(FICHA_DE_PRUEBA);
    grupo.controls.social.controls.profesion.setValue(null as unknown as string);

    expect(() => aPeticionDeFicha(grupo.getRawValue())).not.toThrow();
    expect(aPeticionDeFicha(grupo.getRawValue()).social.profesion).toBeNull();
  });
});

describe('rellenarGrupoDeFicha', () => {
  it('convierte los id de catálogo a texto para los <select>', () => {
    const grupo = grupoRelleno(FICHA_DE_PRUEBA);
    expect(grupo.controls.social.controls.generoElementoId.value).toBe('3');
  });

  it('deja los opcionales nulos como cadena vacía', () => {
    const grupo = grupoRelleno(FICHA_CON_OPCIONALES_VACIOS);
    expect(grupo.controls.social.controls.nivelSisbenElementoId.value).toBe('');
    expect(grupo.controls.tallas.controls.superior.value).toBe('');
  });
});

describe('importeNoNegativo', () => {
  it('rechaza un valor negativo', () => {
    expect(importeNoNegativo({ value: '-1' } as never)).toEqual({ negativo: true });
  });
  it('rechaza un valor no numérico', () => {
    expect(importeNoNegativo({ value: 'abc' } as never)).toEqual({ numero: true });
  });
  it('acepta cero y positivos', () => {
    expect(importeNoNegativo({ value: '0' } as never)).toBeNull();
    expect(importeNoNegativo({ value: '1500000' } as never)).toBeNull();
  });
  it('deja pasar el vacío (lo cubre required aparte)', () => {
    expect(importeNoNegativo({ value: '' } as never)).toBeNull();
  });
});

describe('importeNoNegativoOpcional', () => {
  it('vacío es válido', () => {
    expect(importeNoNegativoOpcional({ value: '' } as never)).toBeNull();
  });
  it('con valor, aplica la misma regla que importeNoNegativo', () => {
    expect(importeNoNegativoOpcional({ value: '-5' } as never)).toEqual({ negativo: true });
  });
});

describe('enteroNoNegativo', () => {
  it('rechaza decimales', () => {
    expect(enteroNoNegativo({ value: '1.5' } as never)).toEqual({ entero: true });
  });
  it('rechaza negativos', () => {
    expect(enteroNoNegativo({ value: '-1' } as never)).toEqual({ negativo: true });
  });
  it('acepta un entero no negativo', () => {
    expect(enteroNoNegativo({ value: '4' } as never)).toBeNull();
  });
});

describe('RUTA_DE_CAMPO', () => {
  it('cubre cada código de ETIQUETAS_CAMPO_EMPLEADO (CU-014 no puede habilitar en silencio un campo que no mapea)', () => {
    const faltantes = Object.keys(ETIQUETAS_CAMPO_EMPLEADO).filter((c) => !(c in RUTA_DE_CAMPO));
    expect(faltantes).toEqual([]);
  });

  it('cada ruta existe de verdad en GrupoFicha, no solo en la tabla', () => {
    const grupo = construirGrupoDeFicha(new FormBuilder());
    const sinControl = Object.entries(RUTA_DE_CAMPO)
      .filter(([, ruta]) => grupo.get(ruta) === null)
      .map(([codigo]) => codigo);
    expect(sinControl).toEqual([]);
  });
});
