package co.recuca.arranque.web;

import co.recuca.empleados.dominio.Empleado;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * La ficha del empleado tal como sale por HTTP, agrupada como el Anexo D.
 *
 * <h2>Por qué tiene exactamente la forma de {@link PeticionDeFicha}</h2>
 *
 * <p>Lo que CU-009 devuelve y lo que CU-008 recibe son la misma ficha. Con dos
 * formas distintas, el frontend necesitaría dos modelos y una traducción entre
 * ellos, y esa traducción es donde aparecen los campos que se leen y no se
 * guardan: alguien muestra `contactoNombre` y envía `contacto_nombre`, el
 * servidor lo recibe nulo y la validación lo rechaza, o peor, lo acepta vacío.
 * Con la misma forma, lo que se lee se puede devolver tal cual.</p>
 *
 * <p><b>El documento va aparte</b>, igual que en la petición: es lo único
 * inmutable (RN-01, CU-008 FE-02), y que no forme parte de este registro es lo
 * que hace imposible reenviarlo por descuido en una edición.</p>
 */
public record RespuestaDeFicha(Identidad identidad,
                               Medica medica,
                               Laboral laboral,
                               Social social,
                               Vida informacionDeVida,
                               Tallas tallas) {

    public record Identidad(String nombres, String apellidos, LocalDate fechaNacimiento,
                            String correo, String celular) {}

    public record Medica(String grupoSanguineo, String contactoNombre,
                         String contactoTelefono, String parentesco) {}

    public record Laboral(long cargoId, long turnoElementoId, BigDecimal salarioBase,
                          String eps, String arl, String fondoPension, String cajaCompensacion) {}

    public record Social(long generoElementoId, long etniaElementoId, long discapacidadElementoId,
                         long estadoCivilElementoId, long tipoViviendaElementoId,
                         long medioTransporteElementoId, long nivelEscolaridadElementoId,
                         Long nivelSisbenElementoId, String ciudadResidencia, String profesion,
                         int personasACargo, BigDecimal ingresosAdicionales,
                         boolean esCabezaDeFamilia) {}

    /**
     * Grupo INFORMACION_DE_VIDA.
     *
     * <p>{@code habitosVidaSalud} sale <b>descifrado</b>, que es lo que CU-009
     * criterio 1 pide —«la ficha muestra todos los campos del Anexo D»— y lo que
     * CU-010 permite a su titular. Quien llega aquí es el administrador o el
     * propio empleado; el cifrado protege el dato en reposo, no de quien tiene
     * derecho a leerlo.</p>
     */
    public record Vida(String habitosVidaSalud, String desplazamientoCasaTrabajo, String hobby) {}

    public record Tallas(String superior, String inferior, String calzado) {}

    /** El documento de identidad, aparte de la ficha porque es inmutable (RN-01). */
    public record Documento(String tipo, String numero, LocalDate fechaExpedicion) {}

    public static Documento documentoDe(Empleado e) {
        return new Documento(e.documento().tipo().name(), e.documento().numero(),
                e.documento().fechaExpedicion());
    }

    public static RespuestaDeFicha de(Empleado e) {
        var i = e.identidad();
        var m = e.datosMedicos();
        var l = e.datosLaborales();
        var s = e.perfilSocial();
        var v = e.informacionDeVida();
        var t = e.tallas();

        return new RespuestaDeFicha(
                new Identidad(i.nombres(), i.apellidos(), i.fechaNacimiento(), i.correo(), i.celular()),
                new Medica(m.grupoSanguineo().literal(), m.contactoNombre(),
                        m.contactoTelefono(), m.parentesco()),
                new Laboral(l.cargo().valor(), l.turno().valor(), l.salarioBase(),
                        l.eps(), l.arl(), l.fondoPension(), l.cajaCompensacion()),
                new Social(s.genero().valor(), s.etnia().valor(), s.discapacidad().valor(),
                        s.estadoCivil().valor(), s.tipoVivienda().valor(),
                        s.medioTransporte().valor(), s.nivelEscolaridad().valor(),
                        s.nivelSisben() == null ? null : s.nivelSisben().valor(),
                        s.ciudadResidencia(), s.profesion(), s.personasACargo(),
                        s.ingresosAdicionales(), s.esCabezaDeFamilia()),
                new Vida(v.habitosVidaSalud(), v.desplazamientoCasaTrabajo(), v.hobby()),
                new Tallas(t.superior(), t.inferior(), t.calzado()));
    }
}
