package com.corebancario.cuentas.domain.exception;

import java.util.UUID;

/**
 * Cliente no encontrado en la replica local.
 * Lo ideal seria implementar una consulta síncrona al ms-clientes como ultimo recurso, pero para este ejemplo se asumirá que la replica local es suficiente.
 */
public class ClienteNoEncontradoException extends RecursoNoEncontradoException {

    public ClienteNoEncontradoException(UUID clienteId) {
        super("Cliente no encontrado: " + clienteId);
    }
}
