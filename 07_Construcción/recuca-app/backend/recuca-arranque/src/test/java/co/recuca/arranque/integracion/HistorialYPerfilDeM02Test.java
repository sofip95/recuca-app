package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.DescargarPerfilSociodemografico;
import co.recuca.empleados.aplicacion.casodeuso.EditarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarReingreso;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.aplicacion.puerto.PerfilSociodemografico;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import co.recuca.seguridad.aplicacion.casodeuso.ConsultarBitacora;
import co.recuca.seguridad.aplicacion.puerto.ConsultaDeBitacora;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CU-015 y CU-019 contra PostgreSQL real.
 *
 * <p>Los dos cierran M02 y los dos son lecturas, pero de naturalezas opuestas:
 * uno mira hacia dentro —el rastro de lo que le pasó a una persona— y el otro
 * saca datos fuera del sistema. De ahí que solo el segundo audite la operación
 * como tal, y que el primero audite <b>que alguien leyó</b> ese rastro.</p>
 */
@DisplayName("M02 · CU-015 historial y CU-019 perfil sociodemográfico")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HistorialYPerfilDeM02Test extends BaseDeDatosDePruebas {

    @Autowired private RegistrarEmpleado registrar;
    @Autowired private EditarEmpleado editar;
    @Autowired private RegistrarRetiro retirar;
    @Autowired private RegistrarReingreso reingresar;
    @Autowired private ConsultarBitacora bitacora;
    @Autowired private DescargarPerfilSociodemografico perfil;
    @Autowired private JdbcTemplate jdbc;

    private static final ActorDeLaOperacion ADMIN =
            ActorDeLaOperacion.de(null, "ADMINISTRADOR", false);

    private long cargoId;
    private long turnoId;
    private EmpleadoId conHistoria;   // editada, retirada y reingresada
    private EmpleadoId retirado;

    @BeforeAll
    void prepararElEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Analista de perfiles', 'Administración', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno de perfiles', 1, false
                  FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Analista de perfiles'::citext", Long.class);
        turnoId = elementoDe("TURNO");

        InformacionDeVida vida = new InformacionDeVida(
                "Fuma ocasionalmente", "45 minutos en bus", "Leer");

        conHistoria = registrar.ejecutar(documento("7711220011"),
                ficha("hilda.mora@recuca.com", "Hilda", "3001110000", vida),
                LocalDate.of(2026, 1, 15), ADMIN).empleado().id().orElseThrow();

        retirado = registrar.ejecutar(documento("7711220022"),
                ficha("omar.cano@recuca.com", "Omar", "3002220000", InformacionDeVida.VACIA),
                LocalDate.of(2026, 1, 15), ADMIN).empleado().id().orElseThrow();

        // Una edición, para que exista un asiento con valor anterior y nuevo.
        editar.ejecutar(conHistoria,
                ficha("hilda.mora@recuca.com", "Hilda", "3009998888", vida), ADMIN);

        // Retiro y reingreso, para tener dos periodos laborales (CU-015 FA-01).
        retirar.ejecutar(conHistoria, LocalDate.of(2026, 5, 31), MotivoDeRetiro.RENUNCIA,
                "Renuncia voluntaria", ADMIN);
        reingresar.ejecutar(conHistoria,
                ficha("hilda.mora@recuca.com", "Hilda", "3009998888", vida),
                LocalDate.of(2026, 7, 1), ADMIN);

        retirar.ejecutar(retirado, LocalDate.of(2026, 6, 30), MotivoDeRetiro.FIN_DE_CONTRATO,
                "Terminación del contrato", ADMIN);
    }

    @AfterAll
    void limpiar() {
        jdbc.update("DELETE FROM compartido.registro_auditoria");
        jdbc.update("DELETE FROM empleados.periodo_laboral");
        jdbc.update("DELETE FROM empleados.empleado");
        jdbc.update("DELETE FROM empleados.cargo");
        jdbc.update("""
                DELETE FROM empleados.elemento_catalogo e USING empleados.catalogo_parametrico p
                 WHERE p.id = e.catalogo_parametrico_id AND p.codigo = 'TURNO'
                """);
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }

    private DocumentoIdentidad documento(String cedula) {
        return new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1));
    }

    private DatosDeLaFicha ficha(String correo, String nombres, String celular, InformacionDeVida vida) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Mora", LocalDate.of(1991, 3, 20), correo, celular),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Rosa Mora",
                        "3004449999", "Madre"),
                new DatosLaborales(CargoId.de(cargoId), ElementoId.de(turnoId),
                        new BigDecimal("2100000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")),
                        ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")),
                        ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")),
                        ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")),
                        null, "Envigado", "Ingeniera", 2, null, true),
                vida, Tallas.VACIAS);
    }

    private ConsultaDeBitacora.Pagina historialDe(EmpleadoId id) {
        return bitacora.ejecutar(
                new ConsultaDeBitacora.Filtro(null, null, null, id, null, null, 0, 100), null);
    }

    // ------------------------------------------------------------------
    // CU-015
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("CU-015 + DEC-100 · el historial de un empleado no exige rango de fechas")
    void elHistorialCompletoNoExigeRango() {
        ConsultaDeBitacora.Pagina pagina = historialDe(conHistoria);

        assertThat(pagina.total()).isPositive();
        assertThat(pagina.asientos()).allSatisfy(
                a -> assertThat(a.empleadoId()).isEqualTo(conHistoria.valor()));
    }

    @Test @Order(2)
    @DisplayName("CU-015 paso 3 · cada asiento trae el valor anterior y el nuevo")
    void muestraLosValoresDelCambio() {
        ConsultaDeBitacora.Asiento edicion = historialDe(conHistoria).asientos().stream()
                .filter(a -> a.accion().equals("EMPLEADO_MODIFICADO"))
                .findFirst().orElseThrow();

        // La edición cambió el celular: los dos valores tienen que constar.
        assertThat(edicion.valorAnterior()).contains("celular").contains("3001110000");
        assertThat(edicion.valorNuevo()).contains("celular").contains("3009998888");
    }

    @Test @Order(3)
    @DisplayName("CU-015 FA-01 · el historial cubre los dos periodos y los distingue")
    void distingueLosPeriodosLaborales() {
        List<Long> periodos = historialDe(conHistoria).asientos().stream()
                .map(ConsultaDeBitacora.Asiento::periodoLaboralId)
                .filter(Objects::nonNull)
                .distinct().toList();

        // Ingresó, se retiró y reingresó: dos vínculos, y los asientos de cada uno
        // llevan el suyo. Sin esta columna aparecerían mezclados, y la fecha no
        // bastaría para separarlos.
        assertThat(periodos).hasSize(2);
    }

    @Test @Order(4)
    @DisplayName("Los asientos que no cuelgan de un vínculo lo traen nulo, y está bien")
    void losAsientosSinPeriodoLoTraenNulo() {
        // La propia consulta del historial se audita, y no pertenece a ningún
        // periodo: es una acción sobre la persona, no sobre un contrato suyo.
        Integer sinPeriodo = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'BITACORA_CONSULTADA' AND periodo_laboral_id IS NULL
                """, Integer.class);
        assertThat(sinPeriodo).isPositive();
    }

    @Test @Order(5)
    @DisplayName("DEC-068 · consultar el historial queda a su vez auditado")
    void laConsultaDelHistorialSeAudita() {
        Integer antes = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'BITACORA_CONSULTADA'",
                Integer.class);
        historialDe(conHistoria);
        Integer despues = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'BITACORA_CONSULTADA'",
                Integer.class);
        assertThat(despues).isEqualTo(antes + 1);
    }

    @Test @Order(6)
    @DisplayName("Sin filtro por empleado, el rango de fechas sigue siendo obligatorio")
    void laConsultaGeneralSigueExigiendoRango() {
        assertThatThrownBy(() -> bitacora.ejecutar(
                new ConsultaDeBitacora.Filtro(null, null, null, null, null, null, 0, 50), null))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("rango de fechas");
    }

    // ------------------------------------------------------------------
    // CU-019
    // ------------------------------------------------------------------

    @Test @Order(7)
    @DisplayName("CU-019 · el perfil trae los campos del Anexo D con los catálogos resueltos")
    void elPerfilResuelveLosCatalogos() {
        DescargarPerfilSociodemografico.Resultado r =
                perfil.ejecutar(ConsultaDeEmpleados.Criterios.porOmision(), ADMIN);

        PerfilSociodemografico.Fila fila = r.filas().stream()
                .filter(f -> f.numeroDocumento().equals("7711220011")).findFirst().orElseThrow();

        // Nombres, no identificadores: el archivo lo abre una persona en Excel.
        assertThat(fila.genero()).isNotBlank();
        assertThat(fila.etnia()).isNotBlank();
        assertThat(fila.nivelEscolaridad()).isNotBlank();
        assertThat(fila.cargo()).isEqualTo("Analista de perfiles");
        assertThat(fila.area()).isEqualTo("Administración");
        assertThat(fila.profesion()).isEqualTo("Ingeniera");
        assertThat(fila.esCabezaDeFamilia()).isTrue();
        assertThat(fila.edad()).isEqualTo(35);      // nacida el 20/03/1991
        // El dato de salud viaja descifrado: es la finalidad declarada del archivo.
        assertThat(fila.habitosVidaSalud()).isEqualTo("Fuma ocasionalmente");
        // Y un campo opcional sin valor no elimina la fila (LEFT JOIN, no JOIN).
        assertThat(fila.nivelSisben()).isNull();
    }

    @Test @Order(8)
    @DisplayName("RN-04 y criterio 3 · por defecto no aparecen los retirados")
    void porDefectoSoloLosActivos() {
        DescargarPerfilSociodemografico.Resultado r =
                perfil.ejecutar(ConsultaDeEmpleados.Criterios.porOmision(), ADMIN);

        assertThat(r.filas()).extracting("numeroDocumento").doesNotContain("7711220022");
        assertThat(r.alcance()).isEqualTo("los empleados activos");
    }

    @Test @Order(9)
    @DisplayName("CU-019 FA-01 · ampliar el alcance al histórico los incluye")
    void elHistoricoSePideExplicitamente() {
        DescargarPerfilSociodemografico.Resultado r = perfil.ejecutar(
                new ConsultaDeEmpleados.Criterios(null, null, null, null, null, true, 0, 20), ADMIN);

        assertThat(r.filas()).extracting("numeroDocumento").contains("7711220022");
        PerfilSociodemografico.Fila omar = r.filas().stream()
                .filter(f -> f.numeroDocumento().equals("7711220022")).findFirst().orElseThrow();
        assertThat(omar.estado()).isEqualTo("RETIRADO");
    }

    @Test @Order(10)
    @DisplayName("La exportación ignora la paginación de CU-016: saca el alcance completo")
    void laExportacionNoPagina() {
        // Criterios con tamaño de página 1: deben salir igualmente los dos, porque
        // una exportación paginada no es una exportación.
        DescargarPerfilSociodemografico.Resultado r = perfil.ejecutar(
                new ConsultaDeEmpleados.Criterios(null, null, null, null, null, true, 0, 1), ADMIN);
        assertThat(r.filas()).hasSizeGreaterThan(1);
    }

    @Test @Order(11)
    @DisplayName("RN-07 · la descarga queda auditada con su alcance, nunca con los datos")
    void laDescargaSeAudita() {
        perfil.ejecutar(ConsultaDeEmpleados.Criterios.porOmision(), ADMIN);

        Map<String, Object> asiento = jdbc.queryForMap("""
                SELECT valor_nuevo::text AS valor_nuevo, motivo, entidad_id
                  FROM compartido.registro_auditoria
                 WHERE accion = 'PERFIL_SOCIODEMOGRAFICO_DESCARGADO'
                 ORDER BY ocurrido_en DESC LIMIT 1
                """);
        assertThat(asiento.get("valor_nuevo").toString())
                .contains("empleados_exportados")
                .contains("incluye_retirados");
        // Lo que NO puede estar: los datos exportados.
        assertThat(asiento.get("valor_nuevo").toString()).doesNotContain("Fuma ocasionalmente");
        assertThat(asiento.get("entidad_id")).isNull();   // no es sobre un empleado concreto
    }

    @Test @Order(12)
    @DisplayName("CU-019 FE-01 · alcance vacío: se informa y no se genera archivo")
    void sinEmpleadosNoHayArchivo() {
        assertThatThrownBy(() -> perfil.ejecutar(
                new ConsultaDeEmpleados.Criterios("cedula-que-no-existe", null, null, null, null,
                        false, 0, 20), ADMIN))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("no hay archivo que generar");
    }

    @Test @Order(13)
    @DisplayName("Un alcance vacío tampoco deja asiento de descarga: no hubo descarga")
    void elAlcanceVacioNoSeAudita() {
        Integer antes = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'PERFIL_SOCIODEMOGRAFICO_DESCARGADO'
                """, Integer.class);
        assertThatThrownBy(() -> perfil.ejecutar(
                new ConsultaDeEmpleados.Criterios("otra-que-no-existe", null, null, null, null,
                        false, 0, 20), ADMIN))
                .isInstanceOf(ReglaDeNegocioViolada.class);
        Integer despues = jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'PERFIL_SOCIODEMOGRAFICO_DESCARGADO'
                """, Integer.class);
        assertThat(despues).isEqualTo(antes);
    }
}
