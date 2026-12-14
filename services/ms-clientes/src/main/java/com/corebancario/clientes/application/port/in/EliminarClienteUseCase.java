package com.corebancario.clientes.application.port.in;

import java.util.UUID;

public interface EliminarClienteUseCase {
    void eliminarCliente(UUID clienteId);
}
