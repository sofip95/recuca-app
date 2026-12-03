import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import {
  ETIQUETAS_ESTADO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
  Novedad,
  Ausentismo,
  SaldoDeVacaciones,
} from '../../../nucleo/ausentismo';
import { codigoDeError } from '../../../nucleo/solicitudes';

/**
 * CU-045 (saldo), CU-049 (historial), CU-043 (adjuntar soporte, inline) —
 * como acciones de una tarjeta «Novedades y tiempos» de la ficha, mismo
 * patrón que `ContratosDelEmpleado` (M04) y `DocumentosDelEmpleado` (M03).
 * CU-040/CU-044 (registrar) y CU-051/052/054 (calendario) son pantallas
 * propias, enlazadas desde aquí.
 */
@Component({
  selector: 'recuca-ausentismo-del-empleado',
  imports: [DatePipe, RouterLink, DialogoConfirmacion],
  templateUrl: './ausentismo-del-empleado.html',
  styleUrl: './ausentismo-del-empleado.scss',
})
export class AusentismoDelEmpleado implements OnInit {
  private readonly api = inject(Ausentismo);

  readonly empleadoId = input.required<number>();
  /** Solo el vínculo vigente (RN-13): los cerrados se consultan en CU-018. */
  readonly periodoLaboralId = input.required<number>();

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly historial = signal<Novedad[]>([]);
  readonly saldo = signal<SaldoDeVacaciones | null>(null);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_NOVEDAD;

  readonly ajustandoSaldo = signal(false);
  readonly diasDisponibles = signal('');
  readonly observacion = signal('');
  readonly camposInvalidos = signal(false);
  readonly enviando = signal(false);
  readonly avisoAccion = signal<string | null>(null);

  readonly subiendoSoporte = signal<number | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.historial(this.empleadoId(), this.periodoLaboralId()).subscribe({
      next: (h) => {
        // El backend ya las trae de la más reciente a la más antigua (CU-049).
        this.historial.set(h);
        this.cargando.set(false);
        this.api.consultarSaldo(this.empleadoId()).subscribe({
          next: (s) => this.saldo.set(s),
          error: () => undefined,
        });
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudo cargar el historial de novedades.');
      },
    });
  }

  abrirAjusteSaldo(): void {
    this.avisoAccion.set(null);
    this.diasDisponibles.set(String(this.saldo()?.diasDisponibles ?? 0));
    this.observacion.set('');
    this.camposInvalidos.set(false);
    this.ajustandoSaldo.set(true);
  }

  cerrarAjusteSaldo(): void {
    if (!this.enviando()) this.ajustandoSaldo.set(false);
  }

  confirmarAjusteSaldo(): void {
    if (this.enviando()) return;
    const dias = Number(this.diasDisponibles());
    const observacion = this.observacion().trim();
    if (!Number.isFinite(dias) || !observacion) {
      this.camposInvalidos.set(true);
      return;
    }

    this.enviando.set(true);
    this.api.ajustarSaldo(this.empleadoId(), dias, observacion).subscribe({
      next: (s) => {
        this.enviando.set(false);
        this.ajustandoSaldo.set(false);
        this.saldo.set(s);
        this.avisoAccion.set('El saldo de vacaciones quedó actualizado.');
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.ajustandoSaldo.set(false);
        this.avisoAccion.set(e instanceof Error ? e.message : 'No se pudo ajustar el saldo.');
      },
    });
  }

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
        this.avisoAccion.set(this.mensajeDeErrorSoporte(e));
      },
    });
  }

  private mensajeDeErrorSoporte(e: unknown): string {
    const codigo = codigoDeError(e);
    if (codigo === 'FORMATO_NO_ADMITIDO') return 'Solo se admiten archivos PDF, JPG o PNG (CU-043).';
    return e instanceof Error ? e.message : 'No se pudo adjuntar el soporte.';
  }
}
