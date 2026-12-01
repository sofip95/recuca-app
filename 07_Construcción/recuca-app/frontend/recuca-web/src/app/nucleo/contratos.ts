import { HttpClient } from '@angular/common/http';
import type { EstadoDeFirma } from './firma';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { NOMBRE_POR_OMISION, nombreDeArchivo } from './descargas';
import { ArchivoDescargado } from './documental';

/**
 * M04 simplificado (DEC-097) · CU-031, CU-032, CU-033, CU-038. Espejo de
 * `ContratoControlador`.
 *
 * **Sin ningún caso de uso de empleado.** A diferencia de M03, RF-CON no le
 * da al empleado ninguna acción sobre sus propios contratos: todo aquí es de
 * administrador.
 *
 * **Sin CU-034/035/036** (generar desde plantilla, enviar a firma,
 * administrar plantillas): dependen del flujo de firma de M15, fuera de
 * alcance de este ciclo (DEC-097).
 */

export type TipoContrato =
  | 'TERMINO_FIJO_TIEMPO_PARCIAL'
  | 'TERMINO_FIJO_PRESENCIAL'
  | 'TERMINO_FIJO_INFERIOR_A_UN_ANO'
  | 'TERMINO_INDEFINIDO_TIEMPO_PARCIAL'
  | 'TERMINO_INDEFINIDO'
  | 'OCASIONAL_ACCIDENTAL_TRANSITORIO';

/** Los seis tipos del Anexo A (RF-CON-01), en el orden en que se ofrecen. */
export const TIPOS_DE_CONTRATO: readonly TipoContrato[] = [
  'TERMINO_FIJO_PRESENCIAL',
  'TERMINO_FIJO_TIEMPO_PARCIAL',
  'TERMINO_FIJO_INFERIOR_A_UN_ANO',
  'TERMINO_INDEFINIDO',
  'TERMINO_INDEFINIDO_TIEMPO_PARCIAL',
  'OCASIONAL_ACCIDENTAL_TRANSITORIO',
];

export const ETIQUETAS_TIPO_CONTRATO: Record<TipoContrato, string> = {
  TERMINO_FIJO_TIEMPO_PARCIAL: 'Término fijo, tiempo parcial',
  TERMINO_FIJO_PRESENCIAL: 'Término fijo, presencial',
  TERMINO_FIJO_INFERIOR_A_UN_ANO: 'Término fijo inferior a un año',
  TERMINO_INDEFINIDO_TIEMPO_PARCIAL: 'Término indefinido, tiempo parcial',
  TERMINO_INDEFINIDO: 'Término indefinido',
  OCASIONAL_ACCIDENTAL_TRANSITORIO: 'Ocasional, accidental o transitorio',
};

/** CU-031 FA-01, FE-04 · coincide con `TipoContrato.esIndefinido()` del backend. */
export function esIndefinido(tipo: TipoContrato): boolean {
  return tipo === 'TERMINO_INDEFINIDO' || tipo === 'TERMINO_INDEFINIDO_TIEMPO_PARCIAL';
}

export type EstadoDelContrato = 'VIGENTE' | 'TERMINADO' | 'TERMINADO_POR_RENOVACION';

export const ETIQUETAS_ESTADO_CONTRATO: Record<EstadoDelContrato, string> = {
  VIGENTE: 'Vigente',
  TERMINADO: 'Terminado',
  TERMINADO_POR_RENOVACION: 'Terminado por renovación',
};

export type MotivoTerminacion =
  | 'VENCIMIENTO_DEL_PLAZO'
  | 'MUTUO_ACUERDO'
  | 'CAMBIO_DE_MODALIDAD'
  | 'RENOVACION'
  | 'RETIRO_DEL_EMPLEADO'
  | 'OTRO';

/**
 * CU-038 paso 2 · solo los cuatro que el administrador diligencia a mano.
 * RENOVACION lo asigna CU-032 sobre el contrato anterior, y
 * RETIRO_DEL_EMPLEADO queda reservado para cuando M02 lo encadene desde
 * CU-017; el servidor rechaza los dos si llegan aquí (409
 * `MOTIVO_NO_DISPONIBLE`).
 */
export const MOTIVOS_DE_TERMINACION_SELECCIONABLES: readonly MotivoTerminacion[] = [
  'VENCIMIENTO_DEL_PLAZO',
  'MUTUO_ACUERDO',
  'CAMBIO_DE_MODALIDAD',
  'OTRO',
];

/** Mismo vocabulario que `notificaciones.hito_anticipacion.unidad` (DEC-035: un mes no son 30 días). */
export type UnidadPeriodoDePrueba = 'DIAS_CALENDARIO' | 'MESES';

