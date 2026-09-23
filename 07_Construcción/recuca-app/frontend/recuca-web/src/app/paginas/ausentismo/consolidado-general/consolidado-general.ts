import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Ausentismo, FilaConsolidado } from '../../../nucleo/ausentismo';

function mesActual(): string {
  const hoy = new Date();
  return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}`;
}

/** CU-053 · Consolidado general mensual: días con marcación frente a días cubiertos por novedades, por empleado. */
@Component({
  selector: 'recuca-consolidado-general',
  imports: [RouterLink],
  templateUrl: './consolidado-general.html',
  styleUrl: './consolidado-general.scss',
})
export class ConsolidadoGeneral implements OnInit {
  private readonly api = inject(Ausentismo);

  readonly mes = signal(mesActual());
  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly filas = signal<FilaConsolidado[]>([]);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.consolidadoGeneral(this.mes()).subscribe({
      next: (f) => {
        this.filas.set(f);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudo cargar el consolidado.');
      },
    });
  }

  cambiarMes(valor: string): void {
    this.mes.set(valor);
    this.cargar();
  }
}
