import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Empleados, FichaCompleta } from '../../../nucleo/empleados';
import {
  Ausentismo,
  Calendario,
  COLOR_ASISTENCIA,
  COLOR_TIPO_NOVEDAD,
  diasDelMes,
  emparejarMarcacionesDelDia,
  ETIQUETAS_ESTADO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
  formatearDuracion,
  formatearHora,
  mesActual,
  Novedad,
  ParDeMarcacion,
  primerDiaDeSemana,
  TipoDeNovedad,
} from '../../../nucleo/ausentismo';

/** Los once tipos, para la leyenda de colores del calendario. */
const TODOS_LOS_TIPOS = Object.keys(COLOR_TIPO_NOVEDAD) as TipoDeNovedad[];
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';

interface CeldaCalendario {
  fecha: string;
  dia: number;
  color: string | null;
  pendiente: boolean;
  novedad: Novedad | null;
  tieneMarcacion: boolean;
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
  readonly colorTipo = COLOR_TIPO_NOVEDAD;
  readonly colorAsistencia = COLOR_ASISTENCIA;
  readonly tiposParaLeyenda = TODOS_LOS_TIPOS;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly error = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
  readonly calendario = signal<Calendario | null>(null);
  readonly mes = signal(mesActual());

  readonly diaSeleccionado = signal<string | null>(null);

  readonly celdasVacias = computed(() => Array.from({ length: primerDiaDeSemana(this.mes()) }));

  readonly celdas = computed<CeldaCalendario[]>(() => {
    const mes = this.mes();
    const cal = this.calendario();
    const total = diasDelMes(mes);
    return Array.from({ length: total }, (_, i) => {
      const dia = i + 1;
      const fecha = `${mes}-${String(dia).padStart(2, '0')}`;
      const tieneMarcacion = !!cal?.marcaciones.some((m) => m.fechaLocal === fecha);
      const novedad =
        cal?.novedades.find(
          (n) =>
            n.fechaInicio <= fecha &&
            n.fechaFin >= fecha &&
            n.estado !== 'RECHAZADA' &&
            n.estado !== 'CANCELADA_POR_RETIRO',
        ) ?? null;

      let color: string | null = null;
      if (tieneMarcacion) color = this.colorAsistencia;
      else if (novedad) color = this.colorTipo[novedad.tipo];

      return { fecha, dia, color, pendiente: novedad?.estado === 'PENDIENTE', novedad, tieneMarcacion };
    });
  });

  readonly celdaSeleccionada = computed(() => {
    const fecha = this.diaSeleccionado();
    return fecha ? (this.celdas().find((c) => c.fecha === fecha) ?? null) : null;
  });

  /** CU-059 · las marcaciones del día seleccionado, emparejadas entrada/salida. */
  readonly paresDelDiaSeleccionado = computed<ParDeMarcacion[]>(() => {
    const fecha = this.diaSeleccionado();
    const cal = this.calendario();
    if (!fecha || !cal) return [];
    return emparejarMarcacionesDelDia(cal.marcaciones.filter((m) => m.fechaLocal === fecha));
  });

  readonly formatearHora = formatearHora;
  readonly formatearDuracion = formatearDuracion;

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
      // CU-116 paso 4 (DEC-204): el reporte de asistencia abre el calendario
      // en el mes donde empieza su periodo, no en el mes actual.
      const mes = this.route.snapshot.queryParamMap.get('mes');
      if (mes && /^\d{4}-(0[1-9]|1[0-2])$/.test(mes)) this.mes.set(mes);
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
    this.diaSeleccionado.set(null);
    this.cargarCalendario();
  }

  seleccionarDia(fecha: string): void {
    this.diaSeleccionado.set(this.diaSeleccionado() === fecha ? null : fecha);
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
