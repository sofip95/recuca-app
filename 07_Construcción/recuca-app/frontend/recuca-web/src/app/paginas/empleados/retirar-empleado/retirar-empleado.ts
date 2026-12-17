import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import {
  Empleados,
  ETIQUETAS_MOTIVO_RETIRO,
  ETIQUETAS_TIPO_DOCUMENTO,
  FichaCompleta,
  MOTIVOS_DE_RETIRO,
  MotivoRetiro,
  PeticionDeRetiro,
  ProcesosEnCurso,
  RespuestaDeRetiro,
} from '../../../nucleo/empleados';
import { ProblemDetail } from '../../../nucleo/sesion';
import { hoyLocal } from '../../../compartido/fechas';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-017 · Registrar el retiro de un empleado. Se abre desde «Registrar
 * retiro» en la ficha (CU-009), visible solo si el empleado está activo.
 *
 * El flujo sigue los pasos 2 a 9 de la especificación al pie de la letra:
 * pedir fecha y motivo (paso 2) → `GET /retiro/previsualizacion` (paso 4, NO
 * es decorativo: es la advertencia de qué se cancela) → diálogo de
 * confirmación explícita → `POST /retiro` (pasos 5-8) → resultado con el
 * detalle de las cancelaciones (paso 9).
 *
 * **Los documentos del paso 2** (carta, liquidación) no tienen cargador aquí:
 * `PeticionDeRetiro` no los acepta —son de M03, y se cargarán después con
 * CU-021 contra el vínculo ya cerrado—. El formulario solo pide
 * observaciones de texto, que es lo único de esa naturaleza que el backend
 * persiste hoy. FA-01 lo permite expresamente: la documentación pendiente no
 * bloquea el retiro.
 *
 * FE-01 · empleado ya retirado (carrera con otra sesión): se comprueba al
 * cargar la ficha y, por si acaso, también si el servidor lo rechaza al
 * confirmar. FE-02 · fecha de retiro anterior a la de ingreso: lo rechaza el
 * servidor (`RETIRO_ANTERIOR_AL_INGRESO`) y se muestra en el campo.
 */
