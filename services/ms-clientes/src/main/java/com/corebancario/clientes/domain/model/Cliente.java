package com.corebancario.clientes.domain.model;

import com.corebancario.clientes.domain.exception.ReglaNegocioException;
import lombok.Getter;

import java.time.Clock;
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

    private Cliente(UUID clienteId, String identificacion, String nombre, GeneroPersona genero, LocalDate fechaNacimiento,
                    String direccion, String telefono, EstadoCliente estado) {
        super(identificacion, nombre, genero, fechaNacimiento, direccion, telefono);
        this.clienteId = clienteId;
        this.estado = estado;
    }

    /**
     * Da de alta un cliente nuevo, activo. Además de las reglas de {@link Persona}, exige que sea mayor de edad.
     *
     * @param reloj define qué día es "hoy" (y en qué zona horaria) para validar la fecha de nacimiento y la edad
     */
    public static Cliente crear(String identificacion, String nombre, GeneroPersona genero, LocalDate fechaNacimiento,
                                String direccion, String telefono, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        Cliente cliente = new Cliente(
                UUID.randomUUID(),
                requerido(identificacion, "identificacion"),
                requerido(nombre, "nombre"),
                requerido(genero, "genero"),
                fechaNacimientoValida(fechaNacimiento, hoy),
                requerido(direccion, "direccion"),
                requerido(telefono, "telefono"),
                EstadoCliente.ACTIVO);
        if (cliente.edadEn(hoy) < EDAD_MINIMA) {
            throw new ReglaNegocioException("El cliente debe ser mayor de edad (" + EDAD_MINIMA + " años)");
        }
        return cliente;
    }

    public static Cliente reconstruir(UUID clienteId, String identificacion, String nombre, GeneroPersona genero,
                                      LocalDate fechaNacimiento, String direccion, String telefono,
                                      EstadoCliente estado) {
        return new Cliente(clienteId, identificacion, nombre, genero, fechaNacimiento, direccion, telefono, estado);
    }
}
