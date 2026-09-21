import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin, map, shareReplay } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { NOMBRE_POR_OMISION, nombreDeArchivo } from './descargas';
// El estado de la solicitud viaja en la respuesta de CU-014 (`PUT /mi-ficha`),
// que vive en este recurso. El tipo es de `solicitudes.ts`, que es donde el
// resto del ciclo de vida de la solicitud está modelado; se importa en vez de
// duplicar el enumerado, que es exactamente el mismo del backend.
import { EstadoDeSolicitud } from './solicitudes';

/**
 * Tipos y operaciones de lectura de empleados: CU-016 (buscar y filtrar), su
 * extensión CU-018 (histórico de retirados) y CU-009 (ficha completa).
 *
 * Igual que `sesion.ts`, los tipos de este archivo **reflejan el contrato real
 * del backend** —`EmpleadoControlador`, `RespuestaDeFicha` y los enumerados del
 * dominio— y no una conveniencia del cliente. Si el backend cambia una forma, se
 * cambia aquí.
 */

/** Coincide con `co.recuca.empleados.dominio.EstadoDelEmpleado` (RN-04, RN-11). */
export type EstadoEmpleado = 'ACTIVO' | 'RETIRADO';

/** Coincide con `co.recuca.empleados.dominio.MotivoDeRetiro` (CU-017 paso 2). */
export type MotivoRetiro = 'RENUNCIA' | 'DESPIDO' | 'FIN_DE_CONTRATO' | 'MUTUO_ACUERDO' | 'OTRO';

/** Coincide con `co.recuca.empleados.dominio.TipoDocumento` (Anexo D, Registraduría). */
export type TipoDocumento = 'CC' | 'CE' | 'PASAPORTE' | 'PERMISO_ESPECIAL';

/**
 * Coincide con la restricción `contratos.contrato.ck_contrato_tipo` (Anexo A),
 * que RN-21 declara origen del campo derivado «tipo de contrato» de la ficha.
 * El filtro `tipoContrato` de CU-016 recibe este valor como texto.
 *
 * Nota: mientras M04 (contratos) no esté construido, `tipoContratoVigente` llega
 * nulo en cada fila y este filtro no devuelve coincidencias. El criterio de
 * RF-EMP-06 se implementa igual para que la pantalla no cambie al llegar M04.
 */
export type TipoContrato =
  | 'TERMINO_INDEFINIDO'
  | 'TERMINO_INDEFINIDO_TIEMPO_PARCIAL'
  | 'TERMINO_FIJO_PRESENCIAL'
  | 'TERMINO_FIJO_TIEMPO_PARCIAL'
  | 'TERMINO_FIJO_INFERIOR_A_UN_ANO'
  | 'OCASIONAL_ACCIDENTAL_TRANSITORIO';

/**
 * Una fila del listado. Coincide con `EmpleadoControlador.FilaDeEmpleado`.
 *
 * No trae ningún dato sensible —ni correo, ni perfil sociodemográfico, ni
 * salario—: esa ausencia es deliberada en el backend y un listado se consulta
 * muchas veces al día. `fechaRetiro` y `motivoRetiro` vienen nulos en los
 * activos y diligenciados en los retirados (CU-018, «marcados de forma
 * diferenciada»).
 */
export interface FilaDeEmpleado {
  id: number;
  tipoDocumento: TipoDocumento;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  cargo: string;
  areaDependencia: string;
  turno: string;
  tipoContratoVigente: TipoContrato | null;
  estado: EstadoEmpleado;
  /** Fecha ISO `yyyy-MM-dd` (`LocalDate` en el backend). */
  fechaIngreso: string | null;
  fechaRetiro: string | null;
  motivoRetiro: MotivoRetiro | null;
  retirado: boolean;
}

/**
 * El resultado del listado. Coincide con `EmpleadoControlador.ResultadoDeBusqueda`.
 *
 * `sugerencia` solo llega con texto cuando no hubo resultados (CU-016 FE-01), y
 * su redacción depende de si la búsqueda incluía el histórico —un dato que solo
 * el servidor tiene—. El cliente la muestra tal cual y **no inventa** una propia.
 */
export interface ResultadoDeBusqueda {
  contenido: FilaDeEmpleado[];
  total: number;
  pagina: number;
  tamano: number;
  paginas: number;
  incluyeRetirados: boolean;
  sugerencia: string | null;
}

/** Criterios de CU-016 paso 3. Todos combinables; uno vacío no filtra. */
export interface CriteriosDeBusqueda {
  busqueda?: string;
  cargoId?: number;
  area?: string;
  turnoId?: number;
  tipoContrato?: TipoContrato;
  /** RN-04: por defecto `false`. Incluir retirados es una decisión explícita (CU-018). */
  incluirRetirados: boolean;
  pagina: number;
  tamano: number;
}

/**
 * Los filtros de CU-016 que también acotan la exportación de CU-019: los
 * «filtros vigentes de CU-016» del paso 2. Sin paginación (la exportación no
 * pagina) y **sin `incluirRetirados`**, que en CU-019 se elige aparte (FA-01,
 * DEC-142).
 */
export type CriteriosDeExportacion = Pick<
  CriteriosDeBusqueda,
  'busqueda' | 'cargoId' | 'area' | 'turnoId' | 'tipoContrato'
>;

/**
 * Los filtros del formulario del listado, con la misma limpieza que hace la
 * búsqueda: texto recortado, selects vacíos = sin filtro, ids como número.
 * Es una función aparte para que listado y exportación no puedan discrepar.
 */
