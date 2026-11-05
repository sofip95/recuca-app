import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import {
  ArchivoResumen,
  BibliotecaDocumental,
  Carpeta,
  ContenidoDeCarpeta,
  Version,
} from '../../../nucleo/biblioteca';
import { guardarArchivo } from '../../../nucleo/descargas';
import { creaEstadoDeCarga } from '../../../nucleo/estado-de-carga';

/**
 * CU-108 (navegar, crear subcarpetas, retirar, restaurar), CU-109 (subir,
 * descargar) y CU-110 (historial de versiones, restaurar).
 *
 * Lee el `:id` con `paramMap`, no con `snapshot` (DEC-131): entrar a una
 * subcarpeta navega a esta misma ruta con otro id, y el router reutiliza el
 * componente en vez de recrearlo.
 *
 * **No construido en esta tanda:** exportar/importar una estructura
 * comprimida (CU-109 FA-03/FA-04, ni el backend lo tiene todavía). Ver
 * `GestionarArchivos` en el backend para el porqué.
 */
@Component({
  selector: 'recuca-explorar-carpeta',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, DialogoConfirmacion],
  templateUrl: './explorar-carpeta.html',
  styleUrl: './explorar-carpeta.scss',
})
export class ExplorarCarpeta implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(BibliotecaDocumental);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly carpetaId = signal<number | null>(null);
  private readonly estado = creaEstadoDeCarga();
  readonly cargando = this.estado.cargando;
  readonly error = this.estado.error;
  readonly contenido = signal<ContenidoDeCarpeta | null>(null);
  readonly incluirRetiradas = signal(false);

  readonly formSubcarpeta = this.fb.nonNullable.group({ nombre: ['', Validators.required] });
  readonly creandoSubcarpeta = signal(false);
  readonly errorSubcarpeta = signal<string | null>(null);

  readonly subiendoArchivo = signal(false);
  readonly errorDeSubida = signal<string | null>(null);

  /** `null`: sin panel de versiones abierto. Un id: el archivo cuyas versiones se muestran. */
  readonly archivoDeVersionesAbierto = signal<number | null>(null);
  readonly versiones = signal<Version[]>([]);
  readonly cargandoVersiones = signal(false);
  readonly restaurando = signal(false);

  /** `null`: diálogo de retiro cerrado. */
  readonly carpetaARetirar = signal<Carpeta | null>(null);
  readonly conteoParaRetiro = signal<number | null>(null);
  readonly errorDeRetiro = signal<string | null>(null);
  readonly retirando = signal(false);

  /** CU-108 FA-03 · restaurar a la vista una subcarpeta antes retirada. */
  readonly restaurandoCarpeta = signal(false);

  /** CU-108 FA-01 · destinos posibles para mover la carpeta actual (vacío si es la raíz: no se mueve). */
  readonly destinosParaMover = signal<Carpeta[]>([]);
  readonly formMover = this.fb.nonNullable.group({ destino: [0] });
  readonly moviendo = signal(false);
  readonly errorDeMovimiento = signal<string | null>(null);

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.carpetaId.set(Number.isInteger(id) && id > 0 ? id : null);
      // Nada de la carpeta anterior sigue en pantalla (DEC-131).
      this.incluirRetiradas.set(false);
      this.archivoDeVersionesAbierto.set(null);
      this.formSubcarpeta.reset({ nombre: '' });
      this.errorSubcarpeta.set(null);
      this.errorDeSubida.set(null);
      this.cargar();
    });
  }

  cargar(): void {
    const id = this.carpetaId();
    if (id === null) {
      this.error.set('Identificador de carpeta inválido.');
      this.cargando.set(false);
      return;
    }
    // El token descarta una respuesta vieja si para cuando llega ya no
    // coincide (hallazgo de revisión, este componente se reutiliza al
    // navegar entre carpetas — DEC-131 — y sin esto una respuesta lenta de
    // la carpeta anterior podía sobreescribir la carpeta nueva ya en pantalla).
    const token = this.estado.empezar();
    this.api.contenidoDeCarpeta(id, this.incluirRetiradas()).subscribe({
      next: (c) => {
        if (!this.estado.vigente(token)) return;
        this.contenido.set(c);
        this.estado.terminar(token);
        this.cargarDestinosParaMover(c, token);
      },
      error: (e: unknown) => this.estado.marcarError(token, e, 'No se pudo cargar la carpeta.'),
    });
  }

  /**
   * CU-108 FA-01 · la raíz no se mueve (no tiene padre); las demás pueden ir a
   * cualquier carpeta visible de la misma biblioteca, salvo ella misma y sus
   * propias descendientes (el servidor rechaza el ciclo igual, FE-02, pero no
   * tiene sentido ofrecer en la lista una opción que siempre se va a rechazar).
   */
  private cargarDestinosParaMover(c: ContenidoDeCarpeta, token: number): void {
    this.errorDeMovimiento.set(null);
    this.formMover.reset({ destino: 0 });
    // Se limpia antes de pedir la lista nueva: este componente se reutiliza al
    // navegar entre carpetas (DEC-131), así que sin esto la lista de la
    // carpeta anterior —de otra biblioteca incluso— quedaba visible hasta que
    // la petición nueva resolviera, o para siempre si fallaba (hallazgo de
    // revisión).
    this.destinosParaMover.set([]);
    if (c.carpeta.carpetaPadreId === null) {
      return;
    }
    this.api.carpetasDe(c.carpeta.bibliotecaId).subscribe({
      next: (todas) => {
        if (!this.estado.vigente(token)) return;
        const excluidas = this.idYDescendientes(c.carpeta.id, todas);
        this.destinosParaMover.set(todas.filter((carpeta) => !excluidas.has(carpeta.id)));
      },
      error: (e: Error) => {
        if (!this.estado.vigente(token)) return;
        this.errorDeMovimiento.set(e.message);
      },
    });
  }

  private idYDescendientes(id: number, todas: Carpeta[]): Set<number> {
    const excluidas = new Set<number>([id]);
    let crecio = true;
    while (crecio) {
      crecio = false;
      for (const carpeta of todas) {
        if (carpeta.carpetaPadreId !== null && excluidas.has(carpeta.carpetaPadreId) && !excluidas.has(carpeta.id)) {
          excluidas.add(carpeta.id);
          crecio = true;
        }
      }
    }
    return excluidas;
  }

  moverCarpetaActual(): void {
    const c = this.contenido();
    if (c === null || this.moviendo()) return;
    const destino = this.formMover.getRawValue().destino;
    if (!destino) {
      this.errorDeMovimiento.set('Seleccione a qué carpeta mover.');
      return;
    }
    this.moviendo.set(true);
    this.errorDeMovimiento.set(null);
    this.api.moverCarpeta(c.carpeta.id, destino).subscribe({
      next: () => {
        this.moviendo.set(false);
        this.cargar();
      },
      error: (e: Error) => {
        this.moviendo.set(false);
        this.errorDeMovimiento.set(e.message);
      },
    });
  }

  alternarIncluirRetiradas(): void {
    this.incluirRetiradas.update((v) => !v);
    this.cargar();
  }

  navegarA(id: number): void {
    void this.router.navigate(['/biblioteca/carpetas', id]);
  }

  irABibliotecas(): void {
    void this.router.navigate(['/biblioteca']);
  }

  crearSubcarpeta(): void {
    const c = this.contenido();
    if (c === null || this.creandoSubcarpeta()) return;
    if (this.formSubcarpeta.invalid) {
      this.formSubcarpeta.markAllAsTouched();
      return;
    }
    this.creandoSubcarpeta.set(true);
    this.errorSubcarpeta.set(null);
    const { nombre } = this.formSubcarpeta.getRawValue();

    this.api.crearSubcarpeta(c.carpeta.id, c.carpeta.bibliotecaId, nombre).subscribe({
      next: () => {
        this.creandoSubcarpeta.set(false);
        this.formSubcarpeta.reset({ nombre: '' });
        this.cargar();
      },
      error: (e: Error) => {
        this.creandoSubcarpeta.set(false);
        this.errorSubcarpeta.set(e.message);
      },
    });
  }

  // ------------------------------------------------------------------
  // CU-108 FA-02 · retirar una subcarpeta de la vista
  // ------------------------------------------------------------------

  pedirRetiro(subcarpeta: Carpeta): void {
    this.carpetaARetirar.set(subcarpeta);
    this.conteoParaRetiro.set(null);
    this.errorDeRetiro.set(null);
    this.api.conteoDeArchivos(subcarpeta.id).subscribe({
      next: (n) => {
        // Descarta la respuesta si entretanto se pidió retirar otra carpeta
        // (hallazgo de revisión).
        if (this.carpetaARetirar()?.id !== subcarpeta.id) return;
        this.conteoParaRetiro.set(n);
      },
      error: (e: Error) => {
        if (this.carpetaARetirar()?.id !== subcarpeta.id) return;
        // Sin esto (hallazgo de revisión), un fallo aquí dejaba el diálogo
        // atascado en «Calculando…» para siempre: conteoParaRetiro nunca
        // salía de null, y con él el botón Confirmar deshabilitado sin
        // ningún mensaje ni forma de reintentar salvo Cancelar.
        this.errorDeRetiro.set(e.message);
      },
    });
  }

  cancelarRetiro(): void {
    if (this.retirando()) return;
    this.carpetaARetirar.set(null);
  }

  confirmarRetiro(): void {
    const c = this.carpetaARetirar();
    if (c === null || this.retirando()) return;
    this.retirando.set(true);
    this.api.retirarCarpeta(c.id).subscribe({
      next: () => {
        this.retirando.set(false);
        this.carpetaARetirar.set(null);
        this.cargar();
      },
      error: (e: Error) => {
        this.retirando.set(false);
        this.error.set(e.message);
        this.carpetaARetirar.set(null);
      },
    });
  }

  /**
   * CU-108 FA-03 · restaurar a la vista una subcarpeta antes retirada. Sin
   * diálogo de confirmación, mismo criterio que restaurar una versión de
   * archivo (CU-110 FA-02): no hay nada que advertir, el contenido nunca
   * dejó de existir (RN-19), solo vuelve a quedar visible.
   */
  restaurarCarpeta(subcarpeta: Carpeta): void {
    if (this.restaurandoCarpeta()) return;
    this.restaurandoCarpeta.set(true);
    this.api.restaurarCarpeta(subcarpeta.id).subscribe({
      next: () => {
        this.restaurandoCarpeta.set(false);
        this.cargar();
      },
      error: (e: Error) => {
        this.restaurandoCarpeta.set(false);
        this.error.set(e.message);
      },
    });
  }

  // ------------------------------------------------------------------
  // CU-109 · subir y descargar
  // ------------------------------------------------------------------

  subirArchivo(entrada: HTMLInputElement): void {
    const c = this.contenido();
    const archivo = entrada.files?.item(0) ?? null;
    if (c === null || archivo === null || this.subiendoArchivo()) return;

    this.subiendoArchivo.set(true);
    this.errorDeSubida.set(null);
    this.api.subirArchivo(c.carpeta.id, archivo).subscribe({
      next: (resultado) => {
        this.subiendoArchivo.set(false);
        entrada.value = '';
        this.cargar();
        // Si el panel de versiones de ESTE archivo ya estaba abierto (FA-01,
        // subir de nuevo el mismo nombre), se refresca también: sin esto, la
        // tabla anidada se queda con la versión anterior hasta que alguien la
        // cierra y la vuelve a abrir (defecto real, encontrado probando en vivo).
        if (this.archivoDeVersionesAbierto() === resultado.archivoId) {
          this.api.versiones(resultado.archivoId).subscribe((v) => this.versiones.set(v));
        }
      },
      error: (e: Error) => {
        this.subiendoArchivo.set(false);
        this.errorDeSubida.set(e.message);
      },
    });
  }

  descargar(archivo: ArchivoResumen): void {
    this.api.descargar(archivo.id).subscribe({
      next: (d) => guardarArchivo(d.archivo, d.nombre),
      error: (e: Error) => this.error.set(e.message),
    });
  }

  // ------------------------------------------------------------------
  // CU-110 · historial de versiones
  // ------------------------------------------------------------------

  alternarVersiones(archivo: ArchivoResumen): void {
    if (this.archivoDeVersionesAbierto() === archivo.id) {
      this.archivoDeVersionesAbierto.set(null);
      return;
    }
    this.archivoDeVersionesAbierto.set(archivo.id);
    this.cargandoVersiones.set(true);
    this.api.versiones(archivo.id).subscribe({
      next: (v) => {
        // Descarta la respuesta si entretanto se abrió el panel de otro
        // archivo (hallazgo de revisión).
        if (this.archivoDeVersionesAbierto() !== archivo.id) return;
        this.versiones.set(v);
        this.cargandoVersiones.set(false);
      },
      error: (e: Error) => {
        if (this.archivoDeVersionesAbierto() !== archivo.id) return;
        this.error.set(e.message);
        this.cargandoVersiones.set(false);
      },
    });
  }

  descargarVersion(archivoId: number, numero: number): void {
    this.api.descargarVersion(archivoId, numero).subscribe({
      next: (d) => guardarArchivo(d.archivo, d.nombre),
      error: (e: Error) => this.error.set(e.message),
    });
  }

  /**
   * CU-110 FA-02 · no revierte el historial, agrega una versión nueva sobre
   * el mismo archivo — por eso necesita su propio candado de «en vuelo»
   * (hallazgo de revisión): sin él, un doble clic disparaba dos POST que
   * creaban dos versiones nuevas en vez de una.
   */
  restaurar(archivoId: number, numero: number): void {
    if (this.restaurando()) return;
    this.restaurando.set(true);
    this.api.restaurarVersion(archivoId, numero).subscribe({
      next: () => {
        this.restaurando.set(false);
        this.api.versiones(archivoId).subscribe((v) => this.versiones.set(v));
        this.cargar();
      },
      error: (e: Error) => {
        this.restaurando.set(false);
        this.error.set(e.message);
      },
    });
  }
}
