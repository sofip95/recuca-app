import { DatePipe, LowerCasePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ProblemDetail } from '../../../nucleo/sesion';
import {
  CODIGOS_DE_CATALOGO,
  CampoCambiado,
  CargoSeleccionable,
  CodigoCatalogo,
  ETIQUETAS_CAMPO_EMPLEADO,
  Empleados,
  FichaPropia,
  ValorDeCatalogo,
} from '../../../nucleo/empleados';
import {
  ETIQUETAS_ESTADO_SOLICITUD,
  Solicitud,
  Solicitudes,
  codigoDeError,
} from '../../../nucleo/solicitudes';
import { CamposDeLaFicha, OpcionCargo, OpcionValor } from '../../empleados/ficha-compartida/campos-de-ficha';
import {
  RUTA_FICHA_POR_CODIGO,
  RUTA_FICHA_POR_RESTRICCION,
  aPeticionDeFicha,
  construirGrupoDeFicha,
  habilitarSoloLosCampos,
  rellenarGrupoDeFicha,
} from '../../empleados/ficha-compartida/ficha-form';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-014 · Actualizar los datos propios que una solicitud habilita. Es la
 * **única** vía por la que el empleado modifica su ficha (RN-02); el
 * administrador tiene la suya en CU-008, que es otra pantalla y otro endpoint a
 * propósito —con una bandera compartida, RN-02 sería un `if` que alguien puede
 * invertir—.
 *
 * Se abre desde «Atender» en «Mis solicitudes» de `mi-ficha` (CU-014 paso 1).
 * Diseñada desde 390 px como el resto del rol empleado (DEC-103).
 *
 * **La solicitud se resuelve filtrando `GET /solicitudes/propias` en el cliente**
 * (DEC-118): `GET /api/solicitudes/{id}` exige rol administrador y no existe
 * ninguna ruta por la que el empleado consulte una solicitud propia por
 * identificador. Se comprobó contra el código, no se supuso.
 *
 * Paso 2 · **la ficha entera, con solo los campos habilitados editables.** El
 * resto son controles deshabilitados, no campos ocultos, y tampoco es una
 * decisión estética: el cuerpo de `PUT /mi-ficha` lleva la ficha completa
 * —el servidor calcula el diferencial y así evita la ambigüedad de `PATCH` que
 * CU-008 ya rechazó— y `getRawValue()` incluye los deshabilitados. Presentar el
 * resto en consulta y enviarlo intacto es la misma cosa vista de dos lados.
 *
 * Paso 5 · guardar consume la solicitud, que pasa a `ATENDIDA`. Con **una
 * excepción que el servidor decide y esta pantalla solo transmite**: guardar sin
 * haber cambiado nada no la consume y sigue vigente. El texto de ese caso llega
 * en `aviso` y se muestra tal cual (DEC-110).
 *
 * FE-01 · una solicitud que no está vigente no habilita nada: la pantalla se
 * queda en consulta y lo dice. Puede llegarse ahí de dos formas —abriendo el
 * enlace de una solicitud ya atendida, o guardando cuando alguien la resolvió
 * mientras la pantalla estaba abierta— y las dos acaban en el mismo estado.
 *
 * FE-02 · la autoridad sobre qué se puede cambiar está en el servidor, que
 * rechaza la petición **entera** y audita el intento. Lo que esta pantalla hace
 * —deshabilitar los controles no habilitados— es comodidad, no seguridad, igual
 * que DEC-109 lo es para la sesión restringida: el cuerpo puede construirse a
 * mano y el servidor lo sabe.
 */
