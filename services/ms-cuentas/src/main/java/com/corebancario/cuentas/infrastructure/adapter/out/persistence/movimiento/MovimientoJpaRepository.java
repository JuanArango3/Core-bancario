package com.corebancario.cuentas.infrastructure.adapter.out.persistence.movimiento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface MovimientoJpaRepository extends JpaRepository<MovimientoEntity, UUID> {
}
