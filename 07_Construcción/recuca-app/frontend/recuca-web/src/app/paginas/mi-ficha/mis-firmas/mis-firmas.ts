import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import {
  ETIQUETAS_ESTADO_FIRMANTE,
  ETIQUETAS_ESTADO_SOLICITUD,
  ETIQUETAS_TIPO_DOCUMENTO_FIRMA,
  Firma,
  SolicitudDeFirma,
} from '../../../nucleo/firma';

/**
 * CU-124 FA-03 · lo que a la cuenta de la sesión le corresponde firmar o ya
 * firmó. Sin id en la ruta (DEC-089): sale de la sesión.
 *
 * El backend no distingue en la respuesta cuál firmante es «yo» —el
 * frontend no conoce su propio `cuentaAccesoId` (ver nota de
 * `Cuentas.porEmpleado`)—, así que esta pantalla muestra la lista completa
 * de firmantes de cada solicitud, sin resaltar ninguna fila como propia.
 */
@Component({
  selector: 'recuca-mis-firmas',
  imports: [DatePipe],
  templateUrl: './mis-firmas.html',
  styleUrl: './mis-firmas.scss',
})
export class MisFirmas implements OnInit {
  private readonly api = inject(Firma);

  readonly etiquetaTipo = ETIQUETAS_TIPO_DOCUMENTO_FIRMA;
  readonly etiquetaEstadoSolicitud = ETIQUETAS_ESTADO_SOLICITUD;
  readonly etiquetaEstadoFirmante = ETIQUETAS_ESTADO_FIRMANTE;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly solicitudes = signal<SolicitudDeFirma[]>([]);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.misFirmas().subscribe({
      next: (s) => {
        this.solicitudes.set(s);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }
}
