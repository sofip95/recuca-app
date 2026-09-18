import { AbstractControl, FormBuilder, ValidationErrors, Validators } from '@angular/forms';
import { CodigoCatalogo, Ficha, PeticionDeFicha } from '../../../nucleo/empleados';

/**
 * El formulario de los seis grupos del Anexo D, compartido por CU-007 (registrar)
 * y CU-008 (editar).
 *
 * Los dos casos de uso presentan **los mismos campos de ficha** —el Anexo D no
 * cambia entre alta y edición— y por eso el grupo, sus validadores, el mapeo al
 * cuerpo HTTP y el relleno inverso viven aquí una sola vez. Lo que difiere entre
 * pantallas (el documento, la fecha de ingreso, el bloqueo del correo, el destino
 * del envío) lo pone cada una; lo que comparten, este archivo y el componente
 * `CamposDeLaFicha`.
 *
 * Los validadores comprueban únicamente **forma** (obligatoriedad, longitud,
 * signo), igual que `Textos` en el backend: las reglas de negocio las hace
 * cumplir el servidor y no se duplican aquí.
 */

/** Espejo de `Identidad.PATRON_CORREO` del backend. */
export const PATRON_CORREO = /^[^@\s]+@[^@\s]+\.[A-Za-z]{2,}$/;

/** Importe obligatorio y no negativo (como `Textos.importeObligatorio`). */
export function importeNoNegativo(control: AbstractControl): ValidationErrors | null {
  const bruto = String(control.value ?? '').trim();
  if (bruto === '') return null; // de eso se ocupa `required`
  const n = Number(bruto);
  if (Number.isNaN(n)) return { numero: true };
  return n < 0 ? { negativo: true } : null;
}

/** Importe opcional; si viene, no negativo. */
export function importeNoNegativoOpcional(control: AbstractControl): ValidationErrors | null {
  return String(control.value ?? '').trim() === '' ? null : importeNoNegativo(control);
}

/** Entero no negativo (personas a cargo). */
export function enteroNoNegativo(control: AbstractControl): ValidationErrors | null {
  const bruto = String(control.value ?? '').trim();
  if (bruto === '') return null;
  const n = Number(bruto);
  if (!Number.isInteger(n)) return { entero: true };
  return n < 0 ? { negativo: true } : null;
}

// --- Configuración de los bloques que se repiten en la plantilla -------------

export type ControlSocial =
  | 'generoElementoId'
  | 'etniaElementoId'
  | 'discapacidadElementoId'
  | 'estadoCivilElementoId'
  | 'tipoViviendaElementoId'
  | 'medioTransporteElementoId'
  | 'nivelEscolaridadElementoId'
  | 'nivelSisbenElementoId';

/** Los ocho selectores del perfil social, con su catálogo. */
export const CAMPOS_SOCIALES: readonly {
  control: ControlSocial;
  etiqueta: string;
  catalogo: CodigoCatalogo;
  opcional?: boolean;
}[] = [
  { control: 'generoElementoId', etiqueta: 'Género', catalogo: 'GENERO' },
  { control: 'etniaElementoId', etiqueta: 'Etnia', catalogo: 'ETNIA' },
  { control: 'discapacidadElementoId', etiqueta: 'Discapacidad', catalogo: 'DISCAPACIDAD' },
  { control: 'estadoCivilElementoId', etiqueta: 'Estado civil', catalogo: 'ESTADO_CIVIL' },
  { control: 'tipoViviendaElementoId', etiqueta: 'Tipo de vivienda', catalogo: 'TIPO_VIVIENDA' },
  {
    control: 'medioTransporteElementoId',
    etiqueta: 'Medio de transporte habitual',
    catalogo: 'MEDIO_TRANSPORTE',
  },
  {
    control: 'nivelEscolaridadElementoId',
    etiqueta: 'Nivel de escolaridad',
    catalogo: 'NIVEL_ESCOLARIDAD',
  },
  {
    control: 'nivelSisbenElementoId',
    etiqueta: 'Nivel Sisbén',
    catalogo: 'NIVEL_SISBEN',
    opcional: true,
  },
];

