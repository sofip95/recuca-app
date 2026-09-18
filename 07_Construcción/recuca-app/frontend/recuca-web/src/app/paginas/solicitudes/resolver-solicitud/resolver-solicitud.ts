import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import {
  Empleados,
  ETIQUETAS_CAMPO_EMPLEADO,
  ETIQUETAS_TIPO_DOCUMENTO,
  FichaCompleta,
} from '../../../nucleo/empleados';
import {
  ETIQUETAS_ESTADO_SOLICITUD,
  Solicitud,
  Solicitudes,
  codigoDeError,
} from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

type Decision = 'aprobar' | 'rechazar';

/**
 * CU-013 · Aprobar o rechazar una solicitud de actualización. Se abre desde la
 * bandeja, y también desde CU-011 (el resultado y su FE-01 enlazan aquí para
 * «consultarla en lugar de duplicarla»).
 *
 * Paso 1 · `GET /solicitudes/{id}` (solo administrador) + la ficha del
 * empleado para su nombre. Paso 2 · aprobar o rechazar, cada una con el
 * diálogo propio de DEC-114: aprobar habilita al empleado sobre esos campos y
 * no se deshace desde la interfaz; rechazar exige un motivo, que se escribe
 * dentro del mismo diálogo.
 *
 * Solo una solicitud `PENDIENTE_DE_APROBACION` muestra acciones. Una que llega
 * aquí en otro estado —vigente desde CU-011, atendida, rechazada, cancelada
 * por retiro— se muestra en modo consulta, con su estado.
 *
 * FE-01 · `SOLICITUD_NO_PENDIENTE` (incluye la cancelada por retiro mientras
 * esta pantalla estaba abierta): se recarga la solicitud para que la pantalla
 * muestre su estado real, con el mensaje del servidor.
 */
@Component({
  selector: 'recuca-resolver-solicitud',
  imports: [DatePipe, RouterLink, DialogoConfirmacion],
  templateUrl: './resolver-solicitud.html',
  styleUrl: './resolver-solicitud.scss',
})
export class ResolverSolicitud implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Solicitudes);
  private readonly empleados = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD;
  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrada = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly solicitud = signal<Solicitud | null>(null);
  readonly empleado = signal<FichaCompleta | null>(null);

  readonly dialogo = signal<Decision | null>(null);
  readonly motivo = signal('');
  readonly motivoInvalido = signal(false);
  readonly enviando = signal(false);
  /** Mensaje del servidor tras una resolución fallida o una carrera (FE-01). */
  readonly aviso = signal<string | null>(null);
  /** Mensaje de confirmación tras resolver. */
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

    this.api.consultar(id).subscribe({
      next: (s) => {
        this.solicitud.set(s);
        this.cargando.set(false);
        this.resolverEmpleado(s.empleadoId);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrada.set(true);
        else
          this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la solicitud.');
      },
    });
  }

  /** El nombre es un lujo: si la ficha falla, la solicitud se muestra con el id del empleado. */
  private resolverEmpleado(empleadoId: number): void {
    if (this.empleado()?.id === empleadoId) return;
    this.empleados.ficha(empleadoId).subscribe({
      next: (f) => this.empleado.set(f),
      error: () => undefined,
    });
  }

  abrir(decision: Decision): void {
    this.aviso.set(null);
    this.motivo.set('');
    this.motivoInvalido.set(false);
    this.dialogo.set(decision);
  }

  cerrar(): void {
    if (!this.enviando()) this.dialogo.set(null);
  }

  escribirMotivo(evento: Event): void {
    this.motivo.set((evento.target as HTMLTextAreaElement).value);
    if (this.motivoInvalido() && this.motivo().trim()) this.motivoInvalido.set(false);
  }

  confirmar(): void {
    const decision = this.dialogo();
    const id = this.id();
    if (!decision || id === null || this.enviando()) return;

    let peticion: Observable<Solicitud>;
    if (decision === 'rechazar') {
      const motivo = this.motivo().trim();
      if (!motivo) {
        this.motivoInvalido.set(true);
        return;
      }
      peticion = this.api.rechazar(id, motivo);
    } else {
      peticion = this.api.aprobar(id);
    }

    this.enviando.set(true);
    peticion.subscribe({
      next: (s) => {
        this.enviando.set(false);
        this.dialogo.set(null);
        this.solicitud.set(s);
        this.resuelta.set(
          s.estado === 'VIGENTE'
            ? 'Solicitud aprobada. El empleado ya puede actualizar esos campos.'
            : 'Solicitud rechazada. El motivo queda conservado y consultable.',
        );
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

  etiquetasDeCampos(codigos: readonly string[]): string[] {
    return codigos.map((c) => ETIQUETAS_CAMPO_EMPLEADO[c] ?? c);
  }
}
