import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

export type PestanaDeCapacitaciones = 'SST' | 'TALENTO_HUMANO' | 'EXTERNAS' | 'INDUCCIONES';

/**
 * Las cuatro pestañas de «Capacitaciones» (DEC-205): los dos planes, que
 * comparten mecánica y se ven por separado (RF-CAP-02), las capacitaciones
 * externas (CU-081) y las inducciones (CU-082). Cada una con su ruta, para
 * que la pestaña elegida sobreviva a «Atrás».
 */
@Component({
  selector: 'recuca-pestanas-de-capacitaciones',
  imports: [RouterLink],
  template: `
    <nav class="pestanas" aria-label="Capacitaciones">
      @for (p of pestanas; track p.clave) {
        <a
          class="boton boton--sm"
          [class.boton--primario]="activa() === p.clave"
          [class.boton--secundario]="activa() !== p.clave"
          [routerLink]="p.ruta"
          [attr.aria-current]="activa() === p.clave ? 'page' : null"
          >{{ p.etiqueta }}</a
        >
      }
    </nav>
  `,
  styles: `
    .pestanas {
      display: flex;
      flex-wrap: wrap;
      gap: var(--e-xs);
    }
  `,
})
export class PestanasDeCapacitaciones {
  readonly activa = input.required<PestanaDeCapacitaciones>();

  readonly pestanas = [
    { clave: 'SST', etiqueta: 'Plan SST', ruta: '/capacitaciones/plan/SST' },
    { clave: 'TALENTO_HUMANO', etiqueta: 'Plan Talento Humano', ruta: '/capacitaciones/plan/TALENTO_HUMANO' },
    { clave: 'EXTERNAS', etiqueta: 'Externas', ruta: '/capacitaciones/externas' },
    { clave: 'INDUCCIONES', etiqueta: 'Inducciones', ruta: '/capacitaciones/inducciones' },
  ] as const;
}
