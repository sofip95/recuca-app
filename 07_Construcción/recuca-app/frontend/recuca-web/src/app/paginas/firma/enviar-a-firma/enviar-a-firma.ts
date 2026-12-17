import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Contrato, Contratos, ETIQUETAS_ESTADO_CONTRATO, ETIQUETAS_TIPO_CONTRATO } from '../../../nucleo/contratos';
import { Cuentas } from '../../../nucleo/cuentas';
import { FilaDeTipoDocumento, TiposDeDocumentoAdmin } from '../../../nucleo/documental';
import { Empleados, FilaDeEmpleado } from '../../../nucleo/empleados';
import { ETIQUETAS_ESTADO_SOLICITUD, Firma, SolicitudDeFirmaEnviada } from '../../../nucleo/firma';
import { ErrorDeApi } from '../../../nucleo/interceptores';
import { subirAlPrincipio } from '../../../compartido/armazon/desplazamiento';

/** Un firmante ya resuelto a su cuentaAccesoId, listo para enviar en la petición. */
interface FirmanteElegido {
  empleadoId: number;
  nombreCompleto: string;
  cuentaId: number;
}

/**
 * Tres formas de referenciar el documento (ver nota de `Firma.enviar`):
 * `CATALOGO` lo guarda como un documento real de M03 (aparece después en la
 * ficha del empleado); `CONTRATO` lo vincula a un contrato real ya existente
 * (M04 no guarda archivos); `OTRO` es una etiqueta libre, sin catálogo.
 */
type ModoDocumento = 'CATALOGO' | 'CONTRATO' | 'OTRO';

/**
 * CU-122 · enviar un documento a firma. Punto de entrada manual/genérico
 * mientras CU-034/035/036 (M04, contratos) no existan (DEC-097): el
 * administrador sube el PDF y elige los firmantes a mano.
 *
 * **Por qué busca empleados y no cuentas directamente (firmantes).** El
 * controlador pide los firmantes como `cuentaAccesoId`, pero ningún otro
 * punto del frontend expone ese id — se ve una sola vez al crear la cuenta
 * (CU-003) y nunca más. Esta pantalla busca por nombre o cédula (como CU-042)
 * y resuelve el `cuentaAccesoId` de cada empleado elegido con
 * `Cuentas.porEmpleado`, que devuelve 404 si el empleado no tiene cuenta de
 * acceso.
 *
 * **Por qué hay un segundo buscador, separado del de firmantes.** El
 * documento pertenece a UN empleado (así lo exige el catálogo de M03 y así
 * tiene sentido para un contrato), pero puede tener VARIOS firmantes (un
 * acta, por ejemplo). Son dos preguntas distintas aunque compartan la misma
 * búsqueda por cédula o nombre.
 */
@Component({
  selector: 'recuca-enviar-a-firma',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './enviar-a-firma.html',
  styleUrl: './enviar-a-firma.scss',
})
export class EnviarAFirma {
  private readonly fb = inject(FormBuilder);
  private readonly empleadosApi = inject(Empleados);
  private readonly cuentasApi = inject(Cuentas);
  private readonly contratosApi = inject(Contratos);
  private readonly tiposDeDocumentoApi = inject(TiposDeDocumentoAdmin);
  private readonly firmaApi = inject(Firma);

  readonly etiquetaTipoContrato = ETIQUETAS_TIPO_CONTRATO;
  readonly etiquetaEstadoContrato = ETIQUETAS_ESTADO_CONTRATO;
  readonly etiquetaEstadoSolicitud = ETIQUETAS_ESTADO_SOLICITUD;

  readonly form = this.fb.nonNullable.group({
    modo: ['OTRO' as ModoDocumento, Validators.required],
    tipoDocumentoId: [null as number | null],
    contratoId: [null as number | null],
    nombreDocumento: [''],
    ordenSecuencial: [false],
  });

  readonly archivo = signal<File | null>(null);

  /**
   * Modo CONTRATO, cuando el contrato elegido ya tiene su propio documento
   * guardado (V18): `null` mientras no se decide, luego `true`/`false` según
   * si se usa ese archivo o se sube uno distinto (decisión explícita, no
   * automática).
   */
  readonly usarArchivoGuardado = signal<boolean | null>(null);
  readonly cargandoArchivoGuardado = signal(false);

  // --- Tipos de documento del catálogo (M03), para el modo CATALOGO -------
  readonly tiposDeDocumento = signal<FilaDeTipoDocumento[]>([]);

