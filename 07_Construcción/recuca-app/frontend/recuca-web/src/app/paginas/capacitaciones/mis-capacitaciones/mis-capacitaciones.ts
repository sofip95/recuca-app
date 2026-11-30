import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  Capacitaciones,
  ETIQUETAS_ORIGEN,
  ETIQUETAS_PLAN,
  ETIQUETAS_VENTANA,
  MisCapacitaciones as Datos,
  NOMBRES_DE_MES,
  horaDe,
  rutaDeConfirmacion,
} from '../../../nucleo/capacitaciones';

/**
 * «Mis capacitaciones» · lo que el empleado tiene de M09 (DEC-205): las
 * sesiones a las que fue convocado, con el mismo enlace de confirmación del
 * correo mientras la ventana siga abierta (CU-075), el quiz que le quede
 * pendiente (CU-077 FA-01) y sus inducciones, pendientes o presentadas en el
 * periodo laboral vigente (CU-082).
 */
@Component({
  selector: 'recuca-mis-capacitaciones',
  imports: [DatePipe, RouterLink],
  template: `
    <main class="cap cap--angosta">
      <header>
        <p class="etiqueta secundario">Capacitaciones</p>
        <h1 class="t1">Mis capacitaciones</h1>
      </header>
      @if (error()) {
        <p class="aviso aviso--error" role="alert">{{ error() }}</p>
      }
      @if (datos(); as d) {
        <section class="tarjeta cap__seccion">
          <h2 class="t3">Inducciones</h2>
          <ul class="cap__lista">
            @for (i of d.inducciones; track i.induccion.id) {
              <li>
                <div class="cap__fila-texto">
                  <span class="peq-fuerte">{{ i.induccion.nombre }}</span>
                  @if (i.resultado) {
                    <span class="micro secundario">
                      Presentada el {{ i.resultado.presentadaEn | date: 'dd/MM/yyyy' }}{{ i.resultado.puntaje !== null ? ' · ' + i.resultado.puntaje + ' puntos' : '' }}
                    </span>
                  } @else {
                    <span class="micro secundario">Pendiente</span>
                  }
                </div>
                <a class="boton boton--sm" [class.boton--primario]="!i.resultado" [class.boton--secundario]="!!i.resultado"
                   [routerLink]="['/mis-capacitaciones/inducciones', i.induccion.id]">
                  {{ i.resultado ? 'Ver resultado' : 'Realizar' }}
                </a>
              </li>
            } @empty {
              <li class="peq secundario">No tiene inducciones asignadas.</li>
            }
          </ul>
        </section>

        <section class="tarjeta cap__seccion">
          <h2 class="t3">Sesiones</h2>
          <ul class="cap__lista">
            @for (s of d.sesiones; track s.sesionId) {
              <li>
                <div class="cap__fila-texto">
                  <span class="peq-fuerte">{{ s.actividad.nombre }}</span>
                  <span class="micro secundario">
                    {{ etiquetaPlan[s.actividad.plan] }} ·
                    {{ s.fecha ? (s.fecha | date: 'dd/MM/yyyy') : nombresDeMes[s.mes - 1] }}
                    @if (s.ventanaInicio) { · de {{ horaDe(s.ventanaInicio) }} a {{ horaDe(s.ventanaFin) }} }
                  </span>
                  @if (s.asistencia) {
                    <span class="micro">{{ etiquetaOrigen[s.asistencia.origen] }}
                      @if (s.asistencia.respondidoEn) { · cuestionario: {{ s.asistencia.puntaje }} puntos }
                    </span>
                  }
                </div>
                <span class="cap__acciones">
                  @if (s.quizPendiente && s.asistencia) {
                    <a class="boton boton--primario boton--sm" [routerLink]="['/mis-capacitaciones/quiz', s.asistencia.id]">
                      Responder cuestionario</a>
                  } @else if (!s.asistencia && rutaDeConfirmacion(s.enlace); as ruta) {
                    <a class="boton boton--primario boton--sm" [routerLink]="ruta">
                      {{ s.estadoVentana === 'VIGENTE' ? 'Confirmar asistencia' : 'Ver' }}</a>
                  } @else if (!s.asistencia) {
                    <span class="marca marca--neutro">{{ s.estadoVentana ? etiquetaVentana[s.estadoVentana] : 'Sin fecha' }}</span>
                  } @else {
                    <span class="marca marca--exito">Asistió</span>
                  }
                </span>
              </li>
            } @empty {
              <li class="peq secundario">Aún no tiene sesiones convocadas.</li>
            }
          </ul>
        </section>
      } @else if (!error()) {
        <p class="estado-vacio">Cargando…</p>
      }
    </main>
  `,
  styleUrl: '../capacitaciones.scss',
})
export class MisCapacitaciones implements OnInit {
  private readonly api = inject(Capacitaciones);

  readonly etiquetaPlan = ETIQUETAS_PLAN;
  readonly etiquetaOrigen = ETIQUETAS_ORIGEN;
  readonly etiquetaVentana = ETIQUETAS_VENTANA;
  readonly nombresDeMes = NOMBRES_DE_MES;
  readonly horaDe = horaDe;
  readonly rutaDeConfirmacion = rutaDeConfirmacion;

  readonly datos = signal<Datos | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.api.misCapacitaciones().subscribe({ next: (d) => this.datos.set(d), error: (e: Error) => this.error.set(e.message) });
  }
}
