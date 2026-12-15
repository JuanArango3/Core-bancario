package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.replicarcliente.*;
import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.application.port.out.EventoProcesadoRepositoryPort;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
public class ReplicaClienteService implements ReplicarClienteUseCase {

    private final ClienteReferenciaRepositoryPort clienteRepository;
    private final EventoProcesadoRepositoryPort eventosProcesados;

    @Override
    @Transactional
    public void clienteCreado(ReplicarClienteCreadoCommand command) {
        if (esEventoRepetido(command.eventoId())) {
            return;
        }
        if (clienteRepository.buscarPorClienteId(command.clienteId()).isPresent()) {
            log.debug("El cliente {} ya estaba en la réplica; se ignora su ClienteCreado", command.clienteId());
            return;
        }
        clienteRepository.guardar(ClienteReferencia.registrar(command.clienteId(), command.nombre(), command.estado()));
    }

    @Override
    @Transactional
    public void clienteCambioDeNombre(ReplicarClienteCambioDeNombreCommand command) {
        if (esEventoRepetido(command.eventoId())) {
            return;
        }
        clienteRepository.buscarPorClienteId(command.clienteId()).ifPresentOrElse(
                cliente -> {
                    if (esEventoTardio(cliente, "ClienteCambioDeNombre")) {
                        return;
                    }
                    clienteRepository.guardar(cliente.cambiarNombre(command.nombreNuevo()));
                },
                () -> log.warn("ClienteCambioDeNombre de un cliente desconocido ({}); se ignora", command.clienteId()));
    }

    @Override
    @Transactional
    public void clienteCambioDeEstado(ReplicarClienteCambioDeEstadoCommand command) {
        if (esEventoRepetido(command.eventoId())) {
            return;
        }
        clienteRepository.buscarPorClienteId(command.clienteId()).ifPresentOrElse(
                cliente -> {
                    if (esEventoTardio(cliente, "ClienteCambioDeEstado")) {
                        return;
                    }
                    clienteRepository.guardar(cliente.cambiarEstado(command.estadoNuevo()));
                },
                () -> log.warn("ClienteCambioDeEstado de un cliente desconocido ({}); se ignora", command.clienteId()));
    }

    @Override
    @Transactional
    public void clienteEliminado(ReplicarClienteEliminadoCommand command) {
        if (esEventoRepetido(command.eventoId())) {
            return;
        }
        clienteRepository.buscarPorClienteId(command.clienteId()).ifPresentOrElse(
                cliente -> clienteRepository.guardar(cliente.eliminar()),
                () -> log.warn("ClienteEliminado de un cliente desconocido ({}); se ignora", command.clienteId()));
    }

    /**
     * ELIMINADO es terminal: un cambio que llega para un cliente eliminado es anterior a la eliminación (eventos
     * desordenados, o el cliente se obtuvo ya eliminado por otra vía). No es un error: se ignora. Lanzar la
     * excepción del dominio haría que Kafka reintentara un mensaje que nunca va a poder aplicarse.
     */
    private boolean esEventoTardio(ClienteReferencia cliente, String tipoEvento) {
        if (cliente.getEstado() == EstadoCliente.ELIMINADO) {
            log.debug("{} de un cliente eliminado ({}); se ignora", tipoEvento, cliente.getClienteId());
            return true;
        }
        return false;
    }

    private boolean esEventoRepetido(UUID eventoId) {
        if (!eventosProcesados.registrarSiEsNuevo(eventoId)) {
            log.debug("Evento {} repetido; se ignora", eventoId);
            return true;
        }
        return false;
    }
}
