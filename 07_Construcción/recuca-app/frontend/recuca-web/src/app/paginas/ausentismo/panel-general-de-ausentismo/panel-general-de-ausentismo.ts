import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Observable, catchError, forkJoin, map, of } from 'rxjs';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { Empleados } from '../../../nucleo/empleados';
import { guardarArchivo } from '../../../nucleo/descargas';
import {
  Ausentismo,
  advertenciaDeFechas,
  diasDelMes,
  emparejarMarcacionesDelDia,
  ETIQUETAS_TIPO_NOVEDAD,
  FilaConsolidado,
  formatearDuracion,
  formatearHora,
  MarcacionDelDia,
  mesActual,
  Novedad,
  NovedadDelMes,
  primerDiaDeSemana,
  ResumenDeIndicadores,
} from '../../../nucleo/ausentismo';
import { FichaRapidaDeEmpleado } from '../ficha-rapida-de-empleado/ficha-rapida-de-empleado';

function sumarMeses(mes: string, delta: number): string {
  const [anio, m] = mes.split('-').map(Number);
  const fecha = new Date(anio, m - 1 + delta, 1);
  return `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}`;
}

interface CeldaDelMes {
  fecha: string;
  dia: number;
  novedades: NovedadDelMes[];
}

interface Persona {
  nombre: string;
  documento: string;
}

type Decision = 'aprobar' | 'rechazar';

/**
 * Panel general de ausentismo (DEC-167) · un solo hub que reemplaza lo que
 * antes eran tres pantallas separadas (panel de indicadores, bandeja de
 * solicitudes y consolidado general): un calendario grande de todo el mes
 * con quién está ausente cada día, los indicadores del mismo mes, las
 * solicitudes pendientes de aprobar, el consolidado mensual, y —vía
 * `FichaRapidaDeEmpleado`— buscar a cualquier empleado y registrarle todo
 * sin salir de la pantalla. Pedido directo de Sofía tras la primera
 * revisión en navegador de M05: las tres pantallas por separado obligaban a
 * navegar entre ellas para lo que en el día a día es una sola tarea.
 */
@Component({
  selector: 'recuca-panel-general-de-ausentismo',
  imports: [DatePipe, DialogoConfirmacion, FichaRapidaDeEmpleado],
  templateUrl: './panel-general-de-ausentismo.html',
  styleUrl: './panel-general-de-ausentismo.scss',
})
export class PanelGeneralDeAusentismo implements OnInit {
  private readonly api = inject(Ausentismo);
  private readonly empleadosApi = inject(Empleados);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;
  readonly formatearHora = formatearHora;
  readonly formatearDuracion = formatearDuracion;

  readonly mes = signal(mesActual());
  readonly celdasVacias = computed(() => Array.from({ length: primerDiaDeSemana(this.mes()) }));

  readonly cargandoCalendario = signal(true);
  readonly errorCalendario = signal<string | null>(null);
  readonly novedadesDelMes = signal<NovedadDelMes[]>([]);
  readonly diaSeleccionado = signal<string | null>(null);

  readonly celdas = computed<CeldaDelMes[]>(() => {
    const mes = this.mes();
    const total = diasDelMes(mes);
    const novedades = this.novedadesDelMes();
    return Array.from({ length: total }, (_, i) => {
      const dia = i + 1;
      const fecha = `${mes}-${String(dia).padStart(2, '0')}`;
      return {
        fecha,
        dia,
        novedades: novedades.filter((n) => n.fechaInicio <= fecha && n.fechaFin >= fecha),
      };
    });
  });

  readonly novedadesDelDiaSeleccionado = computed(() => {
    const fecha = this.diaSeleccionado();
    if (!fecha) return [];
    return this.novedadesDelMes().filter((n) => n.fechaInicio <= fecha && n.fechaFin >= fecha);
  });

  readonly cargandoMarcaciones = signal(false);
  readonly errorMarcaciones = signal<string | null>(null);
  readonly marcacionesDelDiaSeleccionado = signal<MarcacionDelDia[]>([]);

  /** Quién registró su llegada/salida (M07) el día seleccionado, agrupado por empleado y emparejado. */
  readonly marcacionesPorEmpleado = computed(() => {
    const porEmpleado = new Map<number, { nombre: string; marcaciones: MarcacionDelDia[] }>();
    for (const m of this.marcacionesDelDiaSeleccionado()) {
      const entrada = porEmpleado.get(m.empleadoId) ?? { nombre: m.nombreEmpleado, marcaciones: [] };
      entrada.marcaciones.push(m);
      porEmpleado.set(m.empleadoId, entrada);
    }
    return [...porEmpleado.entries()].map(([empleadoId, v]) => ({
      empleadoId,
      nombre: v.nombre,
      pares: emparejarMarcacionesDelDia(v.marcaciones.map((m) => ({ ...m, fechaLocal: '' }))),
    }));
  });

