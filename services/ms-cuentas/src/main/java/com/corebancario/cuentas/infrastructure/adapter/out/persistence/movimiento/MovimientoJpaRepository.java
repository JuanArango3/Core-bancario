package com.corebancario.cuentas.infrastructure.adapter.out.persistence.movimiento;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

interface MovimientoJpaRepository extends JpaRepository<MovimientoEntity, UUID> {

    @Query("""
            select m from MovimientoEntity m
            where m.cuenta.clienteId = :clienteId and m.fecha >= :desde and m.fecha < :hasta
            order by m.fecha desc
            """)
    List<MovimientoEntity> buscarPorClienteEntre(UUID clienteId, Instant desde, Instant hasta);
}
