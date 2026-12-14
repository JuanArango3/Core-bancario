package com.corebancario.clientes.infrastructure.adapter.out.mensajeria;

import com.corebancario.clientes.application.port.out.PublicadorEventosPort;
import com.corebancario.clientes.domain.event.ClienteCambioDeEstado;
import com.corebancario.clientes.domain.event.ClienteCambioDeNombre;
import com.corebancario.clientes.domain.event.ClienteCreado;
import com.corebancario.clientes.domain.event.ClienteEliminado;
import com.corebancario.clientes.domain.event.EventoCliente;
import com.corebancario.clientes.infrastructure.adapter.out.mensajeria.mensaje.ClienteCambioDeEstadoMensaje;
import com.corebancario.clientes.infrastructure.adapter.out.mensajeria.mensaje.ClienteCambioDeNombreMensaje;
import com.corebancario.clientes.infrastructure.adapter.out.mensajeria.mensaje.ClienteCreadoMensaje;
import com.corebancario.clientes.infrastructure.adapter.out.mensajeria.mensaje.ClienteEliminadoMensaje;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.ZoneOffset;

/**
 * "Publica" un evento guardándolo en la tabla {@code outbox_evento}, no enviándolo a Kafka.
 * <br>
 * Usa el mismo DataSource que JPA, así que el INSERT entra en la transacción del caso de uso: si esta
 * hace rollback, el evento desaparece con ella. El envío real a Kafka lo hace {@link OutboxRelay}.
 */
@Component
class OutboxPublicadorEventosAdapter implements PublicadorEventosPort {

    private final JdbcClient jdbcClient;
    private final JsonMapper jsonMapper;
    private final String topicClientes;

    OutboxPublicadorEventosAdapter(JdbcClient jdbcClient, JsonMapper jsonMapper,
                                   @Value("${corebancario.eventos.topic-clientes}") String topicClientes) {
        this.jdbcClient = jdbcClient;
        this.jsonMapper = jsonMapper;
        this.topicClientes = topicClientes;
    }

    @Override
    public void publicar(EventoCliente evento) {
        Mensaje mensaje = aMensaje(evento);
        jdbcClient.sql("""
                        INSERT INTO outbox_evento (evento_id, topic, clave, tipo, payload, ocurrido_en)
                        VALUES (:eventoId, :topic, :clave, :tipo, CAST(:payload AS jsonb), :ocurridoEn)
                        """)
                .param("eventoId", evento.eventoId())
                .param("topic", topicClientes)
                .param("clave", evento.clienteId().toString())
                .param("tipo", mensaje.tipo())
                .param("payload", jsonMapper.writeValueAsString(mensaje.cuerpo()))
                .param("ocurridoEn", evento.ocurridoEn().atOffset(ZoneOffset.UTC))
                .update();
    }

    private static Mensaje aMensaje(EventoCliente evento) {
        return switch (evento) {
            case ClienteCreado e -> new Mensaje("ClienteCreado",
                    new ClienteCreadoMensaje(e.eventoId(), e.ocurridoEn(), e.clienteId(), e.nombre(), e.estado().name()));
            case ClienteCambioDeEstado e -> new Mensaje("ClienteCambioDeEstado",
                    new ClienteCambioDeEstadoMensaje(e.eventoId(), e.ocurridoEn(), e.clienteId(), e.anterior().name(), e.nuevo().name()));
            case ClienteCambioDeNombre e -> new Mensaje("ClienteCambioDeNombre",
                    new ClienteCambioDeNombreMensaje(e.eventoId(), e.ocurridoEn(), e.clienteId(), e.anteriorNombre(), e.nuevoNombre()));
            case ClienteEliminado e -> new Mensaje("ClienteEliminado",
                    new ClienteEliminadoMensaje(e.eventoId(), e.ocurridoEn(), e.clienteId()));
        };
    }

    private record Mensaje(String tipo, Object cuerpo) {
    }
}
