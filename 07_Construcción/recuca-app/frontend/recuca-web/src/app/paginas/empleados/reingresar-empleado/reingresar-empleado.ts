import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { ProblemDetail } from '../../../nucleo/sesion';
import {
  CODIGOS_DE_CATALOGO,
  CodigoCatalogo,
  Empleados,
  ETIQUETAS_CAMPO_EMPLEADO,
  ETIQUETAS_TIPO_DOCUMENTO,
  FichaCompleta,
  FilaDeCargo,
  FilaDeValor,
  PeticionDeReingreso,
  RespuestaDeReingreso,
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
 * CU-127 · Registrar el reingreso de un empleado retirado. Dos puntos de
 * entrada, la misma pantalla (DEC-113):
 * - «Registrar reingreso» en la ficha del retirado (CU-009).
 * - El aviso de CU-007 FA-02, cuando el administrador teclea en el alta una
 *   cédula que ya existe en el histórico.
 *
 * El servidor exige la ficha completa (`PeticionDeReingreso.ficha` es
 * obligatoria): el paso 3 dice «confirma y actualiza los datos de registro del
 * Anexo D», así que esta pantalla reutiliza exactamente el mismo formulario de
 * seis grupos que CU-007 y CU-008, precargado con lo que la persona tenía
 * antes de retirarse (`rellenarGrupoDeFicha`) para que el administrador
 * corrija en vez de volver a escribir todo.
 *
 * El correo sigue la misma regla que CU-008: bloqueado si la persona ya iba a
 * iniciar sesión alguna vez (es su identidad de acceso, y este mismo caso de
 * uso está a punto de rehabilitarla).
 *
 * FE-01 · la cédula es de un empleado activo: no procede el reingreso, se
 * remite a la ficha vigente. DEC-095 · la fecha de reingreso no puede ser
 * anterior al retiro del vínculo anterior: lo rechaza el servidor
 * (`REINGRESO_ANTERIOR_AL_RETIRO`) y se muestra en el campo, no en un 400 mudo.
 */
@Component({
  selector: 'recuca-reingresar-empleado',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, CamposDeLaFicha],
  templateUrl: './reingresar-empleado.html',
  styleUrl: './reingresar-empleado.scss',
})
export class ReingresarEmpleado implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(Empleados);
  private readonly destroyRef = inject(DestroyRef);

  readonly etiquetaTipoDoc = ETIQUETAS_TIPO_DOCUMENTO;
  readonly etiquetaCampo = ETIQUETAS_CAMPO_EMPLEADO;

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly noEncontrado = signal(false);
  readonly errorCarga = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);

  readonly enviando = signal(false);
  /** Mensaje de cabecera cuando el servidor rechaza el reingreso. */
  readonly errorEnvio = signal<string | null>(null);
  /** Campo de la fecha de reingreso que el servidor señaló (no es parte de la ficha). */
  readonly errorCampoFecha = signal<{ ruta: string; mensaje: string } | null>(null);
  /** Campo de la ficha que el servidor señaló. */
  readonly errorCampoFicha = signal<{ ruta: string; mensaje: string } | null>(null);
  /** Al intentar enviar, se muestran los errores de la fecha aunque no se hayan tocado. */
  private readonly revisionFecha = signal(false);

  /** El correo se bloquea si el empleado ya inició sesión alguna vez (misma regla que CU-008). */
  readonly correoBloqueado = signal(false);
  readonly correoNota = computed(() =>
    this.correoBloqueado()
      ? 'Bloqueado: la persona ya inició sesión antes de retirarse y el correo es su identidad de '
        + 'acceso. Un cambio de correo se gestiona con el administrador.'
      : 'Editable: la persona nunca llegó a iniciar sesión con este correo.',
  );

  readonly opcionesCatalogo = signal<Partial<Record<CodigoCatalogo, FilaDeValor[]>>>({});
  readonly opcionesCargo = signal<FilaDeCargo[]>([]);

  /** Paso 9 · el resultado. */
  readonly resultado = signal<RespuestaDeReingreso | null>(null);

  readonly form = this.fb.nonNullable.group({
    fechaDeReingreso: [''],
    ficha: construirGrupoDeFicha(this.fb),
  });

  private readonly campos = viewChild(CamposDeLaFicha);

  private readonly cargoIdSel = toSignal(
    this.form.controls.ficha.controls.laboral.controls.cargoId.valueChanges,
    { initialValue: '' },
  );

  /** Área o dependencia: se lee del cargo, no se digita (RN-21). */
  readonly areaDerivada = computed(() => {
    const id = Number(this.cargoIdSel());
    return this.opcionesCargo().find((c) => c.id === id)?.areaDependencia ?? '—';
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      this.cargar();
    });

    this.form.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      if (this.errorCampoFecha() || this.errorCampoFicha() || this.errorEnvio()) {
        this.errorCampoFecha.set(null);
        this.errorCampoFicha.set(null);
        this.errorEnvio.set(null);
      }
    });
  }

  cargar(): void {
    const id = this.id();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.errorCarga.set(null);
    this.resultado.set(null);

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
    rellenarGrupoDeFicha(this.form.controls.ficha, f.ficha);
    this.correoBloqueado.set(!!f.cuentaDeAcceso?.yaInicioSesion);
    const correo = this.form.controls.ficha.controls.identidad.controls.correo;
    if (this.correoBloqueado()) correo.disable();
    else correo.enable();
  }

  guardar(): void {
    if (this.enviando()) return;

    this.errorEnvio.set(null);
    this.errorCampoFecha.set(null);
    this.errorCampoFicha.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.revisionFecha.set(true);
      this.campos()?.revisar();
      this.errorEnvio.set(
        'Revise los campos marcados: hay datos incompletos o con un formato inválido.',
      );
      return;
    }

    const id = this.id();
    if (id === null) return;

    let peticion: PeticionDeReingreso;
    try {
      const v = this.form.getRawValue();
      peticion = {
        fechaDeReingreso: v.fechaDeReingreso.trim() === '' ? null : v.fechaDeReingreso,
        ficha: aPeticionDeFicha(v.ficha),
      };
    } catch (error: unknown) {
      // Que algo lance aquí no debería ocurrir (DEC-111: la plantilla garantiza
      // el tipo), pero si ocurre, la pantalla no debe quedar muda.
      console.error('No se pudo construir la petición de reingreso:', error);
      this.errorEnvio.set(
        'No se pudieron preparar los datos del formulario. Revise los campos e intente de nuevo.',
      );
      subirAlPrincipio();
      return;
    }

    this.enviando.set(true);
    this.api.registrarReingreso(id, peticion).subscribe({
      next: (r) => {
        this.enviando.set(false);
        this.resultado.set(r);
        subirAlPrincipio();
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.manejarErrorDeEnvio(e);
        subirAlPrincipio();
      },
    });
  }

  private manejarErrorDeEnvio(e: unknown): void {
    if (!(e instanceof ErrorDeApi)) {
      this.errorEnvio.set(e instanceof Error ? e.message : 'No se pudo registrar el reingreso.');
      return;
    }

    const p = e.problema as (ProblemDetail & { codigo?: string; restriccion?: string }) | null;

    if (p?.codigo === 'EMPLEADO_YA_ACTIVO') {
      // FE-01: alguien más lo reingresó mientras esta pantalla estaba abierta.
      // Se recarga la ficha para que el panel de «ya activo» refleje el estado
      // real, en vez de dejar un formulario que ya no aplica.
      this.cargar();
      return;
    }

    this.errorEnvio.set(e.message);

    if (p?.codigo === 'REINGRESO_ANTERIOR_AL_RETIRO') {
      this.revisionFecha.set(true);
      this.errorCampoFecha.set({ ruta: 'fechaDeReingreso', mensaje: e.message });
      return;
    }

    const rutaFicha =
      (p?.codigo ? RUTA_FICHA_POR_CODIGO[p.codigo] : undefined) ??
      (p?.restriccion ? RUTA_FICHA_POR_RESTRICCION[p.restriccion] : undefined);

    if (rutaFicha) {
      this.errorCampoFicha.set({ ruta: rutaFicha, mensaje: e.message });
    } else {
      // Sin campo concreto, que la revisión del subcomponente igual se dispare.
      this.campos()?.revisar();
    }
  }

  marcadoFecha(ruta: string): boolean {
    const c = this.form.get(ruta);
    return (!!c && c.invalid && this.debeVerseFecha(c)) || this.errorCampoFecha()?.ruta === ruta;
  }

  ayudaFecha(ruta: string): string | null {
    const c = this.form.get(ruta);
    if (c && c.invalid && this.debeVerseFecha(c)) return 'Revise este dato.';
    const s = this.errorCampoFecha();
    return s && s.ruta === ruta ? s.mensaje : null;
  }

  private debeVerseFecha(c: AbstractControl): boolean {
    return c.touched || c.dirty || this.revisionFecha();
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
