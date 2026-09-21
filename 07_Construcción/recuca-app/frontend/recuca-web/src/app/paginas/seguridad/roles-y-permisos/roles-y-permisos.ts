import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Cuentas, RolesYPermisos } from '../../../nucleo/cuentas';
import { Rol } from '../../../nucleo/sesion';

const ETIQUETA_DE_ROL: Record<Rol, string> = {
  ADMINISTRADOR: 'Administrador',
  EMPLEADO: 'Empleado',
};

/**
 * CU-006 · Roles y permisos. **Solo consulta**: el sistema tiene dos roles fijos
 * (RF-USR-02, RF-USR-03) y ningún requisito contempla crear roles ni redefinir sus
 * permisos, así que no hay ninguna acción de edición (criterio de aceptación 2).
 *
 * Muestra los dos roles con su número de cuentas, la matriz de permisos de la
 * sección 5.3 del documento de requisitos y —FA-01— la cuenta de respaldo: su
 * existencia, su correo y su último uso, **nunca sus credenciales** (criterio 3,
 * RF-USR-14). El backend no tiene ningún campo donde pudieran caber.
 *
 * La matriz que devuelve el servidor es la de **todo el sistema**, incluidas áreas
 * de módulos que todavía no existen (contratos, capacitaciones, firma…). Es la
 * regla de permisos aprobada, no una lista de lo construido.
 */
@Component({
  selector: 'recuca-roles-y-permisos',
  imports: [DatePipe],
  templateUrl: './roles-y-permisos.html',
  styleUrl: './roles-y-permisos.scss',
})
export class RolesYPermisosPagina implements OnInit {
  private readonly api = inject(Cuentas);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly datos = signal<RolesYPermisos | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.api.roles().subscribe({
      next: (d) => {
        this.datos.set(d);
        this.cargando.set(false);
      },
      error: (e: Error) => {
        this.error.set(e.message);
        this.cargando.set(false);
      },
    });
  }

  etiquetaDeRol(rol: Rol): string {
    return ETIQUETA_DE_ROL[rol];
  }
}
