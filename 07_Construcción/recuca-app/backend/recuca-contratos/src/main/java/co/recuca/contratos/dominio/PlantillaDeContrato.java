package co.recuca.contratos.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.Objects;
import java.util.Optional;

/**
 * Una plantilla de contrato (CU-036, RF-CON-04, DEC-202).
 *
 * <p>El archivo no está aquí: cada carga produce una {@link VersionDePlantilla}
 * (FA-02), igual que {@code DocumentoEmpleado}/{@code VersionDocumento} en M03.
 * Este agregado es el nombre, el tipo de contrato al que aplica y el estado.
 * RN-19: no se elimina, solo se desactiva (FA-01, FE-02).</p>
 */
public final class PlantillaDeContrato {

    public enum Estado { ACTIVO, DESACTIVADO }

    private static final int MAXIMO_NOMBRE = 160;

    private final PlantillaContratoId id;
    private final String nombre;
    private final TipoContrato tipoAplicable;
    private Estado estado;

    private PlantillaDeContrato(PlantillaContratoId id, String nombre, TipoContrato tipoAplicable, Estado estado) {
        this.id = id;
        this.nombre = exigirNombre(nombre);
        this.tipoAplicable = Objects.requireNonNull(tipoAplicable, "El tipo de contrato es obligatorio (CU-036 paso 4)");
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
    }

    public static PlantillaDeContrato nueva(String nombre, TipoContrato tipoAplicable) {
        return new PlantillaDeContrato(null, nombre, tipoAplicable, Estado.ACTIVO);
    }

    public static PlantillaDeContrato rehidratar(PlantillaContratoId id, String nombre, TipoContrato tipoAplicable,
                                                Estado estado) {
        return new PlantillaDeContrato(Objects.requireNonNull(id, "Una plantilla rehidratada tiene identificador"),
                nombre, tipoAplicable, estado);
    }

    /** FA-01 · sale de las opciones de generación; los documentos ya generados no cambian. */
    public void desactivar() {
        if (estado == Estado.DESACTIVADO) {
            throw new ReglaDeNegocioViolada("PLANTILLA_YA_DESACTIVADA", "La plantilla ya está desactivada.");
        }
        this.estado = Estado.DESACTIVADO;
    }

    /** CU-034 paso 2 · solo una plantilla activa del mismo tipo del contrato se ofrece. */
    public void exigirUsablePara(TipoContrato tipoDelContrato) {
        if (estado != Estado.ACTIVO) {
            throw new ReglaDeNegocioViolada("PLANTILLA_DESACTIVADA",
                    "La plantilla «" + nombre + "» está desactivada; no se pueden generar documentos con ella.");
        }
        if (tipoAplicable != tipoDelContrato) {
            throw new ReglaDeNegocioViolada("PLANTILLA_DE_OTRO_TIPO",
                    "La plantilla «" + nombre + "» es para otro tipo de contrato.");
        }
    }

    private static String exigirNombre(String valor) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO", "El nombre de la plantilla es obligatorio.");
        }
        if (limpio.length() > MAXIMO_NOMBRE) {
            throw new ReglaDeNegocioViolada("CAMPO_DEMASIADO_LARGO",
                    "El nombre de la plantilla no puede superar los " + MAXIMO_NOMBRE + " caracteres.");
        }
        return limpio;
    }

    public Optional<PlantillaContratoId> id() { return Optional.ofNullable(id); }
    public String nombre()                    { return nombre; }
    public TipoContrato tipoAplicable()       { return tipoAplicable; }
    public Estado estado()                    { return estado; }
    public boolean estaActiva()               { return estado == Estado.ACTIVO; }
}
