import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ETIQUETAS_ESTADO_DE_FIRMA, MARCA_ESTADO_DE_FIRMA } from '../../../nucleo/firma';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import {
  Documentos,
  DocumentosDeEmpleadoAdmin,
  FilaDeDocumento,
  FilaDeTipoDocumento,
  TiposDeDocumentoAdmin,
  estaVencido,
} from '../../../nucleo/documental';

/**
 * CU-026 (retirar) y soporte de la ficha del administrador para CU-028
 * (versiones, enlace) y CU-029 (corregir vencimiento, enlace) — como acciones
 * de una tarjeta «Documentos», mismo patrón que `AccionesDeCuenta` (DEC-146).
 *
 * Sin `@PreAuthorize` que comprobar aquí: la ficha completa ya es solo de
 * administrador (`FichaEmpleado` la carga con `Empleados.ficha`, que exige
 * el rol), así que esta tarjeta no aparece nunca para un empleado.
 */
@Component({
  selector: 'recuca-documentos-del-empleado',
  imports: [DatePipe, RouterLink, DialogoConfirmacion],
  templateUrl: './documentos-del-empleado.html',
  styleUrl: './documentos-del-empleado.scss',
})
export class DocumentosDelEmpleado implements OnInit {
  private readonly api = inject(DocumentosDeEmpleadoAdmin);
  private readonly documentosApi = inject(Documentos);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);

  readonly empleadoId = input.required<number>();
  /** DEC-200 · marca y texto del estado de firma digital. */
  readonly etiquetaFirma = ETIQUETAS_ESTADO_DE_FIRMA;
  readonly marcaFirma = MARCA_ESTADO_DE_FIRMA;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly documentos = signal<FilaDeDocumento[]>([]);
  readonly tipos = signal<Map<number, FilaDeTipoDocumento>>(new Map());

  readonly retirando = signal<FilaDeDocumento | null>(null);
  readonly motivo = signal('');
  readonly motivoInvalido = signal(false);
  readonly enviando = signal(false);
  readonly avisoAccion = signal<string | null>(null);

  ngOnInit(): void {
    this.cargar();
    this.tiposApi.listar().subscribe({
      next: (t) => this.tipos.set(new Map(t.map((x) => [x.id, x]))),
      error: () => undefined,
    });
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.listar(this.empleadoId()).subscribe({
      next: (d) => {
        this.documentos.set(d);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudieron cargar los documentos.');
      },
    });
  }

  /** `null` es CU-021 FA-04: el documento es «Otro», sin tipo del catálogo. */
  nombreDeTipo(tipoDocumentoId: number | null): string {
    if (tipoDocumentoId === null) return 'Otro';
    return this.tipos().get(tipoDocumentoId)?.nombre ?? `Tipo #${tipoDocumentoId}`;
  }

  /** CU-030 paso 5, DEC-031 · «vencido» se calcula aquí, no lo envía el servidor. */
  readonly estaVencido = estaVencido;

  /** CU-026 FE-01 · advertencia de interfaz para un tipo obligatorio; el servidor no la comprueba. «Otro» nunca es obligatorio: no hay tipo de catálogo con esa regla. */
  esObligatorio(tipoDocumentoId: number | null): boolean {
    if (tipoDocumentoId === null) return false;
    return this.tipos().get(tipoDocumentoId)?.obligatoriedad === 'OBLIGATORIO';
  }

  abrirRetiro(documento: FilaDeDocumento): void {
    this.avisoAccion.set(null);
    this.motivo.set('');
    this.motivoInvalido.set(false);
    this.retirando.set(documento);
  }

  cerrarRetiro(): void {
    if (!this.enviando()) this.retirando.set(null);
  }

  escribirMotivo(evento: Event): void {
    this.motivo.set((evento.target as HTMLTextAreaElement).value);
    if (this.motivoInvalido() && this.motivo().trim()) this.motivoInvalido.set(false);
  }

  confirmarRetiro(): void {
    const documento = this.retirando();
    if (!documento || this.enviando()) return;
    const motivo = this.motivo().trim();
    if (!motivo) {
      this.motivoInvalido.set(true);
      return;
    }

    this.enviando.set(true);
    this.documentosApi.retirar(documento.id, motivo).subscribe({
      next: () => {
        this.enviando.set(false);
        this.retirando.set(null);
        this.avisoAccion.set(`«${this.nombreDeTipo(documento.tipoDocumentoId)}» se retiró de la vista activa.`);
        this.cargar();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.retirando.set(null);
        this.avisoAccion.set(e instanceof Error ? e.message : 'No se pudo retirar el documento.');
      },
    });
  }
}
