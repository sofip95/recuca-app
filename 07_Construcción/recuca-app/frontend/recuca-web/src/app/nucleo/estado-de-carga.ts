import { signal, WritableSignal } from '@angular/core';

/**
 * `cargando`/`error` de una carga asíncrona, más la guarda contra una respuesta vieja que
 * llega después de que ya se pidió cargar otra cosa (DEC-131: el router reutiliza el mismo
 * componente al navegar entre carpetas/fichas, en vez de recrearlo) — antes cada pantalla
 * repetía las mismas tres líneas con su propio `tokenDeCarga` (hallazgo de revisión).
 *
 * `cargando` y `error` quedan expuestos como las señales que ya usaban los templates (no
 * cambian de forma ni de nombre al adoptar esto): solo cambia de dónde salen.
 */
export interface EstadoDeCarga {
  readonly cargando: WritableSignal<boolean>;
  readonly error: WritableSignal<string | null>;
  /** Marca el inicio de una carga: vacía el error, prende `cargando` y da el token a comparar antes de aplicar la respuesta. */
  empezar(): number;
  /** `true` si nadie volvió a llamar a `empezar()` desde que se sacó este token. */
  vigente(token: number): boolean;
  /** Si el token sigue vigente, apaga `cargando`. No hace nada si ya quedó obsoleto. */
  terminar(token: number): void;
  /** Si el token sigue vigente, apaga `cargando` y fija `error` (el mensaje del error si es una `Error`, o el texto por defecto). */
  marcarError(token: number, error: unknown, mensajePorDefecto: string): void;
}

export function creaEstadoDeCarga(): EstadoDeCarga {
  const cargando = signal(true);
  const error = signal<string | null>(null);
  let tokenActual = 0;

  return {
    cargando,
    error,
    empezar(): number {
      const token = ++tokenActual;
      cargando.set(true);
      error.set(null);
      return token;
    },
    vigente(token: number): boolean {
      return token === tokenActual;
    },
    terminar(token: number): void {
      if (token !== tokenActual) return;
      cargando.set(false);
    },
    marcarError(token: number, e: unknown, mensajePorDefecto: string): void {
      if (token !== tokenActual) return;
      cargando.set(false);
      error.set(e instanceof Error ? e.message : mensajePorDefecto);
    },
  };
}
