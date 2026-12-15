package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface CuentaJpaRepository extends JpaRepository<CuentaEntity, String> {

    /**
     * Bloquea la fila hasta que termine la transacción en curso.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CuentaEntity c where c.numeroCuenta = :numeroCuenta")
    Optional<CuentaEntity> buscarParaActualizar(String numeroCuenta);

    @Query("select c from CuentaEntity c where c.clienteId = :clienteId")
    List<CuentaEntity> findByClienteId(UUID clienteId);
}
