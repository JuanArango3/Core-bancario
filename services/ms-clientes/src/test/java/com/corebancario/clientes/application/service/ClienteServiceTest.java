package com.corebancario.clientes.application.service;

import com.corebancario.clientes.application.port.in.ActualizarDatosPersonalesCommand;
import com.corebancario.clientes.application.port.in.CrearClienteCommand;
import com.corebancario.clientes.application.port.out.ClienteRepositoryPort;
import com.corebancario.clientes.application.port.out.PublicadorEventosPort;
import com.corebancario.clientes.domain.event.ClienteCreado;
import com.corebancario.clientes.domain.event.ClienteEliminado;
import com.corebancario.clientes.domain.exception.ClienteNoEncontradoException;
import com.corebancario.clientes.domain.exception.ClienteYaExisteException;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.EstadoCliente;
import com.corebancario.clientes.domain.model.GeneroPersona;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    ClienteRepositoryPort clienteRepository;

    @Mock
    PublicadorEventosPort publicadorEventos;

    ClienteService clienteService;

    private final CrearClienteCommand command = new CrearClienteCommand("ID-0001", "Nombre Prueba",
            GeneroPersona.FEMENINO, LocalDate.of(1990, 5, 20), "Calle Ejemplo 123", "555-0100");

    @BeforeEach
    void setUp() {
        clienteService = new ClienteService(clienteRepository, publicadorEventos, RELOJ);
    }

    @Test
    void crear_guardaElClienteSiNoExiste() {
        given(clienteRepository.existePorIdentificacion("ID-0001")).willReturn(false);
        given(clienteRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        Cliente cliente = clienteService.crear(command);

        assertThat(cliente.getIdentificacion()).isEqualTo("ID-0001");
        verify(clienteRepository).guardar(cliente);
    }

    @Test
    void crear_publicaClienteCreado() {
        given(clienteRepository.existePorIdentificacion("ID-0001")).willReturn(false);
        given(clienteRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        Cliente cliente = clienteService.crear(command);

        ArgumentCaptor<ClienteCreado> evento = ArgumentCaptor.forClass(ClienteCreado.class);
        verify(publicadorEventos).publicar(evento.capture());
        assertThat(evento.getValue().eventoId()).isNotNull();
        assertThat(evento.getValue().ocurridoEn()).isEqualTo(Instant.now(RELOJ));
        assertThat(evento.getValue().clienteId()).isEqualTo(cliente.getClienteId());
        assertThat(evento.getValue().nombre()).isEqualTo("Nombre Prueba");
        assertThat(evento.getValue().estado()).isEqualTo(EstadoCliente.ACTIVO);
    }

    @Test
    void crear_fallaSiLaIdentificacionYaExiste() {
        given(clienteRepository.existePorIdentificacion("ID-0001")).willReturn(true);

        assertThatThrownBy(() -> clienteService.crear(command))
                .isInstanceOf(ClienteYaExisteException.class);
        verify(clienteRepository, never()).guardar(any());
        verify(publicadorEventos, never()).publicar(any());
    }

    @Test
    void consultarPorClienteId_fallaSiNoExiste() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> clienteService.consultarPorClienteId(clienteId))
                .isInstanceOf(ClienteNoEncontradoException.class);
    }

    @Test
    void actualizarDatosPersonales_fallaSiNoExiste() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> clienteService.actualizarDatosPersonales(
                new ActualizarDatosPersonalesCommand(
                        clienteId, "Nombre Prueba", GeneroPersona.FEMENINO,
                        LocalDate.of(1990, 5, 20), "Calle Ejemplo 123", "555-0100")))
                .isInstanceOf(ClienteNoEncontradoException.class);
    }

    @Test
    void actualizarDatosPersonales_actualizaSiExiste() {
        UUID clienteId = UUID.randomUUID();
        Cliente clienteExistente = Cliente.reconstruir(clienteId, "ID-0001", "Nombre Antiguo",
                GeneroPersona.MASCULINO, LocalDate.of(1990, 5, 20), "Calle Vieja 456", "555-0200",
                EstadoCliente.ACTIVO, null);
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.of(clienteExistente));
        given(clienteRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        ActualizarDatosPersonalesCommand command = new ActualizarDatosPersonalesCommand(
                clienteId, "Nombre Nuevo", GeneroPersona.FEMENINO,
                LocalDate.of(1990, 5, 20), "Calle Nueva 789", "555-0300");
        Cliente clienteActualizado = clienteService.actualizarDatosPersonales(command);

        assertThat(clienteActualizado.getIdentificacion()).isEqualTo("ID-0001");
        assertThat(clienteActualizado.getNombre()).isEqualTo("Nombre Nuevo");
        assertThat(clienteActualizado.getGenero()).isEqualTo(GeneroPersona.FEMENINO);
        assertThat(clienteActualizado.getDireccion()).isEqualTo("Calle Nueva 789");
        assertThat(clienteActualizado.getTelefono()).isEqualTo("555-0300");
        verify(clienteRepository).guardar(clienteActualizado);
    }

    @Test
    void eliminarCliente_fallaSiNoExiste() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> clienteService.eliminarCliente(clienteId))
                .isInstanceOf(ClienteNoEncontradoException.class);
    }

    @Test
    void eliminarCliente_publicaClienteEliminado() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.of(cliente(clienteId, EstadoCliente.ACTIVO)));
        given(clienteRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        clienteService.eliminarCliente(clienteId);

        ArgumentCaptor<ClienteEliminado> evento = ArgumentCaptor.forClass(ClienteEliminado.class);
        verify(publicadorEventos).publicar(evento.capture());
        assertThat(evento.getValue().eventoId()).isNotNull();
        assertThat(evento.getValue().ocurridoEn()).isEqualTo(Instant.now(RELOJ));
        assertThat(evento.getValue().clienteId()).isEqualTo(clienteId);
    }

    @Test
    void eliminarCliente_yaEliminado_noPublicaNada() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.of(cliente(clienteId, EstadoCliente.ELIMINADO)));
        given(clienteRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        clienteService.eliminarCliente(clienteId);

        verify(publicadorEventos, never()).publicar(any());
    }

    @Test
    void cambiarEstadoCliente_aEliminado_publicaClienteEliminado() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.of(cliente(clienteId, EstadoCliente.ACTIVO)));
        given(clienteRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        clienteService.cambiarEstadoCliente(clienteId, EstadoCliente.ELIMINADO);

        verify(publicadorEventos).publicar(any(ClienteEliminado.class));
    }

    @Test
    void cambiarEstadoCliente_fallaSiNoExiste() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> clienteService.cambiarEstadoCliente(clienteId, EstadoCliente.INACTIVO))
                .isInstanceOf(ClienteNoEncontradoException.class);
    }

    @Test
    void cambiarEstadoCliente_cambiaEstado() {
        UUID clienteId = UUID.randomUUID();
        Cliente clienteExistente = Cliente.reconstruir(clienteId, "ID-0001", "Nombre Prueba",
                GeneroPersona.FEMENINO, LocalDate.of(1990, 5, 20), "Calle Ejemplo 123", "555-0100",
                EstadoCliente.ACTIVO, null);
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.of(clienteExistente));
        given(clienteRepository.guardar(any())).willAnswer(invocation -> invocation.getArgument(0));

        Cliente clienteInactivo = clienteService.cambiarEstadoCliente(clienteId, EstadoCliente.INACTIVO);

        assertThat(clienteInactivo.getEstado()).isEqualTo(EstadoCliente.INACTIVO);
        verify(clienteRepository).guardar(clienteInactivo);
    }

    private static Cliente cliente(UUID clienteId, EstadoCliente estado) {
        Instant eliminadoEn = estado == EstadoCliente.ELIMINADO ? Instant.now(RELOJ) : null;
        return Cliente.reconstruir(clienteId, "ID-0001", "Nombre Prueba", GeneroPersona.FEMENINO,
                LocalDate.of(1990, 5, 20), "Calle Ejemplo 123", "555-0100", estado, eliminadoEn);
    }
}
