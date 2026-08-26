package co.recuca.seguridad.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.seguridad.dominio.error.CredencialInicialCaducada;
import co.recuca.seguridad.dominio.error.CuentaBloqueada;
import co.recuca.seguridad.dominio.error.CuentaDeshabilitada;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Raíz de agregado del contexto de seguridad (MER §5.1).
 *
 * <p>La cuenta es una entidad distinta del empleado: el empleado es la entidad
 * de negocio y la cuenta es el medio de acceso. Un empleado puede existir sin
 * cuenta (DEC-017) y la cuenta de respaldo existe sin empleado (DEC-025).</p>
 *
 * <p><b>Qué custodia esta clase y qué custodia la base.</b> Las restricciones que
 * caben en una fila —el bicondicional de la cuenta de respaldo, la unicidad del
 * correo, la única cuenta administradora principal— las impone PostgreSQL y no
 * se replican aquí: duplicarlas produce dos verdades que se separan con el
 * tiempo. Lo que sí vive aquí son las transiciones: bajo qué condiciones una
 * cuenta puede autenticarse, cuándo se bloquea y cuándo el correo se vuelve
 * inmutable. Eso no es expresable como restricción de tabla, porque depende del
 * estado anterior y no solo del nuevo.</p>
 */
public class CuentaAcceso {

    private final CuentaAccesoId id;                 // null mientras no se ha persistido
    private final EmpleadoId empleadoId;             // null solo en la cuenta de respaldo
    private IdentificadorAcceso identificador;
    private ContrasenaHash contrasenaHash;
    private final Rol rol;
    private final TipoCuenta tipoCuenta;
    private EstadoCuenta estado;
    private boolean cambioObligatorioPendiente;
    private CredencialInicial credencialInicial;     // null si ya cambió la contraseña
    private Bloqueo bloqueo;
    private Instant primerIngresoEn;                 // null si nunca ha entrado

    // ------------------------------------------------------------------
    // Construcción
    // ------------------------------------------------------------------

    private CuentaAcceso(CuentaAccesoId id, EmpleadoId empleadoId, IdentificadorAcceso identificador,
                         ContrasenaHash contrasenaHash, Rol rol, TipoCuenta tipoCuenta,
                         EstadoCuenta estado, boolean cambioObligatorioPendiente,
                         CredencialInicial credencialInicial, Bloqueo bloqueo, Instant primerIngresoEn) {
        this.id = id;
        this.empleadoId = empleadoId;
        this.identificador = Objects.requireNonNull(identificador);
        this.contrasenaHash = Objects.requireNonNull(contrasenaHash);
        this.rol = Objects.requireNonNull(rol);
        this.tipoCuenta = Objects.requireNonNull(tipoCuenta);
        this.estado = Objects.requireNonNull(estado);
        this.cambioObligatorioPendiente = cambioObligatorioPendiente;
        this.credencialInicial = credencialInicial;
        this.bloqueo = bloqueo == null ? Bloqueo.LIMPIO : bloqueo;
        this.primerIngresoEn = primerIngresoEn;

        // Invariante que la base también impone (ck_cuenta_respaldo). Se
        // comprueba aquí para que el error aparezca al construir el objeto y no
        // al hacer flush, donde la traza ya no dice quién lo construyó mal.
        boolean esRespaldo = tipoCuenta == TipoCuenta.RESPALDO;
        if (esRespaldo != (empleadoId == null)) {
            throw new ReglaDeNegocioViolada("CUENTA_RESPALDO_MAL_FORMADA",
                    "La cuenta de respaldo se aprovisiona sin empleado asociado, y toda cuenta "
                            + "que no sea de respaldo debe pertenecer a un empleado (RF-USR-16).");
        }
        if (esRespaldo && rol != Rol.ADMINISTRADOR) {
            throw new ReglaDeNegocioViolada("CUENTA_RESPALDO_SIN_ROL_ADMIN",
                    "La cuenta de respaldo existe para recuperar el acceso administrativo (RF-USR-14).");
        }
    }

