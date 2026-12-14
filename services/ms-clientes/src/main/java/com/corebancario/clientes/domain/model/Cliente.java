package com.corebancario.clientes.domain.model;

import com.corebancario.clientes.domain.exception.ReglaNegocioException;
import lombok.Getter;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Cliente del banco: una {@link Persona} (identificada por su {@code identificacion}) con un {@code clienteId} propio.
 * <br>
 * Solo se instancia mediante {@link #crear} (cliente nuevo, aplica las reglas de negocio)
 * o {@link #reconstruir} (cliente ya existente, ej. leído de la base de datos).
 */
@Getter
public class Cliente extends Persona {

    private static final int EDAD_MINIMA = 18;

    private final UUID clienteId;
    private final EstadoCliente estado;
    private final Instant eliminadoEn;

    private Cliente(UUID clienteId, String identificacion, String nombre, GeneroPersona genero, LocalDate fechaNacimiento,
                    String direccion, String telefono, EstadoCliente estado, Instant eliminadoEn) {
        super(identificacion, nombre, genero, fechaNacimiento, direccion, telefono);
        this.clienteId = clienteId;
        this.estado = estado;
        this.eliminadoEn = eliminadoEn;
    }

    public Cliente actualizarDatosPersonales(DatosPersonales datosPersonales, Clock reloj) {
        if (estado != EstadoCliente.ACTIVO) {
            throw new ReglaNegocioException("No se pueden actualizar los datos de un cliente que no está activo");
        }

        if (!datosPersonales.identificacion().equals(this.getIdentificacion())) {
            throw new ReglaNegocioException("La identificación del cliente no coincide");
        }
        return validado(clienteId, datosPersonales, estado, reloj);
    }

    public Cliente cambiarEstado(EstadoCliente nuevoEstado, Clock reloj) {

        if (estado == nuevoEstado) {
            return this; // Idempotente
        }

        if (estado == EstadoCliente.ELIMINADO) {
            throw new ReglaNegocioException("No se puede cambiar el estado de un cliente eliminado");
        }
        if (nuevoEstado == EstadoCliente.ELIMINADO) {
            return eliminar(reloj);
        }
        return new Cliente(clienteId, getIdentificacion(), getNombre(), getGenero(), getFechaNacimiento(),
                getDireccion(), getTelefono(), nuevoEstado, null);
    }

    public Cliente eliminar(Clock reloj) {
        if (estado == EstadoCliente.ELIMINADO) {
            return this; // Idempotente
        }
        return new Cliente(clienteId, getIdentificacion(), getNombre(), getGenero(), getFechaNacimiento(),
                getDireccion(), getTelefono(), EstadoCliente.ELIMINADO, Instant.now(reloj));
    }

    /**
     * Da de alta un cliente nuevo, activo. Además de las reglas de {@link Persona}, exige que sea mayor de edad.
     *
     * @param reloj define qué día es "hoy" (y en qué zona horaria) para validar la fecha de nacimiento y la edad
     */
    public static Cliente crear(DatosPersonales datosPersonales, Clock reloj) {
        return validado(UUID.randomUUID(), datosPersonales, EstadoCliente.ACTIVO, reloj);
    }

    public static Cliente reconstruir(UUID clienteId, String identificacion, String nombre, GeneroPersona genero,
                                      LocalDate fechaNacimiento, String direccion, String telefono,
                                      EstadoCliente estado, Instant eliminadoEn) {
        return new Cliente(clienteId, identificacion, nombre, genero, fechaNacimiento, direccion, telefono, estado, eliminadoEn);
    }

    private static Cliente validado(UUID clienteId, DatosPersonales datosPersonales, EstadoCliente estadoCliente, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        Cliente cliente = new Cliente(
                clienteId,
                requerido(datosPersonales.identificacion(), "identificacion"),
                requerido(datosPersonales.nombre(), "nombre"),
                requerido(datosPersonales.genero(), "genero"),
                fechaNacimientoValida(datosPersonales.fechaNacimiento(), hoy),
                requerido(datosPersonales.direccion(), "direccion"),
                requerido(datosPersonales.telefono(), "telefono"),
                estadoCliente,
                null);

        if (cliente.edadEn(hoy) < EDAD_MINIMA) {
            throw new ReglaNegocioException("El cliente debe ser mayor de edad (" + EDAD_MINIMA + " años)");
        }
        return cliente;
    }
}
