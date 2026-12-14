package com.corebancario.clientes.domain.model;

import com.corebancario.clientes.domain.exception.ReglaNegocioException;
import lombok.Getter;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Cliente del banco: una {@link Persona} (identificada por su {@code identificacion}) con un {@code clienteId} propio.
 * <br>
 * Solo se instancia mediante {@link #crear} (cliente nuevo, aplica las reglas de negocio)
 * o {@link #reconstruir} (cliente ya existente, ej. leído de la base de datos).
 */
@Getter
public class Cliente extends Persona {

    private static final int EDAD_MINIMA = 18;
    private static final Pattern FORMATO_CONTRASENA = Pattern.compile("[0-9]{4}");

    private final UUID clienteId;
    /** Hash de la contraseña; nunca el texto plano. */
    private final String contrasena;
    private final EstadoCliente estado;
    private final Instant eliminadoEn;

    private Cliente(UUID clienteId, String identificacion, String nombre, GeneroPersona genero, LocalDate fechaNacimiento,
                    String direccion, String telefono, String contrasena, EstadoCliente estado, Instant eliminadoEn) {
        super(identificacion, nombre, genero, fechaNacimiento, direccion, telefono);
        this.clienteId = clienteId;
        this.contrasena = contrasena;
        this.estado = estado;
        this.eliminadoEn = eliminadoEn;
    }

    public Cliente actualizarCliente(DatosPersonales datosPersonales, String contrasenaPlana,
                                     CodificadorContrasena codificador, Clock reloj) {
        if (estado != EstadoCliente.ACTIVO) {
            throw new ReglaNegocioException("No se pueden actualizar los datos de un cliente que no está activo");
        }

        if (!datosPersonales.identificacion().equals(this.getIdentificacion())) {
            throw new ReglaNegocioException("La identificación del cliente no coincide");
        }
        return validado(clienteId, datosPersonales, contrasenaPlana, codificador, estado, reloj);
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
                getDireccion(), getTelefono(), contrasena, nuevoEstado, null);
    }

    public Cliente eliminar(Clock reloj) {
        if (estado == EstadoCliente.ELIMINADO) {
            return this; // Idempotente
        }
        return new Cliente(clienteId, getIdentificacion(), getNombre(), getGenero(), getFechaNacimiento(),
                getDireccion(), getTelefono(), contrasena, EstadoCliente.ELIMINADO, Instant.now(reloj));
    }

    public DatosPersonales getDatosPersonales() {
        return new DatosPersonales(getIdentificacion(), getNombre(), getGenero(), getFechaNacimiento(),
                getDireccion(), getTelefono());
    }

    /**
     * Da de alta un cliente nuevo, activo. Además de las reglas de {@link Persona}, exige que sea mayor de edad
     * y que la contraseña tenga exactamente 4 dígitos; la guarda codificada.
     *
     * @param reloj define qué día es "hoy" (y en qué zona horaria) para validar la fecha de nacimiento y la edad
     */
    public static Cliente crear(DatosPersonales datosPersonales, String contrasenaPlana,
                                CodificadorContrasena codificador, Clock reloj) {
        return validado(UUID.randomUUID(), datosPersonales, contrasenaPlana, codificador, EstadoCliente.ACTIVO, reloj);
    }

    public static Cliente reconstruir(UUID clienteId, String identificacion, String nombre, GeneroPersona genero,
                                      LocalDate fechaNacimiento, String direccion, String telefono, String contrasena,
                                      EstadoCliente estado, Instant eliminadoEn) {
        return new Cliente(clienteId, identificacion, nombre, genero, fechaNacimiento, direccion, telefono, contrasena,
                estado, eliminadoEn);
    }

    private static Cliente validado(UUID clienteId, DatosPersonales datosPersonales, String contrasenaPlana,
                                    CodificadorContrasena codificador, EstadoCliente estadoCliente, Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        Cliente cliente = new Cliente(
                clienteId,
                requerido(datosPersonales.identificacion(), "identificacion"),
                requerido(datosPersonales.nombre(), "nombre"),
                requerido(datosPersonales.genero(), "genero"),
                fechaNacimientoValida(datosPersonales.fechaNacimiento(), hoy),
                requerido(datosPersonales.direccion(), "direccion"),
                requerido(datosPersonales.telefono(), "telefono"),
                codificador.codificar(contrasenaValida(contrasenaPlana)),
                estadoCliente,
                null);

        if (cliente.edadEn(hoy) < EDAD_MINIMA) {
            throw new ReglaNegocioException("El cliente debe ser mayor de edad (" + EDAD_MINIMA + " años)");
        }
        return cliente;
    }

    private static String contrasenaValida(String contrasenaPlana) {
        requerido(contrasenaPlana, "contrasena");
        if (!FORMATO_CONTRASENA.matcher(contrasenaPlana).matches()) {
            throw new ReglaNegocioException("La contraseña debe tener exactamente 4 dígitos (0-9)");
        }
        return contrasenaPlana;
    }
}
