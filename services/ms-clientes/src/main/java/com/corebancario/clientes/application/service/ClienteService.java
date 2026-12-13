package com.corebancario.clientes.application.service;

import com.corebancario.clientes.application.port.in.ConsultarClienteUseCase;
import com.corebancario.clientes.application.port.in.CrearClienteCommand;
import com.corebancario.clientes.application.port.in.CrearClienteUseCase;
import com.corebancario.clientes.application.port.out.ClienteRepositoryPort;
import com.corebancario.clientes.domain.exception.ClienteNoEncontradoException;
import com.corebancario.clientes.domain.exception.ClienteYaExisteException;
import com.corebancario.clientes.domain.model.Cliente;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@RequiredArgsConstructor
public class ClienteService implements CrearClienteUseCase, ConsultarClienteUseCase {

    private final ClienteRepositoryPort clienteRepository;
    private final Clock reloj;

    @Override
    @Transactional
    public Cliente crear(CrearClienteCommand command) {
        Cliente cliente = Cliente.crear(command.identificacion(), command.nombre(), command.genero(),
                command.fechaNacimiento(), command.direccion(), command.telefono(), reloj);
        if (clienteRepository.existePorIdentificacion(cliente.getIdentificacion())) {
            throw new ClienteYaExisteException(cliente.getIdentificacion());
        }
        return clienteRepository.guardar(cliente);
    }

    @Override
    @Transactional(readOnly = true)
    public Cliente consultarPorClienteId(UUID clienteId) {
        return clienteRepository.buscarPorClienteId(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
    }
}