  readonly cargandoIndicadores = signal(true);
  readonly errorIndicadores = signal<string | null>(null);
  readonly indicadores = signal<ResumenDeIndicadores | null>(null);

  readonly cargandoPendientes = signal(true);
  readonly errorPendientes = signal<string | null>(null);
  readonly pendientes = signal<Novedad[]>([]);
  private readonly personas = signal<Map<number, Persona>>(new Map());

  readonly dialogo = signal<{ solicitud: Novedad; decision: Decision } | null>(null);
  readonly diasHabiles = signal('');
  readonly diasTotales = signal('');
  readonly motivoRechazo = signal('');
  readonly camposInvalidos = signal(false);
  /** Ya hay otra ausencia aprobada en esas fechas: se aprueba solo si confirma (DEC-214). */
  readonly advertenciaResolucion = signal<string | null>(null);
  readonly enviandoResolucion = signal(false);
  readonly avisoResolucion = signal<string | null>(null);

  readonly cargandoConsolidado = signal(false);
  readonly errorConsolidado = signal<string | null>(null);
  readonly consolidado = signal<FilaConsolidado[]>([]);
  readonly mostrarConsolidado = signal(false);

  readonly exportandoCaracterizacion = signal(false);
  readonly errorCaracterizacion = signal<string | null>(null);

  ngOnInit(): void {
    this.cargarMes();
    this.cargarPendientes();
  }

  cambiarMes(delta: number): void {
    this.mes.set(sumarMeses(this.mes(), delta));
    this.diaSeleccionado.set(null);
    this.cargarMes();
  }

  private cargarMes(): void {
    this.cargarCalendario();
    this.cargarIndicadores();
    if (this.mostrarConsolidado()) this.cargarConsolidado();
  }

  private cargarCalendario(): void {
    this.cargandoCalendario.set(true);
    this.errorCalendario.set(null);
    this.api.calendarioGeneral(this.mes()).subscribe({
      next: (n) => {
        this.novedadesDelMes.set(n);
        this.cargandoCalendario.set(false);
      },
      error: (e: unknown) => {
        this.cargandoCalendario.set(false);
        this.errorCalendario.set(e instanceof Error ? e.message : 'No se pudo cargar el calendario.');
      },
    });
  }

  private cargarIndicadores(): void {
    const mes = this.mes();
    const desde = `${mes}-01`;
    const hasta = `${mes}-${String(diasDelMes(mes)).padStart(2, '0')}`;
    this.cargandoIndicadores.set(true);
    this.errorIndicadores.set(null);
    this.api.panelDeIndicadores(desde, hasta).subscribe({
      next: (r) => {
        this.indicadores.set(r);
        this.cargandoIndicadores.set(false);
      },
      error: (e: unknown) => {
        this.cargandoIndicadores.set(false);
        this.errorIndicadores.set(e instanceof Error ? e.message : 'No se pudieron cargar los indicadores.');
      },
    });
  }

  seleccionarDia(fecha: string): void {
    const yaSeleccionado = this.diaSeleccionado() === fecha;
    this.diaSeleccionado.set(yaSeleccionado ? null : fecha);
    this.marcacionesDelDiaSeleccionado.set([]);
    this.errorMarcaciones.set(null);
    if (!yaSeleccionado) this.cargarMarcacionesDelDia(fecha);
  }

  private cargarMarcacionesDelDia(fecha: string): void {
    this.cargandoMarcaciones.set(true);
    this.api.marcacionesDelDia(fecha).subscribe({
      next: (m) => {
        this.marcacionesDelDiaSeleccionado.set(m);
        this.cargandoMarcaciones.set(false);
      },
      error: (e: unknown) => {
        this.cargandoMarcaciones.set(false);
        this.errorMarcaciones.set(e instanceof Error ? e.message : 'No se pudieron cargar las marcaciones.');
      },
    });
  }

  // -- Solicitudes pendientes -------------------------------------------

  cargarPendientes(): void {
    this.cargandoPendientes.set(true);
    this.errorPendientes.set(null);
    this.api.pendientes().subscribe({
      next: (p) => {
        this.pendientes.set(p);
        this.cargandoPendientes.set(false);
        this.resolverPersonas(p);
      },
      error: (e: unknown) => {
        this.cargandoPendientes.set(false);
        this.errorPendientes.set(e instanceof Error ? e.message : 'No se pudieron cargar las solicitudes.');
      },
    });
  }

