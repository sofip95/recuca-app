package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ErrorDeDominio;

/**
 * CU-007 FA-02 · la cédula corresponde a alguien que ya estuvo vinculado.
 *
 * <p><b>No es un error de validación sino un desvío del flujo</b>, y por eso
 * lleva el identificador del empleado: la respuesta tiene que poder ofrecer
 * «registrar su reingreso» (CU-127) en lugar de «corrija la cédula», y sin el
 * identificador la interfaz no tendría a dónde llevar al administrador.</p>
 *
 * <p>Se distingue de CU-007 FE-01 —cédula de un empleado <b>activo</b>— porque
 * los dos desenlaces son distintos: aquel se rechaza y este se redirige. Es la
 * razón entera de que exista la consulta previa a la inserción.</p>
 */
public class EmpleadoEnElHistorico extends ErrorDeDominio {

    private final transient EmpleadoId empleadoId;

    public EmpleadoEnElHistorico(EmpleadoId empleadoId, String nombreCompleto) {
        super("EMPLEADO_EN_EL_HISTORICO",
                "Esa cédula corresponde a " + nombreCompleto + ", que ya estuvo vinculado y hoy "
                + "figura como retirado. Corresponde registrar su reingreso, no un empleado nuevo "
                + "(CU-007 FA-02, CU-127).");
        this.empleadoId = empleadoId;
    }

    /** A quién lleva la interfaz para registrar el reingreso. */
    public EmpleadoId empleadoId() {
        return empleadoId;
    }
}