export function criteriosDeExportacion(
  f: Partial<Record<'busqueda' | 'area' | 'cargoId' | 'turnoId' | 'tipoContrato', string>>,
): CriteriosDeExportacion {
  return {
    busqueda: (f.busqueda ?? '').trim() || undefined,
    area: f.area || undefined,
    cargoId: f.cargoId ? Number(f.cargoId) : undefined,
    turnoId: f.turnoId ? Number(f.turnoId) : undefined,
    tipoContrato: f.tipoContrato ? (f.tipoContrato as TipoContrato) : undefined,
  };
}

/**
 * Parámetros de `GET /api/empleados/perfil-sociodemografico`.
 *
 * **Los nombres no son los del listado**: la exportación recibe `cargo` y
 * `turno` donde la búsqueda recibe `cargoId` y `turnoId`
 * (`EmpleadoControlador.perfilSociodemografico`). Enviar los del listado no da
 * error: el servidor los ignora y exporta a todos, con un archivo mayor que el
 * que el administrador vio en pantalla. Por eso hay una función y una prueba.
 */
export function parametrosDePerfil(c: CriteriosDeExportacion, incluirRetirados: boolean): HttpParams {
  let params = new HttpParams().set('incluirRetirados', incluirRetirados);
  if (c.busqueda) params = params.set('busqueda', c.busqueda);
  if (c.cargoId != null) params = params.set('cargo', c.cargoId);
  if (c.area) params = params.set('area', c.area);
  if (c.turnoId != null) params = params.set('turno', c.turnoId);
  if (c.tipoContrato) params = params.set('tipoContrato', c.tipoContrato);
  return params;
}

/** El archivo de CU-019 con el nombre que le puso el servidor. */
export interface PerfilDescargado {
  archivo: Blob;
  nombre: string;
}

/** Cuántos empleados tiene cada alcance posible, con los filtros dados. */
export interface ConteoDeAlcances {
  activos: number;
  conRetirados: number;
}

/** Un cargo seleccionable. Coincide con `CargoControlador.RespuestaCargo`. */
export interface CargoSeleccionable {
  id: number;
  nombre: string;
  areaDependencia: string;
  estado: string;
}

/** Un valor de catálogo. Coincide con `CatalogoControlador.RespuestaValor`. */
export interface ValorDeCatalogo {
  id: number;
  catalogo: string;
  nombre: string;
  orden: number;
  esValorOficial: boolean;
  estado: string;
}

/**
 * Una fila del catálogo. Coincide con `CatalogoControlador.FilaDeValor`.
 *
 * A diferencia de `seleccionables`, `/valores` **incluye los desactivados**: una
 * ficha puede referenciar un valor que ya no se ofrece (CU-132 FA-01, «desactivar
 * un valor no afecta a los empleados que lo tienen asignado»), y resolverlo con
 * `seleccionables` dejaría ese campo en blanco sin explicación.
 */
export interface FilaDeValor {
  id: number;
  nombre: string;
  orden: number;
  esValorOficial: boolean;
  estado: string;
  empleadosAsignados: number;
}

/** Una fila del catálogo de cargos. Coincide con `CargoControlador.FilaDeCargo`. */
export interface FilaDeCargo {
  id: number;
  nombre: string;
  areaDependencia: string;
  estado: string;
  empleadosAsignados: number;
}

/**
 * Los nueve catálogos paramétricos del Anexo D que la ficha referencia por id.
 * Coinciden con `empleados.catalogo_parametrico.codigo`.
 */
export type CodigoCatalogo =
  | 'TURNO'
  | 'GENERO'
  | 'ETNIA'
  | 'DISCAPACIDAD'
  | 'ESTADO_CIVIL'
  | 'TIPO_VIVIENDA'
  | 'MEDIO_TRANSPORTE'
  | 'NIVEL_SISBEN'
  | 'NIVEL_ESCOLARIDAD';

// ---------------------------------------------------------------------------
// CU-009 · ficha completa. Coincide con `EmpleadoControlador.FichaCompletaDto`
// y `RespuestaDeFicha`, agrupada como el Anexo D.
// ---------------------------------------------------------------------------

/** El documento de identidad, aparte de la ficha porque es inmutable (RN-01). */
export interface DocumentoIdentidad {
  tipo: TipoDocumento;
  numero: string;
  fechaExpedicion: string;
}

/** Grupo IDENTIDAD del Anexo D, sin el documento. */
export interface FichaIdentidad {
  nombres: string;
  apellidos: string;
  fechaNacimiento: string;
  correo: string;
  celular: string;
}

/** Grupo MEDICA_EMERGENCIA. `grupoSanguineo` viaja como literal clínico ("O+"). */
export interface FichaMedica {
  grupoSanguineo: string;
  contactoNombre: string;
  contactoTelefono: string;
  parentesco: string;
}

/**
 * Grupo LABORAL, solo lo que se almacena: el cargo y el turno viajan como id.
 * El nombre del cargo, el área, la fecha de ingreso y el tipo de contrato son
 * derivados y llegan en `derivados` (RN-21).
 *
 * El Anexo D define **6 grupos** (categorías `IDENTIDAD`, `MEDICA_EMERGENCIA`,
 * `LABORAL`, `SOCIAL`, `INFORMACION_DE_VIDA`, `TALLAS`) y `eps`, `arl`,
 * `fondoPension` y `cajaCompensacion` están **dentro de `LABORAL`**. El
 * componente `ficha-empleado` los muestra en una sección aparte titulada
 * «Seguridad social» solo por legibilidad; no es un grupo del backend. CU-011 a
 * CU-014 operan sobre la categoría `LABORAL` real.
 */
export interface FichaLaboral {
  cargoId: number;
  turnoElementoId: number;
  salarioBase: number;
  eps: string;
  arl: string;
  fondoPension: string;
  cajaCompensacion: string;
}

