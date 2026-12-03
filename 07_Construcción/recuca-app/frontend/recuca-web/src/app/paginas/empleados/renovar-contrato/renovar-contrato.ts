import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CargoSeleccionable, Empleados } from '../../../nucleo/empleados';
import {
  Contrato,
  Contratos,
  ETIQUETAS_TIPO_CONTRATO,
  ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA,
  TIPOS_DE_CONTRATO,
  TipoContrato,
  UnidadPeriodoDePrueba,
  esIndefinido,
} from '../../../nucleo/contratos';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-032 · Renovar contrato. Se abre desde «Renovar» en la tarjeta
 * «Contratos» de la ficha, visible solo sobre el contrato vigente.
 *
 * **Sin `GET /contratos/{id}` propio**: el backend no expone esa ruta (no
 * hace falta para ningún otro caso de uso), así que el contrato a renovar se
 * localiza dentro de {@link Contratos#historial}, que la ficha ya necesita
 * para pintar la tarjeta. Un contrato con id inválido, o que ya no está en
 * ese historial, se trata como «no encontrado».
 */
@Component({
  selector: 'recuca-renovar-contrato',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './renovar-contrato.html',
  styleUrl: './renovar-contrato.scss',
})
export class RenovarContrato implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly empleadosApi = inject(Empleados);
  private readonly contratosApi = inject(Contratos);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly tipos = TIPOS_DE_CONTRATO;
  readonly etiquetaUnidadPeriodoDePrueba = ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA;

  readonly empleadoId = signal<number | null>(null);
  readonly contratoId = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly contratoAnterior = signal<Contrato | null>(null);
  readonly cargos = signal<CargoSeleccionable[]>([]);

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly resultado = signal<Contrato | null>(null);
  readonly archivo = signal<File | null>(null);

  readonly form = this.fb.nonNullable.group({
    tipo: ['' as TipoContrato | '', Validators.required],
    cargoId: [0, [Validators.required, Validators.min(1)]],
    fechaInicio: ['', Validators.required],
    fechaTerminacion: [''],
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

    this.contratosApi.historial(empleadoId).subscribe({
      next: (contratos) => {
        const anterior = contratos.find((c) => c.id === contratoId);
        if (!anterior || anterior.estado !== 'VIGENTE') {
          this.cargando.set(false);
          this.noEncontrado.set(true);
          return;
        }
        this.contratoAnterior.set(anterior);
        this.form.patchValue({ tipo: anterior.tipo, cargoId: anterior.cargoId });

        this.empleadosApi.cargos().subscribe({
          next: (c) => {
            this.cargos.set(c);
            this.cargando.set(false);
          },
          error: (e: unknown) => {
            this.cargando.set(false);
            this.errorCarga.set(e instanceof Error ? e.message : 'No se pudieron cargar los cargos.');
          },
        });
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar el contrato.');
      },
    });
  }

  esIndefinidoSeleccionado(): boolean {
    const tipo = this.form.controls.tipo.value;
    return !!tipo && esIndefinido(tipo as TipoContrato);
  }

  seleccionarArchivo(evento: Event): void {
    const archivo = (evento.target as HTMLInputElement).files?.[0] ?? null;
    this.archivo.set(archivo);
  }

  enviar(): void {
    if (this.enviando()) return;
    const contratoId = this.contratoId();
    this.errorEnvio.set(null);

    if (contratoId === null) return;
    if (this.form.invalid || !this.form.controls.tipo.value || !this.form.controls.cargoId.value) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Seleccione un tipo de contrato, un cargo y la fecha de inicio.');
      return;
    }

    const { tipo, cargoId, fechaInicio, fechaTerminacion, tienePeriodoDePrueba, duracionPeriodoDePrueba,
      unidadPeriodoDePrueba } = this.form.getRawValue();
    const indefinido = esIndefinido(tipo as TipoContrato);
    if (!indefinido && !fechaTerminacion) {
      this.errorEnvio.set('Este tipo de contrato exige fecha de terminación.');
      return;
    }
    if (tienePeriodoDePrueba && !duracionPeriodoDePrueba) {
      this.errorEnvio.set('Indique la duración del periodo de prueba, o desmarque el indicador.');
      return;
    }

    this.enviando.set(true);
    this.contratosApi
      .renovar(contratoId, tipo as TipoContrato, cargoId, fechaInicio, indefinido ? null : fechaTerminacion,
          tienePeriodoDePrueba ? duracionPeriodoDePrueba : null,
          tienePeriodoDePrueba ? unidadPeriodoDePrueba : null, this.archivo())
      .subscribe({
        next: (r) => {
          this.enviando.set(false);
          this.resultado.set(r);
          subirAlPrincipio();
        },
        error: (e: unknown) => {
          this.enviando.set(false);
          this.errorEnvio.set(this.mensajeDeError(e));
          subirAlPrincipio();
        },
      });
  }

  private mensajeDeError(e: unknown): string {
    if (codigoDeError(e) === 'SIN_CONTRATO_VIGENTE') this.cargar();
    return e instanceof Error ? e.message : 'No se pudo renovar el contrato.';
  }
}
