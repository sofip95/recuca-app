import { HttpClient, HttpParams, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';

/**
 * M09 · Capacitaciones (CU-071 a CU-083, DEC-205). Espejo de
 * `CapacitacionesControlador`, `CapacitacionesExternasEInduccionesControlador`
 * y `MisCapacitacionesControlador`.
 */

export type TipoDePlan = 'SST' | 'TALENTO_HUMANO';
export type TipoDePublico = 'TODOS' | 'POR_CARGO' | 'POR_AREA' | 'EMPLEADOS_ESPECIFICOS';
export type EstadoDeActividad = 'PROGRAMADA' | 'EJECUTADA' | 'VENCIDA_SIN_EJECUTAR';
export type EstadoDeSesion = 'PROGRAMADA' | 'EJECUTADA' | 'CANCELADA';
export type EstadoDeVentana = 'NO_INICIADA' | 'VIGENTE' | 'CERRADA';
export type SituacionDeSesion = 'EJECUTADA' | 'PENDIENTE' | 'VENCIDA_SIN_EJECUTAR';
export type OrigenDeAsistencia = 'CONFIRMADO_POR_QR' | 'REGISTRADO_MANUALMENTE';

export const ETIQUETAS_PLAN: Record<TipoDePlan, string> = {
  SST: 'Plan de Trabajo Anual SST',
  TALENTO_HUMANO: 'Plan de Bienestar y Capacitación',
};

export const ETIQUETAS_PUBLICO: Record<TipoDePublico, string> = {
  TODOS: 'Todos los empleados',
  POR_CARGO: 'Por cargo',
  POR_AREA: 'Por área',
  EMPLEADOS_ESPECIFICOS: 'Empleados específicos',
};

export const ETIQUETAS_ESTADO_ACTIVIDAD: Record<EstadoDeActividad, string> = {
  PROGRAMADA: 'Programada',
  EJECUTADA: 'Ejecutada',
  VENCIDA_SIN_EJECUTAR: 'Vencida sin ejecutar',
};

export const ETIQUETAS_ESTADO_SESION: Record<EstadoDeSesion, string> = {
  PROGRAMADA: 'Programada',
  EJECUTADA: 'Ejecutada',
  CANCELADA: 'Quitada al reprogramar',
};

export const ETIQUETAS_VENTANA: Record<EstadoDeVentana, string> = {
  NO_INICIADA: 'Aún no abre',
  VIGENTE: 'Abierta',
  CERRADA: 'Cerrada',
};

export const ETIQUETAS_ORIGEN: Record<OrigenDeAsistencia, string> = {
  CONFIRMADO_POR_QR: 'Confirmada por QR',
  REGISTRADO_MANUALMENTE: 'Registrada manualmente',
};

export const ETIQUETAS_NOTIFICACION: Record<string, string> = {
  GENERADA: 'Recibida',
  SIN_CUENTA: 'Sin cuenta de acceso',
  FALLIDA: 'Falló',
};

export const ETIQUETAS_CORREO: Record<string, string> = {
  ENVIADO: 'Enviado',
  FALLIDO: 'Falló',
  NO_CONFIGURADO: 'Sin servidor de correo',
};

export const ETIQUETAS_TIPO_ENVIO: Record<string, string> = {
  CONVOCATORIA: 'Convocatoria',
  REENVIO: 'Reenvío',
  RECORDATORIO: 'Recordatorio del día',
};

export const NOMBRES_DE_MES = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
] as const;

/** «Ene», «Feb»… para las columnas de la cuadrícula anual. */
export function mesCorto(mes: number): string {
  return NOMBRES_DE_MES[mes - 1]?.slice(0, 3) ?? '';
}

export interface Publico {
  tipo: TipoDePublico;
  cargoIds: number[];
  areas: string[];
  empleadoIds: number[];
}

export interface EmpleadoDeCapacitacion {
  id: number;
  nombre: string;
  identificacion: string;
  cargo: string | null;
  area: string | null;
  activo: boolean;
}

export interface Actividad {
  id: number;
  nombre: string;
  descripcion: string | null;
  plan: TipoDePlan;
  anio: number;
  publico: Publico;
  horaInicio: string;
  horaFin: string;
  estado: EstadoDeActividad;
  creadaEn: string;
}

