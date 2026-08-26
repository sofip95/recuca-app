package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;

/**
 * Grupo SOCIAL del Anexo D: el perfil sociodemográfico que RF-EMP-09 exige poder
 * agregar y que CU-019 descarga como insumo del PVL y de la matriz de riesgos.
 *
 * <h2>Por qué ocho de estos campos son selección y no texto</h2>
 *
 * <p>Con texto libre, «Afro», «afrodescendiente» y «Negro» serían tres etnias
 * distintas y ningún gráfico podría construirse, sin que nadie lo advirtiera
 * (RF-EMP-15, DEC-027). Aquí solo viaja el identificador del valor elegido; que
 * ese valor pertenezca al catálogo correcto lo comprueba el caso de uso, porque
 * la clave foránea de la base apunta a {@code elemento_catalogo} en general y no
 * al catálogo concreto.</p>
 *
 * <h2>Dato sensible</h2>
 *
 * <p>Etnia y discapacidad son categorías especiales del artículo 5 de la Ley 1581
 * de 2012. No cambian nada en este registro —son identificadores como los
 * demás—, pero sí en lo que se hace con ellos: acceso por rol y descarga
 * auditada (CU-019).</p>
 *
 * <p>El nivel Sisbén es el único opcional de los nueve: el Anexo D lo declara
 * así, porque no toda persona está clasificada.</p>
 */
public record PerfilSocial(ElementoId genero,
                           ElementoId etnia,
                           ElementoId discapacidad,
                           ElementoId estadoCivil,
                           ElementoId tipoVivienda,
                           ElementoId medioTransporte,
                           ElementoId nivelEscolaridad,
                           ElementoId nivelSisben,
                           String ciudadResidencia,
                           String profesion,
                           int personasACargo,
                           BigDecimal ingresosAdicionales,
                           boolean esCabezaDeFamilia) {

    public PerfilSocial {
        exigirSeleccion(genero, "género");
        exigirSeleccion(etnia, "etnia");
        exigirSeleccion(discapacidad, "discapacidad");
        exigirSeleccion(estadoCivil, "estado civil");
        exigirSeleccion(tipoVivienda, "tipo de vivienda");
        exigirSeleccion(medioTransporte, "medio de transporte habitual");
        exigirSeleccion(nivelEscolaridad, "nivel de escolaridad");
        // nivelSisben queda opcional: el Anexo D lo declara así.
        ciudadResidencia = Textos.obligatorio(ciudadResidencia, "ciudad de residencia", 120);
        profesion = Textos.opcional(profesion, "profesión", 160);
        personasACargo = Textos.noNegativo(personasACargo, "número de personas a cargo");
        ingresosAdicionales = Textos.importeOpcional(ingresosAdicionales, "ingresos adicionales");
    }

    private static void exigirSeleccion(ElementoId valor, String campo) {
        if (valor == null) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "Hay que seleccionar un valor para «" + campo + "» (CU-007 FE-02, RF-EMP-15).");
        }
    }
}
