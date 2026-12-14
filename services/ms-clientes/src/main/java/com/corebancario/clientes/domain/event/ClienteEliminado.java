package com.corebancario.clientes.domain.event;

import com.corebancario.clientes.domain.model.Cliente;

import java.time.Instant;
import java.util.UUID;

public record ClienteEliminado(UUID eventoId, Instant ocurridoEn, UUID clienteId) implements EventoCliente {

    public static ClienteEliminado de(Cliente eliminado) {
        return new ClienteEliminado(UUID.randomUUID(), eliminado.getEliminadoEn(), eliminado.getClienteId());
    }
}
