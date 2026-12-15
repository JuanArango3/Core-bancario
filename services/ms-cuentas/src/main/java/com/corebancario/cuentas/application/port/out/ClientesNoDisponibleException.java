package com.corebancario.cuentas.application.port.out;

/**
 * ms-clientes no respondió (caído, sin conexión, tiempo agotado) o respondió con un error inesperado.
 */
public class ClientesNoDisponibleException extends RuntimeException {

    public ClientesNoDisponibleException(String message, Throwable cause) {
        super(message, cause);
    }

    public ClientesNoDisponibleException(String message) {
        super(message);
    }
}