export const ETIQUETAS_UNIDAD_PERIODO_DE_PRUEBA: Record<UnidadPeriodoDePrueba, string> = {
  DIAS_CALENDARIO: 'días',
  MESES: 'meses',
};

export const ETIQUETAS_MOTIVO_TERMINACION: Record<MotivoTerminacion, string> = {
  VENCIMIENTO_DEL_PLAZO: 'Vencimiento del plazo',
  MUTUO_ACUERDO: 'Mutuo acuerdo',
  CAMBIO_DE_MODALIDAD: 'Cambio de modalidad',
  RENOVACION: 'Renovación',
  RETIRO_DEL_EMPLEADO: 'Retiro del empleado',
  OTRO: 'Otro',
};

/** Coincide con `ContratoControlador.RespuestaContrato`. */
export interface Contrato {
  id: number;
  empleadoId: number;
  tipo: TipoContrato;
  cargoId: number;
  areaDependencia: string;
  fechaInicio: string;
  tieneVencimiento: boolean;
  fechaTerminacion: string | null;
  tienePeriodoDePrueba: boolean;
  duracionPeriodoDePrueba: number | null;
  unidadPeriodoDePrueba: UnidadPeriodoDePrueba | null;
  fechaFinPeriodoDePrueba: string | null;
  estado: EstadoDelContrato;
  motivoTerminacion: MotivoTerminacion | null;
  fechaTerminacionEfectiva: string | null;
  contratoAnteriorId: number | null;
  /** Si tiene guardada una copia propia del documento real (V18). */
  tieneArchivoPropio: boolean;
  /** CU-035, DEC-200 · en qué va su firma digital; nulo si nunca se envió a firma. */
  estadoFirma: EstadoDeFirma | null;
  /** Solo cuando `estadoFirma` es `RECHAZADO`. */
  motivoRechazoFirma: string | null;
  /**
   * CU-034, DEC-202 · el documento vigente generado desde plantilla, o nulo.
   * Si existe, «Descargar documento» y «Enviar a firma» usan ese PDF.
   */
  documentoGenerado: {
    numero: number;
    plantilla: string | null;
    versionPlantilla: number | null;
    generadoEn: string;
  } | null;
}

/**
 * CU-037 paso 5, DEC-031 · «vencido» no es un estado, se calcula en el
 * cliente comparando con la fecha de hoy, igual que
 * `nucleo/documental.ts#estaVencido`. Solo un contrato VIGENTE puede
 * mostrarse como vencido — uno ya terminado está resuelto.
 */
export function contratoVencido(c: Contrato): boolean {
  if (c.estado !== 'VIGENTE' || !c.fechaTerminacion) return false;
  const hoy = new Date();
  hoy.setHours(0, 0, 0, 0);
  return new Date(c.fechaTerminacion + 'T00:00:00') < hoy;
}

@Injectable({ providedIn: 'root' })
export class Contratos {
  private readonly http = inject(HttpClient);
  private readonly baseEmpleados = `${entorno.baseApi}/api/empleados`;
  private readonly baseContratos = `${entorno.baseApi}/api/contratos`;

  /**
   * CU-031 pasos 2 a 7. Sin campo «tieneVencimiento»: lo determina el
   * servidor según si llegó `fechaTerminacion` (FA-01, indefinidos sin
   * fecha). 409 `EMPLEADO_NO_ACTIVO` (FE-03), `FECHA_TERMINACION_ANTERIOR_AL_INICIO`
   * (FE-02), `INDEFINIDO_CON_VENCIMIENTO`/`VENCIMIENTO_EXIGIDO` (FE-04),
   * `REGLA_DE_INTEGRIDAD` con `restriccion: 'ex_contrato_sin_traslape'` (FE-01).
   *
   * `motivoTerminacion`/`fechaTerminacionEfectiva` son FA-02 (contrato
   * histórico, ya terminado, para migración de datos): van juntos o ninguno
   * (409 `TERMINACION_INCOMPLETA`), y el motivo admite los mismos cuatro de
   * `MOTIVOS_DE_TERMINACION_SELECCIONABLES` (409 `MOTIVO_NO_DISPONIBLE` si
   * llega `RENOVACION`/`RETIRO_DEL_EMPLEADO`).
   *
   * `archivo` es opcional (V18): el documento real del contrato, si ya se
   * tiene a mano. Multipart porque puede llevarlo, igual que M15.
   */
  registrar(empleadoId: number, tipo: TipoContrato, cargoId: number, fechaInicio: string,
            fechaTerminacion: string | null, duracionPeriodoDePrueba: number | null = null,
            unidadPeriodoDePrueba: UnidadPeriodoDePrueba | null = null,
            motivoTerminacion: MotivoTerminacion | null = null,
            fechaTerminacionEfectiva: string | null = null, archivo: File | null = null): Observable<Contrato> {
    const datos = datosDeContrato(tipo, cargoId, fechaInicio, fechaTerminacion, duracionPeriodoDePrueba,
        unidadPeriodoDePrueba, archivo);
    if (motivoTerminacion) datos.append('motivoTerminacion', motivoTerminacion);
    if (fechaTerminacionEfectiva) datos.append('fechaTerminacionEfectiva', fechaTerminacionEfectiva);
    return this.http.post<Contrato>(`${this.baseEmpleados}/${empleadoId}/contratos`, datos);
  }

