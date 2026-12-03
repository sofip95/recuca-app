package co.recuca.documental.dominio;

/**
 * Estado de la vista de un documento (CU-026, RN-19).
 *
 * <p>{@code RETIRADO_DE_VISTA} es eliminación lógica: el archivo, sus
 * versiones y su auditoría se conservan y siguen siendo consulta del
 * administrador (CU-028 FA-01). No existe un tercer estado «eliminado».</p>
 */
public enum EstadoDelDocumento {
    VIGENTE,
    RETIRADO_DE_VISTA
}
