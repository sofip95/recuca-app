import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CargoSeleccionable, Empleados, ETIQUETAS_TIPO_DOCUMENTO, FichaCompleta } from '../../../nucleo/empleados';
import {
  Contrato,
  Contratos,
  ETIQUETAS_MOTIVO_TERMINACION,
  ETIQUETAS_TIPO_CONTRATO,
  ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA,
  MOTIVOS_DE_TERMINACION_SELECCIONABLES,
  MotivoTerminacion,
  TIPOS_DE_CONTRATO,
  TipoContrato,
  UnidadPeriodoDePrueba,
  esIndefinido,
} from '../../../nucleo/contratos';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-031 · Registrar contrato laboral. Se abre desde «Registrar contrato» en
 * la tarjeta «Contratos» de la ficha, visible solo si el empleado está
 * activo (RN-11, CU-031 FE-03).
 *
 * **Sin selector de área**: RF-CON-05, el área la deriva el servidor del
 * cargo seleccionado y no es digitable, mismo criterio que CU-021 no pide un
 * campo «formato».
 *
 * **FA-02** · con «Es un contrato histórico» marcado, el formulario pide
 * además el motivo y la fecha efectiva de terminación (mismo catálogo que
 * CU-038) y el contrato nace ya terminado, para migrar datos de contratos
 * que existían antes de Recuca.
 */
@Component({
  selector: 'recuca-registrar-contrato',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './registrar-contrato.html',
  styleUrl: './registrar-contrato.scss',
})
export class RegistrarContrato implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly empleadosApi = inject(Empleados);
  private readonly contratosApi = inject(Contratos);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly tipos = TIPOS_DE_CONTRATO;
  readonly etiquetaMotivo = ETIQUETAS_MOTIVO_TERMINACION;
  readonly motivosSeleccionables = MOTIVOS_DE_TERMINACION_SELECCIONABLES;
  readonly etiquetaUnidadPeriodoDePrueba = ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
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
    esHistorico: [false],
    motivoTerminacion: ['' as MotivoTerminacion | ''],
    fechaTerminacionEfectiva: [''],
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.cargar();
    });
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.errorCarga.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.empleadosApi.ficha(id).subscribe({
      next: (f) => {
        this.ficha.set(f);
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
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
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

  /**
   * «Registrar otro contrato»: sin esto (hallazgo de revisión), el formulario
   * y el archivo adjunto de la vez anterior quedaban intactos por debajo del
   * resultado —en particular «Es un contrato histórico» con su motivo y fecha
   * efectiva, justo el campo que CU-031 FA-02 existe para usar en una carga
   * repetida de varios contratos— y se enviaban de nuevo sin que el
   * administrador los viera ni los tocara.
   */
  registrarOtro(): void {
    this.resultado.set(null);
    this.errorEnvio.set(null);
    this.archivo.set(null);
    this.form.reset({
      tipo: '',
      cargoId: 0,
      fechaInicio: '',
      fechaTerminacion: '',
      tienePeriodoDePrueba: false,
      duracionPeriodoDePrueba: 0,
      unidadPeriodoDePrueba: 'MESES',
      esHistorico: false,
      motivoTerminacion: '',
      fechaTerminacionEfectiva: '',
    });
  }

  enviar(): void {
    if (this.enviando()) return;
    const id = this.id();
    this.errorEnvio.set(null);

    if (id === null) return;
    if (this.form.invalid || !this.form.controls.tipo.value || !this.form.controls.cargoId.value) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Seleccione un tipo de contrato, un cargo y la fecha de inicio.');
      return;
    }

    const {
      tipo, cargoId, fechaInicio, fechaTerminacion, tienePeriodoDePrueba, duracionPeriodoDePrueba,
      unidadPeriodoDePrueba, esHistorico, motivoTerminacion, fechaTerminacionEfectiva,
    } = this.form.getRawValue();
    const indefinido = esIndefinido(tipo as TipoContrato);
    if (!indefinido && !fechaTerminacion) {
      this.errorEnvio.set('Este tipo de contrato exige fecha de terminación (CU-031 FE-04).');
      return;
    }
    if (tienePeriodoDePrueba && !duracionPeriodoDePrueba) {
      this.errorEnvio.set('Indique la duración del periodo de prueba, o desmarque el indicador.');
      return;
    }
    if (esHistorico && (!motivoTerminacion || !fechaTerminacionEfectiva)) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Un contrato histórico necesita el motivo y la fecha de terminación (CU-031 FA-02).');
      return;
    }

    this.enviando.set(true);
    this.contratosApi
      .registrar(id, tipo as TipoContrato, cargoId, fechaInicio, indefinido ? null : fechaTerminacion,
          tienePeriodoDePrueba ? duracionPeriodoDePrueba : null,
          tienePeriodoDePrueba ? unidadPeriodoDePrueba : null,
          esHistorico ? (motivoTerminacion as MotivoTerminacion) : null,
          esHistorico ? fechaTerminacionEfectiva : null, this.archivo())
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
    const codigo = codigoDeError(e);
    if (codigo === 'EMPLEADO_NO_ACTIVO') this.cargar();
    return e instanceof Error ? e.message : 'No se pudo registrar el contrato.';
  }
}
