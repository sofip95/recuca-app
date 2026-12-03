import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import {
  Ausentismo,
  COLOR_TIPO_NOVEDAD,
  EmpleadoBuscado,
  ETIQUETAS_ESTADO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
  Novedad,
  SaldoDeVacaciones,
  TIPOS_DE_INCAPACIDAD,
  TIPOS_DE_NOVEDAD,
  TipoDeNovedad,
} from '../../../nucleo/ausentismo';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';

/**
 * CU-042 (buscar) + CU-040/044 (registrar) + CU-045 (saldo) + CU-049
 * (historial) + CU-054 (marcación manual), todo inline en una sola tarjeta
 * (DEC-167). Se abre desde el panel general de ausentismo: buscar una
 * cédula y, sin cambiar de pantalla, ver y registrarle todo a ese empleado
 * — el mismo criterio que pidió Sofía tras la primera revisión en
 * navegador. Reescribe en línea lo que `RegistrarNovedad` y
 * `CalendarioDeEmpleado` ya hacen como pantallas propias (esas se
 * conservan, alcanzables también desde la ficha del empleado).
 */
@Component({
  selector: 'recuca-ficha-rapida-de-empleado',
  imports: [DatePipe, RouterLink, ReactiveFormsModule, DialogoConfirmacion],
  templateUrl: './ficha-rapida-de-empleado.html',
  styleUrl: './ficha-rapida-de-empleado.scss',
})
export class FichaRapidaDeEmpleado {
  private readonly api = inject(Ausentismo);
  private readonly fb = inject(FormBuilder);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_NOVEDAD;
  readonly colorTipo = COLOR_TIPO_NOVEDAD;
  readonly tipos = TIPOS_DE_NOVEDAD;
  readonly tiposDeIncapacidad = TIPOS_DE_INCAPACIDAD;

  readonly formBusqueda = this.fb.nonNullable.group({ cedula: '' });
  readonly buscando = signal(false);
  readonly errorBusqueda = signal<string | null>(null);
  readonly empleado = signal<EmpleadoBuscado | null>(null);

  readonly cargandoDetalle = signal(false);
  readonly historial = signal<Novedad[]>([]);
  readonly saldo = signal<SaldoDeVacaciones | null>(null);
  readonly avisoAccion = signal<string | null>(null);
  readonly subiendoSoporte = signal<number | null>(null);

  // -- Ajustar saldo --------------------------------------------------
  readonly ajustandoSaldo = signal(false);
  readonly diasDisponibles = signal('');
  readonly observacionSaldo = signal('');
  readonly camposSaldoInvalidos = signal(false);
  readonly enviandoSaldo = signal(false);

  // -- Registrar novedad / incapacidad ---------------------------------
  readonly mostrarFormNovedad = signal(false);
  readonly enviandoNovedad = signal(false);
  readonly errorNovedad = signal<string | null>(null);
  readonly avisoTraslapeNovedad = signal(false);
  readonly formNovedad = this.fb.nonNullable.group({
    tipo: ['' as TipoDeNovedad | '', Validators.required],
    fechaInicio: ['', Validators.required],
    fechaFin: ['', Validators.required],
    diasHabiles: [0, [Validators.required, Validators.min(0)]],
    diasTotales: [0, [Validators.required, Validators.min(0)]],
    entidadExpedidora: [''],
    motivo: [''],
    remunerada: [true],
  });

  // -- Registrar marcación manual --------------------------------------
  readonly mostrarFormMarcacion = signal(false);
  readonly enviandoMarcacion = signal(false);
  readonly errorMarcacion = signal<string | null>(null);
  readonly avisoSincronizada = signal(false);
  readonly formMarcacion = this.fb.nonNullable.group({
    fecha: ['', Validators.required],
    horaEntrada: ['', Validators.required],
    horaSalida: ['', Validators.required],
  });

