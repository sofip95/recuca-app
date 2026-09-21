package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.casodeuso.ActualizarDatosPropios;
import co.recuca.empleados.aplicacion.casodeuso.BuscarEmpleados;
import co.recuca.empleados.aplicacion.casodeuso.ConsultarFichaDeEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.DescargarPerfilSociodemografico;
import co.recuca.empleados.aplicacion.casodeuso.EditarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarEmpleado;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarReingreso;
import co.recuca.empleados.aplicacion.casodeuso.RegistrarRetiro;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.dominio.CampoModificado;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DocumentoIdentidad;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PeriodoLaboral;
import co.recuca.empleados.dominio.SolicitudId;
import co.recuca.seguridad.aplicacion.casodeuso.ConsultarBitacora;
import co.recuca.seguridad.aplicacion.puerto.ConsultaDeBitacora;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.ZoneId;
import java.time.LocalDate;
import java.util.List;

/**
 * CU-007 · registrar empleado y CU-008 · editar su ficha.
 *
 * <p>Los dos exigen rol administrador, y aquí no hay excepción como la de los
 * {@code seleccionables} de los catálogos: RN-02 impide que el empleado edite sus
 * datos por sí mismo, y el criterio de aceptación 4 de CU-008 dice que «el
 * empleado no puede llegar a esta funcionalidad por ninguna vía». La vía del
 * empleado es CU-014, condicionada a una solicitud vigente, y será otro
 * controlador.</p>
 *
 * <p><b>No hay DELETE</b>, por RN-19: un empleado no se elimina, se retira
 * (CU-017), y el rol de la aplicación no tiene privilegio de {@code DELETE} sobre
 * {@code empleados.empleado}.</p>
 *
 * <p><b>La excepción es {@code GET /mi-ficha}</b> (CU-010), que no exige rol
 * porque es el empleado consultándose a sí mismo. No recibe identificador: el
 * empleado sale de la sesión. Esa ausencia de parámetro es la implementación
 * entera de CU-010 FE-01 —no hay nada que manipular para apuntar a otra
 * persona— y quien pruebe la ruta de administrador recibe un 403 que además
 * queda auditado.</p>
 */
@RestController
@RequestMapping("/api/empleados")
public class EmpleadoControlador {

    private final RegistrarEmpleado registrar;
    private final EditarEmpleado editar;
    private final BuscarEmpleados buscar;
    private final ConsultarFichaDeEmpleado consultar;
    private final RegistrarRetiro retirar;
    private final RegistrarReingreso reingresar;
    private final ActualizarDatosPropios actualizarPropios;
    private final ConsultarBitacora bitacora;
    private final DescargarPerfilSociodemografico perfilSociodemografico;

    /** Colombia no tiene horario de verano; es la misma zona que usa {@code Reloj}. */
    private static final ZoneId ZONA_DEL_NEGOCIO = ZoneId.of("America/Bogota");

    public EmpleadoControlador(RegistrarEmpleado registrar, EditarEmpleado editar,
                               BuscarEmpleados buscar, ConsultarFichaDeEmpleado consultar,
                               RegistrarRetiro retirar, RegistrarReingreso reingresar,
                               ActualizarDatosPropios actualizarPropios,
                               ConsultarBitacora bitacora,
                               DescargarPerfilSociodemografico perfilSociodemografico) {
        this.registrar = registrar;
        this.editar = editar;
        this.buscar = buscar;
        this.consultar = consultar;
        this.retirar = retirar;
        this.reingresar = reingresar;
        this.actualizarPropios = actualizarPropios;
        this.bitacora = bitacora;
        this.perfilSociodemografico = perfilSociodemografico;
    }

    /** El empleado al que pertenece la sesión (CU-010). */
    private static EmpleadoId empleadoDeLaSesion(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return cuenta.empleadoId().orElseThrow(() -> new ReglaDeNegocioViolada(
                "CUENTA_SIN_EMPLEADO",
                "La cuenta administradora de respaldo no está asociada a ningún empleado y "
                + "no tiene ficha propia que consultar (RF-USR-16, DEC-025)."));
    }

