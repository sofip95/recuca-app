import { Component, effect, input, output, signal } from '@angular/core';
import { Cuestionario, PeticionCuestionario, aPeticion, problemasDelCuestionario } from '../../nucleo/capacitaciones';

/**
 * CU-076 · el editor del cuestionario de una capacitación, y del examen de
 * una inducción (CU-082, DEC-205). Parte de la versión vigente: guardar crea
 * siempre la versión siguiente, y las respuestas ya dadas conservan la suya
 * (FA-02). Cada pregunta, al menos dos opciones y la correcta marcada
 * (criterio 2, FE-01); el servidor lo valida igual.
 */
@Component({
  selector: 'recuca-editor-de-cuestionario',
  template: `
    <div class="cap__seccion">
      <label class="campo" style="max-width: 220px">
        <span class="campo__etiqueta">Puntaje mínimo de aprobación (opcional, 0 a 100)</span>
        <input class="campo__caja" type="number" min="0" max="100" step="1" name="minimo"
               [value]="borrador().puntajeMinimo ?? ''" (input)="minimo($any($event.target).value)" />
      </label>

      @for (p of borrador().preguntas; track $index; let i = $index) {
        <fieldset class="cap__pregunta">
          <legend class="peq-fuerte">Pregunta {{ i + 1 }}</legend>
          <label class="campo">
            <span class="campo__etiqueta">Enunciado</span>
            <input class="campo__caja" type="text" maxlength="1000" [value]="p.enunciado"
                   (input)="enunciado(i, $any($event.target).value)" />
          </label>
          @for (o of p.opciones; track $index; let j = $index) {
            <div class="cap__opcion">
              <input type="radio" [name]="'correcta-' + i" [checked]="p.indiceCorrecta === j"
                     (change)="correcta(i, j)" [attr.aria-label]="'Marcar la opción ' + (j + 1) + ' como correcta'" />
              <input class="campo__caja" type="text" maxlength="500" [value]="o" [placeholder]="'Opción ' + (j + 1)"
                     (input)="opcion(i, j, $any($event.target).value)" />
              @if (p.opciones.length > 2) {
                <button class="boton boton--sutil boton--sm" type="button" (click)="quitarOpcion(i, j)">Quitar</button>
              }
            </div>
          }
          <div class="cap__acciones">
            <button class="boton boton--sutil boton--sm" type="button" (click)="agregarOpcion(i)">Agregar opción</button>
            @if (borrador().preguntas.length > 1) {
              <button class="boton boton--sutil boton--sm" type="button" (click)="quitarPregunta(i)">
                Quitar pregunta
              </button>
            }
          </div>
          <p class="micro secundario">Marque con el círculo la respuesta correcta.</p>
        </fieldset>
      }

      <div class="cap__acciones">
        <button class="boton boton--secundario boton--sm" type="button" (click)="agregarPregunta()">
          Agregar pregunta
        </button>
        <button class="boton boton--primario boton--sm" type="button" [disabled]="guardando()" (click)="guardar()">
          {{ guardando() ? 'Guardando…' : textoGuardar() }}
        </button>
      </div>
      @if (problemas().length) {
        <ul class="aviso aviso--advertencia" role="alert">
          @for (x of problemas(); track x) {
            <li>{{ x }}</li>
          }
        </ul>
      }
    </div>
  `,
  styleUrl: './capacitaciones.scss',
})
export class EditorDeCuestionario {
  /** La versión vigente, o nula para empezar de cero. */
  readonly vigente = input<Cuestionario | null>(null);
  readonly guardando = input(false);
  readonly textoGuardar = input('Guardar como versión nueva');
  readonly guardado = output<PeticionCuestionario>();

  readonly borrador = signal<PeticionCuestionario>(aPeticion(null));
  readonly problemas = signal<string[]>([]);

  constructor() {
    effect(() => this.borrador.set(aPeticion(this.vigente())));
  }

  private cambiar(f: (p: PeticionCuestionario) => void): void {
    const copia: PeticionCuestionario = structuredClone(this.borrador());
    f(copia);
    this.borrador.set(copia);
  }

  minimo(valor: string): void {
    this.cambiar((p) => (p.puntajeMinimo = valor === '' ? null : Number(valor)));
  }
  enunciado(i: number, v: string): void {
    this.cambiar((p) => (p.preguntas[i].enunciado = v));
  }
  opcion(i: number, j: number, v: string): void {
    this.cambiar((p) => (p.preguntas[i].opciones[j] = v));
  }
  correcta(i: number, j: number): void {
    this.cambiar((p) => (p.preguntas[i].indiceCorrecta = j));
  }
  agregarOpcion(i: number): void {
    this.cambiar((p) => p.preguntas[i].opciones.push(''));
  }
  quitarOpcion(i: number, j: number): void {
    this.cambiar((p) => {
      const q = p.preguntas[i];
      q.opciones.splice(j, 1);
      if (q.indiceCorrecta === j) q.indiceCorrecta = null;
      else if (q.indiceCorrecta !== null && q.indiceCorrecta > j) q.indiceCorrecta--;
    });
  }
  agregarPregunta(): void {
    this.cambiar((p) => p.preguntas.push({ enunciado: '', opciones: ['', ''], indiceCorrecta: null }));
  }
  quitarPregunta(i: number): void {
    this.cambiar((p) => p.preguntas.splice(i, 1));
  }

  guardar(): void {
    const p = this.borrador();
    const problemas = problemasDelCuestionario(p);
    this.problemas.set(problemas);
    if (!problemas.length) this.guardado.emit(p);
  }
}
