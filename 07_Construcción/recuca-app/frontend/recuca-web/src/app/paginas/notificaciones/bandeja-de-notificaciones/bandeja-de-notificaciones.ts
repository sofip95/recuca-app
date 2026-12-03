import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import {
  ETIQUETAS_TIPO_NOTIFICACION,
  EstadoDeNotificacion,
  Notificacion,
  Notificaciones,
  TipoDeNotificacion,
} from '../../../nucleo/notificaciones';

const TIPOS: readonly TipoDeNotificacion[] = [
  'DOCUMENTO_PROXIMO_A_VENCER',
  'CONTRATO_PROXIMO_A_VENCER',
  'SEGURIDAD_DE_CUENTA',
  'SOLICITUD_HABILITACION',
];

/**
 * CU-120 · Consultar bandeja de notificaciones. Abierta a ambos roles —cada
 * quien ve la suya, nunca la de otro (RN-09)—, se abre desde la entrada
 * «Notificaciones» del armazón.
 *
 * **Sin enlace al elemento de origen (paso 5).** El origen es polimórfico
 * (documento, contrato o cuenta, hoy; más tipos cuando M05/M09/M10 emitan) y
 * cada uno vive en una pantalla distinta con su propia ruta. Construir el
 * mapeo tipo→ruta para los tres casos de hoy sería trabajo que hay que
 * rehacer en cada módulo nuevo que empiece a notificar; se deja para cuando
 * el catálogo de orígenes esté más estable. Brecha conocida y deliberada,
 * no una omisión (mismo criterio que `RegistrarContrato` FA-02).
 */
@Component({
  selector: 'recuca-bandeja-de-notificaciones',
  imports: [DatePipe],
  templateUrl: './bandeja-de-notificaciones.html',
  styleUrl: './bandeja-de-notificaciones.scss',
})
export class BandejaDeNotificaciones implements OnInit {
  private readonly api = inject(Notificaciones);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOTIFICACION;
  readonly tipos = TIPOS;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly notificaciones = signal<Notificacion[]>([]);
  readonly seleccionadas = signal<ReadonlySet<number>>(new Set());

  readonly filtroTipo = signal<TipoDeNotificacion | ''>('');
  readonly filtroEstado = signal<EstadoDeNotificacion | ''>('');

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.bandeja(this.filtroTipo() || null, this.filtroEstado() || null).subscribe({
      next: (n) => {
        this.notificaciones.set(n);
        this.seleccionadas.set(new Set());
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudo cargar la bandeja.');
      },
    });
  }

  cambiarFiltroTipo(valor: string): void {
    this.filtroTipo.set(valor as TipoDeNotificacion | '');
    this.cargar();
  }

  cambiarFiltroEstado(valor: string): void {
    this.filtroEstado.set(valor as EstadoDeNotificacion | '');
    this.cargar();
  }

  /** CU-120 pasos 3 y 4 · abrir marca como leída, sin recargar toda la bandeja. */
  abrir(n: Notificacion): void {
    if (n.estado === 'LEIDA') return;
    this.api.abrir(n.id).subscribe({
      next: (actualizada) => {
        this.notificaciones.set(this.notificaciones().map((x) => (x.id === n.id ? actualizada : x)));
      },
      error: () => undefined,
    });
  }

  estaSeleccionada(id: number): boolean {
    return this.seleccionadas().has(id);
  }

  alternarSeleccion(id: number, marcada: boolean): void {
    const conjunto = new Set(this.seleccionadas());
    if (marcada) conjunto.add(id);
    else conjunto.delete(id);
    this.seleccionadas.set(conjunto);
  }

  /** CU-120 FA-02 · marcar varias como leídas sin abrirlas una a una. */
  marcarSeleccionadasComoLeidas(): void {
    const ids = [...this.seleccionadas()];
    if (!ids.length) return;
    this.api.marcarVariasComoLeidas(ids).subscribe({
      next: () => this.cargar(),
      error: () => undefined,
    });
  }

  get hayNoLeidasSeleccionables(): boolean {
    return this.notificaciones().some((n) => n.estado === 'NO_LEIDA');
  }
}
