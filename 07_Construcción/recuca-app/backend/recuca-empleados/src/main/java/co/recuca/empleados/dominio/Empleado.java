package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * La ficha del empleado (CU-007, CU-008). <b>Agregado raíz del sistema:</b>
 * documentos, contratos, novedades, capacitaciones y la cuenta de acceso cuelgan
 * de él.
 *
 * <h2>Cómo está organizado</h2>
 *
 * <p>Los treinta y ocho campos almacenados del Anexo D se agrupan en seis objetos
 * de valor, uno por grupo del anexo. No es decoración: un constructor de treinta
 * y ocho parámetros del mismo tipo es un sitio donde dos argumentos intercambiados
 * compilan sin protestar, y el error solo aparece cuando alguien lee la ficha de
 * una persona y encuentra el apellido en el nombre.</p>
 *
 * <h2>Lo que este agregado NO comprueba</h2>
 *
 * <p><b>Unicidad de cédula y de correo.</b> Las hacen cumplir
 * {@code uq_empleado_identidad} y {@code uq_empleado_correo} sobre columnas
 * {@code citext} (DEC-050). Comprobarlas aquí daría dos verdades y una condición
 * de carrera entre la consulta y la inserción.</p>
 *
 * <p><b>Que cada valor de selección pertenezca a su catálogo.</b> La clave foránea
 * apunta a {@code elemento_catalogo} en general, de modo que la base aceptaría
 * sin protestar un valor de GENERO puesto en el campo del turno. Eso lo comprueba
 * el caso de uso, que es quien tiene acceso al catálogo; aquí no hay forma de
 * saberlo sin darle al agregado una dependencia hacia el repositorio.</p>
 *
 * <h2>Lo que sí es suyo, y por qué</h2>
 *
 * <p>La <b>inmutabilidad de la cédula</b> (RN-01, CU-008 FE-02) no se comprueba:
 * se hace imposible. No existe ninguna operación que reemplace el documento, de
 * modo que ninguna pantalla futura podrá cambiarlo por descuido. Es la diferencia
 * entre una regla que se valida y una que no se puede violar.</p>
 */
public final class Empleado {

    /**
     * Sustituto del valor real en la bitácora para los campos que no deben quedar
     * escritos en claro (Ley 1581 de 2012, artículo 5).
     *
     * <p>Hoy solo lo usan los hábitos de vida y salud. El razonamiento: esa
     * columna es {@code bytea} porque va cifrada, y volcar su contenido en el
     * {@code valor_nuevo} de un asiento —{@code jsonb} en claro, de retención
     * indefinida y solo inserción— dejaría el dato expuesto para siempre y
     * anularía el cifrado que la propia ficha aplica. La bitácora conserva
     * <b>que</b> el campo cambió, quién y cuándo, que es lo que RF-EMP-05
     * persigue; el valor vive en su columna cifrada, que es donde debe estar.</p>
     */
    public static final String VALOR_NO_REGISTRADO = "«dato sensible: no se registra en la bitácora»";

    private final EmpleadoId id;                  // nulo mientras no se ha persistido
    private final DocumentoIdentidad documento;   // RN-01: inmutable, sin mutador
    private Identidad identidad;
    private DatosMedicosYDeEmergencia datosMedicos;
    private DatosLaborales datosLaborales;
    private PerfilSocial perfilSocial;
    private InformacionDeVida informacionDeVida;
    private Tallas tallas;
    private EstadoDelEmpleado estado;

    private Empleado(EmpleadoId id, DocumentoIdentidad documento, Identidad identidad,
                     DatosMedicosYDeEmergencia datosMedicos, DatosLaborales datosLaborales,
                     PerfilSocial perfilSocial, InformacionDeVida informacionDeVida,
                     Tallas tallas, EstadoDelEmpleado estado) {
        this.id = id;
        this.documento = documento;
        this.identidad = identidad;
        this.datosMedicos = datosMedicos;
        this.datosLaborales = datosLaborales;
        this.perfilSocial = perfilSocial;
        this.informacionDeVida = informacionDeVida;
        this.tallas = tallas;
        this.estado = estado;
    }

