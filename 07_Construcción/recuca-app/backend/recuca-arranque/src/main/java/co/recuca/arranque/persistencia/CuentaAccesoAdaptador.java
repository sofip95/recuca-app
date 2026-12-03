package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.dominio.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Traduce entre el agregado y la fila. Es el único sitio donde ocurre esa traducción. */
@Repository
@Transactional
public class CuentaAccesoAdaptador implements CuentaAccesoRepositorio {

    private final CuentaAccesoJpa jpa;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public CuentaAccesoAdaptador(CuentaAccesoJpa jpa, org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.jpa = jpa;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CuentaAcceso> porIdentificador(IdentificadorAcceso identificador) {
        return jpa.findByIdentificadorAcceso(identificador.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CuentaAcceso> porId(CuentaAccesoId id) {
        return jpa.findById(id.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CuentaAcceso> porEmpleado(EmpleadoId empleadoId) {
        return jpa.findByEmpleadoId(empleadoId.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeAdministradorPrincipal() {
        return jpa.existeAdministradorPrincipal();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CuentaAcceso> administradorPrincipal() {
        return jpa.findByRolAndTipoCuenta(Rol.ADMINISTRADOR.name(), TipoCuenta.PRINCIPAL.name()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeCuentaDeRespaldo() {
        return jpa.existeCuentaDeRespaldo();
    }

    @Override
    @Transactional(readOnly = true)
    public long contarPorRol(Rol rol) {
        return jpa.contarPorRol(rol.name());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResumenDeRespaldo> resumenDeLaCuentaDeRespaldo() {
        return jpa.findByTipoCuenta(TipoCuenta.RESPALDO.name())
                .map(e -> new ResumenDeRespaldo(e.getIdentificadorAcceso(), ultimoUsoDeRespaldo(e.getId())));
    }

    /**
     * Último uso de la cuenta de respaldo, leído de la bitácora y no de una
     * columna. La bitácora ya lo registra por RF-USR-14 y añadir una columna
     * «último uso» crearía una segunda copia del mismo hecho, que es lo que RN-21
     * prohíbe en la ficha del empleado y lo que aquí desaconseja el sentido común.
     */
    private java.time.Instant ultimoUsoDeRespaldo(Long cuentaId) {
        // max() sobre cero filas devuelve NULL, no cero filas: por eso el
        // resultado se recoge como Timestamp anulable y no con findFirst(),
        // que estalla al encontrarse un elemento nulo en el flujo.
        java.sql.Timestamp t = jdbc.queryForObject(
                "SELECT max(ocurrido_en) FROM compartido.registro_auditoria "
              + "WHERE cuenta_acceso_id = ? AND accion = 'ACCESO_CON_CUENTA_DE_RESPALDO'",
                java.sql.Timestamp.class, cuentaId);
        return t == null ? null : t.toInstant();
    }

    @Override
    public CuentaAcceso guardar(CuentaAcceso cuenta) {
        CuentaAccesoEntidad entidad = cuenta.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(CuentaAccesoEntidad::new);
        volcar(cuenta, entidad);
        return aDominio(jpa.saveAndFlush(entidad));
    }

    private void volcar(CuentaAcceso cuenta, CuentaAccesoEntidad e) {
        e.setEmpleadoId(cuenta.empleadoId().map(EmpleadoId::valor).orElse(null));
        e.setIdentificadorAcceso(cuenta.identificador().valor());
        e.setContrasenaHash(cuenta.contrasenaHash().valor());
        e.setRol(cuenta.rol().name());
        e.setTipoCuenta(cuenta.tipoCuenta().name());
        e.setEstado(cuenta.estado().name());
        e.setCambioObligatorioPendiente(cuenta.cambioObligatorioPendiente());
        e.setCredencialInicialEmitidaEn(cuenta.credencialInicial().map(CredencialInicial::emitidaEn).orElse(null));
        e.setCredencialInicialCaducaEl(cuenta.credencialInicial().map(CredencialInicial::caducaEl).orElse(null));
        e.setIntentosFallidos((short) cuenta.bloqueo().intentosFallidos());
        e.setBloqueadaHasta(cuenta.bloqueo().bloqueadaHasta());
        e.setPrimerIngresoEn(cuenta.primerIngresoEn().orElse(null));
    }

    private CuentaAcceso aDominio(CuentaAccesoEntidad e) {
        CredencialInicial credencial = e.getCredencialInicialEmitidaEn() == null
                ? null
                : new CredencialInicial(e.getCredencialInicialEmitidaEn(), e.getCredencialInicialCaducaEl());

        return CuentaAcceso.rehidratar(
                CuentaAccesoId.de(e.getId()),
                e.getEmpleadoId() == null ? null : EmpleadoId.de(e.getEmpleadoId()),
                IdentificadorAcceso.de(e.getIdentificadorAcceso()),
                new ContrasenaHash(e.getContrasenaHash()),
                Rol.valueOf(e.getRol()),
                TipoCuenta.valueOf(e.getTipoCuenta()),
                EstadoCuenta.valueOf(e.getEstado()),
                e.isCambioObligatorioPendiente(),
                credencial,
                new Bloqueo(e.getIntentosFallidos(), e.getBloqueadaHasta()),
                e.getPrimerIngresoEn());
    }
}
