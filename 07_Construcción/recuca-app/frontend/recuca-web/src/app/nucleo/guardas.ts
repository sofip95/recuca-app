import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Autenticacion } from './autenticacion';

/** Sin sesión no se entra a ninguna pantalla del sistema. */
export const exigeSesion: CanActivateFn = () => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);
  return autenticacion.autenticado() ? true : router.createUrlTree(['/acceso']);
};

/**
 * RN-20 · La sesión restringida solo habilita el cambio de contraseña.
 *
 * El servidor ya rechaza el resto, pero una interfaz que muestre menús que
 * fallan al pulsarlos es una interfaz rota: aquí se corta antes.
 */
export const exigeSesionPlena: CanActivateFn = () => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);
  if (!autenticacion.autenticado()) return router.createUrlTree(['/acceso']);
  if (autenticacion.sesionRestringida()) return router.createUrlTree(['/acceso/cambiar-contrasena']);
  return true;
};

/** Rutas del administrador. El empleado tiene las suyas. */
export const exigeAdministrador: CanActivateFn = () => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);
  if (!autenticacion.autenticado()) return router.createUrlTree(['/acceso']);
  return autenticacion.rol() === 'ADMINISTRADOR' ? true : router.createUrlTree(['/mi-ficha']);
};

/**
 * Evita que quien ya tiene sesión vuelva al formulario de acceso, y que quien
 * no tiene el cambio pendiente entre a la pantalla de cambio obligatorio.
 */
export const soloSinSesion: CanActivateFn = () => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);
  if (!autenticacion.autenticado()) return true;
  return autenticacion.sesionRestringida()
    ? router.createUrlTree(['/acceso/cambiar-contrasena'])
    : router.createUrlTree(['/inicio']);
};
