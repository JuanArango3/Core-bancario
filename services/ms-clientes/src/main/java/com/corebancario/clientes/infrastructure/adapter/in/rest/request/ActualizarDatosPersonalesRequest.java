package com.corebancario.clientes.infrastructure.adapter.in.rest.request;

import com.corebancario.clientes.domain.model.GeneroPersona;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ActualizarDatosPersonalesRequest(
        @NotBlank @Size(max = 100) String nombre,
        @NotNull GeneroPersona genero,
        @NotNull @PastOrPresent LocalDate fechaNacimiento,
        @NotBlank @Size(max = 200) String direccion,
        @NotBlank @Size(max = 20) String telefono
) {
}
