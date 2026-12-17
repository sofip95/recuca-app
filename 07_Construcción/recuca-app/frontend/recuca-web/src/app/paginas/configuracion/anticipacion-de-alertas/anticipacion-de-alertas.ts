import { Component, OnInit, inject, signal } from '@angular/core';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ETIQUETAS_UNIDAD_HITO, Hito, Notificaciones, UnidadDeHito } from '../../../nucleo/notificaciones';
import { codigoDeError } from '../../../nucleo/solicitudes';

const UNIDADES: readonly UnidadDeHito[] = ['DIAS_CALENDARIO', 'MESES'];

/**
 * CU-121 · Configurar la anticipación de las alertas. Solo administrador.
 *
 * **Un único parámetro para todo el sistema** («Alcance de la
 * configuración» de CU-121): no hay un formulario por tipo de objeto. Lo que
 * se guarda aquí aplica por igual a documentos (CU-030) y contratos
 * (CU-037), y a exámenes médicos y actividades programadas cuando M10 y M09
 * existan.
 *
 * Fila editable en memoria, no `FormArray`: el conjunto es corto (tres por
 * defecto, RF-NOT-07) y cada fila es solo dos campos; la validación real la
 * hace el servidor (FE-01 sin ningún hito, FE-02 duplicado o negativo) — el
 * formulario solo evita enviar una fila evidentemente vacía.
 */
@Component({
  selector: 'recuca-anticipacion-de-alertas',
  templateUrl: './anticipacion-de-alertas.html',
  styleUrl: './anticipacion-de-alertas.scss',
})
export class AnticipacionDeAlertas implements OnInit {
  private readonly api = inject(Notificaciones);

  readonly etiquetaUnidad = ETIQUETAS_UNIDAD_HITO;
  readonly unidades = UNIDADES;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly hitos = signal<Hito[]>([]);

  readonly guardando = signal(false);
  readonly errorGuardado = signal<string | null>(null);
  readonly guardadoConExito = signal(false);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.guardadoConExito.set(false);
    this.api.leerConfiguracionDeAnticipacion().subscribe({
      next: (h) => {
        this.hitos.set(h.map((x) => ({ ...x })));
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudo cargar la configuración.');
      },
    });
  }

  agregarFila(): void {
    this.hitos.set([...this.hitos(), { cantidad: 1, unidad: 'DIAS_CALENDARIO' }]);
  }

  quitarFila(indice: number): void {
    this.hitos.set(this.hitos().filter((_, i) => i !== indice));
  }

  cambiarCantidad(indice: number, valor: string): void {
    const cantidad = Number(valor);
    this.hitos.set(this.hitos().map((h, i) => (i === indice ? { ...h, cantidad } : h)));
  }

  cambiarUnidad(indice: number, valor: string): void {
    const unidad = valor as UnidadDeHito;
    this.hitos.set(this.hitos().map((h, i) => (i === indice ? { ...h, unidad } : h)));
  }

  guardar(): void {
    this.guardando.set(true);
    this.errorGuardado.set(null);
    this.guardadoConExito.set(false);
    this.api.actualizarConfiguracionDeAnticipacion(this.hitos()).subscribe({
      next: (h) => {
        this.hitos.set(h.map((x) => ({ ...x })));
        this.guardando.set(false);
        this.guardadoConExito.set(true);
      },
      error: (e: unknown) => {
        this.guardando.set(false);
        this.errorGuardado.set(this.mensajeDeError(e));
      },
    });
  }

  /** CU-121 FA-01. */
  restablecerPorDefecto(): void {
    this.guardando.set(true);
    this.errorGuardado.set(null);
    this.guardadoConExito.set(false);
    this.api.restablecerConfiguracionPorDefecto().subscribe({
      next: (h) => {
        this.hitos.set(h.map((x) => ({ ...x })));
        this.guardando.set(false);
        this.guardadoConExito.set(true);
      },
      error: (e: unknown) => {
        this.guardando.set(false);
        this.errorGuardado.set(this.mensajeDeError(e));
      },
    });
  }

  private mensajeDeError(e: unknown): string {
    const codigo = codigoDeError(e);
    if (codigo === 'SIN_HITOS') return 'La configuración no puede quedar sin ningún aviso.';
    if (codigo === 'HITO_DUPLICADO') return 'Hay un aviso repetido: la misma cantidad y la misma unidad.';
    if (codigo === 'HITO_NO_POSITIVO') return 'La cantidad de cada aviso debe ser mayor que cero.';
    if (e instanceof ErrorDeApi) return e.message;
    return e instanceof Error ? e.message : 'No se pudo guardar la configuración.';
  }

  get sinFilas(): boolean {
    return this.hitos().length === 0;
  }
}
