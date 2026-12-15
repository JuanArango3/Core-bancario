package com.corebancario.cuentas.application.port.out;

import com.corebancario.cuentas.domain.model.EstadoCliente;

import java.util.Optional;
import java.util.UUID;

/**
 * Consulta síncrona a la fuente de verdad de los clientes (ms-clientes). Para decisiones que no admiten datos
 * desactualizados, como abrir una cuenta. Para lecturas que toleran consistencia eventual está la
 * réplica local, {@link ClienteReferenciaRepositoryPort}.
 */
public interface ConsultaClientesPort {

    /**
     * @return el estado actual del cliente, o vacío si no existe
     * @throws ClientesNoDisponibleException si no se pudo obtener una respuesta válida de ms-clientes
     */
    Optional<EstadoCliente> consultarEstado(UUID clienteId);
}
