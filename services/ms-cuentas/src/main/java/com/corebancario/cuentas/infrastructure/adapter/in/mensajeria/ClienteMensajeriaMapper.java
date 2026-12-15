package com.corebancario.cuentas.infrastructure.adapter.in.mensajeria;

import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCambioDeEstadoCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCambioDeNombreCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCreadoCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteEliminadoCommand;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteCambioDeEstadoMensaje;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteCambioDeNombreMensaje;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteCreadoMensaje;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteEliminadoMensaje;

final class ClienteMensajeriaMapper {

    private ClienteMensajeriaMapper() {
    }

    static ReplicarClienteCreadoCommand toCommand(ClienteCreadoMensaje mensaje) {
        return new ReplicarClienteCreadoCommand(mensaje.eventoId(), mensaje.clienteId(), mensaje.nombre(),
                EstadoCliente.valueOf(mensaje.estado()));
    }

    static ReplicarClienteCambioDeNombreCommand toCommand(ClienteCambioDeNombreMensaje mensaje) {
        return new ReplicarClienteCambioDeNombreCommand(mensaje.eventoId(), mensaje.clienteId(),
                mensaje.nombreAnterior(), mensaje.nombreNuevo());
    }

    static ReplicarClienteCambioDeEstadoCommand toCommand(ClienteCambioDeEstadoMensaje mensaje) {
        return new ReplicarClienteCambioDeEstadoCommand(mensaje.eventoId(), mensaje.clienteId(),
                EstadoCliente.valueOf(mensaje.estadoAnterior()), EstadoCliente.valueOf(mensaje.estadoNuevo()));
    }

    static ReplicarClienteEliminadoCommand toCommand(ClienteEliminadoMensaje mensaje) {
        return new ReplicarClienteEliminadoCommand(mensaje.eventoId(), mensaje.clienteId());
    }
}
