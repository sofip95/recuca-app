import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, from, map, of, switchMap, throwError } from 'rxjs';
import { Autenticacion } from './autenticacion';
import { ProblemDetail } from './sesion';

/** Añade el token de sesión a cada petición, si lo hay. */
export const interceptorDeToken: HttpInterceptorFn = (peticion, siguiente) => {
  const token = inject(Autenticacion).obtenerToken();
  if (!token) return siguiente(peticion);
  return siguiente(peticion.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};

/**
 * Traduce el ProblemDetail del backend a un mensaje legible y resuelve el 401
 * en un solo sitio.
 *
 * El backend devuelve a propósito mensajes genéricos donde detallar ayudaría a
 * quien tantea el sistema —si un correo existe, cuándo termina un bloqueo—. El
 * cliente **no inventa** un mensaje más específico: muestra el que llega.
 */
export const interceptorDeErrores: HttpInterceptorFn = (peticion, siguiente) => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);

  return siguiente(peticion).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        autenticacion.olvidar();
        void router.navigate(['/acceso'], { queryParams: { expirada: 1 } });
      }
      return conCuerpoLegible(error).pipe(
        switchMap((legible) => throwError(() => new ErrorDeApi(legible))),
      );
    }),
  );
};

/**
 * Una petición con `responseType: 'blob'` —la descarga de un archivo, CU-019—
 * recibe también el cuerpo de un error como `Blob`, no como objeto. Sin leerlo,
 * `ErrorDeApi` tomaría el `Blob` por un `ProblemDetail` (es un objeto), no
 * encontraría `detail` ni `title` y mostraría «Ocurrió un error inesperado» donde
 * el servidor dijo qué pasó (DEC-143).
 *
 * Si el texto es JSON, se devuelve el mismo error con ese JSON como cuerpo. Si no
 * lo es, o no se puede leer, con el cuerpo vacío: cae al mensaje genérico por
 * estado, que es lo honesto cuando no hay un mensaje del servidor que mostrar.
 * Un error con cuerpo que no es `Blob` pasa sin tocarse.
 */
export function conCuerpoLegible(error: HttpErrorResponse): Observable<HttpErrorResponse> {
  if (!(error.error instanceof Blob)) return of(error);

  const conCuerpo = (cuerpo: unknown) =>
    new HttpErrorResponse({
      error: cuerpo,
      headers: error.headers,
      status: error.status,
      statusText: error.statusText,
      url: error.url ?? undefined,
    });

  return from(error.error.text()).pipe(
    map((texto) => {
      try {
        return conCuerpo(JSON.parse(texto) as unknown);
      } catch {
        return conCuerpo(null);
      }
    }),
    catchError(() => of(conCuerpo(null))),
  );
}

/** Error de la API con el mensaje ya extraído del ProblemDetail. */
export class ErrorDeApi extends Error {
  readonly estado: number;
  readonly problema: ProblemDetail | null;

  constructor(respuesta: HttpErrorResponse) {
    const problema: ProblemDetail | null =
      respuesta.error && typeof respuesta.error === 'object' ? (respuesta.error as ProblemDetail) : null;
    super(mensajeDe(respuesta, problema));
    this.estado = respuesta.status;
    this.problema = problema;
  }
}

function mensajeDe(respuesta: HttpErrorResponse, problema: ProblemDetail | null): string {
  if (problema?.detail) return problema.detail;
  if (problema?.title) return problema.title;
  if (respuesta.status === 0) return 'No se pudo contactar al servidor. Compruebe que el backend esté en marcha.';
  if (respuesta.status === 403) return 'Esta operación no corresponde a su rol.';
  return 'Ocurrió un error inesperado. Inténtelo de nuevo.';
}
