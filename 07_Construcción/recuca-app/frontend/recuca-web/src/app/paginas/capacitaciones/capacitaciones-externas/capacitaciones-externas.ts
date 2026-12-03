import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CapacitacionExterna, Capacitaciones } from '../../../nucleo/capacitaciones';
import { guardarArchivo, nombreDeArchivo } from '../../../nucleo/descargas';
import { BuscadorDeEmpleados, EmpleadoElegido } from '../buscador-de-empleados';
import { PestanasDeCapacitaciones } from '../pestanas-de-capacitaciones';

/**
 * CU-081 · Registrar capacitación certificada por tercero (RF-CAP-08).
 *
 * Entidad, fecha, participantes activos y certificado: uno general, uno por
 * participante (FA-01), o ambos; quien no tiene el suyo queda con el general.
 * FA-02 · si el certificado vence (trabajo en alturas, por ejemplo), cada
 * participante tiene a mano «Cargar como documento», que abre la carga de
 * documentos de su ficha (CU-021) para que entre al control de vencimientos.
 */
@Component({
  selector: 'recuca-capacitaciones-externas',
  imports: [DatePipe, RouterLink, BuscadorDeEmpleados, PestanasDeCapacitaciones],
  templateUrl: './capacitaciones-externas.html',
  styleUrl: '../capacitaciones.scss',
})
export class CapacitacionesExternas implements OnInit {
  private readonly api = inject(Capacitaciones);

  readonly lista = signal<CapacitacionExterna[]>([]);
  readonly abierta = signal<CapacitacionExterna | null>(null);
  readonly error = signal<string | null>(null);

  readonly registrando = signal(false);
  readonly nombre = signal('');
  readonly entidad = signal('');
  readonly fecha = signal('');
  readonly participantes = signal<EmpleadoElegido[]>([]);
  readonly general = signal<File | null>(null);
  readonly individuales = signal(new Map<number, File>());
  readonly enviando = signal(false);
  readonly errorRegistro = signal<string | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.api.externas().subscribe({ next: (l) => this.lista.set(l), error: (e: Error) => this.error.set(e.message) });
  }

  abrir(id: number): void {
    this.api.externa(id).subscribe({ next: (c) => this.abierta.set(c), error: (e: Error) => this.error.set(e.message) });
  }

  agregar(e: EmpleadoElegido): void {
    this.participantes.update((l) => (l.some((x) => x.id === e.id) ? l : [...l, e]));
  }

  quitar(id: number): void {
    this.participantes.update((l) => l.filter((x) => x.id !== id));
    this.individuales.update((m) => {
      const n = new Map(m);
      n.delete(id);
      return n;
    });
  }

  ids(l: EmpleadoElegido[]): number[] {
    return l.map((e) => e.id);
  }

  elegirGeneral(input: HTMLInputElement): void {
    this.general.set(input.files?.[0] ?? null);
  }

  elegirIndividual(id: number, input: HTMLInputElement): void {
    const archivo = input.files?.[0];
    this.individuales.update((m) => {
      const n = new Map(m);
      if (archivo) n.set(id, archivo);
      else n.delete(id);
      return n;
    });
  }

  registrar(): void {
    this.errorRegistro.set(null);
    if (!this.nombre().trim() || !this.entidad().trim() || !this.fecha()) {
      this.errorRegistro.set('Complete el nombre, la entidad certificadora y la fecha.');
      return;
    }
    this.enviando.set(true);
    this.api
      .registrarExterna(
        this.nombre().trim(),
        this.entidad().trim(),
        this.fecha(),
        this.ids(this.participantes()),
        this.general(),
        this.individuales(),
      )
      .subscribe({
        next: (c) => {
          this.enviando.set(false);
          this.registrando.set(false);
          this.nombre.set('');
          this.entidad.set('');
          this.fecha.set('');
          this.participantes.set([]);
          this.general.set(null);
          this.individuales.set(new Map());
          this.abierta.set(c);
          this.cargar();
        },
        error: (e: Error) => {
          this.enviando.set(false);
          this.errorRegistro.set(e.message);
        },
      });
  }

  descargar(c: CapacitacionExterna, empleadoId: number | null): void {
    this.api.descargarCertificado(c.id, empleadoId).subscribe({
      next: (r) => {
        if (r.body) guardarArchivo(r.body, nombreDeArchivo(r.headers.get('Content-Disposition'), 'certificado'));
      },
      error: (e: Error) => this.error.set(e.message),
    });
  }
}
