/** El día de hoy en la hora del navegador, como lo espera un `<input type="date">`. */
export function hoyLocal(): string {
  return new Date().toLocaleDateString('en-CA'); // yyyy-MM-dd
}
