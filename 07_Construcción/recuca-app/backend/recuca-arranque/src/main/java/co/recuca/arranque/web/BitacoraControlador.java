package co.recuca.arranque.web;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.casodeuso.ConsultarBitacora;
import co.recuca.seguridad.aplicacion.puerto.ConsultaDeBitacora;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * CU-005 · Consultar la bitácora de auditoría.
 *
 * <p><b>Solo expone GET.</b> No hay PUT, PATCH ni DELETE, y su ausencia es el
 * criterio de aceptación 2 del caso de uso: no debe existir función para editar
 * ni eliminar registros de auditoría, ni en interfaz ni en API. El rol de base
 * de datos lo refuerza por debajo, de modo que ni añadiendo un método aquí se
 * podría alterar la bitácora.</p>
 */
@RestController
@RequestMapping("/api/seguridad/bitacora")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class BitacoraControlador {

    private final ConsultarBitacora consultar;

    public BitacoraControlador(ConsultarBitacora consultar) {
        this.consultar = consultar;
    }

    @GetMapping
    public ConsultaDeBitacora.Pagina consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant hasta,
            @RequestParam(required = false) Long cuentaAccesoId,
            @RequestParam(required = false) Long empleadoId,
            @RequestParam(required = false) String accion,
            @RequestParam(required = false) String entidadTipo,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "50") int tamanoPagina,
            HttpServletRequest http) {

        CuentaAcceso actor = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);

        return consultar.ejecutar(new ConsultaDeBitacora.Filtro(
                desde, hasta,
                cuentaAccesoId == null ? null : CuentaAccesoId.de(cuentaAccesoId),
                empleadoId == null ? null : EmpleadoId.de(empleadoId),
                accion, entidadTipo, pagina, tamanoPagina),
                actor.id().orElseThrow());
    }
}