  buscar(): void {
    const cedula = this.formBusqueda.controls.cedula.value.trim();
    if (!cedula || this.buscando()) return;
    this.buscando.set(true);
    this.errorBusqueda.set(null);
    this.empleado.set(null);
    this.api.buscarPorCedula(cedula).subscribe({
      next: (r) => {
        this.buscando.set(false);
        this.empleado.set(r);
        this.cargarDetalle(r.id);
      },
      error: (e: unknown) => {
        this.buscando.set(false);
        this.errorBusqueda.set(
          e instanceof ErrorDeApi && e.estado === 404
            ? 'Ninguna cédula activa ni retirada coincide (CU-042 FE-01).'
            : e instanceof Error
              ? e.message
              : 'No se pudo realizar la búsqueda.',
        );
      },
    });
  }

  private cargarDetalle(empleadoId: number): void {
    this.cargandoDetalle.set(true);
    this.avisoAccion.set(null);
    this.mostrarFormNovedad.set(false);
    this.mostrarFormMarcacion.set(false);
    this.api.historial(empleadoId).subscribe({
      next: (h) => {
        // El backend ya las trae de la más reciente a la más antigua (CU-049).
        this.historial.set(h);
        this.cargandoDetalle.set(false);
      },
      error: () => this.cargandoDetalle.set(false),
    });
    this.api.consultarSaldo(empleadoId).subscribe({
      next: (s) => this.saldo.set(s),
      error: () => this.saldo.set(null),
    });
  }

  otraBusqueda(): void {
    this.empleado.set(null);
    this.formBusqueda.controls.cedula.setValue('');
  }

  // -- Saldo ------------------------------------------------------------

  abrirAjusteSaldo(): void {
    this.avisoAccion.set(null);
    this.diasDisponibles.set(String(this.saldo()?.diasDisponibles ?? 0));
    this.observacionSaldo.set('');
    this.camposSaldoInvalidos.set(false);
    this.ajustandoSaldo.set(true);
  }

  cerrarAjusteSaldo(): void {
    if (!this.enviandoSaldo()) this.ajustandoSaldo.set(false);
  }

  confirmarAjusteSaldo(): void {
    const empleado = this.empleado();
    if (!empleado || this.enviandoSaldo()) return;
    const dias = Number(this.diasDisponibles());
    const observacion = this.observacionSaldo().trim();
    if (!Number.isFinite(dias) || !observacion) {
      this.camposSaldoInvalidos.set(true);
      return;
    }
    this.enviandoSaldo.set(true);
    this.api.ajustarSaldo(empleado.id, dias, observacion).subscribe({
      next: (s) => {
        this.enviandoSaldo.set(false);
        this.ajustandoSaldo.set(false);
        this.saldo.set(s);
        this.avisoAccion.set('El saldo de vacaciones quedó actualizado.');
      },
      error: (e: unknown) => {
        this.enviandoSaldo.set(false);
        this.ajustandoSaldo.set(false);
        this.avisoAccion.set(e instanceof Error ? e.message : 'No se pudo ajustar el saldo.');
      },
    });
  }

  // -- Soporte ------------------------------------------------------------

  adjuntarSoporte(novedad: Novedad, evento: Event): void {
    const archivo = (evento.target as HTMLInputElement).files?.[0];
    (evento.target as HTMLInputElement).value = '';
    if (!archivo) return;
    const formato = archivo.name.split('.').pop()?.toUpperCase() ?? '';
    this.subiendoSoporte.set(novedad.id);
    this.api.adjuntarSoporte(novedad.id, formato, archivo).subscribe({
      next: () => {
        this.subiendoSoporte.set(null);
        this.avisoAccion.set('Soporte adjuntado a la novedad.');
      },
      error: (e: unknown) => {
        this.subiendoSoporte.set(null);
        const codigo = codigoDeError(e);
        this.avisoAccion.set(
          codigo === 'FORMATO_NO_ADMITIDO'
            ? 'Solo se admiten archivos PDF, JPG o PNG (CU-043).'
            : e instanceof Error
              ? e.message
              : 'No se pudo adjuntar el soporte.',
        );
      },
    });
  }

  // -- Registrar novedad / incapacidad -------------------------------

