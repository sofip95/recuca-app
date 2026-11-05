import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Documentos, FilaDeDocumento, FilaDeTipoDocumento, TiposDeDocumentoAdmin } from '../../../nucleo/documental';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-029 · Corregir la fecha de vencimiento de un documento, sin recargar el
 * archivo. Se abre desde «Corregir vencimiento» en la tarjeta «Documentos» de
 * la ficha (solo documentos en la vista activa).
 *
 * No es un formulario de {@link ReactiveFormsModule} con validadores de
 * esquema: la única coherencia —indicador marcado exige fecha— la comprueba
 * el servidor (`VENCIMIENTO_INCOHERENTE`) y aquí solo se repite como
 * advertencia antes de enviar, igual que CU-021 FE-01.
 */
@Component({
  selector: 'recuca-corregir-vencimiento-documento',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './corregir-vencimiento-documento.html',
  styleUrl: './corregir-vencimiento-documento.scss',
})
export class CorregirVencimientoDocumento implements OnInit {
  private readonly fb = inject(FormBuilder);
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
  readonly tipos = signal<Map<number, FilaDeTipoDocumento>>(new Map());

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly resultado = signal<FilaDeDocumento | null>(null);

  readonly form = this.fb.nonNullable.group({
    tieneVencimiento: [false],
    fechaVencimiento: [''],
  });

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
        this.form.setValue({
          tieneVencimiento: d.tieneVencimiento,
          fechaVencimiento: d.fechaVencimiento ?? '',
        });
        this.cargando.set(false);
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

  enviar(): void {
    if (this.enviando()) return;
    const documentoId = this.documentoId();
    if (documentoId === null) return;
    this.errorEnvio.set(null);

    const { tieneVencimiento, fechaVencimiento } = this.form.getRawValue();
    if (tieneVencimiento && !fechaVencimiento) {
      this.errorEnvio.set('Indique la fecha de vencimiento, o desmarque el indicador.');
      return;
    }

    this.enviando.set(true);
    this.api.corregirVencimiento(documentoId, tieneVencimiento, tieneVencimiento ? fechaVencimiento : null).subscribe({
      next: (d) => {
        this.enviando.set(false);
        this.resultado.set(d);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.errorEnvio.set(this.mensajeDeError(e));
        subirAlPrincipio();
      },
    });
  }

  private mensajeDeError(e: unknown): string {
    if (codigoDeError(e) === 'DOCUMENTO_RETIRADO_DE_VISTA') this.cargar();
    return e instanceof Error ? e.message : 'No se pudo corregir el vencimiento.';
  }
}
