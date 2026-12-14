package com.corebancario.clientes.domain.event;

import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.EstadoCliente;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

public record ClienteCambioDeEstado(UUID eventoId, Instant ocurridoEn, UUID clienteId, EstadoCliente anterior, EstadoCliente nuevo) implements EventoCliente {

    public static ClienteCambioDeEstado de(Cliente anterior, Cliente nuevo, Clock reloj) {
        return new ClienteCambioDeEstado(UUID.randomUUID(), Instant.now(reloj),
                anterior.getClienteId(), anterior.getEstado(), nuevo.getEstado());
    }
}
