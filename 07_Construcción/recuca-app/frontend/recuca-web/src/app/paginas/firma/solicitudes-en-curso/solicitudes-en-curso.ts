import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ETIQUETAS_ESTADO_FIRMANTE,
  ETIQUETAS_ESTADO_SOLICITUD,
  ETIQUETAS_TIPO_DOCUMENTO_FIRMA,
  Firma,
  SolicitudDeFirma,
} from '../../../nucleo/firma';
import { creaEstadoDeCarga } from '../../../nucleo/estado-de-carga';

type Vista = 'EN_CURSO' | 'TODAS';

/**
 * Panel del administrador de M15, con dos vistas: «En curso»
 * (`PENDIENTE_DE_FIRMA`, la cola de lo que falta por resolver, vista por
 * omisión) y «Todas» (trazabilidad completa, sin importar el estado — lo que
 * antes solo se podía ver conociendo el id de memoria o entrando como el
 * firmante mismo). Es la puerta de entrada que faltaba: hasta ahora la única
 * forma de ver una solicitud era conocer de antemano su id (el que
 * `EnviarAFirma` muestra justo al enviarla).
 */
@Component({
  selector: 'recuca-solicitudes-en-curso',
  imports: [RouterLink, DatePipe],
  templateUrl: './solicitudes-en-curso.html',
  styleUrl: './solicitudes-en-curso.scss',
})
export class SolicitudesEnCurso implements OnInit {
  private readonly api = inject(Firma);

  readonly etiquetaTipo = ETIQUETAS_TIPO_DOCUMENTO_FIRMA;
  readonly etiquetaEstadoFirmante = ETIQUETAS_ESTADO_FIRMANTE;
  readonly etiquetaEstadoSolicitud = ETIQUETAS_ESTADO_SOLICITUD;

  readonly vista = signal<Vista>('EN_CURSO');
  private readonly estado = creaEstadoDeCarga();
  readonly cargando = this.estado.cargando;
  readonly error = this.estado.error;
  readonly solicitudes = signal<SolicitudDeFirma[]>([]);

  ngOnInit(): void {
    this.cargar();
  }

  cambiarVista(vista: Vista): void {
    if (vista === this.vista()) return;
    this.vista.set(vista);
    this.cargar();
  }

  cargar(): void {
    // El token descarta la respuesta de una petición vieja si para cuando
    // llega ya se cambió de pestaña (hallazgo de revisión) — sin esto,
    // volver rápido a «En curso» antes de que resuelva la petición de
    // «Todas» podía dejar solicitudes ya resueltas mostradas como pendientes.
    const token = this.estado.empezar();
    const peticion = this.vista() === 'TODAS' ? this.api.todas() : this.api.enCurso();
    peticion.subscribe({
      next: (s) => {
        if (!this.estado.vigente(token)) return;
        // Más reciente primero: el backend las devuelve ordenadas por id
        // ascendente (mismo orden que usa el sondeo programado).
        this.solicitudes.set([...s].reverse());
        this.estado.terminar(token);
      },
      error: (e: unknown) => this.estado.marcarError(token, e, 'No se pudieron cargar las solicitudes.'),
    });
  }

  firmantesQueFirmaron(s: SolicitudDeFirma): number {
    return s.firmantes.filter((f) => f.estado === 'FIRMADO').length;
  }
}
