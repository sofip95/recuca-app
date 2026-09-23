import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ETIQUETAS_TIPO_NOVEDAD, Novedad, ResumenDeIndicadores, Ausentismo } from '../../../nucleo/ausentismo';

function primerDiaDelMes(): string {
  const hoy = new Date();
  return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-01`;
}

function hoyIso(): string {
  return new Date().toISOString().slice(0, 10);
}

/**
 * CU-047 (indicadores de ausentismo) y CU-048 (quiénes están ausentes hoy)
 * en una sola pantalla: ambas son lectura pura sobre el mismo rango de
 * fechas, sin acciones que las obliguen a separarse (a diferencia de la
 * bandeja de solicitudes, que sí lleva a una pantalla de decisión propia).
 */
@Component({
  selector: 'recuca-panel-de-ausentismo',
  imports: [DatePipe, RouterLink],
  templateUrl: './panel-de-ausentismo.html',
  styleUrl: './panel-de-ausentismo.scss',
})
export class PanelDeAusentismo implements OnInit {
  private readonly api = inject(Ausentismo);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;

  readonly desde = signal(primerDiaDelMes());
  readonly hasta = signal(hoyIso());
  readonly fecha = signal(hoyIso());

  readonly cargandoIndicadores = signal(true);
  readonly errorIndicadores = signal<string | null>(null);
  readonly indicadores = signal<ResumenDeIndicadores | null>(null);

  readonly cargandoAusentes = signal(true);
  readonly errorAusentes = signal<string | null>(null);
  readonly ausentes = signal<Novedad[]>([]);

  ngOnInit(): void {
    this.cargarIndicadores();
    this.cargarAusentes();
  }

  cargarIndicadores(): void {
    this.cargandoIndicadores.set(true);
    this.errorIndicadores.set(null);
    this.api.panelDeIndicadores(this.desde(), this.hasta()).subscribe({
      next: (r) => {
        this.indicadores.set(r);
        this.cargandoIndicadores.set(false);
      },
      error: (e: unknown) => {
        this.cargandoIndicadores.set(false);
        this.errorIndicadores.set(e instanceof Error ? e.message : 'No se pudieron cargar los indicadores.');
      },
    });
  }

  cargarAusentes(): void {
    this.cargandoAusentes.set(true);
    this.errorAusentes.set(null);
    this.api.ausentesDelDia(this.fecha()).subscribe({
      next: (a) => {
        this.ausentes.set(a);
        this.cargandoAusentes.set(false);
      },
      error: (e: unknown) => {
        this.cargandoAusentes.set(false);
        this.errorAusentes.set(e instanceof Error ? e.message : 'No se pudieron cargar los ausentes del día.');
      },
    });
  }

  cambiarRango(desde: string, hasta: string): void {
    this.desde.set(desde);
    this.hasta.set(hasta);
    this.cargarIndicadores();
  }

  cambiarFecha(fecha: string): void {
    this.fecha.set(fecha);
    this.cargarAusentes();
  }
}
