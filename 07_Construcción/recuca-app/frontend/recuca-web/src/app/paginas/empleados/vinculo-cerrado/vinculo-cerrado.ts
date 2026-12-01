import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  Ausentismo,
  ETIQUETAS_ESTADO_NOVEDAD,
  ETIQUETAS_TIPO_NOVEDAD,
  Novedad,
} from '../../../nucleo/ausentismo';
import {
  Contrato,
  Contratos,
  ETIQUETAS_ESTADO_CONTRATO,
  ETIQUETAS_MOTIVO_TERMINACION,
  ETIQUETAS_TIPO_CONTRATO,
} from '../../../nucleo/contratos';
import { guardarArchivo } from '../../../nucleo/descargas';
import { DocumentosDeEmpleadoAdmin, FilaDeDocumento, TiposDeDocumentoAdmin } from '../../../nucleo/documental';
import {
  Empleados,
  ETIQUETAS_MOTIVO_RETIRO,
  FichaCompleta,
  FilaDeCargo,
  PeriodoLaboral,
} from '../../../nucleo/empleados';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { CapacitacionesDelEmpleado } from '../ficha-empleado/capacitaciones-del-empleado';

/**
 * CU-018 paso 5 y FA-01 · un vínculo laboral cerrado, en modo consulta: sus
 * contratos, documentos, novedades y capacitaciones, sin mezclarlos con los
 * del vínculo vigente (RN-13). Se llega desde la tarjeta «Vínculos laborales
 * cerrados» de la ficha (DEC-207).
 *
 * Sin acciones de edición (CU-018 paso 4), con una sola excepción: en el
 * vínculo que cerró el retiro de un empleado retirado, «Cargar documento»
 * para la carta y la liquidación que CU-017 FA-01 deja para después.
 */
