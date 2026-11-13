import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import { ETIQUETAS_TIPO_CONTRATO, TIPOS_DE_CONTRATO, TipoContrato } from '../../../nucleo/contratos';
import { guardarArchivo } from '../../../nucleo/descargas';
import {
  CampoDePlantilla,
  PlantillaDeContrato,
  PlantillasDeContrato as PlantillasApi,
} from '../../../nucleo/plantillas';

/**
 * CU-036 · Administrar plantillas de contrato (DEC-202).
 *
 * La plantilla es un Word con marcas `{{codigo}}`. La lista de campos
 * disponibles está en la misma pantalla para copiarlos tal cual: una marca mal
 * escrita rechaza la plantilla (FE-01) y el mensaje dice cuál.
 *
 * Sin diseño de Figma, mismo patrón que `TiposDeDocumento`. RN-19: no hay
 * «eliminar», solo «Desactivar» (FA-01); corregir el texto es subir una
 * versión nueva (FA-02), y los contratos ya generados siguen apuntando a la
 * versión con que se hicieron.
 */
@Component({
  selector: 'recuca-plantillas-de-contrato',
  imports: [DatePipe, DialogoConfirmacion],
  templateUrl: './plantillas-de-contrato.html',
  styleUrl: './plantillas-de-contrato.scss',
})
export class PlantillasDeContrato implements OnInit {
  private readonly api = inject(PlantillasApi);

  readonly tipos = TIPOS_DE_CONTRATO;
  readonly etiquetaTipo = ETIQUETAS_TIPO_CONTRATO;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly aviso = signal<string | null>(null);
  readonly plantillas = signal<PlantillaDeContrato[]>([]);
  readonly campos = signal<CampoDePlantilla[]>([]);
  readonly camposDelEmpleado = computed(() => this.campos().filter((c) => c.origen === 'EMPLEADO'));
  readonly camposDelContrato = computed(() => this.campos().filter((c) => c.origen === 'CONTRATO'));

  // Formulario de plantilla nueva.
  readonly creando = signal(false);
  readonly nombre = signal('');
  readonly tipo = signal<TipoContrato | ''>('');
  readonly archivo = signal<File | null>(null);
  readonly enviando = signal(false);
  readonly errorDelFormulario = signal<string | null>(null);

  readonly versionando = signal<number | null>(null);
  readonly desactivando = signal<PlantillaDeContrato | null>(null);

  ngOnInit(): void {
    this.cargar();
    this.api.campos().subscribe({ next: (c) => this.campos.set(c), error: () => undefined });
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.listar().subscribe({
      next: (p) => {
        this.plantillas.set(p);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  abrirCreacion(): void {
    this.creando.set(true);
    this.nombre.set('');
    this.tipo.set('');
    this.archivo.set(null);
    this.errorDelFormulario.set(null);
  }

  cerrarCreacion(): void {
    this.creando.set(false);
  }

  elegirArchivo(evento: Event): void {
    this.archivo.set((evento.target as HTMLInputElement).files?.[0] ?? null);
  }

  crear(): void {
    if (this.enviando()) return;
    const nombre = this.nombre().trim();
    const tipo = this.tipo();
    const archivo = this.archivo();
    if (!nombre || !tipo || !archivo) {
      this.errorDelFormulario.set('El nombre, el tipo de contrato y el archivo de Word son obligatorios.');
      return;
    }
    this.enviando.set(true);
    this.errorDelFormulario.set(null);
    this.api.crear(nombre, tipo, archivo).subscribe({
      next: (p) => {
        this.enviando.set(false);
        this.creando.set(false);
        this.aviso.set(`Plantilla «${p.nombre}» creada con ${p.versionVigente.campos.length} campo(s).`);
        this.cargar();
      },
      error: (e: Error) => {
        this.enviando.set(false);
        this.errorDelFormulario.set(e.message);
      },
    });
  }

  /** FA-02 · el input de archivo de la fila dispara la carga apenas se elige. */
  subirVersion(plantilla: PlantillaDeContrato, evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const archivo = input.files?.[0];
    input.value = '';
    if (!archivo || this.versionando() !== null) return;
    this.versionando.set(plantilla.id);
    this.aviso.set(null);
    this.error.set(null);
    this.api.nuevaVersion(plantilla.id, archivo).subscribe({
      next: (p) => {
        this.versionando.set(null);
        this.aviso.set(`«${p.nombre}» quedó en la versión ${p.versionVigente.numero}.`);
        this.cargar();
      },
      error: (e: Error) => {
        this.versionando.set(null);
        this.error.set(e.message);
      },
    });
  }

  descargar(plantilla: PlantillaDeContrato): void {
    this.api.descargarVersion(plantilla.versionVigente.id).subscribe({
      next: ({ archivo, nombre }) => guardarArchivo(archivo, nombre),
      error: (e: Error) => this.error.set(e.message),
    });
  }

  abrirDesactivacion(plantilla: PlantillaDeContrato): void {
    this.desactivando.set(plantilla);
  }

  cerrarDesactivacion(): void {
    this.desactivando.set(null);
  }

  confirmarDesactivacion(): void {
    const p = this.desactivando();
    if (!p || this.enviando()) return;
    this.enviando.set(true);
    this.api.desactivar(p.id).subscribe({
      next: () => {
        this.enviando.set(false);
        this.desactivando.set(null);
        this.aviso.set(`«${p.nombre}» se desactivó. Los contratos ya generados con ella no cambian.`);
        this.cargar();
      },
      error: (e: Error) => {
        this.enviando.set(false);
        this.desactivando.set(null);
        this.error.set(e.message);
      },
    });
  }

  marca(codigo: string): string {
    return `{{${codigo}}}`;
  }
}
