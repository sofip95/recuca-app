package co.recuca.arranque.arquitectura;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Convierte las reglas de Arquitectura.md en pruebas.
 *
 * <p>Una regla de arquitectura que solo vive en un documento se incumple sin que
 * nadie lo note: basta que alguien con prisa añada un {@code import} y el
 * compilador no dirá nada. Estas pruebas hacen que ese import rompa la
 * compilación de la suite, que es el único momento en que una regla así se
 * respeta de verdad.</p>
 */
@DisplayName("Reglas de Clean Architecture")
class ReglasDeArquitecturaTest {

    private static JavaClasses clases;

    @BeforeAll
    static void importar() {
        clases = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("co.recuca");
    }

    /**
     * Sin esta prueba, las demás pueden pasar sin comprobar nada.
     *
     * <p>Una regla construida con {@code noClasses()} es <b>vacuamente cierta</b>
     * cuando el conjunto importado está vacío: «ninguna clase de las cero
     * importadas depende de Spring» es verdad. Si un cambio de empaquetado dejara
     * un módulo fuera del classpath de prueba, las reglas seguirían en verde
     * mientras el módulo se degrada. Esto lo cierra: se comprueba que los cuatro
     * módulos están realmente presentes antes de creerse ningún resultado.</p>
     */
    @Test
    @DisplayName("las reglas se aplican sobre algo: los siete módulos están importados")
    void hayClasesQueComprobar() {
        assertThat(clases).isNotEmpty();
        for (String modulo : new String[]{"co.recuca.compartido", "co.recuca.seguridad",
                "co.recuca.empleados", "co.recuca.documental", "co.recuca.contratos",
                "co.recuca.notificaciones", "co.recuca.novedades", "co.recuca.asistencia",
                "co.recuca.biblioteca", "co.recuca.firma", "co.recuca.reportes", "co.recuca.capacitaciones",
                "co.recuca.arranque"}) {
            assertThat(clases.stream().anyMatch(c -> c.getPackageName().startsWith(modulo)))
                    .as("el módulo %s tiene que estar en el conjunto importado", modulo)
                    .isTrue();
        }
    }

