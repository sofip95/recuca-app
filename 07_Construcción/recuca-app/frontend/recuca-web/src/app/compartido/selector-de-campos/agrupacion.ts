import { CampoHabilitable } from '../../nucleo/solicitudes';

/**
 * Las seis categorías reales del Anexo D, en el orden en que la ficha las
 * presenta (DEC-119). «Seguridad social» NO está aquí a propósito: es una
 * reagrupación visual de `ficha-empleado` y `mi-ficha`, no un grupo del
 * catálogo de metadatos — sus cuatro campos llegan con `grupo: 'LABORAL'`.
 */
export const ORDEN_DE_GRUPOS: readonly string[] = [
  'IDENTIDAD',
  'MEDICA_EMERGENCIA',
  'LABORAL',
  'SOCIAL',
  'INFORMACION_DE_VIDA',
  'TALLAS',
];

/** Títulos legibles de las seis categorías; los mismos rótulos de sección de la ficha. */
export const ETIQUETAS_GRUPO_CAMPO: Record<string, string> = {
  IDENTIDAD: 'Identidad',
  MEDICA_EMERGENCIA: 'Datos médicos y de emergencia',
  LABORAL: 'Datos laborales',
  SOCIAL: 'Perfil social',
  INFORMACION_DE_VIDA: 'Información de vida',
  TALLAS: 'Tallas',
};

export interface GrupoDeCampos {
  /** El código tal como lo envía el servidor (`CampoHabilitable.grupo`). */
  grupo: string;
  titulo: string;
  campos: CampoHabilitable[];
}

/**
 * Agrupa el catálogo que devuelve `GET /api/solicitudes/campos-habilitables`
 * por `grupo`, en el orden de `ORDEN_DE_GRUPOS`, conservando dentro de cada
 * grupo el orden en que llegaron los campos.
 *
 * Un grupo que el servidor envíe y no esté en `ORDEN_DE_GRUPOS` **no se
 * descarta**: va al final, con su código crudo como título. Ocultarlo haría
 * inseleccionables en silencio campos que el servidor sí declara habilitables
 * — el tipo de fallo que DEC-116 cierra para `RUTA_DE_CAMPO`.
 */
export function agruparCampos(campos: readonly CampoHabilitable[]): GrupoDeCampos[] {
  const porGrupo = new Map<string, CampoHabilitable[]>();
  for (const campo of campos) {
    const lista = porGrupo.get(campo.grupo);
    if (lista) lista.push(campo);
    else porGrupo.set(campo.grupo, [campo]);
  }

  const conocidos = ORDEN_DE_GRUPOS.filter((g) => porGrupo.has(g));
  const desconocidos = [...porGrupo.keys()].filter((g) => !ORDEN_DE_GRUPOS.includes(g));

  return [...conocidos, ...desconocidos].map((grupo) => ({
    grupo,
    titulo: ETIQUETAS_GRUPO_CAMPO[grupo] ?? grupo,
    campos: porGrupo.get(grupo)!,
  }));
}

/**
 * Marca o desmarca un código. Devuelve siempre un arreglo nuevo, sin
 * duplicados, en el orden del catálogo (`orden`) y no en el de los clics: así
 * la petición y el resumen muestran los campos igual que la pantalla.
 */
export function alternarCampo(
  seleccion: readonly string[],
  codigo: string,
  orden: readonly CampoHabilitable[],
): string[] {
  const conjunto = new Set(seleccion);
  if (conjunto.has(codigo)) conjunto.delete(codigo);
  else conjunto.add(codigo);
  const ordenados = orden.map((c) => c.codigo).filter((c) => conjunto.has(c));
  // Lo que no está en el catálogo (no debería ocurrir) no se pierde en silencio.
  const fuera = [...conjunto].filter((c) => !orden.some((o) => o.codigo === c));
  return [...ordenados, ...fuera];
}
