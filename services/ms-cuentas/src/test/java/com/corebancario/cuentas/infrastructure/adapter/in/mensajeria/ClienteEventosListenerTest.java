package com.corebancario.cuentas.infrastructure.adapter.in.mensajeria;

import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCambioDeEstadoCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCambioDeNombreCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteCreadoCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteEliminadoCommand;
import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteUseCase;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ClienteEventosListenerTest {

    private static final UUID EVENTO_ID = UUID.randomUUID();
    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @Mock
    ReplicarClienteUseCase replicarCliente;

    ClienteEventosListener listener;

    @BeforeEach
    void setUp() {
        listener = new ClienteEventosListener(replicarCliente, JsonMapper.builder().build());
    }

    @Test
    void clienteCreado_invocaElCasoDeUso() {
        listener.recibir(mensaje("ClienteCreado", """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s",
                 "nombre": "Nombre Prueba", "estado": "ACTIVO"}
                """.formatted(EVENTO_ID, CLIENTE_ID)));

        verify(replicarCliente).clienteCreado(
                new ReplicarClienteCreadoCommand(EVENTO_ID, CLIENTE_ID, "Nombre Prueba", EstadoCliente.ACTIVO));
    }

    @Test
    void clienteEliminado_invocaElCasoDeUso() {
        listener.recibir(mensaje("ClienteEliminado", """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s"}
                """.formatted(EVENTO_ID, CLIENTE_ID)));

        verify(replicarCliente).clienteEliminado(new ReplicarClienteEliminadoCommand(EVENTO_ID, CLIENTE_ID));
    }

    @Test
    void clienteCambioDeNombre_invocaElCasoDeUso() {
        listener.recibir(mensaje("ClienteCambioDeNombre", """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s",
                 "nombreAnterior": "Nombre Prueba", "nombreNuevo": "Nombre Nuevo"}
                """.formatted(EVENTO_ID, CLIENTE_ID)));

        verify(replicarCliente).clienteCambioDeNombre(
                new ReplicarClienteCambioDeNombreCommand(EVENTO_ID, CLIENTE_ID, "Nombre Prueba", "Nombre Nuevo"));
    }

    @Test
    void clienteCambioDeEstado_invocaElCasoDeUso() {
        listener.recibir(mensaje("ClienteCambioDeEstado", """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s",
                 "estadoAnterior": "ACTIVO", "estadoNuevo": "INACTIVO"}
                """.formatted(EVENTO_ID, CLIENTE_ID)));

        verify(replicarCliente).clienteCambioDeEstado(new ReplicarClienteCambioDeEstadoCommand(
                EVENTO_ID, CLIENTE_ID, EstadoCliente.ACTIVO, EstadoCliente.INACTIVO));
    }

    @Test
    void estadoDesconocido_falla() {
        assertThatThrownBy(() -> listener.recibir(mensaje("ClienteCambioDeEstado", """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s",
                 "estadoAnterior": "ACTIVO", "estadoNuevo": "SUSPENDIDO"}
                """.formatted(EVENTO_ID, CLIENTE_ID))))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(replicarCliente);
    }

    @Test
    void camposDesconocidos_seIgnoran() {
        listener.recibir(mensaje("ClienteEliminado", """
                {"eventoId": "%s", "ocurridoEn": "2026-06-15T12:00:00Z", "clienteId": "%s", "campoNuevo": 1}
                """.formatted(EVENTO_ID, CLIENTE_ID)));

        verify(replicarCliente).clienteEliminado(new ReplicarClienteEliminadoCommand(EVENTO_ID, CLIENTE_ID));
    }

    @Test
    void tiposDeEventoDesconocidos_seIgnoran() {
        listener.recibir(mensaje("EventoDesconocido", "{}"));
        listener.recibir(mensaje(null, "{}"));

        verifyNoInteractions(replicarCliente);
    }

    private static ConsumerRecord<String, String> mensaje(String tipo, String payload) {
        ConsumerRecord<String, String> mensaje = new ConsumerRecord<>("clientes.eventos", 0, 0, CLIENTE_ID.toString(), payload);
        if (tipo != null) {
            mensaje.headers().add(ClienteEventosListener.HEADER_TIPO_EVENTO, tipo.getBytes(UTF_8));
        }
        return mensaje;
    }
}