    /** Alta de una cuenta nueva con credencial inicial (RF-USR-13). */
    public static CuentaAcceso nueva(EmpleadoId empleadoId, IdentificadorAcceso identificador,
                                     ContrasenaHash hashCredencialInicial, Rol rol,
                                     TipoCuenta tipoCuenta, Instant ahora) {
        return new CuentaAcceso(null, empleadoId, identificador, hashCredencialInicial, rol, tipoCuenta,
                EstadoCuenta.HABILITADA, true, CredencialInicial.emitidaEn(ahora), Bloqueo.LIMPIO, null);
    }

    /** Rehidratación desde la base. Reservado a los adaptadores de persistencia. */
    public static CuentaAcceso rehidratar(CuentaAccesoId id, EmpleadoId empleadoId,
                                          IdentificadorAcceso identificador, ContrasenaHash contrasenaHash,
                                          Rol rol, TipoCuenta tipoCuenta, EstadoCuenta estado,
                                          boolean cambioObligatorioPendiente,
                                          CredencialInicial credencialInicial, Bloqueo bloqueo,
                                          Instant primerIngresoEn) {
        return new CuentaAcceso(Objects.requireNonNull(id), empleadoId, identificador, contrasenaHash,
                rol, tipoCuenta, estado, cambioObligatorioPendiente, credencialInicial, bloqueo, primerIngresoEn);
    }

    // ------------------------------------------------------------------
    // Reglas de autenticación
    // ------------------------------------------------------------------

    /**
     * Comprueba lo que debe cumplirse para abrir sesión, DESPUÉS de haber
     * verificado la contraseña.
     *
     * <p><b>El orden lo fija CU-001 y no es negociable:</b> «las credenciales se
     * validan antes de revelar el estado de la cuenta. Informar "cuenta
     * bloqueada" ante una contraseña errónea confirmaría que ese correo existe,
     * que es el vector de enumeración que RF-USR-06 prohíbe».</p>
     *
     * <p>De ahí el nombre: no responde «¿puede intentarlo?» sino «acertó la
     * contraseña, ¿puede además entrar?». Quien no acierta la contraseña nunca
     * llega hasta aquí y por tanto no distingue una cuenta bloqueada de un
     * correo inexistente.</p>
     *
     * <p>El coste asumido es real y conviene decirlo: cada intento contra una
     * cuenta bloqueada sigue pagando una verificación de hash, deliberadamente
     * lenta. Se acepta porque la alternativa filtra qué correos existen, y eso
     * no caduca a los quince minutos.</p>
     */
    public void exigirQuePuedeAbrirSesion(Instant ahora) {
        if (bloqueo.activoA(ahora)) {
            throw new CuentaBloqueada(bloqueo.bloqueadaHasta());
        }
        if (estado != EstadoCuenta.HABILITADA) {
            throw new CuentaDeshabilitada();
        }
        if (credencialInicialCaducadaA(ahora)) {
            throw new CredencialInicialCaducada();
        }
    }

    private boolean credencialInicialCaducadaA(Instant ahora) {
        return cambioObligatorioPendiente
                && credencialInicial != null
                && credencialInicial.caducadaA(ahora);
    }

    /** Registra un intento fallido y, alcanzado el umbral, bloquea (RF-USR-09). */
    public void registrarIntentoFallido(Instant ahora, int umbral, Duration duracion) {
        this.bloqueo = bloqueo.conFallo(ahora, umbral, duracion);
    }

    public void registrarIntentoFallido(Instant ahora) {
        registrarIntentoFallido(ahora, Bloqueo.INTENTOS_POR_DEFECTO, Bloqueo.DURACION_POR_DEFECTO);
    }

    public boolean acabaDeQuedarBloqueada(Instant ahora) {
        return bloqueo.activoA(ahora);
    }

