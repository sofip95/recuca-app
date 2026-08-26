package co.recuca.arranque.configuracion;

import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.empleados.aplicacion.casodeuso.AdministrarCargos;
import co.recuca.empleados.aplicacion.casodeuso.AdministrarCatalogosParametricos;
import co.recuca.empleados.aplicacion.casodeuso.BuscarEmpleados;
import co.recuca.empleados.aplicacion.casodeuso.ConsultarFichaDeEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.EditarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarReingreso;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.aplicacion.puerto.SolicitudesDeActualizacion;
import co.recuca.seguridad.aplicacion.casodeuso.*;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.PoliticaContrasena;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composición de los casos de uso.
 *
 * <p>Los casos de uso NO llevan {@code @Service}: son Java puro y no deben
 * conocer Spring. El precio de esa pureza es este archivo, donde se declara
 * explícitamente qué recibe cada uno. A cambio, el módulo de dominio se prueba
 * sin levantar contexto y la regla de dependencias se puede verificar con
 * ArchUnit en lugar de confiar en que nadie importe lo que no debe.</p>
 */
@Configuration
public class ConfiguracionDeCasosDeUso {

    @Bean
    public PoliticaContrasena politicaContrasena() {
        return new PoliticaContrasena();
    }

    @Bean
    public AutenticarCuenta autenticarCuenta(CuentaAccesoRepositorio cuentas, SesionRepositorio sesiones,
                                             CifradorDeContrasenas cifrador, GeneradorDeTokens tokens,
                                             NotificadorDeSeguridad notificador, Auditor auditor, Reloj reloj) {
        return new AutenticarCuenta(cuentas, sesiones, cifrador, tokens, notificador, auditor, reloj);
    }

    @Bean
    public CambiarContrasena cambiarContrasena(CuentaAccesoRepositorio cuentas, SesionRepositorio sesiones,
                                               ContrasenaAnteriorRepositorio historial,
                                               CifradorDeContrasenas cifrador,
                                               ListaDeContrasenasComprometidas listaNegra,
                                               ProveedorDeCredencialesIniciales credenciales,
                                               PoliticaContrasena politica,
                                               NotificadorDeSeguridad notificador, Auditor auditor) {
        return new CambiarContrasena(cuentas, sesiones, historial, cifrador, listaNegra,
                credenciales, politica, notificador, auditor);
    }

    @Bean
    public CerrarSesion cerrarSesion(SesionRepositorio sesiones, GeneradorDeTokens tokens, Auditor auditor) {
        return new CerrarSesion(sesiones, tokens, auditor);
    }

    @Bean
    public ValidarSesion validarSesion(SesionRepositorio sesiones, CuentaAccesoRepositorio cuentas,
                                       GeneradorDeTokens tokens, Auditor auditor, Reloj reloj) {
        return new ValidarSesion(sesiones, cuentas, tokens, auditor, reloj);
    }

    @Bean
    public CrearCuentaDeEmpleado crearCuentaDeEmpleado(CuentaAccesoRepositorio cuentas,
                                                       CifradorDeContrasenas cifrador,
                                                       ProveedorDeCredencialesIniciales credenciales,
                                                       EstadoDelEmpleado estadoDelEmpleado,
                                                       NotificadorDeSeguridad notificador,
                                                       Auditor auditor, Reloj reloj) {
        return new CrearCuentaDeEmpleado(cuentas, cifrador, credenciales, estadoDelEmpleado,
                notificador, auditor, reloj);
    }

    @Bean
    public DeshabilitarCuentaPorRetiro deshabilitarCuentaPorRetiro(CuentaAccesoRepositorio cuentas,
                                                                   SesionRepositorio sesiones,
                                                                   NotificadorDeSeguridad notificador,
                                                                   Auditor auditor) {
        return new DeshabilitarCuentaPorRetiro(cuentas, sesiones, notificador, auditor);
    }

    @Bean
    public ConsultarBitacora consultarBitacora(ConsultaDeBitacora consulta, Auditor auditor) {
        return new ConsultarBitacora(consulta, auditor);
    }

