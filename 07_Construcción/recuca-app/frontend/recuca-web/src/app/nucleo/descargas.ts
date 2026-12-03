/**
 * Descarga de archivos generados por el servidor (CU-019).
 *
 * El token de sesión vive solo en memoria (DEC-108), así que un enlace
 * `<a href="/api/...">` no serviría: el navegador no enviaría la cabecera
 * `Authorization`. El archivo se pide con `HttpClient` —que sí la lleva— y se
 * entrega al navegador desde un `Blob`.
 */

export const NOMBRE_POR_OMISION = 'descarga';

/**
 * El nombre que el servidor puso en `Content-Disposition`
 * (`attachment; filename="perfil-sociodemografico-2026-09-21.xlsx"`).
 *
 * El servidor lo compone con la fecha y con si incluye retirados: un archivo con
 * datos sensibles que circula por correo tiene que decir de cuándo es sin
 * abrirlo (`EmpleadoControlador.perfilSociodemografico`). Se respeta tal cual.
 *
 * Solo se acepta un nombre de archivo plano: si llegara con separadores de ruta
 * se descarta y se usa el de reserva, porque el navegador lo escribiría en
 * disco con ese nombre.
 */
export function nombreDeArchivo(contentDisposition: string | null, reserva: string): string {
  if (!contentDisposition) return reserva;

  const codificado = /filename\*\s*=\s*UTF-8''([^;]+)/i.exec(contentDisposition);
  if (codificado) {
    try {
      return nombreSeguro(decodeURIComponent(codificado[1].trim()), reserva);
    } catch {
      // Una secuencia %XX mal formada: se cae al `filename` simple.
    }
  }

  const simple = /filename\s*=\s*"([^"]+)"/i.exec(contentDisposition)
    ?? /filename\s*=\s*([^;\s]+)/i.exec(contentDisposition);
  return simple ? nombreSeguro(simple[1].trim(), reserva) : reserva;
}

function nombreSeguro(nombre: string, reserva: string): string {
  if (nombre === '' || /[\\/]/.test(nombre)) return reserva;
  return nombre;
}

/** Entrega un archivo al navegador como una descarga. */
export function guardarArchivo(archivo: Blob, nombre: string): void {
  const url = URL.createObjectURL(archivo);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombre;
  enlace.style.display = 'none';
  document.body.appendChild(enlace);
  enlace.click();
  enlace.remove();
  // Liberar el objeto en el mismo turno cancelaría la descarga en algunos
  // navegadores; un instante después ya la tomaron.
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
