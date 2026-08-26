# Frontend — pendiente

Aquí va la aplicación Angular 22 (DEC-041). Todavía no está creada: esta entrega
cubre el backend y las migraciones.

## Cuando toque crearla

```bash
npm install -g @angular/cli@22
cd frontend
ng new recuca-web --routing --style=scss --standalone
npm install ag-grid-angular ag-grid-community      # licencia MIT (DEC-041)
```

## Dos cosas que conviene fijar antes de escribir la primera pantalla

**El token de sesión no va en `localStorage`.** Cualquier script inyectado en la
página puede leerlo de ahí. Va en memoria del servicio de autenticación, y la
sesión se recupera al recargar volviendo a pedir credenciales. Es menos cómodo y
es lo que corresponde a un sistema que maneja datos de salud bajo la Ley 1581.

**La sesión restringida se respeta también en el cliente.** Cuando
`POST /api/seguridad/sesiones` responde con `debeCambiarContrasena: true`, la
aplicación debe llevar al usuario a la pantalla de cambio y no ofrecer ninguna
otra. El servidor ya rechaza el resto (RN-20), pero una interfaz que muestre
menús que fallan al pulsarlos es una interfaz rota.
