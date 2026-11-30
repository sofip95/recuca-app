import { Component, computed, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import {
  ActividadDelCalendario,
  Capacitaciones,
  ETIQUETAS_ESTADO_ACTIVIDAD,
  ETIQUETAS_PLAN,
  Ejecucion,
  NOMBRES_DE_MES,
  PeriodoDeEjecucion,
  Sesion,
  TipoDePlan,
  mesCorto,
  textoDelPorcentaje,
} from '../../../nucleo/capacitaciones';
import { PestanasDeCapacitaciones } from '../pestanas-de-capacitaciones';

/**
 * CU-072 · calendario del plan, y CU-083 · porcentaje de ejecución
 * (RF-CAP-02, RF-CAP-03, DEC-205).
 *
 * Una fila por actividad y una columna por mes; cada sesión muestra su
 * situación (ejecutada, pendiente o vencida sin ejecutar) y abre su pantalla.
 * El indicador de arriba cuenta sesiones: ejecutadas sobre programadas del
 * periodo; sin programadas no muestra porcentaje (FE-01). Los años anteriores
 * siguen consultables (FA-01). No exporta: CU-118-A no se construye.
 */
@Component({
  selector: 'recuca-plan-de-capacitaciones',
  imports: [RouterLink, PestanasDeCapacitaciones],
  templateUrl: './plan-de-capacitaciones.html',
  styleUrls: ['../capacitaciones.scss', './plan-de-capacitaciones.scss'],
})
export class PlanDeCapacitaciones {
  private readonly api = inject(Capacitaciones);

  private readonly route = inject(ActivatedRoute);

  /** De la ruta: `/capacitaciones/plan/:plan`. */
  readonly plan = toSignal(
    this.route.paramMap.pipe(map((p) => (p.get('plan') === 'TALENTO_HUMANO' ? 'TALENTO_HUMANO' : 'SST') as TipoDePlan)),
    { initialValue: 'SST' as TipoDePlan },
  );

  readonly etiquetaPlan = ETIQUETAS_PLAN;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_ACTIVIDAD;
  readonly meses = Array.from({ length: 12 }, (_, i) => i + 1);
  readonly nombresDeMes = NOMBRES_DE_MES;
  readonly mesCorto = mesCorto;
  readonly textoDelPorcentaje = textoDelPorcentaje;

  readonly anio = signal(new Date().getFullYear());
  readonly periodo = signal<PeriodoDeEjecucion>({ tipo: 'ANIO' });

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly actividades = signal<ActividadDelCalendario[]>([]);
  readonly ejecucion = signal<Ejecucion | null>(null);
  readonly grupo = signal<'EJECUTADA' | 'PENDIENTE' | 'VENCIDA_SIN_EJECUTAR' | null>(null);
  readonly verificando = signal(false);
  readonly aviso = signal<string | null>(null);

  readonly anios = computed(() => {
    const actual = new Date().getFullYear();
    return [actual - 2, actual - 1, actual, actual + 1];
  });

  /** CU-083 paso 4 · las sesiones del grupo elegido. */
  readonly detalleDelGrupo = computed(() => {
    const g = this.grupo();
    const e = this.ejecucion();
    return g && e ? e.sesiones.filter((s) => s.situacion === g) : [];
  });

  constructor() {
    effect(() => {
      this.plan();
      this.anio();
      this.cargar();
    });
    effect(() => {
      this.plan();
      this.anio();
      this.periodo();
      this.cargarEjecucion();
    });
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.calendario(this.plan(), this.anio()).subscribe({
      next: (a) => {
        this.actividades.set(a);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  cargarEjecucion(): void {
    this.api.ejecucion(this.plan(), this.anio(), this.periodo()).subscribe({
      next: (e) => this.ejecucion.set(e),
      error: () => this.ejecucion.set(null),
    });
  }

  cambiarPeriodo(valor: string): void {
    this.grupo.set(null);
    if (valor.startsWith('T')) this.periodo.set({ tipo: 'TRIMESTRE', trimestre: Number(valor.slice(1)) });
    else if (valor.startsWith('M')) this.periodo.set({ tipo: 'MES', mes: Number(valor.slice(1)) });
    else this.periodo.set({ tipo: 'ANIO' });
  }

  valorDelPeriodo(): string {
    const p = this.periodo();
    return p.tipo === 'TRIMESTRE' ? `T${p.trimestre}` : p.tipo === 'MES' ? `M${p.mes}` : 'A';
  }

  sesionDelMes(a: ActividadDelCalendario, mes: number): Sesion | undefined {
    return a.sesiones.find((s) => s.mes === mes);
  }

  /** La misma situación que calcula el servidor para CU-083, para colorear la celda. */
  situacion(s: Sesion): string {
    if (s.estado === 'CANCELADA') return 'CANCELADA';
    if (s.estado === 'EJECUTADA') return 'EJECUTADA';
    const hoy = new Date();
    const actual = hoy.getFullYear() * 12 + hoy.getMonth();
    return s.anio * 12 + (s.mes - 1) < actual ? 'VENCIDA_SIN_EJECUTAR' : 'PENDIENTE';
  }

  etiquetaSituacion(s: Sesion): string {
    switch (this.situacion(s)) {
      case 'EJECUTADA':
        return 'Ejecutada';
      case 'VENCIDA_SIN_EJECUTAR':
        return 'Vencida sin ejecutar';
      case 'CANCELADA':
        return 'Quitada';
      default:
        return s.fecha ? `Programada para el ${s.fecha}` : 'Programada, sin fecha';
    }
  }

  /** Escotilla: corre ahora la tarea de las 6 a. m. (convocar, recordar, verificar). */
  verificarAhora(): void {
    this.verificando.set(true);
    this.aviso.set(null);
    this.api.verificar().subscribe({
      next: (r) => {
        this.verificando.set(false);
        this.aviso.set(
          `Tarea diaria ejecutada: ${r.sesionesConvocadas} sesiones convocadas, ${r.recordatorios} recordatorios, ` +
            `${r.actividadesQueCambiaron} actividades cambiaron de estado y ${r.induccionesAvisadas} avisos de inducción.`,
        );
        this.cargar();
        this.cargarEjecucion();
      },
      error: (e: Error) => {
        this.verificando.set(false);
        this.aviso.set(e.message);
      },
    });
  }
}
