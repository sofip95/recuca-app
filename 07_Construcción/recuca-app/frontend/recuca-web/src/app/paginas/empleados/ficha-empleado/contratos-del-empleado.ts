import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ETIQUETAS_ESTADO_DE_FIRMA, MARCA_ESTADO_DE_FIRMA } from '../../../nucleo/firma';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { guardarArchivo } from '../../../nucleo/descargas';
import {
  Contrato,
  Contratos,
  ETIQUETAS_ESTADO_CONTRATO,
  ETIQUETAS_MOTIVO_TERMINACION,
  ETIQUETAS_TIPO_CONTRATO,
  ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA,
  MOTIVOS_DE_TERMINACION_SELECCIONABLES,
  MotivoTerminacion,
  contratoVencido,
} from '../../../nucleo/contratos';
import { hoyLocal } from '../../../compartido/fechas';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { PlantillaDisponible, PlantillasDeContrato } from '../../../nucleo/plantillas';

/**
 * CU-033 (historial) y CU-038 (terminar, inline) — como acciones de una
 * tarjeta «Contratos» de la ficha, mismo patrón que
 * `DocumentosDelEmpleado` (M03) y `AccionesDeCuenta` (DEC-146). CU-031
 * (registrar) y CU-032 (renovar) son pantallas propias, enlazadas desde
 * aquí: piden tipo, cargo y fechas, más campos de los que un diálogo de
 * confirmación cómodamente sostiene.
 */
@Component({
  selector: 'recuca-contratos-del-empleado',
  imports: [DatePipe, RouterLink, DialogoConfirmacion],
  templateUrl: './contratos-del-empleado.html',
  styleUrl: './contratos-del-empleado.scss',
})
export class ContratosDelEmpleado implements OnInit {
  private readonly api = inject(Contratos);
  private readonly plantillasApi = inject(PlantillasDeContrato);

  readonly empleadoId = input.required<number>();
  /** Solo el vínculo vigente (RN-13): los cerrados se consultan en CU-018. */
  readonly periodoLaboralId = input.required<number>();
  /** DEC-200 · marca y texto del estado de firma digital. */
  readonly etiquetaFirma = ETIQUETAS_ESTADO_DE_FIRMA;
  readonly marcaFirma = MARCA_ESTADO_DE_FIRMA;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly contratos = signal<Contrato[]>([]);

  /** Ni uno «VIGENTE» entre los suyos: ni tiene contratos, ni el que tenía sigue activo (RN-21). */
  readonly sinContratoVigente = computed(() => !this.contratos().some((c) => c.estado === 'VIGENTE'));

  readonly etiquetaTipo = ETIQUETAS_TIPO_CONTRATO;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_CONTRATO;
  readonly etiquetaMotivo = ETIQUETAS_MOTIVO_TERMINACION;
  readonly etiquetaUnidadPeriodoDePrueba = ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA;
  readonly motivosSeleccionables = MOTIVOS_DE_TERMINACION_SELECCIONABLES;
  readonly contratoVencido = contratoVencido;

  readonly terminando = signal<Contrato | null>(null);
  readonly fechaEfectiva = signal('');
  readonly motivo = signal<MotivoTerminacion | ''>('');
  readonly camposInvalidos = signal(false);
  readonly enviando = signal(false);
  readonly avisoAccion = signal<string | null>(null);
  readonly descargando = signal<number | null>(null);

