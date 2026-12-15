package com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje;

import java.time.Instant;
import java.util.UUID;

public record ClienteCambioDeEstadoMensaje(
        UUID eventoId,
        Instant ocurridoEn,
        UUID clienteId,
        String estadoAnterior,
        String estadoNuevo
) {
}
