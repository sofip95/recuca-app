package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.aplicacion.puerto.PerfilSociodemografico;

import java.util.List;

/**
 * CU-019 · Descargar perfil sociodemográfico en Excel.
 *
 * <p>Trazabilidad: RF-EMP-09 · RN-04 (por defecto solo activos), RN-07 (la
 * descarga se audita).</p>
 *
 * <h2>Qué devuelve y qué no</h2>
 *
 * <p>Devuelve <b>las filas</b>, no un archivo. Armar el libro de cálculo es
 * infraestructura —formato, celdas, tipos de columna— y vive en la capa externa;
 * si este caso de uso devolviera bytes, el módulo de dominio necesitaría Apache
 * POI y la regla «el núcleo no conoce la capa externa» se rompería por una
 * cuestión de formato de archivo.</p>
 *
 * <h2>El alcance por defecto excluye a los retirados</h2>
 *
 * <p>RN-04 y el criterio de aceptación 3. Ampliarlo al histórico es FA-01 y se
 * pide explícitamente con {@code incluirRetirados}; no es lo que ocurre si a
 * alguien se le olvida un parámetro.</p>
 *
 * <h2>Por qué la descarga se audita y las consultas no</h2>
 *
 * <p>Las cuatro consultas de M02 no dejan asiento (DEC-091): el Anexo H no tiene
 * literal para ellas y un listado que se abre decenas de veces al día llenaría la
 * bitácora de ruido. Esta sí, y el anexo sí tiene literal —{@code
 * PERFIL_SOCIODEMOGRAFICO_DESCARGADO}—, porque aquí la información <b>sale del
 * sistema</b>: una vez descargado, el archivo queda fuera de todo control técnico
 * que este proyecto pueda ejercer. Lo único que queda es saber quién lo sacó,
 * cuándo y con qué alcance.</p>
 *
 * <h2>Una advertencia que no es del código pero condiciona su uso</h2>
 *
 * <p>El archivo contiene datos personales y algunos <b>sensibles</b> —etnia,
 * discapacidad y hábitos de vida y salud—, tratados bajo la Ley 1581 de 2012. Por
 * eso el alcance debe limitarse a lo necesario para la finalidad declarada, que
 * es el Programa de Vigilancia Laboral. Con las matrices de SST fuera del alcance
 * de este ciclo (DEC-097), este archivo es además el único puente entre los datos
 * del sistema y el trabajo de SST que se hará por fuera: eso lo vuelve más
 * necesario, no menos, y también más delicado.</p>
 */
public class DescargarPerfilSociodemografico {

    private final PerfilSociodemografico perfiles;
    private final Auditor auditor;

    public DescargarPerfilSociodemografico(PerfilSociodemografico perfiles, Auditor auditor) {
        this.perfiles = perfiles;
        this.auditor = auditor;
    }

    public Resultado ejecutar(ConsultaDeEmpleados.Criterios criterios, ActorDeLaOperacion actor) {
        List<PerfilSociodemografico.Fila> filas = perfiles.exportar(criterios);

        if (filas.isEmpty()) {
            // FE-01 · «El sistema informa y no genera archivo». Un libro con solo
            // encabezados sería peor que un mensaje: quien lo abre concluye que
            // Recuca no tiene empleados con ese perfil, cuando lo que ocurrió es
            // que el filtro no encontró a nadie.
            throw new ReglaDeNegocioViolada("SIN_EMPLEADOS_EN_EL_ALCANCE",
                    "Ningún empleado cumple los criterios seleccionados, de modo que no hay "
                    + "archivo que generar (CU-019 FE-01).");
        }

        auditar(criterios, filas.size(), actor);
        return new Resultado(filas, descripcionDelAlcance(criterios), filas.size());
    }

    /**
     * El asiento va en transacción propia, como el de CU-005.
     *
     * <p>No hay ninguna escritura de negocio con la que compartirla: lo que se
     * audita es una lectura que sale del sistema. {@code registrar} es además lo
     * correcto si algo falla después —al escribir el archivo, por ejemplo—:
     * la descarga se pidió, y esa petición es el hecho que interesa conservar.</p>
     *
     * <p>En el asiento va <b>el alcance, no los datos</b>. Volcar las filas
     * exportadas en {@code valor_nuevo} duplicaría en una tabla de retención
     * indefinida exactamente los datos sensibles que el caso de uso advierte que
     * hay que limitar.</p>
     */
    private void auditar(ConsultaDeEmpleados.Criterios criterios, int filas, ActorDeLaOperacion actor) {
        Instantanea alcance = Instantanea.de()
                .con("empleados_exportados", filas)
                .con("incluye_retirados", criterios.incluirRetirados());
        if (criterios.busqueda() != null)       alcance.con("busqueda", criterios.busqueda());
        if (criterios.cargo() != null)          alcance.con("cargo_id", criterios.cargo().valor());
        if (criterios.area() != null)           alcance.con("area", criterios.area());
        if (criterios.turno() != null)          alcance.con("turno_id", criterios.turno().valor());
        if (criterios.tipoDeContrato() != null) alcance.con("tipo_contrato", criterios.tipoDeContrato());

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.PERFIL_SOCIODEMOGRAFICO_DESCARGADO,
                ResultadoDeLaAccion.EXITOSO,
                "empleado",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                alcance.json(),
                "Descarga del perfil sociodemográfico de " + filas
                        + (filas == 1 ? " empleado" : " empleados") + " (CU-019, RF-EMP-09)",
                OrigenDelCambio.ADMINISTRADOR,
                null));
    }

    /** Texto legible del alcance, para el nombre del archivo y la confirmación. */
    private static String descripcionDelAlcance(ConsultaDeEmpleados.Criterios criterios) {
        return criterios.incluirRetirados()
                ? "todos los empleados, incluidos los retirados"
                : "los empleados activos";
    }

    public record Resultado(List<PerfilSociodemografico.Fila> filas,
                            String alcance,
                            int cuantos) {}
}