    /** Los tres datos del actor que el Anexo H exige: cuenta, rol e indicador de respaldo. */
    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(),
                cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    /**
     * Cuerpo de CU-007: el documento, la ficha y —opcional— la fecha de ingreso.
     *
     * <p>La fecha de ingreso es opcional a propósito (DEC-076 y el criterio de
     * aceptación 7 de CU-007, leídos juntos): si no llega, el vínculo empieza hoy.
     * No es un campo de la ficha —RN-21 prohíbe duplicarla ahí— sino del periodo
     * laboral que este caso de uso abre.</p>
     */
    public record PeticionDeRegistro(@NotBlank String tipoDocumento,
                                     @NotBlank String numeroDocumento,
                                     @NotNull LocalDate fechaExpedicionDocumento,
                                     LocalDate fechaIngreso,
                                     @NotNull @Valid PeticionDeFicha ficha) {}

    public record RespuestaDeRegistro(long id,
                                      String tipoDocumento,
                                      String numeroDocumento,
                                      String nombres,
                                      String apellidos,
                                      String correo,
                                      String estado,
                                      int edad,
                                      long periodoLaboralId,
                                      int numeroVinculo,
                                      LocalDate fechaIngreso,
                                      String aviso) {

        static RespuestaDeRegistro de(RegistrarEmpleado.Resultado r) {
            Empleado e = r.empleado();
            PeriodoLaboral p = r.periodoLaboral();
            return new RespuestaDeRegistro(
                    e.id().orElseThrow().valor(),
                    e.documento().tipo().name(),
                    e.documento().numero(),
                    e.identidad().nombres(),
                    e.identidad().apellidos(),
                    e.identidad().correo(),
                    e.estado().name(),
                    r.edad(),
                    p.id().orElseThrow().valor(),
                    p.numeroVinculo(),
                    p.fechaInicio(),
                    // CU-007 paso 9. Va en la respuesta y no solo en la pantalla
                    // porque es información del caso de uso, no de la interfaz:
                    // un empleado sin cuenta es un estado válido y quien consuma
                    // la API debe saber que falta ese paso.
                    "El empleado quedó registrado sin cuenta de acceso. "
                    + "La cuenta se crea aparte (CU-003).");
        }
    }

    public record CampoCambiado(String campo, String valorAnterior, String valorNuevo) {
        static CampoCambiado de(CampoModificado c) {
            return new CampoCambiado(c.codigo(), c.valorAnterior(), c.valorNuevo());
        }
    }

    public record RespuestaDeEdicion(long id, String nombres, String apellidos, String correo,
                                     String estado, boolean huboCambios,
                                     List<CampoCambiado> camposModificados) {

        static RespuestaDeEdicion de(EditarEmpleado.Resultado r) {
            Empleado e = r.empleado();
            return new RespuestaDeEdicion(
                    e.id().orElseThrow().valor(),
                    e.identidad().nombres(),
                    e.identidad().apellidos(),
                    e.identidad().correo(),
                    e.estado().name(),
                    r.huboCambios(),
                    r.cambios().stream().map(CampoCambiado::de).toList());
        }
    }

    /**
     * CU-007 · registrar nuevo empleado.
     *
     * <p>Una cédula que ya exista en un empleado <b>activo</b> devuelve 409
     * (FE-01). Si existe en uno <b>retirado</b>, devuelve también 409 pero con el
     * código {@code EMPLEADO_EN_EL_HISTORICO} y el identificador de esa persona,
     * para que la interfaz ofrezca el reingreso en lugar de pedir que se corrija
     * la cédula (FA-02, CU-127). Los dos son 409 porque los dos son conflictos con
     * el estado del sistema; lo que los distingue es el código, no el estado
     * HTTP.</p>
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDeRegistro registrar(@Valid @RequestBody PeticionDeRegistro cuerpo,
                                         HttpServletRequest http) {
        DocumentoIdentidad documento = DocumentoIdentidad.de(
                cuerpo.tipoDocumento(), cuerpo.numeroDocumento(), cuerpo.fechaExpedicionDocumento());

        return RespuestaDeRegistro.de(registrar.ejecutar(
                documento, cuerpo.ficha().aDominio(), cuerpo.fechaIngreso(), actor(http)));
    }

    /**
     * CU-008 · editar la ficha.
     *
     * <p>Es {@code PUT} y no {@code PATCH}: el formulario envía la ficha completa
     * —es lo que el administrador tiene delante— y el caso de uso calcula qué
     * cambió. Con {@code PATCH}, un campo ausente sería ambiguo entre «no lo
     * toques» y «déjalo vacío», y esa ambigüedad acabaría borrando datos.</p>
     *
     * <p>Una edición que no cambia nada devuelve 200 con
     * {@code huboCambios: false} y sin asiento en la bitácora.</p>
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDeEdicion editar(@PathVariable long id,
                                     @Valid @RequestBody PeticionDeFicha cuerpo,
                                     HttpServletRequest http) {
        return RespuestaDeEdicion.de(
                editar.ejecutar(EmpleadoId.de(id), cuerpo.aDominio(), actor(http)));
    }

    // ==================================================================
    // CU-016 · buscar y filtrar · CU-018 · consulta histórica
    // ==================================================================

    /** Una fila del listado, con el retiro diligenciado solo en los retirados. */
    public record FilaDeEmpleado(long id, String tipoDocumento, String numeroDocumento,
                                 String nombres, String apellidos, String cargo,
                                 String areaDependencia, String turno,
                                 String tipoContratoVigente, String estado,
                                 LocalDate fechaIngreso, LocalDate fechaRetiro,
                                 String motivoRetiro, boolean retirado) {

        static FilaDeEmpleado de(ConsultaDeEmpleados.FilaDeEmpleado f) {
            return new FilaDeEmpleado(f.id(), f.tipoDocumento(), f.numeroDocumento(),
                    f.nombres(), f.apellidos(), f.cargo(), f.areaDependencia(), f.turno(),
                    f.tipoContratoVigente(), f.estado(), f.fechaIngreso(), f.fechaRetiro(),
                    f.motivoRetiro(), f.estaRetirado());
        }
    }