export type ControlSeguridadSocial = 'eps' | 'arl' | 'fondoPension' | 'cajaCompensacion';

/** Los cuatro campos de seguridad social (grupo LABORAL, reagrupados por legibilidad). */
export const CAMPOS_SEGURIDAD_SOCIAL: readonly {
  control: ControlSeguridadSocial;
  etiqueta: string;
}[] = [
  { control: 'eps', etiqueta: 'EPS' },
  { control: 'arl', etiqueta: 'ARL' },
  { control: 'fondoPension', etiqueta: 'Fondo de pensión' },
  { control: 'cajaCompensacion', etiqueta: 'Caja de compensación' },
];

export type ControlVida = 'habitosVidaSalud' | 'desplazamientoCasaTrabajo' | 'hobby';

export const CAMPOS_VIDA: readonly { control: ControlVida; etiqueta: string }[] = [
  { control: 'habitosVidaSalud', etiqueta: 'Hábitos de vida y salud' },
  { control: 'desplazamientoCasaTrabajo', etiqueta: 'Desplazamiento casa – trabajo' },
  { control: 'hobby', etiqueta: 'Pasatiempo' },
];

export type ControlTalla = 'superior' | 'inferior' | 'calzado';

export const CAMPOS_TALLAS: readonly { control: ControlTalla; etiqueta: string }[] = [
  { control: 'superior', etiqueta: 'Superior' },
  { control: 'inferior', etiqueta: 'Inferior' },
  { control: 'calzado', etiqueta: 'Calzado' },
];

// --- El grupo de formulario ------------------------------------------------

/**
 * Construye el `FormGroup` de los seis grupos del Anexo D, con validadores de
 * forma. Todos los controles son cadenas, id de catálogo e importes incluidos
 * (DEC-111): la conversión a número se hace al enviar, en `aPeticionDeFicha`.
 *
 * Por eso ningún control usa `<input type="number">` en la plantilla —ver
 * `campos-de-ficha.html`, `salarioBase`/`personasACargo`/`ingresosAdicionales`
 * llevan `type="text" inputmode="numeric"`—: ese tipo de input trae el
 * `NumberValueAccessor` propio de Angular, que en cuanto el usuario escribe
 * algo convierte el valor del control a `number` (o a `null`) aunque el
 * `FormGroup` declare `string`. Con `type="text"`, el `DefaultValueAccessor`
 * mantiene el control como cadena siempre, que es lo que este comentario dice
 * y lo que antes no era cierto (CU-007, 14 sep 2026).
 */
