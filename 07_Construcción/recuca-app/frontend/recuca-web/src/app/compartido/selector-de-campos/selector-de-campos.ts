import { ChangeDetectionStrategy, Component, computed, input, model } from '@angular/core';
import { CampoHabilitable } from '../../nucleo/solicitudes';
import { agruparCampos, alternarCampo } from './agrupacion';

let contador = 0;

/**
 * «Elegir campos» de una solicitud de actualización (DEC-119). Un solo
 * componente para CU-011 (el administrador habilita) y CU-012 (el empleado
 * pide): los dos casos piden el mismo catálogo por el mismo endpoint, y lo
 * único que cambia entre ellos es quién decide y con qué estado nace la
 * solicitud — nada de lo que este componente sabe.
 *
 * Es presentacional: recibe el catálogo ya cargado y expone la selección como
 * `model`. No pide nada al servidor ni conoce la petición que se enviará.
 * Vive en `compartido/` y no en `ficha-compartida/` porque no depende de
 * nada del formulario de la ficha, solo de `CampoHabilitable`.
 *
 * Agrupa por `CampoHabilitable.grupo` —las seis categorías reales del Anexo
 * D— y no por la reagrupación visual «Seguridad social».
 */
@Component({
  selector: 'recuca-selector-de-campos',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './selector-de-campos.html',
  styleUrl: './selector-de-campos.scss',
})
export class SelectorDeCampos {
  readonly campos = input.required<readonly CampoHabilitable[]>();
  readonly seleccionados = model<readonly string[]>([]);
  /**
   * Códigos que el servidor señaló en un 409 `SOLICITUD_EN_CURSO`
   * (`camposEnConflicto`, DEC-098). Se resaltan; no se desmarcan solos: quien
   * decide quitarlos es la persona.
   */
  readonly enConflicto = input<readonly string[]>([]);
  readonly deshabilitado = input(false);
  /** Marca la leyenda como inválida (p. ej. al intentar enviar sin ningún campo). */
  readonly invalido = input(false);

  readonly prefijo = `selector-de-campos-${contador++}`;

  readonly grupos = computed(() => agruparCampos(this.campos()));
  private readonly marcados = computed(() => new Set(this.seleccionados()));
  private readonly conflictos = computed(() => new Set(this.enConflicto()));

  estaMarcado(codigo: string): boolean {
    return this.marcados().has(codigo);
  }

  estaEnConflicto(codigo: string): boolean {
    return this.conflictos().has(codigo);
  }

  alternar(codigo: string): void {
    if (this.deshabilitado()) return;
    this.seleccionados.set(alternarCampo(this.seleccionados(), codigo, this.campos()));
  }
}
