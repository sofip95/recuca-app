package co.recuca.arranque.web;

import co.recuca.asistencia.aplicacion.casodeuso.MapearIdentificadorBiometrico;
import co.recuca.asistencia.aplicacion.casodeuso.MapearIdentificadorBiometrico.Configuracion;
import co.recuca.asistencia.aplicacion.casodeuso.MapearIdentificadorBiometrico.ResultadoDeAsignacion;
import co.recuca.asistencia.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio.ResumenIdentificador;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** CU-058 · Mapear identificador biométrico con la cédula. Solo administrador. */
@RestController
@RequestMapping("/api/asistencia/mapeo-de-identidad")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class MapeoDeIdentidadControlador {

    private final MapearIdentificadorBiometrico mapear;

    public MapeoDeIdentidadControlador(MapearIdentificadorBiometrico mapear) {
        this.mapear = mapear;
    }

    public record RespuestaConfiguracion(long empleadoId, String cedula, String nombreCompleto,
                                         List<String> identificadoresDispositivo) {
        static RespuestaConfiguracion de(Configuracion c) {
            return new RespuestaConfiguracion(c.empleadoId().valor(), c.cedula(), c.nombreCompleto(),
                    c.identificadoresDispositivo());
        }
    }

    public record RespuestaPendiente(String identificadorDispositivo, long cantidad, Instant masReciente,
                                     String nombreSugerido, String cedulaSugerida) {
        static RespuestaPendiente de(ResumenIdentificador r) {
            return new RespuestaPendiente(r.identificadorDispositivo(), r.cantidad(), r.masReciente(),
                    r.nombreSugerido(), r.cedulaSugerida());
        }
    }

    public record PeticionDeAsignacion(@NotBlank String identificadorDispositivo, @NotNull Long empleadoId) {}

    public record RespuestaAsignacion(long empleadoId, String identificadorDispositivo, int eventosReprocesados) {
        static RespuestaAsignacion de(ResultadoDeAsignacion r) {
            return new RespuestaAsignacion(r.mapeo().empleadoId().valor(), r.mapeo().identificadorDispositivo(),
                    r.eventosReprocesados());
        }
    }

    /** CU-058 paso 2. */
    @GetMapping
    public List<RespuestaConfiguracion> listar() {
        return mapear.listarParaConfiguracion().stream().map(RespuestaConfiguracion::de).toList();
    }

    /** CU-058 paso 3. */
    @GetMapping("/pendientes")
    public List<RespuestaPendiente> pendientes() {
        return mapear.listarIdentificadoresPendientes().stream().map(RespuestaPendiente::de).toList();
    }

    /** CU-058 pasos 4 a 8, FE-01, FE-02. */
    @PostMapping
    public RespuestaAsignacion asignar(@Valid @RequestBody PeticionDeAsignacion peticion, HttpServletRequest http) {
        var resultado = mapear.asignar(peticion.identificadorDispositivo(), EmpleadoId.de(peticion.empleadoId()), actor(http));
        return RespuestaAsignacion.de(resultado);
    }

    /** CU-058 FA-02 · reasignación deliberada. */
    @PostMapping("/reasignar")
    public RespuestaAsignacion reasignar(@Valid @RequestBody PeticionDeAsignacion peticion, HttpServletRequest http) {
        var resultado = mapear.reasignar(peticion.identificadorDispositivo(), EmpleadoId.de(peticion.empleadoId()), actor(http));
        return RespuestaAsignacion.de(resultado);
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }
}
