package com.corebancario.cuentas.domain.exception;

import com.corebancario.cuentas.domain.model.EstadoCliente;

import java.util.UUID;

/**
 * El cliente no puede ser titular de una cuenta nueva: no existe o no está activo.
 * <br>
 * Es una regla de negocio (422) aun cuando el cliente no existe: el recurso que se crea es la cuenta, y el cliente es
 * un dato de la petición que no cumple la regla.
 */
public class ClienteNoHabilitadoException extends ReglaNegocioException {

    private ClienteNoHabilitadoException(String message) {
        super(message);
    }

    public static ClienteNoHabilitadoException noExiste(UUID clienteId) {
        return new ClienteNoHabilitadoException("No existe un cliente con id " + clienteId);
    }

    public static ClienteNoHabilitadoException noActivo(UUID clienteId, EstadoCliente estado) {
        return new ClienteNoHabilitadoException(
                "El cliente " + clienteId + " no está activo (estado: " + estado + "); solo se abren cuentas a clientes activos");
    }
}
