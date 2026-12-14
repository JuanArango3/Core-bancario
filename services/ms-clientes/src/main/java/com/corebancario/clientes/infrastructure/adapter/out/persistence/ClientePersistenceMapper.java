package com.corebancario.clientes.infrastructure.adapter.out.persistence;

import com.corebancario.clientes.domain.model.Cliente;

final class ClientePersistenceMapper {

    private ClientePersistenceMapper() {
    }

    static Cliente toDomain(ClienteEntity entity) {
        return Cliente.reconstruir(entity.getClienteId(), entity.getIdentificacion(), entity.getNombre(), entity.getGenero(),
                entity.getFechaNacimiento(), entity.getDireccion(), entity.getTelefono(), entity.getContrasena(), entity.getEstado(),
                entity.getEliminadoEn());
    }

    static ClienteEntity toEntity(Cliente cliente, ClienteEntity target) {
        target.setClienteId(cliente.getClienteId());
        target.setIdentificacion(cliente.getIdentificacion());
        target.setNombre(cliente.getNombre());
        target.setGenero(cliente.getGenero());
        target.setFechaNacimiento(cliente.getFechaNacimiento());
        target.setDireccion(cliente.getDireccion());
        target.setTelefono(cliente.getTelefono());
        target.setContrasena(cliente.getContrasena());
        target.setEstado(cliente.getEstado());
        target.setEliminadoEn(cliente.getEliminadoEn());
        return target;
    }
}
