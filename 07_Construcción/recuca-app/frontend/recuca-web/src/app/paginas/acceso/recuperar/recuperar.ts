import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Autenticacion } from '../../../nucleo/autenticacion';
import { MarcoAcceso } from '../marco-acceso/marco-acceso';

/**
 * CU-128 · Solicitar la recuperación de la contraseña.
 *
 * El mensaje de confirmación es **el mismo exista o no una cuenta con ese
 * correo**: responder «ese correo no está registrado» convertiría esta pantalla
 * en un verificador de quién trabaja en la empresa, accesible sin autenticación.
 * Por eso se muestra el texto que devuelve el servidor y no uno propio.
 */
@Component({
  selector: 'recuca-recuperar',
  imports: [ReactiveFormsModule, RouterLink, MarcoAcceso],
  templateUrl: './recuperar.html',
})
export class Recuperar {
  private readonly fb = inject(FormBuilder);
  private readonly autenticacion = inject(Autenticacion);

  readonly formulario = this.fb.nonNullable.group({
    correo: ['', [Validators.required, Validators.email]],
  });

  readonly enviando = signal(false);
  readonly mensaje = signal<string | null>(null);
  readonly error = signal<string | null>(null);

  enviar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.error.set(null);

    this.autenticacion.solicitarRecuperacion(this.formulario.getRawValue().correo).subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.mensaje.set(r.mensaje);
      },
      error: (e: Error) => {
        this.enviando.set(false);
        this.error.set(e.message);
      },
    });
  }
}
