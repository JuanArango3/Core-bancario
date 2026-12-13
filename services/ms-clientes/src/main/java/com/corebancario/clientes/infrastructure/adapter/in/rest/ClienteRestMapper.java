package com.corebancario.clientes.infrastructure.adapter.in.rest;

import com.corebancario.clientes.application.port.in.CrearClienteCommand;
import com.corebancario.clientes.domain.model.Cliente;

final class ClienteRestMapper {

    private ClienteRestMapper() {
    }

    static CrearClienteCommand toCommand(CrearClienteRequest request) {
        return new CrearClienteCommand(request.identificacion(), request.nombre(), request.genero(),
                request.fechaNacimiento(), request.direccion(), request.telefono());
    }

    static ClienteResponse toResponse(Cliente cliente) {
        return new ClienteResponse(cliente.getClienteId(), cliente.getIdentificacion(), cliente.getNombre(),
                cliente.getGenero(), cliente.getFechaNacimiento(), cliente.getDireccion(), cliente.getTelefono(),
                cliente.getEstado());
    }
}
