package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

/**
 * Grupo MEDICA_EMERGENCIA del Anexo D: a quién avisar y qué saber si algo pasa
 * en el puesto de trabajo.
 *
 * <p>Los cuatro campos son obligatorios en {@code campo_empleado} y aquí se
 * exigen igual. No es rigidez administrativa: son los datos que el SG-SST
 * necesita disponibles en el momento de un accidente, y un registro incompleto
 * solo se descubre cuando ya no hay tiempo de completarlo.</p>
 */
public record DatosMedicosYDeEmergencia(GrupoSanguineo grupoSanguineo,
                                        String contactoNombre,
                                        String contactoTelefono,
                                        String parentesco) {

    public DatosMedicosYDeEmergencia {
        if (grupoSanguineo == null) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "El grupo sanguíneo es obligatorio (CU-007 FE-02).");
        }
        contactoNombre = Textos.obligatorio(contactoNombre, "contacto de emergencia", 160);
        contactoTelefono = Textos.obligatorio(contactoTelefono, "teléfono de emergencia", 25);
        parentesco = Textos.obligatorio(parentesco, "parentesco", 60);
    }
}
