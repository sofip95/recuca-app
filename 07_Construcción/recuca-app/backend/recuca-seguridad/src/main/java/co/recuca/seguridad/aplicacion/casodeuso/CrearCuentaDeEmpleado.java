package co.recuca.seguridad.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.*;
import co.recuca.compartido.dominio.*;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.*;

import java.time.Instant;
import java.util.Optional;

/**
 * CU-003 · Crear cuenta de acceso individual.
 *
 * <p>Trazabilidad: RF-USR-01, RF-USR-03, RF-USR-04, RF-USR-13, RN-06, RN-07,
 * RN-11, RN-13, RN-19, RN-20.</p>
 *
 * <p>Cubre los tres caminos del caso de uso: alta normal, corrección del correo
 * antes del primer ingreso (FA-01) y rehabilitación por reingreso (FA-02).</p>
 *
 * <p><b>Sobre la transaccionalidad, que el propio caso de uso marca como su
 * riesgo crítico (FE-06).</b> Una cuenta creada sin la marca de cambio
 * obligatorio quedaría accesible de forma indefinida con una credencial que es
 * pública —la cédula—. Por eso la creación y el marcado ocurren dentro del mismo
 * agregado y en la misma escritura: no existe un instante en que la cuenta
 * exista sin la marca. El aviso al empleado, en cambio, va fuera y su fallo no
 * revierte nada (FE-05), porque es efecto y no condición.</p>
 */
public class CrearCuentaDeEmpleado {

