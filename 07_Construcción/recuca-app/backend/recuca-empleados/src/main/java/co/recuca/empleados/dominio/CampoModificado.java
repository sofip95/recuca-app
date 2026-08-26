package co.recuca.empleados.dominio;

/**
 * Un campo que cambió en una edición: su código del Anexo D, el valor anterior y
 * el nuevo (RF-EMP-05, CU-008 paso 6).
 *
 * <p>El código es el de {@code empleados.campo_empleado.codigo} y coincide con el
 * nombre de la columna. No es casual: es lo que permite que CU-015 muestre «qué
 * campo cambió» con el rótulo que el usuario ve en el formulario, resolviéndolo
 * contra la tabla de metadatos en lugar de contra una lista escrita en el
 * código (RF-EMP-14, DEC-029).</p>
 *
 * <p><b>El valor puede venir enmascarado.</b> {@link Empleado#VALOR_NO_REGISTRADO}
 * ocupa el lugar de los datos que no deben quedar escritos en claro en una
 * bitácora de retención indefinida. Hoy solo afecta a los hábitos de vida y
 * salud, que son dato de salud y viajan cifrados en su propia columna.</p>
 */
public record CampoModificado(String codigo, String valorAnterior, String valorNuevo) {}
