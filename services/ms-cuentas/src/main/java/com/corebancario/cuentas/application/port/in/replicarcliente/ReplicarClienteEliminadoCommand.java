package com.corebancario.cuentas.application.port.in.replicarcliente;

import java.util.UUID;

public record ReplicarClienteEliminadoCommand(UUID eventoId, UUID clienteId) {
}
