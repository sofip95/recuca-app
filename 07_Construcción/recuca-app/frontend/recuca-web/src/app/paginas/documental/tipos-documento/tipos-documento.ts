import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { Empleados, FilaDeCargo } from '../../../nucleo/empleados';
import {
  FORMATOS_ADMITIDOS,
  FilaDeTipoDocumento,
  FormatoDeArchivo,
  Obligatoriedad,
  TiposDeDocumentoAdmin,
} from '../../../nucleo/documental';

/**
 * CU-020 · Configurar el catálogo de tipos de documento.
 *
 * Sin diseño de Figma (no llegó a capturarse antes de este ciclo): sigue el
 * patrón ya construido en `Cargos`/`Catalogos` — tabla de `_base.scss` y el
 * diálogo propio (DEC-114) para crear/editar.
 *
 * **RN-19:** «Desactivar» retira el tipo de las opciones de carga nueva
 * (CU-021) sin afectar los documentos ya cargados bajo él (FA-01). No hay
 * «eliminar».
 *
 * **CU-020 FA-03:** un tipo condicionado conserva la referencia a un cargo ya
 * desactivado. Por eso la lista de cargos para elegir viene de
 * `Empleados.cargosTodos()` (activos e inactivos), no de `/seleccionables`:
 * si un cargo desactivado ya exige el tipo, tiene que seguir viéndose marcado.
 */
@Component({
  selector: 'recuca-tipos-documento',
  imports: [ReactiveFormsModule, DialogoConfirmacion],
  templateUrl: './tipos-documento.html',
  styleUrl: './tipos-documento.scss',
})
export class TiposDeDocumento implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(TiposDeDocumentoAdmin);
  private readonly empleados = inject(Empleados);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly tipos = signal<FilaDeTipoDocumento[]>([]);
  readonly cargos = signal<FilaDeCargo[]>([]);

  readonly formatos = FORMATOS_ADMITIDOS;

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    obligatoriedad: ['OBLIGATORIO' as Obligatoriedad, Validators.required],
  });

  readonly formatosSeleccionados = signal<Set<FormatoDeArchivo>>(new Set());
  readonly cargosSeleccionados = signal<Set<number>>(new Set());

  readonly esCondicionado = computed(() => this.form.controls.obligatoriedad.value === 'CONDICIONADO_AL_CARGO');

  readonly editando = signal<number | 'nuevo' | null>(null);
  readonly enviando = signal(false);
  readonly errorDelDialogo = signal<string | null>(null);

  readonly dialogoAbierto = computed(() => this.editando() !== null);
  readonly esCreacion = computed(() => this.editando() === 'nuevo');

  ngOnInit(): void {
    this.cargar();
    this.empleados.cargosTodos().subscribe({ next: (c) => this.cargos.set(c), error: () => undefined });
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.listar().subscribe({
      next: (t) => {
        this.tipos.set(t);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  /**
   * Campo de flecha, no método de prototipo: se pasa como referencia a
   * `Array.map` en la plantilla (`t.cargosQueExigen.map(nombreDeCargo)`), y un
   * método normal perdería el `this` al invocarse así.
   */
  readonly nombreDeCargo = (id: number): string => {
    return this.cargos().find((c) => c.id === id)?.nombre ?? `Cargo #${id}`;
  };

  abrirCreacion(): void {
    this.form.reset({ nombre: '', obligatoriedad: 'OBLIGATORIO' });
    this.formatosSeleccionados.set(new Set());
    this.cargosSeleccionados.set(new Set());
    this.errorDelDialogo.set(null);
    this.editando.set('nuevo');
  }

  abrirEdicion(t: FilaDeTipoDocumento): void {
    this.form.reset({ nombre: t.nombre, obligatoriedad: t.obligatoriedad });
    this.formatosSeleccionados.set(new Set(t.formatosAdmitidos));
    this.cargosSeleccionados.set(new Set(t.cargosQueExigen));
    this.errorDelDialogo.set(null);
    this.editando.set(t.id);
  }

  cerrarDialogo(): void {
    if (this.enviando()) return;
    this.editando.set(null);
    this.errorDelDialogo.set(null);
  }

  alternarFormato(formato: FormatoDeArchivo): void {
    const actual = new Set(this.formatosSeleccionados());
    if (actual.has(formato)) actual.delete(formato);
    else actual.add(formato);
    this.formatosSeleccionados.set(actual);
  }

  alternarCargo(id: number): void {
    const actual = new Set(this.cargosSeleccionados());
    if (actual.has(id)) actual.delete(id);
    else actual.add(id);
    this.cargosSeleccionados.set(actual);
  }

  guardar(): void {
    if (this.enviando()) return;
    if (this.form.invalid || this.formatosSeleccionados().size === 0) {
      this.form.markAllAsTouched();
      if (this.formatosSeleccionados().size === 0) {
        this.errorDelDialogo.set('Debe admitir al menos un formato de archivo (CU-020 paso 7).');
      }
      return;
    }
    const id = this.editando();
    if (id === null) return;

    this.enviando.set(true);
    this.errorDelDialogo.set(null);
    const { nombre, obligatoriedad } = this.form.getRawValue();
    const formatosAdmitidos = [...this.formatosSeleccionados()];
    const cargosQueExigen = this.esCondicionado() ? [...this.cargosSeleccionados()] : [];

    const peticion = id === 'nuevo'
      ? this.api.crear(nombre, obligatoriedad, formatosAdmitidos, cargosQueExigen)
      : this.api.editar(id, nombre, obligatoriedad, formatosAdmitidos, cargosQueExigen);

    peticion.subscribe({
      next: () => {
        this.enviando.set(false);
        this.editando.set(null);
        this.cargar();
      },
      error: (e: Error) => {
        this.enviando.set(false);
        // El mensaje ya viene traducido del servidor (DEC-110).
        this.errorDelDialogo.set(e.message);
      },
    });
  }

  cambiarEstado(t: FilaDeTipoDocumento): void {
    const accion = t.estado === 'ACTIVO' ? this.api.desactivar(t.id) : this.api.reactivar(t.id);
    this.error.set(null);
    accion.subscribe({
      next: () => this.cargar(),
      error: (e: Error) => this.error.set(e.message),
    });
  }
}