  // --- Dueño del documento: a quién pertenece (modos CATALOGO y CONTRATO) --
  readonly textoDeBusquedaDueno = this.fb.nonNullable.control('');
  readonly buscandoDueno = signal(false);
  readonly resultadosDeBusquedaDueno = signal<FilaDeEmpleado[]>([]);
  readonly buscoDuenoAlMenosUnaVez = signal(false);
  readonly errorDeBusquedaDueno = signal<string | null>(null);
  readonly empleadoDueno = signal<FilaDeEmpleado | null>(null);
  readonly contratosDelDueno = signal<Contrato[]>([]);
  readonly cargandoContratos = signal(false);
  readonly errorDeContratos = signal<string | null>(null);

  // --- Búsqueda de firmantes -------------------------------------------
  readonly textoDeBusqueda = this.fb.nonNullable.control('');
  readonly buscando = signal(false);
  readonly resultadosDeBusqueda = signal<FilaDeEmpleado[]>([]);
  readonly errorDeBusqueda = signal<string | null>(null);
  readonly buscoAlMenosUnaVez = signal(false);

  readonly firmantes = signal<FirmanteElegido[]>([]);
  readonly resolviendoEmpleadoId = signal<number | null>(null);
  readonly errorDeFirmante = signal<string | null>(null);

  readonly enviando = signal(false);
  readonly errorEnvio = signal<string | null>(null);
  readonly resultado = signal<SolicitudDeFirmaEnviada | null>(null);

  constructor() {
    this.tiposDeDocumentoApi.seleccionables().subscribe({
      next: (t) => this.tiposDeDocumento.set(t),
      error: () => this.tiposDeDocumento.set([]),
    });
  }

  cambiarModo(modo: ModoDocumento): void {
    if (modo === this.form.controls.modo.value) return;
    this.form.patchValue({ tipoDocumentoId: null, contratoId: null, nombreDocumento: '' });
    this.empleadoDueno.set(null);
    this.contratosDelDueno.set([]);
    this.errorDeContratos.set(null);
    this.resultadosDeBusquedaDueno.set([]);
    this.buscoDuenoAlMenosUnaVez.set(false);
    this.textoDeBusquedaDueno.reset('');
    this.errorDeBusquedaDueno.set(null);
    this.usarArchivoGuardado.set(null);
    this.archivo.set(null);
    this.form.controls.modo.setValue(modo);
  }

  elegirTipoDocumento(tipo: FilaDeTipoDocumento): void {
    this.form.patchValue({ tipoDocumentoId: tipo.id, nombreDocumento: tipo.nombre });
  }

  elegirTipoDocumentoPorId(idTexto: string): void {
    const tipo = this.tiposDeDocumento().find((t) => t.id === Number(idTexto));
    if (tipo) this.elegirTipoDocumento(tipo);
  }

  seleccionarArchivo(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    this.archivo.set(input.files?.[0] ?? null);
    this.errorEnvio.set(null);
  }

  // --- Dueño del documento ------------------------------------------------

  buscarDueno(): void {
    const texto = this.textoDeBusquedaDueno.value.trim();
    if (!texto || this.buscandoDueno()) return;
    this.buscandoDueno.set(true);
    this.errorDeBusquedaDueno.set(null);
    this.empleadosApi
      .buscar({ busqueda: texto, incluirRetirados: false, pagina: 0, tamano: 20 })
      .subscribe({
        next: (r) => {
          this.buscandoDueno.set(false);
          this.buscoDuenoAlMenosUnaVez.set(true);
          this.resultadosDeBusquedaDueno.set(r.contenido);
        },
        error: (e: Error) => {
          this.buscandoDueno.set(false);
          this.errorDeBusquedaDueno.set(e.message);
        },
      });
  }

  elegirDueno(empleado: FilaDeEmpleado): void {
    this.empleadoDueno.set(empleado);
    this.form.patchValue({ contratoId: null });
    this.contratosDelDueno.set([]);
    this.errorDeContratos.set(null);
    this.usarArchivoGuardado.set(null);
    this.archivo.set(null);
    if (this.form.controls.modo.value === 'CONTRATO') {
      this.cargandoContratos.set(true);
      this.contratosApi.historial(empleado.id).subscribe({
        next: (c) => {
          // Descarta la respuesta si entretanto se eligió otro dueño
          // (hallazgo de revisión): sin esto, el historial de contratos de un
          // empleado más lento en responder podía pisar al del elegido después.
          if (this.empleadoDueno()?.id !== empleado.id) return;
          this.cargandoContratos.set(false);
          this.contratosDelDueno.set(c);
        },
        error: (e: Error) => {
          if (this.empleadoDueno()?.id !== empleado.id) return;
          // Sin distinguir esto (hallazgo de revisión), un fallo de red se
          // veía exactamente igual que «este empleado no tiene contratos» —
          // un estado real y uno de error quedaban indistinguibles en pantalla.
          this.cargandoContratos.set(false);
          this.contratosDelDueno.set([]);
          this.errorDeContratos.set(e.message);
        },
      });
    }
  }

