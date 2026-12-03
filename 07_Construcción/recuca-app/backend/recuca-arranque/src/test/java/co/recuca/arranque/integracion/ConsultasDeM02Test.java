package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.empleados.aplicacion.casodeuso.BuscarEmpleados;
import co.recuca.empleados.aplicacion.casodeuso.ConsultarFichaDeEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.EstadoDelPeriodo;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.PeriodoLaboral;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CU-016, CU-018, CU-009 y CU-010 contra PostgreSQL real.
 *
 * <p>Lo que aquí se prueba no se puede probar de otra forma. RN-04 —«el listado
 * por defecto excluye a los retirados»— es una condición de un {@code WHERE};
 * los cuatro datos derivados de RN-21 los resuelve una vista; la búsqueda por
 * cédula insensible a mayúsculas es una propiedad de {@code citext}; y la
 * separación entre el periodo vigente y los cerrados depende de que la consulta
 * los traiga bien. Ninguna de las cuatro existe en el código Java.</p>
 *
 * <p>El escenario es deliberadamente incómodo: dos áreas, dos cargos, dos turnos,
 * un empleado retirado y un homónimo. Un escenario cómodo —tres empleados
 * idénticos salvo el nombre— dejaría pasar un filtro que no filtra.</p>
 */
@DisplayName("M02 · CU-016, CU-018, CU-009 y CU-010")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ConsultasDeM02Test extends BaseDeDatosDePruebas {

    @Autowired private RegistrarEmpleado registrar;
    @Autowired private BuscarEmpleados buscar;
    @Autowired private ConsultarFichaDeEmpleado consultar;
    @Autowired private EmpleadoRepositorio empleados;
    @Autowired private PeriodoLaboralRepositorio periodos;
    @Autowired private JdbcTemplate jdbc;

    private static final ActorDeLaOperacion ACTOR = ActorDeLaOperacion.SISTEMA;

    private long cargoCocina;
    private long cargoServicio;
    private long turnoManana;
    private long turnoNoche;

    /**
     * El escenario: cuatro empleados, dos cargos en áreas distintas y dos turnos.
     *
     * <p>Dos de ellos se llaman igual —«Ana Restrepo»— porque RN-01 admite
     * homónimos y la búsqueda por nombre tiene que devolver a los dos. Uno queda
     * retirado, para que RN-04 y CU-018 tengan sobre qué comprobarse.</p>
     */
    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Cocinero', 'Producción', 'ACTIVO')");
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Mesero', 'Servicio al cliente', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Mañana', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Noche', 2, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);

        cargoCocina = idDeCargo("Cocinero");
        cargoServicio = idDeCargo("Mesero");
        turnoManana = idDeTurno("Mañana");
        turnoNoche = idDeTurno("Noche");

        alta("9001", "Ana", "Restrepo", "ana.restrepo@recuca.com", cargoCocina, turnoManana);
        alta("9002", "Ana", "Restrepo", "ana.restrepo2@recuca.com", cargoServicio, turnoNoche);
        alta("9003", "Bruno", "Zapata", "bruno.zapata@recuca.com", cargoServicio, turnoManana);
        alta("9004", "Carla", "Ortiz", "carla.ortiz@recuca.com", cargoCocina, turnoNoche);

        retirar(idDe("9004"));
    }

    @AfterAll
    void limpiar() {
        jdbc.update("DELETE FROM compartido.registro_auditoria WHERE entidad_tipo = 'empleado'");
        jdbc.update("DELETE FROM empleados.periodo_laboral");
        jdbc.update("DELETE FROM empleados.empleado");
        jdbc.update("DELETE FROM empleados.cargo");
        jdbc.update("""
                DELETE FROM empleados.elemento_catalogo e USING empleados.catalogo_parametrico p
                 WHERE p.id = e.catalogo_parametrico_id AND p.codigo = 'TURNO'
                """);
    }

    // ------------------------------------------------------------------
    // CU-016
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("CU-016 criterio 1 · el listado por defecto excluye a los retirados (RN-04)")
    void porDefectoSoloActivos() {
        var pagina = buscar.ejecutar(ConsultaDeEmpleados.Criterios.porOmision());

        assertThat(pagina.total()).isEqualTo(3);
        assertThat(pagina.contenido()).extracting(ConsultaDeEmpleados.FilaDeEmpleado::numeroDocumento)
                .containsExactlyInAnyOrder("9001", "9002", "9003")
                .doesNotContain("9004");
    }

    @Test @Order(2)
    @DisplayName("CU-016 criterio 3 · la búsqueda por cédula devuelve a lo sumo un resultado (RN-01)")
    void busquedaPorCedula() {
        var pagina = buscar.ejecutar(criterios("9001", null, null, null, false));

        assertThat(pagina.total()).isEqualTo(1);
        assertThat(pagina.contenido().get(0).nombres()).isEqualTo("Ana");
        assertThat(pagina.contenido().get(0).cargo()).isEqualTo("Cocinero");
        // El área sale del cargo, no de la ficha (RN-21, DEC-021).
        assertThat(pagina.contenido().get(0).areaDependencia()).isEqualTo("Producción");
    }

    @Test @Order(3)
    @DisplayName("RN-01 · los homónimos existen y la búsqueda por nombre devuelve a los dos")
    void busquedaPorNombreDevuelveHomonimos() {
        var pagina = buscar.ejecutar(criterios("restrepo", null, null, null, false));

        assertThat(pagina.total()).isEqualTo(2);
        assertThat(pagina.contenido()).extracting(ConsultaDeEmpleados.FilaDeEmpleado::numeroDocumento)
                .containsExactlyInAnyOrder("9001", "9002");
    }

    @Test @Order(4)
    @DisplayName("la búsqueda por nombre es insensible a mayúsculas y admite fragmentos")
    void busquedaParcial() {
        assertThat(buscar.ejecutar(criterios("ZAPA", null, null, null, false)).total()).isEqualTo(1);
        assertThat(buscar.ejecutar(criterios("bruno", null, null, null, false)).total()).isEqualTo(1);
    }

    @Test @Order(4)
    @DisplayName("DEC-199 · el nombre completo se encuentra escrito en cualquier orden (nombres apellidos o apellidos nombres)")
    void busquedaPorNombreCompletoEnAmbosOrdenes() {
        assertThat(buscar.ejecutar(criterios("Bruno Zapata", null, null, null, false)).total()).isEqualTo(1);
        assertThat(buscar.ejecutar(criterios("zapata bruno", null, null, null, false)).total()).isEqualTo(1);
    }

    @Test @Order(5)
    @DisplayName("los comodines que escriba el usuario se escapan y no devuelven a todo el mundo")
    void losComodinesSeEscapan() {
        // Sin escapar, «%» se interpretaría como «cualquier cosa» y la búsqueda
        // devolvería la nómina entera. El usuario que teclea un porcentaje está
        // buscando un porcentaje.
        assertThat(buscar.ejecutar(criterios("%", null, null, null, false)).total()).isZero();
        assertThat(buscar.ejecutar(criterios("_", null, null, null, false)).total()).isZero();
    }

    @Test @Order(6)
    @DisplayName("CU-016 criterio 4 · los filtros son combinables entre sí")
    void filtrosCombinables() {
        // Cargo solo: dos meseros, uno de ellos retirado, de modo que sale uno.
        assertThat(buscar.ejecutar(criterios(null, cargoServicio, null, null, false)).total())
                .isEqualTo(2);
        // Turno solo.
        assertThat(buscar.ejecutar(criterios(null, null, turnoManana, null, false)).total())
                .isEqualTo(2);
        // Los dos a la vez: solo Bruno es mesero del turno de la mañana.
        var combinado = buscar.ejecutar(criterios(null, cargoServicio, turnoManana, null, false));
        assertThat(combinado.total()).isEqualTo(1);
        assertThat(combinado.contenido().get(0).apellidos()).isEqualTo("Zapata");
    }

    @Test @Order(7)
    @DisplayName("RN-21 · el filtro por área opera sobre el área del cargo")
    void filtroPorArea() {
        var porArea = buscar.ejecutar(criterios(null, null, null, "Servicio al cliente", false));

        assertThat(porArea.total()).isEqualTo(2);
        assertThat(porArea.contenido()).allSatisfy(
                f -> assertThat(f.areaDependencia()).isEqualTo("Servicio al cliente"));

        // Y las áreas del filtro salen del catálogo de cargos, no de los empleados:
        // un área recién creada debe poder filtrarse antes de que alguien la ocupe.
        assertThat(buscar.areasParaFiltrar())
                .containsExactlyInAnyOrder("Producción", "Servicio al cliente");
    }

    @Test @Order(8)
    @DisplayName("CU-016 FE-01 · sin resultados devuelve una página vacía, no un error")
    void sinResultados() {
        var pagina = buscar.ejecutar(criterios("no-existe-nadie-asi", null, null, null, false));

        assertThat(pagina.vacia()).isTrue();
        assertThat(pagina.total()).isZero();
        assertThat(pagina.paginas()).isZero();
    }

    @Test @Order(9)
    @DisplayName("la paginación reporta el total completo, no el de la página")
    void paginacion() {
        var primera = buscar.ejecutar(new ConsultaDeEmpleados.Criterios(
                null, null, null, null, null, false, 0, 2));

        assertThat(primera.contenido()).hasSize(2);
        assertThat(primera.total()).isEqualTo(3);      // el total, no lo que cabe
        assertThat(primera.paginas()).isEqualTo(2);

        var segunda = buscar.ejecutar(new ConsultaDeEmpleados.Criterios(
                null, null, null, null, null, false, 1, 2));
        assertThat(segunda.contenido()).hasSize(1);
        // Sin solapamiento entre páginas: el orden incluye el identificador como
        // desempate, porque dos homónimos con el mismo apellido y nombre tendrían
        // un orden indefinido y podrían repetirse o perderse entre páginas.
        assertThat(segunda.contenido().get(0).numeroDocumento())
                .isNotIn(primera.contenido().stream()
                        .map(ConsultaDeEmpleados.FilaDeEmpleado::numeroDocumento).toList());
    }

    // ------------------------------------------------------------------
    // CU-018
    // ------------------------------------------------------------------

    @Test @Order(10)
    @DisplayName("CU-018 criterio 2 · la consulta histórica añade a los retirados, diferenciados")
    void consultaHistorica() {
        var pagina = buscar.ejecutar(criterios(null, null, null, null, true));

        assertThat(pagina.total()).isEqualTo(4);

        var retirada = pagina.contenido().stream()
                .filter(ConsultaDeEmpleados.FilaDeEmpleado::estaRetirado).findFirst().orElseThrow();
        assertThat(retirada.numeroDocumento()).isEqualTo("9004");
        // Lo que la diferencia no es una bandera de la interfaz sino el dato: la
        // fila trae fecha y motivo del retiro, que un activo no tiene.
        assertThat(retirada.fechaRetiro()).isNotNull();
        assertThat(retirada.motivoRetiro()).isEqualTo("RENUNCIA");
        assertThat(retirada.fechaIngreso()).isNotNull();

        assertThat(pagina.contenido()).filteredOn(f -> !f.estaRetirado())
                .allSatisfy(f -> assertThat(f.fechaRetiro()).isNull());
    }

    // ------------------------------------------------------------------
    // CU-009
    // ------------------------------------------------------------------

    @Test @Order(20)
    @DisplayName("CU-009 criterio 1 · la ficha trae los campos del Anexo D y los cuatro derivados")
    void fichaCompleta() {
        ConsultarFichaDeEmpleado.Ficha ficha = consultar.completa(idDe("9001"));

        assertThat(ficha.empleado().identidad().nombres()).isEqualTo("Ana");
        assertThat(ficha.empleado().documento().numero()).isEqualTo("9001");
        assertThat(ficha.empleado().perfilSocial().ciudadResidencia()).isEqualTo("Medellín");

        // Los derivados salen de reportes.v_ficha_empleado, no de la ficha (RN-21).
        assertThat(ficha.derivados()).isNotNull();
        assertThat(ficha.derivados().cargo()).isEqualTo("Cocinero");
        assertThat(ficha.derivados().areaDependencia()).isEqualTo("Producción");
        assertThat(ficha.derivados().fechaIngreso()).isNotNull();
        assertThat(ficha.derivados().tipoContratoVigente()).isNull();   // M04 no construido
        assertThat(ficha.derivados().edad()).isEqualTo(ficha.edad());   // la vista y el dominio coinciden

        assertThat(ficha.editable()).isTrue();
        assertThat(ficha.vinculoVigente()).isPresent();
        assertThat(ficha.periodosCerrados()).isEmpty();
        // Sin cuenta de acceso, que es un estado válido y frecuente (DEC-017).
        assertThat(ficha.cuenta()).isNull();
        // Vacía desde DEC-205: M09, el último bloque pendiente, ya está construido.
        assertThat(ficha.bloquesPendientesDeConstruir()).isEmpty();
    }

    @Test @Order(21)
    @DisplayName("CU-009 FA-01 y criterio 2 · la ficha de un retirado no es editable")
    void fichaDeRetirado() {
        ConsultarFichaDeEmpleado.Ficha ficha = consultar.completa(idDe("9004"));

        assertThat(ficha.editable()).isFalse();
        assertThat(ficha.vinculoVigente()).isEmpty();
        assertThat(ficha.periodosCerrados()).hasSize(1);
        assertThat(ficha.periodosCerrados().get(0).motivoRetiro()).contains(MotivoDeRetiro.RENUNCIA);
    }

    @Test @Order(22)
    @DisplayName("CU-009 criterio 3 y RN-13 · el periodo anterior no se mezcla con el vigente")
    void periodosSinMezclar() {
        EmpleadoId id = idDe("9004");

        // El reingreso llega con CU-127; aquí se ejercita lo que dejará: un
        // empleado con un vínculo cerrado y otro vigente.
        Empleado e = empleados.porId(id).orElseThrow();
        e.reintegrar();
        empleados.guardar(e);
        LocalDate reingreso = periodos.de(id).get(0).fechaInicio().plusMonths(2);
        periodos.guardar(PeriodoLaboral.abrir(id, 2, reingreso), id);

        ConsultarFichaDeEmpleado.Ficha ficha = consultar.completa(id);

        assertThat(ficha.vinculoVigente()).isPresent()
                .get().extracting(PeriodoLaboral::numeroVinculo).isEqualTo(2);
        assertThat(ficha.periodosCerrados()).hasSize(1);
        assertThat(ficha.periodosCerrados().get(0).numeroVinculo()).isEqualTo(1);
        assertThat(ficha.periodosCerrados().get(0).estado()).isEqualTo(EstadoDelPeriodo.CERRADO);
        assertThat(ficha.editable()).isTrue();       // vuelve a estar activo

        // Y la fecha de ingreso derivada es la del vínculo NUEVO, no la del
        // anterior: es lo que RN-13 significa en la práctica.
        assertThat(ficha.derivados().fechaIngreso()).isEqualTo(reingreso);
    }

    @Test @Order(23)
    @DisplayName("CU-009 paso 3 · la ficha muestra el estado de la cuenta de acceso")
    void fichaConCuenta() {
        EmpleadoId id = idDe("9001");
        jdbc.update("""
                INSERT INTO seguridad.cuenta_acceso
                    (empleado_id, identificador_acceso, contrasena_hash, rol, primer_ingreso_en)
                VALUES (?, 'ana.restrepo@recuca.com', '{noop}x', 'EMPLEADO', now())
                """, id.valor());

        ConsultarFichaDeEmpleado.Ficha ficha = consultar.completa(id);

        assertThat(ficha.cuenta()).isNotNull();
        assertThat(ficha.cuenta().estado()).isEqualTo("HABILITADA");
        assertThat(ficha.cuenta().yaInicioSesion()).isTrue();

        jdbc.update("DELETE FROM seguridad.cuenta_acceso WHERE empleado_id = ?", id.valor());
    }

    @Test @Order(24)
    @DisplayName("CU-009 FE-01 · un empleado inexistente no devuelve una ficha vacía")
    void fichaInexistente() {
        assertThatThrownBy(() -> consultar.completa(EmpleadoId.de(999_999)))
                .isInstanceOf(RecursoNoEncontrado.class);
    }

    // ------------------------------------------------------------------
    // CU-010
    // ------------------------------------------------------------------

    @Test @Order(30)
    @DisplayName("CU-010 · el empleado ve sus datos de registro, su cargo y su fecha de ingreso")
    void fichaPropia() {
        ConsultarFichaDeEmpleado.FichaPropia propia = consultar.propia(idDe("9003"));

        assertThat(propia.empleado().identidad().nombres()).isEqualTo("Bruno");
        assertThat(propia.cargo()).isEqualTo("Mesero");
        assertThat(propia.areaDependencia()).isEqualTo("Servicio al cliente");
        assertThat(propia.fechaIngreso()).isNotNull();
        assertThat(propia.edad()).isPositive();
    }

    @Test @Order(31)
    @DisplayName("RN-09 · la ficha propia no es la del administrador con campos ocultos")
    void laFichaPropiaEsOtroTipo() {
        // La comprobación de RN-09 no puede ser «este campo viene nulo», porque un
        // nulo se rellena sin querer. Es que el tipo no tiene dónde ponerlo: no
        // existe un accesor de periodos anteriores, de estado de la cuenta ni de
        // bloques de procesos en FichaPropia, y añadirlo sería una decisión
        // visible en una revisión, no un descuido.
        var metodos = java.util.Arrays.stream(
                        ConsultarFichaDeEmpleado.FichaPropia.class.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName).toList();

        assertThat(metodos).containsExactlyInAnyOrder(
                "empleado", "edad", "cargo", "areaDependencia", "fechaIngreso");
        assertThat(metodos).doesNotContain("periodosCerrados", "cuenta", "periodoVigente",
                "bloquesPendientesDeConstruir", "editable");
    }

    // ------------------------------------------------------------------
    // Soporte
    // ------------------------------------------------------------------

    private ConsultaDeEmpleados.Criterios criterios(String busqueda, Long cargo, Long turno,
                                                    String area, boolean incluirRetirados) {
        return new ConsultaDeEmpleados.Criterios(
                busqueda,
                cargo == null ? null : CargoId.de(cargo),
                area,
                turno == null ? null : ElementoId.de(turno),
                null, incluirRetirados, 0, 50);
    }

    private void alta(String cedula, String nombres, String apellidos, String correo,
                      long cargo, long turno) {
        registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2010, 1, 20)),
                new DatosDeLaFicha(
                        new Identidad(nombres, apellidos, LocalDate.of(1993, 7, 8), correo,
                                "3001234567"),
                        new DatosMedicosYDeEmergencia(GrupoSanguineo.O_POSITIVO, "Contacto",
                                "3009998877", "Madre"),
                        new DatosLaborales(CargoId.de(cargo), ElementoId.de(turno),
                                new BigDecimal("1600000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                        new PerfilSocial(
                                ElementoId.de(elementoDe("GENERO")),
                                ElementoId.de(elementoDe("ETNIA")),
                                ElementoId.de(elementoDe("DISCAPACIDAD")),
                                ElementoId.de(elementoDe("ESTADO_CIVIL")),
                                ElementoId.de(elementoDe("TIPO_VIVIENDA")),
                                ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                                ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")),
                                null, "Medellín", null, 0, null, false),
                        InformacionDeVida.VACIA, Tallas.VACIAS),
                LocalDate.of(2026, 1, 15), ACTOR);
    }

    /** Lo que hará CU-017; aquí se ejercita sobre los mismos agregados. */
    private void retirar(EmpleadoId id) {
        Empleado e = empleados.porId(id).orElseThrow();
        e.retirar();
        empleados.guardar(e);
        PeriodoLaboral vigente = periodos.vigenteDe(id).orElseThrow();
        vigente.cerrar(vigente.fechaInicio().plusMonths(3), MotivoDeRetiro.RENUNCIA, null);
        periodos.guardar(vigente, id);
    }

    private EmpleadoId idDe(String cedula) {
        return EmpleadoId.de(jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Long.class, cedula));
    }

    private long idDeCargo(String nombre) {
        return jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = ?::citext", Long.class, nombre);
    }

    private long idDeTurno(String nombre) {
        return jdbc.queryForObject("""
                SELECT e.id FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = 'TURNO' AND e.nombre = ?::citext
                """, Long.class, nombre);
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }
}