    /**
     * Autenticación exitosa: reinicia el contador y fija el primer ingreso.
     *
     * <p>Fijar {@code primerIngresoEn} es lo que vuelve inmutable el correo
     * (INV-CTA-05, RF-USR-01). Se hace aquí, dentro del agregado, y no en el
     * caso de uso, porque es una consecuencia de haber entrado, no una decisión
     * de quien orquesta: si dependiera del llamador, bastaría una ruta de acceso
     * nueva que olvidara marcarlo para que el correo siguiera siendo editable
     * indefinidamente.</p>
     *
     * @return el tipo de sesión que corresponde abrir (RN-20)
     */
    public TipoSesion registrarAutenticacionExitosa(Instant ahora) {
        this.bloqueo = bloqueo.reiniciado();
        if (primerIngresoEn == null) {
            this.primerIngresoEn = ahora;
        }
        return cambioObligatorioPendiente ? TipoSesion.RESTRINGIDA : TipoSesion.PLENA;
    }

    // ------------------------------------------------------------------
    // Credenciales
    // ------------------------------------------------------------------

    /** Cambio de contraseña efectivo: cierra la credencial inicial y levanta la restricción. */
    public void cambiarContrasena(ContrasenaHash nuevoHash) {
        this.contrasenaHash = Objects.requireNonNull(nuevoHash);
        this.cambioObligatorioPendiente = false;
        this.credencialInicial = null;
    }

    /** Reemisión de credencial inicial: CU-003 FA-01, CU-130 y el reingreso. */
    public void reemitirCredencialInicial(ContrasenaHash hashCredencial, Instant ahora) {
        this.contrasenaHash = Objects.requireNonNull(hashCredencial);
        this.cambioObligatorioPendiente = true;
        this.credencialInicial = CredencialInicial.emitidaEn(ahora);
        this.bloqueo = Bloqueo.LIMPIO;
    }

    /**
     * Corrección del correo antes del primer ingreso (RF-USR-01, CU-003 FA-01).
     *
     * @throws ReglaDeNegocioViolada si la cuenta ya se usó
     */
    public void corregirIdentificador(IdentificadorAcceso nuevo) {
        if (primerIngresoEn != null) {
            throw new ReglaDeNegocioViolada("CORREO_INMUTABLE",
                    "El correo es la identidad de acceso del empleado y no puede modificarse "
                            + "después de su primer inicio de sesión (RF-USR-01).");
        }
        this.identificador = Objects.requireNonNull(nuevo);
    }

    // ------------------------------------------------------------------
    // Ciclo de vida
    // ------------------------------------------------------------------

    /** RN-11 y RF-USR-11: el retiro del empleado deshabilita su cuenta. */
    public void deshabilitar() {
        this.estado = EstadoCuenta.DESHABILITADA;
    }

    public void habilitar() {
        this.estado = EstadoCuenta.HABILITADA;
    }

    /** RF-USR-07: el administrador desbloquea sin esperar a que expire el bloqueo. */
    public void desbloquear() {
        this.bloqueo = Bloqueo.LIMPIO;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    public Optional<CuentaAccesoId> id()               { return Optional.ofNullable(id); }
    public Optional<EmpleadoId> empleadoId()           { return Optional.ofNullable(empleadoId); }
    public IdentificadorAcceso identificador()         { return identificador; }
    public ContrasenaHash contrasenaHash()             { return contrasenaHash; }
    public Rol rol()                                   { return rol; }
    public TipoCuenta tipoCuenta()                     { return tipoCuenta; }
    public EstadoCuenta estado()                       { return estado; }
    public boolean cambioObligatorioPendiente()        { return cambioObligatorioPendiente; }
    public Optional<CredencialInicial> credencialInicial() { return Optional.ofNullable(credencialInicial); }
    public Bloqueo bloqueo()                           { return bloqueo; }
    public Optional<Instant> primerIngresoEn()         { return Optional.ofNullable(primerIngresoEn); }
    public boolean esDeRespaldo()                      { return tipoCuenta == TipoCuenta.RESPALDO; }

    @Override
    public String toString() {
        // Sin hash ni credencial: este toString acaba en trazas de registro.
        return "CuentaAcceso[id=" + id + ", identificador=" + identificador
                + ", rol=" + rol + ", tipo=" + tipoCuenta + ", estado=" + estado + "]";
    }
}