export interface Sesion {
  id: number;
  actividadId: number;
  anio: number;
  mes: number;
  fecha: string | null;
  ventanaInicio: string | null;
  ventanaFin: string | null;
  estadoVentana: EstadoDeVentana | null;
  tieneQr: boolean;
  estado: EstadoDeSesion;
  observaciones: string | null;
  /** Solo para el administrador, con QR vigente. */
  enlace: string | null;
}

export interface ActividadDelCalendario {
  actividad: Actividad;
  sesiones: Sesion[];
}

export interface Opcion {
  id: number;
  texto: string;
  /** Solo llega al administrador. */
  correcta: boolean | null;
}

export interface Pregunta {
  id: number;
  enunciado: string;
  opciones: Opcion[];
}

export interface Cuestionario {
  id: number;
  version: number;
  puntajeMinimo: number | null;
  creadoEn: string;
  preguntas: Pregunta[];
}

export interface DetalleDeActividad {
  actividad: Actividad;
  sesiones: Sesion[];
  destinatarios: EmpleadoDeCapacitacion[];
  cuestionario: Cuestionario | null;
}

export interface PreguntaNueva {
  enunciado: string;
  opciones: string[];
  indiceCorrecta: number | null;
}

export interface PeticionCuestionario {
  puntajeMinimo: number | null;
  preguntas: PreguntaNueva[];
}

export interface PeticionActividad {
  nombre: string;
  descripcion: string | null;
  plan: TipoDePlan;
  anio: number;
  publico: Publico;
  meses: number[];
  horaInicio: string;
  horaFin: string;
}

export interface RespuestaProgramada {
  actividad: Actividad;
  sesiones: Sesion[];
  destinatarios: number;
  mesesHistoricos: number[];
}

export interface Asistencia {
  id: number;
  sesionId: number;
  empleadoId: number;
  registradaEn: string;
  origen: OrigenDeAsistencia;
  adicionalAlPublico: boolean;
  registradaPor: number | null;
  motivoRegistroManual: string | null;
  cuestionarioId: number | null;
  puntaje: number | null;
  apruebaMinimo: boolean | null;
  respondidoEn: string | null;
}

export interface Asistente {
  asistencia: Asistencia;
  empleado: EmpleadoDeCapacitacion;
}

export interface ResultadosDeSesion {
  sesion: Sesion;
  actividad: Actividad;
  asistentes: Asistente[];
  convocadosSinAsistencia: EmpleadoDeCapacitacion[];
  cuestionario: Cuestionario | null;
}

export interface Envio {
  id: number;
  tipo: string;
  empleado: EmpleadoDeCapacitacion;
  notificacion: string;
  correo: string;
  detalle: string | null;
  enviadaEn: string;
  porLaTareaProgramada: boolean;
}

export interface RespuestaConvocatoria {
  convocadosEnTotal: number;
  enviosDeEstaVez: Envio[];
}

export interface ResultadoManual {
  empleadoId: number;
  nombre: string | null;
  desenlace: 'REGISTRADA' | 'YA_REGISTRADA' | 'EMPLEADO_RETIRADO' | 'NO_EXISTE';
  asistencia: Asistencia | null;
}

export interface Evidencia {
  id: number;
  sesionId: number;
  nombre: string;
  formato: string;
  tamanoBytes: number;
  descripcion: string | null;
  estado: 'VISIBLE' | 'RETIRADO_DE_VISTA';
  cargadaEn: string;
}

export interface RespuestasDeQuiz {
  asistente: Asistente;
  cuestionario: Cuestionario;
  respuestas: Record<string, number>;
}

export interface SesionDelPlan {
  actividad: Actividad;
  sesion: Sesion;
  situacion: SituacionDeSesion;
}

export interface Ejecucion {
  plan: TipoDePlan;
  anio: number;
  mesDesde: number;
  mesHasta: number;
  programadas: number;
  ejecutadas: number;
  pendientes: number;
  vencidasSinEjecutar: number;
  /** FE-01 · nulo sin actividades programadas: no se muestra cero. */
  porcentaje: number | null;
  sesiones: SesionDelPlan[];
}

export interface ParticipanteExterno {
  empleadoId: number;
  empleado: EmpleadoDeCapacitacion;
  certificadoPropio: boolean;
  nombreCertificado: string | null;
}

export interface CapacitacionExterna {
  id: number;
  nombre: string;
  entidadCertificadora: string;
  fecha: string;
  certificadoGeneral: string | null;
  participantes: number;
  detalle: ParticipanteExterno[] | null;
}

