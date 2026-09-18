import { Component, input } from '@angular/core';

/**
 * Marco de las tres pantallas de acceso: panel de marca a un lado y tarjeta al
 * otro. Es el mismo bloque en escritorio y en móvil; lo único que cambia es que
 * por debajo de 768 px el panel pasa de columna izquierda a banda superior.
 */
@Component({
  selector: 'recuca-marco-acceso',
  templateUrl: './marco-acceso.html',
  styleUrl: './marco-acceso.scss',
})
export class MarcoAcceso {
  readonly titulo = input.required<string>();
  readonly subtitulo = input<string>('');
}
