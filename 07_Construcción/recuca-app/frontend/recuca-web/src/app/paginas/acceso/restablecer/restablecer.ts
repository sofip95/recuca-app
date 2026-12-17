import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Autenticacion } from '../../../nucleo/autenticacion';
import { MarcoAcceso } from '../marco-acceso/marco-acceso';

/**
 * CU-128 pasos 5 a 10 · Abrir el enlace de recuperación y elegir la
 * contraseña nueva (DEC-205).
 *
 * Hasta DEC-205 el enlace no salía del sistema (no había correo) y esta
 * pantalla no existía. El token llega en la URL del correo y se envía una
 * sola vez; un token vencido, usado o inexistente recibe el mismo mensaje,
 * sin decir cuál de los tres (FE-01).
 */
@Component({
  selector: 'recuca-restablecer',
  imports: [ReactiveFormsModule, RouterLink, MarcoAcceso],
  template: `
    <recuca-marco-acceso titulo="Elija una contraseña nueva" subtitulo="El enlace sirve una sola vez y vence a los 30 minutos.">
      @if (listo()) {
        <p class="aviso aviso--marca" role="status">Su contraseña cambió. Ya puede iniciar sesión con ella.</p>
        <a class="boton boton--primario boton--ancho" routerLink="/acceso">Iniciar sesión</a>
      } @else if (!token) {
        <p class="aviso aviso--error" role="alert">El enlace no es válido. Solicite uno nuevo.</p>
        <a class="peq enlace centrado" routerLink="/acceso/recuperar">Solicitar otro enlace</a>
      } @else {
        @if (error()) {
          <p class="aviso aviso--error" role="alert">{{ error() }}</p>
          @for (x of incumplimientos(); track x) {
            <p class="micro">· {{ x }}</p>
          }
        }
        <form class="formulario" [formGroup]="formulario" (ngSubmit)="enviar()">
          <label class="campo" [class.campo--error]="muyCorta">
            <span class="campo__etiqueta">Contraseña nueva</span>
            <input class="campo__caja" type="password" formControlName="nueva" autocomplete="new-password" />
            <span class="campo__ayuda">Mínimo 12 caracteres. No puede ser su cédula ni una de sus últimas cinco contraseñas.</span>
          </label>
          <label class="campo" [class.campo--error]="noCoinciden">
            <span class="campo__etiqueta">Confirmar contraseña nueva</span>
            <input class="campo__caja" type="password" formControlName="confirmacion" autocomplete="new-password" />
            @if (noCoinciden) {
              <span class="campo__ayuda">Las dos contraseñas no coinciden.</span>
            }
          </label>
          <button class="boton boton--primario boton--ancho" type="submit" [disabled]="enviando()">
            {{ enviando() ? 'Guardando…' : 'Guardar contraseña' }}
          </button>
        </form>
        <a class="peq enlace centrado" routerLink="/acceso/recuperar">Solicitar otro enlace</a>
      }
    </recuca-marco-acceso>
  `,
})
export class Restablecer {
  private readonly fb = inject(FormBuilder);
  private readonly autenticacion = inject(Autenticacion);
  private readonly route = inject(ActivatedRoute);

  readonly token = this.route.snapshot.queryParamMap.get('token') ?? '';

  readonly enviando = signal(false);
  readonly error = signal<string | null>(null);
  readonly incumplimientos = signal<string[]>([]);
  readonly listo = signal(false);

  readonly formulario = this.fb.nonNullable.group(
    {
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
    this.incumplimientos.set([]);
    this.autenticacion.restablecerContrasena(this.token, this.formulario.getRawValue().nueva).subscribe({
      next: () => {
        this.enviando.set(false);
        this.listo.set(true);
      },
      error: (e: Error & { problema?: { incumplimientos?: string[] } | null }) => {
        this.enviando.set(false);
        this.error.set(e.message);
        this.incumplimientos.set(e.problema?.incumplimientos ?? []);
      },
    });
  }
}

function coinciden(grupo: AbstractControl): ValidationErrors | null {
  const nueva = grupo.get('nueva')?.value;
  const confirmacion = grupo.get('confirmacion')?.value;
  return nueva && confirmacion && nueva !== confirmacion ? { noCoinciden: true } : null;
}
