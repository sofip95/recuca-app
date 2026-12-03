import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import {
  Capacitaciones,
  DetalleDeActividad as Detalle,
  ETIQUETAS_ESTADO_ACTIVIDAD,
  ETIQUETAS_ESTADO_SESION,
  ETIQUETAS_PLAN,
  ETIQUETAS_PUBLICO,
  NOMBRES_DE_MES,
  PeticionCuestionario,
} from '../../../nucleo/capacitaciones';
import { EditorDeCuestionario } from '../editor-de-cuestionario';

/**
 * CU-072 paso 3 · una actividad: sus sesiones (cada una abre su pantalla),
 * sus destinatarios, la reprogramación de los meses (CU-071 FA-02) y el
 * cuestionario (CU-076), que es opcional (FA-01) y versionado (FA-02).
 */
@Component({
  selector: 'recuca-detalle-de-actividad',
  imports: [DatePipe, RouterLink, EditorDeCuestionario],
  templateUrl: './detalle-de-actividad.html',
  styleUrl: '../capacitaciones.scss',
})
export class DetalleDeActividad {
  private readonly api = inject(Capacitaciones);
  private readonly route = inject(ActivatedRoute);

  readonly id = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { initialValue: 0 });

  readonly etiquetaPlan = ETIQUETAS_PLAN;
  readonly etiquetaPublico = ETIQUETAS_PUBLICO;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_ACTIVIDAD;
  readonly etiquetaSesion = ETIQUETAS_ESTADO_SESION;
  readonly nombresDeMes = NOMBRES_DE_MES;
  readonly meses = Array.from({ length: 12 }, (_, i) => i + 1);

  readonly detalle = signal<Detalle | null>(null);
  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);

  readonly reprogramando = signal(false);
  readonly mesesNuevos = signal<number[]>([]);
  readonly errorReprogramar = signal<string | null>(null);

  readonly guardandoCuestionario = signal(false);
  readonly avisoCuestionario = signal<string | null>(null);
  readonly errorCuestionario = signal<string | null>(null);

  readonly mesesVigentes = computed(() =>
    (this.detalle()?.sesiones ?? []).filter((s) => s.estado !== 'CANCELADA').map((s) => s.mes),
  );

  constructor() {
    effect(() => {
      if (this.id()) this.cargar();
    });
  }

  cargar(): void {
    this.cargando.set(true);
    this.api.actividad(this.id()).subscribe({
      next: (d) => {
        this.detalle.set(d);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  empezarReprogramacion(): void {
    this.mesesNuevos.set(this.mesesVigentes());
    this.errorReprogramar.set(null);
    this.reprogramando.set(true);
  }

  alternarMes(m: number, marcado: boolean): void {
    this.mesesNuevos.update((l) => (marcado ? [...new Set([...l, m])] : l.filter((x) => x !== m)));
  }

  reprogramar(): void {
    this.errorReprogramar.set(null);
    this.api.reprogramar(this.id(), this.mesesNuevos()).subscribe({
      next: () => {
        this.reprogramando.set(false);
        this.cargar();
      },
      error: (e: Error) => this.errorReprogramar.set(e.message),
    });
  }

  guardarCuestionario(p: PeticionCuestionario): void {
    this.guardandoCuestionario.set(true);
    this.avisoCuestionario.set(null);
    this.errorCuestionario.set(null);
    this.api.guardarCuestionario(this.id(), p).subscribe({
      next: (c) => {
        this.guardandoCuestionario.set(false);
        this.avisoCuestionario.set(`Guardado como versión ${c.version}. Las respuestas ya dadas conservan la suya.`);
        this.cargar();
      },
      error: (e: Error) => {
        this.guardandoCuestionario.set(false);
        this.errorCuestionario.set(e.message);
      },
    });
  }

  retirarCuestionario(): void {
    this.api.retirarCuestionario(this.id()).subscribe({
      next: () => {
        this.avisoCuestionario.set('La capacitación quedó sin cuestionario. Las respuestas ya dadas se conservan.');
        this.cargar();
      },
      error: (e: Error) => this.errorCuestionario.set(e.message),
    });
  }
}