    /**
     * G · La frontera entre contextos delimitados (Arquitectura.md §3).
     *
     * <p>Es la regla más importante de M02 y la que faltaba. Que M01 y M02 no se
     * conozcan lo garantiza hoy el POM —{@code recuca-empleados} declara una sola
     * dependencia—, pero <b>el POM no es una prueba</b>: añadir cuatro líneas
     * compila, y sin esta regla las demás seguirían en verde.</p>
     *
     * <p>Que M02 publique {@code EmpleadoRetirado} y M01 lo consuma NO es una
     * dependencia de compilación entre ellos: los eventos viven en
     * {@code recuca-compartido} precisamente para que no lo sea.</p>
     */
    @Test
    @DisplayName("los contextos delimitados no se conocen entre sí")
    void losContextosNoSeConocen() {
        noClasses().that().resideInAPackage("co.recuca.empleados..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.seguridad..")
                .because("M02 y M01 se comunican por los eventos de recuca-compartido (Arquitectura.md §3 y §4)")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.seguridad..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.empleados..")
                .because("la frontera es simétrica: M01 tampoco puede depender de M02")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.documental..")
                .should().dependOnClassesThat().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..")
                .because("M03 se comunica con M01 y M02 por los eventos de recuca-compartido o por puertos "
                        + "pequeños que recuca-arranque implementa (Arquitectura.md §3, precedente DEC-066)")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.documental..")
                .because("la frontera es simétrica: M01 y M02 tampoco pueden depender de M03")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.contratos..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..", "co.recuca.documental..")
                .because("M04 se comunica con M01, M02 y M03 por los eventos de recuca-compartido o por puertos "
                        + "pequeños que recuca-arranque implementa (Arquitectura.md §3, precedente DEC-066)")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..", "co.recuca.documental..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.contratos..")
                .because("la frontera es simétrica: M01, M02 y M03 tampoco pueden depender de M04")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.notificaciones..")
                .should().dependOnClassesThat().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..")
                .because("M14 no decide qué notificar (M14.md, nota transversal): recibe eventos ya formados de "
                        + "los módulos de origen a través de puertos pequeños que recuca-arranque implementa "
                        + "(Arquitectura.md §3, precedente DEC-066), nunca por dependencia directa")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.notificaciones..")
                .because("la frontera es simétrica: M01, M02, M03 y M04 tampoco pueden depender de M14")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.novedades..")
                .should().dependOnClassesThat().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..")
                .because("M05 se comunica con los demás contextos por los eventos de recuca-compartido o por "
                        + "puertos pequeños que recuca-arranque implementa (Arquitectura.md §3, precedente "
                        + "DEC-066), nunca por dependencia directa — incluidos los de lectura y escritura de "
                        + "asistencia.marcacion, esquema de M07, que tampoco existe como módulo todavía")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.novedades..")
                .because("la frontera es simétrica: M01, M02, M03, M04 y M14 tampoco pueden depender de M05")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.biblioteca..")
                .should().dependOnClassesThat().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..")
                .because("M11 no conoce a los módulos que lo usan (M11.md, nota de arquitectura): es "
                        + "almacenamiento genérico, sin ninguna razón para depender de ningún otro contexto")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.biblioteca..")
                .because("la frontera es simétrica: ningún módulo construido depende todavía de M11; cuando M10 "
                        + "lo haga, será una dependencia real y deliberada, no un atajo de compilación")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.firma..")
                .should().dependOnClassesThat().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..", "co.recuca.biblioteca..")
                .because("M15 no depende de documental ni de contratos: el documento a firmar se referencia de "
                        + "forma polimórfica (Arquitectura.md §3, nota de arquitectura de M15); la validación de "
                        + "firmante activo llega por un puerto pequeño que recuca-arranque implementa "
                        + "(precedente DEC-066), nunca por dependencia directa a ningún otro contexto")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..", "co.recuca.biblioteca..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.firma..")
                .because("la frontera es simétrica: ningún módulo construido depende todavía de M15; cuando M04 "
                        + "lo haga (CU-034/035/036, DEC-097), será una dependencia real y deliberada")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.reportes..")
                .should().dependOnClassesThat().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..", "co.recuca.biblioteca..",
                        "co.recuca.firma..")
                .because("M13 lee de M05 y M07 por dos puertos de lectura que recuca-arranque implementa "
                        + "(DEC-066, DEC-204): un reporte que dependiera de las entidades de otro módulo podría "
                        + "acabar escribiendo en él (nota de arquitectura de M13)")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..", "co.recuca.biblioteca..",
                        "co.recuca.firma..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.reportes..")
                .because("los reportes son la última capa de lectura: ningún módulo de negocio depende de ellos")
                .check(clases);

        noClasses().that().resideInAPackage("co.recuca.capacitaciones..")
                .should().dependOnClassesThat().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..", "co.recuca.biblioteca..",
                        "co.recuca.firma..", "co.recuca.reportes..")
                .because("M09 lee empleados por un puerto pequeño y avisa por otro, que recuca-arranque implementa "
                        + "sobre M02, M01 y M14 (DEC-066, DEC-205); depender de sus clases rompería la frontera")
                .check(clases);

        noClasses().that().resideInAnyPackage("co.recuca.empleados..", "co.recuca.seguridad..",
                        "co.recuca.documental..", "co.recuca.contratos..", "co.recuca.notificaciones..",
                        "co.recuca.novedades..", "co.recuca.asistencia..", "co.recuca.biblioteca..",
                        "co.recuca.firma..", "co.recuca.reportes..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.capacitaciones..")
                .because("la frontera es simétrica: ningún módulo de negocio depende de M09")
                .check(clases);
    }

    /**
     * G · La estructura de paquetes, sin la cual las demás reglas se evaden.
     *
     * <p>Todas las reglas de capa seleccionan por {@code ..dominio..} y
     * {@code ..aplicacion..}. Una clase colocada en {@code co.recuca.empleados.servicio}
     * o {@code ...modelo} <b>no la selecciona ninguna</b>, y podría importar
     * Spring, JPA y la infraestructura sin que nada protestara. Esta regla cierra
     * esa vía de escape.</p>
     */
    @Test
    @DisplayName("los módulos de contexto solo tienen dominio y aplicación")
    void losModulosDeContextoTienenLaEstructuraEsperada() {
        classes().that().resideInAnyPackage("co.recuca.seguridad..", "co.recuca.empleados..", "co.recuca.documental..",
                "co.recuca.contratos..", "co.recuca.notificaciones..", "co.recuca.novedades..",
                "co.recuca.asistencia..", "co.recuca.biblioteca..", "co.recuca.firma..", "co.recuca.reportes..",
                "co.recuca.capacitaciones..")
                .should().resideInAnyPackage("..dominio..", "..aplicacion..")
                .because("crear un paquete nuevo dejaría la clase fuera del alcance de todas las demás reglas")
                .check(clases);
    }

    @Test
    @DisplayName("el dominio no conoce Spring")
    void elDominioNoConoceSpring() {
        ArchRule regla = noClasses()
                .that().resideInAPackage("..dominio..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..");
        regla.check(clases);
    }

    @Test
    @DisplayName("el dominio no conoce JPA ni ninguna tecnología de persistencia")
    void elDominioNoConoceJpa() {
        ArchRule regla = noClasses()
                .that().resideInAPackage("..dominio..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("jakarta.persistence..", "org.hibernate..", "java.sql..", "javax.sql..");
        regla.check(clases);
    }

    @Test
    @DisplayName("la capa de aplicación no conoce Spring ni la web")
    void laAplicacionNoConoceSpringNiWeb() {
        ArchRule regla = noClasses()
                .that().resideInAPackage("..aplicacion..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.servlet..", "jakarta.persistence..");
        regla.check(clases);
    }

    @Test
    @DisplayName("ni el dominio ni la aplicación dependen de la infraestructura")
    void elNucleoNoDependeDeLaCapaExterna() {
        ArchRule regla = noClasses()
                .that().resideInAnyPackage("..dominio..", "..aplicacion..")
                .should().dependOnClassesThat().resideInAPackage("co.recuca.arranque..");
        regla.check(clases);
    }

    @Test
    @DisplayName("los controladores no hablan directamente con los repositorios JPA")
    void losControladoresNoTocanJpa() {
        // Deben pasar por un caso de uso: si el controlador consulta la base
        // directamente, la regla de negocio acaba escrita en el borde HTTP y deja
        // de aplicarse cuando esa misma operación llega por otra vía.
        ArchRule regla = noClasses()
                .that().resideInAPackage("..web..")
                .should().dependOnClassesThat().resideInAPackage("..persistencia..");
        regla.check(clases);
    }

    @Test
    @DisplayName("las entidades JPA se quedan en la capa de persistencia")
    void lasEntidadesJpaNoSalenDeSuCapa() {
        ArchRule regla = classes()
                .that().areAnnotatedWith(jakarta.persistence.Entity.class)
                .should().resideInAPackage("..persistencia..");
        regla.check(clases);
    }

    @Test
    @DisplayName("nadie llama a Instant.now() fuera de la capa externa")
    void elTiempoLlegaPorElPuertoReloj() {
        // El dominio recibe el instante como parámetro y la aplicación lo pide al
        // puerto Reloj. Una llamada estática incrustada haría intestable toda
        // regla que dependa de fechas: caducidad, bloqueo, vencimientos.
        // No basta con Instant.now(): los tres eventos de M02 llevan campos
        // LocalDate, de modo que CU-017 y CU-127 son exactamente el sitio donde
        // alguien pondrá LocalDate.now() en la capa de aplicación. La regla cubre
        // ahora todo lo que devuelve «ahora» sin pasar por el puerto.
        ArchRule regla = noClasses()
                .that().resideInAnyPackage("..dominio..", "..aplicacion..")
                .should().callMethodWhere(describe("cualquier reloj del sistema",
                        llamada -> {
                            String tipo = llamada.getTargetOwner().getName();
                            String metodo = llamada.getName();
                            return (metodo.equals("now") && tipo.startsWith("java.time."))
                                    || (tipo.equals("java.lang.System")
                                        && (metodo.equals("currentTimeMillis") || metodo.equals("nanoTime")));
                        }))
                .because("el instante llega por el puerto Reloj; una llamada estática hace intestable "
                        + "toda regla que dependa de fechas: caducidad, bloqueo, vencimientos");
        regla.check(clases);
    }

    /**
     * G · Los controladores pasan por el caso de uso, no por el repositorio.
     *
     * <p>La regla que prohíbe {@code ..web..} → {@code ..persistencia..} no
     * impedía que un controlador se inyectara el <b>repositorio</b> directamente y
     * consultara la base saltándose el caso de uso —y con él, la auditoría y la
     * transacción—.</p>
     *
     * <p>La prohibición es por <b>repositorio</b>, no por paquete: los registros de
     * lectura que los puertos declaran ({@code ResumenDeCargo},
     * {@code ResumenDeElemento}, {@code ActorDeLaOperacion}) viven en
     * {@code ..aplicacion.puerto..} y el controlador tiene que poder usarlos —son
     * el resultado que el caso de uso le devuelve—. Prohibir el paquete entero
     * habría convertido la regla en un obstáculo que alguien acabaría relajando,
     * que es la peor clase de regla.</p>
     */
    @Test
    @DisplayName("los controladores no se saltan el caso de uso")
    void losControladoresPasanPorElCasoDeUso() {
        noClasses().that().resideInAPackage("..web..")
                .should().dependOnClassesThat(describe("un repositorio",
                        (com.tngtech.archunit.core.domain.JavaClass c) ->
                                c.getSimpleName().endsWith("Repositorio")
                                        && c.getPackageName().contains(".aplicacion.puerto")))
                .because("saltarse el caso de uso se salta también su auditoría (RN-07) y su transacción")
                .check(clases);
    }
}
