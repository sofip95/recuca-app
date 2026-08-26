package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Lectura de la bitácora (CU-005).
 *
 * <p>Es un puerto de SOLO LECTURA, y su ausencia de métodos de escritura no es
 * un descuido: el criterio de aceptación 2 de CU-005 exige que no exista función
 * alguna para editar o eliminar registros de auditoría «ni en interfaz ni en
 * API». La escritura tiene su propio puerto, {@code Auditor}, que solo inserta.</p>
 */
public interface ConsultaDeBitacora {

    /** Filtros combinables de CU-005 paso 3. Cualquiera puede ir nulo. */
    record Filtro(Instant desde,
                  Instant hasta,
                  CuentaAccesoId cuentaAccesoId,
                  EmpleadoId empleadoId,
                  String accion,
                  String entidadTipo,
                  int pagina,
                  int tamanoPagina) {

        /** Tope duro de página: CU-005 FE-02 obliga a acotar antes que a degradar el servicio. */
        public static final int TAMANO_MAXIMO = 200;

        public Filtro {
            if (tamanoPagina <= 0 || tamanoPagina > TAMANO_MAXIMO) {
                tamanoPagina = 50;
            }
            if (pagina < 0) {
                pagina = 0;
            }
        }
    }

    /**
     * Un asiento tal como se lee.
     *
     * <p><b>Los tres últimos campos los añadió CU-015</b>, y no son un adorno:</p>
     *
     * <ul>
     *   <li>{@code valorAnterior} y {@code valorNuevo} son lo que el paso 3 de
     *       CU-015 exige mostrar —«campo modificado, valor anterior y valor
     *       nuevo»— y lo que el paso 6 de CU-005 llama «la información completa
     *       del evento». Sin ellos, el detalle de un registro devolvía
     *       exactamente lo mismo que el listado.</li>
     *   <li>{@code periodoLaboralId} es lo que hace posible CU-015 FA-01:
     *       distinguir a qué vínculo pertenece cada registro cuando el empleado
     *       reingresó (RN-13). La fecha no basta —un asiento del día del
     *       reingreso puede pertenecer a cualquiera de los dos—.</li>
     * </ul>
     *
     * <p>Los dos valores vienen ya enmascarados desde la escritura donde
     * corresponde: los hábitos de vida y salud se auditan como
     * {@code Empleado.VALOR_NO_REGISTRADO} (DEC-085), de modo que leerlos aquí no
     * expone un dato de salud que la ficha guarda cifrado. Y no hay contraseñas
     * ni tokens en ninguna circunstancia: lo prohíbe el propio
     * {@code AsientoAuditoria} en la escritura, que es donde hay que impedirlo.</p>
     */
    record Asiento(long id,
                   Instant ocurridoEn,
                   Long cuentaAccesoId,
                   String rolActor,
                   boolean conCuentaRespaldo,
                   String accion,
                   String entidadTipo,
                   Long entidadId,
                   Long empleadoId,
                   String resultado,
                   String motivo,
                   String origenCambio,
                   String direccionOrigen,
                   String valorAnterior,
                   String valorNuevo,
                   Long periodoLaboralId) {}

    record Pagina(List<Asiento> asientos, long total, int pagina, int tamanoPagina) {}

    Pagina buscar(Filtro filtro);

    Optional<Asiento> porId(long id, Instant ocurridoEn);
}
