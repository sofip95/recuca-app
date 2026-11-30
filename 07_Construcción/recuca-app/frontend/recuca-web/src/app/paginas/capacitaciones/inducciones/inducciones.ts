import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Capacitaciones, ResumenDeInduccion } from '../../../nucleo/capacitaciones';
import { PestanasDeCapacitaciones } from '../pestanas-de-capacitaciones';

/**
 * CU-082 · las inducciones (RF-CAP-09, RF-SST-21, DEC-205). Cada una enlaza
 * su contenido en video, elaborado fuera, y tiene un examen nativo. Aplica a
 * todo empleado activo que no la haya presentado en su periodo laboral
 * vigente; la columna «Pendientes» los cuenta.
 */
@Component({
  selector: 'recuca-inducciones',
  imports: [RouterLink, PestanasDeCapacitaciones],
  template: `
    <main class="cap">
      <header class="cap__cab">
        <div>
          <p class="etiqueta secundario">Capacitaciones</p>
          <h1 class="t1">Inducciones</h1>
        </div>
        <recuca-pestanas-de-capacitaciones activa="INDUCCIONES" />
      </header>

      <form class="tarjeta cap__seccion" (submit)="$event.preventDefault(); crear()">
        <h2 class="t3">Nueva inducción</h2>
        <div class="cap__rejilla">
          <label class="campo">
            <span class="campo__etiqueta">Nombre</span>
            <input class="campo__caja" type="text" maxlength="200" [value]="nombre()"
                   (input)="nombre.set($any($event.target).value)" />
          </label>
          <label class="campo">
            <span class="campo__etiqueta">Enlace al contenido (video y material)</span>
            <input class="campo__caja" type="url" maxlength="500" placeholder="https://…" [value]="url()"
                   (input)="url.set($any($event.target).value)" />
          </label>
        </div>
        <p class="micro secundario">
          El video se elabora fuera del sistema; aquí se enlaza. Después de crearla, configure el examen.
        </p>
        @if (error()) {
          <p class="aviso aviso--error" role="alert">{{ error() }}</p>
        }
        <div class="cap__acciones">
          <button class="boton boton--primario boton--sm" type="submit" [disabled]="!nombre().trim()">Crear</button>
        </div>
      </form>

      <section class="tarjeta">
        @if (lista().length) {
          <div class="tabla-scroll">
            <table class="tabla">
              <thead><tr><th>Inducción</th><th>Estado</th><th>Examen</th><th>Presentadas</th><th>Pendientes</th></tr></thead>
              <tbody>
                @for (i of lista(); track i.induccion.id) {
                  <tr>
                    <td><a class="enlace" [routerLink]="['/capacitaciones/inducciones', i.induccion.id]">{{ i.induccion.nombre }}</a></td>
                    <td>{{ i.induccion.estado === 'ACTIVO' ? 'Activa' : 'Desactivada' }}</td>
                    <td>{{ i.tieneExamen ? 'Configurado' : 'Sin examen' }}</td>
                    <td>{{ i.presentadas }}</td>
                    <td>{{ i.pendientes }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        } @else {
          <p class="estado-vacio">Aún no hay inducciones.</p>
        }
      </section>
    </main>
  `,
  styleUrl: '../capacitaciones.scss',
})
export class Inducciones implements OnInit {
  private readonly api = inject(Capacitaciones);
  private readonly router = inject(Router);

  readonly lista = signal<ResumenDeInduccion[]>([]);
  readonly nombre = signal('');
  readonly url = signal('');
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.api.inducciones().subscribe({ next: (l) => this.lista.set(l), error: (e: Error) => this.error.set(e.message) });
  }

  crear(): void {
    this.error.set(null);
    this.api.crearInduccion(this.nombre().trim(), this.url().trim() || null).subscribe({
      next: (i) => void this.router.navigate(['/capacitaciones/inducciones', i.id]),
      error: (e: Error) => this.error.set(e.message),
    });
  }
}