@Component({
  selector: 'recuca-atender-solicitud',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, LowerCasePipe, CamposDeLaFicha],
  templateUrl: './atender-solicitud.html',
  styleUrl: './atender-solicitud.scss',
})
export class AtenderSolicitud implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Empleados);
  private readonly solicitudesApi = inject(Solicitudes);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaCampo = ETIQUETAS_CAMPO_EMPLEADO;
  readonly etiquetaEstado = ETIQUETAS_ESTADO_SOLICITUD;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrada = signal(false);
  readonly errorCarga = signal<string | null>(null);

  readonly ficha = signal<FichaPropia | null>(null);
  readonly solicitud = signal<Solicitud | null>(null);

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly errorCampo = signal<{ ruta: string; mensaje: string } | null>(null);

  /** Resultado del guardado: qué campos cambiaron (paso 7). */
  readonly guardado = signal<CampoCambiado[] | null>(null);
  /** El texto del servidor cuando no hubo cambios y la solicitud sigue vigente. */
  readonly aviso = signal<string | null>(null);

  readonly opcionesCatalogo = signal<Partial<Record<CodigoCatalogo, OpcionValor[]>>>({});
  readonly opcionesCargo = signal<OpcionCargo[]>([]);

  readonly form = construirGrupoDeFicha(this.fb);

  private readonly campos = viewChild(CamposDeLaFicha);

  /** ¿La solicitud habilita edición? El servidor ya lo derivó; aquí no se recalcula. */
  readonly habilitaEdicion = computed(() => this.solicitud()?.habilitaEdicion === true);

  /**
   * Los códigos que la solicitud habilita pero `RUTA_DE_CAMPO` no traduce. Los
   * llena `habilitarSoloLosCampos`, y la pantalla los nombra en vez de
   * descartarlos en silencio (DEC-116).
   */
  readonly camposSinRuta = signal<string[]>([]);

  /** Las etiquetas de los campos habilitados, para el resumen de cabecera. */
  readonly etiquetasHabilitadas = computed(() =>
    (this.solicitud()?.campos ?? []).map((c) => this.etiquetaCampo[c] ?? c),
  );

  ngOnInit(): void {
    // Lo que se acaba de corregir deja de estar señalado por el servidor.
    this.form.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      if (this.errorCampo() || this.errorEnvio()) {
        this.errorCampo.set(null);
        this.errorEnvio.set(null);
      }
    });

    // **`paramMap` y no `snapshot`**, y no es una preferencia de estilo.
    //
    // El router de Angular reutiliza el componente cuando solo cambia el
    // parámetro de la ruta: `/solicitudes/7` → `/solicitudes/8` no vuelve a
    // construirlo ni a llamar a `ngOnInit`. Con el identificador leído una
    // sola vez del `snapshot`, la pantalla se quedaba mostrando la solicitud
    // anterior —sus campos habilitados y su `solicitudId` en el envío—
    // mientras la barra de direcciones decía otra, y guardar habría consumido
    // la solicitud equivocada.
    //
    // Se comprobó en el navegador el 18 de septiembre, no se dedujo. Y no es
    // un caso rebuscado: DEC-117 dice que un empleado puede tener varias
    // solicitudes vigentes a la vez, así que pasar de una a otra es una
    // transición normal —hoy por la barra de direcciones, y desde una
    // notificación cuando M14 exista—.
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const id = Number(params.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.reiniciarEstadoDeEnvio();
      this.cargar();
    });
  }

  /** Al cambiar de solicitud, nada del envío anterior sigue en pantalla. */
  private reiniciarEstadoDeEnvio(): void {
    this.enviando.set(false);
    this.errorEnvio.set(null);
    this.errorCampo.set(null);
    this.guardado.set(null);
    this.aviso.set(null);
    this.camposSinRuta.set([]);
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrada.set(false);
    this.errorCarga.set(null);
    this.guardado.set(null);
    this.aviso.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrada.set(true);
      return;
    }

    // Los catálogos y los cargos van por la vía `seleccionables`, la única que el
    // rol empleado puede leer: `/valores` y `/cargos` son de administrador.
    forkJoin({
      ficha: this.api.miFicha(),
      solicitudes: this.solicitudesApi.propias(),
      catalogos: forkJoin(CODIGOS_DE_CATALOGO.map((c) => this.api.seleccionablesDeCatalogo(c))),
      cargos: this.api.cargosSeleccionables(),
    }).subscribe({
      next: ({ ficha, solicitudes, catalogos, cargos }) => {
        const solicitud = solicitudDeLaLista(solicitudes, id);
        this.ficha.set(ficha);
        this.solicitud.set(solicitud);
        this.cargando.set(false);

        if (!solicitud) {
          this.noEncontrada.set(true);
          return;
        }

        this.prepararOpciones(ficha, catalogos, cargos);
        this.rellenar(ficha, solicitud);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la solicitud.');
      },
    });
  }

  /**
   * Las opciones de cada `<select>`: las seleccionables **más el valor que la
   * ficha ya traía**, y esa suma es el punto.
   *
   * `seleccionables` excluye los valores desactivados (CU-132 FA-01: desactivar
   * no afecta a quien lo tiene asignado) y el rol empleado no tiene acceso a
   * `/valores`, que sí los incluye. Sin conservar el valor actual, un `<select>`
   * cuyo valor no está entre sus opciones deja el control en `null`; como el
   * cuerpo de CU-014 lleva la ficha **entera**, el servidor leería ese `null`
   * como un cambio y rechazaría la petición con `CAMPO_NO_HABILITADO` sobre un
   * campo que el empleado nunca tocó. El nombre no se puede resolver —hace falta
   * `/valores` para eso—, así que se muestra el identificador: un `#3` visible
   * es mejor que una petición rechazada sin motivo aparente.
   */
  private prepararOpciones(
    f: FichaPropia,
    catalogos: ValorDeCatalogo[][],
    cargos: CargoSeleccionable[],
  ): void {
    const mapas: Partial<Record<CodigoCatalogo, OpcionValor[]>> = {};
    CODIGOS_DE_CATALOGO.forEach((codigo, i) => {
      const opciones: OpcionValor[] = catalogos[i].map((v) => ({
        id: v.id,
        nombre: v.nombre,
        estado: v.estado,
      }));
      // El nombre de un valor desactivado no se puede resolver: haría falta
      // `/valores`, que es de administrador. Se muestra el identificador.
      mapas[codigo] = conservandoElValorActual(opciones, this.idInicialDeCatalogo(f, codigo), (id) => ({
        id,
        nombre: `#${id}`,
        estado: 'INACTIVO',
      }));
    });
    this.opcionesCatalogo.set(mapas);

    const opcionesCargo: OpcionCargo[] = cargos.map((c) => ({
      id: c.id,
      nombre: c.nombre,
      areaDependencia: c.areaDependencia,
      estado: c.estado,
    }));
    this.opcionesCargo.set(
      // El del cargo sí se conoce: `FichaPropia` trae el nombre y el área planos.
      conservandoElValorActual(opcionesCargo, f.ficha.laboral.cargoId, (id) => ({
        id,
        nombre: f.cargo,
        areaDependencia: f.areaDependencia,
        estado: 'INACTIVO',
      })),
    );
  }

  private idInicialDeCatalogo(f: FichaPropia, codigo: CodigoCatalogo): number | null {
    const l = f.ficha.laboral;
    const s = f.ficha.social;
    switch (codigo) {
      case 'TURNO':
        return l.turnoElementoId;
      case 'GENERO':
        return s.generoElementoId;
      case 'ETNIA':
        return s.etniaElementoId;
      case 'DISCAPACIDAD':
        return s.discapacidadElementoId;
      case 'ESTADO_CIVIL':
        return s.estadoCivilElementoId;
      case 'TIPO_VIVIENDA':
        return s.tipoViviendaElementoId;
      case 'MEDIO_TRANSPORTE':
        return s.medioTransporteElementoId;
      case 'NIVEL_SISBEN':
        return s.nivelSisbenElementoId;
      case 'NIVEL_ESCOLARIDAD':
        return s.nivelEscolaridadElementoId;
    }
  }

  /**
   * Rellena la ficha entera y deja editable **solo** lo que la solicitud
   * habilita (paso 2).
   *
   * Se deshabilita todo y luego se habilita lo permitido, no al revés: así el
   * conjunto por omisión es «nada editable», que es lo que RN-02 dice, y un
   * campo nuevo del Anexo D nace en consulta en lugar de nacer abierto. Angular
   * reactiva los grupos padres al habilitar un hijo, de modo que basta con la
   * ruta del control.
   *
   * Un control deshabilitado tampoco entra en la validación del formulario, así
   * que los obligatorios que el empleado no puede tocar no bloquean el envío
   * —y `getRawValue()` los sigue enviando con su valor—.
   */
  private rellenar(f: FichaPropia, s: Solicitud): void {
    rellenarGrupoDeFicha(this.form, f.ficha);

    // Una solicitud que no habilita edición deja la ficha entera en consulta:
    // se pasa la lista vacía, no los campos de la solicitud.
    const { sinRuta } = habilitarSoloLosCampos(this.form, s.habilitaEdicion ? s.campos : []);
    this.camposSinRuta.set(sinRuta);
  }

  guardar(): void {
    if (this.enviando()) return;

    this.guardado.set(null);
    this.aviso.set(null);
    this.errorEnvio.set(null);
    this.errorCampo.set(null);

    const solicitud = this.solicitud();
    if (!solicitud || !this.habilitaEdicion()) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.campos()?.revisar();
      this.errorEnvio.set(
        'Revise los campos marcados: hay datos incompletos o con un formato inválido.',
      );
      return;
    }

    this.enviando.set(true);
    this.api
      .actualizarMiFicha({
        solicitudId: solicitud.id,
        ficha: aPeticionDeFicha(this.form.getRawValue()),
      })
      .subscribe({
        next: (r) => {
          this.enviando.set(false);
          this.solicitud.set({ ...solicitud, estado: r.estadoDeLaSolicitud });

          if (r.cambios.length) {
            this.guardado.set(r.cambios);
            // La solicitud quedó atendida: deja de habilitar (criterio 4).
            this.form.disable({ emitEvent: false });
          } else {
            // Sigue vigente y el formulario sigue abierto: no se consumió.
            this.aviso.set(r.aviso);
          }
          subirAlPrincipio();
        },
        error: (e: unknown) => {
          this.enviando.set(false);
          this.manejarErrorDeEnvio(e);
          subirAlPrincipio();
        },
      });
  }

  /**
   * Traduce el rechazo del servidor. Los tres códigos propios de CU-014 dejan la
   * pantalla en un estado distinto del de un error de formato, porque no se
   * arreglan corrigiendo un campo:
   *
   * - `SOLICITUD_NO_VIGENTE` (FE-01) · alguien la resolvió mientras esta
   *   pantalla estaba abierta. Se cierra el formulario: seguir ofreciendo
   *   «Guardar» sería ofrecer un camino que ya falla.
   * - `EMPLEADO_RETIRADO` · el vínculo se cerró; la ficha pasa a consulta
   *   histórica (RN-04, RN-14) y la solicitud se canceló con él.
   * - `CAMPO_NO_HABILITADO` (FE-02) · no debería ocurrir desde esta interfaz,
   *   que deshabilita lo no habilitado. Si ocurre, el desajuste está entre
   *   `RUTA_DE_CAMPO` y el catálogo del backend, y el mensaje del servidor
   *   —que enumera los códigos— es más útil que cualquier texto de aquí.
   */
  private manejarErrorDeEnvio(e: unknown): void {
    if (!(e instanceof ErrorDeApi)) {
      this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo guardar la actualización.');
      return;
    }
    if (e.estado === 404) {
      this.noEncontrada.set(true);
      return;
    }

    const p = e.problema as (ProblemDetail & { codigo?: string; restriccion?: string }) | null;
    const codigo = codigoDeError(e);

    if (codigo === 'SOLICITUD_NO_VIGENTE' || codigo === 'EMPLEADO_RETIRADO') {
      const s = this.solicitud();
      if (s && codigo === 'SOLICITUD_NO_VIGENTE') {
        this.solicitud.set({ ...s, habilitaEdicion: false });
      }
      if (s && codigo === 'EMPLEADO_RETIRADO') {
        this.solicitud.set({ ...s, estado: 'CANCELADA_POR_RETIRO', habilitaEdicion: false });
      }
      this.form.disable({ emitEvent: false });
      this.errorEnvio.set(e.message);
      return;
    }

    const ruta =
      (p?.codigo ? RUTA_FICHA_POR_CODIGO[p.codigo] : undefined) ??
      (p?.restriccion ? RUTA_FICHA_POR_RESTRICCION[p.restriccion] : undefined);

    this.errorEnvio.set(e.message);
    if (ruta) this.errorCampo.set({ ruta, mensaje: e.message });
  }

  /** Área o dependencia: derivada del cargo (RN-21) y aquí nunca editable. */
  readonly areaDerivada = computed(() => this.ficha()?.areaDependencia ?? '—');

  etiquetaDeCampo(codigo: string): string {
    return this.etiquetaCampo[codigo] ?? codigo;
  }

  /** El valor de un campo cambiado; el dato de salud llega enmascarado. */
  valorDeCambio(valor: string | null): string {
    if (valor === null || valor === '') return '—';
    if (valor.startsWith('«dato sensible')) return 'valor no mostrado (dato de salud)';
    return valor;
  }
}

