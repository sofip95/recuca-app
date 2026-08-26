package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.seguridad.dominio.ContrasenaEnClaro;

/**
 * Contraste contra listas de contraseñas filtradas (RF-USR-08).
 *
 * <p>La implementación que consulte un servicio externo debe usar k-anonimato
 * —enviar solo el prefijo del hash, nunca la contraseña ni su hash completo—.
 * Enviar la contraseña a un tercero para preguntar si es segura es un modo
 * eficaz de que deje de serlo.</p>
 */
public interface ListaDeContrasenasComprometidas {
    boolean estaComprometida(ContrasenaEnClaro contrasena);
}