  abrirFormNovedad(): void {
    this.errorNovedad.set(null);
    this.avisoTraslapeNovedad.set(false);
    this.formNovedad.reset({
      tipo: '',
      fechaInicio: '',
      fechaFin: '',
      diasHabiles: 0,
      diasTotales: 0,
      entidadExpedidora: '',
      motivo: '',
      remunerada: true,
    });
    this.mostrarFormNovedad.set(true);
  }

  esIncapacidadSeleccionada(): boolean {
    const tipo = this.formNovedad.controls.tipo.value;
    return !!tipo && this.tiposDeIncapacidad.includes(tipo as TipoDeNovedad);
  }

  enviarNovedad(): void {
    const empleado = this.empleado();
    if (!empleado || this.enviandoNovedad()) return;
    this.errorNovedad.set(null);
    this.avisoTraslapeNovedad.set(false);

    const esIncapacidad = this.esIncapacidadSeleccionada();
    if (esIncapacidad) this.formNovedad.controls.entidadExpedidora.setValidators(Validators.required);
    else this.formNovedad.controls.entidadExpedidora.clearValidators();
    this.formNovedad.controls.entidadExpedidora.updateValueAndValidity();

    if (this.formNovedad.invalid || !this.formNovedad.controls.tipo.value) {
      this.formNovedad.markAllAsTouched();
      this.errorNovedad.set('Complete los campos obligatorios.');
      return;
    }
    this.registrarNovedad(empleado.id, esIncapacidad, false);
  }

  confirmarTraslapeNovedad(): void {
    const empleado = this.empleado();
    if (!empleado) return;
    this.registrarNovedad(empleado.id, this.esIncapacidadSeleccionada(), true);
  }

  private registrarNovedad(empleadoId: number, esIncapacidad: boolean, confirmarTraslape: boolean): void {
    const v = this.formNovedad.getRawValue();
    const tipo = v.tipo as TipoDeNovedad;
    this.enviandoNovedad.set(true);
    const peticion = esIncapacidad
      ? this.api.registrarIncapacidad(
          empleadoId,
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
          empleadoId,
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
      next: () => {
        this.enviandoNovedad.set(false);
        this.mostrarFormNovedad.set(false);
        this.avisoAccion.set('Novedad registrada.');
        this.cargarDetalle(empleadoId);
      },
      error: (e: unknown) => {
        this.enviandoNovedad.set(false);
        if (codigoDeError(e) === 'NOVEDAD_TRASLAPADA') {
          this.avisoTraslapeNovedad.set(true);
          return;
        }
        this.errorNovedad.set(e instanceof Error ? e.message : 'No se pudo registrar la novedad.');
      },
    });
  }

  // -- Registrar marcación manual ---------------------------------------

  abrirFormMarcacion(): void {
    this.errorMarcacion.set(null);
    this.avisoSincronizada.set(false);
    this.formMarcacion.reset({ fecha: '', horaEntrada: '', horaSalida: '' });
    this.mostrarFormMarcacion.set(true);
  }

  enviarMarcacion(confirmarSincronizada = false): void {
    const empleado = this.empleado();
    if (!empleado || this.enviandoMarcacion()) return;
    if (!confirmarSincronizada && this.formMarcacion.invalid) {
      this.formMarcacion.markAllAsTouched();
      this.errorMarcacion.set('Complete la fecha y las dos horas.');
      return;
    }
    const { fecha, horaEntrada, horaSalida } = this.formMarcacion.getRawValue();
    this.enviandoMarcacion.set(true);
    this.avisoSincronizada.set(false);
    this.api.registrarMarcacionManual(empleado.id, fecha, horaEntrada, horaSalida, confirmarSincronizada).subscribe({
      next: () => {
        this.enviandoMarcacion.set(false);
        this.mostrarFormMarcacion.set(false);
        this.avisoAccion.set('Marcación manual registrada.');
      },
      error: (e: unknown) => {
        this.enviandoMarcacion.set(false);
        const codigo = codigoDeError(e);
        if (codigo === 'MARCACION_DE_DISPOSITIVO_EXISTENTE' && !confirmarSincronizada) {
          this.avisoSincronizada.set(true);
          return;
        }
        this.errorMarcacion.set(e instanceof Error ? e.message : 'No se pudo registrar la marcación.');
      },
    });
  }
}