/** Grupo SOCIAL. Los ocho catálogos viajan como id; el nivel Sisbén es opcional. */
export interface FichaSocial {
  generoElementoId: number;
  etniaElementoId: number;
  discapacidadElementoId: number;
  estadoCivilElementoId: number;
  tipoViviendaElementoId: number;
  medioTransporteElementoId: number;
  nivelEscolaridadElementoId: number;
  nivelSisbenElementoId: number | null;
  ciudadResidencia: string;
  profesion: string | null;
  personasACargo: number;
  ingresosAdicionales: number | null;
  esCabezaDeFamilia: boolean;
}

/** Grupo INFORMACION_DE_VIDA. Los tres campos son opcionales (CU-007 FA-01). */
export interface FichaVida {
  habitosVidaSalud: string | null;
  desplazamientoCasaTrabajo: string | null;
  hobby: string | null;
}

/** Grupo TALLAS. Los tres campos son opcionales. */
export interface FichaTallas {
  superior: string | null;
  inferior: string | null;
  calzado: string | null;
}

/** La ficha agrupada como el Anexo D. Coincide con `RespuestaDeFicha`. */
export interface Ficha {
  identidad: FichaIdentidad;
  medica: FichaMedica;
  laboral: FichaLaboral;
  social: FichaSocial;
  informacionDeVida: FichaVida;
  tallas: FichaTallas;
}

/** Los cuatro datos derivados de RN-21, resueltos por el servidor. */
export interface DerivadosFicha {
  cargo: string | null;
  areaDependencia: string | null;
  edad: number | null;
  fechaIngreso: string | null;
  tipoContratoVigente: TipoContrato | null;
}

/** Un periodo laboral. Coincide con `EmpleadoControlador.PeriodoDto`. */
export interface PeriodoLaboral {
  id: number;
  numeroVinculo: number;
  fechaInicio: string;
  estado: 'VIGENTE' | 'CERRADO';
  fechaRetiro: string | null;
  motivoRetiro: MotivoRetiro | null;
  observaciones: string | null;
}

/**
 * El estado de la cuenta de acceso, tal como lo expone CU-009.
 * Coincide con `EmpleadoControlador.CuentaDto`, que mapea el puerto
 * `AccesoDelEmpleado.ResumenDeCuenta` (M02→M01, lo resuelve
 * `AccesoDelEmpleadoJdbc` con un `SELECT estado, primer_ingreso_en`).
 *
 * **El contrato actual no incluye el rol ni el estado de bloqueo.** El Javadoc
 * del puerto justifica la exclusión —rol y bloqueo son reglas de M01 que CU-009
 * no interpreta— aplicando por analogía el principio de DEC-066 («puerto
 * diminuto entre contextos»), pero DEC-066 en sí decide otra cosa: el puerto
 * `EstadoDelEmpleado` de CU-003 y CU-130. **No hay ninguna decisión documentada
 * específica sobre excluir el rol del bloque de cuenta de CU-009**; es una
 * limitación del contrato actual, no una exclusión deliberada registrada.
 *
 * `null` cuando el empleado no tiene cuenta, que es un estado válido y frecuente
 * (DEC-017).
 */
export interface CuentaDeAcceso {
  estado: 'HABILITADA' | 'DESHABILITADA';
  yaInicioSesion: boolean;
}

/**
 * La ficha completa de CU-009. Coincide con `EmpleadoControlador.FichaCompletaDto`.
 *
 * `periodoVigente` es `null` solo en un retirado; `periodosCerrados` reúne los
 * vínculos terminados y **no se mezcla con el vigente** (RN-13) —su consulta es
 * CU-018—. `bloquesPendientesDeConstruir` enumera los bloques que CU-009 paso 3
 * menciona y que aún no existen: viaja en la respuesta para que la ficha no se
 * lea como «este empleado no tiene contratos».
 */
export interface FichaCompleta {
  id: number;
  documento: DocumentoIdentidad;
  ficha: Ficha;
  estado: EstadoEmpleado;
  edad: number;
  derivados: DerivadosFicha | null;
  periodoVigente: PeriodoLaboral | null;
  periodosCerrados: PeriodoLaboral[];
  cuentaDeAcceso: CuentaDeAcceso | null;
  editable: boolean;
  bloquesPendientesDeConstruir: string[];
}

/**
 * CU-010 · lo que el empleado ve de sí mismo. Coincide con `FichaPropiaDto`.
 *
 * **No es `FichaCompleta` con campos ocultos: es un tipo distinto** (DEC-089
 * decisión 2). Sin `periodosCerrados`, sin `cuentaDeAcceso`, sin
 * `bloquesPendientesDeConstruir` — RN-09 acota lo que el empleado ve, y con un
 * único tipo esa acotación sería un `if` en el mapeo que un campo nuevo podría
 * saltarse sin que nadie lo note. `cargo`, `areaDependencia` y `fechaIngreso`
 * sí van, planos y no en un `derivados`: son datos de su propio vínculo, no
 * información de terceros que RN-09 excluya.
 */
export interface FichaPropia {
  id: number;
  documento: DocumentoIdentidad;
  ficha: Ficha;
  estado: EstadoEmpleado;
  edad: number;
  cargo: string;
  areaDependencia: string;
  fechaIngreso: string | null;
}

// ---------------------------------------------------------------------------
// CU-008 · editar la ficha. Coincide con `EmpleadoControlador` (`PeticionDeFicha`,
// `RespuestaDeEdicion`, `CampoCambiado`).
// ---------------------------------------------------------------------------

/**
 * El cuerpo del `PUT /api/empleados/{id}`. Coincide con `PeticionDeFicha` del
 * backend, que **tiene la misma forma que `RespuestaDeFicha`** a propósito: lo
 * que CU-009 devuelve se reenvía tal cual, sin un segundo modelo ni una
 * traducción entre ambos donde se colarían los campos que se leen y no se
 * guardan (ver el Javadoc de `RespuestaDeFicha`).
 *
 * No lleva el documento —es inmutable (RN-01, FE-02) y no existe en la edición—
 * ni el área, el tipo de contrato o la fecha de ingreso, que son derivados
 * (RN-21) y se corrigen en su origen.
 */
