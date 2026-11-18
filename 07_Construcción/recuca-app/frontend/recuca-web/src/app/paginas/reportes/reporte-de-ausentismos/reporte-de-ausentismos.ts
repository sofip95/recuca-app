import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Observable, of, switchMap } from 'rxjs';
import { guardarArchivo } from '../../../nucleo/descargas';
import {
  Ausentismo,
  ETIQUETAS_ESTADO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
  EstadoDeNovedad,
  TipoDeNovedad,
  mesActual,
} from '../../../nucleo/ausentismo';
import { CargoSeleccionable, Empleados } from '../../../nucleo/empleados';
import {
  DetalleDeNovedad,
  ORDEN_DE_TIPOS,
  ReporteDeAusentismos as Reporte,
  Reportes,
  areasDe,
  formatearDias,
  problemaDelRango,
  rangoDelMes,
} from '../../../nucleo/reportes';

const CLASE_DE_ESTADO: Record<EstadoDeNovedad, string> = {
  APROBADA: 'marca--exito',
  PENDIENTE: 'marca--advertencia',
  RECHAZADA: 'marca--error',
  CANCELADA_POR_RETIRO: 'marca--neutro',
};

/**
 * CU-117 · Reporte de ausentismos por periodo (M13, DEC-204).
 *
 * Abre con el mes actual. Los totales y la distribución por causa (FA-02)
 * suman solo las novedades aprobadas; la tabla muestra todas, con su estado.
 * FA-01 aísla las tres causas médicas. «Incluir periodos laborales
 * anteriores» (RN-13) trae también lo de vínculos cerrados, incluidos los
 * retirados. El detalle (paso 5) se abre en la misma pantalla, con el
 * código de enfermedad y los soportes para descargar.
 *
 * No exporta: CU-118-A no se construye; la exportación es la
 * caracterización RGH-008 del panel de ausentismo (DEC-196).
 */
@Component({
  selector: 'recuca-reporte-de-ausentismos',
  imports: [DatePipe, RouterLink],
  templateUrl: './reporte-de-ausentismos.html',
  styleUrl: '../reportes.scss',
})
export class ReporteDeAusentismos implements OnInit {
  private readonly api = inject(Reportes);
  private readonly ausentismoApi = inject(Ausentismo);
  private readonly empleadosApi = inject(Empleados);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_NOVEDAD;
  readonly claseDeEstado = CLASE_DE_ESTADO;
  readonly tipos = ORDEN_DE_TIPOS;
  readonly estados = Object.keys(ETIQUETAS_ESTADO_NOVEDAD) as EstadoDeNovedad[];
  readonly dias = formatearDias;

  readonly desde = signal(rangoDelMes(mesActual()).desde);
  readonly hasta = signal(rangoDelMes(mesActual()).hasta);
  readonly tipo = signal<TipoDeNovedad | ''>('');
  readonly estado = signal<EstadoDeNovedad | ''>('');
  readonly cargoId = signal<number | null>(null);
  readonly area = signal('');
  readonly cedula = signal('');
  readonly causaMedica = signal(false);
  readonly incluirPeriodosAnteriores = signal(false);

  readonly cargos = signal<CargoSeleccionable[]>([]);
  readonly areas = signal<string[]>([]);

  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);
  readonly reporte = signal<Reporte | null>(null);

  readonly cargandoDetalle = signal(false);
  readonly errorDetalle = signal<string | null>(null);
  readonly detalle = signal<DetalleDeNovedad | null>(null);
  readonly descargando = signal<number | null>(null);

  ngOnInit(): void {
    this.empleadosApi.cargos().subscribe({
      next: (c) => {
        this.cargos.set(c);
        this.areas.set(areasDe(c));
      },
      error: () => this.cargos.set([]),
    });
    this.generar();
  }

  numero(valor: string): number | null {
    const n = Number(valor);
    return valor && Number.isInteger(n) && n > 0 ? n : null;
  }

  generar(): void {
    const problema = problemaDelRango(this.desde(), this.hasta());
    if (problema) {
      // Sin esto quedaba debajo del error el reporte anterior, que ya no
      // corresponde a los filtros en pantalla (visto en la prueba en vivo).
      this.reporte.set(null);
      this.detalle.set(null);
      this.error.set(problema);
      return;
    }
    this.cargando.set(true);
    this.error.set(null);
    this.detalle.set(null);

    const cedula = this.cedula().trim();
    const empleadoId$: Observable<number | null> = cedula
      ? this.ausentismoApi.buscarPorCedula(cedula).pipe(switchMap((e) => of(e.id)))
      : of(null);

    empleadoId$
      .pipe(
        switchMap((empleadoId) =>
          this.api.ausentismos({
            desde: this.desde(),
            hasta: this.hasta(),
            tipo: this.tipo(),
            causaMedica: this.causaMedica(),
            estado: this.estado(),
            cargoId: this.cargoId(),
            area: this.area(),
            empleadoId,
            incluirPeriodosAnteriores: this.incluirPeriodosAnteriores(),
          }),
        ),
      )
      .subscribe({
        next: (r) => {
          this.reporte.set(r);
          this.cargando.set(false);
        },
        error: (e: unknown) => {
          this.cargando.set(false);
          this.reporte.set(null);
          // Una cédula que no existe llega como el 404 de CU-042 FE-01, con su propio mensaje.
          this.error.set(e instanceof Error ? e.message : 'No se pudo generar el reporte.');
        },
      });
  }

  limpiarFiltros(): void {
    this.tipo.set('');
    this.estado.set('');
    this.cargoId.set(null);
    this.area.set('');
    this.cedula.set('');
    this.causaMedica.set(false);
    this.incluirPeriodosAnteriores.set(false);
    this.generar();
  }

  verDetalle(novedadId: number): void {
    this.cargandoDetalle.set(true);
    this.errorDetalle.set(null);
    this.api.detalle(novedadId).subscribe({
      next: (d) => {
        this.detalle.set(d);
        this.cargandoDetalle.set(false);
        queueMicrotask(() => document.getElementById('detalle-de-novedad')?.scrollIntoView({ behavior: 'smooth' }));
      },
      error: (e: unknown) => {
        this.cargandoDetalle.set(false);
        this.errorDetalle.set(e instanceof Error ? e.message : 'No se pudo abrir el detalle.');
      },
    });
  }

  cerrarDetalle(): void {
    this.detalle.set(null);
  }

  descargarSoporte(novedadId: number, numero: number): void {
    this.descargando.set(numero);
    this.errorDetalle.set(null);
    this.ausentismoApi.descargarSoporte(novedadId, numero).subscribe({
      next: ({ archivo, nombre }) => {
        this.descargando.set(null);
        guardarArchivo(archivo, nombre);
      },
      error: (e: unknown) => {
        this.descargando.set(null);
        this.errorDetalle.set(e instanceof Error ? e.message : 'No se pudo descargar el soporte.');
      },
    });
  }
}
