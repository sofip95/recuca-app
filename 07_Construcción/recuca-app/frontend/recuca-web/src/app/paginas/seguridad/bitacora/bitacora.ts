import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import {
  Bitacora,
  GRUPOS_DE_ACCIONES_DE_BITACORA,
  ETIQUETAS_DE_ENTIDAD,
  comoFecha,
  etiquetaDeEntidad,
  etiquetaDeOrigen,
  hastaDeLaConsulta,
  problemaDelRango,
  rangoInicial,
  usuarioDe,
} from '../../../nucleo/bitacora';
import { Empleados } from '../../../nucleo/empleados';
import {
  AsientoDeHistorial,
  NombresActuales,
  PaginaDeHistorial,
  cambiosDe,
  catalogosQueNecesita,
  etiquetaDeAccion,
  etiquetaDeClave,
  inicioDelDia,
  valorLegible,
} from '../../../nucleo/historial';
import { ErrorDeApi } from '../../../nucleo/interceptores';

/** Un asiento ya preparado para la plantilla. */
interface EntradaDeBitacora {
  asiento: AsientoDeHistorial;
  accion: string;
  entidad: string;
  usuario: string;
  origen: string;
  fallido: boolean;
  /** «Cuenta de acceso n.º 5», o `null` si el asiento no apunta a una fila concreta. */
  entidadConId: string | null;
  cambios: { clave: string; etiqueta: string; sinAntes: boolean; antes: string; despues: string }[];
}

interface FiltrosAplicados {
  desde: string;
  hasta: string;
  accion: string;
  entidadTipo: string;
  usuarioId: number | null;
  /** `hasta` exclusivo que se envió; se mantiene al pasar de página. Ver `hastaDeLaConsulta`. */
  hastaEnviado: string;
}

/**
 * CU-005 · Consultar la bitácora de auditoría.
 *
 * Solo lectura: esta pantalla no tiene ninguna acción de edición ni de borrado, y el
 * servidor solo expone `GET` (criterio 2, RN-19). Lo decidido para construirla está
 * en DEC-148 a DEC-151:
 *
 * - **Paso 1.** Se abre con los últimos siete días; el administrador puede ampliarlos
 *   hasta 366 (FE-02).
 * - **Paso 2.** Cada asiento muestra fecha y hora, usuario, acción, entidad y resultado.
 *   El usuario es el actor —rol y número de cuenta, sin nombre— (DEC-138).
 * - **Paso 3.** Rango, acción y entidad se eligen en la barra. El *usuario* no se
 *   elige de una lista —no hay endpoint que liste cuentas—: en cada asiento, «Ver solo
 *   este usuario» aplica su cuenta como filtro, que se ve como un chip y se quita.
 * - **Pasos 5 y 6.** No hay endpoint de detalle: el detalle se arma con la misma fila,
 *   que ya trae los valores anterior y nuevo (igual que CU-015).
 * - **Exportar (FA-01) queda fuera** de este ciclo: CU-118-A es de M13 y `Recuca_Alcance_Practica`
 *   deja fuera «M13 (resto)».
 *
 * **Los filtros se aplican al pulsar «Aplicar»**, no al teclear: cada consulta deja un
 * asiento `BITACORA_CONSULTADA` (DEC-068). Y `hasta` se fija en el instante de
 * consultar —según el reloj del servidor—, para que ese asiento no desplace las páginas.
 */
@Component({
  selector: 'recuca-bitacora',
  imports: [RouterLink, DatePipe, ReactiveFormsModule],
  templateUrl: './bitacora.html',
  styleUrl: './bitacora.scss',
})
export class BitacoraPagina implements OnInit {
  private readonly bitacora = inject(Bitacora);
  private readonly empleados = inject(Empleados);

  readonly gruposDeAcciones = GRUPOS_DE_ACCIONES_DE_BITACORA;
  readonly entidades = Object.entries(ETIQUETAS_DE_ENTIDAD);
  readonly etiquetaDeAccion = etiquetaDeAccion;
  /** «Hoy» para el `max` de los campos de fecha: no hay bitácora del futuro. */
  readonly hoy = comoFecha(new Date());

  readonly filtros = inject(FormBuilder).nonNullable.group({
    desde: '',
    hasta: '',
    accion: '',
    entidadTipo: '',
  });

  /** El usuario elegido con «Ver solo este usuario»; se muestra como chip. */
  readonly usuario = signal<{ id: number; rotulo: string } | null>(null);

  readonly cargando = signal(true);
  readonly consultando = signal(false);
  readonly error = signal<string | null>(null);
  readonly errorFiltro = signal<string | null>(null);
  readonly resultado = signal<PaginaDeHistorial | null>(null);
  readonly filtrosAplicados = signal<FiltrosAplicados | null>(null);
  /** Hora en que se hizo la consulta que está en pantalla. */
  readonly consultadoA = signal<Date | null>(null);
  /** Asientos con el detalle abierto. */
  readonly abiertos = signal<ReadonlySet<number>>(new Set());

  private readonly pagina = signal(0);
  private readonly nombres = signal<NombresActuales>({ catalogos: {} });
  private consulta?: Subscription;

