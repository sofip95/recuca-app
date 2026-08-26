package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.EstadoDelEmpleado;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.Tallas;
import co.recuca.empleados.dominio.TipoDocumento;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Persistencia de la ficha del empleado (CU-007, CU-008).
 *
 * <h2>Por qué este adaptador usa JDBC y no JPA, a diferencia de cargos y catálogos</h2>
 *
 * <p>Por una sola columna: {@code habitos_vida_salud}. Es dato de salud —categoría
 * sensible del artículo 5 de la Ley 1581— y va <b>cifrada</b> con pgcrypto, que es
 * el criterio C10 del modelo de datos y lo que explica que su tipo sea
 * {@code bytea}. Cifrar y descifrar son funciones del motor, {@code
 * pgp_sym_encrypt} y {@code pgp_sym_decrypt}, y solo pueden invocarse dentro de la
 * sentencia.</p>
 *
 * <p>Con JPA harían falta dos sentencias por escritura y dos por lectura —la de la
 * entidad y la de la columna cifrada—, y las dos tendrían que mantenerse
 * coherentes a mano. Con JDBC son una y una, con el cifrado escrito donde se ve.
 * DEC-061 pide separar las entidades JPA de los agregados, que es lo que hace este
 * adaptador de otra forma: el mapeo es explícito y el agregado sigue sin conocer
 * la persistencia.</p>
 *
 * <p><b>Precio que se paga:</b> {@code ddl-auto: validate} no cubre esta tabla,
 * porque no hay entidad que validar. Lo cubre {@code MigracionesTest}, que
 * comprueba el esquema real contra el diccionario de datos, y lo cubre sobre todo
 * el hecho de que cada columna aparezca escrita en las sentencias de aquí: un
 * cambio de esquema que no se refleje rompe la prueba de integración en el acto.</p>
 *
 * <h2>Sobre la clave de cifrado</h2>
 *
 * <p>Llega por variable de entorno y no está en {@code application.yml} ni en el
 * código (RF-USR-14, RF-USR-16, OWASP A07). La aplicación <b>no arranca sin
 * ella</b>, y es deliberado: un valor por omisión convertiría el cifrado en
 * decorativo el día que alguien desplegara sin configurarla, y nadie lo notaría,
 * porque todo seguiría funcionando.</p>
 *
 * <p><b>Riesgo residual, escrito para que se tenga presente:</b> con pgcrypto la
 * clave viaja al servidor de base de datos en cada sentencia que toca esa columna.
 * Va como parámetro enlazado y no concatenada en el texto, de modo que no aparece
 * en el registro de sentencias en operación normal; sí podría aparecer si alguien
 * activara {@code log_statement = 'all'} junto con el registro de parámetros. La
 * alternativa —cifrar en la aplicación con AES-GCM, sin que la clave salga del
 * proceso— es más fuerte frente a un servidor de base de datos comprometido, y no
 * se adoptó porque el criterio C10 del modelo de datos nombra pgcrypto de forma
 * explícita y esa decisión no se cambia desde el código. Queda registrado como
 * punto a revisar.</p>
 */
@Repository
@Transactional
public class EmpleadoAdaptador implements EmpleadoRepositorio {

    /**
     * Las columnas de la ficha, con los hábitos descifrados en la propia consulta.
     *
     * <p>{@code ::text} sobre las columnas {@code citext} porque el controlador
     * JDBC las reporta como {@code OTHER} y {@code getString} devolvería la
     * representación binaria.</p>
     */
    private static final String COLUMNAS = """
            id, identidad_tipo, identidad_numero::text AS identidad_numero,
            identidad_fecha_expedicion, nombres, apellidos, fecha_nacimiento,
            correo::text AS correo, celular, estado, cargo_id, turno_elemento_id,
            salario_base, eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
            contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
            genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id,
            estado_civil_elemento_id, tipo_vivienda_elemento_id, medio_transporte_elemento_id,
            nivel_escolaridad_elemento_id, nivel_sisben_elemento_id, ciudad_residencia,
            profesion, personas_a_cargo, ingresos_adicionales, es_cabeza_de_familia,
            CASE WHEN habitos_vida_salud IS NULL THEN NULL
                 ELSE pgp_sym_decrypt(habitos_vida_salud, ?::text) END AS habitos_vida_salud,
            desplazamiento_casa_trabajo, hobby, talla_superior, talla_inferior, talla_calzado
            """;

