package co.recuca.empleados.dominio;

/**
 * Un campo de la ficha, tal como lo describe {@code empleados.campo_empleado}
 * (RF-EMP-14, DEC-029).
 *
 * <p>Es el metadato, no el valor. Existe para que el mecanismo de solicitudes
 * opere sobre datos y no sobre una lista escrita en el código: CU-011 paso 2
 * presenta «los campos que el catálogo declara habilitables», y esa frase solo
 * puede cumplirse si hay un catálogo al que preguntarle.</p>
 *
 * <p>El {@code codigo} coincide con la clave de {@link Empleado#comoCampos()} y
 * con el nombre de la columna, y esa coincidencia es lo que permite comprobar en
 * el servidor que una edición no tocó un campo fuera de la solicitud (CU-014
 * FE-02) comparando códigos, sin traducir nada por el camino.</p>
 *
 * @param habilitablePorSolicitud si puede habilitarse al empleado. Es falso de
 *        forma permanente en el número de documento (RN-01), en el correo
 *        (RF-USR-01) y en los cuatro derivados (RN-21)
 * @param esDerivado si la ficha lo muestra pero no lo almacena: área, tipo de
 *        contrato, fecha de ingreso y edad. Se corrigen en su origen, nunca aquí
 */
public record CampoDelEmpleado(long id,
                               String codigo,
                               String nombre,
                               String grupoAnexoD,
                               boolean habilitablePorSolicitud,
                               boolean esDerivado) {}
