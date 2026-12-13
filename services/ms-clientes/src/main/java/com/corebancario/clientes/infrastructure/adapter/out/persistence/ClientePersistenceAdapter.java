package com.corebancario.clientes.infrastructure.adapter.out.persistence;

import com.corebancario.clientes.application.port.out.ClienteRepositoryPort;
import com.corebancario.clientes.domain.model.Cliente;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class ClientePersistenceAdapter implements ClienteRepositoryPort {

    private final ClienteJpaRepository repository;

    @Override
    public Cliente guardar(Cliente cliente) {
        // Si ya existe se actualiza la entidad gestionada (conserva @Version); si no, se crea una nueva.
        ClienteEntity entity = repository.findByClienteId(cliente.getClienteId()).orElseGet(ClienteEntity::new);
        ClienteEntity guardada = repository.save(ClientePersistenceMapper.toEntity(cliente, entity));
        return ClientePersistenceMapper.toDomain(guardada);
    }

    @Override
    public Optional<Cliente> buscarPorClienteId(UUID clienteId) {
        return repository.findByClienteId(clienteId).map(ClientePersistenceMapper::toDomain);
    }

    @Override
    public boolean existePorIdentificacion(String identificacion) {
        return repository.existsById(identificacion);
    }
}
