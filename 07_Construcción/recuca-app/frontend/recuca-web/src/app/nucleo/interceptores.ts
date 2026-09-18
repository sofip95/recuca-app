import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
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
      return throwError(() => new ErrorDeApi(error));
    }),
  );
};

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
