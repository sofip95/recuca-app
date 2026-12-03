import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { codigoDeError } from '../../../nucleo/solicitudes';
import { Empleados, ETIQUETAS_TIPO_DOCUMENTO, FichaCompleta } from '../../../nucleo/empleados';
import { DocumentosDeEmpleadoAdmin, FilaDeDocumento, FilaDeTipoDocumento, TiposDeDocumentoAdmin } from '../../../nucleo/documental';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/** Documento del catálogo administrable, u «Otro»: nombre libre, sin tipo (CU-021 FA-04). */
type ModoTipoDocumento = 'CATALOGO' | 'OTRO';

/**
 * CU-021 · Cargar documento de un empleado. Se abre desde «Cargar documento»
 * en la ficha (CU-009), visible solo si el empleado está activo (RN-11,
 * CU-021 FE-03).
 *
 * Sin diseño de Figma (M03 no lo tenía capturado): sigue el patrón de
 * `SolicitarActualizacion` — carga la ficha, valida la precondición, muestra
 * el formulario, y una tarjeta de confirmación al terminar.
 *
 * **Sin selector de formato.** El servidor determina el formato inspeccionando
 * el contenido real del archivo (Arquitectura.md §6); este formulario solo
 * pide el archivo, no le pregunta a la persona qué formato es.
 *
 * **CU-021 FA-04 · «Otro».** Un documento que no vale la pena meter al
 * catálogo: solo nombre y archivo, sin tipo de `documental.tipo_documento` ni
 * sus reglas de obligatoriedad o formato por tipo (mismo criterio que el modo
 * «Otro» de `EnviarAFirma`, sin catálogo).
 *
 * **CU-017 FA-01 · `?vinculo=<id>` (DEC-207).** Desde la consulta de un
 * vínculo cerrado: la carga va al vínculo que cerró el retiro de un empleado
 * retirado (la carta, la liquidación). El servidor decide si ese vínculo la
 * admite; esta pantalla solo deja de bloquear al retirado y vuelve al vínculo.
 */
@Component({
  selector: 'recuca-cargar-documento',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './cargar-documento.html',
  styleUrl: './cargar-documento.scss',
})
export class CargarDocumento implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly empleadosApi = inject(Empleados);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly documentosApi = inject(DocumentosDeEmpleadoAdmin);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;

  readonly id = signal<number | null>(null);
  /** CU-017 FA-01 · el vínculo cerrado al que va la carga; nulo es el vínculo vigente. */
  readonly vinculo = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
  readonly tipos = signal<FilaDeTipoDocumento[]>([]);

  readonly archivo = signal<File | null>(null);
  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly resultado = signal<FilaDeDocumento | null>(null);

  readonly modo = signal<ModoTipoDocumento>('CATALOGO');

  readonly form = this.fb.nonNullable.group({
    tipoDocumentoId: [0],
    nombre: ['', Validators.required],
    tieneVencimiento: [false],
    fechaVencimiento: [''],
  });

  cambiarModo(modo: ModoTipoDocumento): void {
    if (modo === this.modo()) return;
    this.modo.set(modo);
    this.form.patchValue({ tipoDocumentoId: 0 });
  }

  ngOnInit(): void {
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((q) => {
      const vinculo = Number(q.get('vinculo'));
      this.vinculo.set(Number.isInteger(vinculo) && vinculo > 0 ? vinculo : null);
    });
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
        this.tiposApi.listar().subscribe({
          next: (t) => {
            this.tipos.set(t.filter((x) => x.estado === 'ACTIVO'));
            this.cargando.set(false);
          },
          error: (e: unknown) => {
            this.cargando.set(false);
            this.errorCarga.set(e instanceof Error ? e.message : 'No se pudieron cargar los tipos de documento.');
          },
        });
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) this.noEncontrado.set(true);
        else this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
      },
    });
  }

  seleccionarArchivo(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    this.archivo.set(input.files?.[0] ?? null);
    this.errorEnvio.set(null);
  }

  enviar(): void {
    if (this.enviando()) return;
    const id = this.id();
    const archivo = this.archivo();
    this.errorEnvio.set(null);

    if (id === null) return;
    const { tipoDocumentoId, nombre, tieneVencimiento, fechaVencimiento } = this.form.getRawValue();
    if (this.form.invalid || !nombre.trim()) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Escriba un nombre para el documento.');
      return;
    }
    if (this.modo() === 'CATALOGO' && !tipoDocumentoId) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Seleccione un tipo de documento, o cambie a «Otro».');
      return;
    }
    if (archivo === null) {
      this.errorEnvio.set('Adjunte un archivo.');
      return;
    }
    if (tieneVencimiento && !fechaVencimiento) {
      this.errorEnvio.set('Indique la fecha de vencimiento, o desmarque el indicador (CU-021 FE-02).');
      return;
    }

    this.enviando.set(true);
    this.documentosApi
      .cargar(id, this.modo() === 'CATALOGO' ? tipoDocumentoId : null, nombre, tieneVencimiento,
          tieneVencimiento ? fechaVencimiento : null, archivo, this.vinculo() ?? undefined)
      .subscribe({
        next: (r) => {
          this.enviando.set(false);
          this.resultado.set(r);
          subirAlPrincipio();
        },
        error: (e: unknown) => {
          this.enviando.set(false);
          this.errorEnvio.set(this.mensajeDeError(e));
          subirAlPrincipio();
        },
      });
  }

  private mensajeDeError(e: unknown): string {
    const codigo = codigoDeError(e);
    if (codigo === 'EMPLEADO_NO_ACTIVO') {
      // FE-03: otra sesión pudo haber retirado al empleado mientras esta
      // pantalla estaba abierta. Recargar refleja el estado real (mismo
      // patrón que CU-017/CU-011 con EMPLEADO_RETIRADO).
      this.cargar();
    }
    // El mensaje ya viene traducido del servidor para los demás códigos
    // (FORMATO_NO_RECONOCIDO, FORMATO_NO_ADMITIDO): DEC-110.
    return e instanceof Error ? e.message : 'No se pudo cargar el documento.';
  }
}