  quitarDueno(): void {
    this.empleadoDueno.set(null);
    this.contratosDelDueno.set([]);
    this.errorDeContratos.set(null);
    this.form.patchValue({ contratoId: null });
    this.usarArchivoGuardado.set(null);
    this.archivo.set(null);
  }

  /** El contrato elegido en modo CONTRATO, o `null` si no aplica ni se eligió ninguno. */
  contratoElegido(): Contrato | null {
    if (this.form.controls.modo.value !== 'CONTRATO') return null;
    const id = this.form.controls.contratoId.value;
    if (!id) return null;
    return this.contratosDelDueno().find((c) => c.id === id) ?? null;
  }

  /** Al cambiar de contrato, la decisión de archivo del contrato anterior ya no aplica. */
  alCambiarContrato(): void {
    this.usarArchivoGuardado.set(null);
    this.archivo.set(null);
  }

  mostrarPreguntaDeArchivo(): boolean {
    const c = this.contratoElegido();
    return !!c && c.tieneArchivoPropio && this.usarArchivoGuardado() === null;
  }

  usarArchivoGuardadoDelContrato(contrato: Contrato): void {
    if (this.cargandoArchivoGuardado()) return;
    this.cargandoArchivoGuardado.set(true);
    this.errorEnvio.set(null);
    this.contratosApi.descargar(contrato.id).subscribe({
      next: ({ archivo, nombre }) => {
        this.cargandoArchivoGuardado.set(false);
        // archivo.type puede venir vacío (p. ej. sin Content-Type en la
        // respuesta): sin el respaldo, el multipart de Firma.enviar llevaría
        // un tipo vacío/incorrecto, inconsistente con el selector manual, que
        // solo admite application/pdf (hallazgo de revisión).
        this.archivo.set(new File([archivo], nombre, { type: archivo.type || 'application/pdf' }));
        this.usarArchivoGuardado.set(true);
      },
      error: () => {
        this.cargandoArchivoGuardado.set(false);
        this.errorEnvio.set('No se pudo cargar el documento guardado del contrato; puede subir uno manualmente.');
        this.usarArchivoGuardado.set(false);
      },
    });
  }

  // --- Firmantes -----------------------------------------------------------

  buscarEmpleados(): void {
    const texto = this.textoDeBusqueda.value.trim();
    if (!texto || this.buscando()) return;
    this.buscando.set(true);
    this.errorDeBusqueda.set(null);
    this.empleadosApi
      .buscar({ busqueda: texto, incluirRetirados: false, pagina: 0, tamano: 20 })
      .subscribe({
        next: (r) => {
          this.buscando.set(false);
          this.buscoAlMenosUnaVez.set(true);
          this.resultadosDeBusqueda.set(r.contenido);
        },
        error: (e: Error) => {
          this.buscando.set(false);
          this.errorDeBusqueda.set(e.message);
        },
      });
  }

  yaElegido(empleadoId: number): boolean {
    return this.firmantes().some((f) => f.empleadoId === empleadoId);
  }

