package com.corebancario.clientes.application.service;

import com.corebancario.clientes.application.port.in.*;
import com.corebancario.clientes.application.port.out.ClienteRepositoryPort;
import com.corebancario.clientes.domain.exception.ClienteNoEncontradoException;
import com.corebancario.clientes.domain.exception.ClienteYaExisteException;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.DatosPersonales;
import com.corebancario.clientes.domain.model.EstadoCliente;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@RequiredArgsConstructor
public class ClienteService implements CrearClienteUseCase, ConsultarClienteUseCase, ActualizarDatosPersonalesUseCase,
        CambiarEstadoClienteUseCase, EliminarClienteUseCase {

    private final ClienteRepositoryPort clienteRepository;
    private final Clock reloj;

    @Override
    @Transactional
    public Cliente crear(CrearClienteCommand command) {
        DatosPersonales datosPersonales = new DatosPersonales(
                command.identificacion(),
                command.nombre(),
                command.genero(),
                command.fechaNacimiento(),
                command.direccion(),
                command.telefono()
        );
        Cliente cliente = Cliente.crear(datosPersonales, reloj);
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

    @Override
    @Transactional
    public Cliente actualizarDatosPersonales(ActualizarDatosPersonalesCommand command) {
        Cliente cliente = clienteRepository.buscarPorClienteId(command.clienteId())
                .orElseThrow(() -> new ClienteNoEncontradoException(command.clienteId()));
        DatosPersonales datosPersonales = new DatosPersonales(
                cliente.getIdentificacion(),
                command.nombre(),
                command.genero(),
                command.fechaNacimiento(),
                command.direccion(),
                command.telefono()
        );
        Cliente clienteActualizado = cliente.actualizarDatosPersonales(datosPersonales, reloj);
        return clienteRepository.guardar(clienteActualizado);
    }

    @Override
    @Transactional
    public void eliminarCliente(UUID clienteId) {
        Cliente cliente = clienteRepository.buscarPorClienteId(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
        Cliente clienteEliminado = cliente.eliminar(reloj);
        clienteRepository.guardar(clienteEliminado);
    }

    @Override
    @Transactional
    public Cliente cambiarEstadoCliente(UUID clienteId, EstadoCliente nuevoEstado) {
        Cliente cliente = clienteRepository.buscarPorClienteId(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
        Cliente clienteConNuevoEstado = cliente.cambiarEstado(nuevoEstado, reloj);
        clienteRepository.guardar(clienteConNuevoEstado);
        return clienteConNuevoEstado;
    }
}
