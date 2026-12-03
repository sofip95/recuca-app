import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  Contrato,
  Contratos,
  ETIQUETAS_TIPO_CONTRATO,
  ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA,
  UnidadPeriodoDePrueba,
} from '../../../nucleo/contratos';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * Ampliación de CU-031/CU-032 · Corregir la duración del periodo de prueba de
 * un contrato, o retirarlo. Se abre desde «Corregir periodo de prueba» en la
 * tarjeta «Contratos» de la ficha. Mismo patrón que
 * `CorregirVencimientoDocumento` (CU-029, M03): la única coherencia —
 * indicador marcado exige duración y unidad— la comprueba el servidor
 * (`PERIODO_DE_PRUEBA_INCOHERENTE`).
 */
@Component({
  selector: 'recuca-corregir-periodo-de-prueba',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './corregir-periodo-de-prueba.html',
  styleUrl: './corregir-periodo-de-prueba.scss',
})
export class CorregirPeriodoDePrueba implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Contratos);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly etiquetaUnidadPeriodoDePrueba = ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA;

  readonly empleadoId = signal<number | null>(null);
  readonly contratoId = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly contrato = signal<Contrato | null>(null);

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly resultado = signal<Contrato | null>(null);

  readonly form = this.fb.nonNullable.group({
    tienePeriodoDePrueba: [false],
    duracionPeriodoDePrueba: [0],
    unidadPeriodoDePrueba: ['MESES' as UnidadPeriodoDePrueba],
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const empleadoId = Number(parametros.get('id'));
      const contratoId = Number(parametros.get('contratoId'));
      this.empleadoId.set(Number.isInteger(empleadoId) && empleadoId > 0 ? empleadoId : null);
      this.contratoId.set(Number.isInteger(contratoId) && contratoId > 0 ? contratoId : null);
      this.cargar();
    });
  }

  cargar(): void {
    const empleadoId = this.empleadoId();
    const contratoId = this.contratoId();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.errorCarga.set(null);

    if (empleadoId === null || contratoId === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.api.historial(empleadoId).subscribe({
      next: (contratos) => {
        const c = contratos.find((x) => x.id === contratoId);
        if (!c) {
          this.cargando.set(false);
          this.noEncontrado.set(true);
          return;
        }
        this.contrato.set(c);
        this.form.setValue({
          tienePeriodoDePrueba: c.tienePeriodoDePrueba,
          duracionPeriodoDePrueba: c.duracionPeriodoDePrueba ?? 0,
          unidadPeriodoDePrueba: c.unidadPeriodoDePrueba ?? 'MESES',
        });
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar el contrato.');
      },
    });
  }

  enviar(): void {
    if (this.enviando()) return;
    const contratoId = this.contratoId();
    if (contratoId === null) return;
    this.errorEnvio.set(null);

    const { tienePeriodoDePrueba, duracionPeriodoDePrueba, unidadPeriodoDePrueba } = this.form.getRawValue();
    if (tienePeriodoDePrueba && !duracionPeriodoDePrueba) {
      this.errorEnvio.set('Indique la duración del periodo de prueba, o desmarque el indicador.');
      return;
    }

    this.enviando.set(true);
    this.api
      .corregirPeriodoDePrueba(contratoId, tienePeriodoDePrueba ? duracionPeriodoDePrueba : null,
          tienePeriodoDePrueba ? unidadPeriodoDePrueba : null)
      .subscribe({
        next: (c) => {
          this.enviando.set(false);
          this.resultado.set(c);
          subirAlPrincipio();
        },
        error: (e: unknown) => {
          this.enviando.set(false);
          this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo corregir el periodo de prueba.');
          subirAlPrincipio();
        },
      });
  }
}
