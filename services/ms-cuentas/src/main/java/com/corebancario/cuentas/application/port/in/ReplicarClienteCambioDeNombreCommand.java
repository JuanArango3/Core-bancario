package com.corebancario.cuentas.application.port.in;

import java.util.UUID;

public record ReplicarClienteCambioDeNombreCommand(
        UUID eventoId,
        UUID clienteId,
        String nombreAnterior,
        String nombreNuevo
) {
}
