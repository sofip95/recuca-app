import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ProblemDetail } from '../../../nucleo/sesion';
import {
  CODIGOS_DE_CATALOGO,
  CodigoCatalogo,
  Empleados,
  ETIQUETAS_TIPO_DOCUMENTO,
  FilaDeCargo,
  FilaDeValor,
  PeticionDeRegistro,
  RespuestaDeRegistro,
  TIPOS_DE_DOCUMENTO,
  TipoDocumento,
} from '../../../nucleo/empleados';
import { CamposDeLaFicha } from '../ficha-compartida/campos-de-ficha';
import {
  RUTA_FICHA_POR_CODIGO,
  RUTA_FICHA_POR_RESTRICCION,
  aPeticionDeFicha,
  construirGrupoDeFicha,
} from '../ficha-compartida/ficha-form';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-007 · Registrar nuevo empleado. Se abre desde «Registrar empleado» en el
 * listado (CU-016) y solo el administrador llega aquí.
 *
 * Comparte los seis grupos del Anexo D con CU-008 a través de `CamposDeLaFicha`.
 * Lo propio del alta:
 * - **El documento** (tipo, número, fecha de expedición) SÍ se digita y va aparte
 *   de la ficha: en el alta se captura y solo entonces (RN-01, CU-008 FE-02). El
 *   número solo admite letras, dígitos y guiones (sin puntos ni espacios).
 * - **El correo** es libre: todavía no hay cuenta de acceso, así que no aplica el
 *   bloqueo de CU-008.
 * - **La fecha de ingreso** se captura como opcional: es la `fecha_inicio` del
 *   primer periodo laboral que este caso de uso abre (paso 2, criterio 8,
 *   DEC-076), no un campo de la ficha. Si se deja vacía, el vínculo empieza hoy.
 * - **El área** se deriva del cargo (RN-21); **el tipo de contrato** se muestra
 *   como marcador «M04 pendiente».
 *
 * FE-04 · si no hay cargos o turnos activos, no se muestra el formulario: se
 * remite a crear al menos uno de cada (CU-131, CU-132).
 *
 * FE-01 · cédula de un empleado activo → se señala el campo. FA-02 · cédula de un
 * retirado → panel aparte que remite al reingreso (CU-127), no un error de campo.
 *
 * Tras el alta, la confirmación recuerda que **la cuenta de acceso se crea aparte
 * (CU-003)**: el empleado todavía no puede iniciar sesión.
 */
