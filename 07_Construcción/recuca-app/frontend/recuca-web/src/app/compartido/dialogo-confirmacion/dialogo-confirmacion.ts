import { ChangeDetectionStrategy, Component, ElementRef, effect, input, output, viewChild } from '@angular/core';

let contador = 0;

/** Lo que WAI-ARIA APG considera enfocable con Tab dentro de un diálogo. */
const SELECTOR_ENFOCABLE =
  'a[href], button:not([disabled]), textarea:not([disabled]), input:not([disabled]), ' +
  'select:not([disabled]), [tabindex]:not([tabindex="-1"])';

/**
 * Diálogo de confirmación reutilizable, no `confirm()` del navegador
 * (DEC-114). Primer uso: CU-017 paso 4, la advertencia de lo que se cancela al
 * retirar a un empleado. Pensado para lo que venga después con la misma forma:
 * desactivar un cargo, rechazar una solicitud…
 *
 * Es presentacional: no sabe qué está confirmando. El contenido —la lista de
 * lo que se va a perder, un simple «¿está seguro?»— lo pone quien lo usa, con
 * contenido proyectado (`<ng-content>`), porque varía de una llamada a otra y
 * un mensaje de texto único no habría bastado para CU-017 paso 4.
 */
@Component({
  selector: 'recuca-dialogo-confirmacion',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './dialogo-confirmacion.html',
  styleUrl: './dialogo-confirmacion.scss',
})
export class DialogoConfirmacion {
  readonly abierto = input.required<boolean>();
  readonly titulo = input.required<string>();
  readonly textoConfirmar = input('Confirmar');
  readonly textoCancelar = input('Cancelar');
  /** `peligro` para una acción destructiva o difícil de deshacer (color/fondo/peligro, DEC-106). */
  readonly variante = input<'normal' | 'peligro'>('normal');
  /** Mientras el envío está en curso: los botones se deshabilitan, no desaparecen. */
  readonly deshabilitado = input(false);
  /**
   * Deshabilita solo «Confirmar», sin bloquear «Cancelar»: para cuando todavía
   * no hay nada que confirmar (CU-019 calcula el alcance al abrirse) y quien
   * abrió el diálogo debe poder salir de él.
   */
  readonly confirmarDeshabilitado = input(false);

  readonly confirmado = output<void>();
  readonly cancelado = output<void>();

  readonly idTitulo = `dialogo-confirmacion-titulo-${contador++}`;

  private readonly superficie = viewChild<ElementRef<HTMLElement>>('superficie');

  constructor() {
    // Al abrirse, el foco se mueve al diálogo: quien navega con teclado no se
    // queda en un botón que ya no está visible detrás de la superposición.
    effect(() => {
      if (this.abierto()) {
        queueMicrotask(() => this.superficie()?.nativeElement.focus());
      }
    });
  }

  onFondo(evento: MouseEvent): void {
    evento.stopPropagation();
    this.onCancelar();
  }

  /**
   * Atrapa el foco dentro del diálogo (WAI-ARIA APG, patrón «Dialog (Modal)»):
   * Tab desde el último elemento enfocable vuelve al primero, Shift+Tab desde
   * el primero va al último. Sin esto, Tab saca el foco hacia la página de
   * detrás de la superposición —que `aria-modal="true"` promete inerte— y de
   * paso deja de escucharse Escape, que solo está atado a la superficie del
   * diálogo. Se resuelve la causa (el foco se escapa) y no el síntoma (atar
   * Escape también al documento): mientras el foco quede atrapado aquí,
   * Escape sigue llegando a este mismo manejador sin necesidad de un listener
   * aparte en el documento, con su propio alta y baja al abrir y cerrar.
   */
  onTeclado(evento: KeyboardEvent): void {
    if (evento.key === 'Escape') {
      this.onCancelar();
      return;
    }
    if (evento.key !== 'Tab') return;

    const focos = Array.from(
      this.superficie()?.nativeElement.querySelectorAll<HTMLElement>(SELECTOR_ENFOCABLE) ?? [],
    );
    if (focos.length === 0) return;

    const primero = focos[0];
    const ultimo = focos[focos.length - 1];
    const activo = document.activeElement;

    if (evento.shiftKey && activo === primero) {
      evento.preventDefault();
      ultimo.focus();
    } else if (!evento.shiftKey && activo === ultimo) {
      evento.preventDefault();
      primero.focus();
    }
  }

  onCancelar(): void {
    if (!this.deshabilitado()) this.cancelado.emit();
  }

  onConfirmar(): void {
    if (!this.deshabilitado() && !this.confirmarDeshabilitado()) this.confirmado.emit();
  }
}
