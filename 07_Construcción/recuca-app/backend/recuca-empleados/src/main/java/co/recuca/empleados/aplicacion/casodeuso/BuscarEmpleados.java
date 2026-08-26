package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;

import java.util.List;

/**
 * CU-016 · Buscar y filtrar empleados, y <b>CU-018</b> · Consultar el histórico de
 * retirados.
 *
 * <p>Trazabilidad: RF-EMP-06, RF-AUS-12 · RN-01 (la cédula es única, de ahí que
 * su búsqueda devuelva a lo sumo uno), RN-04 (los retirados no aparecen salvo
 * consulta histórica explícita), RN-13 (los periodos cerrados no se mezclan con
 * el vigente), RN-21 (el área sale del cargo y el tipo de contrato del contrato
 * vigente).</p>
 *
 * <h2>Por qué CU-016 y CU-018 son la misma clase</h2>
 *
 * <p>Porque CU-018 <b>es</b> CU-016 con la consulta histórica activada. Léanse
 * uno al lado del otro: CU-018 paso 1 dice «el administrador activa la consulta
 * histórica desde el listado de empleados» y su paso 3, «busca o filtra por los
 * mismos criterios de CU-016». Lo que CU-016 llama FA-01, CU-018 lo llama flujo
 * principal.</p>
 *
 * <p>Escribirlos como dos clases habría producido dos consultas casi iguales que
 * se separarían en el primer filtro nuevo: alguien añadiría el filtro por turno
 * al listado activo y olvidaría el histórico, y el síntoma sería que el mismo
 * criterio da resultados distintos según la casilla. Es la misma razón por la que
 * CU-132 resuelve nueve catálogos con un mecanismo (DEC-020).</p>
 *
 * <p><b>Lo que sí es distinto</b> es que la consulta histórica tiene que ser una
 * <b>decisión explícita</b> de quien consulta. {@code Criterios.porOmision()} deja
 * {@code incluirRetirados} en falso y ese es el estado en que se abre el listado:
 * RN-04 no admite que los retirados aparezcan por descuido, y el criterio de
 * aceptación 1 de CU-016 lo exige.</p>

 * <p>La consulta histórica <b>añade</b> los retirados, no los aísla. CU-018 FA-01
 * pide que dé acceso también a los periodos cerrados de empleados hoy activos que
 * reingresaron (RN-13); un listado que mostrara solo retirados dejaría a esos
 * fuera, que son justo los casos que hacen falta cuando se busca un vínculo
 * anterior.</p>
 *
 * <h2>Sin auditoría, y conviene decir por qué</h2>
 *
 * <p>El Anexo H no tiene literal para una búsqueda, y DEC-073 es explícita:
 * inventar uno es el error que costó renombrar siete literales en M01. La
 * consulta que <b>sí</b> se audita es la descarga del perfil sociodemográfico
 * (CU-019, {@code PERFIL_SOCIODEMOGRAFICO_DESCARGADO}), porque ahí la información
 * sale del sistema y deja de estar bajo sus controles. Un listado sin datos
 * sensibles que se consulta decenas de veces al día no está en ese caso, y
 * auditarlo llenaría la bitácora de ruido justo donde CU-005 tiene que ser
 * legible.</p>
 */
public class BuscarEmpleados {

    private final ConsultaDeEmpleados consultas;

    public BuscarEmpleados(ConsultaDeEmpleados consultas) {
        this.consultas = consultas;
    }

    /**
     * CU-016 pasos 2 a 4.
     *
     * <p>El filtrado ocurre en la base y no en memoria: paginar en Java exigiría
     * traer todas las fichas para descartar casi todas, y con datos sensibles del
     * artículo 5 de la Ley 1581 eso significa moverlos sin necesidad.</p>
     */
    public ConsultaDeEmpleados.Pagina<ConsultaDeEmpleados.FilaDeEmpleado> ejecutar(
            ConsultaDeEmpleados.Criterios criterios) {
        return consultas.buscar(criterios == null
                ? ConsultaDeEmpleados.Criterios.porOmision() : criterios);
    }

    /** Las áreas existentes, para poblar el filtro. Salen del cargo (RN-21, DEC-021). */
    public List<String> areasParaFiltrar() {
        return consultas.areas();
    }
}
