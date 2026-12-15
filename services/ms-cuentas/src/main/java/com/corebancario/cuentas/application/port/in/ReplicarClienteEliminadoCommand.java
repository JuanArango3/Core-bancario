package com.corebancario.cuentas.application.port.in;

import java.util.UUID;

public record ReplicarClienteEliminadoCommand(UUID eventoId, UUID clienteId) {
}
