import { DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  Capacitaciones,
  ETIQUETAS_ORIGEN,
  ETIQUETAS_PLAN,
  HistorialDeCapacitaciones,
} from '../../../nucleo/capacitaciones';

/**
 * CU-078 FA-01 · el histórico de capacitaciones del empleado, en su ficha:
 * las sesiones a las que asistió (con el origen del registro y el resultado
 * del quiz), las capacitaciones externas (CU-081 criterio 4) y las
 * inducciones (CU-082 criterio 4). Por omisión, solo el periodo laboral
 * vigente (RN-13); los anteriores, si se piden.
 *
 * Con `periodoLaboralId` muestra solo ese vínculo, sin la casilla: así la usa
 * la consulta de un vínculo cerrado (CU-018, DEC-207).
 */
@Component({
  selector: 'recuca-capacitaciones-del-empleado',
  imports: [DatePipe, RouterLink],
  template: `
    @if (error()) {
      <p class="aviso aviso--error" role="alert">{{ error() }}</p>
    } @else if (historial(); as h) {
      @if (periodoLaboralId() === null) {
        <label class="peq" style="display: flex; gap: var(--e-xs); align-items: center">
          <input type="checkbox" [checked]="anteriores()" (change)="anteriores.set($any($event.target).checked)" />
          Incluir periodos laborales anteriores
        </label>
      }
      @if (!h.asistencias.length && !h.externas.length && !h.inducciones.length) {
        <p class="peq secundario">
          Sin capacitaciones registradas{{
            periodoLaboralId() !== null ? ' en este vínculo' : anteriores() ? '' : ' en el periodo vigente'
          }}.
        </p>
      }
      @if (h.asistencias.length) {
        <h3 class="peq-fuerte">Sesiones a las que asistió</h3>
        <ul class="pila">
          @for (a of h.asistencias; track a.asistencia.id) {
            <li>
              <a class="enlace peq" [routerLink]="['/capacitaciones/sesiones', a.asistencia.sesionId]">{{ a.actividad }}</a>
              <span class="micro secundario">
                · {{ etiquetaPlan[a.plan] }} · {{ a.asistencia.registradaEn | date: 'dd/MM/yyyy' }} ·
                {{ etiquetaOrigen[a.asistencia.origen] }}{{ a.asistencia.respondidoEn ? ' · quiz: ' + a.asistencia.puntaje : '' }}
              </span>
            </li>
          }
        </ul>
      }
      @if (h.externas.length) {
        <h3 class="peq-fuerte">Certificadas por terceros</h3>
        <ul class="pila">
          @for (c of h.externas; track c.id) {
            <li class="peq">{{ c.nombre }} <span class="micro secundario">· {{ c.entidadCertificadora }} · {{ c.fecha | date: 'dd/MM/yyyy' }}</span></li>
          }
        </ul>
      }
      @if (h.inducciones.length) {
        <h3 class="peq-fuerte">Inducciones</h3>
        <ul class="pila">
          @for (i of h.inducciones; track i.resultado.id) {
            <li class="peq">{{ i.induccion.nombre }}
              <span class="micro secundario">
                · {{ i.resultado.presentadaEn | date: 'dd/MM/yyyy' }}{{ i.resultado.puntaje !== null ? ' · ' + i.resultado.puntaje + ' puntos' : '' }}
                · {{ i.resultado.origen === 'EMPLEADO' ? 'presentada por el empleado' : 'registro manual' }}
              </span>
            </li>
          }
        </ul>
      }
    } @else {
      <p class="peq secundario">Cargando…</p>
    }
  `,
})
export class CapacitacionesDelEmpleado {
  private readonly api = inject(Capacitaciones);

  readonly empleadoId = input.required<number>();
  /** CU-018 · un solo vínculo; nulo es el comportamiento de la ficha. */
  readonly periodoLaboralId = input<number | null>(null);
  readonly anteriores = signal(false);

  readonly etiquetaPlan = ETIQUETAS_PLAN;
  readonly etiquetaOrigen = ETIQUETAS_ORIGEN;

  readonly historial = signal<HistorialDeCapacitaciones | null>(null);
  readonly error = signal<string | null>(null);

  constructor() {
    // Mismo cuidado que FirmasDelEmpleado: recargar si el router reutiliza el componente con otro empleado.
    effect(() => {
      const id = this.empleadoId();
      const anteriores = this.anteriores();
      const periodo = this.periodoLaboralId();
      this.error.set(null);
      const consulta = periodo !== null ? this.api.historialDelPeriodo(id, periodo) : this.api.historial(id, anteriores);
      consulta.subscribe({
        next: (h) => this.historial.set(h),
        error: (e: Error) => this.error.set(e.message),
      });
    });
  }
}