    /**
     * El resultado del listado.
     *
     * <p>{@code sugerencia} solo viaja cuando no hubo resultados, y es CU-016
     * FE-01 literalmente: «el sistema informa y sugiere revisar los criterios o
     * incluir el histórico». Va en la respuesta y no en la pantalla porque la
     * segunda mitad de esa frase depende de un dato que solo el servidor conoce
     * —si la búsqueda excluía a los retirados—, y una interfaz que lo adivinara
     * acabaría sugiriendo incluir el histórico a quien ya lo incluyó.</p>
     */
    public record ResultadoDeBusqueda(List<FilaDeEmpleado> contenido, long total,
                                      int pagina, int tamano, int paginas,
                                      boolean incluyeRetirados, String sugerencia) {}

    /**
     * CU-016 · listado paginado. <b>Por defecto excluye a los retirados</b> (RN-04).
     *
     * <p>CU-018 —consultar el histórico de retirados— es este mismo endpoint con
     * {@code incluirRetirados=true}: su paso 1 dice «el administrador activa la
     * consulta histórica desde el listado de empleados» y su paso 3, «busca o
     * filtra por los mismos criterios de CU-016». Dos endpoints habrían sido dos
     * consultas que se separarían en el primer filtro nuevo.</p>
     *
     * <p>Los cuatro filtros de RF-EMP-06 son combinables entre sí y con la
     * búsqueda por texto (criterio de aceptación 4).</p>
     *
     * @param busqueda cédula exacta o parte del nombre. Por cédula devuelve a lo
     *        sumo un resultado, porque es identificador único (FA-02, RN-01)
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResultadoDeBusqueda listar(@RequestParam(required = false) String busqueda,
                                      @RequestParam(required = false) Long cargoId,
                                      @RequestParam(required = false) String area,
                                      @RequestParam(required = false) Long turnoId,
                                      @RequestParam(required = false) String tipoContrato,
                                      @RequestParam(defaultValue = "false") boolean incluirRetirados,
                                      @RequestParam(defaultValue = "0") int pagina,
                                      @RequestParam(defaultValue = "0") int tamano) {

        var pag = buscar.ejecutar(new ConsultaDeEmpleados.Criterios(
                busqueda,
                cargoId == null ? null : CargoId.de(cargoId),
                area,
                turnoId == null ? null : ElementoId.de(turnoId),
                tipoContrato,
                incluirRetirados,
                pagina,
                tamano));

        return new ResultadoDeBusqueda(
                pag.contenido().stream().map(FilaDeEmpleado::de).toList(),
                pag.total(), pag.pagina(), pag.tamano(), pag.paginas(), incluirRetirados,
                pag.vacia() ? sugerenciaSinResultados(incluirRetirados) : null);
    }

    private static String sugerenciaSinResultados(boolean incluirRetirados) {
        return incluirRetirados
                ? "Ningún empleado cumple los criterios, ni siquiera en el histórico. "
                  + "Revise los criterios de búsqueda."
                : "Ningún empleado activo cumple los criterios. Revise los criterios o active "
                  + "la consulta histórica para incluir a los retirados (CU-018).";
    }

    /** Las áreas existentes, para poblar el filtro. Salen del cargo (RN-21, DEC-021). */
    @GetMapping("/areas")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<String> areas() {
        return buscar.areasParaFiltrar();
    }