export type PeticionDeFicha = Ficha;

/**
 * Un campo que cambió en una edición, con su valor anterior y el nuevo.
 * Coincide con `EmpleadoControlador.CampoCambiado`.
 *
 * `campo` es el código de `empleados.campo_empleado` (ver `Empleado.comoCampos`);
 * `ETIQUETAS_CAMPO_EMPLEADO` lo traduce. Para `habitos_vida_salud` los dos
 * valores llegan enmascarados: es dato de salud y la bitácora es de retención
 * indefinida.
 */
export interface CampoCambiado {
  campo: string;
  valorAnterior: string | null;
  valorNuevo: string | null;
}

/**
 * El resultado de CU-008. Coincide con `EmpleadoControlador.RespuestaDeEdicion`.
 *
 * `huboCambios` es `false` cuando se guardó la ficha sin tocar nada: el servidor
 * responde 200, `camposModificados` vacío y **no escribe asiento en la bitácora**
 * (una edición que no cambia nada no es un hecho auditable).
 */
export interface RespuestaDeEdicion {
  id: number;
  nombres: string;
  apellidos: string;
  correo: string;
  estado: EstadoEmpleado;
  huboCambios: boolean;
  camposModificados: CampoCambiado[];
}


// ---------------------------------------------------------------------------
// CU-014 · actualizar los datos propios habilitados por una solicitud.
// Coincide con `EmpleadoControlador` (`PeticionDeActualizacionPropia`,
// `RespuestaDeActualizacionPropia`).
// ---------------------------------------------------------------------------

/**
 * El cuerpo del `PUT /api/empleados/mi-ficha`. Coincide con
 * `EmpleadoControlador.PeticionDeActualizacionPropia`.
 *
 * **La ficha va entera, no solo los campos habilitados**, y es deliberado del
 * lado del servidor: con un cuerpo parcial tendría que distinguir «no lo
 * toques» de «déjalo vacío» en cada campo ausente, la ambigüedad de `PATCH`
 * que CU-008 ya rechazó. Enviándola completa, el servidor calcula el
 * diferencial y comprueba que todo lo cambiado esté habilitado (FE-02).
 *
 * Consecuencia para el cliente, que es la que importa aquí: **la pantalla
 * envía también los campos que tiene deshabilitados**, así que sus valores
 * tienen que llegar intactos desde la ficha cargada. Un `<select>` que pierda
 * su valor por no encontrarlo entre sus opciones se leería en el servidor como
 * un cambio no habilitado —ver `atender-solicitud.ts`, donde se conserva—.
 *
 * Sin identificador de empleado: sale de la sesión (DEC-089). Lo que sí viaja
 * es `solicitudId`, y el servidor comprueba que la solicitud sea suya antes de
 * nada.
 */
export interface PeticionDeActualizacionPropia {
  solicitudId: number;
  ficha: PeticionDeFicha;
}

/**
 * El resultado de CU-014. Coincide con
 * `EmpleadoControlador.RespuestaDeActualizacionPropia`.
 *
 * `estadoDeLaSolicitud` es el estado **después** de la operación: `ATENDIDA`
 * cuando hubo cambios (paso 5), y todavía `VIGENTE` cuando no hubo ninguno.
 * Guardar sin tocar nada **no consume la solicitud** —abrir el formulario y
 * pulsar guardar es un accidente frecuente, no una actualización— y en ese
 * caso el servidor manda el texto en `aviso`. La pantalla lo muestra tal cual
 * (DEC-110): no redacta uno propio.
 *
 * `cambios` usa el mismo `CampoCambiado` que CU-008 —el backend reutiliza el
 * record— así que `habitos_vida_salud` también llega enmascarado aquí: es dato
 * de salud y la bitácora es de retención indefinida.
 */
export interface RespuestaDeActualizacionPropia {
  id: number;
  solicitudId: number;
  estadoDeLaSolicitud: EstadoDeSolicitud;
  cambios: CampoCambiado[];
  aviso: string | null;
}
// ---------------------------------------------------------------------------
// CU-007 · registrar nuevo empleado. Coincide con `EmpleadoControlador`
// (`PeticionDeRegistro`, `RespuestaDeRegistro`).
// ---------------------------------------------------------------------------

/**
 * El cuerpo del `POST /api/empleados`. Coincide con
 * `EmpleadoControlador.PeticionDeRegistro`.
 *
 * A diferencia de CU-008, aquí el documento SÍ viaja —y aparte de la ficha, no
 * dentro— porque en el alta se captura y solo entonces (RN-01, CU-008 FE-02). La
 * `fechaIngreso` es opcional: es la `fecha_inicio` del primer periodo laboral que
 * CU-007 abre (DEC-076), no un campo de la ficha; si no se envía, el vínculo
 * empieza hoy.
 */
export interface PeticionDeRegistro {
  tipoDocumento: TipoDocumento;
  /** Solo letras, dígitos y guiones (RN-01: sin puntos ni espacios). */
  numeroDocumento: string;
  /** Fecha ISO `yyyy-MM-dd`. */
  fechaExpedicionDocumento: string;
  /** Fecha ISO `yyyy-MM-dd`, o `null` para que el vínculo empiece hoy. */
  fechaIngreso: string | null;
  ficha: PeticionDeFicha;
}

/**
 * El resultado de CU-007 (201). Coincide con
 * `EmpleadoControlador.RespuestaDeRegistro`.
 *
 * `aviso` recuerda que el empleado quedó **sin cuenta de acceso**: crearla es un
 * paso aparte (CU-003), y la pantalla no debe dar a entender que ya puede iniciar
 * sesión.
 */
