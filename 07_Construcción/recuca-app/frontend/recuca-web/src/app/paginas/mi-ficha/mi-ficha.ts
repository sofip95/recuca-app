import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  CODIGOS_DE_CATALOGO,
  CodigoCatalogo,
  Empleados,
  ETIQUETAS_CAMPO_EMPLEADO,
  ETIQUETAS_TIPO_DOCUMENTO,
  FichaPropia,
} from '../../nucleo/empleados';
import { ETIQUETAS_ESTADO_SOLICITUD, Solicitud, Solicitudes } from '../../nucleo/solicitudes';
import {
  Documentos,
  ETIQUETAS_ESTADO_SOLICITUD_DE_CARGA,
  FilaDeDocumento,
  FilaDeTipoDocumento,
  SolicitudDeCarga,
  SolicitudesDeCarga,
  TiposDeDocumentoAdmin,
  estaVencido,
  nombreDeTipoDeSolicitud,
} from '../../nucleo/documental';
import { guardarArchivo } from '../../nucleo/descargas';

/**
 * CU-010 · Consultar información propia. Diseñada para móvil (DEC-103): es la
 * primera pantalla del rol empleado.
 *
 * Muestra únicamente los datos con los que la persona fue registrada — el
 * mismo Anexo D que `ficha-empleado` (CU-009), sin las secciones que RN-09
 * excluye (historial de asistencia, saldo de vacaciones, evaluaciones
 * médicas). En la práctica no hay nada que ocultar todavía: esas secciones
 * pertenecen a módulos (M05, M10) que tampoco existen para el administrador.
 * Lo que sí se excluye a propósito, porque `FichaPropiaDto` es un tipo
 * distinto de `FichaCompleta` (DEC-089): los periodos cerrados, el estado de
 * la cuenta de acceso y los bloques de otros módulos.
 *
 * Es de solo lectura por completo. RN-02: el empleado no edita directamente
 * nada de esto — la única vía es la solicitud de actualización. «Mis
 * solicitudes» muestra el historial, la acción «Solicitar actualización»
 * (CU-012, `solicitar-actualizacion-propia/`) y, desde el 18 de septiembre,
 * «Atender» en cada solicitud vigente (CU-014, `atender-solicitud/`). Las dos
 * se añadieron al existir su pantalla, no antes: DEC-121 descartó pintar
 * botones deshabilitados hacia rutas inexistentes.
 *
 * «Atender» va **por solicitud**, no una vez en la sección: un empleado puede
 * tener varias vigentes a la vez mientras no compartan campo (DEC-117).
 */
@Component({
  selector: 'recuca-mi-ficha',
  imports: [DatePipe, RouterLink],
  templateUrl: './mi-ficha.html',
  styleUrl: './mi-ficha.scss',
})
export class MiFicha implements OnInit {
  private readonly api = inject(Empleados);
  private readonly solicitudesApi = inject(Solicitudes);
  private readonly solicitudesDeCargaApi = inject(SolicitudesDeCarga);
  private readonly tiposApi = inject(TiposDeDocumentoAdmin);
  private readonly documentosApi = inject(Documentos);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly etiquetaEstadoSolicitud = ETIQUETAS_ESTADO_SOLICITUD;
  readonly etiquetaEstadoSolicitudDeCarga = ETIQUETAS_ESTADO_SOLICITUD_DE_CARGA;
  readonly etiquetaCampo = ETIQUETAS_CAMPO_EMPLEADO;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly ficha = signal<FichaPropia | null>(null);

  readonly cargandoSolicitudes = signal(true);
  readonly errorSolicitudes = signal<string | null>(null);
  readonly solicitudes = signal<Solicitud[]>([]);

  readonly cargandoSolicitudesDeCarga = signal(true);
  readonly errorSolicitudesDeCarga = signal<string | null>(null);
  readonly solicitudesDeCarga = signal<SolicitudDeCarga[]>([]);
  private readonly tiposDeDocumento = signal<Map<number, FilaDeTipoDocumento>>(new Map());

  readonly cargandoDocumentos = signal(true);
  readonly errorDocumentos = signal<string | null>(null);
  readonly documentos = signal<FilaDeDocumento[]>([]);
  readonly descargandoDocumentoId = signal<number | null>(null);

  /** id → nombre por catálogo. Vacío mientras se resuelven (mismo patrón que ficha-empleado). */
  private readonly catalogos = signal<Partial<Record<CodigoCatalogo, Map<number, string>>>>({});

  ngOnInit(): void {
    this.cargar();
    this.cargarSolicitudes();
    this.cargarSolicitudesDeCarga();
    this.cargarDocumentos();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);

