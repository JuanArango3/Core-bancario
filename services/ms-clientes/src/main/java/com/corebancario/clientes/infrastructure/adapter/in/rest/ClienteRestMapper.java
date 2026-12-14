package com.corebancario.clientes.infrastructure.adapter.in.rest;

import com.corebancario.clientes.application.port.in.ActualizarDatosPersonalesCommand;
import com.corebancario.clientes.application.port.in.CrearClienteCommand;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.infrastructure.adapter.in.rest.request.ActualizarDatosPersonalesRequest;
import com.corebancario.clientes.infrastructure.adapter.in.rest.request.CrearClienteRequest;
import com.corebancario.clientes.infrastructure.adapter.in.rest.response.ClienteResponse;

import java.util.UUID;

final class ClienteRestMapper {

    private ClienteRestMapper() {
    }

    static CrearClienteCommand toCrearClienteCommand(CrearClienteRequest request) {
        return new CrearClienteCommand(request.identificacion(), request.nombre(), request.genero(),
                request.fechaNacimiento(), request.direccion(), request.telefono());
    }

    static ActualizarDatosPersonalesCommand toActualizarDatosPersonalesCommand(UUID clienteId, ActualizarDatosPersonalesRequest request) {
        return new ActualizarDatosPersonalesCommand(clienteId, request.nombre(), request.genero(),
                request.fechaNacimiento(), request.direccion(), request.telefono());
    }

    static ClienteResponse toResponse(Cliente cliente) {
        return new ClienteResponse(cliente.getClienteId(), cliente.getIdentificacion(), cliente.getNombre(),
                cliente.getGenero(), cliente.getFechaNacimiento(), cliente.getDireccion(), cliente.getTelefono(),
                cliente.getEstado());
    }
}
