package com.corebancario.clientes.domain.model;

import java.time.LocalDate;

public record DatosPersonales(
        String identificacion,
        String nombre,
        GeneroPersona genero,
        LocalDate fechaNacimiento,
        String direccion,
        String telefono
) {
}
