import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { CuentaDeAcceso, EstadoEmpleado } from './empleados';
import { Rol } from './sesion';

/**
 * Cuentas de acceso: CU-003 (crear), CU-130 (restablecer) y CU-006 (roles y
 * permisos). Espejo de `CuentaControlador`, que es **solo de administrador**.
 *
 * Las formas de estos tipos no se supusieron (lección de DEC-065): se leyeron de
 * los `record` del controlador y, la de roles, de la respuesta real del backend
 * local.
 */

/** Coincide con `CuentaControlador.RespuestaCuenta`. */
export interface RespuestaDeCuenta {
  cuentaId: number;
  /** El correo del empleado: es el identificador de acceso (RF-USR-01). */
  identificador: string;
  /** Instante ISO de caducidad de la credencial inicial (30 días, RF-USR-13). */
  credencialCaducaEl: string | null;
  /** **No es fiable hoy**: ver `AVISO_SIN_CORREO`. */
  avisoEnviado: boolean;
}

/** Coincide con `CuentaControlador.RespuestaRestablecimiento`. */
export interface RespuestaDeRestablecimiento {
  credencialCaducaEl: string | null;
  sesionesCerradas: number;
  /** **No es fiable hoy**: ver `AVISO_SIN_CORREO`. */
  avisoEnviado: boolean;
}

/** Una fila de la matriz de permisos (CU-006 paso 4). */
export interface PermisoDeRol {
  area: string;
  administrador: boolean;
  empleado: boolean;
  /** Un matiz de la regla, o `null`. */
  matiz: string | null;
}

export interface RolConCuentas {
  rol: Rol;
  cuentas: number;
}

/** FA-01 de CU-006: existencia y último uso, nunca credenciales (RF-USR-14). */
export interface CuentaDeRespaldo {
  existe: boolean;
  identificador: string | null;
  ultimoUso: string | null;
}

/** Coincide con `ConsultarRolesYPermisos.Respuesta`. */
export interface RolesYPermisos {
  roles: RolConCuentas[];
  permisos: PermisoDeRol[];
  respaldo: CuentaDeRespaldo;
}

/** Coincide con `CuentaControlador.RespuestaCuentaDelEmpleado`. */
export interface CuentaDelEmpleado {
  cuentaId: number;
  habilitada: boolean;
}

/**
 * Lo que el sistema NO hizo, dicho al administrador (DEC-145).
 *
 * `avisoEnviado` viene `true` siempre que el notificador no lance excepción, y el
 * notificador provisional (`NotificadorPorRegistro`) solo escribe una línea en el
 * log y regresa con normalidad: el backend responde «aviso enviado» cuando no se
 * envió nada. Mientras M14 (correo) no exista, la pantalla **no** se fía de ese
 * campo y advierte siempre: la persona no fue avisada y hay que decírselo por otro
 * medio. La credencial no viaja en ningún aviso, así que este texto tampoco la
 * contiene: solo dice cuál es (el número de documento, que el empleado ya conoce).
 */
export const AVISO_SIN_CORREO =
  'El sistema todavía no envía correos (M14): el empleado no ha sido avisado. Comuníquele usted ' +
  'su usuario (su correo), que su contraseña inicial es su número de documento y que debe ' +
  'cambiarla en el primer ingreso.';

/** Lo que el administrador puede hacer con la cuenta de un empleado desde su ficha. */
export interface AccionesPosibles {
  /** CU-003. */
  crear: boolean;
  /** CU-130. */
  restablecer: boolean;
  /** CU-003 FA-01, que se hace por CU-008 (DEC-146): solo antes del primer ingreso. */
  corregirCorreo: boolean;
  /** Por qué no hay acciones, cuando no las hay. */
  motivoSinAcciones: string | null;
}

/**
 * Qué acciones ofrece la ficha, según el estado del empleado y de su cuenta.
 *
 * - Retirado: ninguna. Solo los empleados activos tienen cuenta habilitada
 *   (RN-11; CU-003 FE-02 y CU-130 FE-02).
 * - Sin cuenta: crearla (CU-003). Un empleado puede existir sin cuenta (DEC-017).
 * - Cuenta habilitada: restablecer (CU-130); y corregir el correo solo mientras no
 *   haya iniciado sesión (CU-003 FA-01, RF-USR-01).
 * - Cuenta deshabilitada de un empleado activo: ninguna. La cuenta se deshabilita al
 *   retirar y se rehabilita al reingresar (CU-127), no a mano.
 *
 * El servidor vuelve a comprobar todo esto: esta función decide qué botones se
 * dibujan, no qué está permitido.
 */
export function accionesDeCuenta(
  estadoDelEmpleado: EstadoEmpleado,
  cuenta: CuentaDeAcceso | null,
): AccionesPosibles {
  const ninguna = (motivo: string): AccionesPosibles => ({
    crear: false,
    restablecer: false,
    corregirCorreo: false,
    motivoSinAcciones: motivo,
  });

  if (estadoDelEmpleado === 'RETIRADO') {
    return ninguna('Solo los empleados activos pueden tener cuenta de acceso habilitada (RN-11).');
  }
  if (cuenta === null) {
    return { crear: true, restablecer: false, corregirCorreo: false, motivoSinAcciones: null };
  }
  if (cuenta.estado === 'DESHABILITADA') {
    return ninguna(
      'La cuenta está deshabilitada. Se rehabilita sola cuando el empleado reingresa (CU-127).',
    );
  }
  return {
    crear: false,
    restablecer: true,
    corregirCorreo: !cuenta.yaInicioSesion,
    motivoSinAcciones: null,
  };
}

@Injectable({ providedIn: 'root' })
export class Cuentas {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/seguridad/cuentas`;

  /**
   * CU-003 · crear la cuenta de acceso de un empleado. Nace con rol EMPLEADO y
   * cambio obligatorio pendiente; la credencial inicial es la cédula (RF-USR-13).
   * 409 con `codigo`: `EMPLEADO_NO_ACTIVO`, `EMPLEADO_YA_TIENE_CUENTA`,
   * `EMPLEADO_SIN_CORREO`, `CORREO_YA_ASOCIADO`.
   */
  crear(empleadoId: number): Observable<RespuestaDeCuenta> {
    return this.http.post<RespuestaDeCuenta>(this.base, { empleadoId });
  }

  /**
   * CU-130 · restablecer la contraseña: vuelve a ser la cédula, se levanta el
   * bloqueo y se cierran las sesiones. 409 con `codigo`: `EMPLEADO_NO_ACTIVO`,
   * `EMPLEADO_SIN_CUENTA`, `ADMINISTRADOR_NO_SE_RESTABLECE`.
   */
  restablecer(empleadoId: number): Observable<RespuestaDeRestablecimiento> {
    return this.http.post<RespuestaDeRestablecimiento>(
      `${this.base}/empleado/${empleadoId}/restablecimiento`,
      {},
    );
  }

  /** CU-006 · los roles con su número de cuentas, la matriz de permisos y el respaldo. */
  roles(): Observable<RolesYPermisos> {
    return this.http.get<RolesYPermisos>(`${this.base}/roles`);
  }

  /**
   * Resuelve el `cuentaAccesoId` de un empleado. Sin CU propio: la usa la
   * pantalla de envío a firma (M15) para traducir el empleado elegido al
   * firmante que `EnvioAFirmaControlador` pide. 404 si no tiene cuenta.
   */
  porEmpleado(empleadoId: number): Observable<CuentaDelEmpleado> {
    return this.http.get<CuentaDelEmpleado>(`${this.base}/empleado/${empleadoId}`);
  }
}