export function construirGrupoDeFicha(fb: FormBuilder) {
  return fb.nonNullable.group({
    identidad: fb.nonNullable.group({
      nombres: ['', [Validators.required, Validators.maxLength(120)]],
      apellidos: ['', [Validators.required, Validators.maxLength(120)]],
      fechaNacimiento: ['', [Validators.required]],
      correo: [
        '',
        [Validators.required, Validators.maxLength(254), Validators.pattern(PATRON_CORREO)],
      ],
      celular: ['', [Validators.required, Validators.maxLength(25)]],
    }),
    medica: fb.nonNullable.group({
      grupoSanguineo: ['', [Validators.required]],
      contactoNombre: ['', [Validators.required, Validators.maxLength(160)]],
      contactoTelefono: ['', [Validators.required, Validators.maxLength(25)]],
      parentesco: ['', [Validators.required, Validators.maxLength(60)]],
    }),
    laboral: fb.nonNullable.group({
      cargoId: ['', [Validators.required]],
      turnoElementoId: ['', [Validators.required]],
      salarioBase: ['', [Validators.required, importeNoNegativo]],
      eps: ['', [Validators.required, Validators.maxLength(120)]],
      arl: ['', [Validators.required, Validators.maxLength(120)]],
      fondoPension: ['', [Validators.required, Validators.maxLength(120)]],
      cajaCompensacion: ['', [Validators.required, Validators.maxLength(120)]],
    }),
    social: fb.nonNullable.group({
      generoElementoId: ['', [Validators.required]],
      etniaElementoId: ['', [Validators.required]],
      discapacidadElementoId: ['', [Validators.required]],
      estadoCivilElementoId: ['', [Validators.required]],
      tipoViviendaElementoId: ['', [Validators.required]],
      medioTransporteElementoId: ['', [Validators.required]],
      nivelEscolaridadElementoId: ['', [Validators.required]],
      nivelSisbenElementoId: [''],
      ciudadResidencia: ['', [Validators.required, Validators.maxLength(120)]],
      profesion: ['', [Validators.maxLength(160)]],
      personasACargo: ['0', [Validators.required, enteroNoNegativo]],
      ingresosAdicionales: ['', [importeNoNegativoOpcional]],
      esCabezaDeFamilia: [false],
    }),
    informacionDeVida: fb.nonNullable.group({
      habitosVidaSalud: [''],
      desplazamientoCasaTrabajo: [''],
      hobby: [''],
    }),
    tallas: fb.nonNullable.group({
      superior: [''],
      inferior: [''],
      calzado: [''],
    }),
  });
}

/** El `FormGroup` de los seis grupos del Anexo D. */
export type GrupoFicha = ReturnType<typeof construirGrupoDeFicha>;

/** El valor plano del grupo, tal como lo devuelve `getRawValue()`. */
export type ValorGrupoFicha = ReturnType<GrupoFicha['getRawValue']>;

/**
 * Con DEC-111, `s` es realmente `string` siempre: ningún control de
 * `construirGrupoDeFicha` usa un accesor de Angular que lo convierta a otra
 * cosa. Aun así, los tres helpers normalizan con `String(s ?? '')` antes de
 * recortar: es la segunda línea de defensa, barata, para el día en que algún
 * control futuro se salga del patrón — la garantía principal vive en la
 * plantilla, no aquí.
 */
const t = (s: string) => String(s ?? '').trim();
const opc = (s: string): string | null => {
  const x = String(s ?? '').trim();
  return x === '' ? null : x;
};
const numOpc = (s: string): number | null => {
  const x = String(s ?? '').trim();
  return x === '' ? null : Number(x);
};

/**
 * Traduce el valor del grupo al cuerpo `PeticionDeFicha` del backend: recorta,
 * convierte los `id` y los importes a número y unifica «vacío» con `null` en los
 * opcionales, igual que hace `Textos.opcional` en el dominio.
 */
