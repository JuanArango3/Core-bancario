package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cliente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ClienteReferenciaJpaRepository extends JpaRepository<ClienteReferenciaEntity, UUID> {
}