    /**
     * CU-007 pasos 4 a 7 · empleado nuevo, en estado ACTIVO.
     *
     * <p>Nace <b>activo y sin cuenta de acceso</b>, que es un estado válido y
     * frecuente: la cuenta la crea CU-003 como paso independiente (RF-USR-01,
     * criterio de aceptación 4). CU-007 no incluye a CU-003.</p>
     *
     * <p>Recibe {@code hoy} en lugar de consultarlo, para que FE-03 sea
     * comprobable sin depender de la fecha de la máquina.</p>
     */
    public static Empleado registrar(DocumentoIdentidad documento,
                                     Identidad identidad,
                                     DatosMedicosYDeEmergencia datosMedicos,
                                     DatosLaborales datosLaborales,
                                     PerfilSocial perfilSocial,
                                     InformacionDeVida informacionDeVida,
                                     Tallas tallas,
                                     LocalDate hoy) {
        Objects.requireNonNull(documento, "El documento de identidad es obligatorio");
        Objects.requireNonNull(identidad, "Los datos de identidad son obligatorios");
        Objects.requireNonNull(hoy, "Hace falta la fecha de hoy para validar FE-03");

        identidad.exigirCoherenciaCon(hoy);
        exigirExpedicionPosteriorAlNacimiento(documento, identidad, hoy);

        return new Empleado(null, documento, identidad, datosMedicos, datosLaborales,
                perfilSocial,
                informacionDeVida == null ? InformacionDeVida.VACIA : informacionDeVida,
                tallas == null ? Tallas.VACIAS : tallas,
                EstadoDelEmpleado.ACTIVO);
    }

    /**
     * Reconstrucción desde la base. <b>No revalida</b>, por la misma razón que
     * {@code Cargo.rehidratar}: un agregado no debe poder rechazar lo que su
     * propia tabla admite. Si el guion de puesta en marcha insertó una ficha que
     * la validación de entrada no habría aceptado, revalidar al leer haría que la
     * pantalla entera dejara de cargar por culpa de una fila.
     */
    public static Empleado rehidratar(EmpleadoId id, DocumentoIdentidad documento,
                                      Identidad identidad, DatosMedicosYDeEmergencia datosMedicos,
                                      DatosLaborales datosLaborales, PerfilSocial perfilSocial,
                                      InformacionDeVida informacionDeVida, Tallas tallas,
                                      EstadoDelEmpleado estado) {
        return new Empleado(id, documento, identidad, datosMedicos, datosLaborales,
                perfilSocial, informacionDeVida, tallas, estado);
    }

    /**
     * CU-008 pasos 3 a 5 · edición, devolviendo qué cambió.
     *
     * <p>Devuelve la lista de campos modificados con su valor anterior y el nuevo
     * porque eso es lo que el caso de uso tiene que auditar (RF-EMP-05, criterio
     * de aceptación 1). Calcularlo aquí y no en la capa de aplicación evita que
     * quien audite tenga que conocer la estructura interna de la ficha, y hace
     * que una ficha guardada sin cambios reales no genere un asiento vacío.</p>
     *
     * <p><b>El documento no es parámetro</b> (CU-008 FE-02, RN-01) y el correo se
     * bloquea cuando el empleado ya usó su cuenta (CU-008 FE-01, RF-USR-01). Que
     * lo haya usado o no lo sabe M01, no M02: llega como parámetro por un puerto
     * diminuto, no consultando la tabla de cuentas (DEC-066).</p>
     *
     * @param correoBloqueado si el empleado ya realizó su primer inicio de sesión
     * @return los campos que efectivamente cambiaron; vacío si la edición no alteró nada
     */
    public List<CampoModificado> editar(Identidad identidadNueva,
                                        DatosMedicosYDeEmergencia datosMedicosNuevos,
                                        DatosLaborales datosLaboralesNuevos,
                                        PerfilSocial perfilSocialNuevo,
                                        InformacionDeVida informacionDeVidaNueva,
                                        Tallas tallasNuevas,
                                        boolean correoBloqueado,
                                        LocalDate hoy) {
        Objects.requireNonNull(identidadNueva, "Los datos de identidad son obligatorios");
        Objects.requireNonNull(hoy, "Hace falta la fecha de hoy para validar FE-03");

        if (correoBloqueado && !identidad.correo().equalsIgnoreCase(identidadNueva.correo())) {
            // No es un permiso que falte: el correo ES la identidad de acceso del
            // empleado (RF-USR-01, DEC-017). Cambiarlo después del primer ingreso
            // dejaría a la persona sin poder entrar con lo que conoce, y sin vía
            // de recuperación, porque el enlace se envía a ese mismo correo.
            throw new ReglaDeNegocioViolada("CORREO_INMUTABLE",
                    "El correo es la identidad de acceso del empleado y ya no puede cambiarse "
                    + "porque él ya inició sesión (CU-008 FE-01, RF-USR-01).");
        }

        identidadNueva.exigirCoherenciaCon(hoy);
        exigirExpedicionPosteriorAlNacimiento(documento, identidadNueva, hoy);

        Map<String, String> antes = comoCampos();

        this.identidad = identidadNueva;
        this.datosMedicos = datosMedicosNuevos;
        this.datosLaborales = datosLaboralesNuevos;
        this.perfilSocial = perfilSocialNuevo;
        this.informacionDeVida = informacionDeVidaNueva == null
                ? InformacionDeVida.VACIA : informacionDeVidaNueva;
        this.tallas = tallasNuevas == null ? Tallas.VACIAS : tallasNuevas;

        return diferencias(antes, comoCampos());
    }

