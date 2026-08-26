package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;

/**
 * Grupo LABORAL del Anexo D, <b>solo lo que se almacena</b>.
 *
 * <h2>Los tres campos que no están</h2>
 *
 * <p>El área o dependencia, el tipo de contrato y la fecha de ingreso pertenecen
 * a este grupo en el Anexo D y no son componentes de este registro, por RN-21:
 * el área es atributo del cargo, el tipo de contrato del contrato vigente y la
 * fecha de ingreso del periodo laboral vigente. Los tres se resuelven en
 * {@code reportes.v_ficha_empleado} y ninguno tiene columna (criterio C11).</p>
 *
 * <p>Por eso el formulario de CU-007 no los pide (criterio de aceptación 7) y
 * CU-008 no los deja editar: se corrigen en su origen.</p>
 *
 * <p><b>El salario base sí permanece aquí</b> y no se traslada al contrato
 * (DEC-022). Su histórico se reconstruye desde {@code registro_auditoria}, que es
 * lo que hace que CU-008 tenga que auditar campo a campo.</p>
 */
public record DatosLaborales(CargoId cargo,
                             ElementoId turno,
                             BigDecimal salarioBase,
                             String eps,
                             String arl,
                             String fondoPension,
                             String cajaCompensacion) {

    public DatosLaborales {
        if (cargo == null) {
            // CU-007 FE-04: sin cargo asignable no hay registro posible, y el
            // catálogo se entrega vacío a propósito (DEC-074).
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "Hay que seleccionar un cargo del catálogo (CU-007 FE-04, RF-EMP-11).");
        }
        if (turno == null) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "Hay que seleccionar un turno del catálogo (RF-EMP-13, CU-132 FE-03).");
        }
        salarioBase = Textos.importeObligatorio(salarioBase, "salario base");
        eps = Textos.obligatorio(eps, "EPS", 120);
        arl = Textos.obligatorio(arl, "ARL", 120);
        fondoPension = Textos.obligatorio(fondoPension, "fondo de pensión", 120);
        cajaCompensacion = Textos.obligatorio(cajaCompensacion, "caja de compensación", 120);
    }
}
