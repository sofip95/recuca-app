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
import { codigoDeError } from '../../../nucleo/solicitudes';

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

  readonly empleadoId = input.required<number>();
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

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.historial(this.empleadoId()).subscribe({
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
