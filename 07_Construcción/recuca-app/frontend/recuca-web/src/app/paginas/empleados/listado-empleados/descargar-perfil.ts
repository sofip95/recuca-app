import { Component, OnDestroy, computed, effect, inject, input, output, signal, untracked } from '@angular/core';
import { Subscription } from 'rxjs';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { guardarArchivo } from '../../../nucleo/descargas';
import { ConteoDeAlcances, CriteriosDeExportacion, Empleados } from '../../../nucleo/empleados';

/** Los dos alcances de CU-019: el de RN-04 y el histórico de FA-01. */
export type Alcance = 'activos' | 'conRetirados';

/** Cuántos empleados entran en el alcance elegido; `null` mientras no se sabe. */
export function cuantosEnElAlcance(conteo: ConteoDeAlcances | null, alcance: Alcance): number | null {
  return conteo === null ? null : conteo[alcance];
}

/**
 * El texto de cada opción del selector, con su conteo cuando ya se conoce
 * (captura 05 del diseño: «Solo empleados activos (248)»).
 */
export function etiquetaDeAlcance(alcance: Alcance, conteo: ConteoDeAlcances | null): string {
  const base = alcance === 'activos' ? 'Solo empleados activos' : 'Incluir empleados retirados';
  return conteo === null ? base : `${base} (${conteo[alcance].toLocaleString('es-CO')})`;
}

/**
 * CU-019 · el diálogo de descarga del perfil sociodemográfico (diseño 05).
 *
 * Al abrirse calcula cuántos empleados tiene cada alcance con los filtros que el
 * listado tenía en ese momento (paso 2: «el sistema propone el alcance»), y
 * **siempre propone «solo activos»**, aunque el listado esté mostrando retirados:
 * el criterio de aceptación 3 dice que el alcance por defecto los excluye y el
 * archivo lleva datos sensibles (Ley 1581), de modo que incluir a los retirados
 * es un acto explícito de quien descarga (DEC-142).
 *
 * El servidor sigue siendo quien decide: si el alcance queda vacío responde 409
 * (FE-01) y el mensaje se muestra aquí. El conteo evita ese viaje en el caso
 * corriente, pero no lo sustituye.
 */
@Component({
  selector: 'recuca-descargar-perfil',
  imports: [DialogoConfirmacion],
  templateUrl: './descargar-perfil.html',
})
export class DescargarPerfil implements OnDestroy {
  private readonly api = inject(Empleados);

  readonly abierto = input.required<boolean>();
  /** Los filtros vigentes del listado (paso 2). No incluye «incluir retirados». */
  readonly criterios = input.required<CriteriosDeExportacion>();

  readonly cerrado = output<void>();
  /** El nombre del archivo que el servidor entregó. */
  readonly descargado = output<string>();

  readonly alcance = signal<Alcance>('activos');
  readonly conteo = signal<ConteoDeAlcances | null>(null);
  readonly calculando = signal(false);
  readonly descargando = signal(false);
  readonly error = signal<string | null>(null);

  readonly enElAlcance = computed(() => cuantosEnElAlcance(this.conteo(), this.alcance()));
  readonly alcanceVacio = computed(() => this.enElAlcance() === 0);
  readonly puedeDescargar = computed(
    () => !this.calculando() && !this.descargando() && (this.enElAlcance() ?? 0) > 0,
  );

  readonly etiquetaActivos = computed(() => etiquetaDeAlcance('activos', this.conteo()));
  readonly etiquetaConRetirados = computed(() => etiquetaDeAlcance('conRetirados', this.conteo()));

  private peticion: Subscription | null = null;

  constructor() {
    effect(() => {
      if (this.abierto()) untracked(() => this.alAbrir());
    });
  }

  ngOnDestroy(): void {
    this.peticion?.unsubscribe();
  }

  elegir(evento: Event): void {
    const valor = (evento.target as HTMLSelectElement).value;
    this.alcance.set(valor === 'conRetirados' ? 'conRetirados' : 'activos');
    this.error.set(null);
  }

  cerrar(): void {
    this.peticion?.unsubscribe();
    this.cerrado.emit();
  }

  descargar(): void {
    if (!this.puedeDescargar()) return;
    this.descargando.set(true);
    this.error.set(null);

    this.peticion = this.api
      .descargarPerfil(this.criterios(), this.alcance() === 'conRetirados')
      .subscribe({
        next: ({ archivo, nombre }) => {
          guardarArchivo(archivo, nombre);
          this.descargando.set(false);
          this.descargado.emit(nombre);
          this.cerrado.emit();
        },
        error: (e: Error) => {
          this.error.set(e.message);
          this.descargando.set(false);
        },
      });
  }

  private alAbrir(): void {
    this.peticion?.unsubscribe();
    this.alcance.set('activos');
    this.conteo.set(null);
    this.error.set(null);
    this.calculando.set(true);

    this.peticion = this.api.contarAlcances(this.criterios()).subscribe({
      next: (c) => {
        this.conteo.set(c);
        this.calculando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.calculando.set(false);
      },
    });
  }
}
