import { DatePipe } from '@angular/common';
import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { DialogoConfirmacion } from '../../../compartido/dialogo-confirmacion/dialogo-confirmacion';
import {
  AVISO_SIN_CORREO,
  Cuentas,
  RespuestaDeCuenta,
  RespuestaDeRestablecimiento,
  accionesDeCuenta,
} from '../../../nucleo/cuentas';
import { CuentaDeAcceso, EstadoEmpleado } from '../../../nucleo/empleados';
import { codigoDeError } from '../../../nucleo/solicitudes';

type Accion = 'crear' | 'restablecer';

/**
 * Lo que dejó la última acción, para mostrarlo mientras el administrador sigue en la
 * ficha. Una vez la ficha se refresca, la tarjeta ya no dice «sin cuenta»; esto es lo
 * único que conserva la fecha de caducidad y el aviso de que nadie fue avisado.
 */
type Resultado =
  | { tipo: 'creada'; datos: RespuestaDeCuenta }
  | { tipo: 'restablecida'; datos: RespuestaDeRestablecimiento };

/** Códigos del servidor que significan «la ficha que tiene delante ya no es cierta». */
const CODIGOS_QUE_INVALIDAN_LA_FICHA = new Set([
  'EMPLEADO_YA_TIENE_CUENTA',
  'EMPLEADO_NO_ACTIVO',
  'EMPLEADO_SIN_CUENTA',
]);

/**
 * CU-003 (crear cuenta de acceso) y CU-130 (restablecer contraseña), como acciones de
 * la tarjeta «Cuenta de acceso» de la ficha (DEC-146).
 *
 * Es presentacional respecto a la regla: las acciones que ofrece salen de
 * `accionesDeCuenta` (una función con pruebas), y el servidor vuelve a comprobarlo
 * todo. Las dos pasan por el diálogo propio porque la especificación exige
 * confirmación (CU-003 paso 4, CU-130 paso 2), y los textos de advertencia son los
 * que esos pasos piden.
 *
 * Desde DEC-205 **sí usa `avisoEnviado`**: el servidor envía al empleado un correo
 * con su usuario y las instrucciones (nunca la contraseña), y el campo dice si
 * salió. Si no salió (sin servidor de correo o fallo), advierte que hay que
 * avisarle por otro medio. Hasta DEC-205 el campo valía `true` aunque no se
 * enviara nada (DEC-145) y la pantalla advertía siempre.
 */
@Component({
  selector: 'recuca-acciones-de-cuenta',
  imports: [DialogoConfirmacion, RouterLink, DatePipe],
  templateUrl: './acciones-de-cuenta.html',
})
export class AccionesDeCuenta {
  private readonly api = inject(Cuentas);
  private readonly injector = inject(Injector);

  readonly empleadoId = input.required<number>();
  readonly nombre = input.required<string>();
  readonly correo = input.required<string>();
  readonly estado = input.required<EstadoEmpleado>();
  readonly cuenta = input.required<CuentaDeAcceso | null>();

  /** La ficha debe volver a leerse: la cuenta cambió, o ya no era como se creía. */
  readonly cambio = output<void>();

  readonly acciones = computed(() => accionesDeCuenta(this.estado(), this.cuenta()));

  readonly abierta = signal<Accion | null>(null);
  readonly enviando = signal(false);
  readonly error = signal<string | null>(null);
  readonly resultado = signal<Resultado | null>(null);

  readonly avisoSinCorreo = AVISO_SIN_CORREO;

  private readonly zonaDelResultado = viewChild<ElementRef<HTMLElement>>('zonaDelResultado');

  constructor() {
    // Al aparecer el resultado se lleva a la vista, hasta el final de su bloque. En un
    // teléfono la advertencia de que nadie fue avisado queda, si no, bajo el borde. Se repite
    // cuando llega la ficha refrescada (`cuenta` cambia): esa respuesta añade contenido sobre
    // el resultado y lo empuja hacia abajo justo después del primer desplazamiento.
    effect(() => {
      this.cuenta();
      if (this.resultado() === null) return;
      afterNextRender(
        () => this.zonaDelResultado()?.nativeElement.scrollIntoView({ block: 'end', behavior: 'smooth' }),
        { injector: this.injector },
      );
    });
  }

  abrir(accion: Accion): void {
    this.error.set(null);
    this.resultado.set(null);
    this.abierta.set(accion);
  }

  cerrar(): void {
    if (this.enviando()) return;
    this.abierta.set(null);
    this.error.set(null);
  }

  confirmar(): void {
    const accion = this.abierta();
    if (accion === null || this.enviando()) return;
    this.enviando.set(true);
    this.error.set(null);

    const id = this.empleadoId();
    if (accion === 'crear') {
      this.api.crear(id).subscribe({
        next: (datos) => this.terminar({ tipo: 'creada', datos }),
        error: (e: unknown) => this.fallar(e),
      });
    } else {
      this.api.restablecer(id).subscribe({
        next: (datos) => this.terminar({ tipo: 'restablecida', datos }),
        error: (e: unknown) => this.fallar(e),
      });
    }
  }

  private terminar(resultado: Resultado): void {
    this.enviando.set(false);
    this.abierta.set(null);
    this.resultado.set(resultado);
    // Sin subirAlPrincipio(): el resultado aparece en esta misma tarjeta, donde estaba el
    // botón que se pulsó. Subir la página lo dejaría fuera de la vista.
    this.cambio.emit();
  }

  private fallar(e: unknown): void {
    this.enviando.set(false);
    this.error.set(e instanceof Error ? e.message : 'No se pudo completar la operación.');
    const codigo = codigoDeError(e);
    if (codigo !== null && CODIGOS_QUE_INVALIDAN_LA_FICHA.has(codigo)) this.cambio.emit();
  }
}
