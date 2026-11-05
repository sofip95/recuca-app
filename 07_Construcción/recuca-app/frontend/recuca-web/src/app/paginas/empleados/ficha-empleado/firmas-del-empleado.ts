import { DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Cuentas } from '../../../nucleo/cuentas';
import { creaEstadoDeCarga } from '../../../nucleo/estado-de-carga';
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
export class FirmasDelEmpleado {
  private readonly cuentasApi = inject(Cuentas);
  private readonly firmaApi = inject(Firma);

  readonly empleadoId = input.required<number>();

  readonly etiquetaTipo = ETIQUETAS_TIPO_DOCUMENTO_FIRMA;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD;

  private readonly estado = creaEstadoDeCarga();
  readonly cargando = this.estado.cargando;
  readonly error = this.estado.error;
  readonly sinCuenta = signal(false);
  readonly solicitudes = signal<SolicitudDeFirma[]>([]);

  constructor() {
    // Antes solo cargaba una vez en ngOnInit: si el router reutilizaba este
    // componente al navegar de una ficha de empleado a otra (mismo patrón que
    // ExplorarCarpeta, DEC-131), se quedaba mostrando las firmas del empleado
    // anterior (hallazgo de revisión).
    effect(() => {
      this.empleadoId();
      this.cargar();
    });
  }

  cargar(): void {
    const token = this.estado.empezar();
    this.sinCuenta.set(false);
    this.cuentasApi.porEmpleado(this.empleadoId()).subscribe({
      next: (c) => {
        if (!this.estado.vigente(token)) return;
        this.firmaApi.porFirmante(c.cuentaId).subscribe({
          next: (s) => {
            if (!this.estado.vigente(token)) return;
            // Más reciente primero, igual que el panel de solicitudes en curso.
            this.solicitudes.set([...s].reverse());
            this.estado.terminar(token);
          },
          error: (e: unknown) => this.estado.marcarError(token, e, 'No se pudieron cargar las firmas.'),
        });
      },
      error: (e: unknown) => {
        if (e instanceof ErrorDeApi && e.estado === 404) {
          if (!this.estado.vigente(token)) return;
          this.sinCuenta.set(true);
          this.estado.terminar(token);
        } else {
          this.estado.marcarError(token, e, 'No se pudieron cargar las firmas.');
        }
      },
    });
  }
}