    private static final String INSERCION = """
            INSERT INTO empleados.empleado (
                identidad_tipo, identidad_numero, identidad_fecha_expedicion, nombres, apellidos,
                fecha_nacimiento, correo, celular, estado, cargo_id, turno_elemento_id,
                salario_base, eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
                contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
                genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id,
                estado_civil_elemento_id, tipo_vivienda_elemento_id, medio_transporte_elemento_id,
                nivel_escolaridad_elemento_id, nivel_sisben_elemento_id, ciudad_residencia,
                profesion, personas_a_cargo, ingresos_adicionales, es_cabeza_de_familia,
                habitos_vida_salud, desplazamiento_casa_trabajo, hobby,
                talla_superior, talla_inferior, talla_calzado)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                    ?, ?, ?, ?, ?, ?, ?,
                    CASE WHEN ?::text IS NULL THEN NULL ELSE pgp_sym_encrypt(?::text, ?::text) END,
                    ?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String ACTUALIZACION = """
            UPDATE empleados.empleado SET
                nombres = ?, apellidos = ?, fecha_nacimiento = ?, correo = ?, celular = ?,
                estado = ?, cargo_id = ?, turno_elemento_id = ?, salario_base = ?,
                eps = ?, arl = ?, fondo_pension = ?, caja_compensacion = ?, grupo_sanguineo = ?,
                contacto_emergencia_nombre = ?, contacto_emergencia_telefono = ?, parentesco = ?,
                genero_elemento_id = ?, etnia_elemento_id = ?, discapacidad_elemento_id = ?,
                estado_civil_elemento_id = ?, tipo_vivienda_elemento_id = ?,
                medio_transporte_elemento_id = ?, nivel_escolaridad_elemento_id = ?,
                nivel_sisben_elemento_id = ?, ciudad_residencia = ?, profesion = ?,
                personas_a_cargo = ?, ingresos_adicionales = ?, es_cabeza_de_familia = ?,
                habitos_vida_salud = CASE WHEN ?::text IS NULL THEN NULL
                                          ELSE pgp_sym_encrypt(?::text, ?::text) END,
                desplazamiento_casa_trabajo = ?, hobby = ?,
                talla_superior = ?, talla_inferior = ?, talla_calzado = ?
            WHERE id = ?
            """;

    private final JdbcTemplate jdbc;
    private final String claveDeCifrado;

    public EmpleadoAdaptador(JdbcTemplate jdbc,
                             @Value("${recuca.cifrado.clave-datos-sensibles}") String claveDeCifrado) {
        this.jdbc = jdbc;
        this.claveDeCifrado = claveDeCifrado;
    }

    /**
     * Inserta o actualiza la ficha.
     *
     * <p>La cédula y su tipo <b>no aparecen en la actualización</b>, y esa
     * ausencia es RN-01 hecha SQL: aunque alguien lograra mutar el documento en
     * memoria, esta sentencia no lo escribiría. Es la tercera barrera, después de
     * que el agregado no tenga mutador y de que {@code DatosDeLaFicha} no lo
     * transporte.</p>
     */
    @Override
    public Empleado guardar(Empleado empleado) {
        return empleado.id().isPresent() ? actualizar(empleado) : insertar(empleado);
    }

    private Empleado insertar(Empleado e) {
        DocumentoIdentidad doc = e.documento();
        Identidad i = e.identidad();
        DatosMedicosYDeEmergencia m = e.datosMedicos();
        DatosLaborales l = e.datosLaborales();
        PerfilSocial s = e.perfilSocial();
        InformacionDeVida v = e.informacionDeVida();
        Tallas t = e.tallas();

        Long id = jdbc.queryForObject(INSERCION, Long.class,
                doc.tipo().name(), doc.numero(), Date.valueOf(doc.fechaExpedicion()),
                i.nombres(), i.apellidos(), Date.valueOf(i.fechaNacimiento()), i.correo(), i.celular(),
                e.estado().name(),
                l.cargo().valor(), l.turno().valor(), l.salarioBase(),
                l.eps(), l.arl(), l.fondoPension(), l.cajaCompensacion(),
                m.grupoSanguineo().literal(), m.contactoNombre(), m.contactoTelefono(), m.parentesco(),
                s.genero().valor(), s.etnia().valor(), s.discapacidad().valor(),
                s.estadoCivil().valor(), s.tipoVivienda().valor(), s.medioTransporte().valor(),
                s.nivelEscolaridad().valor(), idONulo(s.nivelSisben()), s.ciudadResidencia(),
                s.profesion(), s.personasACargo(), s.ingresosAdicionales(), s.esCabezaDeFamilia(),
                v.habitosVidaSalud(), v.habitosVidaSalud(), claveDeCifrado,
                v.desplazamientoCasaTrabajo(), v.hobby(),
                t.superior(), t.inferior(), t.calzado());

        return porId(EmpleadoId.de(id)).orElseThrow(
                () -> new IllegalStateException("La ficha recién insertada no se pudo releer"));
    }

    private Empleado actualizar(Empleado e) {
        Identidad i = e.identidad();
        DatosMedicosYDeEmergencia m = e.datosMedicos();
        DatosLaborales l = e.datosLaborales();
        PerfilSocial s = e.perfilSocial();
        InformacionDeVida v = e.informacionDeVida();
        Tallas t = e.tallas();
        long id = e.id().orElseThrow().valor();

        jdbc.update(ACTUALIZACION,
                i.nombres(), i.apellidos(), Date.valueOf(i.fechaNacimiento()), i.correo(), i.celular(),
                e.estado().name(),
                l.cargo().valor(), l.turno().valor(), l.salarioBase(),
                l.eps(), l.arl(), l.fondoPension(), l.cajaCompensacion(),
                m.grupoSanguineo().literal(), m.contactoNombre(), m.contactoTelefono(), m.parentesco(),
                s.genero().valor(), s.etnia().valor(), s.discapacidad().valor(),
                s.estadoCivil().valor(), s.tipoVivienda().valor(), s.medioTransporte().valor(),
                s.nivelEscolaridad().valor(), idONulo(s.nivelSisben()), s.ciudadResidencia(),
                s.profesion(), s.personasACargo(), s.ingresosAdicionales(), s.esCabezaDeFamilia(),
                v.habitosVidaSalud(), v.habitosVidaSalud(), claveDeCifrado,
                v.desplazamientoCasaTrabajo(), v.hobby(),
                t.superior(), t.inferior(), t.calzado(),
                id);

        return porId(EmpleadoId.de(id)).orElseThrow(
                () -> new IllegalStateException("La ficha recién actualizada no se pudo releer"));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Empleado> porId(EmpleadoId id) {
        List<Empleado> fila = jdbc.query(
                "SELECT " + COLUMNAS + " FROM empleados.empleado WHERE id = ?",
                EmpleadoAdaptador::aDominio, claveDeCifrado, id.valor());
        return fila.stream().findFirst();
    }

    /**
     * CU-007 FE-01 y FA-02.
     *
     * <p>La comparación es {@code citext = citext} sin más: la columna ya es
     * insensible a mayúsculas, de modo que aplicarle {@code lower()} aquí habría
     * inutilizado {@code uq_empleado_identidad} como índice de búsqueda —una
     * función sobre la columna impide usar el índice— para no ganar nada.</p>
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<FichaExistente> porNumeroDeDocumento(String numeroDeDocumento) {
        return jdbc.query("""
                SELECT id, estado, nombres, apellidos
                  FROM empleados.empleado
                 WHERE identidad_numero = ?
                """,
                (rs, n) -> new FichaExistente(
                        EmpleadoId.de(rs.getLong("id")),
                        EstadoDelEmpleado.valueOf(rs.getString("estado")),
                        rs.getString("nombres") + " " + rs.getString("apellidos")),
                numeroDeDocumento).stream().findFirst();
    }

    private static Long idONulo(ElementoId id) {
        return id == null ? null : id.valor();
    }

    private static Empleado aDominio(ResultSet rs, int fila) throws SQLException {
        return Empleado.rehidratar(
                EmpleadoId.de(rs.getLong("id")),
                new DocumentoIdentidad(
                        TipoDocumento.valueOf(rs.getString("identidad_tipo")),
                        rs.getString("identidad_numero"),
                        fecha(rs, "identidad_fecha_expedicion")),
                new Identidad(
                        rs.getString("nombres"),
                        rs.getString("apellidos"),
                        fecha(rs, "fecha_nacimiento"),
                        rs.getString("correo"),
                        rs.getString("celular")),
                new DatosMedicosYDeEmergencia(
                        GrupoSanguineo.de(rs.getString("grupo_sanguineo")),
                        rs.getString("contacto_emergencia_nombre"),
                        rs.getString("contacto_emergencia_telefono"),
                        rs.getString("parentesco")),
                new DatosLaborales(
                        CargoId.de(rs.getLong("cargo_id")),
                        ElementoId.de(rs.getLong("turno_elemento_id")),
                        rs.getBigDecimal("salario_base"),
                        rs.getString("eps"),
                        rs.getString("arl"),
                        rs.getString("fondo_pension"),
                        rs.getString("caja_compensacion")),
                new PerfilSocial(
                        ElementoId.de(rs.getLong("genero_elemento_id")),
                        ElementoId.de(rs.getLong("etnia_elemento_id")),
                        ElementoId.de(rs.getLong("discapacidad_elemento_id")),
                        ElementoId.de(rs.getLong("estado_civil_elemento_id")),
                        ElementoId.de(rs.getLong("tipo_vivienda_elemento_id")),
                        ElementoId.de(rs.getLong("medio_transporte_elemento_id")),
                        ElementoId.de(rs.getLong("nivel_escolaridad_elemento_id")),
                        elementoOpcional(rs, "nivel_sisben_elemento_id"),
                        rs.getString("ciudad_residencia"),
                        rs.getString("profesion"),
                        rs.getInt("personas_a_cargo"),
                        importe(rs, "ingresos_adicionales"),
                        rs.getBoolean("es_cabeza_de_familia")),
                new InformacionDeVida(
                        rs.getString("habitos_vida_salud"),
                        rs.getString("desplazamiento_casa_trabajo"),
                        rs.getString("hobby")),
                new Tallas(
                        rs.getString("talla_superior"),
                        rs.getString("talla_inferior"),
                        rs.getString("talla_calzado")),
                EstadoDelEmpleado.valueOf(rs.getString("estado")));
    }

    private static LocalDate fecha(ResultSet rs, String columna) throws SQLException {
        Date d = rs.getDate(columna);
        return d == null ? null : d.toLocalDate();
    }

    private static ElementoId elementoOpcional(ResultSet rs, String columna) throws SQLException {
        long valor = rs.getLong(columna);
        return rs.wasNull() ? null : ElementoId.de(valor);
    }

    private static BigDecimal importe(ResultSet rs, String columna) throws SQLException {
        BigDecimal v = rs.getBigDecimal(columna);
        return rs.wasNull() ? null : v;
    }
}
