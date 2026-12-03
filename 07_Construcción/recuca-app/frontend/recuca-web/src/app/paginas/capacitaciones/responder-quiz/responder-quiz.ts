import { Component, effect, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { Capacitaciones, Quiz, ResultadoDeQuiz } from '../../../nucleo/capacitaciones';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ResponderCuestionario } from '../responder-cuestionario';

/**
 * CU-077 · Responder el quiz de la capacitación (RF-CAP-06).
 *
 * Abandonar no borra la asistencia: el quiz queda pendiente en «Mis
 * capacitaciones» (FA-01). Un resultado bajo el mínimo se muestra tal cual
 * (FA-02). Ya respondido, muestra el resultado y no deja responder otra vez
 * (FE-02).
 */
@Component({
  selector: 'recuca-responder-quiz',
  imports: [RouterLink, ResponderCuestionario],
  template: `
    <main class="cap cap--angosta">
      <header>
        <p class="etiqueta secundario"><a class="enlace" routerLink="/mis-capacitaciones">Mis capacitaciones</a> · Cuestionario</p>
        <h1 class="t1">{{ quiz()?.actividad ?? 'Cuestionario' }}</h1>
      </header>
      @if (recienConfirmada()) {
        <p class="aviso aviso--info" role="status">Su asistencia quedó registrada. Ahora responda el cuestionario.</p>
      }
      @if (error()) {
        <p class="aviso aviso--error" role="alert">{{ error() }}</p>
      }
      @if (resultado(); as r) {
        <section class="tarjeta cap__seccion">
          <h2 class="t3">Su resultado: {{ r.puntaje }} sobre 100</h2>
          @if (r.apruebaMinimo === false) {
            <p class="peq">Está por debajo del mínimo ({{ r.puntajeMinimo }}). Su asistencia sigue registrada; el administrador lo verá.</p>
          } @else if (r.apruebaMinimo === true) {
            <p class="peq">Alcanza el mínimo ({{ r.puntajeMinimo }}).</p>
          }
          <a class="boton boton--secundario" routerLink="/mis-capacitaciones">Volver a mis capacitaciones</a>
        </section>
      } @else if (quiz(); as q) {
        @if (q.cuestionario) {
          <section class="tarjeta">
            <recuca-responder-cuestionario [cuestionario]="q.cuestionario" [enviando]="enviando()" (enviado)="responder($event)" />
          </section>
          <p class="micro secundario">Si sale sin responder, su asistencia se conserva y el cuestionario queda pendiente.</p>
        } @else {
          <p class="peq secundario">Esta capacitación no tiene cuestionario.</p>
        }
      } @else if (!error()) {
        <p class="estado-vacio">Cargando…</p>
      }
    </main>
  `,
  styleUrl: '../capacitaciones.scss',
})
export class ResponderQuiz {
  private readonly api = inject(Capacitaciones);
  private readonly route = inject(ActivatedRoute);

  readonly id = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('asistenciaId')))), { initialValue: 0 });
  readonly recienConfirmada = toSignal(this.route.queryParamMap.pipe(map((q) => q.get('confirmada') === '1')), {
    initialValue: false,
  });

  private readonly formulario = viewChild(ResponderCuestionario);

  readonly quiz = signal<Quiz | null>(null);
  readonly resultado = signal<ResultadoDeQuiz | null>(null);
  readonly error = signal<string | null>(null);
  readonly enviando = signal(false);

  constructor() {
    effect(() => {
      if (this.id()) this.cargar();
    });
  }

  cargar(): void {
    this.api.quiz(this.id()).subscribe({
      next: (q) => {
        this.quiz.set(q);
        if (q.asistencia.respondidoEn) {
          this.resultado.set({
            puntaje: q.asistencia.puntaje ?? 0,
            apruebaMinimo: q.asistencia.apruebaMinimo,
            puntajeMinimo: q.cuestionario?.puntajeMinimo ?? null,
          });
        }
      },
      error: (e: Error) => this.error.set(e.message),
    });
  }

  responder(respuestas: Record<number, number>): void {
    this.enviando.set(true);
    this.error.set(null);
    this.api.responderQuiz(this.id(), respuestas).subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.resultado.set(r);
      },
      error: (e: Error) => {
        this.enviando.set(false);
        this.error.set(e.message);
        const faltan = e instanceof ErrorDeApi ? (e.problema as unknown as { preguntas?: number[] } | null)?.preguntas : undefined;
        if (faltan) this.formulario()?.marcarFaltantes(faltan);
      },
    });
  }
}
