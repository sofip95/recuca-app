import { Component, inject, input, output, signal } from '@angular/core';
import { Empleados, FilaDeEmpleado } from '../../nucleo/empleados';

export interface EmpleadoElegido {
  id: number;
  nombre: string;
  identificacion: string;
}

/**
 * Buscar empleados activos por cédula o nombre (CU-042, el mismo buscador de
 * CU-016) y elegir uno o varios. Lo usan el público «empleados específicos»
 * (CU-071), la asistencia manual (CU-079), los participantes de una
 * capacitación externa (CU-081) y el resultado manual de una inducción
 * (CU-082 FA-02). Solo activos (RN-11): un retirado no se convoca ni se
 * registra.
 */
@Component({
  selector: 'recuca-buscador-de-empleados',
  template: `
    <form class="buscador" (submit)="$event.preventDefault(); buscar()">
      <label class="campo buscador__campo">
        <span class="campo__etiqueta">{{ etiqueta() }}</span>
        <input class="campo__caja" type="search" name="busqueda" placeholder="Cédula o nombre"
               [value]="texto()" (input)="texto.set($any($event.target).value)" />
      </label>
      <button class="boton boton--secundario boton--sm" type="submit" [disabled]="buscando() || !texto().trim()">
        {{ buscando() ? 'Buscando…' : 'Buscar' }}
      </button>
    </form>
    @if (error()) {
      <p class="aviso aviso--error" role="alert">{{ error() }}</p>
    }
    @if (resultados(); as lista) {
      @if (lista.length) {
        <ul class="buscador__resultados">
          @for (e of lista; track e.id) {
            <li>
              <span class="peq">{{ e.nombres }} {{ e.apellidos }} · {{ e.numeroDocumento }} · {{ e.cargo }}</span>
              <button class="boton boton--sutil boton--sm" type="button" [disabled]="yaElegidos().includes(e.id)"
                      (click)="elegir(e)">
                {{ yaElegidos().includes(e.id) ? 'Agregado' : 'Agregar' }}
              </button>
            </li>
          }
        </ul>
      } @else {
        <p class="peq secundario">Ningún empleado activo coincide.</p>
      }
    }
  `,
  styles: `
    .buscador {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-end;
      gap: var(--e-xs);
    }
    .buscador__campo {
      flex: 1;
      min-width: 200px;
    }
    .buscador__resultados {
      list-style: none;
      margin: var(--e-xs) 0 0;
      padding: 0;
      li {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        justify-content: space-between;
        gap: var(--e-xs);
        padding: var(--e-2xs) 0;
        border-bottom: 1px solid var(--borde-sutil);
      }
    }
  `,
})
export class BuscadorDeEmpleados {
  private readonly api = inject(Empleados);

  readonly etiqueta = input('Buscar empleado');
  /** Los ids ya elegidos, para no repetir. */
  readonly yaElegidos = input<number[]>([]);
  readonly elegido = output<EmpleadoElegido>();

  readonly texto = signal('');
  readonly buscando = signal(false);
  readonly error = signal<string | null>(null);
  readonly resultados = signal<FilaDeEmpleado[] | null>(null);

  buscar(): void {
    const busqueda = this.texto().trim();
    if (!busqueda) return;
    this.buscando.set(true);
    this.error.set(null);
    this.api.buscar({ busqueda, incluirRetirados: false, pagina: 0, tamano: 10 }).subscribe({
      next: (r) => {
        this.resultados.set(r.contenido);
        this.buscando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.buscando.set(false);
      },
    });
  }

  elegir(e: FilaDeEmpleado): void {
    this.elegido.emit({ id: e.id, nombre: `${e.nombres} ${e.apellidos}`, identificacion: e.numeroDocumento });
  }
}
