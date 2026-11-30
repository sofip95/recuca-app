import { Component, input, output, signal } from '@angular/core';
import { Cuestionario, preguntasSinResponder } from '../../nucleo/capacitaciones';

/**
 * El formulario que ve el empleado para el quiz de una capacitación (CU-077)
 * o el examen de una inducción (CU-082). No trae la respuesta correcta: el
 * servidor la omite para el empleado. FE-01 · las preguntas sin responder se
 * señalan y no se envía hasta completarlas; el servidor lo valida igual y
 * devuelve la lista, que llega por `faltantesDelServidor`.
 */
@Component({
  selector: 'recuca-responder-cuestionario',
  template: `
    <form class="cap__seccion" (submit)="$event.preventDefault(); enviar()">
      @for (p of cuestionario().preguntas; track p.id; let i = $index) {
        <fieldset class="cap__pregunta" [class.cap__pregunta--faltante]="faltantes().includes(p.id)">
          <legend class="peq-fuerte">{{ i + 1 }}. {{ p.enunciado }}</legend>
          @for (o of p.opciones; track o.id) {
            <label class="cap__casilla">
              <input type="radio" [name]="'p' + p.id" [checked]="elegidas()[p.id] === o.id" (change)="elegir(p.id, o.id)" />
              {{ o.texto }}
            </label>
          }
          @if (faltantes().includes(p.id)) {
            <span class="micro" role="alert">Responda esta pregunta.</span>
          }
        </fieldset>
      }
      <div class="cap__acciones">
        <button class="boton boton--primario" type="submit" [disabled]="enviando()">
          {{ enviando() ? 'Enviando…' : 'Enviar respuestas' }}
        </button>
      </div>
    </form>
  `,
  styleUrl: './capacitaciones.scss',
})
export class ResponderCuestionario {
  readonly cuestionario = input.required<Cuestionario>();
  readonly enviando = input(false);
  readonly enviado = output<Record<number, number>>();

  readonly elegidas = signal<Record<number, number>>({});
  readonly faltantes = signal<number[]>([]);

  elegir(pregunta: number, opcion: number): void {
    this.elegidas.update((r) => ({ ...r, [pregunta]: opcion }));
    this.faltantes.update((l) => l.filter((x) => x !== pregunta));
  }

  /** Para que la página marque las que el servidor devolvió como faltantes. */
  marcarFaltantes(ids: number[]): void {
    this.faltantes.set(ids);
  }

  enviar(): void {
    const faltan = preguntasSinResponder(this.cuestionario(), this.elegidas());
    this.faltantes.set(faltan);
    if (!faltan.length) this.enviado.emit(this.elegidas());
  }
}
