package com.corebancario.clientes.application.service;

import com.corebancario.clientes.application.port.in.CrearClienteCommand;
import com.corebancario.clientes.application.port.out.ClienteRepositoryPort;
import com.corebancario.clientes.domain.exception.ClienteNoEncontradoException;
import com.corebancario.clientes.domain.exception.ClienteYaExisteException;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.GeneroPersona;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

    @Mock
    ClienteRepositoryPort clienteRepository;

    ClienteService clienteService;

    private final CrearClienteCommand command = new CrearClienteCommand("ID-0001", "Nombre Prueba",
            GeneroPersona.FEMENINO, LocalDate.of(1990, 5, 20), "Calle Ejemplo 123", "555-0100");

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);
        clienteService = new ClienteService(clienteRepository, reloj);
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
    void crear_fallaSiLaIdentificacionYaExiste() {
        given(clienteRepository.existePorIdentificacion("ID-0001")).willReturn(true);

        assertThatThrownBy(() -> clienteService.crear(command))
                .isInstanceOf(ClienteYaExisteException.class);
        verify(clienteRepository, never()).guardar(any());
    }

    @Test
    void consultarPorClienteId_fallaSiNoExiste() {
        UUID clienteId = UUID.randomUUID();
        given(clienteRepository.buscarPorClienteId(clienteId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> clienteService.consultarPorClienteId(clienteId))
                .isInstanceOf(ClienteNoEncontradoException.class);
    }
}
