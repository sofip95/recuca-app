package co.recuca.arranque.web;

import co.recuca.empleados.aplicacion.casodeuso.DatosDeLaFicha;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.DatosMedicosYDeEmergencia;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.GrupoSanguineo;
import co.recuca.empleados.dominio.Identidad;
import co.recuca.empleados.dominio.InformacionDeVida;
import co.recuca.empleados.dominio.PerfilSocial;
import co.recuca.empleados.dominio.Tallas;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * El cuerpo del formulario de la ficha, agrupado como el Anexo D.
 *
 * <h2>Por qué va anidado y no plano</h2>
 *
 * <p>CU-007 paso 2 presenta los campos «agrupados según el Anexo D: identidad,
 * médica y de emergencia, laboral, social, información de vida y tallas». Un
 * cuerpo plano de treinta y ocho campos obligaría al frontend a saberse de
 * memoria a qué grupo pertenece cada uno para dibujar el formulario, y ese
 * conocimiento se desincronizaría del anexo en la primera modificación. Con esta
 * forma, la agrupación viaja en el propio contrato.</p>
 *
 * <h2>Lo que este cuerpo NO tiene</h2>
 *
 * <ul>
 *   <li><b>El documento</b>, que va aparte en el registro y no existe en la
 *       edición (RN-01, CU-008 FE-02). Un cuerpo que no lo transporta es una
 *       regla que no se puede violar.</li>
 *   <li><b>Área, tipo de contrato y fecha de ingreso</b> como campos de la ficha:
 *       son derivados (RN-21) y el criterio de aceptación 7 de CU-007 exige que
 *       no aparezcan como digitables. El área sale del cargo; el tipo de contrato,
 *       del contrato vigente; la fecha de ingreso vive en el periodo laboral y se
 *       envía aparte, solo al registrar.</li>
 *   <li><b>La edad</b>, que se calcula (RF-EMP-08, criterio de aceptación 3).</li>
 * </ul>
 *
 * <p>Las anotaciones de validación aquí comprueban únicamente <b>presencia</b>;
 * la forma y las reglas las comprueban los objetos de valor del dominio, que es
 * donde valen para cualquier vía de entrada y no solo para HTTP.</p>
 */
public record PeticionDeFicha(@NotNull @Valid Identidades identidad,
                              @NotNull @Valid Medica medica,
                              @NotNull @Valid Laboral laboral,
                              @NotNull @Valid Social social,
                              @Valid Vida informacionDeVida,
                              @Valid TallasDto tallas) {

    /** Grupo IDENTIDAD del Anexo D, sin el documento. */
    public record Identidades(@NotBlank String nombres,
                              @NotBlank String apellidos,
                              @NotNull LocalDate fechaNacimiento,
                              @NotBlank String correo,
                              @NotBlank String celular) {}

    /** Grupo MEDICA_EMERGENCIA. */
    public record Medica(@NotBlank String grupoSanguineo,
                         @NotBlank String contactoNombre,
                         @NotBlank String contactoTelefono,
                         @NotBlank String parentesco) {}

    /** Grupo LABORAL, solo lo que se almacena. */
    public record Laboral(@NotNull Long cargoId,
                          @NotNull Long turnoElementoId,
                          @NotNull BigDecimal salarioBase,
                          @NotBlank String eps,
                          @NotBlank String arl,
                          @NotBlank String fondoPension,
                          @NotBlank String cajaCompensacion) {}

    /** Grupo SOCIAL. El nivel Sisbén es el único opcional de los nueve. */
    public record Social(@NotNull Long generoElementoId,
                         @NotNull Long etniaElementoId,
                         @NotNull Long discapacidadElementoId,
                         @NotNull Long estadoCivilElementoId,
                         @NotNull Long tipoViviendaElementoId,
                         @NotNull Long medioTransporteElementoId,
                         @NotNull Long nivelEscolaridadElementoId,
                         Long nivelSisbenElementoId,
                         @NotBlank String ciudadResidencia,
                         String profesion,
                         int personasACargo,
                         BigDecimal ingresosAdicionales,
                         boolean esCabezaDeFamilia) {}

    /** Grupo INFORMACION_DE_VIDA. Los tres opcionales (CU-007 FA-01). */
    public record Vida(String habitosVidaSalud,
                       String desplazamientoCasaTrabajo,
                       String hobby) {}

    /** Grupo TALLAS. Las tres opcionales. */
    public record TallasDto(String superior, String inferior, String calzado) {}

    /** Traduce el cuerpo HTTP a los objetos de valor del dominio, que son los que validan. */
    public DatosDeLaFicha aDominio() {
        return new DatosDeLaFicha(
                new Identidad(identidad.nombres(), identidad.apellidos(),
                        identidad.fechaNacimiento(), identidad.correo(), identidad.celular()),
                new DatosMedicosYDeEmergencia(GrupoSanguineo.de(medica.grupoSanguineo()),
                        medica.contactoNombre(), medica.contactoTelefono(), medica.parentesco()),
                new DatosLaborales(CargoId.de(laboral.cargoId()),
                        ElementoId.de(laboral.turnoElementoId()), laboral.salarioBase(),
                        laboral.eps(), laboral.arl(), laboral.fondoPension(),
                        laboral.cajaCompensacion()),
                new PerfilSocial(
                        ElementoId.de(social.generoElementoId()),
                        ElementoId.de(social.etniaElementoId()),
                        ElementoId.de(social.discapacidadElementoId()),
                        ElementoId.de(social.estadoCivilElementoId()),
                        ElementoId.de(social.tipoViviendaElementoId()),
                        ElementoId.de(social.medioTransporteElementoId()),
                        ElementoId.de(social.nivelEscolaridadElementoId()),
                        social.nivelSisbenElementoId() == null
                                ? null : ElementoId.de(social.nivelSisbenElementoId()),
                        social.ciudadResidencia(), social.profesion(), social.personasACargo(),
                        social.ingresosAdicionales(), social.esCabezaDeFamilia()),
                informacionDeVida == null ? InformacionDeVida.VACIA
                        : new InformacionDeVida(informacionDeVida.habitosVidaSalud(),
                                informacionDeVida.desplazamientoCasaTrabajo(),
                                informacionDeVida.hobby()),
                tallas == null ? Tallas.VACIAS
                        : new Tallas(tallas.superior(), tallas.inferior(), tallas.calzado()));
    }
}
