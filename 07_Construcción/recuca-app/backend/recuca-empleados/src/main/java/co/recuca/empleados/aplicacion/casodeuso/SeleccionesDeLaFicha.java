package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.puerto.CargoRepositorio;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.dominio.Cargo;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.CodigoDeCatalogo;
import co.recuca.empleados.dominio.DatosLaborales;
import co.recuca.empleados.dominio.ElementoDeCatalogo;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.PerfilSocial;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Comprueba que cada campo de selección de la ficha apunte a un valor <b>de su
 * catálogo</b> y seleccionable (CU-007 paso 4, CU-132 FE-03).
 *
 * <h2>Por qué esto tiene que existir</h2>
 *
 * <p>Es una de las dos reglas de M02 que la base <b>no</b> hace cumplir, y es la
 * más silenciosa de las dos. {@code empleado.turno_elemento_id} referencia
 * {@code elemento_catalogo(id)} sin decir de qué catálogo, porque una clave
 * foránea no puede condicionarse a una columna de la tabla referida. El motor
 * aceptaría un valor del catálogo ETNIA en la columna del turno: la ficha
 * quedaría con un turno llamado «Afrodescendiente», el filtro por turno de CU-016
 * devolvería resultados absurdos y el perfil sociodemográfico de CU-019 contaría
 * mal. Nada fallaría; solo saldrían números equivocados.</p>
 *
 * <p>La segunda regla que la base no cubre —CU-011 FE-01, solicitudes duplicadas
 * sobre los mismos campos— llega con el ciclo de solicitudes, y el documento de
 * arranque §3.2-bis la deja escrita para que nadie dé por hecho que está
 * cubierta.</p>
 *
 * <h2>Por qué se rechaza un valor desactivado</h2>
 *
 * <p>RN-19 conserva el valor en las fichas que ya lo tenían, pero lo retira de
 * las opciones de selección (CU-132 FA-01). Admitirlo en un registro nuevo
 * revertiría la desactivación de hecho: el administrador lo habría retirado de la
 * lista y seguiría entrando por la API. Una ficha que ya lo tenía y se edita sin
 * tocar ese campo <b>no</b> se ve afectada, porque solo se valida lo que llega en
 * la petición y coincide con lo que ya estaba.</p>
 */
final class SeleccionesDeLaFicha {

    /** Catálogo esperado en cada campo de selección, con el código del Anexo D. */
    private static final Map<String, String> CATALOGO_ESPERADO = Map.of(
            "turno_elemento_id", "TURNO",
            "genero_elemento_id", "GENERO",
            "etnia_elemento_id", "ETNIA",
            "discapacidad_elemento_id", "DISCAPACIDAD",
            "estado_civil_elemento_id", "ESTADO_CIVIL",
            "tipo_vivienda_elemento_id", "TIPO_VIVIENDA",
            "medio_transporte_elemento_id", "MEDIO_TRANSPORTE",
            "nivel_escolaridad_elemento_id", "NIVEL_ESCOLARIDAD",
            "nivel_sisben_elemento_id", "NIVEL_SISBEN");

    private final CargoRepositorio cargos;
    private final CatalogoParametricoRepositorio catalogos;

    SeleccionesDeLaFicha(CargoRepositorio cargos, CatalogoParametricoRepositorio catalogos) {
        this.cargos = cargos;
        this.catalogos = catalogos;
    }

    /**
     * Valida el cargo y los nueve valores de catálogo de una ficha.
     *
     * @param exigirSeleccionables si los valores deben estar activos. Cierto al
     *        registrar y al cambiarlos; los valores que la ficha ya tenía y no se
     *        tocan no llegan a este método.
     */
    void exigirCoherencia(DatosLaborales laborales, PerfilSocial social,
                          boolean exigirSeleccionables) {
        exigirCargo(laborales.cargo(), exigirSeleccionables);

        Map<String, ElementoId> porCampo = new LinkedHashMap<>();
        porCampo.put("turno_elemento_id", laborales.turno());
        porCampo.put("genero_elemento_id", social.genero());
        porCampo.put("etnia_elemento_id", social.etnia());
        porCampo.put("discapacidad_elemento_id", social.discapacidad());
        porCampo.put("estado_civil_elemento_id", social.estadoCivil());
        porCampo.put("tipo_vivienda_elemento_id", social.tipoVivienda());
        porCampo.put("medio_transporte_elemento_id", social.medioTransporte());
        porCampo.put("nivel_escolaridad_elemento_id", social.nivelEscolaridad());
        if (social.nivelSisben() != null) {          // el único opcional del Anexo D
            porCampo.put("nivel_sisben_elemento_id", social.nivelSisben());
        }

        List<ElementoId> ids = new ArrayList<>(porCampo.values());
        Map<Long, ElementoDeCatalogo> encontrados = new LinkedHashMap<>();
        for (ElementoDeCatalogo e : catalogos.porIds(ids)) {
            e.id().ifPresent(id -> encontrados.put(id.valor(), e));
        }

        for (Map.Entry<String, ElementoId> campo : porCampo.entrySet()) {
            ElementoDeCatalogo elemento = encontrados.get(campo.getValue().valor());
            if (elemento == null) {
                throw new ReglaDeNegocioViolada("VALOR_DE_CATALOGO_INEXISTENTE",
                        "El valor seleccionado para «" + campo.getKey() + "» no existe.");
            }
            String esperado = CATALOGO_ESPERADO.get(campo.getKey());
            if (!elemento.catalogo().equals(CodigoDeCatalogo.de(esperado))) {
                throw new ReglaDeNegocioViolada("VALOR_DE_OTRO_CATALOGO",
                        "El valor seleccionado para «" + campo.getKey() + "» pertenece al catálogo "
                        + elemento.catalogo() + " y no a " + esperado + ".");
            }
            if (exigirSeleccionables && !elemento.esSeleccionable()) {
                throw new ReglaDeNegocioViolada("VALOR_DE_CATALOGO_DESACTIVADO",
                        "El valor «" + elemento.nombre() + "» está desactivado y ya no puede "
                        + "asignarse (CU-132 FA-01, RN-19).");
            }
        }
    }

    private void exigirCargo(CargoId cargoId, boolean exigirSeleccionable) {
        Optional<Cargo> cargo = cargos.porId(cargoId);
        if (cargo.isEmpty()) {
            // CU-007 FE-04 en su forma más literal: no hay cargo asignable.
            throw new ReglaDeNegocioViolada("CARGO_INEXISTENTE",
                    "El cargo seleccionado no existe; hay que crearlo primero (CU-007 FE-04, CU-131).");
        }
        if (exigirSeleccionable && !cargo.get().esSeleccionable()) {
            throw new ReglaDeNegocioViolada("CARGO_DESACTIVADO",
                    "El cargo «" + cargo.get().nombre() + "» está desactivado y ya no puede "
                    + "asignarse (CU-131 FA-01, RN-19).");
        }
    }
}
