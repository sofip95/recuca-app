import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { debounceTime } from 'rxjs';
import {
  CargoSeleccionable,
  criteriosDeExportacion,
  Empleados,
  ETIQUETAS_MOTIVO_RETIRO,
  ETIQUETAS_TIPO_CONTRATO,
  FilaDeEmpleado,
  ResultadoDeBusqueda,
  TIPOS_DE_CONTRATO,
  ValorDeCatalogo,
} from '../../../nucleo/empleados';
import { DescargarPerfil } from './descargar-perfil';

/**
 * CU-016 · Buscar y filtrar empleados. Extiende a CU-018 (histórico de
 * retirados) sin cambiar de pantalla: es este mismo listado con la casilla
 * «Incluir retirados» activada.
 *
 * **Por defecto solo muestra activos** (RN-04). Incluir a los retirados es una
 * decisión explícita de quien consulta, nunca el estado inicial.
 *
 * Los filtros de RF-EMP-06 —cargo, área, turno y tipo de contrato— son
 * combinables entre sí y con la búsqueda por texto. La búsqueda se dispara
 * sola al cambiar cualquier filtro (con una pausa para no pedir por cada
 * tecla); no hay botón «Buscar».
 *
 * Esta es la primera pantalla con tabla. Las piezas visuales —`.panel`,
 * `.tabla`, `.marca`, `.paginacion`— viven en `_base.scss` para que las
 * diecisiete siguientes las hereden sin copiar nada.
 */
@Component({
  selector: 'recuca-listado-empleados',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, DescargarPerfil],
  templateUrl: './listado-empleados.html',
  styleUrl: './listado-empleados.scss',
})
export class ListadoEmpleados implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly filtros = this.fb.nonNullable.group({
    busqueda: '',
    area: '',
    cargoId: '',
    turnoId: '',
    tipoContrato: '',
    incluirRetirados: false,
  });

  /** Opciones de los desplegables, pobladas al abrir. */
  readonly areas = signal<string[]>([]);
  readonly cargos = signal<CargoSeleccionable[]>([]);
  readonly turnos = signal<ValorDeCatalogo[]>([]);
  readonly tiposDeContrato = TIPOS_DE_CONTRATO;
  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly etiquetaMotivo = ETIQUETAS_MOTIVO_RETIRO;

  readonly cargando = signal(false);

  /** CU-019 · el diálogo de descarga del perfil, y el aviso de que ya se entregó. */
  readonly descargaAbierta = signal(false);
  readonly archivoDescargado = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly resultado = signal<ResultadoDeBusqueda | null>(null);

  private readonly pagina = signal(0);

  /** El valor del formulario como señal, para que los `computed` reaccionen. */
  private readonly valorFiltros = toSignal(this.filtros.valueChanges, {
    initialValue: this.filtros.getRawValue(),
  });

  /** Los filtros vigentes, tal como los recibe CU-019 al abrir el diálogo (paso 2). */
  readonly criteriosDeDescarga = computed(() => criteriosDeExportacion(this.valorFiltros()));

  /** Habilita «Limpiar» solo cuando hay algo que limpiar. */
  readonly hayFiltros = computed(() => {
    const f = this.valorFiltros();
    return !!(
      f.busqueda ||
      f.area ||
      f.cargoId ||
      f.turnoId ||
      f.tipoContrato ||
      f.incluirRetirados
    );
  });

  /** «Mostrando 1–20 de 248», o `null` si no hay resultados. */
  readonly rango = computed(() => {
    const r = this.resultado();
    if (!r || r.total === 0) return null;
    const desde = r.pagina * r.tamano + 1;
    return { desde, hasta: desde + r.contenido.length - 1, total: r.total };
  });

  /** Ventana de hasta cinco números de página alrededor de la actual. */
  readonly paginasVisibles = computed<number[]>(() => {
    const r = this.resultado();
    if (!r || r.paginas <= 1) return [];
    const ventana = 5;
    const fin = Math.min(r.paginas, Math.max(ventana, r.pagina + 3));
    const ini = Math.max(0, fin - ventana);
    return Array.from({ length: fin - ini }, (_, i) => ini + i);
  });

  ngOnInit(): void {
    // Las opciones de los filtros. Si una lista falla, el filtro queda sin
    // opciones pero la pantalla funciona: el error que importa es el de la
    // búsqueda.
    this.api.areas().subscribe({ next: (a) => this.areas.set(a), error: () => undefined });
    this.api.cargos().subscribe({ next: (c) => this.cargos.set(c), error: () => undefined });
    this.api.turnos().subscribe({ next: (t) => this.turnos.set(t), error: () => undefined });

    // Cualquier cambio de filtro vuelve a la primera página y rebusca.
    this.filtros.valueChanges
      .pipe(debounceTime(250), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.pagina.set(0);
        this.buscar();
      });

    this.buscar();
  }

  irAPagina(numero: number): void {
    const r = this.resultado();
    if (!r || numero < 0 || numero >= r.paginas || numero === r.pagina) return;
    this.pagina.set(numero);
    this.buscar();
  }

  abrirDescarga(): void {
    this.archivoDescargado.set(null);
    this.descargaAbierta.set(true);
  }

  limpiar(): void {
    // El reset dispara `valueChanges`, que rebusca.
    this.filtros.reset({
      busqueda: '',
      area: '',
      cargoId: '',
      turnoId: '',
      tipoContrato: '',
      incluirRetirados: false,
    });
  }

  iniciales(fila: FilaDeEmpleado): string {
    return (fila.nombres.charAt(0) + fila.apellidos.charAt(0)).trim() || '·';
  }

  private buscar(): void {
    const f = this.filtros.getRawValue();
    this.cargando.set(true);
    this.error.set(null);

    this.api
      .buscar({
        ...criteriosDeExportacion(f),
        incluirRetirados: f.incluirRetirados,
        pagina: this.pagina(),
        tamano: Empleados.TAMANO_PAGINA,
      })
      .subscribe({
        next: (r) => {
          this.resultado.set(r);
          this.cargando.set(false);
        },
        error: (e: Error) => {
          this.error.set(e.message);
          this.cargando.set(false);
        },
      });
  }
}