@Component({
  selector: 'recuca-crear-empleado',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, CamposDeLaFicha],
  templateUrl: './crear-empleado.html',
  styleUrl: './crear-empleado.scss',
})
export class CrearEmpleado implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly api = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly tiposDeDocumento = TIPOS_DE_DOCUMENTO;

  readonly cargando = signal(true);
  readonly errorCarga = signal<string | null>(null);
  readonly enviando = signal(false);

  /** Mensaje de cabecera cuando el servidor rechaza el alta. */
  readonly errorEnvio = signal<string | null>(null);
  /** Campo del documento/ingreso que el servidor señaló. */
  readonly errorCampoDoc = signal<{ ruta: string; mensaje: string } | null>(null);
  /** Campo de la ficha que el servidor señaló (ruta relativa al grupo de ficha). */
  readonly errorCampoFicha = signal<{ ruta: string; mensaje: string } | null>(null);
  /** FA-02 · la cédula es de un retirado: remite al reingreso, no es un error de campo. */
  readonly enElHistorico = signal<{ mensaje: string; empleadoId: number | null } | null>(null);
  /** Al intentar enviar, se muestran los errores del documento aunque no se hayan tocado. */
  private readonly revisionDoc = signal(false);

  /** Resultado del alta (CU-007 paso 9). */
  readonly resultado = signal<RespuestaDeRegistro | null>(null);
  /** Bloques opcionales que quedaron sin diligenciar (FA-01, insumo de SST). */
  readonly pendientesSst = signal<string[]>([]);

  readonly opcionesCatalogo = signal<Partial<Record<CodigoCatalogo, FilaDeValor[]>>>({});
  readonly cargosActivos = signal<FilaDeCargo[]>([]);

  /** FE-04 · cargo y turno son obligatorios; sin catálogo no se puede registrar. */
  readonly sinCargos = computed(() => !this.cargando() && this.cargosActivos().length === 0);
  readonly sinTurnos = computed(
    () => !this.cargando() && (this.opcionesCatalogo()['TURNO']?.length ?? 0) === 0,
  );
  readonly faltaCatalogo = computed(() => this.sinCargos() || this.sinTurnos());

  readonly form = this.fb.nonNullable.group({
    tipoDocumento: ['', [Validators.required]],
    numeroDocumento: [
      '',
      [Validators.required, Validators.maxLength(40), Validators.pattern(/^[A-Za-z0-9-]+$/)],
    ],
    fechaExpedicionDocumento: ['', [Validators.required]],
    fechaIngreso: ['', [fechaNoFutura]],
    ficha: construirGrupoDeFicha(this.fb),
  });

  private readonly campos = viewChild(CamposDeLaFicha);

  private readonly cargoIdSel = toSignal(
    this.form.controls.ficha.controls.laboral.controls.cargoId.valueChanges,
    { initialValue: '' },
  );

  /** Área o dependencia: se lee del cargo, no se digita (RN-21). */
  readonly areaDerivada = computed(() => {
    const id = Number(this.cargoIdSel());
    return this.cargosActivos().find((c) => c.id === id)?.areaDependencia ?? '—';
  });

  ngOnInit(): void {
    this.form.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      if (this.errorCampoDoc() || this.errorCampoFicha() || this.errorEnvio()) {
        this.errorCampoDoc.set(null);
        this.errorCampoFicha.set(null);
        this.errorEnvio.set(null);
      }
    });

    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.errorCarga.set(null);

    forkJoin({
      catalogos: forkJoin(CODIGOS_DE_CATALOGO.map((c) => this.api.valoresDeCatalogo(c))),
      cargos: this.api.cargosTodos(),
    }).subscribe({
      next: ({ catalogos, cargos }) => {
        const mapas: Partial<Record<CodigoCatalogo, FilaDeValor[]>> = {};
        CODIGOS_DE_CATALOGO.forEach((codigo, i) => {
          mapas[codigo] = catalogos[i].filter((v) => v.estado === 'ACTIVO');
        });
        this.opcionesCatalogo.set(mapas);
        this.cargosActivos.set(cargos.filter((c) => c.estado === 'ACTIVO'));
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.errorCarga.set(
          e instanceof Error ? e.message : 'No se pudieron cargar los catálogos.',
        );
      },
    });
  }

  guardar(): void {
    if (this.enviando()) return;

    this.errorEnvio.set(null);
    this.errorCampoDoc.set(null);
    this.errorCampoFicha.set(null);
    this.enElHistorico.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.revisionDoc.set(true);
      this.campos()?.revisar();
      this.errorEnvio.set(
        'Revise los campos marcados: hay datos incompletos o con un formato inválido.',
      );
      return;
    }

    const v = this.form.getRawValue();

    // FE-05 (parte): la fecha de ingreso no puede preceder al nacimiento. El
    // backend no lo comprueba hoy; el cliente da el mensaje por adelantado.
    const nacimiento = v.ficha.identidad.fechaNacimiento;
    if (v.fechaIngreso && nacimiento && v.fechaIngreso < nacimiento) {
      this.revisionDoc.set(true);
      this.errorCampoDoc.set({
        ruta: 'fechaIngreso',
        mensaje: 'La fecha de ingreso no puede ser anterior a la fecha de nacimiento.',
      });
      this.errorEnvio.set('Revise la fecha de ingreso.');
      return;
    }

    let peticion: PeticionDeRegistro;
    try {
      peticion = {
        tipoDocumento: v.tipoDocumento as TipoDocumento,
        numeroDocumento: v.numeroDocumento.trim(),
        fechaExpedicionDocumento: v.fechaExpedicionDocumento,
        fechaIngreso: v.fechaIngreso.trim() === '' ? null : v.fechaIngreso,
        ficha: aPeticionDeFicha(v.ficha),
      };
    } catch (error: unknown) {
      // El formulario dio por válido un valor que el mapeo no supo traducir: un
      // fallo de mapeo, no un rechazo del servidor. Mismo mecanismo de aviso
      // (errorEnvio + scroll) que manejarErrorDeEnvio, sin inventar uno nuevo.
      console.error('No se pudo construir la petición de registro:', error);
      this.errorEnvio.set(
        'No se pudieron preparar los datos del formulario. Revise los campos e intente de nuevo.',
      );
      subirAlPrincipio();
      return;
    }
    this.pendientesSst.set(bloquesSinDiligenciar(peticion.ficha));

    this.enviando.set(true);
    this.api.registrarEmpleado(peticion).subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.resultado.set(r);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.manejarErrorDeEnvio(e);
        subirAlPrincipio();
      },
    });
  }

  private manejarErrorDeEnvio(e: unknown): void {
    if (!(e instanceof ErrorDeApi)) {
      this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo registrar el empleado.');
      return;
    }

    const p = e.problema as
      (ProblemDetail & { codigo?: string; restriccion?: string; empleadoId?: number }) | null;

    if (p?.codigo === 'EMPLEADO_EN_EL_HISTORICO') {
      // FA-02: no es un error de campo, es un desvío al reingreso (CU-127).
      this.enElHistorico.set({ mensaje: e.message, empleadoId: p.empleadoId ?? null });
      return;
    }

    const rutaDoc =
      (p?.codigo ? RUTA_DOC_POR_CODIGO[p.codigo] : undefined) ??
      (p?.restriccion ? RUTA_DOC_POR_RESTRICCION[p.restriccion] : undefined);
    const rutaFicha =
      (p?.codigo ? RUTA_FICHA_POR_CODIGO[p.codigo] : undefined) ??
      (p?.restriccion ? RUTA_FICHA_POR_RESTRICCION[p.restriccion] : undefined);

    this.errorEnvio.set(e.message);
    this.revisionDoc.set(true);
    if (rutaDoc) this.errorCampoDoc.set({ ruta: rutaDoc, mensaje: e.message });
    if (rutaFicha) this.errorCampoFicha.set({ ruta: rutaFicha, mensaje: e.message });
    if (!rutaDoc && !rutaFicha) {
      // Sin campo concreto, que la revisión del subcomponente igual se dispare.
      this.campos()?.revisar();
    }
  }

  registrarOtro(): void {
    this.resultado.set(null);
    this.pendientesSst.set([]);
    this.errorEnvio.set(null);
    this.errorCampoDoc.set(null);
    this.errorCampoFicha.set(null);
    this.enElHistorico.set(null);
    this.revisionDoc.set(false);
    this.form.reset();
    subirAlPrincipio();
  }

  irAFicha(): void {
    const r = this.resultado();
    if (r) void this.router.navigate(['/empleados', r.id]);
  }

  // --- Ayudas de plantilla para los campos del documento ------------------

  marcadoDoc(ruta: string): boolean {
    const c = this.form.get(ruta);
    return (!!c && c.invalid && this.debeVerse(c)) || this.errorCampoDoc()?.ruta === ruta;
  }

  ayudaDoc(ruta: string): string | null {
    const c = this.form.get(ruta);
    if (c && c.invalid && this.debeVerse(c)) {
      if (c.hasError('required')) return 'Este dato es obligatorio.';
      if (c.hasError('pattern')) {
        return ruta === 'numeroDocumento'
          ? 'Solo letras, dígitos y guiones (sin puntos ni espacios).'
          : 'El formato no es válido.';
      }
      if (c.hasError('maxlength')) {
        return `No puede superar los ${c.getError('maxlength').requiredLength} caracteres.`;
      }
      if (c.hasError('ingresoFutura')) return 'La fecha de ingreso no puede ser futura.';
      return 'Revise este dato.';
    }
    const s = this.errorCampoDoc();
    return s && s.ruta === ruta ? s.mensaje : null;
  }

  private debeVerse(c: AbstractControl): boolean {
    return c.touched || c.dirty || this.revisionDoc();
  }
}

