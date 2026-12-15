package com.corebancario.cuentas.infrastructure.adapter.out.persistence;

import com.corebancario.cuentas.application.port.out.EventoProcesadoRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class EventoProcesadoPersistenceAdapter implements EventoProcesadoRepositoryPort {

    private final JdbcClient jdbcClient;

    @Override
    public boolean registrarSiEsNuevo(UUID eventoId) {
        int insertadas = jdbcClient.sql("INSERT INTO evento_procesado (evento_id) VALUES (:eventoId) ON CONFLICT DO NOTHING")
                .param("eventoId", eventoId)
                .update();
        return insertadas == 1;
    }
}
