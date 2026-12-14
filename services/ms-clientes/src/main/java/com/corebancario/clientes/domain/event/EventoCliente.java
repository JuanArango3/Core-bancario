package com.corebancario.clientes.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Algo que ya le ocurrió a un cliente y que interesa a otros servicios.
 */
public sealed interface EventoCliente permits ClienteCambioDeEstado, ClienteCambioDeNombre, ClienteCreado,
        ClienteEliminado {

    UUID eventoId();

    Instant ocurridoEn();

    UUID clienteId();
}
