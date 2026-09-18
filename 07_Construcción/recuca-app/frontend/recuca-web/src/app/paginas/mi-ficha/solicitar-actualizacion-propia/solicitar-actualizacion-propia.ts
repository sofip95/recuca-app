import { Component, OnInit, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { SelectorDeCampos } from '../../../compartido/selector-de-campos/selector-de-campos';
import { ETIQUETAS_CAMPO_EMPLEADO } from '../../../nucleo/empleados';
import {
  CampoHabilitable,
  ConflictoDeSolicitud,
  ETIQUETAS_ESTADO_SOLICITUD,
  Solicitud,
  Solicitudes,
  codigoDeError,
  conflictoDeSolicitud,
} from '../../../nucleo/solicitudes';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-012 · Iniciar solicitud de actualización de datos propios. Se abre desde
 * «Solicitar actualización» en «Mi ficha» (CU-010 paso 3). Diseñada desde
 * 390 px, como el resto del rol empleado (DEC-103).
 *
 * Paso 2 · los mismos campos que CU-011, con el mismo selector (DEC-119).
 * Paso 3 · campos + motivo (obligatorio: el paso dice «describe el motivo») +
 * confirmar. Paso 4 · nace `PENDIENTE_DE_APROBACION`: la pantalla lo dice sin
 * rodeos, porque la postcondición es que el empleado **aún no puede editar
 * nada** (RN-02) y una confirmación ambigua haría pensar lo contrario.
 *
 * Sin `empleadoId`: sale de la sesión (DEC-089). FE-01 · solicitud en curso
 * sobre alguno de los campos (DEC-098): se resaltan y se remite a «Mis
 * solicitudes», donde está la existente — el empleado no tiene ruta para
 * consultar una por id (DEC-118).
 */
@Component({
  selector: 'recuca-solicitar-actualizacion-propia',
  imports: [ReactiveFormsModule, RouterLink, SelectorDeCampos],
  templateUrl: './solicitar-actualizacion-propia.html',
  styleUrl: './solicitar-actualizacion-propia.scss',
})
export class SolicitarActualizacionPropia implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(Solicitudes);

  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD;

  readonly cargando = signal(true);
  readonly errorCarga = signal<string | null>(null);
  readonly catalogo = signal<CampoHabilitable[]>([]);

  readonly seleccion = signal<readonly string[]>([]);
  readonly sinCampos = signal(false);
  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly conflicto = signal<ConflictoDeSolicitud | null>(null);
  readonly resultado = signal<Solicitud | null>(null);
  private readonly revision = signal(false);

  readonly form = this.fb.nonNullable.group({
    motivo: ['', [Validators.required, Validators.maxLength(500), textoNoVacio]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.errorCarga.set(null);
    this.api.camposHabilitables().subscribe({
      next: (c) => {
        this.catalogo.set(c);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.errorCarga.set(
          e instanceof Error ? e.message : 'No se pudieron cargar los campos disponibles.',
        );
      },
    });
  }

  cambiarSeleccion(codigos: readonly string[]): void {
    this.seleccion.set(codigos);
    this.sinCampos.set(false);
    this.errorEnvio.set(null);
  }

  enviar(): void {
    if (this.enviando()) return;
    this.errorEnvio.set(null);
    this.conflicto.set(null);

    const faltanCampos = this.seleccion().length === 0;
    this.sinCampos.set(faltanCampos);
    if (faltanCampos || this.form.invalid) {
      this.form.markAllAsTouched();
      this.revision.set(true);
      this.errorEnvio.set(
        faltanCampos
          ? 'Seleccione al menos un campo que quiera corregir.'
          : 'Describa el motivo de la solicitud.',
      );
      return;
    }

    this.enviando.set(true);
    this.api
      .iniciarPropia({
        campos: [...this.seleccion()],
        motivo: this.form.controls.motivo.value.trim(),
      })
      .subscribe({
        next: (s) => {
          this.enviando.set(false);
          this.resultado.set(s);
          subirAlPrincipio();
        },
        error: (e: unknown) => {
          this.enviando.set(false);
          const conflicto = conflictoDeSolicitud(e);
          if (conflicto) {
            this.conflicto.set(conflicto);
          } else {
            if (codigoDeError(e) === 'SOLICITUD_SIN_CAMPOS') this.sinCampos.set(true);
            this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo enviar la solicitud.');
          }
          subirAlPrincipio();
        },
      });
  }

  motivoMarcado(): boolean {
    const c = this.form.controls.motivo;
    return c.invalid && (c.touched || this.revision());
  }

  ayudaMotivo(): string {
    const c = this.form.controls.motivo;
    if (this.motivoMarcado()) {
      if (c.hasError('maxlength')) return 'No puede superar los 500 caracteres.';
      return 'Este dato es obligatorio.';
    }
    return 'Qué dato está desactualizado o incorrecto, y por qué. Hasta 500 caracteres.';
  }

  etiquetasDeCampos(codigos: readonly string[]): string {
    return codigos.map((c) => ETIQUETAS_CAMPO_EMPLEADO[c] ?? c).join(', ');
  }
}

/** Un motivo hecho solo de espacios no es un motivo: `required` no lo detecta. */
function textoNoVacio(control: AbstractControl) {
  const v = control.value;
  return typeof v === 'string' && v.length > 0 && v.trim() === '' ? { required: true } : null;
}
