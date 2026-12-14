package com.corebancario.clientes.application.port.in;

import com.corebancario.clientes.domain.model.GeneroPersona;

import java.time.LocalDate;
import java.util.UUID;

public record ActualizarClienteCommand(
        UUID clienteId,
        String nombre,
        GeneroPersona genero,
        LocalDate fechaNacimiento,
        String direccion,
        String telefono,
        String contrasena
) {
}
