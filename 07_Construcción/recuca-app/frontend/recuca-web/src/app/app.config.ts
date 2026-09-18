import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { routes } from './app.routes';
import { interceptorDeErrores, interceptorDeToken } from './nucleo/interceptores';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    // El orden importa: el token se añade primero y los errores se traducen
    // al volver, de modo que un 401 llega ya con la sesión olvidada.
    provideHttpClient(withInterceptors([interceptorDeToken, interceptorDeErrores])),
  ],
};
