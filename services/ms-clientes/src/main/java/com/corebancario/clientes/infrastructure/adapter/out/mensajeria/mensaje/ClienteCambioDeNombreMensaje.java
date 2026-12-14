package com.corebancario.clientes.infrastructure.adapter.out.mensajeria.mensaje;

import java.time.Instant;
import java.util.UUID;

public record ClienteCambioDeNombreMensaje(
        UUID eventoId,
        Instant ocurridoEn,
        UUID clienteId,
        String nombreAnterior,
        String nombreNuevo
) {
}
