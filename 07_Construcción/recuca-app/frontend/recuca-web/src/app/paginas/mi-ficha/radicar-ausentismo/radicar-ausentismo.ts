import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  Ausentismo,
  advertenciaDeFechas,
  COLOR_TIPO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
  Novedad,
  TIPOS_RADICABLES,
  TipoDeNovedad,
} from '../../../nucleo/ausentismo';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/** Un motivo hecho solo de espacios no es un motivo: `required` no lo detecta. */
function textoNoVacio(control: AbstractControl) {
  const v = control.value;
  return typeof v === 'string' && v.length > 0 && v.trim() === '' ? { required: true } : null;
}

/**
 * CU-039 · Radicar solicitud de ausentismo propia. Se abre desde «Mi ficha»
 * (mismo punto de entrada que CU-012/CU-024). Solo vacaciones y permiso son
 * radicables por el empleado (RF-AUS-06); las demás novedades las registra
 * el administrador (CU-040/CU-044). Sin `empleadoId`: sale de la sesión
 * (DEC-089). Nace `PENDIENTE`: CU-041 la resuelve.
 */
@Component({
  selector: 'recuca-radicar-ausentismo',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './radicar-ausentismo.html',
  styleUrl: './radicar-ausentismo.scss',
})
export class RadicarAusentismo {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(Ausentismo);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;
  readonly colorTipo = COLOR_TIPO_NOVEDAD;
  readonly tipos = TIPOS_RADICABLES;

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly resultado = signal<Novedad | null>(null);
  /** Ya hay otra en esas fechas, o son anteriores al ingreso: se envía solo si confirma (DEC-214). */
  readonly advertencia = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    tipo: ['' as TipoDeNovedad | '', Validators.required],
    fechaInicio: ['', Validators.required],
    fechaFin: ['', Validators.required],
    motivo: ['', [Validators.required, Validators.maxLength(500), textoNoVacio]],
  });

  enviar(confirmar = false): void {
    if (this.enviando()) return;
    this.errorEnvio.set(null);
    this.advertencia.set(null);

    if (this.form.invalid || !this.form.controls.tipo.value) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Seleccione un tipo, las fechas y describa el motivo.');
      return;
    }

    const { tipo, fechaInicio, fechaFin, motivo } = this.form.getRawValue();
    this.enviando.set(true);
    this.api.radicarSolicitud(tipo as TipoDeNovedad, fechaInicio, fechaFin, motivo.trim(), confirmar).subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.resultado.set(r);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.advertencia.set(advertenciaDeFechas(e));
        if (!this.advertencia()) {
          this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo enviar la solicitud.');
        }
        subirAlPrincipio();
      },
    });
  }
}
