package com.corebancario.clientes.infrastructure.adapter.out.mensajeria.mensaje;

import java.time.Instant;
import java.util.UUID;

public record ClienteCreadoMensaje(
        UUID eventoId,
        Instant ocurridoEn,
        UUID clienteId,
        String nombre,
        String estado) {
}
