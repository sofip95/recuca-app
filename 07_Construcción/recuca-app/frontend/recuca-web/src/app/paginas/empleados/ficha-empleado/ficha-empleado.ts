import { CapacitacionesDelEmpleado } from './capacitaciones-del-empleado';
import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { AccionesDeCuenta } from './acciones-de-cuenta';
import { AusentismoDelEmpleado } from './ausentismo-del-empleado';
import { ContratosDelEmpleado } from './contratos-del-empleado';
import { DocumentosDelEmpleado } from './documentos-del-empleado';
import { FirmasDelEmpleado } from './firmas-del-empleado';
import {
  CODIGOS_DE_CATALOGO,
  CodigoCatalogo,
  Empleados,
  ETIQUETAS_MOTIVO_RETIRO,
  ETIQUETAS_TIPO_CONTRATO,
  ETIQUETAS_TIPO_DOCUMENTO,
  FichaCompleta,
  FilaDeCargo,
} from '../../../nucleo/empleados';

/**
 * CU-009 · Consultar la ficha completa de un empleado. Se abre desde la acción
 * «Ver ficha» del listado (CU-016).
 *
 * Muestra el catálogo completo del Anexo D agrupado por categoría, con los
 * cuatro derivados (RN-21) y el estado de la cuenta de acceso. Documentos,
 * contratos, novedades, firmas y capacitaciones (M03, M04, M05, M15, M09)
 * ya están construidos. Si algún bloque volviera a quedar pendiente, el
 * servidor lo enumeraría en `bloquesPendientesDeConstruir` y aquí se dibujaría
 * como sección con marcador de posición, nunca oculta (desde DEC-205 la lista
 * llega vacía).
 *
 * FA-01 · retirado: la ficha se muestra en modo consulta, sin acciones de
 * edición, con la fecha y el motivo del retiro. FA-02 · reingresado: solo el
 * vínculo vigente; los cerrados se consultan en CU-018, una pantalla por
 * vínculo (DEC-207), desde la tarjeta «Vínculos laborales cerrados». FE-01 · id
 * inexistente: mensaje de «no encontrado», no un error técnico.
 *
 * Trazabilidad de la agrupación:
 * - El Anexo D define **6 grupos** y el backend (`RespuestaDeFicha`) los
 *   respeta. La sección «Seguridad social» de esta pantalla —EPS, ARL, fondo de
 *   pensión, caja de compensación— es una **reagrupación visual del frontend**:
 *   esos cuatro campos pertenecen al grupo `laboral` (categoría `LABORAL`). Se
 *   muestran aparte solo por legibilidad. CU-011 a CU-014 operarán sobre la
 *   categoría `LABORAL` real, no sobre esta división.
 * - El bloque de cuenta de acceso muestra `estado` y `yaInicioSesion`, que es
 *   todo lo que el puerto `AccesoDelEmpleado` expone hoy. El rol no está en ese
 *   contrato; no hay decisión documentada que lo excluya a propósito (ver
 *   `CuentaDeAcceso` en `nucleo/empleados.ts`).
 */
