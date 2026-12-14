package com.corebancario.clientes.application.port.in;

import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.EstadoCliente;

import java.util.UUID;

public interface CambiarEstadoClienteUseCase {
    Cliente cambiarEstadoCliente(UUID clienteId, EstadoCliente nuevoEstado);
}
