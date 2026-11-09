import { Component, OnInit, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { FilaDeTipoDocumento, TiposDeDocumentoAdmin } from '../../../nucleo/documental';
import {
  ConflictoDeSolicitudDeCarga,
  SolicitudDeCarga,
  SolicitudesDeCarga,
  conflictoDeSolicitudDeCarga,
  nombreDeTipoDeSolicitud,
} from '../../../nucleo/documental';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/** Tipo del catálogo administrable, u «Otro»: nombre libre, sin tipo (CU-024 FA-04, V23). */
type ModoTipoDocumento = 'CATALOGO' | 'OTRO';

/**
 * CU-024 · Iniciar solicitud de carga de documento propio. Se abre desde
 * «Mi ficha» (mismo punto de entrada que CU-012). Diseñada desde 390 px,
 * como el resto del rol empleado (DEC-103).
 *
 * Nace `PENDIENTE_DE_APROBACION`: no habilita nada hasta que el
 * administrador la apruebe (CU-025, RN-02). Sin `empleadoId`: sale de la
 * sesión (DEC-089).
 *
 * **CU-024 FA-04 · «Otro».** Mismo criterio que `SolicitarDocumento`
 * (CU-022 FA-04): el empleado fija el nombre libre al pedir, porque quien
 * atiende (CU-023, él mismo) no diligencia clasificación (RF-DOC-03).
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

  readonly modo = signal<ModoTipoDocumento>('CATALOGO');

  readonly form = this.fb.nonNullable.group({
    tipoDocumentoId: [0],
    nombreDocumento: ['', Validators.maxLength(255)],
    motivo: ['', [Validators.required, Validators.maxLength(500), textoNoVacio]],
  });

  cambiarModo(modo: ModoTipoDocumento): void {
    if (modo === this.modo()) return;
    this.modo.set(modo);
    this.form.patchValue({ tipoDocumentoId: 0, nombreDocumento: '' });
  }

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

    const { tipoDocumentoId, nombreDocumento, motivo } = this.form.getRawValue();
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

    this.enviando.set(true);
    this.api
      .iniciarPropia(this.modo() === 'CATALOGO' ? tipoDocumentoId : null,
          this.modo() === 'OTRO' ? nombreDocumento.trim() : null, motivo.trim())
      .subscribe({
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

  nombreDeTipo(s: SolicitudDeCarga): string {
    return nombreDeTipoDeSolicitud(s, (id) => this.tipos().find((t) => t.id === id)?.nombre);
  }
}

/** Un motivo hecho solo de espacios no es un motivo: `required` no lo detecta. */
function textoNoVacio(control: AbstractControl) {
  const v = control.value;
  return typeof v === 'string' && v.length > 0 && v.trim() === '' ? { required: true } : null;
}
