package com.corebancario.cuentas.infrastructure.adapter.out.persistence.movimiento;

import com.corebancario.cuentas.domain.model.Movimiento;

final class MovimientoPersistenceMapper {

    private MovimientoPersistenceMapper() {
    }

    static MovimientoEntity toEntity(Movimiento movimiento) {
        MovimientoEntity target = new MovimientoEntity();
        target.setId(movimiento.getId());
        target.setNumeroCuenta(movimiento.getNumeroCuenta());
        target.setFecha(movimiento.getFecha());
        target.setMovimiento(movimiento.getMovimiento());
        target.setSaldoInicial(movimiento.getSaldoInicial());
        target.setSaldoDisponible(movimiento.getSaldoDisponible());
        return target;
    }

    static Movimiento toDomain(MovimientoEntity entity) {
        return Movimiento.reconstruir(entity.getId(), entity.getNumeroCuenta(), entity.getFecha(),
                entity.getMovimiento(), entity.getSaldoInicial(), entity.getSaldoDisponible());
    }
}
