import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Autenticacion } from '../../nucleo/autenticacion';

/**
 * Marcador de posición de la pantalla inicial del administrador.
 *
 * Existe para que las guardas tengan a dónde llevar y para comprobar de punta a
 * punta el flujo de acceso. La pantalla real es el listado de empleados
 * (CU-016), que se construye a continuación.
 *
 * Ya no lleva su propio botón de cerrar sesión: lo ofrece el armazón
 * (`compartido/armazon/`, DEC-115) en toda pantalla autenticada, y repetirlo
 * aquí sería la misma acción con dos disparadores que mantener sincronizados.
 */
@Component({
  selector: 'recuca-inicio',
  imports: [RouterLink],
  template: `
    <main style="padding: var(--e-2xl); max-width: 720px;">
      <h1 class="t1">Sesión iniciada</h1>
      <p class="cuerpo secundario">
        {{ sesion()?.correo }} · rol {{ sesion()?.rol }} · sesión {{ sesion()?.tipoSesion }}
      </p>
      <a class="boton boton--primario" routerLink="/empleados">Listado de empleados (CU-016)</a>
    </main>
  `,
})
export class Inicio {
  readonly sesion = inject(Autenticacion).sesion;
}
