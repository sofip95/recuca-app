import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ETIQUETAS_TIPO_NOVEDAD, mesActual } from '../../../nucleo/ausentismo';
import { CargoSeleccionable, Empleados } from '../../../nucleo/empleados';
import {
  ReporteDeAsistencia as Reporte,
  Reportes,
  areasDe,
  problemaDelRango,
  rangoDelMes,
  tiposPresentes,
} from '../../../nucleo/reportes';

/**
 * CU-116 · Reporte de asistencia y novedades (M13, DEC-204).
 *
 * Por empleado activo: días con marcación (M07) y días cubiertos por
 * novedades aprobadas, con el desglose por tipo (una columna por cada tipo
 * que aparece en el periodo). FA-01 agrega los totales por cargo. Paso 4:
 * cada fila enlaza al calendario del empleado (CU-051), abierto en el mes
 * donde empieza el periodo.
 *
 * No hay columna de tardanza, días requeridos, cumplimiento, meta ni saldo
 * (RN-17, RN-18, criterio 2): la empresa no tiene jornada contra la que
 * medirlos. No exporta (CU-118-A no se construye).
 */
@Component({
  selector: 'recuca-reporte-de-asistencia',
  imports: [DatePipe, RouterLink],
  templateUrl: './reporte-de-asistencia.html',
  styleUrl: '../reportes.scss',
})
export class ReporteDeAsistencia implements OnInit {
  private readonly api = inject(Reportes);
  private readonly empleadosApi = inject(Empleados);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;

  readonly desde = signal(rangoDelMes(mesActual()).desde);
  readonly hasta = signal(rangoDelMes(mesActual()).hasta);
  readonly cargoId = signal<number | null>(null);
  readonly area = signal('');
  readonly totalesPorCargo = signal(false);

  readonly cargos = signal<CargoSeleccionable[]>([]);
  readonly areas = signal<string[]>([]);

  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);
  readonly reporte = signal<Reporte | null>(null);

  /** Las columnas del desglose: solo los tipos que aparecen en el periodo, en el orden del catálogo. */
  readonly columnas = computed(() => tiposPresentes(this.reporte()?.filas ?? []));

  /** El mes que abre el calendario del empleado: el del inicio del periodo del reporte. */
  readonly mesDelCalendario = computed(() => (this.reporte()?.desde ?? this.desde()).slice(0, 7));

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
      this.error.set(problema);
      return;
    }
    this.cargando.set(true);
    this.error.set(null);
    this.api.asistencia(this.desde(), this.hasta(), this.cargoId(), this.area()).subscribe({
      next: (r) => {
        this.reporte.set(r);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.reporte.set(null);
        this.error.set(e instanceof Error ? e.message : 'No se pudo generar el reporte.');
      },
    });
  }
}
