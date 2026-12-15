package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cliente;

import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class ClienteReferenciaPersistenceAdapter implements ClienteReferenciaRepositoryPort {

    private final ClienteReferenciaJpaRepository repository;

    @Override
    public ClienteReferencia guardar(ClienteReferencia cliente) {
        // Si ya existe se actualiza la entidad gestionada (conserva @Version); si no, se crea una nueva.
        ClienteReferenciaEntity entity = repository.findById(cliente.getClienteId())
                .orElseGet(ClienteReferenciaEntity::new);
        ClienteReferenciaEntity guardada = repository.save(ClienteReferenciaPersistenceMapper.toEntity(cliente, entity));
        return ClienteReferenciaPersistenceMapper.toDomain(guardada);
    }

    @Override
    public Optional<ClienteReferencia> buscarPorClienteId(UUID clienteId) {
        return repository.findById(clienteId).map(ClienteReferenciaPersistenceMapper::toDomain);
    }
}
