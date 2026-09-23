package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.novedades.aplicacion.puerto.SoporteDeNovedadRepositorio;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.SoporteDeNovedad;
import co.recuca.novedades.dominio.SoporteDeNovedadId;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Persistencia de {@link SoporteDeNovedad} (CU-043). */
@Repository
@Transactional
public class SoporteDeNovedadAdaptador implements SoporteDeNovedadRepositorio {

    private final SoporteDeNovedadJpa jpa;

    public SoporteDeNovedadAdaptador(SoporteDeNovedadJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public SoporteDeNovedad guardar(SoporteDeNovedad soporte) {
        // La versión anterior deja de ser vigente antes de insertar la nueva:
        // uq_soporte_novedad_vigente admite a lo sumo una a la vez (RN-19).
        jpa.desmarcarVigente(soporte.novedadId().valor());

        SoporteDeNovedadEntidad e = new SoporteDeNovedadEntidad();
        e.setNovedadAusentismoId(soporte.novedadId().valor());
        e.setNumero((short) soporte.numero());
        ArchivoAlmacenado archivo = soporte.archivo();
        e.setArchivoRuta(archivo.ruta());
        e.setArchivoNombreOriginal(archivo.nombreOriginal());
        e.setArchivoFormato(archivo.formato());
        e.setArchivoTamanoBytes(archivo.tamanoBytes());
        e.setArchivoHash(archivo.hash());
        e.setFechaCarga(soporte.fechaCarga());
        e.setCargadoPor(soporte.cargadoPor().map(CuentaAccesoId::valor).orElse(null));
        e.setVigente(true);

        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SoporteDeNovedad> vigenteDe(NovedadId novedadId) {
        return jpa.findByNovedadAusentismoIdAndVigenteTrue(novedadId.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SoporteDeNovedad> historialDe(NovedadId novedadId) {
        return jpa.findByNovedadAusentismoIdOrderByNumeroDesc(novedadId.valor()).stream().map(this::aDominio).toList();
    }

    private SoporteDeNovedad aDominio(SoporteDeNovedadEntidad e) {
        ArchivoAlmacenado archivo = new ArchivoAlmacenado(e.getArchivoRuta(), e.getArchivoNombreOriginal(),
                e.getArchivoFormato(), e.getArchivoTamanoBytes(), e.getArchivoHash());
        return SoporteDeNovedad.rehidratar(
                SoporteDeNovedadId.de(e.getId()),
                NovedadId.de(e.getNovedadAusentismoId()),
                e.getNumero(),
                archivo,
                e.getFechaCarga(),
                e.getCargadoPor() == null ? null : CuentaAccesoId.de(e.getCargadoPor()),
                e.isVigente());
    }
}