  private resolverPersonas(pendientes: Novedad[]): void {
    const ids = [...new Set(pendientes.map((p) => p.empleadoId))];
    if (!ids.length) return;
    forkJoin(
      ids.map((id) =>
        this.empleadosApi.ficha(id).pipe(
          map((f): [number, Persona] => [
            id,
            {
              nombre: `${f.ficha.identidad.apellidos}, ${f.ficha.identidad.nombres}`,
              documento: `${f.documento.tipo} ${f.documento.numero}`,
            },
          ]),
          catchError(() => of(null)),
        ),
      ),
    ).subscribe((pares) => {
      this.personas.set(new Map(pares.filter((p): p is [number, Persona] => p !== null)));
    });
  }

  persona(empleadoId: number): Persona | null {
    return this.personas().get(empleadoId) ?? null;
  }

  abrirResolucion(solicitud: Novedad, decision: Decision): void {
    this.avisoResolucion.set(null);
    this.diasHabiles.set('');
    this.diasTotales.set('');
    this.motivoRechazo.set('');
    this.advertenciaResolucion.set(null);
    this.camposInvalidos.set(false);
    this.dialogo.set({ solicitud, decision });
  }

  cerrarResolucion(): void {
    if (!this.enviandoResolucion()) this.dialogo.set(null);
  }

  confirmarResolucion(): void {
    const estado = this.dialogo();
    if (!estado || this.enviandoResolucion()) return;
    const { solicitud, decision } = estado;

    if (decision === 'rechazar') {
      const motivo = this.motivoRechazo().trim();
      if (!motivo) {
        this.camposInvalidos.set(true);
        return;
      }
      this.enviarResolucion(this.api.rechazarSolicitud(solicitud.id, motivo));
      return;
    }

    const dh = Number(this.diasHabiles());
    const dt = Number(this.diasTotales());
    if (!Number.isFinite(dh) || !Number.isFinite(dt) || dh < 0 || dt < 0) {
      this.camposInvalidos.set(true);
      return;
    }
    this.enviarResolucion(this.api.aprobarSolicitud(solicitud.id, dh, dt, this.advertenciaResolucion() !== null));
  }

  private enviarResolucion(peticion: Observable<Novedad>): void {
    this.enviandoResolucion.set(true);
    peticion.subscribe({
      next: () => {
        this.enviandoResolucion.set(false);
        this.dialogo.set(null);
        this.avisoResolucion.set('Solicitud resuelta.');
        this.cargarPendientes();
        this.cargarMes();
      },
      error: (e: unknown) => {
        this.enviandoResolucion.set(false);
        this.advertenciaResolucion.set(advertenciaDeFechas(e));
        if (this.advertenciaResolucion()) return;
        this.dialogo.set(null);
        this.avisoResolucion.set(e instanceof Error ? e.message : 'No se pudo resolver la solicitud.');
        this.cargarPendientes();
      },
    });
  }

  // -- Consolidado --------------------------------------------------------

  alternarConsolidado(): void {
    this.mostrarConsolidado.set(!this.mostrarConsolidado());
    if (this.mostrarConsolidado() && this.consolidado().length === 0) this.cargarConsolidado();
  }

  private cargarConsolidado(): void {
    this.cargandoConsolidado.set(true);
    this.errorConsolidado.set(null);
    this.api.consolidadoGeneral(this.mes()).subscribe({
      next: (f) => {
        this.consolidado.set(f);
        this.cargandoConsolidado.set(false);
      },
      error: (e: unknown) => {
        this.cargandoConsolidado.set(false);
        this.errorConsolidado.set(e instanceof Error ? e.message : 'No se pudo cargar el consolidado.');
      },
    });
  }

  // -- Caracterización de ausentismo (RGH-008) -----------------------------

  /** Exporta el año del mes que el calendario tiene abierto, no necesariamente el año en curso. */
  exportarCaracterizacion(): void {
    if (this.exportandoCaracterizacion()) return;
    const anio = Number(this.mes().split('-')[0]);
    this.exportandoCaracterizacion.set(true);
    this.errorCaracterizacion.set(null);
    this.api.descargarCaracterizacion(anio).subscribe({
      next: (d) => {
        this.exportandoCaracterizacion.set(false);
        guardarArchivo(d.archivo, d.nombre);
      },
      error: (e: unknown) => {
        this.exportandoCaracterizacion.set(false);
        this.errorCaracterizacion.set(
          e instanceof Error ? e.message : 'No se pudo generar la caracterización de ausentismo.',
        );
      },
    });
  }
}