  /**
   * CU-033 · el historial completo, de cualquier periodo, en orden cronológico.
   * Con `periodoLaboralId`, solo los de ese vínculo (CU-018, DEC-207).
   */
  historial(empleadoId: number, periodoLaboralId?: number): Observable<Contrato[]> {
    const params = periodoLaboralId ? { periodoLaboralId } : undefined;
    return this.http.get<Contrato[]>(`${this.baseEmpleados}/${empleadoId}/contratos`, { params });
  }

  /**
   * CU-032 · crea un contrato nuevo enlazado y termina el anterior por
   * renovación. 409 `SIN_CONTRATO_VIGENTE` (FE-01),
   * `FECHAS_TRASLAPADAS` (FE-02). `archivo` es opcional (V18), igual que
   * {@link registrar}; el contrato anterior conserva el suyo sin cambios.
   */
  renovar(contratoId: number, tipo: TipoContrato, cargoId: number, fechaInicio: string,
          fechaTerminacion: string | null, duracionPeriodoDePrueba: number | null = null,
          unidadPeriodoDePrueba: UnidadPeriodoDePrueba | null = null,
          archivo: File | null = null): Observable<Contrato> {
    const datos = datosDeContrato(tipo, cargoId, fechaInicio, fechaTerminacion, duracionPeriodoDePrueba,
        unidadPeriodoDePrueba, archivo);
    return this.http.post<Contrato>(`${this.baseContratos}/${contratoId}/renovacion`, datos);
  }

  /**
   * Ampliación de CU-031/CU-032 · corrige la duración del periodo de prueba,
   * o lo retira (`duracionPeriodoDePrueba: null`). 409 `SIN_CONTRATO_VIGENTE`,
   * `PERIODO_DE_PRUEBA_INCOHERENTE`, `PERIODO_DE_PRUEBA_MAS_LARGO_QUE_EL_CONTRATO`.
   */
  corregirPeriodoDePrueba(contratoId: number, duracionPeriodoDePrueba: number | null,
                          unidadPeriodoDePrueba: UnidadPeriodoDePrueba | null): Observable<Contrato> {
    return this.http.post<Contrato>(`${this.baseContratos}/${contratoId}/periodo-de-prueba`,
        { duracionPeriodoDePrueba, unidadPeriodoDePrueba });
  }

  /**
   * CU-038 · termina el contrato sin que nazca otro ni cambie el estado del
   * empleado. 409 `SIN_CONTRATO_VIGENTE` (FE-01), `FECHA_ANTERIOR_AL_INICIO`
   * (FE-02), `MOTIVO_NO_DISPONIBLE` (motivo reservado al sistema).
   */
  terminar(contratoId: number, fechaEfectiva: string, motivo: MotivoTerminacion): Observable<Contrato> {
    return this.http.post<Contrato>(`${this.baseContratos}/${contratoId}/terminacion`,
        { fechaEfectiva, motivo });
  }

  /** La copia propia de Recuca del documento real (V18). 404 si nunca se adjuntó uno. */
  descargar(contratoId: number): Observable<ArchivoDescargado> {
    return this.http
        .get(`${this.baseContratos}/${contratoId}/descargar`, { observe: 'response', responseType: 'blob' })
        .pipe(
            map((r) => ({
              archivo: r.body as Blob,
              nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), NOMBRE_POR_OMISION),
            })),
        );
  }
}

function datosDeContrato(tipo: TipoContrato, cargoId: number, fechaInicio: string,
                          fechaTerminacion: string | null, duracionPeriodoDePrueba: number | null,
                          unidadPeriodoDePrueba: UnidadPeriodoDePrueba | null, archivo: File | null): FormData {
  const datos = new FormData();
  datos.append('tipo', tipo);
  datos.append('cargoId', String(cargoId));
  datos.append('fechaInicio', fechaInicio);
  if (fechaTerminacion) datos.append('fechaTerminacion', fechaTerminacion);
  if (duracionPeriodoDePrueba) datos.append('duracionPeriodoDePrueba', String(duracionPeriodoDePrueba));
  if (unidadPeriodoDePrueba) datos.append('unidadPeriodoDePrueba', unidadPeriodoDePrueba);
  if (archivo) datos.append('archivo', archivo);
  return datos;
}
