package com.corebancario.clientes.infrastructure.adapter.in.rest.response;

import com.corebancario.clientes.domain.model.EstadoCliente;
import com.corebancario.clientes.domain.model.GeneroPersona;

import java.time.LocalDate;
import java.util.UUID;

public record ClienteResponse(
        UUID clienteId,
        String identificacion,
        String nombre,
        GeneroPersona genero,
        LocalDate fechaNacimiento,
        String direccion,
        String telefono,
        EstadoCliente estado) {
}
