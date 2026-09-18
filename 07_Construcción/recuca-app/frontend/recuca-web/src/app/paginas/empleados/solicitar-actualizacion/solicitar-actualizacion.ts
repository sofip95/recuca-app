import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { SelectorDeCampos } from '../../../compartido/selector-de-campos/selector-de-campos';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import {
  Empleados,
  ETIQUETAS_CAMPO_EMPLEADO,
  ETIQUETAS_TIPO_DOCUMENTO,
  FichaCompleta,
} from '../../../nucleo/empleados';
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
 * CU-011 · Generar solicitud de actualización de datos. Se abre desde
 * «Solicitar actualización de datos» en la ficha (CU-009), visible solo si el
 * empleado está activo y tiene cuenta (DEC-120).
 *
 * Paso 2 · los campos salen de `GET /solicitudes/campos-habilitables`, en el
 * selector compartido con CU-012 (DEC-119). Paso 3 · campos + observación
 * opcional + confirmar. Paso 4 · la solicitud nace `VIGENTE`.
 *
 * Las precondiciones se comprueban también aquí, no solo en la ficha: la
 * dirección se puede escribir a mano. Si el servidor las rechaza de todos
 * modos (`EMPLEADO_RETIRADO`, `EMPLEADO_SIN_CUENTA`: otra sesión cambió el
 * estado mientras esta pantalla estaba abierta) se recarga la ficha para que el
 * panel refleje el estado real, igual que CU-017 con `EMPLEADO_YA_RETIRADO`.
 *
 * FE-01 · ya hay una solicitud en curso que comparte campos (DEC-098): se
 * resaltan los campos en conflicto y se ofrece consultar la existente (CU-013)
 * «en lugar de duplicarla».
 */
@Component({
  selector: 'recuca-solicitar-actualizacion',
  imports: [ReactiveFormsModule, RouterLink, SelectorDeCampos],
  templateUrl: './solicitar-actualizacion.html',
  styleUrl: './solicitar-actualizacion.scss',
})
export class SolicitarActualizacion implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly empleadosApi = inject(Empleados);
  private readonly solicitudesApi = inject(Solicitudes);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
  readonly catalogo = signal<CampoHabilitable[]>([]);

  readonly seleccion = signal<readonly string[]>([]);
  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly conflicto = signal<ConflictoDeSolicitud | null>(null);
  readonly sinCampos = signal(false);
  readonly resultado = signal<Solicitud | null>(null);

  /** Precondición de CU-011, la misma expresión que la ficha usa para mostrar la acción (DEC-120). */
  readonly cumplePrecondiciones = computed(() => {
    const f = this.ficha();
    return !!f && f.editable && f.cuentaDeAcceso !== null;
  });

  readonly form = this.fb.nonNullable.group({
    observacion: ['', [Validators.maxLength(500)]],
  });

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
        this.cargarCatalogo();
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
      },
    });
  }

  private cargarCatalogo(): void {
    this.solicitudesApi.camposHabilitables().subscribe({
      next: (c) => {
        this.catalogo.set(c);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.errorCarga.set(
          e instanceof Error ? e.message : 'No se pudieron cargar los campos habilitables.',
        );
      },
    });
  }

  cambiarSeleccion(codigos: readonly string[]): void {
    this.seleccion.set(codigos);
    this.sinCampos.set(false);
    this.errorEnvio.set(null);
    // Los campos resaltados siguen resaltados hasta el siguiente envío: son
    // información sobre la solicitud existente, no un error de este formulario.
  }

  enviar(): void {
    if (this.enviando()) return;
    const id = this.id();
    if (id === null) return;

    this.errorEnvio.set(null);
    this.conflicto.set(null);

    if (this.seleccion().length === 0) {
      this.sinCampos.set(true);
      this.errorEnvio.set('Seleccione al menos un campo para habilitar.');
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('La observación no puede superar los 500 caracteres.');
      return;
    }

    const observacion = this.form.controls.observacion.value.trim();
    this.enviando.set(true);
    this.solicitudesApi
      .generarParaEmpleado({
        empleadoId: id,
        campos: [...this.seleccion()],
        observacion: observacion === '' ? null : observacion,
      })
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
    const conflicto = conflictoDeSolicitud(e);
    if (conflicto) {
      this.conflicto.set(conflicto);
      return;
    }
    const codigo = codigoDeError(e);
    if (codigo === 'EMPLEADO_RETIRADO' || codigo === 'EMPLEADO_SIN_CUENTA') {
      this.cargar();
      return;
    }
    if (codigo === 'SOLICITUD_SIN_CAMPOS') this.sinCampos.set(true);
    this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo crear la solicitud.');
  }

  etiquetasDeCampos(codigos: readonly string[]): string {
    return codigos.map((c) => ETIQUETAS_CAMPO_EMPLEADO[c] ?? c).join(', ');
  }
}