    private final CuentaAccesoRepositorio cuentas;
    private final CifradorDeContrasenas cifrador;
    private final ProveedorDeCredencialesIniciales credenciales;
    private final EstadoDelEmpleado estadoDelEmpleado;
    private final NotificadorDeSeguridad notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public CrearCuentaDeEmpleado(CuentaAccesoRepositorio cuentas, CifradorDeContrasenas cifrador,
                                 ProveedorDeCredencialesIniciales credenciales,
                                 EstadoDelEmpleado estadoDelEmpleado,
                                 NotificadorDeSeguridad notificador, Auditor auditor, Reloj reloj) {
        this.cuentas = cuentas;
        this.cifrador = cifrador;
        this.credenciales = credenciales;
        this.estadoDelEmpleado = estadoDelEmpleado;
        this.notificador = notificador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    public record Peticion(EmpleadoId empleadoId, CuentaAccesoId ejecutadaPor) {}

    public record Respuesta(CuentaAccesoId cuentaId, String identificador, Instant credencialCaducaEl,
                            boolean avisoEnviado) {}

    /** Flujo principal: alta de cuenta para un empleado activo y sin cuenta. */
    public Respuesta ejecutar(Peticion peticion) {
        Instant ahora = reloj.ahora();

        // Paso 2 · FE-02: solo los empleados activos tienen cuenta (RN-11).
        EstadoDelEmpleado.Ficha ficha = estadoDelEmpleado.de(peticion.empleadoId())
                .orElseThrow(() -> new RecursoNoEncontrado("El empleado no existe."));
        if (!ficha.activo()) {
            throw new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                    "Solo los empleados activos pueden tener cuenta de acceso (RN-11).");
        }

        // Paso 2 · FE-03: ¿ya tiene cuenta?
        Optional<CuentaAcceso> existente = cuentas.porEmpleado(peticion.empleadoId());
        if (existente.isPresent() && existente.get().estado() == EstadoCuenta.HABILITADA) {
            throw new ReglaDeNegocioViolada("EMPLEADO_YA_TIENE_CUENTA",
                    "El empleado ya tiene cuenta habilitada. Para devolverle el acceso use el "
                            + "restablecimiento de contraseña (CU-130).");
        }

        // Paso 3 · FE-04: sin correo no hay identificador posible.
        if (ficha.correo() == null || ficha.correo().isBlank()) {
            throw new ReglaDeNegocioViolada("EMPLEADO_SIN_CORREO",
                    "No puede crearse la cuenta sin correo: es el identificador de acceso. "
                            + "Complete la ficha del empleado antes de reintentar.");
        }
        IdentificadorAcceso identificador = IdentificadorAcceso.de(ficha.correo());

        // FE-01: el correo no puede pertenecer a otra cuenta. Se comprueba aquí
        // para dar un mensaje útil; el índice único lo garantiza de todos modos.
        Optional<CuentaAcceso> conEseCorreo = cuentas.porIdentificador(identificador);
        if (conEseCorreo.isPresent()
                && !conEseCorreo.get().empleadoId().equals(Optional.of(peticion.empleadoId()))) {
            // No se revela a quién pertenece la otra cuenta (FE-01).
            throw new ReglaDeNegocioViolada("CORREO_YA_ASOCIADO",
                    "Ese correo ya está asociado a otra cuenta. Corrija uno de los dos registros.");
        }

        CuentaAcceso cuenta;
        AccionAuditable accion;

        if (existente.isPresent()) {
            // FA-02 · Reingreso: NO se crea cuenta nueva, se rehabilita la
            // existente. Crear otra produciría dos cuentas para la misma cédula
            // y rompería RN-06; además, la auditoría del periodo anterior debe
            // seguir colgando de la misma cuenta (RN-19).
            cuenta = existente.get();
            try (ContrasenaEnClaro credencial = credenciales.credencialInicialDe(peticion.empleadoId())) {
                cuenta.reemitirCredencialInicial(cifrador.cifrar(credencial), ahora);
            }
            cuenta.habilitar();
            accion = AccionAuditable.CUENTA_REHABILITADA;
        } else {
            try (ContrasenaEnClaro credencial = credenciales.credencialInicialDe(peticion.empleadoId())) {
                cuenta = CuentaAcceso.nueva(peticion.empleadoId(), identificador,
                        cifrador.cifrar(credencial), Rol.EMPLEADO, TipoCuenta.PRINCIPAL, ahora);
            }
            accion = AccionAuditable.CUENTA_CREADA;
        }

        CuentaAcceso persistida = cuentas.guardar(cuenta);
        auditor.registrar(asiento(accion, ResultadoDeLaAccion.EXITOSO, persistida, peticion.ejecutadaPor(), null));

        // FE-05: el aviso es efecto secundario. Si falla, la cuenta queda
        // creada y operativa; se registra el fallo y se advierte al administrador.
        boolean avisoEnviado;
        try {
            // DEC-205 · verdadero solo si el correo le llegó al titular.
            avisoEnviado = notificador.credencialInicialEmitida(persistida);
        } catch (RuntimeException e) {
            avisoEnviado = false;
            auditor.registrar(asiento(AccionAuditable.CREDENCIAL_INICIAL_REEMITIDA,
                    ResultadoDeLaAccion.FALLIDO, persistida, peticion.ejecutadaPor(),
                    "No se pudo enviar el aviso de creación; la cuenta quedó operativa"));
        }

        return new Respuesta(persistida.id().orElseThrow(),
                persistida.identificador().valor(),
                persistida.credencialInicial().map(CredencialInicial::caducaEl).orElse(null),
                avisoEnviado);
    }

    /**
     * FA-02 · Rehabilitar la cuenta por reingreso.
     *
     * <p>Lo dispara el evento {@code EmpleadoReintegrado} que emite CU-127, no una
     * persona. Delega en {@link #ejecutar}, que ya distingue el alta de la
     * rehabilitación, y añade una sola cosa: <b>si el empleado nunca tuvo cuenta,
     * no se le crea una</b>.
     *
     * <p>Esa distinción es DEC-017 y hay que respetarla justo aquí. Un empleado
     * puede existir sin cuenta —es un estado válido y frecuente—, y CU-003 es un
     * paso deliberado del administrador. Alguien que estuvo vinculado sin cuenta y
     * vuelve no debería recibir una de golpe, con su credencial inicial enviada a
     * un correo que nadie pidió activar: el reingreso <b>rehabilita</b> el acceso
     * que había, no lo concede.</p>
     *
     * @return la respuesta si había cuenta que rehabilitar; vacío si no la había
     */
    public Optional<Respuesta> rehabilitarPorReingreso(EmpleadoId empleadoId) {
        if (cuentas.porEmpleado(empleadoId).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ejecutar(new Peticion(empleadoId, null)));
    }

