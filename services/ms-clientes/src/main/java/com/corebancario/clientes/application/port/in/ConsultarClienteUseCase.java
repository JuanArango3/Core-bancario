package com.corebancario.clientes.application.port.in;

import com.corebancario.clientes.domain.model.Cliente;

import java.util.UUID;

public interface ConsultarClienteUseCase {

    Cliente consultarPorClienteId(UUID clienteId);
}