export interface Induccion {
  id: number;
  nombre: string;
  urlContenido: string | null;
  estado: 'ACTIVO' | 'DESACTIVADO';
  creadaEn: string;
}

export interface ResumenDeInduccion {
  induccion: Induccion;
  tieneExamen: boolean;
  presentadas: number;
  pendientes: number;
}

export interface ResultadoDeInduccion {
  id: number;
  empleadoId: number;
  presentadaEn: string;
  puntaje: number | null;
  apruebaMinimo: boolean | null;
  origen: 'EMPLEADO' | 'REGISTRO_MANUAL';
  registradoPor: number | null;
  cuestionarioId: number | null;
  motivoRegistroManual: string | null;
}

export interface DetalleDeInduccion {
  induccion: Induccion;
  examen: Cuestionario | null;
  resultados: { resultado: ResultadoDeInduccion; empleado: EmpleadoDeCapacitacion }[];
  pendientes: EmpleadoDeCapacitacion[];
}

export interface HistorialDeCapacitaciones {
  empleado: EmpleadoDeCapacitacion;
  asistencias: {
    asistencia: Asistencia;
    actividadId: number;
    actividad: string;
    plan: TipoDePlan;
    fecha: string | null;
    anio: number;
    mes: number;
  }[];
  externas: CapacitacionExterna[];
  inducciones: { induccion: Induccion; resultado: ResultadoDeInduccion }[];
}

export interface ConsultaDeAsistencia {
  sesionId: number;
  actividad: string;
  plan: TipoDePlan;
  fecha: string;
  ventanaInicio: string;
  ventanaFin: string;
  estadoVentana: EstadoDeVentana;
  asistencia: Asistencia | null;
  tieneQuiz: boolean;
}

export interface Confirmacion {
  asistencia: Asistencia;
  yaRegistrada: boolean;
  tieneQuiz: boolean;
}

export interface Quiz {
  asistencia: Asistencia;
  actividad: string;
  cuestionario: Cuestionario | null;
  respuestas: Record<string, number>;
}

export interface ResultadoDeQuiz {
  puntaje: number;
  apruebaMinimo: boolean | null;
  puntajeMinimo: number | null;
}

export interface SesionConvocada {
  sesionId: number;
  actividad: Actividad;
  mes: number;
  fecha: string | null;
  ventanaInicio: string | null;
  ventanaFin: string | null;
  estadoVentana: EstadoDeVentana | null;
  enlace: string | null;
  asistencia: Asistencia | null;
  quizPendiente: boolean;
}

export interface MisCapacitaciones {
  sesiones: SesionConvocada[];
  inducciones: { induccion: Induccion; resultado: ResultadoDeInduccion | null }[];
}

export interface PresentacionDeInduccion {
  induccion: Induccion;
  examen: Cuestionario | null;
  resultado: ResultadoDeInduccion | null;
  respuestas: Record<string, number>;
}

export interface ResumenDeVerificacion {
  sesionesConvocadas: number;
  recordatorios: number;
  sesionesConError: number;
  actividadesEvaluadas: number;
  actividadesQueCambiaron: number;
  induccionesAvisadas: number;
}

/** El periodo de CU-083 FA-01: el año, un trimestre o un mes. */
export type PeriodoDeEjecucion = { tipo: 'ANIO' } | { tipo: 'TRIMESTRE'; trimestre: number } | { tipo: 'MES'; mes: number };

/** CU-083 · el texto del indicador; FE-01 sin denominador lo dice en vez de mostrar 0 %. */
export function textoDelPorcentaje(e: Pick<Ejecucion, 'porcentaje' | 'programadas'>): string {
  if (e.porcentaje === null || e.programadas === 0) return 'Sin actividades programadas en el periodo';
  return `${Number(e.porcentaje).toLocaleString('es-CO', { maximumFractionDigits: 1 })} %`;
}

