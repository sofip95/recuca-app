import { inject } from '@angular/core';
import { CanActivateFn, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { Autenticacion } from './autenticacion';

/**
 * La ruta interna a la que volver tras iniciar sesión (CU-075 paso 2: el QR
 * abre la confirmación, pide autenticarse y devuelve ahí, DEC-205). Solo una
 * ruta de esta misma aplicación: empieza por «/», no por «//» ni contiene
 * «\» (que el navegador podría leer como otro sitio), y no es del propio
 * acceso. Cualquier otra cosa se descarta.
 */
export function rutaDeRegreso(valor: string | null | undefined): string | null {
  if (!valor || valor.length > 300) return null;
  if (!valor.startsWith('/') || valor.startsWith('//') || valor.includes('\\')) return null;
  if (valor === '/' || valor.startsWith('/acceso')) return null;
  return valor;
}

/** Al inicio de sesión, recordando a dónde se quería ir. */
function alAcceso(router: Router, estado: RouterStateSnapshot | undefined): UrlTree {
  const volverA = rutaDeRegreso(estado?.url);
  return router.createUrlTree(['/acceso'], volverA ? { queryParams: { volverA } } : {});
}

/** Sin sesión no se entra a ninguna pantalla del sistema. */
export const exigeSesion: CanActivateFn = (_ruta, estado) => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);
  return autenticacion.autenticado() ? true : alAcceso(router, estado);
};

/**
 * RN-20 · La sesión restringida solo habilita el cambio de contraseña.
 *
 * El servidor ya rechaza el resto, pero una interfaz que muestre menús que
 * fallan al pulsarlos es una interfaz rota: aquí se corta antes.
 */
export const exigeSesionPlena: CanActivateFn = (_ruta, estado) => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);
  if (!autenticacion.autenticado()) return alAcceso(router, estado);
  if (autenticacion.sesionRestringida()) {
    const volverA = rutaDeRegreso(estado?.url);
    return router.createUrlTree(['/acceso/cambiar-contrasena'], volverA ? { queryParams: { volverA } } : {});
  }
  return true;
};

/** Rutas del administrador. El empleado tiene las suyas. */
export const exigeAdministrador: CanActivateFn = (_ruta, estado) => {
  const autenticacion = inject(Autenticacion);
  const router = inject(Router);
  if (!autenticacion.autenticado()) return alAcceso(router, estado);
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