  // CU-034 · generar el documento desde una plantilla (DEC-202).
  readonly generandoPara = signal<number | null>(null);
  readonly plantillasDisponibles = signal<PlantillaDisponible[] | null>(null);
  readonly plantillaElegida = signal<number | null>(null);
  readonly generando = signal(false);
  readonly errorDeGeneracion = signal<string | null>(null);
  readonly generadoRecien = signal<number | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.historial(this.empleadoId(), this.periodoLaboralId()).subscribe({
      next: (c) => {
        // Cronológico ascendente del servidor; se muestra el más reciente primero.
        this.contratos.set([...c].reverse());
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudieron cargar los contratos.');
      },
    });
  }

  /** CU-034 paso 2 · abre el panel y trae las plantillas activas del tipo del contrato. */
  abrirGeneracion(contrato: Contrato): void {
    this.generandoPara.set(contrato.id);
    this.plantillasDisponibles.set(null);
    this.plantillaElegida.set(null);
    this.errorDeGeneracion.set(null);
    this.generadoRecien.set(null);
    this.plantillasApi.disponiblesPara(contrato.id).subscribe({
      next: (p) => {
        this.plantillasDisponibles.set(p);
        if (p.length === 1) this.plantillaElegida.set(p[0].id);
      },
      error: (e: unknown) =>
        this.errorDeGeneracion.set(e instanceof Error ? e.message : 'No se pudieron cargar las plantillas.'),
    });
  }

  cerrarGeneracion(): void {
    this.generandoPara.set(null);
  }

  /** CU-034 pasos 3 a 7. FE-02 y FE-03 llegan con el mensaje del servidor, que dice qué falta o qué falló. */
  generar(contrato: Contrato): void {
    const plantillaId = this.plantillaElegida();
    if (this.generando() || plantillaId === null) return;
    this.generando.set(true);
    this.errorDeGeneracion.set(null);
    this.plantillasApi.generar(contrato.id, plantillaId).subscribe({
      next: () => {
        this.generando.set(false);
        this.generandoPara.set(null);
        this.generadoRecien.set(contrato.id);
        this.cargar();
      },
      error: (e: unknown) => {
        this.generando.set(false);
        this.errorDeGeneracion.set(e instanceof Error ? e.message : 'No se pudo generar el documento.');
      },
    });
  }

  /** V18 · la copia propia de Recuca del documento real del contrato. */
  descargar(contrato: Contrato): void {
    if (this.descargando() !== null) return;
    this.descargando.set(contrato.id);
    this.api.descargar(contrato.id).subscribe({
      next: ({ archivo, nombre }) => {
        this.descargando.set(null);
        this.avisoAccion.set(null);
        guardarArchivo(archivo, nombre);
      },
      error: (e: unknown) => {
        this.descargando.set(null);
        this.avisoAccion.set(e instanceof Error ? e.message : 'No se pudo descargar el documento.');
      },
    });
  }

  abrirTerminacion(contrato: Contrato): void {
    this.avisoAccion.set(null);
    this.fechaEfectiva.set('');
    this.motivo.set('');
    this.camposInvalidos.set(false);
    this.terminando.set(contrato);
  }

  /** DEC-215: hoy, o la fecha de inicio si el contrato aún no empieza. */
  fechaMaximaDeTerminacion(): string {
    const hoy = hoyLocal();
    const inicio = this.terminando()?.fechaInicio ?? '';
    return inicio > hoy ? inicio : hoy;
  }

  cerrarTerminacion(): void {
    if (!this.enviando()) this.terminando.set(null);
  }

  confirmarTerminacion(): void {
    const contrato = this.terminando();
    if (!contrato || this.enviando()) return;
    const fecha = this.fechaEfectiva();
    const motivo = this.motivo();
    if (!fecha || !motivo) {
      this.camposInvalidos.set(true);
      return;
    }

    this.enviando.set(true);
    this.api.terminar(contrato.id, fecha, motivo).subscribe({
      next: () => {
        this.enviando.set(false);
        this.terminando.set(null);
        this.avisoAccion.set(
            `El contrato de «${this.etiquetaTipo[contrato.tipo]}» quedó terminado.`);
        this.cargar();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.terminando.set(null);
        this.avisoAccion.set(this.mensajeDeError(e));
      },
    });
  }

  private mensajeDeError(e: unknown): string {
    if (codigoDeError(e) === 'SIN_CONTRATO_VIGENTE') this.cargar();
    return e instanceof Error ? e.message : 'No se pudo registrar la terminación.';
  }
}