/** CU-076 · lo que impediría guardar, dicho antes de enviar (el servidor lo valida igual). */
export function problemasDelCuestionario(p: PeticionCuestionario): string[] {
  const problemas: string[] = [];
  if (!p.preguntas.length) problemas.push('Agregue al menos una pregunta.');
  p.preguntas.forEach((q, i) => {
    const n = i + 1;
    if (!q.enunciado.trim()) problemas.push(`La pregunta ${n} no tiene enunciado.`);
    const opciones = q.opciones.filter((o) => o.trim());
    if (opciones.length < 2 || opciones.length !== q.opciones.length) {
      problemas.push(`La pregunta ${n} necesita al menos dos opciones, sin opciones vacías.`);
    }
    if (q.indiceCorrecta === null || q.indiceCorrecta < 0 || q.indiceCorrecta >= q.opciones.length) {
      problemas.push(`Marque la respuesta correcta de la pregunta ${n}.`);
    }
  });
  if (p.puntajeMinimo !== null && (p.puntajeMinimo < 0 || p.puntajeMinimo > 100)) {
    problemas.push('El puntaje mínimo va de 0 a 100.');
  }
  return problemas;
}

/** Un cuestionario guardado, como punto de partida para editar la versión siguiente. */
export function aPeticion(c: Cuestionario | null): PeticionCuestionario {
  if (!c) return { puntajeMinimo: null, preguntas: [{ enunciado: '', opciones: ['', ''], indiceCorrecta: null }] };
  return {
    puntajeMinimo: c.puntajeMinimo,
    preguntas: c.preguntas.map((p) => ({
      enunciado: p.enunciado,
      opciones: p.opciones.map((o) => o.texto),
      indiceCorrecta: Math.max(0, p.opciones.findIndex((o) => o.correcta === true)),
    })),
  };
}

/** CU-077 FE-01 · las preguntas que aún no tienen opción elegida. */
export function preguntasSinResponder(c: Cuestionario, respuestas: Record<number, number>): number[] {
  return c.preguntas.filter((p) => !p.opciones.some((o) => o.id === respuestas[p.id])).map((p) => p.id);
}

/** Hora local «HH:mm» de un instante del servidor, en la zona del negocio. */
export function horaDe(instante: string | null): string {
  if (!instante) return '';
  return new Date(instante).toLocaleTimeString('es-CO', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
    timeZone: 'America/Bogota',
  });
}

/**
 * La ruta interna de un enlace de confirmación (`.../capacitaciones/asistencia/<código>`), para
 * navegar dentro de la aplicación sin recargar (la sesión vive en memoria). Nula si no es uno.
 */
export function rutaDeConfirmacion(enlace: string | null): string | null {
  if (!enlace) return null;
  const m = /\/capacitaciones\/asistencia\/([A-Za-z0-9_-]{1,64})$/.exec(enlace);
  return m ? `/capacitaciones/asistencia/${m[1]}` : null;
}

