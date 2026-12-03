import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { Empleados, ETIQUETAS_TIPO_DOCUMENTO, FichaCompleta } from '../../../nucleo/empleados';
import { FilaDeTipoDocumento, TiposDeDocumentoAdmin } from '../../../nucleo/documental';
import {
  ConflictoDeSolicitudDeCarga,
  SolicitudDeCarga,
  SolicitudesDeCarga,
  conflictoDeSolicitudDeCarga,
} from '../../../nucleo/documental';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/** Tipo del catálogo administrable, u «Otro»: nombre libre, sin tipo (CU-022 FA-04, V23). */
type ModoTipoDocumento = 'CATALOGO' | 'OTRO';

/**
 * CU-022 · Solicitar actualización (carga) de un documento. Se abre desde
 * «Solicitar documento» en la ficha (CU-009), visible solo si el empleado
 * está activo (RN-11, CU-022 precondición).
 *
 * Sin diseño de Figma: sigue el patrón de `SolicitarActualizacion` (CU-011).
 *
 * **CU-022 FA-04 · «Otro».** Mismo criterio que `CargarDocumento` (CU-021
 * FA-04): un documento que no vale la pena meter al catálogo. Aquí el nombre
 * libre lo fija quien solicita (el administrador), porque quien atiende la
 * solicitud (CU-023) no diligencia clasificación (RF-DOC-03).
 */
@Component({
  selector: 'recuca-solicitar-documento',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './solicitar-documento.html',
  styleUrl: './solicitar-documento.scss',
})
export class SolicitarDocumento implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly empleadosApi = inject(Empleados);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly solicitudesApi = inject(SolicitudesDeCarga);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
  readonly tipos = signal<FilaDeTipoDocumento[]>([]);

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly conflicto = signal<ConflictoDeSolicitudDeCarga | null>(null);
  readonly resultado = signal<SolicitudDeCarga | null>(null);

  readonly modo = signal<ModoTipoDocumento>('CATALOGO');

  readonly form = this.fb.nonNullable.group({
    tipoDocumentoId: [0],
    nombreDocumento: ['', Validators.maxLength(255)],
    observacion: ['', [Validators.maxLength(500)]],
  });

  cambiarModo(modo: ModoTipoDocumento): void {
    if (modo === this.modo()) return;
    this.modo.set(modo);
    this.form.patchValue({ tipoDocumentoId: 0, nombreDocumento: '' });
  }

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.cargar();
    });
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.errorCarga.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.empleadosApi.ficha(id).subscribe({
      next: (f) => {
        this.ficha.set(f);
        this.tiposApi.listar().subscribe({
          next: (t) => {
            this.tipos.set(t.filter((x) => x.estado === 'ACTIVO'));
            this.cargando.set(false);
          },
          error: (e: unknown) => {
            this.cargando.set(false);
            this.errorCarga.set(e instanceof Error ? e.message : 'No se pudieron cargar los tipos de documento.');
          },
        });
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
      },
    });
  }

  enviar(): void {
    if (this.enviando()) return;
    const id = this.id();
    if (id === null) return;

    this.errorEnvio.set(null);
    this.conflicto.set(null);

    const { tipoDocumentoId, nombreDocumento, observacion } = this.form.getRawValue();
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Revise los datos del formulario.');
      return;
    }
    if (this.modo() === 'CATALOGO' && !tipoDocumentoId) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Seleccione un tipo de documento, o cambie a «Otro».');
      return;
    }
    if (this.modo() === 'OTRO' && !nombreDocumento.trim()) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Escriba un nombre para el documento.');
      return;
    }

    const obs = observacion.trim();
    this.enviando.set(true);
    this.solicitudesApi
      .generarParaEmpleado(id, this.modo() === 'CATALOGO' ? tipoDocumentoId : null,
          this.modo() === 'OTRO' ? nombreDocumento.trim() : null, obs === '' ? null : obs)
      .subscribe({
        next: (s) => {
          this.enviando.set(false);
          this.resultado.set(s);
          subirAlPrincipio();
        },
        error: (e: unknown) => {
          this.enviando.set(false);
          this.manejarError(e);
          subirAlPrincipio();
        },
      });
  }

  private manejarError(e: unknown): void {
    const conflicto = conflictoDeSolicitudDeCarga(e);
    if (conflicto) {
      this.conflicto.set(conflicto);
      return;
    }
    this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo crear la solicitud.');
  }

  nombreDeTipo(tipoDocumentoId: number): string {
    return this.tipos().find((t) => t.id === tipoDocumentoId)?.nombre ?? `Tipo #${tipoDocumentoId}`;
  }
}
