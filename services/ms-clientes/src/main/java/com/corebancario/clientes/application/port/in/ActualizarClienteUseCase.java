package com.corebancario.clientes.application.port.in;

import com.corebancario.clientes.domain.model.Cliente;

public interface ActualizarClienteUseCase {
    Cliente actualizar(ActualizarClienteCommand command);
}