    /**
     * FA-01 · Corregir el correo antes del primer ingreso.
     *
     * <p>Reemite además la credencial inicial con fecha nueva, tal como exige el
     * flujo: si el correo estaba mal, el aviso anterior fue a un buzón ajeno, y
     * la ventana de treinta días debe empezar a contar desde el aviso que sí
     * llegó a su destinatario.</p>
     *
     * <p><b>El asiento va con {@code registrarConLaOperacion} y no con
     * {@code registrar}.</b> Este método se invoca por dos vías: directa (CU-003,
     * sin transacción envolvente) y desde CU-008 FA-01, <b>dentro</b> de la
     * transacción de {@code EditarEmpleado}. En esa segunda vía la fila de
     * {@code empleados.empleado} ya está modificada y bloqueada por la
     * transacción externa; un asiento en {@code REQUIRES_NEW} —otra transacción,
     * otra conexión— se queda esperando la clave foránea {@code empleado_id}
     * sobre esa fila, mientras la externa espera a que este método vuelva:
     * bloqueo mutuo que PostgreSQL no ve como <i>deadlock</i> porque solo un lado
     * espera en la base. {@code REQUIRED} se une a la transacción que haya —o
     * abre una si no hay ninguna— y el problema desaparece; además, si la edición
     * se revierte, la corrección se revierte con ella, que es lo correcto.</p>
     */
    public Respuesta corregirCorreo(CuentaAccesoId cuentaId, String correoNuevo, CuentaAccesoId ejecutadaPor) {
        Instant ahora = reloj.ahora();
        CuentaAcceso cuenta = cuentas.porId(cuentaId)
                .orElseThrow(() -> new RecursoNoEncontrado("La cuenta no existe."));

        IdentificadorAcceso nuevo = IdentificadorAcceso.de(correoNuevo);
        cuentas.porIdentificador(nuevo)
                .filter(otra -> !otra.id().equals(Optional.of(cuentaId)))
                .ifPresent(otra -> {
                    throw new ReglaDeNegocioViolada("CORREO_YA_ASOCIADO",
                            "Ese correo ya está asociado a otra cuenta.");
                });

        String anterior = cuenta.identificador().valor();
        cuenta.corregirIdentificador(nuevo);   // lanza si ya hubo primer ingreso
        cuenta.empleadoId().ifPresent(emp -> {
            try (ContrasenaEnClaro credencial = credenciales.credencialInicialDe(emp)) {
                cuenta.reemitirCredencialInicial(cifrador.cifrar(credencial), ahora);
            }
        });

        CuentaAcceso persistida = cuentas.guardar(cuenta);
        auditor.registrarConLaOperacion(asiento(AccionAuditable.IDENTIFICADOR_CORREGIDO,
                ResultadoDeLaAccion.EXITOSO, persistida, ejecutadaPor,
                "Corrección antes del primer ingreso; anterior: " + anterior));
        boolean avisoEnviado = notificador.credencialInicialEmitida(persistida);

        return new Respuesta(persistida.id().orElseThrow(), persistida.identificador().valor(),
                persistida.credencialInicial().map(CredencialInicial::caducaEl).orElse(null), avisoEnviado);
    }

    private AsientoAuditoria asiento(AccionAuditable accion, ResultadoDeLaAccion resultado,
                                     CuentaAcceso cuenta, CuentaAccesoId ejecutadaPor, String motivo) {
        return new AsientoAuditoria(accion, resultado, "cuenta_acceso",
                cuenta.id().map(CuentaAccesoId::valor).orElse(null),
                ejecutadaPor, Rol.ADMINISTRADOR.name(), false,
                cuenta.empleadoId().orElse(null),
                null, null, motivo, OrigenDelCambio.ADMINISTRADOR, null);
    }
}