export interface RespuestaDeRegistro {
  id: number;
  tipoDocumento: TipoDocumento;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  estado: EstadoEmpleado;
  edad: number;
  periodoLaboralId: number;
  numeroVinculo: number;
  /** `fecha_inicio` del vínculo n.º 1 que abrió el registro. */
  fechaIngreso: string;
  aviso: string;
}

/** Los tipos de documento, en el orden en que se ofrecen en el formulario. */
export const TIPOS_DE_DOCUMENTO: readonly TipoDocumento[] = [
  'CC',
  'CE',
  'PASAPORTE',
  'PERMISO_ESPECIAL',
];

/** Los ocho grupos sanguíneos válidos (`co.recuca.empleados.dominio.GrupoSanguineo`). */
export const GRUPOS_SANGUINEOS: readonly string[] = [
  'O+',
  'O-',
  'A+',
  'A-',
  'B+',
  'B-',
  'AB+',
  'AB-',
];

/**
 * Código de campo de la ficha → etiqueta legible, para la confirmación del paso 7
 * de CU-008 («el sistema confirma la actualización» y dice qué cambió). Las
 * claves son las de `Empleado.comoCampos()` en el backend.
 */
export const ETIQUETAS_CAMPO_EMPLEADO: Record<string, string> = {
  nombres: 'Nombres',
  apellidos: 'Apellidos',
  fecha_nacimiento: 'Fecha de nacimiento',
  correo: 'Correo electrónico',
  celular: 'Celular',
  grupo_sanguineo: 'Grupo sanguíneo',
  contacto_emergencia_nombre: 'Contacto de emergencia',
  contacto_emergencia_telefono: 'Teléfono del contacto de emergencia',
  parentesco: 'Parentesco',
  cargo_id: 'Cargo',
  turno_elemento_id: 'Turno',
  salario_base: 'Salario base',
  eps: 'EPS',
  arl: 'ARL',
  fondo_pension: 'Fondo de pensión',
  caja_compensacion: 'Caja de compensación',
  genero_elemento_id: 'Género',
  etnia_elemento_id: 'Etnia',
  discapacidad_elemento_id: 'Discapacidad',
  estado_civil_elemento_id: 'Estado civil',
  tipo_vivienda_elemento_id: 'Tipo de vivienda',
  medio_transporte_elemento_id: 'Medio de transporte habitual',
  nivel_escolaridad_elemento_id: 'Nivel de escolaridad',
  nivel_sisben_elemento_id: 'Nivel Sisbén',
  ciudad_residencia: 'Ciudad de residencia',
  profesion: 'Profesión',
  personas_a_cargo: 'Personas a cargo',
  ingresos_adicionales: 'Ingresos adicionales',
  es_cabeza_de_familia: '¿Cabeza de familia?',
  habitos_vida_salud: 'Hábitos de vida y salud',
  desplazamiento_casa_trabajo: 'Desplazamiento casa – trabajo',
  hobby: 'Pasatiempo',
  talla_superior: 'Talla superior',
  talla_inferior: 'Talla inferior',
  talla_calzado: 'Talla de calzado',
};

/** Los tipos de contrato, en el orden en que se ofrecen en el filtro. */
export const TIPOS_DE_CONTRATO: readonly TipoContrato[] = [
  'TERMINO_INDEFINIDO',
  'TERMINO_INDEFINIDO_TIEMPO_PARCIAL',
  'TERMINO_FIJO_PRESENCIAL',
  'TERMINO_FIJO_TIEMPO_PARCIAL',
  'TERMINO_FIJO_INFERIOR_A_UN_ANO',
  'OCASIONAL_ACCIDENTAL_TRANSITORIO',
];

/** Etiquetas legibles de los tipos de contrato (Anexo A). */
export const ETIQUETAS_TIPO_CONTRATO: Record<TipoContrato, string> = {
  TERMINO_INDEFINIDO: 'Término indefinido',
  TERMINO_INDEFINIDO_TIEMPO_PARCIAL: 'Término indefinido · tiempo parcial',
  TERMINO_FIJO_PRESENCIAL: 'Término fijo',
  TERMINO_FIJO_TIEMPO_PARCIAL: 'Término fijo · tiempo parcial',
  TERMINO_FIJO_INFERIOR_A_UN_ANO: 'Término fijo inferior a un año',
  OCASIONAL_ACCIDENTAL_TRANSITORIO: 'Ocasional, accidental o transitorio',
};

/** Etiquetas legibles de los motivos de retiro (CU-017 paso 2). */
export const ETIQUETAS_MOTIVO_RETIRO: Record<MotivoRetiro, string> = {
  RENUNCIA: 'Renuncia',
  DESPIDO: 'Despido',
  FIN_DE_CONTRATO: 'Fin de contrato',
  MUTUO_ACUERDO: 'Mutuo acuerdo',
  OTRO: 'Otro',
};

/**
 * Los motivos de retiro, en el orden en que se ofrecen en el formulario.
 * Coincide exactamente con `co.recuca.empleados.dominio.MotivoDeRetiro`.
 */
export const MOTIVOS_DE_RETIRO: readonly MotivoRetiro[] = [
  'RENUNCIA',
  'DESPIDO',
  'FIN_DE_CONTRATO',
  'MUTUO_ACUERDO',
  'OTRO',
];

/** Etiquetas legibles de los tipos de documento (Anexo D). */
export const ETIQUETAS_TIPO_DOCUMENTO: Record<TipoDocumento, string> = {
  CC: 'Cédula de ciudadanía',
  CE: 'Cédula de extranjería',
  PASAPORTE: 'Pasaporte',
  PERMISO_ESPECIAL: 'Permiso especial de permanencia',
};