    @Bean
    public ConsultarRolesYPermisos consultarRolesYPermisos(CuentaAccesoRepositorio cuentas) {
        return new ConsultarRolesYPermisos(cuentas);
    }

    @Bean
    public RecuperarContrasena recuperarContrasena(CuentaAccesoRepositorio cuentas,
                                                   TokenRecuperacionRepositorio tokens,
                                                   SesionRepositorio sesiones,
                                                   ContrasenaAnteriorRepositorio historial,
                                                   GeneradorDeTokens generador,
                                                   CifradorDeContrasenas cifrador,
                                                   ListaDeContrasenasComprometidas listaNegra,
                                                   ProveedorDeCredencialesIniciales credenciales,
                                                   PoliticaContrasena politica,
                                                   NotificadorDeSeguridad notificador,
                                                   LimitadorDeTasa limitador,
                                                   Auditor auditor, Reloj reloj) {
        return new RecuperarContrasena(cuentas, tokens, sesiones, historial, generador, cifrador,
                listaNegra, credenciales, politica, notificador, limitador, auditor, reloj);
    }

    @Bean
    public RestablecerAccesoDeEmpleado restablecerAccesoDeEmpleado(CuentaAccesoRepositorio cuentas,
                                                                    SesionRepositorio sesiones,
                                                                    CifradorDeContrasenas cifrador,
                                                                    ProveedorDeCredencialesIniciales credenciales,
                                                                    EstadoDelEmpleado estadoDelEmpleado,
                                                                    NotificadorDeSeguridad notificador,
                                                                    Auditor auditor, Reloj reloj) {
        return new RestablecerAccesoDeEmpleado(cuentas, sesiones, cifrador, credenciales,
                estadoDelEmpleado, notificador, auditor, reloj);
    }

    @Bean
    public AprovisionarCuentasAdministradoras aprovisionar(CuentaAccesoRepositorio cuentas,
                                                           CifradorDeContrasenas cifrador,
                                                           NotificadorDeSeguridad notificador,
                                                           Auditor auditor, Reloj reloj) {
        return new AprovisionarCuentasAdministradoras(cuentas, cifrador, notificador, auditor, reloj);
    }

    // ================================================================
    // M02 · Gestión de empleados
    // ================================================================

    /**
     * CU-131. Va primero en el orden de M02: {@code empleado.cargo_id} es
     * {@code NOT NULL} y el catálogo se entrega vacío (DEC-074), de modo que sin
     * al menos un cargo no puede registrarse ningún empleado.
     */
    @Bean
    public AdministrarCargos administrarCargos(CargoRepositorio cargos, Auditor auditor,
                                               GestorDeTransacciones transacciones) {
        return new AdministrarCargos(cargos, auditor, transacciones);
    }

    /** CU-132. Los nueve catálogos sobre un solo mecanismo (DEC-020, DEC-024). */
    @Bean
    public AdministrarCatalogosParametricos administrarCatalogosParametricos(
            CatalogoParametricoRepositorio catalogos, Auditor auditor,
            GestorDeTransacciones transacciones) {
        return new AdministrarCatalogosParametricos(catalogos, auditor, transacciones);
    }

    /**
     * CU-007. Recibe el reloj porque FE-03 —fecha de nacimiento no plausible— y
     * el cálculo de la edad de RF-EMP-08 dependen del día de hoy, y el dominio no
     * puede consultarlo por su cuenta: lo prohíbe una regla de ArchUnit, para que
     * esas dos reglas sean comprobables sin depender de la fecha de la máquina.
     */
    @Bean
    public RegistrarEmpleado registrarEmpleado(EmpleadoRepositorio empleados,
                                               PeriodoLaboralRepositorio periodos,
                                               CargoRepositorio cargos,
                                               CatalogoParametricoRepositorio catalogos,
                                               Auditor auditor,
                                               GestorDeTransacciones transacciones,
                                               Reloj reloj) {
        return new RegistrarEmpleado(empleados, periodos, cargos, catalogos,
                auditor, transacciones, reloj);
    }