export function aPeticionDeFicha(v: ValorGrupoFicha): PeticionDeFicha {
  return {
    identidad: {
      nombres: t(v.identidad.nombres),
      apellidos: t(v.identidad.apellidos),
      fechaNacimiento: v.identidad.fechaNacimiento,
      correo: t(v.identidad.correo),
      celular: t(v.identidad.celular),
    },
    medica: {
      grupoSanguineo: v.medica.grupoSanguineo,
      contactoNombre: t(v.medica.contactoNombre),
      contactoTelefono: t(v.medica.contactoTelefono),
      parentesco: t(v.medica.parentesco),
    },
    laboral: {
      cargoId: Number(v.laboral.cargoId),
      turnoElementoId: Number(v.laboral.turnoElementoId),
      salarioBase: Number(v.laboral.salarioBase),
      eps: t(v.laboral.eps),
      arl: t(v.laboral.arl),
      fondoPension: t(v.laboral.fondoPension),
      cajaCompensacion: t(v.laboral.cajaCompensacion),
    },
    social: {
      generoElementoId: Number(v.social.generoElementoId),
      etniaElementoId: Number(v.social.etniaElementoId),
      discapacidadElementoId: Number(v.social.discapacidadElementoId),
      estadoCivilElementoId: Number(v.social.estadoCivilElementoId),
      tipoViviendaElementoId: Number(v.social.tipoViviendaElementoId),
      medioTransporteElementoId: Number(v.social.medioTransporteElementoId),
      nivelEscolaridadElementoId: Number(v.social.nivelEscolaridadElementoId),
      nivelSisbenElementoId: numOpc(v.social.nivelSisbenElementoId),
      ciudadResidencia: t(v.social.ciudadResidencia),
      profesion: opc(v.social.profesion),
      personasACargo: Number(v.social.personasACargo),
      ingresosAdicionales: numOpc(v.social.ingresosAdicionales),
      esCabezaDeFamilia: v.social.esCabezaDeFamilia,
    },
    informacionDeVida: {
      habitosVidaSalud: opc(v.informacionDeVida.habitosVidaSalud),
      desplazamientoCasaTrabajo: opc(v.informacionDeVida.desplazamientoCasaTrabajo),
      hobby: opc(v.informacionDeVida.hobby),
    },
    tallas: {
      superior: opc(v.tallas.superior),
      inferior: opc(v.tallas.inferior),
      calzado: opc(v.tallas.calzado),
    },
  };
}

/**
 * Rellena el grupo desde una ficha ya existente (CU-008). Convierte los números
 * a texto para los `<select>` y `<input>`; los opcionales nulos quedan como
 * cadena vacía.
 */
export function rellenarGrupoDeFicha(grupo: GrupoFicha, d: Ficha): void {
  grupo.reset();
  grupo.patchValue({
    identidad: {
      nombres: d.identidad.nombres,
      apellidos: d.identidad.apellidos,
      fechaNacimiento: d.identidad.fechaNacimiento,
      correo: d.identidad.correo,
      celular: d.identidad.celular,
    },
    medica: {
      grupoSanguineo: d.medica.grupoSanguineo,
      contactoNombre: d.medica.contactoNombre,
      contactoTelefono: d.medica.contactoTelefono,
      parentesco: d.medica.parentesco,
    },
    laboral: {
      cargoId: String(d.laboral.cargoId),
      turnoElementoId: String(d.laboral.turnoElementoId),
      salarioBase: String(d.laboral.salarioBase),
      eps: d.laboral.eps,
      arl: d.laboral.arl,
      fondoPension: d.laboral.fondoPension,
      cajaCompensacion: d.laboral.cajaCompensacion,
    },
    social: {
      generoElementoId: String(d.social.generoElementoId),
      etniaElementoId: String(d.social.etniaElementoId),
      discapacidadElementoId: String(d.social.discapacidadElementoId),
      estadoCivilElementoId: String(d.social.estadoCivilElementoId),
      tipoViviendaElementoId: String(d.social.tipoViviendaElementoId),
      medioTransporteElementoId: String(d.social.medioTransporteElementoId),
      nivelEscolaridadElementoId: String(d.social.nivelEscolaridadElementoId),
      nivelSisbenElementoId:
        d.social.nivelSisbenElementoId == null ? '' : String(d.social.nivelSisbenElementoId),
      ciudadResidencia: d.social.ciudadResidencia,
      profesion: d.social.profesion ?? '',
      personasACargo: String(d.social.personasACargo),
      ingresosAdicionales:
        d.social.ingresosAdicionales == null ? '' : String(d.social.ingresosAdicionales),
      esCabezaDeFamilia: d.social.esCabezaDeFamilia,
    },
    informacionDeVida: {
      habitosVidaSalud: d.informacionDeVida.habitosVidaSalud ?? '',
      desplazamientoCasaTrabajo: d.informacionDeVida.desplazamientoCasaTrabajo ?? '',
      hobby: d.informacionDeVida.hobby ?? '',
    },
    tallas: {
      superior: d.tallas.superior ?? '',
      inferior: d.tallas.inferior ?? '',
      calzado: d.tallas.calzado ?? '',
    },
  });
}