@Component({
  selector: 'recuca-vinculo-cerrado',
  imports: [DatePipe, RouterLink, CapacitacionesDelEmpleado],
  template: `
    <main class="vinculo-cerrado">
      <p class="etiqueta secundario">
        <a class="enlace" routerLink="/empleados">Empleados</a>
        @if (empleadoId() !== null) {
          · <a class="enlace" [routerLink]="['/empleados', empleadoId()]">Ficha</a>
        }
        · Vínculo cerrado
      </p>

      @if (cargando()) {
        <p class="estado-vacio">Cargando…</p>
      } @else if (error()) {
        <div class="tarjeta estado-vacio">
          <p class="aviso aviso--error" role="alert">{{ error() }}</p>
          @if (empleadoId() !== null) {
            <a class="boton boton--primario" [routerLink]="['/empleados', empleadoId()]">Volver a la ficha</a>
          }
        </div>
      } @else if (ficha(); as f) {
        @if (avisoDescarga()) {
          <p class="aviso aviso--error" role="alert">{{ avisoDescarga() }}</p>
        }
        @if (periodo(); as p) {
          <header class="tarjeta">
            <h1 class="t1">Vínculo {{ p.numeroVinculo }} · {{ f.ficha.identidad.nombres }} {{ f.ficha.identidad.apellidos }}</h1>
            <p class="peq secundario">
              Del {{ p.fechaInicio | date: 'dd/MM/yyyy' }} al {{ p.fechaRetiro | date: 'dd/MM/yyyy' }}
              @if (p.motivoRetiro) {
                · Motivo del retiro: {{ etiquetaMotivoRetiro[p.motivoRetiro] }}
              }
            </p>
            @if (p.observaciones) {
              <p class="peq secundario">Observaciones: {{ p.observaciones }}</p>
            }
            <p class="aviso aviso--info" role="status">
              Consulta histórica: un vínculo cerrado no se modifica ni se reabre (RN-13). Lo del vínculo
              vigente está en la ficha.
            </p>
          </header>

          <section class="tarjeta">
            <h2 class="t3">Contratos</h2>
            @if (contratos().length) {
              <ul class="pila">
                @for (c of contratos(); track c.id) {
                  <li>
                    <span class="peq-fuerte">{{ etiquetaTipoContrato[c.tipo] }}</span>
                    <span class="marca marca--neutro">{{ etiquetaEstadoContrato[c.estado] }}</span>
                    <p class="peq secundario">
                      {{ nombreDeCargo(c.cargoId) }} · desde el {{ c.fechaInicio | date: 'dd/MM/yyyy' }}
                      @if (c.fechaTerminacionEfectiva) {
                        · terminado el {{ c.fechaTerminacionEfectiva | date: 'dd/MM/yyyy' }}
                      } @else if (c.fechaTerminacion) {
                        · hasta el {{ c.fechaTerminacion | date: 'dd/MM/yyyy' }}
                      }
                      @if (c.motivoTerminacion) {
                        · {{ etiquetaMotivoTerminacion[c.motivoTerminacion] }}
                      }
                    </p>
                    @if (c.tieneArchivoPropio || c.documentoGenerado) {
                      <button class="boton boton--sutil boton--sm" type="button" [disabled]="descargando() === c.id"
                              (click)="descargarContrato(c)">
                        {{ descargando() === c.id ? 'Descargando…' : 'Descargar documento' }}
                      </button>
                    }
                  </li>
                }
              </ul>
            } @else {
              <p class="peq secundario">Sin contratos en este vínculo.</p>
            }
          </section>

          <section class="tarjeta">
            <div class="vinculo-cerrado__cab">
              <h2 class="t3">Documentos</h2>
              @if (admiteCarga()) {
                <a class="boton boton--primario boton--sm"
                   [routerLink]="['/empleados', f.id, 'documentos', 'nuevo']" [queryParams]="{ vinculo: p.id }">
                  Cargar documento
                </a>
              }
            </div>
            @if (admiteCarga()) {
              <p class="peq secundario">
                Es el vínculo que cerró el retiro: aquí se cargan la carta, la liquidación y lo demás que
                quedó pendiente (CU-017 FA-01).
              </p>
            }
            @if (documentos().length) {
              <ul class="pila">
                @for (d of documentos(); track d.id) {
                  <li>
                    <span class="peq-fuerte">{{ nombreDeTipo(d.tipoDocumentoId) }}</span>
                    <span class="marca" [class.marca--exito]="d.estado === 'VIGENTE'"
                          [class.marca--neutro]="d.estado === 'RETIRADO_DE_VISTA'">
                      {{ d.estado === 'VIGENTE' ? 'Vigente' : 'Retirado de la vista' }}
                    </span>
                    <p class="peq secundario">{{ d.nombre }}</p>
                    <a class="boton boton--sutil boton--sm"
                       [routerLink]="['/empleados', f.id, 'documentos', d.id, 'versiones']">
                      Ver versiones y descargar
                    </a>
                  </li>
                }
              </ul>
            } @else {
              <p class="peq secundario">Sin documentos en este vínculo.</p>
            }
          </section>

          <section class="tarjeta">
            <h2 class="t3">Novedades y tiempos</h2>
            @if (novedades().length) {
              <ul class="pila">
                @for (n of novedades(); track n.id) {
                  <li>
                    <span class="peq-fuerte">{{ etiquetaTipoNovedad[n.tipo] }}</span>
                    <span class="marca marca--neutro">{{ etiquetaEstadoNovedad[n.estado] }}</span>
                    <p class="peq secundario">
                      Del {{ n.fechaInicio | date: 'dd/MM/yyyy' }} al {{ n.fechaFin | date: 'dd/MM/yyyy' }}
                      @if (n.diasTotales !== null) {
                        · {{ n.diasTotales }} {{ n.diasTotales === 1 ? 'día' : 'días' }}
                      }
                      @if (n.motivo) {
                        · {{ n.motivo }}
                      }
                    </p>
                  </li>
                }
              </ul>
            } @else {
              <p class="peq secundario">Sin novedades en este vínculo.</p>
            }
          </section>

          <section class="tarjeta">
            <h2 class="t3">Capacitaciones</h2>
            <recuca-capacitaciones-del-empleado [empleadoId]="f.id" [periodoLaboralId]="p.id" />
          </section>
        }
      }
    </main>
  `,
  styles: `
    .vinculo-cerrado { display: grid; gap: var(--e-m); }
    .vinculo-cerrado__cab { display: flex; justify-content: space-between; align-items: center; gap: var(--e-s); flex-wrap: wrap; }
  `,
})
export class VinculoCerrado implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly empleadosApi = inject(Empleados);
  private readonly documentosApi = inject(DocumentosDeEmpleadoAdmin);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly contratosApi = inject(Contratos);
  private readonly ausentismoApi = inject(Ausentismo);

  readonly etiquetaMotivoRetiro = ETIQUETAS_MOTIVO_RETIRO;
  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly etiquetaEstadoContrato = ETIQUETAS_ESTADO_CONTRATO;
  readonly etiquetaMotivoTerminacion = ETIQUETAS_MOTIVO_TERMINACION;
  readonly etiquetaTipoNovedad = ETIQUETAS_TIPO_NOVEDAD;
  readonly etiquetaEstadoNovedad = ETIQUETAS_ESTADO_NOVEDAD;

  readonly empleadoId = signal<number | null>(null);
  readonly periodoId = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
  readonly contratos = signal<Contrato[]>([]);
  readonly documentos = signal<FilaDeDocumento[]>([]);
  readonly novedades = signal<Novedad[]>([]);
  readonly descargando = signal<number | null>(null);
  readonly avisoDescarga = signal<string | null>(null);
  private readonly tipos = signal<Map<number, string>>(new Map());
  private readonly cargos = signal<Map<number, FilaDeCargo>>(new Map());

  /** El vínculo pedido, solo si es de este empleado y está cerrado. */
  readonly periodo = computed<PeriodoLaboral | null>(() => {
    const f = this.ficha();
    return f?.periodosCerrados.find((p) => p.id === this.periodoId()) ?? null;
  });

  /** CU-017 FA-01 · solo el vínculo que cerró el retiro de un retirado recibe documentos. */
  readonly admiteCarga = computed(() => {
    const f = this.ficha();
    const p = this.periodo();
    if (!f || !p || f.estado !== 'RETIRADO') return false;
    return p.numeroVinculo === Math.max(...f.periodosCerrados.map((x) => x.numeroVinculo));
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      const periodo = Number(parametros.get('periodoId'));
      this.empleadoId.set(Number.isInteger(id) && id > 0 ? id : null);
      this.periodoId.set(Number.isInteger(periodo) && periodo > 0 ? periodo : null);
      this.cargar();
    });
    this.tiposApi.listar().subscribe({
      next: (t) => this.tipos.set(new Map(t.map((x) => [x.id, x.nombre]))),
      error: () => undefined,
    });
    this.empleadosApi.cargosTodos().subscribe({
      next: (c) => this.cargos.set(new Map(c.map((x) => [x.id, x]))),
      error: () => undefined,
    });
  }

  cargar(): void {
    const id = this.empleadoId();
    const periodo = this.periodoId();
    this.cargando.set(true);
    this.error.set(null);
    if (id === null || periodo === null) {
      this.cargando.set(false);
      this.error.set('El enlace no corresponde a ningún vínculo.');
      return;
    }

    forkJoin({
      ficha: this.empleadosApi.ficha(id),
      contratos: this.contratosApi.historial(id, periodo),
      documentos: this.documentosApi.listar(id, periodo),
      novedades: this.ausentismoApi.historial(id, periodo),
    }).subscribe({
      next: ({ ficha, contratos, documentos, novedades }) => {
        this.ficha.set(ficha);
        this.contratos.set(contratos);
        this.documentos.set(documentos);
        this.novedades.set(novedades);
        this.cargando.set(false);
        if (!this.periodo()) {
          this.error.set('Este vínculo no es de este empleado o sigue vigente. Lo vigente está en la ficha.');
        }
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof ErrorDeApi && e.estado === 404 ? 'Empleado no encontrado.'
            : e instanceof Error ? e.message : 'No se pudo cargar el vínculo.');
      },
    });
  }

  /** `null` es CU-021 FA-04: el documento es «Otro». */
  nombreDeTipo(tipoDocumentoId: number | null): string {
    if (tipoDocumentoId === null) return 'Otro';
    return this.tipos().get(tipoDocumentoId) ?? `Tipo #${tipoDocumentoId}`;
  }

  nombreDeCargo(cargoId: number): string {
    return this.cargos().get(cargoId)?.nombre ?? '…';
  }

  descargarContrato(contrato: Contrato): void {
    if (this.descargando() !== null) return;
    this.descargando.set(contrato.id);
    this.avisoDescarga.set(null);
    this.contratosApi.descargar(contrato.id).subscribe({
      next: ({ archivo, nombre }) => {
        this.descargando.set(null);
        guardarArchivo(archivo, nombre);
      },
      error: (e: unknown) => {
        this.descargando.set(null);
        this.avisoDescarga.set(e instanceof Error ? e.message : 'No se pudo descargar el documento.');
      },
    });
  }
}