/**
 * Añade a las opciones el valor que la ficha ya tenía, si no está entre ellas.
 *
 * Es la pieza que evita un rechazo del servidor por un campo que el empleado
 * nunca tocó. `/catalogos/{codigo}/seleccionables` —la única vía que el rol
 * empleado puede leer— **excluye los valores desactivados**, y desactivar un
 * valor no lo quita a quien lo tenía asignado (CU-132 FA-01, RN-19). Un
 * `<select>` cuyo valor no figura entre sus opciones deja el control en `null`;
 * como el cuerpo de CU-014 lleva la ficha entera, el servidor leería ese `null`
 * como un cambio y respondería `CAMPO_NO_HABILITADO` sobre un campo en modo
 * consulta.
 *
 * Se añade al final y no se reordena: el orden que trae el catálogo es el suyo
 * (`orden`), y un valor retirado no pertenece a esa secuencia.
 */
export function conservandoElValorActual<T extends { id: number }>(
  opciones: T[],
  actual: number | null | undefined,
  crear: (id: number) => T,
): T[] {
  if (actual == null || opciones.some((o) => o.id === actual)) return opciones;
  return [...opciones, crear(actual)];
}

/**
 * Resuelve la solicitud de la ruta dentro de las propias del empleado
 * (DEC-118): `GET /api/solicitudes/{id}` exige rol administrador, así que el
 * filtrado es del cliente y no hay endpoint que añadir.
 *
 * Una solicitud ajena y una inexistente devuelven lo mismo —`null`— igual que
 * hace el servidor al guardar, y por el mismo motivo: un «no es suya»
 * distinguible de un «no existe» confirmaría que existe, y bastaría probar
 * identificadores para averiguar qué solicitudes hay en el sistema.
 */
export function solicitudDeLaLista(propias: readonly Solicitud[], id: number | null): Solicitud | null {
  if (id === null) return null;
  return propias.find((s) => s.id === id) ?? null;
}
