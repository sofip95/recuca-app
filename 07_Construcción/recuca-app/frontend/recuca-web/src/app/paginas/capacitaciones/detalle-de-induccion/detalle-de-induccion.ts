import { DatePipe } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { Capacitaciones, DetalleDeInduccion as Detalle, PeticionCuestionario } from '../../../nucleo/capacitaciones';
import { BuscadorDeEmpleados, EmpleadoElegido } from '../buscador-de-empleados';
import { EditorDeCuestionario } from '../editor-de-cuestionario';

/**
 * CU-082 · una inducción, del lado del administrador: su enlace y estado, el
 * examen (mismo editor versionado de CU-076), los resultados con su origen
 * —presentada por el empleado o registrada a mano (FA-02)— y quiénes la
 * tienen pendiente en su periodo laboral vigente.
 */
@Component({
  selector: 'recuca-detalle-de-induccion',
  imports: [DatePipe, RouterLink, EditorDeCuestionario, BuscadorDeEmpleados],
  templateUrl: './detalle-de-induccion.html',
  styleUrl: '../capacitaciones.scss',
})
export class DetalleDeInduccion {
  private readonly api = inject(Capacitaciones);
  private readonly route = inject(ActivatedRoute);

  readonly id = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { initialValue: 0 });

  readonly detalle = signal<Detalle | null>(null);
  readonly error = signal<string | null>(null);
  readonly aviso = signal<string | null>(null);

  readonly nombre = signal('');
  readonly url = signal('');
  readonly guardandoExamen = signal(false);

  readonly elegido = signal<EmpleadoElegido | null>(null);
  readonly puntaje = signal('');
  readonly motivo = signal('');

  constructor() {
    effect(() => {
      if (this.id()) this.cargar();
    });
  }

  cargar(): void {
    this.api.induccion(this.id()).subscribe({
      next: (d) => {
        this.detalle.set(d);
        this.nombre.set(d.induccion.nombre);
        this.url.set(d.induccion.urlContenido ?? '');
      },
      error: (e: Error) => this.error.set(e.message),
    });
  }

  guardarDatos(estado?: 'ACTIVO' | 'DESACTIVADO'): void {
    const d = this.detalle();
    if (!d) return;
    this.error.set(null);
    this.api
      .modificarInduccion(this.id(), this.nombre().trim(), this.url().trim() || null, estado ?? d.induccion.estado)
      .subscribe({
        next: () => {
          this.aviso.set('Inducción guardada.');
          this.cargar();
        },
        error: (e: Error) => this.error.set(e.message),
      });
  }

  guardarExamen(p: PeticionCuestionario): void {
    this.guardandoExamen.set(true);
    this.error.set(null);
    this.api.guardarExamen(this.id(), p).subscribe({
      next: (c) => {
        this.guardandoExamen.set(false);
        this.aviso.set(`Examen guardado como versión ${c.version}.`);
        this.cargar();
      },
      error: (e: Error) => {
        this.guardandoExamen.set(false);
        this.error.set(e.message);
      },
    });
  }

  registrarManual(): void {
    const e = this.elegido();
    if (!e) return;
    this.error.set(null);
    const puntaje = this.puntaje().trim() === '' ? null : Number(this.puntaje());
    this.api.registrarResultadoManual(this.id(), e.id, puntaje, this.motivo().trim() || null).subscribe({
      next: () => {
        this.aviso.set(`Resultado de ${e.nombre} registrado manualmente.`);
        this.elegido.set(null);
        this.puntaje.set('');
        this.motivo.set('');
        this.cargar();
      },
      error: (x: Error) => this.error.set(x.message),
    });
  }
}
