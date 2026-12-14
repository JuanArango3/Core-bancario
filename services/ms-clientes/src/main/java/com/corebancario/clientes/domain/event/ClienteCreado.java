package com.corebancario.clientes.domain.event;

import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.EstadoCliente;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

public record ClienteCreado(UUID eventoId, Instant ocurridoEn, UUID clienteId, String nombre, EstadoCliente estado)
        implements EventoCliente {

    public static ClienteCreado de(Cliente cliente, Clock reloj) {
        return new ClienteCreado(UUID.randomUUID(), Instant.now(reloj), cliente.getClienteId(), cliente.getNombre(),
                cliente.getEstado());
    }
}
