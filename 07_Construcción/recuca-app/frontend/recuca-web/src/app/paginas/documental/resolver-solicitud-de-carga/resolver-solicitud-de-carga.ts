import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { Empleados, ETIQUETAS_TIPO_DOCUMENTO, FichaCompleta } from '../../../nucleo/empleados';
import {
  ETIQUETAS_ESTADO_SOLICITUD_DE_CARGA,
  FilaDeTipoDocumento,
  SolicitudDeCarga,
  SolicitudesDeCarga,
  TiposDeDocumentoAdmin,
  nombreDeTipoDeSolicitud,
} from '../../../nucleo/documental';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

type Decision = 'aprobar' | 'rechazar';

/**
 * CU-025 · Aprobar o rechazar una solicitud de carga de documento. Se abre
 * desde la bandeja, y también desde CU-022 (el resultado y su FE-01 enlazan
 * aquí). Espejo de `ResolverSolicitud` (M02, CU-013).
 */
@Component({
  selector: 'recuca-resolver-solicitud-de-carga',
  imports: [DatePipe, RouterLink, DialogoConfirmacion],
  templateUrl: './resolver-solicitud-de-carga.html',
  styleUrl: './resolver-solicitud-de-carga.scss',
})
export class ResolverSolicitudDeCarga implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(SolicitudesDeCarga);
  private readonly empleados = inject(Empleados);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD_DE_CARGA;
  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrada = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly solicitud = signal<SolicitudDeCarga | null>(null);
  readonly empleado = signal<FichaCompleta | null>(null);
  readonly tipos = signal<Map<number, FilaDeTipoDocumento>>(new Map());

  readonly dialogo = signal<Decision | null>(null);
  readonly motivo = signal('');
  readonly motivoInvalido = signal(false);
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
    this.tiposApi.listar().subscribe({
      next: (t) => this.tipos.set(new Map(t.map((x) => [x.id, x]))),
      error: () => undefined,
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

  nombreDeTipo(s: SolicitudDeCarga): string {
    return nombreDeTipoDeSolicitud(s, (id) => this.tipos().get(id)?.nombre);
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

    let peticion: Observable<SolicitudDeCarga>;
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
            ? 'Solicitud aprobada. El empleado ya puede cargar el documento.'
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
}