// --- Errores del servidor sobre la ficha, compartidos entre pantallas ------

/**
 * `codigo` del `ProblemDetail` → ruta del campo de la ficha que lo origina.
 *
 * Las tres pantallas que envían una `PeticionDeFicha` completa o embebida
 * (CU-007, CU-008, CU-127) pueden recibir estos mismos códigos, porque los
 * tres terminan en la misma validación del agregado `Empleado`. Antes vivían
 * como tres copias casi idénticas en `crear-empleado.ts` y `editar-empleado.ts`;
 * al construir el reingreso (CU-127) se unifican aquí para no sumar una
 * cuarta.
 *
 * `CORREO_INMUTABLE` no puede ocurrir en CU-007 (el correo siempre es libre al
 * registrar), pero incluirlo ahí es inofensivo: ese código nunca lo emite
 * `POST /api/empleados`.
 */
export const RUTA_FICHA_POR_CODIGO: Record<string, string> = {
  CORREO_INMUTABLE: 'identidad.correo',
  CORREO_INVALIDO: 'identidad.correo',
  FECHA_DE_NACIMIENTO_FUTURA: 'identidad.fechaNacimiento',
  EDAD_NO_PLAUSIBLE: 'identidad.fechaNacimiento',
  GRUPO_SANGUINEO_INVALIDO: 'medica.grupoSanguineo',
};

/** `restriccion` de la base → ruta del campo (cuando el 409 la trae traducida). */
export const RUTA_FICHA_POR_RESTRICCION: Record<string, string> = {
  uq_empleado_correo: 'identidad.correo',
  ck_empleado_correo_formato: 'identidad.correo',
  ck_empleado_salario: 'laboral.salarioBase',
  ck_empleado_personas: 'social.personasACargo',
  ck_empleado_nacimiento: 'identidad.fechaNacimiento',
};

// --- Código de campo del backend → ruta del control, para CU-014 -----------

/**
 * `empleados.campo_empleado.codigo` (snake_case, el mismo que
 * `Empleado.comoCampos()` y `ETIQUETAS_CAMPO_EMPLEADO`) → ruta del control en
 * `GrupoFicha` (camelCase, anidada por grupo). CU-014 la necesita para saber
 * qué controles concretos habilita una solicitud vigente; CU-011 y CU-012 no
 * —eligen campos de una lista, no tocan el formulario— así que solo se
 * construyó cuando hizo falta.
 *
 * Cubre las 35 claves de `ETIQUETAS_CAMPO_EMPLEADO` (todo lo que
 * `Empleado.comoCampos()` expone), no solo las 23 habilitables por solicitud:
 * así una tabla sirve para las dos preguntas —«¿qué cambió?» en la
 * confirmación de CU-008/CU-014, y «¿qué controlo?» aquí— sin mantener dos
 * mapas que puedan divergir.
 *
 * **Se mantiene a mano y puede desincronizarse del catálogo del backend** si
 * el Anexo D gana un campo y esta tabla no se actualiza — exactamente la clase
 * de fallo mudo que ya costó un incidente (CU-007, 14 sep 2026): CU-014
 * simplemente no habilitaría el control nuevo, sin ningún error visible. Por
 * eso `ficha-form.spec.ts` prueba, contra `ETIQUETAS_CAMPO_EMPLEADO`, que
 * ninguna clave falte y que cada ruta exista de verdad en `GrupoFicha`.
 */
