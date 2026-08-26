package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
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
import co.recuca.seguridad.aplicacion.casodeuso.DeshabilitarCuentaPorRetiro;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * CU-017 FE-03 · si la cuenta no se pudo deshabilitar, el retiro NO queda
 * registrado.
 *
 * <h2>Por qué esta prueba merece una clase para ella sola</h2>
 *
 * <p>Comprueba lo único que no se puede comprobar mirando el camino feliz: que la
 * transacción <b>de verdad</b> envuelve al suscriptor. Todo lo demás de M02 puede
 * estar bien y esta garantía estar rota —bastaría que alguien quitara el
 * {@code GestorDeTransacciones} de CU-017, o cambiara el {@code @EventListener}
 * por un {@code @TransactionalEventListener(AFTER_COMMIT)}— y ninguna otra prueba
 * lo notaría: el retiro seguiría funcionando y la cuenta seguiría
 * deshabilitándose. Lo que se rompería es lo que pasa cuando algo falla, que es
 * justo lo que nadie prueba a mano.</p>
 *
 * <p>Y lo que estaría roto es serio. {@code Arquitectura.md} §4: «un empleado
 * retirado con su cuenta aún habilitada es un estado inválido del sistema, no un
 * estado transitorio aceptable». En la práctica: una persona que ya no trabaja en
 * Recuca y que sigue pudiendo entrar al sistema.</p>
 *
 * <h2>Cómo se provoca el fallo</h2>
 *
 * <p>Se sustituye {@code DeshabilitarCuentaPorRetiro} por un doble que lanza. Es
 * la única forma honesta de simularlo: un fallo real de ese caso de uso sería una
 * caída de la base, y entonces no habría transacción que comprobar. Lo que
 * interesa no es <b>por qué</b> falló el suscriptor, sino <b>qué le pasa al
 * retiro</b> cuando falla.</p>
 *
 * <p>Sustituir el bean crea un contexto de Spring propio para esta clase, que es
 * la razón de que esté separada: con {@code @MockitoBean} dentro de la clase de
 * las pruebas normales, todas se ejecutarían contra el doble.</p>
 */
