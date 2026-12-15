package com.corebancario.cuentas.application.port.in.replicarcliente;

import com.corebancario.cuentas.domain.model.EstadoCliente;

import java.util.UUID;

public record ReplicarClienteCreadoCommand(
        UUID eventoId,
        UUID clienteId,
        String nombre,
        EstadoCliente estado
) {
}