    /** CU-017 paso 6. El periodo lo cierra {@link PeriodoLaboral}; aquí solo cambia el estado. */
    public void retirar() {
        if (estado == EstadoDelEmpleado.RETIRADO) {
            throw new ReglaDeNegocioViolada("EMPLEADO_YA_RETIRADO",
                    "El vínculo del empleado ya está terminado (CU-017 FE-01).");
        }
        this.estado = EstadoDelEmpleado.RETIRADO;
    }

    /** CU-127 paso 5. No crea un empleado nuevo: reactiva el existente (RN-01, RN-13). */
    public void reintegrar() {
        if (estado == EstadoDelEmpleado.ACTIVO) {
            throw new ReglaDeNegocioViolada("EMPLEADO_YA_ACTIVO",
                    "El empleado está activo; no procede el reingreso (CU-127 FE-01).");
        }
        this.estado = EstadoDelEmpleado.ACTIVO;
    }

    /**
     * La ficha como pares código→valor, con los códigos de {@code campo_empleado}.
     *
     * <p>Es la representación que la auditoría necesita y la única forma de
     * calcular el diferencial de CU-008 sin escribir treinta y ocho comparaciones
     * a mano —treinta y ocho oportunidades de olvidar una, y el olvido sería
     * silencioso: el campo cambiaría y la bitácora no lo diría—.</p>
     *
     * <p>El documento no aparece: es inmutable, de modo que nunca puede figurar
     * como cambio, y repetirlo en cada asiento solo engordaría la bitácora.</p>
     */
    public Map<String, String> comoCampos() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("nombres", identidad.nombres());
        m.put("apellidos", identidad.apellidos());
        m.put("fecha_nacimiento", texto(identidad.fechaNacimiento()));
        m.put("correo", identidad.correo());
        m.put("celular", identidad.celular());

        m.put("grupo_sanguineo", datosMedicos.grupoSanguineo().literal());
        m.put("contacto_emergencia_nombre", datosMedicos.contactoNombre());
        m.put("contacto_emergencia_telefono", datosMedicos.contactoTelefono());
        m.put("parentesco", datosMedicos.parentesco());

        m.put("cargo_id", texto(datosLaborales.cargo()));
        m.put("turno_elemento_id", texto(datosLaborales.turno()));
        m.put("salario_base", texto(datosLaborales.salarioBase()));
        m.put("eps", datosLaborales.eps());
        m.put("arl", datosLaborales.arl());
        m.put("fondo_pension", datosLaborales.fondoPension());
        m.put("caja_compensacion", datosLaborales.cajaCompensacion());

        m.put("genero_elemento_id", texto(perfilSocial.genero()));
        m.put("etnia_elemento_id", texto(perfilSocial.etnia()));
        m.put("discapacidad_elemento_id", texto(perfilSocial.discapacidad()));
        m.put("estado_civil_elemento_id", texto(perfilSocial.estadoCivil()));
        m.put("tipo_vivienda_elemento_id", texto(perfilSocial.tipoVivienda()));
        m.put("medio_transporte_elemento_id", texto(perfilSocial.medioTransporte()));
        m.put("nivel_escolaridad_elemento_id", texto(perfilSocial.nivelEscolaridad()));
        m.put("nivel_sisben_elemento_id", texto(perfilSocial.nivelSisben()));
        m.put("ciudad_residencia", perfilSocial.ciudadResidencia());
        m.put("profesion", perfilSocial.profesion());
        m.put("personas_a_cargo", texto(perfilSocial.personasACargo()));
        m.put("ingresos_adicionales", texto(perfilSocial.ingresosAdicionales()));
        m.put("es_cabeza_de_familia", texto(perfilSocial.esCabezaDeFamilia()));