    /**
     * CU-008. {@link AccesoDelEmpleado} es el puerto diminuto de DEC-066 por el
     * que M02 se entera de si el empleado ya usó su cuenta, sin depender de M01:
     * de ahí depende que el correo sea editable o no (FE-01, RF-USR-01).
     */
    @Bean
    public EditarEmpleado editarEmpleado(EmpleadoRepositorio empleados,
                                         PeriodoLaboralRepositorio periodos,
                                         AccesoDelEmpleado acceso,
                                         CargoRepositorio cargos,
                                         CatalogoParametricoRepositorio catalogos,
                                         Auditor auditor,
                                         GestorDeTransacciones transacciones,
                                         Reloj reloj) {
        return new EditarEmpleado(empleados, periodos, acceso, cargos, catalogos,
                auditor, transacciones, reloj);
    }

    /**
     * CU-016 y CU-018. No recibe {@code Auditor}, y es deliberado: el Anexo H no
     * tiene literal para una búsqueda y no se inventa (DEC-073). La lectura que sí
     * se audita es CU-019, donde la información sale del sistema en un archivo.
     */
    @Bean
    public BuscarEmpleados buscarEmpleados(ConsultaDeEmpleados consultas) {
        return new BuscarEmpleados(consultas);
    }

    /**
     * CU-009 y CU-010. Recibe el reloj porque la edad se calcula y no se almacena
     * (RF-EMP-08, criterio C11), y el dominio no puede consultar el día por su
     * cuenta.
     */
    @Bean
    public ConsultarFichaDeEmpleado consultarFichaDeEmpleado(EmpleadoRepositorio empleados,
                                                             PeriodoLaboralRepositorio periodos,
                                                             ConsultaDeEmpleados consultas,
                                                             AccesoDelEmpleado acceso,
                                                             Reloj reloj) {
        return new ConsultarFichaDeEmpleado(empleados, periodos, consultas, acceso, reloj);
    }

    /**
     * CU-017. Es el primer caso de uso que recibe {@link PublicadorDeEventos}, y
     * con él se cierra el círculo que M01 dejó abierto: {@code
     * DeshabilitarCuentaPorRetiro} llevaba meses escrito, probado y nunca
     * ejecutado, esperando un evento que nadie publicaba.
     *
     * <p>El {@link GestorDeTransacciones} no es opcional aquí. El suscriptor de
     * seguridad se ejecuta dentro de la transacción de este caso de uso, y de eso
     * depende que su fallo revierta el retiro (Arquitectura.md §4, DEC-077). Sin
     * el envoltorio, cada repositorio abriría la suya y el retiro quedaría
     * confirmado con la cuenta todavía habilitada.
     */
    @Bean
    public RegistrarRetiro registrarRetiro(EmpleadoRepositorio empleados,
                                           PeriodoLaboralRepositorio periodos,
                                           SolicitudesDeActualizacion solicitudes,
                                           PublicadorDeEventos eventos,
                                           Auditor auditor,
                                           GestorDeTransacciones transacciones,
                                           Reloj reloj) {
        return new RegistrarRetiro(empleados, periodos, solicitudes, eventos,
                auditor, transacciones, reloj);
    }

    /**
     * CU-127. Recibe {@link AccesoDelEmpleado} porque el paso 3 actualiza los
     * datos del Anexo D y el correo sigue sin ser editable después del primer
     * inicio de sesión: es la identidad de acceso de la cuenta que este mismo caso
     * de uso está a punto de rehabilitar (RF-USR-01, DEC-017).
     */
    @Bean
    public RegistrarReingreso registrarReingreso(EmpleadoRepositorio empleados,
                                                 PeriodoLaboralRepositorio periodos,
                                                 AccesoDelEmpleado acceso,
                                                 CargoRepositorio cargos,
                                                 CatalogoParametricoRepositorio catalogos,
                                                 PublicadorDeEventos eventos,
                                                 Auditor auditor,
                                                 GestorDeTransacciones transacciones,
                                                 Reloj reloj) {
        return new RegistrarReingreso(empleados, periodos, acceso, cargos, catalogos,
                eventos, auditor, transacciones, reloj);
    }
}
