import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Empleados, ETIQUETAS_TIPO_DOCUMENTO, FichaCompleta } from '../../../nucleo/empleados';
import {
  Ausentismo,
  advertenciaDeFechas,
  COLOR_TIPO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
  Novedad,
  TIPOS_DE_INCAPACIDAD,
  TIPOS_DE_NOVEDAD,
  TipoDeNovedad,
} from '../../../nucleo/ausentismo';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-040 (registrar novedad) y CU-044 (registrar incapacidad) en una sola
 * pantalla: comparten todos los campos salvo `entidadExpedidora`, que solo
 * aplica a los tres tipos de incapacidad (RF-AUS-10) y aparece condicional al
 * tipo seleccionado. Se abre desde «Registrar novedad» en la tarjeta
 * «Novedades y tiempos» de la ficha, visible solo si el empleado está activo.
 *
 * FE-02/FE-03 (traslape): el backend responde 409 `NOVEDAD_TRASLAPADA` con
 * `confirmarTraslape=false`; se reintenta una vez con `confirmarTraslape=true`
 * tras que la persona confirme la advertencia, mismo patrón que CU-054
 * (marcación manual) y CU-019 en otros módulos.
 */
@Component({
  selector: 'recuca-registrar-novedad',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './registrar-novedad.html',
  styleUrl: './registrar-novedad.scss',
})
export class RegistrarNovedad implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly empleadosApi = inject(Empleados);
  private readonly api = inject(Ausentismo);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;
  readonly colorTipo = COLOR_TIPO_NOVEDAD;
  readonly tipos = TIPOS_DE_NOVEDAD;
  readonly tiposDeIncapacidad = TIPOS_DE_INCAPACIDAD;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly avisoTraslape = signal<string | null>(null);
  readonly resultado = signal<Novedad | null>(null);

  readonly form = this.fb.nonNullable.group({
    tipo: ['' as TipoDeNovedad | '', Validators.required],
    fechaInicio: ['', Validators.required],
    fechaFin: ['', Validators.required],
    diasHabiles: [0, [Validators.required, Validators.min(0)]],
    diasTotales: [0, [Validators.required, Validators.min(0)]],
    entidadExpedidora: [''],
    motivo: [''],
    remunerada: [true],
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
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
      },
    });
  }

  esIncapacidadSeleccionada(): boolean {
    const tipo = this.form.controls.tipo.value;
    return !!tipo && this.tiposDeIncapacidad.includes(tipo as TipoDeNovedad);
  }

  enviar(): void {
    if (this.enviando()) return;
    const id = this.id();
    this.errorEnvio.set(null);
    this.avisoTraslape.set(null);
    if (id === null) return;

    const esIncapacidad = this.esIncapacidadSeleccionada();
    if (esIncapacidad) this.form.controls.entidadExpedidora.setValidators(Validators.required);
    else this.form.controls.entidadExpedidora.clearValidators();
    this.form.controls.entidadExpedidora.updateValueAndValidity();

    if (this.form.invalid || !this.form.controls.tipo.value) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Complete los campos obligatorios antes de registrar la novedad.');
      return;
    }

    this.enviarConTraslape(id, esIncapacidad, false);
  }

  confirmarConTraslape(): void {
    const id = this.id();
    if (id === null) return;
    this.enviarConTraslape(id, this.esIncapacidadSeleccionada(), true);
  }

  private enviarConTraslape(id: number, esIncapacidad: boolean, confirmarTraslape: boolean): void {
    const v = this.form.getRawValue();
    const tipo = v.tipo as TipoDeNovedad;

    this.enviando.set(true);
    const peticion = esIncapacidad
      ? this.api.registrarIncapacidad(
          id,
          tipo,
          v.fechaInicio,
          v.fechaFin,
          v.entidadExpedidora,
          v.diasHabiles,
          v.diasTotales,
          v.remunerada,
          confirmarTraslape,
        )
      : this.api.registrarNovedad(
          id,
          tipo,
          v.fechaInicio,
          v.fechaFin,
          v.diasHabiles,
          v.diasTotales,
          v.motivo,
          v.remunerada,
          confirmarTraslape,
        );

    peticion.subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.resultado.set(r);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.avisoTraslape.set(advertenciaDeFechas(e));
        if (this.avisoTraslape()) return;
        this.errorEnvio.set(this.mensajeDeError(e));
        subirAlPrincipio();
      },
    });
  }

  private mensajeDeError(e: unknown): string {
    const codigo = codigoDeError(e);
    if (codigo === 'EMPLEADO_NO_ACTIVO') this.cargar();
    return e instanceof Error ? e.message : 'No se pudo registrar la novedad.';
  }
}
