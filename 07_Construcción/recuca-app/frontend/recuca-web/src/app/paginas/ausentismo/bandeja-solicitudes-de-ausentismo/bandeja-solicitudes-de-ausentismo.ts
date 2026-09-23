import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of } from 'rxjs';
import { Empleados } from '../../../nucleo/empleados';
import { Ausentismo, ETIQUETAS_TIPO_NOVEDAD, EmpleadoBuscado, Novedad } from '../../../nucleo/ausentismo';
import { ErrorDeApi } from '../../../nucleo/interceptores';

interface Persona {
  nombre: string;
  documento: string;
}

/**
 * CU-041 paso 1 (bandeja de solicitudes pendientes) y CU-042 (buscar un
 * empleado por cédula) en una sola pantalla: espejo de `BandejaSolicitudes`
 * (M02, CU-013) más un buscador propio, ya que CU-042 no tiene un lugar
 * natural propio en el armazón.
 */
@Component({
  selector: 'recuca-bandeja-solicitudes-de-ausentismo',
  imports: [DatePipe, RouterLink, ReactiveFormsModule],
  templateUrl: './bandeja-solicitudes-de-ausentismo.html',
  styleUrl: './bandeja-solicitudes-de-ausentismo.scss',
})
export class BandejaSolicitudesDeAusentismo implements OnInit {
  private readonly api = inject(Ausentismo);
  private readonly empleados = inject(Empleados);
  private readonly fb = inject(FormBuilder);

  readonly etiquetaTipo = ETIQUETAS_TIPO_NOVEDAD;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly pendientes = signal<Novedad[]>([]);
  private readonly personas = signal<Map<number, Persona>>(new Map());

  readonly formBusqueda = this.fb.nonNullable.group({ cedula: '' });
  readonly buscando = signal(false);
  readonly resultadoBusqueda = signal<EmpleadoBuscado | null>(null);
  readonly errorBusqueda = signal<string | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.pendientes().subscribe({
      next: (p) => {
        this.pendientes.set(p);
        this.cargando.set(false);
        this.resolverPersonas(p);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudieron cargar las solicitudes.');
      },
    });
  }

  private resolverPersonas(pendientes: Novedad[]): void {
    const ids = [...new Set(pendientes.map((p) => p.empleadoId))];
    if (!ids.length) return;
    forkJoin(
      ids.map((id) =>
        this.empleados.ficha(id).pipe(
          map((f): [number, Persona] => [
            id,
            {
              nombre: `${f.ficha.identidad.apellidos}, ${f.ficha.identidad.nombres}`,
              documento: `${f.documento.tipo} ${f.documento.numero}`,
            },
          ]),
          catchError(() => of(null)),
        ),
      ),
    ).subscribe((pares) => {
      this.personas.set(new Map(pares.filter((p): p is [number, Persona] => p !== null)));
    });
  }

  persona(empleadoId: number): Persona | null {
    return this.personas().get(empleadoId) ?? null;
  }

  buscar(): void {
    const cedula = this.formBusqueda.controls.cedula.value.trim();
    if (!cedula || this.buscando()) return;
    this.buscando.set(true);
    this.errorBusqueda.set(null);
    this.resultadoBusqueda.set(null);
    this.api.buscarPorCedula(cedula).subscribe({
      next: (r) => {
        this.buscando.set(false);
        this.resultadoBusqueda.set(r);
      },
      error: (e: unknown) => {
        this.buscando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) {
          this.errorBusqueda.set('Ninguna cédula activa ni retirada coincide (CU-042 FE-01).');
        } else {
          this.errorBusqueda.set(e instanceof Error ? e.message : 'No se pudo realizar la búsqueda.');
        }
      },
    });
  }
}
