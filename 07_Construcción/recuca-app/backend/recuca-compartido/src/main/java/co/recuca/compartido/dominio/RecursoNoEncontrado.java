package co.recuca.compartido.dominio;

/** La entidad referida no existe. */
public class RecursoNoEncontrado extends ErrorDeDominio {
    public RecursoNoEncontrado(String mensaje) {
        super("RECURSO_NO_ENCONTRADO", mensaje);
    }
}
