package co.recuca.arranque.persistencia;

import co.recuca.documental.aplicacion.puerto.TipoDocumentoRepositorio;
import co.recuca.documental.dominio.EstadoDeCatalogo;
import co.recuca.documental.dominio.FormatoDeArchivo;
import co.recuca.documental.dominio.ObligatoriedadDeDocumento;
import co.recuca.documental.dominio.TipoDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
@Transactional
public class TipoDocumentoAdaptador implements TipoDocumentoRepositorio {

    private final TipoDocumentoJpa jpa;

    public TipoDocumentoAdaptador(TipoDocumentoJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public TipoDocumento guardar(TipoDocumento tipo) {
        TipoDocumentoEntidad e = tipo.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(TipoDocumentoEntidad::new);

        e.setNombre(tipo.nombre());
        e.setObligatoriedad(tipo.obligatoriedad().name());
        e.setEstado(tipo.estado().name());
        e.setFormatos(tipo.formatosAdmitidos().stream().map(Enum::name)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new)));
        e.setCargosQueExigen(new java.util.LinkedHashSet<>(tipo.cargosQueExigen()));

        // saveAndFlush, no save: sin el vaciado, uq_tipo_documento_nombre no
        // saldría aquí sino al cerrar la transacción, fuera del manejador que
        // sabe traducirla (CU-020 FE-01).
        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TipoDocumento> porId(TipoDocumentoId id) {
        return jpa.findById(id.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TipoDocumento> listar() {
        return jpa.todosOrdenados().stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TipoDocumento> activos() {
        return jpa.activosOrdenados().stream().map(this::aDominio).toList();
    }

    private TipoDocumento aDominio(TipoDocumentoEntidad e) {
        return TipoDocumento.rehidratar(
                TipoDocumentoId.de(e.getId()),
                e.getNombre(),
                ObligatoriedadDeDocumento.valueOf(e.getObligatoriedad()),
                e.getFormatos().stream().map(FormatoDeArchivo::valueOf).toList(),
                e.getCargosQueExigen(),
                EstadoDeCatalogo.valueOf(e.getEstado()));
    }
}
