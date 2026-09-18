/** Rol de la cuenta. Coincide con `co.recuca.seguridad.dominio.Rol`. */
export type Rol = 'ADMINISTRADOR' | 'EMPLEADO';

/** Tipo de sesión. Coincide con `co.recuca.seguridad.dominio.TipoSesion`. */
export type TipoSesion = 'PLENA' | 'RESTRINGIDA';

/** Respuesta de `POST /api/seguridad/sesiones` (CU-001). */
export interface RespuestaInicioSesion {
  token: string;
  tipoSesion: TipoSesion;
  rol: Rol;
  debeCambiarContrasena: boolean;
  expiraEn: string;
}

/** Respuesta de `GET /api/seguridad/yo`. */
export interface Yo {
  correo: string;
  rol: Rol;
  debeCambiarContrasena: boolean;
}

/** Lo que la aplicación sabe de la sesión en curso. */
export interface Sesion {
  correo: string;
  rol: Rol;
  tipoSesion: TipoSesion;
  debeCambiarContrasena: boolean;
  expiraEn: string;
}

/**
 * Error de la API en formato ProblemDetail (RFC 9457), que es lo que devuelve
 * `ManejadorDeErrores` para todo. Un solo formato, un solo manejador.
 */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
}
