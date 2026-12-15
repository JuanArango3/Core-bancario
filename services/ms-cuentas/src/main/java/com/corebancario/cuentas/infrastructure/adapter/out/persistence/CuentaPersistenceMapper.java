package com.corebancario.cuentas.infrastructure.adapter.out.persistence;

import com.corebancario.cuentas.domain.model.Cuenta;

final class CuentaPersistenceMapper {

    private CuentaPersistenceMapper() {
    }

    static Cuenta toDomain(CuentaEntity entity) {
        return Cuenta.reconstruir(entity.getNumeroCuenta(), entity.getTipo(), entity.getSaldo(), entity.getEstado(),
                entity.getClienteId());
    }

    static CuentaEntity toEntity(Cuenta cuenta, CuentaEntity target) {
        target.setNumeroCuenta(cuenta.getNumeroCuenta());
        target.setTipo(cuenta.getTipo());
        target.setSaldo(cuenta.getSaldo());
        target.setEstado(cuenta.getEstado());
        target.setClienteId(cuenta.getClienteId());
        return target;
    }
}