@Component({
  selector: 'recuca-ficha-empleado',
  imports: [
    RouterLink,
    DatePipe,
    AccionesDeCuenta,
    DocumentosDelEmpleado,
    ContratosDelEmpleado,
    AusentismoDelEmpleado,
    FirmasDelEmpleado,
    CapacitacionesDelEmpleado,
  ],
  templateUrl: './ficha-empleado.html',
  styleUrl: './ficha-empleado.scss',
})
export class FichaEmpleado implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly etiquetaMotivo = ETIQUETAS_MOTIVO_RETIRO;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly error = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);

  /** id → nombre por catálogo. Vacío mientras se resuelven. */
  private readonly catalogos = signal<Partial<Record<CodigoCatalogo, Map<number, string>>>>({});
  private readonly cargosPorId = signal<Map<number, FilaDeCargo>>(new Map());

  /** CU-009 FA-01 · en un retirado, el vínculo cerrado más reciente lleva el retiro. */
  readonly periodoDeRetiro = computed(() => {
    const f = this.ficha();
    if (!f || f.estado !== 'RETIRADO' || !f.periodosCerrados.length) return null;
    return [...f.periodosCerrados].sort((a, b) => b.numeroVinculo - a.numeroVinculo)[0];
  });

  /** CU-009 FA-02 · un activo con vínculos cerrados es un reingreso (RN-13). */
  readonly tieneVinculosAnteriores = computed(() => {
    const f = this.ficha();
    return !!f && f.estado === 'ACTIVO' && f.periodosCerrados.length > 0;
  });

  /** CU-018 · los vínculos cerrados, el más reciente primero, en activos reingresados y en retirados (DEC-207). */
  readonly vinculosCerrados = computed(() =>
    [...(this.ficha()?.periodosCerrados ?? [])].sort((a, b) => b.numeroVinculo - a.numeroVinculo),
  );

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.cargar();
    });
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.error.set(null);
    this.ficha.set(null);

    if (id === null) {
      // Un id que no es un entero positivo no puede existir: es FE-01 sin gastar
      // una petición.
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.api.ficha(id).subscribe({
      next: (f) => {
        this.ficha.set(f);
        this.cargando.set(false);
        this.resolverReferencias();
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) {
          this.noEncontrado.set(true);
        } else {
          this.error.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
        }
      },
    });
  }

  /**
   * Vuelve a leer la ficha **sin vaciarla**: tras crear o restablecer una cuenta la
   * tarjeta debe reflejarlo, pero `cargar()` deja la ficha en `null` y eso
   * destruiría el componente de acciones con el mensaje que acaba de mostrar.
   */
  refrescarCuenta(): void {
    const id = this.id();
    if (id === null) return;
    this.api.ficha(id).subscribe({ next: (f) => this.ficha.set(f), error: () => undefined });
  }

  /** Los nombres de cargo y de catálogo son un lujo: si fallan, la ficha se muestra igual. */
  private resolverReferencias(): void {
    forkJoin({
      catalogos: forkJoin(CODIGOS_DE_CATALOGO.map((c) => this.api.valoresDeCatalogo(c))),
      cargos: this.api.cargosTodos(),
    }).subscribe({
      next: ({ catalogos, cargos }) => {
        const mapas: Partial<Record<CodigoCatalogo, Map<number, string>>> = {};
        CODIGOS_DE_CATALOGO.forEach((codigo, i) => {
          mapas[codigo] = new Map(catalogos[i].map((v) => [v.id, v.nombre]));
        });
        this.catalogos.set(mapas);
        this.cargosPorId.set(new Map(cargos.map((c) => [c.id, c])));
      },
      error: () => undefined,
    });
  }

  /** Nombre de un valor de catálogo por su id. `…` mientras carga, `—` si no hay id. */
  nombreDeCatalogo(codigo: CodigoCatalogo, id: number | null | undefined): string {
    if (id == null) return '—';
    const mapa = this.catalogos()[codigo];
    if (!mapa) return '…';
    return mapa.get(id) ?? `#${id}`;
  }

  /** Nombre del cargo: primero el derivado (RN-21), si no el del catálogo de cargos. */
  nombreDeCargo(f: FichaCompleta): string {
    return f.derivados?.cargo ?? this.cargosPorId().get(f.ficha.laboral.cargoId)?.nombre ?? '…';
  }

  /** Área: primero la derivada del cargo (RN-21), si no la del catálogo de cargos. */
  areaDependencia(f: FichaCompleta): string {
    return (
      f.derivados?.areaDependencia ??
      this.cargosPorId().get(f.ficha.laboral.cargoId)?.areaDependencia ??
      '…'
    );
  }

  iniciales(f: FichaCompleta): string {
    const i = f.ficha.identidad;
    return (i.nombres.charAt(0) + i.apellidos.charAt(0)).trim() || '·';
  }

  /** Pesos colombianos sin decimales. */
  moneda(valor: number | null | undefined): string {
    if (valor == null) return '—';
    return new Intl.NumberFormat('es-CO', {
      style: 'currency',
      currency: 'COP',
      maximumFractionDigits: 0,
    }).format(valor);
  }

  siNo(valor: boolean): string {
    return valor ? 'Sí' : 'No';
  }

  /** Un texto opcional, o el guion largo si viene vacío. */
  oGuion(valor: string | null | undefined): string {
    return valor && valor.trim() ? valor : '—';
  }

  /** Parte «documentos (M03)» en un título y una nota de módulo. */
  bloquePendiente(entrada: string): { titulo: string; modulo: string } {
    const corte = entrada.indexOf(' (');
    if (corte < 0) return { titulo: capitalizar(entrada), modulo: '' };
    return {
      titulo: capitalizar(entrada.slice(0, corte)),
      modulo: entrada.slice(corte + 2, -1),
    };
  }
}

function capitalizar(texto: string): string {
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}
