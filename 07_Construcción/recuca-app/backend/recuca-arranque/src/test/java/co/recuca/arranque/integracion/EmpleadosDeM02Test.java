package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.EditarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.EmpleadoEnElHistorico;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.CampoModificado;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CU-007 y CU-008 contra PostgreSQL real.
 *
 * <p>Aquí se prueba lo que las pruebas de dominio no pueden probar, y son cuatro
 * cosas de naturalezas distintas:</p>
 *
 * <ol>
 *   <li><b>Lo que hace cumplir la base:</b> la unicidad de la cédula sobre
 *       {@code citext} y {@code uq_periodo_uno_vigente}.</li>
 *   <li><b>Lo que la base NO hace cumplir y por eso hace el caso de uso:</b> que
 *       cada valor de selección pertenezca a su catálogo, y que un empleado
 *       activo tenga siempre un periodo laboral (DEC-076).</li>
 *   <li><b>El cifrado de columna</b> de los hábitos de vida y salud, que solo
 *       existe dentro de la sentencia SQL.</li>
 *   <li><b>La auditoría</b>, incluida la columna {@code periodo_laboral_id} que
 *       CU-015 FA-01 necesita.</li>
 * </ol>
 */
@DisplayName("M02 · CU-007 registrar y CU-008 editar empleado")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class EmpleadosDeM02Test extends BaseDeDatosDePruebas {

    @Autowired private RegistrarEmpleado registrar;
    @Autowired private EditarEmpleado editar;
    @Autowired private EmpleadoRepositorio empleados;
    @Autowired private PeriodoLaboralRepositorio periodos;
    @Autowired private JdbcTemplate jdbc;

    private static final ActorDeLaOperacion ACTOR = ActorDeLaOperacion.SISTEMA;
    private static final String CEDULA = "8800110022";

    private long cargoId;
    private long cargoDesactivadoId;
    private long turnoId;

    /**
     * Un cargo y un turno, que son los dos catálogos que DEC-074 entrega vacíos.
     *
     * <p>Sin ellos no hay registro posible, y esa es exactamente la situación que
     * CU-007 FE-04 describe: {@code empleado.cargo_id} y
     * {@code empleado.turno_elemento_id} son {@code NOT NULL} y ningún anexo
     * define los valores de Recuca.</p>
     */
    @BeforeAll
    void prepararLosCatalogosMinimos() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Auxiliar de cocina', 'Producción', 'ACTIVO')");
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Cargo suprimido', 'Producción', 'DESACTIVADO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno mañana', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);

        cargoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Auxiliar de cocina'::citext", Long.class);
        cargoDesactivadoId = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Cargo suprimido'::citext", Long.class);
        turnoId = elementoDe("TURNO");
    }

    @AfterAll
    void limpiarLoQueEstaClaseDejaAtras() {
        jdbc.update("DELETE FROM compartido.registro_auditoria WHERE entidad_tipo = 'empleado'");
        jdbc.update("DELETE FROM empleados.periodo_laboral");
        jdbc.update("DELETE FROM empleados.empleado");
        jdbc.update("DELETE FROM empleados.cargo");
        jdbc.update("""
                DELETE FROM empleados.elemento_catalogo e USING empleados.catalogo_parametrico p
                 WHERE p.id = e.catalogo_parametrico_id AND p.codigo = 'TURNO'
                """);
    }

    private long elementoDe(String codigoDeCatalogo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigoDeCatalogo);
    }

    private DatosDeLaFicha ficha(String correo, String nombres, InformacionDeVida vida) {
        return ficha(correo, nombres, vida, cargoId, turnoId);
    }

    private DatosDeLaFicha ficha(String correo, String nombres, InformacionDeVida vida,
                                 long cargo, long turno) {
        return new DatosDeLaFicha(
                new Identidad(nombres, "Restrepo", LocalDate.of(1990, 4, 12), correo, "3005556677"),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.O_POSITIVO, "Luz Restrepo",
                        "3004443322", "Madre"),
                new DatosLaborales(CargoId.de(cargo), ElementoId.de(turno),
                        new BigDecimal("1800000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")),
                        ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")),
                        ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")),
                        ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")),
                        null, "Medellín", null, 1, null, false),
                vida, Tallas.VACIAS);
    }

    private DocumentoIdentidad documento(String cedula) {
        return new DocumentoIdentidad(TipoDocumento.CC, cedula, LocalDate.of(2008, 6, 1));
    }

    // ------------------------------------------------------------------
    // CU-007
    // ------------------------------------------------------------------

    @Test @Order(1)
    @DisplayName("CU-007 + DEC-076 · registrar abre el vínculo n.º 1 en la misma transacción")
    void registrarAbreElPrimerPeriodo() {
        RegistrarEmpleado.Resultado r = registrar.ejecutar(documento(CEDULA),
                ficha("laura.restrepo@recuca.com", "Laura", InformacionDeVida.VACIA),
                LocalDate.of(2026, 2, 1), ACTOR);

        assertThat(r.empleado().id()).isPresent();
        assertThat(r.empleado().estaActivo()).isTrue();
        assertThat(r.periodoLaboral().numeroVinculo()).isEqualTo(1);
        assertThat(r.periodoLaboral().fechaInicio()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(r.periodoLaboral().estaVigente()).isTrue();
        assertThat(r.edad()).isEqualTo(36);          // nacida el 12/04/1990

        // Lo que la base NO puede garantizar: que un empleado activo tenga
        // periodo. uq_periodo_uno_vigente asegura «a lo sumo uno», no «al menos
        // uno». Si esto se rompe, el síntoma aparecería en M03 o M04.
        EmpleadoId id = r.empleado().id().orElseThrow();
        assertThat(periodos.vigenteDe(id)).isPresent();
        assertThat(periodos.de(id)).hasSize(1);
    }

    @Test @Order(2)
    @DisplayName("RN-21 · la fecha de ingreso vive en el periodo, no en la ficha")
    void laFechaDeIngresoNoEstaEnLaFicha() {
        Integer columnas = jdbc.queryForObject("""
                SELECT count(*) FROM information_schema.columns
                 WHERE table_schema = 'empleados' AND table_name = 'empleado'
                   AND column_name IN ('fecha_ingreso', 'area_dependencia', 'tipo_contrato', 'edad')
                """, Integer.class);
        assertThat(columnas).isZero();

        // Y la vista sí la resuelve, que es el otro lado de RN-21.
        LocalDate derivada = jdbc.queryForObject(
                "SELECT fecha_ingreso FROM reportes.v_ficha_empleado WHERE identidad_numero = ?::citext",
                LocalDate.class, CEDULA);
        assertThat(derivada).isEqualTo(LocalDate.of(2026, 2, 1));
    }

    @Test @Order(3)
    @DisplayName("RN-07 · el alta queda auditada con EMPLEADO_REGISTRADO y su periodo laboral")
    void elAltaQuedaAuditada() {
        var asiento = jdbc.queryForMap("""
                SELECT accion, entidad_tipo, empleado_id, periodo_laboral_id,
                       valor_anterior, valor_nuevo::text AS valor_nuevo, origen_cambio
                  FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_REGISTRADO'
                 ORDER BY ocurrido_en DESC LIMIT 1
                """);

        assertThat(asiento.get("entidad_tipo")).isEqualTo("empleado");
        assertThat(asiento.get("empleado_id")).isNotNull();
        assertThat(asiento.get("valor_anterior")).isNull();      // un alta no tiene estado previo
        assertThat(asiento.get("origen_cambio")).isEqualTo("ADMINISTRADOR");

        // CU-015 FA-01: sin esta columna, los asientos de dos vínculos distintos
        // del mismo empleado saldrían mezclados y sin forma de separarlos.
        assertThat(asiento.get("periodo_laboral_id")).isNotNull();
        assertThat(asiento.get("valor_nuevo").toString())
                .contains("\"numero_vinculo\": 1")
                .contains("\"fecha_ingreso\": \"2026-02-01\"");
    }

    @Test @Order(4)
    @DisplayName("CU-007 FE-01 · una cédula ya registrada en un empleado activo se rechaza")
    void cedulaDuplicada() {
        assertThatThrownBy(() -> registrar.ejecutar(documento(CEDULA),
                ficha("otra.persona@recuca.com", "Otra", InformacionDeVida.VACIA), null, ACTOR))
                .hasMessageContaining("Ya existe un empleado activo");
    }

    @Test @Order(5)
    @DisplayName("CU-007 · un valor de OTRO catálogo se rechaza aunque la base lo aceptaría")
    void valorDeOtroCatalogo() {
        // La clave foránea apunta a elemento_catalogo en general: el motor
        // aceptaría un valor de ETNIA en la columna del turno, y la ficha quedaría
        // con un turno llamado «Afrodescendiente» sin que nada protestara.
        long etnia = elementoDe("ETNIA");

        assertThatThrownBy(() -> registrar.ejecutar(documento("8800110099"),
                ficha("turno.malo@recuca.com", "Turno", InformacionDeVida.VACIA, cargoId, etnia),
                null, ACTOR))
                .hasMessageContaining("pertenece al catálogo ETNIA");

        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Integer.class, "8800110099")).isZero();
    }

    @Test @Order(6)
    @DisplayName("RN-19 · un cargo desactivado ya no puede asignarse a un empleado nuevo")
    void cargoDesactivado() {
        assertThatThrownBy(() -> registrar.ejecutar(documento("8800110098"),
                ficha("cargo.malo@recuca.com", "Cargo", InformacionDeVida.VACIA,
                        cargoDesactivadoId, turnoId), null, ACTOR))
                .hasMessageContaining("está desactivado");
    }

    @Test @Order(7)
    @DisplayName("criterio C10 · los hábitos de vida y salud quedan cifrados en la columna")
    void losHabitosSeGuardanCifrados() {
        String texto = "Fuma ocasionalmente; practica ciclismo los domingos";
        RegistrarEmpleado.Resultado r = registrar.ejecutar(documento("8800110033"),
                ficha("cifrado@recuca.com", "Cifrado", new InformacionDeVida(texto, null, null)),
                null, ACTOR);

        // Lo que hay en la columna NO es el texto: es dato de salud, categoría
        // sensible del artículo 5 de la Ley 1581, y su tipo es bytea por eso.
        String crudo = jdbc.queryForObject(
                "SELECT encode(habitos_vida_salud, 'escape') FROM empleados.empleado WHERE id = ?",
                String.class, r.empleado().id().orElseThrow().valor());
        assertThat(crudo).doesNotContain("Fuma").doesNotContain("ciclismo");

        // Y sin embargo la aplicación lo lee entero: el cifrado no es una pérdida
        // de información sino un cambio de quién puede leerla.
        Empleado releido = empleados.porId(r.empleado().id().orElseThrow()).orElseThrow();
        assertThat(releido.informacionDeVida().habitosVidaSalud()).isEqualTo(texto);
    }

    // ------------------------------------------------------------------
    // CU-008
    // ------------------------------------------------------------------

    @Test @Order(10)
    @DisplayName("CU-008 criterio 1 · se audita SOLO lo que cambió, con valor anterior y nuevo")
    void editarAuditaElDiferencial() {
        EmpleadoId id = idDe(CEDULA);

        EditarEmpleado.Resultado r = editar.ejecutar(id,
                ficha("laura.restrepo@recuca.com", "Laura Sofía", InformacionDeVida.VACIA), ACTOR);

        assertThat(r.huboCambios()).isTrue();
        assertThat(r.cambios()).extracting(CampoModificado::codigo).containsExactly("nombres");

        var asiento = jdbc.queryForMap("""
                SELECT valor_anterior::text AS antes, valor_nuevo::text AS despues,
                       periodo_laboral_id, motivo
                  FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_MODIFICADO' AND empleado_id = ?
                 ORDER BY ocurrido_en DESC LIMIT 1
                """, id.valor());

        assertThat(asiento.get("antes").toString()).contains("Laura").doesNotContain("Sura");
        assertThat(asiento.get("despues").toString()).contains("Laura Sofía");
        assertThat(asiento.get("periodo_laboral_id")).isNotNull();
        assertThat(asiento.get("motivo").toString()).contains("1 campo modificado");
    }

    @Test @Order(11)
    @DisplayName("una edición que no cambia nada no deja asiento en la bitácora")
    void edicionSinCambiosNoAudita() {
        EmpleadoId id = idDe(CEDULA);
        Integer antes = asientosDeModificacion(id);

        EditarEmpleado.Resultado r = editar.ejecutar(id,
                ficha("laura.restrepo@recuca.com", "Laura Sofía", InformacionDeVida.VACIA), ACTOR);

        assertThat(r.huboCambios()).isFalse();
        assertThat(asientosDeModificacion(id)).isEqualTo(antes);
    }

    @Test @Order(12)
    @DisplayName("CU-008 FE-01 · tras el primer inicio de sesión el correo deja de ser editable")
    void correoBloqueadoTrasElPrimerIngreso() {
        EmpleadoId id = idDe(CEDULA);

        // Se simula el hecho que M01 registra al autenticar por primera vez. M02
        // no lo consulta a través de M01 sino por el puerto AccesoDelEmpleado
        // (DEC-066), y lo que este dato representa es exactamente esa columna.
        jdbc.update("""
                INSERT INTO seguridad.cuenta_acceso
                    (empleado_id, identificador_acceso, contrasena_hash, rol, primer_ingreso_en)
                VALUES (?, 'laura.restrepo@recuca.com', '{noop}x', 'EMPLEADO', now())
                """, id.valor());

        assertThatThrownBy(() -> editar.ejecutar(id,
                ficha("correo.nuevo@recuca.com", "Laura Sofía", InformacionDeVida.VACIA), ACTOR))
                .hasMessageContaining("identidad de acceso");

        jdbc.update("DELETE FROM seguridad.cuenta_acceso WHERE empleado_id = ?", id.valor());
    }

    @Test @Order(13)
    @DisplayName("RN-04 · la ficha de un retirado es de consulta histórica, no se edita")
    void unRetiradoNoSeEdita() {
        EmpleadoId id = idDe("8800110033");

        // CU-017 todavía no existe; se ejercita lo que hará, sobre los mismos
        // agregados y el mismo repositorio.
        Empleado e = empleados.porId(id).orElseThrow();
        e.retirar();
        empleados.guardar(e);
        PeriodoLaboral vigente = periodos.vigenteDe(id).orElseThrow();
        // La fecha de retiro no puede preceder a la de ingreso (CU-017 FE-02), y
        // esta ficha se registró sin fecha de ingreso explícita: su vínculo empezó
        // el día en que se ejecuta la prueba. Cerrarlo ese mismo día es el caso
        // límite válido, y fijar una fecha del calendario haría que la prueba
        // fallara sola al cambiar el día.
        vigente.cerrar(vigente.fechaInicio(), MotivoDeRetiro.RENUNCIA, null);
        periodos.guardar(vigente, id);

        assertThatThrownBy(() -> editar.ejecutar(id,
                ficha("cifrado@recuca.com", "Cifrado", InformacionDeVida.VACIA), ACTOR))
                .hasMessageContaining("consulta histórica");
    }

    @Test @Order(14)
    @DisplayName("CU-007 FA-02 · una cédula del histórico ofrece el reingreso, no rechaza")
    void cedulaDeUnRetiradoOfreceElReingreso() {
        // Es lo que distingue FA-02 de FE-01: el mismo choque en
        // uq_empleado_identidad, dos desenlaces distintos. Por eso hay una consulta
        // previa a la inserción, y es la única de todo M02.
        assertThatThrownBy(() -> registrar.ejecutar(documento("8800110033"),
                ficha("otro.correo@recuca.com", "Otro", InformacionDeVida.VACIA), null, ACTOR))
                .isInstanceOf(EmpleadoEnElHistorico.class)
                .hasMessageContaining("registrar su reingreso");
    }

    @Test @Order(15)
    @DisplayName("INV-PER-01 · el ciclo completo del vínculo: abrir, cerrar y abrir el siguiente")
    void cicloDeVidaDelPeriodoLaboral() {
        EmpleadoId id = idDe("8800110033");   // ya retirado, con el vínculo 1 cerrado

        List<PeriodoLaboral> tras = periodos.de(id);
        assertThat(tras).hasSize(1);
        assertThat(tras.get(0).estado()).isEqualTo(EstadoDelPeriodo.CERRADO);
        assertThat(periodos.vigenteDe(id)).isEmpty();

        // CU-127 abrirá el consecutivo. El vínculo cerrado sigue cerrado para
        // siempre: es lo que hace que el archivado de RN-13 signifique algo.
        periodos.guardar(PeriodoLaboral.abrir(id, 2, tras.get(0).fechaInicio().plusDays(30)), id);

        assertThat(periodos.de(id)).hasSize(2);
        assertThat(periodos.vigenteDe(id)).isPresent()
                .get().extracting(PeriodoLaboral::numeroVinculo).isEqualTo(2);
        assertThat(periodos.de(id).get(0).estado()).isEqualTo(EstadoDelPeriodo.CERRADO);
    }

    // ------------------------------------------------------------------
    // CU-008 FA-01 · corregir el correo antes del primer ingreso
    // ------------------------------------------------------------------

    @Test @Order(16)
    @DisplayName("CU-008 FA-01 · corregir el correo antes del primer ingreso arrastra la cuenta")
    void correoCorregidoAntesDelPrimerIngresoArrastraLaCuenta() {
        EmpleadoId id = idDe(CEDULA);

        // El empleado tiene cuenta creada (CU-003) y NO ha iniciado sesión:
        // primer_ingreso_en queda NULL. La credencial se emitió hace veinte días.
        jdbc.update("""
                INSERT INTO seguridad.cuenta_acceso
                    (empleado_id, identificador_acceso, contrasena_hash, rol,
                     credencial_inicial_emitida_en, credencial_inicial_caduca_el)
                VALUES (?, 'laura.restrepo@recuca.com', '{noop}x', 'EMPLEADO',
                        now() - interval '20 days', now() - interval '10 days')
                """, id.valor());
        long cuentaId = jdbc.queryForObject(
                "SELECT id FROM seguridad.cuenta_acceso WHERE empleado_id = ?", Long.class, id.valor());
        int modificacionesAntes = asientosDeModificacion(id);

        try {
            EditarEmpleado.Resultado r = editar.ejecutar(id,
                    ficha("laura.nueva@recuca.com", "Laura Sofía", InformacionDeVida.VACIA), ACTOR);
            assertThat(r.cambios()).extracting(CampoModificado::codigo).contains("correo");

            // El identificador de acceso siguió al correo; la credencial se
            // reemitió con caducidad nueva (RN-20: el plazo vuelve a contar) y el
            // cambio obligatorio quedó pendiente otra vez.
            var cuenta = jdbc.queryForMap("""
                    SELECT identificador_acceso::text                              AS ident,
                           cambio_obligatorio_pendiente                            AS pendiente,
                           credencial_inicial_caduca_el > now() + interval '25 days' AS caducidad_nueva
                      FROM seguridad.cuenta_acceso WHERE id = ?
                    """, cuentaId);
            assertThat(cuenta.get("ident")).isEqualTo("laura.nueva@recuca.com");
            assertThat(cuenta.get("pendiente")).isEqualTo(true);
            assertThat(cuenta.get("caducidad_nueva")).isEqualTo(true);

            // La ficha refleja el correo nuevo.
            assertThat(jdbc.queryForObject(
                    "SELECT correo::text FROM empleados.empleado WHERE id = ?", String.class, id.valor()))
                    .isEqualTo("laura.nueva@recuca.com");

            // El asiento de la corrección se SUMA al EMPLEADO_MODIFICADO, no lo
            // reemplaza: la edición deja dos rastros, uno por contexto.
            assertThat(asientosDeModificacion(id)).isEqualTo(modificacionesAntes + 1);
            var correccion = jdbc.queryForMap("""
                    SELECT motivo, entidad_tipo::text AS tipo
                      FROM compartido.registro_auditoria
                     WHERE accion = 'IDENTIFICADOR_CORREGIDO' AND entidad_id = ?
                     ORDER BY ocurrido_en DESC LIMIT 1
                    """, cuentaId);
            assertThat(correccion.get("tipo")).isEqualTo("cuenta_acceso");
            assertThat(correccion.get("motivo").toString()).contains("laura.restrepo@recuca.com");
        } finally {
            jdbc.update("UPDATE empleados.empleado SET correo = 'laura.restrepo@recuca.com' WHERE id = ?",
                    id.valor());
            jdbc.update("DELETE FROM compartido.registro_auditoria "
                    + "WHERE entidad_tipo = 'cuenta_acceso' AND entidad_id = ?", cuentaId);
            jdbc.update("DELETE FROM seguridad.cuenta_acceso WHERE id = ?", cuentaId);
        }
    }

    @Test @Order(17)
    @DisplayName("CU-008 FA-01 · si el correo nuevo ya es de otra cuenta, se revierte la edición entera")
    void correoEnConflictoRevierteLaEdicionEntera() {
        EmpleadoId id = idDe(CEDULA);
        EmpleadoId otro = idDe("8800110033");

        // Otra cuenta ya ocupa el correo de destino (uq_cuenta_identificador).
        jdbc.update("""
                INSERT INTO seguridad.cuenta_acceso (empleado_id, identificador_acceso, contrasena_hash, rol)
                VALUES (?, 'ocupado.fa01@recuca.com', '{noop}x', 'EMPLEADO')
                """, otro.valor());
        // La cuenta del empleado que se va a editar, sin primer ingreso.
        jdbc.update("""
                INSERT INTO seguridad.cuenta_acceso (empleado_id, identificador_acceso, contrasena_hash, rol)
                VALUES (?, 'laura.restrepo@recuca.com', '{noop}x', 'EMPLEADO')
                """, id.valor());
        int modificacionesAntes = asientosDeModificacion(id);

        try {
            assertThatThrownBy(() -> editar.ejecutar(id,
                    ficha("ocupado.fa01@recuca.com", "Laura Marcela", InformacionDeVida.VACIA), ACTOR))
                    .hasMessageContaining("otra cuenta");

            // La ficha no cambió: ni el correo ni el nombre que iba en la misma
            // edición. El correo no puede quedar aplicado aquí y rechazado allá.
            var ficha = jdbc.queryForMap(
                    "SELECT correo::text AS correo, nombres::text AS nombres "
                    + "FROM empleados.empleado WHERE id = ?", id.valor());
            assertThat(ficha.get("correo")).isEqualTo("laura.restrepo@recuca.com");
            assertThat(ficha.get("nombres")).isEqualTo("Laura Sofía");   // el que dejó la prueba 10

            // El identificador de la cuenta tampoco, y no se auditó ninguna
            // modificación: el asiento va en la misma transacción que se revirtió.
            assertThat(jdbc.queryForObject(
                    "SELECT identificador_acceso::text FROM seguridad.cuenta_acceso WHERE empleado_id = ?",
                    String.class, id.valor())).isEqualTo("laura.restrepo@recuca.com");
            assertThat(asientosDeModificacion(id)).isEqualTo(modificacionesAntes);
        } finally {
            jdbc.update("DELETE FROM seguridad.cuenta_acceso WHERE empleado_id IN (?, ?)",
                    id.valor(), otro.valor());
        }
    }

    private EmpleadoId idDe(String cedula) {
        return EmpleadoId.de(jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Long.class, cedula));
    }

    private Integer asientosDeModificacion(EmpleadoId id) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_MODIFICADO' AND empleado_id = ?
                """, Integer.class, id.valor());
    }
}
