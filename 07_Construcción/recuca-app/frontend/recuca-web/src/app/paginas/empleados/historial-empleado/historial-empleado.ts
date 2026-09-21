import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { Empleados, FichaCompleta } from '../../../nucleo/empleados';
import {
  AsientoDeHistorial,
  GRUPOS_DE_ACCIONES,
  Historial,
  NombresActuales,
  PaginaDeHistorial,
  actorDe,
  cambiosDe,
  catalogosQueNecesita,
  etiquetaDeAccion,
  etiquetaDeClave,
  finDelDiaExclusivo,
  inicioDelDia,
  valorLegible,
} from '../../../nucleo/historial';
import { ErrorDeApi } from '../../../nucleo/interceptores';

/** Un asiento ya preparado para la plantilla. */
interface EntradaDeHistorial {
  asiento: AsientoDeHistorial;
  accion: string;
  actor: string;
  vinculo: string;
  fallido: boolean;
  /**
   * Por clave: `sinAntes` cuando esa clave no está en `valorAnterior` (un alta,
   * una solicitud recién creada, o un dato que el retiro añade, como la fecha):
   * se muestra el valor sin flecha, porque «— → 2» sugeriría que antes había un
   * valor vacío registrado, y no lo había.
   */
  cambios: { clave: string; etiqueta: string; sinAntes: boolean; antes: string; despues: string }[];
}

/**
 * CU-015 · Consultar el historial de auditoría de un empleado.
 *
 * Se abre desde la ficha (paso 1) y es, en el servidor, la misma consulta de
 * CU-005 con el filtro por empleado ya puesto (paso 2, «include» CU-005). Esta
 * pantalla no tiene ninguna acción de edición ni de borrado: la auditoría no se
 * modifica (criterio 3, RN-19). Lo que se decidió para construirla está en
 * DEC-136 a DEC-140:
 *
 * - **Paso 3 · «usuario que ejecutó».** El asiento no trae nombre; se muestra
 *   por rol, cuenta de respaldo y origen del cambio (DEC-138, RN-06).
 * - **Paso 3 · campo, valor anterior y nuevo.** Los valores llegan como texto
 *   JSON con claves que dependen de la acción; se listan todas, con etiqueta
 *   legible cuando existe y el código tal cual cuando no. Los id de cargo y de
 *   catálogo se muestran con su **nombre actual** (DEC-137), y así se advierte.
 * - **Paso 4 · filtros.** Rango de fechas (una, las dos o ninguna, DEC-136) y
 *   tipo de cambio. Se aplican al pulsar «Aplicar», no al teclear: cada
 *   consulta deja un asiento `BITACORA_CONSULTADA` (DEC-068) y una consulta por
 *   pulsación llenaría la bitácora de ruido (DEC-139).
 * - **FA-01 · varios periodos.** Cada asiento lleva la marca de su vínculo; los
 *   de la cuenta y el acceso, que no cuelgan de ninguno, dicen «De la persona».
 *
 * Lee el `:id` con `paramMap` y no con `snapshot` (DEC-131): el router reutiliza
 * el componente si solo cambia el parámetro.
 */
