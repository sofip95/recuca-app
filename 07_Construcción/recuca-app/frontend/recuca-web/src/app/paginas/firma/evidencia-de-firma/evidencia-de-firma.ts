import { DatePipe, SlicePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { guardarArchivo } from '../../../nucleo/descargas';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import {
  ETIQUETAS_ESTADO_FIRMANTE,
  ETIQUETAS_ESTADO_SOLICITUD,
  ETIQUETAS_TIPO_DOCUMENTO_FIRMA,
  Firma,
  SolicitudDeFirma,
} from '../../../nucleo/firma';

/**
 * CU-124 · evidencia de trazabilidad de una solicitud de firma, para el
 * administrador. Quién firmó, cuándo, y el estado de cada firmante.
 *
 * Sin acciones: la firma ocurre en la página de OpenSign, no aquí. Lo único
 * que esta pantalla hace es refrescar lo que el sondeo programado
 * (`ActualizarEstadoDeSolicitudesDeFirmaProgramada`, cada 5 minutos) ya trajo.
 */
@Component({
  selector: 'recuca-evidencia-de-firma',
  imports: [RouterLink, DatePipe, SlicePipe],
  templateUrl: './evidencia-de-firma.html',
  styleUrl: './evidencia-de-firma.scss',
})
export class EvidenciaDeFirma implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Firma);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipo = ETIQUETAS_TIPO_DOCUMENTO_FIRMA;
  readonly etiquetaEstadoSolicitud = ETIQUETAS_ESTADO_SOLICITUD;
  readonly etiquetaEstadoFirmante = ETIQUETAS_ESTADO_FIRMANTE;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrada = signal(false);
  readonly error = signal<string | null>(null);
  readonly solicitud = signal<SolicitudDeFirma | null>(null);

  readonly descargando = signal(false);
  readonly errorDescarga = signal<string | null>(null);

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.cargar();
    });
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrada.set(false);
    this.error.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrada.set(true);
      return;
    }

    this.api.porId(id).subscribe({
      next: (s) => {
        this.solicitud.set(s);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrada.set(true);
        else this.error.set(e instanceof Error ? e.message : 'No se pudo cargar la solicitud.');
      },
    });
  }

  /** Una copia propia de Recuca (V17 original, DEC-206 firmada), independiente de OpenSign. */
  descargar(copia: 'firmada' | 'original'): void {
    const id = this.id();
    if (id === null || this.descargando()) return;
    this.descargando.set(true);
    this.errorDescarga.set(null);
    this.api.descargar(id, copia).subscribe({
      next: ({ archivo, nombre }) => {
        this.descargando.set(false);
        guardarArchivo(archivo, nombre);
      },
      error: (e: unknown) => {
        this.descargando.set(false);
        this.errorDescarga.set(e instanceof Error ? e.message : 'No se pudo descargar el documento.');
      },
    });
  }
}
