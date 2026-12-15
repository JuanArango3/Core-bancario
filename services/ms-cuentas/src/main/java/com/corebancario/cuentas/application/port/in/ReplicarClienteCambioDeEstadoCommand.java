package com.corebancario.cuentas.application.port.in;

import com.corebancario.cuentas.domain.model.EstadoCliente;

import java.util.UUID;

public record ReplicarClienteCambioDeEstadoCommand(
        UUID eventoId,
        UUID clienteId,
        EstadoCliente estadoAnterior,
        EstadoCliente estadoNuevo
) {
}
