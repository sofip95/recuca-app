import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { AsientoDeHistorial, PaginaDeHistorial, actorDe, finDelDiaExclusivo, inicioDelDia, legible } from './historial';

/**
 * CU-005 · bitácora de auditoría.
 *
 * Espejo de `GET /api/seguridad/bitacora` (`BitacoraControlador`), que devuelve la
 * misma `ConsultaDeBitacora.Pagina` que el historial de CU-015: por eso la pantalla
 * reutiliza `AsientoDeHistorial` y `PaginaDeHistorial` de `historial.ts` en vez de
 * duplicarlos. **La forma no se supuso**: se comprobó por HTTP, conectado como
 * `recuca_app`, en `BitacoraComoAplicacionTest` (21 sep), que imprime un asiento real.
 *
 * Lo que esa comprobación dejó a la vista y este archivo respeta:
 * - `desde` y `hasta` son **obligatorios** en la ruta (400 si falta uno) y `hasta` es
 *   **exclusivo**; con más de 366 días entre uno y otro, 409
 *   `RANGO_DE_FECHAS_DEMASIADO_AMPLIO` (CU-005 FE-02).
 * - **Cada consulta escribe su propio asiento** `BITACORA_CONSULTADA` (DEC-068), justo
 *   después de leer, con el `now()` de PostgreSQL. Si `hasta` lo dejara dentro del
 *   rango, ese asiento entraría en la siguiente consulta y desplazaría una fila por
 *   cada página que se pasara: la última de una página reaparecería al principio de la
 *   siguiente, y el total crecería. Por eso la pantalla fija `hasta` en el instante en
 *   que se consulta (`hastaDeLaConsulta`) **medido con el reloj del servidor**, no con
 *   el del navegador: con el navegador unos milisegundos adelantado el asiento ya caía
 *   dentro del rango (se vio en la verificación en pantalla, 21 sep).
 * - `SESION_INICIADA` se escribe sobre la entidad `cuenta_acceso`, no sobre `sesion`:
 *   el filtro «entidad» es la entidad afectada, no el nombre de la acción.
 */

/** Filtros de CU-005 paso 3. `desde` y `hasta` son instantes ISO y son obligatorios. */
export interface FiltroDeBitacora {
  /** Inclusivo. */
  desde: string;
  /** **Exclusivo**: el backend compara `ocurrido_en < hasta`. */
  hasta: string;
  cuentaAccesoId?: number;
  accion?: string;
  entidadTipo?: string;
  pagina: number;
  tamanoPagina: number;
}

