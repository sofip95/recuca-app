package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.seguridad.dominio.ContrasenaHash;

import java.util.List;

/**
 * Historial criptográfico para la prohibición de reutilizar las cinco anteriores
 * (RF-USR-08). Es la única tabla de M01 sobre la que el rol de aplicación tiene
 * DELETE, y por un motivo acotado: al guardar la sexta hay que retirar la más
 * antigua, porque conservarlas todas ampliaría la prohibición más allá de lo que
 * el requisito establece.
 */
public interface ContrasenaAnteriorRepositorio {

    List<ContrasenaHash> ultimasDeLaCuenta(CuentaAccesoId cuentaAccesoId, int cuantas);

    void registrar(CuentaAccesoId cuentaAccesoId, ContrasenaHash hash, int conservarSolo);
}
