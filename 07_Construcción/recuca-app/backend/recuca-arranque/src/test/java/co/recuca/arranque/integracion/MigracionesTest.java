package co.recuca.arranque.integracion;

import co.recuca.arranque.soporte.BaseDeDatosDePruebas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba que las migraciones producen exactamente el esquema verificado.
 *
 * <p>Es la prueba que evita la avería más silenciosa de todas: que el documento
 * de diseño diga una cosa y la base creada diga otra. Cuenta tablas por esquema
 * contra las cifras que el Diccionario de Datos v2.0 publica.</p>
 */
@DisplayName("Migraciones Flyway")
class MigracionesTest extends BaseDeDatosDePruebas {

    /**
     * Los catorce esquemas de negocio. Las consultas se acotan a esta lista y NO
     * a «todo lo que no sea catálogo del sistema», porque en {@code public} vive
     * además {@code flyway_schema_history}, que es contabilidad de la herramienta
     * de migración y no forma parte del modelo: contarla haría que el número de
     * tablas dejara de coincidir con el del Diccionario de Datos.
     */
    private static final String ESQUEMAS = """
            ('compartido','seguridad','empleados','documental','contratos','novedades',
             'asistencia','seguridad_social','notificaciones','biblioteca',
             'firma','capacitaciones','sst','reportes')
            """;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("crea los catorce esquemas del modelo")
    void creaLosCatorceEsquemas() {
        Integer esquemas = jdbc.queryForObject("""
                SELECT count(*) FROM information_schema.schemata
                WHERE schema_name IN ('compartido','seguridad','empleados','documental','contratos',
                                      'novedades','asistencia','seguridad_social','notificaciones',
                                      'biblioteca','firma','capacitaciones','sst','reportes')
                """, Integer.class);
        assertThat(esquemas).isEqualTo(14);
    }

    @Test
    @DisplayName("crea las 83 tablas lógicas, sin contar particiones (78 hasta V27; V28 añade cinco de M09)")
    void creaLasOchentaYTresTablas() {
        Integer tablas = jdbc.queryForObject("""
                SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE c.relkind IN ('r','p')
                  AND n.nspname IN %s
                  AND NOT EXISTS (SELECT 1 FROM pg_inherits i WHERE i.inhrelid = c.oid)
                """.formatted(ESQUEMAS), Integer.class);
        assertThat(tablas).isEqualTo(83);
    }

    @Test
    @DisplayName("toda tabla y toda columna llevan comentario")
    void todoEstaDocumentado() {
        Integer sinComentario = jdbc.queryForObject("""
                SELECT count(*) FROM pg_attribute a
                JOIN pg_class c ON c.oid = a.attrelid
                JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE c.relkind IN ('r','p') AND a.attnum > 0 AND NOT a.attisdropped
                  AND n.nspname IN %s
                  AND NOT EXISTS (SELECT 1 FROM pg_inherits i WHERE i.inhrelid = c.oid)
                  AND col_description(c.oid, a.attnum) IS NULL
                """.formatted(ESQUEMAS), Integer.class);
        // El Diccionario de Datos se genera desde estos comentarios: una columna
        // sin comentario es una fila vacía en el documento entregado.
        assertThat(sinComentario).isZero();
    }

    @Test
    @DisplayName("instala las cuatro extensiones que el esquema necesita")
    void instalaLasExtensiones() {
        Integer extensiones = jdbc.queryForObject(
                "SELECT count(*) FROM pg_extension WHERE extname IN ('citext','btree_gist','pgcrypto','pg_trgm')",
                Integer.class);
        assertThat(extensiones).isEqualTo(4);
    }

    @Test
    @DisplayName("carga los catálogos del Anexo D y deja vacíos cargo y turno")
    void cargaInicialConsistente() {
        Integer catalogos = jdbc.queryForObject(
                "SELECT count(*) FROM empleados.catalogo_parametrico", Integer.class);
        assertThat(catalogos).isEqualTo(10);

        Integer cargos = jdbc.queryForObject("SELECT count(*) FROM empleados.cargo", Integer.class);
        Integer turnos = jdbc.queryForObject("""
                SELECT count(*) FROM empleados.elemento_catalogo e
                JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
                WHERE p.codigo = 'TURNO'
                """, Integer.class);
        // Vacíos a propósito: ningún anexo define los cargos ni los turnos de
        // Recuca, y precargarlos con valores inventados los metería en fichas reales.
        assertThat(cargos).isZero();
        assertThat(turnos).isZero();
    }

    @Test
    @DisplayName("la bitácora queda particionada por año con partición por defecto")
    void bitacoraParticionada() {
        Integer particiones = jdbc.queryForObject("""
                SELECT count(*) FROM pg_inherits i
                WHERE i.inhparent = 'compartido.registro_auditoria'::regclass
                """, Integer.class);
        assertThat(particiones).isGreaterThanOrEqualTo(3);
    }
}