@DisplayName("M02 · CU-017 FE-03 · un fallo del suscriptor de seguridad revierte el retiro")
// El orden importa y JUnit no lo garantiza por declaración: la segunda prueba
// retira al empleado de verdad, de modo que si se ejecutara primero, la primera
// encontraría a alguien ya retirado y fallaría por el motivo equivocado.
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ReversionDelRetiroTest extends BaseDeDatosDePruebas {

    /** El suscriptor de M01, sustituido por un doble que falla. */
    @MockitoBean private DeshabilitarCuentaPorRetiro deshabilitar;

    @Autowired private RegistrarEmpleado registrar;
    @Autowired private RegistrarRetiro retirar;
    @Autowired private EmpleadoRepositorio empleados;
    @Autowired private PeriodoLaboralRepositorio periodos;
    @Autowired private JdbcTemplate jdbc;

    private static final ActorDeLaOperacion ACTOR = ActorDeLaOperacion.SISTEMA;
    private static final String CEDULA = "5551234";

    private long cargo;
    private long turno;

    @BeforeAll
    void prepararEscenario() {
        jdbc.update("INSERT INTO empleados.cargo (nombre, area_dependencia, estado) "
                  + "VALUES ('Cargo reversion', 'Pruebas', 'ACTIVO')");
        jdbc.update("""
                INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
                SELECT id, 'Turno reversion', 1, false FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO'
                """);
        cargo = jdbc.queryForObject(
                "SELECT id FROM empleados.cargo WHERE nombre = 'Cargo reversion'::citext", Long.class);
        turno = jdbc.queryForObject("""
                SELECT e.id FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = 'TURNO' AND e.nombre = 'Turno reversion'::citext
                """, Long.class);

        registrar.ejecutar(
                new DocumentoIdentidad(TipoDocumento.CC, CEDULA, LocalDate.of(2009, 4, 2)),
                ficha(), LocalDate.of(2026, 2, 1), ACTOR);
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

    @Test @Order(1)
    @DisplayName("si el suscriptor de seguridad falla, NADA del retiro queda escrito")
    void elFalloDelSuscriptorRevierteElRetiro() {
        EmpleadoId id = idDe(CEDULA);
        when(deshabilitar.ejecutar(any(), anyString()))
                .thenThrow(new IllegalStateException("No se pudo deshabilitar la cuenta"));

        assertThatThrownBy(() -> retirar.ejecutar(id, LocalDate.of(2026, 8, 1),
                MotivoDeRetiro.DESPIDO, null, ACTOR))
                .hasMessageContaining("No se pudo deshabilitar");

        // 1 · El empleado sigue ACTIVO. Si esto fallara, existiría en el sistema
        //     un retirado que todavía puede entrar.
        assertThat(empleados.porId(id).orElseThrow().estaActivo()).isTrue();

        // 2 · Su vínculo sigue vigente y sin fecha de retiro.
        assertThat(periodos.vigenteDe(id)).isPresent();
        assertThat(periodos.de(id).get(0).fechaRetiro()).isEmpty();

        // 3 · Y la bitácora no afirma un retiro que no ocurrió. Es lo que DEC-084
        //     resolvió: los asientos de hechos consumados se escriben DENTRO de la
        //     transacción y se revierten con ella. Con la escritura en transacción
        //     propia, este asiento habría sobrevivido y la bitácora —inalterable y
        //     de retención indefinida— diría que la persona fue retirada.
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM compartido.registro_auditoria
                 WHERE accion = 'EMPLEADO_RETIRADO' AND empleado_id = ?
                """, Integer.class, id.valor())).isZero();
    }

    @Test @Order(2)
    @DisplayName("y el empleado revertido se puede volver a retirar en cuanto el fallo se corrija")
    void trasCorregirElFalloElRetiroFunciona() {
        EmpleadoId id = idDe(CEDULA);
        when(deshabilitar.ejecutar(any(), anyString()))
                .thenReturn(new DeshabilitarCuentaPorRetiro.Resultado(false, 0));

        var resultado = retirar.ejecutar(id, LocalDate.of(2026, 8, 1),
                MotivoDeRetiro.DESPIDO, null, ACTOR);

        // Revertir deja una situación reintentable, no un empleado a medio retirar.
        assertThat(resultado.empleado().estaActivo()).isFalse();
        assertThat(periodos.vigenteDe(id)).isEmpty();
    }

    private DatosDeLaFicha ficha() {
        return new DatosDeLaFicha(
                new Identidad("Reversión", "De Prueba", LocalDate.of(1990, 3, 3),
                        "reversion@recuca.com", "3001234567"),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.A_POSITIVO, "Contacto",
                        "3007776655", "Hermano"),
                new DatosLaborales(CargoId.de(cargo), ElementoId.de(turno),
                        new BigDecimal("1700000"), "Sura", "Sura", "Porvenir", "Comfenalco"),
                new PerfilSocial(
                        ElementoId.de(elementoDe("GENERO")), ElementoId.de(elementoDe("ETNIA")),
                        ElementoId.de(elementoDe("DISCAPACIDAD")),
                        ElementoId.de(elementoDe("ESTADO_CIVIL")),
                        ElementoId.de(elementoDe("TIPO_VIVIENDA")),
                        ElementoId.de(elementoDe("MEDIO_TRANSPORTE")),
                        ElementoId.de(elementoDe("NIVEL_ESCOLARIDAD")),
                        null, "Medellín", null, 0, null, false),
                InformacionDeVida.VACIA, Tallas.VACIAS);
    }

    private EmpleadoId idDe(String cedula) {
        return EmpleadoId.de(jdbc.queryForObject(
                "SELECT id FROM empleados.empleado WHERE identidad_numero = ?::citext",
                Long.class, cedula));
    }

    private long elementoDe(String codigo) {
        return jdbc.queryForObject("""
                SELECT min(e.id) FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                 WHERE p.codigo = ?
                """, Long.class, codigo);
    }
}
