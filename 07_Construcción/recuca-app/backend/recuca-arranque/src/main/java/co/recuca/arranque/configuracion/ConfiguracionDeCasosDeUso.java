package co.recuca.arranque.configuracion;

import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.empleados.aplicacion.casodeuso.AdministrarCargos;
import co.recuca.empleados.aplicacion.casodeuso.AdministrarCatalogosParametricos;
import co.recuca.empleados.aplicacion.casodeuso.ActualizarDatosPropios;
import co.recuca.empleados.aplicacion.casodeuso.BuscarEmpleados;
import co.recuca.empleados.aplicacion.casodeuso.CamposHabilitables;
import co.recuca.empleados.aplicacion.casodeuso.DescargarPerfilSociodemografico;
import co.recuca.empleados.aplicacion.casodeuso.GenerarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.IniciarSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.ResolverSolicitudDeActualizacion;
import co.recuca.empleados.aplicacion.casodeuso.VerificarSolicitudesDeActualizacionAtrasadas;
import co.recuca.empleados.aplicacion.puerto.NotificadorDeSolicitudes;
import co.recuca.empleados.aplicacion.casodeuso.ConsultarFichaDeEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.EditarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarReingreso;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.CamposDelEmpleado;
import co.recuca.empleados.aplicacion.puerto.CorreccionDeCorreoDeAcceso;
import co.recuca.empleados.aplicacion.puerto.PerfilSociodemografico;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.aplicacion.puerto.SolicitudesDeActualizacion;
import co.recuca.seguridad.aplicacion.casodeuso.*;
import co.recuca.seguridad.aplicacion.puerto.*;
import co.recuca.seguridad.dominio.PoliticaContrasena;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.ConfiguracionDeAnticipacion;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.documental.aplicacion.casodeuso.AdministrarTiposDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.CargarDocumentoDeEmpleado;
import co.recuca.documental.aplicacion.casodeuso.CargarDocumentoSolicitado;
import co.recuca.documental.aplicacion.casodeuso.ConsultarDocumentosDelEmpleado;
import co.recuca.documental.aplicacion.casodeuso.ConsultarDocumentosPropios;
import co.recuca.documental.aplicacion.casodeuso.ConsultarVersionesDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.CorregirVencimientoDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.CancelarSolicitudesDeCargaPorRetiro;
import co.recuca.documental.aplicacion.casodeuso.GenerarSolicitudDeCargaDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.IniciarSolicitudDeCargaDeDocumento;
import co.recuca.documental.aplicacion.casodeuso.ResolverSolicitudDeCarga;
import co.recuca.documental.aplicacion.puerto.NotificadorDeSolicitudesDeCarga;
import co.recuca.documental.aplicacion.casodeuso.RetirarDocumentoDeVista;
import co.recuca.documental.aplicacion.casodeuso.RegistrarEstadoDeFirmaDelDocumento;
import co.recuca.documental.aplicacion.casodeuso.VerificarSolicitudesDeCargaAtrasadas;
import co.recuca.documental.aplicacion.casodeuso.VerificarVencimientosDocumentales;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.NotificadorDocumental;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.contratos.aplicacion.casodeuso.ConsultarHistorialDeContratos;
import co.recuca.contratos.aplicacion.casodeuso.CorregirPeriodoDePrueba;
import co.recuca.contratos.aplicacion.casodeuso.RegistrarContrato;
import co.recuca.contratos.aplicacion.casodeuso.RegistrarEstadoDeFirmaDelContrato;
import co.recuca.contratos.aplicacion.casodeuso.AdministrarPlantillasDeContrato;
import co.recuca.contratos.aplicacion.casodeuso.GenerarDocumentoDeContrato;
import co.recuca.contratos.aplicacion.puerto.ConversorAPdf;
import co.recuca.contratos.aplicacion.puerto.DatosDelEmpleadoParaPlantilla;
import co.recuca.contratos.aplicacion.puerto.DocumentoDeContratoRepositorio;
import co.recuca.contratos.aplicacion.puerto.MotorDePlantillas;
import co.recuca.contratos.aplicacion.puerto.PlantillaDeContratoRepositorio;
import co.recuca.contratos.aplicacion.casodeuso.RegistrarTerminacionDeContrato;
import co.recuca.contratos.aplicacion.casodeuso.RenovarContrato;
import co.recuca.contratos.aplicacion.casodeuso.VerificarPeriodosDePruebaPorVencer;
import co.recuca.contratos.aplicacion.casodeuso.VerificarVencimientosDeContratos;
import co.recuca.contratos.aplicacion.puerto.CargoDelCatalogo;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.aplicacion.puerto.NotificadorContractual;
import co.recuca.notificaciones.aplicacion.casodeuso.ConfigurarAnticipacionDeAlertas;
import co.recuca.notificaciones.aplicacion.casodeuso.ConsultarBandejaDeNotificaciones;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento;
import co.recuca.notificaciones.aplicacion.puerto.ConfiguracionDeAnticipacionRepositorio;
import co.recuca.notificaciones.aplicacion.puerto.CorreoDeNotificacion;
import co.recuca.notificaciones.aplicacion.puerto.EstadoDeCuentaDestinataria;
import co.recuca.notificaciones.aplicacion.puerto.NotificacionRepositorio;
import co.recuca.novedades.aplicacion.casodeuso.AdjuntarSoporteDeNovedad;
import co.recuca.novedades.aplicacion.casodeuso.AjustarSaldoDeVacaciones;
import co.recuca.novedades.aplicacion.casodeuso.BuscarEmpleadoActivoPorCedula;
import co.recuca.novedades.aplicacion.casodeuso.CancelarNovedadesPendientesPorRetiro;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarAusentesDelDia;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarCalendarioGeneralMensual;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarCalendarioMensualDelEmpleado;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarConsolidadoGeneralMensual;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarMarcacionesDelDia;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarHistorialDeAusentismos;
import co.recuca.novedades.aplicacion.casodeuso.DescargarSoporteDeNovedad;
import co.recuca.reportes.aplicacion.casodeuso.ConsultarDetalleDeNovedadDelReporte;
import co.recuca.reportes.aplicacion.casodeuso.GenerarReporteDeAsistencia;
import co.recuca.reportes.aplicacion.casodeuso.GenerarReporteDeAusentismos;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAsistencia;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarPanelDeIndicadoresDeAusentismo;
import co.recuca.novedades.aplicacion.casodeuso.ExportarCaracterizacionDeAusentismo;
import co.recuca.novedades.aplicacion.casodeuso.RadicarSolicitudDeAusentismo;
import co.recuca.novedades.aplicacion.casodeuso.RegistrarIncapacidad;
import co.recuca.novedades.aplicacion.casodeuso.RegistrarMarcacionManual;
import co.recuca.novedades.aplicacion.casodeuso.RegistrarNovedadDeAusentismo;
import co.recuca.novedades.aplicacion.casodeuso.ResolverSolicitudDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.BusquedaDeEmpleadoActivo;
import co.recuca.novedades.aplicacion.puerto.EmpleadosActivos;
import co.recuca.novedades.aplicacion.puerto.MarcacionesDelEmpleado;
import co.recuca.novedades.aplicacion.puerto.NotificadorDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.aplicacion.puerto.RegistroDeMarcacionManual;
import co.recuca.novedades.aplicacion.puerto.SaldoDeVacacionesRepositorio;
import co.recuca.novedades.aplicacion.puerto.SoporteDeNovedadRepositorio;
import co.recuca.asistencia.aplicacion.casodeuso.MapearIdentificadorBiometrico;
import co.recuca.asistencia.aplicacion.casodeuso.SincronizarMarcacionesDesdeHikvision;
import co.recuca.asistencia.aplicacion.puerto.EmpleadosParaMapeo;
import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision;
import co.recuca.asistencia.aplicacion.puerto.MapeoDeIdentidadRepositorio;
import co.recuca.asistencia.aplicacion.puerto.MarcacionDeDispositivoRepositorio;
import co.recuca.asistencia.aplicacion.puerto.NotificadorDeAsistencia;
import co.recuca.asistencia.aplicacion.puerto.SincronizacionRepositorio;
import co.recuca.biblioteca.aplicacion.casodeuso.AdministrarBibliotecas;
import co.recuca.biblioteca.aplicacion.casodeuso.ConsultarVersionesDeArchivo;
import co.recuca.biblioteca.aplicacion.casodeuso.GestionarArchivos;
import co.recuca.biblioteca.aplicacion.casodeuso.GestionarCarpetas;
import co.recuca.biblioteca.aplicacion.puerto.ArchivoRepositorio;
import co.recuca.biblioteca.aplicacion.puerto.BibliotecaRepositorio;
import co.recuca.biblioteca.aplicacion.puerto.CarpetaRepositorio;
import co.recuca.firma.aplicacion.casodeuso.ActualizarEstadoDeSolicitudesDeFirma;
import co.recuca.firma.aplicacion.casodeuso.CancelarSolicitudesDeFirmaPorRetiro;
import co.recuca.firma.aplicacion.casodeuso.ConsultarEvidenciaDeTrazabilidadDeUnaFirma;
import co.recuca.firma.aplicacion.casodeuso.EnviarDocumentoAFirma;
import co.recuca.firma.aplicacion.puerto.EstadoDelFirmante;
import co.recuca.firma.aplicacion.puerto.ProveedorDeFirmaDigital;
import co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio;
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
    public ConsultarCuentaDeEmpleado consultarCuentaDeEmpleado(CuentaAccesoRepositorio cuentas) {
        return new ConsultarCuentaDeEmpleado(cuentas);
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
     * CU-008. Dos puertos pequeños hacia M01, sin que M02 dependa de él:
     * {@link AccesoDelEmpleado} —consulta— dice si el empleado ya usó su cuenta,
     * de lo que depende que el correo sea editable (FE-01, RF-USR-01);
     * {@link CorreccionDeCorreoDeAcceso} —orden— dispara CU-003 FA-01 cuando el
     * correo se corrige antes del primer ingreso. El principio de «puerto
     * diminuto entre contextos» lo aplica DEC-066 a otro puerto
     * ({@code EstadoDelEmpleado}, CU-003/CU-130); aquí se sigue por analogía.
     */
    @Bean
    public EditarEmpleado editarEmpleado(EmpleadoRepositorio empleados,
                                         PeriodoLaboralRepositorio periodos,
                                         AccesoDelEmpleado acceso,
                                         CorreccionDeCorreoDeAcceso correccionDeCorreo,
                                         CargoRepositorio cargos,
                                         CatalogoParametricoRepositorio catalogos,
                                         Auditor auditor,
                                         GestorDeTransacciones transacciones,
                                         Reloj reloj) {
        return new EditarEmpleado(empleados, periodos, acceso, correccionDeCorreo, cargos, catalogos,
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

    // ==================================================================
    // M02 · CU-011 a CU-014 · solicitudes de actualización de datos
    // ==================================================================

    /**
     * Las dos comprobaciones que CU-011 y CU-012 comparten: que los campos sean
     * habilitables y que no haya ya una solicitud en curso sobre ellos.
     *
     * <p>Es un colaborador y no un caso de uso, y por eso se declara aparte: los
     * dos casos de uso lo reciben ya construido en vez de armarlo cada uno con los
     * mismos dos puertos, que es como una de las dos copias acaba quedándose
     * atrás.</p>
     */
    @Bean
    public CamposHabilitables camposHabilitables(CamposDelEmpleado catalogo,
                                                 SolicitudRepositorio solicitudes) {
        return new CamposHabilitables(catalogo, solicitudes);
    }

    /**
     * CU-011. Recibe {@link AccesoDelEmpleado} para una precondición que no es la
     * de CU-008: habilitar a alguien que no tiene cuenta produce una solicitud que
     * nadie podrá atender, porque no hay sesión desde la que hacerlo.
     */
    @Bean
    public GenerarSolicitudDeActualizacion generarSolicitudDeActualizacion(
            EmpleadoRepositorio empleados,
            PeriodoLaboralRepositorio periodos,
            SolicitudRepositorio solicitudes,
            AccesoDelEmpleado acceso,
            CamposHabilitables campos,
            NotificadorDeSolicitudes notificador,
            Auditor auditor,
            GestorDeTransacciones transacciones,
            Reloj reloj) {
        return new GenerarSolicitudDeActualizacion(empleados, periodos, solicitudes, acceso,
                campos, notificador, auditor, transacciones, reloj);
    }

    /**
     * CU-012. No recibe {@link AccesoDelEmpleado}: quien llega aquí tiene sesión,
     * de modo que la cuenta existe por construcción y preguntarlo sería repetir lo
     * que el filtro de sesión ya comprobó.
     */
    @Bean
    public IniciarSolicitudDeActualizacion iniciarSolicitudDeActualizacion(
            EmpleadoRepositorio empleados,
            PeriodoLaboralRepositorio periodos,
            SolicitudRepositorio solicitudes,
            CamposHabilitables campos,
            NotificadorDeSolicitudes notificador,
            Auditor auditor,
            GestorDeTransacciones transacciones,
            Reloj reloj) {
        return new IniciarSolicitudDeActualizacion(empleados, periodos, solicitudes, campos,
                notificador, auditor, transacciones, reloj);
    }

    /**
     * CU-013. Es el caso de uso con menos dependencias de M02: resolver una
     * solicitud no toca la ficha ni los catálogos, solo cambia un estado y lo
     * audita.
     */
    @Bean
    public ResolverSolicitudDeActualizacion resolverSolicitudDeActualizacion(
            SolicitudRepositorio solicitudes,
            NotificadorDeSolicitudes notificador,
            Auditor auditor,
            GestorDeTransacciones transacciones,
            Reloj reloj) {
        return new ResolverSolicitudDeActualizacion(solicitudes, notificador, auditor, transacciones, reloj);
    }

    /**
     * Ampliación de CU-013/CU-030, a pedido directo de Sofía. Sin
     * {@link GestorDeTransacciones}, mismo motivo que {@link
     * #verificarVencimientosDocumentales} (CU-030): cada aviso se confirma
     * por su cuenta.
     */
    @Bean
    public VerificarSolicitudesDeActualizacionAtrasadas verificarSolicitudesDeActualizacionAtrasadas(
            SolicitudRepositorio solicitudes, RegistroDeAvisosDeVencimiento avisos,
            NotificadorDeSolicitudes notificador, Auditor auditor, Reloj reloj) {
        return new VerificarSolicitudesDeActualizacionAtrasadas(solicitudes, avisos, notificador, auditor, reloj);
    }

    /**
     * CU-014. Recibe los mismos catálogos que CU-008 porque cinco de los campos
     * habilitables son selecciones —estado civil, tipo de vivienda, medio de
     * transporte, nivel de Sisbén y nivel de escolaridad— y hay que comprobar que
     * el valor elegido pertenezca a su catálogo y esté activo (DEC-086).
     */
    @Bean
    public ActualizarDatosPropios actualizarDatosPropios(EmpleadoRepositorio empleados,
                                                        SolicitudRepositorio solicitudes,
                                                        AccesoDelEmpleado acceso,
                                                        CargoRepositorio cargos,
                                                        CatalogoParametricoRepositorio catalogos,
                                                        Auditor auditor,
                                                        GestorDeTransacciones transacciones,
                                                        Reloj reloj) {
        return new ActualizarDatosPropios(empleados, solicitudes, acceso, cargos, catalogos,
                auditor, transacciones, reloj);
    }

    /**
     * CU-019. Es el único caso de uso de M02 que recibe {@link Auditor} sin
     * escribir nada: lo que audita es una lectura que <b>sale</b> del sistema
     * (RF-EMP-09, RN-07). Las otras cuatro consultas no dejan asiento, y esa
     * asimetría es DEC-091.
     */
    @Bean
    public DescargarPerfilSociodemografico descargarPerfilSociodemografico(
            PerfilSociodemografico perfiles, Auditor auditor) {
        return new DescargarPerfilSociodemografico(perfiles, auditor);
    }

    // ================================================================
    // M03 · Gestión documental
    // ================================================================

    /**
     * CU-020. Va primero en M03: {@code documento_empleado.tipo_documento_id}
     * es {@code NOT NULL}, de modo que sin al menos un tipo no puede cargarse
     * ningún documento (CU-021). Misma razón que CU-131 abre M02 (DEC-074).
     */
    @Bean
    public AdministrarTiposDeDocumento administrarTiposDeDocumento(
            TipoDocumentoRepositorio tipos, Auditor auditor, GestorDeTransacciones transacciones) {
        return new AdministrarTiposDeDocumento(tipos, auditor, transacciones);
    }

    /**
     * CU-021. Recibe {@link AlmacenDeArchivos} (DEC-155: filesystem local en
     * desarrollo, S3 en producción) y {@link PeriodoLaboralVigenteDelEmpleado},
     * el puerto diminuto hacia M02 que resuelve FE-03 sin que este módulo
     * dependa de {@code recuca-empleados}.
     */
    @Bean
    public CargarDocumentoDeEmpleado cargarDocumentoDeEmpleado(
            DocumentoEmpleadoRepositorio documentos, TipoDocumentoRepositorio tipos,
            PeriodoLaboralVigenteDelEmpleado periodoVigente,
            co.recuca.documental.aplicacion.puerto.VinculoCerradoDelRetirado vinculoDelRetirado,
            AlmacenDeArchivos almacen, Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new CargarDocumentoDeEmpleado(documentos, tipos, periodoVigente, vinculoDelRetirado, almacen, auditor,
                transacciones, reloj);
    }

    // ==================================================================
    // M03 · CU-022 a CU-025 · solicitudes de carga de documento
    // ==================================================================

    @Bean
    public GenerarSolicitudDeCargaDeDocumento generarSolicitudDeCargaDeDocumento(
            SolicitudDeCargaRepositorio solicitudes, TipoDocumentoRepositorio tipos,
            PeriodoLaboralVigenteDelEmpleado periodoVigente, NotificadorDeSolicitudesDeCarga notificador,
            Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new GenerarSolicitudDeCargaDeDocumento(solicitudes, tipos, periodoVigente, notificador, auditor,
                transacciones, reloj);
    }

    @Bean
    public IniciarSolicitudDeCargaDeDocumento iniciarSolicitudDeCargaDeDocumento(
            SolicitudDeCargaRepositorio solicitudes, TipoDocumentoRepositorio tipos,
            PeriodoLaboralVigenteDelEmpleado periodoVigente, NotificadorDeSolicitudesDeCarga notificador,
            Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new IniciarSolicitudDeCargaDeDocumento(solicitudes, tipos, periodoVigente, notificador, auditor,
                transacciones, reloj);
    }

    @Bean
    public ResolverSolicitudDeCarga resolverSolicitudDeCarga(SolicitudDeCargaRepositorio solicitudes,
            NotificadorDeSolicitudesDeCarga notificador, Auditor auditor, GestorDeTransacciones transacciones,
            Reloj reloj) {
        return new ResolverSolicitudDeCarga(solicitudes, notificador, auditor, transacciones, reloj);
    }

    /**
     * RN-14 · reacción de M03 al retiro (DEC-165). Sin {@link GestorDeTransacciones}:
     * quien la invoca es un {@code @EventListener} síncrono que ya participa
     * en la transacción de CU-017.
     */
    @Bean
    public CancelarSolicitudesDeCargaPorRetiro cancelarSolicitudesDeCargaPorRetiro(
            SolicitudDeCargaRepositorio solicitudes, Auditor auditor) {
        return new CancelarSolicitudesDeCargaPorRetiro(solicitudes, auditor);
    }

    /**
     * CU-023. Comparte {@link co.recuca.documental.aplicacion.casodeuso}
     * internals con CU-021 a través de un colaborador que no se expone como
     * bean (no abre transacción ni audita por sí mismo).
     */
    @Bean
    public CargarDocumentoSolicitado cargarDocumentoSolicitado(SolicitudDeCargaRepositorio solicitudes,
            DocumentoEmpleadoRepositorio documentos, TipoDocumentoRepositorio tipos, AlmacenDeArchivos almacen,
            Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new CargarDocumentoSolicitado(solicitudes, documentos, tipos, almacen, auditor, transacciones, reloj);
    }

    // ==================================================================
    // M03 · CU-026 a CU-029 · retirar, consultar y corregir documentos
    // ==================================================================

    @Bean
    public RetirarDocumentoDeVista retirarDocumentoDeVista(DocumentoEmpleadoRepositorio documentos,
            Auditor auditor, GestorDeTransacciones transacciones) {
        return new RetirarDocumentoDeVista(documentos, auditor, transacciones);
    }

    /**
     * CU-029. Recibe {@link RegistroDeAvisosDeVencimiento} (compartido con M04
     * y M09/M10 el día que existan) para reiniciar los avisos ya emitidos
     * sobre el valor anterior (paso 6).
     */
    @Bean
    public CorregirVencimientoDeDocumento corregirVencimientoDeDocumento(DocumentoEmpleadoRepositorio documentos,
            RegistroDeAvisosDeVencimiento avisos, Auditor auditor, GestorDeTransacciones transacciones) {
        return new CorregirVencimientoDeDocumento(documentos, avisos, auditor, transacciones);
    }

    /** CU-027. Sin {@link GestorDeTransacciones}: no escribe nada, solo lee y descarga. */
    @Bean
    public ConsultarDocumentosPropios consultarDocumentosPropios(DocumentoEmpleadoRepositorio documentos,
            PeriodoLaboralVigenteDelEmpleado periodoVigente, AlmacenDeArchivos almacen, Auditor auditor) {
        return new ConsultarDocumentosPropios(documentos, periodoVigente, almacen, auditor);
    }

    /** CU-028. */
    @Bean
    public ConsultarVersionesDeDocumento consultarVersionesDeDocumento(DocumentoEmpleadoRepositorio documentos,
            AlmacenDeArchivos almacen, Auditor auditor) {
        return new ConsultarVersionesDeDocumento(documentos, almacen, auditor);
    }

    /**
     * Soporte de la ficha del administrador (documentos vigentes y retirados
     * de un empleado), sin CU numerado propio — mismo criterio que
     * {@code SolicitudesDeCargaEnCurso.misSolicitudes} (DEC-159).
     */
    @Bean
    public ConsultarDocumentosDelEmpleado consultarDocumentosDelEmpleado(DocumentoEmpleadoRepositorio documentos,
            PeriodoLaboralVigenteDelEmpleado periodoVigente) {
        return new ConsultarDocumentosDelEmpleado(documentos, periodoVigente);
    }

    // ==================================================================
    // M03 · CU-030 · verificación automática de vencimientos
    // ==================================================================

    /**
     * Cierra M03. Sin {@link GestorDeTransacciones}: cada aviso se confirma
     * por su cuenta (ver la clase, «Sin GestorDeTransacciones, a propósito»).
     */
    @Bean
    public VerificarVencimientosDocumentales verificarVencimientosDocumentales(
            DocumentoEmpleadoRepositorio documentos, PeriodoLaboralVigenteDelEmpleado periodoVigente,
            RegistroDeAvisosDeVencimiento avisos, ConfiguracionDeAnticipacion anticipacion,
            NotificadorDocumental notificador, Auditor auditor, Reloj reloj) {
        return new VerificarVencimientosDocumentales(documentos, periodoVigente, avisos, anticipacion, notificador,
                auditor, reloj);
    }

    /**
     * Ampliación de CU-025/CU-030, a pedido directo de Sofía. Sin
     * {@link GestorDeTransacciones}, mismo motivo que {@link
     * #verificarVencimientosDocumentales}: cada aviso se confirma por su cuenta.
     */
    @Bean
    public VerificarSolicitudesDeCargaAtrasadas verificarSolicitudesDeCargaAtrasadas(
            SolicitudDeCargaRepositorio solicitudes, RegistroDeAvisosDeVencimiento avisos,
            NotificadorDeSolicitudesDeCarga notificador, Auditor auditor, Reloj reloj) {
        return new VerificarSolicitudesDeCargaAtrasadas(solicitudes, avisos, notificador, auditor, reloj);
    }

    // ==================================================================
    // M04 · Gestión de contratos (simplificado, DEC-097)
    // ==================================================================

    /**
     * CU-031. Recibe {@link CargoDelCatalogo} (RF-CON-05: el área se deriva
     * del cargo) y el {@code PeriodoLaboralVigenteDelEmpleado} propio de
     * M04 —puerto distinto del homónimo de M03 aunque los implemente la
     * misma clase en recuca-arranque (Arquitectura.md §3).
     */
    @Bean
    public RegistrarContrato registrarContrato(ContratoRepositorio contratos,
            co.recuca.contratos.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente,
            CargoDelCatalogo cargos, AlmacenDeArchivos almacen, Auditor auditor,
            GestorDeTransacciones transacciones) {
        return new RegistrarContrato(contratos, periodoVigente, cargos, almacen, auditor, transacciones);
    }

    /** CU-032. */
    @Bean
    public RenovarContrato renovarContrato(ContratoRepositorio contratos, CargoDelCatalogo cargos,
            AlmacenDeArchivos almacen, Auditor auditor, GestorDeTransacciones transacciones) {
        return new RenovarContrato(contratos, cargos, almacen, auditor, transacciones);
    }

    /** CU-033. Sin {@link Auditor}: es una lectura (DEC-091). */
    @Bean
    public ConsultarHistorialDeContratos consultarHistorialDeContratos(ContratoRepositorio contratos) {
        return new ConsultarHistorialDeContratos(contratos);
    }

    /** CU-038. */
    @Bean
    public RegistrarTerminacionDeContrato registrarTerminacionDeContrato(ContratoRepositorio contratos,
            Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new RegistrarTerminacionDeContrato(contratos, auditor, transacciones, reloj);
    }

    /**
     * CU-037. Cierra M04. Sin {@link GestorDeTransacciones}, mismo motivo
     * que {@link #verificarVencimientosDocumentales} (CU-030): cada aviso
     * se confirma por su cuenta.
     */
    @Bean
    public VerificarVencimientosDeContratos verificarVencimientosDeContratos(ContratoRepositorio contratos,
            co.recuca.contratos.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente,
            RegistroDeAvisosDeVencimiento avisos, ConfiguracionDeAnticipacion anticipacion,
            NotificadorContractual notificador, Auditor auditor, Reloj reloj) {
        return new VerificarVencimientosDeContratos(contratos, periodoVigente, avisos, anticipacion, notificador,
                auditor, reloj);
    }

    /**
     * Ampliación de CU-037, a pedido directo de Sofía. Mismo motivo que
     * {@link #verificarVencimientosDeContratos}: cada aviso se confirma por
     * su cuenta.
     */
    @Bean
    public VerificarPeriodosDePruebaPorVencer verificarPeriodosDePruebaPorVencer(ContratoRepositorio contratos,
            co.recuca.contratos.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente,
            RegistroDeAvisosDeVencimiento avisos, ConfiguracionDeAnticipacion anticipacion,
            NotificadorContractual notificador, Auditor auditor, Reloj reloj) {
        return new VerificarPeriodosDePruebaPorVencer(contratos, periodoVigente, avisos, anticipacion, notificador,
                auditor, reloj);
    }

    /** Ampliación de CU-031/CU-032, a pedido directo de Sofía. */
    @Bean
    public CorregirPeriodoDePrueba corregirPeriodoDePrueba(ContratoRepositorio contratos,
            RegistroDeAvisosDeVencimiento avisos, Auditor auditor, GestorDeTransacciones transacciones) {
        return new CorregirPeriodoDePrueba(contratos, avisos, auditor, transacciones);
    }

    // ==================================================================
    // M14 · Notificaciones (DEC-147, DEC-163)
    // ==================================================================

    /**
     * CU-119. Sin pantalla propia: es el subproceso «include» que M03, M04 y
     * M01 invocan a través de {@code NotificadorDocumentalPorNotificaciones},
     * {@code NotificadorContractualPorNotificaciones} y {@code
     * NotificadorPorNotificaciones}. Una transacción por destinatario, no
     * {@link GestorDeTransacciones} para todo el evento (ver la clase).
     */
    @Bean
    public GenerarNotificacionPorEvento generarNotificacionPorEvento(NotificacionRepositorio notificaciones,
            EstadoDeCuentaDestinataria cuentas, CorreoDeNotificacion correo, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new GenerarNotificacionPorEvento(notificaciones, cuentas, correo, auditor, transacciones, reloj);
    }

    /** CU-120. Sin {@link Auditor}: leer la bandeja y marcar como leída no se auditan (ver la clase). */
    @Bean
    public ConsultarBandejaDeNotificaciones consultarBandejaDeNotificaciones(NotificacionRepositorio notificaciones,
            Reloj reloj) {
        return new ConsultarBandejaDeNotificaciones(notificaciones, reloj);
    }

    /** CU-121. */
    @Bean
    public ConfigurarAnticipacionDeAlertas configurarAnticipacionDeAlertas(
            ConfiguracionDeAnticipacionRepositorio configuracion, Auditor auditor,
            GestorDeTransacciones transacciones) {
        return new ConfigurarAnticipacionDeAlertas(configuracion, auditor, transacciones);
    }

    // ==================================================================
    // M05 · Novedades y Tiempos (DEC-147, DEC-166)
    // ==================================================================

    /** CU-039. */
    @Bean
    public RadicarSolicitudDeAusentismo radicarSolicitudDeAusentismo(NovedadRepositorio novedades,
            co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente,
            NotificadorDeAusentismo notificador, Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new RadicarSolicitudDeAusentismo(novedades, periodoVigente, notificador, auditor, transacciones, reloj);
    }

    /** CU-040. */
    @Bean
    public RegistrarNovedadDeAusentismo registrarNovedadDeAusentismo(NovedadRepositorio novedades,
            co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new RegistrarNovedadDeAusentismo(novedades, periodoVigente, auditor, transacciones, reloj);
    }

    /** CU-041. */
    @Bean
    public ResolverSolicitudDeAusentismo resolverSolicitudDeAusentismo(NovedadRepositorio novedades,
            NotificadorDeAusentismo notificador, Auditor auditor, GestorDeTransacciones transacciones) {
        return new ResolverSolicitudDeAusentismo(novedades, notificador, auditor, transacciones);
    }

    /** CU-042. Sin {@link Auditor}: es una búsqueda (DEC-073, «no se inventa»). */
    @Bean
    public BuscarEmpleadoActivoPorCedula buscarEmpleadoActivoPorCedula(BusquedaDeEmpleadoActivo busqueda) {
        return new BuscarEmpleadoActivoPorCedula(busqueda);
    }

    /** CU-043. */
    @Bean
    public AdjuntarSoporteDeNovedad adjuntarSoporteDeNovedad(NovedadRepositorio novedades,
            SoporteDeNovedadRepositorio soportes, AlmacenDeArchivos almacen, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new AdjuntarSoporteDeNovedad(novedades, soportes, almacen, auditor, transacciones, reloj);
    }

    /** CU-044. */
    @Bean
    public RegistrarIncapacidad registrarIncapacidad(NovedadRepositorio novedades,
            co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new RegistrarIncapacidad(novedades, periodoVigente, auditor, transacciones, reloj);
    }

    /** CU-045. */
    @Bean
    public AjustarSaldoDeVacaciones ajustarSaldoDeVacaciones(SaldoDeVacacionesRepositorio saldos,
            co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new AjustarSaldoDeVacaciones(saldos, periodoVigente, auditor, transacciones, reloj);
    }

    /** CU-047. Sin {@link Auditor}: es una consulta. */
    @Bean
    public ConsultarPanelDeIndicadoresDeAusentismo consultarPanelDeIndicadoresDeAusentismo(
            NovedadRepositorio novedades, Reloj reloj) {
        return new ConsultarPanelDeIndicadoresDeAusentismo(novedades, reloj);
    }

    /** CU-048. Sin {@link Auditor}: es una consulta. */
    @Bean
    public ConsultarAusentesDelDia consultarAusentesDelDia(NovedadRepositorio novedades, Reloj reloj) {
        return new ConsultarAusentesDelDia(novedades, reloj);
    }

    /** Caracterización de ausentismo (RGH-008), a pedido directo de Sofía. Con {@link Auditor}: el archivo sale del sistema. */
    @Bean
    public ExportarCaracterizacionDeAusentismo exportarCaracterizacionDeAusentismo(NovedadRepositorio novedades,
            Auditor auditor) {
        return new ExportarCaracterizacionDeAusentismo(novedades, auditor);
    }

    /** Descargar el soporte de una novedad (DEC-204). Auditada: el archivo sale del sistema. */
    @Bean
    public DescargarSoporteDeNovedad descargarSoporteDeNovedad(NovedadRepositorio novedades,
            SoporteDeNovedadRepositorio soportes, AlmacenDeArchivos almacen, Auditor auditor) {
        return new DescargarSoporteDeNovedad(novedades, soportes, almacen, auditor);
    }

    // ------------------------------------------------------------------
    // M13 · Reportes (DEC-204). Sin {@link Auditor}: son consultas en
    // pantalla. CU-118-A (exportar) no se construye.
    // ------------------------------------------------------------------

    /** CU-117. */
    @Bean
    public GenerarReporteDeAusentismos generarReporteDeAusentismos(LecturaDeAusentismos lectura) {
        return new GenerarReporteDeAusentismos(lectura);
    }

    /** CU-117 paso 5. */
    @Bean
    public ConsultarDetalleDeNovedadDelReporte consultarDetalleDeNovedadDelReporte(LecturaDeAusentismos lectura) {
        return new ConsultarDetalleDeNovedadDelReporte(lectura);
    }

    /** CU-116. */
    @Bean
    public GenerarReporteDeAsistencia generarReporteDeAsistencia(LecturaDeAsistencia lectura) {
        return new GenerarReporteDeAsistencia(lectura);
    }

    /** CU-049. Sin {@link Auditor}: es una consulta. */
    @Bean
    public ConsultarHistorialDeAusentismos consultarHistorialDeAusentismos(NovedadRepositorio novedades) {
        return new ConsultarHistorialDeAusentismos(novedades);
    }

    /**
     * CU-051, CU-052. Sin {@link Auditor}: es una consulta. Cruza novedades
     * (este módulo) con marcaciones (M07, puerto diminuto {@link
     * MarcacionesDelEmpleado}) en memoria.
     */
    @Bean
    public ConsultarCalendarioMensualDelEmpleado consultarCalendarioMensualDelEmpleado(NovedadRepositorio novedades,
            MarcacionesDelEmpleado marcaciones, Reloj reloj) {
        return new ConsultarCalendarioMensualDelEmpleado(novedades, marcaciones, reloj);
    }

    /** CU-053. Sin {@link Auditor}: es una consulta. */
    @Bean
    public ConsultarConsolidadoGeneralMensual consultarConsolidadoGeneralMensual(EmpleadosActivos empleados,
            NovedadRepositorio novedades, MarcacionesDelEmpleado marcaciones, Reloj reloj) {
        return new ConsultarConsolidadoGeneralMensual(empleados, novedades, marcaciones, reloj);
    }

    /** Calendario general del panel de ausentismo (DEC-167). Sin {@link Auditor}: es una consulta. */
    @Bean
    public ConsultarCalendarioGeneralMensual consultarCalendarioGeneralMensual(NovedadRepositorio novedades,
            EmpleadosActivos empleados, Reloj reloj) {
        return new ConsultarCalendarioGeneralMensual(novedades, empleados, reloj);
    }

    /** Marcaciones del día en el panel general de ausentismo. Sin {@link Auditor}: es una consulta. */
    @Bean
    public ConsultarMarcacionesDelDia consultarMarcacionesDelDia(MarcacionesDelEmpleado marcaciones,
            EmpleadosActivos empleados, Reloj reloj) {
        return new ConsultarMarcacionesDelDia(marcaciones, empleados, reloj);
    }

    /**
     * CU-054, rama de marcación. La rama de novedad delega en CU-040/CU-044,
     * ya construidos (ver la clase).
     */
    @Bean
    public RegistrarMarcacionManual registrarMarcacionManual(
            co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado periodoVigente,
            RegistroDeMarcacionManual registro, Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new RegistrarMarcacionManual(periodoVigente, registro, auditor, transacciones, reloj);
    }

    /**
     * RN-14 · reacción de M05 al retiro (DEC-166). Sin {@link
     * GestorDeTransacciones}: quien la invoca es un {@code @EventListener}
     * síncrono que ya participa en la transacción de CU-017.
     */
    @Bean
    public CancelarNovedadesPendientesPorRetiro cancelarNovedadesPendientesPorRetiro(NovedadRepositorio novedades,
            Auditor auditor) {
        return new CancelarNovedadesPendientesPorRetiro(novedades, auditor);
    }

    // ==================================================================
    // M07 · Control de asistencia (DEC-147, DEC-171, DEC-172)
    // ==================================================================

    /**
     * CU-058. Primer caso de uso de M07: CU-057 (el sincronizador contra el
     * dispositivo real) y CU-059 (horas trabajadas) quedan pendientes —
     * DEC-172 deja abierto cómo se deriva {@code ENTRADA}/{@code SALIDA} de
     * un evento crudo de Hikvision, y ese es su primer bloqueo real.
     */
    @Bean
    public MapearIdentificadorBiometrico mapearIdentificadorBiometrico(MapeoDeIdentidadRepositorio mapeos,
            EmpleadosParaMapeo empleados, EventoAccesoNoResueltoRepositorio noResueltos,
            MarcacionDeDispositivoRepositorio marcaciones, Auditor auditor, GestorDeTransacciones transacciones,
            Reloj reloj) {
        return new MapearIdentificadorBiometrico(mapeos, empleados, noResueltos, marcaciones, auditor, transacciones,
                reloj);
    }

    /**
     * CU-057. Sin {@link GestorDeTransacciones} para todo el proceso, mismo
     * criterio que {@code VerificarVencimientosDocumentales} (CU-030): cada
     * evento se confirma por su cuenta (ver la clase).
     */
    @Bean
    public SincronizarMarcacionesDesdeHikvision sincronizarMarcacionesDesdeHikvision(
            EventosDeAccesoHikvision eventos, MapeoDeIdentidadRepositorio mapeos,
            MarcacionDeDispositivoRepositorio marcaciones, EventoAccesoNoResueltoRepositorio noResueltos,
            SincronizacionRepositorio sincronizaciones, NotificadorDeAsistencia notificador, Reloj reloj) {
        return new SincronizarMarcacionesDesdeHikvision(eventos, mapeos, marcaciones, noResueltos, sincronizaciones,
                notificador, reloj);
    }

    // ==================================================================
    // M11 · Biblioteca documental genérica (DEC-147, DEC-171)
    // ==================================================================

    /**
     * CU-107. Va primero en M11: no existe carpeta ni archivo sin una
     * biblioteca que los contenga ({@code carpeta_biblioteca.biblioteca_documental_id}
     * es {@code NOT NULL}). Misma razón que {@code AdministrarTiposDeDocumento}
     * abre M03.
     */
    @Bean
    public AdministrarBibliotecas administrarBibliotecas(BibliotecaRepositorio bibliotecas,
            CarpetaRepositorio carpetas, Auditor auditor, GestorDeTransacciones transacciones) {
        return new AdministrarBibliotecas(bibliotecas, carpetas, auditor, transacciones);
    }

    /** CU-108. */
    @Bean
    public GestionarCarpetas gestionarCarpetas(CarpetaRepositorio carpetas, Auditor auditor,
            GestorDeTransacciones transacciones) {
        return new GestionarCarpetas(carpetas, auditor, transacciones);
    }

    /**
     * CU-109, pasos 1 a 6 y FA-01/FA-02. FA-03/FA-04 (exportar e importar
     * estructuras comprimidas) quedan sin construir en esta tanda (ver la
     * clase).
     */
    @Bean
    public GestionarArchivos gestionarArchivos(ArchivoRepositorio archivos, CarpetaRepositorio carpetas,
            AlmacenDeArchivos almacen, Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new GestionarArchivos(archivos, carpetas, almacen, auditor, transacciones, reloj);
    }

    /** CU-110. */
    @Bean
    public ConsultarVersionesDeArchivo consultarVersionesDeArchivo(ArchivoRepositorio archivos,
            AlmacenDeArchivos almacen, Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        return new ConsultarVersionesDeArchivo(archivos, almacen, auditor, transacciones, reloj);
    }

    // ==================================================================
    // M15 · Firma Digital (OpenSign autoalojado, sondeo — sin webhooks)
    // ==================================================================

    /**
     * CU-122. {@link AlmacenDeArchivos} (DEC-155) guarda, desde V17, una copia
     * propia del documento enviado — independiente de lo que OpenSign conserve.
     */
    @Bean
    public EnviarDocumentoAFirma enviarDocumentoAFirma(SolicitudDeFirmaRepositorio solicitudes,
            EstadoDelFirmante estadoDelFirmante, ProveedorDeFirmaDigital proveedor, AlmacenDeArchivos almacen,
            Auditor auditor, GestorDeTransacciones transacciones, PublicadorDeEventos eventos, Reloj reloj) {
        return new EnviarDocumentoAFirma(solicitudes, estadoDelFirmante, proveedor, almacen, auditor,
                transacciones, eventos, reloj);
    }

    /** DEC-200 · reflejo de la firma en el contrato (M04, CU-035). */
    @Bean
    public RegistrarEstadoDeFirmaDelContrato registrarEstadoDeFirmaDelContrato(ContratoRepositorio contratos,
            Auditor auditor) {
        return new RegistrarEstadoDeFirmaDelContrato(contratos, auditor);
    }

    /** CU-036, DEC-202. */
    @Bean
    public AdministrarPlantillasDeContrato administrarPlantillasDeContrato(PlantillaDeContratoRepositorio plantillas,
            MotorDePlantillas motor, AlmacenDeArchivos almacen, Auditor auditor, GestorDeTransacciones transacciones,
            Reloj reloj) {
        return new AdministrarPlantillasDeContrato(plantillas, motor, almacen, auditor, transacciones, reloj);
    }

    /** CU-034, DEC-202. */
    @Bean
    public GenerarDocumentoDeContrato generarDocumentoDeContrato(ContratoRepositorio contratos,
            PlantillaDeContratoRepositorio plantillas, DocumentoDeContratoRepositorio documentos,
            DatosDelEmpleadoParaPlantilla datosDelEmpleado, CargoDelCatalogo cargos, MotorDePlantillas motor,
            ConversorAPdf conversor, AlmacenDeArchivos almacen, Auditor auditor,
            GestorDeTransacciones transacciones, Reloj reloj) {
        return new GenerarDocumentoDeContrato(contratos, plantillas, documentos, datosDelEmpleado, cargos, motor,
                conversor, almacen, auditor, transacciones, reloj);
    }

    /** DEC-200 · reflejo de la firma en el documento de la ficha (M03). */
    @Bean
    public RegistrarEstadoDeFirmaDelDocumento registrarEstadoDeFirmaDelDocumento(
            DocumentoEmpleadoRepositorio documentos) {
        return new RegistrarEstadoDeFirmaDelDocumento(documentos);
    }

    /** CU-123, disparado por el sondeo programado (OpenSign autoalojado no expone webhooks). */
    @Bean
    public ActualizarEstadoDeSolicitudesDeFirma actualizarEstadoDeSolicitudesDeFirma(
            SolicitudDeFirmaRepositorio solicitudes, EstadoDelFirmante estadoDelFirmante,
            ProveedorDeFirmaDigital proveedor, Auditor auditor, GestorDeTransacciones transacciones,
            PublicadorDeEventos eventos, Reloj reloj, AlmacenDeArchivos almacen) {
        return new ActualizarEstadoDeSolicitudesDeFirma(solicitudes, estadoDelFirmante, proveedor, auditor,
                transacciones, eventos, reloj, almacen);
    }

    /** CU-124. */
    @Bean
    public ConsultarEvidenciaDeTrazabilidadDeUnaFirma consultarEvidenciaDeTrazabilidadDeUnaFirma(
            SolicitudDeFirmaRepositorio solicitudes) {
        return new ConsultarEvidenciaDeTrazabilidadDeUnaFirma(solicitudes);
    }

    /** RN-14 · reacción de M15 al retiro (quinto suscriptor de {@code EmpleadoRetirado}). */
    @Bean
    public CancelarSolicitudesDeFirmaPorRetiro cancelarSolicitudesDeFirmaPorRetiro(
            SolicitudDeFirmaRepositorio solicitudes, ProveedorDeFirmaDigital proveedor, Auditor auditor,
            PublicadorDeEventos eventos, Reloj reloj) {
        return new CancelarSolicitudesDeFirmaPorRetiro(solicitudes, proveedor, auditor, eventos, reloj);
    }
}