        // El valor NO: es dato de salud y la bitácora es de retención indefinida.
        m.put("habitos_vida_salud", informacionDeVida.habitosVidaSalud() == null
                ? null : VALOR_NO_REGISTRADO);
        m.put("desplazamiento_casa_trabajo", informacionDeVida.desplazamientoCasaTrabajo());
        m.put("hobby", informacionDeVida.hobby());

        m.put("talla_superior", tallas.superior());
        m.put("talla_inferior", tallas.inferior());
        m.put("talla_calzado", tallas.calzado());
        return m;
    }

    /**
     * Diferencial entre dos instantáneas de la ficha.
     *
     * <p>Los hábitos de vida y salud son el único campo que este método no puede
     * comparar de verdad: sus dos instantáneas dicen {@link #VALOR_NO_REGISTRADO}
     * tanto si el texto cambió como si no. Se resuelve fuera, comparando el valor
     * real antes de sustituirlo —lo hace {@code EditarEmpleado}—, y aquí queda
     * escrito para que nadie confíe en este diferencial para ese campo.</p>
     */
    private static List<CampoModificado> diferencias(Map<String, String> antes,
                                                     Map<String, String> despues) {
        List<CampoModificado> cambios = new ArrayList<>();
        for (Map.Entry<String, String> e : despues.entrySet()) {
            String anterior = antes.get(e.getKey());
            if (!Objects.equals(anterior, e.getValue())) {
                cambios.add(new CampoModificado(e.getKey(), anterior, e.getValue()));
            }
        }
        return List.copyOf(cambios);
    }

    /**
     * {@code ck_empleado_expedicion} exige que la expedición sea posterior al
     * nacimiento, y aquí se traduce a un mensaje antes de que la base lo rechace.
     *
     * <p>No es duplicar la restricción sino anticiparla: llegar a la base con esto
     * produciría un 409 correcto pero tardío, después de haber intentado escribir.
     * La restricción sigue siendo la que manda; esto solo evita el viaje.</p>
     */
    private static void exigirExpedicionPosteriorAlNacimiento(DocumentoIdentidad documento,
                                                              Identidad identidad,
                                                              LocalDate hoy) {
        if (!documento.fechaExpedicion().isAfter(identidad.fechaNacimiento())) {
            throw new ReglaDeNegocioViolada("EXPEDICION_ANTERIOR_AL_NACIMIENTO",
                    "La fecha de expedición del documento debe ser posterior a la de nacimiento "
                    + "(CU-007 FE-03).");
        }
        if (documento.fechaExpedicion().isAfter(hoy)) {
            throw new ReglaDeNegocioViolada("EXPEDICION_FUTURA",
                    "La fecha de expedición del documento no puede ser futura (CU-007 FE-03).");
        }
    }

    private static String texto(Object valor) {
        return valor == null ? null : valor.toString();
    }

    public Optional<EmpleadoId> id()                     { return Optional.ofNullable(id); }
    public DocumentoIdentidad documento()                { return documento; }
    public Identidad identidad()                         { return identidad; }
    public DatosMedicosYDeEmergencia datosMedicos()      { return datosMedicos; }
    public DatosLaborales datosLaborales()               { return datosLaborales; }
    public PerfilSocial perfilSocial()                   { return perfilSocial; }
    public InformacionDeVida informacionDeVida()         { return informacionDeVida; }
    public Tallas tallas()                               { return tallas; }
    public EstadoDelEmpleado estado()                    { return estado; }
    public boolean estaActivo()                          { return estado.estaActivo(); }

    /** RF-EMP-08 · la edad se calcula; no es un campo digitable ni almacenado. */
    public int edadEn(LocalDate hoy) {
        return identidad.edadEn(hoy);
    }

    @Override
    public String toString() {
        return "Empleado[id=" + id + ", documento=" + documento.tipo() + " " + documento.numero()
                + ", estado=" + estado + "]";
    }
}
