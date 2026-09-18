import { ChangeDetectionStrategy, Component, input, signal } from '@angular/core';
import { AbstractControl, ReactiveFormsModule } from '@angular/forms';
import { CodigoCatalogo, GRUPOS_SANGUINEOS } from '../../../nucleo/empleados';
import {
  CAMPOS_SEGURIDAD_SOCIAL,
  CAMPOS_SOCIALES,
  CAMPOS_TALLAS,
  CAMPOS_VIDA,
  GrupoFicha,
} from './ficha-form';

/** Lo que el selector de cargo necesita de cada cargo. */
export interface OpcionCargo {
  id: number;
  nombre: string;
  areaDependencia: string;
  estado: string;
}

/** Lo que un `<select>` de catálogo necesita de cada valor. */
export interface OpcionValor {
  id: number;
  nombre: string;
  estado: string;
}

/**
 * Los seis grupos del Anexo D como formulario, para reutilizar entre CU-007
 * (registrar) y CU-008 (editar): identidad, datos laborales (con seguridad
 * social), médica y de emergencia, perfil social, información de vida y tallas.
 *
 * Es **presentacional**: recibe el `FormGroup` ya construido —lo hace
 * `construirGrupoDeFicha`— y las listas de opciones ya resueltas; no llama a la
 * API ni conoce el destino del envío. El área o dependencia llega calculada
 * (`areaDerivada`): se deriva del cargo (RN-21) y quien la calcula es la pantalla,
 * que es la que tiene el catálogo de cargos.
 *
 * Lo que NO va aquí porque difiere entre pantallas: el documento (en el alta se
 * captura, en la edición no existe), la fecha de ingreso (dato del periodo
 * laboral, solo en el alta), el tipo de contrato (marcador «M04 pendiente»), la
 * barra de acciones y el estado de la página.
 *
 * `revisar()` fuerza a mostrar los errores de todos los campos aunque no se hayan
 * tocado: la pantalla lo llama cuando se intenta enviar un formulario inválido.
 */
@Component({
  selector: 'recuca-campos-de-ficha',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule],
  templateUrl: './campos-de-ficha.html',
  styleUrl: './campos-de-ficha.scss',
})
export class CamposDeLaFicha {
  readonly form = input.required<GrupoFicha>();
  readonly cargos = input<OpcionCargo[]>([]);
  readonly catalogos = input<Partial<Record<CodigoCatalogo, OpcionValor[]>>>({});
  /** Área o dependencia derivada del cargo elegido (RN-21). La calcula la pantalla. */
  readonly areaDerivada = input('—');
  /** Campo que el servidor señaló, con su mensaje (FE-02 / FE-03). */
  readonly errorCampo = input<{ ruta: string; mensaje: string } | null>(null);
  /** El correo va deshabilitado (CU-008 tras el primer inicio de sesión). */
  readonly correoBloqueado = input(false);
  /** Nota bajo el campo correo cuando no hay error (contexto de cada pantalla). */
  readonly correoNota = input<string | null>(null);

  readonly gruposSanguineos = GRUPOS_SANGUINEOS;
  readonly camposSociales = CAMPOS_SOCIALES;
  readonly camposSeguridadSocial = CAMPOS_SEGURIDAD_SOCIAL;
  readonly camposVida = CAMPOS_VIDA;
  readonly camposTallas = CAMPOS_TALLAS;

  /** Al intentar enviar, se muestran los errores aunque el campo no se haya tocado. */
  private readonly forzarRevision = signal(false);

  /** La pantalla la invoca antes de un envío con el formulario inválido. */
  revisar(): void {
    this.forzarRevision.set(true);
  }

  opciones(codigo: CodigoCatalogo): OpcionValor[] {
    return this.catalogos()[codigo] ?? [];
  }

  /** ¿El campo debe pintarse como erróneo? */
  marcado(ruta: string): boolean {
    const c = this.form().get(ruta);
    return (!!c && c.invalid && this.debeVerse(c)) || this.mensajeServidorDe(ruta) !== null;
  }

  /** Texto de ayuda bajo el campo: primero el del cliente, si no el del servidor. */
  ayuda(ruta: string): string | null {
    return this.mensajeCliente(ruta) ?? this.mensajeServidorDe(ruta);
  }

  mensajeServidorDe(ruta: string): string | null {
    const m = this.errorCampo();
    return m && m.ruta === ruta ? m.mensaje : null;
  }

  private debeVerse(c: AbstractControl): boolean {
    return c.touched || c.dirty || this.forzarRevision();
  }

  private mensajeCliente(ruta: string): string | null {
    const c = this.form().get(ruta);
    if (!c || !c.invalid || !this.debeVerse(c)) return null;
    if (c.hasError('required')) return 'Este dato es obligatorio.';
    if (c.hasError('pattern')) return 'El formato no es válido.';
    if (c.hasError('maxlength')) {
      return `No puede superar los ${c.getError('maxlength').requiredLength} caracteres.`;
    }
    if (c.hasError('numero')) return 'Escriba un número.';
    if (c.hasError('entero')) return 'Escriba un número entero, sin decimales.';
    if (c.hasError('negativo')) return 'No puede ser un valor negativo.';
    return 'Revise este dato.';
  }
}
