import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, map, of } from 'rxjs';
import { Empleados } from '../../../nucleo/empleados';
import {
  FilaDeTipoDocumento,
  SolicitudDeCarga,
  SolicitudesDeCarga,
  TiposDeDocumentoAdmin,
  nombreDeTipoDeSolicitud,
} from '../../../nucleo/documental';

interface Persona {
  nombre: string;
  documento: string;
}

/**
 * CU-025 paso 1 · la bandeja del administrador: las solicitudes de carga
 * pendientes de aprobación. Espejo de `BandejaSolicitudes` (M02, CU-013).
 *
 * `SolicitudDto` trae `empleadoId` y `tipoDocumentoId`, no los nombres: se
 * resuelven aparte (ficha del empleado, catálogo de tipos) y son un lujo —si
 * fallan, la fila se muestra igual, con el id.
 */
@Component({
  selector: 'recuca-bandeja-solicitudes-de-carga',
  imports: [DatePipe, RouterLink],
  templateUrl: './bandeja-solicitudes-de-carga.html',
  styleUrl: './bandeja-solicitudes-de-carga.scss',
})
export class BandejaSolicitudesDeCarga implements OnInit {
  private readonly api = inject(SolicitudesDeCarga);
  private readonly empleados = inject(Empleados);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly solicitudes = signal<SolicitudDeCarga[]>([]);
  private readonly personas = signal<Map<number, Persona>>(new Map());
  private readonly tipos = signal<Map<number, FilaDeTipoDocumento>>(new Map());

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
        this.resolverTipos();
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudieron cargar las solicitudes.');
      },
    });
  }

  private resolverPersonas(solicitudes: SolicitudDeCarga[]): void {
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

  private resolverTipos(): void {
    this.tiposApi.listar().subscribe({
      next: (t) => this.tipos.set(new Map(t.map((x) => [x.id, x]))),
      error: () => undefined,
    });
  }

  persona(empleadoId: number): Persona | null {
    return this.personas().get(empleadoId) ?? null;
  }

  nombreDeTipo(s: SolicitudDeCarga): string {
    return nombreDeTipoDeSolicitud(s, (id) => this.tipos().get(id)?.nombre);
  }
}