export const RUTA_DE_CAMPO: Record<string, string> = {
  nombres: 'identidad.nombres',
  apellidos: 'identidad.apellidos',
  fecha_nacimiento: 'identidad.fechaNacimiento',
  correo: 'identidad.correo',
  celular: 'identidad.celular',
  grupo_sanguineo: 'medica.grupoSanguineo',
  contacto_emergencia_nombre: 'medica.contactoNombre',
  contacto_emergencia_telefono: 'medica.contactoTelefono',
  parentesco: 'medica.parentesco',
  cargo_id: 'laboral.cargoId',
  turno_elemento_id: 'laboral.turnoElementoId',
  salario_base: 'laboral.salarioBase',
  eps: 'laboral.eps',
  arl: 'laboral.arl',
  fondo_pension: 'laboral.fondoPension',
  caja_compensacion: 'laboral.cajaCompensacion',
  genero_elemento_id: 'social.generoElementoId',
  etnia_elemento_id: 'social.etniaElementoId',
  discapacidad_elemento_id: 'social.discapacidadElementoId',
  estado_civil_elemento_id: 'social.estadoCivilElementoId',
  tipo_vivienda_elemento_id: 'social.tipoViviendaElementoId',
  medio_transporte_elemento_id: 'social.medioTransporteElementoId',
  nivel_escolaridad_elemento_id: 'social.nivelEscolaridadElementoId',
  nivel_sisben_elemento_id: 'social.nivelSisbenElementoId',
  ciudad_residencia: 'social.ciudadResidencia',
  profesion: 'social.profesion',
  personas_a_cargo: 'social.personasACargo',
  ingresos_adicionales: 'social.ingresosAdicionales',
  es_cabeza_de_familia: 'social.esCabezaDeFamilia',
  habitos_vida_salud: 'informacionDeVida.habitosVidaSalud',
  desplazamiento_casa_trabajo: 'informacionDeVida.desplazamientoCasaTrabajo',
  hobby: 'informacionDeVida.hobby',
  talla_superior: 'tallas.superior',
  talla_inferior: 'tallas.inferior',
  talla_calzado: 'tallas.calzado',
};

/**
 * Deja editable **solo** lo que una solicitud habilita, y devuelve qué se pudo
 * habilitar y qué no (CU-014 paso 2, RN-02).
 *
 * Vive aquí, junto a `RUTA_DE_CAMPO`, y no en la pantalla: la tabla y la regla
 * que la usa son la misma decisión, y separarlas invitaba a que alguien
 * habilitara campos por otro camino.
 *
 * **Deshabilita todo y luego habilita lo permitido, nunca al revés.** Así el
 * conjunto por omisión es «nada editable», que es literalmente lo que dice
 * RN-02, y un campo nuevo del Anexo D nace en consulta en lugar de nacer
 * abierto. El orden inverso —habilitar todo y deshabilitar lo no habilitado—
 * daría el mismo resultado hoy y el contrario el día que la tabla se quede
 * corta.
 *
 * `sinRuta` son los códigos que `RUTA_DE_CAMPO` no traduce. **No se descartan
 * en silencio**: la guardia de exhaustividad de `ficha-form.spec.ts` existe
 * para que la lista esté siempre vacía (DEC-116), pero si en ejecución no lo
 * estuviera, el empleado vería un campo habilitado que no puede tocar y nadie
 * sabría por qué. Quien llama los muestra.
 *
 * `emitEvent: false` en las dos operaciones: habilitar y deshabilitar emiten
 * `valueChanges`, y las pantallas lo usan para limpiar el señalamiento del
 * servidor. Preparar el formulario no es una edición del usuario.
 */
export function habilitarSoloLosCampos(
  grupo: GrupoFicha,
  codigos: readonly string[],
): { habilitados: string[]; sinRuta: string[] } {
  grupo.disable({ emitEvent: false });

  const habilitados: string[] = [];
  const sinRuta: string[] = [];

  for (const codigo of codigos) {
    const ruta = RUTA_DE_CAMPO[codigo];
    const control = ruta ? grupo.get(ruta) : null;
    if (!ruta || !control) {
      sinRuta.push(codigo);
      continue;
    }
    control.enable({ emitEvent: false });
    habilitados.push(ruta);
  }

  return { habilitados, sinRuta };
}
