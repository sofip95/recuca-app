import { DatePipe } from '@angular/common';
import { Component, ElementRef, OnInit, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  Asistencia,
  ConfiguracionDeMapeo,
  IdentificadorPendiente,
  ResultadoDeAsignacion,
  ResultadoDeSincronizacion,
} from '../../../nucleo/asistencia';
import { codigoDeError } from '../../../nucleo/solicitudes';

/**
 * CU-058 · Mapear identificador biométrico con la cédula.
 *
 * Wireframe de Figma (DEC-181): tres paneles — identificadores pendientes
 * (paso 3), asignar a un empleado (pasos 4 a 6, FE-01, FE-02) y la
 * configuración completa (paso 2). «Resolver» en el primer panel precarga el
 * identificador en el formulario del segundo, en vez de abrir una pantalla
 * aparte: son el mismo dato, mirado dos veces.
 *
 * **FE-01 no es un error del formulario, es una encrucijada.** El servidor
 * rechaza con el nombre del empleado que ya tiene el identificador; esta
 * pantalla guarda esa respuesta en `conflicto` y ofrece «Reasignar de todos
 * modos» (FA-02) en vez de obligar a corregir y reenviar.
 */
@Component({
  selector: 'recuca-mapeo-de-identidad',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './mapeo-de-identidad.html',
  styleUrl: './mapeo-de-identidad.scss',
})
export class MapeoDeIdentidad implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(Asistencia);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly configuraciones = signal<ConfiguracionDeMapeo[]>([]);
  readonly pendientes = signal<IdentificadorPendiente[]>([]);

  readonly form = this.fb.nonNullable.group({
    empleadoId: [0, [Validators.required, Validators.min(1)]],
    identificadorDispositivo: ['', Validators.required],
  });

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly avisoExito = signal<string | null>(null);
  /** FE-01: el identificador y el empleado que se intentaban asignar cuando el servidor rechazó. */
  readonly conflicto = signal<{ identificadorDispositivo: string; empleadoId: number } | null>(null);

  private readonly zonaDeAsignacion = viewChild<ElementRef<HTMLElement>>('zonaDeAsignacion');

  readonly sincronizando = signal(false);
  readonly errorSincronizacion = signal<string | null>(null);
  readonly resultadoSincronizacion = signal<ResultadoDeSincronizacion | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  /** CU-057 FA-01 · escotilla operativa: no esperar al tope de la hora. */
  sincronizarAhora(): void {
    if (this.sincronizando()) return;
    this.sincronizando.set(true);
    this.errorSincronizacion.set(null);
    this.resultadoSincronizacion.set(null);

    this.api.sincronizarAhora().subscribe({
      next: (r) => {
        this.sincronizando.set(false);
        this.resultadoSincronizacion.set(r);
        if (r.resultado !== 'FALLIDA') this.cargar();
      },
      error: (e: unknown) => {
        this.sincronizando.set(false);
        this.errorSincronizacion.set(
          e instanceof Error ? e.message : 'No se pudo sincronizar con Hik-Connect.',
        );
      },
    });
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.listar().subscribe({
      next: (c) => {
        this.configuraciones.set(c);
        this.api.pendientes().subscribe({
          next: (p) => {
            this.pendientes.set(p);
            this.cargando.set(false);
          },
          error: (e: Error) => {
            this.error.set(e.message);
            this.cargando.set(false);
          },
        });
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  /**
   * CU-058 paso 3 «Resolver»: precarga el identificador y, si la cédula que
   * Hik-Connect sugirió coincide con la de un empleado activo, lo deja
   * preseleccionado — el administrador sigue siendo quien confirma al pulsar
   * «Asignar» (RF-ASI-03), esto solo le ahorra buscarlo en la lista.
   *
   * Lleva la vista hasta el formulario porque, con varios identificadores pendientes,
   * queda fuera de la pantalla: sin el desplazamiento, precargar el campo es invisible
   * y parece que el botón no hizo nada (defecto real, encontrado probando en vivo).
   */
  resolver(pendiente: IdentificadorPendiente): void {
    this.avisoExito.set(null);
    this.errorEnvio.set(null);
    this.conflicto.set(null);
    const sugerido = this.configuraciones().find((c) => c.cedula === pendiente.cedulaSugerida?.trim());
    this.form.patchValue({
      identificadorDispositivo: pendiente.identificadorDispositivo,
      empleadoId: sugerido?.empleadoId ?? 0,
    });
    this.zonaDeAsignacion()?.nativeElement.scrollIntoView({ block: 'start', behavior: 'smooth' });
  }

  asignar(): void {
    if (this.enviando()) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorEnvio.set('Seleccione un empleado y digite el identificador de dispositivo.');
      return;
    }
    const { identificadorDispositivo, empleadoId } = this.form.getRawValue();
    this.enviando.set(true);
    this.errorEnvio.set(null);
    this.avisoExito.set(null);
    this.conflicto.set(null);

    this.api.asignar(identificadorDispositivo, empleadoId).subscribe({
      next: (r) => this.trasAsignar(r),
      error: (e: unknown) => {
        this.enviando.set(false);
        if (codigoDeError(e) === 'IDENTIFICADOR_YA_ASOCIADO') {
          this.conflicto.set({ identificadorDispositivo, empleadoId });
        }
        this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo asignar el identificador.');
      },
    });
  }

  /** FA-02 · reasignación deliberada, sobre el mismo par que acaba de rechazar FE-01. */
  reasignarDeTodosModos(): void {
    const c = this.conflicto();
    if (!c || this.enviando()) return;
    this.enviando.set(true);
    this.errorEnvio.set(null);

    this.api.reasignar(c.identificadorDispositivo, c.empleadoId).subscribe({
      next: (r) => this.trasAsignar(r),
      error: (e: unknown) => {
        this.enviando.set(false);
        this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo reasignar el identificador.');
      },
    });
  }

  private trasAsignar(r: ResultadoDeAsignacion): void {
    this.enviando.set(false);
    this.conflicto.set(null);
    this.form.reset({ empleadoId: 0, identificadorDispositivo: '' });
    this.avisoExito.set(
        r.eventosReprocesados > 0
          ? `Identificador asignado: ${r.eventosReprocesados} evento(s) pendiente(s) se incorporaron como marcaciones.`
          : 'Identificador asignado.');
    this.cargar();
  }
}
