package com.corebancario.clientes.domain.model;

import com.corebancario.clientes.domain.exception.ReglaNegocioException;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.time.Period;

@Getter
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class Persona {

    private final String identificacion;
    private final String nombre;
    private final GeneroPersona genero;
    private final LocalDate fechaNacimiento;
    private final String direccion;
    private final String telefono;

    public int edadEn(LocalDate fecha) {
        return Period.between(fechaNacimiento, fecha).getYears();
    }

    protected static String requerido(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException("El campo '" + campo + "' es obligatorio");
        }
        return valor.trim();
    }

    protected static <T> T requerido(T valor, String campo) {
        if (valor == null) {
            throw new ReglaNegocioException("El campo '" + campo + "' es obligatorio");
        }
        return valor;
    }

    /** La fecha de nacimiento es obligatoria y no puede ser posterior a {@code hoy}. */
    protected static LocalDate fechaNacimientoValida(LocalDate fechaNacimiento, LocalDate hoy) {
        requerido(fechaNacimiento, "fechaNacimiento");
        if (fechaNacimiento.isAfter(hoy)) {
            throw new ReglaNegocioException("La fecha de nacimiento no puede ser futura");
        }
        return fechaNacimiento;
    }
}
