package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cliente;

import com.corebancario.cuentas.domain.model.ClienteReferencia;

final class ClienteReferenciaPersistenceMapper {

    private ClienteReferenciaPersistenceMapper() {
    }

    static ClienteReferencia toDomain(ClienteReferenciaEntity entity) {
        return ClienteReferencia.reconstruir(entity.getClienteId(), entity.getNombre(), entity.getEstado());
    }

    static ClienteReferenciaEntity toEntity(ClienteReferencia cliente, ClienteReferenciaEntity target) {
        target.setClienteId(cliente.getClienteId());
        target.setNombre(cliente.getNombre());
        target.setEstado(cliente.getEstado());
        return target;
    }
}
