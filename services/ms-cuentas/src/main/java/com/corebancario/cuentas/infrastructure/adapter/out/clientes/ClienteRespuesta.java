package com.corebancario.cuentas.infrastructure.adapter.out.clientes;

import java.util.UUID;

/**
 * Lo que ms-cuentas lee de la respuesta de {@code GET /api/clientes/{clienteId}} de ms-clientes. El resto de campos
 * (incluidos los datos personales) se ignoran.
 */
public record ClienteRespuesta(UUID clienteId, String estado) {
}
