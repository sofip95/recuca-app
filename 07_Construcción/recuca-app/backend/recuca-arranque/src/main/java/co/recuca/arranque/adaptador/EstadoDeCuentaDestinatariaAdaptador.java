package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.aplicacion.puerto.EstadoDeCuentaDestinataria;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.dominio.EstadoCuenta;
import org.springframework.stereotype.Component;

/** RN-11, CU-119 FE-01, contra {@code CuentaAccesoRepositorio} de M01. */
@Component
public class EstadoDeCuentaDestinatariaAdaptador implements EstadoDeCuentaDestinataria {

    private final CuentaAccesoRepositorio cuentas;

    public EstadoDeCuentaDestinatariaAdaptador(CuentaAccesoRepositorio cuentas) {
        this.cuentas = cuentas;
    }

    @Override
    public boolean estaHabilitada(CuentaAccesoId cuentaId) {
        return cuentas.porId(cuentaId).map(c -> c.estado() == EstadoCuenta.HABILITADA).orElse(false);
    }
}
