package com.corebancario.clientes.application.port.out;

import com.corebancario.clientes.domain.model.Cliente;

import java.util.Optional;
import java.util.UUID;

public interface ClienteRepositoryPort {

    Cliente guardar(Cliente cliente);

    Optional<Cliente> buscarPorClienteId(UUID clienteId);

    boolean existePorIdentificacion(String identificacion);
}
