package co.recuca.novedades.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Un soporte documental de una novedad de ausentismo (CU-043, RF-AUS-04).
 *
 * <p>Mismo patrón que {@code VersionDocumento} de M03, simplificado: aquí no
 * hay origen ni solicitud que distinguir, solo el número de versión y el
 * archivo. Reemplazar un soporte no sobrescribe: crea una versión nueva y
 * dos vigentes a la vez es lo que {@code uq_soporte_novedad_vigente} impide
 * (RN-19).</p>
 */
public final class SoporteDeNovedad {

    private final SoporteDeNovedadId id;    // nulo mientras no se ha persistido
    private final NovedadId novedadId;
    private final int numero;
    private final ArchivoAlmacenado archivo;
    private final Instant fechaCarga;
    private final CuentaAccesoId cargadoPor;
    private final boolean vigente;

    private SoporteDeNovedad(SoporteDeNovedadId id, NovedadId novedadId, int numero, ArchivoAlmacenado archivo,
                             Instant fechaCarga, CuentaAccesoId cargadoPor, boolean vigente) {
        this.id = id;
        this.novedadId = Objects.requireNonNull(novedadId, "El soporte pertenece a una novedad");
        if (numero < 1) {
            throw new IllegalArgumentException("El número de versión empieza en 1");
        }
        this.numero = numero;
        this.archivo = Objects.requireNonNull(archivo, "El soporte necesita un archivo");
        this.fechaCarga = Objects.requireNonNull(fechaCarga, "Falta el instante de la carga");
        this.cargadoPor = cargadoPor;
        this.vigente = vigente;
    }

    /** CU-043 · primer soporte de una novedad que todavía no tenía ninguno. */
    public static SoporteDeNovedad primero(NovedadId novedadId, ArchivoAlmacenado archivo, Instant ahora,
                                           CuentaAccesoId cargadoPor) {
        return new SoporteDeNovedad(null, novedadId, 1, archivo, ahora, cargadoPor, true);
    }

    /** CU-043 FA-02 · versión siguiente, reemplazando la vigente sin sobrescribirla. */
    public static SoporteDeNovedad siguiente(NovedadId novedadId, int numeroAnterior, ArchivoAlmacenado archivo,
                                             Instant ahora, CuentaAccesoId cargadoPor) {
        return new SoporteDeNovedad(null, novedadId, numeroAnterior + 1, archivo, ahora, cargadoPor, true);
    }

    /** Reconstrucción desde la base; no revalida (DEC-157). */
    public static SoporteDeNovedad rehidratar(SoporteDeNovedadId id, NovedadId novedadId, int numero,
                                              ArchivoAlmacenado archivo, Instant fechaCarga, CuentaAccesoId cargadoPor,
                                              boolean vigente) {
        return new SoporteDeNovedad(Objects.requireNonNull(id, "Un soporte rehidratado tiene identificador"),
                novedadId, numero, archivo, fechaCarga, cargadoPor, vigente);
    }

    public Optional<SoporteDeNovedadId> id()  { return Optional.ofNullable(id); }
    public NovedadId novedadId()              { return novedadId; }
    public int numero()                       { return numero; }
    public ArchivoAlmacenado archivo()        { return archivo; }
    public Instant fechaCarga()               { return fechaCarga; }
    public Optional<CuentaAccesoId> cargadoPor() { return Optional.ofNullable(cargadoPor); }
    public boolean vigente()                  { return vigente; }

    @Override
    public String toString() {
        return "SoporteDeNovedad[" + (id == null ? "nuevo" : id) + " novedad=" + novedadId + " n=" + numero + "]";
    }
}
