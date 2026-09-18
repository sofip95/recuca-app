/**
 * Configuración por entorno.
 *
 * En desarrollo `baseApi` queda vacío y las peticiones salen a rutas relativas
 * (`/api/...`), que el proxy de `proxy.conf.json` reenvía al backend en el
 * 8080. Así el navegador nunca hace una petición entre orígenes distintos y no
 * hace falta CORS para trabajar.
 */
export const entorno = {
  produccion: false,
  baseApi: '',
};
