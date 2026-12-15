package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

interface CuentaJpaRepository extends JpaRepository<CuentaEntity, String> {

    /**
     * Bloquea la fila hasta que termine la transacción en curso.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CuentaEntity c where c.numeroCuenta = :numeroCuenta")
    Optional<CuentaEntity> buscarParaActualizar(String numeroCuenta);
}
