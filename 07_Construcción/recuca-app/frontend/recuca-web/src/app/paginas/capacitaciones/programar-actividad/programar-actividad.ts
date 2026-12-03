import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  Capacitaciones,
  ETIQUETAS_PLAN,
  ETIQUETAS_PUBLICO,
  EmpleadoDeCapacitacion,
  NOMBRES_DE_MES,
  Publico,
  TipoDePlan,
  TipoDePublico,
} from '../../../nucleo/capacitaciones';
import { CargoSeleccionable, Empleados } from '../../../nucleo/empleados';
import { areasDe } from '../../../nucleo/reportes';
import { BuscadorDeEmpleados, EmpleadoElegido } from '../buscador-de-empleados';

/**
 * CU-071 · Programar actividad o capacitación (RF-CAP-01, RF-CAP-10,
 * RF-SST-02).
 *
 * Pide nombre, plan, público objetivo, meses y la ventana de validez del QR
 * (paso 3). La vista previa resuelve los destinatarios antes de crear, solo
 * activos (paso 6, RN-11), y avisa si nadie cumple el criterio (FE-01). Cada
 * mes marcado es una sesión con su propio QR (FA-01); los meses ya pasados se
 * admiten para documentar el histórico, sin QR ni convocatoria (FE-03).
 */
@Component({
  selector: 'recuca-programar-actividad',
  imports: [RouterLink, BuscadorDeEmpleados],
  templateUrl: './programar-actividad.html',
  styleUrl: '../capacitaciones.scss',
})
export class ProgramarActividad implements OnInit {
  private readonly api = inject(Capacitaciones);
  private readonly empleadosApi = inject(Empleados);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly etiquetaPlan = ETIQUETAS_PLAN;
  readonly etiquetaPublico = ETIQUETAS_PUBLICO;
  readonly tiposDePublico: TipoDePublico[] = ['TODOS', 'POR_CARGO', 'POR_AREA', 'EMPLEADOS_ESPECIFICOS'];
  readonly nombresDeMes = NOMBRES_DE_MES;
  readonly meses = Array.from({ length: 12 }, (_, i) => i + 1);

  readonly nombre = signal('');
  readonly descripcion = signal('');
  readonly plan = signal<TipoDePlan>('SST');
  readonly anio = signal(new Date().getFullYear());
  readonly mesesElegidos = signal<number[]>([]);
  readonly horaInicio = signal('07:00');
  readonly horaFin = signal('18:00');
  readonly tipoPublico = signal<TipoDePublico>('TODOS');
  readonly cargosElegidos = signal<number[]>([]);
  readonly areasElegidas = signal<string[]>([]);
  readonly especificos = signal<EmpleadoElegido[]>([]);

  readonly cargos = signal<CargoSeleccionable[]>([]);
  readonly areas = computed(() => areasDe(this.cargos()));

  readonly vista = signal<EmpleadoDeCapacitacion[] | null>(null);
  readonly enviando = signal(false);
  readonly error = signal<string | null>(null);

  /** FE-03 · los meses marcados que ya pasaron. */
  readonly historicos = computed(() => {
    const hoy = new Date();
    const actual = hoy.getFullYear() * 12 + hoy.getMonth();
    return this.mesesElegidos().filter((m) => this.anio() * 12 + (m - 1) < actual);
  });

  readonly ventanaIncoherente = computed(() => this.horaFin() <= this.horaInicio());

  ngOnInit(): void {
    const q = this.route.snapshot.queryParamMap;
    if (q.get('plan') === 'TALENTO_HUMANO') this.plan.set('TALENTO_HUMANO');
    const anio = Number(q.get('anio'));
    if (Number.isInteger(anio) && anio > 2000) this.anio.set(anio);
    this.empleadosApi.cargos().subscribe({ next: (c) => this.cargos.set(c), error: () => this.cargos.set([]) });
  }

  alternarMes(m: number, marcado: boolean): void {
    this.mesesElegidos.update((l) => (marcado ? [...new Set([...l, m])].sort((a, b) => a - b) : l.filter((x) => x !== m)));
  }

  alternarCargo(id: number, marcado: boolean): void {
    this.vista.set(null);
    this.cargosElegidos.update((l) => (marcado ? [...l, id] : l.filter((x) => x !== id)));
  }

  alternarArea(area: string, marcado: boolean): void {
    this.vista.set(null);
    this.areasElegidas.update((l) => (marcado ? [...l, area] : l.filter((x) => x !== area)));
  }

  agregarEmpleado(e: EmpleadoElegido): void {
    this.vista.set(null);
    this.especificos.update((l) => (l.some((x) => x.id === e.id) ? l : [...l, e]));
  }

  quitarEmpleado(id: number): void {
    this.vista.set(null);
    this.especificos.update((l) => l.filter((x) => x.id !== id));
  }

  ids(lista: EmpleadoElegido[]): number[] {
    return lista.map((e) => e.id);
  }

  publico(): Publico {
    return {
      tipo: this.tipoPublico(),
      cargoIds: this.cargosElegidos(),
      areas: this.areasElegidas(),
      empleadoIds: this.especificos().map((e) => e.id),
    };
  }

  verDestinatarios(): void {
    this.error.set(null);
    this.api.vistaPrevia(this.publico()).subscribe({
      next: (v) => this.vista.set(v),
      error: (e: Error) => this.error.set(e.message),
    });
  }

  programar(): void {
    this.error.set(null);
    if (!this.nombre().trim()) {
      this.error.set('Escriba el nombre de la actividad.');
      return;
    }
    if (!this.mesesElegidos().length) {
      this.error.set('Marque al menos un mes.');
      return;
    }
    if (this.ventanaIncoherente()) {
      this.error.set('La ventana de validez termina antes de comenzar (CU-071 FE-02).');
      return;
    }
    this.enviando.set(true);
    this.api
      .programar({
        nombre: this.nombre().trim(),
        descripcion: this.descripcion().trim() || null,
        plan: this.plan(),
        anio: this.anio(),
        publico: this.publico(),
        meses: this.mesesElegidos(),
        horaInicio: this.horaInicio(),
        horaFin: this.horaFin(),
      })
      .subscribe({
        next: (r) => void this.router.navigate(['/capacitaciones/actividades', r.actividad.id]),
        error: (e: Error) => {
          this.enviando.set(false);
          this.error.set(e.message);
        },
      });
  }
}
