import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of } from 'rxjs';
import { Empleados, ETIQUETAS_CAMPO_EMPLEADO } from '../../../nucleo/empleados';
import { Solicitud, Solicitudes } from '../../../nucleo/solicitudes';

/** Lo que la bandeja muestra de la persona. `null` mientras se resuelve o si falló. */
interface Persona {
  nombre: string;
  documento: string;
}

/**
 * CU-013 paso 1 · la bandeja del administrador: las solicitudes pendientes de
 * aprobación (`GET /solicitudes/pendientes`). Se abre desde la entrada
 * «Solicitudes» del armazón (DEC-115: se añade ahora que la pantalla existe).
 *
 * Lista sin límite y sin agrupar por persona (DEC-117): un mismo empleado puede
 * tener varias pendientes a la vez si no comparten campos (DEC-098), y cada una
 * se resuelve por separado.
 *
 * `SolicitudDto` trae `empleadoId` y no el nombre. El nombre se resuelve con la
 * ficha de cada empleado distinto (CU-009) y es un lujo, con el mismo criterio
 * que los nombres de catálogo: si falla, la fila se muestra igual, con el id.
 */
@Component({
  selector: 'recuca-bandeja-solicitudes',
  imports: [DatePipe, RouterLink],
  templateUrl: './bandeja-solicitudes.html',
  styleUrl: './bandeja-solicitudes.scss',
})
export class BandejaSolicitudes implements OnInit {
  private readonly api = inject(Solicitudes);
  private readonly empleados = inject(Empleados);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly solicitudes = signal<Solicitud[]>([]);
  private readonly personas = signal<Map<number, Persona>>(new Map());

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.pendientes().subscribe({
      next: (s) => {
        this.solicitudes.set(s);
        this.cargando.set(false);
        this.resolverPersonas(s);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudieron cargar las solicitudes.');
      },
    });
  }

  private resolverPersonas(solicitudes: Solicitud[]): void {
    const ids = [...new Set(solicitudes.map((s) => s.empleadoId))];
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

  etiquetasDeCampos(codigos: readonly string[]): string {
    return codigos.map((c) => ETIQUETAS_CAMPO_EMPLEADO[c] ?? c).join(', ');
  }
}