@Injectable({ providedIn: 'root' })
export class Bitacora {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/seguridad/bitacora`;

  /**
   * Tamaño de página: 100, como el historial de CU-015 (DEC-139): cada petición deja
   * un asiento `BITACORA_CONSULTADA`, y con páginas más grandes hay menos. El backend
   * admite hasta 200.
   */
  static readonly TAMANO_PAGINA = 100;

  /** Tope de días entre `desde` y `hasta` que acepta el servidor (`VENTANA_MAXIMA`). */
  static readonly VENTANA_MAXIMA_DIAS = 366;

  /** Al abrir la pantalla: hoy y los seis días anteriores (siete días de calendario). */
  static readonly DIAS_INICIALES = 7;

  /**
   * La hora del servidor, leída de la cabecera `Date` de `GET /api/seguridad/yo`, que no
   * escribe ningún asiento. La cabecera trae segundos enteros y **trunca**: el valor es
   * siempre igual o anterior a la hora real, que es el lado seguro para fijar `hasta`
   * (a cambio, lo escrito en el último segundo aparece con «Actualizar»). `null` si no
   * se pudo leer: la pantalla usa entonces el reloj del navegador.
   */
  horaDelServidor(): Observable<Date | null> {
    return this.http
      .get(`${entorno.baseApi}/api/seguridad/yo`, { observe: 'response', responseType: 'text' })
      .pipe(
        map((r) => instanteDeCabeceraDate(r.headers.get('Date'))),
        catchError(() => of(null)),
      );
  }

  consultar(filtro: FiltroDeBitacora): Observable<PaginaDeHistorial> {
    let params = new HttpParams()
      .set('desde', filtro.desde)
      .set('hasta', filtro.hasta)
      .set('pagina', filtro.pagina)
      .set('tamanoPagina', filtro.tamanoPagina);
    if (filtro.cuentaAccesoId !== undefined) params = params.set('cuentaAccesoId', filtro.cuentaAccesoId);
    if (filtro.accion) params = params.set('accion', filtro.accion);
    if (filtro.entidadTipo) params = params.set('entidadTipo', filtro.entidadTipo);
    return this.http.get<PaginaDeHistorial>(this.base, { params });
  }
}

// ---------------------------------------------------------------------------
// Rango de fechas (paso 3, FE-02)
// ---------------------------------------------------------------------------

/** `yyyy-MM-dd` de una fecha, en la hora local del navegador (lo que da `<input type="date">`). */
export function comoFecha(fecha: Date): string {
  const mes = String(fecha.getMonth() + 1).padStart(2, '0');
  const dia = String(fecha.getDate()).padStart(2, '0');
  return `${fecha.getFullYear()}-${mes}-${dia}`;
}

/** El rango con que se abre la pantalla: los últimos siete días, hoy incluido. */
export function rangoInicial(ahora: Date): { desde: string; hasta: string } {
  const desde = new Date(ahora.getFullYear(), ahora.getMonth(), ahora.getDate() - (Bitacora.DIAS_INICIALES - 1));
  return { desde: comoFecha(desde), hasta: comoFecha(ahora) };
}

/**
 * ¿Se puede consultar este rango? Devuelve el motivo si no. Se comprueba aquí para no
 * gastar una consulta —que queda auditada— en algo que el servidor va a rechazar.
 * Días **de calendario**, extremos incluidos: 366 es el máximo.
 */
export function problemaDelRango(desde: string, hasta: string, ahora: Date): string | null {
  if (!desde || !hasta) return 'Indique la fecha inicial y la final.';
  if (hasta < desde) return 'La fecha final no puede ser anterior a la inicial.';
  if (new Date(inicioDelDia(desde)) > ahora) return 'La fecha inicial no puede ser posterior a hoy.';
  const [a1, m1, d1] = desde.split('-').map(Number);
  const [a2, m2, d2] = hasta.split('-').map(Number);
  const dias = (Date.UTC(a2, m2 - 1, d2) - Date.UTC(a1, m1 - 1, d1)) / 86_400_000 + 1;
  if (dias > Bitacora.VENTANA_MAXIMA_DIAS) {
    return `El rango no puede superar ${Bitacora.VENTANA_MAXIMA_DIAS} días (un año). Acote las fechas o consulte por tramos.`;
  }
  return null;
}

/** La cabecera HTTP `Date` (p. ej. `Mon, 21 Sep 2026 21:13:06 GMT`) como instante; `null` si falta o no se entiende. */
export function instanteDeCabeceraDate(valor: string | null): Date | null {
  if (!valor) return null;
  const t = Date.parse(valor);
  return Number.isNaN(t) ? null : new Date(t);
}

/**
 * El `hasta` que se envía (el `desde` es `inicioDelDia`, de `historial.ts`): el fin del
 * día elegido (exclusivo) **o el instante de consultar, si ese fin está en el futuro**.
 * `ahora` debe ser la hora del servidor (`Bitacora.horaDelServidor`). Así los asientos que
 * la propia consulta escribe quedan fuera del rango y las páginas no se desplazan.
 */
export function hastaDeLaConsulta(hasta: string, ahora: Date): string {
  const finDelDia = finDelDiaExclusivo(hasta);
  return new Date(finDelDia) > ahora ? ahora.toISOString() : finDelDia;
}

// ---------------------------------------------------------------------------
// Acciones, entidades y origen: lo que la pantalla sabe nombrar
// ---------------------------------------------------------------------------

/**
 * Las 37 acciones de `AccionAuditable`, agrupadas para el filtro. Cada literal está
 * exactamente una vez: `bitacora.spec.ts` lo comprueba contra la lista del backend.
 */
export const GRUPOS_DE_ACCIONES_DE_BITACORA: readonly { grupo: string; acciones: readonly string[] }[] = [
  {
    grupo: 'Acceso al sistema',
    acciones: [
      'SESION_INICIADA',
      'SESION_CERRADA',
      'AUTENTICACION_FALLIDA',
      'CUENTA_BLOQUEADA',
      'ACCESO_CON_CUENTA_DE_RESPALDO',
      'ACCESO_NO_AUTORIZADO_RECHAZADO',
    ],
  },
  {
    grupo: 'Cuentas de acceso',
    acciones: [
      'CUENTA_CREADA',
      'CUENTA_DESHABILITADA',
      'CUENTA_REHABILITADA',
      'IDENTIFICADOR_CORREGIDO',
      'CONTRASENA_MODIFICADA',
      'CONTRASENA_RESTABLECIDA',
      'CREDENCIAL_INICIAL_REEMITIDA',
      'CREDENCIAL_INICIAL_CADUCADA',
      'RECUPERACION_SOLICITADA',
      'RECUPERACION_COMPLETADA',
      'CUENTAS_ADMINISTRADORAS_APROVISIONADAS',
    ],
  },
  {
    grupo: 'Ficha y vínculo',
    acciones: [
      'EMPLEADO_REGISTRADO',
      'EMPLEADO_MODIFICADO',
      'EMPLEADO_RETIRADO',
      'EMPLEADO_REINTEGRADO',
      'PERFIL_SOCIODEMOGRAFICO_DESCARGADO',
    ],
  },
  {
    grupo: 'Solicitudes de actualización',
    acciones: [
      'SOLICITUD_CREADA',
      'SOLICITUD_APROBADA',
      'SOLICITUD_RECHAZADA',
      'SOLICITUD_ATENDIDA',
      'SOLICITUD_CANCELADA_POR_RETIRO',
    ],
  },
  {
    grupo: 'Cargos y catálogos',
    acciones: [
      'CARGO_CREADO',
      'CARGO_MODIFICADO',
      'CARGO_DESACTIVADO',
      'TURNO_CREADO',
      'TURNO_MODIFICADO',
      'TURNO_DESACTIVADO',
      'ELEMENTO_CATALOGO_CREADO',
      'ELEMENTO_CATALOGO_MODIFICADO',
      'ELEMENTO_CATALOGO_DESACTIVADO',
      'TIPO_DOCUMENTO_CREADO',
      'TIPO_DOCUMENTO_MODIFICADO',
      'TIPO_DOCUMENTO_DESACTIVADO',
    ],
  },
  {
    grupo: 'Documentos',
    acciones: [
      'DOCUMENTO_CARGADO',
      'DOCUMENTO_DESCARGADO',
      'DOCUMENTO_RETIRADO_DE_VISTA',
      'VENCIMIENTO_CORREGIDO',
      'VERSION_CONSULTADA',
    ],
  },
  {
    grupo: 'Contratos',
    acciones: [
      'CONTRATO_REGISTRADO',
      'CONTRATO_RENOVADO',
      'CONTRATO_TERMINADO',
      'PERIODO_DE_PRUEBA_CORREGIDO',
      'PLANTILLA_CREADA',
      'PLANTILLA_VERSIONADA',
      'PLANTILLA_DESACTIVADA',
      'DOCUMENTO_CONTRATO_GENERADO',
      'CONTRATO_ENVIADO_A_FIRMA',
    ],
  },
  {
    grupo: 'Ausentismo y asistencia',
    acciones: [
      'NOVEDAD_RADICADA',
      'NOVEDAD_REGISTRADA',
      'NOVEDAD_RECHAZADA',
      'NOVEDAD_CANCELADA_POR_RETIRO',
      'SOPORTE_DE_NOVEDAD_CARGADO',
      'SOPORTE_DE_NOVEDAD_DESCARGADO',
      'SALDO_DE_VACACIONES_AJUSTADO',
      'MARCACION_MANUAL_REGISTRADA',
      'CARACTERIZACION_DE_AUSENTISMO_DESCARGADA',
      'MAPEO_IDENTIDAD_ASIGNADO',
    ],
  },
  {
    grupo: 'Firma digital',
    acciones: [
      'SOLICITUD_FIRMA_ENVIADA',
      'SOLICITUD_FIRMA_ENVIO_FALLIDO',
      'SOLICITUD_FIRMA_COMPLETADA',
      'SOLICITUD_FIRMA_RECHAZADA',
      'SOLICITUD_FIRMA_CANCELADA_POR_RETIRO',
    ],
  },
  {
    grupo: 'Capacitaciones',
    acciones: [
      'ACTIVIDAD_PROGRAMADA',
      'ACTIVIDAD_REPROGRAMADA',
      'SESION_FECHA_DEFINIDA',
      'QR_GENERADO',
      'QR_REGENERADO',
      'CONVOCATORIA_ENVIADA',
      'CONVOCATORIA_REENVIADA',
      'RECORDATORIO_ENVIADO',
      'ASISTENCIA_CONFIRMADA_POR_QR',
      'ASISTENCIA_REGISTRADA_MANUALMENTE',
      'CUESTIONARIO_CONFIGURADO',
      'CUESTIONARIO_RETIRADO',
      'QUIZ_RESPONDIDO',
      'EVIDENCIA_CARGADA',
      'EVIDENCIA_RETIRADA_DE_VISTA',
      'EVIDENCIA_DESCARGADA',
      'OBSERVACIONES_REGISTRADAS',
      'CAPACITACION_EXTERNA_REGISTRADA',
      'CERTIFICADO_DESCARGADO',
      'INDUCCION_CREADA',
      'INDUCCION_MODIFICADA',
      'INDUCCION_PRESENTADA',
      'INDUCCION_REGISTRADA_MANUALMENTE',
    ],
  },
  {
    grupo: 'Biblioteca',
    acciones: [
      'BIBLIOTECA_CREADA',
      'BIBLIOTECA_MODIFICADA',
      'BIBLIOTECA_DESACTIVADA',
      'CARPETA_CREADA',
      'CARPETA_MODIFICADA',
      'CARPETA_RETIRADA_DE_VISTA',
      'CARPETA_RESTAURADA',
      'ARCHIVO_CARGADO',
      'ARCHIVO_DESCARGADO',
      'VERSION_DE_ARCHIVO_CONSULTADA',
      'VERSION_DE_ARCHIVO_RESTAURADA',
    ],
  },
  {
    grupo: 'Avisos y procesos automáticos',
    acciones: [
      'NOTIFICACION_GENERADA',
      'NOTIFICACION_FALLIDA',
      'ANTICIPACION_CONFIGURADA',
      'ALERTA_EMITIDA',
      'VERIFICACION_DE_VENCIMIENTOS_EJECUTADA',
      'VERIFICACION_DE_EJECUCION_EJECUTADA',
      'PROCESO_PROGRAMADO_FALLIDO',
    ],
  },
  { grupo: 'Bitácora', acciones: ['BITACORA_CONSULTADA'] },
];

/**
 * Los `entidad_tipo` que el backend escribe (leídos en los `AsientoAuditoria` de los
 * casos de uso, DEC-212).
 */
export const ETIQUETAS_DE_ENTIDAD: Readonly<Record<string, string>> = {
  cuenta_acceso: 'Cuenta de acceso',
  empleado: 'Empleado',
  sesion: 'Sesión',
  solicitud_habilitacion: 'Solicitud de actualización',
  cargo: 'Cargo',
  elemento_catalogo: 'Valor de catálogo',
  registro_auditoria: 'Bitácora',
  peticion_http: 'Acceso a una pantalla',
  documento_empleado: 'Documento del empleado',
  version_documento: 'Versión de un documento',
  tipo_documento: 'Tipo de documento',
  contrato: 'Contrato',
  plantilla_contrato: 'Plantilla de contrato',
  novedad_ausentismo: 'Ausentismo',
  saldo_vacaciones: 'Saldo de vacaciones',
  marcacion: 'Marcación',
  mapeo_identidad: 'Identificador del reloj',
  solicitud_firma: 'Solicitud de firma',
  notificacion: 'Notificación',
  configuracion_anticipacion: 'Anticipación de alertas',
  biblioteca_documental: 'Biblioteca',
  carpeta_biblioteca: 'Carpeta',
  archivo_biblioteca: 'Archivo de biblioteca',
  version_archivo: 'Versión de un archivo',
  actividad: 'Actividad de capacitación',
  sesion_actividad: 'Sesión de capacitación',
  asistencia_actividad: 'Asistencia a capacitación',
  evidencia_sesion: 'Evidencia de capacitación',
  capacitacion_externa: 'Capacitación externa',
  induccion: 'Inducción',
  resultado_induccion: 'Resultado de inducción',
};

export function etiquetaDeEntidad(tipo: string | null): string {
  if (tipo === null) return 'Sin entidad';
  return ETIQUETAS_DE_ENTIDAD[tipo] ?? legible(tipo);
}

const ETIQUETAS_DE_ORIGEN: Readonly<Record<string, string>> = {
  ADMINISTRADOR: 'El administrador',
  EMPLEADO_BAJO_SOLICITUD: 'El empleado, bajo solicitud',
  SISTEMA: 'El sistema',
};

export function etiquetaDeOrigen(origen: string | null): string {
  if (origen === null) return '—';
  return ETIQUETAS_DE_ORIGEN[origen] ?? origen;
}

// ---------------------------------------------------------------------------
// Quién ejecutó (paso 2, DEC-138)
// ---------------------------------------------------------------------------

/**
 * El «usuario» de un asiento: el actor (rol, respaldo, origen) y, si lo hay, el
 * número de cuenta. **Sin nombre**: el asiento no lo trae y RN-06 hace que el rol más
 * el número de cuenta identifiquen a la persona sin ambigüedad (DEC-138).
 */
export function usuarioDe(
  a: Pick<AsientoDeHistorial, 'rolActor' | 'conCuentaRespaldo' | 'origenCambio' | 'cuentaAccesoId'>,
): string {
  const actor = actorDe(a);
  return a.cuentaAccesoId === null ? actor : `${actor} · cuenta n.º ${a.cuentaAccesoId}`;
}