// ---------------------------------------------------------------------------
// CU-017 · registrar retiro · CU-127 · registrar reingreso. Coinciden con
// `EmpleadoControlador` (`ProcesosEnCursoDto`, `PeticionDeRetiro`,
// `RespuestaDeRetiro`, `PeticionDeReingreso`, `RespuestaDeReingreso`).
// ---------------------------------------------------------------------------

/**
 * CU-017 paso 4 · qué se cancelará al confirmar el retiro. Se pide con
 * `GET /retiro/previsualizacion` antes de mostrar el diálogo de confirmación:
 * no es decorativo, es la advertencia que el paso 4 exige.
 *
 * `pendientesDeConstruir` nombra los módulos que también deberían cancelar
 * algo y todavía no existen (M03, M05, M14, M15): viaja en la respuesta en
 * vez de omitirse, para no dar a entender que no hay nada pendiente ahí.
 */
export interface ProcesosEnCurso {
  solicitudesDeActualizacionEnCurso: number;
  hayAlgoQueCancelar: boolean;
  pendientesDeConstruir: string[];
}

/**
 * El cuerpo de `POST /{id}/retiro`. Coincide con `PeticionDeRetiro`.
 *
 * Los documentos del paso 2 (carta, liquidación) NO viajan aquí: son de M03 y
 * se cargan después, contra el vínculo ya cerrado (CU-021, todavía sin
 * construir). FA-01 permite expresamente registrar el retiro sin ellos.
 */
export interface PeticionDeRetiro {
  motivo: MotivoRetiro;
  /** Fecha ISO `yyyy-MM-dd`, o `null` para que el retiro sea hoy. */
  fechaDeRetiro: string | null;
  observaciones: string | null;
}

/** El resultado de CU-017 (paso 9). Coincide con `RespuestaDeRetiro`. */
export interface RespuestaDeRetiro {
  id: number;
  estado: EstadoEmpleado;
  vinculoCerrado: PeriodoLaboral;
  solicitudesCanceladas: number;
  cancelacionesPendientesDeConstruir: string[];
  aviso: string;
}

/**
 * El cuerpo de `POST /{id}/reingreso`. Coincide con `PeticionDeReingreso`.
 *
 * `ficha` es obligatoria y es el Anexo D completo (paso 3: «actualiza los
 * datos de registro»), no solo la fecha — quien vuelve después de un tiempo
 * casi siempre cambió de teléfono, de EPS o de cargo.
 */
export interface PeticionDeReingreso {
  /** Fecha ISO `yyyy-MM-dd`, o `null` para que el reingreso sea hoy. */
  fechaDeReingreso: string | null;
  ficha: PeticionDeFicha;
}

/** El resultado de CU-127 (paso 9). Coincide con `RespuestaDeReingreso`. */
export interface RespuestaDeReingreso {
  id: number;
  estado: EstadoEmpleado;
  vinculoNuevo: PeriodoLaboral;
  camposActualizados: CampoCambiado[];
  obligacionesPendientesDeConstruir: string[];
  aviso: string;
}

/** Los nueve catálogos que la ficha resuelve, en el orden en que se piden. */
export const CODIGOS_DE_CATALOGO: readonly CodigoCatalogo[] = [
  'TURNO',
  'GENERO',
  'ETNIA',
  'DISCAPACIDAD',
  'ESTADO_CIVIL',
  'TIPO_VIVIENDA',
  'MEDIO_TRANSPORTE',
  'NIVEL_SISBEN',
  'NIVEL_ESCOLARIDAD',
];

