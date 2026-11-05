import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  Documentos,
  FilaDeDocumento,
  FilaDeTipoDocumento,
  FilaDeVersionDetallada,
  TiposDeDocumentoAdmin,
} from '../../../nucleo/documental';
import { guardarArchivo } from '../../../nucleo/descargas';
import { ErrorDeApi } from '../../../nucleo/interceptores';

/**
 * CU-028 · Consultar versiones históricas de un documento. Se abre desde «Ver
 * versiones» en la tarjeta «Documentos» de la ficha — también para los
 * documentos retirados de la vista (FA-01, RN-19): sus versiones siguen
 * intactas y accesibles.
 */
@Component({
  selector: 'recuca-versiones-de-documento',
  imports: [DatePipe, RouterLink],
  templateUrl: './versiones-de-documento.html',
  styleUrl: './versiones-de-documento.scss',
})
export class VersionesDeDocumento implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Documentos);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly destroyRef = inject(DestroyRef);

  readonly empleadoId = signal<number | null>(null);
  readonly documentoId = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly documento = signal<FilaDeDocumento | null>(null);
  readonly versiones = signal<FilaDeVersionDetallada[]>([]);
  readonly tipos = signal<Map<number, FilaDeTipoDocumento>>(new Map());

  readonly descargandoNumero = signal<number | null>(null);
  readonly errorDescarga = signal<string | null>(null);

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const empleadoId = Number(parametros.get('id'));
      const documentoId = Number(parametros.get('documentoId'));
      this.empleadoId.set(Number.isInteger(empleadoId) && empleadoId > 0 ? empleadoId : null);
      this.documentoId.set(Number.isInteger(documentoId) && documentoId > 0 ? documentoId : null);
      this.cargar();
    });
    this.tiposApi.listar().subscribe({
      next: (t) => this.tipos.set(new Map(t.map((x) => [x.id, x]))),
      error: () => undefined,
    });
  }

  cargar(): void {
    const documentoId = this.documentoId();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.errorCarga.set(null);

    if (documentoId === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.api.consultar(documentoId).subscribe({
      next: (d) => {
        this.documento.set(d);
        this.api.versiones(documentoId).subscribe({
          next: (v) => {
            this.versiones.set(v);
            this.cargando.set(false);
          },
          error: (e: unknown) => {
            this.cargando.set(false);
            this.errorCarga.set(e instanceof Error ? e.message : 'No se pudieron cargar las versiones.');
          },
        });
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar el documento.');
      },
    });
  }

  /** `null` es CU-021 FA-04: el documento es «Otro», sin tipo del catálogo. */
  nombreDeTipo(tipoDocumentoId: number | null): string {
    if (tipoDocumentoId === null) return 'Otro';
    return this.tipos().get(tipoDocumentoId)?.nombre ?? `Tipo #${tipoDocumentoId}`;
  }

  descargar(numero: number): void {
    const documentoId = this.documentoId();
    if (documentoId === null || this.descargandoNumero() !== null) return;
    this.errorDescarga.set(null);
    this.descargandoNumero.set(numero);
    this.api.descargarVersion(documentoId, numero).subscribe({
      next: ({ archivo, nombre }) => {
        this.descargandoNumero.set(null);
        guardarArchivo(archivo, nombre);
      },
      error: (e: unknown) => {
        this.descargandoNumero.set(null);
        this.errorDescarga.set(e instanceof Error ? e.message : 'No se pudo descargar la versión.');
      },
    });
  }
}
