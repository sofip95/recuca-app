package co.recuca.seguridad.dominio;

/**
 * PRINCIPAL es la cuenta ordinaria —de un empleado o del administrador—;
 * RESPALDO es la cuenta sellada de recuperación que custodia la gerencia
 * (RF-USR-14, RF-USR-16, DEC-025).
 */
public enum TipoCuenta { PRINCIPAL, RESPALDO }
