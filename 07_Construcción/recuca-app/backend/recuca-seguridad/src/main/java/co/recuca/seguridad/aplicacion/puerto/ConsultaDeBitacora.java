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
                   String direccionOrigen) {}

    record Pagina(List<Asiento> asientos, long total, int pagina, int tamanoPagina) {}

    Pagina buscar(Filtro filtro);

    Optional<Asiento> porId(long id, Instant ocurridoEn);
}
