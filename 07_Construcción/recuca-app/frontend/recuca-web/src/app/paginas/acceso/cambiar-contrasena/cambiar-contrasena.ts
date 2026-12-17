import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Autenticacion } from '../../../nucleo/autenticacion';
import { rutaDeRegreso } from '../../../nucleo/guardas';
import { MarcoAcceso } from '../marco-acceso/marco-acceso';

/**
 * CU-129 · Cambiar la contraseña propia, en su versión obligatoria.
 *
 * Es a donde lleva FA-01 de CU-001 cuando la contraseña sigue siendo la cédula.
 * Mientras el cambio esté pendiente, la sesión no habilita ninguna otra pantalla
 * (RN-20), y de eso se encarga `exigeSesionPlena`.
 */
@Component({
  selector: 'recuca-cambiar-contrasena',
  imports: [ReactiveFormsModule, MarcoAcceso],
  templateUrl: './cambiar-contrasena.html',
})
export class CambiarContrasena {
  private readonly fb = inject(FormBuilder);
  private readonly autenticacion = inject(Autenticacion);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly volverA = rutaDeRegreso(this.route.snapshot.queryParamMap.get('volverA'));

  readonly sesion = this.autenticacion.sesion;
  readonly enviando = signal(false);
  readonly error = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group(
    {
      actual: ['', [Validators.required]],
      nueva: ['', [Validators.required, Validators.minLength(12)]],
      confirmacion: ['', [Validators.required]],
    },
    { validators: [coinciden] },
  );

  get noCoinciden(): boolean {
    const c = this.formulario.controls.confirmacion;
    return this.formulario.hasError('noCoinciden') && (c.touched || c.dirty);
  }

  get muyCorta(): boolean {
    const c = this.formulario.controls.nueva;
    return c.hasError('minlength') && c.touched;
  }

  enviar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.error.set(null);

    const { actual, nueva } = this.formulario.getRawValue();
    this.autenticacion.cambiarContrasena(actual, nueva).subscribe({
      next: () => {
        this.enviando.set(false);
        void this.router.navigateByUrl(this.volverA ?? '/inicio');
      },
      error: (e: Error) => {
        this.enviando.set(false);
        this.error.set(e.message);
      },
    });
  }

  salir(): void {
    // Si abandona, la credencial inicial sigue vigente hasta caducar (CU-001 FA-01).
    this.autenticacion.olvidar();
    void this.router.navigate(['/acceso']);
  }
}

/** La confirmación tiene que coincidir; se valida en el grupo, no en el campo. */
function coinciden(grupo: AbstractControl): ValidationErrors | null {
  const nueva = grupo.get('nueva')?.value;
  const confirmacion = grupo.get('confirmacion')?.value;
  return nueva && confirmacion && nueva !== confirmacion ? { noCoinciden: true } : null;
}
