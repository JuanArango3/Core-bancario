package com.corebancario.clientes.application.service;

import com.corebancario.clientes.application.port.in.*;
import com.corebancario.clientes.application.port.out.ClienteRepositoryPort;
import com.corebancario.clientes.application.port.out.PublicadorEventosPort;
import com.corebancario.clientes.domain.event.ClienteCambioDeEstado;
import com.corebancario.clientes.domain.event.ClienteCambioDeNombre;
import com.corebancario.clientes.domain.event.ClienteCreado;
import com.corebancario.clientes.domain.event.ClienteEliminado;
import com.corebancario.clientes.domain.exception.ClienteNoEncontradoException;
import com.corebancario.clientes.domain.exception.ClienteYaExisteException;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.CodificadorContrasena;
import com.corebancario.clientes.domain.model.DatosPersonales;
import com.corebancario.clientes.domain.model.EstadoCliente;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@RequiredArgsConstructor
public class ClienteService implements CrearClienteUseCase, ConsultarClienteUseCase, ActualizarClienteUseCase,
        CambiarEstadoClienteUseCase, EliminarClienteUseCase {

    private final ClienteRepositoryPort clienteRepository;
    private final PublicadorEventosPort publicadorEventos;
    private final CodificadorContrasena codificadorContrasena;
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
        Cliente cliente = Cliente.crear(datosPersonales, command.contrasena(), codificadorContrasena, reloj);
        if (clienteRepository.existePorIdentificacion(cliente.getIdentificacion())) {
            throw new ClienteYaExisteException(cliente.getIdentificacion());
        }
        Cliente guardado = clienteRepository.guardar(cliente);
        publicadorEventos.publicar(ClienteCreado.de(guardado, reloj));
        return guardado;
    }

    @Override
    @Transactional(readOnly = true)
    public Cliente consultarPorClienteId(UUID clienteId) {
        return clienteRepository.buscarPorClienteId(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
    }

    @Override
    @Transactional
    public Cliente actualizar(ActualizarClienteCommand command) {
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
        Cliente clienteActualizado = clienteRepository.guardar(cliente.actualizarCliente(
                datosPersonales, command.contrasena(), codificadorContrasena, reloj));

        if (!cliente.getNombre().equals(clienteActualizado.getNombre())) {
            publicadorEventos.publicar(ClienteCambioDeNombre.de(cliente, clienteActualizado, reloj));
        }

        return clienteActualizado;
    }

    @Override
    @Transactional
    public void eliminarCliente(UUID clienteId) {
        Cliente cliente = clienteRepository.buscarPorClienteId(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
        Cliente clienteEliminado = clienteRepository.guardar(cliente.eliminar(reloj));
        publicarCambioDeEstado(cliente, clienteEliminado);
    }

    @Override
    @Transactional
    public Cliente cambiarEstadoCliente(UUID clienteId, EstadoCliente nuevoEstado) {
        Cliente cliente = clienteRepository.buscarPorClienteId(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
        Cliente clienteConNuevoEstado = clienteRepository.guardar(cliente.cambiarEstado(nuevoEstado, reloj));
        publicarCambioDeEstado(cliente, clienteConNuevoEstado);
        return clienteConNuevoEstado;
    }
    
    private void publicarCambioDeEstado(Cliente anterior, Cliente nuevo) {
        if (anterior.getEstado() == nuevo.getEstado()) {
            return;
        }
        if (nuevo.getEstado() == EstadoCliente.ELIMINADO) {
            publicadorEventos.publicar(ClienteEliminado.de(nuevo));
        } else {
            publicadorEventos.publicar(ClienteCambioDeEstado.de(anterior, nuevo, reloj));
        }
    }
}