    // ==================================================================
    // CU-009 · ficha completa · CU-010 · información propia
    // ==================================================================

    public record DerivadosDto(String cargo, String areaDependencia, Integer edad,
                               LocalDate fechaIngreso, String tipoContratoVigente) {}

    public record PeriodoDto(long id, int numeroVinculo, LocalDate fechaInicio, String estado,
                             LocalDate fechaRetiro, String motivoRetiro, String observaciones) {

        static PeriodoDto de(PeriodoLaboral p) {
            return new PeriodoDto(p.id().orElseThrow().valor(), p.numeroVinculo(),
                    p.fechaInicio(), p.estado().name(),
                    p.fechaRetiro().orElse(null),
                    p.motivoRetiro().map(Enum::name).orElse(null),
                    p.observacionesRetiro().orElse(null));
        }
    }

    public record CuentaDto(String estado, boolean yaInicioSesion) {}

    /**
     * CU-009 · la ficha completa.
     *
     * <p>{@code periodosCerrados} va en su propia lista y no mezclado con el
     * vigente: es el criterio de aceptación 3 y RN-13. Cualquier pantalla que
     * iterara una lista única mostraría el vínculo terminado como si fuera el
     * actual.</p>
     */
    public record FichaCompletaDto(long id,
                                   RespuestaDeFicha.Documento documento,
                                   RespuestaDeFicha ficha,
                                   String estado,
                                   int edad,
                                   DerivadosDto derivados,
                                   PeriodoDto periodoVigente,
                                   List<PeriodoDto> periodosCerrados,
                                   CuentaDto cuentaDeAcceso,
                                   boolean editable,
                                   List<String> bloquesPendientesDeConstruir) {

        static FichaCompletaDto de(ConsultarFichaDeEmpleado.Ficha f) {
            Empleado e = f.empleado();
            return new FichaCompletaDto(
                    e.id().orElseThrow().valor(),
                    RespuestaDeFicha.documentoDe(e),
                    RespuestaDeFicha.de(e),
                    e.estado().name(),
                    f.edad(),
                    f.derivados() == null ? null : new DerivadosDto(
                            f.derivados().cargo(), f.derivados().areaDependencia(),
                            f.derivados().edad(), f.derivados().fechaIngreso(),
                            f.derivados().tipoContratoVigente()),
                    f.periodoVigente() == null ? null : PeriodoDto.de(f.periodoVigente()),
                    f.periodosCerrados().stream().map(PeriodoDto::de).toList(),
                    f.cuenta() == null ? null
                            : new CuentaDto(f.cuenta().estado(), f.cuenta().yaInicioSesion()),
                    f.editable(),
                    f.bloquesPendientesDeConstruir());
        }
    }

    /**
     * CU-010 · lo que el empleado ve de sí mismo.
     *
     * <p>Es un registro distinto de {@link FichaCompletaDto} y no una versión con
     * campos nulos. Sin periodos anteriores, sin estado de la cuenta y sin los
     * bloques de procesos: RN-09 y CU-010 paso 2. Que sean dos tipos y no uno con
     * un indicador es lo que impide que un campo añadido mañana a la ficha del
     * administrador aparezca sin querer en la del empleado.</p>
     */
    public record FichaPropiaDto(long id,
                                 RespuestaDeFicha.Documento documento,
                                 RespuestaDeFicha ficha,
                                 String estado,
                                 int edad,
                                 String cargo,
                                 String areaDependencia,
                                 LocalDate fechaIngreso) {

        static FichaPropiaDto de(ConsultarFichaDeEmpleado.FichaPropia f) {
            Empleado e = f.empleado();
            return new FichaPropiaDto(
                    e.id().orElseThrow().valor(),
                    RespuestaDeFicha.documentoDe(e),
                    RespuestaDeFicha.de(e),
                    e.estado().name(),
                    f.edad(), f.cargo(), f.areaDependencia(), f.fechaIngreso());
        }
    }

