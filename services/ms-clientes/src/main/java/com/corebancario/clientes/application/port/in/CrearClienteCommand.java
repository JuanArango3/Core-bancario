package com.corebancario.clientes.application.port.in;

import com.corebancario.clientes.domain.model.GeneroPersona;

import java.time.LocalDate;

public record CrearClienteCommand(
        String identificacion,
        String nombre,
        GeneroPersona genero,
        LocalDate fechaNacimiento,
        String direccion,
        String telefono,
        String contrasena) {
}
