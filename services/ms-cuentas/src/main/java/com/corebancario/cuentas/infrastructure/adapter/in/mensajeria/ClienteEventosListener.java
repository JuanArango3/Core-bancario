package com.corebancario.cuentas.infrastructure.adapter.in.mensajeria;

import com.corebancario.cuentas.application.port.in.replicarcliente.ReplicarClienteUseCase;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteCambioDeEstadoMensaje;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteCambioDeNombreMensaje;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteCreadoMensaje;
import com.corebancario.cuentas.infrastructure.adapter.in.mensajeria.mensaje.ClienteEliminadoMensaje;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Consume los eventos de ms-clientes y los aplica a la réplica local de clientes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class ClienteEventosListener {

    static final String HEADER_TIPO_EVENTO = "tipo-evento";

    private final ReplicarClienteUseCase replicarCliente;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "${corebancario.eventos.topic-clientes}")
    void recibir(ConsumerRecord<String, String> mensaje) {
        String tipo = header(mensaje, HEADER_TIPO_EVENTO);
        switch (tipo) {
            case "ClienteCreado" -> replicarCliente.clienteCreado(
                    ClienteMensajeriaMapper.toCommand(leer(mensaje, ClienteCreadoMensaje.class)));
            case "ClienteEliminado" -> replicarCliente.clienteEliminado(
                    ClienteMensajeriaMapper.toCommand(leer(mensaje, ClienteEliminadoMensaje.class)));
            case "ClienteCambioDeNombre" -> replicarCliente.clienteCambioDeNombre(
                    ClienteMensajeriaMapper.toCommand(leer(mensaje, ClienteCambioDeNombreMensaje.class)));
            case "ClienteCambioDeEstado" -> replicarCliente.clienteCambioDeEstado(
                    ClienteMensajeriaMapper.toCommand(leer(mensaje, ClienteCambioDeEstadoMensaje.class)));
            case null, default -> log.debug("Evento {} del cliente {} ignorado", tipo, mensaje.key());
        }
    }

    private <T> T leer(ConsumerRecord<String, String> mensaje, Class<T> tipo) {
        return jsonMapper.readValue(mensaje.value(), tipo);
    }

    private static String header(ConsumerRecord<String, String> mensaje, String nombre) {
        Header header = mensaje.headers().lastHeader(nombre);
        return header == null ? null : new String(header.value(), UTF_8);
    }
}
