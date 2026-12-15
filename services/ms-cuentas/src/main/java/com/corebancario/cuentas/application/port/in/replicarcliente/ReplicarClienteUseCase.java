package com.corebancario.cuentas.application.port.in.replicarcliente;

/**
 * Mantiene la copia local de los clientes ({@code ClienteReferencia}) a partir de los eventos de ms-clientes.
 * <p>
 * Los eventos llegan <b>al menos una vez</b>: cada operación es idempotente por {@code eventoId}.
 */
public interface ReplicarClienteUseCase {

    void clienteCreado(ReplicarClienteCreadoCommand command);
    void clienteCambioDeNombre(ReplicarClienteCambioDeNombreCommand command);
    void clienteCambioDeEstado(ReplicarClienteCambioDeEstadoCommand command);
    void clienteEliminado(ReplicarClienteEliminadoCommand command);
}
