package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.SesionId;
import co.recuca.seguridad.aplicacion.puerto.SesionRepositorio;
import co.recuca.seguridad.dominio.Sesion;
import co.recuca.seguridad.dominio.TipoSesion;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
@Transactional
public class SesionAdaptador implements SesionRepositorio {

    private final SesionJpa jpa;

    public SesionAdaptador(SesionJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Sesion> porHuellaDeToken(String tokenHash) {
        return jpa.findByTokenHash(tokenHash).map(this::aDominio);
    }

    @Override
    public Sesion guardar(Sesion sesion) {
        SesionEntidad e = sesion.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(SesionEntidad::new);
        e.setCuentaAccesoId(sesion.cuentaAccesoId().valor());
        e.setTokenHash(sesion.tokenHash());
        e.setTipo(sesion.tipo().name());
        e.setIniciadaEn(sesion.iniciadaEn());
        e.setUltimaActividadEn(sesion.ultimaActividadEn());
        e.setExpiraEn(sesion.expiraEn());
        e.setDireccionOrigen(sesion.direccionOrigen());
        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    public void eliminarPorHuellaDeToken(String tokenHash) {
        jpa.borrarPorTokenHash(tokenHash);
    }

    @Override
    public int eliminarTodasDeLaCuenta(CuentaAccesoId cuentaAccesoId) {
        return jpa.borrarTodasDeLaCuenta(cuentaAccesoId.valor());
    }

    @Override
    public boolean elevarAPlena(String tokenHash) {
        return jpa.findByTokenHash(tokenHash)
                .map(e -> { e.setTipo(TipoSesion.PLENA.name()); jpa.saveAndFlush(e); return true; })
                .orElse(false);
    }

    @Override
    public int eliminarExpiradas(Instant corte) {
        return jpa.borrarExpiradas(corte);
    }

    private Sesion aDominio(SesionEntidad e) {
        return Sesion.rehidratar(
                SesionId.de(e.getId()),
                CuentaAccesoId.de(e.getCuentaAccesoId()),
                e.getTokenHash(),
                TipoSesion.valueOf(e.getTipo()),
                e.getIniciadaEn(),
                e.getUltimaActividadEn(),
                e.getExpiraEn(),
                e.getDireccionOrigen());
    }
}
