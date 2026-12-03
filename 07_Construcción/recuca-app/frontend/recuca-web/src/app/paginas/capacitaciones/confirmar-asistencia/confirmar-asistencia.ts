import { DatePipe } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import {
  Capacitaciones,
  ConsultaDeAsistencia,
  ETIQUETAS_PLAN,
  ETIQUETAS_VENTANA,
  horaDe,
} from '../../../nucleo/capacitaciones';
import { ErrorDeApi } from '../../../nucleo/interceptores';

/**
 * CU-075 · Confirmar asistencia escaneando el QR (RF-CAP-05, RF-CAP-10).
 *
 * El QR abre esta pantalla. Si no hay sesión iniciada, la guarda de la ruta
 * lleva al inicio de sesión y lo devuelve aquí (paso 2). La asistencia queda
 * a nombre de la cuenta autenticada: aquí no se digita nada (criterio 1, 5).
 * Fuera de la ventana se rechaza (FE-01); un código regenerado lo dice
 * (FE-02); escanear dos veces no duplica (FA-02). Si hay cuestionario, sigue
 * al quiz (paso 8).
 */
@Component({
  selector: 'recuca-confirmar-asistencia',
  imports: [DatePipe, RouterLink],
  template: `
    <main class="cap cap--angosta">
      <header>
        <p class="etiqueta secundario">Capacitaciones · Confirmar asistencia</p>
        @if (consulta(); as c) {
          <h1 class="t1">{{ c.actividad }}</h1>
          <p class="peq secundario">{{ etiquetaPlan[c.plan] }}</p>
        } @else {
          <h1 class="t1">Confirmar asistencia</h1>
        }
      </header>

      @if (error()) {
        <p class="aviso aviso--error" role="alert">{{ error() }}</p>
        <p class="peq"><a class="enlace" routerLink="/mis-capacitaciones">Ir a mis capacitaciones</a></p>
      }

      @if (consulta(); as c) {
        <section class="tarjeta cap__seccion">
          <p class="peq">
            Sesión del <strong>{{ c.fecha | date: 'dd/MM/yyyy' }}</strong>. El registro por QR está abierto de
            {{ horaDe(c.ventanaInicio) }} a {{ horaDe(c.ventanaFin) }}: <strong>{{ etiquetaVentana[c.estadoVentana] }}</strong>.
          </p>

          @if (c.asistencia) {
            <p class="aviso aviso--info" role="status">
              Su asistencia ya consta, registrada el {{ c.asistencia.registradaEn | date: 'dd/MM/yyyy HH:mm' }}.
            </p>
            @if (c.tieneQuiz && !c.asistencia.respondidoEn) {
              <a class="boton boton--primario" [routerLink]="['/mis-capacitaciones/quiz', c.asistencia.id]">Responder el cuestionario</a>
            }
          } @else if (c.estadoVentana === 'VIGENTE') {
            <p class="peq">Al confirmar, la asistencia queda registrada a su nombre, con la fecha y la hora de ahora.</p>
            <div class="cap__acciones">
              <button class="boton boton--primario" type="button" [disabled]="confirmando()" (click)="confirmar()">
                {{ confirmando() ? 'Confirmando…' : 'Confirmar mi asistencia' }}
              </button>
            </div>
          } @else if (c.estadoVentana === 'NO_INICIADA') {
            <p class="aviso aviso--advertencia">
              El registro todavía no está abierto. Vuelva a escanear el código dentro del horario.
            </p>
          } @else {
            <p class="aviso aviso--advertencia">
              La ventana de validez ya cerró. Pida al administrador que registre su asistencia manualmente.
            </p>
          }
        </section>
      } @else if (!error()) {
        <p class="estado-vacio">Cargando…</p>
      }
    </main>
  `,
  styleUrl: '../capacitaciones.scss',
})
export class ConfirmarAsistencia {
  private readonly api = inject(Capacitaciones);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly codigo = toSignal(this.route.paramMap.pipe(map((p) => p.get('codigo') ?? '')), { initialValue: '' });

  readonly etiquetaPlan = ETIQUETAS_PLAN;
  readonly etiquetaVentana = ETIQUETAS_VENTANA;
  readonly horaDe = horaDe;

  readonly consulta = signal<ConsultaDeAsistencia | null>(null);
  readonly error = signal<string | null>(null);
  readonly confirmando = signal(false);

  constructor() {
    effect(() => {
      if (this.codigo()) this.cargar();
    });
  }

  cargar(): void {
    this.error.set(null);
    this.api.consultarAsistencia(this.codigo()).subscribe({
      next: (c) => this.consulta.set(c),
      error: (e: Error) => {
        this.consulta.set(null);
        this.error.set(
          e instanceof ErrorDeApi && e.estado === 404 ? 'Este código no corresponde a ninguna sesión.' : e.message,
        );
      },
    });
  }

  confirmar(): void {
    this.confirmando.set(true);
    this.api.confirmarAsistencia(this.codigo()).subscribe({
      next: (r) => {
        this.confirmando.set(false);
        if (r.tieneQuiz && !r.asistencia.respondidoEn) {
          void this.router.navigate(['/mis-capacitaciones/quiz', r.asistencia.id], {
            queryParams: { confirmada: r.yaRegistrada ? null : 1 },
          });
        } else {
          this.cargar();
        }
      },
      error: (e: Error) => {
        this.confirmando.set(false);
        this.error.set(e.message);
      },
    });
  }
}
