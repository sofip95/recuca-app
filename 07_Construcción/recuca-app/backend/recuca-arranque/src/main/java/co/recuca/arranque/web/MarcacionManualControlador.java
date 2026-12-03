package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.casodeuso.RegistrarMarcacionManual;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * CU-054, rama de marcación (la rama de novedad usa los endpoints de {@link
 * NovedadDeAusentismoControlador}, que ya existen). Solo administrador.
 */
@RestController
@RequestMapping("/api/ausentismo/empleados/{empleadoId}/marcaciones-manuales")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class MarcacionManualControlador {

    private final RegistrarMarcacionManual caso;

    public MarcacionManualControlador(RegistrarMarcacionManual caso) {
        this.caso = caso;
    }

    public record PeticionMarcacion(LocalDate fecha, LocalTime horaEntrada, LocalTime horaSalida,
                                    boolean confirmarSincronizada) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void registrar(@PathVariable long empleadoId, @RequestBody PeticionMarcacion p, HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        ActorDeLaOperacion actor = ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(),
                cuenta.esDeRespaldo());
        caso.ejecutar(EmpleadoId.de(empleadoId), p.fecha(), p.horaEntrada(), p.horaSalida(),
                p.confirmarSincronizada(), actor);
    }
}
