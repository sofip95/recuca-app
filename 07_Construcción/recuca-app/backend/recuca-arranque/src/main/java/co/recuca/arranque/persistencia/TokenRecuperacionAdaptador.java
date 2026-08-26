package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.seguridad.aplicacion.puerto.TokenRecuperacionRepositorio;
import co.recuca.seguridad.dominio.TokenRecuperacion;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@Transactional
public class TokenRecuperacionAdaptador implements TokenRecuperacionRepositorio {

    private final TokenRecuperacionJpa jpa;

    public TokenRecuperacionAdaptador(TokenRecuperacionJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TokenRecuperacion> porHuella(String tokenHash) {
        return jpa.findByTokenHash(tokenHash).map(this::aDominio);
    }

    @Override
    public TokenRecuperacion guardar(TokenRecuperacion token) {
        TokenRecuperacionEntidad e = token.id().flatMap(jpa::findById).orElseGet(TokenRecuperacionEntidad::new);
        e.setCuentaAccesoId(token.cuentaAccesoId().valor());
        e.setTokenHash(token.tokenHash());
        e.setEmitidoEn(token.emitidoEn());
        e.setExpiraEn(token.expiraEn());
        e.setUsado(token.usado());
        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    public int invalidarLosDeLaCuenta(CuentaAccesoId cuentaAccesoId) {
        return jpa.invalidarLosDeLaCuenta(cuentaAccesoId.valor());
    }

    private TokenRecuperacion aDominio(TokenRecuperacionEntidad e) {
        return TokenRecuperacion.rehidratar(e.getId(), CuentaAccesoId.de(e.getCuentaAccesoId()),
                e.getTokenHash(), e.getEmitidoEn(), e.getExpiraEn(), e.isUsado());
    }
}
