import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ProblemDetail } from '../../../nucleo/sesion';
import {
  CampoCambiado,
  CODIGOS_DE_CATALOGO,
  CodigoCatalogo,
  Empleados,
  ETIQUETAS_CAMPO_EMPLEADO,
  ETIQUETAS_TIPO_CONTRATO,
  ETIQUETAS_TIPO_DOCUMENTO,
  FichaCompleta,
  FilaDeCargo,
  FilaDeValor,
} from '../../../nucleo/empleados';
import { CamposDeLaFicha } from '../ficha-compartida/campos-de-ficha';
import {
  RUTA_FICHA_POR_CODIGO,
  RUTA_FICHA_POR_RESTRICCION,
  aPeticionDeFicha,
  construirGrupoDeFicha,
  rellenarGrupoDeFicha,
} from '../ficha-compartida/ficha-form';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/**
 * CU-008 · Editar la información de un empleado. Se abre desde «Editar ficha» en
 * la ficha de CU-009 y solo el administrador llega aquí (criterio de aceptación
 * 4: el empleado no puede alcanzar esta funcionalidad por ninguna vía; su vía es
 * CU-014, condicionada a una solicitud).
 *
 * El formulario carga la ficha entera de CU-009 y la reenvía completa por
 * `PUT /api/empleados/{id}` (mismo modelo, `PeticionDeFicha` = `RespuestaDeFicha`).
 * El servidor calcula el diferencial y lo audita campo a campo (RF-EMP-05,
 * RN-07); esta pantalla solo confirma qué cambió (paso 7).
 *
 * Los seis grupos del Anexo D los pinta `CamposDeLaFicha`, compartido con CU-007.
 * Lo propio de esta pantalla:
 * - **El documento de identidad** (RN-01, FE-02) se muestra de solo lectura como
 *   dato de contexto: no forma parte del cuerpo de la edición.
 * - **El correo, tras el primer inicio de sesión** (FA-01 / FE-01, RF-USR-01), va
 *   deshabilitado. El indicador real es `cuentaDeAcceso.yaInicioSesion` de CU-009:
 *   el backend lo obtiene por un puerto pequeño entre contextos
 *   (`AccesoDelEmpleado`), no consultando la tabla de cuentas de M01. Ese
 *   principio de «puerto diminuto» es el que DEC-066 aplica a otro puerto
 *   —`EstadoDelEmpleado`, de CU-003 y CU-130—; aquí se sigue por analogía.
 * - **Tipo de contrato y fecha de ingreso** (paso 2, RN-21): derivados; se
 *   muestran de solo lectura con la nota de dónde se corrigen (M04 no existe: el
 *   mismo marcador de posición de la ficha).
 *
 * RN-04 · un empleado retirado no se edita: si `editable` es falso, la pantalla
 * se queda en modo consulta y remite a la ficha.
 */
