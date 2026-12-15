package com.corebancario.cuentas.application.port.out;

import com.corebancario.cuentas.domain.model.ClienteReferencia;

import java.util.Optional;
import java.util.UUID;

public interface ClienteReferenciaRepositoryPort {

    ClienteReferencia guardar(ClienteReferencia cliente);

    Optional<ClienteReferencia> buscarPorClienteId(UUID clienteId);
}
