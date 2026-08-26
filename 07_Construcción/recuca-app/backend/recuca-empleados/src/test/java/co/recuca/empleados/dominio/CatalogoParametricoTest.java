package co.recuca.empleados.dominio;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("RF-EMP-13 y RF-EMP-15 · Catálogos paramétricos")
class CatalogoParametricoTest {

    @Nested
    @DisplayName("DEC-075 · qué literal de auditoría se emite")
    class LiteralDeAuditoria {

        @Test
        @DisplayName("el catálogo de turnos emite TURNO_*, que es el literal específico")
        void turnoEmiteSuLiteral() {
            CodigoDeCatalogo turno = CodigoDeCatalogo.de("TURNO");

            assertThat(turno.accionAlCrear()).isEqualTo(AccionAuditable.TURNO_CREADO);
            assertThat(turno.accionAlModificar()).isEqualTo(AccionAuditable.TURNO_MODIFICADO);
            assertThat(turno.accionAlDesactivar()).isEqualTo(AccionAuditable.TURNO_DESACTIVADO);
        }

        @Test
        @DisplayName("los ocho del perfil sociodemográfico emiten ELEMENTO_CATALOGO_*")
        void losDemasEmitenElGenerico() {
            for (String codigo : new String[]{"GENERO", "ETNIA", "DISCAPACIDAD", "ESTADO_CIVIL",
                    "TIPO_VIVIENDA", "MEDIO_TRANSPORTE", "NIVEL_SISBEN", "NIVEL_ESCOLARIDAD"}) {
                CodigoDeCatalogo c = CodigoDeCatalogo.de(codigo);
                assertThat(c.accionAlCrear())
                        .as("crear en %s", codigo)
                        .isEqualTo(AccionAuditable.ELEMENTO_CATALOGO_CREADO);
                assertThat(c.accionAlModificar())
                        .as("modificar en %s", codigo)
                        .isEqualTo(AccionAuditable.ELEMENTO_CATALOGO_MODIFICADO);
                assertThat(c.accionAlDesactivar())
                        .as("desactivar en %s", codigo)
                        .isEqualTo(AccionAuditable.ELEMENTO_CATALOGO_DESACTIVADO);
            }
        }

        @Test
        @DisplayName("los tres literales de turno no quedan muertos en el Anexo H")
        void losLiteralesDeTurnoSeUsan() {
            // Es la mitad de DEC-075 que se olvida: si CU-132 emitiera siempre el
            // genérico, TURNO_CREADO, TURNO_MODIFICADO y TURNO_DESACTIVADO
            // estarían declarados en el catálogo sin que nadie los emitiera nunca.
            CodigoDeCatalogo turno = CodigoDeCatalogo.TURNO;
            assertThat(turno.accionAlCrear().name()).startsWith("TURNO_");
            assertThat(turno.accionAlModificar().name()).startsWith("TURNO_");
            assertThat(turno.accionAlDesactivar().name()).startsWith("TURNO_");
        }
    }

    @Nested
    @DisplayName("CU-132 FE-04 · valores de clasificación oficial")
    class ClasificacionOficial {

        @Test
        @DisplayName("la advertencia la decide la bandera de la base, no una lista en Java")
        void laBanderaMandaYNoElCodigo() {
            // Es la mitad de D-1 que importa: si aquí hubiera un
            // Set.of("ETNIA","DISCAPACIDAD","NIVEL_SISBEN"), habría dos verdades
            // —la pantalla leería es_clasificacion_oficial y la advertencia leería
            // la constante— y marcar un catálogo nuevo como oficial por migración
            // cambiaría una y no la otra. Este par de asertos lo fija: el MISMO
            // catálogo advierte o no según la bandera con que se construya.
            ElementoDeCatalogo oficial =
                    ElementoDeCatalogo.nuevo(CodigoDeCatalogo.de("ETNIA"), "X", 1, true);
            ElementoDeCatalogo corriente =
                    ElementoDeCatalogo.nuevo(CodigoDeCatalogo.de("ETNIA"), "Y", 2, false);

            assertThat(oficial.desactivarloDegradaUnaClasificacionOficial()).isTrue();
            assertThat(corriente.desactivarloDegradaUnaClasificacionOficial()).isFalse();
        }

        @Test
        @DisplayName("un valor de turnos no advierte")
        void losNoOficiales() {
            ElementoDeCatalogo e = ElementoDeCatalogo.nuevo(CodigoDeCatalogo.TURNO, "Diurno", 1, false);
            assertThat(e.desactivarloDegradaUnaClasificacionOficial()).isFalse();
        }

        @Test
        @DisplayName("la advertencia NO bloquea: el valor queda desactivado")
        void advierteSinBloquear() {
            // FE-04 dice expresamente que no bloquea. Lanzar aquí sería «más
            // seguro» y desobedecería la especificación, que es el error que
            // DEC-065 y la tercera revisión de la sustentación documentan.
            ElementoDeCatalogo e = ElementoDeCatalogo.nuevo(CodigoDeCatalogo.de("ETNIA"),
                    "Ninguno de los anteriores", 6, true);
            assertThatCode(e::desactivar).doesNotThrowAnyException();
            assertThat(e.estado()).isEqualTo(EstadoDeCatalogo.DESACTIVADO);
        }
    }

    @Nested
    @DisplayName("Validación del valor")
    class Validacion {

        @Test
        @DisplayName("un valor sin nombre se rechaza")
        void sinNombre() {
            assertThatThrownBy(() -> ElementoDeCatalogo.nuevo(CodigoDeCatalogo.TURNO, " ", 1, false))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }

        @Test
        @DisplayName("un orden negativo se rechaza")
        void ordenNegativo() {
            assertThatThrownBy(() -> ElementoDeCatalogo.nuevo(CodigoDeCatalogo.TURNO, "Diurno", -1, false))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }

        @Test
        @DisplayName("un orden mayor que smallint se rechaza aquí, no en la base")
        void ordenDemasiadoGrande() {
            // Dejarlo pasar produciría un error de PostgreSQL con un mensaje
            // mucho peor que este.
            assertThatThrownBy(() -> ElementoDeCatalogo.nuevo(CodigoDeCatalogo.TURNO, "Diurno", 40000, false))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }

        @Test
        @DisplayName("el código del catálogo se normaliza a mayúsculas")
        void codigoNormalizado() {
            assertThat(CodigoDeCatalogo.de("  turno ").valor()).isEqualTo("TURNO");
            assertThat(CodigoDeCatalogo.de("turno").esDeTurnos()).isTrue();
        }

        @Test
        @DisplayName("un código con caracteres extraños se rechaza")
        void codigoInvalido() {
            assertThatThrownBy(() -> CodigoDeCatalogo.de("turno-1;drop"))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }
    }

    @Test
    @DisplayName("RN-19 · no existe forma de eliminar un valor")
    void noHayEliminacion() {
        assertThat(ElementoDeCatalogo.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("eliminar", "borrar", "delete");
    }
}
