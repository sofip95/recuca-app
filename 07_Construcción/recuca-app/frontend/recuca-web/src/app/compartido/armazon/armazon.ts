import { Component, computed, inject, OnInit } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Autenticacion } from '../../nucleo/autenticacion';
import { Notificaciones } from '../../nucleo/notificaciones';

interface EntradaDeNavegacion {
  etiqueta: string;
  ruta: string;
}

/**
 * Lo que existe HOY para cada rol, no las nueve entradas del sistema de diseño
 * completo (DEC-104). Crece de a una línea cuando exista la pantalla
 * siguiente; no se dibujan accesos hacia rutas que todavía no hay (DEC-115).
 */
const ENTRADAS_ADMINISTRADOR: readonly EntradaDeNavegacion[] = [
  { etiqueta: 'Inicio', ruta: '/inicio' },
  { etiqueta: 'Empleados', ruta: '/empleados' },
  { etiqueta: 'Solicitudes', ruta: '/solicitudes' },
  { etiqueta: 'Notificaciones', ruta: '/notificaciones' },
  { etiqueta: 'Cargos', ruta: '/empleados/cargos' },
  { etiqueta: 'Catálogos', ruta: '/empleados/catalogos' },
  { etiqueta: 'Tipos de documento', ruta: '/documental/tipos-documento' },
  { etiqueta: 'Plantillas de contrato', ruta: '/contratos/plantillas' },
  { etiqueta: 'Solicitudes de documentos', ruta: '/documental/solicitudes-de-carga' },
  { etiqueta: 'Ausentismo', ruta: '/ausentismo' },
  { etiqueta: 'Capacitaciones', ruta: '/capacitaciones' },
  { etiqueta: 'Reportes', ruta: '/reportes' },
  { etiqueta: 'Anticipación de alertas', ruta: '/notificaciones/configuracion-de-anticipacion' },
  { etiqueta: 'Roles', ruta: '/seguridad/roles' },
  { etiqueta: 'Bitácora', ruta: '/seguridad/bitacora' },
  { etiqueta: 'Mapeo de identidad', ruta: '/asistencia/mapeo-de-identidad' },
  { etiqueta: 'Bibliotecas', ruta: '/biblioteca' },
  { etiqueta: 'Solicitudes de firma', ruta: '/firma/solicitudes' },
  // El administrador también es empleado: confirma asistencia y presenta inducciones (DEC-205).
  { etiqueta: 'Mis capacitaciones', ruta: '/mis-capacitaciones' },
];
const ENTRADAS_EMPLEADO: readonly EntradaDeNavegacion[] = [
  { etiqueta: 'Mi ficha', ruta: '/mi-ficha' },
  { etiqueta: 'Notificaciones', ruta: '/notificaciones' },
  { etiqueta: 'Radicar ausentismo', ruta: '/mi-ficha/radicar-ausentismo' },
  { etiqueta: 'Mis firmas', ruta: '/mi-ficha/mis-firmas' },
  { etiqueta: 'Mis capacitaciones', ruta: '/mis-capacitaciones' },
];

/**
 * Armazón de navegación de la aplicación autenticada (DEC-115): barra lateral
 * en pantallas anchas, encabezado oscuro + barra inferior por debajo de
 * 768 px (DEC-103, DEC-104). Es el primer armazón de navegación real de la
 * aplicación — hasta esta tanda `App` era un `<router-outlet>` suelto y cada
 * pantalla ponía su propio enlace de vuelta; no había ni un botón de cerrar
 * sesión fuera de `/inicio`.
 *
 * Vive fuera de `paginas/`: no pertenece a ningún caso de uso, lo comparten
 * todos. Las pantallas de acceso (inicio de sesión, recuperar, cambio
 * obligatorio) quedan fuera de este armazón a propósito: son pre-sesión o de
 * sesión restringida, y un menú de navegación ahí no llevaría a ninguna parte.
 */
@Component({
  selector: 'recuca-armazon',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './armazon.html',
  styleUrl: './armazon.scss',
})
export class Armazon implements OnInit {
  private readonly autenticacion = inject(Autenticacion);
  private readonly router = inject(Router);
  private readonly notificaciones = inject(Notificaciones);

  readonly sesion = this.autenticacion.sesion;

  readonly entradas = computed<readonly EntradaDeNavegacion[]>(() =>
    this.autenticacion.rol() === 'ADMINISTRADOR' ? ENTRADAS_ADMINISTRADOR : ENTRADAS_EMPLEADO,
  );

  /** CU-120 FA-03 · el indicador de pendientes, visible en todas las pantallas. */
  readonly contadorNoLeidas = this.notificaciones.contadorNoLeidas;

  ngOnInit(): void {
    this.notificaciones.refrescarContador();
  }

  salir(): void {
    this.autenticacion.cerrarSesion().subscribe({
      next: () => void this.router.navigate(['/acceso']),
      error: () => {
        this.autenticacion.olvidar();
        void this.router.navigate(['/acceso']);
      },
    });
  }
}
