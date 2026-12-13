package com.corebancario.clientes.domain.exception;

import java.util.UUID;

public class ClienteNoEncontradoException extends RecursoNoEncontradoException {

    public ClienteNoEncontradoException(UUID clienteId) {
        super("No existe un cliente con clienteId " + clienteId);
    }
}
