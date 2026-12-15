package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

/**
 * Copia local de un cliente de ms-clientes, con solo lo que ms-cuentas necesita. Se mantiene al día con los
 * eventos del topic de clientes (consistencia eventual), así que ms-cuentas no depende de que ms-clientes esté
 * disponible para consultarla.
 * <p>
 * Solo se instancia mediante {@link #registrar} (cliente que se conoce por primera vez) o {@link #reconstruir}
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ClienteReferencia {

    private final UUID clienteId;
    private final String nombre;
    private final EstadoCliente estado;

    public static ClienteReferencia registrar(UUID clienteId, String nombre, EstadoCliente estado) {
        if (clienteId == null) {
            throw new ReglaNegocioException("El clienteId es obligatorio");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre del cliente es obligatorio");
        }
        if (estado == null) {
            throw new ReglaNegocioException("El estado del cliente es obligatorio");
        }
        return new ClienteReferencia(clienteId, nombre, estado);
    }

    public static ClienteReferencia reconstruir(UUID clienteId, String nombre, EstadoCliente estado) {
        return new ClienteReferencia(clienteId, nombre, estado);
    }

    public ClienteReferencia cambiarNombre(String nombreNuevo) {
        if (estado == EstadoCliente.ELIMINADO) {
            throw new ReglaNegocioException("No se puede cambiar el nombre de un cliente eliminado");
        }
        if (nombreNuevo == null || nombreNuevo.isBlank()) {
            throw new ReglaNegocioException("El nombre del cliente es obligatorio");
        }
        return new ClienteReferencia(clienteId, nombreNuevo, estado);
    }

    public ClienteReferencia cambiarEstado(EstadoCliente estadoNuevo) {
        if (estado == estadoNuevo) {
            return this;
        }
        if (estado == EstadoCliente.ELIMINADO) {
            throw new ReglaNegocioException("No se puede cambiar el estado de un cliente eliminado");
        }
        if (estadoNuevo == null) {
            throw new ReglaNegocioException("El estado del cliente es obligatorio");
        }
        return new ClienteReferencia(clienteId, nombre, estadoNuevo);
    }

    public ClienteReferencia eliminar() {
        if (estado == EstadoCliente.ELIMINADO) {
            return this;
        }
        return new ClienteReferencia(clienteId, nombre, EstadoCliente.ELIMINADO);
    }
}
