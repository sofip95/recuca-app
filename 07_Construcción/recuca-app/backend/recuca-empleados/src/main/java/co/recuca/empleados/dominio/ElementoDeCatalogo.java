package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.Optional;

/**
 * Un valor de un catálogo paramétrico (CU-132).
 *
 * <p>Los nueve catálogos comparten ciclo de vida, validaciones y reglas de
 * desactivación, y por eso comparten esta clase: especificarlos por separado
 * habría producido nueve implementaciones idénticas salvo en el rótulo, que es lo
 * que DEC-020 obliga a evitar.</p>
 *
 * <p><b>Un valor desactivado no desaparece de las fichas.</b> El empleado guarda
 * el identificador del elemento, no su nombre, de modo que desactivar lo retira
 * de las opciones de selección y no toca a nadie (CU-132 FA-01, RN-19). Es
 * también la razón de que renombrar se propague solo.</p>
 */
public final class ElementoDeCatalogo {

    private final ElementoId id;              // nulo mientras no se ha persistido
    private final CodigoDeCatalogo catalogo;
    private String nombre;
    private int orden;
    private final boolean esValorOficial;
    private EstadoDeCatalogo estado;

    /** Constructor canónico: asigna sin validar. Quien valida es {@code nuevo}. */
    private ElementoDeCatalogo(ElementoId id, CodigoDeCatalogo catalogo, String nombre,
                               int orden, boolean esValorOficial, EstadoDeCatalogo estado) {
        this.id = id;
        this.catalogo = catalogo;
        this.nombre = nombre;
        this.orden = orden;
        this.esValorOficial = esValorOficial;
        this.estado = estado;
    }

    /**
     * Valor nuevo creado por el administrador.
     *
     * <p>{@code esOficial} lo decide quien construye, a partir de
     * {@code catalogo_parametrico.es_clasificacion_oficial}: un valor añadido a
     * ETNIA hereda la condición de oficial de su catálogo, porque lo que FE-04
     * protege es la comparabilidad de la <b>clasificación</b>, no la procedencia
     * de cada valor suelto.</p>
     */
    public static ElementoDeCatalogo nuevo(CodigoDeCatalogo catalogo, String nombre,
                                           int orden, boolean esOficial) {
        return new ElementoDeCatalogo(null, catalogo, exigirNombre(nombre), exigirOrden(orden),
                esOficial, EstadoDeCatalogo.ACTIVO);
    }

    /**
     * Reconstrucción desde la base.
     *
     * <p><b>No revalida</b>, y no es descuido. {@code elemento_catalogo.nombre} es
     * {@code citext} sin longitud máxima, mientras que la validación de entrada
     * impone 120 caracteres. Si un guion de puesta en marcha o una migración
     * insertaran un nombre más largo, la base lo aceptaría; revalidar al leer
     * haría que la pantalla entera de CU-132 dejara de cargar por una sola fila.
     * Un agregado no debe poder rechazar lo que su propia tabla admite.</p>
     */
    public static ElementoDeCatalogo rehidratar(ElementoId id, CodigoDeCatalogo catalogo,
                                                String nombre, int orden,
                                                boolean esValorOficial, EstadoDeCatalogo estado) {
        return new ElementoDeCatalogo(id, catalogo, nombre, orden, esValorOficial, estado);
    }

    /** CU-132 FA-02 · renombrar. Mismo valor con otra denominación: se propaga solo. */
    public void renombrar(String nombreNuevo) {
        this.nombre = exigirNombre(nombreNuevo);
    }

    public void reordenar(int ordenNuevo) {
        this.orden = exigirOrden(ordenNuevo);
    }

    /** CU-132 FA-01 · desactivar. */
    public void desactivar() {
        this.estado = EstadoDeCatalogo.DESACTIVADO;
    }

    public void reactivar() {
        this.estado = EstadoDeCatalogo.ACTIVO;
    }

    /**
     * CU-132 FE-04 · ¿desactivar este valor merece una advertencia?
     *
     * <p>Devuelve verdadero, no lanza: la excepción bloquearía y FE-04 dice
     * expresamente que <b>no</b> bloquea. La advertencia viaja en la respuesta
     * para que el administrador decida sabiendo lo que hace.</p>
     *
     * <p><b>La condición la decide {@code esValorOficial}, que viene de la base</b>
     * —{@code elemento_catalogo.es_valor_oficial}, cargado desde el Anexo D y
     * protegido por {@code ck_catalogo_fuente}—, no una lista de códigos escrita
     * en Java. Tener aquí un {@code Set.of("ETNIA","DISCAPACIDAD","NIVEL_SISBEN")}
     * habría creado dos verdades: la pantalla de catálogos lee la columna y la
     * advertencia leería la constante, de modo que marcar un catálogo nuevo como
     * oficial por migración cambiaría una y no la otra.</p>
     */
    public boolean desactivarloDegradaUnaClasificacionOficial() {
        return esValorOficial;
    }

    private static String exigirNombre(String valor) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            throw new ReglaDeNegocioViolada("ELEMENTO_SIN_NOMBRE",
                    "El valor del catálogo debe tener un nombre.");
        }
        if (limpio.length() > 120) {
            throw new ReglaDeNegocioViolada("NOMBRE_DE_ELEMENTO_DEMASIADO_LARGO",
                    "El nombre del valor no puede superar los 120 caracteres.");
        }
        return limpio;
    }

    private static int exigirOrden(int valor) {
        if (valor < 0) {
            throw new ReglaDeNegocioViolada("ORDEN_NEGATIVO",
                    "El orden de presentación no puede ser negativo.");
        }
        if (valor > Short.MAX_VALUE) {
            // La columna es smallint: dejarlo pasar produciría un error de la base
            // con un mensaje mucho peor que este.
            throw new ReglaDeNegocioViolada("ORDEN_DEMASIADO_GRANDE",
                    "El orden de presentación no puede superar " + Short.MAX_VALUE + ".");
        }
        return valor;
    }

    public Optional<ElementoId> id()      { return Optional.ofNullable(id); }
    public CodigoDeCatalogo catalogo()    { return catalogo; }
    public String nombre()                { return nombre; }
    public int orden()                    { return orden; }
    public boolean esValorOficial()       { return esValorOficial; }
    public EstadoDeCatalogo estado()        { return estado; }
    public boolean esSeleccionable()      { return estado.esSeleccionable(); }

    @Override
    public String toString() {
        return "ElementoDeCatalogo[id=" + id + ", catalogo=" + catalogo
                + ", nombre=" + nombre + ", estado=" + estado + "]";
    }
}
