import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import {
  ETIQUETAS_ESTADO_SOLICITUD_DE_CARGA,
  FilaDeDocumento,
  FilaDeTipoDocumento,
  SolicitudDeCarga,
  SolicitudesDeCarga,
  TiposDeDocumentoAdmin,
  nombreDeTipoDeSolicitud,
} from '../../../nucleo/documental';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-023 · Cargar documento solicitado. Se abre desde «Atender» en «Mis
 * solicitudes de documentos» de `mi-ficha`, o directamente por la dirección
 * (a diferencia de CU-014/DEC-118, `GET /solicitudes-de-carga/{id}` sí admite
 * al propio titular: no hace falta filtrar `propias()` en el cliente).
 *
 * Sin selector de tipo ni de vencimiento: el tipo lo fija la solicitud y el
 * vencimiento no lo diligencia el empleado (RF-DOC-03) — solo el archivo.
 */
@Component({
  selector: 'recuca-atender-solicitud-de-carga',
  imports: [RouterLink],
  templateUrl: './atender-solicitud-de-carga.html',
  styleUrl: './atender-solicitud-de-carga.scss',
})
export class AtenderSolicitudDeCarga implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(SolicitudesDeCarga);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD_DE_CARGA;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrada = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly solicitud = signal<SolicitudDeCarga | null>(null);
  readonly tipos = signal<Map<number, FilaDeTipoDocumento>>(new Map());

  readonly archivo = signal<File | null>(null);
  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly resultado = signal<FilaDeDocumento | null>(null);

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.cargar();
    });
    this.tiposApi.seleccionables().subscribe({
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
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && (e.estado === 404 || e.estado === 403)) this.noEncontrada.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la solicitud.');
      },
    });
  }

  nombreDeTipo(s: SolicitudDeCarga): string {
    return nombreDeTipoDeSolicitud(s, (id) => this.tipos().get(id)?.nombre);
  }

  seleccionarArchivo(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    this.archivo.set(input.files?.[0] ?? null);
    this.errorEnvio.set(null);
  }

  enviar(): void {
    if (this.enviando()) return;
    const id = this.id();
    const archivo = this.archivo();
    this.errorEnvio.set(null);

    if (id === null) return;
    if (archivo === null) {
      this.errorEnvio.set('Adjunte un archivo.');
      return;
    }

    this.enviando.set(true);
    this.api.cargarDocumento(id, archivo).subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.resultado.set(r);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo cargar el documento.');
        subirAlPrincipio();
      },
    });
  }
}
