import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { Biblioteca, BibliotecaDocumental } from '../../../nucleo/biblioteca';

/**
 * CU-107 · Crear un submódulo de tipo biblioteca.
 *
 * Mismo patrón que `Cargos` (CU-131): tabla con `.tabla` de `_base.scss` y el
 * diálogo propio (DEC-114) para crear y renombrar. «Abrir» entra a la carpeta
 * raíz de la biblioteca (CU-108 paso 2), que es su propia pantalla
 * (`ExplorarCarpeta`) porque navegar un árbol no cabe en una fila de tabla.
 *
 * **RN-19: nunca se elimina.** «Desactivar» saca la biblioteca del menú sin
 * tocar su contenido (FA-02); «Reactivar» la devuelve.
 */
@Component({
  selector: 'recuca-listado-de-bibliotecas',
  imports: [ReactiveFormsModule, DialogoConfirmacion],
  templateUrl: './listado-de-bibliotecas.html',
  styleUrl: './listado-de-bibliotecas.scss',
})
export class ListadoDeBibliotecas implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(BibliotecaDocumental);
  private readonly router = inject(Router);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly bibliotecas = signal<Biblioteca[]>([]);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    descripcion: [''],
  });

  /** `null`: diálogo cerrado. Un id: renombrando esa biblioteca. `'nuevo'`: creando. */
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
    this.api.listarBibliotecas().subscribe({
      next: (b) => {
        this.bibliotecas.set(b);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  abrir(b: Biblioteca): void {
    if (b.carpetaRaizId == null) return;
    void this.router.navigate(['/biblioteca/carpetas', b.carpetaRaizId]);
  }

  abrirCreacion(): void {
    this.form.reset({ nombre: '', descripcion: '' });
    this.errorDelDialogo.set(null);
    this.editando.set('nuevo');
  }

  abrirEdicion(b: Biblioteca): void {
    this.form.reset({ nombre: b.nombre, descripcion: b.descripcion ?? '' });
    this.errorDelDialogo.set(null);
    this.editando.set(b.id);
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
    const { nombre, descripcion } = this.form.getRawValue();

    // CU-107 FA-01: renombrar solo toca el nombre, la descripción no viaja
    // en esa ruta (el servidor no la pide ni la cambia).
    const peticion = id === 'nuevo'
      ? this.api.crearBiblioteca(nombre, descripcion || null)
      : this.api.renombrarBiblioteca(id, nombre);

    peticion.subscribe({
      next: () => {
        this.enviando.set(false);
        this.editando.set(null);
        this.cargar();
      },
      error: (e: Error) => {
        this.enviando.set(false);
        this.errorDelDialogo.set(e.message);
      },
    });
  }

  cambiarEstado(b: Biblioteca): void {
    const accion = b.estado === 'ACTIVO' ? this.api.desactivarBiblioteca(b.id) : this.api.reactivarBiblioteca(b.id);
    this.error.set(null);
    accion.subscribe({
      next: () => this.cargar(),
      error: (e: Error) => this.error.set(e.message),
    });
  }
}
