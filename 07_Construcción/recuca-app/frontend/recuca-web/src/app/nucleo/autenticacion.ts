import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { entorno } from '../../entornos/entorno';
import { RespuestaInicioSesion, Rol, Sesion, Yo } from './sesion';

/**
 * Estado de la sesión y operaciones de M01.
 *
 * **El token vive solo en memoria.** No se guarda en `localStorage` ni en
 * `sessionStorage`: cualquier script inyectado en la página puede leer de ahí, y
 * este sistema maneja datos de salud bajo la Ley 1581. El precio es que al
 * recargar la página hay que volver a autenticarse, y se paga a gusto.
 */
@Injectable({ providedIn: 'root' })
export class Autenticacion {
  private readonly http = inject(HttpClient);
  private readonly base = `${entorno.baseApi}/api/seguridad`;

  /** El token. Privado y en memoria: nadie fuera de este servicio lo toca. */
  private token: string | null = null;

  private readonly _sesion = signal<Sesion | null>(null);

  /** Sesión en curso, o `null` si no hay ninguna. */
  readonly sesion = this._sesion.asReadonly();

  readonly autenticado = computed(() => this._sesion() !== null);

  /** RN-20: mientras el cambio esté pendiente, la sesión no habilita nada más. */
  readonly sesionRestringida = computed(() => {
    const s = this._sesion();
    return s !== null && (s.tipoSesion === 'RESTRINGIDA' || s.debeCambiarContrasena);
  });

  readonly rol = computed<Rol | null>(() => this._sesion()?.rol ?? null);

  /** Solo lo usa el interceptor de token. */
  obtenerToken(): string | null {
    return this.token;
  }

  /** CU-001 · Iniciar sesión. */
  iniciarSesion(correo: string, contrasena: string): Observable<RespuestaInicioSesion> {
    return this.http
      .post<RespuestaInicioSesion>(`${this.base}/sesiones`, { correo, contrasena })
      .pipe(
        tap((r) => {
          this.token = r.token;
          this._sesion.set({
            correo,
            rol: r.rol,
            tipoSesion: r.tipoSesion,
            debeCambiarContrasena: r.debeCambiarContrasena,
            expiraEn: r.expiraEn,
          });
        }),
      );
  }

  /**
   * CU-129 · Cambiar la contraseña propia.
   *
   * Es la única operación que RN-20 deja pasar en sesión restringida. Si el
   * backend responde que la sesión se elevó a plena, el estado local lo refleja
   * sin necesidad de volver a autenticarse.
   */
  cambiarContrasena(contrasenaActual: string, contrasenaNueva: string): Observable<{ sesionElevadaAPlena: boolean }> {
    return this.http
      .post<{ sesionElevadaAPlena: boolean }>(`${this.base}/contrasena`, { contrasenaActual, contrasenaNueva })
      .pipe(
        tap((r) => {
          const actual = this._sesion();
          if (actual && r.sesionElevadaAPlena) {
            this._sesion.set({ ...actual, tipoSesion: 'PLENA', debeCambiarContrasena: false });
          }
        }),
      );
  }

  /** CU-128 · Solicitar el enlace de recuperación. */
  solicitarRecuperacion(correo: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${this.base}/recuperacion`, { correo });
  }

  /**
   * CU-128 pasos 5 a 10 · elegir la contraseña nueva con el token del enlace
   * que llegó por correo (DEC-205). Sin sesión: el token es la credencial.
   */
  restablecerContrasena(token: string, contrasenaNueva: string): Observable<void> {
    return this.http.post<void>(`${this.base}/recuperacion/confirmacion`, { token, contrasenaNueva });
  }

  /** Identidad de la sesión, por si hace falta refrescarla. */
  yo(): Observable<Yo> {
    return this.http.get<Yo>(`${this.base}/yo`);
  }

  /** CU-002 · Cerrar sesión. */
  cerrarSesion(): Observable<void> {
    return this.http.delete<void>(`${this.base}/sesiones/actual`).pipe(tap(() => this.olvidar()));
  }

  /** Borra el estado local sin llamar al servidor (401, o cierre forzado). */
  olvidar(): void {
    this.token = null;
    this._sesion.set(null);
  }
}