    /**
     * CU-010 · la ficha propia. <b>Sin identificador en la ruta</b>, y es lo
     * importante de este endpoint.
     *
     * <p>El empleado sale de la sesión. No hay parámetro que manipular para
     * apuntar a otra persona, de modo que el criterio de aceptación 3 —«una
     * petición manipulada que apunte a otro empleado es rechazada en el servidor,
     * no solo ocultada en la interfaz»— se cumple porque la petición que habría
     * que rechazar no existe. Comprobar el identificador contra la sesión habría
     * sido igual de correcto y más frágil: bastaría un olvido en un endpoint
     * futuro para reabrirlo.</p>
     *
     * <p>No lleva {@code @PreAuthorize} porque no distingue rol: un administrador
     * también es un empleado con ficha. Lo que sí exige es sesión <b>plena</b>, y
     * de eso se encarga {@link GuardiaDeSesionRestringida}: mientras el cambio
     * obligatorio de contraseña esté pendiente, esta ruta no está en la lista de
     * permitidas y se rechaza (RN-20, precondición de CU-010).</p>
     */
    @GetMapping("/mi-ficha")
    public FichaPropiaDto miFicha(HttpServletRequest http) {
        return FichaPropiaDto.de(consultar.propia(empleadoDeLaSesion(http)));
    }

    // ==================================================================
    // CU-014 · actualizar datos propios habilitados por solicitud
    // ==================================================================

    /**
     * Cuerpo de CU-014: la ficha entera y la solicitud que la ampara.
     *
     * <p>La ficha va completa —no solo los campos habilitados— y es deliberado.
     * El formulario tiene delante la ficha entera, con el resto en modo consulta
     * (paso 2); enviar solo lo editable obligaría al servidor a distinguir «no lo
     * toques» de «déjalo vacío» en cada campo ausente, que es la ambigüedad de
     * PATCH que CU-008 ya rechazó. Enviándola completa, el servidor calcula qué
     * cambió y comprueba que todo lo cambiado esté habilitado (FE-02).</p>
     */
    public record PeticionDeActualizacionPropia(@NotNull Long solicitudId,
                                                @NotNull @Valid PeticionDeFicha ficha) {}

    public record RespuestaDeActualizacionPropia(long id,
                                                 long solicitudId,
                                                 String estadoDeLaSolicitud,
                                                 List<CampoCambiado> cambios,
                                                 String aviso) {

        static RespuestaDeActualizacionPropia de(ActualizarDatosPropios.Resultado r) {
            return new RespuestaDeActualizacionPropia(
                    r.empleado().id().orElseThrow().valor(),
                    r.solicitud().id().orElseThrow().valor(),
                    r.solicitud().estado().name(),
                    r.cambios().stream()
                            .map(c -> new CampoCambiado(c.codigo(), c.valorAnterior(), c.valorNuevo()))
                            .toList(),
                    r.huboCambios() ? null
                            : "No se modificó ningún dato, de modo que la solicitud sigue vigente "
                              + "y puede usarse cuando haya algo que corregir.");
        }
    }

    /**
     * CU-014 · el empleado actualiza los datos que su solicitud habilita.
     *
     * <p><b>Es {@code PUT /mi-ficha}, sin identificador en la ruta</b>, por lo
     * mismo que el {@code GET}: el empleado sale de la sesión y no hay parámetro
     * que apunte a otra persona (DEC-089). Lo que sí viaja es la solicitud, y el
     * servidor comprueba que sea suya antes de nada.</p>
     *
     * <p>Tampoco lleva {@code @PreAuthorize}: no distingue rol. Un administrador
     * que quiera corregir su propia ficha pasa por aquí igual que cualquiera, con
     * su solicitud, porque RN-02 no hace excepciones por rol —y editarse a sí
     * mismo por CU-008 sería exactamente la excepción que no existe—.</p>
     */
    @PutMapping("/mi-ficha")
    public RespuestaDeActualizacionPropia actualizarMiFicha(
            @Valid @RequestBody PeticionDeActualizacionPropia cuerpo,
            HttpServletRequest http) {
        return RespuestaDeActualizacionPropia.de(actualizarPropios.ejecutar(
                empleadoDeLaSesion(http),
                SolicitudId.de(cuerpo.solicitudId()),
                cuerpo.ficha().aDominio(),
                actor(http)));
    }