@Injectable({ providedIn: 'root' })
export class Empleados {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/empleados`;

  /**
   * Tamaño de página. El backend admite hasta 100 (un tope, no un objetivo:
   * impide que un listado se vuelva una exportación silenciosa) y usa 20 por
   * omisión. Aquí se fija 20, que es lo que la pantalla muestra cómodo.
   */
  static readonly TAMANO_PAGINA = 20;

  /** CU-016 · el listado paginado con los filtros aplicados. */
  buscar(criterios: CriteriosDeBusqueda): Observable<ResultadoDeBusqueda> {
    let params = new HttpParams()
      .set('incluirRetirados', criterios.incluirRetirados)
      .set('pagina', criterios.pagina)
      .set('tamano', criterios.tamano);

    if (criterios.busqueda) params = params.set('busqueda', criterios.busqueda);
    if (criterios.cargoId != null) params = params.set('cargoId', criterios.cargoId);
    if (criterios.area) params = params.set('area', criterios.area);
    if (criterios.turnoId != null) params = params.set('turnoId', criterios.turnoId);
    if (criterios.tipoContrato) params = params.set('tipoContrato', criterios.tipoContrato);

    return this.http.get<ResultadoDeBusqueda>(this.base, { params });
  }

  /**
   * CU-019 paso 2 · cuántos empleados entran en cada alcance con los filtros
   * vigentes, para que el administrador vea qué va a descargar antes de
   * confirmar. Son dos búsquedas de una fila (solo importa `total`); el
   * listado no se audita (DEC-091), así que no ensucian la bitácora.
   */
  contarAlcances(criterios: CriteriosDeExportacion): Observable<ConteoDeAlcances> {
    const una = (incluirRetirados: boolean) =>
      this.buscar({ ...criterios, incluirRetirados, pagina: 0, tamano: 1 }).pipe(map((r) => r.total));
    return forkJoin({ activos: una(false), conRetirados: una(true) });
  }

  /**
   * CU-019 · el perfil sociodemográfico en `.xlsx`. Solo administrador; queda
   * auditado en el servidor (`PERFIL_SOCIODEMOGRAFICO_DESCARGADO`). 409
   * `SIN_EMPLEADOS_EN_EL_ALCANCE` si ningún empleado cumple los criterios: el
   * cuerpo del error llega como binario, y `interceptorDeErrores` lo lee (DEC-143).
   */
  descargarPerfil(criterios: CriteriosDeExportacion, incluirRetirados: boolean): Observable<PerfilDescargado> {
    return this.http
      .get(`${this.base}/perfil-sociodemografico`, {
        params: parametrosDePerfil(criterios, incluirRetirados),
        observe: 'response',
        responseType: 'blob',
      })
      .pipe(
        map((r) => ({
          archivo: r.body as Blob,
          nombre: nombreDeArchivo(r.headers.get('Content-Disposition'), `${NOMBRE_POR_OMISION}.xlsx`),
        })),
      );
  }

  /** Las áreas existentes, para el filtro. Salen del cargo, no de los empleados (RN-21). */
  areas(): Observable<string[]> {
    return this.http.get<string[]>(`${this.base}/areas`);
  }

  /** Los cargos activos, para el filtro. */
  cargos(): Observable<CargoSeleccionable[]> {
    return this.http.get<CargoSeleccionable[]>(`${this.base}/cargos/seleccionables`);
  }

  /** Los turnos activos, para el filtro (catálogo `TURNO`, RF-EMP-13). */
  turnos(): Observable<ValorDeCatalogo[]> {
    return this.http.get<ValorDeCatalogo[]>(`${this.base}/catalogos/TURNO/seleccionables`);
  }

  /** CU-009 · la ficha completa de un empleado. 404 si el id no existe (FE-01). */
  ficha(id: number): Observable<FichaCompleta> {
    return this.http.get<FichaCompleta>(`${this.base}/${id}`);
  }

  /**
   * CU-008 · editar la ficha completa.
   *
   * Es `PUT` y va la ficha entera —lo que el administrador tiene delante—: el
   * servidor calcula el diferencial, lo audita campo a campo (RF-EMP-05, RN-07)
   * y responde qué cambió. Una edición que no altera nada devuelve
   * `huboCambios: false` y no deja asiento.
   *
   * 404 si el id no existe. 409 con `codigo` (y a veces `restriccion`) cuando una
   * regla de formato o de negocio se incumple: correo inválido o ya en uso,
   * correo bloqueado tras el primer ingreso (`CORREO_INMUTABLE`), fecha de
   * nacimiento no plausible, empleado retirado (`EMPLEADO_RETIRADO_NO_EDITABLE`)…
   */
  editarFicha(id: number, ficha: PeticionDeFicha): Observable<RespuestaDeEdicion> {
    return this.http.put<RespuestaDeEdicion>(`${this.base}/${id}`, ficha);
  }

  /**
   * CU-007 · registrar un empleado nuevo. Responde 201 con el periodo laboral
   * n.º 1 ya abierto (DEC-076) y el aviso de que la cuenta se crea aparte.
   *
   * 409 con `codigo`:
   * - `CEDULA_YA_REGISTRADA` (o `REGLA_DE_INTEGRIDAD` + `restriccion: uq_empleado_identidad`)
   *   → la cédula es de un empleado activo (FE-01).
   * - `EMPLEADO_EN_EL_HISTORICO` → la cédula es de un retirado; trae `empleadoId` y
   *   `accionSugerida: REGISTRAR_REINGRESO` (FA-02, CU-127).
   * - de formato/coherencia (`NUMERO_DE_DOCUMENTO_INVALIDO`, `CORREO_INVALIDO`,
   *   `EDAD_NO_PLAUSIBLE`, `EXPEDICION_ANTERIOR_AL_NACIMIENTO`…).
   */
  registrarEmpleado(peticion: PeticionDeRegistro): Observable<RespuestaDeRegistro> {
    return this.http.post<RespuestaDeRegistro>(this.base, peticion);
  }

  /**
   * CU-017 paso 4 · qué se cancelará al confirmar el retiro.
   *
   * Es un `GET`: no cambia nada, solo cuenta. 409 `EMPLEADO_YA_RETIRADO` si el
   * empleado ya no está activo (FE-01) — puede pasar aunque la pantalla oculte
   * la acción para un retirado, si alguien más lo retiró mientras esta
   * pantalla estaba abierta.
   */
  previsualizarRetiro(id: number): Observable<ProcesosEnCurso> {
    return this.http.get<ProcesosEnCurso>(`${this.base}/${id}/retiro/previsualizacion`);
  }

  /**
   * CU-017 · registrar el retiro. 409 con `codigo`:
   * - `EMPLEADO_YA_RETIRADO` (FE-01).
   * - `RETIRO_ANTERIOR_AL_INGRESO` (FE-02).
   * - `MOTIVO_DE_RETIRO_INVALIDO` (defensivo: el `<select>` del formulario ya
   *   restringe los valores, así que no debería producirse desde la interfaz).
   */
  registrarRetiro(id: number, peticion: PeticionDeRetiro): Observable<RespuestaDeRetiro> {
    return this.http.post<RespuestaDeRetiro>(`${this.base}/${id}/retiro`, peticion);
  }

  /**
   * CU-127 · registrar el reingreso. Es sobre el empleado que ya existe
   * (`POST /{id}/reingreso`), no un alta nueva: la cédula es única (RN-01).
   *
   * 409 con `codigo`:
   * - `EMPLEADO_YA_ACTIVO` (FE-01): no procede el reingreso.
   * - `REINGRESO_ANTERIOR_AL_RETIRO` (DEC-095): la fecha de reingreso no puede
   *   preceder al retiro del vínculo anterior.
   * - los mismos códigos de formato de la ficha que CU-008 (`CORREO_INVALIDO`,
   *   `GRUPO_SANGUINEO_INVALIDO`…), porque el reingreso reutiliza la misma
   *   edición del agregado.
   */
  registrarReingreso(id: number, peticion: PeticionDeReingreso): Observable<RespuestaDeReingreso> {
    return this.http.post<RespuestaDeReingreso>(`${this.base}/${id}/reingreso`, peticion);
  }

  /**
   * CU-010 · la ficha propia. Sin identificador: el empleado sale de la
   * sesión (DEC-089) — no hay parámetro que manipular para pedir la ficha de
   * otro. Un administrador también es un empleado con ficha y usa esta misma
   * ruta para la suya.
   */
  miFicha(): Observable<FichaPropia> {
    return this.http.get<FichaPropia>(`${this.base}/mi-ficha`);
  }

  /**
   * CU-014 · el empleado actualiza los datos que su solicitud habilita.
   *
   * Es `PUT /mi-ficha`, sin identificador, por lo mismo que el `GET`: el
   * empleado sale de la sesión (DEC-089). Va la ficha entera y el servidor
   * calcula qué cambió; si algo cambiado queda fuera de la solicitud, rechaza
   * la petición **completa** y audita el intento (FE-02, RN-02).
   *
   * 404 si la solicitud no existe **o es de otra persona**: el servidor
   * responde lo mismo en los dos casos a propósito, para que nadie averigüe
   * qué solicitudes hay en el sistema probando identificadores.
   *
   * 409 con `codigo`:
   * - `SOLICITUD_NO_VIGENTE` (FE-01): está atendida, rechazada o cancelada por
   *   retiro, y no habilita ninguna edición.
   * - `CAMPO_NO_HABILITADO` (FE-02): se cambió algo que la solicitud no cubre.
   *   El mensaje del servidor enumera los códigos de campo.
   * - `EMPLEADO_RETIRADO` (RN-04, RN-14): el vínculo se cerró mientras la
   *   pantalla estaba abierta.
   * - los mismos códigos de formato y de coherencia de selección que CU-008,
   *   porque reutiliza la misma edición del agregado.
   *
   * Un guardado que no altera nada responde 200 con `cambios` vacío, `aviso`
   * con texto y la solicitud **todavía vigente**: no se consume.
   */
  actualizarMiFicha(
    peticion: PeticionDeActualizacionPropia,
  ): Observable<RespuestaDeActualizacionPropia> {
    return this.http.put<RespuestaDeActualizacionPropia>(`${this.base}/mi-ficha`, peticion);
  }

  private readonly seleccionablesCache = new Map<string, Observable<ValorDeCatalogo[]>>();
  private cargosSeleccionablesCache?: Observable<CargoSeleccionable[]>;

  /**
   * Los valores **seleccionables** de un catálogo: la vía que el empleado sí
   * puede usar.
   *
   * `valoresDeCatalogo()` (`/valores`) lleva `@PreAuthorize("hasRole('ADMINISTRADOR')")`
   * en `CatalogoControlador` y le responde **403** a un empleado;
   * `/seleccionables` no lleva restricción de rol —así lo dice su propio
   * Javadoc—. Las pantallas del rol empleado (CU-010, CU-014) usan esta, y no
   * la otra: pedir la de administrador hacía que los nueve campos de catálogo
   * de «Mi ficha» se mostraran como `#3` en lugar de su nombre, porque el 403
   * se descartaba en silencio.
   *
   * **La diferencia real no es solo de permiso: `seleccionables` excluye los
   * valores desactivados.** Quien la use para poblar un `<select>` tiene que
   * conservar aparte el valor que la ficha ya traía, por si es uno retirado del
   * catálogo (ver `atender-solicitud.ts`).
   *
   * Se cachea por sesión, igual que la de administrador y por lo mismo: los
   * catálogos apenas cambian y una ficha resuelve nueve.
   */
  seleccionablesDeCatalogo(codigo: CodigoCatalogo): Observable<ValorDeCatalogo[]> {
    let cached = this.seleccionablesCache.get(codigo);
    if (!cached) {
      cached = this.http
        .get<ValorDeCatalogo[]>(`${this.base}/catalogos/${codigo}/seleccionables`)
        .pipe(shareReplay(1));
      this.seleccionablesCache.set(codigo, cached);
    }
    return cached;
  }