@Component({
  selector: 'recuca-retirar-empleado',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, DialogoConfirmacion],
  templateUrl: './retirar-empleado.html',
  styleUrl: './retirar-empleado.scss',
})
export class RetirarEmpleado implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaMotivo = ETIQUETAS_MOTIVO_RETIRO;
  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly motivos = MOTIVOS_DE_RETIRO;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);

  readonly enviando = signal(false);
  readonly cargandoPrevisualizacion = signal(false);
  /** Mensaje de cabecera cuando algo falla antes o durante el registro. */
  readonly errorEnvio = signal<string | null>(null);
  /** Campo que el servidor señaló, con su mensaje. */
  readonly errorCampo = signal<{ ruta: string; mensaje: string } | null>(null);
  /** Al intentar continuar, se muestran los errores aunque no se hayan tocado. */
  private readonly revision = signal(false);

  /** Paso 4 · lo que se cancelará, para el cuerpo del diálogo. */
  readonly procesos = signal<ProcesosEnCurso | null>(null);
  readonly dialogoAbierto = signal(false);

  /** Paso 9 · el resultado. */
  readonly resultado = signal<RespuestaDeRetiro | null>(null);

  /** El retiro surte efecto al registrarlo: no se programa a futuro (DEC-214). */
  readonly hoy = hoyLocal();

  readonly form = this.fb.nonNullable.group({
    fechaDeRetiro: [''],
    motivo: ['', [Validators.required]],
    observaciones: ['', [Validators.maxLength(500)]],
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.cargar();
    });

    this.form.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      if (this.errorCampo() || this.errorEnvio()) {
        this.errorCampo.set(null);
        this.errorEnvio.set(null);
      }
    });
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.errorCarga.set(null);
    this.resultado.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.api.ficha(id).subscribe({
      next: (f) => {
        this.ficha.set(f);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) {
          this.noEncontrado.set(true);
        } else {
          this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
        }
      },
    });
  }

  /** Paso 2-4 · valida el formulario, pide la previsualización y abre el diálogo. */
  continuar(): void {
    if (this.enviando() || this.cargandoPrevisualizacion()) return;

    this.errorEnvio.set(null);
    this.errorCampo.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.revision.set(true);
      this.errorEnvio.set(
        'Revise los campos marcados: hay datos incompletos o con un formato inválido.',
      );
      return;
    }

    const id = this.id();
    if (id === null) return;

    this.cargandoPrevisualizacion.set(true);
    this.api.previsualizarRetiro(id).subscribe({
      next: (p) => {
        this.cargandoPrevisualizacion.set(false);
        this.procesos.set(p);
        this.dialogoAbierto.set(true);
      },
      error: (e: unknown) => {
        this.cargandoPrevisualizacion.set(false);
        this.manejarErrorDeEnvio(e);
        subirAlPrincipio();
      },
    });
  }

  cancelarDialogo(): void {
    if (this.enviando()) return;
    this.dialogoAbierto.set(false);
  }

  /** Pasos 5-9 · confirmado en el diálogo: se envía el retiro. */
  confirmar(): void {
    if (this.enviando()) return;

    let peticion: PeticionDeRetiro;
    try {
      const v = this.form.getRawValue();
      peticion = {
        motivo: v.motivo as MotivoRetiro,
        fechaDeRetiro: v.fechaDeRetiro.trim() === '' ? null : v.fechaDeRetiro,
        observaciones: v.observaciones.trim() === '' ? null : v.observaciones.trim(),
      };
    } catch (error: unknown) {
      // Que algo lance aquí no debería ocurrir (DEC-111: la plantilla garantiza
      // el tipo), pero si ocurre, la pantalla no debe quedar muda.
      console.error('No se pudo construir la petición de retiro:', error);
      this.dialogoAbierto.set(false);
      this.errorEnvio.set(
        'No se pudieron preparar los datos del formulario. Revise los campos e intente de nuevo.',
      );
      subirAlPrincipio();
      return;
    }

    const id = this.id();
    if (id === null) return;

    this.enviando.set(true);
    this.api.registrarRetiro(id, peticion).subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.dialogoAbierto.set(false);
        this.resultado.set(r);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.dialogoAbierto.set(false);
        this.manejarErrorDeEnvio(e);
        subirAlPrincipio();
      },
    });
  }

  private manejarErrorDeEnvio(e: unknown): void {
    if (!(e instanceof ErrorDeApi)) {
      this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo registrar el retiro.');
      return;
    }

    const p = e.problema as (ProblemDetail & { codigo?: string }) | null;

    if (p?.codigo === 'EMPLEADO_YA_RETIRADO') {
      // FE-01: alguien más lo retiró mientras esta pantalla estaba abierta.
      // Se recarga la ficha para que el panel de «ya retirado» refleje el
      // estado real, en vez de dejar un formulario que ya no aplica.
      this.cargar();
      return;
    }

    this.revision.set(true);
    this.errorEnvio.set(e.message);
    if (p?.codigo === 'RETIRO_ANTERIOR_AL_INGRESO' || p?.codigo === 'RETIRO_EN_FECHA_FUTURA') {
      this.errorCampo.set({ ruta: 'fechaDeRetiro', mensaje: e.message });
    } else if (p?.codigo === 'MOTIVO_DE_RETIRO_INVALIDO') {
      this.errorCampo.set({ ruta: 'motivo', mensaje: e.message });
    }
  }

  marcado(ruta: string): boolean {
    const c = this.form.get(ruta);
    return (!!c && c.invalid && this.debeVerse(c)) || this.errorCampo()?.ruta === ruta;
  }

  ayuda(ruta: string): string | null {
    const c = this.form.get(ruta);
    if (c && c.invalid && this.debeVerse(c)) {
      if (c.hasError('required')) return 'Este dato es obligatorio.';
      if (c.hasError('maxlength')) {
        return `No puede superar los ${c.getError('maxlength').requiredLength} caracteres.`;
      }
      return 'Revise este dato.';
    }
    const s = this.errorCampo();
    return s && s.ruta === ruta ? s.mensaje : null;
  }

  private debeVerse(c: AbstractControl): boolean {
    return c.touched || c.dirty || this.revision();
  }

  /** La etiqueta legible del motivo elegido, para el cuerpo del diálogo. */
  etiquetaDelMotivoElegido(): string {
    const v = this.form.controls.motivo.value;
    return (this.etiquetaMotivo as Record<string, string>)[v] ?? v;
  }
}
