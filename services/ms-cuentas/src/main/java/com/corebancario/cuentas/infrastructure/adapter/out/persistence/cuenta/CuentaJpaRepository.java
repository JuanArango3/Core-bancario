package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import org.springframework.data.jpa.repository.JpaRepository;

interface CuentaJpaRepository extends JpaRepository<CuentaEntity, String> {
}
