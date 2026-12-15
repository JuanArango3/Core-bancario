package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCambioDeEstadoCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCambioDeNombreCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCreadoCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteEliminadoCommand;
import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.application.port.out.EventoProcesadoRepositoryPort;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReplicaClienteServiceTest {

    private static final UUID EVENTO_ID = UUID.randomUUID();
    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @Mock
    ClienteReferenciaRepositoryPort clienteRepository;

    @Mock
    EventoProcesadoRepositoryPort eventosProcesados;

    @InjectMocks
    ReplicaClienteService service;

    @Nested
    class ClienteCreado {

        private final ReplicarClienteCreadoCommand command =
                new ReplicarClienteCreadoCommand(EVENTO_ID, CLIENTE_ID, "Nombre Prueba", EstadoCliente.ACTIVO);

        @Test
        void registraElClienteEnLaReplica() {
            eventoNuevo();
            given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.empty());

            service.clienteCreado(command);

            ClienteReferencia guardado = guardado();
            assertThat(guardado.getClienteId()).isEqualTo(CLIENTE_ID);
            assertThat(guardado.getNombre()).isEqualTo("Nombre Prueba");
            assertThat(guardado.getEstado()).isEqualTo(EstadoCliente.ACTIVO);
        }

        @Test
        void repetido_seIgnora() {
            eventoRepetido();

            service.clienteCreado(command);

            verifyNoInteractions(clienteRepository);
        }

        @Test
        void deUnClienteYaConocido_noPisaSuEstado() {
            eventoNuevo();
            existe(EstadoCliente.ELIMINADO);

            service.clienteCreado(command);

            verify(clienteRepository, never()).guardar(any());
        }
    }

    @Nested
    class ClienteCambioDeNombre {

        private final ReplicarClienteCambioDeNombreCommand command =
                new ReplicarClienteCambioDeNombreCommand(EVENTO_ID, CLIENTE_ID, "Nombre Prueba", "Nombre Nuevo");

        @Test
        void actualizaElNombre() {
            eventoNuevo();
            existe(EstadoCliente.INACTIVO);

            service.clienteCambioDeNombre(command);

            ClienteReferencia guardado = guardado();
            assertThat(guardado.getNombre()).isEqualTo("Nombre Nuevo");
            assertThat(guardado.getEstado()).isEqualTo(EstadoCliente.INACTIVO);
        }

        @Test
        void repetido_seIgnora() {
            eventoRepetido();

            service.clienteCambioDeNombre(command);

            verifyNoInteractions(clienteRepository);
        }

        @Test
        void deUnClienteEliminado_seIgnoraSinFallar() {
            eventoNuevo();
            existe(EstadoCliente.ELIMINADO);

            service.clienteCambioDeNombre(command);

            verify(clienteRepository, never()).guardar(any());
        }

        @Test
        void deUnClienteDesconocido_noGuardaNada() {
            eventoNuevo();
            given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.empty());

            service.clienteCambioDeNombre(command);

            verify(clienteRepository, never()).guardar(any());
        }
    }

    @Nested
    class ClienteCambioDeEstado {

        private final ReplicarClienteCambioDeEstadoCommand command = new ReplicarClienteCambioDeEstadoCommand(
                EVENTO_ID, CLIENTE_ID, EstadoCliente.ACTIVO, EstadoCliente.INACTIVO);

        @Test
        void actualizaElEstado() {
            eventoNuevo();
            existe(EstadoCliente.ACTIVO);

            service.clienteCambioDeEstado(command);

            ClienteReferencia guardado = guardado();
            assertThat(guardado.getEstado()).isEqualTo(EstadoCliente.INACTIVO);
            assertThat(guardado.getNombre()).isEqualTo("Nombre Prueba");
        }

        @Test
        void repetido_seIgnora() {
            eventoRepetido();

            service.clienteCambioDeEstado(command);

            verifyNoInteractions(clienteRepository);
        }

        @Test
        void deUnClienteEliminado_seIgnoraSinFallar() {
            eventoNuevo();
            existe(EstadoCliente.ELIMINADO);

            service.clienteCambioDeEstado(command);

            verify(clienteRepository, never()).guardar(any());
        }

        @Test
        void deUnClienteDesconocido_noGuardaNada() {
            eventoNuevo();
            given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.empty());

            service.clienteCambioDeEstado(command);

            verify(clienteRepository, never()).guardar(any());
        }
    }

    @Nested
    class ClienteEliminado {

        private final ReplicarClienteEliminadoCommand command = new ReplicarClienteEliminadoCommand(EVENTO_ID, CLIENTE_ID);

        @Test
        void marcaElClienteComoEliminado() {
            eventoNuevo();
            existe(EstadoCliente.ACTIVO);

            service.clienteEliminado(command);

            ClienteReferencia guardado = guardado();
            assertThat(guardado.getEstado()).isEqualTo(EstadoCliente.ELIMINADO);
            assertThat(guardado.getNombre()).isEqualTo("Nombre Prueba");
        }

        @Test
        void repetido_seIgnora() {
            eventoRepetido();

            service.clienteEliminado(command);

            verifyNoInteractions(clienteRepository);
        }

        @Test
        void deUnClienteDesconocido_noGuardaNada() {
            eventoNuevo();
            given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.empty());

            service.clienteEliminado(command);

            verify(clienteRepository, never()).guardar(any());
        }
    }

    private void eventoNuevo() {
        given(eventosProcesados.registrarSiEsNuevo(EVENTO_ID)).willReturn(true);
    }

    private void eventoRepetido() {
        given(eventosProcesados.registrarSiEsNuevo(EVENTO_ID)).willReturn(false);
    }

    private void existe(EstadoCliente estado) {
        given(clienteRepository.buscarPorClienteId(CLIENTE_ID)).willReturn(Optional.of(
                ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", estado)));
    }

    private ClienteReferencia guardado() {
        ArgumentCaptor<ClienteReferencia> guardado = ArgumentCaptor.forClass(ClienteReferencia.class);
        verify(clienteRepository).guardar(guardado.capture());
        return guardado.getValue();
    }
}
