import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Empleados, FichaCompleta } from '../../../nucleo/empleados';
import {
  Ausentismo,
  Calendario,
  ETIQUETAS_ESTADO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
} from '../../../nucleo/ausentismo';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';

function mesActual(): string {
  const hoy = new Date();
  return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}`;
}

/**
 * CU-051/CU-052 · Calendario mensual del empleado: novedades y marcaciones
 * del mes. CU-054 (marcación manual) vive aquí, inline, en lugar de una
 * pantalla propia: es una sola acción puntual (fecha + dos horas), no un
 * formulario con suficientes campos para justificar una pantalla aparte
 * (mismo criterio que `AccionesDeCuenta`, DEC-146).
 */
@Component({
  selector: 'recuca-calendario-de-empleado',
  imports: [RouterLink],
  templateUrl: './calendario-de-empleado.html',
  styleUrl: './calendario-de-empleado.scss',
})
export class CalendarioDeEmpleado implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly empleadosApi = inject(Empleados);
  private readonly api = inject(Ausentismo);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_NOVEDAD;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly error = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
  readonly calendario = signal<Calendario | null>(null);
  readonly mes = signal(mesActual());

  readonly fecha = signal('');
  readonly horaEntrada = signal('');
  readonly horaSalida = signal('');
  readonly camposInvalidos = signal(false);
  readonly avisoSincronizada = signal(false);
  readonly enviandoMarcacion = signal(false);
  readonly errorMarcacion = signal<string | null>(null);
  readonly avisoMarcacion = signal<string | null>(null);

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
    this.error.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.empleadosApi.ficha(id).subscribe({
      next: (f) => {
        this.ficha.set(f);
        this.cargarCalendario();
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.error.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
      },
    });
  }

  private cargarCalendario(): void {
    const id = this.id();
    if (id === null) return;
    this.cargando.set(true);
    this.api.calendario(id, this.mes()).subscribe({
      next: (c) => {
        this.calendario.set(c);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudo cargar el calendario.');
      },
    });
  }

  cambiarMes(valor: string): void {
    this.mes.set(valor);
    this.cargarCalendario();
  }

  abrirMarcacion(): void {
    this.avisoMarcacion.set(null);
    this.errorMarcacion.set(null);
    this.fecha.set('');
    this.horaEntrada.set('');
    this.horaSalida.set('');
    this.camposInvalidos.set(false);
    this.avisoSincronizada.set(false);
  }

  registrarMarcacion(confirmarSincronizada = false): void {
    const id = this.id();
    if (id === null || this.enviandoMarcacion()) return;
    const fecha = this.fecha();
    const horaEntrada = this.horaEntrada();
    const horaSalida = this.horaSalida();
    if (!fecha || !horaEntrada || !horaSalida) {
      this.camposInvalidos.set(true);
      return;
    }

    this.enviandoMarcacion.set(true);
    this.avisoSincronizada.set(false);
    this.api.registrarMarcacionManual(id, fecha, horaEntrada, horaSalida, confirmarSincronizada).subscribe({
      next: () => {
        this.enviandoMarcacion.set(false);
        this.avisoMarcacion.set('Marcación manual registrada (CU-054).');
        this.cargarCalendario();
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