  readonly entradas = computed<EntradaDeBitacora[]>(() => {
    const r = this.resultado();
    if (!r) return [];
    const nombres = this.nombres();
    return r.asientos.map((a) => ({
      asiento: a,
      accion: etiquetaDeAccion(a.accion),
      entidad: etiquetaDeEntidad(a.entidadTipo),
      usuario: usuarioDe(a),
      origen: etiquetaDeOrigen(a.origenCambio),
      fallido: a.resultado === 'FALLIDO',
      entidadConId:
        a.entidadTipo !== null && a.entidadId !== null
          ? `${etiquetaDeEntidad(a.entidadTipo)} n.º ${a.entidadId}`
          : null,
      cambios: cambiosDe(a).map((c) => ({
        clave: c.clave,
        etiqueta: etiquetaDeClave(c.clave),
        sinAntes: c.antes === undefined,
        antes: valorLegible(c.clave, c.antes, nombres),
        despues: valorLegible(c.clave, c.despues, nombres),
      })),
    }));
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

  /** ¿Hay algo aplicado además del rango? Decide qué dice FE-01. */
  readonly hayFiltrosAdicionales = computed(() => {
    const f = this.filtrosAplicados();
    return !!f && !!(f.accion || f.entidadTipo || f.usuarioId !== null);
  });

  ngOnInit(): void {
    this.restablecer();
  }

  /** Paso 1: los registros más recientes, últimos siete días, sin más filtros. */
  restablecer(): void {
    this.filtros.reset({ ...rangoInicial(new Date()), accion: '', entidadTipo: '' });
    this.usuario.set(null);
    this.aplicar();
  }

  aplicar(usuario: { id: number; rotulo: string } | null | undefined = undefined): void {
    const { desde, hasta, accion, entidadTipo } = this.filtros.getRawValue();
    const ahora = new Date();
    // FE-02: se pide acotar ANTES de ejecutar. El servidor también lo rechaza (409), pero
    // comprobarlo aquí evita gastar una consulta, que queda auditada, en algo que no procede.
    const problema = problemaDelRango(desde, hasta, ahora);
    if (problema) {
      this.errorFiltro.set(problema);
      this.cargando.set(false);
      return;
    }
    const elegido = usuario === undefined ? this.usuario() : usuario;
    this.usuario.set(elegido);
    this.pagina.set(0);
    this.fijarInstanteYConsultar({
      desde,
      hasta,
      accion,
      entidadTipo,
      usuarioId: elegido?.id ?? null,
    });
  }

  /** Repite lo aplicado con un instante nuevo: trae también lo ocurrido desde la última consulta. */
  actualizar(): void {
    const f = this.filtrosAplicados();
    if (!f) return;
    this.pagina.set(0);
    this.fijarInstanteYConsultar(f);
  }

  /**
   * Fija `hasta` con la hora del **servidor** y consulta. Con el reloj del navegador no
   * basta: si va adelantado respecto al que sella `ocurrido_en`, el asiento que deja la
   * propia consulta cae dentro del rango y desplaza las páginas (ver `bitacora.ts` del
   * núcleo). Sin hora del servidor se usa la del navegador: el rango sigue siendo
   * válido, solo menos exacto.
   */
  private fijarInstanteYConsultar(f: Omit<FiltrosAplicados, 'hastaEnviado'>): void {
    this.consulta?.unsubscribe();
    this.consultando.set(true);
    this.errorFiltro.set(null);
    this.error.set(null);
    this.consulta = this.bitacora.horaDelServidor().subscribe((servidor) => {
      this.filtrosAplicados.set({
        desde: f.desde,
        hasta: f.hasta,
        accion: f.accion,
        entidadTipo: f.entidadTipo,
        usuarioId: f.usuarioId,
        hastaEnviado: hastaDeLaConsulta(f.hasta, servidor ?? new Date()),
      });
      this.consultar();
    });
  }

  verSoloEsteUsuario(e: EntradaDeBitacora): void {
    const id = e.asiento.cuentaAccesoId;
    if (id === null) return;
    this.aplicar({ id, rotulo: e.usuario });
  }

  quitarUsuario(): void {
    this.aplicar(null);
  }

  irAPagina(numero: number): void {
    const r = this.resultado();
    if (!r || numero < 0 || numero >= this.paginas() || numero === r.pagina) return;
    this.pagina.set(numero);
    this.consultar();
  }

  alternarDetalle(id: number): void {
    this.abiertos.update((abiertos) => {
      const nuevo = new Set(abiertos);
      if (!nuevo.delete(id)) nuevo.add(id);
      return nuevo;
    });
  }

  private consultar(): void {
    const f = this.filtrosAplicados();
    if (!f) return;
    this.consulta?.unsubscribe();
    this.consultando.set(true);
    this.errorFiltro.set(null);
    this.error.set(null);

    this.consulta = this.bitacora
      .consultar({
        desde: inicioDelDia(f.desde),
        hasta: f.hastaEnviado,
        cuentaAccesoId: f.usuarioId ?? undefined,
        accion: f.accion || undefined,
        entidadTipo: f.entidadTipo || undefined,
        pagina: this.pagina(),
        tamanoPagina: Bitacora.TAMANO_PAGINA,
      })
      .subscribe({
        next: (r) => {
          this.resultado.set(r);
          this.consultadoA.set(new Date());
          this.abiertos.set(new Set());
          this.cargando.set(false);
          this.consultando.set(false);
          this.resolverNombres(r);
        },
        error: (e: unknown) => {
          this.cargando.set(false);
          this.consultando.set(false);
          if (e instanceof ErrorDeApi && e.estado === 409) {
            // RANGO_DE_FECHAS_*: es un problema del filtro, no de la pantalla.
            this.errorFiltro.set(e.message);
          } else {
            this.error.set(e instanceof Error ? e.message : 'No se pudo consultar la bitácora.');
          }
        },
      });
  }

  /**
   * DEC-137 · solo los catálogos que los asientos en pantalla referencian, con la caché
   * de sesión de `Empleados`. Si una lista falla, el valor se queda en `#id`: la
   * bitácora se muestra igual.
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
