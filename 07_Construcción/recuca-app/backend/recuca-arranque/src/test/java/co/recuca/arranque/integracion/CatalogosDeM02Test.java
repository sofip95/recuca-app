package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.empleados.aplicacion.casodeuso.AdministrarCargos;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.casodeuso.AdministrarCatalogosParametricos;
import co.recuca.empleados.dominio.Cargo;
import co.recuca.empleados.dominio.ElementoDeCatalogo;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.*;

/**
 * CU-131 y CU-132 contra PostgreSQL real.
 *
 * <p>Aquí se prueba justo lo que las pruebas de dominio no pueden probar: lo que
 * hace cumplir la base. La unicidad insensible a mayúsculas es una propiedad de
 * {@code citext}, no del código, y contra una base en memoria pasaría en verde
 * sin haber ejercitado nada.</p>
 */
@DisplayName("M02 · Catálogos de cargos y paramétricos")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CatalogosDeM02Test extends BaseDeDatosDePruebas {

    @Autowired private AdministrarCargos cargos;
    @Autowired private AdministrarCatalogosParametricos catalogos;
    @Autowired private JdbcTemplate jdbc;

    /**
     * Actor de sistema: sin cuenta, como en la puesta en marcha y en los procesos
     * programados. La columna {@code cuenta_acceso_id} admite nulo justo para eso.
     */
    private static final ActorDeLaOperacion SIN_ACTOR = ActorDeLaOperacion.SISTEMA;

    /**
     * Devuelve los catálogos al estado de la carga inicial.
     *
     * <p>La limpieza compartida de {@link BaseDeDatosDePruebas} solo borra los
     * elementos de TURNO, porque es el único catálogo que M01 tocaba (DEC-070).
     * Esta clase además crea valores en GENERO y desactiva uno de ETNIA, y sin
     * deshacerlo la segunda ejecución fallaría por nombre duplicado: una suite
     * que pasa la primera vez y falla la segunda no es una red de seguridad.</p>
     */
    @BeforeAll
    void devolverLosCatalogosASuEstadoInicial() {
        jdbc.update("DELETE FROM empleados.elemento_catalogo WHERE nombre::text IN (?, ?)",
                "Sin declarar", "Turno diurno");
        // Solo los catálogos de CU-132: reactivar en bloque tocaría también
        // ESTADO_CAMBIO_SGSST y esta clase deshaŕia estado de M10.
        jdbc.update("""
                UPDATE empleados.elemento_catalogo e SET estado = 'ACTIVO'
                  FROM empleados.catalogo_parametrico p
                 WHERE p.id = e.catalogo_parametrico_id
                   AND p.codigo <> 'ESTADO_CAMBIO_SGSST'
                   AND e.estado <> 'ACTIVO'
                """);
    }

    /**
     * Y devolverlos al salir, no solo al entrar.
     *
     * <p>El contexto y la base se comparten entre clases de prueba: limpiar solo
     * al empezar deja contaminada a la siguiente, y el resultado pasa a depender
     * del orden en que JUnit ejecute las clases —el mal que DEC-070 describe—.
     * Esta clase desactiva un valor de ETNIA y crea empleados; los dos hay que
     * deshacerlos.</p>
     */
    @AfterAll
    void limpiarLoQueEstaClaseDejaAtras() {
        jdbc.update("DELETE FROM empleados.periodo_laboral WHERE empleado_id IN "
                  + "(SELECT id FROM empleados.empleado WHERE identidad_numero::text LIKE '109988%')");
        jdbc.update("DELETE FROM empleados.empleado WHERE identidad_numero::text LIKE '109988%'");
        devolverLosCatalogosASuEstadoInicial();
    }

    // ------------------------------------------------------------------
    // CU-131 · cargos
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("DEC-074 · el catálogo de cargos se entrega VACÍO")
    void elCatalogoDeCargosLlegaVacio() {
        // Es la consecuencia operativa de DEC-074 y la razón de CU-007 FE-04:
        // sin al menos un cargo no puede registrarse ningún empleado.
        assertThat(cargos.listar()).isEmpty();
        assertThat(cargos.seleccionables()).isEmpty();
    }

    @Test @Order(2)
    @DisplayName("CU-131 · crear un cargo lo deja seleccionable y auditado")
    void crearCargo() {
        Cargo cargo = cargos.crear("Operario de producción", "Producción", SIN_ACTOR);

        assertThat(cargo.id()).isPresent();
        assertThat(cargos.seleccionables()).extracting(Cargo::nombre)
                .contains("Operario de producción");

        Integer asientos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'CARGO_CREADO'",
                Integer.class);
        assertThat(asientos).isPositive();
    }

    @Test @Order(3)
    @DisplayName("CU-131 FE-01 · «Mesero» y «mesero» son el MISMO cargo (citext)")
    void nombreDuplicadoInsensibleAMayusculas() {
        cargos.crear("Mesero", "Servicio", SIN_ACTOR);

        // Lo rechaza uq_cargo_nombre sobre citext, no el código. Sin esto,
        // la obligatoriedad documental condicionada al cargo (RN-10, RF-DOC-02)
        // fallaría en silencio: el sistema no exigiría el documento de
        // manipulación de alimentos y nadie lo notaría hasta una auditoría.
        assertThatThrownBy(() -> cargos.crear("mesero", "Servicio", SIN_ACTOR))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test @Order(4)
    @DisplayName("CU-131 FA-01 · desactivar lo saca de la selección y no toca a nadie")
    void desactivarCargo() {
        Cargo cargo = cargos.crear("Cargo transitorio", "Administración", SIN_ACTOR);
        cargos.desactivar(cargo.id().orElseThrow(), SIN_ACTOR);

        assertThat(cargos.seleccionables()).extracting(Cargo::nombre)
                .doesNotContain("Cargo transitorio");
        // Pero sigue en el catálogo: RN-19, no se elimina.
        assertThat(cargos.listar()).extracting(r -> r.nombre())
                .contains("Cargo transitorio");
    }

    // ------------------------------------------------------------------
    // CU-132 · catálogos paramétricos
    // ------------------------------------------------------------------

    @Test @Order(5)
    @DisplayName("DEC-074 · hay diez catálogos y OCHO llegan precargados; TURNO llega vacío")
    void ochoPrecargadosYTurnoVacio() {
        var todos = catalogos.listarCatalogos();

        // Diez: los nueve de CU-132 más ESTADO_CAMBIO_SGSST, que M10 añadió
        // sobre el mismo mecanismo (DEC-040).
        assertThat(todos).hasSize(10);

        var turno = todos.stream().filter(c -> c.codigo().equals("TURNO")).findFirst().orElseThrow();
        assertThat(turno.valoresActivos())
                .as("TURNO se entrega vacío a propósito: el Anexo D no le fija dominio")
                .isZero();

        // Los ocho del perfil sociodemográfico sí traen valores del Anexo D.
        for (String codigo : new String[]{"GENERO", "ETNIA", "DISCAPACIDAD", "ESTADO_CIVIL",
                "TIPO_VIVIENDA", "MEDIO_TRANSPORTE", "NIVEL_SISBEN", "NIVEL_ESCOLARIDAD"}) {
            var c = todos.stream().filter(x -> x.codigo().equals(codigo)).findFirst().orElseThrow();
            assertThat(c.valoresActivos()).as("%s precargado", codigo).isPositive();
        }
    }

    @Test @Order(6)
    @DisplayName("etnia, discapacidad y Sisbén se declaran clasificación oficial con su fuente")
    void lasTresOficialesTraenFuente() {
        var todos = catalogos.listarCatalogos();
        for (String codigo : new String[]{"ETNIA", "DISCAPACIDAD", "NIVEL_SISBEN"}) {
            var c = todos.stream().filter(x -> x.codigo().equals(codigo)).findFirst().orElseThrow();
            assertThat(c.esClasificacionOficial()).as("%s es oficial", codigo).isTrue();
            // ck_catalogo_fuente lo obliga: oficial sin fuente no entra en la base.
            assertThat(c.fuenteOficial()).as("fuente de %s", codigo).isNotBlank();
        }
    }

    @Test @Order(7)
    @DisplayName("DEC-075 · crear un turno emite TURNO_CREADO, no ELEMENTO_CATALOGO_CREADO")
    void elTurnoEmiteSuLiteral() {
        catalogos.crearValor("TURNO", "Turno diurno", 1, SIN_ACTOR);

        Integer turno = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'TURNO_CREADO'",
                Integer.class);
        assertThat(turno).isEqualTo(1);
    }

    @Test @Order(8)
    @DisplayName("DEC-075 · crear un valor de otro catálogo emite ELEMENTO_CATALOGO_CREADO")
    void losDemasEmitenElGenerico() {
        catalogos.crearValor("GENERO", "Sin declarar", 9, SIN_ACTOR);

        Integer generico = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE accion = 'ELEMENTO_CATALOGO_CREADO'",
                Integer.class);
        assertThat(generico).isEqualTo(1);
    }

    @Test @Order(9)
    @DisplayName("CU-132 FE-01 · el nombre duplicado dentro del catálogo se rechaza (citext)")
    void duplicadoDentroDelCatalogo() {
        // «Afro» y «afro» serían dos etnias distintas y ningún gráfico del perfil
        // sociodemográfico podría construirse (INV-CAT-01).
        assertThatThrownBy(() -> catalogos.crearValor("TURNO", "turno diurno", 2, SIN_ACTOR))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test @Order(10)
    @DisplayName("CU-132 FE-01 · el MISMO nombre en OTRO catálogo sí se admite")
    void mismoNombreEnOtroCatalogo() {
        // La unicidad es por catálogo, no global: uq_elemento_nombre incluye
        // catalogo_parametrico_id. Sin este control positivo, una restricción
        // demasiado estricta pasaría inadvertida.
        assertThatCode(() -> catalogos.crearValor("GENERO", "Turno diurno", 10, SIN_ACTOR))
                .doesNotThrowAnyException();
    }

    @Test @Order(11)
    @DisplayName("CU-132 FE-04 · desactivar un valor oficial ADVIERTE pero no bloquea")
    void desactivarUnValorOficialAdvierte() {
        var valores = catalogos.listarValores("ETNIA");
        var alguno = valores.get(0);

        var r = catalogos.desactivarValor(alguno.id(), SIN_ACTOR);

        // La operación se realizó: FE-04 advierte, no bloquea.
        assertThat(r.elemento().estado().name()).isEqualTo("DESACTIVADO");
        assertThat(r.advertencia())
                .as("FE-04 exige advertir que se degrada la comparabilidad ante una inspección")
                .isNotNull()
                .contains("clasificación oficial");
    }

    @Test @Order(12)
    @DisplayName("CU-132 FA-01 · desactivar un valor NO oficial no advierte nada")
    void desactivarUnValorCorrienteNoAdvierte() {
        var valores = catalogos.listarValores("TURNO");
        var r = catalogos.desactivarValor(valores.get(0).id(), SIN_ACTOR);

        assertThat(r.advertencia()).isNull();
        assertThat(r.elemento().estado().name()).isEqualTo("DESACTIVADO");
    }

    @Test @Order(13)
    @DisplayName("CU-132 FA-02 · renombrar conserva la identidad y el valor sale de la selección desactivado")
    void renombrarYSeleccionables() {
        var creado = catalogos.crearValor("TURNO", "Turno nocturno", 3, SIN_ACTOR);
        var renombrado = catalogos.modificarValor(creado.id().orElseThrow(),
                "Turno de noche", 3, SIN_ACTOR);

        assertThat(renombrado.id()).isEqualTo(creado.id());
        assertThat(catalogos.seleccionablesDe("TURNO"))
                .extracting(ElementoDeCatalogo::nombre)
                .contains("Turno de noche")
                .doesNotContain("Turno diurno");   // el del caso 14, desactivado
    }

    @Test @Order(14)
    @DisplayName("un catálogo que no existe se rechaza; el administrador no crea catálogos")
    void catalogoInexistente() {
        assertThatThrownBy(() -> catalogos.crearValor("INVENTADO", "X", 1, SIN_ACTOR))
                .isInstanceOf(RecursoNoEncontrado.class);
    }

    // ------------------------------------------------------------------
    // Los criterios 3 y 4 de ambos casos de uso, que exigen un empleado real
    // ------------------------------------------------------------------

    /**
     * Crea un empleado asignado al cargo y al turno indicados.
     *
     * <p>Sin un empleado real, los criterios 3 y 4 no pueden comprobarse y el
     * conteo de uso pasa siempre por la rama vacía: es exactamente lo que ocultó
     * durante un tiempo que a la subconsulta de {@code listarElementos} le faltara
     * la columna {@code nivel_sisben_elemento_id}.</p>
     */
    private long crearEmpleadoCon(long cargoId, long turnoId, String cedula) {
        return jdbc.queryForObject("""
                INSERT INTO empleados.empleado (
                  identidad_tipo, identidad_numero, identidad_fecha_expedicion, nombres, apellidos,
                  fecha_nacimiento, correo, celular, cargo_id, turno_elemento_id, salario_base,
                  eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
                  contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
                  genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id, estado_civil_elemento_id,
                  tipo_vivienda_elemento_id, medio_transporte_elemento_id, nivel_escolaridad_elemento_id,
                  nivel_sisben_elemento_id, ciudad_residencia, personas_a_cargo, es_cabeza_de_familia)
                SELECT 'CC', ?, DATE '2011-04-12', 'Prueba', 'De Catálogos', DATE '1991-02-03',
                       ? , '3001234567', ?, ?, 1400000,
                       'Sura','Sura','Porvenir','Comfenalco','A+','Contacto','3007654321','Madre',
                       p('GENERO'), p('ETNIA'), p('DISCAPACIDAD'), p('ESTADO_CIVIL'),
                       p('TIPO_VIVIENDA'), p('MEDIO_TRANSPORTE'), p('NIVEL_ESCOLARIDAD'),
                       p('NIVEL_SISBEN'), 'Medellín', 1, false
                RETURNING id
                """.replace("p('GENERO')", primero("GENERO"))
                   .replace("p('ETNIA')", primero("ETNIA"))
                   .replace("p('DISCAPACIDAD')", primero("DISCAPACIDAD"))
                   .replace("p('ESTADO_CIVIL')", primero("ESTADO_CIVIL"))
                   .replace("p('TIPO_VIVIENDA')", primero("TIPO_VIVIENDA"))
                   .replace("p('MEDIO_TRANSPORTE')", primero("MEDIO_TRANSPORTE"))
                   .replace("p('NIVEL_ESCOLARIDAD')", primero("NIVEL_ESCOLARIDAD"))
                   .replace("p('NIVEL_SISBEN')", primero("NIVEL_SISBEN")),
                Long.class, cedula, cedula + "@recuca.com", cargoId, turnoId);
    }

    private static String primero(String codigo) {
        return "(SELECT min(e.id) FROM empleados.elemento_catalogo e "
             + "JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id "
             + "WHERE p.codigo = '" + codigo + "')";
    }

    @Test @Order(15)
    @DisplayName("CU-131 criterio 3 · desactivar un cargo NO afecta al empleado que lo tiene")
    void desactivarNoTocaAlEmpleado() {
        Cargo cargo = cargos.crear("Cargo con empleado", "Producción", SIN_ACTOR);
        long cargoId = cargo.id().orElseThrow().valor();
        long turnoId = catalogos.seleccionablesDe("TURNO").get(0).id().orElseThrow().valor();
        long empleadoId = crearEmpleadoCon(cargoId, turnoId, "1099887766");

        cargos.desactivar(cargo.id().orElseThrow(), SIN_ACTOR);

        // La mitad que importa y que nadie comprobaba: el empleado conserva el
        // cargo. Una clave foránea con ON DELETE mal puesta rompería esto.
        Long cargoDelEmpleado = jdbc.queryForObject(
                "SELECT cargo_id FROM empleados.empleado WHERE id = ?", Long.class, empleadoId);
        assertThat(cargoDelEmpleado).isEqualTo(cargoId);
    }

    @Test @Order(16)
    @DisplayName("CU-131 paso 2 · el listado cuenta de verdad los empleados de cada cargo")
    void elConteoDeUsoCuentaDeVerdad() {
        var fila = cargos.listar().stream()
                .filter(f -> f.nombre().equals("Cargo con empleado")).findFirst().orElseThrow();
        assertThat(fila.empleadosAsignados())
                .as("la subconsulta correlacionada tiene que encontrar al empleado")
                .isEqualTo(1);
    }

    @Test @Order(17)
    @DisplayName("CU-132 paso 4 · el conteo incluye NIVEL_SISBEN, que es la columna que se olvida")
    void elConteoIncluyeNivelSisben() {
        // nivel_sisben_elemento_id es la única de las nueve columnas de selección
        // que admite nulos, y por eso es la que se cae de la consulta. Si faltara,
        // todos los valores de NIVEL_SISBEN dirían «0 empleados» y el
        // administrador desactivaría uno creyendo que no lo usa nadie — con FE-04
        // advirtiéndole sobre un dato falso.
        long total = catalogos.listarValores("NIVEL_SISBEN").stream()
                .mapToLong(v -> v.empleadosAsignados()).sum();
        assertThat(total).isEqualTo(1);

        // Y el turno del mismo empleado también se cuenta.
        long enTurnos = catalogos.listarValores("TURNO").stream()
                .mapToLong(v -> v.empleadosAsignados()).sum();
        assertThat(enTurnos).isEqualTo(1);
    }

    @Test @Order(18)
    @DisplayName("CU-131 criterio 4 · renombrar conserva el nombre anterior EN la auditoría")
    void laAuditoriaConservaElNombreAnterior() {
        Cargo cargo = cargos.crear("Nombre original", "Producción", SIN_ACTOR);
        cargos.modificar(cargo.id().orElseThrow(), "Nombre nuevo", "Producción", SIN_ACTOR);

        // Ninguna prueba leía valor_anterior ni valor_nuevo: solo se contaban
        // asientos. El contenido es justamente lo que hace útil el criterio 4,
        // porque sin él un asiento antiguo que mencione un cargo ya renombrado
        // sería ilegible.
        var asiento = jdbc.queryForMap("""
                SELECT valor_anterior::text AS antes, valor_nuevo::text AS despues,
                       motivo, rol_actor, con_cuenta_respaldo
                  FROM compartido.registro_auditoria
                 WHERE accion = 'CARGO_MODIFICADO' AND entidad_id = ?
                 ORDER BY ocurrido_en DESC LIMIT 1
                """, cargo.id().orElseThrow().valor());

        assertThat((String) asiento.get("antes")).contains("Nombre original");
        assertThat((String) asiento.get("despues")).contains("Nombre nuevo");
        assertThat((String) asiento.get("motivo")).contains("Modificación de nombre o área");
    }

    @Test @Order(19)
    @DisplayName("Anexo H · el asiento lleva el rol del actor y el indicador de cuenta de respaldo")
    void elAsientoLlevaAlActorCompleto() {
        var actor = new co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion(
                null, "ADMINISTRADOR", true);
        Cargo cargo = cargos.crear("Cargo desde respaldo", "Gerencia", actor);

        var asiento = jdbc.queryForMap("""
                SELECT rol_actor, con_cuenta_respaldo FROM compartido.registro_auditoria
                 WHERE accion = 'CARGO_CREADO' AND entidad_id = ?
                """, cargo.id().orElseThrow().valor());

        assertThat(asiento.get("rol_actor")).isEqualTo("ADMINISTRADOR");
        // Un false codificado haría que la bitácora AFIRMARA que no se usó la
        // cuenta de respaldo, que es peor que no decir nada (RF-USR-14).
        assertThat(asiento.get("con_cuenta_respaldo")).isEqualTo(true);
    }

    @Test @Order(20)
    @DisplayName("Un nombre con salto de línea no rompe el JSON del asiento")
    void elJsonDelAsientoAguantaSaltosDeLinea() {
        // JSON prohíbe los caracteres de control sin escapar y el analizador jsonb
        // de PostgreSQL es estricto: concatenando a mano, este cargo quedaba
        // guardado y su asiento estallaba, dejando un cambio sin auditar.
        Cargo cargo = cargos.crear("Mesero\nJefe de turno", "Servicio", SIN_ACTOR);

        Integer asientos = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria WHERE entidad_id = ? AND accion='CARGO_CREADO'",
                Integer.class, cargo.id().orElseThrow().valor());
        assertThat(asientos).isEqualTo(1);
    }

    @Test @Order(21)
    @DisplayName("Anexo H · los literales que M02 escribió en la bitácora son los del catálogo cerrado")
    void losLiteralesEscritosSonDelCatalogo() {
        // Comprobar el patrón aquí no serviría: es el mismo que
        // ck_auditoria_accion ya impuso al insertar, así que comprobaría que
        // PostgreSQL hace lo que PostgreSQL hace. Lo que sí puede fallar es que
        // el código emita un literal que no está en el enumerado —imposible por
        // construcción— o que el enumerado se aparte del anexo, y de eso se
        // encarga AccionAuditableTest. Aquí se verifica el eslabón que queda:
        // que lo que ACABÓ en la tabla coincida con el catálogo cerrado.
        var enLaTabla = jdbc.queryForList(
                "SELECT DISTINCT accion FROM compartido.registro_auditoria", String.class);

        var catalogoCerrado = java.util.Arrays.stream(
                        co.recuca.compartido.auditoria.AccionAuditable.values())
                .map(co.recuca.compartido.auditoria.AccionAuditable::literal).toList();

        assertThat(enLaTabla).isNotEmpty().isSubsetOf(catalogoCerrado);
    }
}
