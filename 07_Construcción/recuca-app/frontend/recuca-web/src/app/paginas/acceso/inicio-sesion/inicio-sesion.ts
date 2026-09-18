import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Autenticacion } from '../../../nucleo/autenticacion';
import { MarcoAcceso } from '../marco-acceso/marco-acceso';

/**
 * CU-001 · Iniciar sesión.
 *
 * Pide **correo electrónico**, no cédula: así lo especifica el paso 1 del caso
 * de uso, y RF-USR-06 prohíbe que esta pantalla sirva para averiguar quién
 * trabaja en la empresa.
 */
@Component({
  selector: 'recuca-inicio-sesion',
  imports: [ReactiveFormsModule, RouterLink, MarcoAcceso],
  templateUrl: './inicio-sesion.html',
})
export class InicioSesion {
  private readonly fb = inject(FormBuilder);
  private readonly autenticacion = inject(Autenticacion);
  private readonly router = inject(Router);

  readonly formulario = this.fb.nonNullable.group({
    correo: ['', [Validators.required, Validators.email]],
    contrasena: ['', [Validators.required]],
  });

  readonly enviando = signal(false);
  readonly error = signal<string | null>(null);

  enviar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.error.set(null);

    const { correo, contrasena } = this.formulario.getRawValue();
    this.autenticacion.iniciarSesion(correo, contrasena).subscribe({
      next: (respuesta) => {
        this.enviando.set(false);
        // FA-01 · Primer ingreso con la credencial inicial: sesión restringida
        // que solo habilita el cambio de contraseña (RN-20).
        void this.router.navigate([
          respuesta.debeCambiarContrasena ? '/acceso/cambiar-contrasena' : '/inicio',
        ]);
      },
      error: (e: Error) => {
        this.enviando.set(false);
        // El mensaje llega del servidor y se muestra tal cual: es genérico a
        // propósito y el cliente no debe precisarlo más (FE-01, FE-02).
        this.error.set(e.message);
      },
    });
  }
}
