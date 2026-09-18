/**
 * Sube al principio del contenido tras un envío, para que el aviso de
 * resultado o de error quede a la vista.
 *
 * **Existe porque `window.scrollTo` dejó de funcionar el 18 de septiembre de
 * 2026.** Al corregir el defecto de la barra inferior de DEC-104, el armazón
 * pasó a tener altura definida con `overflow: hidden`, de modo que la página
 * ya no se desplaza: lo que se desplaza es `.armazon__contenido`. Las siete
 * pantallas que llamaban a `window.scrollTo({ top: 0 })` después de guardar
 * seguían compilando y seguían sin lanzar ningún error —simplemente no hacían
 * nada—, y el usuario se quedaba mirando la mitad del formulario sin ver si
 * su cambio se aplicó o falló. Es el tipo de fallo mudo que este proyecto
 * viene persiguiendo desde CU-007.
 *
 * Se localiza el contenedor por su clase y no por una referencia inyectada
 * porque quien llama es una ruta hija: no tiene acceso al componente padre, y
 * pasarle el contenedor por un servicio habría sido más maquinaria de la que
 * un `scrollTo` merece.
 *
 * El respaldo a `window` no es decorativo: las tres pantallas de acceso
 * (CU-001, CU-128, CU-129) viven **fuera** del armazón a propósito (DEC-115),
 * así que ahí no existe `.armazon__contenido` y la página sí se desplaza.
 */
export function subirAlPrincipio(): void {
  const contenido = document.querySelector('.armazon__contenido');
  if (contenido) {
    contenido.scrollTo({ top: 0, behavior: 'smooth' });
    return;
  }
  window.scrollTo({ top: 0, behavior: 'smooth' });
}