@Component({
  selector: 'recuca-historial-empleado',
  imports: [RouterLink, DatePipe, ReactiveFormsModule],
  templateUrl: './historial-empleado.html',
  styleUrl: './historial-empleado.scss',
})
export class HistorialEmpleado implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly empleados = inject(Empleados);
  private readonly historial = inject(Historial);
  private readonly destroyRef = inject(DestroyRef);

  readonly gruposDeAcciones = GRUPOS_DE_ACCIONES;
  readonly etiquetaDeAccion = etiquetaDeAccion;

  readonly filtros = inject(FormBuilder).nonNullable.group({
    desde: '',
    hasta: '',
    accion: '',
  });

  readonly id = signal<number | null>(null);
  readonly cargando = signal(true);
  readonly consultando = signal(false);
  readonly noEncontrado = signal(false);
  readonly error = signal<string | null>(null);
  readonly errorFiltro = signal<string | null>(null);
  readonly ficha = signal<FichaCompleta | null>(null);
  readonly resultado = signal<PaginaDeHistorial | null>(null);
  /** Los filtros con que se pidió el resultado que está en pantalla. */
  readonly filtrosAplicados = signal({ desde: '', hasta: '', accion: '' });

  private readonly pagina = signal(0);
  private readonly nombres = signal<NombresActuales>({ catalogos: {} });
  private consulta?: Subscription;

  /** id del periodo → «Vínculo n.º N», a partir de la ficha (FA-01). */
  private readonly vinculos = computed(() => {
    const f = this.ficha();
    const mapa = new Map<number, string>();
    if (!f) return mapa;
    for (const p of f.periodosCerrados) mapa.set(p.id, `Vínculo n.º ${p.numeroVinculo}`);
    if (f.periodoVigente) {
      mapa.set(f.periodoVigente.id, `Vínculo n.º ${f.periodoVigente.numeroVinculo} · vigente`);
    }
    return mapa;
  });

  readonly entradas = computed<EntradaDeHistorial[]>(() => {
    const r = this.resultado();
    if (!r) return [];
    const nombres = this.nombres();
    const vinculos = this.vinculos();
    return r.asientos.map((a) => {
      const cambios = cambiosDe(a);
      return {
        asiento: a,
        accion: etiquetaDeAccion(a.accion),
        actor: actorDe(a),
        vinculo:
          a.periodoLaboralId === null
            ? 'De la persona'
            : (vinculos.get(a.periodoLaboralId) ?? `Vínculo #${a.periodoLaboralId}`),
        fallido: a.resultado === 'FALLIDO',
        cambios: cambios.map((c) => ({
          clave: c.clave,
          etiqueta: etiquetaDeClave(c.clave),
          sinAntes: c.antes === undefined,
          antes: valorLegible(c.clave, c.antes, nombres),
          despues: valorLegible(c.clave, c.despues, nombres),
        })),
      };
    });
  });

  /** ¿Algún valor en pantalla es un nombre de catálogo resuelto hoy? (DEC-137) */
  readonly muestraNombresActuales = computed(() => {
    const r = this.resultado();
    if (!r) return false;
    const n = catalogosQueNecesita(r.asientos);
    return n.cargos || n.catalogos.length > 0;
  });

  readonly paginas = computed(() => {
    const r = this.resultado();
    return r ? Math.ceil(r.total / r.tamanoPagina) : 0;
  });

  /** «Mostrando 1–100 de 248», o `null` si no hay resultados. */
  readonly rango = computed(() => {
    const r = this.resultado();
    if (!r || r.total === 0) return null;
    const desde = r.pagina * r.tamanoPagina + 1;
    return { desde, hasta: desde + r.asientos.length - 1, total: r.total };
  });

  /** Ventana de hasta cinco números de página alrededor de la actual. */
  readonly paginasVisibles = computed<number[]>(() => {
    const r = this.resultado();
    const total = this.paginas();
    if (!r || total <= 1) return [];
    const ventana = 5;
    const fin = Math.min(total, Math.max(ventana, r.pagina + 3));
    const ini = Math.max(0, fin - ventana);
    return Array.from({ length: fin - ini }, (_, i) => ini + i);
  });

  readonly hayFiltrosAplicados = computed(() => {
    const f = this.filtrosAplicados();
    return !!(f.desde || f.hasta || f.accion);
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((parametros) => {
      const id = Number(parametros.get('id'));
      this.id.set(Number.isInteger(id) && id > 0 ? id : null);
      // Nada del empleado anterior sigue en pantalla (DEC-131).
      this.filtros.reset({ desde: '', hasta: '', accion: '' });
      this.filtrosAplicados.set({ desde: '', hasta: '', accion: '' });
      this.pagina.set(0);
      this.cargar();
    });
  }

  /** Primero la ficha —nombre, vínculos y FE de empleado inexistente—; luego el historial. */
  cargar(): void {
    const id = this.id();
    this.consulta?.unsubscribe();
    this.cargando.set(true);
    this.noEncontrado.set(false);
    this.error.set(null);
    this.errorFiltro.set(null);
    this.ficha.set(null);
    this.resultado.set(null);

    if (id === null) {
      this.cargando.set(false);
      this.noEncontrado.set(true);
      return;
    }

    this.empleados.ficha(id).subscribe({
      next: (f) => {
        if (this.id() !== id) return;
        this.ficha.set(f);
        this.consultar();
      },
      error: (e: unknown) => {
        if (this.id() !== id) return;
        this.cargando.set(false);
        if (e instanceof ErrorDeApi && e.estado === 404) {
          this.noEncontrado.set(true);
        } else {
          this.error.set(e instanceof Error ? e.message : 'No se pudo cargar el historial.');
        }
      },
    });
  }

  aplicar(): void {
    const { desde, hasta } = this.filtros.getRawValue();
    // El servidor también lo rechaza (409 RANGO_DE_FECHAS_INVALIDO); comprobarlo
    // aquí evita gastar una consulta —que queda auditada— en algo que no procede.
    if (desde && hasta && hasta < desde) {
      this.errorFiltro.set('La fecha final no puede ser anterior a la inicial.');
      return;
    }
    this.filtrosAplicados.set(this.filtros.getRawValue());
    this.pagina.set(0);
    this.consultar();
  }

  limpiar(): void {
    this.filtros.reset({ desde: '', hasta: '', accion: '' });
    if (!this.hayFiltrosAplicados()) return;
    this.filtrosAplicados.set({ desde: '', hasta: '', accion: '' });
    this.pagina.set(0);
    this.consultar();
  }

  irAPagina(numero: number): void {
    const r = this.resultado();
    if (!r || numero < 0 || numero >= this.paginas() || numero === r.pagina) return;
    this.pagina.set(numero);
    this.consultar();
  }

  private consultar(): void {
    const id = this.id();
    if (id === null) return;
    const f = this.filtrosAplicados();
    this.consulta?.unsubscribe();
    this.consultando.set(true);
    this.errorFiltro.set(null);

    this.consulta = this.historial
      .consultar(id, {
        desde: f.desde ? inicioDelDia(f.desde) : undefined,
        hasta: f.hasta ? finDelDiaExclusivo(f.hasta) : undefined,
        accion: f.accion || undefined,
        pagina: this.pagina(),
        tamanoPagina: Historial.TAMANO_PAGINA,
      })
      .subscribe({
        next: (r) => {
          this.resultado.set(r);
          this.cargando.set(false);
          this.consultando.set(false);
          this.resolverNombres(r);
        },
        error: (e: unknown) => {
          this.cargando.set(false);
          this.consultando.set(false);
          if (e instanceof ErrorDeApi && e.estado === 409) {
            // RANGO_DE_FECHAS_INVALIDO: es un problema del filtro, no de la pantalla.
            this.errorFiltro.set(e.message);
          } else if (e instanceof ErrorDeApi && e.estado === 404) {
            this.noEncontrado.set(true);
          } else {
            this.error.set(e instanceof Error ? e.message : 'No se pudo cargar el historial.');
          }
        },
      });
  }

  /**
   * DEC-137 · solo los catálogos que los asientos en pantalla referencian, con
   * la caché de sesión de `Empleados`. Si una lista falla, el valor se queda en
   * `#id`: el historial se muestra igual.
   */
  private resolverNombres(r: PaginaDeHistorial): void {
    const necesita = catalogosQueNecesita(r.asientos);
    if (necesita.cargos && !this.nombres().cargos) {
      this.empleados.cargosTodos().subscribe({
        next: (cargos) =>
          this.nombres.update((n) => ({
            ...n,
            cargos: new Map(cargos.map((c) => [c.id, c.nombre])),
          })),
        error: () => this.nombres.update((n) => ({ ...n, cargos: new Map() })),
      });
    }
    for (const codigo of necesita.catalogos) {
      if (this.nombres().catalogos[codigo]) continue;
      this.empleados.valoresDeCatalogo(codigo).subscribe({
        next: (valores) =>
          this.nombres.update((n) => ({
            ...n,
            catalogos: { ...n.catalogos, [codigo]: new Map(valores.map((v) => [v.id, v.nombre])) },
          })),
        error: () =>
          this.nombres.update((n) => ({
            ...n,
            catalogos: { ...n.catalogos, [codigo]: new Map() },
          })),
      });
    }
  }
}