    /**
     * CU-009 · la ficha completa de un empleado. Solo administrador.
     *
     * <p>Un empleado que pruebe esta ruta recibe 403 y el intento queda auditado
     * como {@code ACCESO_NO_AUTORIZADO_RECHAZADO} con su cuenta y su rol, que es
     * lo que CU-010 FE-01 pide de RN-07: «rechaza la petición en el servidor y
     * registra el intento».</p>
     *
     * <p><b>Va después de {@code /mi-ficha} en este archivo, y no importa:</b>
     * Spring resuelve primero los segmentos literales y solo después las
     * variables de ruta, de modo que {@code /api/empleados/mi-ficha} nunca cae
     * aquí. Lo mismo vale para {@code /cargos} y {@code /catalogos}, que viven en
     * sus propios controladores.</p>
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public FichaCompletaDto ficha(@PathVariable long id) {
        return FichaCompletaDto.de(consultar.completa(EmpleadoId.de(id)));
    }

    // ==================================================================
    // CU-019 · descargar el perfil sociodemográfico en Excel
    // ==================================================================

    /**
     * CU-019 · el perfil sociodemográfico como archivo {@code .xlsx} (RF-EMP-09).
     *
     * <p><b>Los parámetros son los de CU-016</b>, y no por comodidad: el paso 2
     * ofrece exportar «todos los empleados activos, o un subconjunto según los
     * filtros vigentes de CU-016». Quien está viendo un listado filtrado pulsa
     * descargar y obtiene <b>ese</b> conjunto, porque la exportación reutiliza el
     * mismo origen y las mismas condiciones que la búsqueda.</p>
     *
     * <p><b>Sin {@code pagina} ni {@code tamanoPagina}</b>, a diferencia del
     * listado. Aquí se exporta el alcance completo: paginar una exportación
     * obligaría a pegar trozos a mano y produciría archivos distintos según cuándo
     * se pidió cada página. El tope de cien filas de CU-016 existe para impedir
     * que un listado se convierta en una exportación silenciosa; esta lo es
     * declaradamente, y por eso se audita.</p>
     *
     * <p><b>Devuelve 409 y ningún archivo cuando el alcance está vacío</b>
     * (FE-01). Un libro con solo encabezados se lee como «Recuca no tiene
     * empleados con ese perfil», que es una afirmación falsa sobre la empresa en
     * lugar de una sobre el filtro.</p>
     *
     * <p>El nombre del archivo lleva la fecha y si incluye retirados. Un archivo
     * con datos sensibles que circula por correo durante meses tiene que poder
     * decir de cuándo es sin abrirlo.</p>
     */
    @GetMapping("/perfil-sociodemografico")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<byte[]> perfilSociodemografico(
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Long cargo,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) Long turno,
            @RequestParam(required = false) String tipoContrato,
            @RequestParam(defaultValue = "false") boolean incluirRetirados,
            HttpServletRequest http) {

        ConsultaDeEmpleados.Criterios criterios = new ConsultaDeEmpleados.Criterios(
                busqueda,
                cargo == null ? null : CargoId.de(cargo),
                area,
                turno == null ? null : ElementoId.de(turno),
                tipoContrato,
                incluirRetirados,
                0, ConsultaDeEmpleados.Criterios.TAMANO_POR_OMISION);

        DescargarPerfilSociodemografico.Resultado resultado =
                perfilSociodemografico.ejecutar(criterios, actor(http));

        LocalDate hoy = LocalDate.now(ZONA_DEL_NEGOCIO);
        byte[] archivo = LibroDePerfilSociodemografico.armar(resultado, hoy);

        String nombre = "perfil-sociodemografico-" + hoy
                + (incluirRetirados ? "-con-historico" : "") + ".xlsx";

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre).build().toString())
                .body(archivo);
    }

    // ==================================================================
    // CU-015 · historial de auditoría de un empleado
    // ==================================================================

    /**
     * CU-015 · el historial de cambios de un empleado.
     *
     * <p><b>No hay caso de uso nuevo, y eso es exactamente lo que la
     * especificación pide.</b> Su diagrama dice «CU-015 <i>include</i> CU-005» y su
     * paso 2, «el sistema invoca CU-005 con el filtro por empleado ya aplicado».
     * Esta ruta es esa invocación: el mismo caso de uso, la misma consulta y la
     * misma auditoría de la consulta, con {@code empleadoId} puesto por el
     * servidor y no por quien llama. Escribir una consulta paralela habría sido
     * duplicar la única lectura de la bitácora que existe, y con ella el riesgo de
     * que una de las dos se quedara sin el filtro.</p>
     *
     * <p><b>El rango de fechas es opcional aquí</b> (DEC-100). Sin él se devuelve
     * el historial completo, que es lo que FA-01 describe para un empleado con
     * varios periodos laborales: la fecha del reingreso puede estar a años del
     * ingreso original y pedirlo por tramos de un año convertiría una consulta en
     * cinco. Por la misma razón puede ir <b>una sola</b> de las dos fechas, o un
     * tramo de más de un año (DEC-136); solo se rechaza un rango invertido
     * ({@code RANGO_DE_FECHAS_INVALIDO}).</p>
     *
     * <p>Cada asiento trae {@code periodoLaboralId}, que es lo que permite
     * «distinguir a cuál pertenece cada registro» (RN-13). Los asientos que no
     * cuelgan de un vínculo —los de acceso y cuentas— lo traen nulo, y así deben
     * mostrarse: pertenecen a la persona, no a un contrato suyo.</p>
     *
     * <p>La consulta queda auditada como {@code BITACORA_CONSULTADA}, igual que
     * CU-005 y por la misma razón (DEC-068): saber quién ha leído el rastro de
     * cambios de un empleado forma parte de lo que RN-07 vigila.</p>
     */
    @GetMapping("/{id}/historial")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ConsultaDeBitacora.Pagina historial(
            @PathVariable long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant hasta,
            @RequestParam(required = false) String accion,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "50") int tamanoPagina,
            HttpServletRequest http) {

        // Que el empleado exista se comprueba antes de consultar: un historial
        // vacío de alguien que no existe se lee como «esta persona no tiene
        // cambios», que es una afirmación sobre alguien inexistente.
        consultar.completa(EmpleadoId.de(id));

        CuentaAcceso actor = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return bitacora.ejecutar(
                new ConsultaDeBitacora.Filtro(desde, hasta, null, EmpleadoId.de(id),
                        accion, null, pagina, tamanoPagina),
                actor.id().orElseThrow());
    }

    // ==================================================================
    // CU-017 · registrar retiro · CU-127 · registrar reingreso
    // ==================================================================

    /** CU-017 paso 4 · qué procesos en curso se cancelarán, antes de confirmar. */
    public record ProcesosEnCursoDto(int solicitudesDeActualizacionEnCurso,
                                     boolean hayAlgoQueCancelar,
                                     List<String> pendientesDeConstruir) {}

    /**
     * Cuerpo de CU-017.
     *
     * <p>El motivo es obligatorio (paso 2) y no hay «sin motivo»: RN-07 exige que
     * la auditoría lo conserve y una liquidación depende de él. La fecha es
     * opcional y por omisión es hoy, que es el caso corriente.</p>
     *
     * <p>Los <b>documentos asociados</b> del paso 2 —carta, liquidación— no viajan
     * aquí: son de M03, y FA-01 permite expresamente registrar el retiro sin ellos
     * («la documentación pendiente no bloquea el retiro»). Cuando M03 exista se
     * cargarán con CU-021 contra el vínculo ya cerrado.</p>
     */
    public record PeticionDeRetiro(@NotBlank String motivo,
                                   LocalDate fechaDeRetiro,
                                   String observaciones) {}

    public record RespuestaDeRetiro(long id, String estado, PeriodoDto vinculoCerrado,
                                    int solicitudesCanceladas,
                                    List<String> cancelacionesPendientesDeConstruir,
                                    String aviso) {

        static RespuestaDeRetiro de(RegistrarRetiro.Resultado r) {
            return new RespuestaDeRetiro(
                    r.empleado().id().orElseThrow().valor(),
                    r.empleado().estado().name(),
                    PeriodoDto.de(r.periodoCerrado()),
                    r.solicitudesCanceladas(),
                    r.cancelacionesPendientesDeConstruir(),
                    // CU-017 paso 9 y criterio 2. Va en la respuesta porque es
                    // información del caso de uso: quien consuma la API debe saber
                    // que el acceso ya está cortado y no tiene que hacer nada más.
                    "La cuenta de acceso quedó deshabilitada y sus sesiones cerradas "
                    + "de forma inmediata (CU-004, RN-11).");
        }
    }

    /**
     * CU-017 paso 4 · la advertencia previa.
     *
     * <p>Es un {@code GET} porque no cambia nada: solo cuenta qué se perderá al
     * confirmar. Sin él, la advertencia del paso 4 sería una generalidad y el
     * administrador confirmaría sin saber qué está cancelando.</p>
     */
    @GetMapping("/{id}/retiro/previsualizacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ProcesosEnCursoDto previsualizarRetiro(@PathVariable long id) {
        var p = retirar.procesosQueSeCancelaran(EmpleadoId.de(id));
        return new ProcesosEnCursoDto(p.solicitudesDeActualizacion(), p.hayAlgoQueCancelar(),
                p.pendientesDeConstruir());
    }

    /**
     * CU-017 · registrar el retiro.
     *
     * <p><b>Sin precondiciones bloqueantes</b> (RN-14, criterio de aceptación 1):
     * se registra existan o no solicitudes, aprobaciones o firmas pendientes. Una
     * persona deja la empresa el día que la deja, y un sistema que exija resolver
     * trámites antes obliga a mentir en la fecha.</p>
     *
     * <p>Es {@code POST /{id}/retiro} y no {@code DELETE /{id}}: el empleado no se
     * elimina (RN-19). Un {@code DELETE} que en realidad archiva invita a creer
     * que existe un borrado.</p>
     *
     * <p>Si la cuenta de acceso no pudiera deshabilitarse, <b>este endpoint
     * devuelve error y el retiro no queda registrado</b>: un empleado retirado que
     * todavía pudiera entrar es el estado que la arquitectura declara inválido
     * (CU-017 FE-03, DEC-077).</p>
     */
    @PostMapping("/{id}/retiro")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDeRetiro registrarRetiro(@PathVariable long id,
                                             @Valid @RequestBody PeticionDeRetiro cuerpo,
                                             HttpServletRequest http) {
        return RespuestaDeRetiro.de(retirar.ejecutar(
                EmpleadoId.de(id),
                cuerpo.fechaDeRetiro(),
                motivoDeRetiro(cuerpo.motivo()),
                cuerpo.observaciones(),
                actor(http)));
    }

    /**
     * Traduce el motivo a la enumeración, con un mensaje que enumera los válidos.
     *
     * <p>{@code IllegalArgumentException} de {@code valueOf} produciría un 500 con
     * el texto «No enum constant», que no le dice nada a quien diligencia el
     * formulario.</p>
     */
    private static MotivoDeRetiro motivoDeRetiro(String valor) {
        try {
            return MotivoDeRetiro.valueOf(valor.strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ReglaDeNegocioViolada("MOTIVO_DE_RETIRO_INVALIDO",
                    "El motivo del retiro debe ser uno de: RENUNCIA, DESPIDO, FIN_DE_CONTRATO, "
                    + "MUTUO_ACUERDO u OTRO (CU-017 paso 2).");
        }
    }

    /**
     * Cuerpo de CU-127.
     *
     * <p>La ficha completa es obligatoria (paso 3, «confirma y actualiza los datos
     * de registro del Anexo D»): quien vuelve después de un tiempo casi siempre
     * cambió de teléfono, de EPS o de cargo, y reingresar con la ficha de hace
     * tres años produciría un contacto de emergencia que ya no responde.</p>
     */
    public record PeticionDeReingreso(LocalDate fechaDeReingreso,
                                      @NotNull @Valid PeticionDeFicha ficha) {}

    public record RespuestaDeReingreso(long id, String estado, PeriodoDto vinculoNuevo,
                                       List<CampoCambiado> camposActualizados,
                                       List<String> obligacionesPendientesDeConstruir,
                                       String aviso) {

        static RespuestaDeReingreso de(RegistrarReingreso.Resultado r) {
            return new RespuestaDeReingreso(
                    r.empleado().id().orElseThrow().valor(),
                    r.empleado().estado().name(),
                    PeriodoDto.de(r.vinculoNuevo()),
                    r.camposActualizados().stream().map(CampoCambiado::de).toList(),
                    r.obligacionesPendientesDeConstruir(),
                    "La cuenta de acceso quedó rehabilitada con credencial inicial nueva; "
                    + "la contraseña anterior dejó de servir (CU-003 FA-02, criterio 4). "
                    + "Si el empleado no tenía cuenta, no se le creó ninguna (DEC-017).");
        }
    }

    /**
     * CU-127 · registrar el reingreso.
     *
     * <p>Es {@code POST /{id}/reingreso} sobre el empleado que ya existe, no un
     * {@code POST /api/empleados} nuevo, y esa ruta <b>es</b> el criterio de
     * aceptación 1: el reingreso no genera un registro de empleado nuevo. La cédula
     * es única (RN-01) y lo que nace es el vínculo, no la persona.</p>
     *
     * <p>Al administrador que teclea una cédula del histórico en el alta lo trae
     * aquí CU-007 FA-02: aquel rechazo devuelve el identificador de esa persona
     * justamente para que la interfaz pueda ofrecer esta ruta.</p>
     */
    @PostMapping("/{id}/reingreso")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaDeReingreso registrarReingreso(@PathVariable long id,
                                                   @Valid @RequestBody PeticionDeReingreso cuerpo,
                                                   HttpServletRequest http) {
        return RespuestaDeReingreso.de(reingresar.ejecutar(
                EmpleadoId.de(id),
                cuerpo.ficha().aDominio(),
                cuerpo.fechaDeReingreso(),
                actor(http)));
    }
}
