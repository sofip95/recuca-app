import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { Empleados, FichaCompleta } from '../../../nucleo/empleados';
import { Ausentismo, ETIQUETAS_TIPO_NOVEDAD, Novedad } from '../../../nucleo/ausentismo';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

type Decision = 'aprobar' | 'rechazar';

/**
 * CU-041 · Aprobar o rechazar una solicitud de ausentismo radicada por el
 * empleado (CU-039). Espejo de `ResolverSolicitud` (M02) y
 * `ResolverSolicitudDeCarga` (M03): al aprobar, a diferencia de esos dos,
 * el administrador confirma o ajusta los días hábiles y totales (RF-AUS-02),
 * que el empleado no captura al radicar.
 */
@Component({
  selector: 'recuca-resolver-solicitud-de-ausentismo',
  imports: [DatePipe, RouterLink, DialogoConfirmacion],
  templateUrl: './resolver-solicitud-de-ausentismo.html',
  styleUrl: './resolver-solicitud-de-ausentismo.scss',
})
export class ResolverSolicitudDeAusentismo implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Ausentismo);
  private readonly empleados = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrada = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly solicitud = signal<Novedad | null>(null);
  readonly empleado = signal<FichaCompleta | null>(null);

  readonly dialogo = signal<Decision | null>(null);
  readonly diasHabiles = signal('');
  readonly diasTotales = signal('');
  readonly motivo = signal('');
  readonly camposInvalidos = signal(false);
  readonly enviando = signal(false);
  readonly aviso = signal<string | null>(null);
  readonly resuelta = signal<string | null>(null);

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.aviso.set(null);
      this.resuelta.set(null);
      this.cargar();
    });
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrada.set(false);
    this.errorCarga.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrada.set(true);
      return;
    }

    this.api.consultarSolicitud(id).subscribe({
      next: (s) => {
        this.solicitud.set(s);
        this.cargando.set(false);
        this.resolverEmpleado(s.empleadoId);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrada.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la solicitud.');
      },
    });
  }

  private resolverEmpleado(empleadoId: number): void {
    if (this.empleado()?.id === empleadoId) return;
    this.empleados.ficha(empleadoId).subscribe({
      next: (f) => this.empleado.set(f),
      error: () => undefined,
    });
  }

  abrir(decision: Decision): void {
    this.aviso.set(null);
    this.diasHabiles.set('');
    this.diasTotales.set('');
    this.motivo.set('');
    this.camposInvalidos.set(false);
    this.dialogo.set(decision);
  }

  cerrar(): void {
    if (!this.enviando()) this.dialogo.set(null);
  }

  confirmar(): void {
    const decision = this.dialogo();
    const id = this.id();
    if (!decision || id === null || this.enviando()) return;

    if (decision === 'rechazar') {
      const motivo = this.motivo().trim();
      if (!motivo) {
        this.camposInvalidos.set(true);
        return;
      }
      this.enviar(this.api.rechazarSolicitud(id, motivo), 'Solicitud rechazada. El motivo queda conservado.');
      return;
    }

    const dh = Number(this.diasHabiles());
    const dt = Number(this.diasTotales());
    if (!Number.isFinite(dh) || !Number.isFinite(dt) || dh < 0 || dt < 0) {
      this.camposInvalidos.set(true);
      return;
    }
    this.enviar(
      this.api.aprobarSolicitud(id, dh, dt),
      'Solicitud aprobada. El empleado fue notificado (CU-119).',
    );
  }

  private enviar(peticion: Observable<Novedad>, mensaje: string): void {
    this.enviando.set(true);
    peticion.subscribe({
      next: (s) => {
        this.enviando.set(false);
        this.dialogo.set(null);
        this.solicitud.set(s);
        this.resuelta.set(mensaje);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.dialogo.set(null);
        this.aviso.set(e instanceof Error ? e.message : 'No se pudo resolver la solicitud.');
        if (codigoDeError(e) === 'SOLICITUD_NO_PENDIENTE') this.cargar();
        subirAlPrincipio();
      },
    });
  }
}
