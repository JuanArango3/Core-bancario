package com.corebancario.clientes.domain.event;

import com.corebancario.clientes.domain.model.Cliente;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

public record ClienteCambioDeNombre(UUID eventoId, Instant ocurridoEn, UUID clienteId, String anteriorNombre, String nuevoNombre) implements EventoCliente {
    public static ClienteCambioDeNombre de(Cliente anterior, Cliente nuevo, Clock reloj) {
        return new ClienteCambioDeNombre(UUID.randomUUID(), Instant.now(reloj), anterior.getClienteId(), anterior.getNombre(), nuevo.getNombre());
    }
}
