package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.Optional;

/**
 * Un cargo de la empresa (RF-EMP-11, CU-131).
 *
 * <h2>Por qué el cargo no es un catálogo paramétrico más</h2>
 *
 * <p>CU-132 resuelve nueve catálogos con un solo mecanismo genérico, y el cargo
 * se quedó fuera a propósito (DEC-024): además del nombre almacena el <b>área o
 * dependencia</b>, que RN-21 declara atributo del cargo y no del empleado, y lo
 * referencian la obligatoriedad documental condicionada (RN-10, RF-DOC-02), el
 * contrato, el profesiograma y la matriz de EPP. Un valor de catálogo genérico no
 * tendría dónde guardar el área ni a quién responder por esas referencias.</p>
 *
 * <h2>Lo que este agregado NO comprueba</h2>
 *
 * <p><b>La unicidad del nombre no se valida aquí.</b> La hace cumplir {@code
 * uq_cargo_nombre} sobre una columna {@code citext}, de modo que «Mesero» y
 * «mesero» chocan. Reimplementarlo en Java daría dos verdades —y la de Java sería
 * la peor, porque no vería las escrituras concurrentes— además de una condición
 * de carrera entre la comprobación y la inserción.</p>
 */
public final class Cargo {

    private final CargoId id;                 // nulo mientras no se ha persistido
    private String nombre;
    private String areaDependencia;
    private EstadoDeCatalogo estado;

    /** Constructor canónico: asigna sin validar. Quien valida es {@code nuevo}. */
    private Cargo(CargoId id, String nombre, String areaDependencia, EstadoDeCatalogo estado) {
        this.id = id;
        this.nombre = nombre;
        this.areaDependencia = areaDependencia;
        this.estado = estado;
    }

    /** Cargo nuevo, todavía sin identificador (CU-131 pasos 4 a 7). */
    public static Cargo nuevo(String nombre, String areaDependencia) {
        return new Cargo(null, exigirNombre(nombre), exigirArea(areaDependencia),
                EstadoDeCatalogo.ACTIVO);
    }

    /**
     * Reconstrucción desde la base.
     *
     * <p><b>No revalida</b>, y no es descuido. {@code cargo.nombre} es
     * {@code citext} <b>sin longitud máxima</b>, mientras que la validación de
     * entrada impone 120 caracteres. Si el guion de puesta en marcha o una
     * migración insertaran un nombre más largo, la base lo aceptaría sin
     * protestar; revalidar al leer haría que la pantalla entera de CU-131 dejara
     * de cargar por culpa de una sola fila. Un agregado no debe poder rechazar lo
     * que su propia tabla admite.</p>
     */
    public static Cargo rehidratar(CargoId id, String nombre, String areaDependencia,
                                   EstadoDeCatalogo estado) {
        return new Cargo(id, nombre, areaDependencia, estado);
    }

    /**
     * CU-131 FA-02 · renombrar.
     *
     * <p>Es el <b>mismo</b> cargo con otra denominación, de modo que el cambio se
     * propaga solo a todos los empleados que lo tienen asignado: la ficha guarda
     * el identificador, no el nombre. Quien quiera un cargo distinto crea uno
     * nuevo y desactiva este.</p>
     */
    public void renombrar(String nombreNuevo) {
        this.nombre = exigirNombre(nombreNuevo);
    }

    public void reubicar(String areaNueva) {
        this.areaDependencia = exigirArea(areaNueva);
    }

    /**
     * CU-131 FA-01 · desactivar.
     *
     * <p>Sale de las opciones de selección; los empleados que lo tienen asignado
     * lo conservan (RN-19). Desactivar dos veces no es un error: el resultado es
     * el mismo estado y rechazarlo obligaría a la interfaz a consultar antes.</p>
     */
    public void desactivar() {
        this.estado = EstadoDeCatalogo.DESACTIVADO;
    }

    public void reactivar() {
        this.estado = EstadoDeCatalogo.ACTIVO;
    }

    private static String exigirNombre(String valor) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            throw new ReglaDeNegocioViolada("CARGO_SIN_NOMBRE",
                    "El cargo debe tener un nombre.");
        }
        if (limpio.length() > 120) {
            throw new ReglaDeNegocioViolada("NOMBRE_DE_CARGO_DEMASIADO_LARGO",
                    "El nombre del cargo no puede superar los 120 caracteres.");
        }
        return limpio;
    }

    private static String exigirArea(String valor) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            // RN-21: el área es atributo del cargo y la ficha del empleado la
            // deriva de aquí. Un cargo sin área dejaría sin resolver ese campo
            // derivado en todos sus empleados.
            throw new ReglaDeNegocioViolada("CARGO_SIN_AREA",
                    "El cargo debe indicar su área o dependencia (RN-21).");
        }
        if (limpio.length() > 120) {
            throw new ReglaDeNegocioViolada("AREA_DEMASIADO_LARGA",
                    "El área o dependencia no puede superar los 120 caracteres.");
        }
        return limpio;
    }

    public Optional<CargoId> id()          { return Optional.ofNullable(id); }
    public String nombre()                 { return nombre; }
    public String areaDependencia()        { return areaDependencia; }
    public EstadoDeCatalogo estado()         { return estado; }
    public boolean esSeleccionable()       { return estado.esSeleccionable(); }

    @Override
    public String toString() {
        return "Cargo[id=" + id + ", nombre=" + nombre
                + ", area=" + areaDependencia + ", estado=" + estado + "]";
    }
}