  /**
   * Los cargos seleccionables, cacheados. Mismo motivo que el método anterior:
   * `cargosTodos()` (`/cargos`) es solo de administrador y el empleado necesita
   * poder resolver el nombre de su propio cargo. `cargos()` pega al mismo
   * endpoint sin caché, para los filtros del listado.
   */
  cargosSeleccionables(): Observable<CargoSeleccionable[]> {
    if (!this.cargosSeleccionablesCache) {
      this.cargosSeleccionablesCache = this.http
        .get<CargoSeleccionable[]>(`${this.base}/cargos/seleccionables`)
        .pipe(shareReplay(1));
    }
    return this.cargosSeleccionablesCache;
  }

  private readonly catalogoCache = new Map<string, Observable<FilaDeValor[]>>();
  private cargosTodosCache?: Observable<FilaDeCargo[]>;

  /**
   * Todos los valores de un catálogo, activos e inactivos, para resolver los id
   * que la ficha referencia. Se cachea por sesión: los catálogos apenas cambian
   * y la misma ficha resuelve nueve.
   */
  valoresDeCatalogo(codigo: CodigoCatalogo): Observable<FilaDeValor[]> {
    let cached = this.catalogoCache.get(codigo);
    if (!cached) {
      cached = this.http
        .get<FilaDeValor[]>(`${this.base}/catalogos/${codigo}/valores`)
        .pipe(shareReplay(1));
      this.catalogoCache.set(codigo, cached);
    }
    return cached;
  }

  /**
   * Todos los cargos, activos e inactivos, para resolver `laboral.cargoId` en la
   * ficha de un retirado, cuyo `derivados` puede venir vacío.
   */
  cargosTodos(): Observable<FilaDeCargo[]> {
    if (!this.cargosTodosCache) {
      this.cargosTodosCache = this.http
        .get<FilaDeCargo[]>(`${this.base}/cargos`)
        .pipe(shareReplay(1));
    }
    return this.cargosTodosCache;
  }
}
