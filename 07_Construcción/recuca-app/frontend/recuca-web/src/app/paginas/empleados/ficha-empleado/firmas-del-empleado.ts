import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Cuentas } from '../../../nucleo/cuentas';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ETIQUETAS_ESTADO_SOLICITUD, ETIQUETAS_TIPO_DOCUMENTO_FIRMA, Firma, SolicitudDeFirma } from '../../../nucleo/firma';

/**
 * Trazabilidad de M15 en la ficha del administrador: qué le han enviado a
 * firmar a este empleado y en qué quedó, sin importar el estado — a
 * diferencia del panel «Solicitudes en curso», que deja de mostrar una
 * solicitud en cuanto se resuelve.
 *
 * M15 pide firmantes por `cuentaAccesoId`, no por `empleadoId` (nota de
 * `Cuentas.porEmpleado`), así que primero hay que resolver la cuenta. Un
 * empleado sin cuenta de acceso nunca pudo ser firmante: no es un error, es
 * un estado tan válido como "sin contratos" o "sin documentos".
 */
@Component({
  selector: 'recuca-firmas-del-empleado',
  imports: [DatePipe, RouterLink],
  templateUrl: './firmas-del-empleado.html',
  styleUrl: './firmas-del-empleado.scss',
})
export class FirmasDelEmpleado implements OnInit {
  private readonly cuentasApi = inject(Cuentas);
  private readonly firmaApi = inject(Firma);

  readonly empleadoId = input.required<number>();

  readonly etiquetaTipo = ETIQUETAS_TIPO_DOCUMENTO_FIRMA;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly sinCuenta = signal(false);
  readonly solicitudes = signal<SolicitudDeFirma[]>([]);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.sinCuenta.set(false);
    this.cuentasApi.porEmpleado(this.empleadoId()).subscribe({
      next: (c) => {
        this.firmaApi.porFirmante(c.cuentaId).subscribe({
          next: (s) => {
            // Más reciente primero, igual que el panel de solicitudes en curso.
            this.solicitudes.set([...s].reverse());
            this.cargando.set(false);
          },
          error: (e: unknown) => {
            this.cargando.set(false);
            this.error.set(e instanceof Error ? e.message : 'No se pudieron cargar las firmas.');
          },
        });
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.sinCuenta.set(true);
        else this.error.set(e instanceof Error ? e.message : 'No se pudieron cargar las firmas.');
      },
    });
  }
}
