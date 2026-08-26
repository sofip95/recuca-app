package co.recuca.empleados.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fichas de empleado para las pruebas de dominio, construidas con lo mínimo que
 * el Anexo D declara obligatorio.
 *
 * <p>Existe para que cada prueba diga <b>solo lo que está probando</b>. Una ficha
 * son treinta y ocho campos; repetirlos en cada prueba haría que el dato relevante
 * —la fecha de nacimiento, el correo— se perdiera entre treinta y siete iguales, y
 * que añadir un campo al Anexo D obligara a tocar todas las pruebas.</p>
 */
public final class FichasDePrueba {

    public static final LocalDate HOY = LocalDate.of(2026, 8, 24);

    private FichasDePrueba() {}

    public static DocumentoIdentidad documento(String numero) {
        return new DocumentoIdentidad(TipoDocumento.CC, numero, LocalDate.of(2010, 3, 15));
    }

    public static Identidad identidad(String nombres, String apellidos, String correo) {
        return new Identidad(nombres, apellidos, LocalDate.of(1992, 5, 1), correo, "3001234567");
    }

    public static DatosMedicosYDeEmergencia datosMedicos() {
        return new DatosMedicosYDeEmergencia(GrupoSanguineo.O_POSITIVO,
                "María Pérez", "3009998877", "Madre");
    }

    public static DatosLaborales datosLaborales() {
        return new DatosLaborales(CargoId.de(1), ElementoId.de(10),
                new BigDecimal("1500000"), "Sura", "Sura", "Porvenir", "Comfenalco");
    }

    public static PerfilSocial perfilSocial() {
        return new PerfilSocial(ElementoId.de(20), ElementoId.de(21), ElementoId.de(22),
                ElementoId.de(23), ElementoId.de(24), ElementoId.de(25), ElementoId.de(26),
                null, "Medellín", null, 0, null, false);
    }

    /** Ficha completa y válida, lista para registrar. */
    public static Empleado empleado(String cedula, String nombres, String apellidos, String correo) {
        return Empleado.registrar(documento(cedula), identidad(nombres, apellidos, correo),
                datosMedicos(), datosLaborales(), perfilSocial(),
                InformacionDeVida.VACIA, Tallas.VACIAS, HOY);
    }
}
