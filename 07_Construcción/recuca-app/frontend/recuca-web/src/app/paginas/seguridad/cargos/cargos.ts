import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { FilaDeCargo } from '../../../nucleo/empleados';
import { CatalogosAdmin } from '../../../nucleo/catalogos-admin';

/**
 * CU-131 · Administrar el catálogo de cargos.
 *
 * Sin diseño en Figma para esta pantalla (solo existe para el listado de
 * catálogos paramétricos, captura 17, con un botón «Catálogo de cargos» que
 * saltaría aquí). Sigue el patrón ya construido: tabla con `.tabla` de
 * `_base.scss` (como el listado de empleados) y el diálogo propio (DEC-114)
 * para crear y editar, con dos campos nada más.
 *
 * **RN-19: nunca se elimina.** «Desactivar» retira el cargo de los
 * seleccionables de CU-007 sin afectar a quien ya lo tiene (FA-01); «Reactivar»
 * lo devuelve (DEC-079). El servidor tampoco ofrece `DELETE` — ni siquiera el
 * rol de la aplicación tiene ese privilegio sobre la tabla.
 */
@Component({
  selector: 'recuca-cargos',
  imports: [ReactiveFormsModule, DialogoConfirmacion],
  templateUrl: './cargos.html',
  styleUrl: './cargos.scss',
})
export class Cargos implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(CatalogosAdmin);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly cargos = signal<FilaDeCargo[]>([]);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    areaDependencia: ['', Validators.required],
  });

  /** `null`: diálogo cerrado. Un id: editando ese cargo. `'nuevo'`: creando. */
  readonly editando = signal<number | 'nuevo' | null>(null);
  readonly enviando = signal(false);
  readonly errorDelDialogo = signal<string | null>(null);

  readonly dialogoAbierto = computed(() => this.editando() !== null);
  readonly esCreacion = computed(() => this.editando() === 'nuevo');

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.cargos().subscribe({
      next: (c) => {
        this.cargos.set(c);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  abrirCreacion(): void {
    this.form.reset({ nombre: '', areaDependencia: '' });
    this.errorDelDialogo.set(null);
    this.editando.set('nuevo');
  }

  abrirEdicion(c: FilaDeCargo): void {
    this.form.reset({ nombre: c.nombre, areaDependencia: c.areaDependencia });
    this.errorDelDialogo.set(null);
    this.editando.set(c.id);
  }

  cerrarDialogo(): void {
    if (this.enviando()) return;
    this.editando.set(null);
    this.errorDelDialogo.set(null);
  }

  guardar(): void {
    if (this.enviando()) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const id = this.editando();
    if (id === null) return;

    this.enviando.set(true);
    this.errorDelDialogo.set(null);
    const { nombre, areaDependencia } = this.form.getRawValue();

    const peticion = id === 'nuevo'
      ? this.api.crearCargo(nombre, areaDependencia)
      : this.api.modificarCargo(id, nombre, areaDependencia);

    peticion.subscribe({
      next: () => {
        this.enviando.set(false);
        this.editando.set(null);
        this.cargar();
      },
      error: (e: Error) => {
        this.enviando.set(false);
        // El mensaje ya viene traducido del servidor (TraduccionDeRestricciones,
        // p. ej. «Ya existe un cargo con ese nombre (CU-131 FE-01)»): no hace
        // falta interpretar el código de la restricción aquí (DEC-110).
        this.errorDelDialogo.set(e.message);
      },
    });
  }

  cambiarEstado(c: FilaDeCargo): void {
    const accion = c.estado === 'ACTIVO' ? this.api.desactivarCargo(c.id) : this.api.reactivarCargo(c.id);
    this.error.set(null);
    accion.subscribe({
      next: () => this.cargar(),
      error: (e: Error) => this.error.set(e.message),
    });
  }
}