  /** Resuelve el cuentaAccesoId del empleado y lo agrega como firmante (404 si no tiene cuenta). */
  agregarFirmante(empleado: FilaDeEmpleado): void {
    if (this.yaElegido(empleado.id) || this.resolviendoEmpleadoId() !== null) return;
    this.resolviendoEmpleadoId.set(empleado.id);
    this.errorDeFirmante.set(null);
    this.cuentasApi.porEmpleado(empleado.id).subscribe({
      next: (c) => {
        this.resolviendoEmpleadoId.set(null);
        if (!c.habilitada) {
          this.errorDeFirmante.set(
            `${empleado.nombres} ${empleado.apellidos} tiene la cuenta deshabilitada; no puede firmar.`,
          );
          return;
        }
        this.firmantes.update((lista) => [
          ...lista,
          { empleadoId: empleado.id, nombreCompleto: `${empleado.nombres} ${empleado.apellidos}`, cuentaId: c.cuentaId },
        ]);
      },
      error: (e: unknown) => {
        this.resolviendoEmpleadoId.set(null);
        // Distinguir el 404 real (sin cuenta) de un fallo transitorio
        // (hallazgo de revisión, mismo criterio que firmas-del-empleado.ts):
        // antes cualquier error se reportaba como «no tiene cuenta de acceso»,
        // incluso un timeout o un 5xx pasajero.
        if (e instanceof ErrorDeApi && e.estado === 404) {
          this.errorDeFirmante.set(
            `${empleado.nombres} ${empleado.apellidos} no tiene cuenta de acceso; no puede ser firmante.`,
          );
        } else {
          this.errorDeFirmante.set(
            `No se pudo verificar la cuenta de ${empleado.nombres} ${empleado.apellidos}; intente de nuevo.`,
          );
        }
      },
    });
  }

  quitarFirmante(empleadoId: number): void {
    this.firmantes.update((lista) => lista.filter((f) => f.empleadoId !== empleadoId));
  }

  // --- Envío ---------------------------------------------------------------

  enviar(): void {
    if (this.enviando()) return;
    this.errorEnvio.set(null);

    const archivo = this.archivo();
    const { modo, tipoDocumentoId, contratoId, nombreDocumento, ordenSecuencial } = this.form.getRawValue();

    if (archivo === null) {
      this.errorEnvio.set('Adjunte el documento a firmar.');
      return;
    }
    if (this.firmantes().length === 0) {
      this.errorEnvio.set('Agregue al menos un firmante.');
      return;
    }

    let documentoTipoParaEnviar: 'CONTRATO' | 'AD_HOC' = 'AD_HOC';
    let documentoId: number | null = null;
    let tipoDocumentoIdParaEnviar: number | null = null;
    let empleadoIdParaEnviar: number | null = null;

    if (modo === 'CATALOGO') {
      if (!this.empleadoDueno()) {
        this.errorEnvio.set('Indique de qué empleado es este documento.');
        return;
      }
      if (!tipoDocumentoId) {
        this.errorEnvio.set('Seleccione el tipo de documento del catálogo.');
        return;
      }
      if (!nombreDocumento.trim()) {
        this.errorEnvio.set('Escriba un nombre para el documento.');
        return;
      }
      tipoDocumentoIdParaEnviar = tipoDocumentoId;
      empleadoIdParaEnviar = this.empleadoDueno()!.id;
    } else if (modo === 'CONTRATO') {
      if (!this.empleadoDueno()) {
        this.errorEnvio.set('Indique de qué empleado es este contrato.');
        return;
      }
      if (!contratoId) {
        this.errorEnvio.set('Seleccione a qué contrato del empleado corresponde este documento.');
        return;
      }
      documentoTipoParaEnviar = 'CONTRATO';
      documentoId = contratoId;
    } else {
      if (!nombreDocumento.trim()) {
        this.errorEnvio.set('Escriba un nombre para este tipo de documento.');
        return;
      }
    }

    this.enviando.set(true);
    this.firmaApi
      .enviar(
        archivo,
        documentoTipoParaEnviar,
        documentoId,
        tipoDocumentoIdParaEnviar,
        empleadoIdParaEnviar,
        nombreDocumento.trim() || null,
        this.firmantes().map((f) => f.cuentaId),
        ordenSecuencial,
      )
      .subscribe({
        next: (r) => {
          this.enviando.set(false);
          this.resultado.set(r);
          subirAlPrincipio();
        },
        error: (e: Error) => {
          this.enviando.set(false);
          this.errorEnvio.set(e.message);
          subirAlPrincipio();
        },
      });
  }

  enviarOtro(): void {
    this.resultado.set(null);
    this.archivo.set(null);
    this.usarArchivoGuardado.set(null);
    this.firmantes.set([]);
    this.resultadosDeBusqueda.set([]);
    this.buscoAlMenosUnaVez.set(false);
    this.textoDeBusqueda.reset('');
    this.quitarDueno();
    this.resultadosDeBusquedaDueno.set([]);
    this.buscoDuenoAlMenosUnaVez.set(false);
    this.textoDeBusquedaDueno.reset('');
    this.form.reset({ modo: 'OTRO', tipoDocumentoId: null, contratoId: null, nombreDocumento: '', ordenSecuencial: false });
  }
}