function fechaNoFutura(control: AbstractControl): ValidationErrors | null {
  const v = String(control.value ?? '').trim();
  if (v === '') return null;
  return v > hoyIso() ? { ingresoFutura: true } : null;
}

function hoyIso(): string {
  return new Date().toLocaleDateString('en-CA'); // yyyy-MM-dd en hora local
}

function bloquesSinDiligenciar(ficha: PeticionDeRegistro['ficha']): string[] {
  const pend: string[] = [];
  const v = ficha.informacionDeVida;
  if (!v.habitosVidaSalud && !v.desplazamientoCasaTrabajo && !v.hobby) {
    pend.push('Información de vida');
  }
  const t = ficha.tallas;
  if (!t.superior && !t.inferior && !t.calzado) pend.push('Tallas');
  return pend;
}

/** codigo del ProblemDetail → campo del documento. */
const RUTA_DOC_POR_CODIGO: Record<string, string> = {
  CEDULA_YA_REGISTRADA: 'numeroDocumento',
  NUMERO_DE_DOCUMENTO_INVALIDO: 'numeroDocumento',
  CAMPO_OBLIGATORIO_VACIO: 'numeroDocumento',
  EXPEDICION_ANTERIOR_AL_NACIMIENTO: 'fechaExpedicionDocumento',
  EXPEDICION_FUTURA: 'fechaExpedicionDocumento',
  TIPO_DE_DOCUMENTO_INVALIDO: 'tipoDocumento',
};

const RUTA_DOC_POR_RESTRICCION: Record<string, string> = {
  uq_empleado_identidad: 'numeroDocumento',
  ck_empleado_expedicion: 'fechaExpedicionDocumento',
};

// RUTA_FICHA_POR_CODIGO y RUTA_FICHA_POR_RESTRICCION viven en ficha-form.ts:
// son las mismas para CU-007, CU-008 y CU-127, que terminan en la misma
// validación del agregado `Empleado`.
