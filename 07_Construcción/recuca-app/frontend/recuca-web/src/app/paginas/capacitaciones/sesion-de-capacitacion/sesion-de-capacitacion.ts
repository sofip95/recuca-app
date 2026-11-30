import { DatePipe } from '@angular/common';
import { Component, OnDestroy, computed, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import {
  Capacitaciones,
  ETIQUETAS_CORREO,
  ETIQUETAS_ESTADO_SESION,
  ETIQUETAS_NOTIFICACION,
  ETIQUETAS_ORIGEN,
  ETIQUETAS_TIPO_ENVIO,
  ETIQUETAS_VENTANA,
  Envio,
  Evidencia,
  NOMBRES_DE_MES,
  ResultadoManual,
  ResultadosDeSesion,
  RespuestasDeQuiz,
  Sesion,
  horaDe,
} from '../../../nucleo/capacitaciones';
import { guardarArchivo, nombreDeArchivo } from '../../../nucleo/descargas';
import { BuscadorDeEmpleados, EmpleadoElegido } from '../buscador-de-empleados';

/**
 * Una sesión de capacitación: su fecha y su QR (CU-073), la convocatoria
 * (CU-074), las asistencias y los resultados del quiz (CU-078), el registro
 * manual (CU-079) y las evidencias y observaciones (CU-080).
 *
 * El QR se muestra para proyectarlo o imprimirlo en la sesión; regenerarlo
 * invalida el anterior y conserva las asistencias (CU-073 FA-01). Cada envío
 * de la convocatoria dice si llegó por la bandeja interna y por correo, para
 * saber quién no lo recibió (CU-074 criterio 3).
 */
@Component({
  selector: 'recuca-sesion-de-capacitacion',
  imports: [DatePipe, RouterLink, BuscadorDeEmpleados],
  templateUrl: './sesion-de-capacitacion.html',
  styleUrls: ['../capacitaciones.scss', './sesion-de-capacitacion.scss'],
})
export class SesionDeCapacitacion implements OnDestroy {
  private readonly api = inject(Capacitaciones);
  private readonly route = inject(ActivatedRoute);

  readonly id = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { initialValue: 0 });

  readonly etiquetaSesion = ETIQUETAS_ESTADO_SESION;
  readonly etiquetaVentana = ETIQUETAS_VENTANA;
  readonly etiquetaOrigen = ETIQUETAS_ORIGEN;
  readonly etiquetaNotificacion = ETIQUETAS_NOTIFICACION;
  readonly etiquetaCorreo = ETIQUETAS_CORREO;
  readonly etiquetaTipoEnvio = ETIQUETAS_TIPO_ENVIO;
  readonly nombresDeMes = NOMBRES_DE_MES;
  readonly horaDe = horaDe;

  readonly error = signal<string | null>(null);
  readonly resultados = signal<ResultadosDeSesion | null>(null);
  readonly sesion = computed<Sesion | null>(() => this.resultados()?.sesion ?? null);

  // Fecha y ventana
  readonly fecha = signal('');
  readonly horaInicio = signal('');
  readonly horaFin = signal('');
  readonly errorFecha = signal<string | null>(null);

  // QR
  readonly urlQr = signal<string | null>(null);
  readonly confirmandoRegenerar = signal(false);

  // Convocatoria
  readonly envios = signal<Envio[]>([]);
  readonly convocando = signal(false);
  readonly avisoConvocatoria = signal<string | null>(null);
  readonly noRecibieron = computed(() => this.envios().filter((e) => e.correo !== 'ENVIADO' && e.notificacion !== 'GENERADA'));

  // Asistencia manual
  readonly elegidos = signal<EmpleadoElegido[]>([]);
  readonly motivo = signal('');
  readonly resultadoManual = signal<ResultadoManual[] | null>(null);
  readonly errorManual = signal<string | null>(null);

  // Respuestas del quiz
  readonly respuestas = signal<RespuestasDeQuiz | null>(null);

  // Evidencias y observaciones
  readonly evidencias = signal<Evidencia[]>([]);
  readonly incluirRetiradas = signal(false);
  readonly archivo = signal<File | null>(null);
  readonly descripcion = signal('');
  readonly cargandoEvidencia = signal(false);
  readonly errorEvidencia = signal<string | null>(null);
  readonly observaciones = signal('');
  readonly avisoObservaciones = signal<string | null>(null);

  constructor() {
    effect(() => {
      if (this.id()) this.cargarTodo();
    });
  }

  ngOnDestroy(): void {
    this.liberarQr();
  }

  cargarTodo(): void {
    this.cargarResultados();
    this.cargarEnvios();
    this.cargarEvidencias();
  }

  cargarResultados(): void {
    this.api.asistencias(this.id()).subscribe({
      next: (r) => {
        this.resultados.set(r);
        this.fecha.set(r.sesion.fecha ?? '');
        this.horaInicio.set(r.sesion.ventanaInicio ? horaDe(r.sesion.ventanaInicio) : r.actividad.horaInicio.slice(0, 5));
        this.horaFin.set(r.sesion.ventanaFin ? horaDe(r.sesion.ventanaFin) : r.actividad.horaFin.slice(0, 5));
        this.observaciones.set(r.sesion.observaciones ?? '');
        this.cargarQr(r.sesion);
      },
      error: (e: Error) => this.error.set(e.message),
    });
  }

  cargarEnvios(): void {
    this.api.envios(this.id()).subscribe({ next: (e) => this.envios.set(e), error: () => this.envios.set([]) });
  }

  cargarEvidencias(): void {
    this.api.evidencias(this.id(), this.incluirRetiradas()).subscribe({
      next: (e) => this.evidencias.set(e),
      error: () => this.evidencias.set([]),
    });
  }

  private cargarQr(s: Sesion): void {
    this.liberarQr();
    if (!s.tieneQr) return;
    this.api.qr(s.id).subscribe({ next: (b) => this.urlQr.set(URL.createObjectURL(b)), error: () => this.urlQr.set(null) });
  }

  private liberarQr(): void {
    const u = this.urlQr();
    if (u) URL.revokeObjectURL(u);
    this.urlQr.set(null);
  }

  // ---- Fecha y QR --------------------------------------------------------
  fijarFecha(): void {
    this.errorFecha.set(null);
    if (!this.fecha()) {
      this.errorFecha.set('Indique la fecha de la sesión.');
      return;
    }
    const r = this.resultados();
    const mismasHoras =
      r && this.horaInicio() === r.actividad.horaInicio.slice(0, 5) && this.horaFin() === r.actividad.horaFin.slice(0, 5);
    this.api
      .fijarFecha(this.id(), this.fecha(), mismasHoras ? null : this.horaInicio(), mismasHoras ? null : this.horaFin())
      .subscribe({ next: () => this.cargarResultados(), error: (e: Error) => this.errorFecha.set(e.message) });
  }

  regenerar(): void {
    this.confirmandoRegenerar.set(false);
    this.api.regenerarQr(this.id()).subscribe({
      next: () => this.cargarResultados(),
      error: (e: Error) => this.errorFecha.set(e.message),
    });
  }

  imprimir(): void {
    window.print();
  }

  // ---- Convocatoria ------------------------------------------------------
  convocar(): void {
    this.convocando.set(true);
    this.avisoConvocatoria.set(null);
    this.api.convocar(this.id()).subscribe({
      next: (r) => {
        this.convocando.set(false);
        const nuevos = r.enviosDeEstaVez.length;
        this.avisoConvocatoria.set(
          nuevos
            ? `Convocados ${nuevos} empleado(s) nuevos; ${r.convocadosEnTotal} en total.`
            : `No había nadie nuevo que convocar: los ${r.convocadosEnTotal} destinatarios ya estaban convocados.`,
        );
        this.cargarEnvios();
        this.cargarResultados();
      },
      error: (e: Error) => {
        this.convocando.set(false);
        this.avisoConvocatoria.set(e.message);
      },
    });
  }

  reenviar(empleadoId: number): void {
    this.api.reenviar(this.id(), empleadoId).subscribe({
      next: () => {
        this.avisoConvocatoria.set('Reenviado, con el mismo QR.');
        this.cargarEnvios();
      },
      error: (e: Error) => this.avisoConvocatoria.set(e.message),
    });
  }

  // ---- Asistencia manual -------------------------------------------------
  agregar(e: EmpleadoElegido): void {
    this.elegidos.update((l) => (l.some((x) => x.id === e.id) ? l : [...l, e]));
  }

  quitar(id: number): void {
    this.elegidos.update((l) => l.filter((x) => x.id !== id));
  }

  ids(l: EmpleadoElegido[]): number[] {
    return l.map((e) => e.id);
  }

  registrarManual(): void {
    this.errorManual.set(null);
    this.api.registrarManual(this.id(), this.ids(this.elegidos()), this.motivo().trim() || null).subscribe({
      next: (r) => {
        this.resultadoManual.set(r);
        this.elegidos.set([]);
        this.motivo.set('');
        this.cargarResultados();
      },
      error: (e: Error) => this.errorManual.set(e.message),
    });
  }

  textoDesenlace(r: ResultadoManual): string {
    switch (r.desenlace) {
      case 'REGISTRADA':
        return 'registrada';
      case 'YA_REGISTRADA':
        return 'ya estaba registrada; no se duplicó';
      case 'EMPLEADO_RETIRADO':
        return 'no se registró: el empleado está retirado';
      default:
        return 'no existe';
    }
  }

  verRespuestas(asistenciaId: number): void {
    this.api.respuestas(asistenciaId).subscribe({
      next: (r) => this.respuestas.set(r),
      error: (e: Error) => this.error.set(e.message),
    });
  }

  elegida(r: RespuestasDeQuiz, preguntaId: number): number | undefined {
    return r.respuestas[String(preguntaId)];
  }

  // ---- Evidencias y observaciones ----------------------------------------
  elegirArchivo(input: HTMLInputElement): void {
    this.archivo.set(input.files?.[0] ?? null);
  }

  cargarEvidencia(input: HTMLInputElement): void {
    const archivo = this.archivo();
    if (!archivo) return;
    this.cargandoEvidencia.set(true);
    this.errorEvidencia.set(null);
    this.api.cargarEvidencia(this.id(), archivo, this.descripcion().trim() || null).subscribe({
      next: () => {
        this.cargandoEvidencia.set(false);
        this.archivo.set(null);
        this.descripcion.set('');
        input.value = '';
        this.cargarEvidencias();
        this.cargarResultados();
      },
      error: (e: Error) => {
        this.cargandoEvidencia.set(false);
        this.errorEvidencia.set(e.message);
      },
    });
  }

  retirarEvidencia(id: number): void {
    this.api.retirarEvidencia(id).subscribe({
      next: () => this.cargarEvidencias(),
      error: (e: Error) => this.errorEvidencia.set(e.message),
    });
  }

  descargarEvidencia(e: Evidencia): void {
    this.api.descargarEvidencia(e.id).subscribe({
      next: (r) => {
        if (r.body) guardarArchivo(r.body, nombreDeArchivo(r.headers.get('Content-Disposition'), e.nombre));
      },
      error: (x: Error) => this.errorEvidencia.set(x.message),
    });
  }

  alternarRetiradas(v: boolean): void {
    this.incluirRetiradas.set(v);
    this.cargarEvidencias();
  }

  guardarObservaciones(): void {
    this.avisoObservaciones.set(null);
    this.api.observaciones(this.id(), this.observaciones().trim() || null).subscribe({
      next: () => this.avisoObservaciones.set('Observaciones guardadas.'),
      error: (e: Error) => this.avisoObservaciones.set(e.message),
    });
  }

  tamano(bytes: number): string {
    return bytes < 1024 * 1024 ? `${Math.max(1, Math.round(bytes / 1024))} KB` : `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  }
}
