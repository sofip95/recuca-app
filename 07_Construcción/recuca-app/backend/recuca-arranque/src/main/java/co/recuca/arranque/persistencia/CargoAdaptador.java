package co.recuca.arranque.persistencia;

import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.dominio.Cargo;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.EstadoDeCatalogo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class CargoAdaptador implements CargoRepositorio {

    private final CargoJpa jpa;
    private final JdbcTemplate jdbc;

    public CargoAdaptador(CargoJpa jpa, JdbcTemplate jdbc) {
        this.jpa = jpa;
        this.jdbc = jdbc;
    }

    @Override
    public Cargo guardar(Cargo cargo) {
        CargoEntidad e = cargo.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(CargoEntidad::new);
        e.setNombre(cargo.nombre());
        e.setAreaDependencia(cargo.areaDependencia());
        e.setEstado(cargo.estado().name());
        // saveAndFlush, no save: sin el vaciado, la violación de uq_cargo_nombre
        // no saldría aquí sino al cerrar la transacción, fuera del manejador que
        // sabe traducirla (CU-131 FE-01).
        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Cargo> porId(CargoId id) {
        return jpa.findById(id.valor()).map(this::aDominio);
    }

    /**
     * CU-131 paso 2 · el catálogo con su uso.
     *
     * <p>El conteo de empleados se resuelve con una subconsulta y no cargando las
     * fichas: la pantalla necesita un número. Es {@code LEFT JOIN} implícito por
     * subconsulta correlacionada para que un cargo sin empleados aparezca con 0 y
     * no desaparezca del listado.</p>
     */
    @Override
    @Transactional(readOnly = true)
    public List<ResumenDeCargo> listarConUso() {
        return jdbc.query("""
                SELECT c.id, c.nombre::text AS nombre, c.area_dependencia, c.estado,
                       (SELECT count(*) FROM empleados.empleado e WHERE e.cargo_id = c.id) AS asignados
                  FROM empleados.cargo c
                 ORDER BY c.estado, c.nombre
                """,
                (rs, fila) -> new ResumenDeCargo(
                        CargoId.de(rs.getLong("id")),
                        rs.getString("nombre"),
                        rs.getString("area_dependencia"),
                        rs.getString("estado"),
                        rs.getLong("asignados")));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cargo> activos() {
        return jpa.activosOrdenados().stream().map(this::aDominio).toList();
    }

    private Cargo aDominio(CargoEntidad e) {
        return Cargo.rehidratar(
                CargoId.de(e.getId()),
                e.getNombre(),
                e.getAreaDependencia(),
                EstadoDeCatalogo.valueOf(e.getEstado()));
    }
}