@Component({
  selector: 'recuca-editar-empleado',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, CamposDeLaFicha],
  templateUrl: './editar-empleado.html',
  styleUrl: './editar-empleado.scss',
})
export class EditarEmpleado implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly etiquetaCampo = ETIQUETAS_CAMPO_EMPLEADO;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);

  readonly enviando = signal(false);
  /** Mensaje de cabecera cuando el servidor rechaza la edición (FE-03). */
  readonly errorEnvio = signal<string | null>(null);
  /** Campo concreto que el servidor señaló, con su mensaje (FE-03). */
  readonly errorCampo = signal<{ ruta: string; mensaje: string } | null>(null);
  /** Resultado de una edición aplicada: qué campos cambiaron (paso 7). */
  readonly guardado = signal<CampoCambiado[] | null>(null);
  /** Se guardó sin tocar nada: 200, sin asiento (paso 7, caso trivial). */
  readonly sinCambios = signal(false);

  /** El correo se bloquea si el empleado ya inició sesión alguna vez (FE-01). */
  readonly correoBloqueado = signal(false);

  /** Nota bajo el campo correo: distinta según esté bloqueado o no (FE-01 / FA-01). */
  readonly correoNota = computed(() =>
    this.correoBloqueado()
      ? 'Bloqueado: el empleado ya inició sesión y el correo es su identidad de acceso (FE-01). ' +
        'Un cambio de correo tras el primer ingreso se gestiona con el administrador.'
      : 'Editable solo porque el empleado aún no ha iniciado sesión (FA-01). Después será su ' +
        'identidad de acceso y quedará bloqueado.',
  );

  /** Opciones de cada catálogo: los activos más el valor que la ficha ya tenía. */
  readonly opcionesCatalogo = signal<Partial<Record<CodigoCatalogo, FilaDeValor[]>>>({});
  readonly opcionesCargo = signal<FilaDeCargo[]>([]);

  readonly form = construirGrupoDeFicha(this.fb);

  private readonly campos = viewChild(CamposDeLaFicha);

  /** El cargo elegido, como señal, para derivar el área en vivo (RN-21). */
  private readonly cargoIdSel = toSignal(this.form.controls.laboral.controls.cargoId.valueChanges, {
    initialValue: '',
  });

  /** Área o dependencia: se lee del cargo, no se digita (RN-21, DEC-021). */
  readonly areaDerivada = computed(() => {
    const id = Number(this.cargoIdSel());
    return this.opcionesCargo().find((c) => c.id === id)?.areaDependencia ?? '—';
  });

  ngOnInit(): void {
    // Cualquier cambio en el formulario retira el señalamiento del servidor: lo
    // que se acaba de corregir deja de estar marcado (FE-03).
    this.form.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      if (this.errorCampo() || this.errorEnvio()) {
        this.errorCampo.set(null);
        this.errorEnvio.set(null);
      }
    });

    // `paramMap` y no `snapshot` (DEC-131): Angular reutiliza este componente
    // cuando solo cambia `:id`, y el `snapshot` se leería una sola vez. Con un
    // enlace directo de una edición a otra, la pantalla habría seguido mostrando —y
    // guardando— el empleado anterior bajo la URL del nuevo.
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
    this.errorCarga.set(null);
    this.guardado.set(null);
    this.sinCambios.set(false);
    // Nada de la edición anterior debe sobrevivir a un cambio de empleado: ni su
    // ficha, ni los errores del servidor, ni el «tocado» del formulario.
    this.ficha.set(null);
    this.errorEnvio.set(null);
    this.errorCampo.set(null);
    this.form.markAsPristine();
    this.form.markAsUntouched();

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    forkJoin({
      ficha: this.api.ficha(id),
      catalogos: forkJoin(CODIGOS_DE_CATALOGO.map((c) => this.api.valoresDeCatalogo(c))),
      cargos: this.api.cargosTodos(),
    }).subscribe({
      next: ({ ficha, catalogos, cargos }) => {
        this.ficha.set(ficha);
        this.prepararOpciones(ficha, catalogos, cargos);
        this.rellenar(ficha);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) {
          this.noEncontrado.set(true);
        } else {
          this.errorCarga.set(e instanceof Error ? e.message : 'No se pudo cargar la ficha.');
        }
      },
    });
  }

  /** Opciones de selección: los valores activos, más el que la ficha ya tenía. */
  private prepararOpciones(
    f: FichaCompleta,
    catalogos: FilaDeValor[][],
    cargos: FilaDeCargo[],
  ): void {
    const mapas: Partial<Record<CodigoCatalogo, FilaDeValor[]>> = {};
    CODIGOS_DE_CATALOGO.forEach((codigo, i) => {
      const seleccionado = this.idInicialDeCatalogo(f, codigo);
      mapas[codigo] = catalogos[i].filter((v) => v.estado === 'ACTIVO' || v.id === seleccionado);
    });
    this.opcionesCatalogo.set(mapas);

    const cargoActual = f.ficha.laboral.cargoId;
    this.opcionesCargo.set(cargos.filter((c) => c.estado === 'ACTIVO' || c.id === cargoActual));
  }

  private idInicialDeCatalogo(f: FichaCompleta, codigo: CodigoCatalogo): number | null {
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

  private rellenar(f: FichaCompleta): void {
    rellenarGrupoDeFicha(this.form, f.ficha);
    this.correoBloqueado.set(!!f.cuentaDeAcceso?.yaInicioSesion);
    const correo = this.form.controls.identidad.controls.correo;
    if (this.correoBloqueado()) correo.disable();
    else correo.enable();
  }

  guardar(): void {
    if (this.enviando()) return;

    this.guardado.set(null);
    this.sinCambios.set(false);
    this.errorEnvio.set(null);
    this.errorCampo.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.campos()?.revisar();
      this.errorEnvio.set(
        'Revise los campos marcados: hay datos incompletos o con un formato inválido.',
      );
      return;
    }

    const id = this.id();
    if (id === null) return;

    this.enviando.set(true);
    this.api.editarFicha(id, aPeticionDeFicha(this.form.getRawValue())).subscribe({
      next: (r) => {
        this.enviando.set(false);
        if (r.huboCambios) {
          this.guardado.set(r.camposModificados);
        } else {
          this.sinCambios.set(true);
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
   * Traduce el rechazo del servidor a un mensaje de cabecera y, cuando se puede,
   * al campo concreto (FE-03). El formulario conserva lo diligenciado.
   */
  private manejarErrorDeEnvio(e: unknown): void {
    if (!(e instanceof ErrorDeApi)) {
      this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo guardar la edición.');
      return;
    }
    if (e.estado === 404) {
      this.noEncontrado.set(true);
      return;
    }

    const p = e.problema as (ProblemDetail & { codigo?: string; restriccion?: string }) | null;
    const ruta =
      (p?.codigo ? RUTA_FICHA_POR_CODIGO[p.codigo] : undefined) ??
      (p?.restriccion ? RUTA_FICHA_POR_RESTRICCION[p.restriccion] : undefined);

    if (p?.codigo === 'EMPLEADO_RETIRADO_NO_EDITABLE') {
      // RN-04: dejó de ser editable entre que se abrió la pantalla y se guardó.
      const f = this.ficha();
      if (f) this.ficha.set({ ...f, editable: false });
    }

    this.errorEnvio.set(e.message);
    if (ruta) this.errorCampo.set({ ruta, mensaje: e.message });
  }

  etiquetaDeCampo(codigo: string): string {
    return this.etiquetaCampo[codigo] ?? codigo;
  }

  /** El valor de un campo cambiado, para la confirmación; enmascara el dato sensible. */
  valorDeCambio(valor: string | null): string {
    if (valor === null || valor === '') return '—';
    if (valor.startsWith('«dato sensible')) return 'valor no mostrado (dato de salud)';
    return valor;
  }
}

// RUTA_FICHA_POR_CODIGO y RUTA_FICHA_POR_RESTRICCION viven en ficha-form.ts.
//
// Se quitaron de aquí dos entradas que no correspondían a este endpoint:
// EXPEDICION_ANTERIOR_AL_NACIMIENTO, EXPEDICION_FUTURA y la restricción
// ck_empleado_expedicion son del documento de identidad, que PUT /{id} ni
// siquiera recibe (RN-01, FE-02: el documento es de solo lectura en CU-008).
// Ese código nunca podía llegar por esta vía; era un residuo copiado de
// crear-empleado.ts.
