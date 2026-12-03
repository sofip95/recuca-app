import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { FilaDeValor } from '../../../nucleo/empleados';
import { CatalogosAdmin, FilaDeCatalogo, agruparCatalogosPorModulo } from '../../../nucleo/catalogos-admin';

/**
 * CU-132 · Administrar los catálogos paramétricos.
 *
 * **DEC-080: administra los DIEZ catálogos de la tabla, no nueve.** Ocho son del
 * perfil sociodemográfico y uno es de turnos (M02, RF-EMP-13/15); el décimo,
 * `ESTADO_CAMBIO_SGSST`, es de M10 (SG-SST) y comparte el mismo mecanismo
 * genérico (DEC-027). La condición de DEC-080 es que la pantalla **agrupe y
 * señale a qué módulo pertenece cada uno**, para que quien administre los del
 * perfil sociodemográfico vea que ese no es de aquí antes de tocarlo — es
 * justo lo que hace `grupos()`.
 *
 * Sigue el patrón visual de la captura 17 (chips agrupados arriba, tabla del
 * catálogo elegido debajo), con dos diferencias porque el backend no da esos
 * datos: sin columna «Última modificación» y sin el conteo total de empleados
 * en el subtítulo (`FilaDeValor` no trae ninguna de las dos).
 */
@Component({
  selector: 'recuca-catalogos',
  imports: [ReactiveFormsModule, DialogoConfirmacion],
  templateUrl: './catalogos.html',
  styleUrl: './catalogos.scss',
})
export class Catalogos implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(CatalogosAdmin);

  readonly cargandoCatalogos = signal(true);
  readonly error = signal<string | null>(null);
  readonly catalogos = signal<FilaDeCatalogo[]>([]);

  readonly seleccionado = signal<string | null>(null);
  readonly cargandoValores = signal(false);
  readonly valores = signal<FilaDeValor[]>([]);
  readonly advertenciaDeLaUltimaAccion = signal<string | null>(null);

  readonly catalogoActual = computed(() =>
    this.catalogos().find((c) => c.codigo === this.seleccionado()) ?? null,
  );

  /**
   * Los catálogos, agrupados en «de este módulo» y «de otros módulos» —la
   * condición de DEC-080—. La pertenencia a M02 se decide por el conjunto
   * cerrado de nueve códigos que la ficha del empleado ya conoce
   * (`CatalogosAdmin.codigosDeM02`); cualquier código que no esté ahí es de
   * otro módulo, sin necesidad de que el backend diga cuál.
   */
  readonly grupos = computed(() => agruparCatalogosPorModulo(this.catalogos(), this.api.codigosDeM02));

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    // `type="text" inputmode="numeric"`, no `type="number"` (DEC-111): un
    // patrón exige dígitos y evita el defecto que dejó CU-007 con
    // NumberValueAccessor.
    orden: ['1', [Validators.required, Validators.pattern(/^\d+$/)]],
  });

  readonly editando = signal<number | 'nuevo' | null>(null);
  readonly enviando = signal(false);
  readonly errorDelDialogo = signal<string | null>(null);

  readonly dialogoAbierto = computed(() => this.editando() !== null);
  readonly esCreacion = computed(() => this.editando() === 'nuevo');

  ngOnInit(): void {
    this.cargarCatalogos();
  }

  cargarCatalogos(): void {
    this.cargandoCatalogos.set(true);
    this.error.set(null);
    this.api.catalogos().subscribe({
      next: (c) => {
        this.catalogos.set(c);
        this.cargandoCatalogos.set(false);
        // Al abrir, o si el elegido ya no está en la lista recargada, el primero.
        const sigueExistiendo = c.some((x) => x.codigo === this.seleccionado());
        if (!sigueExistiendo) this.elegir(c[0]?.codigo ?? null);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargandoCatalogos.set(false);
      },
    });
  }

  elegir(codigo: string | null): void {
    this.seleccionado.set(codigo);
    this.advertenciaDeLaUltimaAccion.set(null);
    if (codigo === null) {
      this.valores.set([]);
      return;
    }
    this.cargandoValores.set(true);
    this.api.valoresDeCatalogo(codigo).subscribe({
      next: (v) => {
        this.valores.set(v);
        this.cargandoValores.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargandoValores.set(false);
      },
    });
  }

  abrirCreacion(): void {
    const siguienteOrden = this.valores().reduce((m, v) => Math.max(m, v.orden), 0) + 1;
    this.form.reset({ nombre: '', orden: String(siguienteOrden) });
    this.errorDelDialogo.set(null);
    this.editando.set('nuevo');
  }

  abrirEdicion(v: FilaDeValor): void {
    this.form.reset({ nombre: v.nombre, orden: String(v.orden) });
    this.errorDelDialogo.set(null);
    this.editando.set(v.id);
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
    const codigo = this.seleccionado();
    if (id === null || codigo === null) return;

    this.enviando.set(true);
    this.errorDelDialogo.set(null);
    const { nombre, orden } = this.form.getRawValue();
    const ordenNumero = Number(orden);

    const peticion = id === 'nuevo'
      ? this.api.crearValor(codigo, nombre, ordenNumero)
      : this.api.modificarValor(id, nombre, ordenNumero);

    peticion.subscribe({
      next: () => {
        this.enviando.set(false);
        this.editando.set(null);
        this.recargarValoresYCatalogos();
      },
      error: (e: Error) => {
        this.enviando.set(false);
        // El mensaje ya viene traducido del servidor (DEC-110).
        this.errorDelDialogo.set(e.message);
      },
    });
  }

  cambiarEstado(v: FilaDeValor): void {
    this.error.set(null);
    this.advertenciaDeLaUltimaAccion.set(null);
    if (v.estado === 'ACTIVO') {
      this.api.desactivarValor(v.id).subscribe({
        next: (r) => {
          this.advertenciaDeLaUltimaAccion.set(r.advertencia);
          this.recargarValoresYCatalogos();
        },
        error: (e: Error) => this.error.set(e.message),
      });
    } else {
      this.api.reactivarValor(v.id).subscribe({
        next: () => this.recargarValoresYCatalogos(),
        error: (e: Error) => this.error.set(e.message),
      });
    }
  }

  private recargarValoresYCatalogos(): void {
    const codigo = this.seleccionado();
    if (codigo !== null) {
      this.api.valoresDeCatalogo(codigo).subscribe({ next: (v) => this.valores.set(v), error: () => undefined });
    }
    // El conteo de «valores activos» de la lista de catálogos también cambió.
    this.api.catalogos().subscribe({ next: (c) => this.catalogos.set(c), error: () => undefined });
  }
}