    this.api.miFicha().subscribe({
      next: (f) => {
        this.ficha.set(f);
        this.cargando.set(false);
        this.resolverCatalogos();
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.error.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
      },
    });
  }

  /**
   * Resuelve los id de catálogo a su nombre.
   *
   * **Usa `seleccionablesDeCatalogo`, no `valoresDeCatalogo`**, y es la
   * diferencia entre que esto funcione y que no: `/catalogos/{codigo}/valores`
   * lleva `@PreAuthorize("hasRole('ADMINISTRADOR')")` y a un empleado le
   * responde 403. Hasta el 18 de septiembre esta pantalla pedía esa vía, el
   * `error: () => undefined` de abajo se tragaba el 403, y los nueve campos de
   * catálogo se le mostraban al empleado como `#3` en lugar de «Soltero». La
   * verificación contra el backend real cubrió `GET /mi-ficha` y
   * `GET /solicitudes/propias`, no esto.
   *
   * Contrapartida conocida: `seleccionables` excluye los valores desactivados,
   * así que un empleado cuyo valor ya no se ofrece sigue viendo `#id` en ese
   * campo. Es el techo de lo que su rol puede leer —no hay endpoint abierto que
   * incluya los desactivados— y se prefiere a mostrarlos todos como `#id`.
   *
   * Los nombres siguen siendo un lujo: si la petición falla, la ficha se
   * muestra igual con el id crudo, que es mejor que no mostrar la ficha.
   */
  private resolverCatalogos(): void {
    forkJoin(CODIGOS_DE_CATALOGO.map((c) => this.api.seleccionablesDeCatalogo(c))).subscribe({
      next: (listas) => {
        const mapas: Partial<Record<CodigoCatalogo, Map<number, string>>> = {};
        CODIGOS_DE_CATALOGO.forEach((codigo, i) => {
          mapas[codigo] = new Map(listas[i].map((v) => [v.id, v.nombre]));
        });
        this.catalogos.set(mapas);
      },
      error: () => undefined,
    });
  }

  cargarSolicitudes(): void {
    this.cargandoSolicitudes.set(true);
    this.errorSolicitudes.set(null);

    this.solicitudesApi.propias().subscribe({
      next: (s) => {
        this.solicitudes.set(s);
        this.cargandoSolicitudes.set(false);
      },
      error: (e: unknown) => {
        this.cargandoSolicitudes.set(false);
        this.errorSolicitudes.set(
          e instanceof Error ? e.message : 'No se pudieron cargar las solicitudes.',
        );
      },
    });
  }

  nombreDeCatalogo(codigo: CodigoCatalogo, id: number | null | undefined): string {
    if (id == null) return '—';
    const mapa = this.catalogos()[codigo];
    if (!mapa) return '…';
    return mapa.get(id) ?? `#${id}`;
  }

  etiquetasDeCampos(codigos: string[]): string {
    return codigos.map((c) => this.etiquetaCampo[c] ?? c).join(', ');
  }

  cargarSolicitudesDeCarga(): void {
    this.cargandoSolicitudesDeCarga.set(true);
    this.errorSolicitudesDeCarga.set(null);

    this.solicitudesDeCargaApi.propias().subscribe({
      next: (s) => {
        this.solicitudesDeCarga.set(s);
        this.cargandoSolicitudesDeCarga.set(false);
      },
      error: (e: unknown) => {
        this.cargandoSolicitudesDeCarga.set(false);
        this.errorSolicitudesDeCarga.set(
          e instanceof Error ? e.message : 'No se pudieron cargar las solicitudes de documentos.',
        );
      },
    });
    this.tiposApi.seleccionables().subscribe({
      next: (t) => this.tiposDeDocumento.set(new Map(t.map((x) => [x.id, x]))),
      error: () => undefined,
    });
  }

  /** `null` es CU-021 FA-04: el documento es «Otro», sin tipo del catálogo. */
  nombreDeTipoDeDocumento(tipoDocumentoId: number | null): string {
    if (tipoDocumentoId === null) return 'Otro';
    return this.tiposDeDocumento().get(tipoDocumentoId)?.nombre ?? `Tipo #${tipoDocumentoId}`;
  }

  /** Para una solicitud de carga (distinto de un documento ya cargado: ver {@link nombreDeTipoDeDocumento}). */
  nombreDeTipoDeLaSolicitud(s: SolicitudDeCarga): string {
    return nombreDeTipoDeSolicitud(s, (id) => this.tiposDeDocumento().get(id)?.nombre);
  }

  /** CU-030 paso 5, DEC-031 · «vencido» se calcula aquí, no lo envía el servidor. */
  readonly estaVencido = estaVencido;

  /** CU-027 paso 2 · los documentos propios del periodo laboral vigente. */
  cargarDocumentos(): void {
    this.cargandoDocumentos.set(true);
    this.errorDocumentos.set(null);

    this.documentosApi.propios().subscribe({
      next: (d) => {
        this.documentos.set(d);
        this.cargandoDocumentos.set(false);
      },
      error: (e: unknown) => {
        this.cargandoDocumentos.set(false);
        this.errorDocumentos.set(e instanceof Error ? e.message : 'No se pudieron cargar los documentos.');
      },
    });
  }

  /** CU-027 pasos 3 y 4. */
  descargarDocumento(id: number): void {
    if (this.descargandoDocumentoId() !== null) return;
    this.descargandoDocumentoId.set(id);
    this.documentosApi.descargarPropio(id).subscribe({
      next: ({ archivo, nombre }) => {
        this.descargandoDocumentoId.set(null);
        guardarArchivo(archivo, nombre);
      },
      error: (e: unknown) => {
        this.descargandoDocumentoId.set(null);
        this.errorDocumentos.set(e instanceof Error ? e.message : 'No se pudo descargar el documento.');
      },
    });
  }

  iniciales(f: FichaPropia): string {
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

  oGuion(valor: string | null | undefined): string {
    return valor && valor.trim() ? valor : '—';
  }
}