@Injectable({ providedIn: 'root' })
export class Capacitaciones {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/capacitaciones`;

  // ---- CU-071, CU-072 ------------------------------------------------------
  vistaPrevia(publico: Publico): Observable<EmpleadoDeCapacitacion[]> {
    return this.http.post<EmpleadoDeCapacitacion[]>(`${this.base}/actividades/vista-previa-destinatarios`, publico);
  }

  programar(p: PeticionActividad): Observable<RespuestaProgramada> {
    return this.http.post<RespuestaProgramada>(`${this.base}/actividades`, p);
  }

  reprogramar(actividadId: number, meses: number[]): Observable<RespuestaProgramada> {
    return this.http.post<RespuestaProgramada>(`${this.base}/actividades/${actividadId}/reprogramacion`, { meses });
  }

  calendario(plan: TipoDePlan, anio: number): Observable<ActividadDelCalendario[]> {
    const params = new HttpParams().set('plan', plan).set('anio', anio);
    return this.http.get<ActividadDelCalendario[]>(`${this.base}/actividades`, { params });
  }

  actividad(id: number): Observable<DetalleDeActividad> {
    return this.http.get<DetalleDeActividad>(`${this.base}/actividades/${id}`);
  }

  // ---- CU-076 --------------------------------------------------------------
  guardarCuestionario(actividadId: number, p: PeticionCuestionario): Observable<Cuestionario> {
    return this.http.put<Cuestionario>(`${this.base}/actividades/${actividadId}/cuestionario`, p);
  }

  retirarCuestionario(actividadId: number): Observable<void> {
    return this.http.post<void>(`${this.base}/actividades/${actividadId}/cuestionario/retiro`, {});
  }

  // ---- Sesión, CU-073, CU-074, CU-078, CU-079, CU-080 ----------------------
  sesion(id: number): Observable<Sesion> {
    return this.http.get<Sesion>(`${this.base}/sesiones/${id}`);
  }

  fijarFecha(id: number, fecha: string, horaInicio: string | null, horaFin: string | null): Observable<Sesion> {
    return this.http.put<Sesion>(`${this.base}/sesiones/${id}/fecha`, { fecha, horaInicio, horaFin });
  }

  qr(id: number): Observable<Blob> {
    return this.http.get(`${this.base}/sesiones/${id}/qr`, { responseType: 'blob' });
  }

  regenerarQr(id: number): Observable<Sesion> {
    return this.http.post<Sesion>(`${this.base}/sesiones/${id}/qr/regeneracion`, {});
  }

  convocar(id: number): Observable<RespuestaConvocatoria> {
    return this.http.post<RespuestaConvocatoria>(`${this.base}/sesiones/${id}/convocatoria`, {});
  }

  reenviar(id: number, empleadoId: number): Observable<Envio> {
    return this.http.post<Envio>(`${this.base}/sesiones/${id}/convocatoria/${empleadoId}/reenvio`, {});
  }

  envios(id: number): Observable<Envio[]> {
    return this.http.get<Envio[]>(`${this.base}/sesiones/${id}/convocatorias`);
  }

  asistencias(id: number): Observable<ResultadosDeSesion> {
    return this.http.get<ResultadosDeSesion>(`${this.base}/sesiones/${id}/asistencias`);
  }

  respuestas(asistenciaId: number): Observable<RespuestasDeQuiz> {
    return this.http.get<RespuestasDeQuiz>(`${this.base}/asistencias/${asistenciaId}/respuestas`);
  }

  registrarManual(id: number, empleadoIds: number[], motivo: string | null): Observable<ResultadoManual[]> {
    return this.http.post<ResultadoManual[]>(`${this.base}/sesiones/${id}/asistencias-manuales`, {
      empleadoIds,
      motivo,
    });
  }

  evidencias(id: number, incluirRetiradas: boolean): Observable<Evidencia[]> {
    const params = new HttpParams().set('incluirRetiradas', incluirRetiradas);
    return this.http.get<Evidencia[]>(`${this.base}/sesiones/${id}/evidencias`, { params });
  }

  cargarEvidencia(id: number, archivo: File, descripcion: string | null): Observable<Evidencia> {
    const datos = new FormData();
    datos.append('archivo', archivo);
    if (descripcion) datos.append('descripcion', descripcion);
    return this.http.post<Evidencia>(`${this.base}/sesiones/${id}/evidencias`, datos);
  }

  retirarEvidencia(evidenciaId: number): Observable<void> {
    return this.http.post<void>(`${this.base}/evidencias/${evidenciaId}/retiro`, {});
  }

  descargarEvidencia(evidenciaId: number): Observable<HttpResponse<Blob>> {
    return this.http.get(`${this.base}/evidencias/${evidenciaId}/descargar`, {
      responseType: 'blob',
      observe: 'response',
    });
  }

  observaciones(id: number, observaciones: string | null): Observable<Sesion> {
    return this.http.put<Sesion>(`${this.base}/sesiones/${id}/observaciones`, { observaciones });
  }

  // ---- CU-083 --------------------------------------------------------------
  ejecucion(plan: TipoDePlan, anio: number, periodo: PeriodoDeEjecucion): Observable<Ejecucion> {
    let params = new HttpParams().set('plan', plan).set('anio', anio);
    if (periodo.tipo === 'MES') params = params.set('mes', periodo.mes);
    if (periodo.tipo === 'TRIMESTRE') params = params.set('trimestre', periodo.trimestre);
    return this.http.get<Ejecucion>(`${this.base}/ejecucion`, { params });
  }

  verificar(): Observable<ResumenDeVerificacion> {
    return this.http.post<ResumenDeVerificacion>(`${this.base}/verificaciones`, {});
  }

  // ---- CU-081 --------------------------------------------------------------
  externas(): Observable<CapacitacionExterna[]> {
    return this.http.get<CapacitacionExterna[]>(`${this.base}/externas`);
  }

  externa(id: number): Observable<CapacitacionExterna> {
    return this.http.get<CapacitacionExterna>(`${this.base}/externas/${id}`);
  }

  registrarExterna(
    nombre: string,
    entidad: string,
    fecha: string,
    participantes: number[],
    general: File | null,
    individuales: Map<number, File>,
  ): Observable<CapacitacionExterna> {
    const datos = new FormData();
    datos.append('nombre', nombre);
    datos.append('entidad', entidad);
    datos.append('fecha', fecha);
    participantes.forEach((p) => datos.append('participantes', String(p)));
    if (general) datos.append('certificado', general);
    individuales.forEach((archivo, empleadoId) => datos.append(`certificado_${empleadoId}`, archivo));
    return this.http.post<CapacitacionExterna>(`${this.base}/externas`, datos);
  }

  descargarCertificado(id: number, empleadoId: number | null): Observable<HttpResponse<Blob>> {
    let params = new HttpParams();
    if (empleadoId !== null) params = params.set('empleadoId', empleadoId);
    return this.http.get(`${this.base}/externas/${id}/certificado`, {
      params,
      responseType: 'blob',
      observe: 'response',
    });
  }

  // ---- CU-082 (administrador) ----------------------------------------------
  inducciones(): Observable<ResumenDeInduccion[]> {
    return this.http.get<ResumenDeInduccion[]>(`${this.base}/inducciones`);
  }

  crearInduccion(nombre: string, urlContenido: string | null): Observable<Induccion> {
    return this.http.post<Induccion>(`${this.base}/inducciones`, { nombre, urlContenido });
  }

  induccion(id: number): Observable<DetalleDeInduccion> {
    return this.http.get<DetalleDeInduccion>(`${this.base}/inducciones/${id}`);
  }

  modificarInduccion(id: number, nombre: string, urlContenido: string | null, estado: string): Observable<Induccion> {
    return this.http.put<Induccion>(`${this.base}/inducciones/${id}`, { nombre, urlContenido, estado });
  }

  guardarExamen(id: number, p: PeticionCuestionario): Observable<Cuestionario> {
    return this.http.put<Cuestionario>(`${this.base}/inducciones/${id}/examen`, p);
  }

  registrarResultadoManual(
    id: number,
    empleadoId: number,
    puntaje: number | null,
    motivo: string | null,
  ): Observable<ResultadoDeInduccion> {
    return this.http.post<ResultadoDeInduccion>(`${this.base}/inducciones/${id}/resultados-manuales`, {
      empleadoId,
      puntaje,
      motivo,
    });
  }

  // ---- CU-078 FA-01 --------------------------------------------------------
  historial(empleadoId: number, incluirPeriodosAnteriores: boolean): Observable<HistorialDeCapacitaciones> {
    const params = new HttpParams().set('incluirPeriodosAnteriores', incluirPeriodosAnteriores);
    return this.http.get<HistorialDeCapacitaciones>(`${this.base}/empleados/${empleadoId}/historial`, { params });
  }

  /** CU-018 · lo de un solo vínculo del empleado, normalmente uno cerrado (DEC-207). */
  historialDelPeriodo(empleadoId: number, periodoLaboralId: number): Observable<HistorialDeCapacitaciones> {
    return this.http.get<HistorialDeCapacitaciones>(`${this.base}/empleados/${empleadoId}/historial`, {
      params: { periodoLaboralId },
    });
  }

  // ---- El empleado ---------------------------------------------------------
  consultarAsistencia(codigo: string): Observable<ConsultaDeAsistencia> {
    return this.http.get<ConsultaDeAsistencia>(`${this.base}/asistencia/${encodeURIComponent(codigo)}`);
  }

  confirmarAsistencia(codigo: string): Observable<Confirmacion> {
    return this.http.post<Confirmacion>(`${this.base}/asistencia/${encodeURIComponent(codigo)}/confirmacion`, {});
  }

  misCapacitaciones(): Observable<MisCapacitaciones> {
    return this.http.get<MisCapacitaciones>(`${this.base}/mis-capacitaciones`);
  }

  quiz(asistenciaId: number): Observable<Quiz> {
    return this.http.get<Quiz>(`${this.base}/mis-asistencias/${asistenciaId}/quiz`);
  }

  responderQuiz(asistenciaId: number, respuestas: Record<number, number>): Observable<ResultadoDeQuiz> {
    return this.http.post<ResultadoDeQuiz>(`${this.base}/mis-asistencias/${asistenciaId}/quiz`, { respuestas });
  }

  miInduccion(id: number): Observable<PresentacionDeInduccion> {
    return this.http.get<PresentacionDeInduccion>(`${this.base}/mis-inducciones/${id}`);
  }

  presentarInduccion(id: number, respuestas: Record<number, number>): Observable<ResultadoDeInduccion> {
    return this.http.post<ResultadoDeInduccion>(`${this.base}/mis-inducciones/${id}/examen`, { respuestas });
  }
}
