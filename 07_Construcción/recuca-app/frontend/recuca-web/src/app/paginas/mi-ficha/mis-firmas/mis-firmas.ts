import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import {
  ETIQUETAS_ESTADO_FIRMANTE,
  ETIQUETAS_ESTADO_SOLICITUD,
  ETIQUETAS_TIPO_DOCUMENTO_FIRMA,
  Firma,
  SolicitudDeFirma,
} from '../../../nucleo/firma';
import { creaEstadoDeCarga } from '../../../nucleo/estado-de-carga';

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

  private readonly estado = creaEstadoDeCarga();
  readonly cargando = this.estado.cargando;
  readonly error = this.estado.error;
  readonly solicitudes = signal<SolicitudDeFirma[]>([]);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    const token = this.estado.empezar();
    this.api.misFirmas().subscribe({
      next: (s) => {
        if (!this.estado.vigente(token)) return;
        // Más reciente primero, igual que las demás pantallas de firmas
        // (hallazgo de revisión: esta era la única que mostraba la más
        // antigua primero).
        this.solicitudes.set([...s].reverse());
        this.estado.terminar(token);
      },
      error: (e: unknown) => this.estado.marcarError(token, e, 'No se pudieron cargar las firmas.'),
    });
  }
}
