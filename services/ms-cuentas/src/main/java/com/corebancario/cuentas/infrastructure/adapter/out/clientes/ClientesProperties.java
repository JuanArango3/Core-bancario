package com.corebancario.cuentas.infrastructure.adapter.out.clientes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Conexión a ms-clientes.
 *
 * @param url             URL base de ms-clientes
 * @param timeoutConexion tiempo máximo para establecer la conexión
 * @param timeoutLectura  tiempo máximo para recibir la respuesta
 */
@ConfigurationProperties("corebancario.clientes")
record ClientesProperties(
        String url,
        Duration timeoutConexion,
        Duration timeoutLectura
) {
}
