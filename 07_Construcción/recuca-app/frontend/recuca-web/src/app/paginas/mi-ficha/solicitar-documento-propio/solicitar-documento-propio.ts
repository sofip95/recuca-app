import { Component, OnInit, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { FilaDeTipoDocumento, TiposDeDocumentoAdmin } from '../../../nucleo/documental';
import {
  ConflictoDeSolicitudDeCarga,
  SolicitudDeCarga,
  SolicitudesDeCarga,
  conflictoDeSolicitudDeCarga,
} from '../../../nucleo/documental';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-024 · Iniciar solicitud de carga de documento propio. Se abre desde
 * «Mi ficha» (mismo punto de entrada que CU-012). Diseñada desde 390 px,
 * como el resto del rol empleado (DEC-103).
 *
 * Nace `PENDIENTE_DE_APROBACION`: no habilita nada hasta que el
 * administrador la apruebe (CU-025, RN-02). Sin `empleadoId`: sale de la
 * sesión (DEC-089).
 */
@Component({
  selector: 'recuca-solicitar-documento-propio',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './solicitar-documento-propio.html',
  styleUrl: './solicitar-documento-propio.scss',
})
export class SolicitarDocumentoPropio implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly api = inject(SolicitudesDeCarga);

  readonly cargando = signal(true);
  readonly errorCarga = signal<string | null>(null);
  readonly tipos = signal<FilaDeTipoDocumento[]>([]);

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly conflicto = signal<ConflictoDeSolicitudDeCarga | null>(null);
  readonly resultado = signal<SolicitudDeCarga | null>(null);

  readonly form = this.fb.nonNullable.group({
    tipoDocumentoId: [0, [Validators.required, Validators.min(1)]],
    motivo: ['', [Validators.required, Validators.maxLength(500), textoNoVacio]],
  });

  ngOnInit(): void {
    this.cargando.set(true);
    this.errorCarga.set(null);
    this.tiposApi.seleccionables().subscribe({
      next: (t) => {
        this.tipos.set(t.filter((x) => x.estado === 'ACTIVO'));
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.errorCarga.set(e instanceof Error ? e.message : 'No se pudieron cargar los tipos de documento.');
      },
    });
  }

  enviar(): void {
    if (this.enviando()) return;
    this.errorEnvio.set(null);
    this.conflicto.set(null);

    if (this.form.invalid || !this.form.controls.tipoDocumentoId.value) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Seleccione un tipo de documento y describa el motivo.');
      return;
    }

    const { tipoDocumentoId, motivo } = this.form.getRawValue();
    this.enviando.set(true);
    this.api.iniciarPropia(tipoDocumentoId, motivo.trim()).subscribe({
      next: (s) => {
        this.enviando.set(false);
        this.resultado.set(s);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        const conflicto = conflictoDeSolicitudDeCarga(e);
        if (conflicto) this.conflicto.set(conflicto);
        else this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo enviar la solicitud.');
        subirAlPrincipio();
      },
    });
  }

  nombreDeTipo(tipoDocumentoId: number): string {
    return this.tipos().find((t) => t.id === tipoDocumentoId)?.nombre ?? `Tipo #${tipoDocumentoId}`;
  }
}

/** Un motivo hecho solo de espacios no es un motivo: `required` no lo detecta. */
function textoNoVacio(control: AbstractControl) {
  const v = control.value;
  return typeof v === 'string' && v.length > 0 && v.trim() === '' ? { required: true } : null;
}
