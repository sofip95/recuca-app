package co.recuca.compartido.dominio;

/** Regla de negocio incumplida que el usuario puede corregir reintentando de otro modo. */
public class ReglaDeNegocioViolada extends ErrorDeDominio {
    public ReglaDeNegocioViolada(String codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
