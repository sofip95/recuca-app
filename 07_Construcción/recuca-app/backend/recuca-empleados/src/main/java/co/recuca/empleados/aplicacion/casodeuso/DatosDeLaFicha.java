package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.Tallas;

import java.util.Objects;

/**
 * Los seis grupos del Anexo D que se diligencian en el formulario, agrupados en
 * un solo argumento.
 *
 * <p>CU-007 y CU-008 reciben exactamente lo mismo salvo por el documento —que
 * CU-008 no admite, por RN-01— y por la fecha de ingreso. Tenerlo en un registro
 * evita dos firmas de siete parámetros que habría que mantener sincronizadas, y
 * evita sobre todo que se desincronicen: añadir un campo al Anexo D y olvidarlo
 * en una de las dos es un error que compila.</p>
 *
 * <p>El documento NO forma parte de este registro, y esa ausencia es
 * deliberada: es lo único que distingue lo editable de lo que no lo es.</p>
 */
public record DatosDeLaFicha(Identidad identidad,
                             DatosMedicosYDeEmergencia datosMedicos,
                             DatosLaborales datosLaborales,
                             PerfilSocial perfilSocial,
                             InformacionDeVida informacionDeVida,
                             Tallas tallas) {

    public DatosDeLaFicha {
        Objects.requireNonNull(identidad, "Faltan los datos de identidad");
        Objects.requireNonNull(datosMedicos, "Faltan los datos médicos y de emergencia");
        Objects.requireNonNull(datosLaborales, "Faltan los datos laborales");
        Objects.requireNonNull(perfilSocial, "Falta el perfil social");
        // Los dos últimos son grupos enteramente opcionales (CU-007 FA-01).
        informacionDeVida = informacionDeVida == null ? InformacionDeVida.VACIA : informacionDeVida;
        tallas = tallas == null ? Tallas.VACIAS : tallas;
    }
}
