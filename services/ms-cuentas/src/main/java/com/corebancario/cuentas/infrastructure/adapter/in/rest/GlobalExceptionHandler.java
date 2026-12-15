package com.corebancario.cuentas.infrastructure.adapter.in.rest;

import com.corebancario.cuentas.application.port.out.ClientesNoDisponibleException;
import com.corebancario.cuentas.domain.exception.RecursoDuplicadoException;
import com.corebancario.cuentas.domain.exception.RecursoNoEncontradoException;
import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ProblemDetail handleNoEncontrado(RecursoNoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler(RecursoDuplicadoException.class)
    ProblemDetail handleDuplicado(RecursoDuplicadoException ex) {
        return problema(HttpStatus.CONFLICT, "Recurso duplicado", ex.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ProblemDetail handleReglaNegocio(ReglaNegocioException ex) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "Regla de negocio incumplida", ex.getMessage());
    }

    @ExceptionHandler(ClientesNoDisponibleException.class)
    ProblemDetail handleClientesNoDisponible(ClientesNoDisponibleException ex) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible",
                "No se pudo verificar el cliente porque el servicio de clientes no está disponible. Intente más tarde.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegridad(DataIntegrityViolationException ex) {
        return problema(HttpStatus.CONFLICT, "Conflicto de datos",
                "La operación entra en conflicto con datos existentes");
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalle) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detalle);
        problem.setTitle(titulo);
        return problem;
    }
}
