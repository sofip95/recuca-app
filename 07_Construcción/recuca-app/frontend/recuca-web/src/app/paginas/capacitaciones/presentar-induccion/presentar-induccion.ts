import { DatePipe } from '@angular/common';
import { Component, effect, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { Capacitaciones, PresentacionDeInduccion } from '../../../nucleo/capacitaciones';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ResponderCuestionario } from '../responder-cuestionario';

/**
 * CU-082 · Realizar la inducción (RF-CAP-09, RF-SST-21, DEC-205).
 *
 * Primero el contenido, elaborado fuera y enlazado aquí; el examen se abre
 * después de abrir el contenido, y no se ofrece si el contenido no está
 * disponible (FE-01, criterio 2). El resultado queda asociado al empleado sin
 * transcribir nada (criterio 1) y el administrador recibe el aviso (paso 6).
 * Ya presentada, muestra el resultado (FE-02).
 */
@Component({
  selector: 'recuca-presentar-induccion',
  imports: [DatePipe, RouterLink, ResponderCuestionario],
  template: `
    <main class="cap cap--angosta">
      <header>
        <p class="etiqueta secundario"><a class="enlace" routerLink="/mis-capacitaciones">Mis capacitaciones</a> · Inducción</p>
        <h1 class="t1">{{ datos()?.induccion?.nombre ?? 'Inducción' }}</h1>
      </header>
      @if (error()) {
        <p class="aviso aviso--error" role="alert">{{ error() }}</p>
      }
      @if (datos(); as d) {
        @if (d.resultado) {
          <section class="tarjeta cap__seccion">
            <h2 class="t3">Presentada el {{ d.resultado.presentadaEn | date: 'dd/MM/yyyy' }}</h2>
            <p class="peq">
              @if (d.resultado.puntaje !== null) { Resultado: {{ d.resultado.puntaje }} sobre 100. }
              {{ d.resultado.origen === 'REGISTRO_MANUAL' ? 'Registrada por el administrador (inducción presencial).' : '' }}
            </p>
          </section>
        } @else if (!d.induccion.urlContenido) {
          <p class="aviso aviso--advertencia">
            El contenido de esta inducción todavía no está disponible; el examen se habilita cuando lo esté.
          </p>
        } @else {
          <section class="tarjeta cap__seccion">
            <h2 class="t3">1. Contenido</h2>
            <p class="peq">Vea el video y el material antes del examen.</p>
            <div class="cap__acciones">
              <a class="boton boton--primario" [href]="d.induccion.urlContenido" target="_blank" rel="noopener noreferrer"
                 (click)="contenidoAbierto.set(true)">Abrir el contenido</a>
            </div>
          </section>
          <section class="tarjeta cap__seccion">
            <h2 class="t3">2. Examen</h2>
            @if (!d.examen) {
              <p class="peq secundario">El examen todavía no está configurado.</p>
            } @else if (!contenidoAbierto()) {
              <p class="peq secundario">Abra primero el contenido.</p>
            } @else {
              <recuca-responder-cuestionario [cuestionario]="d.examen" [enviando]="enviando()" (enviado)="presentar($event)" />
            }
          </section>
        }
      } @else if (!error()) {
        <p class="estado-vacio">Cargando…</p>
      }
    </main>
  `,
  styleUrl: '../capacitaciones.scss',
})
export class PresentarInduccion {
  private readonly api = inject(Capacitaciones);
  private readonly route = inject(ActivatedRoute);

  readonly id = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { initialValue: 0 });
  private readonly formulario = viewChild(ResponderCuestionario);

  readonly datos = signal<PresentacionDeInduccion | null>(null);
  readonly error = signal<string | null>(null);
  readonly enviando = signal(false);
  readonly contenidoAbierto = signal(false);

  constructor() {
    effect(() => {
      if (this.id()) this.cargar();
    });
  }

  cargar(): void {
    this.api.miInduccion(this.id()).subscribe({ next: (d) => this.datos.set(d), error: (e: Error) => this.error.set(e.message) });
  }

  presentar(respuestas: Record<number, number>): void {
    this.enviando.set(true);
    this.error.set(null);
    this.api.presentarInduccion(this.id(), respuestas).subscribe({
      next: () => {
        this.enviando.set(false);
        this.cargar();
      },
      error: (e: Error) => {
        this.enviando.set(false);
        this.error.set(e.message);
        const faltan =
          e instanceof ErrorDeApi ? (e.problema as unknown as { preguntas?: number[] } | null)?.preguntas : undefined;
        if (faltan) this.formulario()?.marcarFaltantes(faltan);
      },
    });
  }
}
